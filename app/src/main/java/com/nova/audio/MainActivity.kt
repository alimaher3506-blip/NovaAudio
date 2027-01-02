package com.nova.audio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nova.audio.data.NovaUiPreferences
import com.nova.audio.playback.PlaybackViewModel
import com.nova.audio.ui.library.LibraryScreen
import com.nova.audio.ui.library.LibraryViewModel
import com.nova.audio.ui.player.NowPlayingScreen
import com.nova.audio.ui.player.PlaybackActions
import com.nova.audio.ui.settings.SettingsScreen
import com.nova.audio.ui.theme.NovaAudioTheme
import com.nova.audio.ui.theme.novaThemeBrush

/** Darkened scrim that keeps the status bar legible above the sheet's rounded shoulders. */
private val SheetScrim = Color(0x80000000)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val libraryViewModel: LibraryViewModel = viewModel()
            val preferences by libraryViewModel.preferences.collectAsStateWithLifecycle()
            var splashFinished by rememberSaveable { mutableStateOf(false) }
            NovaAudioTheme(themeId = preferences.themeId) {
                // Pre-paint the active gradient for the whole window so no unpainted (black)
                // frame can slip between the system splash and the first compose frame.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(novaThemeBrush()),
                ) {
                    if (splashFinished) {
                        NovaAudioApp(
                            libraryViewModel = libraryViewModel,
                            preferences = preferences,
                        )
                    } else {
                        SplashScreen(
                            themeId = preferences.themeId,
                            onFinished = { splashFinished = true },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NovaAudioApp(
    libraryViewModel: LibraryViewModel,
    preferences: NovaUiPreferences,
    playbackViewModel: PlaybackViewModel = viewModel(),
) {
    val playback by playbackViewModel.state.collectAsStateWithLifecycle()
    var showNowPlaying by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(playback.currentTrack?.id, preferences.defaultSleepTimerMs) {
        if (playback.currentTrack != null &&
            preferences.defaultSleepTimerMs > 0L &&
            playback.sleepTimerRemainingMs == 0L
        ) {
            playbackViewModel.setSleepTimer(preferences.defaultSleepTimerMs)
        }
    }

    val actions = remember(playbackViewModel) {
        PlaybackActions(
            onTrackSelected = playbackViewModel::playFromQueue,
            onTogglePlayPause = playbackViewModel::togglePlayPause,
            onNext = playbackViewModel::next,
            onPrevious = playbackViewModel::previous,
            onSeek = playbackViewModel::seekTo,
            onToggleShuffle = playbackViewModel::toggleShuffle,
            onCycleRepeat = playbackViewModel::cycleRepeatMode,
            onToggleFavorite = playbackViewModel::toggleFavorite,
            onSetSpeed = playbackViewModel::setPlaybackSpeed,
            onSetSleepTimer = playbackViewModel::setSleepTimer,
            onSelectQueueItem = playbackViewModel::selectQueueItem,
            onTracksDeleted = playbackViewModel::removeTracks,
            onAddFavorites = playbackViewModel::addFavorites,
            onPlayTracksNext = playbackViewModel::playTracksNext,
        )
    }

    val nowPlayingVisible = showNowPlaying && playback.currentTrack != null
    val sheetInteraction = remember { MutableInteractionSource() }

    BackHandler(enabled = showSettings && !nowPlayingVisible) {
        showSettings = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (showSettings) {
            SettingsScreen(
                preferences = preferences,
                onBack = { showSettings = false },
                onSelectTheme = libraryViewModel::setThemeId,
                onToggleTab = libraryViewModel::toggleTabVisibility,
                onMoveTab = libraryViewModel::moveTab,
                onAutoPlayNextChange = libraryViewModel::setAutoPlayNext,
                onIgnoreShortAudioChange = libraryViewModel::setIgnoreShortAudio,
                onDefaultSleepTimerChange = libraryViewModel::setDefaultSleepTimer,
                onRescan = { libraryViewModel.loadLibrary(force = true) },
            )
        } else {
            LibraryScreen(
                playback = playback,
                actions = actions,
                onOpenNowPlaying = { showNowPlaying = true },
                onOpenSettings = { showSettings = true },
                libraryViewModel = libraryViewModel,
            )
        }

        AnimatedVisibility(
            visible = nowPlayingVisible,
            enter = slideInVertically(
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
            ) { height -> height } + fadeIn(animationSpec = tween(durationMillis = 200)),
            exit = slideOutVertically(
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            ) { height -> height } + fadeOut(animationSpec = tween(durationMillis = 180)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = sheetInteraction,
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SheetScrim),
                )
                NowPlayingScreen(
                    state = playback,
                    actions = actions,
                    onCollapse = { showNowPlaying = false },
                    libraryViewModel = libraryViewModel,
                )
            }
        }
    }

    BackHandler(enabled = nowPlayingVisible) {
        showNowPlaying = false
    }
}
