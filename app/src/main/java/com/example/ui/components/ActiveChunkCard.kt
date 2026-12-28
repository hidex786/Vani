package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tts.ChunkItem
import com.example.tts.PacerStatus
import com.example.tts.VoiceModel
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AppIcons
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ActiveChunkCard(
    currentChunk: ChunkItem?,
    totalChunks: Int,
    status: PacerStatus,
    activeVoiceModel: VoiceModel,
    onRepeatChunk: () -> Unit,
    onSwipeNext: () -> Unit,
    onSwipePrev: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSpeaking = status is PacerStatus.Speaking
    val isPausing = status is PacerStatus.Pausing

    val infiniteTransition = rememberInfiniteTransition(label = "pulse_anim")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val cardBg by animateColorAsState(
        targetValue = when {
            isSpeaking -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            isPausing -> AmberContainer.copy(alpha = 0.65f)
            else -> MaterialTheme.colorScheme.surface
        },
        label = "card_bg"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            isSpeaking -> MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha)
            isPausing -> AmberAccent
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "border_color"
    )

    // Interactive Swipe Handling
    val coroutineScope = rememberCoroutineScope()
    val dragOffsetX = remember { Animatable(0f) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("active_chunk_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = androidx.compose.foundation.BorderStroke(
            width = if (isSpeaking || isPausing) 2.5.dp else 1.dp,
            color = borderColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSpeaking) 6.dp else 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Status Bar: Speaking / Pausing State & Quick Replay
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        isSpeaking -> MaterialTheme.colorScheme.primary
                        isPausing -> AmberAccent
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when {
                                isSpeaking -> AppIcons.VolumeUp
                                isPausing -> AppIcons.PauseCircle
                                else -> AppIcons.RecordVoiceOver
                            },
                            contentDescription = null,
                            tint = when {
                                isSpeaking -> MaterialTheme.colorScheme.onPrimary
                                isPausing -> MaterialTheme.colorScheme.onPrimary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isSpeaking -> "Speaking: ${activeVoiceModel.name}"
                                isPausing -> (status as PacerStatus.Pausing).pauseReason
                                status is PacerStatus.Completed -> "Dictation Complete"
                                else -> "Ready to Dictate"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isSpeaking -> MaterialTheme.colorScheme.onPrimary
                                isPausing -> MaterialTheme.colorScheme.onPrimary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (currentChunk != null && totalChunks > 0) {
                        Text(
                            text = "${currentChunk.index + 1}/$totalChunks",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }

                    FilledTonalIconButton(
                        onClick = onRepeatChunk,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("repeat_chunk_button"),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = AmberAccent.copy(alpha = 0.15f),
                            contentColor = AmberAccent
                        )
                    ) {
                        Icon(
                            imageVector = AppIcons.Replay,
                            contentDescription = "Replay current words",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // THE SPEAKING WORDS DISPLAY BOX - SWIPABLE (Left = Next, Right = Prev)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(dragOffsetX.value.roundToInt(), 0) }
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (isSpeaking) MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                    )
                    .border(
                        width = 1.dp,
                        color = if (isSpeaking) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                coroutineScope.launch {
                                    if (dragOffsetX.value < -80f) {
                                        // Swiped left -> Next chunk
                                        onSwipeNext()
                                    } else if (dragOffsetX.value > 80f) {
                                        // Swiped right -> Previous chunk
                                        onSwipePrev()
                                    }
                                    dragOffsetX.animateTo(0f, spring())
                                }
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                coroutineScope.launch {
                                    dragOffsetX.snapTo((dragOffsetX.value + dragAmount).coerceIn(-180f, 180f))
                                }
                            }
                        )
                    }
                    .padding(vertical = 22.dp, horizontal = 16.dp)
                    .testTag("swipable_speaking_box"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Header in box: Speaking vs Writing
                    if (isSpeaking) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "NOW SPEAKING",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 1.5.sp
                            )
                        }
                    } else if (isPausing) {
                        val pauseInfo = status as PacerStatus.Pausing
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            Text(
                                text = "✍️ WRITE DOWN • ${String.format(Locale.US, "%.1f", pauseInfo.remainingSeconds)}s LEFT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AmberAccent,
                                letterSpacing = 1.2.sp
                            )
                        }
                    }

                    // The Actual Words Display
                    // REMAINS VISIBLE throughout speaking and pausing, and changes only when chunk writing time is over!
                    val activeWordsText = when (status) {
                        is PacerStatus.Speaking -> status.text
                        is PacerStatus.Pausing -> status.text
                        is PacerStatus.PausedByUser -> status.text
                        else -> currentChunk?.text ?: "Press Play to begin speech dictation"
                    }

                    AnimatedContent(
                        targetState = activeWordsText,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "active_speaking_words"
                    ) { text ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = if (text.length > 30) 22.sp else if (text.length > 20) 26.sp else 30.sp,
                                lineHeight = 40.sp,
                                letterSpacing = 0.2.sp
                            ),
                            color = when {
                                isSpeaking -> MaterialTheme.colorScheme.primary
                                isPausing -> MaterialTheme.colorScheme.onSurface
                                currentChunk != null -> MaterialTheme.colorScheme.onSurface
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Swipe hint
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = AppIcons.Swipe,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Swipe box left or right to change chunk",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Guidance & Punctuation badge footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentChunk != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (currentChunk.hasFullStop) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "Full Stop",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (currentChunk.hasBracket) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = "Bracket",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (currentChunk.hasLineBreak) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = AmberAccent.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "Line Break",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberAccent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Text(
                    text = if (isSpeaking) "Listen & prepare" else if (isPausing) "Write words now" else "Tap play to start",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
