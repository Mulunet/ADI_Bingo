package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.navigation.AuthRoute
import com.example.ui.navigation.BackOfficeRoute
import com.example.ui.navigation.GameRoute
import com.example.ui.navigation.LobbyRoute
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BackOfficeScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.theme.BingoBigulTheme
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.BackOfficeViewModel
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.LobbyViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = (application as BingoApplication).repository
        val startDestination: Any = when {
            !repository.currentAdminEmail.value.isNullOrBlank() -> BackOfficeRoute
            !repository.currentPlayerEmail.value.isNullOrBlank() -> LobbyRoute
            else -> AuthRoute
        }

        setContent {
            BingoBigulTheme {
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = startDestination
                ) {
                    composable<AuthRoute> {
                        val vm: AuthViewModel = viewModel(
                            factory = AuthViewModel.Factory(repository)
                        )
                        AuthScreen(
                            viewModel = vm,
                            onPlayerAuthenticated = {
                                navController.navigate(LobbyRoute) {
                                    popUpTo<AuthRoute> { inclusive = true }
                                }
                            },
                            onAdminAuthenticated = {
                                navController.navigate(BackOfficeRoute) {
                                    popUpTo<AuthRoute> { inclusive = true }
                                }
                            }
                        )
                    }

                    composable<LobbyRoute> {
                        val vm: LobbyViewModel = viewModel(
                            factory = LobbyViewModel.Factory(repository)
                        )
                        LobbyScreen(
                            viewModel = vm,
                            onStartGame = { cardCount ->
                                navController.navigate(GameRoute(cardCount))
                            },
                            onLoggedOut = {
                                navController.navigate(AuthRoute) {
                                    popUpTo<LobbyRoute> { inclusive = true }
                                }
                            }
                        )
                    }

                    composable<GameRoute> { backStackEntry ->
                        val route = backStackEntry.toRoute<GameRoute>()
                        val vm: GameViewModel = viewModel(
                            factory = GameViewModel.Factory(repository, route.cardCount)
                        )
                        GameScreen(
                            viewModel = vm,
                            onReturnToLobby = {
                                navController.popBackStack<LobbyRoute>(inclusive = false)
                            }
                        )
                    }

                    composable<BackOfficeRoute> {
                        val vm: BackOfficeViewModel = viewModel(
                            factory = BackOfficeViewModel.Factory(repository)
                        )
                        BackOfficeScreen(
                            viewModel = vm,
                            onLoggedOut = {
                                navController.navigate(AuthRoute) {
                                    popUpTo<BackOfficeRoute> { inclusive = true }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
