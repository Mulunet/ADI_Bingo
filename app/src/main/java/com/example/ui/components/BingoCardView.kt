package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BingoCard
import com.example.data.model.BingoCell
import com.example.data.model.BingoColumn
import com.example.data.model.BingoGameType
import com.example.data.model.DaubColorOption
import com.example.domain.WinningPatterns
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.DaubMarkedAmber
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.RobotoSlabFontFamily
import com.example.ui.theme.WarmWheat

@Composable
fun BingoCardView(
    card: BingoCard,
    drawnNumbers: Set<Int>,
    gameType: BingoGameType = BingoGameType.ONE_LINE,
    daubColor: DaubColorOption = DaubColorOption.CRIMSON,
    lastCalledNumber: Int? = null,
    isCompact: Boolean = false,
    isClaimBlocked: Boolean = false,
    nonOverlappingSort: Boolean = false,
    showClaimButton: Boolean = true,
    showRegistrationBadge: Boolean = false,
    canRemovePreDraw: Boolean = false,
    onRemoveCard: (() -> Unit)? = null,
    onClaimBingo: (() -> Unit)? = null,
    onCellClick: (col: Int, row: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val confirmedCoords = remember(card.cells) {
        card.cells
            .filter { it.isDrawnConfirmed && !it.isFreeSpot }
            .map { it.coordinateId }
            .toSet()
    }
    val (doneCount, targetCount) = remember(confirmedCoords, gameType) {
        WinningPatterns.cardProgress(confirmedCoords, gameType)
    }
    val mcCount = remember(confirmedCoords, gameType, nonOverlappingSort) {
        WinningPatterns.moreToCallCount(confirmedCoords, gameType, nonOverlappingSort)
    }
    val axisTag = remember(confirmedCoords) {
        WinningPatterns.axisProgressTag(confirmedCoords)
    }
    val nearWinCoords = remember(confirmedCoords, gameType, nonOverlappingSort, card.hasBingo, card.isRegistered) {
        if (!card.isRegistered || card.hasBingo) emptySet()
        else WinningPatterns.nearWinCoordinates(confirmedCoords, gameType, nonOverlappingSort)
    }
    val isReadyToClaim = doneCount >= targetCount && card.isRegistered
    val isOneAway = mcCount == 1 && card.isRegistered && !card.hasBingo

    val pulseTransition = rememberInfiniteTransition(label = "mc_pulse")
    val mcPulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mc_scale"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (card.isRegistered) 1f else 0.78f)
            .testTag("bingo_card_${card.id}"),
        shape = RoundedCornerShape(if (isCompact) 9.dp else 13.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isOneAway) 7.dp else 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isCompact) 2.5.dp else 4.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 2.dp else 3.dp)
        ) {
            // Card Header Strip with ID, MC Badge & Axis Indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(if (isCompact) 6.dp else 8.dp))
                    .background(
                        when {
                            card.hasBingo -> GoldCoin
                            !card.isRegistered -> Color(0xFF47506E)
                            else -> Color(0xFF0E7C6B)
                        }
                    )
                    .padding(horizontal = if (isCompact) 4.dp else 6.dp, vertical = if (isCompact) 2.dp else 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = if (isCompact) "#${card.id}" else "${strings.cardPrefix}${card.id}",
                        fontSize = if (isCompact) 9.5.sp else 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (card.hasBingo) DeepRoyalViolet else Color.White,
                        maxLines = 1
                    )
                    if (!isCompact) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color.Black.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = axisTag,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (card.hasBingo) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = strings.bingoAchieved,
                                tint = DeepRoyalViolet,
                                modifier = Modifier.size(if (isCompact) 10.dp else 13.dp)
                            )
                            Text(
                                text = strings.bingoAchieved,
                                fontSize = if (isCompact) 8.sp else 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepRoyalViolet
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = if (isOneAway) GoldCoin else Color.Black.copy(alpha = 0.28f),
                            modifier = if (isOneAway) Modifier.scale(mcPulseScale) else Modifier
                        ) {
                            Text(
                                text = "${mcCount}MC",
                                fontSize = if (isCompact) 8.sp else 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isOneAway) DeepRoyalViolet else Color.White,
                                modifier = Modifier
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                    .testTag("card_${card.id}_mc_badge")
                            )
                        }
                    }

                    if (canRemovePreDraw && !card.isRegistered && onRemoveCard != null) {
                        Surface(
                            onClick = onRemoveCard,
                            shape = CircleShape,
                            color = Color(0xFFD61F3C),
                            modifier = Modifier
                                .size(if (isCompact) 16.dp else 20.dp)
                                .testTag("remove_predraw_card_${card.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = strings.removeCardAction,
                                    tint = Color.White,
                                    modifier = Modifier.size(if (isCompact) 10.dp else 12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Registration Pill when Fast Bingo / Staged Cards are shown
            if (showRegistrationBadge || !card.isRegistered) {
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = if (card.isRegistered) Color(0xFF103E3A) else Color(0xFF5A1624),
                    border = BorderStroke(
                        width = 0.8.dp,
                        color = if (card.isRegistered) Color(0xFF2FE6B6).copy(alpha = 0.6f)
                        else Color(0xFFFF6B6B).copy(alpha = 0.7f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (card.isRegistered) strings.registeredBadge else strings.notRegisteredBadge,
                        fontSize = if (isCompact) 7.5.sp else 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (card.isRegistered) Color(0xFF2FE6B6) else Color(0xFFFFB4B4),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(vertical = 1.5.dp, horizontal = 4.dp)
                            .testTag("card_${card.id}_registration_badge")
                    )
                }
            }

            // B-I-N-G-O Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)),
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 1.dp else 2.dp)
            ) {
                BingoColumn.entries.forEach { column ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(column.color)
                            .padding(vertical = if (isCompact) 1.5.dp else 2.5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = column.letter,
                            fontFamily = RobotoSlabFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isCompact) 9.sp else 13.sp,
                            color = Color.White
                        )
                    }
                }
            }

            // 5x5 Grid Rows
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WarmWheat.copy(alpha = 0.55f), RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                    .border(0.8.dp, CardBorderLight, RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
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
                            val isLastCalled = cell.number != null && cell.number == lastCalledNumber
                            val isNearWin = !cell.isDrawnConfirmed && cell.coordinateId in nearWinCoords
                            BingoCellView(
                                cell = cell,
                                isCompact = isCompact,
                                freeLabel = strings.freeSpot,
                                daubColor = daubColor,
                                isNumberDrawnHint = isNumberDrawn && !cell.isDrawnConfirmed,
                                isLastCalled = isLastCalled,
                                isNearWin = isNearWin,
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

            // Prominent Full-Width Bottom BINGO! Action Bar
            if (!card.hasBingo && showClaimButton && onClaimBingo != null && card.isRegistered) {
                Button(
                    onClick = onClaimBingo,
                    enabled = !isClaimBlocked,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isReadyToClaim) GoldCoin else Color(0xFF1A2242),
                        disabledContainerColor = Color(0xFF5A1624)
                    ),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(if (isCompact) 6.dp else 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isCompact) 28.dp else 36.dp)
                        .testTag("claim_bingo_card_${card.id}")
                ) {
                    if (isClaimBlocked) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = Color(0xFFFF9E9E),
                            modifier = Modifier.size(if (isCompact) 11.dp else 14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = strings.claimBingoButton,
                        fontSize = if (isCompact) 10.sp else 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = when {
                            isClaimBlocked -> Color(0xFFFFB4B4)
                            isReadyToClaim -> DeepRoyalViolet
                            else -> GoldCoin
                        },
                        maxLines = 1
                    )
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
    daubColor: DaubColorOption,
    isNumberDrawnHint: Boolean,
    isLastCalled: Boolean,
    isNearWin: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            cell.isFreeSpot -> GoldCoin.copy(alpha = 0.25f)
            isLastCalled -> Color(0xFFFFF4D6)
            cell.isDrawnConfirmed -> daubColor.cellTint
            isNearWin -> GoldCoin.copy(alpha = 0.18f)
            cell.isMarked -> Color(0xFFFFEDD6)
            else -> Color(0xFFFCFBF7)
        },
        label = "cell_bg"
    )

    val numFontSize = if (isCompact) 10.sp else 14.sp

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(if (isCompact) 3.dp else 5.dp))
            .background(bgColor)
            .border(
                width = when {
                    isLastCalled -> 1.6.dp
                    isNearWin -> 1.5.dp
                    isNumberDrawnHint -> 1.4.dp
                    else -> 0.5.dp
                },
                color = when {
                    isLastCalled -> GoldCoin
                    isNearWin -> Color(0xFFFF9800)
                    isNumberDrawnHint -> DaubMarkedAmber
                    else -> CardBorderLight
                },
                shape = RoundedCornerShape(if (isCompact) 3.dp else 5.dp)
            )
            .clickable(enabled = !cell.isFreeSpot && !cell.isDrawnConfirmed, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (cell.isFreeSpot) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = freeLabel,
                    tint = Color(0xFF0E7C6B),
                    modifier = Modifier.size(if (isCompact) 11.dp else 17.dp)
                )
                if (!isCompact) {
                    Text(
                        text = freeLabel,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepRoyalViolet
                    )
                }
            }
        } else {
            if (isLastCalled) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .aspectRatio(1f)
                        .clip(CircleShape)
                        .background(Color(0xFF171D30))
                        .border(if (isCompact) 1.8.dp else 2.2.dp, GoldCoin, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = cell.number.toString(),
                        fontFamily = RobotoSlabFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = numFontSize,
                        color = GoldCoin,
                        textAlign = TextAlign.Center
                    )
                }
            } else if (cell.isDrawnConfirmed) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .aspectRatio(1f)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(daubColor.lightColor, daubColor.primaryColor)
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
                    fontSize = if (isCompact) 10.5.sp else 15.sp,
                    color = if (isNearWin) Color(0xFFB34700) else Color(0xFF171A26),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
