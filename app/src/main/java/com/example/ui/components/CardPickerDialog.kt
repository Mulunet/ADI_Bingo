package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.BingoColumn
import com.example.data.model.GameConfig
import com.example.domain.CardGenerator
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.RobotoSlabFontFamily

private data class CardRangeTab(
    val label: String?,
    val start: Int,
    val end: Int
)

private val CARD_RANGE_TABS = listOf(
    CardRangeTab(label = null, start = 1, end = GameConfig.MAX_PICKER_CARD_NUMBER),
    CardRangeTab(label = "1–100", start = 1, end = 100),
    CardRangeTab(label = "101–200", start = 101, end = 200),
    CardRangeTab(label = "201–300", start = 201, end = 300),
    CardRangeTab(label = "301–400", start = 301, end = 400),
    CardRangeTab(label = "401–500", start = 401, end = GameConfig.MAX_PICKER_CARD_NUMBER)
)

@Composable
fun CardPickerDialog(
    selectedCardNumbers: List<Int>,
    stakePerCard: Int,
    occupiedCardIds: Set<Int> = emptySet(),
    onToggleCardNumber: (Int) -> Unit,
    onClearSelection: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var previewCardNumber by remember { mutableStateOf<Int?>(null) }
    var selectedRangeIndex by remember { mutableIntStateOf(0) }

    val activeRange = CARD_RANGE_TABS.getOrElse(selectedRangeIndex) { CARD_RANGE_TABS.first() }
    val visibleCardNumbers = remember(selectedRangeIndex) {
        (activeRange.start..activeRange.end).toList()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF10142A),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 660.dp)
                .testTag("lucky_card_picker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF555CE1),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.GridView,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = strings.luckyCardPickerTitle,
                                fontFamily = RobotoSlabFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                color = CreamText
                            )
                            Text(
                                text = strings.luckyCardPickerSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = CreamText.copy(alpha = 0.72f)
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = strings.close,
                            tint = CreamText
                        )
                    }
                }

                // HUD + Legend row (YOURS / OPEN / TAKEN)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LegendChip(
                            color = Color(0xFF2FE6B6),
                            label = strings.yoursLegend
                        )
                        LegendChip(
                            color = Color(0xFF4C5AF0),
                            label = strings.openLegend
                        )
                        if (occupiedCardIds.isNotEmpty()) {
                            LegendChip(
                                color = Color(0xFF333B5C),
                                label = strings.takenLegend
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GoldCoin.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "${selectedCardNumbers.size}/${GameConfig.MAX_CARDS} • ${selectedCardNumbers.size * stakePerCard} ${strings.etbUnit}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldCoin,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                // Range filter jump pills for 1..500 matrix
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CARD_RANGE_TABS.forEachIndexed { idx, tab ->
                        val isSelected = selectedRangeIndex == idx
                        Surface(
                            onClick = { selectedRangeIndex = idx },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) GoldCoin else Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) GoldCoin else Color.White.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier.testTag("picker_range_tab_$idx")
                        ) {
                            Text(
                                text = tab.label ?: strings.allCardsRange,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) DeepRoyalViolet else CreamText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // 10-Column 1..500 Matrix Grid
                LazyVerticalGrid(
                    columns = GridCells.Fixed(10),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 360.dp)
                ) {
                    items(visibleCardNumbers, key = { it }) { cardNum ->
                        val isYours = cardNum in selectedCardNumbers
                        val isTaken = !isYours && cardNum in occupiedCardIds
                        val isLimitReached = !isYours && selectedCardNumbers.size >= GameConfig.MAX_CARDS
                        val isEnabled = isYours || (!isTaken && !isLimitReached)

                        Box(
                            modifier = Modifier
                                .aspectRatio(0.95f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    when {
                                        isYours -> Brush.linearGradient(
                                            listOf(Color(0xFF1DB954), Color(0xFF2FE6B6))
                                        )
                                        isTaken -> Brush.linearGradient(
                                            listOf(Color(0xFF23283F), Color(0xFF1C2034))
                                        )
                                        isLimitReached -> Brush.linearGradient(
                                            listOf(Color(0xFF20253E), Color(0xFF20253E))
                                        )
                                        else -> Brush.linearGradient(
                                            listOf(Color(0xFF4C5AF0), Color(0xFF6B42C2))
                                        )
                                    }
                                )
                                .border(
                                    width = if (isYours) 1.5.dp else 0.dp,
                                    color = if (isYours) Color.White else Color.Transparent,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable(enabled = isEnabled) {
                                    previewCardNumber = cardNum
                                }
                                .testTag("picker_card_tile_$cardNum"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$cardNum",
                                fontWeight = FontWeight.Bold,
                                fontSize = if (cardNum >= 100) 9.5.sp else 11.sp,
                                maxLines = 1,
                                color = when {
                                    isYours -> DeepRoyalViolet
                                    isTaken -> Color.White.copy(alpha = 0.25f)
                                    isLimitReached -> Color.White.copy(alpha = 0.35f)
                                    else -> Color.White
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selectedCardNumbers.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onClearSelection,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(strings.clearLabel, color = CreamText)
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldCoin),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("lucky_picker_done_button")
                    ) {
                        Text(
                            text = strings.doneLabel,
                            color = DeepRoyalViolet,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // 5x5 Deterministic Card Preview Modal on tile tap
    val inspectedNumber = previewCardNumber
    if (inspectedNumber != null) {
        val previewCard = remember(inspectedNumber) {
            CardGenerator.generateDeterministicCard(inspectedNumber)
        }
        val alreadyPicked = inspectedNumber in selectedCardNumbers
        Dialog(onDismissRequest = { previewCardNumber = null }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF151936),
                border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_preview_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF555CE1)
                            ) {
                                Text(
                                    text = "#$inspectedNumber",
                                    fontFamily = RobotoSlabFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = "$stakePerCard ${strings.etbUnit}",
                                fontWeight = FontWeight.Bold,
                                color = GoldCoin,
                                fontSize = 14.sp
                            )
                        }
                        IconButton(
                            onClick = { previewCardNumber = null },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = strings.close,
                                tint = CreamText
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        BingoColumn.entries.forEach { col ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(col.color),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = col.letter,
                                    fontFamily = RobotoSlabFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        for (row in 0 until 5) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                for (col in 0 until 5) {
                                    val cell = previewCard.cells[row * 5 + col]
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1.1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (cell.isFreeSpot) GoldCoin else Color(0xFF22284A)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (cell.isFreeSpot) {
                                            Icon(
                                                imageVector = Icons.Filled.Star,
                                                contentDescription = strings.freeSpot,
                                                tint = DeepRoyalViolet,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Text(
                                                text = cell.number?.toString().orEmpty(),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = Color.White,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { previewCardNumber = null },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(strings.cancel, color = CreamText)
                        }
                        Button(
                            onClick = {
                                onToggleCardNumber(inspectedNumber)
                                previewCardNumber = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (alreadyPicked) Color(0xFFD61F3C) else Color(0xFF22C55E)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .height(48.dp)
                                .testTag("preview_accept_card_button")
                        ) {
                            Icon(
                                imageVector = if (alreadyPicked) Icons.Filled.Close else Icons.Filled.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (alreadyPicked) strings.removeCardAction else strings.acceptCardAction,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendChip(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = CreamText.copy(alpha = 0.85f)
        )
    }
}
