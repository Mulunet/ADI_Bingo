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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.data.model.GameMode
import com.example.ui.components.BingoCardView
import com.example.ui.components.BlowerAndTubeView
import com.example.ui.components.CallSheetDialog
import com.example.ui.components.WinPatternsPreview
import com.example.ui.components.WinningDialog
import com.example.ui.i18n.LocalAppStrings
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
    val autoDaub by viewModel.preferences.autoDaubEnabled.collectAsStateWithLifecycle()
    val soundEnabled by viewModel.preferences.soundEnabled.collectAsStateWithLifecycle()
    val hapticsEnabled by viewModel.preferences.hapticsEnabled.collectAsStateWithLifecycle()
    val gridColumns by viewModel.preferences.cardGridColumns.collectAsStateWithLifecycle()

    val strings = LocalAppStrings.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showCallSheet by remember { mutableStateOf(false) }

    BackHandler {
        if (state.mode == GameMode.MULTIPLAYER) {
            onReturnToLobby()
        } else {
            viewModel.endRoundEarly()
        }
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = strings.appTitle,
                                    fontFamily = RobotoSlabFontFamily,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CreamText
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = when (state.mode) {
                                        GameMode.FAST_BINGO -> GoldCoin
                                        GameMode.MULTIPLAYER -> Color(0xFF008ED6)
                                        GameMode.CLASSIC_SOLO -> Color.White.copy(alpha = 0.16f)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        if (state.mode == GameMode.FAST_BINGO) {
                                            Icon(
                                                imageVector = Icons.Filled.Bolt,
                                                contentDescription = null,
                                                tint = DeepRoyalViolet,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        } else if (state.mode == GameMode.MULTIPLAYER) {
                                            Icon(
                                                imageVector = Icons.Filled.Groups,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                        Text(
                                            text = when (state.mode) {
                                                GameMode.FAST_BINGO -> strings.fastBingoBadge
                                                GameMode.MULTIPLAYER -> "${strings.multiplayerBadge} • ${state.roomCode}"
                                                GameMode.CLASSIC_SOLO -> strings.classicBadge
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (state.mode == GameMode.FAST_BINGO) DeepRoyalViolet else Color.White
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${state.player?.name.orEmpty()} • ${strings.roundBingosLabel}: ${state.bingosWon}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CreamText.copy(alpha = 0.8f)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (state.mode == GameMode.MULTIPLAYER && state.room != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = GoldCoin
                                ) {
                                    Text(
                                        text = "${strings.potLabel}: ${state.room?.potAmount ?: 0}",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DeepRoyalViolet,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BingoAmber
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MonetizationOn,
                                        contentDescription = strings.balanceLabel,
                                        tint = GoldCoin,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${state.player?.balance ?: 0}",
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }

                            if (state.phase == GamePhase.PLAYING && state.mode != GameMode.MULTIPLAYER) {
                                TextButton(
                                    onClick = viewModel::endRoundEarly,
                                    modifier = Modifier.testTag("finish_round_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Flag,
                                        contentDescription = strings.finishRound,
                                        tint = CreamText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(strings.finishRound, color = CreamText)
                                }
                            }
                        }
                    }

                    // HUD Control Bar: 1|2|3 Columns, Auto-Daub, Sound, Haptics, 1-75 Call Sheet
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1 / 2 / 3 Column Selector
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "${strings.columnsLabel}:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CreamText.copy(alpha = 0.8f),
                                    modifier = Modifier.padding(end = 2.dp)
                                )
                                listOf(1, 2, 3).forEach { cols ->
                                    val selected = gridColumns == cols
                                    Surface(
                                        onClick = { viewModel.setGridColumns(cols) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) GoldCoin else Color.Transparent,
                                        modifier = Modifier
                                            .size(width = 30.dp, height = 28.dp)
                                            .testTag("grid_cols_$cols")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "$cols",
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) DeepRoyalViolet else CreamText
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        FilterChip(
                            selected = autoDaub,
                            onClick = viewModel::toggleAutoDaub,
                            label = { Text(strings.autoDaub, style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = strings.autoDaub,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.White.copy(alpha = 0.1f),
                                labelColor = CreamText,
                                iconColor = CreamText,
                                selectedContainerColor = GoldCoin,
                                selectedLabelColor = DeepRoyalViolet,
                                selectedLeadingIconColor = DeepRoyalViolet
                            ),
                            modifier = Modifier.testTag("toggle_auto_daub")
                        )

                        FilterChip(
                            selected = showCallSheet,
                            onClick = { showCallSheet = true },
                            label = { Text(strings.callSheet, style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.GridView,
                                    contentDescription = strings.callSheet,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.White.copy(alpha = 0.1f),
                                labelColor = CreamText,
                                iconColor = GoldCoin
                            ),
                            modifier = Modifier.testTag("toggle_call_sheet")
                        )

                        IconButton(
                            onClick = viewModel::toggleSound,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("toggle_sound")
                        ) {
                            Icon(
                                imageVector = if (soundEnabled) {
                                    Icons.AutoMirrored.Filled.VolumeUp
                                } else {
                                    Icons.AutoMirrored.Filled.VolumeOff
                                },
                                contentDescription = strings.sound,
                                tint = if (soundEnabled) GoldCoin else CreamText.copy(alpha = 0.45f)
                            )
                        }

                        IconButton(
                            onClick = viewModel::toggleHaptics,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("toggle_haptics")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Vibration,
                                contentDescription = strings.haptics,
                                tint = if (hapticsEnabled) GoldCoin else CreamText.copy(alpha = 0.45f)
                            )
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
            val isCompactCard = gridColumns >= 3

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 720.dp

                if (isWideScreen) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(gridColumns),
                            contentPadding = PaddingValues(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .weight(1.45f)
                                .fillMaxHeight()
                        ) {
                            items(state.cards, key = { it.id }) { card ->
                                BingoCardView(
                                    card = card,
                                    drawnNumbers = state.drawnNumberSet,
                                    isCompact = isCompactCard,
                                    onCellClick = { col, row -> viewModel.onCellTapped(card.id, col, row) }
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BlowerAndTubeView(
                                visibleTubeBalls = state.visibleTubeBalls,
                                totalDrawnCount = state.drawnBalls.size,
                                maxTurns = state.maxTurns,
                                isActive = state.phase == GamePhase.PLAYING
                            )
                            WinPatternsPreview()
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BlowerAndTubeView(
                            visibleTubeBalls = state.visibleTubeBalls,
                            totalDrawnCount = state.drawnBalls.size,
                            maxTurns = state.maxTurns,
                            isActive = state.phase == GamePhase.PLAYING
                        )

                        WinPatternsPreview()

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(gridColumns),
                            contentPadding = PaddingValues(bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(if (isCompactCard) 5.dp else 8.dp),
                            verticalArrangement = Arrangement.spacedBy(if (isCompactCard) 6.dp else 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            items(state.cards, key = { it.id }) { card ->
                                BingoCardView(
                                    card = card,
                                    drawnNumbers = state.drawnNumberSet,
                                    isCompact = isCompactCard,
                                    onCellClick = { col, row -> viewModel.onCellTapped(card.id, col, row) }
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = state.phase == GamePhase.COUNTDOWN,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                CountdownOverlay(secondsLeft = state.countdownSeconds)
            }
        }
    }

    if (showCallSheet) {
        CallSheetDialog(
            drawnNumbers = state.drawnNumberSet,
            onDismiss = { showCallSheet = false }
        )
    }

    if (state.showWinningDialog) {
        WinningDialog(
            mode = state.mode,
            bingosWon = state.bingosWon,
            prizeAmount = state.prizeAmount,
            winnerName = state.winnerName,
            winningPattern = state.winningPattern,
            didLocalUserWin = state.winnerId == viewModel.currentUserId,
            potAmount = state.room?.potAmount?.toInt() ?: state.prizeAmount,
            onDismiss = { viewModel.dismissWinningDialog(onReturnToLobby) }
        )
    }
}

@Composable
private fun CountdownOverlay(secondsLeft: Int) {
    val strings = LocalAppStrings.current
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
                text = strings.getReady,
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
                text = strings.getReadySubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = CreamText.copy(alpha = 0.85f)
            )
        }
    }
}
