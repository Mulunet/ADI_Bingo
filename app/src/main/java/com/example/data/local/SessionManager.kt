package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("bingo_bigul_session", Context.MODE_PRIVATE)

    private val _playerEmail = MutableStateFlow(prefs.getString(KEY_PLAYER_EMAIL, null))
    val playerEmail: StateFlow<String?> = _playerEmail.asStateFlow()

    private val _adminEmail = MutableStateFlow(prefs.getString(KEY_ADMIN_EMAIL, null))
    val adminEmail: StateFlow<String?> = _adminEmail.asStateFlow()

    fun setPlayerSession(email: String) {
        prefs.edit().putString(KEY_PLAYER_EMAIL, email).apply()
        _playerEmail.value = email
    }

    fun clearPlayerSession() {
        prefs.edit().remove(KEY_PLAYER_EMAIL).apply()
        _playerEmail.value = null
    }

    fun setAdminSession(email: String) {
        prefs.edit().putString(KEY_ADMIN_EMAIL, email).apply()
        _adminEmail.value = email
    }

    fun clearAdminSession() {
        prefs.edit().remove(KEY_ADMIN_EMAIL).apply()
        _adminEmail.value = null
    }

    companion object {
        private const val KEY_PLAYER_EMAIL = "player_email"
        private const val KEY_ADMIN_EMAIL = "admin_email"
    }
}
