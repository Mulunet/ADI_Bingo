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
    onCellClick: (col: Int, row: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("bingo_card_${card.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Card title & Bingo win badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Card #${card.id}",
                    style = MaterialTheme.typography.labelLarge,
                    color = DeepRoyalViolet
                )
                if (card.hasBingo) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GoldCoin
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = "Bingo achieved",
                                tint = DeepRoyalViolet,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "BINGO! ${card.winningPatternName.orEmpty()}",
                                style = MaterialTheme.typography.labelSmall,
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
                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                BingoColumn.entries.forEach { column ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(column.color)
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = column.letter,
                            fontFamily = RobotoSlabFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color.White
                        )
                    }
                }
            }

            // 5x5 Grid Rows
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WarmWheat, RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                    .border(1.dp, CardBorderLight, RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                    .padding(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                for (row in 0 until 5) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        for (col in 0 until 5) {
                            val cell = card.cells[row * 5 + col]
                            val isNumberDrawn = cell.number != null && cell.number in drawnNumbers
                            BingoCellView(
                                cell = cell,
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

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .border(
                width = if (isNumberDrawnHint) 1.5.dp else 0.7.dp,
                color = if (isNumberDrawnHint) DaubMarkedAmber else CardBorderLight,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(enabled = !cell.isFreeSpot && !cell.isDrawnConfirmed, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (cell.isFreeSpot) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "Free Spot",
                    tint = DaubMarkedAmber,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "FREE",
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepRoyalViolet
                )
            }
        } else {
            if (cell.isDrawnConfirmed) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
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
                        fontSize = 15.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
            } else if (cell.isMarked) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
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
                        fontSize = 15.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Text(
                    text = cell.number.toString(),
                    fontFamily = RobotoSlabFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color(0xFF1F1A24),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
