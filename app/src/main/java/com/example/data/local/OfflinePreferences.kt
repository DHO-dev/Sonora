package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sonoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "sonora_prefs")

class OfflinePreferences(context: Context) {
    private val appContext = context.applicationContext
    private val offlineModeKey = booleanPreferencesKey("offline_mode_enabled")
    private val favoriteGenresKey = stringSetPreferencesKey("favorite_genres")

    val offlineModeEnabled: Flow<Boolean> = appContext.sonoraDataStore.data
        .map { prefs -> prefs[offlineModeKey] ?: false }

    val favoriteGenres: Flow<List<String>> = appContext.sonoraDataStore.data
        .map { prefs ->
            val saved = prefs[favoriteGenresKey]
            if (saved.isNullOrEmpty()) listOf("Electronic", "Lo-Fi", "Chill") else saved.toList().sorted()
        }

    suspend fun setOfflineMode(enabled: Boolean) {
        appContext.sonoraDataStore.edit { prefs ->
            prefs[offlineModeKey] = enabled
        }
    }

    suspend fun setFavoriteGenres(genres: List<String>) {
        val cleaned = genres.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(15).toSet()
        appContext.sonoraDataStore.edit { prefs ->
            prefs[favoriteGenresKey] = cleaned
        }
    }
}
