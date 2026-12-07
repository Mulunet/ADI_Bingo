package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.SentimentDissatisfied
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.model.GameConfig
import com.example.data.model.GameMode
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BingoAmber
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.RobotoSlabFontFamily
import com.example.ui.theme.RoyalPurple

@Composable
fun WinningDialog(
    mode: GameMode,
    bingosWon: Int,
    prizeAmount: Int,
    winnerName: String? = null,
    winningPattern: String? = null,
    didLocalUserWin: Boolean = false,
    potAmount: Int = 0,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isCelebration = if (mode == GameMode.MULTIPLAYER) didLocalUserWin else bingosWon > 0

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("winning_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isCelebration) {
                    Image(
                        painter = painterResource(id = R.drawable.img_winner_celebration_1796658749891),
                        contentDescription = strings.bingoAchieved,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(132.dp)
                            .clip(RoundedCornerShape(20.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(RoyalPurple.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SentimentDissatisfied,
                            contentDescription = strings.noBingoTitle,
                            tint = RoyalPurple,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                val headline = if (mode == GameMode.MULTIPLAYER) {
                    if (winnerName.isNullOrBlank()) strings.noBingoTitle
                    else strings.multiplayerWinnerTitle
                } else {
                    when {
                        bingosWon == 0 -> strings.noBingoTitle
                        bingosWon == 1 -> strings.oneBingoTitle
                        bingosWon == 2 -> strings.twoBingoTitle
                        else -> "$bingosWon ${strings.multiBingoTitle}"
                    }
                }

                Text(
                    text = headline,
                    fontFamily = RobotoSlabFontFamily,
                    style = MaterialTheme.typography.headlineSmall,
                    color = DeepRoyalViolet,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BingoAmber.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MonetizationOn,
                            contentDescription = strings.potLabel,
                            tint = GoldCoin,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        val amountText = if (mode == GameMode.MULTIPLAYER) {
                            "${strings.potLabel}: $potAmount ${strings.coinsUnit}"
                        } else {
                            "$bingosWon × ${GameConfig.PRIZE_PER_BINGO} = $prizeAmount ${strings.coinsUnit}"
                        }
                        Text(
                            text = amountText,
                            fontFamily = RobotoSlabFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = BingoAmber
                        )
                    }
                }

                val bodyText = if (mode == GameMode.MULTIPLAYER) {
                    when {
                        winnerName.isNullOrBlank() -> strings.roundEndedNoWinner
                        didLocalUserWin -> "${strings.multiplayerYouWon} (${winningPattern.orEmpty()})"
                        else -> "$winnerName ${strings.multiplayerOtherWon} (${winningPattern.orEmpty()})"
                    }
                } else {
                    if (bingosWon > 0) strings.winnerAddedToBalance else strings.noBingoHint
                }

                Text(
                    text = bodyText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("winning_dialog_ok_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple)
                ) {
                    Text(
                        text = strings.ok,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }
    }
}
