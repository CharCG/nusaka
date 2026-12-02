package com.nusaka.app.ui.feature.lesson

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nusaka.app.domain.WeekDay
import com.nusaka.app.ui.common.*
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaDimens as D
import com.nusaka.app.ui.theme.NusakaType as T
import java.time.LocalDate

@Composable
internal fun LessonLoading(text: String) {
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
internal fun NoEnergyView(vm: LessonViewModel, onClose: () -> Unit, onOpenShop: () -> Unit) {
    Column(Modifier.fillMaxSize().background(C.Page).statusBarsPadding().navigationBarsPadding()) {
        NusakaIconButton(NusakaIcons.Close, "Tutup", onClose, Modifier.padding(start = 8.dp, top = 8.dp))
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = D.ScreenMargin),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            GaruReading(Modifier.size(150.dp))
            Spacer(Modifier.height(12.dp))
            Text("Energimu habis", style = T.H2, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(8.dp))
            Text(
                "Setiap pelajaran memakai 1 energi, termasuk saat mengulang. Ambil hadiah harian, klaim misi, atau isi energi di Toko.",
                style = T.Body, color = C.TextSecondary, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.clearAndSetSemantics { contentDescription = "Energi ${vm.energy}" }) {
                repeat(5) { i ->
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).background(if (i < vm.energy) C.EnergySoft else C.Subtle),
                        contentAlignment = Alignment.Center,
                    ) {
                        NIcon(NusakaIcons.Energy, size = 18.dp, tint = if (i < vm.energy) Color.Unspecified else C.Locked)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("Permatamu: ${vm.gems}", style = T.Label, color = C.TextSecondary)
            vm.error?.let { Spacer(Modifier.height(8.dp)); Text(it, style = T.Label, color = C.DangerText, textAlign = TextAlign.Center) }
        }
        Column(Modifier.padding(D.ScreenMargin), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val item = vm.refill
            if (item != null && vm.gems >= item.price) {
                NusakaButton("${item.name} (${item.price})", onClick = vm::buyRefill, loading = vm.buying, style = ButtonStyle.Secondary,
                    leading = { NIcon(NusakaIcons.Gem, size = 18.dp, tint = C.TextPrimary) })
            } else {
                NusakaButton("Lihat Toko", onClick = onOpenShop, style = ButtonStyle.Secondary)
            }
            NusakaButton("Nanti saja", onClick = onClose, style = ButtonStyle.Tertiary)
        }
    }
}

@Composable
internal fun ResultView(vm: LessonViewModel, onContinue: () -> Unit) {
    val r = vm.result ?: return
    Column(
        Modifier.fillMaxSize().background(C.Page).statusBarsPadding().navigationBarsPadding()
            .padding(start = D.ScreenMargin, end = D.ScreenMargin, top = 24.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(230.dp).clip(CircleShape).background(C.PrimarySoft), contentAlignment = Alignment.Center) {
            GaruAnimated(Modifier.size(190.dp), playOnStart = GaruAction.Happy, tapAction = GaruAction.Happy)
        }
        Spacer(Modifier.height(20.dp))
        Text(if (r.isPerfect) "Sempurna!" else "Pelajaran selesai!", style = T.H2, textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(6.dp))
        Text("Kamu menyelesaikan \"${vm.title}\".", style = T.Body, color = C.TextSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ResultTile("XP", if (vm.xpEarned > 0) "+${vm.xpEarned}" else "0", C.Xp, C.XpDepth, C.OnColor, Modifier.weight(1f))
            ResultTile("Akurasi", "${vm.accuracy}%", C.SuccessStrong, C.SuccessDepth, C.TextPrimary, Modifier.weight(1f))
            ResultTile("Waktu", formatDuration(vm.durationMs), C.Secondary, C.SecondaryDepth, C.TextPrimary, Modifier.weight(1f))
        }
        if (vm.isReplay) {
            Spacer(Modifier.height(10.dp))
            Text(
                "Pelajaran ulangan tidak menambah XP, tapi beruntunmu tetap terjaga.",
                style = T.Caption,
                color = C.TextSecondary,
                textAlign = TextAlign.Center,
            )
        }
        if (r.stats.currentStreak > 0) {
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.clip(CircleShape).background(C.StreakSoft).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NIcon(NusakaIcons.Streak, size = 16.dp)
                Spacer(Modifier.width(6.dp))
                Text("Beruntun ${r.stats.currentStreak} hari! Pertahankan besok.", style = T.Label, color = C.SecondaryText)
            }
        }
        Spacer(Modifier.weight(1f))
        NusakaButton("Lanjut", onClick = onContinue)
    }
}

@Composable
private fun ResultTile(label: String, value: String, accent: Color, depth: Color, labelColor: Color, modifier: Modifier) {
    DepthSurface(modifier = modifier, color = accent, depthColor = depth, shape = RoundedCornerShape(D.RadiusMd)) {
        Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label.uppercase(), style = T.CaptionBold, color = labelColor, modifier = Modifier.padding(vertical = 4.dp))
            Box(
                Modifier.fillMaxWidth().padding(start = 3.dp, end = 3.dp, bottom = 3.dp)
                    .clip(RoundedCornerShape(D.RadiusMd - 3.dp)).background(C.Surface).padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text(value, style = T.H4) }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}

@Composable
internal fun StreakView(vm: LessonViewModel, onContinue: () -> Unit) {
    val days = vm.result?.stats?.currentStreak ?: 0
    Column(
        Modifier.fillMaxSize().background(C.Secondary).statusBarsPadding().navigationBarsPadding().padding(D.ScreenMargin),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(120.dp).clip(CircleShape).background(C.Surface.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
            NIcon(NusakaIcons.Streak, size = 84.dp)
        }
        Text("$days", style = T.H1.copy(fontSize = 96.sp, lineHeight = 100.sp), color = C.TextPrimary,
            modifier = Modifier.semantics { contentDescription = "$days hari beruntun" })
        Text("hari beruntun", style = T.H3, color = C.TextPrimary)
        Spacer(Modifier.height(24.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(D.RadiusLg)).background(C.Surface).padding(
                vertical = 14.dp,
                horizontal = 10.dp,
            ),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            vm.week.forEach { d ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(d.label, style = T.Caption, color = if (d.date == LocalDate.now()) C.SecondaryText else C.TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    if (d.state == WeekDay.State.DONE) {
                        Box(Modifier.size(30.dp).clip(CircleShape).background(C.Secondary), contentAlignment = Alignment.Center) {
                            NIcon(NusakaIcons.Check, size = 16.dp, tint = C.OnColor)
                        }
                    } else Box(Modifier.size(30.dp).clip(CircleShape).background(C.Subtle))
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Text("Mantap! Belajar lagi besok supaya apimu tetap menyala.", style = T.Body, color = C.TextPrimary, textAlign = TextAlign.Center)
        Spacer(Modifier.weight(1f))
        NusakaButton("Lanjut", onClick = onContinue, style = ButtonStyle.Tertiary)
    }
}

internal fun shareText(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
    context.startActivity(Intent.createChooser(send, "Bagikan pencapaian"))
}

@Composable
internal fun UnitDoneView(vm: LessonViewModel, onContinue: () -> Unit) {
    val p = vm.place
    val stats = vm.result?.stats
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().background(C.Primary).statusBarsPadding().navigationBarsPadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = D.ScreenMargin, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            GaruWithFlag(Modifier.size(170.dp))
            Text("UNIT ${p?.unitOrder ?: ""} SELESAI", style = T.CaptionBold, color = C.PrimaryInk)
            Text(p?.unitTitle ?: vm.title, style = T.H2, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(6.dp))
            Text("Kamu menamatkan ${p?.totalInUnit ?: "semua"} pelajaran di unit ini. Hebat!", style = T.Body, color = C.PrimaryInk, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            vm.newBadges.forEach { b ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(D.RadiusLg))
                        .background(C.Surface)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(C.Xp), contentAlignment = Alignment.Center) { NIcon(NusakaIcons.Achievement, size = 28.dp) }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Lencana baru: ${b.name}", style = T.BodyBold)
                        b.description?.let { Text(it, style = T.Caption, color = C.TextSecondary) }
                    }
                }
            }
            p?.nextUnitTitle?.let {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(D.RadiusLg)).background(C.PrimarySoft).padding(14.dp)) {
                    Text("BERIKUTNYA", style = T.CaptionBold, color = C.SecondaryText)
                    Text("Unit ${p.unitOrder + 1}: $it", style = T.BodyBold)
                }
            }
        }
        Column(Modifier.padding(D.ScreenMargin), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NusakaButton(p?.nextUnitTitle?.let { "Lanjut ke Unit ${p.unitOrder + 1}" } ?: "Kembali ke Beranda", onClick = onContinue, style = ButtonStyle.Tertiary)
            NusakaButton("Bagikan pencapaian", onClick = {
                shareText(context, buildString {
                    append("Aku menamatkan Unit ${p?.unitOrder ?: ""} \"${p?.unitTitle ?: vm.title}\" di Nusaka!")
                    stats?.let { append(" Beruntun ${it.currentStreak} hari dengan ${it.xp} XP.") }
                    append(" Yuk belajar bahasa daerah bareng Garu.")
                })
            }, style = ButtonStyle.Outline)
        }
    }
}
