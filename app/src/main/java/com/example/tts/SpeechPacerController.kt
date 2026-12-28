package com.example.tts

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

sealed class PacerStatus {
    object Idle : PacerStatus()
    data class Speaking(
        val chunkIndex: Int,
        val text: String,
        val repeatIteration: Int,
        val voiceName: String,
        val isHindi: Boolean,
        val emotion: Emotion = Emotion.NORMAL
    ) : PacerStatus()
    data class Pausing(
        val chunkIndex: Int,
        val text: String,
        val remainingSeconds: Float,
        val totalSeconds: Float,
        val progress: Float, // 1f down to 0f
        val pauseReason: String,
        val isFullStop: Boolean,
        val isBracket: Boolean,
        val isLineBreak: Boolean,
        val isCommand: Boolean
    ) : PacerStatus()
    data class PausedByUser(val chunkIndex: Int, val text: String) : PacerStatus()
    object Completed : PacerStatus()
}

enum class StructureKind {
    NONE,
    HEADING,
    POINT,
    BULLET,
    NUMBERING,
    OPTION,
    QUESTION
}

data class PacerSettings(
    val chunkSize: Int = 3,
    val minAlphabetsPerChunk: Int = 0,
    val readTillFullStop: Boolean = false,
    val announceStructure: Boolean = true,
    val accentPreference: String = "auto",
    val smoothContinuousReading: Boolean = true,
    val pauseSeconds: Float = 4.0f,
    val fullStopPauseSeconds: Float = 2.0f,
    val commaPauseSeconds: Float = 1.0f,
    val bracketPauseSeconds: Float = 1.5f,
    val lineBreakPauseSeconds: Float = 2.0f,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val repeatPerChunk: Int = 1,
    val saySymbols: Boolean = false,
    val sayParagraphChange: Boolean = true,
    val splitOnSymbols: Boolean = true,
    val wordDelaySeconds: Float = 0.0f,
    val inChunkPunctuationPauseSeconds: Float = 0.0f,
    val preSpeechChime: Boolean = true,
    val grammarAwareProsody: Boolean = true,
    val keepScreenAwake: Boolean = true,
    val voiceModelId: String = "ravi",
    val showAvatar: Boolean = true,
    val showSoundWaveVisualizer: Boolean = true,
    val boxesLayoutPreset: String = "stacked",
    val pastBoxFontSize: Float = 14f,
    val presentBoxFontSize: Float = 22f,
    val nextBoxFontSize: Float = 14f
)

data class ChunkItem(
    val index: Int,
    val startWordIndex: Int,
    val text: String,
    val words: List<String>,
    val isCommand: Boolean = false,
    val commandDurationSeconds: Float = 0f,
    val hasFullStop: Boolean = false,
    val hasComma: Boolean = false,
    val hasBracket: Boolean = false,
    val hasLineBreak: Boolean = false,
    val isParagraphChange: Boolean = false,
    val structureKind: StructureKind = StructureKind.NONE,
    val structureLabel: String = "",
    val structureAnnouncement: String = "",
    val charCount: Int = text.length,
    val emotion: Emotion = Emotion.NORMAL
) {
    val isHindi: Boolean
        get() = text.any { it in '\u0900'..'\u097F' }
}

class SpeechPacerController(
    private val context: Context,
    private val scope: CoroutineScope
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    private val _status = MutableStateFlow<PacerStatus>(PacerStatus.Idle)
    val status: StateFlow<PacerStatus> = _status.asStateFlow()

    private val _settings = MutableStateFlow(PacerSettings())
    val settings: StateFlow<PacerSettings> = _settings.asStateFlow()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _currentVoiceModel = MutableStateFlow<VoiceModel>(VoiceRegistry.models.first())
    val currentVoiceModel: StateFlow<VoiceModel> = _currentVoiceModel.asStateFlow()

    private var rawText: String = ""
    private var chunks: List<ChunkItem> = emptyList()

    private val _chunksFlow = MutableStateFlow<List<ChunkItem>>(emptyList())
    val chunksFlow: StateFlow<List<ChunkItem>> = _chunksFlow.asStateFlow()

    var currentChunkIndex = 0
        private set

    private val _currentChunkIndex = MutableStateFlow(0)
    val currentChunkIndexFlow: StateFlow<Int> = _currentChunkIndex.asStateFlow()

    private val _speakingCharRange = MutableStateFlow<Pair<Int, Int>?>(null)
    val speakingCharRange: StateFlow<Pair<Int, Int>?> = _speakingCharRange.asStateFlow()

    private val _speakingCharIndex = MutableStateFlow<Int>(-1)
    val speakingCharIndex: StateFlow<Int> = _speakingCharIndex.asStateFlow()

    private var highlightJob: Job? = null
    private var speechWatchdogJob: Job? = null
    private var simulatedSpeechJob: Job? = null
    private var currentRepeatIteration = 1
    private var loopJob: Job? = null
    private var isPaused = false
    private var dynamicExtraPauseMillis: Long = 0L
    private var pendingAutoPlay = false
    private var activeUtteranceId: String? = null

    init {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (_: Exception) {
            isTtsReady = true
            _isReady.value = true
        }

        // Safety fallback timer: Ensure app runs even if system TTS is delayed
        scope.launch(Dispatchers.Main) {
            delay(1500)
            if (!isTtsReady) {
                isTtsReady = true
                _isReady.value = true
                if (pendingAutoPlay) {
                    pendingAutoPlay = false
                    play()
                }
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.let { engine ->
                try {
                    val result = engine.setLanguage(Locale("hi", "IN"))
                    if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.setLanguage(Locale.getDefault())
                    }
                    engine.setSpeechRate(_settings.value.speechRate)
                    engine.setPitch(_settings.value.speechPitch)
                } catch (_: Exception) {}

                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}

                    override fun onDone(utteranceId: String?) {
                        onUtteranceDone(utteranceId)
                    }

                    override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                        _speakingCharRange.value = Pair(start, end)
                        _speakingCharIndex.value = end
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        onUtteranceDone(utteranceId)
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        onUtteranceDone(utteranceId)
                    }
                })
            }
        }
        isTtsReady = true
        _isReady.value = true
        applyVoiceModel(_currentVoiceModel.value)
        if (pendingAutoPlay) {
            pendingAutoPlay = false
            play()
        }
    }

    fun setVoiceModel(model: VoiceModel) {
        _currentVoiceModel.value = model
        _settings.update { it.copy(voiceModelId = model.id) }
        val isHindi = currentChunk()?.isHindi ?: false
        applyVoiceModel(model, isHindi)
    }

    /**
     * Accurately sets locale, pitch, and strictly matches FEMALE vs MALE voices.
     * Prevents female/male mixups by handling 'female' vs 'male' keyword properly.
     */
    fun applyVoiceModel(model: VoiceModel, forHindi: Boolean = false) {
        val engine = tts ?: return
        val currentStg = _settings.value

        val targetLocale = when {
            forHindi -> Locale("hi", "IN")
            currentStg.accentPreference == "hi_in" -> Locale("hi", "IN")
            currentStg.accentPreference == "en_in" -> Locale("en", "IN")
            currentStg.accentPreference == "en_gb" -> Locale("en", "GB")
            currentStg.accentPreference == "en_us" -> Locale("en", "US")
            else -> model.preferredLocale
        }

        try {
            val res = engine.setLanguage(targetLocale)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.getDefault())
            }
        } catch (_: Exception) {}

        // Exact Gender Matching (Fixes female/male substring bug)
        val isTargetFemale = model.gender.equals("Female", ignoreCase = true)

        try {
            val availableVoices = engine.voices
            if (!availableVoices.isNullOrEmpty()) {
                val matchingLocaleVoices = availableVoices.filter { v ->
                    v.locale.language.equals(targetLocale.language, ignoreCase = true)
                }
                val pool = if (matchingLocaleVoices.isNotEmpty()) matchingLocaleVoices else availableVoices.toList()

                if (pool.isNotEmpty()) {
                    val filteredByGender = pool.filter { v ->
                        val nameLower = v.name.lowercase()
                        val isVoiceFemale = nameLower.contains("female") || nameLower.contains("woman") ||
                                nameLower.contains("-f-") || nameLower.contains("_f_") || nameLower.contains("f0")

                        val isVoiceMale = (nameLower.contains("male") && !nameLower.contains("female")) ||
                                nameLower.contains("man") || nameLower.contains("-m-") || nameLower.contains("_m_") || nameLower.contains("m0")

                        if (isTargetFemale) isVoiceFemale else isVoiceMale
                    }

                    val finalPool = if (filteredByGender.isNotEmpty()) filteredByGender else pool
                    val chosen = finalPool.toList()[Math.abs(model.id.hashCode()) % finalPool.size]
                    engine.voice = chosen
                }
            }
        } catch (_: Exception) {}

        // Voice pitch keeps the full range from deep to high voices.
        val basePitch = if (isTargetFemale) {
            model.pitch.coerceAtLeast(1.25f)
        } else {
            model.pitch.coerceIn(0.55f, 1.45f)
        }

        val effectivePitch = (basePitch * currentStg.speechPitch).coerceIn(0.5f, 2.0f)
        val effectiveRate = (model.speedModifier * currentStg.speechRate).coerceIn(0.5f, 2.5f)
        try {
            engine.setPitch(effectivePitch)
            engine.setSpeechRate(effectiveRate)
        } catch (_: Exception) {}
    }

    fun previewVoice(model: VoiceModel) {
        tts?.let { engine ->
            val isHindi = model.preferredLocale.language == "hi"
            applyVoiceModel(model, isHindi)
            val utteranceId = "preview_${System.currentTimeMillis()}"
            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            }
            val textToSpeak = formatTextForSpeaking(
                text = model.sampleText,
                isHindi = isHindi,
                saySymbols = _settings.value.saySymbols
            )
            try {
                engine.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
            } catch (_: Exception) {}
        }
    }

    fun speakText(text: String) {
        tts?.let { engine ->
            val isHindi = text.any { it in '\u0900'..'\u097F' }
            applyVoiceModel(_currentVoiceModel.value, isHindi)
            val utteranceId = "speak_${System.currentTimeMillis()}"
            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            }
            try {
                engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
            } catch (_: Exception) {}
        }
    }

    private val abbreviations = setOf(
        "mr.", "mrs.", "ms.", "dr.", "prof.", "sr.", "jr.", "st.", "gen.", "col.", "capt.",
        "lt.", "etc.", "e.g.", "i.e.", "vs.", "approx.", "no.", "dept.", "fig.", "min.",
        "sec.", "jan.", "feb.", "mar.", "apr.", "jun.", "jul.", "aug.", "sep.", "sept.",
        "oct.", "nov.", "dec.", "a.m.", "p.m.", "co.", "inc.", "ltd.", "corp.", "govt.",
        "rs.", "shri.", "smt.", "km.", "k.m.", "cm.", "c.m.", "kg.", "k.g.", "mm.",
        "कि.मी.", "से.मी.", "कि.ग्रा.", "डॉ.", "पं.", "श्री.", "श्रीमती.", "क्र.", "नं."
    )

    private fun hasRealFullStop(text: String): Boolean {
        if (text.contains("।") || text.contains("॥") || text.contains("?") || text.contains("!")) {
            return true
        }
        if (!text.contains(".")) return false
        var cleaned = text
        cleaned = cleaned.replace(Regex("\\d+\\.\\d+"), "")
        cleaned = cleaned.replace(Regex("(?i)\\b(?:[a-z]\\.[a-z]\\.(?:[a-z]\\.)?|dr\\.|mr\\.|mrs\\.|ms\\.|prof\\.|no\\.|vs\\.|km\\.|cm\\.|kg\\.|etc\\.|e\\.g\\.|i\\.e\\.|a\\.m\\.|p\\.m\\.|कि\\.मी\\.|से\\.मी\\.|कि\\.ग्रा\\.|डॉ\\.|पं\\.|श्री\\.|क्र\\.)"), "")
        cleaned = cleaned.replace(Regex("(?<=^|\\s)(?:\\d+|[०-९]+)\\.(?=\\s|$)"), "")
        return cleaned.contains(Regex("\\.(?:\\s|$|\"|'|\\))"))
    }

    private fun isSentenceTerminator(token: String): Boolean {
        if (token.contains("।") || token.contains("॥") || token.contains("?") || token.contains("!")) {
            return true
        }
        val cleanToken = token.trimEnd('"', '\'', ')', ']', '}')
        if (cleanToken.endsWith(".")) {
            val lower = cleanToken.lowercase().trim()
            if (abbreviations.contains(lower)) return false
            if (lower.matches(Regex("^[a-z]\\.[a-z]\\.?$"))) return false
            if (lower.length == 2 && lower[0].isLetter()) return false
            if (cleanToken.matches(Regex(".*\\d+\\.\\d+.*"))) return false
            return true
        }
        return false
    }

    /**
     * Detects paragraph headings, headings, points, bullets, and numbers.
     * Feature:
     * 1. Line change followed by "number. " Text and then : or :- -> PARAGRAPH HEADING
     * 2. Any group of words containing : or :- -> PARAGRAPH HEADING
     */
    private fun detectStructure(line: String, isHindi: Boolean): Triple<StructureKind, String, String>? {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return null

        // 1. "number. " Text followed by : or :- -> PARAGRAPH HEADING
        // E.g.: "1. प्रस्तावना :", "2. कारण :-", "1. Introduction :-"
        val numberHeadingRegex = Regex("^(?:\\d+|[०-९]+|[a-zA-Z]|[ivxlcdmIVXLCDM]+)[.\\-\\)]\\s*(.+?)\\s*(?::-|:)\\s*$")
        if (numberHeadingRegex.matches(trimmed)) {
            val label = "PARAGRAPH HEADING"
            val announcement = if (isHindi) "पैराग्राफ शीर्षक" else "Paragraph heading"
            return Triple(StructureKind.HEADING, label, announcement)
        }

        // 2. Line change followed by group of words containing (:) or (:-) -> PARAGRAPH HEADING
        if (trimmed.contains(":-") || (trimmed.contains(":") && !trimmed.contains("http", ignoreCase = true) && !trimmed.contains("pause", ignoreCase = true))) {
            // Check if the colon is in a heading format: e.g. "Important Instructions:" or "विषय:-" or first words end with :
            val colonIdx = if (trimmed.contains(":-")) trimmed.indexOf(":-") else trimmed.indexOf(":")
            if (colonIdx in 2..60) {
                val label = "PARAGRAPH HEADING"
                val announcement = if (isHindi) "पैराग्राफ शीर्षक" else "Paragraph heading"
                return Triple(StructureKind.HEADING, label, announcement)
            }
        }

        // 2. Explicit heading keywords
        if (trimmed.startsWith("#") ||
            trimmed.startsWith("heading:", ignoreCase = true) ||
            trimmed.startsWith("heading -", ignoreCase = true) ||
            trimmed.startsWith("शीर्षक:", ignoreCase = true) ||
            trimmed.startsWith("शीर्षक -", ignoreCase = true) ||
            trimmed.startsWith("chapter", ignoreCase = true) ||
            trimmed.startsWith("अध्याय", ignoreCase = true)
        ) {
            val label = "PARAGRAPH HEADING"
            val announcement = if (isHindi) "पैराग्राफ शीर्षक" else "Paragraph heading"
            return Triple(StructureKind.HEADING, label, announcement)
        }

        // Short title line ending without period
        if (trimmed.length in 3..40 && !trimmed.endsWith(".") && !trimmed.endsWith("।") && trimmed.all { it.isUpperCase() || it.isWhitespace() || it in '0'..'9' }) {
            val label = "PARAGRAPH HEADING"
            val announcement = if (isHindi) "पैराग्राफ शीर्षक" else "Paragraph heading"
            return Triple(StructureKind.HEADING, label, announcement)
        }

        // 3. Point / Poi
        val pointRegex = Regex("^(?:poi|point|पॉइंट|बिंदु)\\s*([0-9a-zA-Z०-९]+)?[:.-]?", RegexOption.IGNORE_CASE)
        val pointMatch = pointRegex.find(trimmed)
        if (pointMatch != null) {
            val num = pointMatch.groupValues.getOrNull(1)?.trim() ?: ""
            val label = if (num.isNotBlank()) "POINT $num" else "POINT"
            val announcement = if (isHindi) {
                if (num.isNotBlank()) "पॉइंट $num" else "पॉइंट"
            } else {
                if (num.isNotBlank()) "Point $num" else "Point"
            }
            return Triple(StructureKind.POINT, label, announcement)
        }

        // 4. Bullet point
        val bulletRegex = Regex("^[•\\-*⁃▪▸–]\\s+")
        if (bulletRegex.containsMatchIn(trimmed)) {
            val label = "BULLET"
            val announcement = if (isHindi) "बुलेट पॉइंट" else "Bullet point"
            return Triple(StructureKind.BULLET, label, announcement)
        }

        // 5. Question Detection (e.g. "1. Question", "(1) Question", "प्रश्न 1:", "Q.1")
        val questionRegex = Regex("^(?:\\(?(\\d+|[०-९]+)\\)?[.\\-\\)]|प्रश्न\\s*(\\d+|[०-९]+)?[:.-]?|Q(?:uestion)?\\s*(\\d+|[०-९]+)?[:.-]?)\\s*(.+)$", RegexOption.IGNORE_CASE)
        val qMatch = questionRegex.find(trimmed)
        if (qMatch != null && (trimmed.contains("?") || trimmed.startsWith("प्रश्न", ignoreCase = true) || trimmed.startsWith("q", ignoreCase = true) || trimmed.length > 7)) {
            val qNum = (qMatch.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() }
                ?: qMatch.groupValues.getOrNull(2)?.takeIf { it.isNotBlank() }
                ?: qMatch.groupValues.getOrNull(3) ?: "").trim()
            val label = if (qNum.isNotBlank()) "QUESTION $qNum" else "QUESTION"
            val announcement = if (isHindi) {
                if (qNum.isNotBlank()) "प्रश्न $qNum" else "प्रश्न"
            } else {
                if (qNum.isNotBlank()) "Question $qNum" else "Question"
            }
            return Triple(StructureKind.QUESTION, label, announcement)
        }

        // 6. Optional Question Option (A., B., C., D. / a., b., c., d. / (A) (B) (C) (D) / (1) (2) (3) (4) / 1. 2. 3. 4. / अबसद / (अ) (ब) (स) (द) / अ., ब., स., द.)
        val optionRegex = Regex("^(?:\\(?([A-Da-d]|[1-4]|[१-४]|[अबसदकखगघ])\\)|([A-Da-d]|[1-4]|[१-४]|[अबसदकखगघ])[.\\-)\\]])(?:\\s+|(?=[^\\s]))")
        val optionMatch = optionRegex.find(trimmed)
        if (optionMatch != null) {
            val optRaw = optionMatch.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() }
                ?: optionMatch.groupValues.getOrNull(2) ?: ""
            val opt = if (optRaw.any { it in 'a'..'z' || it in 'A'..'Z' }) optRaw.uppercase() else optRaw
            val label = "OPTION $opt"
            val announcement = if (isHindi) "विकल्प $opt" else "Option $opt"
            return Triple(StructureKind.OPTION, label, announcement)
        }

        // 7. General Numbering (e.g. "1.text", "2.text", "(1)", "1.")
        val numberRegex = Regex("^(?:\\(?([0-9]+|[०-९]+|[a-zA-Z]|[ivxlcdmIVXLCDM]+)\\)|([0-9]+|[०-९]+|[a-zA-Z]|[ivxlcdmIVXLCDM]+)[.\\-\\]])(?:\\s+|(?=[^0-9०-९\\s]))")
        val numberMatch = numberRegex.find(trimmed)
        if (numberMatch != null) {
            val num = (numberMatch.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() }
                ?: numberMatch.groupValues.getOrNull(2) ?: "").trim()
            val label = if (num.isNotBlank()) "NUMBER $num" else "NUMBER"
            val announcement = if (isHindi) {
                if (num.isNotBlank()) "नंबर $num" else "नंबर"
            } else {
                if (num.isNotBlank()) "Number $num" else "Number"
            }
            return Triple(StructureKind.NUMBERING, label, announcement)
        }

        return null
    }

    fun loadText(
        text: String,
        newChunkSize: Int = _settings.value.chunkSize,
        newMinAlphabetsPerChunk: Int = _settings.value.minAlphabetsPerChunk,
        newReadTillFullStop: Boolean = _settings.value.readTillFullStop,
        newAnnounceStructure: Boolean = _settings.value.announceStructure,
        newAccentPreference: String = _settings.value.accentPreference,
        newSmoothContinuousReading: Boolean = _settings.value.smoothContinuousReading,
        newPauseSeconds: Float = _settings.value.pauseSeconds,
        newFullStopPauseSeconds: Float = _settings.value.fullStopPauseSeconds,
        newCommaPauseSeconds: Float = _settings.value.commaPauseSeconds,
        newBracketPauseSeconds: Float = _settings.value.bracketPauseSeconds,
        newLineBreakPauseSeconds: Float = _settings.value.lineBreakPauseSeconds,
        newSpeechRate: Float = _settings.value.speechRate,
        newSpeechPitch: Float = _settings.value.speechPitch,
        newVoiceModelId: String = _settings.value.voiceModelId,
        newRepeatCount: Int = _settings.value.repeatPerChunk,
        newSaySymbols: Boolean = _settings.value.saySymbols,
        newSayParagraphChange: Boolean = _settings.value.sayParagraphChange,
        newSplitOnSymbols: Boolean = _settings.value.splitOnSymbols,
        newWordDelaySeconds: Float = _settings.value.wordDelaySeconds,
        newInChunkPunctuationPauseSeconds: Float = _settings.value.inChunkPunctuationPauseSeconds,
        newPreSpeechChime: Boolean = _settings.value.preSpeechChime,
        newGrammarAwareProsody: Boolean = _settings.value.grammarAwareProsody,
        newKeepScreenAwake: Boolean = _settings.value.keepScreenAwake,
        startWordIndex: Int = 0
    ) {
        stop()
        this.rawText = text

        val model = VoiceRegistry.getById(newVoiceModelId)
        _currentVoiceModel.value = model

        _settings.value = PacerSettings(
            chunkSize = newChunkSize.coerceIn(1, 15),
            minAlphabetsPerChunk = newMinAlphabetsPerChunk.coerceIn(0, 80),
            readTillFullStop = newReadTillFullStop,
            announceStructure = newAnnounceStructure,
            accentPreference = newAccentPreference,
            smoothContinuousReading = newSmoothContinuousReading,
            pauseSeconds = newPauseSeconds.coerceIn(0.5f, 30.0f),
            fullStopPauseSeconds = newFullStopPauseSeconds.coerceIn(0.0f, 15.0f),
            commaPauseSeconds = newCommaPauseSeconds.coerceIn(0.0f, 10.0f),
            bracketPauseSeconds = newBracketPauseSeconds.coerceIn(0.0f, 10.0f),
            lineBreakPauseSeconds = newLineBreakPauseSeconds.coerceIn(0.0f, 10.0f),
            speechRate = newSpeechRate.coerceIn(0.5f, 2.5f),
            speechPitch = newSpeechPitch.coerceIn(0.7f, 1.5f),
            repeatPerChunk = newRepeatCount.coerceIn(1, 3),
            saySymbols = newSaySymbols,
            sayParagraphChange = newSayParagraphChange,
            splitOnSymbols = newSplitOnSymbols,
            wordDelaySeconds = newWordDelaySeconds.coerceIn(0.0f, 3.0f),
            inChunkPunctuationPauseSeconds = newInChunkPunctuationPauseSeconds.coerceIn(0.0f, 3.0f),
            preSpeechChime = newPreSpeechChime,
            grammarAwareProsody = newGrammarAwareProsody,
            keepScreenAwake = newKeepScreenAwake,
            voiceModelId = model.id
        )

        applyVoiceModel(model)
        rebuildChunks()

        currentChunkIndex = 0
        if (startWordIndex > 0) {
            val foundIdx = chunks.indexOfFirst { it.startWordIndex + it.words.size > startWordIndex }
            if (foundIdx >= 0) {
                currentChunkIndex = foundIdx
            }
        }
        _currentChunkIndex.value = currentChunkIndex
        _status.value = PacerStatus.Idle
    }

    private fun rebuildChunks() {
        if (rawText.isBlank()) {
            chunks = emptyList()
            _chunksFlow.value = emptyList()
            return
        }

        val commandRegex = Regex("\\[(pause|stop|wait|विराम)\\s*(\\d+(?:\\.\\d+)?)\\s*(?:s|sec|सेकंड)?\\]", RegexOption.IGNORE_CASE)

        // Preprocess rawText to format 1.text, 2.text and separate options on same line (e.g. A.pachchis b. Sat)
        var preprocessed = rawText
        // Fix 1.text, 2.text -> 1. text, 2. text
        preprocessed = preprocessed.replace(Regex("(?<=^|\\s)([0-9]+|[०-९]+)\\.(?=[^0-9०-९\\s])"), "$1. ")
        // Fix A.text, b.text, अ.text -> A. text, b. text, अ. text
        preprocessed = preprocessed.replace(Regex("(?<=^|\\s)([A-Da-d]|[1-4]|[१-४]|[अबसदकखगघ])\\.(?=[^\\s])"), "$1. ")
        // Separate multiple options on same line: e.g. "A. pachchis b. Sat C. aath D. Panch", "(A) (B) (C) (D)", "1. 2. 3. 4."
        preprocessed = preprocessed.replace(Regex("(?<=\\S)[ \\t]+(?=(?:[A-Da-d]|[1-4]|[१-४]|[अबसदकखगघ])[.\\-)\\]])"), "\n")
        preprocessed = preprocessed.replace(Regex("(?<=\\S)[ \\t]+(?=\\(([A-Da-d]|[1-4]|[१-४]|[अबसदकखगघ])\\))"), "\n")
        preprocessed = preprocessed.replace(Regex("(?<=\\S)[ \\t]+(?=[A-D][ \\t]+[A-Za-z0-9])"), "\n")

        val rawLines = preprocessed.split("\n")

        data class TokenInfo(
            val token: String,
            val isEndOfLine: Boolean,
            val isParagraphBreak: Boolean,
            val structureKind: StructureKind,
            val structureLabel: String,
            val structureAnnouncement: String,
            val forced: Emotion? = null
        )

        val splitSymbols = _settings.value.splitOnSymbols

        // Preserves short forms (k.m., dr., mr., no., vs., कि.मी.), numbering (1., 2.), apostrophes, numbers, decimals
        fun tokenizeSegment(segment: String): List<String> {
            if (segment.isBlank()) return emptyList()

            var processed = segment

            if (splitSymbols) {
                // 1. Protect multi-letter and common abbreviations
                val abbrevRegex = Regex("(?i)\\b([a-z]\\.[a-z]\\.(?:[a-z]\\.)?|dr\\.|mr\\.|mrs\\.|ms\\.|prof\\.|no\\.|vs\\.|km\\.|cm\\.|kg\\.|etc\\.|e\\.g\\.|i\\.e\\.|a\\.m\\.|p\\.m\\.|कि\\.मी\\.|से\\.मी\\.|कि\\.ग्रा\\.|डॉ\\.|पं\\.|श्री\\.|श्रीमती\\.|क्र\\.|नं\\.)")
                val abbrevs = mutableListOf<String>()
                processed = abbrevRegex.replace(processed) { match ->
                    val placeholder = "___ABBR_${abbrevs.size}___"
                    abbrevs.add(match.value)
                    placeholder
                }

                // 2. Protect numbering like 1. or 2. followed by text
                val numberingRegex = Regex("(?<=^|\\s)(\\d+|[०-९]+)\\.(?=\\s+[^0-9०-९\\s])")
                val numberings = mutableListOf<String>()
                processed = numberingRegex.replace(processed) { match ->
                    val placeholder = "___NUM_${numberings.size}___"
                    numberings.add(match.value)
                    placeholder
                }

                // Do NOT split apostrophe inside words (e.g. name's, it's, don't)
                // Do NOT split commas inside numbers (e.g. 1,35,191)
                // Do NOT split dot inside decimal numbers (e.g. 4.11)
                processed = processed
                    .replace(Regex("(?<!\\d),(?!\\d)"), " , ")
                    .replace(Regex("(?<!\\d)\\.(?!\\d)"), " . ")
                    .replace(Regex("([+/*=\\\\—_~|])"), " $1 ")

                // Restore protected abbreviations and numbering
                abbrevs.forEachIndexed { idx, orig ->
                    processed = processed.replace("___ABBR_${idx}___", orig)
                }
                numberings.forEachIndexed { idx, orig ->
                    processed = processed.replace("___NUM_${idx}___", orig)
                }
            }

            return processed.split(Regex("\\s+")).filter { it.isNotBlank() }
        }

        val allTokens = mutableListOf<TokenInfo>()
        var activeTag: Emotion? = null

        for (lineIdx in rawLines.indices) {
            val (pieces, tagAfter) = EmotionDetector.splitTags(rawLines[lineIdx], activeTag)
            activeTag = tagAfter
            val line = pieces.joinToString(" ") { it.first }
            val isLastLine = lineIdx == rawLines.size - 1
            val nextLineIsBlank = (lineIdx < rawLines.size - 1) && rawLines[lineIdx + 1].isBlank()

            val isHindiLine = line.any { it in '\u0900'..'\u097F' }
            val lineStructure = detectStructure(line, isHindiLine)

            val lineTokens = mutableListOf<String>()
            val lineForced = mutableListOf<Emotion?>()
            for ((piece, forced) in pieces) {
                val before = lineTokens.size
                var lastIdx = 0
                for (match in commandRegex.findAll(piece)) {
                    lineTokens.addAll(tokenizeSegment(piece.substring(lastIdx, match.range.first).trim()))
                    lineTokens.add(match.value)
                    lastIdx = match.range.last + 1
                }
                lineTokens.addAll(tokenizeSegment(piece.substring(lastIdx).trim()))
                repeat(lineTokens.size - before) { lineForced.add(forced) }
            }

            for (tIdx in lineTokens.indices) {
                val isEndOfLine = !isLastLine && (tIdx == lineTokens.size - 1)
                val isParagraphBreak = isEndOfLine && nextLineIsBlank
                val isFirstToken = tIdx == 0
                val (sKind, sLabel, sAnnounce) = if (isFirstToken && lineStructure != null) {
                    Triple(lineStructure.first, lineStructure.second, lineStructure.third)
                } else {
                    Triple(StructureKind.NONE, "", "")
                }

                allTokens.add(
                    TokenInfo(
                        token = lineTokens[tIdx],
                        isEndOfLine = isEndOfLine,
                        isParagraphBreak = isParagraphBreak,
                        structureKind = sKind,
                        structureLabel = sLabel,
                        structureAnnouncement = sAnnounce,
                        forced = lineForced[tIdx]
                    )
                )
            }
        }

        val emotions = EmotionDetector.assign(
            allTokens.map { it.token }, allTokens.map { it.forced }, allTokens.map { it.isEndOfLine }
        )
        val resultChunks = mutableListOf<ChunkItem>()
        var chunkIndex = 0
        var wordTracker = 0
        var i = 0

        val minAlphabets = _settings.value.minAlphabetsPerChunk
        val wordsTarget = _settings.value.chunkSize
        val isSentenceMode = _settings.value.readTillFullStop

        while (i < allTokens.size) {
            val tokenInfo = allTokens[i]
            val token = tokenInfo.token

            val commandMatch = commandRegex.matchEntire(token)
            if (commandMatch != null) {
                val secStr = commandMatch.groupValues[2]
                val sec = secStr.toFloatOrNull() ?: 3.0f
                resultChunks.add(
                    ChunkItem(
                        index = chunkIndex,
                        startWordIndex = wordTracker,
                        text = token,
                        words = listOf(token),
                        isCommand = true,
                        commandDurationSeconds = sec,
                        hasBracket = true,
                        hasLineBreak = tokenInfo.isEndOfLine,
                        isParagraphChange = tokenInfo.isParagraphBreak
                    )
                )
                chunkIndex++
                i++
                continue
            }

            val chunkEmotion = emotions[i]
            val chunkWords = mutableListOf<String>()
            var accumulatedChars = 0
            var endsWithLineBreak = false
            var isParagraphChange = false
            val chunkStructureKind = tokenInfo.structureKind
            val chunkStructureLabel = tokenInfo.structureLabel
            val chunkStructureAnnounce = tokenInfo.structureAnnouncement

            while (i < allTokens.size) {
                val currentTokInfo = allTokens[i]
                val currentTok = currentTokInfo.token

                if (commandRegex.matches(currentTok)) {
                    break
                }

                if (chunkWords.isNotEmpty() && currentTokInfo.structureKind != StructureKind.NONE) {
                    break
                }

                // A new emotion always starts a new chunk, so it can be spoken differently.
                if (chunkWords.isNotEmpty() && emotions[i] != chunkEmotion) {
                    break
                }

                chunkWords.add(currentTok)
                accumulatedChars += currentTok.length + (if (chunkWords.size > 1) 1 else 0)
                if (currentTokInfo.isEndOfLine) {
                    endsWithLineBreak = true
                }
                if (currentTokInfo.isParagraphBreak) {
                    isParagraphChange = true
                }
                i++

                if (isSentenceMode) {
                    val hasSentenceTerminator = isSentenceTerminator(currentTok)
                    val isExcessivelyLong = chunkWords.size >= 20 && (currentTok.contains(",") || currentTok.contains(";") || chunkWords.size >= 25)
                    if (hasSentenceTerminator || isExcessivelyLong) {
                        break
                    }
                    if (currentTokInfo.isParagraphBreak) {
                        break
                    }
                } else {
                    if (minAlphabets > 0) {
                        if (accumulatedChars >= minAlphabets) break
                    } else {
                        if (chunkWords.size >= wordsTarget) break
                    }

                    if (endsWithLineBreak) {
                        if (!_settings.value.smoothContinuousReading || isParagraphChange ||
                            currentTok.contains(".") || currentTok.contains("।")
                        ) {
                            break
                        }
                    }
                }
            }

            if (chunkWords.isNotEmpty()) {
                val textJoined = chunkWords.joinToString(" ")
                val hasFullStop = hasRealFullStop(textJoined)
                val hasComma = textJoined.contains(",") || textJoined.contains(";")
                val hasBracket = textJoined.contains("(") || textJoined.contains(")") ||
                        textJoined.contains("[") || textJoined.contains("]")

                resultChunks.add(
                    ChunkItem(
                        index = chunkIndex,
                        startWordIndex = wordTracker,
                        text = textJoined,
                        words = chunkWords,
                        isCommand = false,
                        hasFullStop = hasFullStop,
                        hasComma = hasComma,
                        hasBracket = hasBracket,
                        hasLineBreak = endsWithLineBreak,
                        isParagraphChange = isParagraphChange || (hasFullStop && endsWithLineBreak),
                        structureKind = chunkStructureKind,
                        structureLabel = chunkStructureLabel,
                        structureAnnouncement = chunkStructureAnnounce,
                        charCount = textJoined.length,
                        emotion = chunkEmotion
                    )
                )
                wordTracker += chunkWords.size
                chunkIndex++
            }
        }

        chunks = resultChunks
        _chunksFlow.value = resultChunks
    }

    fun updateSettings(transform: (PacerSettings) -> PacerSettings) {
        val oldWordIndex = getCurrentWordIndex()
        val oldSettings = _settings.value
        val newSettings = transform(oldSettings)
        _settings.value = newSettings

        if (oldSettings.chunkSize != newSettings.chunkSize ||
            oldSettings.minAlphabetsPerChunk != newSettings.minAlphabetsPerChunk ||
            oldSettings.splitOnSymbols != newSettings.splitOnSymbols ||
            oldSettings.readTillFullStop != newSettings.readTillFullStop ||
            oldSettings.announceStructure != newSettings.announceStructure ||
            oldSettings.smoothContinuousReading != newSettings.smoothContinuousReading
        ) {
            rebuildChunks()
            val foundIdx = chunks.indexOfFirst { it.startWordIndex + it.words.size > oldWordIndex }
            currentChunkIndex = if (foundIdx >= 0) foundIdx else 0
            _currentChunkIndex.value = currentChunkIndex
        }

        if (oldSettings.speechRate != newSettings.speechRate ||
            oldSettings.speechPitch != newSettings.speechPitch ||
            oldSettings.accentPreference != newSettings.accentPreference
        ) {
            applyVoiceModel(_currentVoiceModel.value)
        }

        if (_status.value is PacerStatus.PausedByUser) {
            val chunk = currentChunk()
            _status.value = PacerStatus.PausedByUser(currentChunkIndex, chunk?.text ?: "")
        }
    }

    fun currentChunk(): ChunkItem? = chunks.getOrNull(currentChunkIndex)

    fun previousChunk(): ChunkItem? = if (currentChunkIndex > 0) chunks.getOrNull(currentChunkIndex - 1) else null

    fun peekNextChunk(): ChunkItem? = if (currentChunkIndex < chunks.size - 1) chunks.getOrNull(currentChunkIndex + 1) else null

    fun addExtraPauseSeconds(seconds: Float) {
        dynamicExtraPauseMillis += (seconds * 1000).toLong()
    }

    fun getAllChunks(): List<ChunkItem> = chunks

    fun getCurrentWordIndex(): Int = currentChunk()?.startWordIndex ?: 0

    fun play() {
        if (chunks.isEmpty()) {
            rebuildChunks()
            if (chunks.isEmpty()) return
        }
        isPaused = false
        pendingAutoPlay = false
        if (currentChunkIndex >= chunks.size) {
            currentChunkIndex = 0
            _currentChunkIndex.value = 0
        }
        currentRepeatIteration = 1
        processCurrentChunk()
    }

    fun pause() {
        isPaused = true
        pendingAutoPlay = false
        activeUtteranceId = null
        loopJob?.cancel()
        highlightJob?.cancel()
        speechWatchdogJob?.cancel()
        simulatedSpeechJob?.cancel()
        try { tts?.stop() } catch (_: Exception) {}
        val chunk = currentChunk()
        _status.value = PacerStatus.PausedByUser(currentChunkIndex, chunk?.text ?: "")
    }

    fun resume() {
        if (chunks.isEmpty()) {
            rebuildChunks()
            if (chunks.isEmpty()) return
        }
        isPaused = false
        currentRepeatIteration = 1
        processCurrentChunk()
    }

    fun togglePlayPause() {
        when (_status.value) {
            is PacerStatus.Speaking, is PacerStatus.Pausing -> pause()
            is PacerStatus.PausedByUser -> resume()
            is PacerStatus.Idle, is PacerStatus.Completed -> play()
        }
    }

    fun stop() {
        isPaused = true
        pendingAutoPlay = false
        activeUtteranceId = null
        loopJob?.cancel()
        highlightJob?.cancel()
        speechWatchdogJob?.cancel()
        simulatedSpeechJob?.cancel()
        _speakingCharRange.value = null
        _speakingCharIndex.value = -1
        try { tts?.stop() } catch (_: Exception) {}
        currentRepeatIteration = 1
        _status.value = PacerStatus.Idle
    }

    fun nextChunk() {
        if (currentChunkIndex < chunks.size - 1) {
            jumpToChunk(currentChunkIndex + 1)
        }
    }

    fun prevChunk() {
        if (currentChunkIndex > 0) {
            jumpToChunk(currentChunkIndex - 1)
        }
    }

    fun repeatCurrentChunk() {
        jumpToChunk(currentChunkIndex)
    }

    fun jumpToChunk(index: Int) {
        if (index in chunks.indices) {
            val wasPlaying = _status.value is PacerStatus.Speaking || _status.value is PacerStatus.Pausing
            isPaused = true
            activeUtteranceId = null
            loopJob?.cancel()
            highlightJob?.cancel()
            speechWatchdogJob?.cancel()
            simulatedSpeechJob?.cancel()
            _speakingCharRange.value = null
            _speakingCharIndex.value = -1
            try { tts?.stop() } catch (_: Exception) {}
            currentChunkIndex = index
            _currentChunkIndex.value = index
            currentRepeatIteration = 1
            if (wasPlaying) {
                isPaused = false
                processCurrentChunk()
            } else {
                val chunk = currentChunk()
                _status.value = PacerStatus.PausedByUser(currentChunkIndex, chunk?.text ?: "")
            }
        }
    }

    private fun processCurrentChunk() {
        val chunk = currentChunk()
        if (chunk == null) {
            _status.value = PacerStatus.Completed
            return
        }

        if (chunk.isCommand) {
            startPauseCountdown(
                durationSec = chunk.commandDurationSeconds,
                reason = "Command [pause ${chunk.commandDurationSeconds}s]",
                isCommand = true
            )
            return
        }

        speakCurrentChunk()
    }

    private fun speakCurrentChunk() {
        val chunk = currentChunk() ?: return
        val model = _currentVoiceModel.value
        val isHindi = chunk.isHindi
        val currentSettings = _settings.value

        applyVoiceModel(model, isHindi)

        var finalPitch = (model.pitch * currentSettings.speechPitch).coerceIn(0.5f, 2.0f)
        var finalRate = (model.speedModifier * currentSettings.speechRate).coerceIn(0.5f, 2.5f)

        if (currentSettings.grammarAwareProsody) {
            val isQuestion = chunk.text.contains("?") || chunk.words.any {
                it.equals("what", true) || it.equals("why", true) || it.equals("how", true) ||
                        it.equals("where", true) || it.equals("when", true) || it.equals("who", true) ||
                        it.equals("क्या", true) || it.equals("क्यों", true) || it.equals("कैसे", true) ||
                        it.equals("कब", true) || it.equals("कहाँ", true) || it.equals("किसने", true)
            }
            val isExclamation = chunk.text.contains("!")
            val isSentenceEnd = chunk.hasFullStop

            if (isQuestion) {
                finalPitch = (finalPitch * 1.10f).coerceIn(0.5f, 2.0f)
                finalRate = (finalRate * 0.94f).coerceIn(0.5f, 2.5f)
            } else if (isExclamation) {
                finalPitch = (finalPitch * 1.08f).coerceIn(0.5f, 2.0f)
                finalRate = (finalRate * 1.04f).coerceIn(0.5f, 2.5f)
            } else if (isSentenceEnd) {
                finalPitch = (finalPitch * 0.95f).coerceIn(0.5f, 2.0f)
            }
        }

        finalPitch = (finalPitch * chunk.emotion.pitch).coerceIn(0.5f, 2.0f)
        finalRate = (finalRate * chunk.emotion.rate).coerceIn(0.5f, 2.5f)

        try {
            tts?.setPitch(finalPitch)
            tts?.setSpeechRate(finalRate)
        } catch (_: Exception) {}

        _status.value = PacerStatus.Speaking(
            chunkIndex = currentChunkIndex,
            text = chunk.text,
            repeatIteration = currentRepeatIteration,
            voiceName = model.name,
            isHindi = isHindi,
            emotion = chunk.emotion
        )

        // Reset and launch character/letter highlighter
        highlightJob?.cancel()
        _speakingCharRange.value = null
        _speakingCharIndex.value = 0
        val textLength = chunk.text.length

        val utteranceId = "chunk_${currentChunkIndex}_${currentRepeatIteration}_${System.currentTimeMillis()}"
        activeUtteranceId = utteranceId

        val finalParams = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, chunk.emotion.volume)
        }

        val shouldAnnounceParagraph = chunk.isParagraphChange && currentSettings.sayParagraphChange
        val inLinePause = currentSettings.inChunkPunctuationPauseSeconds

        // Accurate formatting: Handles "name's", "1,35,191", "4.11", and language-specific symbol pronunciations!
        var rawTextToSpeak = formatTextForSpeaking(
            text = chunk.text,
            isHindi = isHindi,
            saySymbols = currentSettings.saySymbols
        )

        if (currentSettings.announceStructure && chunk.structureAnnouncement.isNotBlank()) {
            val announcement = chunk.structureAnnouncement
            val prefix = if (isHindi) "$announcement। " else "$announcement. "
            if (!rawTextToSpeak.startsWith(announcement, ignoreCase = true)) {
                rawTextToSpeak = prefix + rawTextToSpeak
            }
        }

        val effectiveSpeed = finalRate.coerceIn(0.5f, 2.5f)
        val estimatedSpeakingMs = ((rawTextToSpeak.length * 85L) / effectiveSpeed).toLong().coerceIn(600L, 12000L)

        // Letter highlight progression
        if (textLength > 0) {
            highlightJob = scope.launch(Dispatchers.Main) {
                val stepMs = (estimatedSpeakingMs / textLength).coerceAtLeast(15L)
                var currIdx = 0
                while (currIdx <= textLength && _status.value is PacerStatus.Speaking) {
                    _speakingCharIndex.value = currIdx
                    delay(stepMs)
                    currIdx++
                }
            }
        }

        // Check if TTS engine is operational
        var ttsCallSucceeded = false
        if (tts != null) {
            try {
                val isAbsoluteFinal = !shouldAnnounceParagraph
                val p = if (isAbsoluteFinal) finalParams else Bundle().apply {
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, chunk.emotion.volume)
                }
                val uId = if (isAbsoluteFinal) utteranceId else null
                val speakRes = tts?.speak(rawTextToSpeak, TextToSpeech.QUEUE_FLUSH, p, uId)
                if (speakRes == TextToSpeech.SUCCESS) {
                    ttsCallSucceeded = true
                }
            } catch (_: Exception) {}
        }

        if (shouldAnnounceParagraph && ttsCallSucceeded) {
            try {
                tts?.playSilentUtterance(300L, TextToSpeech.QUEUE_ADD, null)
                val announcement = if (isHindi) "पैराग्राफ चेंज" else "Paragraph change"
                tts?.speak(announcement, TextToSpeech.QUEUE_ADD, finalParams, utteranceId)
            } catch (_: Exception) {}
        }

        // Fail-safe simulation runner
        simulatedSpeechJob?.cancel()
        simulatedSpeechJob = scope.launch(Dispatchers.Main) {
            val extraWait = if (inLinePause > 0f) (inLinePause * 1000).toLong() else 0L
            val totalSpeechDuration = estimatedSpeakingMs + extraWait + (if (shouldAnnounceParagraph) 1000L else 0L)
            delay(totalSpeechDuration)
            if (_status.value is PacerStatus.Speaking && activeUtteranceId == utteranceId) {
                onUtteranceDone(utteranceId)
            }
        }

        // Safety Watchdog
        speechWatchdogJob?.cancel()
        speechWatchdogJob = scope.launch(Dispatchers.Main) {
            val maxTimeout = (estimatedSpeakingMs * 2).coerceIn(4000L, 30000L)
            delay(maxTimeout)
            if (_status.value is PacerStatus.Speaking && activeUtteranceId == utteranceId) {
                onUtteranceDone(utteranceId)
            }
        }
    }

    /**
     * Formats text for TTS pronunciation:
     * 1. Preserves possessives like "name's", "it's", "don't" so TTS pronounces naturally.
     * 2. Formats Indian & Western numbers like "1,35,191" -> removes commas so TTS speaks proper number.
     * 3. Formats decimal numbers like "4.11" -> says "point" in English or "दशमलव" in Hindi (never "full stop").
     * 4. Converts symbols accurately based on whether the language is Hindi or English.
     */
    private fun formatTextForSpeaking(text: String, isHindi: Boolean, saySymbols: Boolean): String {
        var result = text

        // 1. Remove commas inside numbers (e.g. 1,35,191 -> 135191) so TTS reads the full number without saying "comma"
        result = result.replace(Regex("(?<=\\d),(?=\\d)"), "")

        // 2. Format decimal numbers like 4.11 -> "4 point 11" in English, "4 दशमलव 11" in Hindi
        val decimalWord = if (isHindi) " दशमलव " else " point "
        result = result.replace(Regex("(?<=\\d)\\.(?=\\d)"), decimalWord)

        // 3. Format ranges like "40-50", "10-20", "४०-५०" -> "40 से 50" / "40 to 50"
        val rangeWord = if (isHindi) "$1 से $2" else "$1 to $2"
        result = result.replace(Regex("(\\d+|[०-९]+)\\s*[-—–]\\s*(\\d+|[०-९]+)"), rangeWord)

        // 4. Format question headers (e.g. "प्रश्न 1:", "Q.1", "Question 1:")
        result = result.replace(Regex("(?i)(?<=^|\\s)(?:प्रश्न|प्र\\.)\\s*(\\d+|[०-९]+)?\\s*[:.-]?")) { match ->
            val qNum = match.groupValues.getOrNull(1)?.trim() ?: ""
            if (qNum.isNotEmpty()) "प्रश्न $qNum : " else "प्रश्न : "
        }
        result = result.replace(Regex("(?i)(?<=^|\\s)(?:Q(?:uestion)?)\\s*\\.?\\s*(\\d+|[०-९]+)?\\s*[:.-]?")) { match ->
            val qNum = match.groupValues.getOrNull(1)?.trim() ?: ""
            if (isHindi) {
                if (qNum.isNotEmpty()) "प्रश्न $qNum : " else "प्रश्न : "
            } else {
                if (qNum.isNotEmpty()) "Question $qNum: " else "Question: "
            }
        }

        // 5. Format question options: A., (A), B., (B), a., (a), 1., (1), अ., (अ), etc. -> "विकल्प A : ", "Option A: "
        result = result.replace(Regex("(?<=^|\\s)(?:\\(([A-Da-d]|[1-4]|[१-४]|[अबसदकखगघ])\\)|([A-Da-d]|[1-4]|[१-४]|[अबसदकखगघ])[.\\-)\\]])(?=\\s+|$)")) { match ->
            val optRaw = match.groupValues[1].ifEmpty { match.groupValues[2] }
            val opt = if (optRaw.any { it in 'a'..'z' || it in 'A'..'Z' }) optRaw.uppercase() else optRaw
            if (isHindi) "विकल्प $opt : " else "Option $opt: "
        }

        // 6. Format numbering like "1. ", "2. ", "१. " at start or in text -> "नंबर 1 ", "Number 1 "
        val numPrefix = if (isHindi) "नंबर $1 " else "Number $1 "
        result = result.replace(Regex("(?<=^|\\s)(\\d+|[०-९]+)\\.(?=\\s+|$)"), numPrefix)

        // 6. Expand short forms so TTS engine never stops or stumbles on dots
        if (isHindi) {
            result = result
                .replace(Regex("(?i)(?:\\bk\\.?m\\.?\\b|\\bkm\\b|k\\.m\\.|कि\\.?मी\\.?)"), " किलोमीटर ")
                .replace(Regex("(?i)(?:\\bc\\.?m\\.?\\b|\\bcm\\b|c\\.m\\.|से\\.?मी\\.?)"), " सेंटीमीटर ")
                .replace(Regex("(?i)(?:\\bk\\.?g\\.?\\b|\\bkg\\b|k\\.g\\.|कि\\.?ग्रा\\.?)"), " किलोग्राम ")
                .replace(Regex("(?i)(?:\\bm\\.?|मी\\.?)(?=\\s*\\d|\\b)"), " मीटर ")
                .replace(Regex("(?i)(?:\\bdr\\.?|डॉ\\.?)"), " डॉक्टर ")
                .replace(Regex("(?i)(?:\\bmr\\.?|श्री\\.?)"), " श्री ")
                .replace(Regex("(?i)(?:\\bmrs\\.?|श्रीमती\\.?)"), " श्रीमती ")
                .replace(Regex("(?i)(?:\\bno\\.?|क्र\\.?|नं\\.?)"), " नंबर ")
                .replace(Regex("(?i)(?:\\be\\.?g\\.?|e\\.g\\.)"), " उदाहरणार्थ ")
                .replace(Regex("(?i)(?:\\bi\\.?e\\.?|i\\.e\\.)"), " अर्थात ")
                .replace(Regex("(?i)(?:\\bvs\\.?|v/s)"), " बनाम ")
                .replace(Regex("(?i)(?:\\betc\\.?|etc\\.)"), " इत्यादि ")
        } else {
            result = result
                .replace(Regex("(?i)(?:\\bk\\.?m\\.?\\b|\\bkm\\b|k\\.m\\.)"), " kilometer ")
                .replace(Regex("(?i)(?:\\bc\\.?m\\.?\\b|\\bcm\\b|c\\.m\\.)"), " centimeter ")
                .replace(Regex("(?i)(?:\\bk\\.?g\\.?\\b|\\bkg\\b|k\\.g\\.)"), " kilogram ")
                .replace(Regex("(?i)(?:\\bdr\\.?|dr\\.)"), " Doctor ")
                .replace(Regex("(?i)(?:\\bmr\\.?|mr\\.)"), " Mister ")
                .replace(Regex("(?i)(?:\\bmrs\\.?|mrs\\.)"), " Mrs ")
                .replace(Regex("(?i)(?:\\bno\\.?|no\\.)"), " number ")
                .replace(Regex("(?i)(?:\\be\\.?g\\.?|e\\.g\\.)"), " for example ")
                .replace(Regex("(?i)(?:\\bi\\.?e\\.?|i\\.e\\.)"), " that is ")
                .replace(Regex("(?i)(?:\\bvs\\.?|v/s)"), " versus ")
                .replace(Regex("(?i)(?:\\betc\\.?|etc\\.)"), " etcetera ")
        }

        if (saySymbols) {
            result = if (isHindi) {
                result.replace(":-", " विवरण चिन्ह ")
                    .replace(":", " अपूर्ण विराम ")
                    .replace("।", " पूर्ण विराम ")
                    .replace(".", " पूर्ण विराम ")
                    .replace(",", " अल्प विराम ")
                    .replace("?", " प्रश्न चिन्ह ")
                    .replace("!", " विस्मय चिन्ह ")
                    .replace("(", " कोष्ठक शुरू ")
                    .replace(")", " कोष्ठक बंद ")
                    .replace("[", " कोष्ठक शुरू ")
                    .replace("]", " कोष्ठक बंद ")
                    .replace(";", " अर्ध विराम ")
                    .replace("-", " योजक चिन्ह ")
                    .replace("—", " डैश ")
                    .replace("\"", " उद्धरण चिन्ह ")
                    .replace("/", " स्लैश ")
                    .replace("%", " प्रतिशत ")
            } else {
                result.replace(":-", " colon hyphen ")
                    .replace(":", " colon ")
                    .replace(".", " full stop ")
                    .replace("।", " full stop ")
                    .replace(",", " comma ")
                    .replace("?", " question mark ")
                    .replace("!", " exclamation mark ")
                    .replace("(", " open bracket ")
                    .replace(")", " close bracket ")
                    .replace("[", " open bracket ")
                    .replace("]", " close bracket ")
                    .replace(";", " semicolon ")
                    .replace("-", " hyphen ")
                    .replace("—", " dash ")
                    .replace("\"", " quote ")
                    .replace("/", " slash ")
                    .replace("%", " percent ")
            }
        }

        return result
    }

    private fun onUtteranceDone(utteranceId: String?) {
        if (isPaused) return

        if (activeUtteranceId != null && utteranceId != activeUtteranceId) {
            return
        }
        activeUtteranceId = null

        speechWatchdogJob?.cancel()
        simulatedSpeechJob?.cancel()
        highlightJob?.cancel()
        _speakingCharRange.value = null
        _speakingCharIndex.value = -1

        scope.launch(Dispatchers.Main) {
            val currentSettings = _settings.value
            if (currentRepeatIteration < currentSettings.repeatPerChunk) {
                currentRepeatIteration++
                delay(250)
                if (!isPaused) {
                    speakCurrentChunk()
                }
                return@launch
            }

            val chunk = currentChunk() ?: return@launch
            var totalPause = currentSettings.pauseSeconds
            val reasons = mutableListOf<String>()

            if (currentSettings.readTillFullStop) {
                totalPause += currentSettings.fullStopPauseSeconds
                reasons.add("Sentence Writing Pause (${totalPause}s)")
            } else if (chunk.isParagraphChange) {
                totalPause += currentSettings.fullStopPauseSeconds + currentSettings.lineBreakPauseSeconds
                reasons.add("Paragraph Change (+${currentSettings.fullStopPauseSeconds + currentSettings.lineBreakPauseSeconds}s)")
            } else {
                if (chunk.hasFullStop) {
                    totalPause += currentSettings.fullStopPauseSeconds
                    reasons.add("Full Stop (+${currentSettings.fullStopPauseSeconds}s)")
                }
                if (chunk.hasBracket) {
                    totalPause += currentSettings.bracketPauseSeconds
                    reasons.add("Bracket (+${currentSettings.bracketPauseSeconds}s)")
                }
                if (chunk.hasComma && !chunk.hasFullStop) {
                    totalPause += currentSettings.commaPauseSeconds
                    reasons.add("Comma (+${currentSettings.commaPauseSeconds}s)")
                }
                if (chunk.hasLineBreak) {
                    totalPause += currentSettings.lineBreakPauseSeconds
                    reasons.add("Line Change (+${currentSettings.lineBreakPauseSeconds}s)")
                }
            }

            val reasonText = if (reasons.isNotEmpty()) {
                "Writing Pause • ${reasons.joinToString(", ")}"
            } else {
                "Writing Pause (${totalPause}s)"
            }

            startPauseCountdown(
                durationSec = totalPause,
                reason = reasonText,
                isFullStop = chunk.hasFullStop,
                isBracket = chunk.hasBracket,
                isLineBreak = chunk.hasLineBreak,
                isCommand = false
            )
        }
    }

    private fun startPauseCountdown(
        durationSec: Float,
        reason: String,
        isFullStop: Boolean = false,
        isBracket: Boolean = false,
        isLineBreak: Boolean = false,
        isCommand: Boolean = false
    ) {
        loopJob?.cancel()
        val chunk = currentChunk() ?: return
        val totalMillis = (durationSec * 1000).toLong()
        dynamicExtraPauseMillis = 0L

        loopJob = scope.launch(Dispatchers.Main) {
            val startTime = System.currentTimeMillis()
            var alertChimePlayed = false

            while (!isPaused) {
                val now = System.currentTimeMillis()
                val currentTotal = totalMillis + dynamicExtraPauseMillis
                val elapsed = now - startTime
                val remainingMillis = (currentTotal - elapsed).coerceAtLeast(0)

                if (remainingMillis <= 0L) break

                val remainingSec = remainingMillis / 1000f
                val progress = remainingMillis.toFloat() / currentTotal.toFloat()

                if (_settings.value.preSpeechChime && !alertChimePlayed && remainingMillis in 300..1000) {
                    WritingAssistHelper.playReadyAlert()
                    alertChimePlayed = true
                }

                _status.value = PacerStatus.Pausing(
                    chunkIndex = currentChunkIndex,
                    text = chunk.text,
                    remainingSeconds = remainingSec,
                    totalSeconds = currentTotal / 1000f,
                    progress = progress,
                    pauseReason = reason,
                    isFullStop = isFullStop,
                    isBracket = isBracket,
                    isLineBreak = isLineBreak,
                    isCommand = isCommand
                )

                delay(50)
            }

            if (!isPaused) {
                if (currentChunkIndex < chunks.size - 1) {
                    currentChunkIndex++
                    _currentChunkIndex.value = currentChunkIndex
                    currentRepeatIteration = 1
                    processCurrentChunk()
                } else {
                    WritingAssistHelper.playCompletionTone()
                    _status.value = PacerStatus.Completed
                }
            }
        }
    }

    fun release() {
        loopJob?.cancel()
        highlightJob?.cancel()
        speechWatchdogJob?.cancel()
        simulatedSpeechJob?.cancel()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
