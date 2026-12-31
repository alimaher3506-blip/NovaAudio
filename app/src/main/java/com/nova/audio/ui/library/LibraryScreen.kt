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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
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
import com.nova.audio.ui.player.PlaybackActions
import com.nova.audio.ui.theme.LocalNovaGradientTheme
import com.nova.audio.ui.theme.NovaOnWhiteControl
import com.nova.audio.ui.theme.NovaOpaqueSurface
import com.nova.audio.ui.theme.verticalBrush
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.InputStream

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

    val uiState by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val selectedIds by libraryViewModel.selectedTrackIds.collectAsStateWithLifecycle()
    val playlists by libraryViewModel.playlists.collectAsStateWithLifecycle()

    var hasPermission by remember { mutableStateOf(context.hasAudioAccess()) }
    var permissionDenied by remember { mutableStateOf(false) }

    var showRenameDialog by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var showPropertiesFor by remember { mutableStateOf<AudioFile?>(null) }
    var pendingDeleteIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingDeletedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingRename by remember { mutableStateOf<Pair<AudioFile, String>?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val readyTracks = (uiState as? LibraryUiState.Ready)?.tracks.orEmpty()
    val searchTerm = searchQuery.trim()
    val isSearching = searchTerm.isNotEmpty()
    val visibleTracks = remember(readyTracks, searchTerm) {
        if (searchTerm.isEmpty()) readyTracks else readyTracks.filter { it.matchesSearch(searchTerm) }
    }
    val selectionPool = if (isSearching) visibleTracks else readyTracks
    val selectedTracks = remember(readyTracks, selectedIds) {
        readyTracks.filter { it.id in selectedIds }
    }
    val isSelectionMode = selectedIds.isNotEmpty()
    val allSelected = selectionPool.isNotEmpty() && selectionPool.all { it.id in selectedIds }
    val miniPlayerVisible = playback.currentTrack != null

    val showMessage: (String) -> Unit = { message ->
        scope.launch { snackbarHostState.showSnackbar(message) }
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
            .background(LocalNovaGradientTheme.current.verticalBrush()),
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
                LibraryHeader(
                    trackCount = (uiState as? LibraryUiState.Ready)?.tracks?.size,
                    refreshEnabled = hasPermission,
                    onRefresh = { libraryViewModel.loadLibrary(force = true) },
                    onOpenSettings = onOpenSettings,
                )
                if (hasPermission && readyTracks.isNotEmpty()) {
                    LibrarySearchField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        resultCount = visibleTracks.size,
                    )
                    ShuffleActionBar(
                        onShufflePlay = {
                            val shuffled = visibleTracks.shuffled()
                            if (shuffled.isNotEmpty()) actions.onTrackSelected(shuffled, 0)
                        },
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

                        is LibraryUiState.Ready -> when {
                            state.tracks.isEmpty() -> MessageState(
                                title = stringResource(R.string.empty_state_title),
                                body = stringResource(R.string.empty_state_body),
                                actionLabel = stringResource(R.string.refresh),
                                onAction = { libraryViewModel.loadLibrary(force = true) },
                            )

                            visibleTracks.isEmpty() -> MessageState(
                                title = "لا توجد نتائج",
                                body = "لم نعثر على ملفات صوتية تطابق \"$searchTerm\".",
                                actionLabel = "مسح البحث",
                                onAction = { searchQuery = "" },
                            )

                            else -> TrackList(
                                tracks = visibleTracks,
                                currentTrackId = playback.currentTrack?.id,
                                isPlaying = playback.isPlaying,
                                selectedIds = selectedIds,
                                isSelectionMode = isSelectionMode,
                                favoriteIds = playback.favoriteIds,
                                bottomPadding = when {
                                    isSelectionMode -> 128.dp
                                    miniPlayerVisible -> 96.dp
                                    else -> 24.dp
                                },
                                onTrackClick = { index, track ->
                                    if (isSelectionMode) {
                                        libraryViewModel.toggleSelection(track.id)
                                    } else {
                                        actions.onTrackSelected(visibleTracks, index)
                                    }
                                },
                                onTrackLongPress = { track ->
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (isSelectionMode) {
                                        libraryViewModel.toggleSelection(track.id)
                                    } else {
                                        libraryViewModel.selectOnly(track.id)
                                    }
                                },
                                onPlayNow = { index, _ ->
                                    actions.onTrackSelected(visibleTracks, index)
                                },
                                onPlayNext = { track ->
                                    actions.onPlayTracksNext(listOf(track))
                                    showMessage("سيتم التشغيل بعد الملف الصوتي الحالي")
                                },
                                onToggleFavorite = { track ->
                                    val wasFavorite = track.id in playback.favoriteIds
                                    actions.onToggleFavorite(track.id)
                                    showMessage(
                                        if (wasFavorite) {
                                            "تمت الإزالة من المفضلة"
                                        } else {
                                            "تمت الإضافة إلى المفضلة"
                                        },
                                    )
                                },
                                onShare = { track ->
                                    if (!shareTracks(context, listOf(track))) {
                                        showMessage("تعذر فتح المشاركة")
                                    }
                                },
                                onProperties = { track -> showPropertiesFor = track },
                                onSelect = { track ->
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    libraryViewModel.selectOnly(track.id)
                                },
                            )
                        }
                    }
                }
            }
        }

        if (miniPlayerVisible) {
            MiniPlayer(
                state = playback,
                onTogglePlayPause = actions.onTogglePlayPause,
                onNext = actions.onNext,
                onOpen = onOpenNowPlaying,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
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
                    bottom = if (miniPlayerVisible) 96.dp else 14.dp,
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
                    showMessage("سيتم التشغيل بعد الملف الصوتي الحالي")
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
                        isSelectionMode -> 112.dp
                        miniPlayerVisible -> 112.dp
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
            containerColor = NovaOpaqueSurface,
            contentColor = Color.White,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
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
            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "إغلاق",
                tint = Color.White,
            )
        }
        Text(
            text = "تم تحديد $selectedCount",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = if (allSelected) "إلغاء التحديد" else "تحديد الكل",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onToggleSelectAll)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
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

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(NovaOpaqueSurface)
            .padding(horizontal = 6.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            ActionItem(
                icon = Icons.Default.Delete,
                label = "حذف",
                enabled = true,
                onClick = onDelete,
            )
            ActionItem(
                icon = Icons.Default.Share,
                label = "مشاركة",
                enabled = true,
                onClick = onShare,
            )
            ActionItem(
                icon = Icons.Default.FavoriteBorder,
                label = "المفضلة",
                enabled = true,
                onClick = onAddFavorite,
            )
            Box {
                ActionItem(
                    icon = Icons.Default.MoreVert,
                    label = "المزيد",
                    enabled = true,
                    onClick = { moreExpanded = true },
                )
                DropdownMenu(
                    expanded = moreExpanded,
                    onDismissRequest = { moreExpanded = false },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = NovaOpaqueSurface,
                ) {
                    OverflowMenuItem(
                        icon = Icons.Default.Edit,
                        label = "إعادة تسمية",
                        enabled = renameEnabled,
                        onClick = {
                            moreExpanded = false
                            onRename()
                        },
                    )
                    OverflowMenuItem(
                        icon = Icons.Default.PlaylistAdd,
                        label = "إضافة إلى قائمة تشغيل",
                        enabled = true,
                        onClick = {
                            moreExpanded = false
                            onAddToPlaylist()
                        },
                    )
                    OverflowMenuItem(
                        icon = Icons.Default.PlaylistPlay,
                        label = "تشغيل التالي",
                        enabled = true,
                        onClick = {
                            moreExpanded = false
                            onPlayNext()
                        },
                    )
                    OverflowMenuItem(
                        icon = Icons.Default.Info,
                        label = "معلومات الملف",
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
private fun OverflowMenuItem(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                color = if (enabled) Color.White else Color.White.copy(alpha = 0.38f),
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) Color.White else Color.White.copy(alpha = 0.38f),
            )
        },
        enabled = enabled,
        onClick = onClick,
    )
}

@Composable
private fun ActionItem(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val tint = if (enabled) Color.White else Color.White.copy(alpha = 0.38f)
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            maxLines = 1,
        )
    }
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
            text = "معلومات الملف",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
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
                CircularProgressIndicator(color = Color.White)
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
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.78f),
            modifier = Modifier.width(96.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LibraryHeader(
    trackCount: Int?,
    refreshEnabled: Boolean,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, top = 18.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(Color.White.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.AudioFile,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Nova Audio",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = if (trackCount == null) {
                    "مكتبتك الصوتية على هذا الجهاز"
                } else {
                    "$trackCount ملف صوتي على هذا الجهاز"
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(
            onClick = onRefresh,
            enabled = refreshEnabled,
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f)),
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "تحديث المكتبة",
                tint = if (refreshEnabled) Color.White else Color.White.copy(alpha = 0.40f),
            )
        }
        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f)),
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "الإعدادات",
                tint = Color.White,
            )
        }
    }
}

@Composable
private fun ShuffleActionBar(onShufflePlay: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 4.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "تشغيل عشوائي",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "خلط كل المقاطع الصوتية",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.85f),
            )
        }
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable(onClick = onShufflePlay),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Shuffle,
                contentDescription = "تشغيل عشوائي",
                tint = NovaOnWhiteControl,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun LibrarySearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    resultCount: Int,
) {
    val focusManager = LocalFocusManager.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 4.dp),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    text = "ابحث عن ملف صوتي أو فنان أو ألبوم",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = Color.White,
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "مسح البحث",
                            tint = Color.White,
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White.copy(alpha = 0.16f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.12f),
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.White.copy(alpha = 0.30f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = Color.White,
                focusedPlaceholderColor = Color.White.copy(alpha = 0.80f),
                unfocusedPlaceholderColor = Color.White.copy(alpha = 0.80f),
                focusedLeadingIconColor = Color.White,
                unfocusedLeadingIconColor = Color.White,
                focusedTrailingIconColor = Color.White,
                unfocusedTrailingIconColor = Color.White,
            ),
        )
        if (query.isNotBlank()) {
            Text(
                text = "$resultCount نتيجة",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.padding(start = 16.dp, top = 6.dp),
            )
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
            start = 8.dp,
            end = 8.dp,
            top = 4.dp,
            bottom = bottomPadding,
        ),
    ) {
        itemsIndexed(
            items = tracks,
            key = { _, track -> track.id },
            contentType = { _, _ -> "audio-row" },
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
            if (index < tracks.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 64.dp, end = 12.dp),
                    thickness = 1.dp,
                    color = Color.White.copy(alpha = 0.14f),
                )
            }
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
            .background(if (isSelected) Color.White.copy(alpha = 0.20f) else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = 6.dp, end = 2.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isSelectionMode) {
            SelectionIndicator(isSelected = isSelected)
            Spacer(Modifier.width(8.dp))
        }

        Box(contentAlignment = Alignment.BottomEnd) {
            TrackArtworkView(
                track = track,
                size = 52.dp,
                corner = 12.dp,
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .padding(2.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = NovaOnWhiteControl,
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
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = track.artist,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Text(
            text = track.formattedDuration,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = 0.85f),
        )

        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "خيارات إضافية",
                    tint = Color.White,
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                shape = RoundedCornerShape(18.dp),
                containerColor = NovaOpaqueSurface,
            ) {
                TrackMenuItem(
                    icon = Icons.Default.PlayArrow,
                    label = "تشغيل الآن",
                    onClick = {
                        menuExpanded = false
                        onPlayNow()
                    },
                )
                TrackMenuItem(
                    icon = Icons.Default.PlaylistPlay,
                    label = "تشغيل التالي",
                    onClick = {
                        menuExpanded = false
                        onPlayNext()
                    },
                )
                TrackMenuItem(
                    icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    label = if (isFavorite) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                    onClick = {
                        menuExpanded = false
                        onToggleFavorite()
                    },
                )
                TrackMenuItem(
                    icon = Icons.Default.Share,
                    label = "مشاركة",
                    onClick = {
                        menuExpanded = false
                        onShare()
                    },
                )
                TrackMenuItem(
                    icon = Icons.Default.Info,
                    label = "معلومات الملف",
                    onClick = {
                        menuExpanded = false
                        onProperties()
                    },
                )
                TrackMenuItem(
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
private fun TrackMenuItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(text = label, color = Color.White) },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
            )
        },
        onClick = onClick,
    )
}

@Composable
private fun SelectionIndicator(isSelected: Boolean) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (isSelected) Color.White else Color.White.copy(alpha = 0.24f)),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = NovaOnWhiteControl,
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

            else -> Icon(
                imageVector = Icons.Default.AudioFile,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.4f),
            )
        }
    }
}

/** Dominant colour of the cached artwork, used for the subtle player backdrop tint. */
@Composable
internal fun rememberTrackDominantColor(track: AudioFile?): Color? {
    val context = LocalContext.current
    var dominant by remember(track?.id) { mutableStateOf<Color?>(null) }
    LaunchedEffect(track?.id) {
        val current = track ?: return@LaunchedEffect
        val state = TrackArtworkCache.load(context.applicationContext, current)
        dominant = (state as? TrackArtworkState.Loaded)?.dominant
    }
    return dominant
}

@Composable
private fun placeholderBrush(seed: Long): Brush {
    val colors = LocalNovaGradientTheme.current.colors
    val start = colors.first().copy(alpha = 0.85f)
    val end = colors.last().copy(alpha = 0.85f)
    return if (seed % 2L == 0L) {
        Brush.linearGradient(listOf(start, end))
    } else {
        Brush.linearGradient(listOf(end, start))
    }
}

private fun AudioFile.matchesSearch(query: String): Boolean =
    title.contains(query, ignoreCase = true) ||
        artist.contains(query, ignoreCase = true) ||
        album.contains(query, ignoreCase = true)

internal sealed interface TrackArtworkState {
    data object Missing : TrackArtworkState

    data class Loaded(val image: ImageBitmap, val dominant: Color) : TrackArtworkState
}

private object TrackArtworkCache {
    private const val MAX_ENTRIES = 96
    private const val TARGET_PX = 160
    private const val DOMINANT_SAMPLE = 16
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
            if (bitmap == null) {
                TrackArtworkState.Missing
            } else {
                val image = bitmap.asImageBitmap()
                TrackArtworkState.Loaded(image, dominantColorOf(image))
            }
        }

    /** Averages a coarse pixel grid so each screen can tint its backdrop with the artwork. */
    private fun dominantColorOf(image: ImageBitmap): Color {
        val pixels = image.toPixelMap()
        var red = 0f
        var green = 0f
        var blue = 0f
        var count = 0
        val stepX = (pixels.width / DOMINANT_SAMPLE).coerceAtLeast(1)
        val stepY = (pixels.height / DOMINANT_SAMPLE).coerceAtLeast(1)
        var y = 0
        while (y < pixels.height) {
            var x = 0
            while (x < pixels.width) {
                val pixel = pixels[x, y]
                if (pixel.alpha > 0.5f) {
                    red += pixel.red
                    green += pixel.green
                    blue += pixel.blue
                    count++
                }
                x += stepX
            }
            y += stepY
        }
        if (count == 0) return Color.Transparent
        return Color(red / count, green / count, blue / count)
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
                .background(Color.White.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(36.dp),
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = "اسمح لتطبيق Nova Audio بالوصول إلى ملفاتك الصوتية",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "امنح الوصول إلى الملفات الصوتية على هذا الجهاز لبناء مكتبتك. لا يغادر أي شيء هاتفك.",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.88f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onRequest,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = NovaOnWhiteControl,
            ),
        ) {
            Text(text = "السماح بالوصول", fontWeight = FontWeight.Bold)
        }
        if (denied) {
            Text(
                text = "فتح إعدادات التطبيق",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier
                    .padding(top = 10.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenSettings)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun LoadingState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = Color.White)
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
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = body,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.88f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onAction,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = NovaOnWhiteControl,
            ),
        ) {
            Text(text = actionLabel, fontWeight = FontWeight.Bold)
        }
    }
}

private fun shareTracks(context: Context, tracks: List<AudioFile>): Boolean {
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
