package `in`.vaani.teacher.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private val LIGHT = lightColorScheme(primary = Color(0xFF5B4BC4), secondary = Color(0xFFB4532A), tertiary = Color(0xFF1B7F5B))
private val DARK = darkColorScheme(primary = Color(0xFFC6BFFF), secondary = Color(0xFFFFB597), tertiary = Color(0xFF7FDAB2))

@Composable
fun App(vm: MainViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val density = LocalDensity.current
    var tab by rememberSaveable { mutableIntStateOf(0) }

    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * settings.textScale),
        LocalHindi provides settings.hindiUi,
    ) {
        MaterialTheme(colorScheme = if (settings.dark || isSystemInDarkTheme()) DARK else LIGHT) {
            val tabs = listOf(
                "📖" to tr("Learn", "सीखें"), "❓" to tr("Quiz", "क्विज़"), "✨" to tr("Prompts", "प्रॉम्प्ट"),
                "📚" to tr("Library", "पुस्तकालय"), "⚙" to tr("Settings", "सेटिंग"),
            )
            Scaffold(bottomBar = {
                NavigationBar {
                    tabs.forEachIndexed { i, (icon, label) ->
                        NavigationBarItem(
                            selected = tab == i,
                            onClick = {
                                if (tab == 1 && i != 1) vm.player.pause()
                                vm.show(null)
                                tab = i
                            },
                            icon = { Text(icon, fontSize = 20.sp) },
                            label = { Text(label, maxLines = 1, fontSize = 11.sp) },
                        )
                    }
                }
            }) { inner ->
                Column(Modifier.padding(inner)) {
                    if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    state.message?.let {
                        Text(it, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.secondary)
                    }
                    Box {
                        when (tab) {
                            0 -> LearnScreen(vm, state, settings)
                            1 -> QuizScreen(vm, state, settings)
                            2 -> PromptScreen(vm)
                            3 -> LibraryScreen(vm) { tab = 0 }
                            else -> SettingsScreen(vm, settings)
                        }
                    }
                }
            }
            if (!settings.guideSeen) Guide { vm.setSettings(settings.copy(guideSeen = true, hindiUi = it)) }
        }
    }
}

@Composable
private fun Guide(done: (hindi: Boolean) -> Unit) = AlertDialog(
    onDismissRequest = { done(false) },
    title = { Text("Vaani Teacher · वाणी टीचर") },
    text = {
        Text(
            "1. Learn: type, paste or open .txt files, then press ▶.\n" +
                "2. Add {happy 70%} or {खुश} to change the voice.\n" +
                "3. Quiz: import questions and answer them.\n" +
                "4. Install Hindi and English (India) voices in your phone's text-to-speech settings.\n\n" +
                "1. सीखें: लिखें, चिपकाएँ या .txt फ़ाइल खोलें, फिर ▶ दबाएँ।\n" +
                "2. आवाज़ बदलने के लिए {खुश} जैसे टैग लगाएँ।\n" +
                "3. क्विज़: प्रश्न डालें और उत्तर दें।\n" +
                "4. फ़ोन की text-to-speech सेटिंग में हिंदी और अंग्रेज़ी आवाज़ें इंस्टॉल करें।"
        )
    },
    confirmButton = { TextButton(onClick = { done(false) }) { Text("Continue in English") } },
    dismissButton = { TextButton(onClick = { done(true) }) { Text("हिंदी में") } },
)
