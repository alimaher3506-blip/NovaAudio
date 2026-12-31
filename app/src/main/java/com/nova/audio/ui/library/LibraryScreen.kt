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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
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
import com.nova.audio.ui.theme.NovaBackground
import com.nova.audio.ui.theme.NovaThemeGradients
import com.nova.audio.ui.theme.novaContentGradientBrush
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.InputStream

private val HeaderPillColor = Color(0x3D000000)
private val TabCapsuleColor = Color(0x33000000)
private val ActiveTabPillColor = Color(0xF2FFFFFF)
private val ActiveTabTextColor = Color(0xFF181A1F)
private val InactiveTabTextColor = Color(0xEBFFFFFF)
private val MenuContainerColor = Color(0xF51A1B20)
private val MultiSelectBarColor = Color(0xF5121316)
private val PrimaryTextColor = Color(0xFAFFFFFF)
private val SecondaryTextColor = Color(0xD9FFFFFF)
private val ItemSurfaceColor = Color(0x33101216)
private val ItemCurrentSurfaceColor = Color(0x4D101216)
private val ItemBorderColor = Color(0x1FFFFFFF)

private const val UNKNOWN_FOLDER = "مجلدات أخرى"

/** Compact pill sections of the library. The order and visibility are user owned. */
private enum class LibrarySection(val id: String, val label: String) {
    All("all", "الكل"),
    Favorites("favorites", "المفضلة"),
    Playlists("playlists", "قوائم التشغيل"),
    Groups("groups", "المجموعات"),
    Folders("folders", "المجلدات"),
    ;

    val isGrouped: Boolean
        get() = this == Playlists || this == Groups || this == Folders

    companion object {
        val defaultOrder: List<LibrarySection> = listOf(All, Favorites, Playlists, Groups, Folders)

        fun byId(id: String?): LibrarySection = defaultOrder.firstOrNull { it.id == id } ?: All

        fun resolveOrder(storedOrder: List<String>, hiddenIds: Set<String>): List<LibrarySection> {
            val known = storedOrder.mapNotNull { stored -> defaultOrder.firstOrNull { it.id == stored } }
            val ordered = (known + defaultOrder.filterNot { it in known }).distinct()
            val visible = ordered.filterNot { it != All && it.id in hiddenIds }
            return visible.ifEmpty { listOf(All) }
        }
    }
}

/** Sort orders offered by the header sort menu. */
private enum class LibrarySortOption(val id: String, val label: String) {
    Name("name", "الاسم"),
    Duration("duration", "المدة"),
    DateAdded("date_added", "تاريخ الإضافة"),
    Size("size", "الحجم"),
    ;

    companion object {
        val all: List<LibrarySortOption> = listOf(Name, Duration, DateAdded, Size)

        fun byId(id: String?): LibrarySortOption = all.firstOrNull { it.id == id } ?: Name
    }
}

private data class LibraryGroupEntry(
    val key: String,
    val title: String,
    val subtitle: String,
    val count: Int,
    val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    playback: PlaybackState,
    actions: PlaybackActions,
    onOpenNowPlaying: () -> Unit,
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
    val playlistTracks by libraryViewModel.playlistTracks.collectAsStateWithLifecycle()
    val themeGradientId by libraryViewModel.themeGradientId.collectAsStateWithLifecycle()
    val storedTabOrder by libraryViewModel.libraryTabOrder.collectAsStateWithLifecycle()
    val hiddenTabIds by libraryViewModel.hiddenLibraryTabs.collectAsStateWithLifecycle()
    val storedSelectedTab by libraryViewModel.selectedLibraryTab.collectAsStateWithLifecycle()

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
    var sortOptionId by rememberSaveable { mutableStateOf(LibrarySortOption.Name.id) }
    var selectedSectionId by rememberSaveable { mutableStateOf("") }
    var openedGroup by rememberSaveable { mutableStateOf<String?>(null) }

    val sortOption = LibrarySortOption.byId(sortOptionId)
    val allSections = LibrarySection.resolveOrder(storedTabOrder, emptySet())
    val visibleSections = LibrarySection.resolveOrder(storedTabOrder, hiddenTabIds)
    val activeSection = LibrarySection.byId(selectedSectionId.ifBlank { storedSelectedTab })
        .takeIf { it in visibleSections }
        ?: visibleSections.first()

    val readyTracks = (uiState as? LibraryUiState.Ready)?.tracks.orEmpty()
    val favoriteTracks = readyTracks.filter { it.id in playback.favoriteIds }
    val sectionTracks = when (activeSection) {
        LibrarySection.All -> readyTracks
        LibrarySection.Favorites -> favoriteTracks
        LibrarySection.Playlists -> openedGroup?.let { name ->
            readyTracks.filter { it.id in playlistTracks[name.lowercase()].orEmpty() }
        }.orEmpty()

        LibrarySection.Groups -> openedGroup?.let { artist ->
            readyTracks.filter { it.artist == artist }
        }.orEmpty()

        LibrarySection.Folders -> openedGroup?.let { folder ->
            readyTracks.filter { it.folderLabel() == folder }
        }.orEmpty()
    }
    val searchTerm = searchQuery.trim()
    val visibleTracks = (if (searchTerm.isEmpty()) {
        sectionTracks
    } else {
        sectionTracks.filter { it.matchesSearch(searchTerm) }
    }).sortedFor(sortOption)

    val groups = when (activeSection) {
        LibrarySection.Playlists -> playlists.map { name ->
            LibraryGroupEntry(
                key = name,
                title = name,
                subtitle = "قائمة تشغيل",
                count = playlistTracks[name.lowercase()].orEmpty().size,
                icon = Icons.Default.PlaylistPlay,
            )
        }

        LibrarySection.Groups -> readyTracks.groupBy { it.artist }
            .map { (artist, tracks) ->
                LibraryGroupEntry(
                    key = artist,
                    title = artist,
                    subtitle = "فنان",
                    count = tracks.size,
                    icon = Icons.Default.Person,
                )
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })

        LibrarySection.Folders -> readyTracks.groupBy { it.folderLabel() }
            .map { (folder, tracks) ->
                LibraryGroupEntry(
                    key = folder,
                    title = folder,
                    subtitle = "مجلد",
                    count = tracks.size,
                    icon = Icons.Default.Folder,
                )
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })

        else -> emptyList()
    }

    val selectedTracks = readyTracks.filter { it.id in selectedIds }
    val isSelectionMode = selectedIds.isNotEmpty()
    val allSelected = visibleTracks.isNotEmpty() && visibleTracks.all { it.id in selectedIds }
    val allSelectedFavorite = selectedIds.isNotEmpty() && selectedIds.all { it in playback.favoriteIds }
    val miniPlayerVisible = playback.currentTrack != null

    val showMessage: (String) -> Unit = { message ->
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    val selectSection: (LibrarySection) -> Unit = { section ->
        openedGroup = null
        selectedSectionId = section.id
        libraryViewModel.selectLibraryTab(section.id)
    }

    val toggleSectionVisibility: (LibrarySection) -> Unit = { section ->
        if (section != LibrarySection.All) {
            libraryViewModel.setTabVisible(section.id, section.id in hiddenTabIds)
        }
    }

    val moveSectionUp: (LibrarySection) -> Unit = { section ->
        val order = allSections.map { it.id }.toMutableList()
        val index = order.indexOf(section.id)
        if (index > 0) {
            order[index] = order[index - 1]
            order[index - 1] = section.id
            libraryViewModel.setLibraryTabOrder(order)
        }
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

    BackHandler(enabled = !isSelectionMode && openedGroup != null) {
        openedGroup = null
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
            showMessage("تعذر حذف بعض العناصر")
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
            .background(NovaBackground),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(novaContentGradientBrush(themeGradientId)),
        )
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
                            libraryViewModel.selectAll(visibleTracks)
                        }
                    },
                    onClose = { libraryViewModel.clearSelection() },
                )
            } else {
                LibraryHeaderPill(
                    sortOption = sortOption,
                    onSortSelected = { sortOptionId = it.id },
                    themeGradientId = themeGradientId,
                    onThemeSelected = libraryViewModel::selectThemeGradient,
                    allSections = allSections,
                    hiddenSectionIds = hiddenTabIds,
                    onToggleSection = toggleSectionVisibility,
                    onMoveSectionUp = moveSectionUp,
                    refreshEnabled = hasPermission,
                    onRefresh = { libraryViewModel.loadLibrary(force = true) },
                    searchExpanded = searchExpanded,
                    onSearchClick = {
                        searchExpanded = !searchExpanded
                        if (!searchExpanded) searchQuery = ""
                    },
                )
                Spacer(Modifier.height(6.dp))
                LibrarySectionStrip(
                    sections = visibleSections,
                    selected = activeSection,
                    onSelect = selectSection,
                )
                if (searchExpanded) {
                    Spacer(Modifier.height(6.dp))
                    LibrarySearchPill(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        onClose = {
                            searchQuery = ""
                            searchExpanded = false
                        },
                    )
                }
                if (activeSection.isGrouped && openedGroup != null) {
                    Spacer(Modifier.height(6.dp))
                    LibraryGroupBreadcrumb(
                        title = openedGroup.orEmpty(),
                        onBack = { openedGroup = null },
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

                            activeSection.isGrouped && openedGroup == null -> if (groups.isEmpty()) {
                                MessageState(
                                    title = "لا توجد عناصر",
                                    body = "لم نجد أي عنصر في هذا القسم بعد.",
                                    actionLabel = stringResource(R.string.refresh),
                                    onAction = { libraryViewModel.loadLibrary(force = true) },
                                )
                            } else {
                                LibraryGroupList(
                                    groups = groups,
                                    bottomPadding = when {
                                        isSelectionMode -> 84.dp
                                        miniPlayerVisible -> 92.dp
                                        else -> 20.dp
                                    },
                                    onOpen = { openedGroup = it.key },
                                )
                            }

                            visibleTracks.isEmpty() -> MessageState(
                                title = "لا توجد نتائج",
                                body = if (searchTerm.isEmpty()) {
                                    "لا توجد عناصر في هذا القسم."
                                } else {
                                    "لم نعثر على نتائج تطابق \"$searchTerm\"."
                                },
                                actionLabel = if (searchTerm.isEmpty()) {
                                    stringResource(R.string.refresh)
                                } else {
                                    "مسح البحث"
                                },
                                onAction = {
                                    if (searchTerm.isEmpty()) {
                                        libraryViewModel.loadLibrary(force = true)
                                    } else {
                                        searchQuery = ""
                                    }
                                },
                            )

                            else -> TrackList(
                                tracks = visibleTracks,
                                currentTrackId = playback.currentTrack?.id,
                                isPlaying = playback.isPlaying,
                                selectedIds = selectedIds,
                                isSelectionMode = isSelectionMode,
                                favoriteIds = playback.favoriteIds,
                                bottomPadding = when {
                                    isSelectionMode -> 84.dp
                                    miniPlayerVisible -> 92.dp
                                    else -> 20.dp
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
                                    showMessage("سيتم التشغيل بعد العنصر الحالي")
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
                onPrevious = actions.onPrevious,
                onNext = actions.onNext,
                onToggleFavorite = actions.onToggleFavorite,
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
                    start = 24.dp,
                    end = 24.dp,
                    bottom = if (miniPlayerVisible) 88.dp else 16.dp,
                ),
        ) {
            MultiSelectActionBar(
                allFavorite = allSelectedFavorite,
                renameEnabled = selectedIds.size == 1,
                propertiesEnabled = selectedIds.size == 1,
                onDelete = requestDelete,
                onShare = {
                    if (!shareTracks(context, selectedTracks)) {
                        showMessage("تعذر فتح المشاركة")
                    }
                },
                onFavorite = {
                    actions.onAddFavorites(selectedIds)
                    libraryViewModel.clearSelection()
                    showMessage("تمت الإضافة إلى المفضلة")
                },
                onRename = {
                    if (selectedIds.size == 1) showRenameDialog = true
                },
                onAddToPlaylist = { showPlaylistDialog = true },
                onPlayNext = {
                    actions.onPlayTracksNext(selectedTracks)
                    libraryViewModel.clearSelection()
                    showMessage("سيتم التشغيل بعد العنصر الحالي")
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
                        miniPlayerVisible -> 88.dp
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
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .height(42.dp),
        shape = CircleShape,
        color = HeaderPillColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 4.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "إغلاق",
                    tint = PrimaryTextColor,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = "تم تحديد $selectedCount",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = PrimaryTextColor,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onToggleSelectAll) {
                Text(
                    text = if (allSelected) "إلغاء التحديد" else "تحديد الكل",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryTextColor,
                )
            }
        }
    }
}

/**
 * Slim floating header: wordmark on the start edge and the search, sort and settings actions on the
 * end edge. Both menus are opaque so they stay readable over every gradient.
 */
@Composable
private fun LibraryHeaderPill(
    sortOption: LibrarySortOption,
    onSortSelected: (LibrarySortOption) -> Unit,
    themeGradientId: String,
    onThemeSelected: (String) -> Unit,
    allSections: List<LibrarySection>,
    hiddenSectionIds: Set<String>,
    onToggleSection: (LibrarySection) -> Unit,
    onMoveSectionUp: (LibrarySection) -> Unit,
    refreshEnabled: Boolean,
    onRefresh: () -> Unit,
    searchExpanded: Boolean,
    onSearchClick: () -> Unit,
) {
    var sortExpanded by remember { mutableStateOf(false) }
    var settingsExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .height(42.dp),
        shape = CircleShape,
        color = HeaderPillColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.library_title),
                fontSize = 18.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Bold,
                color = PrimaryTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.weight(1f))
            HeaderIconButton(
                icon = Icons.Default.Search,
                contentDescription = "بحث",
                onClick = onSearchClick,
                tint = if (searchExpanded) ActiveTabTextColor else PrimaryTextColor,
                background = if (searchExpanded) ActiveTabPillColor else Color.Transparent,
            )
            Box {
                HeaderIconButton(
                    icon = Icons.Default.Sort,
                    contentDescription = "ترتيب",
                    onClick = { sortExpanded = true },
                )
                DropdownMenu(
                    expanded = sortExpanded,
                    onDismissRequest = { sortExpanded = false },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MenuContainerColor,
                ) {
                    LibrarySortOption.all.forEach { option ->
                        val selected = option == sortOption
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = option.label,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = PrimaryTextColor,
                                )
                            },
                            leadingIcon = { MenuCheckIcon(selected) },
                            onClick = {
                                onSortSelected(option)
                                sortExpanded = false
                            },
                        )
                    }
                }
            }
            Box {
                HeaderIconButton(
                    icon = Icons.Default.Settings,
                    contentDescription = "الإعدادات",
                    onClick = { settingsExpanded = true },
                )
                DropdownMenu(
                    expanded = settingsExpanded,
                    onDismissRequest = { settingsExpanded = false },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MenuContainerColor,
                ) {
                    MenuSectionLabel("المظهر")
                    NovaThemeGradients.forEach { gradient ->
                        val selected = gradient.id == themeGradientId
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = gradient.label,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = PrimaryTextColor,
                                )
                            },
                            leadingIcon = {
                                Spacer(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(gradient.colors)),
                                )
                            },
                            trailingIcon = { MenuCheckIcon(selected) },
                            onClick = {
                                onThemeSelected(gradient.id)
                                settingsExpanded = false
                            },
                        )
                    }
                    MenuSectionLabel("أقسام المكتبة")
                    allSections.forEach { section ->
                        val visible = section == LibrarySection.All || section.id !in hiddenSectionIds
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = section.label,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = PrimaryTextColor,
                                )
                            },
                            leadingIcon = { MenuCheckIcon(visible) },
                            trailingIcon = {
                                if (section != LibrarySection.All) {
                                    IconButton(
                                        onClick = { onMoveSectionUp(section) },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowUp,
                                            contentDescription = "تقديم القسم",
                                            tint = SecondaryTextColor,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            },
                            onClick = {
                                if (section != LibrarySection.All) onToggleSection(section)
                                settingsExpanded = false
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "تحديث المكتبة",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = PrimaryTextColor,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = SecondaryTextColor,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        enabled = refreshEnabled,
                        onClick = {
                            onRefresh()
                            settingsExpanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = PrimaryTextColor,
    background: Color = Color.Transparent,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun MenuCheckIcon(visible: Boolean) {
    Icon(
        imageVector = Icons.Default.Check,
        contentDescription = null,
        tint = if (visible) PrimaryTextColor else Color.Transparent,
        modifier = Modifier.size(18.dp),
    )
}

@Composable
private fun MenuSectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = SecondaryTextColor,
        modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 4.dp),
    )
}

@Composable
private fun LibrarySectionStrip(
    sections: List<LibrarySection>,
    selected: LibrarySection,
    onSelect: (LibrarySection) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .height(40.dp),
        shape = CircleShape,
        color = TabCapsuleColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            sections.forEach { section ->
                val isSelected = section == selected
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) ActiveTabPillColor else Color.Transparent)
                        .clickable { onSelect(section) }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = section.label,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isSelected) ActiveTabTextColor else InactiveTabTextColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun LibrarySearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .height(38.dp),
        shape = CircleShape,
        color = TabCapsuleColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (query.isEmpty()) {
                    Text(
                        text = "ابحث عن اسم أو فنان أو ألبوم",
                        fontSize = 13.sp,
                        color = SecondaryTextColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    singleLine = true,
                    textStyle = TextStyle(
                        textAlign = TextAlign.Center,
                        color = PrimaryTextColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    cursorBrush = SolidColor(PrimaryTextColor),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "إغلاق البحث",
                    tint = SecondaryTextColor,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun LibraryGroupBreadcrumb(
    title: String,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .height(34.dp)
            .clip(CircleShape)
            .background(TabCapsuleColor)
            .clickable(onClick = onBack)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "رجوع",
            tint = SecondaryTextColor,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = PrimaryTextColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LibraryGroupList(
    groups: List<LibraryGroupEntry>,
    bottomPadding: Dp,
    onOpen: (LibraryGroupEntry) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(items = groups, key = { it.key }) { group ->
            LibraryGroupRow(group = group, onClick = { onOpen(group) })
        }
    }
}

@Composable
private fun LibraryGroupRow(
    group: LibraryGroupEntry,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ItemSurfaceColor)
            .border(1.dp, ItemBorderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x33FFFFFF)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = group.icon,
                contentDescription = null,
                tint = PrimaryTextColor,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = group.title,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${group.subtitle} · ${group.count} عنصر",
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = SecondaryTextColor,
                maxLines = 1,
            )
        }
        Icon(
            imageVector = Icons.Default.KeyboardArrowLeft,
            contentDescription = "فتح",
            tint = SecondaryTextColor,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Compact icon-only action bar shown while tracks are selected. */
@Composable
private fun MultiSelectActionBar(
    allFavorite: Boolean,
    renameEnabled: Boolean,
    propertiesEnabled: Boolean,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onFavorite: () -> Unit,
    onRename: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onPlayNext: () -> Unit,
    onProperties: () -> Unit,
) {
    var moreExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = CircleShape,
        color = MultiSelectBarColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            BarIconButton(
                icon = Icons.Default.Delete,
                contentDescription = "حذف",
                enabled = true,
                onClick = onDelete,
            )
            BarIconButton(
                icon = Icons.Default.Share,
                contentDescription = "مشاركة",
                enabled = true,
                onClick = onShare,
            )
            BarIconButton(
                icon = if (allFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = "المفضلة",
                enabled = true,
                onClick = onFavorite,
            )
            Box {
                BarIconButton(
                    icon = Icons.Default.MoreVert,
                    contentDescription = "المزيد",
                    enabled = true,
                    onClick = { moreExpanded = true },
                )
                DropdownMenu(
                    expanded = moreExpanded,
                    onDismissRequest = { moreExpanded = false },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MenuContainerColor,
                ) {
                    MenuActionItem(
                        icon = Icons.Default.QueueMusic,
                        label = "تشغيل التالي",
                        enabled = true,
                        onClick = {
                            moreExpanded = false
                            onPlayNext()
                        },
                    )
                    MenuActionItem(
                        icon = Icons.Default.Edit,
                        label = "إعادة تسمية",
                        enabled = renameEnabled,
                        onClick = {
                            moreExpanded = false
                            onRename()
                        },
                    )
                    MenuActionItem(
                        icon = Icons.Default.PlaylistAdd,
                        label = "إضافة إلى قائمة تشغيل",
                        enabled = true,
                        onClick = {
                            moreExpanded = false
                            onAddToPlaylist()
                        },
                    )
                    MenuActionItem(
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
private fun BarIconButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) PrimaryTextColor else Color(0x66FFFFFF),
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun MenuActionItem(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = if (enabled) PrimaryTextColor else Color(0x99FFFFFF),
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) SecondaryTextColor else Color(0x66FFFFFF),
                modifier = Modifier.size(20.dp),
            )
        },
        enabled = enabled,
        onClick = onClick,
    )
}

/**
 * Popup provider for the per-track overflow menu: the menu opens downward under the three dot
 * button and only flips above it when the bottom edge (mini player or navigation bar) would clip it.
 */
private class TrackMenuPositionProvider(
    private val anchor: IntRect,
    private val gapPx: Int,
    private val edgeMarginPx: Int,
) : PopupPositionProvider {

    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val spaceBelow = windowSize.height - anchor.bottom - gapPx - edgeMarginPx
        val spaceAbove = anchor.top - gapPx - edgeMarginPx
        val openUpward = popupContentSize.height > spaceBelow && spaceAbove >= popupContentSize.height

        val y = if (openUpward) {
            (anchor.top - gapPx - popupContentSize.height).coerceAtLeast(edgeMarginPx)
        } else {
            (anchor.bottom + gapPx).coerceAtMost(
                (windowSize.height - edgeMarginPx - popupContentSize.height).coerceAtLeast(edgeMarginPx),
            )
        }

        val maxX = (windowSize.width - edgeMarginPx - popupContentSize.width).coerceAtLeast(edgeMarginPx)
        val x = if (layoutDirection == LayoutDirection.Rtl) {
            anchor.left.coerceIn(edgeMarginPx, maxX)
        } else {
            (anchor.right - popupContentSize.width).coerceIn(edgeMarginPx, maxX)
        }

        return IntOffset(x, y)
    }
}

@Composable
private fun TrackOverflowMenu(
    anchorBounds: IntRect,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    val positionProvider = remember(anchorBounds, density) {
        TrackMenuPositionProvider(
            anchor = anchorBounds,
            gapPx = with(density) { 4.dp.roundToPx() },
            edgeMarginPx = with(density) { 12.dp.roundToPx() },
        )
    }

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true),
    ) {
        Surface(
            modifier = Modifier.width(IntrinsicSize.Max),
            shape = RoundedCornerShape(18.dp),
            color = MenuContainerColor,
            shadowElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier.padding(vertical = 4.dp),
                content = content,
            )
        }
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
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(
            items = tracks,
            key = { _, track -> track.id },
            contentType = { _, _ -> "audio-track" },
        ) { index, track ->
            TrackCard(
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
private fun TrackCard(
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
    var menuAnchorBounds by remember { mutableStateOf<IntRect?>(null) }
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                when {
                    isSelected -> scheme.primary.copy(alpha = 0.30f)
                    isCurrent -> ItemCurrentSurfaceColor
                    else -> ItemSurfaceColor
                },
            )
            .border(
                width = 1.dp,
                color = if (isSelected) scheme.primary.copy(alpha = 0.75f) else ItemBorderColor,
                shape = shape,
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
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
                corner = 14.dp,
                modifier = if (isCurrent) {
                    Modifier.border(
                        width = 1.5.dp,
                        color = scheme.primary.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(14.dp),
                    )
                } else {
                    Modifier
                },
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .padding(3.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(scheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = scheme.onPrimary,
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
                color = PrimaryTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = track.artist,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Medium,
                color = SecondaryTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.width(8.dp))

        Text(
            text = track.formattedDuration,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = SecondaryTextColor,
        )

        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .clickable { menuExpanded = true }
                .onGloballyPositioned { coordinates ->
                    val bounds = coordinates.boundsInWindow()
                    menuAnchorBounds = IntRect(
                        left = bounds.left.toInt(),
                        top = bounds.top.toInt(),
                        right = bounds.right.toInt(),
                        bottom = bounds.bottom.toInt(),
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.more_options),
                tint = SecondaryTextColor,
                modifier = Modifier.size(20.dp),
            )
        }
    }

    val anchorBounds = menuAnchorBounds
    if (menuExpanded && anchorBounds != null) {
        TrackOverflowMenu(
            anchorBounds = anchorBounds,
            onDismissRequest = { menuExpanded = false },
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
                icon = Icons.Default.QueueMusic,
                label = "تشغيل التالي",
                onClick = {
                    menuExpanded = false
                    onPlayNext()
                },
            )
            TrackMenuItem(
                icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                label = if (isFavorite) {
                    stringResource(R.string.favorite_remove)
                } else {
                    stringResource(R.string.favorite_add)
                },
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
                label = "خصائص الملف",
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

@Composable
private fun TrackMenuItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = PrimaryTextColor,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SecondaryTextColor,
                modifier = Modifier.size(20.dp),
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
            .background(
                if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color(0x4DFFFFFF)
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

            else -> Icon(
                imageVector = Icons.Default.Album,
                contentDescription = null,
                tint = PrimaryTextColor,
                modifier = Modifier.size(size * 0.4f),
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
    return Brush.linearGradient(listOf(start.copy(alpha = 0.85f), end))
}

private fun AudioFile.matchesSearch(query: String): Boolean =
    title.contains(query, ignoreCase = true) ||
        artist.contains(query, ignoreCase = true) ||
        album.contains(query, ignoreCase = true)

private fun AudioFile.folderLabel(): String = folderName.ifBlank { UNKNOWN_FOLDER }

private fun List<AudioFile>.sortedFor(option: LibrarySortOption): List<AudioFile> = when (option) {
    LibrarySortOption.Name -> sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    LibrarySortOption.Duration -> sortedByDescending { it.durationMs }
    LibrarySortOption.DateAdded -> sortedByDescending { it.dateAddedSeconds }
    LibrarySortOption.Size -> sortedByDescending { it.sizeBytes }
}

internal sealed interface TrackArtworkState {
    data object Missing : TrackArtworkState

    data class Loaded(val image: ImageBitmap) : TrackArtworkState
}

private object TrackArtworkCache {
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
            color = PrimaryTextColor,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.permission_body),
            style = MaterialTheme.typography.bodyMedium,
            color = SecondaryTextColor,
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
            color = PrimaryTextColor,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = SecondaryTextColor,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onAction) {
            Text(text = actionLabel)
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
