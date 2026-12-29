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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
)

/**
 * Binds to [PlaybackService] through a [MediaController] and mirrors the real player state
 * into a single [PlaybackState] flow consumed by the library and now playing screens.
 */
class PlaybackViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var sleepTimerJob: Job? = null

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromPlayer(player)
        }
    }

    init {
        connect()
        viewModelScope.launch {
            while (isActive) {
                controller?.let(::syncPosition)
                delay(POSITION_TICK_MS)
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
        _state.update { current ->
            val track = current.queue.getOrNull(index)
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
    }

    private fun syncPosition(player: Player) {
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
            return
        }
        _state.update { it.copy(sleepTimerRemainingMs = durationMs) }
        sleepTimerJob = viewModelScope.launch {
            var remaining = durationMs
            while (remaining > 0L) {
                delay(SLEEP_TICK_MS)
                remaining = (remaining - SLEEP_TICK_MS).coerceAtLeast(0L)
                _state.update { it.copy(sleepTimerRemainingMs = remaining) }
            }
            controller?.pause()
        }
    }

    fun toggleFavorite(trackId: Long) {
        _state.update { current ->
            val favorites = current.favoriteIds.toMutableSet()
            if (!favorites.add(trackId)) favorites.remove(trackId)
            current.copy(favoriteIds = favorites)
        }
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
        const val SLEEP_TICK_MS = 1000L
        const val PREVIOUS_RESTART_THRESHOLD_MS = 3000L
        const val MIN_SPEED = 0.5f
        const val MAX_SPEED = 2.0f
    }
}
