package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "doc_toolkit_prefs")

class ToolkitPreferences(private val context: Context) {
    private val darkModeKey = booleanPreferencesKey("dark_mode_v2")
    private val favoritesKey = stringSetPreferencesKey("favorite_tools")
    private val recentToolsKey = stringPreferencesKey("recent_tools_csv")

    // Default to refined Warm Alabaster light theme; Midnight Obsidian dark mode is one tap away
    val isDarkMode: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[darkModeKey] ?: false
    }

    val favoriteToolIds: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[favoritesKey] ?: emptySet()
    }

    val recentToolIds: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[recentToolsKey].orEmpty()
        if (raw.isBlank()) emptyList() else raw.split(",").filter { it.isNotBlank() }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[darkModeKey] = enabled
        }
    }

    suspend fun toggleFavorite(toolId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[favoritesKey] ?: emptySet()
            prefs[favoritesKey] = if (toolId in current) current - toolId else current + toolId
        }
    }

    suspend fun recordRecentTool(toolId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[recentToolsKey].orEmpty()
                .split(",")
                .filter { it.isNotBlank() && it != toolId }
            val updated = (listOf(toolId) + current).take(6)
            prefs[recentToolsKey] = updated.joinToString(",")
        }
    }
}
