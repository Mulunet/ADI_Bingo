package com.example.data.local

import android.content.Context
import com.example.data.model.CardSortCriteria
import com.example.data.model.DaubColorOption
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

    private val _cardGridColumns = MutableStateFlow(prefs.getInt(KEY_CARD_GRID_COLUMNS, 2).coerceIn(1, 4))
    val cardGridColumns: StateFlow<Int> = _cardGridColumns.asStateFlow()

    private val _daubColor = MutableStateFlow(
        DaubColorOption.fromKey(prefs.getString(KEY_DAUB_COLOR, DaubColorOption.CRIMSON.key))
    )
    val daubColor: StateFlow<DaubColorOption> = _daubColor.asStateFlow()

    private val _sortCriteria = MutableStateFlow(
        decodeSortCriteria(prefs.getString(KEY_SORT_CRITERIA, CardSortCriteria.MOST_CALLED.code))
    )
    val sortCriteria: StateFlow<List<CardSortCriteria>> = _sortCriteria.asStateFlow()

    private val _showMasterBoard = MutableStateFlow(prefs.getBoolean(KEY_SHOW_MASTER_BOARD, true))
    val showMasterBoard: StateFlow<Boolean> = _showMasterBoard.asStateFlow()

    private val _nonOverlappingSort = MutableStateFlow(prefs.getBoolean(KEY_NON_OVERLAPPING_SORT, false))
    val nonOverlappingSort: StateFlow<Boolean> = _nonOverlappingSort.asStateFlow()

    private val _hideUnregisteredCards = MutableStateFlow(prefs.getBoolean(KEY_HIDE_UNREGISTERED, false))
    val hideUnregisteredCards: StateFlow<Boolean> = _hideUnregisteredCards.asStateFlow()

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
        val clamped = columns.coerceIn(1, 4)
        prefs.edit().putInt(KEY_CARD_GRID_COLUMNS, clamped).apply()
        _cardGridColumns.value = clamped
    }

    fun setDaubColor(option: DaubColorOption) {
        prefs.edit().putString(KEY_DAUB_COLOR, option.key).apply()
        _daubColor.value = option
    }

    fun toggleSortCriterion(criterion: CardSortCriteria) {
        val current = _sortCriteria.value.toMutableList()
        if (criterion in current) {
            current.remove(criterion)
        } else if (current.size < 3) {
            current.add(criterion)
        } else {
            current.removeAt(0)
            current.add(criterion)
        }
        setSortCriteria(current)
    }

    fun clearSortCriteria() {
        setSortCriteria(emptyList())
    }

    fun selectClosestToBingoPreset() {
        setSortCriteria(listOf(CardSortCriteria.MOST_CALLED))
    }

    private fun setSortCriteria(list: List<CardSortCriteria>) {
        val trimmed = list.distinct().take(3)
        prefs.edit().putString(KEY_SORT_CRITERIA, trimmed.joinToString(",") { it.code }).apply()
        _sortCriteria.value = trimmed
    }

    fun toggleShowMasterBoard() {
        val next = !_showMasterBoard.value
        prefs.edit().putBoolean(KEY_SHOW_MASTER_BOARD, next).apply()
        _showMasterBoard.value = next
    }

    fun setNonOverlappingSort(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NON_OVERLAPPING_SORT, enabled).apply()
        _nonOverlappingSort.value = enabled
    }

    fun setHideUnregisteredCards(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_UNREGISTERED, enabled).apply()
        _hideUnregisteredCards.value = enabled
    }

    private fun decodeSortCriteria(raw: String?): List<CardSortCriteria> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(",").mapNotNull { CardSortCriteria.fromCode(it.trim()) }.distinct().take(3)
    }

    private companion object {
        const val PREFS_NAME = "bingo_bigul_prefs"
        const val KEY_LANGUAGE = "language_code"
        const val KEY_SOUND_ENABLED = "sound_enabled"
        const val KEY_HAPTICS_ENABLED = "haptics_enabled"
        const val KEY_AUTO_DAUB_ENABLED = "auto_daub_enabled"
        const val KEY_CARD_GRID_COLUMNS = "card_grid_columns"
        const val KEY_DAUB_COLOR = "daub_color"
        const val KEY_SORT_CRITERIA = "sort_criteria"
        const val KEY_SHOW_MASTER_BOARD = "show_master_board"
        const val KEY_NON_OVERLAPPING_SORT = "non_overlapping_sort"
        const val KEY_HIDE_UNREGISTERED = "hide_unregistered_cards"
    }
}
