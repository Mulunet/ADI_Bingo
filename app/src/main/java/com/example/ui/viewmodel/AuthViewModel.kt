package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.AuthResult
import com.example.data.repository.BingoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    PLAYER_LOGIN,
    PLAYER_REGISTER,
    ADMIN_LOGIN
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.PLAYER_LOGIN,
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class AuthViewModel(
    private val repository: BingoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun setMode(mode: AuthMode) {
        _uiState.update {
            it.copy(
                mode = mode,
                errorMessage = null,
                password = ""
            )
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, errorMessage = null) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun fillDemoCredentials() {
        val currentMode = _uiState.value.mode
        when (currentMode) {
            AuthMode.PLAYER_LOGIN -> _uiState.update {
                it.copy(email = "player@bingobigul.com", password = "Bingo123!", errorMessage = null)
            }
            AuthMode.ADMIN_LOGIN -> _uiState.update {
                it.copy(email = "testadmin@bingobigul.com", password = "Bingo!@#", errorMessage = null)
            }
            AuthMode.PLAYER_REGISTER -> Unit
        }
    }

    fun submit(onPlayerSuccess: () -> Unit, onAdminSuccess: () -> Unit) {
        val state = _uiState.value
        if (state.isLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (state.mode) {
                AuthMode.PLAYER_LOGIN -> {
                    when (val result = repository.loginPlayer(state.email, state.password)) {
                        is AuthResult.Success -> {
                            _uiState.update { it.copy(isLoading = false, password = "") }
                            onPlayerSuccess()
                        }
                        is AuthResult.Error -> {
                            _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                        }
                    }
                }
                AuthMode.PLAYER_REGISTER -> {
                    when (val result = repository.registerPlayer(state.name, state.email, state.password)) {
                        is AuthResult.Success -> {
                            _uiState.update { it.copy(isLoading = false, password = "") }
                            onPlayerSuccess()
                        }
                        is AuthResult.Error -> {
                            _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                        }
                    }
                }
                AuthMode.ADMIN_LOGIN -> {
                    when (val result = repository.loginAdmin(state.email, state.password)) {
                        is AuthResult.Success -> {
                            _uiState.update { it.copy(isLoading = false, password = "") }
                            onAdminSuccess()
                        }
                        is AuthResult.Error -> {
                            _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                        }
                    }
                }
            }
        }
    }

    class Factory(private val repository: BingoRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AuthViewModel(repository) as T
    }
}
