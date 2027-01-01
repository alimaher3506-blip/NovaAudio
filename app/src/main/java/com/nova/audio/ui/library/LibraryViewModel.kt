package com.nova.audio.ui.library

import android.app.Application
import android.app.RecoverableSecurityException
import android.content.ContentValues
import android.content.IntentSender
import android.database.Cursor
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nova.audio.data.AudioFile
import com.nova.audio.data.AudioRepository
import com.nova.audio.data.NovaUiPreferences
import com.nova.audio.data.UserPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

sealed interface LibraryUiState {
    data object Loading : LibraryUiState

    data class Ready(val tracks: List<AudioFile>) : LibraryUiState

    data class Failed(val message: String) : LibraryUiState
}

/** Outcome of a system delete attempt, including the scoped-storage consent path. */
sealed interface DeleteResult {
    data class NeedsConsent(
        val intentSender: IntentSender,
        val remainingIds: Set<Long>,
        val deletedIds: Set<Long>,
    ) : DeleteResult

    data class Completed(
        val deletedIds: Set<Long>,
        val failedIds: Set<Long>,
    ) : DeleteResult
}

/** Outcome of a system rename attempt. */
sealed interface RenameResult {
    data class NeedsConsent(val intentSender: IntentSender) : RenameResult

    data class Completed(val displayName: String) : RenameResult

    data class Failed(val message: String) : RenameResult
}

/** Sort orders offered by the library sort sheet; [key] is persisted verbatim in DataStore. */
internal enum class NovaSortMode(val key: String, val label: String) {
    NAME_ASC("NAME_ASC", "الاسم"),
    ARTIST_ASC("ARTIST_ASC", "الفنان"),
    DURATION_ASC("DURATION_ASC", "المدة"),
    RECENT_DESC("RECENT_DESC", "الأحدث"),
    ;

    companion object {
        fun fromKey(key: String?): NovaSortMode = entries.firstOrNull { it.key == key } ?: NAME_ASC
    }
}

/** Everything the properties sheet needs, resolved off the main thread. */
data class TrackProperties(
    val fileName: String,
    val artist: String,
    val album: String,
    val folderPath: String,
    val sizeMb: String,
    val duration: String,
    val mimeType: String,
    val bitrate: String,
)

class LibraryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AudioRepository(application)
    private val userPreferences = UserPreferencesRepository(application)

    private val app: Application get() = getApplication()

    private val _uiState = MutableStateFlow<LibraryUiState>(LibraryUiState.Loading)
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    private val _selectedTrackIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedTrackIds: StateFlow<Set<Long>> = _selectedTrackIds.asStateFlow()

    val playlists: StateFlow<List<String>> = userPreferences.playlists.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val playlistTracks: StateFlow<Map<String, Set<Long>>> = userPreferences.playlistTracks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyMap(),
    )

    val preferences: StateFlow<NovaUiPreferences> = userPreferences.uiPreferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NovaUiPreferences(),
    )

    /** Persisted library sort order, stored as the [NovaSortMode] key. */
    val sortOption: StateFlow<String> = userPreferences.sortOption.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NovaSortMode.NAME_ASC.key,
    )

    private var hasLoadedOnce = false

    fun setSortOption(option: String) {
        viewModelScope.launch { userPreferences.setSortOption(option) }
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch { userPreferences.createPlaylist(name) }
    }

    fun renamePlaylist(oldName: String, newName: String) {
        viewModelScope.launch { userPreferences.renamePlaylist(oldName, newName) }
    }

    fun deletePlaylist(name: String) {
        viewModelScope.launch { userPreferences.deletePlaylist(name) }
    }

    /** Writes the live playback offset so a cold start can resume where the user stopped. */
    fun persistPlaybackPosition(positionMs: Long) {
        viewModelScope.launch { userPreferences.setLastPlayedPositionMs(positionMs) }
    }

    fun loadLibrary(force: Boolean = false, shortAudioOverride: Boolean? = null) {
        if (hasLoadedOnce && !force) return
        viewModelScope.launch {
            _uiState.value = LibraryUiState.Loading
            val ignoreShortAudio = shortAudioOverride
                ?: userPreferences.uiPreferences.first().ignoreShortAudio
            val result = runCatching {
                repository.loadAudioFiles(ignoreShortAudio = ignoreShortAudio)
            }
            _uiState.value = result.fold(
                onSuccess = { LibraryUiState.Ready(it) },
                onFailure = {
                    LibraryUiState.Failed(it.message ?: "Unable to read the audio library")
                },
            )
            hasLoadedOnce = result.isSuccess
        }
    }

    /** Re-queries the library without flashing the loading state (used after delete/rename). */
    fun refreshLibrary() {
        viewModelScope.launch {
            val ignoreShortAudio = userPreferences.uiPreferences.first().ignoreShortAudio
            runCatching { repository.loadAudioFiles(ignoreShortAudio = ignoreShortAudio) }
                .onSuccess { tracks ->
                    _uiState.value = LibraryUiState.Ready(tracks)
                    hasLoadedOnce = true
                }
        }
    }

    fun setThemeId(id: Int) {
        viewModelScope.launch { userPreferences.setThemeId(id) }
    }

    fun toggleTabVisibility(key: String) {
        viewModelScope.launch {
            val current = userPreferences.uiPreferences.first()
            val willHide = key !in current.hiddenTabs
            if (willHide && current.tabOrder.count { it !in current.hiddenTabs } <= 1) return@launch
            userPreferences.setTabHidden(key, willHide)
        }
    }

    /** [direction] is -1 to move a tab up (earlier) and +1 to move it down (later). */
    fun moveTab(key: String, direction: Int) {
        viewModelScope.launch {
            val order = userPreferences.uiPreferences.first().tabOrder.toMutableList()
            val from = order.indexOf(key)
            if (from < 0) return@launch
            val to = (from + direction).coerceIn(0, order.lastIndex)
            if (to == from) return@launch
            order.add(to, order.removeAt(from))
            userPreferences.setTabOrder(order)
        }
    }

    fun setAutoPlayNext(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setAutoPlayNext(enabled) }
    }

    fun setIgnoreShortAudio(enabled: Boolean) {
        viewModelScope.launch {
            userPreferences.setIgnoreShortAudio(enabled)
            loadLibrary(force = true, shortAudioOverride = enabled)
        }
    }

    fun setDefaultSleepTimer(durationMs: Long) {
        viewModelScope.launch { userPreferences.setDefaultSleepTimer(durationMs) }
    }

    fun updateMiniPlayerOffset(offsetDp: Float) {
        viewModelScope.launch { userPreferences.setMiniPlayerOffsetDp(offsetDp) }
    }

    fun setMiniPlayerCollapsed(collapsed: Boolean) {
        viewModelScope.launch { userPreferences.setMiniPlayerCollapsed(collapsed) }
    }

    fun removeTracksFromLibrary(ids: Set<Long>) {
        if (ids.isEmpty()) return
        _uiState.update { state ->
            if (state is LibraryUiState.Ready) {
                LibraryUiState.Ready(state.tracks.filterNot { it.id in ids })
            } else {
                state
            }
        }
    }

    fun toggleSelection(trackId: Long) {
        _selectedTrackIds.update { current ->
            if (trackId in current) current - trackId else current + trackId
        }
    }

    fun selectOnly(trackId: Long) {
        _selectedTrackIds.value = setOf(trackId)
    }

    fun selectAll(tracks: List<AudioFile>) {
        _selectedTrackIds.value = tracks.map { it.id }.toSet()
    }

    fun clearSelection() {
        _selectedTrackIds.value = emptySet()
    }

    fun addTracksToPlaylist(name: String, trackIds: Set<Long>) {
        viewModelScope.launch { userPreferences.addTracksToPlaylist(name, trackIds) }
    }

    suspend fun deleteTracks(ids: Set<Long>, approved: Boolean = false): DeleteResult =
        withContext(Dispatchers.IO) {
            val resolver = app.contentResolver
            val tracks = currentTracks().filter { it.id in ids }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                if (approved) {
                    DeleteResult.Completed(deletedIds = ids, failedIds = emptySet())
                } else if (tracks.isEmpty()) {
                    DeleteResult.Completed(deletedIds = emptySet(), failedIds = ids)
                } else {
                    val request = runCatching {
                        MediaStore.createDeleteRequest(resolver, tracks.map { it.uri })
                    }.getOrNull()
                    if (request == null) {
                        DeleteResult.Completed(deletedIds = emptySet(), failedIds = ids)
                    } else {
                        DeleteResult.NeedsConsent(
                            intentSender = request.intentSender,
                            remainingIds = ids,
                            deletedIds = emptySet(),
                        )
                    }
                }
            } else {
                val deleted = mutableSetOf<Long>()
                val failed = mutableSetOf<Long>()
                for (track in tracks) {
                    try {
                        val rows = resolver.delete(track.uri, null, null)
                        val succeeded = when {
                            rows > 0 -> true
                            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q -> deleteFileFallback(track.uri)
                            else -> false
                        }
                        if (succeeded) deleted += track.id else failed += track.id
                    } catch (security: RecoverableSecurityException) {
                        if (!approved) {
                            return@withContext DeleteResult.NeedsConsent(
                                intentSender = security.userAction.actionIntent.intentSender,
                                remainingIds = ids - deleted,
                                deletedIds = deleted.toSet(),
                            )
                        }
                        failed += track.id
                    } catch (security: SecurityException) {
                        failed += track.id
                    }
                }
                DeleteResult.Completed(deletedIds = deleted, failedIds = failed)
            }
        }

    suspend fun renameTrack(
        track: AudioFile,
        input: String,
        approved: Boolean = false,
    ): RenameResult = withContext(Dispatchers.IO) {
        val resolver = app.contentResolver
        val originalName = queryDisplayName(track.uri) ?: track.title

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !approved) {
            val request = runCatching {
                MediaStore.createWriteRequest(resolver, listOf(track.uri))
            }.getOrNull()
            if (request == null) {
                return@withContext RenameResult.Failed("Rename is not permitted for this file")
            }
            return@withContext RenameResult.NeedsConsent(request.intentSender)
        }

        try {
            val finalDisplayName = withExtension(originalName, input)
            val newTitle = finalDisplayName.substringBeforeLast('.', finalDisplayName)
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, finalDisplayName)
                put(MediaStore.Audio.Media.TITLE, newTitle)
            }
            resolver.update(track.uri, values, null, null)
            RenameResult.Completed(finalDisplayName)
        } catch (security: RecoverableSecurityException) {
            if (!approved) {
                RenameResult.NeedsConsent(security.userAction.actionIntent.intentSender)
            } else {
                RenameResult.Failed(security.message ?: "Rename failed")
            }
        } catch (security: SecurityException) {
            RenameResult.Failed(security.message ?: "Rename failed")
        }
    }

    suspend fun loadProperties(track: AudioFile): TrackProperties = withContext(Dispatchers.IO) {
        val resolver = app.contentResolver
        var displayName = track.title
        var path = ""
        var size = -1L
        var mimeType = ""

        runCatching {
            resolver.query(
                track.uri,
                arrayOf(
                    MediaStore.Audio.Media.DISPLAY_NAME,
                    MediaStore.Audio.Media.DATA,
                    MediaStore.Audio.Media.SIZE,
                    MediaStore.Audio.Media.MIME_TYPE,
                ),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    displayName = cursor.stringOrNull(MediaStore.Audio.Media.DISPLAY_NAME) ?: displayName
                    path = cursor.stringOrNull(MediaStore.Audio.Media.DATA).orEmpty()
                    size = cursor.longOrNull(MediaStore.Audio.Media.SIZE) ?: -1L
                    mimeType = cursor.stringOrNull(MediaStore.Audio.Media.MIME_TYPE).orEmpty()
                }
            }
        }

        var bitrate = ""
        runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(app, track.uri)
                bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                    ?.toLongOrNull()
                    ?.let { "${it / 1000} kbps" }
                    .orEmpty()
            } finally {
                retriever.release()
            }
        }

        TrackProperties(
            fileName = displayName,
            artist = track.artist,
            album = track.album.ifBlank { "—" },
            folderPath = path.substringBeforeLast('/', path).ifBlank { "—" },
            sizeMb = if (size > 0L) {
                String.format(Locale.US, "%.2f MB", size / (1024.0 * 1024.0))
            } else {
                "—"
            },
            duration = track.formattedDuration,
            mimeType = mimeType.ifBlank { "audio/*" },
            bitrate = bitrate.ifBlank { "—" },
        )
    }

    private fun currentTracks(): List<AudioFile> =
        (_uiState.value as? LibraryUiState.Ready)?.tracks.orEmpty()

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        app.contentResolver.query(
            uri,
            arrayOf(MediaStore.Audio.Media.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.stringOrNull(MediaStore.Audio.Media.DISPLAY_NAME)
            } else {
                null
            }
        }
    }.getOrNull()

    private fun deleteFileFallback(uri: Uri): Boolean {
        val path = runCatching {
            app.contentResolver.query(
                uri,
                arrayOf(MediaStore.Audio.Media.DATA),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.stringOrNull(MediaStore.Audio.Media.DATA) else null
            }
        }.getOrNull() ?: return false
        return runCatching { File(path).delete() }.getOrDefault(false)
    }

    private fun withExtension(originalName: String, input: String): String {
        val trimmed = input.trim().ifEmpty { originalName }
        val extension = originalName.substringAfterLast('.', "")
        return when {
            extension.isEmpty() -> trimmed
            trimmed.endsWith(".$extension", ignoreCase = true) -> trimmed
            else -> "$trimmed.$extension"
        }
    }

    private fun Cursor.stringOrNull(column: String): String? {
        val index = getColumnIndex(column)
        return if (index >= 0 && !isNull(index)) getString(index) else null
    }

    private fun Cursor.longOrNull(column: String): Long? {
        val index = getColumnIndex(column)
        return if (index >= 0 && !isNull(index)) getLong(index) else null
    }
}
