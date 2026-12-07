package com.example.ui.screens

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.BingoColumn
import com.example.data.model.GameConfig
import com.example.ui.theme.BingoAmber
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.RobotoSlabFontFamily
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.VibrantPurple
import com.example.ui.theme.WarmWheat
import com.example.ui.viewmodel.LobbyViewModel

@Composable
fun LobbyScreen(
    viewModel: LobbyViewModel,
    onStartGame: (Int) -> Unit,
    onLoggedOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val player = state.player

    val animatedBalance by animateIntAsState(
        targetValue = player?.balance ?: 0,
        animationSpec = tween(durationMillis = 650),
        label = "bangup_balance"
    )

    Scaffold(
        containerColor = DeepRoyalViolet,
        topBar = {
            Surface(
                color = DeepRoyalViolet,
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.welcome_title),
                                fontFamily = RobotoSlabFontFamily,
                                style = MaterialTheme.typography.headlineSmall,
                                color = CreamText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = player?.let { "${it.name} • ${it.email}" } ?: "Loading profile...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CreamText.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Wins pill
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.EmojiEvents,
                                        contentDescription = "Total wins",
                                        tint = WarmWheat,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${player?.wins ?: 0}",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CreamText,
                                        modifier = Modifier.testTag("lobby_wins_text")
                                    )
                                }
                            }

                            // Animated Balance pill
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = BingoAmber
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MonetizationOn,
                                        contentDescription = "Coin balance",
                                        tint = GoldCoin,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "$animatedBalance",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        modifier = Modifier.testTag("lobby_balance_text")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = DeepRoyalViolet,
                tonalElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.logout(onLoggedOut) },
                        border = BorderStroke(1.dp, CreamText.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("lobby_logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Logout",
                            tint = CreamText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.logout),
                            color = CreamText,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Button(
                        onClick = { viewModel.startGame(onStartGame) },
                        colors = ButtonDefaults.buttonColors(containerColor = BingoAmber),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("lobby_start_game_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Start Game",
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "PLAY ${state.selectedCardCount} CARD${if (state.selectedCardCount > 1) "S" else ""} (${state.totalCost} COINS)",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(VibrantPurple, RoyalPurple, DeepRoyalViolet)
                    )
                )
                .padding(innerPadding)
        ) {
            val columns = if (maxWidth >= 600.dp) 4 else 2

            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.marketplace_title),
                        fontFamily = RobotoSlabFontFamily,
                        style = MaterialTheme.typography.titleLarge,
                        color = CreamText
                    )
                    Text(
                        text = stringResource(R.string.card_price_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CreamText.copy(alpha = 0.8f)
                    )
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items((1..GameConfig.MAX_CARDS).toList()) { count ->
                        MarketCardPackItem(
                            cardCount = count,
                            price = count * GameConfig.CARD_PRICE,
                            isSelected = state.selectedCardCount == count,
                            onSelect = { viewModel.selectCardCount(count) }
                        )
                    }
                }
            }
        }
    }

    if (state.showInsufficientBalanceDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissInsufficientBalanceDialog,
            title = { Text(stringResource(R.string.not_enough_balance_title)) },
            text = { Text(stringResource(R.string.not_enough_balance_msg)) },
            confirmButton = {
                TextButton(
                    onClick = viewModel::dismissInsufficientBalanceDialog,
                    modifier = Modifier.testTag("insufficient_balance_ok_button")
                ) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
private fun MarketCardPackItem(
    cardCount: Int,
    price: Int,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) Color(0xFF555CE1) else Color.White.copy(alpha = 0.14f),
        border = BorderStroke(
            width = if (isSelected) 2.5.dp else 1.dp,
            color = if (isSelected) GoldCoin else Color.White.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onSelect)
            .testTag("market_pack_$cardCount")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$cardCount ${if (cardCount == 1) "Card" else "Cards"}",
                    fontFamily = RobotoSlabFontFamily,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                RadioButton(
                    selected = isSelected,
                    onClick = onSelect,
                    colors = RadioButtonDefaults.colors(
                        selectedColor = GoldCoin,
                        unselectedColor = Color.White.copy(alpha = 0.7f)
                    )
                )
            }

            // Stacked mini Bingo card illustration
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp),
                contentAlignment = Alignment.Center
            ) {
                FannedCardStackCanvas(
                    count = cardCount,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) GoldCoin else BingoAmber
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MonetizationOn,
                            contentDescription = "Price",
                            tint = if (isSelected) DeepRoyalViolet else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$price",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) DeepRoyalViolet else Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FannedCardStackCanvas(
    count: Int,
    modifier: Modifier = Modifier
) {
    val headerColors = BingoColumn.entries.map { it.color }
    Canvas(modifier = modifier) {
        val cardW = size.height * 0.66f
        val cardH = size.height * 0.86f
        val visibleLayers = count.coerceIn(1, 8)
        val spreadAngle = if (visibleLayers == 1) 0f else 34f / (visibleLayers - 1)
        val startAngle = if (visibleLayers == 1) 0f else -17f

        for (i in 0 until visibleLayers) {
            val angle = startAngle + i * spreadAngle
            val xShift = (i - (visibleLayers - 1) / 2f) * 6.dp.toPx()
            val topLeft = Offset(
                x = (size.width - cardW) / 2f + xShift,
                y = (size.height - cardH) / 2f
            )
            rotate(degrees = angle, pivot = Offset(size.width / 2f, size.height * 0.9f)) {
                drawRoundRect(
                    color = WarmWheat,
                    topLeft = topLeft,
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = topLeft,
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                )
                val bandColor = headerColors[i % headerColors.size]
                drawRoundRect(
                    color = bandColor,
                    topLeft = Offset(topLeft.x + 2.dp.toPx(), topLeft.y + 2.dp.toPx()),
                    size = Size(cardW - 4.dp.toPx(), cardH * 0.22f),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
        }
    }
}
