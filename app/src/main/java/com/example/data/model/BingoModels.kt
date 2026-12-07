package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ColBColor
import com.example.ui.theme.ColGColor
import com.example.ui.theme.ColIColor
import com.example.ui.theme.ColNColor
import com.example.ui.theme.ColOColor

object GameConfig {
    const val GAME_NAME = "American Bingo"
    const val TOTAL_BALLS = 75
    const val TURNS_COUNT = 23
    const val DRAW_INTERVAL_SECONDS = 6
    const val BEFORE_START_SECONDS = 3
    const val CARD_PRICE = 2
    const val PRIZE_PER_BINGO = 50
    const val INITIAL_PLAYER_BALANCE = 50
    const val MAX_CARDS = 8
}

enum class BingoColumn(
    val letter: String,
    val min: Int,
    val max: Int,
    val color: Color
) {
    B("B", 1, 15, ColBColor),
    I("I", 16, 30, ColIColor),
    N("N", 31, 45, ColNColor),
    G("G", 46, 60, ColGColor),
    O("O", 61, 75, ColOColor);

    companion object {
        fun forNumber(number: Int): BingoColumn {
            return when (number) {
                in 1..15 -> B
                in 16..30 -> I
                in 31..45 -> N
                in 46..60 -> G
                else -> O
            }
        }
    }
}

data class BingoCell(
    val col: Int, // 0..4 (maps to 1..5 in original id convention)
    val row: Int, // 0..4 (maps to 1..5 in original id convention)
    val number: Int?,
    val isFreeSpot: Boolean = false,
    val isMarked: Boolean = false,
    val isDrawnConfirmed: Boolean = false
) {
    val coordinateId: String
        get() = "${col + 1}${row + 1}"
}

data class BingoCard(
    val id: Int,
    val cells: List<BingoCell>, // 25 cells stored row-major: index = row * 5 + col
    val hasBingo: Boolean = false,
    val winningPatternName: String? = null
)

data class DrawnBall(
    val number: Int,
    val column: BingoColumn,
    val drawIndex: Int
)
