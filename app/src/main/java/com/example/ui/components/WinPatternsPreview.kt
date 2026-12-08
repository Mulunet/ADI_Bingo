package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BingoGameType
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.WarmWheat
import kotlinx.coroutines.delay

@Composable
fun WinPatternsPreview(
    gameType: BingoGameType = BingoGameType.ONE_LINE,
    compact: Boolean = false,
    showLabel: Boolean = true,
    cellSizeDp: Int = 8,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(gameType) {
        while (true) {
            delay(900L)
            tick++
        }
    }

    if (compact) {
        PatternMiniGrid(
            label = if (showLabel) gameType.shortCode else null,
            cellSize = cellSizeDp,
            isHighlighted = { r, c -> isCellLitForGameType(gameType, r, c, tick) },
            modifier = modifier
        )
        return
    }

    val activeRow = tick % 5
    val activeCol = tick % 5
    val diagPhase = tick % 3

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = DeepRoyalViolet.copy(alpha = 0.72f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (gameType) {
                BingoGameType.ONE_LINE -> {
                    PatternMiniGrid(
                        label = strings.patternRows,
                        isHighlighted = { r, _ -> r == activeRow }
                    )
                    PatternMiniGrid(
                        label = strings.patternCols,
                        isHighlighted = { _, c -> c == activeCol }
                    )
                    PatternMiniGrid(
                        label = when (diagPhase) {
                            0 -> strings.patternDiagLeft
                            1 -> strings.patternDiagRight
                            else -> strings.patternCorners
                        },
                        isHighlighted = { r, c ->
                            when (diagPhase) {
                                0 -> r == c
                                1 -> r + c == 4
                                else -> (r == 0 || r == 4) && (c == 0 || c == 4)
                            }
                        }
                    )
                }

                BingoGameType.TWO_LINES -> {
                    PatternMiniGrid(
                        label = "2H",
                        isHighlighted = { r, _ -> r == (tick % 4) || r == ((tick + 2) % 5) }
                    )
                    PatternMiniGrid(
                        label = "2V",
                        isHighlighted = { _, c -> c == (tick % 4) || c == ((tick + 2) % 5) }
                    )
                    PatternMiniGrid(
                        label = "H+V",
                        isHighlighted = { r, c -> r == (tick % 5) || c == ((tick + 1) % 5) }
                    )
                }

                BingoGameType.HALF_HOUSE -> {
                    PatternMiniGrid(
                        label = strings.gtHalfHouseName,
                        isHighlighted = { r, c -> isHalfHouseDemoLit(r, c, tick) }
                    )
                    Column(
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = strings.gtHalfHouseName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = GoldCoin
                        )
                        Text(
                            text = strings.gtHalfHouseDesc,
                            style = MaterialTheme.typography.labelSmall,
                            color = CreamText.copy(alpha = 0.85f)
                        )
                    }
                }

                BingoGameType.FULL_HOUSE -> {
                    PatternMiniGrid(
                        label = strings.gtFullHouseName,
                        isHighlighted = { _, _ -> true }
                    )
                    Column(
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = strings.gtFullHouseName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = GoldCoin
                        )
                        Text(
                            text = strings.gtFullHouseDesc,
                            style = MaterialTheme.typography.labelSmall,
                            color = CreamText.copy(alpha = 0.85f)
                        )
                    }
                }

                BingoGameType.BIG_O_BORDER -> {
                    PatternMiniGrid(
                        label = strings.gtBigOName,
                        isHighlighted = { r, c -> r == 0 || r == 4 || c == 0 || c == 4 }
                    )
                    Text(
                        text = strings.gtBigODesc,
                        style = MaterialTheme.typography.labelSmall,
                        color = CreamText.copy(alpha = 0.9f),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                BingoGameType.BIG_LETTER -> {
                    val letterIdx = tick % 5
                    val labels = listOf("Big T", "Big Z", "Big H", "Big L", "Big U")
                    PatternMiniGrid(
                        label = labels[letterIdx],
                        isHighlighted = { r, c -> isBigLetterLit(letterIdx, r, c) }
                    )
                    Text(
                        text = strings.gtBigLetterDesc,
                        style = MaterialTheme.typography.labelSmall,
                        color = CreamText.copy(alpha = 0.9f),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                BingoGameType.CROSS_AND_X -> {
                    PatternMiniGrid(
                        label = "+",
                        isHighlighted = { r, c -> (r == 2 && c in 1..3) || (c == 2 && r in 1..3) }
                    )
                    PatternMiniGrid(
                        label = "X",
                        isHighlighted = { r, c -> r in 1..3 && c in 1..3 && (r == c || r + c == 4) }
                    )
                    PatternMiniGrid(
                        label = "T",
                        isHighlighted = { r, c -> (r == 1 && c in 1..3) || (c == 2 && r in 1..3) }
                    )
                }
            }
        }
    }
}

private fun isCellLitForGameType(type: BingoGameType, r: Int, c: Int, tick: Int): Boolean = when (type) {
    BingoGameType.ONE_LINE -> when (tick % 3) {
        0 -> r == 1
        1 -> c == 2
        else -> (r == 0 || r == 4) && (c == 0 || c == 4)
    }
    BingoGameType.TWO_LINES -> r == 0 || c == 2
    BingoGameType.HALF_HOUSE -> isHalfHouseDemoLit(r, c, tick)
    BingoGameType.FULL_HOUSE -> true
    BingoGameType.BIG_O_BORDER -> r == 0 || r == 4 || c == 0 || c == 4
    BingoGameType.BIG_LETTER -> isBigLetterLit(tick % 5, r, c)
    BingoGameType.CROSS_AND_X -> if (tick % 2 == 0) {
        (r == 2 && c in 1..3) || (c == 2 && r in 1..3)
    } else {
        r in 1..3 && c in 1..3 && (r == c || r + c == 4)
    }
}

private fun isHalfHouseDemoLit(r: Int, c: Int, tick: Int): Boolean {
    return if (tick % 2 == 0) {
        r <= 1 || (r == 2 && c <= 1)
    } else {
        c <= 1 || (c == 2 && r <= 1)
    }
}

private fun isBigLetterLit(letterIdx: Int, r: Int, c: Int): Boolean = when (letterIdx) {
    0 -> r == 0 || c == 2 // Big T
    1 -> r == 0 || r == 4 || r + c == 4 // Big Z
    2 -> c == 0 || c == 4 || r == 2 // Big H
    3 -> c == 0 || r == 4 // Big L
    else -> c == 0 || c == 4 || r == 4 // Big U
}

@Composable
private fun PatternMiniGrid(
    label: String?,
    cellSize: Int = 9,
    isHighlighted: (row: Int, col: Int) -> Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Column(
            modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
        ) {
            for (r in 0 until 5) {
                Row {
                    for (c in 0 until 5) {
                        val lit = isHighlighted(r, c)
                        Box(
                            modifier = Modifier
                                .size(cellSize.dp)
                                .background(if (lit) WarmWheat else Color.White.copy(alpha = 0.12f))
                                .border(0.4.dp, Color.White.copy(alpha = 0.35f))
                        )
                    }
                }
            }
        }
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = CreamText.copy(alpha = 0.9f)
            )
        }
    }
}

@Composable
fun WinPatternCorrectWrongComparison(
    gameType: BingoGameType,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ComparisonMiniGrid(
            title = strings.correctExampleLabel,
            accentColor = Color(0xFF2FE6B6),
            isCorrect = true,
            gameType = gameType,
            modifier = Modifier.weight(1f)
        )
        ComparisonMiniGrid(
            title = strings.wrongExampleLabel,
            accentColor = Color(0xFFFF6B6B),
            isCorrect = false,
            gameType = gameType,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ComparisonMiniGrid(
    title: String,
    accentColor: Color,
    isCorrect: Boolean,
    gameType: BingoGameType,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = accentColor.copy(alpha = 0.1f),
        border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor
            )
            Column(
                modifier = Modifier
                    .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                    .padding(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                for (r in 0 until 5) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (c in 0 until 5) {
                            val isCenterFree = r == 2 && c == 2
                            val lit = isComparisonCellLit(gameType, isCorrect, r, c)
                            val cellColor = when {
                                lit -> accentColor
                                isCenterFree -> GoldCoin.copy(alpha = 0.45f)
                                else -> Color.White.copy(alpha = 0.1f)
                            }
                            Box(
                                modifier = Modifier
                                    .size(13.dp)
                                    .background(cellColor, RoundedCornerShape(2.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun isComparisonCellLit(
    type: BingoGameType,
    isCorrect: Boolean,
    r: Int,
    c: Int
): Boolean {
    if (r == 2 && c == 2) return true // Center FREE always counts
    return if (isCorrect) {
        when (type) {
            BingoGameType.ONE_LINE -> r == 1
            BingoGameType.TWO_LINES -> r == 0 || r == 4
            BingoGameType.HALF_HOUSE -> r <= 1 || (r == 2 && c in listOf(0, 1))
            BingoGameType.FULL_HOUSE -> true
            BingoGameType.BIG_O_BORDER -> r == 0 || r == 4 || c == 0 || c == 4
            BingoGameType.BIG_LETTER -> c == 0 || c == 4 || r == 2 // Big H
            BingoGameType.CROSS_AND_X -> (r == 2 && c in 1..3) || (c == 2 && r in 1..3)
        }
    } else {
        when (type) {
            BingoGameType.ONE_LINE -> (r == 1 && c != 3) || (r == 3 && c == 3)
            BingoGameType.TWO_LINES -> r == 0 || (r == 4 && c != 2)
            BingoGameType.HALF_HOUSE -> r <= 1 || (r == 2 && c == 0) // 11 called + FREE = 12, missing 1
            BingoGameType.FULL_HOUSE -> !(r == 4 && c == 4) // 1 cell short
            BingoGameType.BIG_O_BORDER -> (r == 0 || r == 4 || c == 0 || c == 4) && !(r == 2 && c == 4)
            BingoGameType.BIG_LETTER -> (c == 0 || c == 4 || r == 2) && !(r == 2 && c == 1)
            BingoGameType.CROSS_AND_X -> (r == 2 && c in 1..3) || (r == 1 && c == 2)
        }
    }
}

