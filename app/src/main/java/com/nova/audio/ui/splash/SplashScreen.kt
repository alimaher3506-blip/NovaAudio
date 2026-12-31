package com.nova.audio.ui.splash

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nova.audio.R
import com.nova.audio.ui.theme.NovaSplashOrangeGradient
import com.nova.audio.ui.theme.novaThemeGradientBrush
import kotlinx.coroutines.delay

private const val STAGE_ONE_DURATION_MS = 1000L
private const val STAGE_TWO_DURATION_MS = 800L

/**
 * Two stage launch animation: the brand icon on the orange gradient for one second, then a crossfade
 * into the gradient the user picked as their active theme.
 */
@Composable
fun NovaSplashScreen(
    themeGradientId: String,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showThemeStage by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(STAGE_ONE_DURATION_MS)
        showThemeStage = true
        delay(STAGE_TWO_DURATION_MS)
        onFinished()
    }

    Crossfade(
        targetState = showThemeStage,
        animationSpec = tween(durationMillis = STAGE_TWO_DURATION_MS.toInt()),
        label = "nova-splash-stage",
        modifier = modifier,
    ) { themeStage ->
        if (themeStage) {
            SplashBackdrop(brush = novaThemeGradientBrush(themeGradientId)) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    SplashIcon(size = 96.dp)
                    Spacer(Modifier.height(22.dp))
                    Text(
                        text = stringResource(R.string.library_title),
                        fontSize = 30.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = Color(0xFAFFFFFF),
                    )
                }
            }
        } else {
            SplashBackdrop(brush = Brush.verticalGradient(NovaSplashOrangeGradient)) {
                SplashIcon(size = 132.dp)
            }
        }
    }
}

@Composable
private fun SplashBackdrop(
    brush: Brush,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brush),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun SplashIcon(size: Dp) {
    Image(
        painter = painterResource(R.drawable.ic_launcher_foreground),
        contentDescription = stringResource(R.string.app_name),
        modifier = Modifier.size(size),
    )
}
