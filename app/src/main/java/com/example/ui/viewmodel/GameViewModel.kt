package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PlayerEntity
import com.example.data.model.BingoCard
import com.example.data.model.BingoColumn
import com.example.data.model.DrawnBall
import com.example.data.model.GameConfig
import com.example.data.repository.BingoRepository
import com.example.domain.CardGenerator
import com.example.domain.WinningPatterns
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class GamePhase {
    COUNTDOWN,
    PLAYING,
    ROUND_ENDED
}

data class GameInternalState(
    val phase: GamePhase = GamePhase.COUNTDOWN,
    val countdownSeconds: Int = GameConfig.BEFORE_START_SECONDS,
    val cards: List<BingoCard> = emptyList(),
    val drawnBalls: List<DrawnBall> = emptyList(),
    val bingosWon: Int = 0,
    val showWinningDialog: Boolean = false,
    val lastBingoAnnouncement: String? = null
)

data class GameUiState(
    val player: PlayerEntity? = null,
    val phase: GamePhase = GamePhase.COUNTDOWN,
    val countdownSeconds: Int = GameConfig.BEFORE_START_SECONDS,
    val cards: List<BingoCard> = emptyList(),
    val drawnBalls: List<DrawnBall> = emptyList(),
    val bingosWon: Int = 0,
    val showWinningDialog: Boolean = false,
    val lastBingoAnnouncement: String? = null
) {
    val visibleTubeBalls: List<DrawnBall>
        get() = drawnBalls.takeLast(5)

    val drawnNumberSet: Set<Int>
        get() = drawnBalls.map { it.number }.toSet()

    val prizeAmount: Int
        get() = bingosWon * GameConfig.PRIZE_PER_BINGO
}

class GameViewModel(
    private val repository: BingoRepository,
    cardCount: Int
) : ViewModel() {

    private val internalState = MutableStateFlow(
        GameInternalState(cards = CardGenerator.generateCards(cardCount))
    )
    private var gameLoopJob: Job? = null
    private var resultRecorded = false

    val uiState: StateFlow<GameUiState> = combine(
        repository.observeCurrentPlayer(),
        internalState
    ) { player, state ->
        GameUiState(
            player = player,
            phase = state.phase,
            countdownSeconds = state.countdownSeconds,
            cards = state.cards,
            drawnBalls = state.drawnBalls,
            bingosWon = state.bingosWon,
            showWinningDialog = state.showWinningDialog,
            lastBingoAnnouncement = state.lastBingoAnnouncement
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GameUiState(cards = internalState.value.cards)
    )

    init {
        startRoundLoop()
    }

    private fun startRoundLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            for (sec in GameConfig.BEFORE_START_SECONDS downTo 1) {
                internalState.update {
                    it.copy(phase = GamePhase.COUNTDOWN, countdownSeconds = sec)
                }
                delay(1000L)
            }

            internalState.update {
                it.copy(phase = GamePhase.PLAYING, countdownSeconds = 0)
            }

            val shuffledPool = (1..GameConfig.TOTAL_BALLS).shuffled().take(GameConfig.TURNS_COUNT)
            for ((idx, num) in shuffledPool.withIndex()) {
                val ball = DrawnBall(
                    number = num,
                    column = BingoColumn.forNumber(num),
                    drawIndex = idx + 1
                )
                internalState.update { current ->
                    current.copy(drawnBalls = current.drawnBalls + ball)
                }
                if (idx < shuffledPool.lastIndex) {
                    delay(GameConfig.DRAW_INTERVAL_SECONDS * 1000L)
                }
            }

            // Brief pause after final ball so player can daub the 23rd ball before summary dialog
            delay(2500L)
            finishRound()
        }
    }

    fun onCellTapped(cardId: Int, col: Int, row: Int) {
        val currentState = internalState.value
        if (currentState.phase == GamePhase.COUNTDOWN) return

        val drawnNumbers = currentState.drawnBalls.map { it.number }.toSet()
        var newBingoCount = 0
        var announcement: String? = null

        val updatedCards = currentState.cards.map { card ->
            if (card.id != cardId || card.hasBingo) {
                card
            } else {
                val updatedCells = card.cells.map { cell ->
                    if (cell.col == col && cell.row == row && !cell.isFreeSpot && !cell.isDrawnConfirmed) {
                        val cellNum = cell.number
                        if (cellNum != null && cellNum in drawnNumbers) {
                            cell.copy(isDrawnConfirmed = true, isMarked = true)
                        } else {
                            cell.copy(isMarked = !cell.isMarked)
                        }
                    } else {
                        cell
                    }
                }
                val confirmedCoords = updatedCells
                    .filter { it.isDrawnConfirmed }
                    .map { it.coordinateId }
                    .toSet()

                val patternName = WinningPatterns.detectWinningPattern(confirmedCoords)
                if (patternName != null) {
                    newBingoCount++
                    announcement = "BINGO on Card #${card.id}! ($patternName)"
                    card.copy(
                        cells = updatedCells,
                        hasBingo = true,
                        winningPatternName = patternName
                    )
                } else {
                    card.copy(cells = updatedCells)
                }
            }
        }

        internalState.update { state ->
            state.copy(
                cards = updatedCards,
                bingosWon = state.bingosWon + newBingoCount,
                lastBingoAnnouncement = announcement ?: state.lastBingoAnnouncement
            )
        }
    }

    fun clearAnnouncement() {
        internalState.update { it.copy(lastBingoAnnouncement = null) }
    }

    fun endRoundEarly() {
        gameLoopJob?.cancel()
        viewModelScope.launch {
            finishRound()
        }
    }

    private suspend fun finishRound() {
        if (resultRecorded) return
        resultRecorded = true
        val totalBingos = internalState.value.bingosWon
        repository.recordRoundResult(totalBingos)
        internalState.update {
            it.copy(
                phase = GamePhase.ROUND_ENDED,
                showWinningDialog = true
            )
        }
    }

    fun dismissWinningDialog(onReturnToLobby: () -> Unit) {
        internalState.update { it.copy(showWinningDialog = false) }
        onReturnToLobby()
    }

    override fun onCleared() {
        super.onCleared()
        gameLoopJob?.cancel()
    }

    class Factory(
        private val repository: BingoRepository,
        private val cardCount: Int
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            GameViewModel(repository, cardCount) as T
    }
}
