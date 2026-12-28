package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.ai.HindiQuestionCategory
import com.example.ai.HindiQuestionsSheetData
import com.example.ui.theme.AppIcons

@Composable
fun HindiQuestionsDialog(
    sheetData: HindiQuestionsSheetData?,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onRegenerate: () -> Unit,
    onSpeakText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboardManager = LocalClipboardManager.current
    var selectedCategoryFilter by remember { mutableStateOf<HindiQuestionCategory?>(null) }
    val revealedAnswers = remember { mutableStateMapOf<Int, Boolean>() }
    val userSelectedOptions = remember { mutableStateMapOf<Int, Int>() }

    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val onPrimaryContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val surfaceColor = MaterialTheme.colorScheme.surface
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val primaryColor = MaterialTheme.colorScheme.primary

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = modifier
            .padding(16.dp)
            .fillMaxWidth()
            .testTag("hindi_questions_dialog"),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = primaryContainer,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("❓", fontSize = 18.sp)
                        }
                    }
                    Column {
                        Text(
                            text = "प्रश्नोत्तरी एवं अभ्यास (Q&A Quiz)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = sheetData?.transcriptionTitle ?: "गद्यांश प्रश्न",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(48.dp))
                        Text(
                            text = "गद्यांश का विश्लेषण कर सटीक प्रश्न तैयार किए जा रहे हैं...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (sheetData == null || sheetData.questions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "कोई प्रश्न उपलब्ध नहीं हैं। कृपया पुन: प्रयास करें।",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                val questions = sheetData.questions.filter {
                    selectedCategoryFilter == null || it.category == selectedCategoryFilter
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    // Category Chips Filter
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategoryFilter == null,
                            onClick = { selectedCategoryFilter = null },
                            label = { Text("सभी (${sheetData.questions.size})", fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = selectedCategoryFilter == HindiQuestionCategory.WHAT,
                            onClick = { selectedCategoryFilter = HindiQuestionCategory.WHAT },
                            label = { Text("तथ्य/परिभाषा", fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = selectedCategoryFilter == HindiQuestionCategory.WHY,
                            onClick = { selectedCategoryFilter = HindiQuestionCategory.WHY },
                            label = { Text("कारण", fontSize = 12.sp) }
                        )
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .height((440).dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(questions, key = { it.id }) { q ->
                            val isRevealed = revealedAnswers[q.id] ?: false
                            val chosenOption = userSelectedOptions[q.id]

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    outlineVariant.copy(alpha = 0.6f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = primaryContainer
                                        ) {
                                            Text(
                                                text = "Q${q.id} • ${q.category.icon} ${q.category.hindiTitle}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            IconButton(
                                                onClick = { onSpeakText(q.questionText) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = AppIcons.Play,
                                                    contentDescription = "Speak Question",
                                                    modifier = Modifier.size(16.dp),
                                                    tint = primaryColor
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    clipboardManager.setText(
                                                        AnnotatedString("प्रश्न: ${q.questionText}\nउत्तर: ${q.answerText}")
                                                    )
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Text("📋", fontSize = 14.sp)
                                            }
                                        }
                                    }

                                    // Question text
                                    Text(
                                        text = q.questionText,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = onSurfaceColor
                                    )

                                    // Multiple Choice Options (if present)
                                    if (q.options.isNotEmpty()) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(top = 4.dp)
                                        ) {
                                            q.options.forEachIndexed { optIdx, optText ->
                                                val isSelected = chosenOption == optIdx
                                                val isCorrect = optIdx == q.correctOptionIndex
                                                val showResult = chosenOption != null

                                                val bgColor = when {
                                                    showResult && isCorrect -> Color(0xFF10B981).copy(alpha = 0.15f)
                                                    showResult && isSelected && !isCorrect -> Color(0xFFEF4444).copy(alpha = 0.15f)
                                                    isSelected -> primaryContainer.copy(alpha = 0.4f)
                                                    else -> surfaceColor
                                                }

                                                val borderColor = when {
                                                    showResult && isCorrect -> Color(0xFF10B981)
                                                    showResult && isSelected && !isCorrect -> Color(0xFFEF4444)
                                                    else -> outlineVariant.copy(alpha = 0.4f)
                                                }

                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = bgColor,
                                                    border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            userSelectedOptions[q.id] = optIdx
                                                            revealedAnswers[q.id] = true
                                                        }
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Text(
                                                            text = "${('A' + optIdx)}.",
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 12.sp,
                                                            color = primaryColor
                                                        )
                                                        Text(
                                                            text = optText,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (showResult && isCorrect) {
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = "Correct",
                                                                tint = Color(0xFF10B981),
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Reveal Answer Button & Text
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = { revealedAnswers[q.id] = !isRevealed },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Text(
                                                text = if (isRevealed) "उत्तर छुपाएं" else "सटीक उत्तर देखें",
                                                fontSize = 11.sp
                                            )
                                        }

                                        if (isRevealed) {
                                            TextButtonWithSpeak(
                                                text = "सुनें 🔊",
                                                onClick = { onSpeakText(q.answerText) }
                                            )
                                        }
                                    }

                                    if (isRevealed) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = surfaceColor,
                                            border = androidx.compose.foundation.BorderStroke(
                                                1.dp,
                                                Color(0xFF10B981).copy(alpha = 0.5f)
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = "✓ सही उत्तर:",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF10B981)
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = q.answerText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = onSurfaceColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            FilledTonalButton(onClick = onDismiss) {
                Text("पूर्ण (Done)")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onRegenerate, enabled = !isLoading) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("पुनः तैयार करें")
            }
        }
    )
}

@Composable
private fun TextButtonWithSpeak(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
    )
}
