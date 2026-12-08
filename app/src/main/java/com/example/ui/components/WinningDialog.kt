package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SentimentDissatisfied
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.model.BingoCard
import com.example.data.model.BingoGameType
import com.example.data.model.CycleWinnerEntry
import com.example.data.model.GameConfig
import com.example.data.model.GameMode
import com.example.domain.WinningPatterns
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.RobotoSlabFontFamily

@Composable
fun WinningDialog(
    mode: GameMode,
    bingosWon: Int,
    prizeAmount: Int,
    stakePerCard: Int = GameConfig.MIN_CARD_PRICE,
    winnerName: String? = null,
    winningPattern: String? = null,
    winningCard: BingoCard? = null,
    gameType: BingoGameType = BingoGameType.ONE_LINE,
    isPerfectBingo: Boolean = false,
    didLocalUserWin: Boolean = false,
    potAmount: Int = 0,
    fastGameId: String = "",
    spotlightWinners: List<CycleWinnerEntry> = emptyList(),
    spotlightSecondsLeft: Int = 0,
    autoLoopPaused: Boolean = false,
    onToggleAutoLoopPause: (() -> Unit)? = null,
    onPlayNextNow: (() -> Unit)? = null,
    onPlayAgain: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val primarySpotlight = spotlightWinners.firstOrNull()
    val effectiveWinningCard = primarySpotlight?.cardSnapshot ?: winningCard
    val isFastSpotlight = mode == GameMode.FAST_BINGO && spotlightWinners.isNotEmpty()
    val isCelebration = when (mode) {
        GameMode.MULTIPLAYER -> didLocalUserWin
        GameMode.FAST_BINGO -> isFastSpotlight || bingosWon > 0
        GameMode.CLASSIC_SOLO -> bingosWon > 0
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF151936),
            border = BorderStroke(
                width = if (isCelebration) 1.5.dp else 1.dp,
                color = if (isCelebration) GoldCoin.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.16f)
            ),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 660.dp)
                .testTag("winning_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isCelebration && effectiveWinningCard != null) {
                    Surface(
                        shape = CircleShape,
                        color = GoldCoin.copy(alpha = 0.2f),
                        border = BorderStroke(1.5.dp, GoldCoin),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = strings.bingoAchieved,
                                tint = GoldCoin,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                } else if (isCelebration) {
                    Image(
                        painter = painterResource(id = R.drawable.img_winner_celebration_1796658749891),
                        contentDescription = strings.bingoAchieved,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(112.dp)
                            .clip(RoundedCornerShape(20.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SentimentDissatisfied,
                            contentDescription = strings.noBingoTitle,
                            tint = GoldCoin,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                if (isCelebration && isPerfectBingo) {
                    Surface(
                        shape = CircleShape,
                        color = GoldCoin
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = DeepRoyalViolet,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = strings.perfectBingoBadge,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = DeepRoyalViolet
                            )
                        }
                    }
                }

                val headline = when (mode) {
                    GameMode.MULTIPLAYER -> {
                        if (winnerName.isNullOrBlank()) strings.noBingoTitle
                        else strings.multiplayerWinnerTitle
                    }
                    GameMode.FAST_BINGO -> {
                        when {
                            didLocalUserWin -> strings.oneBingoTitle
                            isFastSpotlight -> strings.multiplayerWinnerTitle
                            else -> strings.noBingoTitle
                        }
                    }
                    GameMode.CLASSIC_SOLO -> {
                        when {
                            bingosWon == 0 -> strings.noBingoTitle
                            bingosWon == 1 -> strings.oneBingoTitle
                            bingosWon == 2 -> strings.twoBingoTitle
                            else -> "$bingosWon ${strings.multiBingoTitle}"
                        }
                    }
                }

                Text(
                    text = headline,
                    fontFamily = RobotoSlabFontFamily,
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (isCelebration) GoldCoin else CreamText,
                    textAlign = TextAlign.Center
                )

                if (mode == GameMode.FAST_BINGO && fastGameId.isNotBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.08f)
                    ) {
                        Text(
                            text = "${strings.gameIdLabel} #$fastGameId • ${strings.prizePool80Label}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF8AA8FF),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MonetizationOn,
                            contentDescription = strings.potLabel,
                            tint = GoldCoin,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        val perBingoPrize = stakePerCard * 10
                        val amountText = when (mode) {
                            GameMode.MULTIPLAYER -> "${strings.potLabel}: $potAmount ${strings.etbUnit}"
                            GameMode.FAST_BINGO -> "${strings.potLabel}: $potAmount ${strings.etbUnit}"
                            GameMode.CLASSIC_SOLO -> "$bingosWon × $perBingoPrize = $prizeAmount ${strings.etbUnit}"
                        }
                        Text(
                            text = amountText,
                            fontFamily = RobotoSlabFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isCelebration) Color(0xFF2FE6B6) else CreamText
                        )
                    }
                }

                if (isFastSpotlight) {
                    val badgeLabel = buildString {
                        append(primarySpotlight?.winnerLabel.orEmpty())
                        if (primarySpotlight != null) {
                            append(" • #${primarySpotlight.cardId}")
                            append(" (${primarySpotlight.winningPattern})")
                        }
                    }
                    if (badgeLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (didLocalUserWin) Color(0xFF103E3A) else Color(0xFF22284A),
                            border = BorderStroke(
                                1.dp,
                                if (didLocalUserWin) Color(0xFF2FE6B6) else Color(0xFF8AA8FF).copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = badgeLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (didLocalUserWin) Color(0xFF2FE6B6) else CreamText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (spotlightWinners.size > 1) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.05f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                spotlightWinners.forEach { entry ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${entry.winnerLabel} • #${entry.cardId} (${entry.winningPattern})",
                                            fontSize = 11.sp,
                                            color = if (entry.isLocalPlayer) GoldCoin else CreamText.copy(alpha = 0.85f),
                                            fontWeight = if (entry.isLocalPlayer) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${entry.prizeAmount} ${strings.etbUnit}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF2FE6B6)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 5x5 Winning Pattern Mini-Grid Showcase
                if (isCelebration && effectiveWinningCard != null) {
                    WinningCardShowcase(
                        card = effectiveWinningCard,
                        gameType = gameType,
                        cardLabel = "${strings.winningCardLabel} #${effectiveWinningCard.id}"
                    )
                }

                val bodyText = when (mode) {
                    GameMode.MULTIPLAYER -> when {
                        winnerName.isNullOrBlank() -> strings.roundEndedNoWinner
                        didLocalUserWin -> "${strings.multiplayerYouWon} (${winningPattern.orEmpty()})"
                        else -> "$winnerName ${strings.multiplayerOtherWon} (${winningPattern.orEmpty()})"
                    }
                    GameMode.FAST_BINGO -> when {
                        didLocalUserWin -> strings.winnerAddedToBalance
                        isFastSpotlight -> "${primarySpotlight?.winnerLabel.orEmpty()} ${strings.multiplayerOtherWon} (${primarySpotlight?.winningPattern.orEmpty()})"
                        else -> strings.noBingoHint
                    }
                    GameMode.CLASSIC_SOLO -> if (bingosWon > 0) strings.winnerAddedToBalance else strings.noBingoHint
                }

                Text(
                    text = bodyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = CreamText.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )

                // Fast Bingo 6s Auto-Loop Countdown Bar + Pause / Play Now Controls
                if (mode == GameMode.FAST_BINGO && onPlayNextNow != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${strings.nextRoundInLabel}: ${spotlightSecondsLeft}s",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldCoin,
                                modifier = Modifier.testTag("spotlight_countdown_text")
                            )
                            if (onToggleAutoLoopPause != null) {
                                Surface(
                                    onClick = onToggleAutoLoopPause,
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (autoLoopPaused) GoldCoin else Color.White.copy(alpha = 0.12f),
                                    modifier = Modifier.testTag("spotlight_pause_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (autoLoopPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                            contentDescription = strings.pauseAutoLoopLabel,
                                            tint = if (autoLoopPaused) DeepRoyalViolet else CreamText,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = strings.pauseAutoLoopLabel,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (autoLoopPaused) DeepRoyalViolet else CreamText
                                        )
                                    }
                                }
                            }
                        }
                        val progress = (spotlightSecondsLeft.toFloat() / GameConfig.WINNER_SPOTLIGHT_SECONDS.toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { progress },
                            color = Color(0xFF2FE6B6),
                            trackColor = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (mode == GameMode.FAST_BINGO && onPlayNextNow != null) {
                        OutlinedButton(
                            onClick = onDismiss,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("winning_dialog_ok_button")
                        ) {
                            Text(
                                text = strings.backToLobby,
                                color = CreamText,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = onPlayNextNow,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldCoin),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("spotlight_play_now_button")
                        ) {
                            Text(
                                text = strings.playNowLabel,
                                color = DeepRoyalViolet,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else if (onPlayAgain != null) {
                        OutlinedButton(
                            onClick = onDismiss,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("winning_dialog_ok_button")
                        ) {
                            Text(
                                text = strings.backToLobby,
                                color = CreamText,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = onPlayAgain,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldCoin),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("winning_dialog_play_again_button")
                        ) {
                            Text(
                                text = strings.playAgainAction,
                                color = DeepRoyalViolet,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("winning_dialog_ok_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldCoin),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = strings.ok,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = DeepRoyalViolet
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WinningCardShowcase(
    card: BingoCard,
    gameType: BingoGameType,
    cardLabel: String
) {
    val winningCoords = remember(card, gameType) {
        val confirmed = card.cells
            .filter { it.isDrawnConfirmed && !it.isFreeSpot }
            .map { it.coordinateId }
            .toSet()
        WinningPatterns.winningCoordinatesFor(confirmed, gameType)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0E1324),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("winning_card_showcase")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = cardLabel,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = CreamText.copy(alpha = 0.8f)
            )
            Column(
                modifier = Modifier.fillMaxWidth(0.78f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (row in 0 until 5) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (col in 0 until 5) {
                            val cell = card.cells[row * 5 + col]
                            val isWinningCell = cell.isFreeSpot || cell.coordinateId in winningCoords
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        when {
                                            isWinningCell -> GoldCoin
                                            cell.isDrawnConfirmed -> Color(0xFF283258)
                                            else -> Color(0xFF1A203A)
                                        }
                                    )
                                    .border(
                                        width = if (isWinningCell) 1.dp else 0.dp,
                                        color = if (isWinningCell) Color.White else Color.Transparent,
                                        shape = RoundedCornerShape(6.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (cell.isFreeSpot) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = DeepRoyalViolet,
                                        modifier = Modifier.size(13.dp)
                                    )
                                } else {
                                    Text(
                                        text = cell.number?.toString().orEmpty(),
                                        fontSize = 11.sp,
                                        fontWeight = if (isWinningCell) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (isWinningCell) DeepRoyalViolet else Color.White.copy(alpha = 0.72f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
