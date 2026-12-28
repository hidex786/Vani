package `in`.vaani.teacher.speech

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import `in`.vaani.engine.Intonation
import `in`.vaani.engine.Lang
import `in`.vaani.engine.Segment
import `in`.vaani.engine.Wav
import `in`.vaani.engine.Word
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/** A run of same-language words, spoken as one utterance. */
private class Chunk(val segment: Int, val source: Segment, val words: List<Word>, val last: Boolean) {
    val starts = IntArray(words.size)
    val text: String = buildString {
        words.forEachIndexed { i, w ->
            if (i > 0) append(' ')
            starts[i] = length
            append(w.spoken)
        }
        if (last) append(
            when (source.intonation) {
                Intonation.QUESTION -> "?"
                Intonation.EXCLAMATION -> "!"
                Intonation.STATEMENT -> if (words.last().lang == Lang.HI) "।" else "."
                Intonation.FLAT -> ""
            }
        )
    }

    fun range(list: List<Word>): IntRange? {
        val real = list.filter { it.start >= 0 }
        return if (real.isEmpty()) null else real.minOf { it.start } until real.maxOf { it.end }
    }
}

private fun chunks(segments: List<Segment>): List<Chunk> = segments.flatMapIndexed { index, segment ->
    val runs = ArrayList<MutableList<Word>>()
    for (w in segment.words) {
        val run = runs.lastOrNull()
        if (run == null || run.last().lang != w.lang || run.size >= 100) runs.add(mutableListOf(w)) else run.add(w)
    }
    runs.mapIndexed { i, run -> Chunk(index, segment, run, i == runs.lastIndex) }
}

/** Offline speech through the phone's TextToSpeech engine. */
class AndroidVoice(context: Context) : VoiceProvider {
    private val state = MutableStateFlow(Playback())
    override val playback = state.asStateFlow()

    private val ready = CompletableDeferred<Boolean>()
    private val tts = TextToSpeech(context.applicationContext) { ready.complete(it == TextToSpeech.SUCCESS) }
    private val voices = HashMap<Lang, Voice?>()
    private val exports = ConcurrentHashMap<String, CompletableDeferred<Unit>>()

    @Volatile private var generation = 0
    @Volatile private var queue: List<Chunk> = emptyList()
    private var pending: Pair<List<Segment>, Float>? = null

    init {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String) {
                val (kind, index, chunk) = parse(id) ?: return
                if (kind == "s") state.value = Playback(true, chunk.segment, chunk.range(chunk.words))
                if (kind == "p" && index == queue.lastIndex) state.value = state.value.copy(word = "")
            }

            override fun onRangeStart(id: String, start: Int, end: Int, frame: Int) {
                val (kind, _, chunk) = parse(id) ?: return
                if (kind != "s") return
                val i = chunk.starts.indexOfLast { it <= start }.coerceAtLeast(0)
                val word = chunk.words[i]
                state.value = Playback(true, chunk.segment, chunk.range(listOf(word)), word.spoken)
            }

            override fun onDone(id: String) {
                exports.remove(id)?.complete(Unit)
                val (kind, index, _) = parse(id) ?: return
                if (kind == "p" && index == queue.lastIndex) state.value = Playback()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(id: String) = fail(id)

            override fun onError(id: String, errorCode: Int) = fail(id)
        })
    }

    private fun fail(id: String) {
        val message = "The speech engine failed. Check that English (India) and Hindi voice data are installed."
        exports.remove(id)?.completeExceptionally(IllegalStateException(message))
        if (parse(id) != null) {
            stop()
            state.value = Playback(error = message)
        }
    }

    private fun parse(id: String): Triple<String, Int, Chunk>? {
        val parts = id.split(':')
        if (parts.size != 3 || parts[1].toIntOrNull() != generation) return null
        val index = parts[2].toInt()
        val chunk = queue.getOrNull(index) ?: return null
        return Triple(parts[0], index, chunk)
    }

    /** Sets voice, rate and pitch; Android copies them into each request as it is queued. */
    private fun prepare(chunk: Chunk, speed: Float): Bundle {
        val lang = chunk.words.first().lang
        val locale = if (lang == Lang.HI) Locale("hi", "IN") else Locale("en", "IN")
        val voice = voices.getOrPut(lang) {
            runCatching { tts.voices }.getOrNull().orEmpty()
                .filter { it.locale.language == locale.language && !it.isNetworkConnectionRequired }
                .filterNot { TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED in it.features }
                .sortedWith(compareByDescending<Voice> { it.locale.country == "IN" }.thenByDescending { it.quality })
                .firstOrNull()
        }
        if (voice != null) tts.setVoice(voice) else tts.setLanguage(locale)
        val s = chunk.source
        val lift = if (s.intonation == Intonation.QUESTION && chunk.last) 1.05f else 1f
        tts.setSpeechRate(s.emotion.rate * speed)
        tts.setPitch(s.emotion.pitch * lift)
        return Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, s.emotion.volume) }
    }

    private fun missingVoice(): String? {
        val missing = listOf(Locale("hi", "IN") to "Hindi", Locale("en", "IN") to "English")
            .filter { tts.isLanguageAvailable(it.first) < TextToSpeech.LANG_AVAILABLE }
        return if (missing.isEmpty()) null
        else "Install ${missing.joinToString { it.second }} voice data in your phone's text-to-speech settings."
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun speak(segments: List<Segment>, speed: Float) {
        stop()
        if (segments.isEmpty()) return
        if (!ready.isCompleted) {
            // The engine is still starting: remember the request and run it when it is up.
            pending = segments to speed
            ready.invokeOnCompletion {
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    pending?.let { (s, v) -> pending = null; speak(s, v) }
                }
            }
            return
        }
        if (!ready.getCompleted()) {
            state.value = Playback(error = "No text-to-speech engine is available on this phone.")
            return
        }
        missingVoice()?.let { state.value = Playback(error = it); return }
        queue = chunks(segments)
        val g = generation
        state.value = Playback(playing = true, segment = 0)
        queue.forEachIndexed { i, chunk ->
            val params = prepare(chunk, speed)
            val spoken = tts.speak(chunk.text, TextToSpeech.QUEUE_ADD, params, "s:$g:$i")
            // Every chunk gets a marker after it; the last marker reports that playback ended.
            val pause = if (chunk.last) chunk.source.pauseMs else 0
            val silent = tts.playSilentUtterance(pause.toLong(), TextToSpeech.QUEUE_ADD, "p:$g:$i")
            if (spoken == TextToSpeech.ERROR || silent == TextToSpeech.ERROR) {
                stop()
                state.value = Playback(error = "The speech engine rejected the text.")
                return
            }
        }
    }

    override fun stop() {
        pending = null
        generation++
        tts.stop()
        exports.values.forEach { it.cancel() }
        exports.clear()
        state.value = Playback()
    }

    override suspend fun export(segments: List<Segment>, speed: Float, out: File) {
        check(ready.await()) { "No text-to-speech engine is available on this phone." }
        missingVoice()?.let { error(it) }
        stop()
        val dir = File(out.parentFile, "tts-parts").apply { deleteRecursively(); mkdirs() }
        try {
            val pieces = chunks(segments).mapIndexed { i, chunk ->
                val file = File(dir, "$i.wav")
                val id = "export-$i-${System.nanoTime()}"
                val done = CompletableDeferred<Unit>()
                exports[id] = done
                val params = prepare(chunk, speed)
                check(tts.synthesizeToFile(chunk.text, params, file, id) == TextToSpeech.SUCCESS) { "Export failed." }
                withTimeout(60_000) { done.await() }
                Wav.Piece(file, if (chunk.last) chunk.source.pauseMs else 0)
            }
            withContext(Dispatchers.IO) { Wav.join(pieces, out) }
        } finally {
            dir.deleteRecursively()
        }
    }

    override fun shutdown() {
        stop()
        tts.shutdown()
    }
}
