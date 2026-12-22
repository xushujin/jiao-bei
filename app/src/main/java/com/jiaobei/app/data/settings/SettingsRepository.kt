package com.jiaobei.app.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Single source of truth for theme, shake sensing and haptics. */
class SettingsRepository(
    private val dataStore: DataStore<Preferences>,
) {
    val settings: Flow<AppSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            AppSettings(
                theme = ThemeId.fromStorageKey(preferences[KEY_THEME]),
                shakeEnabled = preferences[KEY_SHAKE] ?: true,
                hapticsEnabled = preferences[KEY_HAPTICS] ?: true,
            )
        }
        .distinctUntilChanged()

    suspend fun setTheme(theme: ThemeId) {
        dataStore.edit { it[KEY_THEME] = theme.storageKey }
    }

    suspend fun setShakeEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_SHAKE] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_HAPTICS] = enabled }
    }

    companion object {
        const val FILE_NAME: String = "jiaobei_settings"

        private val KEY_THEME = stringPreferencesKey("theme")
        private val KEY_SHAKE = booleanPreferencesKey("shake_enabled")
        private val KEY_HAPTICS = booleanPreferencesKey("haptics_enabled")

        fun create(context: Context): SettingsRepository {
            val appContext = context.applicationContext
            val dataStore = PreferenceDataStoreFactory.create(
                produceFile = { appContext.preferencesDataStoreFile(FILE_NAME) },
            )
            return SettingsRepository(dataStore)
        }
    }
}