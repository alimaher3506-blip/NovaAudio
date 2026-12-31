package com.nova.audio

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nova.audio.data.UserPreferencesRepository
import com.nova.audio.playback.PlaybackViewModel
import com.nova.audio.ui.library.LibraryScreen
import com.nova.audio.ui.player.NowPlayingScreen
import com.nova.audio.ui.player.PlaybackActions
import com.nova.audio.ui.splash.NovaSplashScreen
import com.nova.audio.ui.theme.DEFAULT_THEME_GRADIENT_ID
import com.nova.audio.ui.theme.NovaAudioTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NovaAudioTheme {
                NovaAudioApp()
            }
        }
    }
}

@Composable
private fun NovaAudioApp(playbackViewModel: PlaybackViewModel = viewModel()) {
    val context = LocalContext.current
    val preferences = remember(context) { UserPreferencesRepository(context) }
    val themeGradientId by preferences.themeGradientId
        .collectAsStateWithLifecycle(initialValue = DEFAULT_THEME_GRADIENT_ID)
    val playback by playbackViewModel.state.collectAsStateWithLifecycle()
    var showNowPlaying by rememberSaveable { mutableStateOf(false) }
    var showSplash by rememberSaveable { mutableStateOf(true) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { }

    LaunchedEffect(playback.currentTrack?.id) {
        if (playback.currentTrack != null &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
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

    if (showSplash) {
        NovaSplashScreen(
            themeGradientId = themeGradientId,
            onFinished = { showSplash = false },
        )
        return
    }

    val nowPlayingVisible = showNowPlaying && playback.currentTrack != null

    BackHandler(enabled = nowPlayingVisible) {
        showNowPlaying = false
    }

    if (nowPlayingVisible) {
        NowPlayingScreen(
            state = playback,
            actions = actions,
            onCollapse = { showNowPlaying = false },
        )
    } else {
        LibraryScreen(
            playback = playback,
            actions = actions,
            onOpenNowPlaying = { showNowPlaying = true },
        )
    }
}
