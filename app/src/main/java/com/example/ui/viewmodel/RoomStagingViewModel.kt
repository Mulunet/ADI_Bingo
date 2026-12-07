package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.BingoRoom
import com.example.data.repository.FirestoreBingoRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface RoomStagingUiState {
    data object Loading : RoomStagingUiState
    data class Ready(val room: BingoRoom) : RoomStagingUiState
    data class Error(val message: String) : RoomStagingUiState
}

class RoomStagingViewModel(
    private val repository: FirestoreBingoRepository,
    private val currentUserId: String,
    val roomCode: String,
    val cardCount: Int
) : ViewModel() {

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError

    private val _isStarting = MutableStateFlow(false)
    val isStarting: StateFlow<Boolean> = _isStarting

    val roomState: StateFlow<RoomStagingUiState> = repository.observeRoom(roomCode)
        .map<BingoRoom?, RoomStagingUiState> { room ->
            if (room == null) RoomStagingUiState.Error("Room $roomCode is no longer available.")
            else RoomStagingUiState.Ready(room)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing room $roomCode", rootError)
            emit(RoomStagingUiState.Error(rootError.localizedMessage ?: "Failed to observe room"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = RoomStagingUiState.Loading
        )

    fun startMatch() {
        val currentRoom = (roomState.value as? RoomStagingUiState.Ready)?.room ?: return
        if (currentRoom.hostId != currentUserId) return

        _isStarting.value = true
        viewModelScope.launch {
            val result = repository.startRoomCountdown(roomCode)
            _isStarting.value = false
            result.onFailure { err ->
                _actionError.value = err.localizedMessage ?: "Could not start match."
            }
        }
    }

    fun leaveOrCancelRoom(onBack: () -> Unit) {
        val currentRoom = (roomState.value as? RoomStagingUiState.Ready)?.room
        if (currentRoom != null && currentRoom.hostId == currentUserId && currentRoom.playerCount <= 1L) {
            viewModelScope.launch {
                repository.deleteWaitingRoom(roomCode)
                onBack()
            }
        } else {
            onBack()
        }
    }

    fun dismissError() {
        _actionError.value = null
    }

    class Factory(
        private val repository: FirestoreBingoRepository,
        private val currentUserId: String,
        private val roomCode: String,
        private val cardCount: Int
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RoomStagingViewModel(repository, currentUserId, roomCode, cardCount) as T
        }
    }

    private companion object {
        const val TAG = "RoomStagingVM"
    }
}
