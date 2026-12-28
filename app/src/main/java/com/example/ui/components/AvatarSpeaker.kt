package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.tts.AvatarRegistry
import com.example.tts.CharacterType
import com.example.tts.Emotion
import com.example.tts.PacerStatus
import com.example.tts.VoiceModel
import com.example.tts.VoiceRegistry
import kotlinx.coroutines.delay

/** An original drawn teacher that blinks, talks and shows the emotion being spoken. */
@Composable
fun AvatarSquareBox(
    status: PacerStatus,
    avatarType: CharacterType,
    speechRate: Float = 1.0f,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val speaking = status as? PacerStatus.Speaking
    val emotion = speaking?.emotion ?: Emotion.NORMAL
    val item = AvatarRegistry.getByType(avatarType)
    val shirt = Color(item.colorHex)
    val female = VoiceRegistry.getModelForCharacter(avatarType).gender == "Female"
    var mouth by remember { mutableStateOf(0f) }
    var blink by remember { mutableStateOf(false) }

    LaunchedEffect(speaking != null, speechRate) {
        var i = 0
        val shapes = floatArrayOf(0.3f, 1f, 0.5f, 0.8f, 0f)
        while (speaking != null) {
            mouth = shapes[i++ % shapes.size]
            delay((110 / speechRate.coerceIn(0.5f, 2.5f)).toLong())
        }
        mouth = 0f
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay((2500L..4500L).random())
            blink = true
            delay(120)
            blink = false
        }
    }

    Canvas(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(shirt.copy(alpha = 0.18f))
            .border(2.dp, Color(emotion.colorHex), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        val w = size.width
        val h = size.height
        fun at(x: Float, y: Float) = Offset(w * x, h * y)
        val ink = Color(0xFF2B1B17)

        drawOval(shirt, at(0.14f, 0.80f), Size(w * 0.72f, h * 0.5f))
        drawCircle(ink, w * 0.33f, at(0.5f, 0.42f))
        if (female) drawCircle(ink, w * 0.13f, at(0.5f, 0.13f))
        drawCircle(Color(0xFFE8B48C), w * 0.28f, at(0.5f, 0.50f))

        val inner = when (emotion) {
            Emotion.ANGRY -> 0.045f
            Emotion.SERIOUS -> 0.02f
            Emotion.SAD -> -0.045f
            else -> 0f
        }
        val lift = if (emotion == Emotion.EXCITED || emotion == Emotion.HAPPY || emotion == Emotion.QUESTION) 0.025f else 0f
        for (side in listOf(-1f, 1f)) {
            val x = 0.5f + side * 0.11f
            drawLine(ink, at(x - side * 0.05f, 0.40f - lift + inner), at(x + side * 0.05f, 0.40f - lift), w * 0.022f, StrokeCap.Round)
            if (blink || emotion == Emotion.CALM) drawLine(ink, at(x - 0.03f, 0.47f), at(x + 0.03f, 0.47f), w * 0.02f, StrokeCap.Round)
            else drawCircle(ink, w * 0.028f, at(x, 0.47f))
        }

        val lips = Color(0xFF8E2F3C)
        if (mouth > 0f) {
            val width = if (emotion == Emotion.WHISPER) 0.09f else 0.15f
            drawOval(lips, at(0.5f - width / 2, 0.63f - mouth * 0.04f), Size(w * width, h * (0.02f + mouth * 0.08f)))
        } else {
            val curve = when (emotion) {
                Emotion.HAPPY, Emotion.EXCITED -> 0.08f
                Emotion.SAD, Emotion.ANGRY -> -0.05f
                Emotion.SERIOUS -> 0f
                else -> 0.035f
            }
            val path = Path().apply {
                moveTo(w * 0.42f, h * 0.63f)
                quadraticBezierTo(w * 0.5f, h * (0.63f + curve), w * 0.58f, h * 0.63f)
            }
            drawPath(path, lips, style = Stroke(w * 0.022f, cap = StrokeCap.Round))
        }
    }
}

@Composable
fun AvatarSelectorChipsRow(
    selectedAvatar: CharacterType,
    onSelectAvatar: (CharacterType) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AvatarRegistry.avatars.forEach { item ->
            FilterChip(
                selected = item.characterType == selectedAvatar,
                onClick = { onSelectAvatar(item.characterType) },
                label = { Text("${item.emoji} ${item.name}") }
            )
        }
    }
}

@Composable
fun AvatarSpeaker(
    avatarType: CharacterType,
    status: PacerStatus,
    speechRate: Float = 1.0f,
    onDismiss: () -> Unit = {},
    onSelectVoice: (VoiceModel) -> Unit = {}
) {
    val item = AvatarRegistry.getByType(avatarType)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${item.emoji} ${item.name}") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AvatarSquareBox(status, avatarType, speechRate, modifier = Modifier.size(200.dp))
            }
        },
        confirmButton = {
            TextButton(onClick = { onSelectVoice(VoiceRegistry.getModelForCharacter(avatarType)) }) { Text("Use this voice") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
