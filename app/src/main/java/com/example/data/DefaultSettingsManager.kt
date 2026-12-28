package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.tts.PacerSettings

data class DefaultPacerSettings(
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
    val autoApplyDefaultsToAll: Boolean = true,
    val readerFontSize: Int = 16,
    val voiceModelId: String = "aarav_hi_en"
)

class DefaultSettingsManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("pacer_defaults", Context.MODE_PRIVATE)

    fun saveDefaults(settings: PacerSettings, readerFontSize: Int) {
        prefs.edit().apply {
            putInt(KEY_CHUNK_SIZE, settings.chunkSize)
            putInt(KEY_MIN_ALPHABETS, settings.minAlphabetsPerChunk)
            putBoolean(KEY_READ_TILL_FULL_STOP, settings.readTillFullStop)
            putBoolean(KEY_ANNOUNCE_STRUCTURE, settings.announceStructure)
            putString(KEY_ACCENT_PREFERENCE, settings.accentPreference)
            putBoolean(KEY_SMOOTH_CONTINUOUS, settings.smoothContinuousReading)
            putFloat(KEY_PAUSE_SEC, settings.pauseSeconds)
            putFloat(KEY_FULL_STOP_SEC, settings.fullStopPauseSeconds)
            putFloat(KEY_COMMA_SEC, settings.commaPauseSeconds)
            putFloat(KEY_BRACKET_SEC, settings.bracketPauseSeconds)
            putFloat(KEY_LINE_BREAK_SEC, settings.lineBreakPauseSeconds)
            putFloat(KEY_SPEECH_RATE, settings.speechRate)
            putFloat(KEY_SPEECH_PITCH, settings.speechPitch)
            putInt(KEY_REPEAT_COUNT, settings.repeatPerChunk)
            putBoolean(KEY_SAY_SYMBOLS, settings.saySymbols)
            putBoolean(KEY_SAY_PARAGRAPH_CHANGE, settings.sayParagraphChange)
            putBoolean(KEY_SPLIT_ON_SYMBOLS, settings.splitOnSymbols)
            putFloat(KEY_WORD_DELAY_SEC, settings.wordDelaySeconds)
            putFloat(KEY_IN_CHUNK_PUNCTUATION_PAUSE, settings.inChunkPunctuationPauseSeconds)
            putBoolean(KEY_PRE_SPEECH_CHIME, settings.preSpeechChime)
            putBoolean(KEY_GRAMMAR_AWARE_PROSODY, settings.grammarAwareProsody)
            putBoolean(KEY_KEEP_SCREEN_AWAKE, settings.keepScreenAwake)
            putBoolean(KEY_AUTO_APPLY_DEFAULTS, true)
            putInt(KEY_READER_FONT_SIZE, readerFontSize)
            putString(KEY_VOICE_MODEL_ID, settings.voiceModelId)
            apply()
        }
    }

    fun getDefaults(): DefaultPacerSettings {
        return DefaultPacerSettings(
            chunkSize = prefs.getInt(KEY_CHUNK_SIZE, 3),
            minAlphabetsPerChunk = prefs.getInt(KEY_MIN_ALPHABETS, 0),
            readTillFullStop = prefs.getBoolean(KEY_READ_TILL_FULL_STOP, false),
            announceStructure = prefs.getBoolean(KEY_ANNOUNCE_STRUCTURE, true),
            accentPreference = prefs.getString(KEY_ACCENT_PREFERENCE, "auto") ?: "auto",
            smoothContinuousReading = prefs.getBoolean(KEY_SMOOTH_CONTINUOUS, true),
            pauseSeconds = prefs.getFloat(KEY_PAUSE_SEC, 4.0f),
            fullStopPauseSeconds = prefs.getFloat(KEY_FULL_STOP_SEC, 2.0f),
            commaPauseSeconds = prefs.getFloat(KEY_COMMA_SEC, 1.0f),
            bracketPauseSeconds = prefs.getFloat(KEY_BRACKET_SEC, 1.5f),
            lineBreakPauseSeconds = prefs.getFloat(KEY_LINE_BREAK_SEC, 2.0f),
            speechRate = prefs.getFloat(KEY_SPEECH_RATE, 1.0f),
            speechPitch = prefs.getFloat(KEY_SPEECH_PITCH, 1.0f),
            repeatPerChunk = prefs.getInt(KEY_REPEAT_COUNT, 1),
            saySymbols = prefs.getBoolean(KEY_SAY_SYMBOLS, false),
            sayParagraphChange = prefs.getBoolean(KEY_SAY_PARAGRAPH_CHANGE, true),
            splitOnSymbols = prefs.getBoolean(KEY_SPLIT_ON_SYMBOLS, true),
            wordDelaySeconds = prefs.getFloat(KEY_WORD_DELAY_SEC, 0.0f),
            inChunkPunctuationPauseSeconds = prefs.getFloat(KEY_IN_CHUNK_PUNCTUATION_PAUSE, 0.0f),
            preSpeechChime = prefs.getBoolean(KEY_PRE_SPEECH_CHIME, true),
            grammarAwareProsody = prefs.getBoolean(KEY_GRAMMAR_AWARE_PROSODY, true),
            keepScreenAwake = prefs.getBoolean(KEY_KEEP_SCREEN_AWAKE, true),
            autoApplyDefaultsToAll = prefs.getBoolean(KEY_AUTO_APPLY_DEFAULTS, true),
            readerFontSize = prefs.getInt(KEY_READER_FONT_SIZE, 16),
            voiceModelId = prefs.getString(KEY_VOICE_MODEL_ID, "aarav_hi_en") ?: "aarav_hi_en"
        )
    }

    fun loadDefaults(): Pair<PacerSettings, Int> {
        val d = getDefaults()
        val settings = PacerSettings(
            chunkSize = d.chunkSize,
            minAlphabetsPerChunk = d.minAlphabetsPerChunk,
            readTillFullStop = d.readTillFullStop,
            announceStructure = d.announceStructure,
            accentPreference = d.accentPreference,
            smoothContinuousReading = d.smoothContinuousReading,
            pauseSeconds = d.pauseSeconds,
            fullStopPauseSeconds = d.fullStopPauseSeconds,
            commaPauseSeconds = d.commaPauseSeconds,
            bracketPauseSeconds = d.bracketPauseSeconds,
            lineBreakPauseSeconds = d.lineBreakPauseSeconds,
            speechRate = d.speechRate,
            speechPitch = d.speechPitch,
            repeatPerChunk = d.repeatPerChunk,
            saySymbols = d.saySymbols,
            sayParagraphChange = d.sayParagraphChange,
            splitOnSymbols = d.splitOnSymbols,
            wordDelaySeconds = d.wordDelaySeconds,
            inChunkPunctuationPauseSeconds = d.inChunkPunctuationPauseSeconds,
            preSpeechChime = d.preSpeechChime,
            grammarAwareProsody = d.grammarAwareProsody,
            keepScreenAwake = d.keepScreenAwake,
            voiceModelId = d.voiceModelId
        )
        return settings to d.readerFontSize
    }

    fun resetToFactory(): Pair<PacerSettings, Int> {
        prefs.edit().clear().apply()
        return PacerSettings() to 16
    }

    companion object {
        private const val KEY_CHUNK_SIZE = "chunk_size"
        private const val KEY_MIN_ALPHABETS = "min_alphabets"
        private const val KEY_READ_TILL_FULL_STOP = "read_till_full_stop"
        private const val KEY_ANNOUNCE_STRUCTURE = "announce_structure"
        private const val KEY_ACCENT_PREFERENCE = "accent_preference"
        private const val KEY_SMOOTH_CONTINUOUS = "smooth_continuous"
        private const val KEY_PAUSE_SEC = "pause_sec"
        private const val KEY_FULL_STOP_SEC = "full_stop_sec"
        private const val KEY_COMMA_SEC = "comma_sec"
        private const val KEY_BRACKET_SEC = "bracket_sec"
        private const val KEY_LINE_BREAK_SEC = "line_break_sec"
        private const val KEY_SPEECH_RATE = "speech_rate"
        private const val KEY_SPEECH_PITCH = "speech_pitch"
        private const val KEY_REPEAT_COUNT = "repeat_count"
        private const val KEY_SAY_SYMBOLS = "say_symbols"
        private const val KEY_SAY_PARAGRAPH_CHANGE = "say_paragraph_change"
        private const val KEY_SPLIT_ON_SYMBOLS = "split_on_symbols"
        private const val KEY_WORD_DELAY_SEC = "word_delay_sec"
        private const val KEY_IN_CHUNK_PUNCTUATION_PAUSE = "in_chunk_punctuation_pause"
        private const val KEY_PRE_SPEECH_CHIME = "pre_speech_chime"
        private const val KEY_GRAMMAR_AWARE_PROSODY = "grammar_aware_prosody"
        private const val KEY_KEEP_SCREEN_AWAKE = "keep_screen_awake"
        private const val KEY_AUTO_APPLY_DEFAULTS = "auto_apply_defaults"
        private const val KEY_READER_FONT_SIZE = "reader_font_size"
        private const val KEY_VOICE_MODEL_ID = "voice_model_id"
    }
}
