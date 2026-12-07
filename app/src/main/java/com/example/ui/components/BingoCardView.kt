package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.BingoCard
import com.example.data.model.BingoCell
import com.example.data.model.BingoColumn
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.DaubConfirmedCrimson
import com.example.ui.theme.DaubMarkedAmber
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.RobotoSlabFontFamily
import com.example.ui.theme.WarmWheat

@Composable
fun BingoCardView(
    card: BingoCard,
    drawnNumbers: Set<Int>,
    isCompact: Boolean = false,
    onCellClick: (col: Int, row: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("bingo_card_${card.id}"),
        shape = RoundedCornerShape(if (isCompact) 12.dp else 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isCompact) 4.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 2.dp else 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.cardPrefix}${card.id}",
                    style = if (isCompact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
                    color = DeepRoyalViolet
                )
                if (card.hasBingo) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GoldCoin
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = strings.bingoAchieved,
                                tint = DeepRoyalViolet,
                                modifier = Modifier.size(if (isCompact) 11.dp else 14.dp)
                            )
                            Text(
                                text = strings.bingoAchieved,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = if (isCompact) 9.sp else 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepRoyalViolet
                            )
                        }
                    }
                }
            }

            // B-I-N-G-O Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)),
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 1.dp else 2.dp)
            ) {
                BingoColumn.entries.forEach { column ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(column.color)
                            .padding(vertical = if (isCompact) 3.dp else 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = column.letter,
                            fontFamily = RobotoSlabFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isCompact) 12.sp else 18.sp,
                            color = Color.White
                        )
                    }
                }
            }

            // 5x5 Grid Rows
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WarmWheat, RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                    .border(1.dp, CardBorderLight, RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                    .padding(if (isCompact) 1.dp else 2.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 1.dp else 2.dp)
            ) {
                for (row in 0 until 5) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 1.dp else 2.dp)
                    ) {
                        for (col in 0 until 5) {
                            val cell = card.cells[row * 5 + col]
                            val isNumberDrawn = cell.number != null && cell.number in drawnNumbers
                            BingoCellView(
                                cell = cell,
                                isCompact = isCompact,
                                freeLabel = strings.freeSpot,
                                isNumberDrawnHint = isNumberDrawn && !cell.isDrawnConfirmed,
                                onClick = { onCellClick(col, row) },
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .testTag("card_${card.id}_cell_${cell.coordinateId}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BingoCellView(
    cell: BingoCell,
    isCompact: Boolean,
    freeLabel: String,
    isNumberDrawnHint: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            cell.isFreeSpot -> GoldCoin.copy(alpha = 0.25f)
            cell.isDrawnConfirmed -> Color(0xFFFFE5E9)
            cell.isMarked -> Color(0xFFFFEDD6)
            else -> Color(0xFFFFF8E8)
        },
        label = "cell_bg"
    )

    val numFontSize = if (isCompact) 10.sp else 15.sp

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(if (isCompact) 4.dp else 6.dp))
            .background(bgColor)
            .border(
                width = if (isNumberDrawnHint) 1.5.dp else 0.6.dp,
                color = if (isNumberDrawnHint) DaubMarkedAmber else CardBorderLight,
                shape = RoundedCornerShape(if (isCompact) 4.dp else 6.dp)
            )
            .clickable(enabled = !cell.isFreeSpot && !cell.isDrawnConfirmed, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (cell.isFreeSpot) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = freeLabel,
                    tint = DaubMarkedAmber,
                    modifier = Modifier.size(if (isCompact) 11.dp else 18.dp)
                )
                if (!isCompact) {
                    Text(
                        text = freeLabel,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepRoyalViolet
                    )
                }
            }
        } else {
            if (cell.isDrawnConfirmed) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .aspectRatio(1f)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFFFF6B81), DaubConfirmedCrimson)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = cell.number.toString(),
                        fontFamily = RobotoSlabFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = numFontSize,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
            } else if (cell.isMarked) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .aspectRatio(1f)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFFFFB74D), DaubMarkedAmber)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = cell.number.toString(),
                        fontFamily = RobotoSlabFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = numFontSize,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Text(
                    text = cell.number.toString(),
                    fontFamily = RobotoSlabFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompact) 11.sp else 16.sp,
                    color = Color(0xFF1F1A24),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
