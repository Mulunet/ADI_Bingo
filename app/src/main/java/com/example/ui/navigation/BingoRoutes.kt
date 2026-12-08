package com.example.ui.navigation

import com.example.data.model.BingoGameType
import com.example.data.model.GameConfig
import kotlinx.serialization.Serializable

@Serializable
object LobbyRoute

@Serializable
data class WalletRoute(
    val initialTab: String = "DEPOSIT"
)

@Serializable
data class RoomStagingRoute(
    val roomCode: String,
    val cardCount: Int
)

@Serializable
data class GameRoute(
    val modeName: String,
    val gameTypeName: String = BingoGameType.ONE_LINE.wireValue,
    val stakePerCard: Int = GameConfig.MIN_CARD_PRICE,
    val cardCount: Int,
    val roomCode: String = "",
    val pickedCardIdsCsv: String = ""
)

@Serializable
object BackOfficeRoute
