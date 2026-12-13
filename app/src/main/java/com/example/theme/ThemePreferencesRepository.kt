package com.example.theme

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vibeUpDataStore: DataStore<Preferences> by preferencesDataStore(name = "vibeup_settings")

class ThemePreferencesRepository(private val context: Context) {
  private val darkModeKey = booleanPreferencesKey("dark_mode_enabled")

  val isDarkModeFlow: Flow<Boolean> =
    context.vibeUpDataStore.data.map { prefs -> prefs[darkModeKey] ?: false }

  suspend fun setDarkMode(enabled: Boolean) {
    context.vibeUpDataStore.edit { prefs -> prefs[darkModeKey] = enabled }
  }
}
