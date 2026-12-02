package com.nusaka.app.ui.feature.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nusaka.app.ui.common.GaruAction
import com.nusaka.app.ui.common.GaruAnimated
import com.nusaka.app.ui.common.rememberGaruController
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaType as T
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val finished by rememberUpdatedState(onFinished)
    val garu = rememberGaruController()
    val title = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        delay(150)
        launch { title.animateTo(1f, tween(450, easing = FastOutSlowInEasing)) }
        delay(250)
        garu.play(GaruAction.Jump)
        delay(GaruAction.Jump.durationMs + 350L)
        finished()
    }

    Box(Modifier.fillMaxSize().background(C.Page)) {
        GaruAnimated(
            Modifier.size(GARU_SIZE).align(Alignment.Center),
            controller = garu,
            playOnStart = null,
            tapAction = null,
        )
        Column(
            Modifier
                .align(Alignment.Center)
                .offset(y = GARU_SIZE / 2 + 80.dp)
                .graphicsLayer {
                    alpha = title.value
                    translationY = (1f - title.value) * 12.dp.toPx()
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Nusaka", style = T.H1.copy(fontSize = 56.sp, lineHeight = 64.sp))
            Spacer(Modifier.height(12.dp))
            Text("Belajar bahasa daerah bersama Garu", style = T.BodyLarge)
        }
    }
}

private val GARU_SIZE = 192.dp
