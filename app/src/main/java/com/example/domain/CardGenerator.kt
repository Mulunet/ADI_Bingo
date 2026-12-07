package com.example.domain

import com.example.data.model.BingoCard
import com.example.data.model.BingoCell
import com.example.data.model.BingoColumn

object CardGenerator {

    fun generateCards(count: Int): List<BingoCard> {
        val safeCount = count.coerceIn(1, 8)
        return (1..safeCount).map { cardIndex ->
            generateSingleCard(cardIndex)
        }
    }

    fun generateSingleCard(cardId: Int): BingoCard {
        val colNumbers = BingoColumn.entries.map { column ->
            (column.min..column.max).shuffled().take(5)
        }

        val cells = buildList {
            for (row in 0 until 5) {
                for (col in 0 until 5) {
                    val isCenter = (col == 2 && row == 2)
                    add(
                        BingoCell(
                            col = col,
                            row = row,
                            number = if (isCenter) null else colNumbers[col][row],
                            isFreeSpot = isCenter
                        )
                    )
                }
            }
        }
        return BingoCard(id = cardId, cells = cells)
    }
}
