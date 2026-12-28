package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DefaultPacerSettings
import com.example.tts.VoiceModel
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AppIcons
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTextSheet(
    sheetState: SheetState,
    currentVoiceModel: VoiceModel,
    onDismiss: () -> Unit,
    onSaveTranscription: (
        title: String,
        content: String,
        language: String,
        chunkSize: Int,
        minAlphabetsPerChunk: Int,
        pauseSeconds: Float,
        fullStopPauseSeconds: Float,
        commaPauseSeconds: Float,
        bracketPauseSeconds: Float,
        lineBreakPauseSeconds: Float,
        saySymbols: Boolean,
        sayParagraphChange: Boolean,
        splitOnSymbols: Boolean,
        wordDelaySeconds: Float,
        inChunkPunctuationPauseSeconds: Float,
        voiceModelId: String
    ) -> Unit,
    modifier: Modifier = Modifier,
    defaultSettings: DefaultPacerSettings? = null
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var selectedLanguage by remember { mutableStateOf("auto") } // "auto", "hi", "en"
    var chunkSize by remember { mutableIntStateOf(defaultSettings?.chunkSize ?: 3) }
    var minAlphabetsPerChunk by remember { mutableIntStateOf(defaultSettings?.minAlphabetsPerChunk ?: 0) }
    var pauseSeconds by remember { mutableFloatStateOf(defaultSettings?.pauseSeconds ?: 4.0f) }
    var fullStopPause by remember { mutableFloatStateOf(defaultSettings?.fullStopPauseSeconds ?: 2.0f) }
    var bracketPause by remember { mutableFloatStateOf(defaultSettings?.bracketPauseSeconds ?: 1.5f) }
    var commaPause by remember { mutableFloatStateOf(defaultSettings?.commaPauseSeconds ?: 1.0f) }
    var lineBreakPause by remember { mutableFloatStateOf(defaultSettings?.lineBreakPauseSeconds ?: 2.0f) }
    var saySymbols by remember { mutableStateOf(defaultSettings?.saySymbols ?: false) }
    var sayParagraphChange by remember { mutableStateOf(defaultSettings?.sayParagraphChange ?: true) }
    var splitOnSymbols by remember { mutableStateOf(defaultSettings?.splitOnSymbols ?: true) }
    var wordDelaySeconds by remember { mutableFloatStateOf(defaultSettings?.wordDelaySeconds ?: 0.0f) }
    var inChunkPunctuationPauseSeconds by remember { mutableFloatStateOf(defaultSettings?.inChunkPunctuationPauseSeconds ?: 0.5f) }
    val selectedVoiceId by remember { mutableStateOf(defaultSettings?.voiceModelId ?: currentVoiceModel.id) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier.testTag("add_text_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Add Transcription Text",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Supports Hindi (हिन्दी) & English with customizable pacing",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_sheet_button")
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }

            // Language Selector Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    "auto" to "Auto-Detect",
                    "hi" to "Hindi (हिन्दी)",
                    "en" to "English"
                ).forEach { (code, label) ->
                    FilterChip(
                        selected = selectedLanguage == code,
                        onClick = { selectedLanguage = code },
                        label = { Text(label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Title input
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title / Topic") },
                placeholder = { Text("e.g. Hindi Dictation Drill, Speed Essay") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_item_title_input")
            )

            // Content input (Spacious big text box)
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Content for Speech Transcription") },
                placeholder = { Text("Type or paste text here. Use [pause 4s] or punctuation like । or . for custom pauses...") },
                minLines = 7,
                maxLines = 16,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_item_content_input")
            )

            // Quick Insertion Toolbar
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Quick Insert Commands & Punctuation:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "[pause 3s]" to "[pause 3s] ",
                        "[pause 5s]" to "[pause 5s] ",
                        "।" to "। ",
                        "." to ". ",
                        "( ... )" to "( )"
                    ).forEach { (display, insertText) ->
                        SuggestionChip(
                            onClick = { content += insertText },
                            label = { Text(display, fontSize = 12.sp) }
                        )
                    }
                }
            }

            // Pacer Configuration Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Pacing Configuration",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )

                    // Min Alphabets per chunk
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(AppIcons.Abc, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Min Alphabets per Chunk (Auto-completes word):",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                0 to "Off (Words)",
                                10 to "10 Ltr",
                                15 to "15 Ltr",
                                20 to "20 Ltr"
                            ).forEach { (letters, label) ->
                                FilterChip(
                                    selected = minAlphabetsPerChunk == letters,
                                    onClick = { minAlphabetsPerChunk = letters },
                                    label = { Text(label, fontSize = 12.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Words per chunk (when min alphabets is off)
                    if (minAlphabetsPerChunk == 0) {
                        Column {
                            Text(
                                text = "Words per chunk: $chunkSize words",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(2, 3, 4, 5).forEach { size ->
                                    FilterChip(
                                        selected = chunkSize == size,
                                        onClick = { chunkSize = size },
                                        label = { Text("$size w") },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Base pause
                    Column {
                        Text(
                            text = String.format(Locale.US, "Writing Pause: %.0f seconds", pauseSeconds),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(3.0f, 4.0f, 5.0f, 6.0f).forEach { sec ->
                                FilterChip(
                                    selected = pauseSeconds == sec,
                                    onClick = { pauseSeconds = sec },
                                    label = { Text(String.format(Locale.US, "%.0fs", sec)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Say symbols toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(AppIcons.Spellcheck, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Say symbols aloud (e.g. \"full stop\")",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = saySymbols,
                            onCheckedChange = { saySymbols = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = AmberAccent)
                        )
                    }
                }
            }

            // Save and start button
            Button(
                onClick = {
                    if (content.isNotBlank()) {
                        onSaveTranscription(
                            title,
                            content,
                            selectedLanguage,
                            chunkSize,
                            minAlphabetsPerChunk,
                            pauseSeconds,
                            fullStopPause,
                            commaPause,
                            bracketPause,
                            lineBreakPause,
                            saySymbols,
                            sayParagraphChange,
                            splitOnSymbols,
                            wordDelaySeconds,
                            inChunkPunctuationPauseSeconds,
                            selectedVoiceId
                        )
                    }
                },
                enabled = content.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_transcription_button"),
                colors = ButtonDefaults.buttonColors(containerColor = AmberAccent)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Save & Start Physical Transcription",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
