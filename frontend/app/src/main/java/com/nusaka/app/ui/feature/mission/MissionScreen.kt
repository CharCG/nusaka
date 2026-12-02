package com.nusaka.app.ui.feature.mission

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.nusaka.app.domain.model.Quest
import com.nusaka.app.domain.model.QuestMetric
import com.nusaka.app.domain.model.QuestPeriod
import com.nusaka.app.ui.common.ButtonSize
import com.nusaka.app.ui.common.ButtonStyle
import com.nusaka.app.ui.common.DepthSurface
import com.nusaka.app.ui.common.GaruAction
import com.nusaka.app.ui.common.GaruAnimated
import com.nusaka.app.ui.common.GaruWithBell
import com.nusaka.app.ui.common.GaruWithFlag
import com.nusaka.app.ui.common.NIcon
import com.nusaka.app.ui.common.NusakaButton
import com.nusaka.app.ui.common.NusakaDialog
import com.nusaka.app.ui.common.NusakaIcon
import com.nusaka.app.ui.common.NusakaIcons
import com.nusaka.app.ui.common.SkeletonBlock
import com.nusaka.app.ui.common.StateContent
import com.nusaka.app.ui.common.shimmer
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaDimens as D
import com.nusaka.app.ui.theme.NusakaType as T
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Composable
fun MissionScreen(onGoLearn: () -> Unit = {}, vm: MissionViewModel = hiltViewModel()) {
    LifecycleResumeEffect(Unit) { vm.load(); onPauseOrDispose { } }
    vm.message?.let {
        NusakaDialog(
            title = if (vm.messageIsError) "Gagal" else "Misi",
            message = it,
            icon = if (vm.messageIsError) NusakaIcons.Close else NusakaIcons.Gift,
            confirmText = if (vm.messageIsError) "Oke" else "Asyik!",
            onConfirm = vm::dismiss,
            onDismiss = vm::dismiss,
        )
    }

    StateContent(vm.state, onRetry = { vm.load() }, loading = { MissionSkeleton() }) { quests ->
        val daily = quests.filter { it.period == QuestPeriod.DAILY }
        val weekly = quests.filter { it.period == QuestPeriod.WEEKLY }
        LazyColumn(
            Modifier.fillMaxSize().background(C.Page),
            contentPadding = PaddingValues(
                start = D.ScreenMargin,
                end = D.ScreenMargin,
                top = D.ScreenMargin,
                bottom = D.BottomNavClearance,
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item { Text("Misi", style = T.H2, modifier = Modifier.semantics { heading() }) }
            section("Mingguan", weekly, vm.claiming, vm::claim)
            if (daily.isNotEmpty() && daily.all { it.isClaimed }) {
                item(key = "all-done") { AllDone(daily.sumOf { it.rewardGems }, daily.firstNotNullOfOrNull { it.resetsAt }, onGoLearn) }
            }
            section("Harian", daily, vm.claiming, vm::claim)
        }
    }
}

private fun LazyListScope.section(title: String, quests: List<Quest>, claiming: String?, onClaim: (Quest) -> Unit) {
    if (quests.isEmpty()) return
    item(key = "banner-$title") { PeriodBanner(title, quests, weekly = quests.first().period == QuestPeriod.WEEKLY) }
    items(quests, key = { it.id }) { q -> MissionRow(q, claiming == q.id) { onClaim(q) } }
}

@Composable
private fun PeriodBanner(title: String, quests: List<Quest>, weekly: Boolean) {
    val face = if (weekly) C.Xp else C.Primary
    val depth = if (weekly) C.XpDepth else C.PrimaryDepth
    val ink = if (weekly) C.OnColor else C.TextPrimary
    val done = quests.count { it.isCompleted }
    val resets = quests.firstNotNullOfOrNull { it.resetsAt }
    DepthSurface(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp).semantics(mergeDescendants = true) {
            contentDescription = "$title, $done dari ${quests.size} selesai" + (resets?.let { ", reset ${timeLeft(it)}" } ?: "")
        },
        color = face, depthColor = depth, shape = RoundedCornerShape(D.RadiusLg),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 18.dp, top = 16.dp, bottom = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = T.H3, color = ink)
                Text("$done dari ${quests.size} selesai", style = T.Label, color = ink)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(0.92f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    quests.forEach { q ->
                        Box(
                            Modifier.weight(1f).height(10.dp).clip(CircleShape)
                                .background(if (q.isCompleted) ink else ink.copy(alpha = 0.28f)),
                        )
                    }
                }
                resets?.let {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NIcon(NusakaIcons.Timer, size = 14.dp, tint = ink)
                        Spacer(Modifier.width(4.dp))
                        Text("Reset " + timeLeft(it), style = T.CaptionBold, color = ink)
                    }
                }
            }
            if (weekly) GaruAnimated(Modifier.size(92.dp), tapAction = GaruAction.Happy)
            else GaruWithBell(Modifier.size(92.dp))
        }
    }
}

@Composable
private fun AllDone(gems: Int, resetsAt: Long?, onGoLearn: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(160.dp).clip(CircleShape).background(C.Success), contentAlignment = Alignment.Center) {
            GaruWithFlag(Modifier.size(140.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text("Semua misi hari ini beres!", style = T.H3, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text("Kamu sudah klaim $gems permata dari misi harian. Misi baru muncul besok pukul ${dailyResetTime()}.",
            style = T.Body, color = C.TextSecondary, textAlign = TextAlign.Center)
        resetsAt?.let {
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.clip(CircleShape).background(C.Subtle).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NIcon(NusakaIcons.Timer, size = 14.dp, tint = C.TextSecondary)
                Spacer(Modifier.width(6.dp))
                Text("Misi baru " + timeLeft(it), style = T.Label, color = C.TextSecondary)
            }
        }
        Spacer(Modifier.height(14.dp))
        NusakaButton("Lanjut Belajar", onClick = onGoLearn, style = ButtonStyle.Tertiary)
    }
}

@Composable
private fun MissionRow(q: Quest, claiming: Boolean, onClaim: () -> Unit) {
    val ready = q.isCompleted && !q.isClaimed
    val shape = RoundedCornerShape(D.RadiusMd)
    Row(
        Modifier.fillMaxWidth().then(if (ready) Modifier.clip(shape).background(C.PrimarySoft) else Modifier)
            .heightIn(min = 76.dp).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QuestRing(q)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(q.name, style = T.BodyBold, color = if (q.isClaimed) C.TextSecondary else C.TextPrimary)
            Text(if (q.isClaimed) "Sudah diklaim" else "${q.progress} dari ${q.target}", style = T.Caption, color = C.TextSecondary)
            Rewards(q)
        }
        if (ready) { Spacer(Modifier.width(12.dp)); ClaimButton(claiming, onClaim) }
    }
}

@Composable
private fun QuestRing(q: Quest) {
    val fraction = if (q.target == 0) 0f else (q.progress / q.target.toFloat()).coerceIn(0f, 1f)
    val sweep by animateFloatAsState(fraction * 360f, tween(600), label = "quest-ring")
    val ringColor = if (q.isCompleted) C.SuccessStrong else C.Primary
    Box(Modifier.size(56.dp).semantics { contentDescription = "${(fraction * 100).toInt()} persen" }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val stroke = 6.dp.toPx()
            val arc = Size(size.width - stroke, size.height - stroke)
            val tl = Offset(stroke / 2, stroke / 2)
            drawArc(C.Border, 0f, 360f, false, tl, arc, style = Stroke(stroke))
            if (sweep > 0f) drawArc(ringColor, -90f, sweep, false, tl, arc,
                style = Stroke(stroke, cap = StrokeCap.Round))
        }
        if (q.isCompleted) NIcon(NusakaIcons.Check, size = 24.dp, tint = C.SuccessStrong)
        else NIcon(iconFor(q), size = 24.dp)
    }
}

@Composable
private fun ClaimButton(claiming: Boolean, onClick: () -> Unit) =
    NusakaButton("Klaim", onClick = onClick, style = ButtonStyle.Success, size = ButtonSize.Small, loading = claiming)

@Composable
private fun Rewards(q: Quest) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = "Hadiah: " + listOfNotNull(
                q.rewardGems.takeIf { it > 0 }?.let { "$it permata" }, q.rewardXp.takeIf { it > 0 }?.let { "$it XP" },
                q.rewardEnergy.takeIf { it > 0 }?.let { "$it energi" },
            ).joinToString(", ")
        },
    ) {
        if (q.rewardGems > 0) RewardItem(NusakaIcons.Gem, "${q.rewardGems}", C.DangerText, C.Gem)
        if (q.rewardXp > 0) RewardItem(NusakaIcons.Xp, "${q.rewardXp} XP", C.TextPrimary, Color.Unspecified)
        if (q.rewardEnergy > 0) RewardItem(NusakaIcons.Energy, "${q.rewardEnergy}", C.TextPrimary, Color.Unspecified)
    }
}

@Composable
private fun RewardItem(icon: NusakaIcon, text: String, color: Color, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        NIcon(icon, size = 16.dp, tint = tint)
        Spacer(Modifier.width(4.dp))
        Text(text, style = T.CaptionBold, color = color)
    }
}

private fun iconFor(q: Quest): NusakaIcon = when (q.metric) {
    QuestMetric.STORIES_COMPLETED -> NusakaIcons.Story
    QuestMetric.PERFECT_LESSONS_COMPLETED -> NusakaIcons.Target
    QuestMetric.XP_EARNED -> NusakaIcons.Xp
    QuestMetric.LESSONS_COMPLETED -> NusakaIcons.Book
}

private fun dailyResetTime(): String =
    LocalDate.now(ZoneOffset.UTC).atStartOfDay(ZoneOffset.UTC)
        .withZoneSameInstant(ZoneId.systemDefault()).toLocalTime()
        .format(DateTimeFormatter.ofPattern("HH.mm"))

private fun timeLeft(resetsAt: Long): String {
    val ms = (resetsAt - System.currentTimeMillis()).coerceAtLeast(0)
    val hours = ms / 3_600_000
    return when {
        hours >= 48 -> "${hours / 24} hari lagi"
        hours >= 1 -> "$hours jam lagi"
        else -> "${(ms / 60_000).coerceAtLeast(1)} menit lagi"
    }
}

@Composable
private fun MissionSkeleton() {
    Column(
        Modifier.fillMaxSize().background(C.Page).shimmer().padding(D.ScreenMargin).semantics { contentDescription = "Memuat misi" },
    ) {
        SkeletonBlock(Modifier.width(90.dp).height(32.dp))
        repeat(2) { section ->
            Spacer(Modifier.height(16.dp))
            SkeletonBlock(Modifier.fillMaxWidth().height(128.dp), RoundedCornerShape(D.RadiusLg))
            repeat(if (section == 0) 3 else 2) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    SkeletonBlock(Modifier.size(56.dp), CircleShape)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        SkeletonBlock(Modifier.fillMaxWidth(0.7f).height(16.dp))
                        SkeletonBlock(Modifier.fillMaxWidth(0.3f).height(12.dp))
                        SkeletonBlock(Modifier.fillMaxWidth(0.5f).height(12.dp))
                    }
                }
            }
        }
    }
}
