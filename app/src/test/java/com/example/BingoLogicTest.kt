package com.example

import com.example.data.model.BingoColumn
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
}
