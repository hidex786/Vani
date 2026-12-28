package `in`.vaani.engine

enum class Lang { HI, EN }

/** Body actions the avatar can perform. */
enum class Gesture { NONE, WAVE, POINT, NOD, CLAP, THINK, EXPLAIN, BOW, THUMBS_UP }

/** [rate], [pitch] and [volume] are the values at the default intensity of 50. */
enum class Emotion(val tags: List<String>, val rate: Float, val pitch: Float, val volume: Float, val gesture: Gesture) {
    NORMAL(listOf("normal", "सामान्य"), 1.0f, 1.0f, 0.9f, Gesture.NONE),
    HAPPY(listOf("happy", "खुश"), 1.08f, 1.15f, 1.0f, Gesture.NOD),
    SAD(listOf("sad", "दुखी"), 0.85f, 0.85f, 0.75f, Gesture.NONE),
    ANGRY(listOf("angry", "गुस्सा"), 1.1f, 0.9f, 1.0f, Gesture.POINT),
    FEAR(listOf("fear", "डर"), 1.12f, 1.18f, 0.7f, Gesture.NONE),
    SURPRISED(listOf("surprised", "आश्चर्य"), 1.05f, 1.25f, 1.0f, Gesture.NONE),
    EXCITED(listOf("excited", "उत्साहित"), 1.18f, 1.2f, 1.0f, Gesture.CLAP),
    CALM(listOf("calm", "शांत"), 0.9f, 0.96f, 0.8f, Gesture.EXPLAIN),
    SERIOUS(listOf("serious", "गंभीर"), 0.92f, 0.88f, 0.9f, Gesture.EXPLAIN),
    PROUD(listOf("proud", "गर्व"), 0.95f, 1.05f, 1.0f, Gesture.NOD),
    LOVE(listOf("love", "स्नेह"), 0.9f, 1.08f, 0.8f, Gesture.BOW),
    ENCOURAGING(listOf("encouraging", "प्रोत्साहन"), 1.02f, 1.1f, 1.0f, Gesture.THUMBS_UP),
    CURIOUS(listOf("curious", "जिज्ञासु", "question"), 0.98f, 1.12f, 0.9f, Gesture.THINK),
    WHISPER(listOf("whisper", "धीमे"), 0.85f, 0.95f, 0.35f, Gesture.NONE);

    /** [value] scaled for an intensity from 0 (neutral) to 100 (twice the default change). */
    fun scaled(value: Float, intensity: Int): Float {
        val neutral = if (value == volume) 0.9f else 1.0f
        return neutral + (value - neutral) * intensity.coerceIn(0, 100) / 50f
    }

    companion object {
        fun fromTag(tag: String): Emotion? = entries.firstOrNull { tag.trim().lowercase() in it.tags }

        private val WITH_INTENSITY = Regex("(.*?)\\s*(\\d{1,3})\\s*%?")

        /** Reads "happy" or "happy 70%". Returns null for an unknown tag. */
        fun parse(tag: String): Pair<Emotion, Int>? {
            val digits = tag.trim().map { if (it in '०'..'९') '0' + (it - '०') else it }.joinToString("")
            val match = WITH_INTENSITY.matchEntire(digits)
            val emotion = fromTag(match?.groupValues?.get(1) ?: digits) ?: return null
            return emotion to (match?.groupValues?.get(2)?.toInt()?.coerceIn(0, 100) ?: 50)
        }
    }
}

enum class Intonation { FLAT, STATEMENT, QUESTION, EXCLAMATION }

enum class TeacherStyle { OFF, LOW, MEDIUM }

/** Row 0 is the header row. [table] is the offset of the table tag in the original text. */
data class CellRef(val table: Int, val row: Int, val column: Int)

/** [start] and [end] index the ORIGINAL text; both are -1 for announcements such as "Heading". */
data class Word(val spoken: String, val lang: Lang, val start: Int = -1, val end: Int = -1)

data class Segment(
    val words: List<Word>,
    val pauseMs: Int,
    val emotion: Emotion,
    val intonation: Intonation = Intonation.FLAT,
    val heading: Boolean = false,
    val sentence: Int = 0,
    val intensity: Int = 50,
    val gesture: Gesture = Gesture.NONE,
    /** Set when this segment reads a table cell. */
    val cell: CellRef? = null,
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
    val teacherStyle: TeacherStyle = TeacherStyle.OFF,
    /** Read only what is written: no teacher-style words. */
    val exactReading: Boolean = false,
)
