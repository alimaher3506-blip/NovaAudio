package com.nova.audio.ui.player

import android.graphics.Bitmap
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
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
import com.nova.audio.ui.library.TrackArtworkCache
import com.nova.audio.ui.library.TrackArtworkState
import com.nova.audio.ui.library.TrackArtworkView
import com.nova.audio.ui.theme.NovaTextPrimary
import com.nova.audio.ui.theme.NovaTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val AUDIO_FILE_SUBTITLE = "ملف صوتي"

/** Vibrant ruby red used for every favorited heart in the app. */
internal val NovaFavoriteRed = Color(0xFFFF3B5C)

/** Deep tint used when the track has no embedded artwork. */
private val FALLBACK_TINT = Color(0xFF2B1D3F)

private val MINI_PLAYER_BORDER = Color(0x2EFFFFFF)

private val BAR_HEIGHT = 76.dp
private val LOWER_THIRD_HEIGHT = 230.dp

/** Upward travel that opens the full player. */
private val SWIPE_UP_THRESHOLD = (-45).dp

/** Deliberately high horizontal travel so track skipping never fires by accident. */
private val SKIP_SWIPE_THRESHOLD = 85.dp

/**
 * Docked mini player with two stages: a compact 76.dp bar and a 230.dp lower-third player.
 *
 * Artwork and text sit on the right (start in RTL) while the transport cluster sits on the left
 * (end in RTL), ordered right-to-left as favorite, play/pause and next. A single tap expands the
 * lower third, a double tap toggles playback, a swipe up opens the full player and a long
 * horizontal swipe skips tracks.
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
    val subtitle = track.artist.takeIf { it.isNotBlank() } ?: AUDIO_FILE_SUBTITLE

    var isExpanded by rememberSaveable { mutableStateOf(false) }

    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val skipThresholdPx = with(density) { SKIP_SWIPE_THRESHOLD.toPx() }
    val openThresholdPx = with(density) { SWIPE_UP_THRESHOLD.toPx() }

    val tint = rememberArtworkTint(track)
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            .height(if (isExpanded) LOWER_THIRD_HEIGHT else BAR_HEIGHT)
            .shadow(elevation = 18.dp, shape = shape)
            .clip(shape)
            .background(miniPlayerBrush(tint))
            .border(BorderStroke(1.dp, MINI_PLAYER_BORDER), shape)
            .combinedClickable(
                onClick = { isExpanded = !isExpanded },
                onDoubleClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTogglePlayPause()
                },
            )
            .pointerInput(onNext, onPrevious, skipThresholdPx) {
                var travel = 0f
                detectHorizontalDragGestures(
                    onDragStart = { travel = 0f },
                    onDragCancel = { travel = 0f },
                    onDragEnd = {
                        if (travel <= -skipThresholdPx) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNext()
                        } else if (travel >= skipThresholdPx) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPrevious()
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.10f), Color.Black.copy(alpha = 0.48f)),
                    ),
                ),
        )

        if (isExpanded) {
            LowerThirdContent(
                track = track,
                subtitle = subtitle,
                isFavorite = isFavorite,
                isPlaying = state.isPlaying,
                positionMs = state.currentPositionMs,
                durationMs = duration,
                progress = progress,
                onToggleFavorite = onToggleFavorite,
                onPrevious = onPrevious,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                onSeek = onSeek,
                onCollapse = { isExpanded = false },
            )
        } else {
            BarContent(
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

@Composable
private fun BarContent(
    track: AudioFile,
    subtitle: String,
    isFavorite: Boolean,
    isPlaying: Boolean,
    progress: Float,
    onToggleFavorite: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 10.dp, end = 10.dp),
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

        // RTL ordering places the heart on the right, the ring in the middle and next on the left.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                FavoriteHeart(
                    isFavorite = isFavorite,
                    onClick = onToggleFavorite,
                    touchSize = 38.dp,
                    iconSize = 22.dp,
                )
                RingPlayPause(
                    isPlaying = isPlaying,
                    progress = progress,
                    onClick = onTogglePlayPause,
                    size = 48.dp,
                )
                TransportIcon(
                    icon = Icons.Default.SkipNext,
                    contentDescription = "التالي",
                    onClick = onNext,
                    touchSize = 38.dp,
                    iconSize = 24.dp,
                )
            }
        }
    }
}

@Composable
private fun LowerThirdContent(
    track: AudioFile,
    subtitle: String,
    isFavorite: Boolean,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    progress: Float,
    onToggleFavorite: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TrackArtworkView(
                track = track,
                size = 72.dp,
                corner = 18.dp,
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    fontSize = 18.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = NovaTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    color = NovaTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(4.dp))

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
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        Spacer(Modifier.height(2.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = shownFraction,
                    onValueChange = { scrubFraction = it },
                    onValueChangeFinished = {
                        scrubFraction?.let { fraction ->
                            if (durationMs > 0L) onSeek((durationMs * fraction).toLong())
                        }
                        scrubFraction = null
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.26f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TimestampText(formatPlaybackTime(shownPosition))
                    TimestampText(formatPlaybackTime(durationMs))
                }
            }
        }

        Spacer(Modifier.weight(1f))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                FavoriteHeart(
                    isFavorite = isFavorite,
                    onClick = onToggleFavorite,
                    touchSize = 44.dp,
                    iconSize = 26.dp,
                )
                TransportIcon(
                    icon = Icons.Default.SkipPrevious,
                    contentDescription = "السابق",
                    onClick = onPrevious,
                    touchSize = 44.dp,
                    iconSize = 28.dp,
                )
                PlayPauseButton(
                    isPlaying = isPlaying,
                    onClick = onTogglePlayPause,
                )
                TransportIcon(
                    icon = Icons.Default.SkipNext,
                    contentDescription = "التالي",
                    onClick = onNext,
                    touchSize = 44.dp,
                    iconSize = 28.dp,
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

@Composable
private fun RingPlayPause(
    isPlaying: Boolean,
    progress: Float,
    onClick: () -> Unit,
    size: Dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            progress = { progress },
            modifier = Modifier.size(size),
            color = Color.White,
            strokeWidth = 2.5.dp,
            trackColor = Color.White.copy(alpha = 0.18f),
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

@Composable
private fun PlayPauseButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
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

/** Dark-blended gradient tinted with the artwork dominant color. */
private fun miniPlayerBrush(tint: Color): Brush {
    val top = Color(
        red = (tint.red * 0.62f + 0.05f).coerceIn(0f, 1f),
        green = (tint.green * 0.62f + 0.04f).coerceIn(0f, 1f),
        blue = (tint.blue * 0.62f + 0.06f).coerceIn(0f, 1f),
    )
    val bottom = Color(
        red = (tint.red * 0.16f + 0.03f).coerceIn(0f, 1f),
        green = (tint.green * 0.16f + 0.03f).coerceIn(0f, 1f),
        blue = (tint.blue * 0.18f + 0.04f).coerceIn(0f, 1f),
    )
    return Brush.verticalGradient(listOf(top, bottom))
}

@Composable
private fun rememberArtworkTint(track: AudioFile): Color {
    val context = LocalContext.current.applicationContext
    val tint by produceState(FALLBACK_TINT, track.id) {
        value = FALLBACK_TINT
        val resolved = withContext(Dispatchers.IO) {
            val artwork = TrackArtworkCache.load(context, track) as? TrackArtworkState.Loaded
            artwork?.image?.let { image ->
                runCatching { dominantColorOf(image) }.getOrNull()
            }
        }
        if (resolved != null) value = resolved
    }
    return tint
}

/** Weighted histogram picker: saturated, reasonably bright pixels win over dull ones. */
private fun dominantColorOf(image: ImageBitmap): Color? {
    val bitmap: Bitmap = image.asAndroidBitmap()
    val width = bitmap.width
    val height = bitmap.height
    if (width <= 0 || height <= 0) return null
    val stepX = (width / 24).coerceAtLeast(1)
    val stepY = (height / 24).coerceAtLeast(1)
    val buckets = HashMap<Int, FloatArray>(64)
    var y = 0
    while (y < height) {
        var x = 0
        while (x < width) {
            val pixel = bitmap.getPixel(x, y)
            val red = (pixel shr 16) and 0xFF
            val green = (pixel shr 8) and 0xFF
            val blue = pixel and 0xFF
            val max = maxOf(red, green, blue)
            val min = minOf(red, green, blue)
            val saturation = if (max == 0) 0f else (max - min) / max.toFloat()
            val luminance = (0.299f * red + 0.587f * green + 0.114f * blue) / 255f
            val weight = 0.15f + saturation * (0.35f + luminance * 0.65f)
            val key = ((red shr 4) shl 8) or ((green shr 4) shl 4) or (blue shr 4)
            val bucket = buckets.getOrPut(key) { FloatArray(4) }
            bucket[0] += red * weight
            bucket[1] += green * weight
            bucket[2] += blue * weight
            bucket[3] += weight
            x += stepX
        }
        y += stepY
    }
    val best = buckets.values.maxByOrNull { it[3] } ?: return null
    if (best[3] <= 0f) return null
    return Color(
        red = (best[0] / best[3] / 255f).coerceIn(0f, 1f),
        green = (best[1] / best[3] / 255f).coerceIn(0f, 1f),
        blue = (best[2] / best[3] / 255f).coerceIn(0f, 1f),
    )
}
