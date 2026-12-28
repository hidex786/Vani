package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tts.PacerSettings
import com.example.tts.PacerStatus
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AppIcons
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PacerControlsPanel(
    status: PacerStatus,
    settings: PacerSettings,
    hasPrev: Boolean,
    hasNext: Boolean,
    onTogglePlayPause: () -> Unit,
    onPrevChunk: () -> Unit,
    onNextChunk: () -> Unit,
    onRepeatChunk: () -> Unit,
    onUpdateChunkSize: (Int) -> Unit,
    onUpdateMinAlphabets: (Int) -> Unit,
    onUpdatePauseSeconds: (Float) -> Unit,
    onUpdateFullStopPause: (Float) -> Unit,
    onUpdateBracketPause: (Float) -> Unit,
    onUpdateCommaPause: (Float) -> Unit,
    onUpdateLineBreakPause: (Float) -> Unit,
    onUpdateSpeechRate: (Float) -> Unit,
    onUpdateSaySymbols: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isPlaying = status is PacerStatus.Speaking || status is PacerStatus.Pausing
    var showAdvancedPauses by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pacer_controls_panel"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Main Transport Controls
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Replay
                FilledTonalIconButton(
                    onClick = onRepeatChunk,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("control_repeat"),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Icon(
                        imageVector = AppIcons.Replay,
                        contentDescription = "Replay current words",
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Prev
                IconButton(
                    onClick = onPrevChunk,
                    enabled = hasPrev,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("control_prev")
                ) {
                    Icon(
                        imageVector = AppIcons.FastRewind,
                        contentDescription = "Previous chunk",
                        modifier = Modifier.size(28.dp),
                        tint = if (hasPrev) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    )
                }

                // Play / Pause
                FilledIconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(64.dp)
                        .testTag("control_play_pause"),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isPlaying) AmberAccent else MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = if (isPlaying) AppIcons.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause dictation" else "Start speech dictation",
                        modifier = Modifier.size(34.dp)
                    )
                }

                // Next
                IconButton(
                    onClick = onNextChunk,
                    enabled = hasNext,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("control_next")
                ) {
                    Icon(
                        imageVector = AppIcons.FastForward,
                        contentDescription = "Next chunk",
                        modifier = Modifier.size(28.dp),
                        tint = if (hasNext) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    )
                }
            }
        }

        // Customization Card: Words/Min Alphabets per Chunk & Say Symbols
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = CardDefaults.outlinedCardBorder(enabled = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Section 1: Min Alphabets Per Chunk OR Words Per Chunk
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.Abc,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Chunk Length Pacing",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = if (settings.minAlphabetsPerChunk > 0) {
                                    "Min ${settings.minAlphabetsPerChunk} alphabets"
                                } else {
                                    "${settings.chunkSize} words"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Words are never cut mid-way: as soon as min alphabets threshold is reached, the app automatically completes the full word.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Selector for Min Alphabets threshold
                    Text(
                        text = "Min Alphabets Mode:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            0 to "Off",
                            10 to "10 Ltr",
                            15 to "15 Ltr",
                            20 to "20 Ltr",
                            25 to "25 Ltr"
                        ).forEach { (letters, label) ->
                            FilterChip(
                                selected = settings.minAlphabetsPerChunk == letters,
                                onClick = { onUpdateMinAlphabets(letters) },
                                label = { Text(label, fontSize = 12.sp) },
                                modifier = Modifier.weight(1f),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }

                    // Selector for Words Mode
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Or Words Count (when Min Alphabets is Off):",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(1, 2, 3, 4, 5).forEach { words ->
                            FilterChip(
                                selected = settings.minAlphabetsPerChunk == 0 && settings.chunkSize == words,
                                onClick = {
                                    onUpdateMinAlphabets(0)
                                    onUpdateChunkSize(words)
                                },
                                label = { Text("$words words") },
                                modifier = Modifier.weight(1f),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }

                // Section 2: Say Symbols / Punctuation Aloud Toggle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = AppIcons.Spellcheck,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Say Symbols / Punctuation Aloud",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Speaks \"full stop\", \"comma\", \"पूर्ण विराम\", \"कोष्ठक\" aloud",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = settings.saySymbols,
                            onCheckedChange = onUpdateSaySymbols,
                            colors = SwitchDefaults.colors(checkedThumbColor = AmberAccent),
                            modifier = Modifier.testTag("switch_say_symbols")
                        )
                    }
                }

                // Section 3: Base Writing Pause Interval (Seconds with Direct Box)
                FloatInputSlider(
                    title = "Base Writing Pause",
                    subtitle = "Waiting interval after speaking",
                    value = settings.pauseSeconds,
                    onValueChange = onUpdatePauseSeconds,
                    valueRange = 0.5f..30.0f,
                    unitSuffix = "s",
                    step = 0.5f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(2.0f, 3.0f, 4.0f, 5.0f, 8.0f).forEach { sec ->
                        FilterChip(
                            selected = (settings.pauseSeconds - sec).let { if (it < 0) -it else it } < 0.25f,
                            onClick = { onUpdatePauseSeconds(sec) },
                            label = { Text(String.format(Locale.US, "%.0fs", sec)) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pause_chip_${sec.toInt()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberAccent,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }

                // Section 4: Full Stop, Line Break & Bracket Pauses
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Punctuation & Line Change Pauses",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Extra stops for . / । and newlines and brackets",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = { showAdvancedPauses = !showAdvancedPauses },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (showAdvancedPauses) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = "Toggle advanced pause settings"
                            )
                        }
                    }

                    // Full Stop Pause Slider
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Full Stop / Purna Viram (. / ।)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = String.format(Locale.US, "+%.1fs extra", settings.fullStopPauseSeconds),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Slider(
                        value = settings.fullStopPauseSeconds,
                        onValueChange = onUpdateFullStopPause,
                        valueRange = 0.0f..8.0f,
                        steps = 15,
                        modifier = Modifier.testTag("fullstop_pause_slider")
                    )

                    // Line Change / New Line Pause Stop
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.Segment,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Line Change Stop (\\n Enter)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = String.format(Locale.US, "+%.1fs extra", settings.lineBreakPauseSeconds),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Slider(
                        value = settings.lineBreakPauseSeconds,
                        onValueChange = onUpdateLineBreakPause,
                        valueRange = 0.0f..6.0f,
                        steps = 11,
                        modifier = Modifier.testTag("line_break_pause_slider")
                    )

                    AnimatedVisibility(visible = showAdvancedPauses) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Bracket Pause
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Bracket Phrase Pause ( ... ) / [ ... ]",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = String.format(Locale.US, "+%.1fs extra", settings.bracketPauseSeconds),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Slider(
                                value = settings.bracketPauseSeconds,
                                onValueChange = onUpdateBracketPause,
                                valueRange = 0.0f..6.0f,
                                steps = 11,
                                modifier = Modifier.testTag("bracket_pause_slider")
                            )

                            // Comma Pause
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Comma Pause ( , / ; )",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = String.format(Locale.US, "+%.1fs extra", settings.commaPauseSeconds),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Slider(
                                value = settings.commaPauseSeconds,
                                onValueChange = onUpdateCommaPause,
                                valueRange = 0.0f..4.0f,
                                steps = 7,
                                modifier = Modifier.testTag("comma_pause_slider")
                            )
                        }
                    }
                }

                // Section 5: Playback Speed
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.Speed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Speech Playback Speed",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Text(
                            text = String.format(Locale.US, "%.2fx", settings.speechRate),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0.75f, 0.9f, 1.0f, 1.25f, 1.5f).forEach { rate ->
                            FilterChip(
                                selected = (settings.speechRate - rate).let { if (it < 0) -it else it } < 0.05f,
                                onClick = { onUpdateSpeechRate(rate) },
                                label = { Text(String.format(Locale.US, "%.2fx", rate)) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("speed_chip_$rate"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
