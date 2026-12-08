package com.example.domain

import com.example.data.model.BingoCard
import com.example.data.model.BingoCell
import com.example.data.model.BingoColumn
import com.example.data.model.GameConfig
import kotlin.random.Random

object CardGenerator {

    fun generateCards(count: Int, pickedCardIds: List<Int> = emptyList()): List<BingoCard> {
        val safeCount = count.coerceIn(1, GameConfig.MAX_CARDS)
        val cleanPicked = pickedCardIds
            .map { it.coerceIn(1, GameConfig.MAX_PICKER_CARD_NUMBER) }
            .distinct()
            .take(safeCount)
        if (cleanPicked.size == safeCount) {
            return cleanPicked.map { cardNumber -> generateDeterministicCard(cardNumber) }
        }
        val pickedCards = cleanPicked.map { generateDeterministicCard(it) }
        val existingIds = cleanPicked.toMutableSet()
        val remaining = buildList {
            var nextId = 1
            repeat(safeCount - pickedCards.size) {
                while (nextId in existingIds) nextId++
                existingIds.add(nextId)
                add(generateDeterministicCard(nextId))
                nextId++
            }
        }
        return pickedCards + remaining
    }

    fun generateDeterministicCard(cardNumber: Int): BingoCard {
        val safeId = cardNumber.coerceIn(1, GameConfig.MAX_PICKER_CARD_NUMBER)
        val rng = Random(safeId.toLong() * 7919L + 104729L)
        return generateSingleCard(cardId = safeId, random = rng)
    }

    fun generateSingleCard(cardId: Int, random: Random = Random.Default): BingoCard {
        val colNumbers = BingoColumn.entries.map { column ->
            (column.min..column.max).shuffled(random).take(5)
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
