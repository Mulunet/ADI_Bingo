package com.example.domain

import com.example.data.model.BingoCard
import com.example.data.model.BingoGameType
import com.example.data.model.CardSortCriteria

/**
 * Pattern detection, card progress calculation, Perfect Bingo detection, and multi-priority
 * card sorting across all Addi Bingo game types (1-Line, 2-Lines, Half House, Full House,
 * Big O Border, Big Letters T/Z/H/L/U, Small X / Cross / T).
 *
 * Coordinate IDs are 1-indexed "<col><row>" (e.g., "11" .. "55"), excluding "33" FREE.
 */
object WinningPatterns {

    private val allPlayableCoords: Set<String> = buildSet {
        for (col in 1..5) {
            for (row in 1..5) {
                if (!(col == 3 && row == 3)) {
                    add("$col$row")
                }
            }
        }
    }

    private val horizontalLines: List<Set<String>> = (1..5).map { row ->
        (1..5).mapNotNull { col -> if (col == 3 && row == 3) null else "$col$row" }.toSet()
    }

    private val verticalLines: List<Set<String>> = (1..5).map { col ->
        (1..5).mapNotNull { row -> if (col == 3 && row == 3) null else "$col$row" }.toSet()
    }

    private val leftDiagonal = setOf("11", "22", "44", "55")
    private val rightDiagonal = setOf("15", "24", "42", "51")
    private val fourCorners = setOf("11", "15", "51", "55")

    private val bigOBorder = setOf(
        "11", "21", "31", "41", "51",
        "15", "25", "35", "45", "55",
        "12", "13", "14",
        "52", "53", "54"
    )
    private val bigT = setOf("11", "21", "31", "41", "51", "32", "34", "35")
    private val bigZ = setOf("11", "21", "31", "41", "51", "42", "24", "15", "25", "35", "45", "55")
    private val bigH = setOf("11", "12", "13", "14", "15", "23", "43", "51", "52", "53", "54", "55")
    private val bigL = setOf("11", "12", "13", "14", "15", "25", "35", "45", "55")
    private val bigU = setOf("11", "12", "13", "14", "15", "25", "35", "45", "51", "52", "53", "54", "55")

    private val smallX = setOf("22", "42", "24", "44")
    private val smallCross = setOf("32", "23", "43", "34")
    private val smallT = setOf("22", "32", "42", "34")

    private val allLines: List<Set<String>> = horizontalLines + verticalLines + listOf(leftDiagonal, rightDiagonal)

    fun detectWinningPattern(
        confirmedCoordinates: Set<String>,
        gameType: BingoGameType = BingoGameType.ONE_LINE
    ): String? {
        val clean = confirmedCoordinates.filter { it != "33" }.toSet()
        return when (gameType) {
            BingoGameType.ONE_LINE -> detectOneLinePattern(clean)
            BingoGameType.TWO_LINES -> {
                val completedLines = countCompletedLines(clean)
                if (completedLines >= 2) "2 Lines" else null
            }
            BingoGameType.HALF_HOUSE -> {
                if (clean.size >= 12) "Half House (12/24)" else null
            }
            BingoGameType.FULL_HOUSE -> {
                if (clean.containsAll(allPlayableCoords)) "Full House (24/24)" else null
            }
            BingoGameType.BIG_O_BORDER -> {
                if (clean.containsAll(bigOBorder)) "Big O (Border)" else null
            }
            BingoGameType.BIG_LETTER -> {
                when {
                    clean.containsAll(bigT) -> "Big T"
                    clean.containsAll(bigZ) -> "Big Z"
                    clean.containsAll(bigH) -> "Big H"
                    clean.containsAll(bigL) -> "Big L"
                    clean.containsAll(bigU) -> "Big U"
                    else -> null
                }
            }
            BingoGameType.CROSS_AND_X -> {
                when {
                    clean.containsAll(smallCross) -> "Small Cross (+)"
                    clean.containsAll(smallX) -> "Small X"
                    clean.containsAll(smallT) -> "Small T"
                    else -> null
                }
            }
        }
    }

    private fun detectOneLinePattern(clean: Set<String>): String? {
        if (checkHorizontalPattern(clean)) return "Horizontal Line"
        if (checkVerticalPattern(clean)) return "Vertical Line"
        if (checkDiagonalPattern(clean)) return "Diagonal Line"
        if (checkCornersPattern(clean)) return "Four Corners"
        return null
    }

    fun winningCoordinatesFor(
        confirmedCoordinates: Set<String>,
        gameType: BingoGameType
    ): Set<String> {
        val clean = confirmedCoordinates.filter { it != "33" }.toSet()
        return when (gameType) {
            BingoGameType.ONE_LINE -> {
                horizontalLines.firstOrNull { clean.containsAll(it) }
                    ?: verticalLines.firstOrNull { clean.containsAll(it) }
                    ?: leftDiagonal.takeIf { clean.containsAll(it) }
                    ?: rightDiagonal.takeIf { clean.containsAll(it) }
                    ?: fourCorners.takeIf { clean.containsAll(it) }
                    ?: emptySet()
            }
            BingoGameType.TWO_LINES -> {
                val matched = allLines.filter { clean.containsAll(it) }
                if (matched.size >= 2) matched.flatten().toSet() else emptySet()
            }
            BingoGameType.HALF_HOUSE -> if (clean.size >= 12) clean else emptySet()
            BingoGameType.FULL_HOUSE -> if (clean.containsAll(allPlayableCoords)) allPlayableCoords else emptySet()
            BingoGameType.BIG_O_BORDER -> if (clean.containsAll(bigOBorder)) bigOBorder else emptySet()
            BingoGameType.BIG_LETTER -> {
                listOf(bigT, bigZ, bigH, bigL, bigU).firstOrNull { clean.containsAll(it) } ?: emptySet()
            }
            BingoGameType.CROSS_AND_X -> {
                listOf(smallCross, smallX, smallT).firstOrNull { clean.containsAll(it) } ?: emptySet()
            }
        }
    }

    fun isPerfectBingo(
        card: BingoCard,
        gameType: BingoGameType,
        lastBallNumber: Int?
    ): Boolean {
        if (lastBallNumber == null) return false
        val confirmedCoords = card.cells
            .filter { it.isDrawnConfirmed && !it.isFreeSpot }
            .map { it.coordinateId }
            .toSet()
        val winningCoords = winningCoordinatesFor(confirmedCoords, gameType)
        if (winningCoords.isEmpty()) return false
        return card.cells.any { cell ->
            cell.number == lastBallNumber && cell.coordinateId in winningCoords
        }
    }

    fun cardProgress(
        confirmedCoordinates: Set<String>,
        gameType: BingoGameType
    ): Pair<Int, Int> {
        val clean = confirmedCoordinates.filter { it != "33" }.toSet()
        return when (gameType) {
            BingoGameType.ONE_LINE -> {
                val bestRatioTarget = (allLines + listOf(fourCorners)).maxByOrNull { target ->
                    clean.count { it in target }.toFloat() / target.size.toFloat()
                } ?: fourCorners
                clean.count { it in bestRatioTarget } to bestRatioTarget.size
            }
            BingoGameType.TWO_LINES -> countCompletedLines(clean).coerceAtMost(2) to 2
            BingoGameType.HALF_HOUSE -> clean.size.coerceAtMost(12) to 12
            BingoGameType.FULL_HOUSE -> clean.size.coerceAtMost(24) to 24
            BingoGameType.BIG_O_BORDER -> clean.count { it in bigOBorder } to bigOBorder.size
            BingoGameType.BIG_LETTER -> {
                val best = listOf(bigT, bigZ, bigH, bigL, bigU).maxByOrNull { target ->
                    clean.count { it in target }.toFloat() / target.size.toFloat()
                } ?: bigT
                clean.count { it in best } to best.size
            }
            BingoGameType.CROSS_AND_X -> {
                val best = listOf(smallCross, smallX, smallT).maxByOrNull { target ->
                    clean.count { it in target }.toFloat() / target.size.toFloat()
                } ?: smallCross
                clean.count { it in best } to best.size
            }
        }
    }

    /**
     * Returns "MC" (More-to-Call): minimum remaining cells needed on this card to complete
     * the target winning shape. Used for the live card HUD badge (`1MC`, `2MC`, ...) and
     * "Closest to Bingo" sorting.
     */
    fun moreToCallCount(
        confirmedCoordinates: Set<String>,
        gameType: BingoGameType,
        nonOverlapping: Boolean = false
    ): Int {
        val clean = confirmedCoordinates.filter { it != "33" }.toSet()
        return when (gameType) {
            BingoGameType.ONE_LINE -> {
                (allLines + listOf(fourCorners)).minOf { target -> (target - clean).size }
            }
            BingoGameType.TWO_LINES -> {
                var best = Int.MAX_VALUE
                for (i in allLines.indices) {
                    for (j in i + 1 until allLines.size) {
                        val l1 = allLines[i]
                        val l2 = allLines[j]
                        if (nonOverlapping && l1.any { it in l2 }) continue
                        val missing = ((l1 + l2) - clean).size
                        if (missing < best) best = missing
                    }
                }
                if (best == Int.MAX_VALUE) 0 else best
            }
            BingoGameType.HALF_HOUSE -> (12 - clean.size).coerceAtLeast(0)
            BingoGameType.FULL_HOUSE -> (24 - clean.size).coerceAtLeast(0)
            BingoGameType.BIG_O_BORDER -> (bigOBorder - clean).size
            BingoGameType.BIG_LETTER -> listOf(bigT, bigZ, bigH, bigL, bigU).minOf { (it - clean).size }
            BingoGameType.CROSS_AND_X -> listOf(smallCross, smallX, smallT).minOf { (it - clean).size }
        }
    }

    /**
     * Returns coordinates that are 1 ball away from winning (`1MC`), so the UI can subtly
     * highlight the exact cell(s) that would trigger BINGO on the next draw.
     */
    fun nearWinCoordinates(
        confirmedCoordinates: Set<String>,
        gameType: BingoGameType,
        nonOverlapping: Boolean = false
    ): Set<String> {
        val clean = confirmedCoordinates.filter { it != "33" }.toSet()
        return when (gameType) {
            BingoGameType.ONE_LINE -> {
                (allLines + listOf(fourCorners))
                    .map { it - clean }
                    .filter { it.size == 1 }
                    .flatten()
                    .toSet()
            }
            BingoGameType.TWO_LINES -> {
                val near = mutableSetOf<String>()
                for (i in allLines.indices) {
                    for (j in i + 1 until allLines.size) {
                        val l1 = allLines[i]
                        val l2 = allLines[j]
                        if (nonOverlapping && l1.any { it in l2 }) continue
                        val missing = (l1 + l2) - clean
                        if (missing.size == 1) near.addAll(missing)
                    }
                }
                near
            }
            BingoGameType.HALF_HOUSE -> {
                if (clean.size == 11) allPlayableCoords - clean else emptySet()
            }
            BingoGameType.FULL_HOUSE -> {
                val missing = allPlayableCoords - clean
                if (missing.size == 1) missing else emptySet()
            }
            BingoGameType.BIG_O_BORDER -> {
                val missing = bigOBorder - clean
                if (missing.size == 1) missing else emptySet()
            }
            BingoGameType.BIG_LETTER -> {
                listOf(bigT, bigZ, bigH, bigL, bigU)
                    .map { it - clean }
                    .filter { it.size == 1 }
                    .flatten()
                    .toSet()
            }
            BingoGameType.CROSS_AND_X -> {
                listOf(smallCross, smallX, smallT)
                    .map { it - clean }
                    .filter { it.size == 1 }
                    .flatten()
                    .toSet()
            }
        }
    }

    /**
     * Compact axis indicator shown alongside MC on each card header (e.g. "0/3H", "3/4V").
     */
    fun axisProgressTag(confirmedCoordinates: Set<String>): String {
        val clean = confirmedCoordinates.filter { it != "33" }.toSet()
        val bestH = horizontalLines.maxByOrNull { clean.count { c -> c in it }.toFloat() / it.size } ?: horizontalLines.first()
        val bestV = verticalLines.maxByOrNull { clean.count { c -> c in it }.toFloat() / it.size } ?: verticalLines.first()
        val hHit = clean.count { it in bestH }
        val vHit = clean.count { it in bestV }
        return if (hHit >= vHit) "${hHit}/${bestH.size}H" else "${vHit}/${bestV.size}V"
    }

    fun sortCards(
        cards: List<BingoCard>,
        criteria: List<CardSortCriteria>,
        drawnNumbers: Set<Int>,
        gameType: BingoGameType = BingoGameType.ONE_LINE,
        nonOverlapping: Boolean = false
    ): List<BingoCard> {
        if (cards.size <= 1) return cards
        val effectiveCriteria = criteria.ifEmpty { listOf(CardSortCriteria.MOST_CALLED) }
        return cards.sortedWith { a, b ->
            if (a.hasBingo != b.hasBingo) {
                return@sortedWith if (a.hasBingo) -1 else 1
            }
            for (criterion in effectiveCriteria) {
                val scoreA = cardCriterionScore(a, criterion, drawnNumbers, gameType, nonOverlapping)
                val scoreB = cardCriterionScore(b, criterion, drawnNumbers, gameType, nonOverlapping)
                if (scoreA != scoreB) {
                    return@sortedWith scoreB.compareTo(scoreA)
                }
            }
            a.id.compareTo(b.id)
        }
    }

    private fun cardCriterionScore(
        card: BingoCard,
        criterion: CardSortCriteria,
        drawnNumbers: Set<Int>,
        gameType: BingoGameType,
        nonOverlapping: Boolean
    ): Float {
        val activeCoords = card.cells
            .filter { !it.isFreeSpot && (it.isDrawnConfirmed || (it.number != null && it.number in drawnNumbers)) }
            .map { it.coordinateId }
            .toSet()

        return when (criterion) {
            CardSortCriteria.MOST_CALLED -> {
                val mc = moreToCallCount(activeCoords, gameType, nonOverlapping)
                (100 - mc) * 100f + activeCoords.size.toFloat()
            }
            CardSortCriteria.HALF_HOUSE -> (activeCoords.size / 12f).coerceAtMost(1f)
            CardSortCriteria.FULL_HOUSE -> (activeCoords.size / 24f)
            CardSortCriteria.LINES -> {
                if (nonOverlapping && gameType == BingoGameType.TWO_LINES) {
                    val mc = moreToCallCount(activeCoords, BingoGameType.TWO_LINES, nonOverlapping = true)
                    (20 - mc).toFloat()
                } else {
                    allLines.maxOf { ratio(activeCoords, it) }
                }
            }
            CardSortCriteria.DIAGONAL -> maxOf(ratio(activeCoords, leftDiagonal), ratio(activeCoords, rightDiagonal))
            CardSortCriteria.CORNER_BALLS -> ratio(activeCoords, fourCorners)
            CardSortCriteria.BIG_O -> ratio(activeCoords, bigOBorder)
            CardSortCriteria.SMALL_X -> ratio(activeCoords, smallX)
            CardSortCriteria.SMALL_T -> ratio(activeCoords, smallT)
            CardSortCriteria.SMALL_CROSS -> ratio(activeCoords, smallCross)
            CardSortCriteria.BIG_Z -> ratio(activeCoords, bigZ)
            CardSortCriteria.BIG_H -> ratio(activeCoords, bigH)
            CardSortCriteria.BIG_L -> ratio(activeCoords, bigL)
            CardSortCriteria.BIG_U -> ratio(activeCoords, bigU)
            CardSortCriteria.BIG_T -> ratio(activeCoords, bigT)
        }
    }

    private fun ratio(active: Set<String>, target: Set<String>): Float {
        if (target.isEmpty()) return 0f
        return active.count { it in target }.toFloat() / target.size.toFloat()
    }

    private fun countCompletedLines(coordinates: Set<String>): Int {
        return allLines.count { line -> coordinates.containsAll(line) }
    }

    fun checkHorizontalPattern(coordinates: Set<String>): Boolean {
        return horizontalLines.any { coordinates.containsAll(it) }
    }

    fun checkVerticalPattern(coordinates: Set<String>): Boolean {
        return verticalLines.any { coordinates.containsAll(it) }
    }

    fun checkDiagonalPattern(coordinates: Set<String>): Boolean {
        return coordinates.containsAll(leftDiagonal) || coordinates.containsAll(rightDiagonal)
    }

    fun checkCornersPattern(coordinates: Set<String>): Boolean {
        return coordinates.containsAll(fourCorners)
    }
}
