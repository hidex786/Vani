package `in`.vaani.teacher.speech

import `in`.vaani.engine.Segment
import java.io.File
import kotlinx.coroutines.flow.StateFlow

data class Playback(
    val playing: Boolean = false,
    /** Index into the segment list given to [VoiceProvider.speak]. */
    val segment: Int = -1,
    /** Range in the original text to highlight; null for announcements. */
    val highlight: IntRange? = null,
    val word: String = "",
    val error: String? = null,
)

/**
 * The only thing the app knows about speech. To use a cloud neural voice, implement this and
 * create it in MainViewModel. Read any API key at run time from the user's own settings;
 * never put one in the source code or the repository. [Segment.emotion] can be mapped to
 * the service's speaking styles.
 */
interface VoiceProvider {
    val playback: StateFlow<Playback>
    fun speak(segments: List<Segment>, speed: Float)
    fun stop()
    /** Writes the segments, with their pauses, to a WAV file. */
    suspend fun export(segments: List<Segment>, speed: Float, out: File)
    fun shutdown()
}
