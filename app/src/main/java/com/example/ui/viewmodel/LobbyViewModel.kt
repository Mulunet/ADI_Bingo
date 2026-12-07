package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PlayerEntity
import com.example.data.model.GameConfig
import com.example.data.repository.BingoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LobbyUiState(
    val player: PlayerEntity? = null,
    val selectedCardCount: Int = 1,
    val showInsufficientBalanceDialog: Boolean = false
) {
    val totalCost: Int
        get() = selectedCardCount * GameConfig.CARD_PRICE
}

class LobbyViewModel(
    private val repository: BingoRepository
) : ViewModel() {

    private val selectedCardCount = MutableStateFlow(1)
    private val insufficientBalanceDialog = MutableStateFlow(false)

    val uiState: StateFlow<LobbyUiState> = combine(
        repository.observeCurrentPlayer(),
        selectedCardCount,
        insufficientBalanceDialog
    ) { player, count, showDialog ->
        LobbyUiState(
            player = player,
            selectedCardCount = count,
            showInsufficientBalanceDialog = showDialog
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LobbyUiState()
    )

    fun selectCardCount(count: Int) {
        selectedCardCount.value = count.coerceIn(1, GameConfig.MAX_CARDS)
    }

    fun dismissInsufficientBalanceDialog() {
        insufficientBalanceDialog.value = false
    }

    fun startGame(onStarted: (Int) -> Unit) {
        val count = selectedCardCount.value
        viewModelScope.launch {
            val success = repository.spendForCards(count)
            if (success) {
                onStarted(count)
            } else {
                insufficientBalanceDialog.value = true
            }
        }
    }

    fun logout(onLoggedOut: () -> Unit) {
        repository.logoutPlayer()
        onLoggedOut()
    }

    class Factory(private val repository: BingoRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = LobbyViewModel(repository) as T
    }
}
