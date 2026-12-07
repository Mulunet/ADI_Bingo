package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.model.BingoCard
import com.example.data.model.BingoColumn
import com.example.data.model.BingoRoom
import com.example.data.model.DrawnBall
import com.example.data.model.GameConfig
import com.example.data.model.GameMode
import com.example.data.model.RoomStatus
import com.example.data.model.UserProfile
import com.example.data.repository.FirestoreBingoRepository
import com.example.domain.CardGenerator
import com.example.domain.WinningPatterns
import com.example.util.FeedbackManager
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class GamePhase {
    WAITING,
    COUNTDOWN,
    PLAYING,
    FINISHED
}

data class GameUiState(
    val mode: GameMode = GameMode.CLASSIC_SOLO,
    val roomCode: String = "",
    val player: UserProfile? = null,
    val room: BingoRoom? = null,
    val phase: GamePhase = GamePhase.COUNTDOWN,
    val countdownSeconds: Int = GameConfig.BEFORE_START_SECONDS,
    val cards: List<BingoCard> = emptyList(),
    val drawnBalls: List<DrawnBall> = emptyList(),
    val drawnNumberSet: Set<Int> = emptySet(),
    val maxTurns: Int = GameConfig.TURNS_COUNT,
    val bingosWon: Int = 0,
    val prizeAmount: Int = 0,
    val showWinningDialog: Boolean = false,
    val lastBingoAnnouncement: String? = null,
    val winnerId: String? = null,
    val winnerName: String? = null,
    val winningPattern: String? = null,
    val isClaimingBingo: Boolean = false,
    val errorMessage: String? = null
) {
    val visibleTubeBalls: List<DrawnBall>
        get() = drawnBalls.takeLast(5)
}

class GameViewModel(
    private val repository: FirestoreBingoRepository,
    val preferences: AppPreferences,
    private val feedbackManager: FeedbackManager,
    val currentUserId: String,
    private val mode: GameMode,
    private val cardCount: Int,
    private val roomCode: String
) : ViewModel() {

    private val initialCards = CardGenerator.generateCards(cardCount)
    private val soloDrawSequence = (1..GameConfig.TOTAL_BALLS).shuffled().take(GameConfig.TURNS_COUNT)
    private val maxTurns = if (mode == GameMode.MULTIPLAYER) {
        GameConfig.MULTIPLAYER_MAX_TURNS
    } else {
        GameConfig.TURNS_COUNT
    }

    private val _uiState = MutableStateFlow(
        GameUiState(
            mode = mode,
            roomCode = roomCode,
            phase = if (mode == GameMode.MULTIPLAYER) GamePhase.WAITING else GamePhase.COUNTDOWN,
            countdownSeconds = if (mode == GameMode.FAST_BINGO) {
                GameConfig.FAST_BEFORE_START_SECONDS
            } else {
                GameConfig.BEFORE_START_SECONDS
            },
            cards = initialCards,
            maxTurns = maxTurns
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var soloLoopJob: Job? = null
    private var hostDrawJob: Job? = null
    private var hostCountdownStarted = false
    private var hasSettledOutcome = false
    private var lastConfirmedDrawnCount = 0

    init {
        observeProfile()
        observeAutoDaubChanges()
        if (mode == GameMode.MULTIPLAYER) {
            observeMultiplayerRoom()
        } else {
            startSoloGameLoop()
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

    private fun observeAutoDaubChanges() {
        viewModelScope.launch {
            preferences.autoDaubEnabled.collect { enabled ->
                if (enabled && _uiState.value.phase == GamePhase.PLAYING) {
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
            }
        }

        val mappedPhase = when (status) {
            RoomStatus.WAITING -> GamePhase.WAITING
            RoomStatus.COUNTDOWN -> GamePhase.COUNTDOWN
            RoomStatus.PLAYING -> GamePhase.PLAYING
            RoomStatus.FINISHED -> GamePhase.FINISHED
        }

        _uiState.update { current ->
            val updatedCards = if (preferences.autoDaubEnabled.value && status == RoomStatus.PLAYING) {
                autoConfirmDrawnCells(current.cards, drawnSet)
            } else {
                current.cards
            }
            current.copy(
                room = room,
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

    private fun startSoloGameLoop() {
        soloLoopJob?.cancel()
        soloLoopJob = viewModelScope.launch {
            val countdownStart = if (mode == GameMode.FAST_BINGO) {
                GameConfig.FAST_BEFORE_START_SECONDS
            } else {
                GameConfig.BEFORE_START_SECONDS
            }
            val drawIntervalMs = if (mode == GameMode.FAST_BINGO) {
                GameConfig.FAST_DRAW_INTERVAL_MS
            } else {
                GameConfig.CLASSIC_DRAW_INTERVAL_MS
            }

            for (sec in countdownStart downTo 1) {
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

                _uiState.update { current ->
                    val newBalls = current.drawnBalls + drawn
                    val newSet = current.drawnNumberSet + ballNum
                    current.copy(
                        drawnBalls = newBalls,
                        drawnNumberSet = newSet
                    )
                }

                if (preferences.autoDaubEnabled.value) {
                    applyAutoDaubAcrossCards()
                }

                if (idx < soloDrawSequence.lastIndex) {
                    delay(drawIntervalMs)
                }
            }

            finishSoloRound()
        }
    }

    private fun autoConfirmDrawnCells(
        cards: List<BingoCard>,
        drawnSet: Set<Int>
    ): List<BingoCard> {
        return cards.map { card ->
            if (card.hasBingo) return@map card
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
        if (state.phase != GamePhase.PLAYING) return

        var newlyConfirmedCount = 0
        var newlyScoredPattern: String? = null
        var winningCardId: Int? = null

        val updatedCards = state.cards.map { card ->
            if (card.hasBingo) return@map card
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

            val pattern = WinningPatterns.detectWinningPattern(confirmedCoords)
            if (pattern != null) {
                newlyScoredPattern = pattern
                winningCardId = card.id
                card.copy(cells = newCells, hasBingo = true, winningPatternName = pattern)
            } else {
                card.copy(cells = newCells)
            }
        }

        if (newlyConfirmedCount > 0) {
            feedbackManager.playValidDaub()
        }

        val totalBingos = updatedCards.count { it.hasBingo }
        val totalPrize = if (mode == GameMode.MULTIPLAYER) {
            state.room?.potAmount?.toInt() ?: 0
        } else {
            totalBingos * GameConfig.PRIZE_PER_BINGO
        }

        _uiState.update {
            it.copy(
                cards = updatedCards,
                bingosWon = totalBingos,
                prizeAmount = totalPrize,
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
        for (card in state.cards) {
            if (!card.hasBingo) {
                val confirmedCoords = card.cells
                    .filter { it.isDrawnConfirmed && !it.isFreeSpot }
                    .map { it.coordinateId }
                    .toSet()
                val pattern = WinningPatterns.detectWinningPattern(confirmedCoords)
                if (pattern != null) {
                    val updatedCards = state.cards.map {
                        if (it.id == card.id) it.copy(hasBingo = true, winningPatternName = pattern) else it
                    }
                    _uiState.update {
                        it.copy(cards = updatedCards, bingosWon = updatedCards.count { c -> c.hasBingo })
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
        if (state.phase != GamePhase.PLAYING) return

        val targetCard = state.cards.firstOrNull { it.id == cardId } ?: return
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
        val updatedCard = if (!targetCard.hasBingo && updatedCell.isDrawnConfirmed) {
            val confirmedCoords = updatedCells
                .filter { it.isDrawnConfirmed && !it.isFreeSpot }
                .map { it.coordinateId }
                .toSet()
            val detected = WinningPatterns.detectWinningPattern(confirmedCoords)
            if (detected != null) {
                newlyScoredPattern = detected
                targetCard.copy(cells = updatedCells, hasBingo = true, winningPatternName = detected)
            } else {
                targetCard.copy(cells = updatedCells)
            }
        } else {
            targetCard.copy(cells = updatedCells)
        }

        val newCards = state.cards.map { if (it.id == cardId) updatedCard else it }
        val newBingos = newCards.count { it.hasBingo }
        val newPrize = if (mode == GameMode.MULTIPLAYER) {
            state.room?.potAmount?.toInt() ?: 0
        } else {
            newBingos * GameConfig.PRIZE_PER_BINGO
        }

        _uiState.update {
            it.copy(
                cards = newCards,
                bingosWon = newBingos,
                prizeAmount = newPrize,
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
                localCardCount = cardCount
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
                    repository.recordMultiplayerLoss(room.roomCode, cardCount)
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
        if (_uiState.value.phase == GamePhase.FINISHED) return
        soloLoopJob?.cancel()
        finishSoloRound()
    }

    private fun finishSoloRound() {
        if (hasSettledOutcome) return
        hasSettledOutcome = true

        val state = _uiState.value
        val bingosWon = state.cards.count { it.hasBingo }
        val prize = bingosWon * GameConfig.PRIZE_PER_BINGO
        val cost = cardCount * GameConfig.CARD_PRICE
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

        viewModelScope.launch {
            repository.recordSoloOutcome(
                mode = mode,
                cardCount = cardCount,
                cost = cost,
                prize = prize,
                bingosWon = bingosWon,
                winningPattern = firstPattern
            )
        }
    }

    fun dismissWinningDialog(onReturnToLobby: () -> Unit) {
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

    override fun onCleared() {
        soloLoopJob?.cancel()
        hostDrawJob?.cancel()
        super.onCleared()
    }

    class Factory(
        private val repository: FirestoreBingoRepository,
        private val preferences: AppPreferences,
        private val feedbackManager: FeedbackManager,
        private val currentUserId: String,
        private val mode: GameMode,
        private val cardCount: Int,
        private val roomCode: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(
                repository = repository,
                preferences = preferences,
                feedbackManager = feedbackManager,
                currentUserId = currentUserId,
                mode = mode,
                cardCount = cardCount,
                roomCode = roomCode
            ) as T
        }
    }

    private companion object {
        const val TAG = "GameVM"
    }
}
