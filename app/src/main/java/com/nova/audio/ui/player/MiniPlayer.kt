package com.nova.audio.ui.player

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nova.audio.data.AudioFile
import com.nova.audio.playback.PlaybackState
import com.nova.audio.ui.library.TrackArtworkView
import com.nova.audio.ui.library.displayArtistLabel
import com.nova.audio.ui.theme.NovaTextPrimary
import com.nova.audio.ui.theme.NovaTextSecondary
import kotlin.math.abs

/** Vibrant ruby red used for every favorited heart in the app. */
internal val NovaFavoriteRed = Color(0xFFFF3B5C)

/** Emerald-cyan and warm amber-gold: the luminous accent pair shared by the halo and the player. */
internal val NovaAccentEmerald = Color(0xFF2CE6B8)
internal val NovaAccentAmber = Color(0xFFF5C451)

/** Luminous slate capsule: lighter at the top so the glass rim reads against any library theme. */
private val MINI_PLAYER_SURFACE_TOP = Color(0xFF242E3D)
private val MINI_PLAYER_SURFACE_BOTTOM = Color(0xFF1C2533)

/** Emerald-to-white-to-amber rim that traces the capsule at 1.dp. */
private val MiniPlayerBorderBrush = Brush.linearGradient(
    colors = listOf(
        Color(0x662CE6B8),
        Color(0x40FFFFFF),
        Color(0x55F5C451),
    ),
)

private val BEAM_TRACK = Color(0x1FFFFFFF)

private val MiniPlayerBackdrop = Brush.verticalGradient(
    colors = listOf(MINI_PLAYER_SURFACE_TOP, MINI_PLAYER_SURFACE_BOTTOM),
)

private val BAR_HEIGHT = 76.dp
private val QUARTER_HEIGHT = 196.dp

/** Upward travel that opens the full player. */
private val SWIPE_UP_THRESHOLD = (-45).dp

/** Horizontal travel that steps to the next or previous file. */
private val SWIPE_TRACK_THRESHOLD = 56.dp

private val THUMB_SIZE = 14.dp

private const val SKIP_STEP_MS = 10_000L

/**
 * Floating mini player with two calm stages: a compact 76.dp capsule and a 196.dp quarter player.
 *
 * Artwork and text sit on the right (start in RTL) while the transport cluster sits on the left
 * (end in RTL), ordered right-to-left as favorite, play/pause and next. A single tap expands the
 * quarter player, a double tap toggles playback, a swipe to the right advances to the next file,
 * a swipe to the left returns to the previous one and an upward swipe opens the full player.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MiniPlayer(
    state: PlaybackState,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    onSeek: (Long) -> Unit = {},
) {
    val track = state.currentTrack ?: return
    val duration = if (state.durationMs > 0L) state.durationMs else track.durationMs
    val progress = if (duration > 0L) {
        (state.currentPositionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val isFavorite = track.id in state.favoriteIds
    val subtitle = displayArtistLabel(track.artist)

    var isExpanded by rememberSaveable { mutableStateOf(false) }

    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val openThresholdPx = with(density) { SWIPE_UP_THRESHOLD.toPx() }
    val trackSwipeThresholdPx = with(density) { SWIPE_TRACK_THRESHOLD.toPx() }

    val shape = RoundedCornerShape(if (isExpanded) 26.dp else 24.dp)

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(durationMillis = 240))
            .height(if (isExpanded) QUARTER_HEIGHT else BAR_HEIGHT)
            .shadow(elevation = 16.dp, shape = shape)
            .clip(shape)
            .background(MiniPlayerBackdrop)
            .border(BorderStroke(1.dp, MiniPlayerBorderBrush), shape)
            .combinedClickable(
                onClick = { isExpanded = !isExpanded },
                onDoubleClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTogglePlayPause()
                },
            )
            .pointerInput(onNext, onPrevious, trackSwipeThresholdPx) {
                var travel = 0f
                detectHorizontalDragGestures(
                    onDragStart = { travel = 0f },
                    onDragCancel = { travel = 0f },
                    onDragEnd = {
                        if (abs(travel) >= trackSwipeThresholdPx) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (travel > 0f) onNext() else onPrevious()
                        }
                        travel = 0f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        travel += dragAmount
                    },
                )
            }
            .pointerInput(onOpen, openThresholdPx) {
                var travel = 0f
                detectVerticalDragGestures(
                    onDragStart = { travel = 0f },
                    onDragCancel = { travel = 0f },
                    onDragEnd = {
                        if (travel <= openThresholdPx) onOpen()
                        travel = 0f
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        travel += dragAmount
                    },
                )
            },
    ) {
        if (!isExpanded) {
            LightBeamProgress(
                progress = progress,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }

        if (isExpanded) {
            QuarterContent(
                track = track,
                subtitle = subtitle,
                isFavorite = isFavorite,
                isPlaying = state.isPlaying,
                positionMs = state.currentPositionMs,
                durationMs = duration,
                progress = progress,
                onToggleFavorite = onToggleFavorite,
                onTogglePlayPause = onTogglePlayPause,
                onPrevious = onPrevious,
                onNext = onNext,
                onSeek = onSeek,
                onCollapse = { isExpanded = false },
            )
        } else {
            CompactContent(
                track = track,
                subtitle = subtitle,
                isFavorite = isFavorite,
                isPlaying = state.isPlaying,
                progress = progress,
                onToggleFavorite = onToggleFavorite,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
            )
        }
    }
}

/** Razor-thin glowing progress beam that hugs the top inner curve of the capsule. */
@Composable
private fun LightBeamProgress(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(2.5.dp)
            .background(BEAM_TRACK),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                NovaAccentEmerald,
                                NovaAccentAmber,
                            ),
                        ),
                    ),
            )
        }
    }
}

@Composable
private fun CompactContent(
    track: AudioFile,
    subtitle: String,
    isFavorite: Boolean,
    isPlaying: Boolean,
    progress: Float,
    onToggleFavorite: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 10.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackArtworkView(
                track = track,
                size = 52.dp,
                corner = 14.dp,
            )

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = track.title,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = NovaTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    color = NovaTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FavoriteHeart(
                    isFavorite = isFavorite,
                    onClick = onToggleFavorite,
                    touchSize = 36.dp,
                    iconSize = 20.dp,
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
                    touchSize = 36.dp,
                    iconSize = 22.dp,
                )
            }
        }
    }
}

/**
 * Quarter-screen stage: text row on top, a sleek scrubbable beam in the middle and a sculpted
 * transport cluster around a large dead-centre play/pause disc. No waveform, no cover art.
 */
@Composable
private fun QuarterContent(
    track: AudioFile,
    subtitle: String,
    isFavorite: Boolean,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    progress: Float,
    onToggleFavorite: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onCollapse: () -> Unit,
) {
    var scrubFraction by remember(track.id) { mutableStateOf<Float?>(null) }
    val shownFraction = scrubFraction ?: progress
    val shownPosition = if (durationMs > 0L) {
        (durationMs * shownFraction).toLong()
    } else {
        positionMs
    }
    val safeDuration = durationMs.coerceAtLeast(0L)

    fun seekBy(deltaMs: Long) {
        onSeek((positionMs + deltaMs).coerceIn(0L, safeDuration))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = NovaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = NovaTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.width(4.dp))

                FavoriteHeart(
                    isFavorite = isFavorite,
                    onClick = onToggleFavorite,
                    touchSize = 34.dp,
                    iconSize = 20.dp,
                )

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onCollapse)
                        .semantics { contentDescription = "تصغير المشغل" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        ScrubBar(
            fraction = shownFraction,
            onScrub = { scrubFraction = it },
            onCommit = { fraction ->
                if (durationMs > 0L) onSeek((durationMs * fraction).toLong())
                scrubFraction = null
            },
        )

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TimestampText(formatPlaybackTime(shownPosition))
                TimestampText(formatPlaybackTime(durationMs))
            }
        }

        Spacer(Modifier.weight(1f))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                TransportIcon(
                    icon = Icons.Default.SkipPrevious,
                    contentDescription = "السابق",
                    onClick = onPrevious,
                    touchSize = 36.dp,
                    iconSize = 22.dp,
                )
                TransportIcon(
                    icon = Icons.Default.Replay10,
                    contentDescription = "إرجاع 10 ثوان",
                    onClick = { seekBy(-SKIP_STEP_MS) },
                    touchSize = 36.dp,
                    iconSize = 22.dp,
                )
                PlayPauseButton(
                    isPlaying = isPlaying,
                    onClick = onTogglePlayPause,
                )
                TransportIcon(
                    icon = Icons.Default.Forward10,
                    contentDescription = "تقديم 10 ثوان",
                    onClick = { seekBy(SKIP_STEP_MS) },
                    touchSize = 36.dp,
                    iconSize = 22.dp,
                )
                TransportIcon(
                    icon = Icons.Default.SkipNext,
                    contentDescription = "التالي",
                    onClick = onNext,
                    touchSize = 36.dp,
                    iconSize = 22.dp,
                )
            }
        }
    }
}

@Composable
private fun TimestampText(text: String) {
    Text(
        text = text,
        style = TextStyle(fontFeatureSettings = "tnum"),
        fontSize = 11.sp,
        color = NovaTextSecondary,
    )
}

@Composable
private fun FavoriteHeart(
    isFavorite: Boolean,
    onClick: () -> Unit,
    touchSize: Dp,
    iconSize: Dp,
) {
    Box(
        modifier = Modifier
            .size(touchSize)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة إلى المفضلة"
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            contentDescription = null,
            tint = if (isFavorite) NovaFavoriteRed else Color.White,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun TransportIcon(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    touchSize: Dp,
    iconSize: Dp,
) {
    Box(
        modifier = Modifier
            .size(touchSize)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** Sculpted play/pause disc wrapped in a hairline progress ring. */
@Composable
private fun RingPlayPause(
    isPlaying: Boolean,
    progress: Float,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier.size(46.dp),
            color = NovaAccentEmerald,
            strokeWidth = 2.5.dp,
            trackColor = NovaAccentEmerald.copy(alpha = 0.18f),
            strokeCap = StrokeCap.Round,
        )
        Icon(
            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
            contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
    }
}

/** Large dead-centre play/pause disc for the quarter player. */
@Composable
private fun PlayPauseButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(60.dp)
            .clip(CircleShape)
            .background(Color(0x332CE6B8))
            .border(BorderStroke(2.dp, NovaAccentEmerald), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
            contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
            tint = Color.White,
            modifier = Modifier.size(30.dp),
        )
    }
}

/**
 * Custom scrubbable beam: a 4.dp rounded track with an accent glow fill and a 14.dp thumb dot.
 * Replaces the bulky Material slider so the quarter player stays sculpted.
 */
@Composable
private fun ScrubBar(
    fraction: Float,
    onScrub: (Float) -> Unit,
    onCommit: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clamped = fraction.coerceIn(0f, 1f)
    var widthPx by remember { mutableStateOf(0) }
    var pendingFraction by remember { mutableStateOf(clamped) }
    val widthDp = with(LocalDensity.current) { widthPx.toDp() }
    val thumbOffset = (widthDp * clamped - THUMB_SIZE / 2)
        .coerceIn(0.dp, (widthDp - THUMB_SIZE).coerceAtLeast(0.dp))

    fun fractionAt(x: Float): Float =
        if (widthPx > 0) (x / widthPx.toFloat()).coerceIn(0f, 1f) else 0f

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(24.dp)
                .onSizeChanged { widthPx = it.width }
                .pointerInput(widthPx) {
                    detectTapGestures { offset ->
                        val target = fractionAt(offset.x)
                        pendingFraction = target
                        onScrub(target)
                        onCommit(target)
                    }
                }
                .pointerInput(widthPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val start = fractionAt(offset.x)
                            pendingFraction = start
                            onScrub(start)
                        },
                        onDragEnd = { onCommit(pendingFraction) },
                        onDragCancel = { onCommit(pendingFraction) },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val target = fractionAt(change.position.x)
                            pendingFraction = target
                            onScrub(target)
                        },
                    )
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.18f)),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                NovaAccentEmerald.copy(alpha = 0.75f),
                                NovaAccentAmber,
                            ),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(THUMB_SIZE)
                    .clip(CircleShape)
                    .background(Color.White),
            )
        }
    }
}
