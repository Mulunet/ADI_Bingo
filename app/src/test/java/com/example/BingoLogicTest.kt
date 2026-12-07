package com.example

import com.example.data.model.BingoColumn
import com.example.domain.CardGenerator
import com.example.domain.WinningPatterns
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BingoLogicTest {

    @Test
    fun cardGenerator_createsValidAmericanBingoCards() {
        val cards = CardGenerator.generateCards(8)
        assertEquals(8, cards.size)

        cards.forEach { card ->
            assertEquals(25, card.cells.size)
            val center = card.cells[2 * 5 + 2]
            assertTrue(center.isFreeSpot)
            assertNull(center.number)

            for (col in 0 until 5) {
                val column = BingoColumn.entries[col]
                val colCells = (0 until 5).map { row -> card.cells[row * 5 + col] }
                val numbers = colCells.mapNotNull { it.number }
                val expectedSize = if (col == 2) 4 else 5
                assertEquals(expectedSize, numbers.size)
                assertEquals(expectedSize, numbers.toSet().size)
                numbers.forEach { num ->
                    assertTrue(num in column.min..column.max)
                }
            }
        }
    }

    @Test
    fun winningPatterns_detectsHorizontalVerticalDiagonalAndCorners() {
        // Middle horizontal row (around FREE 33)
        assertEquals(
            "Horizontal Line",
            WinningPatterns.detectWinningPattern(setOf("13", "23", "43", "53"))
        )

        // Middle vertical column (around FREE 33)
        assertEquals(
            "Vertical Line",
            WinningPatterns.detectWinningPattern(setOf("31", "32", "34", "35"))
        )

        // Left diagonal
        assertEquals(
            "Diagonal Line",
            WinningPatterns.detectWinningPattern(setOf("11", "22", "44", "55"))
        )

        // Four corners
        assertEquals(
            "Four Corners",
            WinningPatterns.detectWinningPattern(setOf("11", "15", "51", "55"))
        )

        // Non-winning set
        assertFalse(WinningPatterns.checkHorizontalPattern(setOf("11", "21", "31", "41")))
        assertNull(WinningPatterns.detectWinningPattern(setOf("11", "21", "34", "55")))
    }
}
