package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.BingoCardView
import com.example.ui.components.BlowerAndTubeView
import com.example.ui.components.WinPatternsPreview
import com.example.ui.components.WinningDialog
import com.example.ui.theme.BingoAmber
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.RobotoSlabFontFamily
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.VibrantPurple
import com.example.ui.viewmodel.GamePhase
import com.example.ui.viewmodel.GameViewModel

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    onReturnToLobby: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    BackHandler {
        viewModel.endRoundEarly()
    }

    LaunchedEffect(state.lastBingoAnnouncement) {
        val message = state.lastBingoAnnouncement
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearAnnouncement()
        }
    }

    Scaffold(
        containerColor = DeepRoyalViolet,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Surface(color = DeepRoyalViolet, shadowElevation = 6.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Bingo Bigul",
                            fontFamily = RobotoSlabFontFamily,
                            style = MaterialTheme.typography.titleLarge,
                            color = CreamText
                        )
                        Text(
                            text = "${state.player?.name.orEmpty()} • Round Bingos: ${state.bingosWon}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CreamText.copy(alpha = 0.8f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = BingoAmber
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MonetizationOn,
                                    contentDescription = "Balance",
                                    tint = GoldCoin,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${state.player?.balance ?: 0}",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        if (state.phase == GamePhase.PLAYING) {
                            TextButton(
                                onClick = viewModel::endRoundEarly,
                                modifier = Modifier.testTag("finish_round_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Flag,
                                    contentDescription = "Finish round",
                                    tint = CreamText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Finish", color = CreamText)
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(VibrantPurple, RoyalPurple, DeepRoyalViolet)
                    )
                )
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 720.dp

                if (isWideScreen) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Left: Bingo Cards
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 240.dp),
                            contentPadding = PaddingValues(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .weight(1.45f)
                                .fillMaxHeight()
                        ) {
                            items(state.cards, key = { it.id }) { card ->
                                BingoCardView(
                                    card = card,
                                    drawnNumbers = state.drawnNumberSet,
                                    onCellClick = { col, row -> viewModel.onCellTapped(card.id, col, row) }
                                )
                            }
                        }

                        // Right: Blower + Tube + Win Patterns
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BlowerAndTubeView(
                                visibleTubeBalls = state.visibleTubeBalls,
                                totalDrawnCount = state.drawnBalls.size,
                                isActive = state.phase == GamePhase.PLAYING
                            )
                            WinPatternsPreview()
                            RoundHintBanner(bingosWon = state.bingosWon)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BlowerAndTubeView(
                            visibleTubeBalls = state.visibleTubeBalls,
                            totalDrawnCount = state.drawnBalls.size,
                            isActive = state.phase == GamePhase.PLAYING
                        )

                        WinPatternsPreview()

                        val cardColumns = if (state.cards.size == 1) 1 else 2
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(cardColumns),
                            contentPadding = PaddingValues(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            items(state.cards, key = { it.id }) { card ->
                                BingoCardView(
                                    card = card,
                                    drawnNumbers = state.drawnNumberSet,
                                    onCellClick = { col, row -> viewModel.onCellTapped(card.id, col, row) }
                                )
                            }
                        }
                    }
                }
            }

            // Countdown Overlay (00:03 -> 00:02 -> 00:01)
            AnimatedVisibility(
                visible = state.phase == GamePhase.COUNTDOWN,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                CountdownOverlay(secondsLeft = state.countdownSeconds)
            }
        }
    }

    if (state.showWinningDialog) {
        WinningDialog(
            bingosWon = state.bingosWon,
            prizeAmount = state.prizeAmount,
            onDismiss = { viewModel.dismissWinningDialog(onReturnToLobby) }
        )
    }
}

@Composable
private fun CountdownOverlay(secondsLeft: Int) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val scale by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(500),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepRoyalViolet.copy(alpha = 0.85f))
            .testTag("countdown_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "GET READY!",
                style = MaterialTheme.typography.titleLarge,
                color = GoldCoin
            )
            Text(
                text = "00:0$secondsLeft",
                fontFamily = RobotoSlabFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 68.sp,
                color = CreamText,
                modifier = Modifier.scale(scale)
            )
            Text(
                text = "Tap numbers on your cards as they are drawn!",
                style = MaterialTheme.typography.bodyMedium,
                color = CreamText.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun RoundHintBanner(bingosWon: Int) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.1f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = GoldCoin
            )
            Text(
                text = "Tap drawn numbers to daub them. Complete a row, column, diagonal, or 4 corners to score a Bingo (+50 coins)!",
                style = MaterialTheme.typography.bodyMedium,
                color = CreamText
            )
        }
    }
}
