package com.nova.audio.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

val Context.novaUserDataStore by preferencesDataStore(name = "nova_user_preferences")

/**
 * Single source of truth for user-owned preferences (favorites and playlists) backed by
 * Preferences DataStore. All writes hop to [Dispatchers.IO].
 */
class UserPreferencesRepository(context: Context) {

    private val appContext = context.applicationContext

    val favoriteIds: Flow<Set<Long>> = appContext.novaUserDataStore.data.map { preferences ->
        preferences[FAVORITE_IDS].orEmpty()
            .mapNotNull { it.toLongOrNull() }
            .toSet()
    }

    val playlists: Flow<List<String>> = appContext.novaUserDataStore.data.map { preferences ->
        preferences[PLAYLIST_NAMES].orEmpty()
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
    }

    /** Track ids per playlist, resolved against the same store so playlists can be played back. */
    val playlistContents: Flow<Map<String, Set<Long>>> = appContext.novaUserDataStore.data.map { preferences ->
        preferences[PLAYLIST_NAMES].orEmpty()
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
            .associateWith { name ->
                preferences[playlistTracksKey(name)].orEmpty()
                    .mapNotNull { it.toLongOrNull() }
                    .toSet()
            }
    }

    suspend fun setFavorites(ids: Set<Long>) = withContext(Dispatchers.IO) {
        appContext.novaUserDataStore.edit { preferences ->
            preferences[FAVORITE_IDS] = ids.map(Long::toString).toSet()
        }
    }

    suspend fun toggleFavorite(id: Long) = withContext(Dispatchers.IO) {
        appContext.novaUserDataStore.edit { preferences ->
            val current = preferences[FAVORITE_IDS].orEmpty().toMutableSet()
            if (!current.add(id.toString())) current.remove(id.toString())
            preferences[FAVORITE_IDS] = current
        }
    }

    suspend fun createPlaylist(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        withContext(Dispatchers.IO) {
            appContext.novaUserDataStore.edit { preferences ->
                preferences[PLAYLIST_NAMES] = preferences[PLAYLIST_NAMES].orEmpty() + trimmed
            }
        }
    }

    suspend fun addTracksToPlaylist(name: String, trackIds: Set<Long>) {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || trackIds.isEmpty()) return
        withContext(Dispatchers.IO) {
            appContext.novaUserDataStore.edit { preferences ->
                preferences[PLAYLIST_NAMES] = preferences[PLAYLIST_NAMES].orEmpty() + trimmed
                val key = playlistTracksKey(trimmed)
                val existing = preferences[key].orEmpty()
                preferences[key] = existing + trackIds.map(Long::toString)
            }
        }
    }

    private fun playlistTracksKey(name: String) = stringSetPreferencesKey("playlist_tracks_${name.lowercase()}")

    private companion object {
        val FAVORITE_IDS = stringSetPreferencesKey("favorite_ids")
        val PLAYLIST_NAMES = stringSetPreferencesKey("playlist_names")
    }
}
