package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.HindiQuestionsGenerator
import com.example.ai.HindiQuestionsSheetData
import com.example.data.AppDatabase
import com.example.data.DefaultSettingsManager
import com.example.data.PresetData
import com.example.data.TranscriptionItem
import com.example.tts.CharacterType
import com.example.tts.PacerSettings
import com.example.tts.SpeechPacerController
import com.example.tts.VoiceModel
import com.example.tts.VoiceRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application, viewModelScope)
    private val dao = db.transcriptionDao()
    val defaultSettingsManager = DefaultSettingsManager(application)

    val transcriptions: StateFlow<List<TranscriptionItem>> = dao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pacer = SpeechPacerController(application, viewModelScope)

    private val _selectedItem = MutableStateFlow<TranscriptionItem?>(null)
    val selectedItem: StateFlow<TranscriptionItem?> = _selectedItem.asStateFlow()

    private val _selectedAvatarType = MutableStateFlow<CharacterType>(CharacterType.TEACHER_RAVI)
    val selectedAvatarType: StateFlow<CharacterType> = _selectedAvatarType.asStateFlow()

    fun selectAvatarType(type: CharacterType) {
        _selectedAvatarType.value = type
        val matchingVoice = com.example.tts.VoiceRegistry.getModelForCharacter(type)
        pacer.setVoiceModel(matchingVoice)
        val current = _selectedItem.value
        if (current != null && current.voiceModelId != matchingVoice.id) {
            val updated = current.copy(voiceModelId = matchingVoice.id)
            _selectedItem.value = updated
            viewModelScope.launch(Dispatchers.IO) {
                dao.update(updated)
            }
        }
    }

    private val _readerFontSize = MutableStateFlow(16)
    val readerFontSize: StateFlow<Int> = _readerFontSize.asStateFlow()

    private val _showNewItemSheet = MutableStateFlow(false)
    val showNewItemSheet: StateFlow<Boolean> = _showNewItemSheet.asStateFlow()

    private val _showSettingsSheet = MutableStateFlow(false)
    val showSettingsSheet: StateFlow<Boolean> = _showSettingsSheet.asStateFlow()

    private val _hindiQuizResult = MutableStateFlow<HindiQuestionsSheetData?>(null)
    val hindiQuizResult: StateFlow<HindiQuestionsSheetData?> = _hindiQuizResult.asStateFlow()

    private val _isLoadingQuestions = MutableStateFlow(false)
    val isLoadingQuestions: StateFlow<Boolean> = _isLoadingQuestions.asStateFlow()

    private val _showQuestionsDialog = MutableStateFlow(false)
    val showQuestionsDialog: StateFlow<Boolean> = _showQuestionsDialog.asStateFlow()

    private val _activeScreen = MutableStateFlow<ScreenMode>(ScreenMode.PracticePlayer)
    val activeScreen: StateFlow<ScreenMode> = _activeScreen.asStateFlow()

    init {
        // Immediate fallback so pacer is never null or empty on launch
        val initialPreset = PresetData.presets.first()
        _selectedItem.value = initialPreset
        selectTranscription(initialPreset)

        viewModelScope.launch(Dispatchers.IO) {
            val count = dao.getCount()
            if (count == 0) {
                dao.insertAll(PresetData.presets)
            }
        }

        viewModelScope.launch {
            transcriptions.collect { list ->
                if (list.isNotEmpty()) {
                    val current = _selectedItem.value
                    if (current == null || list.none { it.id == current.id }) {
                        selectTranscription(list.first())
                    }
                }
            }
        }
    }

    fun selectTranscription(item: TranscriptionItem) {
        _selectedItem.value = item
        _readerFontSize.value = item.readerFontSize
        val defaults = defaultSettingsManager.getDefaults()
        pacer.loadText(
            text = item.content,
            newChunkSize = item.chunkSize,
            newMinAlphabetsPerChunk = item.minAlphabetsPerChunk,
            newReadTillFullStop = item.readTillFullStop,
            newAnnounceStructure = item.announceStructure,
            newAccentPreference = item.accentPreference,
            newSmoothContinuousReading = item.smoothContinuousReading,
            newPauseSeconds = item.pauseSeconds,
            newFullStopPauseSeconds = item.fullStopPauseSeconds,
            newCommaPauseSeconds = item.commaPauseSeconds,
            newBracketPauseSeconds = item.bracketPauseSeconds,
            newLineBreakPauseSeconds = item.lineBreakPauseSeconds,
            newSpeechRate = item.speechRate,
            newSpeechPitch = item.speechPitch,
            newVoiceModelId = item.voiceModelId,
            newRepeatCount = item.repeatChunkTimes,
            newSaySymbols = item.saySymbols,
            newSayParagraphChange = item.sayParagraphChange,
            newSplitOnSymbols = item.splitOnSymbols,
            newWordDelaySeconds = item.wordDelaySeconds,
            newInChunkPunctuationPauseSeconds = item.inChunkPunctuationPauseSeconds,
            newPreSpeechChime = defaults.preSpeechChime,
            newGrammarAwareProsody = defaults.grammarAwareProsody,
            newKeepScreenAwake = defaults.keepScreenAwake,
            startWordIndex = item.lastPracticedWordIndex
        )
    }

    fun addExtraPause(seconds: Float) {
        pacer.addExtraPauseSeconds(seconds)
    }

    fun selectVoiceModel(model: VoiceModel) {
        pacer.setVoiceModel(model)
        _selectedAvatarType.value = model.characterType
        val current = _selectedItem.value ?: return
        val updated = current.copy(voiceModelId = model.id)
        _selectedItem.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            dao.update(updated)
        }
    }

    fun previewVoice(model: VoiceModel) {
        pacer.previewVoice(model)
    }

    fun updateCurrentSettings(
        chunkSize: Int? = null,
        minAlphabetsPerChunk: Int? = null,
        readTillFullStop: Boolean? = null,
        announceStructure: Boolean? = null,
        accentPreference: String? = null,
        smoothContinuousReading: Boolean? = null,
        pauseSeconds: Float? = null,
        fullStopPauseSeconds: Float? = null,
        commaPauseSeconds: Float? = null,
        bracketPauseSeconds: Float? = null,
        lineBreakPauseSeconds: Float? = null,
        speechRate: Float? = null,
        speechPitch: Float? = null,
        repeatCount: Int? = null,
        saySymbols: Boolean? = null,
        sayParagraphChange: Boolean? = null,
        splitOnSymbols: Boolean? = null,
        wordDelaySeconds: Float? = null,
        inChunkPunctuationPauseSeconds: Float? = null,
        preSpeechChime: Boolean? = null,
        grammarAwareProsody: Boolean? = null,
        keepScreenAwake: Boolean? = null,
        readerFontSize: Int? = null,
        voiceModelId: String? = null,
        showAvatar: Boolean? = null,
        showSoundWaveVisualizer: Boolean? = null
    ) {
        if (readerFontSize != null) {
            _readerFontSize.value = readerFontSize
        }

        pacer.updateSettings { current ->
            current.copy(
                chunkSize = chunkSize ?: current.chunkSize,
                minAlphabetsPerChunk = minAlphabetsPerChunk ?: current.minAlphabetsPerChunk,
                readTillFullStop = readTillFullStop ?: current.readTillFullStop,
                announceStructure = announceStructure ?: current.announceStructure,
                accentPreference = accentPreference ?: current.accentPreference,
                smoothContinuousReading = smoothContinuousReading ?: current.smoothContinuousReading,
                pauseSeconds = pauseSeconds ?: current.pauseSeconds,
                fullStopPauseSeconds = fullStopPauseSeconds ?: current.fullStopPauseSeconds,
                commaPauseSeconds = commaPauseSeconds ?: current.commaPauseSeconds,
                bracketPauseSeconds = bracketPauseSeconds ?: current.bracketPauseSeconds,
                lineBreakPauseSeconds = lineBreakPauseSeconds ?: current.lineBreakPauseSeconds,
                speechRate = speechRate ?: current.speechRate,
                speechPitch = speechPitch ?: current.speechPitch,
                repeatPerChunk = repeatCount ?: current.repeatPerChunk,
                saySymbols = saySymbols ?: current.saySymbols,
                sayParagraphChange = sayParagraphChange ?: current.sayParagraphChange,
                splitOnSymbols = splitOnSymbols ?: current.splitOnSymbols,
                wordDelaySeconds = wordDelaySeconds ?: current.wordDelaySeconds,
                inChunkPunctuationPauseSeconds = inChunkPunctuationPauseSeconds ?: current.inChunkPunctuationPauseSeconds,
                preSpeechChime = preSpeechChime ?: current.preSpeechChime,
                grammarAwareProsody = grammarAwareProsody ?: current.grammarAwareProsody,
                keepScreenAwake = keepScreenAwake ?: current.keepScreenAwake,
                voiceModelId = voiceModelId ?: current.voiceModelId,
                showAvatar = showAvatar ?: current.showAvatar,
                showSoundWaveVisualizer = showSoundWaveVisualizer ?: current.showSoundWaveVisualizer
            )
        }

        val currentItem = _selectedItem.value ?: return
        val currentSettings = pacer.settings.value
        val updatedItem = currentItem.copy(
            chunkSize = currentSettings.chunkSize,
            minAlphabetsPerChunk = currentSettings.minAlphabetsPerChunk,
            readTillFullStop = currentSettings.readTillFullStop,
            announceStructure = currentSettings.announceStructure,
            accentPreference = currentSettings.accentPreference,
            smoothContinuousReading = currentSettings.smoothContinuousReading,
            pauseSeconds = currentSettings.pauseSeconds,
            fullStopPauseSeconds = currentSettings.fullStopPauseSeconds,
            commaPauseSeconds = currentSettings.commaPauseSeconds,
            bracketPauseSeconds = currentSettings.bracketPauseSeconds,
            lineBreakPauseSeconds = currentSettings.lineBreakPauseSeconds,
            speechRate = currentSettings.speechRate,
            speechPitch = currentSettings.speechPitch,
            repeatChunkTimes = currentSettings.repeatPerChunk,
            saySymbols = currentSettings.saySymbols,
            sayParagraphChange = currentSettings.sayParagraphChange,
            splitOnSymbols = currentSettings.splitOnSymbols,
            wordDelaySeconds = currentSettings.wordDelaySeconds,
            inChunkPunctuationPauseSeconds = currentSettings.inChunkPunctuationPauseSeconds,
            readerFontSize = _readerFontSize.value,
            voiceModelId = currentSettings.voiceModelId,
            lastPracticedAt = System.currentTimeMillis()
        )
        _selectedItem.value = updatedItem
        viewModelScope.launch(Dispatchers.IO) {
            dao.update(updatedItem)
        }
    }

    fun saveCurrentAsDefault() {
        val s = pacer.settings.value
        defaultSettingsManager.saveDefaults(
            settings = s,
            readerFontSize = _readerFontSize.value
        )
    }

    fun applyDefaultsToAllTranscriptions() {
        saveCurrentAsDefault()
        val defaults = defaultSettingsManager.getDefaults()
        viewModelScope.launch(Dispatchers.IO) {
            val all = dao.getAllList()
            all.forEach { item ->
                val updated = item.copy(
                    chunkSize = defaults.chunkSize,
                    minAlphabetsPerChunk = defaults.minAlphabetsPerChunk,
                    readTillFullStop = defaults.readTillFullStop,
                    announceStructure = defaults.announceStructure,
                    accentPreference = defaults.accentPreference,
                    smoothContinuousReading = defaults.smoothContinuousReading,
                    pauseSeconds = defaults.pauseSeconds,
                    fullStopPauseSeconds = defaults.fullStopPauseSeconds,
                    commaPauseSeconds = defaults.commaPauseSeconds,
                    bracketPauseSeconds = defaults.bracketPauseSeconds,
                    lineBreakPauseSeconds = defaults.lineBreakPauseSeconds,
                    speechRate = defaults.speechRate,
                    speechPitch = defaults.speechPitch,
                    repeatChunkTimes = defaults.repeatPerChunk,
                    saySymbols = defaults.saySymbols,
                    sayParagraphChange = defaults.sayParagraphChange,
                    splitOnSymbols = defaults.splitOnSymbols,
                    wordDelaySeconds = defaults.wordDelaySeconds,
                    inChunkPunctuationPauseSeconds = defaults.inChunkPunctuationPauseSeconds,
                    readerFontSize = defaults.readerFontSize,
                    voiceModelId = defaults.voiceModelId
                )
                dao.update(updated)
            }
            val current = _selectedItem.value
            if (current != null) {
                _selectedItem.value = current.copy(
                    chunkSize = defaults.chunkSize,
                    minAlphabetsPerChunk = defaults.minAlphabetsPerChunk,
                    readTillFullStop = defaults.readTillFullStop,
                    announceStructure = defaults.announceStructure,
                    accentPreference = defaults.accentPreference,
                    smoothContinuousReading = defaults.smoothContinuousReading,
                    pauseSeconds = defaults.pauseSeconds,
                    fullStopPauseSeconds = defaults.fullStopPauseSeconds,
                    commaPauseSeconds = defaults.commaPauseSeconds,
                    bracketPauseSeconds = defaults.bracketPauseSeconds,
                    lineBreakPauseSeconds = defaults.lineBreakPauseSeconds,
                    speechRate = defaults.speechRate,
                    speechPitch = defaults.speechPitch,
                    repeatChunkTimes = defaults.repeatPerChunk,
                    saySymbols = defaults.saySymbols,
                    sayParagraphChange = defaults.sayParagraphChange,
                    splitOnSymbols = defaults.splitOnSymbols,
                    wordDelaySeconds = defaults.wordDelaySeconds,
                    inChunkPunctuationPauseSeconds = defaults.inChunkPunctuationPauseSeconds,
                    readerFontSize = defaults.readerFontSize,
                    voiceModelId = defaults.voiceModelId
                )
            }
        }
    }

    fun resetToDefaults() {
        val defaults = defaultSettingsManager.getDefaults()
        updateCurrentSettings(
            chunkSize = defaults.chunkSize,
            minAlphabetsPerChunk = defaults.minAlphabetsPerChunk,
            readTillFullStop = defaults.readTillFullStop,
            announceStructure = defaults.announceStructure,
            accentPreference = defaults.accentPreference,
            smoothContinuousReading = defaults.smoothContinuousReading,
            pauseSeconds = defaults.pauseSeconds,
            fullStopPauseSeconds = defaults.fullStopPauseSeconds,
            commaPauseSeconds = defaults.commaPauseSeconds,
            bracketPauseSeconds = defaults.bracketPauseSeconds,
            lineBreakPauseSeconds = defaults.lineBreakPauseSeconds,
            speechRate = defaults.speechRate,
            speechPitch = defaults.speechPitch,
            repeatCount = defaults.repeatPerChunk,
            saySymbols = defaults.saySymbols,
            sayParagraphChange = defaults.sayParagraphChange,
            splitOnSymbols = defaults.splitOnSymbols,
            wordDelaySeconds = defaults.wordDelaySeconds,
            inChunkPunctuationPauseSeconds = defaults.inChunkPunctuationPauseSeconds,
            readerFontSize = defaults.readerFontSize,
            voiceModelId = defaults.voiceModelId
        )
    }

    fun saveProgress() {
        val current = _selectedItem.value ?: return
        val updated = current.copy(
            lastPracticedWordIndex = pacer.getCurrentWordIndex(),
            lastPracticedAt = System.currentTimeMillis()
        )
        viewModelScope.launch(Dispatchers.IO) {
            dao.update(updated)
        }
    }

    fun saveNewTranscription(
        title: String,
        content: String,
        language: String = "auto",
        chunkSize: Int? = null,
        minAlphabetsPerChunk: Int? = null,
        readTillFullStop: Boolean? = null,
        announceStructure: Boolean? = null,
        accentPreference: String? = null,
        smoothContinuousReading: Boolean? = null,
        pauseSeconds: Float? = null,
        fullStopPauseSeconds: Float? = null,
        commaPauseSeconds: Float? = null,
        bracketPauseSeconds: Float? = null,
        lineBreakPauseSeconds: Float? = null,
        saySymbols: Boolean? = null,
        sayParagraphChange: Boolean? = null,
        splitOnSymbols: Boolean? = null,
        wordDelaySeconds: Float? = null,
        inChunkPunctuationPauseSeconds: Float? = null,
        readerFontSize: Int? = null,
        voiceModelId: String = pacer.currentVoiceModel.value.id
    ) {
        val defaults = defaultSettingsManager.getDefaults()
        val cleanTitle = if (title.isBlank()) {
            if (content.any { it in '\u0900'..'\u097F' }) "हिंदी श्रुतलेखन ${System.currentTimeMillis() % 1000}"
            else "Transcription ${System.currentTimeMillis() % 1000}"
        } else title.trim()

        val item = TranscriptionItem(
            title = cleanTitle,
            content = content.trim(),
            language = language,
            chunkSize = chunkSize ?: defaults.chunkSize,
            minAlphabetsPerChunk = minAlphabetsPerChunk ?: defaults.minAlphabetsPerChunk,
            readTillFullStop = readTillFullStop ?: defaults.readTillFullStop,
            announceStructure = announceStructure ?: defaults.announceStructure,
            accentPreference = accentPreference ?: defaults.accentPreference,
            smoothContinuousReading = smoothContinuousReading ?: defaults.smoothContinuousReading,
            pauseSeconds = pauseSeconds ?: defaults.pauseSeconds,
            fullStopPauseSeconds = fullStopPauseSeconds ?: defaults.fullStopPauseSeconds,
            commaPauseSeconds = commaPauseSeconds ?: defaults.commaPauseSeconds,
            bracketPauseSeconds = bracketPauseSeconds ?: defaults.bracketPauseSeconds,
            lineBreakPauseSeconds = lineBreakPauseSeconds ?: defaults.lineBreakPauseSeconds,
            saySymbols = saySymbols ?: defaults.saySymbols,
            sayParagraphChange = sayParagraphChange ?: defaults.sayParagraphChange,
            splitOnSymbols = splitOnSymbols ?: defaults.splitOnSymbols,
            wordDelaySeconds = wordDelaySeconds ?: defaults.wordDelaySeconds,
            inChunkPunctuationPauseSeconds = inChunkPunctuationPauseSeconds ?: defaults.inChunkPunctuationPauseSeconds,
            readerFontSize = readerFontSize ?: defaults.readerFontSize,
            voiceModelId = voiceModelId
        )
        viewModelScope.launch(Dispatchers.IO) {
            val newId = dao.insert(item)
            val created = item.copy(id = newId)
            viewModelScope.launch(Dispatchers.Main) {
                selectTranscription(created)
                _activeScreen.value = ScreenMode.PracticePlayer
                _showNewItemSheet.value = false
            }
        }
    }

    fun deleteTranscription(item: TranscriptionItem) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.delete(item)
            if (_selectedItem.value?.id == item.id) {
                val remaining = transcriptions.value.filter { it.id != item.id }
                viewModelScope.launch(Dispatchers.Main) {
                    if (remaining.isNotEmpty()) {
                        selectTranscription(remaining.first())
                    } else {
                        _selectedItem.value = null
                        pacer.stop()
                    }
                }
            }
        }
    }

    fun setScreenMode(mode: ScreenMode) {
        _activeScreen.value = mode
    }

    fun setShowNewItemSheet(show: Boolean) {
        _showNewItemSheet.value = show
    }

    fun setShowSettingsSheet(show: Boolean) {
        _showSettingsSheet.value = show
    }

    fun setShowQuestionsDialog(show: Boolean) {
        _showQuestionsDialog.value = show
    }

    fun generateQuestionsForCurrent() {
        val current = _selectedItem.value ?: return
        generateQuestions(current.title, current.content)
    }

    fun generateQuestions(title: String, content: String) {
        _showQuestionsDialog.value = true
        _isLoadingQuestions.value = true
        viewModelScope.launch {
            try {
                val result = HindiQuestionsGenerator.generateQuestions(title, content)
                _hindiQuizResult.value = result
            } catch (e: Exception) {
                // Guaranteed fallback
                val fallbackLines = HindiQuestionsGenerator.splitTextIntoLines(content)
                val fallbackQuestions = fallbackLines.mapIndexed { idx, line ->
                    com.example.ai.HindiLineQuestion(
                        id = idx + 1,
                        lineIndex = idx + 1,
                        originalLine = line,
                        category = com.example.ai.HindiQuestionCategory.EXTRA,
                        questionText = "इस पंक्ति के मुख्य तथ्य क्या हैं?",
                        answerText = line,
                        entityOrTarget = line.take(20),
                        explanationHindi = "मूल पंक्ति: $line"
                    )
                }
                _hindiQuizResult.value = HindiQuestionsSheetData(
                    transcriptionTitle = title.ifBlank { "हिन्दी गद्यांश" },
                    totalLines = fallbackLines.size,
                    totalQuestions = fallbackQuestions.size,
                    questions = fallbackQuestions,
                    generatedWithAi = false
                )
            } finally {
                _isLoadingQuestions.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        saveProgress()
        pacer.release()
    }
}

enum class ScreenMode {
    PracticePlayer,
    Library
}
