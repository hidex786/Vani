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
private class Chunk(val batch: Int, val segment: Int, val source: Segment, val words: List<Word>, val last: Boolean) {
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

/** Keeps each utterance well inside the engine's input limit. */
private fun chunks(batch: Batch): List<Chunk> = batch.segments.flatMapIndexed { index, segment ->
    val limit = TextToSpeech.getMaxSpeechInputLength() - 100
    val runs = ArrayList<MutableList<Word>>()
    var length = 0
    val words = segment.words.flatMap { w ->
        if (w.spoken.length <= limit) listOf(w) else w.spoken.chunked(limit).map { w.copy(spoken = it) }
    }
    for (w in words) {
        val run = runs.lastOrNull()
        if (run == null || run.last().lang != w.lang || run.size >= 100 || length + w.spoken.length >= limit) {
            runs.add(mutableListOf(w))
            length = w.spoken.length
        } else {
            run.add(w)
            length += w.spoken.length + 1
        }
    }
    runs.mapIndexed { i, run -> Chunk(batch.id, batch.first + index, segment, run, i == runs.lastIndex) }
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
    private val queue = java.util.concurrent.CopyOnWriteArrayList<Chunk>()
    private val waiting = ArrayList<Pair<Batch, Delivery>>()

    init {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String) {
                val (kind, index, chunk) = parse(id) ?: return
                if (kind == "s") state.value = Playback(true, chunk.batch, chunk.segment, chunk.range(chunk.words))
            }

            override fun onRangeStart(id: String, start: Int, end: Int, frame: Int) {
                val (kind, _, chunk) = parse(id) ?: return
                if (kind != "s") return
                val i = chunk.starts.indexOfLast { it <= start }.coerceAtLeast(0)
                val word = chunk.words[i]
                state.value = Playback(true, chunk.batch, chunk.segment, chunk.range(listOf(word)), word.spoken)
            }

            override fun onDone(id: String) {
                exports.remove(id)?.complete(Unit)
                val (kind, index, _) = parse(id) ?: return
                if (kind == "p" && index == queue.lastIndex) state.value = Playback(finished = true)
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
    private fun prepare(chunk: Chunk, delivery: Delivery): Bundle {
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
        // The global slider scales each tag's own intensity; 50 leaves it as written.
        val intensity = s.intensity * delivery.intensity / 50
        val lift = if (s.intonation == Intonation.QUESTION && chunk.last) 1.05f else 1f
        tts.setSpeechRate(s.emotion.scaled(s.emotion.rate, intensity) * delivery.speed)
        tts.setPitch(s.emotion.scaled(s.emotion.pitch, intensity) * lift)
        val volume = s.emotion.scaled(s.emotion.volume, intensity).coerceIn(0.1f, 1f)
        return Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume) }
    }

    private fun missingVoice(): String? {
        val missing = listOf(Locale("hi", "IN") to "Hindi", Locale("en", "IN") to "English")
            .filter { tts.isLanguageAvailable(it.first) < TextToSpeech.LANG_AVAILABLE }
        return if (missing.isEmpty()) null
        else "Install ${missing.joinToString { it.second }} voice data in your phone's text-to-speech settings."
    }

    override fun speak(batch: Batch, delivery: Delivery) {
        stop()
        state.value = Playback(playing = true, batch = batch.id, segment = batch.first)
        append(batch, delivery)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun append(batch: Batch, delivery: Delivery) {
        if (!ready.isCompleted) {
            // The engine is still starting: keep the request and queue it when it is up.
            waiting.add(batch to delivery)
            if (waiting.size == 1) ready.invokeOnCompletion {
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    val held = waiting.toList()
                    waiting.clear()
                    held.forEach { (b, d) -> append(b, d) }
                }
            }
            return
        }
        if (!ready.getCompleted()) {
            state.value = Playback(error = "No text-to-speech engine is available on this phone.")
            return
        }
        missingVoice()?.let { state.value = Playback(error = it); return }
        val from = queue.size
        queue.addAll(chunks(batch))
        if (queue.size == from) {
            if (from == 0) state.value = Playback(finished = true, batch = batch.id)
            return
        }
        val g = generation
        for (i in from until queue.size) {
            val chunk = queue[i]
            val params = prepare(chunk, delivery)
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
        waiting.clear()
        generation++
        tts.stop()
        queue.clear()
        exports.values.forEach { it.cancel() }
        exports.clear()
        state.value = Playback()
    }

    override suspend fun export(segments: List<Segment>, delivery: Delivery, out: File) {
        check(ready.await()) { "No text-to-speech engine is available on this phone." }
        missingVoice()?.let { error(it) }
        stop()
        val dir = File(out.parentFile, "tts-parts").apply { deleteRecursively(); mkdirs() }
        try {
            val pieces = chunks(Batch(0, segments)).mapIndexed { i, chunk ->
                val file = File(dir, "$i.wav")
                val id = "export-$i-${System.nanoTime()}"
                val done = CompletableDeferred<Unit>()
                exports[id] = done
                val params = prepare(chunk, delivery)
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
