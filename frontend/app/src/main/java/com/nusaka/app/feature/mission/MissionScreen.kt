package com.nusaka.app.feature.mission

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.nusaka.app.feature.mission.Quest
import com.nusaka.app.feature.mission.QuestPeriod
import com.nusaka.app.core.ui.common.ButtonSize
import com.nusaka.app.core.ui.common.ButtonStyle
import com.nusaka.app.core.ui.common.DepthSurface
import com.nusaka.app.core.ui.common.GaruWithFlag
import com.nusaka.app.core.ui.common.NIcon
import com.nusaka.app.core.ui.common.NusakaButton
import com.nusaka.app.core.ui.common.NusakaCard
import com.nusaka.app.core.ui.common.NusakaDialog
import com.nusaka.app.core.ui.common.NusakaIcon
import com.nusaka.app.core.ui.common.NusakaIcons
import com.nusaka.app.core.ui.common.NusakaProgressBar
import com.nusaka.app.core.ui.common.SkeletonBlock
import com.nusaka.app.core.ui.common.StateContent
import com.nusaka.app.core.ui.common.shimmer
import com.nusaka.app.core.ui.theme.NusakaColors as C
import com.nusaka.app.core.ui.theme.NusakaDimens as D
import com.nusaka.app.core.ui.theme.NusakaType as T

@Composable
fun MissionScreen(onGoLearn: () -> Unit = {}, vm: MissionViewModel = hiltViewModel()) {
    LifecycleResumeEffect(Unit) { vm.load(); onPauseOrDispose { } }
    vm.message?.let {
        NusakaDialog(
            title = if (vm.messageIsError) "Gagal" else vm.messageTitle,
            message = it,
            icon = if (vm.messageIsError) NusakaIcons.Close else NusakaIcons.Gift,
            confirmText = if (vm.messageIsError) "Oke" else "Asyik!",
            onConfirm = vm::dismiss,
            onDismiss = vm::dismiss,
        )
    }

    StateContent(vm.state, onRetry = { vm.load() }, loading = { MissionSkeleton() }) { quests ->
        val daily = quests.filter { it.period == QuestPeriod.DAILY }
        val weekly = quests.firstOrNull { it.period == QuestPeriod.WEEKLY }
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                Modifier.fillMaxSize().background(C.Page),
                contentPadding = PaddingValues(
                    start = D.ScreenMargin,
                    end = D.ScreenMargin,
                    top = D.ScreenMargin,
                    bottom = D.BottomNavClearance + 72.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { Text("Misi", style = T.H2, modifier = Modifier.padding(bottom = 8.dp).semantics { heading() }) }
                if (weekly != null) {
                    item(key = "weekly-${weekly.id}") {
                        WeeklyQuestCard(weekly, vm.claiming == weekly.id) { vm.claim(weekly) }
                    }
                }
                if (daily.isNotEmpty()) {
                    item(key = "daily-header") {
                        DailySectionHeader(
                            resetsAt = daily.firstNotNullOfOrNull { it.resetsAt },
                            topPadding = if (weekly != null) 8.dp else 0.dp,
                        )
                    }
                    if (daily.all { it.isClaimed }) {
                        item(key = "all-done") { AllDone(daily.sumOf { it.rewardGems }, onGoLearn) }
                    }
                    items(daily, key = { it.id }) { q -> DailyQuestCard(q, vm.claiming == q.id) { vm.claim(q) } }
                }
            }
            DailyRewardFab(
                available = vm.dailyAvailable,
                claiming = vm.claimingDaily,
                onClick = vm::claimDaily,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = D.ScreenMargin, bottom = 16.dp),
            )
        }
    }
}

@Composable
private fun DailyRewardFab(
    available: Boolean,
    claiming: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = available || claiming
    val description = when {
        claiming -> "Mengklaim hadiah harian"
        available -> "Klaim hadiah harian"
        else -> "Hadiah harian sudah diklaim"
    }
    Box(modifier.size(62.dp), contentAlignment = Alignment.Center) {
        DepthSurface(
            modifier = Modifier.size(56.dp).semantics { contentDescription = description },
            color = if (active) C.Primary else C.Border,
            depthColor = if (active) C.PrimaryDepth else null,
            shape = CircleShape,
            depth = 4.dp,
            onClick = if (active) onClick else null,
            enabled = available && !claiming,
        ) {
            Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                if (claiming) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 3.dp, color = C.TextPrimary)
                } else {
                    NIcon(
                        NusakaIcons.Gift,
                        size = 26.dp,
                        tint = if (active) C.TextPrimary else C.TextSecondary,
                    )
                }
            }
        }
        if (available && !claiming) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(C.Danger)
                    .border(2.dp, C.Page, CircleShape)
                    .clearAndSetSemantics { },
            )
        }
    }
}

@Composable
private fun WeeklyQuestCard(q: Quest, claiming: Boolean, onClaim: () -> Unit) {
    val ready = q.isCompleted && !q.isClaimed
    DepthSurface(
        modifier = Modifier.fillMaxWidth(),
        color = C.Xp,
        depthColor = C.XpDepth,
        shape = RoundedCornerShape(D.RadiusLg),
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Misi Mingguan", style = T.CaptionBold, color = C.OnColor.copy(alpha = 0.85f))
                    Text(
                        q.name,
                        style = T.H4,
                        color = C.OnColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    QuestProgressTrack(q, countColor = C.OnColor)
                    q.resetsAt?.let { ResetTimer(it, tint = C.OnColor.copy(alpha = 0.85f)) }
                }
                Spacer(Modifier.width(8.dp))
                GaruWithFlag(Modifier.size(112.dp))
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.clip(CircleShape).background(C.Surface)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    QuestRewards(q)
                }
                Spacer(Modifier.weight(1f))
                when {
                    ready -> ClaimButton(claiming, onClaim, style = ButtonStyle.Primary)
                    q.isClaimed -> ClaimedButton()
                    else -> DisabledClaimButton()
                }
            }
        }
    }
}

@Composable
private fun DailySectionHeader(resetsAt: Long?, topPadding: Dp = 8.dp) {
    Row(Modifier.fillMaxWidth().padding(top = topPadding), verticalAlignment = Alignment.CenterVertically) {
        Text("Misi Harian", style = T.H4, modifier = Modifier.weight(1f).semantics { heading() })
        resetsAt?.let { ResetTimer(it, tint = C.SecondaryText) }
    }
}

@Composable
private fun AllDone(gems: Int, onGoLearn: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(160.dp).clip(CircleShape).background(C.Success), contentAlignment = Alignment.Center) {
            GaruWithFlag(Modifier.size(140.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text("Semua misi hari ini beres!", style = T.H3, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text("Semua $gems permata harian sudah diklaim!", style = T.Body, color = C.TextSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        NusakaButton("Lanjut Belajar", onClick = onGoLearn, style = ButtonStyle.Tertiary)
    }
}

@Composable
private fun DailyQuestCard(q: Quest, claiming: Boolean, onClaim: () -> Unit) {
    val ready = q.isCompleted && !q.isClaimed
    NusakaCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    q.name,
                    style = T.BodyBold,
                    color = if (q.isClaimed) C.TextSecondary else C.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                QuestProgressTrack(q)
                QuestRewards(q)
            }
            when {
                ready -> { Spacer(Modifier.width(12.dp)); ClaimButton(claiming, onClaim) }
                q.isClaimed -> { Spacer(Modifier.width(12.dp)); ClaimedButton() }
            }
        }
    }
}

@Composable
private fun QuestProgressTrack(
    q: Quest,
    modifier: Modifier = Modifier,
    countColor: Color = C.TextSecondary,
) {
    val fraction = if (q.target == 0) 0f else (q.progress / q.target.toFloat()).coerceIn(0f, 1f)
    val animated by animateFloatAsState(fraction, tween(500), label = "quest-progress")
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        NusakaProgressBar(
            progress = animated,
            modifier = Modifier.weight(1f).semantics { contentDescription = "${(fraction * 100).toInt()} persen" },
            height = 10.dp,
            track = C.Border,
            fill = if (q.isCompleted) C.SuccessStrong else C.Primary,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            "${q.progress}/${q.target}",
            style = T.CaptionBold,
            color = countColor,
            modifier = Modifier.widthIn(min = 36.dp),
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun ResetTimer(resetsAt: Long, tint: Color, textColor: Color = tint) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        NIcon(NusakaIcons.Timer, size = 14.dp, tint = tint)
        Spacer(Modifier.width(4.dp))
        Text(timeLeft(resetsAt), style = T.CaptionBold, color = textColor)
    }
}

@Composable
private fun ClaimButton(claiming: Boolean, onClick: () -> Unit, style: ButtonStyle = ButtonStyle.Success) =
    NusakaButton("Klaim", onClick = onClick, style = style, size = ButtonSize.Small, loading = claiming)

@Composable
private fun ClaimedButton() =
    NusakaButton("Diklaim", onClick = {}, enabled = false, size = ButtonSize.Small)

@Composable
private fun DisabledClaimButton() =
    NusakaButton("Klaim", onClick = {}, enabled = false, size = ButtonSize.Small)

@Composable
private fun QuestRewards(q: Quest) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = "Hadiah: " + listOfNotNull(
                q.rewardGems.takeIf { it > 0 }?.let { "$it permata" },
                q.rewardXp.takeIf { it > 0 }?.let { "$it XP" },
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
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SkeletonBlock(Modifier.padding(bottom = 8.dp).width(90.dp).height(32.dp))
        SkeletonBlock(Modifier.fillMaxWidth().height(180.dp), RoundedCornerShape(D.RadiusLg))
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            SkeletonBlock(Modifier.width(120.dp).height(22.dp))
            Spacer(Modifier.weight(1f))
            SkeletonBlock(Modifier.width(76.dp).height(16.dp))
        }
        repeat(3) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(D.RadiusLg)).background(C.Subtle.copy(alpha = 0.45f)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SkeletonBlock(Modifier.fillMaxWidth(0.65f).height(16.dp))
                SkeletonBlock(Modifier.fillMaxWidth().height(10.dp), CircleShape)
                SkeletonBlock(Modifier.width(90.dp).height(12.dp))
            }
        }
    }
}
