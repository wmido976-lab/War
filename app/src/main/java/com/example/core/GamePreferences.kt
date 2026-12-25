package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.siyadaDataStore: DataStore<Preferences> by preferencesDataStore(name = "siyada_prefs")

data class LocalPrefs(
    val language: String = "ar",
    val darkTheme: Boolean = true,
    val largeText: Boolean = false,
)

class GamePreferences(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("language")
    private val keyDarkTheme = booleanPreferencesKey("dark_theme")
    private val keyLargeText = booleanPreferencesKey("large_text")

    val prefsFlow: Flow<LocalPrefs> = context.siyadaDataStore.data.map { prefs ->
        LocalPrefs(
            language = prefs[keyLanguage] ?: "ar",
            darkTheme = prefs[keyDarkTheme] ?: true,
            largeText = prefs[keyLargeText] ?: false,
        )
    }

    suspend fun setLanguage(lang: String) {
        context.siyadaDataStore.edit { it[keyLanguage] = if (lang == "en") "en" else "ar" }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.siyadaDataStore.edit { it[keyDarkTheme] = enabled }
    }

    suspend fun setLargeText(enabled: Boolean) {
        context.siyadaDataStore.edit { it[keyLargeText] = enabled }
    }
}
