package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PlayerEntity
import com.example.data.repository.AuthResult
import com.example.data.repository.BingoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SortField {
    EMAIL, NAME, BALANCE, WINS
}

sealed interface BackOfficeDialogState {
    data object None : BackOfficeDialogState
    data object AddPlayer : BackOfficeDialogState
    data class ViewInfo(val player: PlayerEntity) : BackOfficeDialogState
    data class EditPlayer(val player: PlayerEntity) : BackOfficeDialogState
    data class ConfirmDelete(val player: PlayerEntity) : BackOfficeDialogState
}

data class BackOfficeControlsState(
    val searchQuery: String = "",
    val sortField: SortField = SortField.NAME,
    val descending: Boolean = false,
    val dialog: BackOfficeDialogState = BackOfficeDialogState.None,
    val errorMessage: String? = null
)

data class BackOfficeUiState(
    val totalCount: Int = 0,
    val players: List<PlayerEntity> = emptyList(),
    val searchQuery: String = "",
    val sortField: SortField = SortField.NAME,
    val descending: Boolean = false,
    val dialog: BackOfficeDialogState = BackOfficeDialogState.None,
    val errorMessage: String? = null
)

class BackOfficeViewModel(
    private val repository: BingoRepository
) : ViewModel() {

    private val controls = MutableStateFlow(BackOfficeControlsState())

    val uiState: StateFlow<BackOfficeUiState> = combine(
        repository.observeAllPlayers(),
        controls
    ) { allPlayers, ctrl ->
        val query = ctrl.searchQuery.trim().lowercase()
        val filtered = if (query.isEmpty()) {
            allPlayers
        } else {
            allPlayers.filter {
                it.name.lowercase().contains(query) ||
                    it.email.lowercase().contains(query) ||
                    it.balance.toString().contains(query) ||
                    it.wins.toString().contains(query)
            }
        }
        val sorted = when (ctrl.sortField) {
            SortField.EMAIL -> if (ctrl.descending) filtered.sortedByDescending { it.email } else filtered.sortedBy { it.email }
            SortField.NAME -> if (ctrl.descending) filtered.sortedByDescending { it.name.lowercase() } else filtered.sortedBy { it.name.lowercase() }
            SortField.BALANCE -> if (ctrl.descending) filtered.sortedByDescending { it.balance } else filtered.sortedBy { it.balance }
            SortField.WINS -> if (ctrl.descending) filtered.sortedByDescending { it.wins } else filtered.sortedBy { it.wins }
        }
        BackOfficeUiState(
            totalCount = allPlayers.size,
            players = sorted,
            searchQuery = ctrl.searchQuery,
            sortField = ctrl.sortField,
            descending = ctrl.descending,
            dialog = ctrl.dialog,
            errorMessage = ctrl.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BackOfficeUiState()
    )

    fun onSearchChange(query: String) {
        controls.update { it.copy(searchQuery = query) }
    }

    fun onSortClick(field: SortField) {
        controls.update { current ->
            if (current.sortField == field) {
                current.copy(descending = !current.descending)
            } else {
                current.copy(sortField = field, descending = false)
            }
        }
    }

    fun openAddDialog() {
        controls.update { it.copy(dialog = BackOfficeDialogState.AddPlayer, errorMessage = null) }
    }

    fun openInfoDialog(player: PlayerEntity) {
        controls.update { it.copy(dialog = BackOfficeDialogState.ViewInfo(player), errorMessage = null) }
    }

    fun openEditDialog(player: PlayerEntity) {
        controls.update { it.copy(dialog = BackOfficeDialogState.EditPlayer(player), errorMessage = null) }
    }

    fun openDeleteDialog(player: PlayerEntity) {
        controls.update { it.copy(dialog = BackOfficeDialogState.ConfirmDelete(player), errorMessage = null) }
    }

    fun dismissDialog() {
        controls.update { it.copy(dialog = BackOfficeDialogState.None) }
    }

    fun dismissError() {
        controls.update { it.copy(errorMessage = null) }
    }

    fun addPlayer(name: String, email: String, password: String, balanceText: String, winsText: String) {
        viewModelScope.launch {
            val balance = balanceText.toIntOrNull() ?: 50
            val wins = winsText.toIntOrNull() ?: 0
            when (val result = repository.createPlayerByAdmin(name, email, password, balance, wins)) {
                is AuthResult.Success -> controls.update { it.copy(dialog = BackOfficeDialogState.None) }
                is AuthResult.Error -> controls.update {
                    it.copy(dialog = BackOfficeDialogState.None, errorMessage = result.message)
                }
            }
        }
    }

    fun updatePlayer(email: String, name: String, balanceText: String, winsText: String, newPassword: String) {
        viewModelScope.launch {
            val balance = balanceText.toIntOrNull() ?: 0
            val wins = winsText.toIntOrNull() ?: 0
            when (val result = repository.updatePlayerByAdmin(email, name, balance, wins, newPassword.ifBlank { null })) {
                is AuthResult.Success -> controls.update { it.copy(dialog = BackOfficeDialogState.None) }
                is AuthResult.Error -> controls.update {
                    it.copy(dialog = BackOfficeDialogState.None, errorMessage = result.message)
                }
            }
        }
    }

    fun deletePlayer(email: String) {
        viewModelScope.launch {
            repository.deletePlayerByAdmin(email)
            controls.update { it.copy(dialog = BackOfficeDialogState.None) }
        }
    }

    fun logout(onLoggedOut: () -> Unit) {
        repository.logoutAdmin()
        onLoggedOut()
    }

    class Factory(private val repository: BingoRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = BackOfficeViewModel(repository) as T
    }
}
