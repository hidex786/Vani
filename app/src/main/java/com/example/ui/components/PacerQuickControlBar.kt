package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tts.PacerSettings
import com.example.tts.VoiceModel
import java.util.Locale

@Composable
fun PacerQuickControlBar(
    settings: PacerSettings,
    activeVoiceModel: VoiceModel,
    onToggleReadTillFullStop: (Boolean) -> Unit,
    onToggleAnnounceStructure: (Boolean) -> Unit,
    onCycleInLinePause: (Float) -> Unit,
    onCycleAccent: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.testTag("pacer_quick_control_bar"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Row 1: Primary Reading Mode (Words vs Full Stop / Purnviram Sentence)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isSentenceMode = settings.readTillFullStop

                // Word Chunking Mode
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onToggleReadTillFullStop(false) }
                        .testTag("mode_words_btn"),
                    shape = RoundedCornerShape(8.dp),
                    color = if (!isSentenceMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = if (!isSentenceMode) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "⚡ Words (${settings.chunkSize}w)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (!isSentenceMode) FontWeight.Bold else FontWeight.Normal,
                            color = if (!isSentenceMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            fontSize = 11.sp
                        )
                    }
                }

                // Sentence Mode (Full Stop / Purnviram)
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onToggleReadTillFullStop(true) }
                        .testTag("mode_sentence_btn"),
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSentenceMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = if (isSentenceMode) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "📖 Full Stop (। / .)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSentenceMode) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSentenceMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Row 2: Structure announcements chip, In-Line Mid-Sentence Pause chip, and Accent chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Structure Announcement chip (Headings, POI, Bullets, Numbers)
                Surface(
                    modifier = Modifier
                        .weight(1.15f)
                        .height(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onToggleAnnounceStructure(!settings.announceStructure) }
                        .testTag("toggle_announce_structure_chip"),
                    shape = RoundedCornerShape(8.dp),
                    color = if (settings.announceStructure) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (settings.announceStructure) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (settings.announceStructure) "📌 Structure ON" else "📌 Structure OFF",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (settings.announceStructure) FontWeight.Bold else FontWeight.Normal,
                            color = if (settings.announceStructure) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }

                // Mid-Sentence In-Line Stop chip ("Stop sometime while reading the line")
                val inLineSec = settings.inChunkPunctuationPauseSeconds
                Surface(
                    modifier = Modifier
                        .weight(1.15f)
                        .height(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            val nextSec = when {
                                inLineSec <= 0f -> 0.5f
                                inLineSec in 0.4f..0.7f -> 1.0f
                                inLineSec in 0.8f..1.2f -> 1.5f
                                inLineSec in 1.3f..1.7f -> 2.0f
                                else -> 0.0f
                            }
                            onCycleInLinePause(nextSec)
                        }
                        .testTag("cycle_inline_pause_chip"),
                    shape = RoundedCornerShape(8.dp),
                    color = if (inLineSec > 0f) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (inLineSec > 0f) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (inLineSec > 0f) "⏸️ In-Line ${String.format(Locale.US, "%.1fs", inLineSec)}" else "⏸️ In-Line Off",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (inLineSec > 0f) FontWeight.Bold else FontWeight.Normal,
                            color = if (inLineSec > 0f) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }

                // Accent chip (displays active accent: Auto, IN, UK, US)
                Surface(
                    modifier = Modifier
                        .weight(0.9f)
                        .height(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onCycleAccent() }
                        .testTag("cycle_accent_chip"),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        val accentLabel = when (settings.accentPreference) {
                            "en_gb" -> "🇬🇧 UK"
                            "en_us" -> "🇺🇸 US"
                            "en_in" -> "🇮🇳 IN"
                            "hi_in" -> "🇮🇳 HI"
                            else -> "${activeVoiceModel.flagEmoji} Auto"
                        }
                        Text(
                            text = accentLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
