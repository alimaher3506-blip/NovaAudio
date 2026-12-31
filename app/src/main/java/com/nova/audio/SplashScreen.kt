package com.nova.audio

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nova.audio.ui.theme.NovaSplashIconBackground
import com.nova.audio.ui.theme.NovaSplashOrangeBottom
import com.nova.audio.ui.theme.NovaSplashOrangeMid
import com.nova.audio.ui.theme.NovaSplashOrangeTop
import com.nova.audio.ui.theme.novaTheme
import kotlinx.coroutines.delay

private const val ICON_STAGE_MS = 1000L
private const val THEME_CROSSFADE_MS = 800

private val OrangeSplashGradient = listOf(
    NovaSplashOrangeTop,
    NovaSplashOrangeMid,
    NovaSplashOrangeBottom,
)

/**
 * Two stage launch splash: the original orange Nova icon sits on the orange gradient for
 * [ICON_STAGE_MS], then crossfades over [THEME_CROSSFADE_MS] into the user's active theme
 * gradient while the "Nova Audio" wordmark fades in.
 */
@Composable
fun SplashScreen(
    themeId: Int,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = remember(themeId) { novaTheme(themeId) }
    var showIconStage by remember { mutableStateOf(true) }

    val blend by animateFloatAsState(
        targetValue = if (showIconStage) 0f else 1f,
        animationSpec = tween(durationMillis = THEME_CROSSFADE_MS, easing = FastOutSlowInEasing),
        label = "splashThemeBlend",
    )

    val themeStops = remember(theme) { theme.gradient.threeStops() }
    val colors = OrangeSplashGradient.mapIndexed { index, orange ->
        lerp(orange, themeStops[index], blend)
    }

    LaunchedEffect(Unit) {
        delay(ICON_STAGE_MS)
        showIconStage = false
        delay(THEME_CROSSFADE_MS.toLong())
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = colors)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = 1f - blend
                        val scale = 1f - 0.14f * blend
                        scaleX = scale
                        scaleY = scale
                    }
                    .size(132.dp)
                    .shadow(elevation = 24.dp, shape = RoundedCornerShape(34.dp))
                    .clip(RoundedCornerShape(34.dp))
                    .background(NovaSplashIconBackground),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = "Nova Audio",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.graphicsLayer { alpha = blend },
            )
        }
    }
}

/** Normalizes the 2 or 3 stop theme gradients into exactly three gradient stops. */
private fun List<Color>.threeStops(): List<Color> = when (size) {
    0 -> OrangeSplashGradient
    1 -> listOf(first(), first(), first())
    2 -> listOf(first(), lerp(first(), last(), 0.5f), last())
    else -> listOf(first(), this[1], last())
}
