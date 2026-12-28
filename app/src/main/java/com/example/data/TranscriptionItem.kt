package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transcriptions")
data class TranscriptionItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val content: String,
    val language: String = "auto", // "auto", "hi", "en"
    val chunkSize: Int = 3, // Words per chunk (e.g. 2 or 3 words)
    val minAlphabetsPerChunk: Int = 0, // 0 = disabled (word-based); > 0 = min alphabets threshold before finishing current word
    val pauseSeconds: Float = 4.0f, // Base seconds to wait between chunks
    val fullStopPauseSeconds: Float = 2.0f, // Extra pause for . or । or ? or !
    val commaPauseSeconds: Float = 1.0f, // Extra pause for , or ;
    val bracketPauseSeconds: Float = 1.5f, // Extra pause for () or []
    val lineBreakPauseSeconds: Float = 2.0f, // Extra pause for newline / line change
    val speechRate: Float = 1.0f, // 0.5x to 2.0x
    val speechPitch: Float = 1.0f, // 0.8x to 1.3x
    val voiceModelId: String = "aarav_hi_en",
    val repeatChunkTimes: Int = 1, // 1 = speak once, 2 = speak twice then pause
    val saySymbols: Boolean = false, // When true, speaks "full stop", "comma", "कोष्ठक शुरू", etc.
    val sayParagraphChange: Boolean = true, // When true, announces "paragraph change" when a full stop ends on a newline
    val splitOnSymbols: Boolean = true, // When true, separates words after symbols
    val wordDelaySeconds: Float = 0.0f, // Delay in seconds after speaking each word (0 = disabled)
    val inChunkPunctuationPauseSeconds: Float = 0.5f, // Pause in seconds after comma or fullstop when speaking within a chunk
    val readTillFullStop: Boolean = false, // When true, reads until fullstop or purnviram (। or .)
    val announceStructure: Boolean = true, // When true, announces headings, points (poi), bullets, numbering
    val accentPreference: String = "auto", // "auto", "hi_in", "en_in", "en_gb", "en_us"
    val smoothContinuousReading: Boolean = true, // Continuous speech without mid-line pauses
    val readerFontSize: Int = 16, // Font size for reading chunks
    val lastPracticedWordIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val lastPracticedAt: Long = System.currentTimeMillis(),
    val isPreset: Boolean = false
) {
    val wordCount: Int
        get() = words.size

    val words: List<String>
        get() {
            if (content.isBlank()) return emptyList()
            val textToProcess = if (splitOnSymbols) {
                content.replace(Regex("([^\\s\\w\u0900-\u097F])(?=[\\w\u0900-\u097F])"), "$1 ")
                    .replace(Regex("([\\w\u0900-\u097F])([^\\s\\w\u0900-\u097F])"), "$1 $2")
            } else {
                content
            }
            return textToProcess.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        }

    val isHindi: Boolean
        get() = language == "hi" || (language == "auto" && content.any { it in '\u0900'..'\u097F' })
}
