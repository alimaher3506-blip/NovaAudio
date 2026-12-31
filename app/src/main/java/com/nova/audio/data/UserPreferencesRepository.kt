package com.nova.audio.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nova.audio.ui.theme.DEFAULT_THEME_GRADIENT_ID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

val Context.novaUserDataStore by preferencesDataStore(name = "nova_user_preferences")

/**
 * Single source of truth for user-owned preferences (favorites, playlists, active theme and the
 * library section layout) backed by Preferences DataStore. All writes hop to [Dispatchers.IO].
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

    /** Track ids per playlist, keyed by the lower-cased playlist name stored on disk. */
    val playlistTracks: Flow<Map<String, Set<Long>>> = appContext.novaUserDataStore.data.map { preferences ->
        preferences.asMap().mapNotNull { (key, value) ->
            val storedName = key.name
            if (!storedName.startsWith(PLAYLIST_TRACKS_PREFIX)) return@mapNotNull null
            val ids = (value as? Set<*>)
                .orEmpty()
                .mapNotNull { (it as? String)?.toLongOrNull() }
                .toSet()
            storedName.removePrefix(PLAYLIST_TRACKS_PREFIX) to ids
        }.toMap()
    }

    /** Id of the gradient the user picked; drives splash stage two and the app backgrounds. */
    val themeGradientId: Flow<String> = appContext.novaUserDataStore.data.map { preferences ->
        preferences[THEME_GRADIENT_ID]?.takeIf { it.isNotBlank() } ?: DEFAULT_THEME_GRADIENT_ID
    }

    /** Library section ids in the order the user arranged them; empty until customised. */
    val libraryTabOrder: Flow<List<String>> = appContext.novaUserDataStore.data.map { preferences ->
        preferences[LIBRARY_TAB_ORDER].orEmpty()
            .split(TAB_ORDER_SEPARATOR)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    /** Library section ids the user chose to hide from the compact pill strip. */
    val hiddenLibraryTabs: Flow<Set<String>> = appContext.novaUserDataStore.data.map { preferences ->
        preferences[HIDDEN_LIBRARY_TABS].orEmpty()
    }

    /** Library section the user last opened, restored on the next launch. */
    val selectedLibraryTab: Flow<String> = appContext.novaUserDataStore.data.map { preferences ->
        preferences[SELECTED_LIBRARY_TAB].orEmpty()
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

    suspend fun setThemeGradientId(id: String) {
        val trimmed = id.trim()
        if (trimmed.isEmpty()) return
        withContext(Dispatchers.IO) {
            appContext.novaUserDataStore.edit { preferences ->
                preferences[THEME_GRADIENT_ID] = trimmed
            }
        }
    }

    suspend fun setLibraryTabOrder(tabIds: List<String>) = withContext(Dispatchers.IO) {
        appContext.novaUserDataStore.edit { preferences ->
            preferences[LIBRARY_TAB_ORDER] = tabIds.joinToString(TAB_ORDER_SEPARATOR)
        }
    }

    suspend fun setTabVisible(tabId: String, visible: Boolean) = withContext(Dispatchers.IO) {
        appContext.novaUserDataStore.edit { preferences ->
            val hidden = preferences[HIDDEN_LIBRARY_TABS].orEmpty().toMutableSet()
            if (visible) hidden.remove(tabId) else hidden.add(tabId)
            val order = preferences[LIBRARY_TAB_ORDER].orEmpty()
                .split(TAB_ORDER_SEPARATOR)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableList()
            if (visible && tabId !in order) order.add(tabId)
            preferences[HIDDEN_LIBRARY_TABS] = hidden
            preferences[LIBRARY_TAB_ORDER] = order.joinToString(TAB_ORDER_SEPARATOR)
        }
    }

    suspend fun setSelectedLibraryTab(tabId: String) = withContext(Dispatchers.IO) {
        appContext.novaUserDataStore.edit { preferences ->
            preferences[SELECTED_LIBRARY_TAB] = tabId
        }
    }

    private fun playlistTracksKey(name: String) =
        stringSetPreferencesKey("$PLAYLIST_TRACKS_PREFIX${name.lowercase()}")

    private companion object {
        const val PLAYLIST_TRACKS_PREFIX = "playlist_tracks_"
        const val TAB_ORDER_SEPARATOR = ","

        val FAVORITE_IDS = stringSetPreferencesKey("favorite_ids")
        val PLAYLIST_NAMES = stringSetPreferencesKey("playlist_names")
        val THEME_GRADIENT_ID = stringPreferencesKey("theme_gradient_id")
        val LIBRARY_TAB_ORDER = stringPreferencesKey("library_tab_order")
        val HIDDEN_LIBRARY_TABS = stringSetPreferencesKey("library_hidden_tabs")
        val SELECTED_LIBRARY_TAB = stringPreferencesKey("library_selected_tab")
    }
}
