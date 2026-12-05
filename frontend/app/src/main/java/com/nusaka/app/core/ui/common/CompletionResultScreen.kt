package com.nusaka.app.core.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nusaka.app.core.ui.theme.NusakaColors as C
import com.nusaka.app.core.ui.theme.NusakaDimens as D
import com.nusaka.app.core.ui.theme.NusakaType as T

@Composable
fun MascotLoading(text: String) {
    Column(
        Modifier.fillMaxSize().background(C.Page),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        GaruReading(Modifier.size(140.dp))
        Spacer(Modifier.height(16.dp))
        CircularProgressIndicator(color = C.Secondary)
        Spacer(Modifier.height(12.dp))
        Text(text, style = T.Body, color = C.TextSecondary)
    }
}

@Composable
fun CompletionResultScreen(
    title: String,
    subtitle: String,
    hero: @Composable () -> Unit,
    tiles: @Composable RowScope.() -> Unit,
    note: String? = null,
    streakDays: Int = 0,
    buttonText: String = "Lanjut",
    onContinue: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().background(C.Page).statusBarsPadding().navigationBarsPadding()
            .padding(start = D.ScreenMargin, end = D.ScreenMargin, top = 24.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        hero()
        Spacer(Modifier.height(20.dp))
        Text(title, style = T.H2, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(6.dp))
        Text(subtitle, style = T.Body, color = C.TextSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), content = tiles)
        if (note != null) {
            Spacer(Modifier.height(10.dp))
            Text(note, style = T.Caption, color = C.TextSecondary, textAlign = TextAlign.Center)
        }
        if (streakDays > 0) {
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.clip(CircleShape).background(C.StreakSoft).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NIcon(NusakaIcons.Streak, size = 16.dp)
                Spacer(Modifier.width(6.dp))
                Text("Beruntun $streakDays hari", style = T.Label, color = C.SecondaryText)
            }
        }
        Spacer(Modifier.weight(1f))
        NusakaButton(buttonText, onClick = onContinue)
    }
}

@Composable
fun ResultTile(
    label: String,
    value: String,
    accent: Color,
    depth: Color,
    labelColor: Color,
    modifier: Modifier = Modifier,
) {
    DepthSurface(modifier = modifier, color = accent, depthColor = depth, shape = RoundedCornerShape(D.RadiusMd)) {
        Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label.uppercase(), style = T.CaptionBold, color = labelColor, modifier = Modifier.padding(vertical = 4.dp))
            Box(
                Modifier.fillMaxWidth().padding(start = 3.dp, end = 3.dp, bottom = 3.dp)
                    .clip(RoundedCornerShape(D.RadiusMd - 3.dp)).background(C.Surface).padding(horizontal = 8.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text(value, style = T.H4, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

fun formatDuration(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}
