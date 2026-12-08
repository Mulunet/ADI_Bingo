package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.BingoColumn
import com.example.data.model.BingoGameType
import com.example.data.model.DrawnBall
import com.example.data.model.GameConfig
import com.example.data.model.GameMode
import com.example.data.model.WalletTxType
import com.example.domain.WinningPatterns
import com.example.ui.components.BingoBallBadge
import com.example.ui.components.BingoCardView
import com.example.ui.components.BlowerAndTubeView
import com.example.ui.components.CallSheetDialog
import com.example.ui.components.CardPickerDialog
import com.example.ui.components.GameRulesDialog
import com.example.ui.components.GameSettingsDialog
import com.example.ui.components.RightSideAccountDrawer
import com.example.ui.components.SortCardsDialog
import com.example.ui.components.WinPatternsPreview
import com.example.ui.components.WinningDialog
import com.example.ui.i18n.AppLanguage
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
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onOpenWallet: (WalletTxType) -> Unit = {},
    onReturnToLobby: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val autoDaub by viewModel.preferences.autoDaubEnabled.collectAsStateWithLifecycle()
    val soundEnabled by viewModel.preferences.soundEnabled.collectAsStateWithLifecycle()
    val hapticsEnabled by viewModel.preferences.hapticsEnabled.collectAsStateWithLifecycle()
    val gridColumns by viewModel.preferences.cardGridColumns.collectAsStateWithLifecycle()
    val daubColor by viewModel.preferences.daubColor.collectAsStateWithLifecycle()
    val sortCriteria by viewModel.preferences.sortCriteria.collectAsStateWithLifecycle()
    val nonOverlappingSort by viewModel.preferences.nonOverlappingSort.collectAsStateWithLifecycle()
    val hideUnregisteredCards by viewModel.preferences.hideUnregisteredCards.collectAsStateWithLifecycle()
    val showMasterBoard by viewModel.preferences.showMasterBoard.collectAsStateWithLifecycle()

    val sortedCards = remember(
        state.cards,
        sortCriteria,
        state.drawnNumberSet,
        state.gameType,
        nonOverlappingSort,
        hideUnregisteredCards
    ) {
        val visible = if (hideUnregisteredCards) state.cards.filter { it.isRegistered } else state.cards
        WinningPatterns.sortCards(
            cards = visible,
            criteria = sortCriteria,
            drawnNumbers = state.drawnNumberSet,
            gameType = state.gameType,
            nonOverlapping = nonOverlappingSort
        )
    }

    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = LocalAppStrings.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showCallSheet by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var showSideDrawer by remember { mutableStateOf(false) }
    var showAddCardsMenu by remember { mutableStateOf(false) }
    // Default to compact flipped caller bar when 3+ cards are active so 4+ cards (2 cols) or 6+ cards (3 cols) fit immediately.
    var isHeaderExpanded by rememberSaveable(state.cards.size) {
        mutableStateOf(state.cards.size <= 2)
    }

    LaunchedEffect(state.drawnBalls.isEmpty(), state.cards.size, state.mode, state.phase) {
        val allowStaged = state.mode == GameMode.FAST_BINGO && state.phase != GamePhase.FINISHED
        if ((state.drawnBalls.isNotEmpty() && !allowStaged) || state.cards.size >= GameConfig.MAX_CARDS) {
            showAddCardsMenu = false
        }
    }

    BackHandler(enabled = !showSideDrawer) {
        val canLeaveDirectly = state.mode == GameMode.MULTIPLAYER ||
            (state.mode == GameMode.FAST_BINGO && (state.phase == GamePhase.SPECTATING || state.cards.none { it.isRegistered }))
        if (canLeaveDirectly) {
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

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = DeepRoyalViolet,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Surface(color = Color(0xFF0E1324), shadowElevation = 4.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Left: Brand + Balance / Pot (kept un-squeezed so title & balance stay crisp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = strings.appTitle,
                                fontFamily = RobotoSlabFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = CreamText,
                                maxLines = 1,
                                softWrap = false
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = BingoAmber
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MonetizationOn,
                                        contentDescription = strings.balanceLabel,
                                        tint = GoldCoin,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${state.player?.balance ?: 0}",
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            if (state.mode == GameMode.MULTIPLAYER && state.room != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = GoldCoin
                                ) {
                                    Text(
                                        text = "${state.room?.potAmount ?: 0}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = DeepRoyalViolet,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        // Middle: Scrollable Quick 1|2|3|4 Columns + Sort + Settings + Rules + Finish
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    listOf(1, 2, 3, 4).forEach { cols ->
                                        val selected = gridColumns == cols
                                        Surface(
                                            onClick = { viewModel.setGridColumns(cols) },
                                            shape = RoundedCornerShape(9.dp),
                                            color = if (selected) GoldCoin else Color.Transparent,
                                            modifier = Modifier
                                                .size(width = 23.dp, height = 23.dp)
                                                .testTag("grid_cols_$cols")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "$cols",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    color = if (selected) DeepRoyalViolet else CreamText
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Surface(
                                onClick = { showSortDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                color = if (sortCriteria.isNotEmpty()) Color(0xFF282B54) else Color.White.copy(alpha = 0.1f),
                                modifier = Modifier
                                    .size(30.dp)
                                    .testTag("open_sort_dialog")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Sort,
                                        contentDescription = strings.sortByTitle,
                                        tint = Color(0xFF8AA8FF),
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = { showSettingsDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.1f),
                                modifier = Modifier
                                    .size(30.dp)
                                    .testTag("open_game_settings")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Tune,
                                        contentDescription = strings.gameSettingsTitle,
                                        tint = CreamText,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = { showRulesDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.1f),
                                modifier = Modifier
                                    .size(30.dp)
                                    .testTag("open_rules_dialog")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                        contentDescription = strings.rulesButton,
                                        tint = GoldCoin,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            if (state.phase == GamePhase.PLAYING && state.mode != GameMode.MULTIPLAYER) {
                                Surface(
                                    onClick = viewModel::endRoundEarly,
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFD61F3C).copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .size(30.dp)
                                        .testTag("finish_round_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Flag,
                                            contentDescription = strings.finishRound,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Pinned Far-Right: Account & Settings Drawer Trigger
                        Surface(
                            onClick = { showSideDrawer = true },
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("open_side_drawer")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Menu,
                                    contentDescription = strings.accountLabel,
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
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
            val lastCalledNumber = state.drawnBalls.lastOrNull()?.number

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 720.dp

                if (isWideScreen) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1.45f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FastArenaStageBanners(
                                mode = state.mode,
                                phase = state.phase,
                                countdownSeconds = state.countdownSeconds,
                                cardCount = sortedCards.size,
                                onSkipCountdown = viewModel::skipFastCountdownNow,
                                onOpenPicker = viewModel::openCardPickerDialog
                            )

                            LazyVerticalGrid(
                                columns = GridCells.Fixed(gridColumns),
                                contentPadding = PaddingValues(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(if (isCompactCard) 4.dp else 6.dp),
                                verticalArrangement = Arrangement.spacedBy(if (isCompactCard) 4.dp else 6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                items(sortedCards, key = { it.id }) { card ->
                                    BingoCardView(
                                        card = card,
                                        drawnNumbers = state.drawnNumberSet,
                                        gameType = state.gameType,
                                        daubColor = daubColor,
                                        lastCalledNumber = lastCalledNumber,
                                        isCompact = isCompactCard,
                                        isClaimBlocked = state.isClaimBlocked,
                                        nonOverlappingSort = nonOverlappingSort,
                                        showRegistrationBadge = state.mode == GameMode.FAST_BINGO,
                                        canRemovePreDraw = state.mode == GameMode.FAST_BINGO && state.phase != GamePhase.FINISHED,
                                        onRemoveCard = { viewModel.removeStagedUnregisteredCard(card.id) },
                                        onClaimBingo = {
                                            viewModel.claimCardBingo(card.id, strings.falseClaimBlockedMsg)
                                        },
                                        onCellClick = { col, row -> viewModel.onCellTapped(card.id, col, row) }
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FlippableUpperHeader(
                                isExpanded = isHeaderExpanded,
                                onToggleExpand = { isHeaderExpanded = !isHeaderExpanded },
                                mode = state.mode,
                                roomCode = state.roomCode,
                                fastGameId = state.fastGameId,
                                gameType = state.gameType,
                                stakePerCard = state.stakePerCard,
                                cardCount = state.cards.size,
                                totalArenaCards = state.totalArenaCards,
                                prizePoolAmount = state.prizePoolAmount,
                                potAmount = state.room?.potAmount ?: 0L,
                                bingosWon = state.bingosWon,
                                visibleTubeBalls = state.visibleTubeBalls,
                                drawnBalls = state.drawnBalls,
                                drawnNumberSet = state.drawnNumberSet,
                                maxTurns = state.maxTurns,
                                isPlaying = state.phase == GamePhase.PLAYING || state.phase == GamePhase.SPECTATING,
                                isClaimBlocked = state.isClaimBlocked,
                                showMasterBoard = showMasterBoard,
                                autoDaub = autoDaub,
                                soundEnabled = soundEnabled,
                                hapticsEnabled = hapticsEnabled,
                                onToggleMasterBoard = viewModel::toggleShowMasterBoard,
                                onToggleAutoDaub = viewModel::toggleAutoDaub,
                                onToggleSound = viewModel::toggleSound,
                                onToggleHaptics = viewModel::toggleHaptics,
                                onOpenCallSheet = { showCallSheet = true },
                                onOpenRules = { showRulesDialog = true }
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        FlippableUpperHeader(
                            isExpanded = isHeaderExpanded,
                            onToggleExpand = { isHeaderExpanded = !isHeaderExpanded },
                            mode = state.mode,
                            roomCode = state.roomCode,
                            fastGameId = state.fastGameId,
                            gameType = state.gameType,
                            stakePerCard = state.stakePerCard,
                            cardCount = state.cards.size,
                            totalArenaCards = state.totalArenaCards,
                            prizePoolAmount = state.prizePoolAmount,
                            potAmount = state.room?.potAmount ?: 0L,
                            bingosWon = state.bingosWon,
                            visibleTubeBalls = state.visibleTubeBalls,
                            drawnBalls = state.drawnBalls,
                            drawnNumberSet = state.drawnNumberSet,
                            maxTurns = state.maxTurns,
                            isPlaying = state.phase == GamePhase.PLAYING || state.phase == GamePhase.SPECTATING,
                            isClaimBlocked = state.isClaimBlocked,
                            showMasterBoard = showMasterBoard,
                            autoDaub = autoDaub,
                            soundEnabled = soundEnabled,
                            hapticsEnabled = hapticsEnabled,
                            onToggleMasterBoard = viewModel::toggleShowMasterBoard,
                            onToggleAutoDaub = viewModel::toggleAutoDaub,
                            onToggleSound = viewModel::toggleSound,
                            onToggleHaptics = viewModel::toggleHaptics,
                            onOpenCallSheet = { showCallSheet = true },
                            onOpenRules = { showRulesDialog = true }
                        )

                        FastArenaStageBanners(
                            mode = state.mode,
                            phase = state.phase,
                            countdownSeconds = state.countdownSeconds,
                            cardCount = sortedCards.size,
                            onSkipCountdown = viewModel::skipFastCountdownNow,
                            onOpenPicker = viewModel::openCardPickerDialog
                        )

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(gridColumns),
                            contentPadding = PaddingValues(bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(if (isCompactCard) 3.dp else 5.dp),
                            verticalArrangement = Arrangement.spacedBy(if (isCompactCard) 3.dp else 5.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            items(sortedCards, key = { it.id }) { card ->
                                BingoCardView(
                                    card = card,
                                    drawnNumbers = state.drawnNumberSet,
                                    gameType = state.gameType,
                                    daubColor = daubColor,
                                    lastCalledNumber = lastCalledNumber,
                                    isCompact = isCompactCard,
                                    isClaimBlocked = state.isClaimBlocked,
                                    nonOverlappingSort = nonOverlappingSort,
                                    showRegistrationBadge = state.mode == GameMode.FAST_BINGO,
                                    canRemovePreDraw = state.mode == GameMode.FAST_BINGO && state.phase != GamePhase.FINISHED,
                                    onRemoveCard = { viewModel.removeStagedUnregisteredCard(card.id) },
                                    onClaimBingo = {
                                        viewModel.claimCardBingo(card.id, strings.falseClaimBlockedMsg)
                                    },
                                    onCellClick = { col, row -> viewModel.onCellTapped(card.id, col, row) }
                                )
                            }
                        }
                    }
                }
            }

            // Classic Solo & Multiplayer keep blocking 3-second countdown overlay; Fast Bingo uses non-blocking banner
            AnimatedVisibility(
                visible = state.phase == GamePhase.COUNTDOWN && state.mode != GameMode.FAST_BINGO,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                CountdownOverlay(secondsLeft = state.countdownSeconds)
            }

            // Fast Bingo 4-second BINGO claim & tie-breaker verification overlay
            AnimatedVisibility(
                visible = state.phase == GamePhase.CHECKING,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                CheckingClaimsOverlay(secondsLeft = state.checkingSecondsLeft)
            }

            // Pre-Draw / Fast-Bingo Spectating "+ ADD CARDS" & "1-500 Grid" Speed-Dial
            val canAddMoreCards = state.mode != GameMode.MULTIPLAYER &&
                state.phase != GamePhase.FINISHED &&
                (state.drawnBalls.isEmpty() || state.mode == GameMode.FAST_BINGO) &&
                state.cards.size < GameConfig.MAX_CARDS
            if (canAddMoreCards) {
                val remainingSlots = (GameConfig.MAX_CARDS - state.cards.size).coerceAtLeast(0)
                val quickOptions = GameConfig.QUICK_ADD_COUNTS.filter { it <= remainingSlots }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = 14.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedVisibility(
                        visible = showAddCardsMenu,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = {
                                    showAddCardsMenu = false
                                    viewModel.openCardPickerDialog()
                                },
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xFF1F2A56),
                                border = BorderStroke(1.5.dp, GoldCoin),
                                shadowElevation = 6.dp,
                                modifier = Modifier.testTag("speed_dial_open_grid")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.GridView,
                                        contentDescription = null,
                                        tint = GoldCoin,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = strings.openGridPickerLabel,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = GoldCoin
                                    )
                                }
                            }

                            quickOptions.forEach { packCount ->
                                val packLabel = if (packCount == 1) strings.cardSingular else strings.cardPlural
                                val addCost = packCount * state.stakePerCard
                                Surface(
                                    onClick = {
                                        showAddCardsMenu = false
                                        viewModel.addCardsBeforeDraw(
                                            addCount = packCount,
                                            insufficientMsg = strings.insufficientBalanceMsg,
                                            addedNoticeTemplate = strings.addedCardsNotice
                                        )
                                    },
                                    shape = RoundedCornerShape(20.dp),
                                    color = Color(0xFF1A2242),
                                    border = BorderStroke(1.5.dp, Color(0xFF2FE6B6).copy(alpha = 0.8f)),
                                    shadowElevation = 6.dp,
                                    modifier = Modifier.testTag("quick_add_cards_$packCount")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "+$packCount $packLabel",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "$addCost ${strings.etbUnit}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = GoldCoin
                                        )
                                    }
                                }
                            }
                            Surface(
                                onClick = { showAddCardsMenu = false },
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xFF2B1522),
                                border = BorderStroke(1.dp, Color(0xFFFF6B6B).copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = strings.cancel,
                                        tint = Color(0xFFFF8A8A),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = strings.cancel,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        color = Color(0xFFFF8A8A)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = { showAddCardsMenu = !showAddCardsMenu },
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF1DB954),
                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f)),
                        shadowElevation = 8.dp,
                        modifier = Modifier.testTag("add_cards_fab")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (showAddCardsMenu) Icons.Filled.Close else Icons.Filled.Add,
                                contentDescription = strings.addCardsAction,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (state.spectatingMode && state.cards.isEmpty()) {
                                    strings.joinNextRoundLabel
                                } else {
                                    strings.addCardsAction
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    RightSideAccountDrawer(
        visible = showSideDrawer,
        profile = state.player,
        recentRounds = state.recentRounds,
        currentLanguage = currentLanguage,
        soundEnabled = soundEnabled,
        hapticsEnabled = hapticsEnabled,
        autoDaubEnabled = autoDaub,
        showAutoDaubToggle = true,
        showAdminOption = false,
        onDismiss = { showSideDrawer = false },
        onDeposit = { onOpenWallet(WalletTxType.DEPOSIT) },
        onWithdraw = { onOpenWallet(WalletTxType.WITHDRAW) },
        onTransactions = { onOpenWallet(WalletTxType.DEPOSIT) },
        onSelectLanguage = onSelectLanguage,
        onToggleSound = viewModel::toggleSound,
        onToggleHaptics = viewModel::toggleHaptics,
        onToggleAutoDaub = viewModel::toggleAutoDaub,
        onOpenRules = { showRulesDialog = true },
        onReturnToLobby = onReturnToLobby,
        onLogout = { viewModel.signOut(credentialManager) }
    )
    }

    if (showCallSheet) {
        CallSheetDialog(
            drawnNumbers = state.drawnNumberSet,
            lastCalledNumber = state.drawnBalls.lastOrNull()?.number,
            maxTurns = state.maxTurns,
            onDismiss = { showCallSheet = false }
        )
    }

    if (showSettingsDialog) {
        GameSettingsDialog(
            gridColumns = gridColumns,
            autoDaub = autoDaub,
            soundEnabled = soundEnabled,
            hapticsEnabled = hapticsEnabled,
            hideUnregisteredCards = hideUnregisteredCards,
            selectedDaubColor = daubColor,
            sortCriteria = sortCriteria,
            onSelectGridColumns = viewModel::setGridColumns,
            onToggleAutoDaub = viewModel::toggleAutoDaub,
            onToggleSound = viewModel::toggleSound,
            onToggleHaptics = viewModel::toggleHaptics,
            onToggleHideUnregistered = { viewModel.setHideUnregisteredCards(!hideUnregisteredCards) },
            onSelectDaubColor = viewModel::setDaubColor,
            onResetMarked = {
                viewModel.resetMarkedCells(strings.markedClearedNotice)
                showSettingsDialog = false
            },
            onOpenSortSheet = {
                showSettingsDialog = false
                showSortDialog = true
            },
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showSortDialog) {
        SortCardsDialog(
            selectedCriteria = sortCriteria,
            nonOverlapping = nonOverlappingSort,
            onToggleCriterion = viewModel::toggleSortCriterion,
            onToggleNonOverlapping = { viewModel.setNonOverlappingSort(!nonOverlappingSort) },
            onSelectClosestToBingoPreset = viewModel::selectClosestToBingoPreset,
            onClearAll = viewModel::clearSortCriteria,
            onDismiss = { showSortDialog = false }
        )
    }

    if (showRulesDialog) {
        GameRulesDialog(
            activeGameType = state.gameType,
            currentLanguage = currentLanguage,
            onSelectLanguage = onSelectLanguage,
            onDismiss = { showRulesDialog = false }
        )
    }

    if (state.showCardPickerDialog) {
        CardPickerDialog(
            selectedCardNumbers = state.cards.map { it.id },
            stakePerCard = state.stakePerCard,
            occupiedCardIds = state.occupiedCardIds,
            onToggleCardNumber = { cardNumber ->
                viewModel.toggleFastCardSelection(cardNumber, strings.insufficientBalanceMsg)
            },
            onClearSelection = viewModel::clearStagedUnregisteredCards,
            onDismiss = viewModel::dismissCardPickerDialog
        )
    }

    if (state.showWinningDialog) {
        val firstWinningCard = state.cards.firstOrNull { it.hasBingo }
        val resolvedPot = when (state.mode) {
            GameMode.FAST_BINGO -> state.prizePoolAmount
            GameMode.MULTIPLAYER -> state.room?.potAmount?.toInt() ?: state.prizeAmount
            GameMode.CLASSIC_SOLO -> state.prizeAmount
        }
        WinningDialog(
            mode = state.mode,
            bingosWon = state.bingosWon,
            prizeAmount = state.prizeAmount,
            stakePerCard = state.stakePerCard,
            winnerName = state.winnerName,
            winningPattern = state.winningPattern ?: firstWinningCard?.winningPatternName,
            winningCard = firstWinningCard,
            gameType = state.gameType,
            isPerfectBingo = state.isPerfectBingo,
            didLocalUserWin = state.winnerId == viewModel.currentUserId ||
                state.spotlightWinners.any { it.isLocalPlayer },
            potAmount = resolvedPot,
            fastGameId = state.fastGameId,
            spotlightWinners = state.spotlightWinners,
            spotlightSecondsLeft = state.spotlightSecondsLeft,
            autoLoopPaused = state.autoLoopPaused,
            onToggleAutoLoopPause = if (state.mode == GameMode.FAST_BINGO) {
                viewModel::toggleAutoLoopPause
            } else {
                null
            },
            onPlayNextNow = if (state.mode == GameMode.FAST_BINGO) {
                viewModel::playNextFastRoundNow
            } else {
                null
            },
            onPlayAgain = if (state.mode == GameMode.CLASSIC_SOLO) {
                { viewModel.replaySoloRound(strings.insufficientBalanceMsg) }
            } else {
                null
            },
            onDismiss = { viewModel.dismissWinningDialog(onReturnToLobby) }
        )
    }
}

@Composable
private fun FlippableUpperHeader(
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    mode: GameMode,
    roomCode: String,
    fastGameId: String = "",
    gameType: BingoGameType,
    stakePerCard: Int,
    cardCount: Int,
    totalArenaCards: Int = 0,
    prizePoolAmount: Int = 0,
    potAmount: Long,
    bingosWon: Int,
    visibleTubeBalls: List<DrawnBall>,
    drawnBalls: List<DrawnBall>,
    drawnNumberSet: Set<Int>,
    maxTurns: Int,
    isPlaying: Boolean,
    isClaimBlocked: Boolean,
    showMasterBoard: Boolean,
    autoDaub: Boolean,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    onToggleMasterBoard: () -> Unit,
    onToggleAutoDaub: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onOpenCallSheet: () -> Unit,
    onOpenRules: () -> Unit
) {
    val strings = LocalAppStrings.current
    val flipTilt by animateFloatAsState(
        targetValue = if (isExpanded) 0f else 180f,
        animationSpec = tween(durationMillis = 320),
        label = "header_flip_tilt"
    )

    val displayPrize = when (mode) {
        GameMode.MULTIPLAYER -> if (potAmount > 0L) potAmount else stakePerCard.toLong() * cardCount.coerceAtLeast(1)
        GameMode.FAST_BINGO -> prizePoolAmount.toLong()
        GameMode.CLASSIC_SOLO -> stakePerCard.toLong() * 10L * cardCount.coerceAtLeast(1)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AnimatedContent(
            targetState = isExpanded,
            transitionSpec = {
                (fadeIn(animationSpec = tween(220, delayMillis = 60)) + expandVertically(animationSpec = tween(260)))
                    .togetherWith(
                        fadeOut(animationSpec = tween(150)) + shrinkVertically(animationSpec = tween(220))
                    )
                    .using(SizeTransform(clip = false))
            },
            label = "upper_header_flip"
        ) { expanded ->
            if (expanded) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                // Top Strip: Quick HUD Toggles + Less Flip Pill (matching 10:20)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = showMasterBoard,
                            onClick = onToggleMasterBoard,
                            label = { Text(strings.callSheet, style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (showMasterBoard) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = strings.masterBoardLabel,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color(0xFF14192D),
                                labelColor = CreamText,
                                iconColor = GoldCoin,
                                selectedContainerColor = Color(0xFF00C2D1),
                                selectedLabelColor = DeepRoyalViolet,
                                selectedLeadingIconColor = DeepRoyalViolet
                            ),
                            modifier = Modifier.testTag("toggle_master_board")
                        )

                        FilterChip(
                            selected = autoDaub,
                            onClick = onToggleAutoDaub,
                            label = { Text(strings.autoDaub, style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = strings.autoDaub,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color(0xFF14192D),
                                labelColor = CreamText,
                                iconColor = CreamText,
                                selectedContainerColor = GoldCoin,
                                selectedLabelColor = DeepRoyalViolet,
                                selectedLeadingIconColor = DeepRoyalViolet
                            ),
                            modifier = Modifier.testTag("toggle_auto_daub")
                        )

                        Surface(
                            onClick = onOpenCallSheet,
                            shape = RoundedCornerShape(9.dp),
                            color = Color(0xFF14192D),
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("toggle_call_sheet")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.GridView,
                                    contentDescription = strings.callSheetTitle,
                                    tint = GoldCoin,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = onToggleSound,
                            shape = RoundedCornerShape(9.dp),
                            color = Color(0xFF14192D),
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("toggle_sound")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (soundEnabled) {
                                        Icons.AutoMirrored.Filled.VolumeUp
                                    } else {
                                        Icons.AutoMirrored.Filled.VolumeOff
                                    },
                                    contentDescription = strings.sound,
                                    tint = if (soundEnabled) GoldCoin else CreamText.copy(alpha = 0.45f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = onToggleHaptics,
                            shape = RoundedCornerShape(9.dp),
                            color = Color(0xFF14192D),
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("toggle_haptics")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Vibration,
                                    contentDescription = strings.haptics,
                                    tint = if (hapticsEnabled) GoldCoin else CreamText.copy(alpha = 0.45f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        onClick = onToggleExpand,
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF103E3A),
                        border = BorderStroke(1.dp, Color(0xFF2FE6B6).copy(alpha = 0.65f)),
                        modifier = Modifier.testTag("flip_header_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.UnfoldLess,
                                contentDescription = strings.lessLabel,
                                tint = Color(0xFF2FE6B6),
                                modifier = Modifier
                                    .size(14.dp)
                                    .graphicsLayer { rotationX = flipTilt }
                            )
                            Text(
                                text = strings.lessLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2FE6B6)
                            )
                        }
                    }
                }

                // 10:20 / ABRI Style Compact Game Info Summary Card (Game Type, Win Pattern, Hint, Price, Cards, Prize, Bingos)
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = Color(0xFF14192D),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SportsEsports,
                                    contentDescription = null,
                                    tint = Color(0xFF5D7DF2),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = strings.gameTypeName(gameType),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = when (mode) {
                                        GameMode.FAST_BINGO -> GoldCoin
                                        GameMode.MULTIPLAYER -> Color(0xFF008ED6)
                                        GameMode.CLASSIC_SOLO -> Color.White.copy(alpha = 0.14f)
                                    }
                                ) {
                                    Text(
                                        text = when (mode) {
                                            GameMode.FAST_BINGO -> strings.fastBingoBadge
                                            GameMode.MULTIPLAYER -> roomCode
                                            GameMode.CLASSIC_SOLO -> strings.classicBadge
                                        },
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (mode == GameMode.FAST_BINGO) DeepRoyalViolet else Color.White,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                WinPatternsPreview(
                                    gameType = gameType,
                                    compact = true,
                                    showLabel = false,
                                    cellSizeDp = 5
                                )
                                Surface(
                                    onClick = onOpenRules,
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF28211C),
                                    border = BorderStroke(1.dp, Color(0xFFE6A23C).copy(alpha = 0.65f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Lightbulb,
                                            contentDescription = strings.hintLabel,
                                            tint = Color(0xFFF5B74F),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = strings.hintLabel,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFF5B74F)
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HeaderMetricColumn(
                                label = strings.priceLabel,
                                value = "$stakePerCard ${strings.etbUnit}",
                                valueColor = Color(0xFF2FE6B6),
                                modifier = Modifier.weight(1f)
                            )
                            HeaderMetricColumn(
                                label = strings.gamesLabel,
                                value = if (mode == GameMode.FAST_BINGO && totalArenaCards > 0) "$totalArenaCards" else "$cardCount",
                                valueColor = Color(0xFF6D8CFF),
                                modifier = Modifier.weight(0.8f)
                            )
                            HeaderMetricColumn(
                                label = if (mode == GameMode.FAST_BINGO) strings.prizePool80Label else strings.prizeLabel,
                                value = "$displayPrize ${strings.etbUnit}",
                                valueColor = Color(0xFF2FE6B6),
                                modifier = Modifier.weight(1.25f)
                            )
                            HeaderMetricColumn(
                                label = if (mode == GameMode.FAST_BINGO) strings.gameIdLabel else strings.roundBingosLabel,
                                value = if (mode == GameMode.FAST_BINGO && fastGameId.isNotBlank()) "#$fastGameId" else "$bingosWon",
                                valueColor = Color(0xFFC47DFF),
                                modifier = Modifier.weight(0.95f)
                            )
                        }

                        if (drawnBalls.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = GoldCoin.copy(alpha = 0.14f),
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text(
                                    text = strings.notCalledYet,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = GoldCoin,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                BlowerAndTubeView(
                    visibleTubeBalls = visibleTubeBalls,
                    totalDrawnCount = drawnBalls.size,
                    maxTurns = maxTurns,
                    isActive = isPlaying,
                    compact = true
                )

                AnimatedVisibility(
                    visible = showMasterBoard,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    InlineMasterBoard(
                        drawnNumbers = drawnNumberSet,
                        lastCalledNumber = drawnBalls.lastOrNull()?.number,
                        maxTurns = maxTurns
                    )
                }
            }
        } else {
            // Compact Flipped Caller Bar (~54dp tall) freeing screen height for 4+ (2 cols) or 6+ (3 cols) full cards
            val latestBall = drawnBalls.lastOrNull()
            val recentBalls = remember(drawnBalls) {
                drawnBalls.dropLast(1).asReversed().take(12)
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF14192D).copy(alpha = 0.96f),
                border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("compact_caller_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (latestBall != null) {
                        BingoBallBadge(
                            ball = latestBall,
                            size = 40.dp,
                            isHighlighted = true
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.1f))
                                .border(1.dp, GoldCoin.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = gameType.shortCode,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldCoin
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (recentBalls.isEmpty()) {
                            Text(
                                text = if (latestBall == null) strings.notCalledYet else "${strings.gameTypeName(gameType)} • $stakePerCard ${strings.etbUnit}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CreamText.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            recentBalls.forEach { ball ->
                                BingoBallBadge(
                                    ball = ball,
                                    size = 30.dp,
                                    isHighlighted = false
                                )
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${strings.drawnLabel} ${drawnBalls.size}/$maxTurns",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = CreamText.copy(alpha = 0.85f),
                            modifier = Modifier.testTag("draw_progress_text")
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                onClick = onOpenCallSheet,
                                shape = RoundedCornerShape(9.dp),
                                color = Color.White.copy(alpha = 0.1f),
                                modifier = Modifier
                                    .size(24.dp)
                                    .testTag("toggle_call_sheet")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.GridView,
                                        contentDescription = strings.callSheetTitle,
                                        tint = GoldCoin,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = onToggleExpand,
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF103E3A),
                                border = BorderStroke(1.dp, Color(0xFF2FE6B6).copy(alpha = 0.7f)),
                                modifier = Modifier.testTag("flip_header_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.UnfoldMore,
                                        contentDescription = strings.moreLabel,
                                        tint = Color(0xFF2FE6B6),
                                        modifier = Modifier
                                            .size(13.dp)
                                            .graphicsLayer { rotationX = flipTilt }
                                    )
                                    Text(
                                        text = strings.moreLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2FE6B6)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        AnimatedVisibility(
            visible = isClaimBlocked,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF3A1219),
                border = BorderStroke(1.dp, Color(0xFFE53935).copy(alpha = 0.75f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("false_claim_blocked_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Block,
                        contentDescription = null,
                        tint = Color(0xFFFF6B6B),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = strings.falseClaimBlockedMsg,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFFFD6D6),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderMetricColumn(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            color = Color(0xFF9BA4C2),
            maxLines = 1
        )
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun InlineMasterBoard(
    drawnNumbers: Set<Int>,
    lastCalledNumber: Int?,
    maxTurns: Int = 75
) {
    val strings = LocalAppStrings.current

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF14192D),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.09f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("inline_master_board")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 7.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 1.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color(0xFF9BA4C2), fontSize = 10.sp)) {
                            append("${strings.drawnLabel} ")
                        }
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)) {
                            append("${drawnNumbers.size}")
                        }
                        withStyle(SpanStyle(color = Color(0xFF9BA4C2), fontSize = 10.sp)) {
                            append(" / $maxTurns")
                        }
                    },
                    modifier = Modifier.testTag("draw_progress_text")
                )
            }

            BingoColumn.entries.forEach { column ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 18.dp, height = 17.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(column.color),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = column.letter,
                            fontFamily = RobotoSlabFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = Color.White
                        )
                    }
                    for (num in column.min..column.max) {
                        val isDrawn = num in drawnNumbers
                        val isLast = num == lastCalledNumber
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    when {
                                        isLast -> Color(0xFFD99B26)
                                        isDrawn -> column.color
                                        else -> Color(0xFF22283E)
                                    }
                                )
                                .border(
                                    width = if (isLast) 1.8.dp else 0.dp,
                                    color = if (isLast) Color.White else Color.Transparent,
                                    shape = RoundedCornerShape(4.dp)
                                )
                                .padding(vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = num.toString(),
                                fontSize = 9.sp,
                                fontWeight = when {
                                    isLast -> FontWeight.ExtraBold
                                    isDrawn -> FontWeight.Bold
                                    else -> FontWeight.Medium
                                },
                                color = if (isDrawn || isLast) Color.White else Color(0xFFA2ACC8),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FastArenaStageBanners(
    mode: GameMode,
    phase: GamePhase,
    countdownSeconds: Int,
    cardCount: Int,
    onSkipCountdown: () -> Unit,
    onOpenPicker: () -> Unit
) {
    val strings = LocalAppStrings.current
    if (mode != GameMode.FAST_BINGO) return

    when (phase) {
        GamePhase.COUNTDOWN -> {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF14192D),
                border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fast_countdown_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = GoldCoin.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = "00:${countdownSeconds.coerceAtLeast(0).toString().padStart(2, '0')}",
                            fontFamily = RobotoSlabFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = GoldCoin,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = if (cardCount == 0) strings.joinNextRoundLabel else strings.getReady,
                        style = MaterialTheme.typography.labelMedium,
                        color = CreamText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = onOpenPicker,
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, Color(0xFF8AA8FF).copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("fast_open_picker_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GridView,
                                contentDescription = strings.openGridPickerLabel,
                                tint = Color(0xFF8AA8FF),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "1–500",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF8AA8FF)
                            )
                        }
                    }
                    Surface(
                        onClick = onSkipCountdown,
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF2FE6B6),
                        modifier = Modifier.testTag("fast_play_now_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = strings.playNowLabel,
                                tint = DeepRoyalViolet,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = strings.playNowLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepRoyalViolet
                            )
                        }
                    }
                }
            }
        }

        GamePhase.VERIFYING -> {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF1A2242),
                border = BorderStroke(1.dp, Color(0xFF8AA8FF).copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("verifying_cards_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = GoldCoin,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${strings.verifyingCardsBanner} (${countdownSeconds}s)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = CreamText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        GamePhase.SPECTATING -> {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF14192D),
                border = BorderStroke(1.dp, Color(0xFF2FE6B6).copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("spectating_arena_banner")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Visibility,
                            contentDescription = null,
                            tint = Color(0xFF2FE6B6),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = strings.spectatingTitle,
                            fontFamily = RobotoSlabFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }
                    Text(
                        text = strings.spectatingSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = CreamText.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onOpenPicker,
                            shape = RoundedCornerShape(12.dp),
                            color = GoldCoin,
                            modifier = Modifier.testTag("spectating_open_grid_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GridView,
                                    contentDescription = null,
                                    tint = DeepRoyalViolet,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = strings.openGridPickerLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepRoyalViolet
                                )
                            }
                        }
                    }
                }
            }
        }

        else -> Unit
    }
}

@Composable
private fun CheckingClaimsOverlay(secondsLeft: Int) {
    val strings = LocalAppStrings.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepRoyalViolet.copy(alpha = 0.78f))
            .testTag("checking_claims_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF151936),
            border = BorderStroke(1.5.dp, GoldCoin),
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = strings.checkingClaimsBanner,
                    tint = GoldCoin,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = strings.checkingClaimsBanner,
                    fontFamily = RobotoSlabFontFamily,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = CreamText,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${secondsLeft.coerceAtLeast(1)}s",
                    fontFamily = RobotoSlabFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 36.sp,
                    color = Color(0xFF2FE6B6)
                )
                CircularProgressIndicator(
                    color = GoldCoin,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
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
