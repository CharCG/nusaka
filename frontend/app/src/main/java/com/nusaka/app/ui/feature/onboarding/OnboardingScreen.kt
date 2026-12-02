package com.nusaka.app.ui.feature.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.nusaka.app.R
import com.nusaka.app.ui.common.ButtonStyle
import com.nusaka.app.ui.common.GaruWithFlag
import com.nusaka.app.ui.common.NusakaButton
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaDimens as D
import com.nusaka.app.ui.theme.NusakaType as T

@Composable
fun OnboardingScreen(onStart: () -> Unit, onLogin: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(C.Page)) {
        val w = maxWidth
        val panelTop = w * 0.925f
        val garuSize = w * 0.637f
        val garuTop = w * 0.483f
        val garuFeet = garuTop + garuSize * 0.87f

        Box(
            Modifier.fillMaxWidth().height(w)
                .background(Brush.verticalGradient(listOf(C.PrimarySoft, C.Primary.copy(alpha = .5f)))),
        ) {
            Image(
                painterResource(R.drawable.onboarding_hero),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(top = panelTop)
                .clip(RoundedCornerShape(topStart = D.RadiusXl, topEnd = D.RadiusXl))
                .background(C.Page)
                .navigationBarsPadding()
                .padding(start = D.ScreenMargin, end = D.ScreenMargin, top = garuFeet - panelTop + 24.dp, bottom = D.SectionGap),
        ) {
            Text(
                buildAnnotatedString {
                    append("Yuk, Belajar Sama ")
                    withStyle(SpanStyle(color = C.Secondary)) { append("Garu!") }
                },
                style = T.H1,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Jelajahi keragaman bahasa daerah Indonesia bersama Garu, teman belajarmu yang ramah!",
                style = T.BodyLarge, color = C.TextSecondary,
            )
            Spacer(Modifier.weight(1f))
            Column(verticalArrangement = Arrangement.spacedBy(D.ControlGap)) {
                NusakaButton("Lanjut", onClick = onStart)
                NusakaButton("Saya sudah punya akun", onClick = onLogin, style = ButtonStyle.Tertiary)
            }
        }

        GaruWithFlag(Modifier.align(Alignment.TopCenter).padding(top = garuTop).size(garuSize))
    }
}
