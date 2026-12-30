package `in`.vaani.teacher.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.vaani.teacher.data.Settings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizScreen(vm: MainViewModel, state: UiState, settings: Settings) = Page {
    val clipboard = LocalClipboardManager.current
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::startQuizFromFile) }
    val playback by vm.player.playback.collectAsStateWithLifecycle()
    val run = state.quiz

    if (run == null) {
        Text(tr("Start a quiz written between (quiz) and (end quiz).", "(quiz) और (end quiz) के बीच लिखी क्विज़ शुरू करें।"))
        Button(onClick = vm::startQuizFromLesson) { Text(tr("From the open lesson", "खुले पाठ से")) }
        OutlinedButton(onClick = { vm.startQuiz(clipboard.getText()?.text.orEmpty()) }) { Text(tr("Paste from clipboard", "क्लिपबोर्ड से")) }
        OutlinedButton(onClick = { open.launch(arrayOf("text/plain")) }) { Text(tr("Open .txt file", ".txt फ़ाइल खोलें")) }
        return@Page
    }

    if (settings.showAvatar) {
        Avatar(playback.playing, playback.word, null, state.reaction, Modifier.fillMaxWidth().height(200.dp))
    }
    playback.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    if (run.sets.size > 1) Text(tr("Set", "सेट") + " ${run.set + 1} / ${run.sets.size}")

    if (run.finished) {
        Text(tr("Score", "अंक") + " ${run.score} / ${run.questions.size}", style = MaterialTheme.typography.headlineMedium)
        run.mistakes.forEach { q ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(q.prompt)
                    Text("✔ " + q.options[q.answer], color = MaterialTheme.colorScheme.tertiary)
                    Text(q.explanation)
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = vm::retry) { Text(tr("Retry", "फिर से")) }
            if (run.mistakes.isNotEmpty()) OutlinedButton(onClick = vm::reviewMistakes) { Text(tr("Practise mistakes", "गलतियाँ दोहराएँ")) }
            if (run.set < run.sets.lastIndex) Button(onClick = vm::nextSet) { Text(tr("Next set", "अगला सेट")) }
            TextButton(onClick = vm::closeQuiz) { Text(tr("Close", "बंद करें")) }
        }
        return@Page
    }

    val q = run.questions[run.index]
    val chosen = run.chosen[run.index]
    LinearProgressIndicator(progress = { (run.index + 1f) / run.questions.size }, modifier = Modifier.fillMaxWidth())
    Text(tr("Question", "प्रश्न") + " ${run.index + 1} / ${run.questions.size} · " + tr("Score", "अंक") + " ${run.score}")
    Text(q.prompt, style = MaterialTheme.typography.titleLarge)
    q.options.forEachIndexed { i, option ->
        // Nothing may distinguish the right option until the learner has chosen.
        val right = chosen != null && i == q.answer
        val wrong = chosen == i && i != q.answer
        val colour = when {
            right -> MaterialTheme.colorScheme.tertiary
            wrong -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.outlineVariant
        }
        OutlinedCard(
            onClick = { vm.choose(i) }, enabled = chosen == null, modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(if (right || wrong) 3.dp else 1.dp, colour),
        ) {
            val sign = if (right) "  ✔" else if (wrong) "  ✘" else ""
            Text("${'A' + i}) $option$sign", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurface)
        }
    }
    if (chosen != null) {
        Text(
            if (chosen == q.answer) tr("Correct!", "सही!") else tr("Not quite. Correct answer: ", "गलत। सही उत्तर: ") + q.options[q.answer],
            style = MaterialTheme.typography.titleMedium,
        )
        Text(q.explanation)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (chosen == null) OutlinedButton(onClick = vm::readQuestion) { Text(tr("Read again", "फिर पढ़ें")) }
        else Button(onClick = vm::nextQuestion) { Text(if (run.index < run.questions.lastIndex) tr("Next", "आगे") else tr("Finish", "समाप्त")) }
        TextButton(onClick = vm::closeQuiz) { Text(tr("Close", "बंद करें")) }
    }
}
