package `in`.vaani.teacher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import `in`.vaani.engine.Emotion
import `in`.vaani.engine.Mouth
import `in`.vaani.engine.Visemes
import kotlin.random.Random
import kotlinx.coroutines.delay

/** A drawn teacher: blinks, moves its mouth while speaking and shows the current emotion. */
@Composable
fun DrawnAvatar(speaking: Boolean, word: String, emotion: Emotion, modifier: Modifier = Modifier) {
    var blink by remember { mutableStateOf(false) }
    var mouth by remember { mutableStateOf(Mouth.CLOSED) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(2000, 5000))
            blink = true
            delay(130)
            blink = false
        }
    }
    LaunchedEffect(speaking, word) {
        // Without word timing from the engine, keep the mouth moving in a simple cycle.
        val shapes = Visemes.of(word).ifEmpty { listOf(Mouth.SMALL, Mouth.OPEN, Mouth.WIDE, Mouth.CLOSED) }
        var i = 0
        while (speaking) {
            mouth = shapes[i % shapes.size]
            i++
            delay(100)
            if (word.isNotEmpty() && i >= shapes.size) break
        }
        mouth = Mouth.CLOSED
    }

    Canvas(modifier.size(160.dp).semantics { contentDescription = "Teacher, ${emotion.name.lowercase()}" }) {
        val w = size.width
        val h = size.height
        fun at(x: Float, y: Float) = Offset(w * x, h * y)
        val ink = Color(0xFF2B1B17)
        drawCircle(ink, w * 0.40f, at(0.5f, 0.46f))
        drawCircle(Color(0xFFE8B48C), w * 0.34f, at(0.5f, 0.52f))

        val brow = when (emotion) {
            Emotion.ANGRY -> -0.05f
            Emotion.SERIOUS -> -0.02f
            Emotion.SAD -> 0.05f
            else -> 0f
        }
        val raise = if (emotion in listOf(Emotion.EXCITED, Emotion.CURIOUS, Emotion.HAPPY)) 0.03f else 0f
        for (side in listOf(-1f, 1f)) {
            val eye = 0.5f + side * 0.13f
            val lift = if (emotion == Emotion.CURIOUS && side < 0) 0f else raise
            drawLine(ink, at(eye - side * 0.06f, 0.39f - lift - brow), at(eye + side * 0.06f, 0.39f - lift), w * 0.02f, StrokeCap.Round)
            if (blink || emotion == Emotion.CALM) drawLine(ink, at(eye - 0.035f, 0.47f), at(eye + 0.035f, 0.47f), w * 0.02f, StrokeCap.Round)
            else drawCircle(ink, w * if (emotion == Emotion.EXCITED) 0.042f else 0.032f, at(eye, 0.47f))
            drawCircle(Color(0xFF455A64), w * 0.085f, at(eye, 0.47f), style = Stroke(w * 0.012f))
        }
        drawLine(Color(0xFF455A64), at(0.455f, 0.47f), at(0.545f, 0.47f), w * 0.012f)

        val lips = Color(0xFF8E2F3C)
        if (mouth == Mouth.CLOSED) {
            val curve = when (emotion) {
                Emotion.HAPPY, Emotion.EXCITED -> 0.09f
                Emotion.SAD, Emotion.ANGRY -> -0.06f
                Emotion.SERIOUS -> 0f
                else -> 0.04f
            }
            val path = Path().apply {
                moveTo(w * 0.40f, h * 0.67f)
                quadraticBezierTo(w * 0.5f, h * (0.67f + curve), w * 0.60f, h * 0.67f)
            }
            drawPath(path, lips, style = Stroke(w * 0.025f, cap = StrokeCap.Round))
        } else {
            val (mw, mh) = when (mouth) {
                Mouth.OPEN -> 0.17f to 0.13f
                Mouth.ROUND -> 0.10f to 0.11f
                Mouth.WIDE -> 0.22f to 0.07f
                else -> 0.14f to 0.05f
            }
            val scale = if (emotion == Emotion.WHISPER) 0.6f else 1f
            drawOval(lips, at(0.5f - mw * scale / 2, 0.68f - mh * scale / 2), Size(w * mw * scale, h * mh * scale))
        }
    }
}
