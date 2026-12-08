package com.example

import com.example.data.model.BingoCard
import com.example.data.model.BingoCell
import com.example.data.model.BingoColumn
import com.example.data.model.BingoGameType
import com.example.data.model.CardSortCriteria
import com.example.data.model.GameConfig
import com.example.data.model.GameMode
import com.example.data.model.PaymentMethod
import com.example.data.model.RoomRosterEntry
import com.example.data.model.RoomStatus
import com.example.data.model.WalletTransaction
import com.example.data.model.WalletTxStatus
import com.example.data.model.WalletTxType
import com.example.domain.CardGenerator
import com.example.domain.WinningPatterns
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.stringsFor
import com.example.ui.viewmodel.AuthViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
        assertEquals(
            "Horizontal Line",
            WinningPatterns.detectWinningPattern(setOf("13", "23", "43", "53"))
        )
        assertEquals(
            "Vertical Line",
            WinningPatterns.detectWinningPattern(setOf("31", "32", "34", "35"))
        )
        assertEquals(
            "Diagonal Line",
            WinningPatterns.detectWinningPattern(setOf("11", "22", "44", "55"))
        )
        assertEquals(
            "Four Corners",
            WinningPatterns.detectWinningPattern(setOf("11", "15", "51", "55"))
        )

        assertFalse(WinningPatterns.checkHorizontalPattern(setOf("11", "21", "31", "41")))
        assertNull(WinningPatterns.detectWinningPattern(setOf("11", "21", "34", "55")))
    }

    @Test
    fun fastBingoConfigAndRoomRosterEncoding_workCorrectly() {
        assertEquals(1500L, GameConfig.FAST_DRAW_INTERVAL_MS)
        assertEquals(GameMode.FAST_BINGO, GameMode.fromString("FAST_BINGO"))
        assertEquals(GameMode.CLASSIC_SOLO, GameMode.fromString("UNKNOWN_MODE"))
        assertEquals(RoomStatus.PLAYING, RoomStatus.fromWireValue("playing"))
        assertEquals(RoomStatus.WAITING, RoomStatus.fromWireValue("unexpected"))

        val encoded = RoomRosterEntry.encode("uid_1", "Dawit | K", 4)
        val decoded = RoomRosterEntry.decode(encoded)
        assertEquals("uid_1", decoded?.uid)
        assertEquals("Dawit   K", decoded?.name)
        assertEquals(4, decoded?.cardCount)
    }

    @Test
    fun ethiopianPhoneNormalization_handlesDefaultCountryCodeAndLocalFormats() {
        assertEquals("+251955005400", AuthViewModel.normalizeEthiopianPhoneNumber("+251955005400"))
        assertEquals("+251955005400", AuthViewModel.normalizeEthiopianPhoneNumber("+251 955 005 400"))
        assertEquals("+251955005400", AuthViewModel.normalizeEthiopianPhoneNumber("+2510955005400"))
        assertEquals("+251955005400", AuthViewModel.normalizeEthiopianPhoneNumber("0955005400"))
        assertEquals("+251955005400", AuthViewModel.normalizeEthiopianPhoneNumber("955005400"))
        assertEquals("+251711223344", AuthViewModel.normalizeEthiopianPhoneNumber("251711223344"))
        assertEquals("+15551234567", AuthViewModel.normalizeEthiopianPhoneNumber("+15551234567"))

        assertNull(AuthViewModel.normalizeEthiopianPhoneNumber("+251"))
        assertNull(AuthViewModel.normalizeEthiopianPhoneNumber(""))
        assertNull(AuthViewModel.normalizeEthiopianPhoneNumber("12345"))
    }

    @Test
    fun amharicStringsAndEthiopianPaymentMethods_parseSafely() {
        assertEquals(AppLanguage.AMHARIC, AppLanguage.fromCode("am"))
        assertEquals(AppLanguage.TIGRINYA, AppLanguage.fromCode("ti"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("unknown"))

        val amStrings = stringsFor(AppLanguage.AMHARIC)
        assertEquals("አዲ ቢንጎ", amStrings.appTitle)
        assertEquals("ገንዘብ ማስገባት", amStrings.depositAction)
        assertEquals("ገንዘብ ማውጣት", amStrings.withdrawAction)

        assertEquals(PaymentMethod.TELEBIRR, PaymentMethod.fromWireValue("TELEBIRR"))
        assertEquals(PaymentMethod.CBE, PaymentMethod.fromWireValue("CBE"))
        assertEquals(PaymentMethod.CBE_BIRR, PaymentMethod.fromWireValue("CBE_BIRR"))
        assertEquals(PaymentMethod.MPESA, PaymentMethod.fromWireValue("MPESA"))
        assertEquals(PaymentMethod.BOA, PaymentMethod.fromWireValue("BOA"))
        assertEquals(PaymentMethod.TELEBIRR, PaymentMethod.fromWireValue("UNEXPECTED"))

        val tx = WalletTransaction(
            type = "WITHDRAW",
            method = "CBE",
            status = "APPROVED"
        )
        assertEquals(WalletTxType.WITHDRAW, tx.parsedType())
        assertEquals(PaymentMethod.CBE, tx.parsedMethod())
        assertEquals(WalletTxStatus.APPROVED, tx.parsedStatus())
    }

    @Test
    fun halfHouseAndFullHouseAndEthiopianGameTypes_detectAccurately() {
        assertEquals(10, GameConfig.MIN_CARD_PRICE)
        assertEquals(listOf(10, 20, 50, 100), GameConfig.STAKE_TIERS)

        // Half House: 11/24 not yet won, 12/24 wins
        val elevenCoords = setOf("11", "12", "13", "14", "15", "21", "22", "23", "24", "25", "31")
        val twelveCoords = elevenCoords + "32"
        assertNull(WinningPatterns.detectWinningPattern(elevenCoords, BingoGameType.HALF_HOUSE))
        assertEquals(
            "Half House (12/24)",
            WinningPatterns.detectWinningPattern(twelveCoords, BingoGameType.HALF_HOUSE)
        )
        assertEquals(12 to 12, WinningPatterns.cardProgress(twelveCoords, BingoGameType.HALF_HOUSE))

        // Full House: 23/24 not yet won, 24/24 (excluding 33 FREE) wins
        val all24 = buildSet {
            for (c in 1..5) for (r in 1..5) if (!(c == 3 && r == 3)) add("$c$r")
        }
        assertNull(WinningPatterns.detectWinningPattern(all24 - "55", BingoGameType.FULL_HOUSE))
        assertEquals(
            "Full House (24/24)",
            WinningPatterns.detectWinningPattern(all24, BingoGameType.FULL_HOUSE)
        )

        // 2 Lines
        val oneRow = setOf("11", "21", "31", "41", "51")
        val twoRows = oneRow + setOf("12", "22", "32", "42", "52")
        assertNull(WinningPatterns.detectWinningPattern(oneRow, BingoGameType.TWO_LINES))
        assertEquals("2 Lines", WinningPatterns.detectWinningPattern(twoRows, BingoGameType.TWO_LINES))

        // Big O Border
        val bigO = setOf("11", "21", "31", "41", "51", "15", "25", "35", "45", "55", "12", "13", "14", "52", "53", "54")
        assertEquals("Big O (Border)", WinningPatterns.detectWinningPattern(bigO, BingoGameType.BIG_O_BORDER))

        // Big T
        val bigT = setOf("11", "21", "31", "41", "51", "32", "34", "35")
        assertEquals("Big T", WinningPatterns.detectWinningPattern(bigT, BingoGameType.BIG_LETTER))

        // Small Cross (+)
        val smallCross = setOf("32", "23", "43", "34")
        assertEquals("Small Cross (+)", WinningPatterns.detectWinningPattern(smallCross, BingoGameType.CROSS_AND_X))
    }

    @Test
    fun perfectBingoAndCardSorting_workAsExpected() {
        val baseCard1 = CardGenerator.generateCards(2).first()
        val row1Nums = (0 until 5).mapNotNull { c -> baseCard1.cells[c].number }.toSet()
        val markedCard1 = baseCard1.copy(
            cells = baseCard1.cells.map { cell ->
                if (cell.row == 0 && !cell.isFreeSpot) {
                    cell.copy(isMarked = true, isDrawnConfirmed = true)
                } else cell
            },
            hasBingo = true,
            winningPatternName = "Horizontal Line"
        )
        val lastBallInLine = row1Nums.first()
        assertTrue(WinningPatterns.isPerfectBingo(markedCard1, BingoGameType.ONE_LINE, lastBallInLine))
        assertFalse(WinningPatterns.isPerfectBingo(markedCard1, BingoGameType.ONE_LINE, 99))

        // Sorting: card2 has more drawn numbers than card3 -> card2 ranks first under MOST_CALLED
        val generated = CardGenerator.generateCards(2)
        val cardA = generated[0].copy(id = 1)
        val cardB = generated[1].copy(id = 2)
        val drawnForB = cardB.cells.mapNotNull { it.number }.take(8).toSet()
        val sorted = WinningPatterns.sortCards(
            cards = listOf(cardA, cardB),
            criteria = listOf(CardSortCriteria.MOST_CALLED),
            drawnNumbers = drawnForB
        )
        assertNotNull(sorted)
        assertEquals(2, sorted.first().id)
    }

    @Test
    fun deterministicLuckyCards_andWinningCoordinates_workAccurately() {
        val card7a = CardGenerator.generateDeterministicCard(7)
        val card7b = CardGenerator.generateDeterministicCard(7)
        assertEquals(7, card7a.id)
        assertEquals(card7a.cells.map { it.number }, card7b.cells.map { it.number })

        val pickedBundle = CardGenerator.generateCards(count = 3, pickedCardIds = listOf(7, 27))
        assertEquals(3, pickedBundle.size)
        assertEquals(listOf(7, 27, 1), pickedBundle.map { it.id })

        val winCoords = WinningPatterns.winningCoordinatesFor(
            confirmedCoordinates = setOf("11", "21", "31", "41", "51", "55"),
            gameType = BingoGameType.ONE_LINE
        )
        assertEquals(setOf("11", "21", "31", "41", "51"), winCoords)
    }

    @Test
    fun cardPicker500_packCap10_andFastArenaConstants_matchSpec() {
        assertEquals(500, GameConfig.MAX_PICKER_CARD_NUMBER)
        assertEquals(10, GameConfig.MAX_CARDS)
        assertEquals(listOf(1, 2, 3, 4, 5, 10), GameConfig.QUICK_ADD_COUNTS)
        assertEquals(80, GameConfig.PRIZE_POOL_PERCENT)
        assertEquals(20, GameConfig.HOUSE_COMMISSION_PERCENT)
        assertEquals(40, GameConfig.FAST_LOBBY_COUNTDOWN_SECONDS)
        assertEquals(3, GameConfig.VERIFYING_SECONDS)
        assertEquals(4, GameConfig.CLAIM_CHECKING_SECONDS)
        assertEquals(6, GameConfig.WINNER_SPOTLIGHT_SECONDS)

        val card500a = CardGenerator.generateDeterministicCard(500)
        val card500b = CardGenerator.generateDeterministicCard(500)
        assertEquals(500, card500a.id)
        assertEquals(25, card500a.cells.size)
        assertEquals(card500a.cells.map { it.number }, card500b.cells.map { it.number })

        val tenPack = CardGenerator.generateCards(
            count = 10,
            pickedCardIds = listOf(1, 100, 250, 500)
        )
        assertEquals(10, tenPack.size)
        assertEquals(listOf(1, 100, 250, 500, 2, 3, 4, 5, 6, 7), tenPack.map { it.id })

        val totalPool = 1000
        val prize = (totalPool * GameConfig.PRIZE_POOL_PERCENT) / 100
        val commission = (totalPool * GameConfig.HOUSE_COMMISSION_PERCENT) / 100
        assertEquals(800, prize)
        assertEquals(200, commission)
        assertEquals(totalPool, prize + commission)
    }

    @Test
    fun moreToCall_nearWin_axisTag_andNonOverlappingSort_workCorrectly() {
        // Row 1 missing only "51" -> 1MC, near-win is "51"
        val almostRow1 = setOf("11", "21", "31", "41")
        assertEquals(1, WinningPatterns.moreToCallCount(almostRow1, BingoGameType.ONE_LINE))
        assertEquals(setOf("51"), WinningPatterns.nearWinCoordinates(almostRow1, BingoGameType.ONE_LINE))
        assertEquals("4/5H", WinningPatterns.axisProgressTag(almostRow1))

        // 2-Lines overlapping vs non-overlapping:
        // Row 1 ("11","21","31","41","51") + Col 1 ("11","12","13","14","15") share "11".
        // With missing "51" and "15":
        // Overlapping pair (Row 1 + Col 1) needs 2 balls ("51", "15");
        // Disjoint pair (Col 1 + Col 3, since 33 is FREE and 31 is marked) needs 4 balls ("15", "32", "34", "35").
        val row1Col1Partial = setOf("11", "21", "31", "41", "12", "13", "14")
        assertEquals(2, WinningPatterns.moreToCallCount(row1Col1Partial, BingoGameType.TWO_LINES, nonOverlapping = false))
        assertEquals(4, WinningPatterns.moreToCallCount(row1Col1Partial, BingoGameType.TWO_LINES, nonOverlapping = true))

        // Non-overlapping sort ranks disjoint 2-line progress above intersecting progress
        val disjointCard = CardGenerator.generateDeterministicCard(10).copy(id = 10)
        val overlappingCard = CardGenerator.generateDeterministicCard(11).copy(id = 11)

        // Draw Row 1 (except col 5) + Row 2 on disjointCard
        val disjointDrawn = disjointCard.cells
            .filter { (it.row == 0 && it.col in 0..3) || it.row == 1 }
            .mapNotNull { it.number }
            .toSet()
        // Draw Row 1 (except col 5) + Col 1 (except row 4) on overlappingCard
        val overlapDrawn = overlappingCard.cells
            .filter { (it.row == 0 && it.col in 0..3) || (it.col == 0 && it.row in 0..3) }
            .mapNotNull { it.number }
            .toSet()

        // Isolate test by evaluating each card's own numbers if disjoint, or construct simple cards
        val c1 = BingoCard(
            id = 101,
            cells = (0 until 5).flatMap { r ->
                (0 until 5).map { c ->
                    BingoCell(col = c, row = r, number = if (c == 2 && r == 2) null else r * 5 + c + 1, isFreeSpot = c == 2 && r == 2)
                }
            }
        )
        val c2 = BingoCard(
            id = 102,
            cells = (0 until 5).flatMap { r ->
                (0 until 5).map { c ->
                    BingoCell(col = c, row = r, number = if (c == 2 && r == 2) null else 30 + r * 5 + c + 1, isFreeSpot = c == 2 && r == 2)
                }
            }
        )
        // c1 has complete Row 0 + 4/5 of Row 1 (non-overlapping 2 lines, 1MC)
        // c2 has complete Row 0 + 4/5 of Col 0 (overlapping at 11, needs whole second disjoint line in non-overlapping mode)
        val combinedDrawn = (1..9).toSet() + setOf(31, 32, 33, 34, 35, 36, 41, 46, 51)
        val sorted = WinningPatterns.sortCards(
            cards = listOf(c2, c1),
            criteria = listOf(CardSortCriteria.MOST_CALLED),
            drawnNumbers = combinedDrawn,
            gameType = BingoGameType.TWO_LINES,
            nonOverlapping = true
        )
        assertEquals(101, sorted.first().id)
        assertTrue(disjointDrawn.isNotEmpty() && overlapDrawn.isNotEmpty())
    }

    @Test
    fun trilingualStrings_includeNewCompetitiveUpgradeKeys() {
        AppLanguage.entries.forEach { lang ->
            val s = stringsFor(lang)
            assertTrue(s.withdrawableHelperText.isNotBlank())
            assertTrue(s.houseSplitRule.isNotBlank())
            assertTrue(s.openGridPickerLabel.contains("500"))
            assertTrue(s.allCardsRange.contains("500"))
            assertTrue(s.closestToBingoLabel.isNotBlank())
            assertTrue(s.nonOverlappingLabel.isNotBlank())
            assertTrue(s.hideUnregisteredLabel.isNotBlank())
            assertTrue(s.correctExampleLabel.isNotBlank())
            assertTrue(s.wrongExampleLabel.isNotBlank())
        }
    }
}

