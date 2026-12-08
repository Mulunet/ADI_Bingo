package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.data.model.WalletTxStatus
import com.example.data.repository.FirestoreBingoRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SortField {
    EMAIL, NAME, BALANCE, WINS
}

enum class BackOfficeTab {
    PLAYERS,
    WALLET_REQUESTS
}

enum class WalletFilter {
    ALL, PENDING, APPROVED, REJECTED
}

sealed interface BackOfficeDialogState {
    data object None : BackOfficeDialogState
    data class ViewInfo(val player: UserProfile) : BackOfficeDialogState
    data class EditPlayer(val player: UserProfile) : BackOfficeDialogState
    data class ConfirmDelete(val player: UserProfile) : BackOfficeDialogState
    data class ResolveWalletTx(val tx: WalletTransaction, val approve: Boolean) : BackOfficeDialogState
}

data class BackOfficeControls(
    val activeTab: BackOfficeTab = BackOfficeTab.PLAYERS,
    val walletFilter: WalletFilter = WalletFilter.PENDING,
    val searchQuery: String = "",
    val sortField: SortField = SortField.NAME,
    val descending: Boolean = false,
    val dialog: BackOfficeDialogState = BackOfficeDialogState.None,
    val errorMessage: String? = null
)

sealed interface BackOfficeUiState {
    data object Loading : BackOfficeUiState
    data class Success(
        val activeTab: BackOfficeTab,
        val walletFilter: WalletFilter,
        val players: List<UserProfile>,
        val totalCount: Int,
        val walletTransactions: List<WalletTransaction>,
        val pendingWalletCount: Int,
        val searchQuery: String,
        val sortField: SortField,
        val descending: Boolean,
        val dialog: BackOfficeDialogState,
        val errorMessage: String?
    ) : BackOfficeUiState

    data class Error(val message: String) : BackOfficeUiState
}

class BackOfficeViewModel(
    private val repository: FirestoreBingoRepository
) : ViewModel() {

    private val _controls = MutableStateFlow(BackOfficeControls())

    val uiState: StateFlow<BackOfficeUiState> = combine(
        repository.observeAllPlayers(),
        repository.observeAllWalletTransactions(),
        _controls
    ) { allPlayers, allWalletTx, controls ->
        val query = controls.searchQuery.trim().lowercase()
        val filtered = if (query.isBlank()) {
            allPlayers
        } else {
            allPlayers.filter { player ->
                player.name.lowercase().contains(query) ||
                    (player.email?.lowercase()?.contains(query) == true) ||
                    (player.phone?.lowercase()?.contains(query) == true)
            }
        }

        val sorted = when (controls.sortField) {
            SortField.EMAIL -> filtered.sortedBy { (it.email ?: it.phone.orEmpty()).lowercase() }
            SortField.NAME -> filtered.sortedBy { it.name.lowercase() }
            SortField.BALANCE -> filtered.sortedBy { it.balance }
            SortField.WINS -> filtered.sortedBy { it.wins }
        }.let { list -> if (controls.descending) list.reversed() else list }

        val pendingCount = allWalletTx.count { it.parsedStatus() == WalletTxStatus.PENDING }
        val filteredTx = when (controls.walletFilter) {
            WalletFilter.ALL -> allWalletTx
            WalletFilter.PENDING -> allWalletTx.filter { it.parsedStatus() == WalletTxStatus.PENDING }
            WalletFilter.APPROVED -> allWalletTx.filter { it.parsedStatus() == WalletTxStatus.APPROVED }
            WalletFilter.REJECTED -> allWalletTx.filter { it.parsedStatus() == WalletTxStatus.REJECTED }
        }

        BackOfficeUiState.Success(
            activeTab = controls.activeTab,
            walletFilter = controls.walletFilter,
            players = sorted,
            totalCount = allPlayers.size,
            walletTransactions = filteredTx,
            pendingWalletCount = pendingCount,
            searchQuery = controls.searchQuery,
            sortField = controls.sortField,
            descending = controls.descending,
            dialog = controls.dialog,
            errorMessage = controls.errorMessage
        ) as BackOfficeUiState
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Failed to observe Back Office streams", root)
        emit(BackOfficeUiState.Error(root.localizedMessage ?: "Admin access required to load Back Office."))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = BackOfficeUiState.Loading
    )

    fun selectTab(tab: BackOfficeTab) {
        _controls.update { it.copy(activeTab = tab) }
    }

    fun selectWalletFilter(filter: WalletFilter) {
        _controls.update { it.copy(walletFilter = filter) }
    }

    fun onSearchChange(query: String) {
        _controls.update { it.copy(searchQuery = query) }
    }

    fun onSortClick(field: SortField) {
        _controls.update { state ->
            if (state.sortField == field) {
                state.copy(descending = !state.descending)
            } else {
                state.copy(sortField = field, descending = false)
            }
        }
    }

    fun openInfoDialog(player: UserProfile) {
        _controls.update { it.copy(dialog = BackOfficeDialogState.ViewInfo(player)) }
    }

    fun openEditDialog(player: UserProfile) {
        _controls.update { it.copy(dialog = BackOfficeDialogState.EditPlayer(player)) }
    }

    fun openDeleteDialog(player: UserProfile) {
        _controls.update { it.copy(dialog = BackOfficeDialogState.ConfirmDelete(player)) }
    }

    fun openResolveWalletDialog(tx: WalletTransaction, approve: Boolean) {
        _controls.update { it.copy(dialog = BackOfficeDialogState.ResolveWalletTx(tx, approve)) }
    }

    fun dismissDialog() {
        _controls.update { it.copy(dialog = BackOfficeDialogState.None) }
    }

    fun dismissError() {
        _controls.update { it.copy(errorMessage = null) }
    }

    fun updatePlayer(
        userId: String,
        name: String,
        balanceText: String,
        withdrawableText: String,
        winsText: String
    ) {
        val balance = balanceText.toLongOrNull()
        val withdrawable = withdrawableText.toLongOrNull()
        val wins = winsText.toLongOrNull()
        if (balance == null || withdrawable == null || wins == null) {
            _controls.update { it.copy(errorMessage = "Balance, Withdrawable, and Wins must be valid numbers.") }
            return
        }

        viewModelScope.launch {
            val result = repository.adminUpdatePlayer(
                targetUserId = userId,
                name = name,
                balance = balance,
                wins = wins,
                withdrawableBalance = withdrawable
            )
            result.onSuccess {
                _controls.update { it.copy(dialog = BackOfficeDialogState.None) }
            }.onFailure { err ->
                _controls.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to update player.") }
            }
        }
    }

    fun deletePlayer(userId: String) {
        viewModelScope.launch {
            val result = repository.adminDeletePlayer(userId)
            result.onSuccess {
                _controls.update { it.copy(dialog = BackOfficeDialogState.None) }
            }.onFailure { err ->
                _controls.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to delete player.") }
            }
        }
    }

    fun resolveWalletTransaction(
        tx: WalletTransaction,
        approve: Boolean,
        adminNote: String,
        payoutRef: String
    ) {
        viewModelScope.launch {
            val result = repository.adminResolveWalletTransaction(
                txModel = tx,
                approve = approve,
                adminNote = adminNote,
                payoutReference = payoutRef
            )
            result.onSuccess {
                _controls.update { it.copy(dialog = BackOfficeDialogState.None) }
            }.onFailure { err ->
                _controls.update {
                    it.copy(
                        dialog = BackOfficeDialogState.None,
                        errorMessage = err.localizedMessage ?: "Failed to process wallet transaction."
                    )
                }
            }
        }
    }

    class Factory(
        private val repository: FirestoreBingoRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BackOfficeViewModel(repository) as T
        }
    }

    private companion object {
        const val TAG = "BackOfficeVM"
    }
}
