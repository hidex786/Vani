package `in`.vaani.teacher.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.vaani.engine.Dictation
import `in`.vaani.engine.Emotion
import `in`.vaani.engine.Lang
import `in`.vaani.engine.PauseSettings

private val TABS = listOf("Read", "Practice", "Lessons", "Dictionary", "Settings", "AI prompt")

@Composable
fun App(vm: MainViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val density = LocalDensity.current
    val scale = if (state.settings.largeText) 1.3f else 1f
    var tab by rememberSaveable { mutableIntStateOf(0) }

    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * scale)) {
        MaterialTheme(colorScheme = if (state.settings.dark) darkColorScheme() else lightColorScheme()) {
            Surface(Modifier.fillMaxSize()) {
                Column(Modifier.safeDrawingPadding()) {
                    ScrollableTabRow(selectedTabIndex = tab, edgePadding = 0.dp) {
                        TABS.forEachIndexed { i, name ->
                            Tab(selected = tab == i, onClick = { vm.stop(); tab = i }, text = { Text(name) })
                        }
                    }
                    state.message?.let { Text(it, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.primary) }
                    when (tab) {
                        0 -> ReadScreen(vm, state)
                        1 -> PracticeScreen(vm, state)
                        2 -> LessonsScreen(vm) { tab = 0 }
                        3 -> DictionaryScreen(vm)
                        4 -> SettingsScreen(vm, state.settings)
                        else -> PromptScreen(vm)
                    }
                }
            }
        }
    }
}

@Composable
private fun Page(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    content = content,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadScreen(vm: MainViewModel, state: UiState) = Page {
    val playback by vm.playback.collectAsStateWithLifecycle()
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::openFile) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/wav")) { it?.let(vm::export) }
    val emotion = state.segments.getOrNull(playback.segment)?.emotion ?: Emotion.NORMAL

    Avatar(playback.playing, playback.word, emotion, Modifier.align(Alignment.CenterHorizontally))
    playback.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

    if (playback.playing) {
        val mark = SpanStyle(background = Color(0xFFFFD54F), color = Color.Black)
        Text(buildAnnotatedString {
            append(state.text)
            playback.highlight?.let { if (it.last < state.text.length) addStyle(mark, it.first, it.last + 1) }
        }, Modifier.fillMaxWidth())
    } else {
        OutlinedTextField(
            state.text, vm::setText, Modifier.fillMaxWidth(),
            label = { Text("Type or paste Hindi / English text") }, minLines = 8, maxLines = 16,
        )
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { if (playback.playing) vm.stop() else vm.play() }, enabled = !state.exporting) {
            Text(if (playback.playing) "Stop" else "Play")
        }
        OutlinedButton(onClick = vm::repeatSentence, enabled = playback.playing) { Text("Repeat sentence") }
        OutlinedButton(onClick = { open.launch(arrayOf("text/plain")) }) { Text("Open .txt") }
        OutlinedButton(onClick = { vm.saveLesson() }) { Text("Save lesson") }
        OutlinedButton(onClick = vm::checkGrammar) { Text("Suggestions") }
        OutlinedButton(onClick = { save.launch("lesson.wav") }, enabled = !state.exporting) {
            Text(if (state.exporting) "Exporting…" else "Export audio")
        }
        if (state.undoText != null) TextButton(onClick = vm::undo) { Text("Undo change") }
    }
    Text("Speed %.1f× (applies from the next Play)".format(state.settings.speed))
    Slider(state.settings.speed, { vm.setSettings(state.settings.copy(speed = it)) }, valueRange = 0.5f..1.8f)

    state.suggestions?.let { list ->
        Text(if (list.isEmpty()) "No suggestions. Only basic rules are checked." else "Suggestions")
        list.take(20).forEach { s ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    val context = state.text.substring(maxOf(0, s.start - 15), minOf(state.text.length, s.end + 15))
                    Text("…$context…")
                    Text("${s.reason} → “${s.replacement}”")
                    TextButton(onClick = { vm.accept(s) }) { Text("Accept") }
                }
            }
        }
        TextButton(onClick = vm::dismissSuggestions) { Text("Close suggestions") }
    }
}

@Composable
private fun PracticeScreen(vm: MainViewModel, state: UiState) = Page {
    val sentences = remember(state.text) { vm.sentences() }
    var index by rememberSaveable(state.text) { mutableIntStateOf(0) }
    var dictation by rememberSaveable { mutableStateOf(false) }
    var typed by rememberSaveable(state.text, index, dictation) { mutableStateOf("") }
    var checked by rememberSaveable(state.text, index, dictation) { mutableStateOf(false) }
    val playback by vm.playback.collectAsStateWithLifecycle()

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(!dictation, { dictation = false }, { Text("Practice") })
        FilterChip(dictation, { dictation = true }, { Text("Dictation") })
    }
    val current = sentences.getOrNull(index)
    if (current == null) {
        Text("Add some text on the Read tab first.")
        return@Page
    }
    val (original, segments) = current
    Avatar(playback.playing, playback.word, segments.first().emotion, Modifier.align(Alignment.CenterHorizontally))
    Text("Sentence ${index + 1} of ${sentences.size}")
    playback.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    Button(onClick = { vm.speakSentence(segments) }) { Text("Listen") }
    if (dictation) {
        OutlinedTextField(typed, { typed = it; checked = false }, Modifier.fillMaxWidth(), label = { Text("Type what you hear") })
        Button(onClick = { checked = true }) { Text("Check") }
        if (checked) Text("Score ${Dictation.score(original, typed)}%\n$original")
    } else {
        Text(original, style = MaterialTheme.typography.headlineSmall)
        Text("Listen, then say the sentence aloud yourself.")
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { vm.stop(); index-- }, enabled = index > 0) { Text("Previous") }
        OutlinedButton(onClick = { vm.stop(); index++ }, enabled = index < sentences.lastIndex) { Text("Next") }
    }
}

@Composable
private fun LessonsScreen(vm: MainViewModel, opened: () -> Unit) = Page {
    val lessons by vm.lessons.collectAsStateWithLifecycle()
    if (lessons.isEmpty()) Text("No saved lessons yet.")
    lessons.forEach { lesson ->
        Card(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(lesson.title, Modifier.weight(1f))
                TextButton(onClick = { vm.setText(lesson.text); opened() }) { Text("Open") }
                TextButton(onClick = { vm.delete(lesson) }) { Text("Delete") }
            }
        }
    }
}

@Composable
private fun DictionaryScreen(vm: MainViewModel) = Page {
    val entries by vm.dictionary.collectAsStateWithLifecycle()
    var word by rememberSaveable { mutableStateOf("") }
    var spoken by rememberSaveable { mutableStateOf("") }
    var hinglish by rememberSaveable { mutableStateOf(false) }

    OutlinedTextField(word, { word = it }, Modifier.fillMaxWidth(), label = { Text("Written word") })
    OutlinedTextField(spoken, { spoken = it }, Modifier.fillMaxWidth(),
        label = { Text(if (hinglish) "Hindi in Devanagari" else "Say it as") })
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Switch(hinglish, { hinglish = it })
        Text("Romanised Hindi (Hinglish)")
    }
    Button(onClick = { vm.addEntry(word, spoken, hinglish); word = ""; spoken = "" }) { Text("Save word") }
    entries.forEach { e ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${e.word} → ${e.spoken}", Modifier.weight(1f))
            TextButton(onClick = { vm.delete(e) }) { Text("Delete") }
        }
    }
}

@Composable
private fun SettingsScreen(vm: MainViewModel, s: Settings) = Page {
    @Composable
    fun toggle(label: String, value: Boolean, change: (Boolean) -> Unit) =
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Switch(value, change)
            Text(label)
        }

    @Composable
    fun pause(label: String, value: Int, change: (Int) -> PauseSettings) {
        Text("$label: $value ms")
        Slider(value.toFloat(), { vm.setSettings(s.copy(pauses = change(it.toInt() / 50 * 50))) }, valueRange = 0f..2000f)
    }

    toggle("Dark mode", s.dark) { vm.setSettings(s.copy(dark = it)) }
    toggle("Large text", s.largeText) { vm.setSettings(s.copy(largeText = it)) }
    toggle("Announce brackets", s.announceBrackets) { vm.setSettings(s.copy(announceBrackets = it)) }
    val p = s.pauses
    pause("Comma / अल्प विराम", p.comma) { p.copy(comma = it) }
    pause("Semicolon and colon / अर्ध विराम", p.semicolon) { p.copy(semicolon = it) }
    pause("Full stop, ? and ! / पूर्ण विराम", p.stop) { p.copy(stop = it) }
    pause("Heading / शीर्षक", p.heading) { p.copy(heading = it) }
    pause("Paragraph / अनुच्छेद", p.paragraph) { p.copy(paragraph = it) }
    pause("Dash", p.dash) { p.copy(dash = it) }
    pause("Bracket", p.bracket) { p.copy(bracket = it) }
    TextButton(onClick = { vm.setSettings(s.copy(pauses = PauseSettings())) }) { Text("Reset pauses") }
}

@Composable
private fun PromptScreen(vm: MainViewModel) = Page {
    var topic by rememberSaveable { mutableStateOf("") }
    var level by rememberSaveable { mutableStateOf("") }
    var language by rememberSaveable { mutableStateOf(Lang.EN) }
    val clipboard = LocalClipboardManager.current
    val prompt = "Write about ${topic.ifBlank { "[TOPIC]" }} in ${if (language == Lang.HI) "Hindi" else "English"} " +
        "for ${level.ifBlank { "[class/level]" }}. Use correct grammar and punctuation, clear headings, " +
        "numbered points, and one emotion tag such as {calm} or {excited} before each section. " +
        "Use curly brackets only for emotion. Write dates as DD/MM/YYYY."

    OutlinedTextField(topic, { topic = it }, Modifier.fillMaxWidth(), label = { Text("Topic") })
    OutlinedTextField(level, { level = it }, Modifier.fillMaxWidth(), label = { Text("Class or level") })
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(language == Lang.EN, { language = Lang.EN }, { Text("English") })
        FilterChip(language == Lang.HI, { language = Lang.HI }, { Text("Hindi") })
    }
    Card { Text(prompt, Modifier.padding(12.dp)) }
    Button(onClick = { clipboard.setText(AnnotatedString(prompt)); vm.show("Prompt copied.") }) { Text("Copy AI prompt") }
}
