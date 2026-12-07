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
    const val GAME_NAME = "American Bingo"
    const val TOTAL_BALLS = 75
    const val TURNS_COUNT = 23
    const val MULTIPLAYER_MAX_TURNS = 75
    const val CLASSIC_DRAW_INTERVAL_MS = 6000L
    const val FAST_DRAW_INTERVAL_MS = 1500L
    const val MULTIPLAYER_DRAW_INTERVAL_MS = 3500L
    const val BEFORE_START_SECONDS = 3
    const val FAST_BEFORE_START_SECONDS = 2
    const val CARD_PRICE = 2
    const val PRIZE_PER_BINGO = 50
    const val INITIAL_PLAYER_BALANCE = 50L
    const val MAX_CARDS = 8
    const val MAX_ROOM_PLAYERS = 16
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
    val winningPatternName: String? = null
)

data class DrawnBall(
    val number: Int,
    val column: BingoColumn,
    val drawIndex: Int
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
    val cardCount: Long = 1L,
    val cost: Long = 2L,
    val prize: Long = 0L,
    val bingosWon: Long = 0L,
    val winningPattern: String? = null,
    val roomCode: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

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
    val cardPrice: Long = GameConfig.CARD_PRICE.toLong(),
    val potAmount: Long = GameConfig.CARD_PRICE.toLong(),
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
    fun rosterEntries(): List<RoomRosterEntry> = memberRoster.mapNotNull(RoomRosterEntry::decode)
}
