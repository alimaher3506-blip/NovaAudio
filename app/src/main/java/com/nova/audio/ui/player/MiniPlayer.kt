package com.nova.audio.ui.player

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nova.audio.data.AudioFile
import com.nova.audio.playback.PlaybackState
import com.nova.audio.ui.library.TrackArtworkView
import com.nova.audio.ui.theme.NovaPlayerChrome
import com.nova.audio.ui.theme.NovaTextPrimary
import com.nova.audio.ui.theme.NovaTextSecondary

private const val AUDIO_FILE_SUBTITLE = "ملف صوتي"

/** Vertical travel the user can drag the floating player through, above the bottom inset. */
private const val MAX_OFFSET_DP = 260f

/** Horizontal travel that counts as a swipe to the next/previous track. */
private val SWIPE_THRESHOLD = 48.dp

private val MINI_PLAYER_BORDER = Color(0x2EFFFFFF)

private val EXPANDED_HEIGHT = 64.dp
private val COLLAPSED_HEIGHT = 54.dp

/**
 * Floating opaque mini player: artwork, title with its favorite heart and the subtitle sit on the
 * right (start in RTL), the transport controls sit on the left (end in RTL) in strict LTR order
 * previous -> ring play/pause -> next.
 *
 * The capsule can be dragged vertically to float anywhere in the lower half of the screen, swiped
 * horizontally to skip tracks, and collapsed into a compact pill that leaves the list readable.
 */
@Composable
fun MiniPlayer(
    state: PlaybackState,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    verticalOffsetDp: Float = 0f,
    onVerticalOffsetChange: (Float) -> Unit = {},
    isCollapsed: Boolean = false,
    onToggleCollapsed: () -> Unit = {},
) {
    val track = state.currentTrack ?: return
    val duration = if (state.durationMs > 0L) state.durationMs else track.durationMs
    val progress = if (duration > 0L) {
        (state.currentPositionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val isFavorite = track.id in state.favoriteIds
    val subtitle = track.artist.takeIf { it.isNotBlank() } ?: AUDIO_FILE_SUBTITLE

    val haptics = LocalHapticFeedback.current
    val pxPerDp = LocalDensity.current.density
    val swipeThresholdPx = SWIPE_THRESHOLD.value * pxPerDp

    // Local copy of the offset so the drag feels instant while the persisted value catches up.
    var dragOffsetDp by remember {
        mutableFloatStateOf(verticalOffsetDp.coerceIn(0f, MAX_OFFSET_DP))
    }
    var horizontalDragPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(verticalOffsetDp) {
        if (!isDragging) dragOffsetDp = verticalOffsetDp.coerceIn(0f, MAX_OFFSET_DP)
    }

    Box(
        modifier = modifier
            .animateContentSize()
            .graphicsLayer { translationY = -(dragOffsetDp - verticalOffsetDp) * pxPerDp },
        contentAlignment = Alignment.CenterStart,
    ) {
        Surface(
            modifier = Modifier
                .then(if (isCollapsed) Modifier.wrapContentWidth() else Modifier.fillMaxWidth())
                .height(if (isCollapsed) COLLAPSED_HEIGHT else EXPANDED_HEIGHT)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = {
                            isDragging = true
                            horizontalDragPx = 0f
                        },
                        onDragCancel = {
                            onVerticalOffsetChange(dragOffsetDp)
                            isDragging = false
                            horizontalDragPx = 0f
                        },
                        onDragEnd = {
                            if (horizontalDragPx > swipeThresholdPx) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNext()
                            } else if (horizontalDragPx < -swipeThresholdPx) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPrevious()
                            }
                            onVerticalOffsetChange(dragOffsetDp)
                            isDragging = false
                            horizontalDragPx = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            horizontalDragPx += dragAmount.x
                            dragOffsetDp = (dragOffsetDp - dragAmount.y / pxPerDp)
                                .coerceIn(0f, MAX_OFFSET_DP)
                            onVerticalOffsetChange(dragOffsetDp)
                        },
                    )
                },
            shape = if (isCollapsed) CircleShape else RoundedCornerShape(24.dp),
            color = NovaPlayerChrome,
            shadowElevation = 18.dp,
            border = BorderStroke(1.dp, MINI_PLAYER_BORDER),
        ) {
            if (isCollapsed) {
                CollapsedContent(
                    track = track,
                    isPlaying = state.isPlaying,
                    progress = progress,
                    onTogglePlayPause = onTogglePlayPause,
                    onOpen = onOpen,
                    onExpand = onToggleCollapsed,
                )
            } else {
                ExpandedContent(
                    track = track,
                    subtitle = subtitle,
                    isFavorite = isFavorite,
                    isPlaying = state.isPlaying,
                    progress = progress,
                    onOpen = onOpen,
                    onToggleFavorite = onToggleFavorite,
                    onPrevious = onPrevious,
                    onTogglePlayPause = onTogglePlayPause,
                    onNext = onNext,
                    onToggleCollapsed = onToggleCollapsed,
                )
            }
        }
    }
}

@Composable
private fun ExpandedContent(
    track: AudioFile,
    subtitle: String,
    isFavorite: Boolean,
    isPlaying: Boolean,
    progress: Float,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onToggleCollapsed: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onOpen)
            .padding(start = 9.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackArtworkView(
            track = track,
            size = 46.dp,
            corner = 12.dp,
        )

        Spacer(Modifier.width(10.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = track.title,
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = NovaTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleFavorite)
                        .semantics {
                            contentDescription = if (isFavorite) {
                                "إزالة من المفضلة"
                            } else {
                                "إضافة إلى المفضلة"
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isFavorite) {
                            Icons.Default.Favorite
                        } else {
                            Icons.Default.FavoriteBorder
                        },
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                color = NovaTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                TransportIcon(
                    icon = Icons.Default.SkipPrevious,
                    contentDescription = "السابق",
                    onClick = onPrevious,
                )
                RingPlayPause(
                    isPlaying = isPlaying,
                    progress = progress,
                    onClick = onTogglePlayPause,
                )
                TransportIcon(
                    icon = Icons.Default.SkipNext,
                    contentDescription = "التالي",
                    onClick = onNext,
                )
            }
        }

        CollapseArrow(expanded = true, onClick = onToggleCollapsed)
    }
}

@Composable
private fun CollapsedContent(
    track: AudioFile,
    isPlaying: Boolean,
    progress: Float,
    onTogglePlayPause: () -> Unit,
    onOpen: () -> Unit,
    onExpand: () -> Unit,
) {
    Row(
        modifier = Modifier.padding(start = 4.dp, end = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        RingPlayPause(
            isPlaying = isPlaying,
            progress = progress,
            onClick = onTogglePlayPause,
        )
        TrackArtworkView(
            track = track,
            size = 28.dp,
            corner = 14.dp,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onOpen)
                .semantics { contentDescription = "فتح المشغل الكامل" },
        )
        CollapseArrow(expanded = false, onClick = onExpand)
    }
}

@Composable
private fun CollapseArrow(
    expanded: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = if (expanded) "تصغير المشغل" else "توسيع المشغل"
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (expanded) {
                Icons.Default.KeyboardArrowDown
            } else {
                Icons.Default.KeyboardArrowUp
            },
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun TransportIcon(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
private fun RingPlayPause(
    isPlaying: Boolean,
    progress: Float,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            progress = { progress },
            modifier = Modifier.size(40.dp),
            color = Color.White,
            strokeWidth = 2.5.dp,
            trackColor = Color.White.copy(alpha = 0.18f),
            strokeCap = StrokeCap.Round,
        )
        Icon(
            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
            contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
            tint = Color.White,
            modifier = Modifier.size(16.dp),
        )
    }
}
