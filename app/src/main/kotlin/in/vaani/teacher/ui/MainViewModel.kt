package `in`.vaani.teacher.ui

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import `in`.vaani.engine.Gesture
import `in`.vaani.engine.Grammar
import `in`.vaani.engine.Question
import `in`.vaani.engine.Quiz
import `in`.vaani.engine.Segment
import `in`.vaani.engine.Suggestion
import `in`.vaani.engine.TextEngine
import `in`.vaani.teacher.VaaniApp
import `in`.vaani.teacher.data.Bookmark
import `in`.vaani.teacher.data.DictEntry
import `in`.vaani.teacher.data.Doc
import `in`.vaani.teacher.data.Settings
import java.io.File
import java.io.Reader
import java.io.StringReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Texts longer than this can be read and listened to, but not edited on the phone. */
const val EDIT_LIMIT = 50_000L

/** A longer text would make a WAV file of hundreds of megabytes. */
private const val EXPORT_LIMIT = 30_000L

data class Editor(val id: Long?, val text: String, val suggestions: List<Suggestion>? = null, val undo: String? = null)

data class QuizRun(
    val sets: List<List<Question>>,
    val set: Int = 0,
    /** The questions on screen: the current set, or its mistakes when reviewing. */
    val questions: List<Question>,
    val index: Int = 0,
    val chosen: Map<Int, Int> = emptyMap(),
    val finished: Boolean = false,
) {
    val score get() = chosen.count { (i, c) -> questions[i].answer == c }
    val mistakes get() = questions.filterIndexed { i, q -> chosen[i] != q.answer }
}

/** A movement asked for by the screen; [id] changes each time so repeats are seen. */
data class Reaction(val id: Int = 0, val gesture: Gesture = Gesture.NONE)

data class UiState(
    val editor: Editor? = null,
    val quiz: QuizRun? = null,
    val message: String? = null,
    val busy: Boolean = false,
    val reaction: Reaction = Reaction(),
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val vaani = app as VaaniApp
    private val dao = vaani.dao
    val player = vaani.player
    private val store = player.store

    val settings = vaani.settings.flow
    val docs = dao.docs().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val bookmarks = dao.bookmarks().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val dictionary = dao.dictionary().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val state = MutableStateFlow(UiState())

    init {
        if (player.state.value.doc == null && vaani.settings.lastDoc > 0) player.open(vaani.settings.lastDoc)
        wave()
    }

    fun setSettings(s: Settings) = vaani.settings.set(s)
    fun show(message: String?) = state.update { it.copy(message = message) }
    private fun tr(en: String, hi: String) = if (settings.value.hindiUi) hi else en
    private fun react(g: Gesture) = state.update { it.copy(reaction = Reaction(it.reaction.id + 1, g)) }
    fun wave() = react(Gesture.WAVE)

    // Documents

    private fun titleOf(text: String) = text.lineSequence()
        .map { it.replace(Regex("\\{[^}]*\\}|#"), "").trim() }
        .firstOrNull { it.isNotEmpty() && !it.startsWith("(") && !it.startsWith("Answer") && !it.startsWith("उत्तर") }
        ?.take(40) ?: "Lesson"

    /** Stores a new document, or replaces the text of an edited one. */
    private suspend fun save(id: Long?, title: String?, open: () -> Reader): Long {
        val docId = id ?: dao.add(Doc(title = title ?: "Lesson"))
        val (pages, chars, heading) = withContext(Dispatchers.IO) {
            val pages = open().use { store.write(docId, it) }
            var chars = 0L
            for (p in pages) chars += store.read(docId, p).length
            Triple(pages, chars, pages.firstOrNull()?.let { titleOf(store.read(docId, it)) })
        }
        dao.update(Doc(id = docId, title = title ?: heading ?: "Lesson", chars = chars, pages = pages.size))
        return docId
    }

    fun importFiles(uris: List<Uri>) = viewModelScope.launch {
        if (uris.isEmpty()) return@launch
        state.update { it.copy(busy = true) }
        val app = getApplication<Application>()
        val ids = uris.mapNotNull { uri ->
            runCatching {
                val name = app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { if (it.moveToFirst()) it.getString(0) else null }
                save(null, name?.removeSuffix(".txt")) { store.reader(app.contentResolver.openInputStream(uri)!!) }
            }.onFailure { show(tr("Could not open a file.", "एक फ़ाइल नहीं खुल सकी।")) }.getOrNull()
        }
        state.update { it.copy(busy = false, editor = null) }
        player.openAll(ids)
    }

    fun newText(text: String = "") {
        player.pause()
        if (Quiz.parse(text).questions.isNotEmpty()) {
            // Saved without opening the editor, which would show the answers.
            viewModelScope.launch {
                val id = save(null, null) { StringReader(text) }
                state.update { it.copy(editor = null) }
                player.open(id, 0, 0)
            }
            return
        }
        state.update { it.copy(editor = Editor(null, text)) }
    }

    fun edit() {
        val doc = player.state.value.doc ?: return newText()
        if (doc.chars > EDIT_LIMIT) return show(tr("This text is too long to edit here.", "यह पाठ यहाँ बदलने के लिए बहुत लंबा है।"))
        player.pause()
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) { store.all(doc.id) }
            state.update { it.copy(editor = Editor(doc.id, text)) }
        }
    }

    fun type(text: String) = state.update { it.copy(editor = it.editor?.copy(text = text, suggestions = null)) }
    fun cancelEdit() = state.update { it.copy(editor = null) }

    fun doneEditing() {
        val editor = state.value.editor ?: return
        if (editor.text.isBlank()) return cancelEdit()
        viewModelScope.launch {
            val id = save(editor.id, null) { StringReader(editor.text) }
            state.update { it.copy(editor = null) }
            player.open(id, 0, 0)
        }
    }

    fun checkGrammar() = state.update { it.copy(editor = it.editor?.let { e -> e.copy(suggestions = Grammar.check(e.text)) }) }

    fun accept(s: Suggestion) = state.update {
        val e = it.editor ?: return@update it
        val text = Grammar.apply(e.text, s)
        it.copy(editor = e.copy(text = text, suggestions = Grammar.check(text), undo = e.text))
    }

    fun undo() = state.update { it.copy(editor = it.editor?.let { e -> e.copy(text = e.undo ?: e.text, undo = null, suggestions = null) }) }

    fun delete(doc: Doc) = viewModelScope.launch {
        player.close(doc.id)
        dao.deleteBookmarks(doc.id)
        dao.delete(doc)
        withContext(Dispatchers.IO) { store.delete(doc.id) }
    }

    fun addBookmark() = viewModelScope.launch {
        val s = player.state.value
        val doc = s.doc ?: return@launch
        val label = s.segments.getOrNull(s.position)?.text?.take(60) ?: return@launch
        dao.add(Bookmark(docId = doc.id, page = s.page, segment = s.position, label = label))
        show(tr("Bookmark added.", "बुकमार्क जुड़ गया।"))
    }

    fun delete(bookmark: Bookmark) = viewModelScope.launch { dao.delete(bookmark) }

    fun addEntry(word: String, spoken: String, hinglish: Boolean) = viewModelScope.launch {
        if (word.isNotBlank() && spoken.isNotBlank()) dao.put(DictEntry(word.trim(), spoken.trim(), hinglish))
    }

    fun delete(entry: DictEntry) = viewModelScope.launch { dao.delete(entry) }

    /** Saves the whole document, or only the current part of a long one. */
    fun export(uri: Uri) = viewModelScope.launch {
        val app = getApplication<Application>()
        val s = player.state.value
        val doc = s.doc ?: return@launch
        state.update { it.copy(busy = true) }
        val temp = File(app.cacheDir, "lesson.wav")
        try {
            val options = player.options()
            val segments = if (doc.chars > EXPORT_LIMIT) s.segments
            else withContext(Dispatchers.IO) { TextEngine(options).process(store.all(doc.id)) }
            player.export(segments, temp)
            withContext(Dispatchers.IO) {
                app.contentResolver.openOutputStream(uri)!!.use { out -> temp.inputStream().use { it.copyTo(out) } }
            }
            show(if (doc.chars > EXPORT_LIMIT) tr("Saved the current part only.", "केवल मौजूदा भाग सहेजा गया।")
            else tr("Audio saved.", "ऑडियो सहेजा गया।"))
        } catch (e: Exception) {
            show(tr("Export failed: ", "निर्यात नहीं हुआ: ") + e.message)
        } finally {
            temp.delete()
            state.update { it.copy(busy = false) }
        }
    }

    // Quiz

    // Quizzes are read exactly: no teacher-style words.
    private fun speakText(text: String) = player.say(TextEngine(player.options().copy(exactReading = true)).process(text))

    fun startQuiz(text: String) {
        val parsed = Quiz.parse(text)
        if (parsed.questions.isEmpty()) {
            return show(tr("No complete quiz found. Check the format on the Prompts tab.",
                "पूरी क्विज़ नहीं मिली। प्रॉम्प्ट टैब में प्रारूप देखें।"))
        }
        show(if (parsed.errors.isEmpty()) null
        else tr("${parsed.errors.size} incomplete question(s) were left out.", "${parsed.errors.size} अधूरे प्रश्न छोड़े गए।"))
        val sets = Quiz.sets(parsed.questions)
        state.update { it.copy(quiz = QuizRun(sets, questions = sets[0])) }
        readQuestion()
    }

    fun startQuizFromLesson() {
        val doc = player.state.value.doc ?: return show(tr("Open a lesson first.", "पहले कोई पाठ खोलें।"))
        viewModelScope.launch { startQuiz(withContext(Dispatchers.IO) { store.quizText(doc.id) }) }
    }

    fun startQuizFromFile(uri: Uri) = viewModelScope.launch {
        runCatching {
            withContext(Dispatchers.IO) {
                store.reader(getApplication<Application>().contentResolver.openInputStream(uri)!!).use { reader ->
                    val buffer = CharArray(500_000)
                    var n = 0
                    while (n < buffer.size) {
                        val read = reader.read(buffer, n, buffer.size - n)
                        if (read < 0) break
                        n += read
                    }
                    String(buffer, 0, n)
                }
            }
        }.onSuccess { startQuiz(it) }.onFailure { show(tr("Could not open the file.", "फ़ाइल नहीं खुल सकी।")) }
    }

    /** Reads the question and its options only, never the answer. */
    fun readQuestion() {
        val run = state.value.quiz ?: return
        val q = run.questions[run.index]
        // End the question with a mark so that a short one is not announced as a heading.
        val prompt = if (q.prompt.lastOrNull()?.let { it in "।॥.?!:" } == true) q.prompt else q.prompt + "?"
        speakText("{curious} " + prompt + "\n\n" + q.options.mapIndexed { i, o -> "${'A' + i}) $o" }.joinToString("\n"))
    }

    fun choose(option: Int) {
        val run = state.value.quiz ?: return
        if (run.index in run.chosen) return
        state.update { it.copy(quiz = run.copy(chosen = run.chosen + (run.index to option))) }
        val q = run.questions[run.index]
        val right = option == q.answer
        val hindi = q.prompt.any { it in 'ऀ'..'ॿ' }
        val verdict = if (right) (if (hindi) "{encouraging} सही जवाब।" else "{encouraging} Correct.")
        else (if (hindi) "{calm} यह सही नहीं है। सही जवाब है ${q.options[q.answer]}।"
        else "{calm} Not quite. The correct answer is ${q.options[q.answer]}.")
        speakText("$verdict ${q.explanation}")
        react(if (right) Gesture.CLAP else Gesture.THINK)
    }

    fun nextQuestion() {
        val run = state.value.quiz ?: return
        if (run.index < run.questions.lastIndex) {
            state.update { it.copy(quiz = run.copy(index = run.index + 1)) }
            readQuestion()
        } else {
            player.pause()
            state.update { it.copy(quiz = run.copy(finished = true)) }
            react(if (run.score * 2 >= run.questions.size) Gesture.THUMBS_UP else Gesture.EXPLAIN)
        }
    }

    private fun restart(set: Int, questions: List<Question>) {
        val run = state.value.quiz ?: return
        state.update { it.copy(quiz = QuizRun(run.sets, set, questions)) }
        readQuestion()
    }

    fun retry() { state.value.quiz?.let { restart(it.set, it.sets[it.set]) } }
    fun reviewMistakes() { state.value.quiz?.let { restart(it.set, it.mistakes) } }
    fun nextSet() { state.value.quiz?.let { restart(it.set + 1, it.sets[it.set + 1]) } }

    fun closeQuiz() {
        player.pause()
        state.update { it.copy(quiz = null) }
    }
}
