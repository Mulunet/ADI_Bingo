package com.example.ui.viewmodel

import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.BingoGameType
import com.example.data.model.BingoRoom
import com.example.data.model.GameConfig
import com.example.data.model.GameMode
import com.example.data.model.RoundRecord
import com.example.data.model.UserProfile
import com.example.data.repository.FirestoreBingoRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LobbyActionState(
    val selectedMode: GameMode = GameMode.MULTIPLAYER,
    val selectedGameType: BingoGameType = BingoGameType.HALF_HOUSE,
    val selectedStake: Int = GameConfig.MIN_CARD_PRICE,
    val selectedCardCount: Int = 2,
    val pickedCardNumbers: List<Int> = emptyList(),
    val showCardPickerDialog: Boolean = false,
    val roomCodeInput: String = "",
    val createPublicRoom: Boolean = true,
    val showCreateRoomDialog: Boolean = false,
    val showRulesDialog: Boolean = false,
    val showInsufficientBalanceDialog: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

sealed interface LobbyDataState {
    data object Loading : LobbyDataState
    data class Success(
        val profile: UserProfile?,
        val isAdmin: Boolean,
        val publicRooms: List<BingoRoom>,
        val recentRounds: List<RoundRecord>
    ) : LobbyDataState

    data class Error(val message: String) : LobbyDataState
}

class LobbyViewModel(
    private val repository: FirestoreBingoRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _actionState = MutableStateFlow(LobbyActionState())
    val actionState: StateFlow<LobbyActionState> = _actionState

    val dataState: StateFlow<LobbyDataState> = combine(
        repository.observeUserProfile(currentUserId),
        repository.observeIsAdmin(currentUserId),
        repository.observePublicWaitingRooms(),
        repository.observeUserRounds(currentUserId)
    ) { profile, isAdmin, publicRooms, rounds ->
        LobbyDataState.Success(
            profile = profile,
            isAdmin = isAdmin,
            publicRooms = publicRooms,
            recentRounds = rounds
        ) as LobbyDataState
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing lobby streams", rootError)
        emit(LobbyDataState.Error(rootError.localizedMessage ?: "Failed to load lobby data"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = LobbyDataState.Loading
    )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
        }
    }

    fun selectMode(mode: GameMode) {
        _actionState.update { it.copy(selectedMode = mode, errorMessage = null) }
    }

    fun selectGameType(gameType: BingoGameType) {
        _actionState.update { it.copy(selectedGameType = gameType, errorMessage = null) }
    }

    fun selectStake(stake: Int) {
        val valid = if (stake in GameConfig.STAKE_TIERS) stake else GameConfig.MIN_CARD_PRICE
        _actionState.update { it.copy(selectedStake = valid, errorMessage = null) }
    }

    fun selectCardCount(count: Int) {
        val safeCount = count.coerceIn(1, GameConfig.MAX_CARDS)
        _actionState.update { current ->
            val trimmedPicked = if (current.pickedCardNumbers.isNotEmpty() && safeCount != current.pickedCardNumbers.size) {
                emptyList()
            } else {
                current.pickedCardNumbers
            }
            current.copy(
                selectedCardCount = safeCount,
                pickedCardNumbers = trimmedPicked,
                errorMessage = null
            )
        }
    }

    fun openCardPickerDialog() {
        _actionState.update { it.copy(showCardPickerDialog = true, errorMessage = null) }
    }

    fun dismissCardPickerDialog() {
        _actionState.update { it.copy(showCardPickerDialog = false) }
    }

    fun togglePickedCardNumber(cardNumber: Int) {
        _actionState.update { current ->
            val exists = cardNumber in current.pickedCardNumbers
            val updated = when {
                exists -> current.pickedCardNumbers.filterNot { it == cardNumber }
                current.pickedCardNumbers.size < GameConfig.MAX_CARDS -> current.pickedCardNumbers + cardNumber
                else -> current.pickedCardNumbers
            }
            current.copy(
                pickedCardNumbers = updated,
                selectedCardCount = if (updated.isNotEmpty()) updated.size else current.selectedCardCount
            )
        }
    }

    fun clearPickedCardNumbers() {
        _actionState.update { it.copy(pickedCardNumbers = emptyList()) }
    }

    fun onRoomCodeInputChange(value: String) {
        val clean = value.uppercase().filter { it.isLetterOrDigit() }.take(6)
        _actionState.update { it.copy(roomCodeInput = clean, errorMessage = null) }
    }

    fun openCreateRoomDialog() {
        _actionState.update { it.copy(showCreateRoomDialog = true, errorMessage = null) }
    }

    fun dismissCreateRoomDialog() {
        _actionState.update { it.copy(showCreateRoomDialog = false) }
    }

    fun openRulesDialog() {
        _actionState.update { it.copy(showRulesDialog = true) }
    }

    fun dismissRulesDialog() {
        _actionState.update { it.copy(showRulesDialog = false) }
    }

    fun setCreatePublicRoom(isPublic: Boolean) {
        _actionState.update { it.copy(createPublicRoom = isPublic) }
    }

    fun dismissInsufficientBalanceDialog() {
        _actionState.update { it.copy(showInsufficientBalanceDialog = false) }
    }

    fun dismissError() {
        _actionState.update { it.copy(errorMessage = null) }
    }

    fun startSoloRound(onNavigateToGame: (GameMode, BingoGameType, Int, Int, String) -> Unit) {
        val state = _actionState.value
        val currentProfile = (dataState.value as? LobbyDataState.Success)?.profile ?: return
        val cost = (state.selectedCardCount * state.selectedStake).toLong()
        if (currentProfile.balance < cost) {
            _actionState.update { it.copy(showInsufficientBalanceDialog = true) }
            return
        }

        _actionState.update { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.deductSoloBuyIn(
                cardCount = state.selectedCardCount,
                stakePerCard = state.selectedStake
            )
            _actionState.update { it.copy(isSubmitting = false) }
            if (result.isSuccess) {
                onNavigateToGame(
                    state.selectedMode,
                    state.selectedGameType,
                    state.selectedStake,
                    state.selectedCardCount,
                    state.pickedCardNumbers.joinToString(",")
                )
            } else {
                val msg = result.exceptionOrNull()?.localizedMessage ?: "Could not start round."
                if (msg.contains("Insufficient", ignoreCase = true)) {
                    _actionState.update { it.copy(showInsufficientBalanceDialog = true) }
                } else {
                    _actionState.update { it.copy(errorMessage = msg) }
                }
            }
        }
    }

    fun createMultiplayerRoom(onRoomReady: (roomCode: String, cardCount: Int) -> Unit) {
        val state = _actionState.value
        val currentProfile = (dataState.value as? LobbyDataState.Success)?.profile ?: return
        val cost = (state.selectedCardCount * state.selectedStake).toLong()
        if (currentProfile.balance < cost) {
            _actionState.update {
                it.copy(showCreateRoomDialog = false, showInsufficientBalanceDialog = true)
            }
            return
        }

        _actionState.update { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.createRoom(
                hostName = currentProfile.name,
                cardCount = state.selectedCardCount,
                publicRoom = state.createPublicRoom,
                gameType = state.selectedGameType,
                cardPrice = state.selectedStake
            )
            _actionState.update {
                it.copy(isSubmitting = false, showCreateRoomDialog = false)
            }
            result.onSuccess { roomCode ->
                onRoomReady(roomCode, state.selectedCardCount)
            }.onFailure { err ->
                _actionState.update {
                    it.copy(errorMessage = err.localizedMessage ?: "Failed to create room.")
                }
            }
        }
    }

    fun joinMultiplayerRoom(
        roomCode: String,
        expectedRoomStake: Long = GameConfig.MIN_CARD_PRICE.toLong(),
        onJoined: (roomCode: String, cardCount: Int) -> Unit
    ) {
        val state = _actionState.value
        val currentProfile = (dataState.value as? LobbyDataState.Success)?.profile ?: return
        val cleanCode = roomCode.trim().uppercase()
        if (cleanCode.length != 6) {
            _actionState.update { it.copy(errorMessage = "Enter a valid 6-character room code.") }
            return
        }
        val cost = state.selectedCardCount.toLong() * expectedRoomStake.coerceAtLeast(GameConfig.MIN_CARD_PRICE.toLong())
        if (currentProfile.balance < cost) {
            _actionState.update { it.copy(showInsufficientBalanceDialog = true) }
            return
        }

        _actionState.update { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.joinRoom(
                displayName = currentProfile.name,
                roomCode = cleanCode,
                cardCount = state.selectedCardCount
            )
            _actionState.update { it.copy(isSubmitting = false) }
            result.onSuccess { joinedRoom ->
                val actualCount = joinedRoom.rosterEntries()
                    .firstOrNull { it.uid == currentUserId }
                    ?.cardCount
                    ?: state.selectedCardCount
                onJoined(joinedRoom.roomCode, actualCount)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Failed to join room."
                if (msg.contains("Insufficient", ignoreCase = true)) {
                    _actionState.update { it.copy(showInsufficientBalanceDialog = true) }
                } else {
                    _actionState.update { it.copy(errorMessage = msg) }
                }
            }
        }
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

    class Factory(
        private val repository: FirestoreBingoRepository,
        private val currentUserId: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LobbyViewModel(repository, currentUserId) as T
        }
    }

    private companion object {
        const val TAG = "LobbyVM"
    }
}
