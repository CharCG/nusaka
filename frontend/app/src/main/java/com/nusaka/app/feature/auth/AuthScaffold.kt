package com.nusaka.app.feature.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nusaka.app.R
import com.nusaka.app.core.ui.common.ButtonStyle
import com.nusaka.app.core.ui.common.NusakaButton
import com.nusaka.app.core.ui.common.NusakaIconButton
import com.nusaka.app.core.ui.common.NusakaIcons
import com.nusaka.app.core.ui.common.SpeechBubble
import com.nusaka.app.core.ui.common.TopBar
import com.nusaka.app.core.ui.theme.NusakaColors as C
import com.nusaka.app.core.ui.theme.NusakaDimens as D
import com.nusaka.app.core.ui.theme.NusakaType as T

internal val MascotSize = 112.dp
internal val MascotWithPropSize = 136.dp

@Composable
internal fun AuthHeroScaffold(
    title: String,
    greeting: String,
    onBack: (() -> Unit)?,
    mascot: @Composable (Modifier) -> Unit,
    mascotSize: Dp = MascotSize,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize().background(C.Page)) {
        val panelMin = (maxHeight - 200.dp).coerceAtLeast(0.dp)
        Column(Modifier.fillMaxSize().imePadding().verticalScroll(scroll)) {
            Box(Modifier.fillMaxWidth()) {
                Image(
                    painterResource(R.drawable.auth_hero_bg), contentDescription = null,
                    contentScale = ContentScale.Crop, alignment = Alignment.BottomCenter,
                    modifier = Modifier.matchParentSize(),
                )
                Column(Modifier.fillMaxWidth().statusBarsPadding().padding(bottom = D.RadiusXl + 8.dp)) {
                    Box(Modifier.padding(start = 8.dp, top = 8.dp).size(48.dp)) {
                        if (onBack != null) {
                            Box(Modifier.align(Alignment.Center).size(40.dp).clip(CircleShape).background(C.Surface.copy(alpha = 0.85f)))
                            NusakaIconButton(NusakaIcons.Back, "Kembali", onBack, tint = C.TextPrimary)
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = D.ScreenMargin),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        mascot(Modifier.size(mascotSize))
                        Spacer(Modifier.width(8.dp))
                        SpeechBubble(greeting, Modifier.weight(1f))
                    }
                }
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .offset(y = -D.RadiusXl)
                    .heightIn(min = panelMin)
                    .clip(RoundedCornerShape(topStart = D.RadiusXl, topEnd = D.RadiusXl))
                    .background(C.Page)
                    .navigationBarsPadding()
                    .padding(start = D.ScreenMargin, end = D.ScreenMargin, top = D.SectionGap, bottom = D.SectionGap),
                verticalArrangement = Arrangement.spacedBy(D.ControlGap),
            ) {
                Text(title, style = T.H2, modifier = Modifier.semantics { heading() })
                content()
            }
        }
        val fadeDistance = with(density) { 48.dp.toPx() }
        Box(
            Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars)
                .graphicsLayer { alpha = (scroll.value / fadeDistance).coerceIn(0f, 1f) }
                .background(C.PrimarySoft),
        )
    }
}

@Composable
internal fun AuthScaffold(
    onBack: (() -> Unit)?,
    bottom: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().background(C.Page).statusBarsPadding().navigationBarsPadding()) {
        TopBar("", onBack, Modifier.padding(start = 8.dp, end = D.ScreenMargin, top = 8.dp))
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = D.ScreenMargin),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
        Column(
            Modifier.fillMaxWidth().padding(start = D.ScreenMargin, end = D.ScreenMargin, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = bottom,
        )
    }
}

@Composable
internal fun FormErrorBanner(message: String?) {
    if (message == null) return
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(D.RadiusMd)).background(C.DangerSoft).padding(12.dp)
            .semantics { liveRegion = LiveRegionMode.Assertive },
    ) { Text(message, style = T.Label, color = C.DangerText) }
}

@Composable
internal fun TextLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(D.RadiusMd))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = T.Label, color = C.SecondaryText) }
}

@Composable
internal fun SwitchLink(prefix: String, action: String, onClick: () -> Unit) {
    Text(
        buildAnnotatedString {
            append(prefix)
            withStyle(SpanStyle(color = C.SecondaryText)) { append(action) }
        },
        style = T.Label, color = C.TextSecondary, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(D.RadiusMd))
            .clickable(role = Role.Button, onClick = onClick).padding(vertical = 14.dp),
    )
}

@Composable
internal fun FocusFirstError(attempt: Int, vararg fields: Pair<Boolean, FocusRequester>) {
    LaunchedEffect(attempt) {
        if (attempt > 0) fields.firstOrNull { it.first }?.second?.requestFocus()
    }
}

@Composable
internal fun ResultLayout(
    title: String,
    body: String,
    primary: Pair<String, () -> Unit>,
    secondary: Pair<String, () -> Unit>? = null,
    mascot: @Composable () -> Unit,
) {
    AuthScaffold(
        onBack = null,
        bottom = {
            NusakaButton(primary.first, onClick = primary.second)
            if (secondary != null) NusakaButton(secondary.first, onClick = secondary.second, style = ButtonStyle.Ghost)
        },
    ) {
        Spacer(Modifier.height(32.dp))
        mascot()
        Spacer(Modifier.height(16.dp))
        Text(title, style = T.H2, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(8.dp))
        Text(body, style = T.Body, color = C.TextSecondary, textAlign = TextAlign.Center)
    }
}
