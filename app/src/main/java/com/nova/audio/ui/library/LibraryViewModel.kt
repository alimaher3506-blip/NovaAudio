package com.nova.audio.ui.library

import android.app.Application
import android.media.MediaPlayer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nova.audio.data.AudioFile
import com.nova.audio.data.AudioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface LibraryUiState {
    data object Loading : LibraryUiState

    data class Ready(val tracks: List<AudioFile>) : LibraryUiState

    data class Failed(val message: String) : LibraryUiState
}

class LibraryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AudioRepository(application)

    private val _uiState = MutableStateFlow<LibraryUiState>(LibraryUiState.Loading)
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    private val _playingTrackId = MutableStateFlow<Long?>(null)
    val playingTrackId: StateFlow<Long?> = _playingTrackId.asStateFlow()

    private var player: MediaPlayer? = null
    private var hasLoadedOnce = false

    fun loadLibrary(force: Boolean = false) {
        if (hasLoadedOnce && !force) return
        viewModelScope.launch {
            _uiState.value = LibraryUiState.Loading
            val result = runCatching { repository.loadAudioFiles() }
            _uiState.value = result.fold(
                onSuccess = { LibraryUiState.Ready(it) },
                onFailure = {
                    LibraryUiState.Failed(it.message ?: "Unable to read the audio library")
                },
            )
            hasLoadedOnce = result.isSuccess
        }
    }

    fun togglePlayback(track: AudioFile) {
        if (_playingTrackId.value == track.id) {
            stopPlayback()
        } else {
            startPlayback(track)
        }
    }

    fun stopPlayback() {
        releasePlayer()
        _playingTrackId.value = null
    }

    private fun startPlayback(track: AudioFile) {
        releasePlayer()
        val newPlayer = MediaPlayer()
        val started = runCatching {
            newPlayer.setDataSource(getApplication(), track.uri)
            newPlayer.setOnCompletionListener { stopPlayback() }
            newPlayer.setOnErrorListener { _, _, _ ->
                stopPlayback()
                true
            }
            newPlayer.prepare()
            newPlayer.start()
        }
        if (started.isSuccess) {
            player = newPlayer
            _playingTrackId.value = track.id
        } else {
            newPlayer.release()
            _playingTrackId.value = null
        }
    }

    private fun releasePlayer() {
        player?.let { mediaPlayer ->
            runCatching { if (mediaPlayer.isPlaying) mediaPlayer.stop() }
            runCatching { mediaPlayer.release() }
        }
        player = null
    }

    override fun onCleared() {
        super.onCleared()
        releasePlayer()
    }
}
