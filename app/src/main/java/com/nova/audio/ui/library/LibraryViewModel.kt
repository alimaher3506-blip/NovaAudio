package com.nova.audio.ui.library

import android.app.Application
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
}
