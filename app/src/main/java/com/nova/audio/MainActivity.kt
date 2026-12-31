package com.nova.audio

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nova.audio.playback.PlaybackViewModel
import com.nova.audio.ui.library.LibraryScreen
import com.nova.audio.ui.library.LibraryUiState
import com.nova.audio.ui.library.LibraryViewModel
import com.nova.audio.ui.player.NowPlayingScreen
import com.nova.audio.ui.player.PlaybackActions
import com.nova.audio.ui.settings.SettingsScreen
import com.nova.audio.ui.theme.NovaAudioTheme
import com.nova.audio.ui.theme.NovaSplashMidnight
import com.nova.audio.ui.theme.NovaSplashOrange
import com.nova.audio.ui.theme.ThemeViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            val themeViewModel: ThemeViewModel = viewModel()
            val themeIndex by themeViewModel.themeIndex.collectAsStateWithLifecycle()
            // Non-null while a theme card is long-pressed in Settings: the whole app renders
            // in that gradient so the preview matches what tapping the card would apply.
            var previewThemeIndex by remember { mutableStateOf<Int?>(null) }

            NovaAudioTheme(themeIndex = previewThemeIndex ?: themeIndex) {
                NovaAudioApp(
                    themeIndex = themeIndex,
                    onSelectTheme = themeViewModel::selectTheme,
                    onPreviewTheme = { previewThemeIndex = it },
                )
            }
        }
    }
}

@Composable
private fun NovaAudioApp(
    themeIndex: Int,
    onSelectTheme: (Int) -> Unit,
    onPreviewTheme: (Int?) -> Unit,
    playbackViewModel: PlaybackViewModel = viewModel(),
    libraryViewModel: LibraryViewModel = viewModel(),
) {
    val context = LocalContext.current
    val playback by playbackViewModel.state.collectAsStateWithLifecycle()
    val libraryState by libraryViewModel.uiState.collectAsStateWithLifecycle()
    var showNowPlaying by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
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

    val actions = remember(playbackViewModel, libraryViewModel) {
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
            onAddToPlaylist = libraryViewModel::addTracksToPlaylist,
        )
    }

    val nowPlayingVisible = showNowPlaying && playback.currentTrack != null

    BackHandler(enabled = nowPlayingVisible || showSettings) {
        if (nowPlayingVisible) showNowPlaying = false else showSettings = false
    }

    Crossfade(
        targetState = showSplash,
        animationSpec = tween(durationMillis = 420),
        label = "splashToLibrary",
    ) { splashVisible ->
        if (splashVisible) {
            NovaSplash(onFinished = { showSplash = false })
        } else {
            when {
                nowPlayingVisible -> NowPlayingScreen(
                    state = playback,
                    actions = actions,
                    onCollapse = { showNowPlaying = false },
                )

                showSettings -> SettingsScreen(
                    themeIndex = themeIndex,
                    onSelectTheme = onSelectTheme,
                    onPreviewTheme = onPreviewTheme,
                    previewTracks = (libraryState as? LibraryUiState.Ready)?.tracks.orEmpty(),
                    onBack = { showSettings = false },
                )

                else -> LibraryScreen(
                    playback = playback,
                    actions = actions,
                    onOpenNowPlaying = { showNowPlaying = true },
                    onOpenSettings = { showSettings = true },
                    libraryViewModel = libraryViewModel,
                )
            }
        }
    }
}

/**
 * Two-stage launch screen: the orange launcher icon on the app's signature orange gradient
 * for 1000ms, then a crossfade into the midnight blue gradient with the wordmark for 800ms.
 */
@Composable
private fun NovaSplash(onFinished: () -> Unit) {
    var showTitle by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(SPLASH_ICON_MS)
        showTitle = true
        delay(SPLASH_TITLE_MS)
        onFinished()
    }

    Crossfade(
        targetState = showTitle,
        animationSpec = tween(durationMillis = 420),
        label = "splashStage",
    ) { titleVisible ->
        val colors = if (titleVisible) NovaSplashMidnight else NovaSplashOrange
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(colors)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.tint(Color.White),
                    modifier = Modifier.size(if (titleVisible) 96.dp else 132.dp),
                )
                if (titleVisible) {
                    Spacer(Modifier.height(22.dp))
                    Text(
                        text = "Nova Audio",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 0.6.sp,
                    )
                }
            }
        }
    }
}

private const val SPLASH_ICON_MS = 1000L
private const val SPLASH_TITLE_MS = 800L
