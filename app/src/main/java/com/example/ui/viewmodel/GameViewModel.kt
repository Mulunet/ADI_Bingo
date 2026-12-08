package com.example.ui.viewmodel

import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.model.BingoCard
import com.example.data.model.BingoColumn
import com.example.data.model.BingoGameType
import com.example.data.model.BingoRoom
import com.example.data.model.CardSortCriteria
import com.example.data.model.CycleWinnerEntry
import com.example.data.model.DaubColorOption
import com.example.data.model.DrawnBall
import com.example.data.model.GameConfig
import com.example.data.model.GameMode
import com.example.data.model.RoomStatus
import com.example.data.model.RoundRecord
import com.example.data.model.UserProfile
import com.example.data.repository.FirestoreBingoRepository
import com.example.domain.CardGenerator
import com.example.domain.WinningPatterns
import com.example.util.FeedbackManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

enum class GamePhase {
    WAITING,
    SPECTATING,
    COUNTDOWN,
    VERIFYING,
    PLAYING,
    CHECKING,
    WINNER_SPOTLIGHT,
    FINISHED
}

private data class ArenaCompetitor(
    val maskedLabel: String,
    val card: BingoCard
)

data class GameUiState(
    val mode: GameMode = GameMode.CLASSIC_SOLO,
    val gameType: BingoGameType = BingoGameType.ONE_LINE,
    val stakePerCard: Int = GameConfig.MIN_CARD_PRICE,
    val roomCode: String = "",
    val fastGameId: String = "",
    val player: UserProfile? = null,
    val room: BingoRoom? = null,
    val phase: GamePhase = GamePhase.COUNTDOWN,
    val countdownSeconds: Int = GameConfig.BEFORE_START_SECONDS,
    val checkingSecondsLeft: Int = 0,
    val spotlightSecondsLeft: Int = 0,
    val autoLoopPaused: Boolean = false,
    val spectatingMode: Boolean = false,
    val cards: List<BingoCard> = emptyList(),
    val occupiedCardIds: Set<Int> = emptySet(),
    val totalArenaCards: Int = 0,
    val prizePoolAmount: Int = 0,
    val houseCommissionAmount: Int = 0,
    val drawnBalls: List<DrawnBall> = emptyList(),
    val drawnNumberSet: Set<Int> = emptySet(),
    val maxTurns: Int = GameConfig.TURNS_COUNT,
    val bingosWon: Int = 0,
    val prizeAmount: Int = 0,
    val isPerfectBingo: Boolean = false,
    val isClaimBlocked: Boolean = false,
    val showWinningDialog: Boolean = false,
    val showCardPickerDialog: Boolean = false,
    val lastBingoAnnouncement: String? = null,
    val winnerId: String? = null,
    val winnerName: String? = null,
    val winningPattern: String? = null,
    val spotlightWinners: List<CycleWinnerEntry> = emptyList(),
    val isClaimingBingo: Boolean = false,
    val recentRounds: List<RoundRecord> = emptyList(),
    val errorMessage: String? = null
) {
    val visibleTubeBalls: List<DrawnBall>
        get() = drawnBalls.takeLast(7)
}

class GameViewModel(
    private val repository: FirestoreBingoRepository,
    val preferences: AppPreferences,
    private val feedbackManager: FeedbackManager,
    val currentUserId: String,
    private val mode: GameMode,
    private val gameType: BingoGameType = BingoGameType.ONE_LINE,
    private val stakePerCard: Int = GameConfig.MIN_CARD_PRICE,
    private val cardCount: Int,
    private val roomCode: String,
    private val pickedCardIds: List<Int> = emptyList()
) : ViewModel() {

    private var totalCardsInRound = if (mode == GameMode.FAST_BINGO) {
        cardCount.coerceIn(0, GameConfig.MAX_CARDS)
    } else {
        cardCount.coerceIn(1, GameConfig.MAX_CARDS)
    }
    private val initialCards = if (totalCardsInRound == 0) {
        emptyList()
    } else {
        CardGenerator.generateCards(totalCardsInRound, pickedCardIds).map {
            it.copy(isRegistered = true)
        }
    }
    private val effectiveStake = stakePerCard.coerceAtLeast(GameConfig.MIN_CARD_PRICE)
    private var soloDrawSequence = if (mode == GameMode.FAST_BINGO) {
        (1..GameConfig.TOTAL_BALLS).shuffled()
    } else {
        (1..GameConfig.TOTAL_BALLS).shuffled().take(gameType.soloDrawTurns)
    }
    private val maxTurns = when (mode) {
        GameMode.MULTIPLAYER -> GameConfig.MULTIPLAYER_MAX_TURNS
        GameMode.FAST_BINGO -> GameConfig.TOTAL_BALLS
        GameMode.CLASSIC_SOLO -> gameType.soloDrawTurns
    }

    private var arenaCompetitors: List<ArenaCompetitor> = emptyList()
    private var fastCheckingTriggerIsLocal: Boolean = false

    @Volatile
    private var skipCountdownRequested: Boolean = false

    private val initialArenaStats = if (mode == GameMode.FAST_BINGO) {
        buildFastArenaSetup(initialCards)
    } else {
        null
    }

    private val _uiState = MutableStateFlow(
        GameUiState(
            mode = mode,
            gameType = gameType,
            stakePerCard = effectiveStake,
            roomCode = roomCode,
            fastGameId = initialArenaStats?.gameId.orEmpty(),
            phase = if (mode == GameMode.MULTIPLAYER) GamePhase.WAITING else GamePhase.COUNTDOWN,
            countdownSeconds = if (mode == GameMode.FAST_BINGO) {
                GameConfig.FAST_LOBBY_COUNTDOWN_SECONDS
            } else {
                GameConfig.BEFORE_START_SECONDS
            },
            spectatingMode = initialCards.isEmpty(),
            cards = initialCards,
            occupiedCardIds = initialArenaStats?.occupiedIds ?: emptySet(),
            totalArenaCards = initialArenaStats?.totalCards ?: initialCards.size,
            prizePoolAmount = initialArenaStats?.prizePool ?: (initialCards.size * effectiveStake * 10),
            houseCommissionAmount = initialArenaStats?.houseCommission ?: 0,
            maxTurns = maxTurns
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var soloLoopJob: Job? = null
    private var hostDrawJob: Job? = null
    private var claimBlockJob: Job? = null
    private var hostCountdownStarted = false
    private var hasSettledOutcome = false
    private var lastConfirmedDrawnCount = 0

    init {
        if (initialArenaStats != null) {
            arenaCompetitors = initialArenaStats.competitors
        }
        observeProfile()
        observeRecentRounds()
        observeAutoDaubChanges()
        if (mode == GameMode.MULTIPLAYER) {
            observeMultiplayerRoom()
        } else if (mode == GameMode.FAST_BINGO) {
            startFastBingoLoop()
        } else {
            startClassicSoloGameLoop()
        }
    }

    private data class FastArenaSetup(
        val gameId: String,
        val occupiedIds: Set<Int>,
        val competitors: List<ArenaCompetitor>,
        val totalCards: Int,
        val prizePool: Int,
        val houseCommission: Int
    )

    private fun buildFastArenaSetup(localCards: List<BingoCard>): FastArenaSetup {
        val localIds = localCards.map { it.id }.toSet()
        val availableIds = (1..GameConfig.MAX_PICKER_CARD_NUMBER)
            .filter { it !in localIds }
            .shuffled()
        val occupiedCount = Random.nextInt(190, 265).coerceAtMost(availableIds.size)
        val occupiedIds = availableIds.take(occupiedCount).toSet()
        val sampleLabels = listOf(
            "095****616", "091****284", "092****903", "094****412",
            "096****789", "093****105", "097****331", "091****847",
            "092****519", "095****042", "093****678", "094****229",
            "091****763", "096****118", "092****455", "097****992"
        )
        val competitors = occupiedIds.take(18).mapIndexed { idx, cardId ->
            ArenaCompetitor(
                maskedLabel = sampleLabels[idx % sampleLabels.size],
                card = CardGenerator.generateDeterministicCard(cardId)
            )
        }
        val activeLocalCount = localCards.count { it.isRegistered }.coerceAtLeast(localCards.size)
        val totalCards = occupiedIds.size + activeLocalCount
        val totalPot = totalCards * effectiveStake
        val prizePool = (totalPot * GameConfig.PRIZE_POOL_PERCENT) / 100
        val commission = totalPot - prizePool
        return FastArenaSetup(
            gameId = Random.nextInt(100_000, 999_999).toString(),
            occupiedIds = occupiedIds,
            competitors = competitors,
            totalCards = totalCards,
            prizePool = prizePool,
            houseCommission = commission
        )
    }

    private fun recalculateFastArenaFinancials(cards: List<BingoCard>, occupiedCount: Int): Pair<Int, Int> {
        val activeLocal = cards.count { it.isRegistered }
        val totalCards = occupiedCount + activeLocal
        val totalPot = totalCards * effectiveStake
        val prizePool = (totalPot * GameConfig.PRIZE_POOL_PERCENT) / 100
        val house = totalPot - prizePool
        return totalCards to prizePool.also {
            _uiState.update { state ->
                state.copy(
                    totalArenaCards = totalCards,
                    prizePoolAmount = prizePool,
                    houseCommissionAmount = house
                )
            }
        }
    }

    private fun observeProfile() {
        viewModelScope.launch {
            repository.observeUserProfile(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Profile observe failed", firestoreError ?: error)
                }
                .collect { profile ->
                    _uiState.update { it.copy(player = profile) }
                }
        }
    }

    private fun observeRecentRounds() {
        viewModelScope.launch {
            repository.observeUserRounds(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Rounds observe failed", firestoreError ?: error)
                }
                .collect { rounds ->
                    _uiState.update { it.copy(recentRounds = rounds) }
                }
        }
    }

    private fun observeAutoDaubChanges() {
        viewModelScope.launch {
            preferences.autoDaubEnabled.collect { enabled ->
                val currentPhase = _uiState.value.phase
                if (enabled && (currentPhase == GamePhase.PLAYING || currentPhase == GamePhase.CHECKING)) {
                    applyAutoDaubAcrossCards()
                }
            }
        }
    }

    private fun observeMultiplayerRoom() {
        viewModelScope.launch {
            repository.observeRoom(roomCode)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    Log.w(TAG, "Room observe failed", root)
                    _uiState.update { it.copy(errorMessage = root.localizedMessage ?: "Connection lost") }
                }
                .collect { room ->
                    if (room == null) return@collect
                    syncRoomState(room)
                }
        }
    }

    private fun syncRoomState(room: BingoRoom) {
        val status = room.parsedStatus()
        val count = room.drawnCount.toInt().coerceIn(0, room.drawSequence.size)
        val balls = room.drawSequence.take(count).mapIndexed { idx, numLong ->
            val num = numLong.toInt()
            DrawnBall(
                number = num,
                column = BingoColumn.forNumber(num),
                drawIndex = idx + 1
            )
        }
        val drawnSet = balls.map { it.number }.toSet()

        if (count > lastConfirmedDrawnCount) {
            lastConfirmedDrawnCount = count
            if (status == RoomStatus.PLAYING) {
                feedbackManager.playBallDrawn()
                balls.lastOrNull()?.let { latest ->
                    feedbackManager.speakBall(latest.column.letter, latest.number)
                }
            }
        }

        val mappedPhase = when (status) {
            RoomStatus.WAITING -> GamePhase.WAITING
            RoomStatus.COUNTDOWN -> GamePhase.COUNTDOWN
            RoomStatus.PLAYING -> GamePhase.PLAYING
            RoomStatus.FINISHED -> GamePhase.FINISHED
        }

        val roomGameType = room.parsedGameType()
        val roomStake = room.cardPrice.toInt().coerceAtLeast(GameConfig.MIN_CARD_PRICE)

        _uiState.update { current ->
            val updatedCards = if (preferences.autoDaubEnabled.value && status == RoomStatus.PLAYING) {
                autoConfirmDrawnCells(current.cards, drawnSet)
            } else {
                current.cards
            }
            current.copy(
                room = room,
                gameType = roomGameType,
                stakePerCard = roomStake,
                phase = mappedPhase,
                drawnBalls = balls,
                drawnNumberSet = drawnSet,
                cards = updatedCards,
                winnerId = room.winnerId,
                winnerName = room.winnerName,
                winningPattern = room.winningPattern,
                prizeAmount = if (room.winnerId == currentUserId) room.potAmount.toInt() else 0
            )
        }

        val isHost = room.hostId == currentUserId
        if (isHost && status == RoomStatus.COUNTDOWN && !hostCountdownStarted) {
            hostCountdownStarted = true
            startHostCountdown(room.roomCode)
        }
        if (isHost && status == RoomStatus.PLAYING && hostDrawJob == null) {
            startHostDrawLoop(room)
        }

        if (status == RoomStatus.PLAYING && preferences.autoDaubEnabled.value) {
            checkAndTriggerAutoBingo()
        }

        if (status == RoomStatus.FINISHED) {
            hostDrawJob?.cancel()
            onMultiplayerFinished(room)
        }
    }

    private fun startHostCountdown(code: String) {
        viewModelScope.launch {
            for (sec in GameConfig.BEFORE_START_SECONDS downTo 1) {
                _uiState.update { it.copy(countdownSeconds = sec) }
                feedbackManager.playCountdownTick()
                delay(1000L)
            }
            repository.startRoomPlaying(code)
        }
    }

    private fun startHostDrawLoop(initialRoom: BingoRoom) {
        hostDrawJob?.cancel()
        hostDrawJob = viewModelScope.launch {
            var nextCount = initialRoom.drawnCount.toInt()
            if (nextCount == 0) {
                nextCount = 1
                repository.advanceRoomDraw(initialRoom.roomCode, nextCount)
            }
            while (nextCount < GameConfig.MULTIPLAYER_MAX_TURNS) {
                delay(GameConfig.MULTIPLAYER_DRAW_INTERVAL_MS)
                val latestRoom = _uiState.value.room
                if (latestRoom?.parsedStatus() != RoomStatus.PLAYING) break
                nextCount++
                val finishedNoWinner = nextCount >= GameConfig.MULTIPLAYER_MAX_TURNS
                repository.advanceRoomDraw(
                    roomCode = initialRoom.roomCode,
                    nextDrawnCount = nextCount,
                    markFinished = finishedNoWinner
                )
            }
        }
    }

    private fun startClassicSoloGameLoop() {
        soloLoopJob?.cancel()
        soloLoopJob = viewModelScope.launch {
            for (sec in GameConfig.BEFORE_START_SECONDS downTo 1) {
                _uiState.update { it.copy(phase = GamePhase.COUNTDOWN, countdownSeconds = sec) }
                feedbackManager.playCountdownTick()
                delay(1000L)
            }

            _uiState.update { it.copy(phase = GamePhase.PLAYING, countdownSeconds = 0) }

            for (idx in soloDrawSequence.indices) {
                if (_uiState.value.phase != GamePhase.PLAYING) break

                val ballNum = soloDrawSequence[idx]
                val drawn = DrawnBall(
                    number = ballNum,
                    column = BingoColumn.forNumber(ballNum),
                    drawIndex = idx + 1
                )

                feedbackManager.playBallDrawn()
                feedbackManager.speakBall(drawn.column.letter, drawn.number)

                _uiState.update { current ->
                    current.copy(
                        drawnBalls = current.drawnBalls + drawn,
                        drawnNumberSet = current.drawnNumberSet + ballNum
                    )
                }

                if (preferences.autoDaubEnabled.value) {
                    applyAutoDaubAcrossCards()
                }

                if (idx < soloDrawSequence.lastIndex) {
                    delay(GameConfig.CLASSIC_DRAW_INTERVAL_MS)
                }
            }

            finishClassicSoloRound()
        }
    }

    private fun startFastBingoLoop() {
        soloLoopJob?.cancel()
        skipCountdownRequested = false
        fastCheckingTriggerIsLocal = false
        soloLoopJob = viewModelScope.launch {
            // 1. Pre-Draw Synchronized Lobby Countdown (0:40, skippable via "Play Now")
            for (sec in GameConfig.FAST_LOBBY_COUNTDOWN_SECONDS downTo 1) {
                if (skipCountdownRequested) break
                _uiState.update { it.copy(phase = GamePhase.COUNTDOWN, countdownSeconds = sec) }
                if (sec <= 3) {
                    feedbackManager.playCountdownTick()
                }
                delay(1000L)
            }

            // 2. 3-second Card Verification Gate before Ball #1
            _uiState.update {
                it.copy(
                    phase = GamePhase.VERIFYING,
                    countdownSeconds = GameConfig.VERIFYING_SECONDS
                )
            }

            // Settle any newly staged (unregistered) cards before draw starts
            val currentBeforeVerify = _uiState.value
            val unpaidCards = currentBeforeVerify.cards.filter { !it.isRegistered }
            if (unpaidCards.isNotEmpty()) {
                val buyInResult = repository.deductSoloBuyIn(
                    cardCount = unpaidCards.size,
                    stakePerCard = effectiveStake
                )
                if (buyInResult.isSuccess) {
                    _uiState.update { state ->
                        val promoted = state.cards.map { it.copy(isRegistered = true) }
                        totalCardsInRound = promoted.count { it.isRegistered }
                        state.copy(
                            cards = promoted,
                            spectatingMode = promoted.none { it.isRegistered }
                        )
                    }
                } else {
                    _uiState.update { state ->
                        state.copy(
                            lastBingoAnnouncement = buyInResult.exceptionOrNull()?.localizedMessage
                                ?: "Unregistered cards excluded (insufficient ETB)."
                        )
                    }
                }
            }

            val registeredCount = _uiState.value.cards.count { it.isRegistered }
            totalCardsInRound = registeredCount
            recalculateFastArenaFinancials(_uiState.value.cards, _uiState.value.occupiedCardIds.size)

            for (sec in GameConfig.VERIFYING_SECONDS downTo 1) {
                _uiState.update { it.copy(countdownSeconds = sec) }
                delay(1000L)
            }

            val isSpectating = _uiState.value.cards.none { it.isRegistered }
            _uiState.update {
                it.copy(
                    phase = if (isSpectating) GamePhase.SPECTATING else GamePhase.PLAYING,
                    spectatingMode = isSpectating,
                    countdownSeconds = 0
                )
            }

            // 3. 1.5s Turbo Ball Draw Loop (continues smoothly even while SPECTATING)
            for (idx in soloDrawSequence.indices) {
                val curPhase = _uiState.value.phase
                if (curPhase != GamePhase.PLAYING && curPhase != GamePhase.SPECTATING) break

                val ballNum = soloDrawSequence[idx]
                val drawn = DrawnBall(
                    number = ballNum,
                    column = BingoColumn.forNumber(ballNum),
                    drawIndex = idx + 1
                )

                feedbackManager.playBallDrawn()
                feedbackManager.speakBall(drawn.column.letter, drawn.number)

                _uiState.update { current ->
                    current.copy(
                        drawnBalls = current.drawnBalls + drawn,
                        drawnNumberSet = current.drawnNumberSet + ballNum
                    )
                }

                if (preferences.autoDaubEnabled.value && _uiState.value.phase == GamePhase.PLAYING) {
                    applyAutoDaubAcrossCards()
                }

                val latestState = _uiState.value
                val localWon = latestState.cards.any { it.isRegistered && it.hasBingo }
                val competitorWon = !localWon && hasFastCompetitorWon(latestState.drawnNumberSet, latestState.gameType)
                if (localWon || competitorWon) {
                    fastCheckingTriggerIsLocal = localWon
                    break
                }

                if (idx < soloDrawSequence.lastIndex) {
                    delay(GameConfig.FAST_DRAW_INTERVAL_MS)
                }
            }

            // 4. 4-second BINGO Claim & Tie-Breaker Check Window
            _uiState.update {
                it.copy(
                    phase = GamePhase.CHECKING,
                    checkingSecondsLeft = GameConfig.CLAIM_CHECKING_SECONDS
                )
            }
            for (sec in GameConfig.CLAIM_CHECKING_SECONDS downTo 1) {
                _uiState.update { it.copy(checkingSecondsLeft = sec) }
                delay(1000L)
            }

            finalizeFastBingoCycle()

            // 5. 6-second Winner Spotlight & Auto-Loop Countdown
            for (sec in GameConfig.WINNER_SPOTLIGHT_SECONDS downTo 0) {
                while (_uiState.value.autoLoopPaused && _uiState.value.phase == GamePhase.WINNER_SPOTLIGHT) {
                    delay(250L)
                }
                if (_uiState.value.phase != GamePhase.WINNER_SPOTLIGHT) break
                _uiState.update { it.copy(spotlightSecondsLeft = sec) }
                if (sec == 0) {
                    startNextFastBingoCycle()
                    break
                }
                delay(1000L)
            }
        }
    }

    private fun hasFastCompetitorWon(drawnSet: Set<Int>, targetType: BingoGameType): Boolean {
        if (drawnSet.size < 4) return false
        return arenaCompetitors.any { competitor ->
            val confirmedCoords = competitor.card.cells
                .filter { !it.isFreeSpot && it.number != null && it.number in drawnSet }
                .map { it.coordinateId }
                .toSet()
            WinningPatterns.detectWinningPattern(confirmedCoords, targetType) != null
        }
    }

    private fun finalizeFastBingoCycle() {
        if (hasSettledOutcome) return
        hasSettledOutcome = true

        val state = _uiState.value
        val drawnSet = state.drawnNumberSet
        val lastBallNumber = state.drawnBalls.lastOrNull()?.number
        val localRegistered = state.cards.filter { it.isRegistered }

        val localWinningEntries = localRegistered.filter { it.hasBingo }.map { card ->
            val perfect = WinningPatterns.isPerfectBingo(card, state.gameType, lastBallNumber)
            val snapshot = card.copy(
                cells = card.cells.map { cell ->
                    if (!cell.isFreeSpot && cell.number != null && cell.number in drawnSet) {
                        cell.copy(isMarked = true, isDrawnConfirmed = true)
                    } else {
                        cell
                    }
                }
            )
            CycleWinnerEntry(
                winnerLabel = maskPlayerLabel(state.player),
                cardId = card.id,
                winningPattern = card.winningPatternName ?: state.gameType.shortCode,
                prizeAmount = state.prizePoolAmount,
                isLocalPlayer = true,
                isPerfectBingo = perfect,
                cardSnapshot = snapshot
            )
        }

        val competitorWinningEntries = arenaCompetitors.mapNotNull { competitor ->
            val updatedCells = competitor.card.cells.map { cell ->
                if (!cell.isFreeSpot && cell.number != null && cell.number in drawnSet) {
                    cell.copy(isMarked = true, isDrawnConfirmed = true)
                } else {
                    cell
                }
            }
            val confirmedCoords = updatedCells
                .filter { it.isDrawnConfirmed && !it.isFreeSpot }
                .map { it.coordinateId }
                .toSet()
            val detected = WinningPatterns.detectWinningPattern(confirmedCoords, state.gameType)
                ?: return@mapNotNull null
            val wonCard = competitor.card.copy(
                cells = updatedCells,
                hasBingo = true,
                winningPatternName = detected
            )
            val perfect = WinningPatterns.isPerfectBingo(wonCard, state.gameType, lastBallNumber)
            CycleWinnerEntry(
                winnerLabel = competitor.maskedLabel,
                cardId = wonCard.id,
                winningPattern = detected,
                prizeAmount = state.prizePoolAmount,
                isLocalPlayer = false,
                isPerfectBingo = perfect,
                cardSnapshot = wonCard
            )
        }

        val combinedWinners = if (fastCheckingTriggerIsLocal) {
            localWinningEntries + competitorWinningEntries
        } else {
            competitorWinningEntries + localWinningEntries
        }

        val finalWinners = if (combinedWinners.isEmpty()) {
            emptyList()
        } else {
            val firstWinner = combinedWinners.first()
            val qualified = if (firstWinner.isPerfectBingo) {
                combinedWinners.filter { it.isPerfectBingo }
            } else {
                combinedWinners
            }
            val perWinnerPrize = (state.prizePoolAmount / qualified.size.coerceAtLeast(1))
                .coerceAtLeast(effectiveStake)
            qualified.map { it.copy(prizeAmount = perWinnerPrize) }
        }

        val localWinnerEntries = finalWinners.filter { it.isLocalPlayer }
        val localWonCount = localWinnerEntries.size
        val localRawPrize = localWinnerEntries.sumOf { it.prizeAmount }
        val safeFirestorePrize = localRawPrize.coerceIn(0, 50_000)
        val firstWinPattern = finalWinners.firstOrNull()?.winningPattern
        val localWonPerfect = localWinnerEntries.any { it.isPerfectBingo }

        feedbackManager.playBingoFanfare()

        _uiState.update {
            it.copy(
                phase = GamePhase.WINNER_SPOTLIGHT,
                checkingSecondsLeft = 0,
                spotlightSecondsLeft = GameConfig.WINNER_SPOTLIGHT_SECONDS,
                bingosWon = localWonCount,
                prizeAmount = safeFirestorePrize,
                isPerfectBingo = it.isPerfectBingo || localWonPerfect,
                winnerId = if (localWonCount > 0) currentUserId else finalWinners.firstOrNull()?.winnerLabel,
                winnerName = finalWinners.firstOrNull()?.winnerLabel,
                winningPattern = firstWinPattern,
                spotlightWinners = finalWinners,
                showWinningDialog = true
            )
        }

        if (localRegistered.isNotEmpty()) {
            val cost = localRegistered.size * effectiveStake
            viewModelScope.launch {
                repository.recordSoloOutcome(
                    mode = GameMode.FAST_BINGO,
                    gameType = state.gameType,
                    cardCount = localRegistered.size,
                    cost = cost,
                    prize = safeFirestorePrize,
                    bingosWon = localWonCount,
                    winningPattern = localWinnerEntries.firstOrNull()?.winningPattern,
                    calledBallsCount = state.drawnBalls.size,
                    roomCode = state.fastGameId
                )
            }
        }
    }

    private fun maskPlayerLabel(profile: UserProfile?): String {
        val phoneDigits = profile?.phone?.filter { it.isDigit() }.orEmpty()
        if (phoneDigits.length >= 6) {
            val localDigits = if (phoneDigits.startsWith("251") && phoneDigits.length >= 12) {
                "0" + phoneDigits.drop(3)
            } else {
                phoneDigits
            }
            return "${localDigits.take(3)}****${localDigits.takeLast(3)}"
        }
        val cleanName = profile?.name?.trim().orEmpty()
        if (cleanName.length <= 3) return cleanName.ifBlank { "You" }
        return "${cleanName.take(3)}***${cleanName.takeLast(2)}"
    }

    fun skipFastCountdownNow() {
        if (mode != GameMode.FAST_BINGO || _uiState.value.phase != GamePhase.COUNTDOWN) return
        skipCountdownRequested = true
    }

    fun toggleAutoLoopPause() {
        _uiState.update { it.copy(autoLoopPaused = !it.autoLoopPaused) }
    }

    fun playNextFastRoundNow() {
        if (mode != GameMode.FAST_BINGO) return
        soloLoopJob?.cancel()
        startNextFastBingoCycle()
    }

    private fun startNextFastBingoCycle() {
        hasSettledOutcome = false
        val stagedNextRoundCards = _uiState.value.cards
            .filter { !it.isRegistered }
            .map { it.copy(hasBingo = false, winningPatternName = null) }
        val nextArena = buildFastArenaSetup(stagedNextRoundCards)
        arenaCompetitors = nextArena.competitors
        soloDrawSequence = (1..GameConfig.TOTAL_BALLS).shuffled()
        totalCardsInRound = 0

        _uiState.update {
            it.copy(
                fastGameId = nextArena.gameId,
                phase = GamePhase.COUNTDOWN,
                countdownSeconds = GameConfig.FAST_LOBBY_COUNTDOWN_SECONDS,
                checkingSecondsLeft = 0,
                spotlightSecondsLeft = 0,
                autoLoopPaused = false,
                spectatingMode = stagedNextRoundCards.isEmpty(),
                cards = stagedNextRoundCards,
                occupiedCardIds = nextArena.occupiedIds,
                totalArenaCards = nextArena.totalCards,
                prizePoolAmount = nextArena.prizePool,
                houseCommissionAmount = nextArena.houseCommission,
                drawnBalls = emptyList(),
                drawnNumberSet = emptySet(),
                bingosWon = 0,
                prizeAmount = 0,
                isPerfectBingo = false,
                isClaimBlocked = false,
                showWinningDialog = false,
                winnerId = null,
                winnerName = null,
                winningPattern = null,
                spotlightWinners = emptyList()
            )
        }
        startFastBingoLoop()
    }

    private fun autoConfirmDrawnCells(
        cards: List<BingoCard>,
        drawnSet: Set<Int>
    ): List<BingoCard> {
        return cards.map { card ->
            if (card.hasBingo || !card.isRegistered) return@map card
            val updatedCells = card.cells.map { cell ->
                if (!cell.isFreeSpot && !cell.isDrawnConfirmed && cell.number != null && cell.number in drawnSet) {
                    cell.copy(isMarked = true, isDrawnConfirmed = true)
                } else {
                    cell
                }
            }
            card.copy(cells = updatedCells)
        }
    }

    private fun applyAutoDaubAcrossCards() {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING && state.phase != GamePhase.CHECKING) return

        var newlyConfirmedCount = 0
        var newlyScoredPattern: String? = null
        var winningCardId: Int? = null
        var perfectHit = state.isPerfectBingo
        val lastBallNumber = state.drawnBalls.lastOrNull()?.number

        val updatedCards = state.cards.map { card ->
            if (card.hasBingo || !card.isRegistered) return@map card
            val newCells = card.cells.map { cell ->
                if (!cell.isFreeSpot && !cell.isDrawnConfirmed &&
                    cell.number != null && cell.number in state.drawnNumberSet
                ) {
                    newlyConfirmedCount++
                    cell.copy(isMarked = true, isDrawnConfirmed = true)
                } else {
                    cell
                }
            }

            val confirmedCoords = newCells
                .filter { it.isDrawnConfirmed && !it.isFreeSpot }
                .map { it.coordinateId }
                .toSet()

            val pattern = WinningPatterns.detectWinningPattern(confirmedCoords, state.gameType)
            if (pattern != null) {
                newlyScoredPattern = pattern
                winningCardId = card.id
                val wonCard = card.copy(cells = newCells, hasBingo = true, winningPatternName = pattern)
                if (WinningPatterns.isPerfectBingo(wonCard, state.gameType, lastBallNumber)) {
                    perfectHit = true
                }
                wonCard
            } else {
                card.copy(cells = newCells)
            }
        }

        if (newlyConfirmedCount > 0) {
            feedbackManager.playValidDaub()
        }

        val totalBingos = updatedCards.count { it.hasBingo }
        val totalPrize = when (mode) {
            GameMode.MULTIPLAYER -> state.room?.potAmount?.toInt() ?: 0
            GameMode.FAST_BINGO -> if (totalBingos > 0) state.prizePoolAmount else 0
            GameMode.CLASSIC_SOLO -> totalBingos * state.stakePerCard * 10
        }

        _uiState.update {
            it.copy(
                cards = updatedCards,
                bingosWon = totalBingos,
                prizeAmount = totalPrize,
                isPerfectBingo = perfectHit,
                lastBingoAnnouncement = newlyScoredPattern?.let { pat ->
                    if (winningCardId != null) "BINGO on Card #$winningCardId ($pat)!" else null
                } ?: it.lastBingoAnnouncement
            )
        }

        if (newlyScoredPattern != null) {
            feedbackManager.playBingoFanfare()
            if (mode == GameMode.MULTIPLAYER && winningCardId != null) {
                attemptClaimMultiplayerBingo(winningCardId!!, newlyScoredPattern!!)
            }
        }
    }

    private fun checkAndTriggerAutoBingo() {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING || state.isClaimingBingo) return
        val lastBallNumber = state.drawnBalls.lastOrNull()?.number
        for (card in state.cards) {
            if (!card.hasBingo && card.isRegistered) {
                val confirmedCoords = card.cells
                    .filter { it.isDrawnConfirmed && !it.isFreeSpot }
                    .map { it.coordinateId }
                    .toSet()
                val pattern = WinningPatterns.detectWinningPattern(confirmedCoords, state.gameType)
                if (pattern != null) {
                    val wonCard = card.copy(hasBingo = true, winningPatternName = pattern)
                    val perfect = WinningPatterns.isPerfectBingo(wonCard, state.gameType, lastBallNumber)
                    val updatedCards = state.cards.map {
                        if (it.id == card.id) wonCard else it
                    }
                    _uiState.update {
                        it.copy(
                            cards = updatedCards,
                            bingosWon = updatedCards.count { c -> c.hasBingo },
                            isPerfectBingo = it.isPerfectBingo || perfect
                        )
                    }
                    feedbackManager.playBingoFanfare()
                    if (mode == GameMode.MULTIPLAYER) {
                        attemptClaimMultiplayerBingo(card.id, pattern)
                    }
                    break
                }
            }
        }
    }

    fun onCellTapped(cardId: Int, col: Int, row: Int) {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING && state.phase != GamePhase.CHECKING) return

        val targetCard = state.cards.firstOrNull { it.id == cardId } ?: return
        if (!targetCard.isRegistered) return
        val index = row * 5 + col
        val targetCell = targetCard.cells.getOrNull(index) ?: return
        if (targetCell.isFreeSpot || targetCell.isDrawnConfirmed) return

        val cellNumber = targetCell.number ?: return
        val isDrawn = cellNumber in state.drawnNumberSet

        if (isDrawn) {
            feedbackManager.playValidDaub()
        } else {
            feedbackManager.playMarkTentative()
        }

        val updatedCell = if (isDrawn) {
            targetCell.copy(isMarked = true, isDrawnConfirmed = true)
        } else {
            targetCell.copy(isMarked = !targetCell.isMarked)
        }

        val updatedCells = targetCard.cells.toMutableList().apply {
            set(index, updatedCell)
        }

        var newlyScoredPattern: String? = null
        var perfectHit = state.isPerfectBingo
        val lastBallNumber = state.drawnBalls.lastOrNull()?.number
        val updatedCard = if (!targetCard.hasBingo && updatedCell.isDrawnConfirmed) {
            val confirmedCoords = updatedCells
                .filter { it.isDrawnConfirmed && !it.isFreeSpot }
                .map { it.coordinateId }
                .toSet()
            val detected = WinningPatterns.detectWinningPattern(confirmedCoords, state.gameType)
            if (detected != null) {
                newlyScoredPattern = detected
                val won = targetCard.copy(cells = updatedCells, hasBingo = true, winningPatternName = detected)
                if (WinningPatterns.isPerfectBingo(won, state.gameType, lastBallNumber)) {
                    perfectHit = true
                }
                won
            } else {
                targetCard.copy(cells = updatedCells)
            }
        } else {
            targetCard.copy(cells = updatedCells)
        }

        val newCards = state.cards.map { if (it.id == cardId) updatedCard else it }
        val newBingos = newCards.count { it.hasBingo }
        val newPrize = when (mode) {
            GameMode.MULTIPLAYER -> state.room?.potAmount?.toInt() ?: 0
            GameMode.FAST_BINGO -> if (newBingos > 0) state.prizePoolAmount else 0
            GameMode.CLASSIC_SOLO -> newBingos * state.stakePerCard * 10
        }

        _uiState.update {
            it.copy(
                cards = newCards,
                bingosWon = newBingos,
                prizeAmount = newPrize,
                isPerfectBingo = perfectHit,
                lastBingoAnnouncement = newlyScoredPattern?.let { pattern ->
                    "BINGO on Card #$cardId ($pattern)!"
                } ?: it.lastBingoAnnouncement
            )
        }

        if (newlyScoredPattern != null) {
            feedbackManager.playBingoFanfare()
            if (mode == GameMode.MULTIPLAYER) {
                attemptClaimMultiplayerBingo(cardId, newlyScoredPattern!!)
            }
        }
    }

    fun claimCardBingo(cardId: Int, falseClaimNotice: String) {
        val state = _uiState.value
        val allowClaimPhase = state.phase == GamePhase.PLAYING ||
            (mode == GameMode.FAST_BINGO && state.phase == GamePhase.CHECKING)
        if (!allowClaimPhase || state.isClaimBlocked) return
        val card = state.cards.firstOrNull { it.id == cardId } ?: return
        if (card.hasBingo || !card.isRegistered) return

        val confirmedCoords = card.cells
            .filter { it.isDrawnConfirmed && !it.isFreeSpot }
            .map { it.coordinateId }
            .toSet()

        val detected = WinningPatterns.detectWinningPattern(confirmedCoords, state.gameType)
        if (detected == null) {
            feedbackManager.playMarkTentative()
            claimBlockJob?.cancel()
            _uiState.update {
                it.copy(
                    isClaimBlocked = true,
                    lastBingoAnnouncement = falseClaimNotice
                )
            }
            claimBlockJob = viewModelScope.launch {
                delay(3000L)
                _uiState.update { it.copy(isClaimBlocked = false) }
            }
            return
        }

        val wonCard = card.copy(hasBingo = true, winningPatternName = detected)
        val perfect = WinningPatterns.isPerfectBingo(wonCard, state.gameType, state.drawnBalls.lastOrNull()?.number)
        val newCards = state.cards.map { if (it.id == cardId) wonCard else it }
        val newBingos = newCards.count { it.hasBingo }
        val newPrize = when (mode) {
            GameMode.MULTIPLAYER -> state.room?.potAmount?.toInt() ?: 0
            GameMode.FAST_BINGO -> state.prizePoolAmount
            GameMode.CLASSIC_SOLO -> newBingos * state.stakePerCard * 10
        }

        feedbackManager.playBingoFanfare()
        _uiState.update {
            it.copy(
                cards = newCards,
                bingosWon = newBingos,
                prizeAmount = newPrize,
                isPerfectBingo = it.isPerfectBingo || perfect,
                lastBingoAnnouncement = "BINGO on Card #$cardId ($detected)!"
            )
        }
        if (mode == GameMode.MULTIPLAYER) {
            attemptClaimMultiplayerBingo(cardId, detected)
        }
    }

    fun resetMarkedCells(notice: String) {
        _uiState.update { current ->
            val cleaned = current.cards.map { card ->
                val updatedCells = card.cells.map { cell ->
                    if (!cell.isFreeSpot && !cell.isDrawnConfirmed && cell.isMarked) {
                        cell.copy(isMarked = false)
                    } else {
                        cell
                    }
                }
                card.copy(cells = updatedCells)
            }
            current.copy(cards = cleaned, lastBingoAnnouncement = notice)
        }
    }

    private fun attemptClaimMultiplayerBingo(cardId: Int, winningPattern: String) {
        val state = _uiState.value
        if (state.isClaimingBingo || state.winnerId != null) return
        val playerName = state.player?.name ?: "Player"

        _uiState.update { it.copy(isClaimingBingo = true) }
        viewModelScope.launch {
            val result = repository.claimMultiplayerBingo(
                winnerName = playerName,
                roomCode = roomCode,
                cardId = cardId,
                winningPattern = winningPattern,
                localCardCount = cardCount,
                calledBallsCount = state.drawnBalls.size
            )
            _uiState.update { it.copy(isClaimingBingo = false) }
            result.onSuccess { wonPot ->
                hasSettledOutcome = true
                _uiState.update {
                    it.copy(
                        phase = GamePhase.FINISHED,
                        prizeAmount = wonPot.toInt(),
                        winnerId = currentUserId,
                        winnerName = playerName,
                        winningPattern = winningPattern,
                        showWinningDialog = true
                    )
                }
            }.onFailure { err ->
                Log.w(TAG, "Claim failed: ${err.message}")
            }
        }
    }

    private fun onMultiplayerFinished(room: BingoRoom) {
        if (!hasSettledOutcome) {
            hasSettledOutcome = true
            val localWon = room.winnerId == currentUserId
            if (!localWon) {
                viewModelScope.launch {
                    repository.recordMultiplayerLoss(
                        roomCode = room.roomCode,
                        gameType = room.parsedGameType(),
                        cardCount = cardCount,
                        cardPrice = room.cardPrice,
                        calledBallsCount = room.drawnCount.toInt()
                    )
                }
            } else {
                feedbackManager.playBingoFanfare()
            }
        }
        _uiState.update {
            it.copy(
                phase = GamePhase.FINISHED,
                winnerId = room.winnerId,
                winnerName = room.winnerName,
                winningPattern = room.winningPattern,
                prizeAmount = if (room.winnerId == currentUserId) room.potAmount.toInt() else 0,
                showWinningDialog = true
            )
        }
    }

    fun endRoundEarly() {
        if (mode == GameMode.MULTIPLAYER) {
            _uiState.update { it.copy(showWinningDialog = true) }
            return
        }
        if (mode == GameMode.FAST_BINGO) {
            val state = _uiState.value
            if (state.phase == GamePhase.WINNER_SPOTLIGHT || state.phase == GamePhase.FINISHED) {
                _uiState.update { it.copy(showWinningDialog = true) }
                return
            }
            if (state.cards.none { it.isRegistered }) {
                soloLoopJob?.cancel()
                return
            }
            soloLoopJob?.cancel()
            finalizeFastBingoCycle()
            return
        }
        if (_uiState.value.phase == GamePhase.FINISHED) return
        soloLoopJob?.cancel()
        finishClassicSoloRound()
    }

    private fun finishClassicSoloRound() {
        if (hasSettledOutcome) return
        hasSettledOutcome = true

        val state = _uiState.value
        val cardsUsed = state.cards.size.coerceAtLeast(totalCardsInRound)
        val bingosWon = state.cards.count { it.hasBingo }
        val prize = (bingosWon * state.stakePerCard * 10).coerceIn(0, 50_000)
        val cost = cardsUsed * state.stakePerCard
        val firstPattern = state.cards.firstOrNull { it.hasBingo }?.winningPatternName

        if (bingosWon > 0) {
            feedbackManager.playBingoFanfare()
        }

        _uiState.update {
            it.copy(
                phase = GamePhase.FINISHED,
                bingosWon = bingosWon,
                prizeAmount = prize,
                winningPattern = firstPattern,
                showWinningDialog = true
            )
        }

        if (cardsUsed > 0) {
            viewModelScope.launch {
                repository.recordSoloOutcome(
                    mode = mode,
                    gameType = state.gameType,
                    cardCount = cardsUsed,
                    cost = cost,
                    prize = prize,
                    bingosWon = bingosWon,
                    winningPattern = firstPattern,
                    calledBallsCount = state.drawnBalls.size
                )
            }
        }
    }

    fun openCardPickerDialog() {
        if (mode == GameMode.MULTIPLAYER) return
        _uiState.update { it.copy(showCardPickerDialog = true) }
    }

    fun dismissCardPickerDialog() {
        _uiState.update { it.copy(showCardPickerDialog = false) }
    }

    fun toggleFastCardSelection(
        cardNumber: Int,
        insufficientMsg: String
    ) {
        val state = _uiState.value
        if (mode == GameMode.MULTIPLAYER || state.phase == GamePhase.FINISHED) return

        val existing = state.cards.firstOrNull { it.id == cardNumber }
        if (existing != null) {
            if (!existing.isRegistered) {
                removeStagedUnregisteredCard(cardNumber)
            }
            return
        }

        if (state.cards.size >= GameConfig.MAX_CARDS || cardNumber in state.occupiedCardIds) return

        // Mid-draw spectating or winner spotlight: stage for next cycle without immediate debit
        if (state.phase != GamePhase.COUNTDOWN || state.drawnBalls.isNotEmpty()) {
            val staged = CardGenerator.generateDeterministicCard(cardNumber).copy(isRegistered = false)
            _uiState.update { it.copy(cards = it.cards + staged) }
            return
        }

        val balance = state.player?.balance ?: 0L
        if (balance < effectiveStake.toLong()) {
            _uiState.update { it.copy(lastBingoAnnouncement = insufficientMsg) }
            return
        }

        viewModelScope.launch {
            val result = repository.deductSoloBuyIn(cardCount = 1, stakePerCard = effectiveStake)
            if (result.isSuccess) {
                _uiState.update { current ->
                    if (current.cards.any { it.id == cardNumber } || current.cards.size >= GameConfig.MAX_CARDS) {
                        current
                    } else {
                        val added = CardGenerator.generateDeterministicCard(cardNumber).copy(isRegistered = true)
                        val updatedList = current.cards + added
                        totalCardsInRound = updatedList.count { it.isRegistered }
                        val activeTotal = current.occupiedCardIds.size + updatedList.count { it.isRegistered }
                        val pot = activeTotal * effectiveStake
                        val prizePool = (pot * GameConfig.PRIZE_POOL_PERCENT) / 100
                        current.copy(
                            cards = updatedList,
                            spectatingMode = false,
                            totalArenaCards = activeTotal,
                            prizePoolAmount = prizePool,
                            houseCommissionAmount = pot - prizePool
                        )
                    }
                }
            } else {
                _uiState.update {
                    it.copy(lastBingoAnnouncement = result.exceptionOrNull()?.localizedMessage ?: insufficientMsg)
                }
            }
        }
    }

    fun clearStagedUnregisteredCards() {
        _uiState.update { current ->
            val kept = current.cards.filter { it.isRegistered }
            current.copy(
                cards = kept,
                spectatingMode = kept.isEmpty()
            )
        }
    }

    fun removeStagedUnregisteredCard(cardId: Int) {
        _uiState.update { current ->
            val target = current.cards.firstOrNull { it.id == cardId } ?: return@update current
            if (target.isRegistered) return@update current
            val kept = current.cards.filterNot { it.id == cardId }
            current.copy(
                cards = kept,
                spectatingMode = kept.none { it.isRegistered }
            )
        }
    }

    fun addCardsBeforeDraw(
        addCount: Int,
        insufficientMsg: String,
        addedNoticeTemplate: String
    ) {
        val state = _uiState.value
        if (mode == GameMode.MULTIPLAYER || state.phase == GamePhase.FINISHED) return
        val remainingSlots = (GameConfig.MAX_CARDS - state.cards.size).coerceAtLeast(0)
        val actualAdd = addCount.coerceAtMost(remainingSlots)
        if (actualAdd <= 0) return

        // While spectating or mid-round in Fast Bingo, stage unregistered cards for next round
        if (mode == GameMode.FAST_BINGO && (state.phase != GamePhase.COUNTDOWN || state.drawnBalls.isNotEmpty())) {
            _uiState.update { current ->
                val takenIds = (current.cards.map { it.id } + current.occupiedCardIds).toMutableSet()
                val staged = buildList {
                    var candidate = 1
                    repeat(actualAdd) {
                        while (candidate in takenIds && candidate <= GameConfig.MAX_PICKER_CARD_NUMBER) {
                            candidate++
                        }
                        takenIds.add(candidate)
                        add(CardGenerator.generateDeterministicCard(candidate).copy(isRegistered = false))
                        candidate++
                    }
                }
                current.copy(
                    cards = current.cards + staged,
                    lastBingoAnnouncement = addedNoticeTemplate.replace("{count}", actualAdd.toString())
                )
            }
            return
        }

        val balance = state.player?.balance ?: 0L
        val additionalCost = (actualAdd * effectiveStake).toLong()
        if (balance < additionalCost) {
            _uiState.update { it.copy(lastBingoAnnouncement = insufficientMsg) }
            return
        }

        viewModelScope.launch {
            val result = repository.deductSoloBuyIn(
                cardCount = actualAdd,
                stakePerCard = effectiveStake
            )
            if (result.isSuccess) {
                _uiState.update { current ->
                    val takenIds = (current.cards.map { it.id } + current.occupiedCardIds).toMutableSet()
                    val newCards = buildList {
                        var candidateId = 1
                        repeat(actualAdd) {
                            while (candidateId in takenIds && candidateId <= GameConfig.MAX_PICKER_CARD_NUMBER) {
                                candidateId++
                            }
                            takenIds.add(candidateId)
                            add(CardGenerator.generateDeterministicCard(candidateId).copy(isRegistered = true))
                            candidateId++
                        }
                    }
                    val combined = current.cards + newCards
                    totalCardsInRound = combined.count { it.isRegistered }
                    val activeTotal = current.occupiedCardIds.size + totalCardsInRound
                    val pot = activeTotal * effectiveStake
                    val prizePool = (pot * GameConfig.PRIZE_POOL_PERCENT) / 100
                    current.copy(
                        cards = combined,
                        spectatingMode = false,
                        totalArenaCards = if (mode == GameMode.FAST_BINGO) activeTotal else combined.size,
                        prizePoolAmount = if (mode == GameMode.FAST_BINGO) prizePool else combined.size * effectiveStake * 10,
                        houseCommissionAmount = if (mode == GameMode.FAST_BINGO) pot - prizePool else 0,
                        lastBingoAnnouncement = addedNoticeTemplate.replace("{count}", actualAdd.toString())
                    )
                }
            } else {
                val msg = result.exceptionOrNull()?.localizedMessage ?: insufficientMsg
                _uiState.update { it.copy(lastBingoAnnouncement = msg) }
            }
        }
    }

    fun replaySoloRound(insufficientMsg: String) {
        if (mode == GameMode.MULTIPLAYER) return
        val state = _uiState.value
        val replayCount = state.cards.size.coerceIn(1, GameConfig.MAX_CARDS)
        val balance = state.player?.balance ?: 0L
        val cost = (replayCount * effectiveStake).toLong()
        if (balance < cost) {
            _uiState.update { it.copy(lastBingoAnnouncement = insufficientMsg) }
            return
        }

        viewModelScope.launch {
            val result = repository.deductSoloBuyIn(
                cardCount = replayCount,
                stakePerCard = effectiveStake
            )
            if (result.isSuccess) {
                soloLoopJob?.cancel()
                hasSettledOutcome = false
                totalCardsInRound = replayCount
                soloDrawSequence = if (mode == GameMode.FAST_BINGO) {
                    (1..GameConfig.TOTAL_BALLS).shuffled()
                } else {
                    (1..GameConfig.TOTAL_BALLS).shuffled().take(gameType.soloDrawTurns)
                }
                val replayPreferredIds = state.cards.map { it.id }.ifEmpty { pickedCardIds }
                val freshCards = CardGenerator.generateCards(replayCount, replayPreferredIds).map {
                    it.copy(isRegistered = true)
                }
                val nextArena = if (mode == GameMode.FAST_BINGO) buildFastArenaSetup(freshCards) else null
                if (nextArena != null) {
                    arenaCompetitors = nextArena.competitors
                }
                _uiState.update {
                    it.copy(
                        fastGameId = nextArena?.gameId ?: it.fastGameId,
                        phase = GamePhase.COUNTDOWN,
                        countdownSeconds = if (mode == GameMode.FAST_BINGO) {
                            GameConfig.FAST_LOBBY_COUNTDOWN_SECONDS
                        } else {
                            GameConfig.BEFORE_START_SECONDS
                        },
                        checkingSecondsLeft = 0,
                        spotlightSecondsLeft = 0,
                        autoLoopPaused = false,
                        spectatingMode = false,
                        cards = freshCards,
                        occupiedCardIds = nextArena?.occupiedIds ?: emptySet(),
                        totalArenaCards = nextArena?.totalCards ?: freshCards.size,
                        prizePoolAmount = nextArena?.prizePool ?: (freshCards.size * effectiveStake * 10),
                        houseCommissionAmount = nextArena?.houseCommission ?: 0,
                        drawnBalls = emptyList(),
                        drawnNumberSet = emptySet(),
                        bingosWon = 0,
                        prizeAmount = 0,
                        isPerfectBingo = false,
                        isClaimBlocked = false,
                        showWinningDialog = false,
                        winnerId = null,
                        winnerName = null,
                        winningPattern = null,
                        spotlightWinners = emptyList()
                    )
                }
                if (mode == GameMode.FAST_BINGO) {
                    startFastBingoLoop()
                } else {
                    startClassicSoloGameLoop()
                }
            } else {
                val msg = result.exceptionOrNull()?.localizedMessage ?: insufficientMsg
                _uiState.update { it.copy(lastBingoAnnouncement = msg) }
            }
        }
    }

    fun dismissWinningDialog(onReturnToLobby: () -> Unit) {
        soloLoopJob?.cancel()
        _uiState.update { it.copy(showWinningDialog = false) }
        onReturnToLobby()
    }

    fun clearAnnouncement() {
        _uiState.update { it.copy(lastBingoAnnouncement = null) }
    }

    fun toggleAutoDaub() {
        val next = !preferences.autoDaubEnabled.value
        preferences.setAutoDaubEnabled(next)
    }

    fun toggleSound() {
        preferences.setSoundEnabled(!preferences.soundEnabled.value)
    }

    fun toggleHaptics() {
        preferences.setHapticsEnabled(!preferences.hapticsEnabled.value)
    }

    fun setGridColumns(columns: Int) {
        preferences.setCardGridColumns(columns)
    }

    fun setDaubColor(option: DaubColorOption) {
        preferences.setDaubColor(option)
    }

    fun toggleSortCriterion(criterion: CardSortCriteria) {
        preferences.toggleSortCriterion(criterion)
    }

    fun clearSortCriteria() {
        preferences.clearSortCriteria()
    }

    fun selectClosestToBingoPreset() {
        preferences.selectClosestToBingoPreset()
    }

    fun setNonOverlappingSort(enabled: Boolean) {
        preferences.setNonOverlappingSort(enabled)
    }

    fun setHideUnregisteredCards(enabled: Boolean) {
        preferences.setHideUnregisteredCards(enabled)
    }

    fun toggleShowMasterBoard() {
        preferences.toggleShowMasterBoard()
    }

    fun signOut(credentialManager: CredentialManager) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    Firebase.auth.signOut()
                }
            }
        }
    }

    override fun onCleared() {
        soloLoopJob?.cancel()
        hostDrawJob?.cancel()
        claimBlockJob?.cancel()
        super.onCleared()
    }

    class Factory(
        private val repository: FirestoreBingoRepository,
        private val preferences: AppPreferences,
        private val feedbackManager: FeedbackManager,
        private val currentUserId: String,
        private val mode: GameMode,
        private val gameType: BingoGameType = BingoGameType.ONE_LINE,
        private val stakePerCard: Int = GameConfig.MIN_CARD_PRICE,
        private val cardCount: Int,
        private val roomCode: String,
        private val pickedCardIds: List<Int> = emptyList()
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(
                repository = repository,
                preferences = preferences,
                feedbackManager = feedbackManager,
                currentUserId = currentUserId,
                mode = mode,
                gameType = gameType,
                stakePerCard = stakePerCard,
                cardCount = cardCount,
                roomCode = roomCode,
                pickedCardIds = pickedCardIds
            ) as T
        }
    }

    private companion object {
        const val TAG = "GameVM"
    }
}
