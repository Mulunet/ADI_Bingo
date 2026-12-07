package com.example.data.local

import android.content.Context
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val defaultLanguage = when (Locale.getDefault().language) {
        "ti" -> AppLanguage.TIGRINYA
        "am" -> AppLanguage.AMHARIC
        else -> AppLanguage.ENGLISH
    }

    private val _language = MutableStateFlow(
        AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, defaultLanguage.code))
    )
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _soundEnabled = MutableStateFlow(prefs.getBoolean(KEY_SOUND_ENABLED, true))
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _hapticsEnabled = MutableStateFlow(prefs.getBoolean(KEY_HAPTICS_ENABLED, true))
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    private val _autoDaubEnabled = MutableStateFlow(prefs.getBoolean(KEY_AUTO_DAUB_ENABLED, false))
    val autoDaubEnabled: StateFlow<Boolean> = _autoDaubEnabled.asStateFlow()

    private val _cardGridColumns = MutableStateFlow(prefs.getInt(KEY_CARD_GRID_COLUMNS, 2).coerceIn(1, 3))
    val cardGridColumns: StateFlow<Int> = _cardGridColumns.asStateFlow()

    fun setLanguage(lang: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, lang.code).apply()
        _language.value = lang
    }

    fun toggleLanguage() {
        val next = when (_language.value) {
            AppLanguage.ENGLISH -> AppLanguage.TIGRINYA
            AppLanguage.TIGRINYA -> AppLanguage.AMHARIC
            AppLanguage.AMHARIC -> AppLanguage.ENGLISH
        }
        setLanguage(next)
    }

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
        _soundEnabled.value = enabled
    }

    fun setHapticsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTICS_ENABLED, enabled).apply()
        _hapticsEnabled.value = enabled
    }

    fun setAutoDaubEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_DAUB_ENABLED, enabled).apply()
        _autoDaubEnabled.value = enabled
    }

    fun setCardGridColumns(columns: Int) {
        val clamped = columns.coerceIn(1, 3)
        prefs.edit().putInt(KEY_CARD_GRID_COLUMNS, clamped).apply()
        _cardGridColumns.value = clamped
    }

    private companion object {
        const val PREFS_NAME = "bingo_bigul_prefs"
        const val KEY_LANGUAGE = "language_code"
        const val KEY_SOUND_ENABLED = "sound_enabled"
        const val KEY_HAPTICS_ENABLED = "haptics_enabled"
        const val KEY_AUTO_DAUB_ENABLED = "auto_daub_enabled"
        const val KEY_CARD_GRID_COLUMNS = "card_grid_columns"
    }
}
