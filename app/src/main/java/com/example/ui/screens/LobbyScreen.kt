package com.example.ui.screens

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BingoApplication
import com.example.data.model.BingoColumn
import com.example.data.model.BingoGameType
import com.example.data.model.BingoRoom
import com.example.data.model.GameConfig
import com.example.data.model.GameMode
import com.example.data.model.RoundRecord
import com.example.data.model.WalletTxType
import com.example.ui.components.CardPickerDialog
import com.example.ui.components.DarkSkeletonView
import com.example.ui.components.GameRulesDialog
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.RightSideAccountDrawer
import com.example.ui.components.WinPatternsPreview
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BingoAmber
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.RobotoSlabFontFamily
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VibrantPurple
import com.example.ui.theme.WarmWheat
import com.example.ui.viewmodel.LobbyDataState
import com.example.ui.viewmodel.LobbyViewModel

@Composable
fun LobbyScreen(
    viewModel: LobbyViewModel,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onOpenWallet: (WalletTxType) -> Unit,
    onStartSoloGame: (GameMode, BingoGameType, Int, Int, String) -> Unit,
    onEnterRoomStaging: (roomCode: String, cardCount: Int) -> Unit,
    onOpenBackOffice: () -> Unit
) {
    val dataState by viewModel.dataState.collectAsStateWithLifecycle()
    val actionState by viewModel.actionState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val app = remember(context) { context.applicationContext as? BingoApplication }
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = LocalAppStrings.current
    var showSideDrawer by remember { mutableStateOf(false) }

    val soundEnabled = if (app != null) {
        app.preferences.soundEnabled.collectAsStateWithLifecycle().value
    } else {
        true
    }
    val hapticsEnabled = if (app != null) {
        app.preferences.hapticsEnabled.collectAsStateWithLifecycle().value
    } else {
        true
    }

    val successState = dataState as? LobbyDataState.Success
    val profile = successState?.profile

    val animatedBalance by animateIntAsState(
        targetValue = (profile?.balance ?: 0L).toInt(),
        animationSpec = tween(durationMillis = 600),
        label = "bangup_balance"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = DeepRoyalViolet,
            topBar = {
                Surface(color = DeepRoyalViolet, shadowElevation = 6.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.appTitle,
                                fontFamily = RobotoSlabFontFamily,
                                style = MaterialTheme.typography.headlineSmall,
                                color = CreamText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = profile?.let {
                                    val contact = it.email ?: it.phone.orEmpty()
                                    if (contact.isNotBlank()) "${it.name} • $contact" else it.name
                                } ?: "...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CreamText.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = viewModel::openRulesDialog,
                                border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.6f)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(34.dp)
                                    .testTag("lobby_rules_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = strings.rulesButton,
                                    tint = GoldCoin,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = strings.rulesButton,
                                    color = GoldCoin,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            LanguageToggleChip(
                                currentLanguage = currentLanguage,
                                onSelectLanguage = onSelectLanguage
                            )
                            if (successState?.isAdmin == true) {
                                IconButton(
                                    onClick = onOpenBackOffice,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("open_back_office_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AdminPanelSettings,
                                        contentDescription = strings.backOfficeAdmin,
                                        tint = GoldCoin
                                    )
                                }
                            }
                            Surface(
                                onClick = { showSideDrawer = true },
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("open_side_drawer")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Menu,
                                        contentDescription = strings.accountLabel,
                                        tint = CreamText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = strings.winsLabel,
                                    tint = WarmWheat,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${profile?.wins ?: 0} ${strings.winsLabel}",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CreamText,
                                    modifier = Modifier.testTag("lobby_wins_text")
                                )
                            }
                        }

                        Surface(
                            onClick = { onOpenWallet(WalletTxType.DEPOSIT) },
                            shape = RoundedCornerShape(14.dp),
                            color = BingoAmber,
                            modifier = Modifier.testTag("lobby_balance_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MonetizationOn,
                                    contentDescription = strings.balanceLabel,
                                    tint = GoldCoin,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "$animatedBalance ${strings.coinsUnit}",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    modifier = Modifier.testTag("lobby_balance_text")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        OutlinedButton(
                            onClick = { viewModel.signOut(credentialManager) },
                            border = BorderStroke(1.dp, CreamText.copy(alpha = 0.45f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(38.dp)
                                .testTag("lobby_logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = strings.logout,
                                tint = CreamText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.logout, color = CreamText, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    // Quick Deposit & Withdraw Strip (Telebirr, CBE, CBE Birr, M-Pesa, Abyssinia)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onOpenWallet(WalletTxType.DEPOSIT) },
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("lobby_deposit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ArrowDownward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${strings.depositAction} (Telebirr / CBE)",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = { onOpenWallet(WalletTxType.WITHDRAW) },
                            border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.7f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(0.75f)
                                .height(40.dp)
                                .testTag("lobby_withdraw_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ArrowUpward,
                                contentDescription = null,
                                tint = GoldCoin,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.withdrawAction,
                                color = GoldCoin,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (actionState.selectedMode != GameMode.MULTIPLAYER) {
                Surface(color = DeepRoyalViolet, tonalElevation = 8.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val cost = actionState.selectedCardCount * actionState.selectedStake
                        if (actionState.selectedMode == GameMode.FAST_BINGO) {
                            OutlinedButton(
                                onClick = {
                                    onStartSoloGame(
                                        GameMode.FAST_BINGO,
                                        actionState.selectedGameType,
                                        actionState.selectedStake,
                                        0,
                                        ""
                                    )
                                },
                                enabled = !actionState.isSubmitting && profile != null,
                                border = BorderStroke(1.5.dp, Color(0xFF2FE6B6).copy(alpha = 0.8f)),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("lobby_watch_live_button")
                            ) {
                                Text(
                                    text = strings.watchLiveLabel,
                                    color = Color(0xFF2FE6B6),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Button(
                            onClick = { viewModel.startSoloRound(onStartSoloGame) },
                            enabled = !actionState.isSubmitting && profile != null,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (actionState.selectedMode == GameMode.FAST_BINGO) {
                                    GoldCoin
                                } else {
                                    BingoAmber
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("lobby_start_game_button")
                        ) {
                            val contentColor = if (actionState.selectedMode == GameMode.FAST_BINGO) {
                                DeepRoyalViolet
                            } else {
                                Color.White
                            }
                            Icon(
                                imageVector = if (actionState.selectedMode == GameMode.FAST_BINGO) {
                                    Icons.Filled.Bolt
                                } else {
                                    Icons.Filled.PlayArrow
                                },
                                contentDescription = null,
                                tint = contentColor
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            val modeAction = if (actionState.selectedMode == GameMode.FAST_BINGO) {
                                strings.playFastBingo
                            } else {
                                strings.playClassicSolo
                            }
                            val label = "$modeAction (${actionState.selectedGameType.shortCode}) • $cost ${strings.etbUnit}"
                            Text(
                                text = label,
                                color = contentColor,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
        ) {
            when (val currentData = dataState) {
                LobbyDataState.Loading -> {
                    DarkSkeletonView()
                }

                is LobbyDataState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strings.errorTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = currentData.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                is LobbyDataState.Success -> {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Mode Switcher
                        item {
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                val modes = listOf(
                                    GameMode.MULTIPLAYER to strings.modeMultiplayer,
                                    GameMode.FAST_BINGO to strings.modeFastBingo,
                                    GameMode.CLASSIC_SOLO to strings.modeClassicSolo
                                )
                                modes.forEachIndexed { index, (mode, label) ->
                                    SegmentedButton(
                                        selected = actionState.selectedMode == mode,
                                        onClick = { viewModel.selectMode(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                                        modifier = Modifier.testTag("mode_tab_${mode.name.lowercase()}")
                                    ) {
                                        Text(
                                            text = label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }

                        // Mode Info Card
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White.copy(alpha = 0.11f),
                                border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = when (actionState.selectedMode) {
                                            GameMode.MULTIPLAYER -> Icons.Filled.Groups
                                            GameMode.FAST_BINGO -> Icons.Filled.Bolt
                                            GameMode.CLASSIC_SOLO -> Icons.Filled.Star
                                        },
                                        contentDescription = null,
                                        tint = GoldCoin,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = when (actionState.selectedMode) {
                                                GameMode.MULTIPLAYER -> strings.modeMultiplayer
                                                GameMode.FAST_BINGO -> strings.modeFastBingo
                                                GameMode.CLASSIC_SOLO -> strings.modeClassicSolo
                                            },
                                            fontFamily = RobotoSlabFontFamily,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = GoldCoin
                                        )
                                        Text(
                                            text = when (actionState.selectedMode) {
                                                GameMode.MULTIPLAYER -> strings.modeMultiSubtitle
                                                GameMode.FAST_BINGO -> strings.modeFastSubtitle
                                                GameMode.CLASSIC_SOLO -> strings.modeClassicSubtitle
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = CreamText.copy(alpha = 0.9f)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = GoldCoin.copy(alpha = 0.16f),
                                            border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.4f))
                                        ) {
                                            Text(
                                                text = strings.houseSplitRule,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GoldCoin,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Winning Pattern / Game Type Selector (Half House, Full House, 1-Line, 2-Lines, Big O, etc.)
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = strings.gameTypeLabel,
                                    fontFamily = RobotoSlabFontFamily,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CreamText
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(BingoGameType.entries) { gt ->
                                        val isSelected = actionState.selectedGameType == gt
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isSelected) gt.accentColor else Color.White.copy(alpha = 0.12f),
                                            border = BorderStroke(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) GoldCoin else Color.White.copy(alpha = 0.25f)
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { viewModel.selectGameType(gt) }
                                                .testTag("game_type_chip_${gt.wireValue.lowercase()}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = strings.gameTypeName(gt),
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = Color.White,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = gt.shortCode,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isSelected) GoldCoin else CreamText.copy(alpha = 0.72f)
                                                )
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = actionState.selectedGameType.accentColor.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, actionState.selectedGameType.accentColor.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        WinPatternsPreview(gameType = actionState.selectedGameType, compact = true)
                                        Text(
                                            text = strings.gameTypeRule(actionState.selectedGameType),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CreamText.copy(alpha = 0.92f),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        // Stake Tier Selector (Minimum 10 ETB per game)
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.stakePerCardLabel,
                                        fontFamily = RobotoSlabFontFamily,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CreamText
                                    )
                                    Text(
                                        text = strings.minStakeNote,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = GoldCoin
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GameConfig.STAKE_TIERS.forEach { stake ->
                                        val selected = actionState.selectedStake == stake
                                        Surface(
                                            onClick = { viewModel.selectStake(stake) },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) GoldCoin else Color.White.copy(alpha = 0.12f),
                                            border = BorderStroke(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) GoldCoin else Color.White.copy(alpha = 0.25f)
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .testTag("stake_tier_$stake")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "$stake ${strings.etbUnit}",
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (selected) DeepRoyalViolet else CreamText
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Card Pack Horizontal Selector (1..8) + Optional Lucky Card #1..#60 Picker
                        item {
                            val totalRoundCost = actionState.selectedCardCount * actionState.selectedStake
                            val hasEnoughBalance = (profile?.balance ?: 0L) >= totalRoundCost.toLong()
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.selectCardsTitle,
                                            fontFamily = RobotoSlabFontFamily,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = CreamText
                                        )
                                        Text(
                                            text = strings.cardPriceNote,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CreamText.copy(alpha = 0.78f)
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (hasEnoughBalance) {
                                                Color(0xFF103E3A)
                                            } else {
                                                Color(0xFF471620)
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                if (hasEnoughBalance) Color(0xFF2FE6B6).copy(alpha = 0.6f)
                                                else Color(0xFFFF6B6B).copy(alpha = 0.7f)
                                            )
                                        ) {
                                            Text(
                                                text = "$totalRoundCost ${strings.etbUnit}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (hasEnoughBalance) Color(0xFF2FE6B6) else Color(0xFFFF8A8A),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            )
                                        }
                                        Surface(
                                            onClick = viewModel::openCardPickerDialog,
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (actionState.pickedCardNumbers.isNotEmpty()) {
                                                GoldCoin
                                            } else {
                                                Color.White.copy(alpha = 0.14f)
                                            },
                                            border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.65f)),
                                            modifier = Modifier.testTag("open_lucky_card_picker")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.GridView,
                                                    contentDescription = strings.luckyCardPickerTitle,
                                                    tint = if (actionState.pickedCardNumbers.isNotEmpty()) DeepRoyalViolet else GoldCoin,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = if (actionState.pickedCardNumbers.isNotEmpty()) {
                                                        "${strings.pickCardsLabel} (${actionState.pickedCardNumbers.size})"
                                                    } else {
                                                        strings.pickCardsLabel
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (actionState.pickedCardNumbers.isNotEmpty()) DeepRoyalViolet else GoldCoin
                                                )
                                            }
                                        }
                                    }
                                }
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items((1..GameConfig.MAX_CARDS).toList()) { count ->
                                        CompactCardPackChip(
                                            cardCount = count,
                                            price = count * actionState.selectedStake,
                                            isSelected = actionState.selectedCardCount == count,
                                            cardLabel = if (count == 1) strings.cardSingular else strings.cardPlural,
                                            currencyUnit = strings.etbUnit,
                                            onSelect = { viewModel.selectCardCount(count) }
                                        )
                                    }
                                }
                                if (actionState.pickedCardNumbers.isNotEmpty()) {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        items(actionState.pickedCardNumbers) { pickedNum ->
                                            Surface(
                                                onClick = viewModel::openCardPickerDialog,
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0xFF103E3A),
                                                border = BorderStroke(1.dp, Color(0xFF2FE6B6).copy(alpha = 0.65f))
                                            ) {
                                                Text(
                                                    text = "#$pickedNum",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF2FE6B6),
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Multiplayer Lobby Section
                        if (actionState.selectedMode == GameMode.MULTIPLAYER) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color.White.copy(alpha = 0.12f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Button(
                                                onClick = viewModel::openCreateRoomDialog,
                                                enabled = !actionState.isSubmitting,
                                                colors = ButtonDefaults.buttonColors(containerColor = BingoAmber),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("create_room_button")
                                            ) {
                                                Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(strings.createRoom, color = Color.White)
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = actionState.roomCodeInput,
                                                onValueChange = viewModel::onRoomCodeInputChange,
                                                placeholder = {
                                                    Text(
                                                        strings.roomCodePlaceholder,
                                                        color = CreamText.copy(alpha = 0.5f)
                                                    )
                                                },
                                                singleLine = true,
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedTextColor = CreamText,
                                                    unfocusedTextColor = CreamText,
                                                    focusedBorderColor = GoldCoin,
                                                    unfocusedBorderColor = CreamText.copy(alpha = 0.45f)
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("join_room_code_input")
                                            )

                                            Button(
                                                onClick = {
                                                    viewModel.joinMultiplayerRoom(
                                                        roomCode = actionState.roomCodeInput,
                                                        expectedRoomStake = actionState.selectedStake.toLong(),
                                                        onJoined = onEnterRoomStaging
                                                    )
                                                },
                                                enabled = !actionState.isSubmitting && actionState.roomCodeInput.length == 6,
                                                colors = ButtonDefaults.buttonColors(containerColor = GoldCoin),
                                                modifier = Modifier
                                                    .height(52.dp)
                                                    .testTag("join_by_code_button")
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, tint = DeepRoyalViolet)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(strings.joinRoom, color = DeepRoyalViolet, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Text(
                                    text = strings.publicRoomsTitle,
                                    fontFamily = RobotoSlabFontFamily,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CreamText
                                )
                            }

                            if (currentData.publicRooms.isEmpty()) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.White.copy(alpha = 0.08f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(20.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Groups,
                                                contentDescription = null,
                                                tint = GoldCoin.copy(alpha = 0.8f),
                                                modifier = Modifier.size(32.dp)
                                            )
                                            Text(
                                                text = strings.noPublicRooms,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = CreamText.copy(alpha = 0.85f)
                                            )
                                            OutlinedButton(
                                                onClick = viewModel::openCreateRoomDialog,
                                                border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.75f)),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("empty_create_room_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Add,
                                                    contentDescription = null,
                                                    tint = GoldCoin,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = strings.createRoom,
                                                    color = GoldCoin,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                items(currentData.publicRooms, key = { it.roomCode }) { room ->
                                    PublicRoomCard(
                                        room = room,
                                        onJoin = {
                                            viewModel.joinMultiplayerRoom(
                                                roomCode = room.roomCode,
                                                expectedRoomStake = room.cardPrice,
                                                onJoined = onEnterRoomStaging
                                            )
                                        },
                                        enabled = !actionState.isSubmitting
                                    )
                                }
                            }
                        }

                        // Recent Match History Section
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = null,
                                    tint = GoldCoin,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = strings.recentRoundsTitle,
                                    fontFamily = RobotoSlabFontFamily,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CreamText
                                )
                            }
                        }

                        if (currentData.recentRounds.isEmpty()) {
                            item {
                                Text(
                                    text = strings.noRoundsYet,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CreamText.copy(alpha = 0.72f)
                                )
                            }
                        } else {
                            items(currentData.recentRounds.take(5), key = { it.id }) { round ->
                                RecentRoundCard(round = round)
                            }
                        }
                    }
                }
            }
        }
        }

        RightSideAccountDrawer(
            visible = showSideDrawer,
            profile = profile,
            recentRounds = successState?.recentRounds.orEmpty(),
            currentLanguage = currentLanguage,
            soundEnabled = soundEnabled,
            hapticsEnabled = hapticsEnabled,
            autoDaubEnabled = false,
            showAutoDaubToggle = false,
            showAdminOption = successState?.isAdmin == true,
            onDismiss = { showSideDrawer = false },
            onDeposit = { onOpenWallet(WalletTxType.DEPOSIT) },
            onWithdraw = { onOpenWallet(WalletTxType.WITHDRAW) },
            onTransactions = { onOpenWallet(WalletTxType.DEPOSIT) },
            onSelectLanguage = onSelectLanguage,
            onToggleSound = { app?.preferences?.setSoundEnabled(!soundEnabled) },
            onToggleHaptics = { app?.preferences?.setHapticsEnabled(!hapticsEnabled) },
            onToggleAutoDaub = {},
            onOpenRules = viewModel::openRulesDialog,
            onOpenBackOffice = onOpenBackOffice,
            onLogout = { viewModel.signOut(credentialManager) }
        )
    }

    if (actionState.showCreateRoomDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissCreateRoomDialog,
            title = { Text(strings.createRoom) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val totalCost = actionState.selectedCardCount * actionState.selectedStake
                    Text(
                        text = "${strings.gameTypeName(actionState.selectedGameType)} • ${actionState.selectedCardCount} ${if (actionState.selectedCardCount == 1) strings.cardSingular else strings.cardPlural} ($totalCost ${strings.etbUnit})"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(BingoGameType.entries) { gt ->
                            val selected = actionState.selectedGameType == gt
                            Surface(
                                onClick = { viewModel.selectGameType(gt) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) gt.accentColor else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = gt.shortCode,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GameConfig.STAKE_TIERS.forEach { stake ->
                            val selected = actionState.selectedStake == stake
                            Surface(
                                onClick = { viewModel.selectStake(stake) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) BingoAmber else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$stake ${strings.etbUnit}",
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.publicRoomSwitch, style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = actionState.createPublicRoom,
                            onCheckedChange = viewModel::setCreatePublicRoom,
                            modifier = Modifier.testTag("create_room_public_switch")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.createMultiplayerRoom(onEnterRoomStaging) },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                    modifier = Modifier.testTag("confirm_create_room_button")
                ) {
                    Text(strings.createRoom, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissCreateRoomDialog) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (actionState.showCardPickerDialog) {
        CardPickerDialog(
            selectedCardNumbers = actionState.pickedCardNumbers,
            stakePerCard = actionState.selectedStake,
            onToggleCardNumber = viewModel::togglePickedCardNumber,
            onClearSelection = viewModel::clearPickedCardNumbers,
            onDismiss = viewModel::dismissCardPickerDialog
        )
    }

    if (actionState.showRulesDialog) {
        GameRulesDialog(
            activeGameType = actionState.selectedGameType,
            currentLanguage = currentLanguage,
            onSelectLanguage = onSelectLanguage,
            onDismiss = viewModel::dismissRulesDialog
        )
    }

    if (actionState.showInsufficientBalanceDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissInsufficientBalanceDialog,
            title = { Text(strings.insufficientBalanceTitle) },
            text = { Text(strings.insufficientBalanceMsg) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.dismissInsufficientBalanceDialog()
                        onOpenWallet(WalletTxType.DEPOSIT)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                    modifier = Modifier.testTag("insufficient_balance_deposit_button")
                ) {
                    Text(strings.depositNow, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissInsufficientBalanceDialog,
                    modifier = Modifier.testTag("insufficient_balance_ok_button")
                ) {
                    Text(strings.ok)
                }
            }
        )
    }

    if (actionState.errorMessage != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissError,
            title = { Text(strings.errorTitle) },
            text = { Text(actionState.errorMessage.orEmpty()) },
            confirmButton = {
                TextButton(onClick = viewModel::dismissError) {
                    Text(strings.ok)
                }
            }
        )
    }
}

@Composable
private fun CompactCardPackChip(
    cardCount: Int,
    price: Int,
    isSelected: Boolean,
    cardLabel: String,
    currencyUnit: String,
    onSelect: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) Color(0xFF555CE1) else Color.White.copy(alpha = 0.14f),
        border = BorderStroke(
            width = if (isSelected) 2.5.dp else 1.dp,
            color = if (isSelected) GoldCoin else Color.White.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .width(106.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect)
            .testTag("market_pack_$cardCount")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FannedMiniCardsCanvas(
                count = cardCount,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            )
            Text(
                text = "$cardCount $cardLabel",
                fontFamily = RobotoSlabFontFamily,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 1
            )
            Surface(
                shape = CircleShape,
                color = if (isSelected) GoldCoin else BingoAmber
            ) {
                Text(
                    text = "$price $currencyUnit",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) DeepRoyalViolet else Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun FannedMiniCardsCanvas(count: Int, modifier: Modifier = Modifier) {
    val headerColors = BingoColumn.entries.map { it.color }
    Canvas(modifier = modifier) {
        val cardW = size.height * 0.68f
        val cardH = size.height * 0.88f
        val visibleLayers = count.coerceIn(1, 8)
        val spreadAngle = if (visibleLayers == 1) 0f else 32f / (visibleLayers - 1)
        val startAngle = if (visibleLayers == 1) 0f else -16f

        for (i in 0 until visibleLayers) {
            val angle = startAngle + i * spreadAngle
            val xShift = (i - (visibleLayers - 1) / 2f) * 3.5.dp.toPx()
            val topLeft = Offset((size.width - cardW) / 2f + xShift, (size.height - cardH) / 2f)
            rotate(degrees = angle, pivot = Offset(size.width / 2f, size.height * 0.9f)) {
                drawRoundRect(
                    color = WarmWheat,
                    topLeft = topLeft,
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = topLeft,
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawRoundRect(
                    color = headerColors[i % headerColors.size],
                    topLeft = Offset(topLeft.x + 1.5.dp.toPx(), topLeft.y + 1.5.dp.toPx()),
                    size = Size(cardW - 3.dp.toPx(), cardH * 0.24f),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun PublicRoomCard(
    room: BingoRoom,
    onJoin: () -> Unit,
    enabled: Boolean
) {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("public_room_${room.roomCode}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val roomGameType = room.parsedGameType()
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${room.roomCode} • ${room.hostName}",
                        fontFamily = RobotoSlabFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldCoin,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = roomGameType.accentColor
                    ) {
                        Text(
                            text = roomGameType.shortCode,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "${strings.gameTypeName(roomGameType)} • ${room.cardPrice} ${strings.etbUnit} • ${strings.playersLabel}: ${room.playerCount}/${GameConfig.MAX_ROOM_PLAYERS} • ${strings.potLabel}: ${room.potAmount} ${strings.etbUnit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CreamText.copy(alpha = 0.88f)
                )
            }
            Button(
                onClick = onJoin,
                enabled = enabled,
                colors = ButtonDefaults.buttonColors(containerColor = BingoAmber),
                modifier = Modifier.testTag("join_public_room_${room.roomCode}")
            ) {
                Text(strings.joinRoom, color = Color.White)
            }
        }
    }
}

@Composable
private fun RecentRoundCard(round: RoundRecord) {
    val strings = LocalAppStrings.current
    val won = round.prize > 0L
    val gt = round.parsedGameType()
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.08f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val modeLabel = when (GameMode.fromString(round.mode)) {
                    GameMode.MULTIPLAYER -> "${strings.modeMultiplayer}${round.roomCode?.let { " ($it)" } ?: ""}"
                    GameMode.FAST_BINGO -> strings.modeFastBingo
                    GameMode.CLASSIC_SOLO -> strings.modeClassicSolo
                }
                Text(
                    text = "$modeLabel • ${strings.gameTypeName(gt)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = CreamText
                )
                Text(
                    text = "${round.cardCount} ${if (round.cardCount == 1L) strings.cardSingular else strings.cardPlural}" +
                        (round.winningPattern?.let { " • $it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = CreamText.copy(alpha = 0.72f)
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (won) SuccessGreen else Color.White.copy(alpha = 0.14f)
            ) {
                Text(
                    text = if (won) "+${round.prize} ${strings.etbUnit}" else "-${round.cost} ${strings.etbUnit}",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
