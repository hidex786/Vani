package `in`.vaani.teacher.speech

import `in`.vaani.engine.Segment
import java.io.File
import kotlinx.coroutines.flow.StateFlow

/** A group of segments to speak. [first] is the index of the first one in its page. */
data class Batch(val id: Int, val segments: List<Segment>, val first: Int = 0)

data class Delivery(val speed: Float = 1f, val intensity: Int = 50)

data class Playback(
    val playing: Boolean = false,
    val batch: Int = -1,
    /** Index into the page's segments. */
    val segment: Int = -1,
    /** Range in the page text to highlight; null for announcements. */
    val highlight: IntRange? = null,
    val word: String = "",
    /** True once everything queued has been spoken. */
    val finished: Boolean = false,
    val error: String? = null,
)

/**
 * The only thing the app knows about speech. To use a cloud neural voice, implement this and
 * create it in Player. Read any API key at run time from the user's own settings; never put
 * one in the source code or the repository. [Segment.emotion] and [Segment.intensity] can be
 * mapped to the service's speaking styles.
 */
interface VoiceProvider {
    val playback: StateFlow<Playback>
    /** Drops anything queued and speaks [batch]. */
    fun speak(batch: Batch, delivery: Delivery)
    /** Queues [batch] after what is already queued, so there is no gap between pages. */
    fun append(batch: Batch, delivery: Delivery)
    fun stop()
    /** Writes the segments, with their pauses, to a WAV file. */
    suspend fun export(segments: List<Segment>, delivery: Delivery, out: File)
    fun shutdown()
}
