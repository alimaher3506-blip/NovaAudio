package com.nova.audio.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nova.audio.ui.theme.DEFAULT_NOVA_THEME_ID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

val Context.novaUserDataStore by preferencesDataStore(name = "nova_user_preferences")

/** Stable keys for the library tabs so the persisted order survives label changes. */
object NovaTabKeys {
    const val ALL = "all"
    const val FAVORITES = "favorites"
    const val PLAYLISTS = "playlists"
    const val COLLECTIONS = "collections"
    const val FOLDERS = "folders"

    val DEFAULT_ORDER: List<String> = listOf(ALL, FAVORITES, PLAYLISTS, COLLECTIONS, FOLDERS)
}

/** Every user owned UI preference in one immutable snapshot. */
data class NovaUiPreferences(
    val themeId: Int = DEFAULT_NOVA_THEME_ID,
    val tabOrder: List<String> = NovaTabKeys.DEFAULT_ORDER,
    val hiddenTabs: Set<String> = emptySet(),
    val autoPlayNext: Boolean = true,
    val ignoreShortAudio: Boolean = false,
    val defaultSleepTimerMs: Long = 0L,
    val miniPlayerOffsetDp: Float = 0f,
    val miniPlayerCollapsed: Boolean = false,
)

/**
 * Single source of truth for user-owned preferences (favorites, playlists, theme, library tabs
 * and playback defaults) backed by Preferences DataStore. All writes hop to [Dispatchers.IO].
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

    /** Persistent id -> track id mapping for every playlist. Keys are lowercase playlist names. */
    val playlistTracks: Flow<Map<String, Set<Long>>> =
        appContext.novaUserDataStore.data.map { preferences ->
            preferences.asMap().entries
                .filter { (key, _) -> key.name.startsWith(PLAYLIST_TRACKS_PREFIX) }
                .associate { (key, value) ->
                    key.name.removePrefix(PLAYLIST_TRACKS_PREFIX) to
                        (value as? Set<*>)?.mapNotNull { it?.toString()?.toLongOrNull() }?.toSet().orEmpty()
                }
        }

    /** Track that was playing when the process last stopped, or `-1L` when nothing has played yet. */
    val lastPlayedTrackId: Flow<Long> = appContext.novaUserDataStore.data.map { preferences ->
        preferences[LAST_PLAYED_TRACK_ID] ?: NO_TRACK
    }

    /** Resume offset for [lastPlayedTrackId], written on pause, on stop and every 5s of playback. */
    val lastPlayedPositionMs: Flow<Long> = appContext.novaUserDataStore.data.map { preferences ->
        preferences[LAST_PLAYED_POSITION_MS] ?: 0L
    }

    /** Up to [MAX_RECENT_TRACKS] unique ids, newest first. */
    val recentTrackIds: Flow<List<Long>> = appContext.novaUserDataStore.data.map { preferences ->
        decodeTrackIds(preferences[RECENT_TRACK_IDS])
    }

    val sortOption: Flow<String> = appContext.novaUserDataStore.data.map { preferences ->
        preferences[SORT_OPTION] ?: DEFAULT_SORT_OPTION
    }

    val uiPreferences: Flow<NovaUiPreferences> = appContext.novaUserDataStore.data.map { preferences ->
        NovaUiPreferences(
            themeId = preferences[THEME_ID] ?: DEFAULT_NOVA_THEME_ID,
            tabOrder = normalizeTabOrder(preferences[TAB_ORDER]),
            hiddenTabs = preferences[HIDDEN_TABS].orEmpty(),
            autoPlayNext = preferences[AUTO_PLAY_NEXT] ?: true,
            ignoreShortAudio = preferences[IGNORE_SHORT_AUDIO] ?: false,
            defaultSleepTimerMs = preferences[DEFAULT_SLEEP_TIMER] ?: 0L,
            miniPlayerOffsetDp = preferences[MINI_PLAYER_OFFSET_DP] ?: 0f,
            miniPlayerCollapsed = preferences[MINI_PLAYER_COLLAPSED] ?: false,
        )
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

    /** Remembers the freshly started track and moves it to the front of the recent history. */
    suspend fun recordPlayedTrack(trackId: Long) = withContext(Dispatchers.IO) {
        appContext.novaUserDataStore.edit { preferences ->
            preferences[LAST_PLAYED_TRACK_ID] = trackId
            preferences[LAST_PLAYED_POSITION_MS] = 0L
            val recent = buildList {
                add(trackId)
                addAll(decodeTrackIds(preferences[RECENT_TRACK_IDS]).filterNot { it == trackId })
            }.take(MAX_RECENT_TRACKS)
            preferences[RECENT_TRACK_IDS] = recent.joinToString(TRACK_ID_SEPARATOR)
        }
    }

    suspend fun setLastPlayedPositionMs(positionMs: Long) = withContext(Dispatchers.IO) {
        appContext.novaUserDataStore.edit { preferences ->
            preferences[LAST_PLAYED_POSITION_MS] = positionMs.coerceAtLeast(0L)
        }
    }

    suspend fun setSortOption(option: String) = withContext(Dispatchers.IO) {
        appContext.novaUserDataStore.edit { preferences ->
            preferences[SORT_OPTION] = option
        }
    }

    /** Renames a playlist, carrying every track mapping over to the new name. */
    suspend fun renamePlaylist(oldName: String, newName: String) {
        val from = oldName.trim()
        val to = newName.trim()
        if (from.isEmpty() || to.isEmpty() || from == to) return
        withContext(Dispatchers.IO) {
            appContext.novaUserDataStore.edit { preferences ->
                val names = preferences[PLAYLIST_NAMES].orEmpty().toMutableSet()
                if (!names.remove(from)) return@edit
                names.add(to)
                preferences[PLAYLIST_NAMES] = names
                val oldKey = playlistTracksKey(from)
                val newKey = playlistTracksKey(to)
                if (oldKey != newKey) {
                    val moved = preferences[oldKey].orEmpty()
                    preferences.remove(oldKey)
                    if (moved.isNotEmpty()) {
                        preferences[newKey] = preferences[newKey].orEmpty() + moved
                    }
                }
            }
        }
    }

    suspend fun deletePlaylist(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        withContext(Dispatchers.IO) {
            appContext.novaUserDataStore.edit { preferences ->
                val names = preferences[PLAYLIST_NAMES].orEmpty().toMutableSet()
                if (names.remove(trimmed)) preferences[PLAYLIST_NAMES] = names
                preferences.remove(playlistTracksKey(trimmed))
            }
        }
    }

    suspend fun setThemeId(id: Int) = withContext(Dispatchers.IO) {
        appContext.novaUserDataStore.edit { preferences ->
            preferences[THEME_ID] = id
        }
    }

    suspend fun setTabOrder(order: List<String>) = withContext(Dispatchers.IO) {
        appContext.novaUserDataStore.edit { preferences ->
            preferences[TAB_ORDER] = normalizeTabOrder(order).joinToString(",")
        }
    }

    suspend fun setTabHidden(key: String, hidden: Boolean) = withContext(Dispatchers.IO) {
        appContext.novaUserDataStore.edit { preferences ->
            val current = preferences[HIDDEN_TABS].orEmpty().toMutableSet()
            if (hidden) current += key else current -= key
            preferences[HIDDEN_TABS] = current
        }
    }

    suspend fun setAutoPlayNext(enabled: Boolean) = withContext(Dispatchers.IO) {
        appContext.novaUserDataStore.edit { preferences ->
            preferences[AUTO_PLAY_NEXT] = enabled
        }
    }

    suspend fun setIgnoreShortAudio(enabled: Boolean) = withContext(Dispatchers.IO) {
        appContext.novaUserDataStore.edit { preferences ->
            preferences[IGNORE_SHORT_AUDIO] = enabled
        }
    }

    suspend fun setDefaultSleepTimer(durationMs: Long) = withContext(Dispatchers.IO) {
        appContext.novaUserDataStore.edit { preferences ->
            preferences[DEFAULT_SLEEP_TIMER] = durationMs.coerceAtLeast(0L)
        }
    }

    suspend fun setMiniPlayerOffsetDp(offsetDp: Float) = withContext(Dispatchers.IO) {
        appContext.novaUserDataStore.edit { preferences ->
            preferences[MINI_PLAYER_OFFSET_DP] = offsetDp.coerceIn(0f, 260f)
        }
    }

    suspend fun setMiniPlayerCollapsed(collapsed: Boolean) = withContext(Dispatchers.IO) {
        appContext.novaUserDataStore.edit { preferences ->
            preferences[MINI_PLAYER_COLLAPSED] = collapsed
        }
    }

    private fun playlistTracksKey(name: String) = stringSetPreferencesKey("playlist_tracks_${name.lowercase()}")

    private fun decodeTrackIds(raw: String?): List<Long> = raw
        ?.split(TRACK_ID_SEPARATOR)
        ?.mapNotNull { it.trim().toLongOrNull() }
        ?.distinct()
        .orEmpty()

    private companion object {
        val FAVORITE_IDS = stringSetPreferencesKey("favorite_ids")
        val PLAYLIST_NAMES = stringSetPreferencesKey("playlist_names")
        val THEME_ID = intPreferencesKey("theme_id")
        val TAB_ORDER = stringPreferencesKey("tab_order")
        val HIDDEN_TABS = stringSetPreferencesKey("hidden_tabs")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val IGNORE_SHORT_AUDIO = booleanPreferencesKey("ignore_short_audio")
        val DEFAULT_SLEEP_TIMER = longPreferencesKey("default_sleep_timer")
        val MINI_PLAYER_OFFSET_DP = floatPreferencesKey("mini_player_offset_dp")
        val MINI_PLAYER_COLLAPSED = booleanPreferencesKey("mini_player_collapsed")
        val LAST_PLAYED_TRACK_ID = longPreferencesKey("last_played_track_id")
        val LAST_PLAYED_POSITION_MS = longPreferencesKey("last_played_position_ms")
        val RECENT_TRACK_IDS = stringPreferencesKey("recent_track_ids")
        val SORT_OPTION = stringPreferencesKey("library_sort_option")
        const val PLAYLIST_TRACKS_PREFIX = "playlist_tracks_"
        const val TRACK_ID_SEPARATOR = ","
        const val MAX_RECENT_TRACKS = 30
        const val NO_TRACK = -1L
        const val DEFAULT_SORT_OPTION = "NAME_ASC"
    }
}

/** Keeps known tabs first in their stored order and appends any tab added in a later release. */
private fun normalizeTabOrder(stored: String?): List<String> {
    val parsed = stored
        ?.split(',')
        ?.map { it.trim() }
        ?.filter { it in NovaTabKeys.DEFAULT_ORDER }
        .orEmpty()
    return parsed.distinct() + NovaTabKeys.DEFAULT_ORDER.filterNot { it in parsed }
}

private fun normalizeTabOrder(order: List<String>): List<String> {
    val known = order.filter { it in NovaTabKeys.DEFAULT_ORDER }
    return known.distinct() + NovaTabKeys.DEFAULT_ORDER.filterNot { it in known }
}
