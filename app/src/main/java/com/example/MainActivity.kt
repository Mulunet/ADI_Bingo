package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.model.BingoGameType
import com.example.data.model.GameConfig
import com.example.data.model.GameMode
import com.example.data.model.WalletTxType
import com.example.data.repository.FirestoreBingoRepository
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.navigation.BackOfficeRoute
import com.example.ui.navigation.GameRoute
import com.example.ui.navigation.LobbyRoute
import com.example.ui.navigation.RoomStagingRoute
import com.example.ui.navigation.WalletRoute
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BackOfficeScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.RoomStagingScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.BingoBigulTheme
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.BackOfficeViewModel
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.LobbyViewModel
import com.example.ui.viewmodel.RoomStagingViewModel
import com.example.ui.viewmodel.WalletViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as BingoApplication

        setContent {
            val currentLanguage by app.preferences.language.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalAppStrings provides stringsFor(currentLanguage)) {
                BingoBigulTheme {
                    AppContent(
                        currentLanguage = currentLanguage,
                        onSelectLanguage = app.preferences::setLanguage
                    )
                }
            }
        }
    }
}

@Composable
private fun AppContent(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    auth: FirebaseAuth = Firebase.auth
) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        val authVm: AuthViewModel = viewModel(
            factory = viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY]) as BingoApplication
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    AuthViewModel(FirestoreBingoRepository(db))
                }
            }
        )
        AuthScreen(
            viewModel = authVm,
            currentLanguage = currentLanguage,
            onSelectLanguage = onSelectLanguage,
            onAuthSuccess = {}
        )
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedAppNavHost(
                currentUserId = uid,
                currentLanguage = currentLanguage,
                onSelectLanguage = onSelectLanguage
            )
        }
    }
}

@Composable
private fun AuthenticatedAppNavHost(
    currentUserId: String,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = LobbyRoute
    ) {
        composable<LobbyRoute> {
            val lobbyVm: LobbyViewModel = viewModel(
                key = currentUserId,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) as BingoApplication
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        LobbyViewModel(FirestoreBingoRepository(db), currentUserId)
                    }
                }
            )
            LobbyScreen(
                viewModel = lobbyVm,
                currentLanguage = currentLanguage,
                onSelectLanguage = onSelectLanguage,
                onOpenWallet = { txType ->
                    navController.navigate(WalletRoute(initialTab = txType.name))
                },
                onStartSoloGame = { mode, gameType, stakePerCard, cardCount, pickedCardIdsCsv ->
                    navController.navigate(
                        GameRoute(
                            modeName = mode.name,
                            gameTypeName = gameType.wireValue,
                            stakePerCard = stakePerCard,
                            cardCount = cardCount,
                            pickedCardIdsCsv = pickedCardIdsCsv
                        )
                    )
                },
                onEnterRoomStaging = { roomCode, cardCount ->
                    navController.navigate(RoomStagingRoute(roomCode = roomCode, cardCount = cardCount))
                },
                onOpenBackOffice = {
                    navController.navigate(BackOfficeRoute)
                }
            )
        }

        composable<WalletRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<WalletRoute>()
            val initialTab = WalletTxType.fromString(route.initialTab)
            val walletVm: WalletViewModel = viewModel(
                key = "${currentUserId}_wallet_${route.initialTab}",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) as BingoApplication
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        WalletViewModel(
                            repository = FirestoreBingoRepository(db),
                            currentUserId = currentUserId,
                            initialTab = initialTab
                        )
                    }
                }
            )
            WalletScreen(
                viewModel = walletVm,
                currentLanguage = currentLanguage,
                onSelectLanguage = onSelectLanguage,
                onBack = {
                    navController.popBackStack<LobbyRoute>(inclusive = false)
                }
            )
        }

        composable<RoomStagingRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<RoomStagingRoute>()
            val stagingVm: RoomStagingViewModel = viewModel(
                key = "${currentUserId}_staging_${route.roomCode}",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) as BingoApplication
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        RoomStagingViewModel(
                            repository = FirestoreBingoRepository(db),
                            currentUserId = currentUserId,
                            roomCode = route.roomCode,
                            cardCount = route.cardCount
                        )
                    }
                }
            )
            RoomStagingScreen(
                viewModel = stagingVm,
                currentUserId = currentUserId,
                currentLanguage = currentLanguage,
                onSelectLanguage = onSelectLanguage,
                onMatchStarted = { code, cards, gameType, stakePerCard ->
                    navController.navigate(
                        GameRoute(
                            modeName = GameMode.MULTIPLAYER.name,
                            gameTypeName = gameType.wireValue,
                            stakePerCard = stakePerCard,
                            cardCount = cards,
                            roomCode = code
                        )
                    ) {
                        popUpTo<RoomStagingRoute> { inclusive = true }
                    }
                },
                onLeaveRoom = {
                    navController.popBackStack<LobbyRoute>(inclusive = false)
                }
            )
        }

        composable<GameRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<GameRoute>()
            val mode = GameMode.fromString(route.modeName)
            val gameType = BingoGameType.fromWireValue(route.gameTypeName)
            val stakePerCard = route.stakePerCard.coerceAtLeast(GameConfig.MIN_CARD_PRICE)
            val pickedIds = route.pickedCardIdsCsv
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .distinct()
            val gameVm: GameViewModel = viewModel(
                key = "${currentUserId}_game_${route.modeName}_${route.gameTypeName}_${stakePerCard}_${route.roomCode}_${route.pickedCardIdsCsv}",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) as BingoApplication
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        GameViewModel(
                            repository = FirestoreBingoRepository(db),
                            preferences = app.preferences,
                            feedbackManager = app.feedbackManager,
                            currentUserId = currentUserId,
                            mode = mode,
                            gameType = gameType,
                            stakePerCard = stakePerCard,
                            cardCount = route.cardCount,
                            roomCode = route.roomCode,
                            pickedCardIds = pickedIds
                        )
                    }
                }
            )
            GameScreen(
                viewModel = gameVm,
                currentLanguage = currentLanguage,
                onSelectLanguage = onSelectLanguage,
                onOpenWallet = { txType ->
                    navController.navigate(WalletRoute(initialTab = txType.name))
                },
                onReturnToLobby = {
                    navController.popBackStack<LobbyRoute>(inclusive = false)
                }
            )
        }

        composable<BackOfficeRoute> {
            val backOfficeVm: BackOfficeViewModel = viewModel(
                key = "${currentUserId}_admin",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) as BingoApplication
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        BackOfficeViewModel(FirestoreBingoRepository(db))
                    }
                }
            )
            BackOfficeScreen(
                viewModel = backOfficeVm,
                currentLanguage = currentLanguage,
                onSelectLanguage = onSelectLanguage,
                onBackToLobby = {
                    navController.popBackStack<LobbyRoute>(inclusive = false)
                }
            )
        }
    }
}
