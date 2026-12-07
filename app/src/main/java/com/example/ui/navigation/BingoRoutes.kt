package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object AuthRoute

@Serializable
object LobbyRoute

@Serializable
data class GameRoute(val cardCount: Int)

@Serializable
object BackOfficeRoute
