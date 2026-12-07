package com.example.domain

/**
 * Matches the original Bingo Bigul WinningPatterns rules:
 * - Horizontal row (row 3 / middle row requires 4 numbers around FREE spot 33)
 * - Vertical column (col 3 / middle col requires 4 numbers around FREE spot 33)
 * - Diagonal (11,22,44,55 or 15,24,42,51)
 * - Four Corners (11,15,51,55)
 * Coordinate IDs are 1-indexed "<col><row>" (e.g., "11" .. "55"), excluding "33" FREE.
 */
object WinningPatterns {

    private val leftDiagonal = listOf("11", "22", "44", "55")
    private val rightDiagonal = listOf("15", "24", "42", "51")
    private val fourCorners = listOf("11", "15", "51", "55")

    fun detectWinningPattern(confirmedCoordinates: Set<String>): String? {
        if (checkHorizontalPattern(confirmedCoordinates)) return "Horizontal Line"
        if (checkVerticalPattern(confirmedCoordinates)) return "Vertical Line"
        if (checkDiagonalPattern(confirmedCoordinates)) return "Diagonal Line"
        if (checkCornersPattern(confirmedCoordinates)) return "Four Corners"
        return null
    }

    fun checkHorizontalPattern(coordinates: Set<String>): Boolean {
        for (row in 1..5) {
            val expectedCount = if (row == 3) 4 else 5
            val count = coordinates.count { coord ->
                coord.length == 2 && coord[1].digitToIntOrNull() == row && coord != "33"
            }
            if (count >= expectedCount) return true
        }
        return false
    }

    fun checkVerticalPattern(coordinates: Set<String>): Boolean {
        for (col in 1..5) {
            val expectedCount = if (col == 3) 4 else 5
            val count = coordinates.count { coord ->
                coord.length == 2 && coord[0].digitToIntOrNull() == col && coord != "33"
            }
            if (count >= expectedCount) return true
        }
        return false
    }

    fun checkDiagonalPattern(coordinates: Set<String>): Boolean {
        return leftDiagonal.all { it in coordinates } ||
            rightDiagonal.all { it in coordinates }
    }

    fun checkCornersPattern(coordinates: Set<String>): Boolean {
        return fourCorners.all { it in coordinates }
    }
}
