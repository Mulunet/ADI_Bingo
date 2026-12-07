package com.example.ui.viewmodel

import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LobbyActionState(
    val selectedMode: GameMode = GameMode.MULTIPLAYER,
    val selectedCardCount: Int = 2,
    val roomCodeInput: String = "",
    val createPublicRoom: Boolean = true,
    val showCreateRoomDialog: Boolean = false,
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

    fun selectCardCount(count: Int) {
        _actionState.update {
            it.copy(
                selectedCardCount = count.coerceIn(1, GameConfig.MAX_CARDS),
                errorMessage = null
            )
        }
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

    fun setCreatePublicRoom(isPublic: Boolean) {
        _actionState.update { it.copy(createPublicRoom = isPublic) }
    }

    fun dismissInsufficientBalanceDialog() {
        _actionState.update { it.copy(showInsufficientBalanceDialog = false) }
    }

    fun dismissError() {
        _actionState.update { it.copy(errorMessage = null) }
    }

    fun startSoloRound(onNavigateToGame: (GameMode, Int) -> Unit) {
        val state = _actionState.value
        val currentProfile = (dataState.value as? LobbyDataState.Success)?.profile ?: return
        val cost = (state.selectedCardCount * GameConfig.CARD_PRICE).toLong()
        if (currentProfile.balance < cost) {
            _actionState.update { it.copy(showInsufficientBalanceDialog = true) }
            return
        }

        _actionState.update { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.deductSoloBuyIn(state.selectedCardCount)
            _actionState.update { it.copy(isSubmitting = false) }
            if (result.isSuccess) {
                onNavigateToGame(state.selectedMode, state.selectedCardCount)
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
        val cost = (state.selectedCardCount * GameConfig.CARD_PRICE).toLong()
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
                publicRoom = state.createPublicRoom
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
        onJoined: (roomCode: String, cardCount: Int) -> Unit
    ) {
        val state = _actionState.value
        val currentProfile = (dataState.value as? LobbyDataState.Success)?.profile ?: return
        val cleanCode = roomCode.trim().uppercase()
        if (cleanCode.length != 6) {
            _actionState.update { it.copy(errorMessage = "Enter a valid 6-character room code.") }
            return
        }
        val cost = (state.selectedCardCount * GameConfig.CARD_PRICE).toLong()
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
