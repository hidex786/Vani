package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberAccent
import java.util.Locale

@Composable
fun FloatInputSlider(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    step: Float = 0.1f,
    unitSuffix: String = "s",
    decimalPlaces: Int = 1
) {
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }
    var textInput by remember { mutableStateOf(formatFloat(value, decimalPlaces)) }

    LaunchedEffect(value) {
        if (!isFocused) {
            textInput = formatFloat(value, decimalPlaces)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Box where user can directly enter/type value
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .border(
                        width = if (isFocused) 1.5.dp else 1.dp,
                        color = if (isFocused) AmberAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                BasicTextField(
                    value = textInput,
                    onValueChange = { newStr ->
                        // Allow digits and at most one decimal point
                        val sanitized = newStr.filter { it.isDigit() || it == '.' }
                        if (sanitized.count { it == '.' } <= 1 && sanitized.length <= 6) {
                            textInput = sanitized
                            val parsed = sanitized.toFloatOrNull()
                            if (parsed != null) {
                                val clamped = parsed.coerceIn(valueRange.start, valueRange.endInclusive)
                                onValueChange(clamped)
                            }
                        }
                    },
                    modifier = Modifier
                        .width(48.dp)
                        .onFocusChanged { focusState ->
                            isFocused = focusState.isFocused
                            if (!focusState.isFocused) {
                                val parsed = textInput.toFloatOrNull() ?: value
                                val clamped = parsed.coerceIn(valueRange.start, valueRange.endInclusive)
                                onValueChange(clamped)
                                textInput = formatFloat(clamped, decimalPlaces)
                            }
                        },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End
                    ),
                    cursorBrush = SolidColor(AmberAccent),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            val parsed = textInput.toFloatOrNull() ?: value
                            val clamped = parsed.coerceIn(valueRange.start, valueRange.endInclusive)
                            onValueChange(clamped)
                            textInput = formatFloat(clamped, decimalPlaces)
                            focusManager.clearFocus()
                        }
                    )
                )

                if (unitSuffix.isNotBlank()) {
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = unitSuffix,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = { newVal ->
                val rounded = Math.round(newVal / step) * step
                val clamped = rounded.coerceIn(valueRange.start, valueRange.endInclusive)
                onValueChange(clamped)
                textInput = formatFloat(clamped, decimalPlaces)
            },
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = AmberAccent,
                activeTrackColor = AmberAccent
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun IntInputSlider(
    title: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    valueRange: IntRange,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    unitSuffix: String = ""
) {
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }
    var textInput by remember { mutableStateOf(value.toString()) }

    LaunchedEffect(value) {
        if (!isFocused) {
            textInput = value.toString()
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Box where user can directly enter/type value
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .border(
                        width = if (isFocused) 1.5.dp else 1.dp,
                        color = if (isFocused) AmberAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                BasicTextField(
                    value = textInput,
                    onValueChange = { newStr ->
                        val sanitized = newStr.filter { it.isDigit() }
                        if (sanitized.length <= 4) {
                            textInput = sanitized
                            val parsed = sanitized.toIntOrNull()
                            if (parsed != null) {
                                val clamped = parsed.coerceIn(valueRange.first, valueRange.last)
                                onValueChange(clamped)
                            }
                        }
                    },
                    modifier = Modifier
                        .width(44.dp)
                        .onFocusChanged { focusState ->
                            isFocused = focusState.isFocused
                            if (!focusState.isFocused) {
                                val parsed = textInput.toIntOrNull() ?: value
                                val clamped = parsed.coerceIn(valueRange.first, valueRange.last)
                                onValueChange(clamped)
                                textInput = clamped.toString()
                            }
                        },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End
                    ),
                    cursorBrush = SolidColor(AmberAccent),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            val parsed = textInput.toIntOrNull() ?: value
                            val clamped = parsed.coerceIn(valueRange.first, valueRange.last)
                            onValueChange(clamped)
                            textInput = clamped.toString()
                            focusManager.clearFocus()
                        }
                    )
                )

                if (unitSuffix.isNotBlank()) {
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = unitSuffix,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Slider(
            value = value.toFloat().coerceIn(valueRange.first.toFloat(), valueRange.last.toFloat()),
            onValueChange = { newVal ->
                val intVal = newVal.toInt().coerceIn(valueRange.first, valueRange.last)
                onValueChange(intVal)
                textInput = intVal.toString()
            },
            valueRange = valueRange.first.toFloat()..valueRange.last.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = AmberAccent,
                activeTrackColor = AmberAccent
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun formatFloat(value: Float, decimalPlaces: Int): String {
    return String.format(Locale.US, "%.${decimalPlaces}f", value)
}
