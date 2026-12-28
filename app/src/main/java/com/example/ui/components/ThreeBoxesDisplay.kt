package com.example.ui.components

import androidx.compose.runtime.key
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tts.CharacterType
import com.example.tts.ChunkItem
import com.example.tts.PacerStatus
import com.example.tts.StructureKind
import com.example.tts.VoiceModel
import com.example.ui.theme.AppIcons

/**
 * Unified Master Dictation Stage.
 * Arranged so that:
 * 1. Top row: Previous Words Box & Next Words Box (Compact Review & Preview wings)
 * 2. Main row: Original Anime Avatar Square Box on the side, and beside it the Present Text Hero Box!
 * 3. Base row: Playback Control Bar (Prev, Next, Play/Pause, Replay, +3s) integrated directly
 *    so ALL elements (Text Box, Avatar, and Playback Buttons) show simultaneously on screen!
 */
@Composable
fun ThreeBoxesDisplay(
    previousChunk: ChunkItem?,
    currentChunk: ChunkItem?,
    nextChunk: ChunkItem?,
    currentChunkIndex: Int,
    totalChunks: Int,
    status: PacerStatus,
    activeVoiceModel: VoiceModel,
    selectedAvatarType: CharacterType = CharacterType.TEACHER_KABIR,
    speechRate: Float = 1.0f,
    showAvatar: Boolean = true,
    showSoundWaveVisualizer: Boolean = true,
    onAvatarClick: () -> Unit = {},
    onToggleAvatar: (() -> Unit)? = null,
    onToggleSoundWaveVisualizer: (() -> Unit)? = null,
    speakingCharIndex: Int = -1,
    speakingCharRange: Pair<Int, Int>? = null,
    onRepeatChunk: () -> Unit,
    onAddExtraPause: (Float) -> Unit,
    onPreviousBoxClick: () -> Unit,
    onNextBoxClick: () -> Unit,
    onTogglePlayPause: () -> Unit = {},
    onSpeedCycle: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("three_boxes_display"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // QUICK TOGGLES ROW: Avatar ON/OFF & Sound Wave Graphic ON/OFF
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Avatar On/Off Button
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (showAvatar) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onToggleAvatar?.invoke() }
                        .testTag("toggle_avatar_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("👤", fontSize = 11.sp)
                        Text(
                            text = if (showAvatar) "Avatar ON" else "Avatar OFF",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (showAvatar) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp
                        )
                    }
                }

                // Sound Wave Graphic Visualisation On/Off Button
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (showSoundWaveVisualizer) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onToggleSoundWaveVisualizer?.invoke() }
                        .testTag("toggle_soundwave_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("🌊", fontSize = 11.sp)
                        Text(
                            text = if (showSoundWaveVisualizer) "Wave ON" else "Wave OFF",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (showSoundWaveVisualizer) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp
                        )
                    }
                }
            }

        }

        if (status is PacerStatus.Speaking) {
            Text(
                "${status.emotion.emoji} ${status.emotion.label}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color(status.emotion.colorHex),
                modifier = Modifier.testTag("emotion_label")
            )
        }
        if (showSoundWaveVisualizer) {
            VoiceSoundWaveVisualizer(
                emotion = (status as? PacerStatus.Speaking)?.emotion,
                modifier = Modifier.fillMaxWidth().height(44.dp)
            )
        }

        // TOP ROW: PREVIOUS (Past Spoken) & FUTURE (Upcoming Next) Wings (Increased size so characters fit clearly)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Box 1: PREVIOUS (PAST) WORDS Wing
            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(62.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = previousChunk != null) { onPreviousBoxClick() }
                    .testTag("box_previous_words"),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.60f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "PAST",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 9.5.sp
                            )
                        }
                    }

                    Text(
                        text = previousChunk?.text ?: "Start of text",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.5.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (previousChunk != null) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.95f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.50f)
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Box 3: FUTURE (NEXT) WORDS Wing
            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(62.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = nextChunk != null) { onNextBoxClick() }
                    .testTag("box_future_words"),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.60f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                    ) {
                        Text(
                            text = "NEXT ▸",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 9.5.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }

                    Text(
                        text = nextChunk?.text ?: "End of text",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.5.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (nextChunk != null) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.95f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.50f)
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // MAIN CORE ROW: Circular Anime Avatar & Increased Present Text Hero Box with 3-Color Time Ring
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Circular Anime Avatar with animated speaking ripple (Only if showAvatar is true)
            if (showAvatar) {
                AvatarSquareBox(
                    status = status,
                    avatarType = selectedAvatarType,
                    speechRate = speechRate,
                    onClick = onAvatarClick,
                    modifier = Modifier
                        .size(120.dp)
                        .testTag("avatar_square_in_pacer")
                )
            }

            // 2. Present Word Hero Box (Takes full width if Avatar is hidden, or remaining width if visible)
            PresentWordHeroBox(
                currentChunk = currentChunk,
                currentChunkIndex = currentChunkIndex,
                totalChunks = totalChunks,
                status = status,
                activeVoiceModel = activeVoiceModel,
                showSoundWaveVisualizer = showSoundWaveVisualizer,
                onRepeatChunk = onRepeatChunk,
                onAddExtraPause = onAddExtraPause,
                modifier = if (showAvatar) {
                    Modifier.weight(1f).height(164.dp)
                } else {
                    Modifier.fillMaxWidth().height(164.dp)
                }
            )
        }

        // INTEGRATED PLAYBACK CONTROLS BAR: Always visible right under the core stage!
        IntegratedPlaybackBar(
            status = status,
            hasPrev = currentChunkIndex > 0,
            hasNext = currentChunkIndex < totalChunks - 1,
            onTogglePlayPause = onTogglePlayPause,
            onPrevChunk = onPreviousBoxClick,
            onNextChunk = onNextBoxClick,
            onRepeatChunk = onRepeatChunk,
            onAddExtraPause = { onAddExtraPause(3.0f) },
            speechRate = speechRate,
            onSpeedCycle = onSpeedCycle,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Present Word Hero Card designed to sit beside the avatar with clean typography
 * and clear status/countdown feedback.
 */
@Composable
private fun PresentWordHeroBox(
    currentChunk: ChunkItem?,
    currentChunkIndex: Int,
    totalChunks: Int,
    status: PacerStatus,
    activeVoiceModel: VoiceModel,
    showSoundWaveVisualizer: Boolean = true,
    onRepeatChunk: () -> Unit,
    onAddExtraPause: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val isSpeaking = status is PacerStatus.Speaking
    val isPausing = status is PacerStatus.Pausing
    val isPausedByUser = status is PacerStatus.PausedByUser

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseBorderAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseBorder"
    )

    val activeBorderColor = if (isSpeaking) {
        MaterialTheme.colorScheme.primary.copy(alpha = pulseBorderAlpha)
    } else if (isPausing) {
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    }

    Card(
        modifier = modifier
            .border(
                width = if (isSpeaking) 2.dp else 1.dp,
                color = activeBorderColor,
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("box_present_word"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSpeaking) 3.dp else 1.5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Mini Strip: Status pill, Chunk Counter, Structure Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Status Pill
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = when {
                            isSpeaking -> MaterialTheme.colorScheme.primary
                            isPausing -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isSpeaking) {
                                SoundwaveBarsAnimation(modifier = Modifier.padding(end = 3.dp))
                            }
                            Text(
                                text = when {
                                    isSpeaking -> "SPEAKING"
                                    isPausing -> {
                                        val p = status as PacerStatus.Pausing
                                        String.format(java.util.Locale.US, "WRITING ⏱️ %.1fs", p.remainingSeconds)
                                    }
                                    isPausedByUser -> "PAUSED"
                                    else -> "READY"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSpeaking) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                fontSize = 8.5.sp
                            )
                        }
                    }

                    if (totalChunks > 0) {
                        Text(
                            text = "${currentChunkIndex + 1}/$totalChunks",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 9.sp
                        )
                    }
                }

                // Quick +3s button
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onAddExtraPause(3.0f) }
                        .testTag("btn_add_extra_time_mini")
                ) {
                    Text(
                        text = "+3s",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 9.5.sp,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }

            // Center: Big, Bold Spoken Text + 3-Color Dynamic Time Ring
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    AnimatedContent(
                        targetState = currentChunkIndex to (currentChunk?.text ?: "No active text"),
                        transitionSpec = {
                            (slideInVertically { h -> h / 2 } + fadeIn(tween(140)))
                                .togetherWith(slideOutVertically { h -> -h / 2 } + fadeOut(tween(110)))
                        },
                        label = "chunk_hero_text"
                    ) { (_, rawText) ->
                        Text(
                            text = rawText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = if (rawText.length > 25) 19.sp else 23.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = if (rawText.length > 25) 25.sp else 29.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Dynamic 3-Color Circle of Time (Green > 50%, Orange 20-50%, Red < 20%)
                PauseCountdownRing(
                    status = status,
                    size = 56.dp,
                    strokeWidth = 4.5.dp
                )
            }

            // Bottom Mini Strip: Speaker info & Repeat button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = activeVoiceModel.name.split(" ").firstOrNull()?.let { "Voice: $it" } ?: activeVoiceModel.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onRepeatChunk,
                    modifier = Modifier
                        .size(20.dp)
                        .testTag("btn_repeat_present")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Repeat chunk",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

/**
 * Integrated Playback Control Bar attached right below the avatar & text boxes.
 * Guaranteed to be visible on screen!
 */
@Composable
private fun IntegratedPlaybackBar(
    status: PacerStatus,
    hasPrev: Boolean,
    hasNext: Boolean,
    onTogglePlayPause: () -> Unit,
    onPrevChunk: () -> Unit,
    onNextChunk: () -> Unit,
    onRepeatChunk: () -> Unit,
    onAddExtraPause: () -> Unit,
    speechRate: Float,
    onSpeedCycle: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isPlaying = status is PacerStatus.Speaking || status is PacerStatus.Pausing

    val infiniteTransition = rememberInfiniteTransition(label = "controls_anim")
    val playPulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isPlaying) 1.05f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "play_pulse"
    )

    Card(
        modifier = modifier.testTag("integrated_playback_bar"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f)
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Previous Chunk
            FilledTonalIconButton(
                onClick = onPrevChunk,
                enabled = hasPrev,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("btn_prev_chunk")
            ) {
                Icon(
                    imageVector = AppIcons.ArrowBack,
                    contentDescription = "Previous chunk",
                    modifier = Modifier.size(18.dp)
                )
            }

            // Replay Current Chunk
            FilledTonalIconButton(
                onClick = onRepeatChunk,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("btn_replay_chunk")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Replay chunk",
                    modifier = Modifier.size(18.dp)
                )
            }

            // HERO PLAY / PAUSE BUTTON (Centerpiece)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                contentColor = if (isPlaying) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                border = if (isPlaying) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)) else null,
                modifier = Modifier
                    .scale(playPulseScale)
                    .height(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onTogglePlayPause() }
                    .testTag("btn_play_pause")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) AppIcons.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause dictation" else "Start dictation",
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isPlaying) "PAUSE" else "PLAY",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            // Next Chunk
            FilledTonalIconButton(
                onClick = onNextChunk,
                enabled = hasNext,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("btn_next_chunk")
            ) {
                Icon(
                    imageVector = AppIcons.ArrowForward,
                    contentDescription = "Next chunk",
                    modifier = Modifier.size(18.dp)
                )
            }

            // +3s Extra Writing Time Quick Button
            OutlinedButton(
                onClick = onAddExtraPause,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .height(32.dp)
                    .testTag("btn_extra_pause_quick"),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("+3s", fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }

            // Speed toggle button
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = onSpeedCycle != null) { onSpeedCycle?.invoke() }
                    .testTag("btn_speed_toggle")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${String.format(java.util.Locale.US, "%.1f", speechRate)}x",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

/**
 * Animated soundwave equalizer bars shown when speaking.
 */
@Composable
fun SoundwaveBarsAnimation(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "soundwave")
    val h1 by infiniteTransition.animateFloat(
        initialValue = 3f, targetValue = 11f,
        animationSpec = infiniteRepeatable(tween(240, easing = LinearEasing), RepeatMode.Reverse),
        label = "h1"
    )
    val h2 by infiniteTransition.animateFloat(
        initialValue = 9f, targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(320, easing = LinearEasing), RepeatMode.Reverse),
        label = "h2"
    )
    val h3 by infiniteTransition.animateFloat(
        initialValue = 4f, targetValue = 12f,
        animationSpec = infiniteRepeatable(tween(280, easing = LinearEasing), RepeatMode.Reverse),
        label = "h3"
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(1.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(2.dp).height(h1.dp).background(Color.White, RoundedCornerShape(1.dp)))
        Box(modifier = Modifier.width(2.dp).height(h2.dp).background(Color.White, RoundedCornerShape(1.dp)))
        Box(modifier = Modifier.width(2.dp).height(h3.dp).background(Color.White, RoundedCornerShape(1.dp)))
    }
}

/**
 * Voice wave. Its height, speed and colour follow the emotion being spoken; it is flat when silent.
 * It is an animation, not a measurement of the audio.
 */
@Composable
fun VoiceSoundWaveVisualizer(
    emotion: com.example.tts.Emotion?,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "voice_wave")
    val duration = (900 / (emotion?.rate ?: 1f)).toInt()
    val phase by key(duration) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 6.2832f,
            animationSpec = infiniteRepeatable(tween(duration, easing = LinearEasing), RepeatMode.Restart),
            label = "phase"
        )
    }
    val color = emotion?.let { Color(it.colorHex) } ?: MaterialTheme.colorScheme.outline
    val strength = emotion?.let { it.volume * it.pitch } ?: 0f
    androidx.compose.foundation.Canvas(modifier) {
        val bars = 48
        val step = size.width / bars
        for (i in 0 until bars) {
            val shape = kotlin.math.sin(i * 0.55f + phase) * kotlin.math.sin(i * 0.21f - phase)
            val h = 3.dp.toPx() + (size.height - 3.dp.toPx()) * kotlin.math.abs(shape) * strength.coerceAtMost(1f)
            val x = step * (i + 0.5f)
            drawLine(
                color,
                androidx.compose.ui.geometry.Offset(x, (size.height - h) / 2),
                androidx.compose.ui.geometry.Offset(x, (size.height + h) / 2),
                strokeWidth = step * 0.55f,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        }
    }
}
