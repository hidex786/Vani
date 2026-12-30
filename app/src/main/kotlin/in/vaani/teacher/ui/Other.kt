package `in`.vaani.teacher.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.vaani.engine.PauseSettings
import `in`.vaani.engine.Prompts
import `in`.vaani.engine.TeacherStyle
import `in`.vaani.teacher.data.Settings

@Composable
fun PromptScreen(vm: MainViewModel) = Page {
    var topic by rememberSaveable { mutableStateOf("") }
    var level by rememberSaveable { mutableStateOf("") }
    var source by rememberSaveable { mutableStateOf("") }
    var hindi by rememberSaveable { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val language = if (hindi) "Hindi" else "English"
    val copied = tr("Prompt copied.", "प्रॉम्प्ट कॉपी हो गया।")

    fun copy(prompt: String) {
        clipboard.setText(AnnotatedString(prompt))
        vm.show(copied)
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(!hindi, { hindi = false }, { Text("English") })
        FilterChip(hindi, { hindi = true }, { Text("हिंदी") })
    }
    Text(tr("Lesson", "पाठ"), style = MaterialTheme.typography.titleMedium)
    OutlinedTextField(topic, { topic = it }, Modifier.fillMaxWidth(), label = { Text(tr("Topic", "विषय")) })
    OutlinedTextField(level, { level = it }, Modifier.fillMaxWidth(), label = { Text(tr("Class or level", "कक्षा या स्तर")) })
    Card { Text(Prompts.lesson(topic, language, level), Modifier.padding(12.dp)) }
    Button(onClick = { copy(Prompts.lesson(topic, language, level)) }) { Text(tr("Copy", "कॉपी करें")) }

    HorizontalDivider()
    Text(tr("Quiz", "क्विज़"), style = MaterialTheme.typography.titleMedium)
    OutlinedTextField(source, { source = it }, Modifier.fillMaxWidth(), label = { Text(tr("Text for the questions", "प्रश्नों के लिए पाठ")) }, maxLines = 6)
    Card { Text(Prompts.quiz(language, ""), Modifier.padding(12.dp)) }
    Button(onClick = { copy(Prompts.quiz(language, source)) }) { Text(tr("Copy", "कॉपी करें")) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(vm: MainViewModel, opened: () -> Unit) = Page {
    val docs by vm.docs.collectAsStateWithLifecycle()
    val bookmarks by vm.bookmarks.collectAsStateWithLifecycle()
    val entries by vm.dictionary.collectAsStateWithLifecycle()
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) {
        if (it.isNotEmpty()) { vm.importFiles(it); opened() }
    }
    var word by rememberSaveable { mutableStateOf("") }
    var spoken by rememberSaveable { mutableStateOf("") }
    var hinglish by rememberSaveable { mutableStateOf(false) }

    Button(onClick = { open.launch(arrayOf("text/plain")) }) { Text(tr("Open .txt files", ".txt फ़ाइलें खोलें")) }
    if (docs.isEmpty()) Text(tr("Nothing saved yet.", "अभी कुछ सहेजा नहीं है।"))
    docs.forEach { doc ->
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text(doc.title, style = MaterialTheme.typography.titleMedium)
                Text("${doc.chars} " + tr("characters", "अक्षर") + " · " + tr("part", "भाग") + " ${doc.page + 1}/${doc.pages}")
                FlowRow {
                    TextButton(onClick = { vm.player.open(doc.id); vm.cancelEdit(); opened() }) { Text(tr("Open", "खोलें")) }
                    TextButton(onClick = { vm.delete(doc) }) { Text(tr("Delete", "हटाएँ")) }
                }
                bookmarks.filter { it.docId == doc.id }.forEach { b ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { vm.player.open(doc.id, b.page, b.segment); vm.cancelEdit(); opened() }, Modifier.weight(1f)) {
                            Text("🔖 " + b.label)
                        }
                        TextButton(onClick = { vm.delete(b) }) { Text("✘") }
                    }
                }
            }
        }
    }

    HorizontalDivider()
    Text(tr("Pronunciation dictionary", "उच्चारण कोश"), style = MaterialTheme.typography.titleMedium)
    OutlinedTextField(word, { word = it }, Modifier.fillMaxWidth(), label = { Text(tr("Written word", "लिखा शब्द")) })
    OutlinedTextField(spoken, { spoken = it }, Modifier.fillMaxWidth(),
        label = { Text(if (hinglish) tr("Hindi in Devanagari", "देवनागरी में") else tr("Say it as", "ऐसे बोलें")) })
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Switch(hinglish, { hinglish = it })
        Text("Hinglish")
    }
    Button(onClick = { vm.addEntry(word, spoken, hinglish); word = ""; spoken = "" }) { Text(tr("Save word", "शब्द सहेजें")) }
    entries.forEach { e ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${e.word} → ${e.spoken}", Modifier.weight(1f))
            TextButton(onClick = { vm.delete(e) }) { Text(tr("Delete", "हटाएँ")) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: MainViewModel, s: Settings) = Page {
    val context = LocalContext.current
    val saved = tr("Avatar saved. Reopen the Learn tab.", "अवतार सहेजा गया। सीखें टैब दोबारा खोलें।")
    val model = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching { importAvatar(context, uri) }.onSuccess { vm.show(saved) }.onFailure { vm.show(it.message) }
    }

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

    toggle("हिंदी interface", s.hindiUi) { vm.setSettings(s.copy(hindiUi = it)) }
    toggle(tr("Dark mode (also follows the phone)", "डार्क मोड (फ़ोन के अनुसार भी)"), s.dark) { vm.setSettings(s.copy(dark = it)) }
    Text(tr("Text size", "अक्षर का आकार") + " %.0f%%".format(s.textScale * 100))
    Slider(s.textScale, { vm.setSettings(s.copy(textScale = it)) }, valueRange = 0.8f..1.8f)

    Text(tr("Teacher style (adds and / so / okay)", "शिक्षक शैली (और / तो / अच्छा)"))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val names = listOf(tr("Off", "बंद"), tr("Low", "कम"), tr("Medium", "मध्यम"))
        TeacherStyle.entries.forEachIndexed { i, style ->
            FilterChip(s.teacherStyle == style, { vm.setSettings(s.copy(teacherStyle = style)) }, { Text(names[i]) })
        }
    }
    toggle(tr("Exact reading (no added words)", "ज्यों का त्यों पढ़ें"), s.exactReading) { vm.setSettings(s.copy(exactReading = it)) }
    toggle(tr("Name the brackets", "कोष्ठक के नाम बोलें"), s.announceBrackets) { vm.setSettings(s.copy(announceBrackets = it)) }
    Text(tr("Emotion strength", "भाव की तीव्रता") + " ${s.intensity}")
    Slider(s.intensity.toFloat(), { vm.setSettings(s.copy(intensity = it.toInt())) }, valueRange = 0f..100f)

    HorizontalDivider()
    val p = s.pauses
    pause("Comma / अल्प विराम", p.comma) { p.copy(comma = it) }
    pause("Semicolon, colon / अर्ध विराम", p.semicolon) { p.copy(semicolon = it) }
    pause("Full stop, ? ! / पूर्ण विराम", p.stop) { p.copy(stop = it) }
    pause("Dash / निर्देशक", p.dash) { p.copy(dash = it) }
    pause("Heading / शीर्षक", p.heading) { p.copy(heading = it) }
    pause("Paragraph / अनुच्छेद", p.paragraph) { p.copy(paragraph = it) }
    pause("Bracket / कोष्ठक", p.bracket) { p.copy(bracket = it) }
    TextButton(onClick = { vm.setSettings(s.copy(pauses = PauseSettings())) }) { Text(tr("Reset pauses", "विराम पहले जैसे करें")) }

    HorizontalDivider()
    toggle(tr("Show the teacher", "शिक्षक दिखाएँ"), s.showAvatar) { vm.setSettings(s.copy(showAvatar = it)) }
    OutlinedButton(onClick = { model.launch(arrayOf("*/*")) }) { Text(tr("Use my own .vrm model", "अपना .vrm मॉडल चुनें")) }
    TextButton(onClick = { customAvatar(context).delete(); vm.show(saved) }) { Text(tr("Use the built-in model", "पहले वाला मॉडल")) }
    Text("Built-in model: VRM1_Constraint_Twist_Sample © 2022 pixiv Inc., VRM Public License 1.0.", style = MaterialTheme.typography.bodySmall)
    TextButton(onClick = { vm.setSettings(s.copy(guideSeen = false)) }) { Text(tr("Show the guide again", "गाइड फिर दिखाएँ")) }
}
