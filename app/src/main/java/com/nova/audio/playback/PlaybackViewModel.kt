package com.nova.audio.playback

import android.app.Application
import android.content.ComponentName
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.nova.audio.data.AudioFile
import com.nova.audio.data.NovaAbLoop
import com.nova.audio.data.UserPreferencesRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackState(
    val queue: List<AudioFile> = emptyList(),
    val currentTrack: AudioFile? = null,
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val playbackSpeed: Float = 1f,
    val favoriteIds: Set<Long> = emptySet(),
    val sleepTimerRemainingMs: Long = 0L,
    val recentTrackIds: List<Long> = emptyList(),
    val lastPlayedTrackId: Long = -1L,
    val lastPlayedPositionMs: Long = 0L,
    val abLoopTrackId: Long = NovaAbLoop.NO_AB_TRACK,
    val abLoopStartMs: Long = NovaAbLoop.NO_AB_MARKER,
    val abLoopEndMs: Long = NovaAbLoop.NO_AB_MARKER,
    val equalizerEnabled: Boolean = false,
)

/** True while the A-B markers belong to the active track and enclose a usable span. */
val PlaybackState.isAbLoopEngaged: Boolean
    get() = abLoopTrackId != NovaAbLoop.NO_AB_TRACK &&
        abLoopTrackId == currentTrack?.id &&
        abLoopEndMs > abLoopStartMs &&
        abLoopStartMs >= 0L

/**
 * Binds to [PlaybackService] through a [MediaController] and mirrors the real player state
 * into a single [PlaybackState] flow consumed by the library and now playing screens.
 */
class PlaybackViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private val preferences = UserPreferencesRepository(application)

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var sleepTimerJob: Job? = null
    private var autoPlayNext = true
    private var recordedTrackId: Long? = null
    private var lastPersistedTrackId = -1L
    private var lastPersistedPositionMs = -1L

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromPlayer(player)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (!autoPlayNext && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                controller?.pause()
            }
        }
    }

    init {
        connect()
        viewModelScope.launch {
            preferences.favoriteIds.collect { ids ->
                _state.update { it.copy(favoriteIds = ids) }
            }
        }
        viewModelScope.launch {
            preferences.uiPreferences.collect { prefs ->
                autoPlayNext = prefs.autoPlayNext
            }
        }
        viewModelScope.launch {
            preferences.recentTrackIds.collect { ids ->
                _state.update { it.copy(recentTrackIds = ids) }
            }
        }
        viewModelScope.launch {
            preferences.lastPlayedTrackId.collect { id ->
                _state.update { it.copy(lastPlayedTrackId = id) }
            }
        }
        viewModelScope.launch {
            preferences.lastPlayedPositionMs.collect { position ->
                _state.update { it.copy(lastPlayedPositionMs = position) }
            }
        }
        viewModelScope.launch {
            preferences.abLoop.collect { loop ->
                _state.update {
                    it.copy(
                        abLoopTrackId = loop.trackId,
                        abLoopStartMs = loop.startMs,
                        abLoopEndMs = loop.endMs,
                    )
                }
            }
        }
        viewModelScope.launch {
            preferences.equalizerEnabled.collect { enabled ->
                _state.update { it.copy(equalizerEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            val deadline = preferences.sleepTimerEndAtMs.first()
            if (deadline <= 0L) {
                _state.update { it.copy(sleepTimerRemainingMs = 0L) }
            } else if (deadline > System.currentTimeMillis()) {
                startSleepTimer(deadline)
            } else {
                preferences.setSleepTimerEndAtMs(0L)
            }
        }
        viewModelScope.launch {
            while (isActive) {
                controller?.let(::syncPosition)
                delay(POSITION_TICK_MS)
            }
        }
        viewModelScope.launch {
            while (isActive) {
                delay(POSITION_PERSIST_INTERVAL_MS)
                val snapshot = _state.value
                if (snapshot.isPlaying && snapshot.currentTrack != null) {
                    persistProgress()
                }
            }
        }
    }

    private fun connect() {
        val context = getApplication<Application>()
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { mediaController ->
                    controller = mediaController
                    mediaController.addListener(playerListener)
                    syncFromPlayer(mediaController)
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    private fun syncFromPlayer(player: Player) {
        val index = player.currentMediaItemIndex
        val duration = player.duration.knownDuration()
        val track = _state.value.queue.getOrNull(index)
        _state.update { current ->
            current.copy(
                currentIndex = if (track == null) -1 else index,
                currentTrack = track,
                isPlaying = player.isPlaying,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
                currentPositionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = duration ?: track?.durationMs ?: 0L,
                shuffleEnabled = player.shuffleModeEnabled,
                repeatMode = player.repeatMode,
                playbackSpeed = player.playbackParameters.speed,
            )
        }
        track?.let(::recordPlayedTrack)
        if (!player.isPlaying && track != null) {
            persistProgress()
        }
    }

    private fun recordPlayedTrack(track: AudioFile) {
        if (recordedTrackId == track.id) return
        recordedTrackId = track.id
        lastPersistedTrackId = track.id
        lastPersistedPositionMs = 0L
        viewModelScope.launch { preferences.recordPlayedTrack(track.id) }
    }

    /**
     * Freezes the playing file and its offset into the resume snapshot. Both halves come from one
     * state read so the library card can never offer a file with another file's offset.
     */
    private fun persistProgress() {
        val snapshot = _state.value
        val trackId = snapshot.currentTrack?.id ?: return
        val position = snapshot.currentPositionMs.coerceAtLeast(0L)
        if (trackId == lastPersistedTrackId && position == lastPersistedPositionMs) return
        lastPersistedTrackId = trackId
        lastPersistedPositionMs = position
        viewModelScope.launch { preferences.setResumeSnapshot(trackId, position) }
    }

    private fun syncPosition(player: Player) {
        if (enforceAbLoop(player)) return
        if (player.playbackState == Player.STATE_IDLE) return
        val duration = player.duration.knownDuration()
        _state.update { current ->
            if (current.currentTrack == null) {
                current
            } else {
                current.copy(
                    isPlaying = player.isPlaying,
                    isBuffering = player.playbackState == Player.STATE_BUFFERING,
                    currentPositionMs = player.currentPosition.coerceAtLeast(0L),
                    durationMs = duration ?: current.durationMs,
                )
            }
        }
    }

    /**
     * Rewinds to marker A whenever playback reaches B or the file ends while a loop is engaged.
     * Returns `true` when a rewind happened so the caller skips the stale position snapshot.
     */
    private fun enforceAbLoop(player: Player): Boolean {
        val snapshot = _state.value
        if (!snapshot.isAbLoopEngaged) return false
        val ended = player.playbackState == Player.STATE_ENDED
        if (!ended && player.currentPosition < snapshot.abLoopEndMs) return false
        player.seekTo(snapshot.abLoopStartMs)
        if (ended) player.play()
        lastPersistedPositionMs = -1L
        _state.update { it.copy(currentPositionMs = snapshot.abLoopStartMs) }
        return true
    }

    fun playFromQueue(tracks: List<AudioFile>, index: Int) {
        val track = tracks.getOrNull(index) ?: return
        val mediaController = controller ?: return
        if (_state.value.currentTrack?.id == track.id) {
            togglePlayPause()
            return
        }
        _state.update {
            it.copy(
                queue = tracks,
                currentIndex = index,
                currentTrack = track,
                currentPositionMs = 0L,
                durationMs = track.durationMs,
            )
        }
        mediaController.setMediaItems(tracks.map(::toMediaItem), index, 0L)
        mediaController.prepare()
        mediaController.play()
    }

    fun togglePlayPause() {
        val mediaController = controller ?: return
        if (mediaController.isPlaying) {
            mediaController.pause()
        } else {
            if (mediaController.playbackState == Player.STATE_ENDED) {
                mediaController.seekTo(0L)
            }
            mediaController.play()
        }
    }

    fun play() {
        controller?.play()
    }

    fun pause() {
        controller?.pause()
    }

    fun seekTo(positionMs: Long) {
        val mediaController = controller ?: return
        val bounded = positionMs.coerceAtLeast(0L)
        mediaController.seekTo(bounded)
        _state.update { it.copy(currentPositionMs = bounded) }
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    fun previous() {
        val mediaController = controller ?: return
        if (mediaController.currentPosition > PREVIOUS_RESTART_THRESHOLD_MS) {
            mediaController.seekTo(0L)
        } else {
            mediaController.seekToPreviousMediaItem()
        }
    }

    fun selectQueueItem(index: Int) {
        val mediaController = controller ?: return
        if (index !in _state.value.queue.indices) return
        mediaController.seekToDefaultPosition(index)
        mediaController.play()
    }

    fun toggleShuffle() {
        val mediaController = controller ?: return
        mediaController.shuffleModeEnabled = !mediaController.shuffleModeEnabled
        syncFromPlayer(mediaController)
    }

    fun cycleRepeatMode() {
        val mediaController = controller ?: return
        mediaController.repeatMode = when (mediaController.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        syncFromPlayer(mediaController)
    }

    fun setPlaybackSpeed(speed: Float) {
        val mediaController = controller ?: return
        val bounded = speed.coerceIn(MIN_SPEED, MAX_SPEED)
        mediaController.setPlaybackSpeed(bounded)
        _state.update { it.copy(playbackSpeed = bounded) }
    }

    fun setSleepTimer(durationMs: Long) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        if (durationMs <= 0L) {
            _state.update { it.copy(sleepTimerRemainingMs = 0L) }
            viewModelScope.launch { preferences.setSleepTimerEndAtMs(0L) }
            return
        }
        val deadline = System.currentTimeMillis() + durationMs
        viewModelScope.launch { preferences.setSleepTimerEndAtMs(deadline) }
        startSleepTimer(deadline)
    }

    /**
     * Counts down against an absolute deadline so the timer keeps running across track switches,
     * configuration changes and process restarts.
     */
    private fun startSleepTimer(deadlineMs: Long) {
        sleepTimerJob?.cancel()
        val remaining = (deadlineMs - System.currentTimeMillis()).coerceAtLeast(0L)
        _state.update { it.copy(sleepTimerRemainingMs = remaining) }
        if (remaining <= 0L) {
            viewModelScope.launch { preferences.setSleepTimerEndAtMs(0L) }
            return
        }
        sleepTimerJob = viewModelScope.launch {
            var left = remaining
            while (isActive && left > 0L) {
                delay(SLEEP_TICK_MS)
                left = (deadlineMs - System.currentTimeMillis()).coerceAtLeast(0L)
                _state.update { it.copy(sleepTimerRemainingMs = left) }
            }
            if (isActive) {
                controller?.pause()
                preferences.setSleepTimerEndAtMs(0L)
            }
        }
    }

    /** Cycles marker A, then marker B, then off for the active track and persists every step. */
    fun cycleAbLoop() {
        val snapshot = _state.value
        val track = snapshot.currentTrack ?: return
        when {
            snapshot.isAbLoopEngaged -> clearAbLoop()

            snapshot.abLoopTrackId == track.id && snapshot.abLoopStartMs >= 0L -> {
                val end = snapshot.currentPositionMs
                if (end - snapshot.abLoopStartMs < MIN_AB_SPAN_MS) return
                viewModelScope.launch {
                    preferences.setAbLoop(track.id, snapshot.abLoopStartMs, end)
                }
            }

            else -> {
                val start = snapshot.currentPositionMs
                viewModelScope.launch {
                    preferences.setAbLoop(track.id, start, NovaAbLoop.NO_AB_MARKER)
                }
            }
        }
    }

    fun clearAbLoop() {
        viewModelScope.launch { preferences.clearAbLoop() }
    }

    /** Equalizer hook: persisted so the effect choice survives restarts and track switches. */
    fun setEqualizerEnabled(enabled: Boolean) {
        _state.update { it.copy(equalizerEnabled = enabled) }
        viewModelScope.launch { preferences.setEqualizerEnabled(enabled) }
    }

    /** Flips the equalizer from the live state, so the dock button can never toggle a stale copy. */
    fun toggleEqualizer() {
        setEqualizerEnabled(!_state.value.equalizerEnabled)
    }

    fun toggleFavorite(trackId: Long) {
        val updated = _state.value.favoriteIds.let { favorites ->
            if (trackId in favorites) favorites - trackId else favorites + trackId
        }
        _state.update { it.copy(favoriteIds = updated) }
        viewModelScope.launch { preferences.setFavorites(updated) }
    }

    fun addFavorites(ids: Set<Long>) {
        if (ids.isEmpty()) return
        val updated = _state.value.favoriteIds + ids
        _state.update { it.copy(favoriteIds = updated) }
        viewModelScope.launch { preferences.setFavorites(updated) }
    }

    fun removeFavorites(ids: Set<Long>) {
        if (ids.isEmpty()) return
        val updated = _state.value.favoriteIds - ids
        _state.update { it.copy(favoriteIds = updated) }
        viewModelScope.launch { preferences.setFavorites(updated) }
    }

    /** Drops tracks from the active Media3 queue while keeping the current item playing. */
    fun removeTracksFromQueue(ids: Set<Long>) {
        if (ids.isEmpty()) return
        val currentQueue = _state.value.queue
        if (currentQueue.none { it.id in ids }) return

        val currentId = _state.value.currentTrack?.id
        val newQueue = currentQueue.filterNot { it.id in ids }
        val newIndex = newQueue.indexOfFirst { it.id == currentId }.let { if (it == -1) 0 else it }
        val mediaController = controller

        if (mediaController != null) {
            val wasPlaying = mediaController.isPlaying
            val position = mediaController.currentPosition
            if (newQueue.isEmpty()) {
                mediaController.stop()
                mediaController.clearMediaItems()
            } else {
                mediaController.setMediaItems(newQueue.map(::toMediaItem), newIndex, position)
                mediaController.prepare()
                if (wasPlaying) mediaController.play()
            }
        }

        _state.update { current ->
            current.copy(
                queue = newQueue,
                currentIndex = if (newQueue.isEmpty()) -1 else newIndex,
                currentTrack = newQueue.getOrNull(newIndex),
                currentPositionMs = 0L,
                durationMs = newQueue.getOrNull(newIndex)?.durationMs ?: 0L,
            )
        }
    }

    /** Inserts tracks directly after the current queue item, removing any duplicates first. */
    fun playTracksNext(tracks: List<AudioFile>) {
        if (tracks.isEmpty()) return
        val currentQueue = _state.value.queue
        val currentId = _state.value.currentTrack?.id
        val selectedIds = tracks.map { it.id }.toSet()
        val base = currentQueue.filterNot { it.id in selectedIds }
        val insertAt = base.indexOfFirst { it.id == currentId }.let { if (it == -1) 0 else it + 1 }
        val newQueue = base.toMutableList().apply { addAll(insertAt, tracks) }
        val activeIndex = newQueue.indexOfFirst { it.id == currentId }.let { if (it == -1) 0 else it }
        val mediaController = controller

        if (mediaController != null && currentQueue.isNotEmpty()) {
            val wasPlaying = mediaController.isPlaying
            val position = mediaController.currentPosition
            mediaController.setMediaItems(newQueue.map(::toMediaItem), activeIndex, position)
            mediaController.prepare()
            if (wasPlaying) mediaController.play()
        }

        _state.update { current ->
            current.copy(
                queue = newQueue,
                currentIndex = if (currentId == null) current.currentIndex else activeIndex,
                currentTrack = if (currentId == null) current.currentTrack else newQueue.getOrNull(activeIndex),
            )
        }
    }

    /** Removes tracks from the queue and persistent favorites after a system delete. */
    fun removeTracks(ids: Set<Long>) {
        if (ids.isEmpty()) return
        removeTracksFromQueue(ids)
        removeFavorites(ids)
    }

    private fun toMediaItem(track: AudioFile): MediaItem = MediaItem.Builder()
        .setMediaId(track.id.toString())
        .setUri(track.uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(track.title)
                .setArtist(track.artist)
                .setAlbumTitle(track.album)
                .build(),
        )
        .build()

    private fun Long.knownDuration(): Long? = takeIf { it != C.TIME_UNSET && it > 0L }

    override fun onCleared() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        controller?.removeListener(playerListener)
        controller = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        super.onCleared()
    }

    private companion object {
        const val POSITION_TICK_MS = 500L
        const val POSITION_PERSIST_INTERVAL_MS = 5000L
        const val SLEEP_TICK_MS = 1000L
        const val PREVIOUS_RESTART_THRESHOLD_MS = 3000L
        const val MIN_AB_SPAN_MS = 1000L
        const val MIN_SPEED = 0.5f
        const val MAX_SPEED = 2.0f
    }
}
