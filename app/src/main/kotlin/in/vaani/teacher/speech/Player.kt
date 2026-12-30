package `in`.vaani.teacher.speech

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import androidx.core.content.ContextCompat
import `in`.vaani.engine.EngineOptions
import `in`.vaani.engine.Segment
import `in`.vaani.engine.TextEngine
import `in`.vaani.teacher.data.AppDao
import `in`.vaani.teacher.data.DictEntry
import `in`.vaani.teacher.data.Doc
import `in`.vaani.teacher.data.DocStore
import `in`.vaani.teacher.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlayerState(
    val doc: Doc? = null,
    val page: Int = 0,
    val pageCount: Int = 0,
    val text: String = "",
    val segments: List<Segment> = emptyList(),
    /** The current segment, kept when paused so that Play resumes there. */
    val position: Int = 0,
)

/**
 * Reads documents page by page. It lives as long as the app process, so speech carries on
 * when the screen is closed. All methods are called on the main thread.
 */
class Player(
    private val context: Context,
    private val dao: AppDao,
    val store: DocStore,
    private val settings: SettingsStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val voice: VoiceProvider = AndroidVoice(context)
    val playback = voice.playback
    val state = MutableStateFlow(PlayerState())
    private val dictionary = dao.dictionary().stateIn(scope, SharingStarted.Eagerly, emptyList<DictEntry>())

    /** Documents still to be read after the current one. */
    private val upNext = ArrayDeque<Long>()
    private var batches = 0
    private var loading: Job? = null
    private var reading = -1
    private var prepared: Triple<Int, Int, PlayerState>? = null

    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
        .setOnAudioFocusChangeListener { if (it < 0) pause() }
        .build()

    init {
        scope.launch {
            playback.collect { p ->
                if (reading < 0) return@collect
                if (p.playing && p.batch >= 0) {
                    val next = prepared
                    if (next != null && p.batch == next.first) {
                        // Speech has reached the page that was prepared in advance.
                        prepared = null
                        reading = next.first
                        state.value = next.third
                        prepareNext()
                    }
                    if (p.batch == reading && p.segment >= 0 && p.segment != state.value.position) {
                        state.value = state.value.copy(position = p.segment)
                        savePosition()
                    }
                } else if (p.finished) {
                    pageFinished()
                } else if (p.error != null) {
                    reading = -1
                }
            }
        }
    }

    fun options(): EngineOptions {
        val s = settings.flow.value
        return EngineOptions(
            pauses = s.pauses,
            announceBrackets = s.announceBrackets,
            pronunciations = dictionary.value.filterNot { it.hinglish }.associate { it.word to it.spoken },
            hinglish = dictionary.value.filter { it.hinglish }.associate { it.word to it.spoken },
            teacherStyle = s.teacherStyle,
            exactReading = s.exactReading,
        )
    }

    private fun delivery() = settings.flow.value.let { Delivery(it.speed, it.intensity) }

    private suspend fun load(doc: Doc, page: Int, position: Int): PlayerState? {
        val engine = TextEngine(options())
        return withContext(Dispatchers.IO) {
            val pages = store.pages(doc.id)
            if (pages.isEmpty()) return@withContext PlayerState(doc)
            val n = page.coerceIn(0, pages.lastIndex)
            val text = store.read(doc.id, pages[n])
            val segments = engine.process(text, TextEngine.State(pages[n].emotion, pages[n].intensity)).segments
            PlayerState(doc, n, pages.size, text, segments, position.coerceIn(0, maxOf(0, segments.lastIndex)))
        }
    }

    private fun savePosition() {
        val s = state.value
        val id = s.doc?.id ?: return
        scope.launch { dao.savePosition(id, s.page, s.position) }
    }

    fun open(id: Long, page: Int? = null, segment: Int? = null, thenPlay: Boolean = false) {
        pause()
        loading?.cancel()
        loading = scope.launch {
            val doc = dao.doc(id) ?: return@launch
            val loaded = load(doc, page ?: doc.page, segment ?: doc.segment) ?: return@launch
            state.value = loaded
            settings.lastDoc = id
            dao.update(doc.copy(opened = System.currentTimeMillis(), page = loaded.page, segment = loaded.position))
            if (thenPlay) play()
        }
    }

    /** Opens the first of several files and reads the others after it. */
    fun openAll(ids: List<Long>) {
        upNext.clear()
        upNext.addAll(ids.drop(1))
        ids.firstOrNull()?.let { open(it) }
    }

    fun close(id: Long) {
        upNext.remove(id)
        if (state.value.doc?.id == id) {
            pause()
            state.value = PlayerState()
        }
    }

    fun play(from: Int = state.value.position) {
        val s = state.value
        if (s.doc == null) return
        if (s.segments.isEmpty()) {
            // A page with nothing to read, for example one holding only a quiz.
            if (s.page + 1 < s.pageCount) open(s.doc.id, s.page + 1, 0, thenPlay = true)
            return
        }
        if (audio.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return
        val start = from.coerceIn(0, s.segments.lastIndex)
        prepared = null
        reading = ++batches
        state.value = s.copy(position = start)
        voice.speak(Batch(reading, s.segments.drop(start), start), delivery())
        ContextCompat.startForegroundService(context, Intent(context, PlaybackService::class.java))
        prepareNext()
    }

    /** Gets the following page ready and queued while this one is being read. */
    private fun prepareNext() {
        val s = state.value
        val doc = s.doc ?: return
        val current = reading
        if (s.page + 1 >= s.pageCount) return
        scope.launch {
            val next = load(doc, s.page + 1, 0) ?: return@launch
            if (reading != current || prepared != null || next.segments.isEmpty()) return@launch
            val id = ++batches
            prepared = Triple(id, next.page, next)
            voice.append(Batch(id, next.segments), delivery())
        }
    }

    private fun pageFinished() {
        val s = state.value
        reading = -1
        prepared = null
        if (s.page + 1 < s.pageCount) {
            open(s.doc!!.id, s.page + 1, 0, thenPlay = true)
        } else {
            state.value = s.copy(position = 0)
            savePosition()
            upNext.removeFirstOrNull()?.let { open(it, 0, 0, thenPlay = true) }
        }
    }

    fun pause() {
        reading = -1
        prepared = null
        voice.stop()
        audio.abandonAudioFocusRequest(focus)
    }

    /** Moves by whole sentences: -1 previous, 0 repeat, 1 next. */
    fun sentence(step: Int) {
        val s = state.value
        val current = s.segments.getOrNull(s.position) ?: return
        val numbers = s.segments.map { it.sentence }.distinct()
        val target = numbers.getOrNull(numbers.indexOf(current.sentence) + step)
        when {
            target != null -> {
                val index = s.segments.indexOfFirst { it.sentence == target }
                if (playback.value.playing) { pause(); play(index) } else state.value = s.copy(position = index)
            }
            s.page + step in 0 until s.pageCount ->
                open(s.doc!!.id, s.page + step, if (step < 0) Int.MAX_VALUE else 0, playback.value.playing)
        }
    }

    fun goToPage(page: Int) {
        val id = state.value.doc?.id ?: return
        open(id, page, 0, playback.value.playing)
    }

    /** Speaks something that is not part of the document, such as a quiz question. */
    fun say(segments: List<Segment>) {
        pause()
        if (segments.isEmpty()) return
        if (audio.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return
        voice.speak(Batch(++batches, segments), delivery())
    }

    suspend fun export(segments: List<Segment>, out: java.io.File) {
        pause()
        voice.export(segments, delivery(), out)
    }
}
