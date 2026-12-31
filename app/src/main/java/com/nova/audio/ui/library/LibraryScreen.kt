package com.nova.audio.ui.library

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueuePlayNext
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nova.audio.R
import com.nova.audio.data.AudioFile
import com.nova.audio.playback.PlaybackState
import com.nova.audio.ui.player.MiniPlayer
import com.nova.audio.ui.player.NovaFavoriteRed
import com.nova.audio.ui.player.PlaybackActions
import com.nova.audio.ui.player.formatPlaybackTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.InputStream

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.nova.audio.data.NovaTabKeys
import com.nova.audio.ui.theme.LocalNovaTheme
import com.nova.audio.ui.theme.NovaHeaderPill
import com.nova.audio.ui.theme.NovaMultiSelectBar
import com.nova.audio.ui.theme.NovaPillSelected
import com.nova.audio.ui.theme.NovaPillText
import com.nova.audio.ui.theme.NovaPillUnselected
import com.nova.audio.ui.theme.NovaPlayerChrome
import com.nova.audio.ui.theme.NovaRowHighlight
import com.nova.audio.ui.theme.NovaRowSelection
import com.nova.audio.ui.theme.NovaTextPrimary
import com.nova.audio.ui.theme.NovaTextSecondary
import com.nova.audio.ui.theme.NovaTheme
import com.nova.audio.ui.theme.novaThemeBrush

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    playback: PlaybackState,
    actions: PlaybackActions,
    onOpenNowPlaying: () -> Unit,
    onOpenSettings: () -> Unit,
    libraryViewModel: LibraryViewModel = viewModel(),
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val propertiesSheetState = rememberModalBottomSheetState()
    val theme = LocalNovaTheme.current

    val uiState by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val selectedIds by libraryViewModel.selectedTrackIds.collectAsStateWithLifecycle()
    val playlists by libraryViewModel.playlists.collectAsStateWithLifecycle()
    val playlistTracks by libraryViewModel.playlistTracks.collectAsStateWithLifecycle()
    val preferences by libraryViewModel.preferences.collectAsStateWithLifecycle()

    var hasPermission by remember { mutableStateOf(context.hasAudioAccess()) }
    var permissionDenied by remember { mutableStateOf(false) }

    var showRenameDialog by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var showPropertiesFor by remember { mutableStateOf<AudioFile?>(null) }
    var pendingDeleteIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingDeletedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingRename by remember { mutableStateOf<Pair<AudioFile, String>?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var sortMode by rememberSaveable { mutableStateOf(NovaSortMode.TITLE) }

    var activeTab by rememberSaveable { mutableStateOf(NovaTabKeys.ALL) }
    var openPlaylist by rememberSaveable { mutableStateOf<String?>(null) }
    var openCollection by rememberSaveable { mutableStateOf<String?>(null) }
    var openFolder by rememberSaveable { mutableStateOf<String?>(null) }

    val libraryTracks = (uiState as? LibraryUiState.Ready)?.tracks.orEmpty()
    val readyTracks = remember(libraryTracks, sortMode) {
        when (sortMode) {
            NovaSortMode.TITLE -> libraryTracks.sortedBy { it.title.lowercase() }
            NovaSortMode.ARTIST -> libraryTracks.sortedWith(
                compareBy({ it.artist.lowercase() }, { it.title.lowercase() }),
            )

            NovaSortMode.DURATION -> libraryTracks.sortedBy { it.durationMs }
            NovaSortMode.RECENT -> libraryTracks.sortedByDescending { it.id }
        }
    }
    val searchTerm = searchQuery.trim()
    val visibleTracks = remember(readyTracks, searchTerm) {
        if (searchTerm.isEmpty()) readyTracks else readyTracks.filter { it.matchesSearch(searchTerm) }
    }
    val visibleTabs = remember(preferences.tabOrder, preferences.hiddenTabs) {
        preferences.tabOrder.filterNot { it in preferences.hiddenTabs }
    }
    val selectedTab = visibleTabs.firstOrNull { it == activeTab }
        ?: visibleTabs.firstOrNull()
        ?: NovaTabKeys.ALL
    val favorites = remember(readyTracks, playback.favoriteIds) {
        readyTracks.filter { it.id in playback.favoriteIds }
    }
    val albumGroups = remember(readyTracks) {
        readyTracks.groupBy { it.album.trim().ifBlank { UNKNOWN_ALBUM } }
    }
    val folderGroups = remember(readyTracks) {
        readyTracks.groupBy { it.folder.trim().ifBlank { UNKNOWN_FOLDER } }
    }

    LaunchedEffect(selectedTab) {
        openPlaylist = null
        openCollection = null
        openFolder = null
    }

    val searchActive = searchTerm.isNotEmpty() &&
        (selectedTab == NovaTabKeys.ALL || selectedTab == NovaTabKeys.FAVORITES)
    val selectionPool = when {
        searchActive -> visibleTracks
        selectedTab == NovaTabKeys.FAVORITES -> favorites
        else -> readyTracks
    }
    val selectedTracks = remember(readyTracks, selectedIds) {
        readyTracks.filter { it.id in selectedIds }
    }
    val isSelectionMode = selectedIds.isNotEmpty()
    val allSelected = selectionPool.isNotEmpty() && selectionPool.all { it.id in selectedIds }
    val miniPlayerVisible = playback.currentTrack != null

    val showMessage: (String) -> Unit = { message ->
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    val handleLongPress: (AudioFile) -> Unit = { track ->
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        if (isSelectionMode) {
            libraryViewModel.toggleSelection(track.id)
        } else {
            libraryViewModel.selectOnly(track.id)
        }
    }
    val handleFavoriteToggle: (AudioFile) -> Unit = { track ->
        val wasFavorite = track.id in playback.favoriteIds
        actions.onToggleFavorite(track.id)
        showMessage(
            if (wasFavorite) "تمت الإزالة من المفضلة" else "تمت الإضافة إلى المفضلة",
        )
    }
    val handleShare: (AudioFile) -> Unit = { track ->
        if (!shareTracks(context, listOf(track))) showMessage("تعذر فتح المشاركة")
    }
    val handlePlayNext: (AudioFile) -> Unit = { track ->
        actions.onPlayTracksNext(listOf(track))
        showMessage("سيتم التشغيل بعد الملف الحالي")
    }
    val handleSelect: (AudioFile) -> Unit = { track ->
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        libraryViewModel.selectOnly(track.id)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result.values.any { it } || context.hasAudioAccess()
        hasPermission = granted
        permissionDenied = !granted
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasPermission = context.hasAudioAccess()
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) libraryViewModel.loadLibrary()
    }

    BackHandler(enabled = isSelectionMode) {
        libraryViewModel.clearSelection()
    }

    val finishCompletedDelete: (Set<Long>, Set<Long>) -> Unit = { deleted, failed ->
        if (deleted.isNotEmpty()) {
            libraryViewModel.removeTracksFromLibrary(deleted)
            actions.onTracksDeleted(deleted)
            libraryViewModel.clearSelection()
            libraryViewModel.refreshLibrary()
            showMessage("تم الحذف بنجاح")
        }
        if (failed.isNotEmpty()) {
            showMessage("تعذر حذف بعض الملفات")
        }
    }

    val deleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val ids = pendingDeleteIds
            val alreadyDeleted = pendingDeletedIds
            pendingDeleteIds = emptySet()
            pendingDeletedIds = emptySet()
            if (ids.isNotEmpty()) {
                scope.launch {
                    when (val outcome = libraryViewModel.deleteTracks(ids, approved = true)) {
                        is DeleteResult.Completed ->
                            finishCompletedDelete(outcome.deletedIds + alreadyDeleted, outcome.failedIds)

                        is DeleteResult.NeedsConsent ->
                            finishCompletedDelete(alreadyDeleted, ids)
                    }
                }
            }
        } else {
            val alreadyDeleted = pendingDeletedIds
            pendingDeleteIds = emptySet()
            pendingDeletedIds = emptySet()
            if (alreadyDeleted.isNotEmpty()) {
                libraryViewModel.removeTracksFromLibrary(alreadyDeleted)
                actions.onTracksDeleted(alreadyDeleted)
                libraryViewModel.refreshLibrary()
            }
            showMessage("تم إلغاء الحذف")
        }
    }

    val requestDelete: () -> Unit = {
        val ids = selectedIds
        if (ids.isNotEmpty()) {
            scope.launch {
                when (val outcome = libraryViewModel.deleteTracks(ids, approved = false)) {
                    is DeleteResult.NeedsConsent -> {
                        pendingDeletedIds = outcome.deletedIds
                        pendingDeleteIds = outcome.remainingIds
                        deleteLauncher.launch(
                            IntentSenderRequest.Builder(outcome.intentSender).build(),
                        )
                    }

                    is DeleteResult.Completed ->
                        finishCompletedDelete(outcome.deletedIds, outcome.failedIds)
                }
            }
        }
    }

    val finishCompletedRename: (String) -> Unit = {
        libraryViewModel.clearSelection()
        libraryViewModel.refreshLibrary()
        showMessage("تمت إعادة التسمية بنجاح")
    }

    val renameLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val pending = pendingRename
        pendingRename = null
        if (result.resultCode == Activity.RESULT_OK && pending != null) {
            scope.launch {
                when (val outcome = libraryViewModel.renameTrack(pending.first, pending.second, approved = true)) {
                    is RenameResult.Completed -> finishCompletedRename(outcome.displayName)
                    is RenameResult.Failed -> showMessage(outcome.message)
                    is RenameResult.NeedsConsent -> showMessage("تعذر إعادة التسمية")
                }
            }
        } else {
            showMessage("تم إلغاء إعادة التسمية")
        }
    }

    val requestRename: (AudioFile, String) -> Unit = { track, newName ->
        scope.launch {
            when (val outcome = libraryViewModel.renameTrack(track, newName, approved = false)) {
                is RenameResult.NeedsConsent -> {
                    pendingRename = track to newName
                    renameLauncher.launch(
                        IntentSenderRequest.Builder(outcome.intentSender).build(),
                    )
                }

                is RenameResult.Completed -> finishCompletedRename(outcome.displayName)
                is RenameResult.Failed -> showMessage(outcome.message)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(novaThemeBrush(theme)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            if (isSelectionMode) {
                SelectionTopBar(
                    selectedCount = selectedIds.size,
                    allSelected = allSelected,
                    onToggleSelectAll = {
                        if (allSelected) {
                            libraryViewModel.clearSelection()
                        } else {
                            libraryViewModel.selectAll(selectionPool)
                        }
                    },
                    onClose = { libraryViewModel.clearSelection() },
                )
            } else {
                LibraryTopBar(
                    sortMode = sortMode,
                    onSortSelected = { sortMode = it },
                    onToggleSearch = {
                        searchExpanded = !searchExpanded
                        if (!searchExpanded) searchQuery = ""
                    },
                    searchActive = searchExpanded,
                    onOpenSettings = onOpenSettings,
                )
                AnimatedVisibility(
                    visible = searchExpanded,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(140)),
                ) {
                    LibrarySearchPill(
                        query = searchQuery,
                        onQueryChange = { value ->
                            searchQuery = value
                            if (value.isNotBlank()) activeTab = NovaTabKeys.ALL
                        },
                        resultCount = visibleTracks.size,
                    )
                }
                if (hasPermission && !searchExpanded && searchTerm.isEmpty() &&
                    playback.currentTrack != null
                ) {
                    Spacer(Modifier.height(8.dp))
                    SpotlightResumeCard(
                        playback = playback,
                        onTogglePlayPause = actions.onTogglePlayPause,
                        onOpen = onOpenNowPlaying,
                    )
                }
                if (hasPermission && readyTracks.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    LibraryTabBar(
                        tabs = visibleTabs,
                        selected = selectedTab,
                        onSelect = { activeTab = it },
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .imePadding(),
            ) {
                if (!hasPermission) {
                    PermissionGate(
                        denied = permissionDenied,
                        onRequest = { permissionLauncher.launch(audioPermissions()) },
                        onOpenSettings = { context.openAppSettings() },
                    )
                } else {
                    when (val state = uiState) {
                        LibraryUiState.Loading -> LoadingState()

                        is LibraryUiState.Failed -> MessageState(
                            title = stringResource(R.string.error_title),
                            body = state.message,
                            actionLabel = stringResource(R.string.retry),
                            onAction = { libraryViewModel.loadLibrary(force = true) },
                        )

                        is LibraryUiState.Ready -> LibraryTabContent(
                            tracks = readyTracks,
                            visibleTracks = visibleTracks,
                            searchTerm = searchTerm,
                            selectedTab = selectedTab,
                            playback = playback,
                            selectedIds = selectedIds,
                            isSelectionMode = isSelectionMode,
                            bottomPadding = when {
                                isSelectionMode && miniPlayerVisible -> 152.dp
                                isSelectionMode -> 80.dp
                                miniPlayerVisible -> 96.dp
                                else -> 24.dp
                            },
                            favorites = favorites,
                            albumGroups = albumGroups,
                            folderGroups = folderGroups,
                            playlists = playlists,
                            playlistTracks = playlistTracks,
                            openPlaylist = openPlaylist,
                            openCollection = openCollection,
                            openFolder = openFolder,
                            onOpenPlaylist = { openPlaylist = it },
                            onOpenCollection = { openCollection = it },
                            onOpenFolder = { openFolder = it },
                            onCreatePlaylist = { showPlaylistDialog = true },
                            onClearSearch = { searchQuery = "" },
                            onRefresh = { libraryViewModel.loadLibrary(force = true) },
                            onPlayIndex = { list, index -> actions.onTrackSelected(list, index) },
                            onTrackClick = { list, index, track ->
                                if (isSelectionMode) {
                                    libraryViewModel.toggleSelection(track.id)
                                } else {
                                    actions.onTrackSelected(list, index)
                                }
                            },
                            onLongPress = handleLongPress,
                            onToggleFavorite = handleFavoriteToggle,
                            onPlayNext = handlePlayNext,
                            onShare = handleShare,
                            onProperties = { track -> showPropertiesFor = track },
                            onSelect = handleSelect,
                        )
                    }
                }
            }
        }

        if (miniPlayerVisible) {
            MiniPlayer(
                state = playback,
                onTogglePlayPause = actions.onTogglePlayPause,
                onPrevious = actions.onPrevious,
                onNext = actions.onNext,
                onToggleFavorite = {
                    playback.currentTrack?.let { actions.onToggleFavorite(it.id) }
                },
                onOpen = onOpenNowPlaying,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                onSeek = actions.onSeek,
            )
        }

        AnimatedVisibility(
            visible = isSelectionMode,
            enter = slideInVertically(animationSpec = tween(220)) { it } + fadeIn(tween(220)),
            exit = slideOutVertically(animationSpec = tween(180)) { it } + fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = if (miniPlayerVisible) 88.dp else 16.dp,
                ),
        ) {
            MultiSelectActionBar(
                renameEnabled = selectedIds.size == 1,
                propertiesEnabled = selectedIds.size == 1,
                onDelete = requestDelete,
                onShare = {
                    if (!shareTracks(context, selectedTracks)) {
                        showMessage("تعذر فتح المشاركة")
                    }
                },
                onRename = {
                    if (selectedIds.size == 1) showRenameDialog = true
                },
                onAddFavorite = {
                    actions.onAddFavorites(selectedIds)
                    libraryViewModel.clearSelection()
                    showMessage("تمت الإضافة إلى المفضلة")
                },
                onAddToPlaylist = { showPlaylistDialog = true },
                onPlayNext = {
                    actions.onPlayTracksNext(selectedTracks)
                    libraryViewModel.clearSelection()
                    showMessage("سيتم التشغيل بعد الملف الحالي")
                },
                onProperties = {
                    if (selectedIds.size == 1) showPropertiesFor = selectedTracks.firstOrNull()
                },
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    bottom = when {
                        isSelectionMode -> 76.dp
                        miniPlayerVisible -> 80.dp
                        else -> 12.dp
                    },
                ),
        )
    }

    if (showRenameDialog && selectedTracks.size == 1) {
        val track = selectedTracks.first()
        var nameInput by remember(track.id) { mutableStateOf(track.title) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(text = "إعادة تسمية") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    label = { Text(text = "اسم الملف") },
                    shape = RoundedCornerShape(14.dp),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val newName = nameInput
                        showRenameDialog = false
                        requestRename(track, newName)
                    },
                ) {
                    Text(text = "حفظ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(text = "إلغاء")
                }
            },
        )
    }

    if (showPlaylistDialog) {
        var newPlaylistName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPlaylistDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(text = "إضافة إلى قائمة تشغيل") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    if (playlists.isEmpty()) {
                        Text(
                            text = "لا توجد قوائم تشغيل بعد",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        playlists.forEach { name ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        libraryViewModel.addTracksToPlaylist(name, selectedIds)
                                        showPlaylistDialog = false
                                        libraryViewModel.clearSelection()
                                        showMessage("تمت الإضافة إلى قائمة التشغيل")
                                    }
                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlaylistAdd,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        singleLine = true,
                        label = { Text(text = "قائمة جديدة") },
                        shape = RoundedCornerShape(14.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newPlaylistName.isNotBlank(),
                    onClick = {
                        val name = newPlaylistName.trim()
                        if (name.isNotEmpty()) {
                            libraryViewModel.addTracksToPlaylist(name, selectedIds)
                            showPlaylistDialog = false
                            libraryViewModel.clearSelection()
                            showMessage("تم إنشاء القائمة")
                        }
                    },
                ) {
                    Text(text = "إنشاء")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPlaylistDialog = false }) {
                    Text(text = "إلغاء")
                }
            },
        )
    }

    val propertiesTrack = showPropertiesFor
    if (propertiesTrack != null) {
        ModalBottomSheet(
            onDismissRequest = { showPropertiesFor = null },
            sheetState = propertiesSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            TrackPropertiesContent(
                track = propertiesTrack,
                loadProperties = libraryViewModel::loadProperties,
            )
        }
    }
}

@Composable
private fun SelectionTopBar(
    selectedCount: Int,
    allSelected: Boolean,
    onToggleSelectAll: () -> Unit,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "إغلاق",
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "تم تحديد $selectedCount",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        TextButton(onClick = onToggleSelectAll) {
            Text(
                text = if (allSelected) "إلغاء التحديد" else "تحديد الكل",
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun MultiSelectActionBar(
    renameEnabled: Boolean,
    propertiesEnabled: Boolean,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onAddFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onPlayNext: () -> Unit,
    onProperties: () -> Unit,
) {
    var moreExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = CircleShape,
        color = NovaMultiSelectBar,
        shadowElevation = 16.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
    ) {
        Row(
            modifier = Modifier
                .height(48.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            MultiSelectIcon(
                icon = Icons.Default.Delete,
                contentDescription = "حذف",
                enabled = true,
                onClick = onDelete,
            )
            MultiSelectIcon(
                icon = Icons.Default.Share,
                contentDescription = "مشاركة",
                enabled = true,
                onClick = onShare,
            )
            MultiSelectIcon(
                icon = Icons.Default.Favorite,
                contentDescription = "إضافة إلى المفضلة",
                enabled = true,
                tint = NovaFavoriteRed,
                onClick = onAddFavorite,
            )
            Box {
                MultiSelectIcon(
                    icon = Icons.Default.MoreVert,
                    contentDescription = "المزيد",
                    enabled = true,
                    onClick = { moreExpanded = true },
                )
                DropdownMenu(
                    expanded = moreExpanded,
                    onDismissRequest = { moreExpanded = false },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = NovaPlayerChrome,
                ) {
                    NovaMenuItem(
                        icon = Icons.Default.QueuePlayNext,
                        label = "تشغيل التالي",
                        onClick = {
                            moreExpanded = false
                            onPlayNext()
                        },
                    )
                    NovaMenuItem(
                        icon = Icons.Default.Edit,
                        label = "إعادة تسمية",
                        enabled = renameEnabled,
                        onClick = {
                            moreExpanded = false
                            onRename()
                        },
                    )
                    NovaMenuItem(
                        icon = Icons.Default.PlaylistAdd,
                        label = "إضافة إلى قائمة تشغيل",
                        onClick = {
                            moreExpanded = false
                            onAddToPlaylist()
                        },
                    )
                    NovaMenuItem(
                        icon = Icons.Default.Info,
                        label = "خصائص الملف",
                        enabled = propertiesEnabled,
                        onClick = {
                            moreExpanded = false
                            onProperties()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun MultiSelectIcon(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.35f),
            modifier = Modifier.size(22.dp),
        )
    }
}

/** Crisp white menu entry shared by every overflow menu in the library. */
@Composable
private fun NovaMenuItem(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                fontSize = 14.sp,
                color = if (enabled) NovaTextPrimary else NovaTextPrimary.copy(alpha = 0.4f),
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) tint else tint.copy(alpha = 0.4f),
                modifier = Modifier.size(20.dp),
            )
        },
        enabled = enabled,
        onClick = onClick,
    )
}

@Composable
private fun TrackPropertiesContent(
    track: AudioFile,
    loadProperties: suspend (AudioFile) -> TrackProperties,
) {
    val properties by produceState<TrackProperties?>(initialValue = null, key1 = track.id) {
        value = loadProperties(track)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
    ) {
        Text(
            text = "خصائص الملف",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(16.dp))
        val props = properties
        if (props == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            PropertyRow(label = "اسم الملف", value = props.fileName)
            PropertyRow(label = "الفنان", value = props.artist)
            PropertyRow(label = "الألبوم", value = props.album)
            PropertyRow(label = "المجلد", value = props.folderPath)
            PropertyRow(label = "الحجم", value = props.sizeMb)
            PropertyRow(label = "المدة", value = props.duration)
            PropertyRow(label = "الصيغة", value = props.mimeType)
            PropertyRow(label = "معدل البت", value = props.bitrate)
        }
    }
}

@Composable
private fun PropertyRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(96.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Slim floating header pill: wordmark on the right, white search/sort/settings actions left. */
@Composable
private fun LibraryTopBar(
    sortMode: NovaSortMode,
    onSortSelected: (NovaSortMode) -> Unit,
    onToggleSearch: () -> Unit,
    searchActive: Boolean,
    onOpenSettings: () -> Unit,
) {
    var sortExpanded by remember { mutableStateOf(false) }
    val accent = LocalNovaTheme.current.accent

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(top = 6.dp)
                .height(42.dp)
                .clip(CircleShape)
                .background(Color(0x38000000))
                .border(BorderStroke(1.dp, Color(0x22FFFFFF)), CircleShape),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BrandGlowDot(accent = accent)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Nova Player",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFAFFFFFF),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            HeaderIconButton(
                icon = Icons.Default.Search,
                contentDescription = "بحث",
                active = searchActive,
                onClick = onToggleSearch,
            )
            Box {
                HeaderIconButton(
                    icon = Icons.Default.Sort,
                    contentDescription = "فرز",
                    active = sortMode != NovaSortMode.TITLE,
                    onClick = { sortExpanded = true },
                )
                DropdownMenu(
                    expanded = sortExpanded,
                    onDismissRequest = { sortExpanded = false },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = NovaPlayerChrome,
                ) {
                    NovaSortMode.values().forEach { mode ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = mode.label,
                                    fontSize = 14.sp,
                                    color = NovaTextPrimary,
                                )
                            },
                            trailingIcon = {
                                if (mode == sortMode) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            },
                            onClick = {
                                sortExpanded = false
                                onSortSelected(mode)
                            },
                        )
                    }
                }
            }
            HeaderIconButton(
                icon = Icons.Default.Settings,
                contentDescription = "الإعدادات",
                onClick = onOpenSettings,
            )
            Spacer(Modifier.width(4.dp))
        }
    }
}

@Composable
private fun BrandGlowDot(accent: Color) {
    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.55f), Color.Transparent),
                    ),
                    CircleShape,
                ),
        )
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accent),
        )
    }
}

@Composable
private fun HeaderIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    active: Boolean = false,
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (active) Color(0x4DFFFFFF) else Color(0x2E000000))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(19.dp),
        )
    }
}

/** Slim centered search pill, revealed only after the search icon in the header is tapped. */
@Composable
private fun LibrarySearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    resultCount: Int,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        delay(120)
        runCatching { focusRequester.requestFocus() }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = 8.dp)
            .height(38.dp)
            .clip(CircleShape)
            .background(NovaHeaderPill),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier
                .padding(start = 14.dp)
                .size(17.dp),
        )
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
                .padding(horizontal = 10.dp),
            singleLine = true,
            textStyle = TextStyle(
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            ),
            cursorBrush = SolidColor(Color.White),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.Center) {
                    if (query.isEmpty()) {
                        Text(
                            text = "ابحث في ملفاتك الصوتية",
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
            },
        )
        if (query.isNotBlank()) {
            Text(
                text = "$resultCount",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = NovaTextSecondary,
                modifier = Modifier.padding(end = 12.dp),
            )
        }
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .clickable { onQueryChange("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "مسح البحث",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/** Horizontal, right-to-left tab bar: "الكل" is always the first tab on the right. */
@Composable
private fun LibraryTabBar(
    tabs: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(items = tabs, key = { it }) { key ->
                val isSelected = key == selected
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) Color(0xF2FFFFFF) else Color(0x2B000000),
                        )
                        .border(
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) Color.Transparent else Color(0x1AFFFFFF),
                            ),
                            shape = CircleShape,
                        )
                        .clickable { onSelect(key) }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = libraryTabLabel(key),
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color(0xFF181A1F) else Color(0xE6FFFFFF),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Compact liquid-glass spotlight that surfaces the last listened track between the header and the
 * tab bar. Capped at 94.dp so it never crowds the track list.
 */
@Composable
private fun SpotlightResumeCard(
    playback: PlaybackState,
    onTogglePlayPause: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = playback.currentTrack ?: return
    val duration = if (playback.durationMs > 0L) playback.durationMs else track.durationMs
    val progress = if (duration > 0L) {
        (playback.currentPositionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val remainingMs = (duration - playback.currentPositionMs).coerceAtLeast(0L)
    val shape = RoundedCornerShape(20.dp)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .height(94.dp)
                .clip(shape)
                .background(Color(0x36000000))
                .border(BorderStroke(1.dp, Color(0x2EFFFFFF)), shape)
                .clickable { if (playback.isPlaying) onOpen() else onTogglePlayPause() }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "استكمال الاستماع",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = NovaTextSecondary,
                    maxLines = 1,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = track.title,
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = NovaTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = displayArtist(track.artist),
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    color = NovaTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(10.dp))

            Text(
                text = formatPlaybackTime(remainingMs),
                style = TextStyle(fontFeatureSettings = "tnum"),
                fontSize = 11.sp,
                color = NovaTextSecondary,
            )

            Spacer(Modifier.width(10.dp))

            Box(
                modifier = Modifier.size(54.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.size(54.dp),
                    color = Color.White,
                    strokeWidth = 2.dp,
                    trackColor = Color.White.copy(alpha = 0.16f),
                    strokeCap = StrokeCap.Round,
                )
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.34f),
                                    Color.White.copy(alpha = 0.12f),
                                ),
                            ),
                        )
                        .clickable(onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (playback.isPlaying) {
                            Icons.Default.Pause
                        } else {
                            Icons.Default.PlayArrow
                        },
                        contentDescription = if (playback.isPlaying) "إيقاف مؤقت" else "تشغيل",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

/** Local sort order for the library rows; the choice lives for the current session. */
private enum class NovaSortMode(val label: String) {
    TITLE("الاسم"),
    ARTIST("الفنان"),
    DURATION("المدة"),
    RECENT("الأحدث"),
}

private const val UNKNOWN_ALBUM = "بدون ألبوم"
private const val UNKNOWN_FOLDER = "التخزين"

/** Neutral label used instead of blank or placeholder artist metadata. */
private const val AUDIO_FILE_LABEL = "ملف صوتي"

private fun displayArtist(artist: String): String {
    val trimmed = artist.trim()
    val unknown = trimmed.isEmpty() ||
        trimmed.equals("Unknown artist", ignoreCase = true) ||
        trimmed.equals("<unknown>", ignoreCase = true) ||
        trimmed.equals("unknown", ignoreCase = true)
    return if (unknown) AUDIO_FILE_LABEL else trimmed
}

private fun libraryTabLabel(key: String): String = when (key) {
    NovaTabKeys.ALL -> "الكل"
    NovaTabKeys.FAVORITES -> "المفضلة"
    NovaTabKeys.PLAYLISTS -> "قوائم التشغيل"
    NovaTabKeys.COLLECTIONS -> "المجموعات"
    NovaTabKeys.FOLDERS -> "المجلدات"
    else -> key
}

@Composable
private fun ThinDivider(alpha: Float = 0.14f) {
    HorizontalDivider(
        thickness = 0.7.dp,
        color = Color.White.copy(alpha = alpha),
    )
}

@Composable
private fun EmptyTabState(message: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message,
            fontSize = 15.sp,
            color = NovaTextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp),
        )
    }
}

private data class GroupInfo(
    val key: String,
    val title: String,
    val subtitle: String,
)

@Composable
private fun GroupSectionHeader(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = NovaTextPrimary,
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = NovaTextSecondary,
            )
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(text = actionLabel, color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun DrillDownHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onBack)
            .padding(start = 12.dp, end = 20.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.ArrowBack,
            contentDescription = "رجوع",
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = NovaTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    ThinDivider()
}

@Composable
private fun GroupedListContent(
    groups: List<GroupInfo>,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
    ) {
        items(items = groups, key = { it.key }) { group ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(group.key) }
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = group.title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = NovaTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = group.subtitle,
                            fontSize = 13.sp,
                            color = NovaTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                ThinDivider()
            }
        }
    }
}

/** Renders the active library tab: "الكل", "المفضلة", "قوائم التشغيل", "المجموعات", "المجلدات". */
@Composable
private fun LibraryTabContent(
    tracks: List<AudioFile>,
    visibleTracks: List<AudioFile>,
    searchTerm: String,
    selectedTab: String,
    playback: PlaybackState,
    selectedIds: Set<Long>,
    isSelectionMode: Boolean,
    bottomPadding: Dp,
    favorites: List<AudioFile>,
    albumGroups: Map<String, List<AudioFile>>,
    folderGroups: Map<String, List<AudioFile>>,
    playlists: List<String>,
    playlistTracks: Map<String, Set<Long>>,
    openPlaylist: String?,
    openCollection: String?,
    openFolder: String?,
    onOpenPlaylist: (String?) -> Unit,
    onOpenCollection: (String?) -> Unit,
    onOpenFolder: (String?) -> Unit,
    onCreatePlaylist: () -> Unit,
    onClearSearch: () -> Unit,
    onRefresh: () -> Unit,
    onPlayIndex: (List<AudioFile>, Int) -> Unit,
    onTrackClick: (List<AudioFile>, Int, AudioFile) -> Unit,
    onLongPress: (AudioFile) -> Unit,
    onToggleFavorite: (AudioFile) -> Unit,
    onPlayNext: (AudioFile) -> Unit,
    onShare: (AudioFile) -> Unit,
    onProperties: (AudioFile) -> Unit,
    onSelect: (AudioFile) -> Unit,
) {
    if (tracks.isEmpty()) {
        MessageState(
            title = stringResource(R.string.empty_state_title),
            body = stringResource(R.string.empty_state_body),
            actionLabel = stringResource(R.string.refresh),
            onAction = onRefresh,
        )
        return
    }

    val trackSection: @Composable (List<AudioFile>, String) -> Unit = { list, emptyMessage ->
        if (list.isEmpty()) {
            EmptyTabState(emptyMessage)
        } else {
            TrackList(
                tracks = list,
                currentTrackId = playback.currentTrack?.id,
                isPlaying = playback.isPlaying,
                selectedIds = selectedIds,
                isSelectionMode = isSelectionMode,
                favoriteIds = playback.favoriteIds,
                bottomPadding = bottomPadding,
                onTrackClick = { index, track -> onTrackClick(list, index, track) },
                onTrackLongPress = onLongPress,
                onPlayNow = { index, _ -> onPlayIndex(list, index) },
                onPlayNext = onPlayNext,
                onToggleFavorite = onToggleFavorite,
                onShare = onShare,
                onProperties = onProperties,
                onSelect = onSelect,
            )
        }
    }

    when (selectedTab) {
        NovaTabKeys.FAVORITES -> {
            val filtered = if (searchTerm.isEmpty()) {
                favorites
            } else {
                favorites.filter { it.matchesSearch(searchTerm) }
            }
            trackSection(filtered, "لا توجد ملفات في المفضلة بعد")
        }

        NovaTabKeys.PLAYLISTS -> {
            val activeName = openPlaylist
            if (activeName == null) {
                Column(modifier = Modifier.fillMaxSize()) {
                    GroupSectionHeader(
                        title = "قوائم التشغيل",
                        subtitle = "${playlists.size} قائمة",
                        actionLabel = "قائمة جديدة",
                        onAction = onCreatePlaylist,
                    )
                    if (playlists.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            EmptyTabState("لا توجد قوائم تشغيل بعد")
                        }
                    } else {
                        GroupedListContent(
                            groups = playlists.map { name ->
                                val count = playlistTracks[name.lowercase()].orEmpty().size
                                GroupInfo(
                                    key = name,
                                    title = name,
                                    subtitle = "$count ملف صوتي",
                                )
                            },
                            onOpen = onOpenPlaylist,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    DrillDownHeader(title = activeName, onBack = { onOpenPlaylist(null) })
                    val ids = playlistTracks[activeName.lowercase()].orEmpty()
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        trackSection(
                            tracks.filter { it.id in ids },
                            "لا توجد ملفات في هذه القائمة",
                        )
                    }
                }
            }
        }

        NovaTabKeys.COLLECTIONS -> {
            val activeName = openCollection
            if (activeName == null) {
                Column(modifier = Modifier.fillMaxSize()) {
                    GroupSectionHeader(
                        title = "المجموعات",
                        subtitle = "${albumGroups.size} مجموعة",
                    )
                    GroupedListContent(
                        groups = albumGroups.entries
                            .sortedBy { it.key.lowercase() }
                            .map { (album, albumTracks) ->
                                GroupInfo(
                                    key = album,
                                    title = album,
                                    subtitle = "${albumTracks.size} ملف صوتي · " +
                                        displayArtist(albumTracks.first().artist),
                                )
                            },
                        onOpen = onOpenCollection,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    DrillDownHeader(title = activeName, onBack = { onOpenCollection(null) })
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        trackSection(
                            albumGroups[activeName].orEmpty(),
                            "لا توجد ملفات في هذه المجموعة",
                        )
                    }
                }
            }
        }

        NovaTabKeys.FOLDERS -> {
            val activeName = openFolder
            if (activeName == null) {
                Column(modifier = Modifier.fillMaxSize()) {
                    GroupSectionHeader(
                        title = "المجلدات",
                        subtitle = "${folderGroups.size} مجلد",
                    )
                    GroupedListContent(
                        groups = folderGroups.entries
                            .sortedBy { it.key.lowercase() }
                            .map { (folder, folderTracks) ->
                                GroupInfo(
                                    key = folder,
                                    title = folder,
                                    subtitle = "${folderTracks.size} ملف صوتي",
                                )
                            },
                        onOpen = onOpenFolder,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    DrillDownHeader(title = activeName, onBack = { onOpenFolder(null) })
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        trackSection(
                            folderGroups[activeName].orEmpty(),
                            "لا توجد ملفات في هذا المجلد",
                        )
                    }
                }
            }
        }

        else -> {
            if (visibleTracks.isEmpty() && searchTerm.isNotEmpty()) {
                MessageState(
                    title = "لا توجد نتائج",
                    body = "لم نعثر على ملفات تطابق \"$searchTerm\".",
                    actionLabel = "مسح البحث",
                    onAction = onClearSearch,
                )
            } else {
                trackSection(visibleTracks, "لا توجد ملفات صوتية على هذا الجهاز")
            }
        }
    }
}

/** Static, scaled library preview used by the settings screen theme long-press gesture. */
@Composable
internal fun LibraryThemePreview(theme: NovaTheme, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(novaThemeBrush(theme)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 18.dp),
        ) {
            Text(
                text = stringResource(R.string.library_title),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Text(
                text = theme.name,
                fontSize = 13.sp,
                color = NovaTextSecondary,
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("الكل", "المفضلة", "قوائم التشغيل").forEachIndexed { index, label ->
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (index == 0) NovaPillSelected else NovaPillUnselected,
                            )
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Medium,
                            color = if (index == 0) NovaPillText else Color.White,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            repeat(6) { index ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            WaveformBars(
                                modifier = Modifier.size(18.dp),
                                color = Color.White.copy(alpha = 0.9f),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f + (index % 3) * 0.1f)
                                    .height(9.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.White.copy(alpha = 0.55f)),
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.3f)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.White.copy(alpha = 0.32f)),
                            )
                        }
                        Text(
                            text = "3:4${index % 10}",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.6f),
                        )
                    }
                    ThinDivider()
                }
            }
        }
    }
}

@Composable
private fun TrackList(
    tracks: List<AudioFile>,
    currentTrackId: Long?,
    isPlaying: Boolean,
    selectedIds: Set<Long>,
    isSelectionMode: Boolean,
    favoriteIds: Set<Long>,
    bottomPadding: Dp,
    onTrackClick: (Int, AudioFile) -> Unit,
    onTrackLongPress: (AudioFile) -> Unit,
    onPlayNow: (Int, AudioFile) -> Unit,
    onPlayNext: (AudioFile) -> Unit,
    onToggleFavorite: (AudioFile) -> Unit,
    onShare: (AudioFile) -> Unit,
    onProperties: (AudioFile) -> Unit,
    onSelect: (AudioFile) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 4.dp,
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        itemsIndexed(
            items = tracks,
            key = { _, track -> track.id },
            contentType = { _, _ -> "audio-track" },
        ) { index, track ->
            TrackRow(
                track = track,
                isPlaying = track.id == currentTrackId && isPlaying,
                isCurrent = track.id == currentTrackId,
                isSelected = track.id in selectedIds,
                isSelectionMode = isSelectionMode,
                isFavorite = track.id in favoriteIds,
                onClick = { onTrackClick(index, track) },
                onLongClick = { onTrackLongPress(track) },
                onPlayNow = { onPlayNow(index, track) },
                onPlayNext = { onPlayNext(track) },
                onToggleFavorite = { onToggleFavorite(track) },
                onShare = { onShare(track) },
                onProperties = { onProperties(track) },
                onSelect = { onSelect(track) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrackRow(
    track: AudioFile,
    isPlaying: Boolean,
    isCurrent: Boolean,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onPlayNow: () -> Unit,
    onPlayNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onProperties: () -> Unit,
    onSelect: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                when {
                    isSelected -> NovaRowSelection
                    isCurrent -> NovaRowHighlight
                    else -> Color.Transparent
                },
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = 8.dp, end = 4.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isSelectionMode) {
            SelectionIndicator(isSelected = isSelected)
            Spacer(Modifier.width(10.dp))
        }

        Box(contentAlignment = Alignment.BottomEnd) {
            TrackArtworkView(
                track = track,
                size = 52.dp,
                corner = 15.dp,
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .padding(2.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.24f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = NovaTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = displayArtist(track.artist),
                fontSize = 13.sp,
                lineHeight = 17.sp,
                color = NovaTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.width(8.dp))

        Text(
            text = track.formattedDuration,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = NovaTextSecondary,
        )

        // Ruby heart sits directly beside the row menu so favorites read at a glance.
        if (isFavorite) {
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = "في المفضلة",
                tint = NovaFavoriteRed,
                modifier = Modifier
                    .padding(start = 6.dp)
                    .size(15.dp),
            )
        }

        Box {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable { menuExpanded = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.more_options),
                    tint = Color.White,
                    modifier = Modifier.size(21.dp),
                )
            }
            // Anchored menu opens downward and only flips up when the row sits near the edge.
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                shape = RoundedCornerShape(18.dp),
                containerColor = NovaPlayerChrome,
            ) {
                NovaMenuItem(
                    icon = Icons.Default.PlayArrow,
                    label = "تشغيل الآن",
                    onClick = {
                        menuExpanded = false
                        onPlayNow()
                    },
                )
                NovaMenuItem(
                    icon = Icons.Default.QueuePlayNext,
                    label = "تشغيل التالي",
                    onClick = {
                        menuExpanded = false
                        onPlayNext()
                    },
                )
                NovaMenuItem(
                    icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    label = if (isFavorite) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                    tint = if (isFavorite) NovaFavoriteRed else Color.White,
                    onClick = {
                        menuExpanded = false
                        onToggleFavorite()
                    },
                )
                NovaMenuItem(
                    icon = Icons.Default.Share,
                    label = "مشاركة",
                    onClick = {
                        menuExpanded = false
                        onShare()
                    },
                )
                NovaMenuItem(
                    icon = Icons.Default.Info,
                    label = "خصائص الملف",
                    onClick = {
                        menuExpanded = false
                        onProperties()
                    },
                )
                NovaMenuItem(
                    icon = Icons.Default.Check,
                    label = "تحديد",
                    onClick = {
                        menuExpanded = false
                        onSelect()
                    },
                )
            }
        }
    }
}

@Composable
private fun SelectionIndicator(isSelected: Boolean) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(
                if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
internal fun TrackArtworkView(
    track: AudioFile,
    size: Dp,
    corner: Dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var artwork by remember(track.id) { mutableStateOf(TrackArtworkCache.peek(track.id)) }
    LaunchedEffect(track.id) {
        if (artwork == null) {
            artwork = TrackArtworkCache.load(context.applicationContext, track)
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(placeholderBrush(track.id)),
        contentAlignment = Alignment.Center,
    ) {
        when (val current = artwork) {
            is TrackArtworkState.Loaded -> Image(
                bitmap = current.image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )

            else -> WaveformBars(
                modifier = Modifier.size(size * 0.42f),
                color = Color.White.copy(alpha = 0.92f),
            )
        }
    }
}

/** Symmetric audio waveform bars used wherever embedded artwork is missing. */
@Composable
internal fun WaveformBars(
    modifier: Modifier = Modifier,
    barCount: Int = 5,
    color: Color = Color.White,
) {
    val factors = listOf(0.45f, 0.78f, 1f, 0.62f, 0.4f)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(barCount) { index ->
            val factor = factors[index % factors.size]
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(factor)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color),
            )
        }
    }
}

@Composable
private fun placeholderBrush(seed: Long): Brush {
    val scheme = MaterialTheme.colorScheme
    val start = when ((seed and 0x3L).toInt()) {
        0 -> scheme.primary
        1 -> scheme.secondary
        2 -> scheme.primaryContainer
        else -> scheme.surfaceVariant
    }
    val end = if (seed % 2L == 0L) scheme.primaryContainer else scheme.surfaceVariant
    return Brush.linearGradient(listOf(start.copy(alpha = 0.7f), end))
}

private fun AudioFile.matchesSearch(query: String): Boolean =
    title.contains(query, ignoreCase = true) ||
        artist.contains(query, ignoreCase = true) ||
        album.contains(query, ignoreCase = true)

internal sealed interface TrackArtworkState {
    data object Missing : TrackArtworkState

    data class Loaded(val image: ImageBitmap) : TrackArtworkState
}

internal object TrackArtworkCache {
    private const val MAX_ENTRIES = 96
    private const val TARGET_PX = 160
    private const val ALBUM_ART_BASE = "content://media/external/audio/albumart"

    private val cache = LruCache<Long, TrackArtworkState>(MAX_ENTRIES)
    private val loadLock = Mutex()

    fun peek(trackId: Long): TrackArtworkState? = synchronized(cache) { cache.get(trackId) }

    suspend fun load(context: Context, track: AudioFile): TrackArtworkState {
        peek(track.id)?.let { return it }
        return loadLock.withLock {
            peek(track.id) ?: decode(context, track).also { state ->
                synchronized(cache) { cache.put(track.id, state) }
            }
        }
    }

    private suspend fun decode(context: Context, track: AudioFile): TrackArtworkState =
        withContext(Dispatchers.IO) {
            val bitmap = runCatching {
                albumArtBitmap(context, track) ?: embeddedArtworkBitmap(context, track)
            }.getOrNull()
            bitmap?.asImageBitmap()?.let(TrackArtworkState::Loaded) ?: TrackArtworkState.Missing
        }

    private fun albumArtBitmap(context: Context, track: AudioFile): Bitmap? {
        val resolver = context.contentResolver
        val albumId = resolver.query(
            track.uri,
            arrayOf(MediaStore.Audio.Media.ALBUM_ID),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else null
        } ?: return null
        if (albumId <= 0L) return null
        val artworkUri = ContentUris.withAppendedId(Uri.parse(ALBUM_ART_BASE), albumId)
        return resolver.openInputStream(artworkUri)?.use(::decodeSampled)
    }

    private fun embeddedArtworkBitmap(context: Context, track: AudioFile): Bitmap? = runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, track.uri)
            retriever.embeddedPicture?.let { picture ->
                ByteArrayInputStream(picture).use(::decodeSampled)
            }
        } finally {
            retriever.release()
        }
    }.getOrNull()

    private fun decodeSampled(stream: InputStream): Bitmap? {
        val bytes = stream.readBytes()
        if (bytes.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sampleSize = 1
        while (bounds.outWidth / (sampleSize * 2) >= TARGET_PX &&
            bounds.outHeight / (sampleSize * 2) >= TARGET_PX
        ) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }
}

@Composable
private fun PermissionGate(
    denied: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.permission_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.permission_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onRequest) {
            Text(text = stringResource(R.string.permission_grant))
        }
        if (denied) {
            TextButton(onClick = onOpenSettings) {
                Text(text = stringResource(R.string.open_settings))
            }
        }
    }
}

@Composable
private fun LoadingState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun MessageState(
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onAction) {
            Text(text = actionLabel)
        }
    }
}

internal fun shareTracks(context: Context, tracks: List<AudioFile>): Boolean {
    if (tracks.isEmpty()) return false
    return runCatching {
        val uris = tracks.map { it.uri }
        val sendIntent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "audio/*"
                putExtra(Intent.EXTRA_STREAM, uris.first())
                clipData = ClipData.newRawUri(null, uris.first())
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "audio/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                clipData = ClipData.newRawUri(null, uris.first()).apply {
                    uris.drop(1).forEach { addItem(ClipData.Item(it)) }
                }
            }
        }
        sendIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val chooser = Intent.createChooser(sendIntent, "مشاركة").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }.isSuccess
}

@Suppress("DEPRECATION")
private fun audioPermissions(): Array<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    arrayOf(Manifest.permission.READ_MEDIA_AUDIO)
} else {
    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

private fun Context.hasAudioAccess(): Boolean =
    ContextCompat.checkSelfPermission(this, audioPermissions().first()) == PackageManager.PERMISSION_GRANTED

private fun Context.openAppSettings() {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(intent)
}
