package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.zyvoraPreferences by preferencesDataStore(name = "zyvora_preferences")

class ThemePreferences(private val context: Context) {
    private val darkModeKey = booleanPreferencesKey("dark_mode_enabled")

    // Default to ZYVORA's signature futuristic dark navy theme
    val isDarkMode: Flow<Boolean> = context.applicationContext.zyvoraPreferences.data
        .map { prefs -> prefs[darkModeKey] ?: true }

    suspend fun setDarkMode(enabled: Boolean) {
        context.applicationContext.zyvoraPreferences.edit { prefs ->
            prefs[darkModeKey] = enabled
        }
    }
}
