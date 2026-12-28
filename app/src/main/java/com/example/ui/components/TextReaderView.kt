package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import com.example.tts.ChunkItem
import com.example.tts.StructureKind
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TextReaderView(
    chunks: List<ChunkItem>,
    currentChunkIndex: Int,
    onChunkClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    fontSizeSp: Int = 16
) {
    val scrollState = rememberScrollState()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("text_reader_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = CardDefaults.outlinedCardBorder(enabled = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header hint
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FULL PASSAGE CHUNKS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.sp
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Tap to jump speech",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Scrollable Flow of Chunks
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .verticalScroll(scrollState)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    chunks.forEach { chunk ->
                        val isCurrent = chunk.index == currentChunkIndex
                        val isPast = chunk.index < currentChunkIndex

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                isCurrent -> AmberContainer
                                chunk.isCommand -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                                isPast -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            },
                            border = when {
                                isCurrent -> androidx.compose.foundation.BorderStroke(2.dp, AmberAccent)
                                chunk.isCommand -> androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                                else -> null
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onChunkClick(chunk.index) }
                                .testTag("chunk_item_${chunk.index}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                if (chunk.structureKind != StructureKind.NONE) {
                                    val iconText = when (chunk.structureKind) {
                                        StructureKind.HEADING -> "📌"
                                        StructureKind.POINT -> "🎯"
                                        StructureKind.BULLET -> "•"
                                        StructureKind.NUMBERING -> "🔢"
                                        else -> ""
                                    }
                                    Text(
                                        text = "$iconText ",
                                        fontSize = (fontSizeSp - 2).sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = chunk.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = fontSizeSp.sp,
                                        lineHeight = (fontSizeSp + 7).sp
                                    ),
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        isCurrent -> MaterialTheme.colorScheme.onSecondaryContainer
                                        chunk.isCommand -> MaterialTheme.colorScheme.secondary
                                        isPast -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )

                                if (chunk.isParagraphChange) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "¶",
                                        color = AmberAccent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = (fontSizeSp - 1).sp
                                    )
                                } else if (chunk.hasFullStop && !chunk.isCommand) {
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "•",
                                        color = AmberAccent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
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
