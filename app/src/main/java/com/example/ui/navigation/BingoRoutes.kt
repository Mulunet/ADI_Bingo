package com.example.ui.navigation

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
    val cardCount: Int,
    val roomCode: String = ""
)

@Serializable
object BackOfficeRoute
