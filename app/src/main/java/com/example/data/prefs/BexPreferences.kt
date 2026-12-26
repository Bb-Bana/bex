package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BexSettings
import com.example.data.model.SortOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bexDataStore by preferencesDataStore(name = "bex_settings")

class BexPreferences(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val SHOW_HIDDEN = booleanPreferencesKey("show_hidden")
        val GRID_VIEW = booleanPreferencesKey("grid_view")
        val DEFAULT_SORT = stringPreferencesKey("default_sort")
        val RESUME_PLAYBACK = booleanPreferencesKey("resume_playback")
        val GESTURE_CONTROLS = booleanPreferencesKey("gesture_controls")
        val SUBTITLE_FONT_SP = floatPreferencesKey("subtitle_font_sp")
    }

    val settingsFlow: Flow<BexSettings> = context.bexDataStore.data.map { prefs ->
        BexSettings(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            showHiddenFiles = prefs[Keys.SHOW_HIDDEN] ?: false,
            gridView = prefs[Keys.GRID_VIEW] ?: false,
            defaultSort = prefs[Keys.DEFAULT_SORT]?.let { name ->
                SortOption.entries.firstOrNull { it.name == name }
            } ?: SortOption.NAME_ASC,
            resumePlayback = prefs[Keys.RESUME_PLAYBACK] ?: true,
            gestureControls = prefs[Keys.GESTURE_CONTROLS] ?: true,
            subtitleFontSizeSp = prefs[Keys.SUBTITLE_FONT_SP] ?: 16f,
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.bexDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setShowHiddenFiles(enabled: Boolean) {
        context.bexDataStore.edit { it[Keys.SHOW_HIDDEN] = enabled }
    }

    suspend fun setGridView(enabled: Boolean) {
        context.bexDataStore.edit { it[Keys.GRID_VIEW] = enabled }
    }

    suspend fun setDefaultSort(sort: SortOption) {
        context.bexDataStore.edit { it[Keys.DEFAULT_SORT] = sort.name }
    }

    suspend fun setResumePlayback(enabled: Boolean) {
        context.bexDataStore.edit { it[Keys.RESUME_PLAYBACK] = enabled }
    }

    suspend fun setGestureControls(enabled: Boolean) {
        context.bexDataStore.edit { it[Keys.GESTURE_CONTROLS] = enabled }
    }

    suspend fun setSubtitleFontSize(sizeSp: Float) {
        context.bexDataStore.edit { it[Keys.SUBTITLE_FONT_SP] = sizeSp.coerceIn(12f, 28f) }
    }
}
