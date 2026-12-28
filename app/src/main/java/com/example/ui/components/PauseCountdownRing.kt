package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tts.PacerStatus
import com.example.ui.theme.AppIcons
import java.util.Locale

// 3 Dynamic Ring Colors based on remaining time percentage / phase
private val ColorRemainingGreen = Color(0xFF10B981)  // Plenty of time remaining (> 50%)
private val ColorRemainingOrange = Color(0xFFF59E0B) // Mid writing time (20% - 50%)
private val ColorRemainingRed = Color(0xFFEF4444)    // Hurry/time running out (< 20%)

@Composable
fun PauseCountdownRing(
    status: PacerStatus,
    modifier: Modifier = Modifier,
    size: Dp = 82.dp,
    strokeWidth: Dp = 6.dp
) {
    val isPausing = status is PacerStatus.Pausing
    val isSpeaking = status is PacerStatus.Speaking
    val isPausedByUser = status is PacerStatus.PausedByUser
    val isCompleted = status is PacerStatus.Completed

    val targetProgress = when (status) {
        is PacerStatus.Pausing -> status.progress.coerceIn(0f, 1f)
        is PacerStatus.Speaking -> 1f
        else -> 0f
    }

    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        label = "countdown_progress"
    )

    // Dynamic 3-stage color based on remaining writing time percentage
    val targetRingColor = when (status) {
        is PacerStatus.Pausing -> {
            when {
                status.progress > 0.50f -> ColorRemainingGreen
                status.progress > 0.20f -> ColorRemainingOrange
                else -> ColorRemainingRed
            }
        }
        is PacerStatus.Speaking -> ColorRemainingGreen
        is PacerStatus.PausedByUser -> Color(0xFF94A3B8)
        is PacerStatus.Completed -> ColorRemainingGreen
        is PacerStatus.Idle -> MaterialTheme.colorScheme.primary
    }

    val animatedRingColor by animateColorAsState(
        targetValue = targetRingColor,
        animationSpec = tween(300),
        label = "ring_color_stage"
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)

    Box(
        modifier = modifier
            .size(size)
            .testTag("pause_countdown_ring"),
        contentAlignment = Alignment.Center
    ) {
        // Circular progress ring
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val radius = (this.size.minDimension - strokePx) / 2f
            val arcSize = androidx.compose.ui.geometry.Size(radius * 2, radius * 2)
            val topLeft = androidx.compose.ui.geometry.Offset(
                (this.size.width - radius * 2) / 2f,
                (this.size.height - radius * 2) / 2f
            )

            // 1. Background track
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // 2. Active animated progress with 3 dynamic colors
            if (isPausing || isSpeaking) {
                drawArc(
                    color = animatedRingColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        // Inner center content - Carefully padded and sized so numbers are never cut or clipped!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(strokeWidth + 2.dp),
            contentAlignment = Alignment.Center
        ) {
            when (status) {
                is PacerStatus.Pausing -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        // Clear numerical countdown - always fully visible without clipping
                        Text(
                            text = String.format(Locale.US, "%.1fs", status.remainingSeconds),
                            fontSize = if (size < 90.dp) 15.sp else 18.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = animatedRingColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = "WRITE",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = animatedRingColor,
                            letterSpacing = 0.5.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }

                is PacerStatus.Speaking -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.VolumeUp,
                            contentDescription = "Speaking",
                            tint = ColorRemainingGreen,
                            modifier = Modifier.size(if (size < 90.dp) 18.dp else 22.dp)
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = "SPEAK",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = ColorRemainingGreen,
                            letterSpacing = 0.5.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }

                is PacerStatus.PausedByUser -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Pause,
                            contentDescription = "Paused",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(if (size < 90.dp) 18.dp else 22.dp)
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = "PAUSED",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 0.5.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }

                is PacerStatus.Completed -> {
                    Text(
                        text = "DONE",
                        fontSize = if (size < 90.dp) 12.sp else 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = ColorRemainingGreen,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }

                is PacerStatus.Idle -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Ready to play",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(if (size < 90.dp) 20.dp else 24.dp)
                        )
                        Text(
                            text = "READY",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
