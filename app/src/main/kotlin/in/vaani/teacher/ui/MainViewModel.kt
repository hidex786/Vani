package `in`.vaani.teacher.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import `in`.vaani.engine.EngineOptions
import `in`.vaani.engine.Grammar
import `in`.vaani.engine.PauseSettings
import `in`.vaani.engine.Segment
import `in`.vaani.engine.Suggestion
import `in`.vaani.engine.TextEngine
import `in`.vaani.teacher.data.AppDb
import `in`.vaani.teacher.data.DictEntry
import `in`.vaani.teacher.data.Lesson
import `in`.vaani.teacher.speech.AndroidVoice
import `in`.vaani.teacher.speech.VoiceProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class Settings(
    val speed: Float = 1f,
    val pauses: PauseSettings = PauseSettings(),
    val announceBrackets: Boolean = false,
    val dark: Boolean = false,
    val largeText: Boolean = false,
)

data class UiState(
    val text: String = "",
    val segments: List<Segment> = emptyList(),
    val suggestions: List<Suggestion>? = null,
    val undoText: String? = null,
    val settings: Settings = Settings(),
    val message: String? = null,
    val exporting: Boolean = false,
)

private const val MAX_CHARS = 100_000

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDb.open(app).dao()
    private val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val voice: VoiceProvider = AndroidVoice(app)

    val playback = voice.playback
    val lessons = dao.lessons().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val dictionary = dao.dictionary().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val state = MutableStateFlow(UiState(text = prefs.getString("draft", "").orEmpty(), settings = load()))

    fun setText(text: String) {
        voice.stop()
        val cut = text.take(MAX_CHARS)
        state.update {
            it.copy(text = cut, segments = emptyList(), suggestions = null, undoText = null,
                message = if (text.length > MAX_CHARS) "Only the first $MAX_CHARS characters were loaded." else null)
        }
        prefs.edit().putString("draft", cut).apply()
    }

    fun openFile(uri: Uri) = viewModelScope.launch {
        runCatching {
            withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openInputStream(uri)!!.bufferedReader(Charsets.UTF_8).use { reader ->
                    val buffer = CharArray(MAX_CHARS + 1)
                    var n = 0
                    while (n < buffer.size) {
                        val read = reader.read(buffer, n, buffer.size - n)
                        if (read < 0) break
                        n += read
                    }
                    String(buffer, 0, n).removePrefix("\uFEFF")
                }
            }
        }.onSuccess { setText(it) }.onFailure { show("Could not open the file.") }
    }

    private fun engine() = TextEngine(
        EngineOptions(
            pauses = state.value.settings.pauses,
            announceBrackets = state.value.settings.announceBrackets,
            pronunciations = dictionary.value.filterNot { it.hinglish }.associate { it.word to it.spoken },
            hinglish = dictionary.value.filter { it.hinglish }.associate { it.word to it.spoken },
        )
    )

    private fun process(): List<Segment> {
        val segments = engine().process(state.value.text)
        state.update { it.copy(segments = segments, message = if (segments.isEmpty()) "There is nothing to read." else null) }
        return segments
    }

    fun play() = voice.speak(process(), state.value.settings.speed)
    fun stop() = voice.stop()

    fun repeatSentence() {
        val current = state.value.segments.getOrNull(playback.value.segment) ?: return
        val sentence = state.value.segments.filter { it.sentence == current.sentence }
        state.update { it.copy(segments = sentence) }
        voice.speak(sentence, state.value.settings.speed)
    }

    /** Sentences for practice and dictation: the original text paired with its segments. */
    fun sentences(): List<Pair<String, List<Segment>>> {
        val text = state.value.text
        return engine().process(text).groupBy { it.sentence }.values.mapNotNull { group ->
            val words = group.filterNot { it.heading }.flatMap { it.words }.filter { it.start >= 0 }
            if (words.isEmpty()) null
            else text.substring(words.minOf { it.start }, words.maxOf { it.end })
                .replace(Regex("\\{[^\\}]*\\}"), "") to group
        }
    }

    fun speakSentence(segments: List<Segment>) {
        state.update { it.copy(segments = segments) }
        voice.speak(segments, state.value.settings.speed)
    }

    fun checkGrammar() = state.update { it.copy(suggestions = Grammar.check(it.text)) }

    fun accept(s: Suggestion) {
        val before = state.value.text
        setText(Grammar.apply(before, s))
        state.update { it.copy(undoText = before, suggestions = Grammar.check(it.text)) }
    }

    fun dismissSuggestions() = state.update { it.copy(suggestions = null) }
    fun undo() { state.value.undoText?.let { setText(it) } }

    fun export(uri: Uri) = viewModelScope.launch {
        val app = getApplication<Application>()
        val segments = process()
        if (segments.isEmpty()) return@launch
        state.update { it.copy(exporting = true) }
        val temp = File(app.cacheDir, "lesson.wav")
        try {
            voice.export(segments, state.value.settings.speed, temp)
            withContext(Dispatchers.IO) {
                app.contentResolver.openOutputStream(uri)!!.use { out -> temp.inputStream().use { it.copyTo(out) } }
            }
            show("Audio saved.")
        } catch (e: Exception) {
            show("Export failed: ${e.message}")
        } finally {
            temp.delete()
            state.update { it.copy(exporting = false) }
        }
    }

    fun saveLesson() = viewModelScope.launch {
        val text = state.value.text
        if (text.isBlank()) return@launch
        val title = text.lineSequence().first { it.isNotBlank() }.replace(Regex("\\{[^\\}]*\\}|#"), "").trim().take(40)
        dao.add(Lesson(title = title.ifEmpty { "Lesson" }, text = text))
        show("Lesson saved.")
    }

    fun delete(lesson: Lesson) = viewModelScope.launch { dao.delete(lesson) }
    fun addEntry(word: String, spoken: String, hinglish: Boolean) = viewModelScope.launch {
        if (word.isNotBlank() && spoken.isNotBlank()) dao.put(DictEntry(word.trim(), spoken.trim(), hinglish))
    }
    fun delete(entry: DictEntry) = viewModelScope.launch { dao.delete(entry) }

    fun show(message: String) = state.update { it.copy(message = message) }

    fun setSettings(s: Settings) {
        state.update { it.copy(settings = s) }
        val p = s.pauses
        prefs.edit()
            .putFloat("speed", s.speed).putBoolean("brackets", s.announceBrackets)
            .putBoolean("dark", s.dark).putBoolean("large", s.largeText)
            .putString("pauses", listOf(p.comma, p.semicolon, p.stop, p.heading, p.paragraph, p.dash, p.bracket).joinToString(","))
            .apply()
    }

    private fun load(): Settings {
        val v = prefs.getString("pauses", null)?.split(',')?.mapNotNull { it.toIntOrNull() }
        return Settings(
            speed = prefs.getFloat("speed", 1f),
            pauses = if (v?.size == 7) PauseSettings(v[0], v[1], v[2], v[3], v[4], v[5], v[6]) else PauseSettings(),
            announceBrackets = prefs.getBoolean("brackets", false),
            dark = prefs.getBoolean("dark", false),
            largeText = prefs.getBoolean("large", false),
        )
    }

    override fun onCleared() = voice.shutdown()
}
