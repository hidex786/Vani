package `in`.vaani.teacher.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.vaani.engine.Dictation
import `in`.vaani.engine.Quiz
import `in`.vaani.engine.Table
import `in`.vaani.teacher.data.Settings
import `in`.vaani.teacher.speech.PlayerState

private val MARK = SpanStyle(background = Color(0xFFFFD54F), color = Color.Black)

@Composable
fun LearnScreen(vm: MainViewModel, state: UiState, settings: Settings) {
    val editor = state.editor
    if (editor != null) EditorScreen(vm, editor) else ReaderScreen(vm, state, settings)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorScreen(vm: MainViewModel, editor: Editor) = Page {
    OutlinedTextField(
        editor.text, vm::type, Modifier.fillMaxWidth(),
        label = { Text(tr("Type or paste Hindi / English text", "हिंदी या अंग्रेज़ी पाठ लिखें या चिपकाएँ")) },
        minLines = 10, maxLines = 18,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = vm::doneEditing) { Text(tr("Done", "हो गया")) }
        OutlinedButton(onClick = vm::cancelEdit) { Text(tr("Cancel", "रद्द करें")) }
        OutlinedButton(onClick = vm::checkGrammar) { Text(tr("Suggestions", "सुझाव")) }
        if (editor.undo != null) TextButton(onClick = vm::undo) { Text(tr("Undo", "वापस")) }
    }
    editor.suggestions?.let { list ->
        Text(if (list.isEmpty()) tr("No suggestions. Only basic rules are checked.", "कोई सुझाव नहीं। केवल सामान्य नियम जाँचे जाते हैं।")
        else tr("Suggestions (optional)", "सुझाव (वैकल्पिक)"))
        list.take(20).forEach { s ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("…" + editor.text.substring(maxOf(0, s.start - 15), minOf(editor.text.length, s.end + 15)) + "…")
                    Text("${s.reason} → “${s.replacement}”")
                    TextButton(onClick = { vm.accept(s) }) { Text(tr("Accept", "मानें")) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReaderScreen(vm: MainViewModel, state: UiState, settings: Settings) {
    val page by vm.player.state.collectAsStateWithLifecycle()
    val playback by vm.player.playback.collectAsStateWithLifecycle()
    var dictation by rememberSaveable { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { vm.importFiles(it) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/wav")) { it?.let(vm::export) }
    val segment = page.segments.getOrNull(if (playback.playing) playback.segment else page.position)
    val playing = playback.playing

    Column(Modifier.fillMaxSize()) {
        if (settings.showAvatar) {
            Avatar(playing, playback.word, segment, state.reaction, Modifier.fillMaxWidth().height(240.dp))
        }
        playback.error?.let { Text(it, Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.error) }
        Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            FilledTonalButton(onClick = { vm.player.sentence(-1) }, Modifier.label(tr("Previous sentence", "पिछला वाक्य"))) { Text("⏮", fontSize = 20.sp) }
            Button(onClick = { if (playing) vm.player.pause() else vm.player.play() },
                Modifier.height(64.dp).width(112.dp).label(if (playing) tr("Pause", "रोकें") else tr("Play", "चलाएँ")),
                enabled = !state.busy && page.doc != null) { Text(if (playing) "⏸" else "▶", fontSize = 28.sp) }
            FilledTonalButton(onClick = { vm.player.sentence(1) }, Modifier.label(tr("Next sentence", "अगला वाक्य"))) { Text("⏭", fontSize = 20.sp) }
            FilledTonalButton(onClick = { vm.player.sentence(0) }, Modifier.label(tr("Repeat sentence", "वाक्य दोहराएँ"))) { Text("🔁", fontSize = 20.sp) }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { vm.newText() }) { Text(tr("New", "नया")) }
                OutlinedButton(onClick = { clipboard.getText()?.let { vm.newText(it.text) } }) { Text(tr("Paste", "चिपकाएँ")) }
                OutlinedButton(onClick = { open.launch(arrayOf("text/plain")) }) { Text(tr("Open .txt", ".txt खोलें")) }
                if (page.doc != null) {
                    OutlinedButton(onClick = vm::edit) { Text(tr("Edit", "बदलें")) }
                    OutlinedButton(onClick = { vm.addBookmark() }) { Text(tr("Bookmark", "बुकमार्क")) }
                    OutlinedButton(onClick = { save.launch("lesson.wav") }, enabled = !state.busy) { Text(tr("Export audio", "ऑडियो सहेजें")) }
                    FilterChip(dictation, { dictation = !dictation; vm.player.pause() }, { Text(tr("Dictation", "श्रुतलेख")) })
                }
            }
            Text(tr("Speed", "गति") + " %.1f×".format(settings.speed))
            Slider(settings.speed, { vm.setSettings(settings.copy(speed = it)) }, valueRange = 0.5f..1.8f,
                onValueChangeFinished = { if (playing) vm.player.play() })
            if (page.pageCount > 1) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { vm.player.goToPage(page.page - 1) }, enabled = page.page > 0) { Text("◀") }
                    var drag by remember(page.page) { mutableStateOf(page.page.toFloat()) }
                    Column(Modifier.weight(1f)) {
                        Text(tr("Part", "भाग") + " ${drag.toInt() + 1} / ${page.pageCount}")
                        Slider(drag, { drag = it }, valueRange = 0f..(page.pageCount - 1).toFloat(),
                            onValueChangeFinished = { vm.player.goToPage(drag.toInt()) })
                    }
                    TextButton(onClick = { vm.player.goToPage(page.page + 1) }, enabled = page.page < page.pageCount - 1) { Text("▶") }
                }
            }
            when {
                page.doc == null -> Text(tr("Type, paste or open a text to begin.", "शुरू करने के लिए पाठ लिखें, चिपकाएँ या खोलें।"))
                dictation -> DictationCard(vm, page)
                else -> {
                    val highlight = playback.highlight.takeIf { playing }
                    val cell = if (playing) segment?.cell else null
                    PageText(page.text, highlight, cell)
                }
            }
        }
    }
}

private fun Modifier.label(text: String) = semantics { contentDescription = text }

/** The page with quiz answers hidden, tables as grids and the spoken words highlighted. */
@Composable
private fun PageText(text: String, highlight: IntRange?, cell: `in`.vaani.engine.CellRef?) {
    val shown = remember(text) { Quiz.mask(text) }
    val tables = remember(text) { Table.findAll(text) }
    var from = 0
    for (table in tables) {
        if (table.start > from) TextRun(shown, from, table.start, highlight)
        Grid(table, cell?.takeIf { it.table == table.start })
        // Skip over the source lines of the table.
        val end = Regex("\\(\\s*end table\\s*\\)", RegexOption.IGNORE_CASE).find(shown, table.start)
        from = if (end == null) shown.length else end.range.last + 1
    }
    if (from < shown.length) TextRun(shown, from, shown.length, highlight)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TextRun(text: String, start: Int, end: Int, highlight: IntRange?) {
    val part = text.substring(start, end)
    val mark = highlight?.takeIf { it.first >= start && it.last < end }
    val view = remember { BringIntoViewRequester() }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    LaunchedEffect(mark) {
        val result = layout
        if (mark != null && result != null && mark.first - start < result.layoutInput.text.length) {
            view.bringIntoView(result.getBoundingBox(mark.first - start))
        }
    }
    Text(
        buildAnnotatedString {
            append(part)
            if (mark != null) addStyle(MARK, mark.first - start, mark.last - start + 1)
        },
        Modifier.fillMaxWidth().bringIntoViewRequester(view),
        style = MaterialTheme.typography.bodyLarge,
        onTextLayout = { layout = it },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Grid(table: Table, current: `in`.vaani.engine.CellRef?) {
    val columns = table.rows.maxOfOrNull { it.size } ?: return
    val line = MaterialTheme.colorScheme.outline
    Column(Modifier.horizontalScroll(rememberScrollState())) {
        table.rows.forEachIndexed { r, row ->
            Row {
                for (c in 0 until columns) {
                    val on = current?.row == r && current.column == c
                    val view = remember { BringIntoViewRequester() }
                    LaunchedEffect(on) { if (on) view.bringIntoView() }
                    Text(
                        row.getOrElse(c) { "" },
                        Modifier.width(112.dp).bringIntoViewRequester(view).border(1.dp, line)
                            .background(if (on) MARK.background else Color.Transparent).padding(8.dp),
                        color = if (on) Color.Black else Color.Unspecified,
                        fontWeight = if (r == 0) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

/** Plays a sentence without showing it; the learner types what was heard. */
@Composable
private fun DictationCard(vm: MainViewModel, page: PlayerState) {
    val sentences = remember(page.segments) {
        page.segments.filter { !it.heading && it.words.any { w -> w.start >= 0 } }.groupBy { it.sentence }.values.toList()
    }
    var index by remember(page.segments) { mutableStateOf(0) }
    var typed by remember(page.segments, index) { mutableStateOf("") }
    var checked by remember(page.segments, index) { mutableStateOf(false) }
    val group = sentences.getOrNull(index) ?: return
    val words = group.flatMap { it.words }.filter { it.start >= 0 }
    val original = page.text.substring(words.minOf { it.start }, words.maxOf { it.end }).replace(Regex("\\{[^}]*\\}"), "")

    Text(tr("Sentence", "वाक्य") + " ${index + 1} / ${sentences.size}")
    // Only the written words are spoken, so that they match what is checked.
    Button(onClick = { vm.player.say(group.map { s -> s.copy(words = s.words.filter { it.start >= 0 }) }) }) { Text(tr("Listen", "सुनें")) }
    OutlinedTextField(typed, { typed = it; checked = false }, Modifier.fillMaxWidth(),
        label = { Text(tr("Type what you hear", "जो सुनें वही लिखें")) })
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { checked = true }) { Text(tr("Check", "जाँचें")) }
        OutlinedButton(onClick = { index-- }, enabled = index > 0) { Text("◀") }
        OutlinedButton(onClick = { index++ }, enabled = index < sentences.lastIndex) { Text("▶") }
    }
    if (checked) Text("${Dictation.score(original, typed)}%\n$original")
}
