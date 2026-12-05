package com.mh.surprisebox.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mh.surprisebox.domain.model.AppThemeMode
import com.mh.surprisebox.domain.model.SettingsState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.io.IOException

private const val SETTINGS_DATASTORE_NAME = "surprise_box_settings"

val Context.surpriseBoxSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = SETTINGS_DATASTORE_NAME
)

interface SettingsRepository {
    val settingsFlow: Flow<SettingsState>
    suspend fun updateThemeMode(mode: AppThemeMode)
    suspend fun setSoundEnabled(enabled: Boolean)
    suspend fun setVibrationEnabled(enabled: Boolean)
    suspend fun setReduceMotion(enabled: Boolean)
}

class LocalSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
    }

    override val settingsFlow: Flow<SettingsState> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val defaults = SettingsState()
            val storedThemeName = preferences[Keys.THEME_MODE]
            val themeMode = storedThemeName?.let { raw ->
                AppThemeMode.entries.firstOrNull { it.name == raw }
            } ?: defaults.themeMode

            SettingsState(
                themeMode = themeMode,
                soundEnabled = preferences[Keys.SOUND_ENABLED] ?: defaults.soundEnabled,
                vibrationEnabled = preferences[Keys.VIBRATION_ENABLED] ?: defaults.vibrationEnabled,
                reduceMotion = preferences[Keys.REDUCE_MOTION] ?: defaults.reduceMotion,
            )
        }

    override suspend fun updateThemeMode(mode: AppThemeMode) {
        dataStore.edit { preferences ->
            preferences[Keys.THEME_MODE] = mode.name
        }
    }

    override suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.SOUND_ENABLED] = enabled
        }
    }

    override suspend fun setVibrationEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.VIBRATION_ENABLED] = enabled
        }
    }

    override suspend fun setReduceMotion(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.REDUCE_MOTION] = enabled
        }
    }
}

class InMemorySettingsRepository(
    initial: SettingsState = SettingsState(),
) : SettingsRepository {

    private val state = MutableStateFlow(initial)
    override val settingsFlow: Flow<SettingsState> = state

    override suspend fun updateThemeMode(mode: AppThemeMode) {
        state.update { it.copy(themeMode = mode) }
    }

    override suspend fun setSoundEnabled(enabled: Boolean) {
        state.update { it.copy(soundEnabled = enabled) }
    }

    override suspend fun setVibrationEnabled(enabled: Boolean) {
        state.update { it.copy(vibrationEnabled = enabled) }
    }

    override suspend fun setReduceMotion(enabled: Boolean) {
        state.update { it.copy(reduceMotion = enabled) }
    }
}
