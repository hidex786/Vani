package `in`.vaani.engine

enum class Lang { HI, EN }

enum class Emotion(val tags: List<String>, val rate: Float, val pitch: Float, val volume: Float) {
    NORMAL(listOf("normal", "सामान्य"), 1.0f, 1.0f, 0.9f),
    HAPPY(listOf("happy", "खुश"), 1.08f, 1.15f, 1.0f),
    SAD(listOf("sad", "दुखी"), 0.85f, 0.85f, 0.75f),
    ANGRY(listOf("angry", "गुस्सा"), 1.1f, 0.9f, 1.0f),
    EXCITED(listOf("excited", "उत्साहित"), 1.18f, 1.2f, 1.0f),
    CALM(listOf("calm", "शांत"), 0.9f, 0.96f, 0.8f),
    SERIOUS(listOf("serious", "गंभीर"), 0.92f, 0.88f, 0.9f),
    QUESTION(listOf("question", "जिज्ञासु"), 0.98f, 1.12f, 0.9f),
    WHISPER(listOf("whisper", "धीमे"), 0.85f, 0.95f, 0.35f);

    companion object {
        fun fromTag(tag: String): Emotion? = entries.firstOrNull { tag.trim().lowercase() in it.tags }
    }
}

enum class Intonation { FLAT, STATEMENT, QUESTION, EXCLAMATION }

/** [start] and [end] index the ORIGINAL text; both are -1 for announcements such as "Heading". */
data class Word(val spoken: String, val lang: Lang, val start: Int = -1, val end: Int = -1)

data class Segment(
    val words: List<Word>,
    val pauseMs: Int,
    val emotion: Emotion,
    val intonation: Intonation = Intonation.FLAT,
    val heading: Boolean = false,
    val sentence: Int = 0,
) {
    val text: String get() = words.joinToString(" ") { it.spoken }
}

data class PauseSettings(
    val comma: Int = 250,
    val semicolon: Int = 400,
    val stop: Int = 600,
    val heading: Int = 900,
    val paragraph: Int = 1000,
    val dash: Int = 350,
    val bracket: Int = 200,
)

data class EngineOptions(
    val pauses: PauseSettings = PauseSettings(),
    val announceBrackets: Boolean = false,
    /** Written word (case-insensitive) to what should be spoken. */
    val pronunciations: Map<String, String> = emptyMap(),
    /** Romanised Hindi word to Devanagari; added to the built-in list. */
    val hinglish: Map<String, String> = emptyMap(),
)
