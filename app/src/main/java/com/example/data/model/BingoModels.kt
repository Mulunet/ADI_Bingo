package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ColBColor
import com.example.ui.theme.ColGColor
import com.example.ui.theme.ColIColor
import com.example.ui.theme.ColNColor
import com.example.ui.theme.ColOColor
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object GameConfig {
    const val GAME_NAME = "Addi Bingo"
    const val TOTAL_BALLS = 75
    const val TURNS_COUNT = 25
    const val MULTIPLAYER_MAX_TURNS = 75
    const val CLASSIC_DRAW_INTERVAL_MS = 6000L
    const val FAST_DRAW_INTERVAL_MS = 1500L
    const val MULTIPLAYER_DRAW_INTERVAL_MS = 3500L
    const val BEFORE_START_SECONDS = 3
    const val FAST_BEFORE_START_SECONDS = 2
    const val FAST_LOBBY_COUNTDOWN_SECONDS = 40
    const val VERIFYING_SECONDS = 3
    const val CLAIM_CHECKING_SECONDS = 4
    const val WINNER_SPOTLIGHT_SECONDS = 6
    const val MIN_CARD_PRICE = 10
    const val CARD_PRICE = MIN_CARD_PRICE
    val STAKE_TIERS = listOf(10, 20, 50, 100)
    const val PRIZE_PER_BINGO = 100
    const val PRIZE_POOL_PERCENT = 80
    const val HOUSE_COMMISSION_PERCENT = 20
    const val INITIAL_PLAYER_BALANCE = 50L
    const val MAX_CARDS = 10
    const val MAX_PICKER_CARD_NUMBER = 500
    val QUICK_ADD_COUNTS = listOf(1, 2, 3, 4, 5, 10)
    const val MAX_ROOM_PLAYERS = 16
    const val MIN_DEPOSIT_AMOUNT = 10L
    const val MIN_WITHDRAW_AMOUNT = 20L
    const val MAX_WALLET_AMOUNT = 10_000L
}

enum class GameMode {
    MULTIPLAYER,
    FAST_BINGO,
    CLASSIC_SOLO;

    companion object {
        fun fromString(raw: String?): GameMode {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CLASSIC_SOLO
        }
    }
}

/**
 * Playable game pattern types inspired by Ethiopian Bingo halls (10:20 Fast Bingo, ABRI Bingo):
 * Includes 1-Line, 2-Lines, Half House (12/24), Full House (24/24 Blackout),
 * Big O (Border), Big Letters (T/Z/H/L/U), and Small X / Cross (+).
 */
enum class BingoGameType(
    val wireValue: String,
    val shortCode: String,
    val soloDrawTurns: Int,
    val accentColor: Color
) {
    ONE_LINE(
        wireValue = "ONE_LINE",
        shortCode = "1L",
        soloDrawTurns = 25,
        accentColor = Color(0xFF008ED6)
    ),
    TWO_LINES(
        wireValue = "TWO_LINES",
        shortCode = "2L",
        soloDrawTurns = 45,
        accentColor = Color(0xFF00897B)
    ),
    HALF_HOUSE(
        wireValue = "HALF_HOUSE",
        shortCode = "HH",
        soloDrawTurns = 50,
        accentColor = Color(0xFFE17000)
    ),
    FULL_HOUSE(
        wireValue = "FULL_HOUSE",
        shortCode = "FH",
        soloDrawTurns = 70,
        accentColor = Color(0xFFD61F3C)
    ),
    BIG_O_BORDER(
        wireValue = "BIG_O_BORDER",
        shortCode = "BO",
        soloDrawTurns = 55,
        accentColor = Color(0xFF7E57C2)
    ),
    BIG_LETTER(
        wireValue = "BIG_LETTER",
        shortCode = "T/Z/H",
        soloDrawTurns = 48,
        accentColor = Color(0xFFC68400)
    ),
    CROSS_AND_X(
        wireValue = "CROSS_AND_X",
        shortCode = "X/+",
        soloDrawTurns = 35,
        accentColor = Color(0xFF2E7D32)
    );

    companion object {
        fun fromWireValue(raw: String?): BingoGameType {
            return entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: ONE_LINE
        }
    }
}

enum class CardSortCriteria(
    val code: String,
    val category: SortCategory
) {
    MOST_CALLED("MC", SortCategory.OTHER),
    HALF_HOUSE("HH", SortCategory.OTHER),
    FULL_HOUSE("FH", SortCategory.OTHER),
    LINES("L", SortCategory.LINES),
    DIAGONAL("D", SortCategory.OTHER),
    CORNER_BALLS("Co", SortCategory.OTHER),
    BIG_O("BO", SortCategory.OTHER),
    SMALL_X("X", SortCategory.OTHER),
    SMALL_T("T", SortCategory.OTHER),
    SMALL_CROSS("+", SortCategory.OTHER),
    BIG_Z("BZ", SortCategory.BIG_LETTERS),
    BIG_H("BH", SortCategory.BIG_LETTERS),
    BIG_L("BL", SortCategory.BIG_LETTERS),
    BIG_U("BU", SortCategory.BIG_LETTERS),
    BIG_T("BT", SortCategory.BIG_LETTERS);

    enum class SortCategory {
        LINES,
        BIG_LETTERS,
        OTHER
    }

    companion object {
        fun fromCode(raw: String?): CardSortCriteria? {
            return entries.firstOrNull { it.code.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
        }
    }
}

enum class DaubColorOption(
    val key: String,
    val primaryColor: Color,
    val lightColor: Color,
    val cellTint: Color
) {
    CRIMSON("CRIMSON", Color(0xFFD61F3C), Color(0xFFFF6B81), Color(0xFFFFE5E9)),
    BLUE("BLUE", Color(0xFF1E88E5), Color(0xFF64B5F6), Color(0xFFE3F2FD)),
    PINK("PINK", Color(0xFFE91E63), Color(0xFFF48FB1), Color(0xFFFCE4EC)),
    TEAL("TEAL", Color(0xFF0097A7), Color(0xFF4DD0E1), Color(0xFFE0F7FA)),
    GREEN("GREEN", Color(0xFF2E7D32), Color(0xFF66BB6A), Color(0xFFE8F5E9)),
    ORANGE("ORANGE", Color(0xFFE65100), Color(0xFFFFB74D), Color(0xFFFFF3E0)),
    PURPLE("PURPLE", Color(0xFF6A1B9A), Color(0xFFBA68C8), Color(0xFFF3E5F5)),
    GOLD("GOLD", Color(0xFFC68400), Color(0xFFFFD54F), Color(0xFFFFF8E1)),
    INDIGO("INDIGO", Color(0xFF3949AB), Color(0xFF7986CB), Color(0xFFE8EAF6));

    companion object {
        fun fromKey(raw: String?): DaubColorOption {
            return entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: CRIMSON
        }
    }
}

enum class RoomStatus(val wireValue: String) {
    WAITING("waiting"),
    COUNTDOWN("countdown"),
    PLAYING("playing"),
    FINISHED("finished");

    companion object {
        fun fromWireValue(raw: String?): RoomStatus {
            return entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: WAITING
        }
    }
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
    val col: Int,
    val row: Int,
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
    val cells: List<BingoCell>,
    val hasBingo: Boolean = false,
    val winningPatternName: String? = null,
    val isRegistered: Boolean = true
)

data class DrawnBall(
    val number: Int,
    val column: BingoColumn,
    val drawIndex: Int
)

data class CycleWinnerEntry(
    val winnerLabel: String,
    val cardId: Int,
    val winningPattern: String,
    val prizeAmount: Int,
    val isLocalPlayer: Boolean,
    val isPerfectBingo: Boolean = false,
    val cardSnapshot: BingoCard? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String? = null,
    val phone: String? = null,
    val balance: Long = GameConfig.INITIAL_PLAYER_BALANCE,
    val withdrawableBalance: Long = 0L,
    val wins: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoundRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = GameMode.CLASSIC_SOLO.name,
    val gameType: String = BingoGameType.ONE_LINE.wireValue,
    val cardCount: Long = 1L,
    val cost: Long = GameConfig.MIN_CARD_PRICE.toLong(),
    val prize: Long = 0L,
    val bingosWon: Long = 0L,
    val winningPattern: String? = null,
    val roomCode: String? = null,
    val calledBallsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun parsedGameType(): BingoGameType = BingoGameType.fromWireValue(gameType)
}

data class RoomRosterEntry(
    val uid: String,
    val name: String,
    val cardCount: Int
) {
    companion object {
        fun encode(uid: String, name: String, cardCount: Int): String {
            val cleanName = name.replace("|", " ").trim().ifBlank { "Player" }.take(32)
            return "$uid|$cleanName|$cardCount"
        }

        fun decode(raw: String): RoomRosterEntry? {
            val parts = raw.split("|")
            if (parts.size < 3) return null
            val uid = parts[0]
            val name = parts[1]
            val count = parts[2].toIntOrNull() ?: 1
            return RoomRosterEntry(uid = uid, name = name, cardCount = count)
        }
    }
}

@Keep
@IgnoreExtraProperties
data class BingoRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val publicRoom: Boolean = true,
    val status: String = RoomStatus.WAITING.wireValue,
    val gameType: String = BingoGameType.ONE_LINE.wireValue,
    val cardPrice: Long = GameConfig.MIN_CARD_PRICE.toLong(),
    val potAmount: Long = GameConfig.MIN_CARD_PRICE.toLong(),
    val playerCount: Long = 1L,
    val memberUids: List<String> = emptyList(),
    val memberRoster: List<String> = emptyList(),
    val drawSequence: List<Long> = emptyList(),
    val drawnCount: Long = 0L,
    val winnerId: String? = null,
    val winnerName: String? = null,
    val winningPattern: String? = null,
    val winningCardId: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedStatus(): RoomStatus = RoomStatus.fromWireValue(status)
    fun parsedGameType(): BingoGameType = BingoGameType.fromWireValue(gameType)
    fun rosterEntries(): List<RoomRosterEntry> = memberRoster.mapNotNull(RoomRosterEntry::decode)
}

enum class PaymentMethod(
    val wireValue: String,
    val displayName: String,
    val receivingAccount: String,
    val isMobileWallet: Boolean,
    val accentColor: Color
) {
    TELEBIRR(
        wireValue = "TELEBIRR",
        displayName = "Telebirr",
        receivingAccount = "+251 911 251 888",
        isMobileWallet = true,
        accentColor = Color(0xFF00897B)
    ),
    CBE(
        wireValue = "CBE",
        displayName = "CBE",
        receivingAccount = "1000542189012",
        isMobileWallet = false,
        accentColor = Color(0xFF6A1B9A)
    ),
    CBE_BIRR(
        wireValue = "CBE_BIRR",
        displayName = "CBE Birr",
        receivingAccount = "+251 911 251 888",
        isMobileWallet = true,
        accentColor = Color(0xFF8E24AA)
    ),
    MPESA(
        wireValue = "MPESA",
        displayName = "M-Pesa",
        receivingAccount = "+251 711 251 888",
        isMobileWallet = true,
        accentColor = Color(0xFF2E7D32)
    ),
    BOA(
        wireValue = "BOA",
        displayName = "Abyssinia",
        receivingAccount = "148290123451",
        isMobileWallet = false,
        accentColor = Color(0xFFC68400)
    );

    companion object {
        fun fromWireValue(raw: String?): PaymentMethod {
            return entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: TELEBIRR
        }
    }
}

enum class WalletTxType {
    DEPOSIT,
    WITHDRAW;

    companion object {
        fun fromString(raw: String?): WalletTxType {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DEPOSIT
        }
    }
}

enum class WalletTxStatus {
    PENDING,
    APPROVED,
    REJECTED;

    companion object {
        fun fromString(raw: String?): WalletTxStatus {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
        }
    }
}

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val type: String = WalletTxType.DEPOSIT.name,
    val method: String = PaymentMethod.TELEBIRR.wireValue,
    val amount: Long = 50L,
    val accountNumber: String = "",
    val accountHolderName: String = "",
    val referenceCode: String? = null,
    val status: String = WalletTxStatus.PENDING.name,
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedType(): WalletTxType = WalletTxType.fromString(type)
    fun parsedMethod(): PaymentMethod = PaymentMethod.fromWireValue(method)
    fun parsedStatus(): WalletTxStatus = WalletTxStatus.fromString(status)
}
