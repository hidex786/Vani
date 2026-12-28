package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetState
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.draw.clip
import com.example.tts.PacerSettings
import com.example.tts.WritingAssistHelper
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AppIcons
import com.example.ui.theme.ColorPalette
import com.example.ui.theme.ThemeManager
import com.example.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    sheetState: SheetState,
    settings: PacerSettings,
    readerFontSize: Int,
    onUpdateMinAlphabets: (Int) -> Unit,
    onUpdateChunkSize: (Int) -> Unit,
    onUpdateSpeechPitch: (Float) -> Unit,
    onUpdateSpeechRate: (Float) -> Unit,
    onUpdateRepeatCount: (Int) -> Unit,
    onUpdatePauseSeconds: (Float) -> Unit,
    onUpdateFullStopPause: (Float) -> Unit,
    onUpdateLineBreakPause: (Float) -> Unit,
    onUpdateBracketPause: (Float) -> Unit,
    onUpdateCommaPause: (Float) -> Unit,
    onUpdateSaySymbols: (Boolean) -> Unit,
    onUpdateSayParagraphChange: (Boolean) -> Unit,
    onUpdateSplitOnSymbols: (Boolean) -> Unit,
    onUpdateWordDelay: (Float) -> Unit,
    onUpdateInChunkPunctuationPause: (Float) -> Unit,
    onUpdatePreSpeechChime: (Boolean) -> Unit,
    onUpdateGrammarAwareProsody: (Boolean) -> Unit,
    onUpdateKeepScreenAwake: (Boolean) -> Unit,
    onUpdateReaderFontSize: (Int) -> Unit,
    onSaveAsDefault: () -> Unit,
    onApplyDefaultsToAll: () -> Unit,
    onResetToDefaults: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSavedFeedback by remember { mutableStateOf(false) }
    var showApplyAllFeedback by remember { mutableStateOf(false) }

    val currentThemeMode by ThemeManager.themeMode.collectAsState()
    val currentColorPalette by ThemeManager.colorPalette.collectAsState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier.testTag("settings_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp)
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
                        text = "Dictation & Pacer Settings",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Customize pacing, letter sizes & speech precision",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }

            // Saved default feedback banner
            AnimatedVisibility(visible = showSavedFeedback) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Settings saved as default for new transcriptions!",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Apply all feedback banner
            AnimatedVisibility(visible = showApplyAllFeedback) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Default settings applied to ALL transcriptions in library!",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Section: Appearance (Dark Mode & Interface Color Palettes)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(AppIcons.Palette, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Appearance & Interface Themes",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        text = "Display Mode",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.values().forEach { mode ->
                            FilterChip(
                                selected = currentThemeMode == mode,
                                onClick = { ThemeManager.setThemeMode(mode) },
                                label = { Text(mode.label, fontSize = 12.sp) },
                                leadingIcon = if (currentThemeMode == mode) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null
                            )
                        }
                    }

                    Text(
                        text = "Accent Color Palette (${currentColorPalette.title})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ColorPalette.values().forEach { palette ->
                            val isSelected = currentColorPalette == palette
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(palette.primaryColor)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else palette.secondaryColor.copy(alpha = 0.5f),
                                        shape = CircleShape
                                    )
                                    .clickable { ThemeManager.setColorPalette(palette) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = androidx.compose.ui.graphics.Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section: Physical Writing Reliability
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(AppIcons.AutoStories, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Physical Writing Reliability",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Physical Writing Pace Benchmark
                        val estimatedWpm = WritingAssistHelper.calculateEstimatedWpm(
                            chunkSize = settings.chunkSize,
                            pauseSeconds = settings.pauseSeconds,
                            speechRate = settings.speechRate
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "~$estimatedWpm WPM Scribe Pace",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Pre-speech chime alert
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pre-Speech Ready Chime",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Plays a gentle audio cue 1 second before voice speaks to alert physical writer",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.preSpeechChime,
                            onCheckedChange = onUpdatePreSpeechChime,
                            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary)
                        )
                    }

                    // Grammar-aware prosody
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Grammar-Aware Natural Prosody",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Intelligently inflects voice pitch for questions, exclamations & Hindi purna viram (।)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.grammarAwareProsody,
                            onCheckedChange = onUpdateGrammarAwareProsody,
                            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary)
                        )
                    }

                    // Keep Screen Awake
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Keep Screen On While Writing",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Prevents device display from sleeping while writing in physical notebook",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.keepScreenAwake,
                            onCheckedChange = onUpdateKeepScreenAwake,
                            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }

            // Section: Visual & Text Size
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(AppIcons.Abc, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Display & Letter Size",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    IntInputSlider(
                        title = "Passage Reader Letter Size",
                        subtitle = "Adjust text display font size in points",
                        value = readerFontSize,
                        onValueChange = onUpdateReaderFontSize,
                        valueRange = 12..32,
                        unitSuffix = "sp"
                    )
                }
            }

            // Section: Pacing & Words Per Chunk
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(AppIcons.Segment, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Chunking & Letter Count Limits",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    IntInputSlider(
                        title = "Words Per Chunk",
                        subtitle = "Number of words spoken in each step",
                        value = settings.chunkSize,
                        onValueChange = onUpdateChunkSize,
                        valueRange = 1..15,
                        unitSuffix = "words"
                    )

                    IntInputSlider(
                        title = "Min Alphabets / Letters Per Chunk",
                        subtitle = "If > 0, accumulates letters and completes the word (0 = Off)",
                        value = settings.minAlphabetsPerChunk,
                        onValueChange = onUpdateMinAlphabets,
                        valueRange = 0..80,
                        unitSuffix = "letters"
                    )
                }
            }

            // Section: Pauses & Writing Delay Time
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(AppIcons.Timer, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Writing Delays & Pause Times",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    FloatInputSlider(
                        title = "Base Writing Pause Delay",
                        subtitle = "Standard waiting time after speaking chunk",
                        value = settings.pauseSeconds,
                        onValueChange = onUpdatePauseSeconds,
                        valueRange = 0.5f..30.0f,
                        unitSuffix = "s",
                        step = 0.5f
                    )

                    FloatInputSlider(
                        title = "Word After Delay",
                        subtitle = "Pause after each individual spoken word inside chunk",
                        value = settings.wordDelaySeconds,
                        onValueChange = onUpdateWordDelay,
                        valueRange = 0.0f..3.0f,
                        unitSuffix = "s",
                        step = 0.1f
                    )

                    FloatInputSlider(
                        title = "In-Chunk Punctuation Delay",
                        subtitle = "Pause after mid-sentence comma/fullstop before next word",
                        value = settings.inChunkPunctuationPauseSeconds,
                        onValueChange = onUpdateInChunkPunctuationPause,
                        valueRange = 0.0f..3.0f,
                        unitSuffix = "s",
                        step = 0.1f
                    )

                    FloatInputSlider(
                        title = "Full Stop / Purna Viram Extra Pause",
                        subtitle = "Additional seconds added at sentence end (. or ।)",
                        value = settings.fullStopPauseSeconds,
                        onValueChange = onUpdateFullStopPause,
                        valueRange = 0.0f..15.0f,
                        unitSuffix = "s",
                        step = 0.5f
                    )

                    FloatInputSlider(
                        title = "Line Break / Newline Extra Pause",
                        subtitle = "Additional seconds added when line changes (\\n)",
                        value = settings.lineBreakPauseSeconds,
                        onValueChange = onUpdateLineBreakPause,
                        valueRange = 0.0f..10.0f,
                        unitSuffix = "s",
                        step = 0.5f
                    )

                    FloatInputSlider(
                        title = "Comma Extra Pause",
                        subtitle = "Additional seconds added at comma or semicolon (, / ;)",
                        value = settings.commaPauseSeconds,
                        onValueChange = onUpdateCommaPause,
                        valueRange = 0.0f..8.0f,
                        unitSuffix = "s",
                        step = 0.5f
                    )

                    FloatInputSlider(
                        title = "Bracket Phrase Extra Pause",
                        subtitle = "Additional seconds added for bracket phrases ( ... )",
                        value = settings.bracketPauseSeconds,
                        onValueChange = onUpdateBracketPause,
                        valueRange = 0.0f..8.0f,
                        unitSuffix = "s",
                        step = 0.5f
                    )
                }
            }

            // Section: Speech Rate & Voice Pitch
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(AppIcons.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Speech Voice Controls",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    FloatInputSlider(
                        title = "Speech Rate / Speed",
                        subtitle = "Speaking speed multiplier (1.0x = Normal)",
                        value = settings.speechRate,
                        onValueChange = onUpdateSpeechRate,
                        valueRange = 0.5f..2.5f,
                        unitSuffix = "x",
                        step = 0.05f
                    )

                    FloatInputSlider(
                        title = "Voice Pitch",
                        subtitle = "Voice tone modulation (1.0x = Standard)",
                        value = settings.speechPitch,
                        onValueChange = onUpdateSpeechPitch,
                        valueRange = 0.7f..1.5f,
                        unitSuffix = "x",
                        step = 0.05f
                    )

                    // Chunk Repetition
                    Text(
                        text = "Chunk Repetition",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(1 to "Speak 1x", 2 to "Speak 2x", 3 to "Speak 3x").forEach { (times, label) ->
                            FilterChip(
                                selected = settings.repeatPerChunk == times,
                                onClick = { onUpdateRepeatCount(times) },
                                label = { Text(label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Section: Smart Dictation Toggles
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Smart Dictation Features",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )

                    // Toggle: Say Paragraph Change
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Announce Paragraph Change",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Says 'Paragraph Change' when line breaks after a full stop",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = settings.sayParagraphChange,
                            onCheckedChange = onUpdateSayParagraphChange,
                            colors = SwitchDefaults.colors(checkedThumbColor = AmberAccent)
                        )
                    }

                    // Toggle: Start Word After Symbol
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Start New Word After Symbols",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Recognize symbol + letter as distinct and split into separate words",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = settings.splitOnSymbols,
                            onCheckedChange = onUpdateSplitOnSymbols,
                            colors = SwitchDefaults.colors(checkedThumbColor = AmberAccent)
                        )
                    }

                    // Toggle: Say Symbols Aloud
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Say Symbols / Punctuation Aloud",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Speaks \"full stop\", \"comma\", \"पूर्ण विराम\", \"कोष्ठक\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = settings.saySymbols,
                            onCheckedChange = onUpdateSaySymbols,
                            colors = SwitchDefaults.colors(checkedThumbColor = AmberAccent)
                        )
                    }
                }
            }

            // Defaults Management Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Default Settings Configuration",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Save your current tuning so new transcriptions automatically start with these exact values.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onApplyDefaultsToAll()
                                showApplyAllFeedback = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Apply Default Settings to All Transcriptions")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onSaveAsDefault()
                                    showSavedFeedback = true
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Save As Default")
                            }

                            OutlinedButton(
                                onClick = onResetToDefaults,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Factory Reset")
                            }
                        }
                    }
                }
            }

            // Information note
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Values typed in input boxes or dragged on sliders save automatically to your current text.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
