package com.nusaka.app.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nusaka.app.core.ui.common.GaruAction
import com.nusaka.app.core.ui.common.GaruAnimated
import com.nusaka.app.core.ui.common.rememberGaruController
import com.nusaka.app.core.ui.common.rememberReducedMotion
import com.nusaka.app.core.ui.theme.NusakaColors as C
import com.nusaka.app.core.ui.theme.NusakaDimens as D
import com.nusaka.app.core.ui.theme.NusakaType as T
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val finished by rememberUpdatedState(onFinished)
    val reducedMotion = rememberReducedMotion()
    val garu = rememberGaruController()
    val entrance = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (reducedMotion) {
            delay(SplashReducedHoldMs)
        } else {
            entrance.animateTo(1f, tween(SplashEntranceMs, easing = FastOutSlowInEasing))
            garu.play(GaruAction.Jump)
            delay(GaruAction.Jump.durationMs + SplashHoldAfterJumpMs)
        }
        finished()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(C.Page)
            .systemBarsPadding()
            .padding(horizontal = D.ScreenMargin)
            .semantics(mergeDescendants = true) {
                contentDescription = "Nusaka. Belajar bahasa daerah bersama Garu"
            }
            .graphicsLayer {
                alpha = entrance.value
                translationY = (1f - entrance.value) * 12.dp.toPx()
            },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        GaruAnimated(
            modifier = Modifier.size(SplashGaruSize),
            controller = garu,
            playOnStart = null,
            tapAction = null,
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = "Nusaka",
            style = T.H1.copy(fontSize = 52.sp, lineHeight = 58.sp),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Belajar bahasa daerah bersama Garu",
            style = T.BodyLarge,
            color = C.TextSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

private val SplashGaruSize = 192.dp
private const val SplashEntranceMs = 400
private const val SplashHoldAfterJumpMs = 350L
private const val SplashReducedHoldMs = 600L
