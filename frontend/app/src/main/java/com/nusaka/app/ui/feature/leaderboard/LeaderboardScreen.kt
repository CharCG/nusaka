package com.nusaka.app.ui.feature.leaderboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import com.nusaka.app.domain.model.LeaderboardEntry
import com.nusaka.app.ui.common.ButtonStyle
import com.nusaka.app.ui.common.DepthSurface
import com.nusaka.app.ui.common.GaruReading
import com.nusaka.app.ui.common.InitialAvatar
import com.nusaka.app.ui.common.NIcon
import com.nusaka.app.ui.common.NusakaButton
import com.nusaka.app.ui.common.NusakaIcons
import com.nusaka.app.ui.common.SkeletonBlock
import com.nusaka.app.ui.common.StateContent
import com.nusaka.app.ui.common.shimmer
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaDimens as D
import com.nusaka.app.ui.theme.NusakaType as T
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun LeaderboardScreen(vm: LeaderboardViewModel = hiltViewModel()) {
    LifecycleResumeEffect(Unit) { vm.load(); onPauseOrDispose { } }

    StateContent(vm.state, onRetry = { vm.load() }, loading = { LeaderboardSkeleton() }) { _ ->
        val me = vm.me
        val rows = vm.entries.map { if (me != null && it.userId == me.userId) it.copy(isCurrentUser = true) else it }
        if (rows.isEmpty()) { EmptyBoard(); return@StateContent }

        val podium = rows.size >= 3
        val top = if (podium) rows.take(3) else emptyList()
        val rest = if (podium) rows.drop(3) else rows
        val list = rememberLazyListState()
        val scope = rememberCoroutineScope()

        val nearEnd by remember { derivedStateOf {
            val last = list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= list.layoutInfo.totalItemsCount - 4
        } }
        LaunchedEffect(nearEnd, vm.hasNext, rows.size) { if (nearEnd) vm.loadMore() }

        val myIndex = me?.let { m ->
            when {
                top.any { it.userId == m.userId } -> 1
                else -> rest.indexOfFirst { it.userId == m.userId }.takeIf { it >= 0 }?.let { it + if (podium) 2 else 1 }
            }
        }
        val currentIndex by rememberUpdatedState(myIndex)
        val myRowVisible by remember { derivedStateOf {
            val i = currentIndex
            i != null && list.layoutInfo.visibleItemsInfo.any { it.index == i }
        } }
        val above = me?.let { m -> rows.firstOrNull { it.rank == m.rank - 1 } }

        Box(Modifier.fillMaxSize().background(C.Page)) {
            LazyColumn(
                state = list,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = D.BottomNavClearance + if (me != null) 96.dp else 16.dp),
            ) {
                item(key = "header") { Header(vm.total) }
                if (podium) item(key = "podium") { Podium(top) }
                items(rest, key = { "row-${it.userId}" }) { RankRow(it) }
                item(key = "footer") { Footer(vm.loadingMore, vm.moreFailed, vm.hasNext, vm.total, onRetry = vm::loadMore) }
            }
            AnimatedVisibility(
                visible = me != null && !myRowVisible,
                enter = slideInVertically(tween(220)) { it / 2 } + fadeIn(tween(220)),
                exit = slideOutVertically(tween(160)) { it / 2 } + fadeOut(tween(160)),
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(start = D.ScreenMargin, end = D.ScreenMargin, bottom = D.BottomNavClearance + 8.dp),
            ) {
                if (me != null) MyRankCard(me, above, onShow = myIndex?.let { i -> { scope.launch { list.animateScrollToItem(i) } } })
            }
        }
    }
}

@Composable
private fun Header(total: Int) {
    Column(Modifier.fillMaxWidth().padding(start = D.ScreenMargin, end = D.ScreenMargin, top = 20.dp, bottom = 4.dp)) {
        Text("Peringkat", style = T.H2, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(4.dp))
        Text(
            if (total > 0) "${formatNumber(total)} pelajar Nusaka, diurutkan dari total XP sejak bergabung."
            else "Pelajar Nusaka, diurutkan dari total XP sejak bergabung.",
            style = T.Body, color = C.TextSecondary,
        )
    }
}

private data class Medal(val face: Color, val depth: Color, val step: Dp)

private val Gold = Medal(C.Primary, C.PrimaryDepth, 104.dp)
private val Silver = Medal(C.Locked, C.LockedDepth, 80.dp)
private val Bronze = Medal(C.Secondary, C.SecondaryDepth, 64.dp)

@Composable
private fun Podium(top: List<LeaderboardEntry>) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = D.ScreenMargin).padding(top = 20.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        PodiumSpot(top[1], Silver, avatar = 60.dp, Modifier.weight(1f))
        PodiumSpot(top[0], Gold, avatar = 76.dp, Modifier.weight(1f))
        PodiumSpot(top[2], Bronze, avatar = 60.dp, Modifier.weight(1f))
    }
}

@Composable
private fun PodiumSpot(e: LeaderboardEntry, medal: Medal, avatar: Dp, modifier: Modifier) {
    Column(
        modifier.clearAndSetSemantics { contentDescription = rowDescription(e) },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (e.rank == 1) NIcon(NusakaIcons.Trophy, size = 28.dp, tint = C.PrimaryDepth)
        Spacer(Modifier.height(6.dp))
        Box(contentAlignment = Alignment.BottomCenter) {
            Box(
                Modifier.padding(bottom = 10.dp).size(avatar + 8.dp).clip(CircleShape).background(medal.face),
                contentAlignment = Alignment.Center,
            ) { InitialAvatar(e.displayName, avatar, bg = avatarTint(e)) }
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(C.Surface).border(2.dp, medal.face, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text("${e.rank}", style = T.CaptionBold, color = C.TextPrimary) }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            if (e.isCurrentUser) "Kamu" else e.displayName, style = T.Label, color = C.TextPrimary,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
        )
        Text("${formatNumber(e.xp)} XP", style = T.CaptionBold, color = C.TextSecondary)
        Spacer(Modifier.height(8.dp))
        DepthSurface(
            modifier = Modifier.fillMaxWidth().height(medal.step),
            color = medal.face, depthColor = medal.depth,
            shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 6.dp, bottomEnd = 6.dp),
        ) {
            Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.TopCenter) {
                if (e.currentStreak > 0) StreakChip(e.currentStreak, onColor = true)
            }
        }
    }
}

@Composable
private fun RankRow(e: LeaderboardEntry) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .then(
                if (e.isCurrentUser) Modifier.clip(shape).background(C.PrimarySoft).border(2.dp, C.Primary, shape)
                else Modifier,
            )
            .heightIn(min = 64.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clearAndSetSemantics { contentDescription = rowDescription(e) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "${e.rank}", style = T.BodyBold, color = if (e.isCurrentUser) C.TextPrimary else C.TextSecondary,
            textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 32.dp),
        )
        Spacer(Modifier.width(8.dp))
        InitialAvatar(e.displayName, 44.dp, bg = avatarTint(e))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (e.isCurrentUser) "Kamu" else e.displayName,
                style = T.BodyBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            e.username?.let { Text("@$it", style = T.Caption, color = C.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        if (e.currentStreak > 0) { StreakChip(e.currentStreak); Spacer(Modifier.width(10.dp)) }
        Text("${formatNumber(e.xp)} XP", style = T.BodyBold, color = C.TextPrimary, textAlign = TextAlign.End, modifier = Modifier.widthIn(min = 64.dp))
    }
}

@Composable
private fun StreakChip(days: Int, onColor: Boolean = false) {
    Row(
        Modifier.clip(CircleShape).background(if (onColor) C.Surface else C.StreakSoft).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NIcon(NusakaIcons.Streak, size = 14.dp, tint = C.Streak)
        Spacer(Modifier.width(3.dp))
        Text("$days", style = T.CaptionBold, color = C.TextPrimary)
    }
}

@Composable
private fun Footer(loading: Boolean, failed: Boolean, hasNext: Boolean, total: Int, onRetry: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = D.ScreenMargin, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            loading -> CircularProgressIndicator(Modifier.size(28.dp), color = C.PrimaryDepth, strokeWidth = 3.dp)
            failed -> NusakaButton("Muat lagi", onClick = onRetry, style = ButtonStyle.Outline)
            !hasNext && total > 0 -> Text("Itu semua ${formatNumber(total)} pelajar.", style = T.Caption, color = C.TextSecondary)
        }
    }
}

@Composable
private fun MyRankCard(me: LeaderboardEntry, above: LeaderboardEntry?, onShow: (() -> Unit)?) {
    val gap = above?.let { it.xp - me.xp + if (me.userId < it.userId) 0 else 1 }
    val line = when {
        me.rank == 1 -> "Kamu di puncak. Pertahankan!"
        gap != null -> "${formatNumber(gap)} XP lagi untuk naik ke peringkat ${me.rank - 1}"
        else -> "Kumpulkan XP untuk naik peringkat."
    }
    DepthSurface(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
            contentDescription = "Peringkatmu ${me.rank}, ${formatNumber(me.xp)} XP. $line"
        },
        color = C.Surface, depthColor = C.PrimaryDepth, shape = RoundedCornerShape(18.dp),
        border = BorderStroke(2.dp, C.Primary), onClick = onShow,
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${me.rank}", style = T.H4, color = C.TextPrimary, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 32.dp))
            Spacer(Modifier.width(8.dp))
            InitialAvatar(me.displayName, 40.dp, bg = C.PrimarySoft)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Peringkatmu", style = T.BodyBold)
                Text(line, style = T.Caption, color = C.TextSecondary, maxLines = 2)
            }
            Spacer(Modifier.width(8.dp))
            Text("${formatNumber(me.xp)} XP", style = T.BodyBold)
        }
    }
}

@Composable
private fun EmptyBoard() {
    Column(
        Modifier.fillMaxSize().background(C.Page).padding(D.ScreenMargin).padding(bottom = D.BottomNavClearance),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        GaruReading(Modifier.size(140.dp), tapToHop = true)
        Spacer(Modifier.height(12.dp))
        Text("Papan peringkat masih kosong", style = T.H3, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            "Selesaikan pelajaran pertamamu untuk masuk ke peringkat.",
            style = T.Body,
            color = C.TextSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

private fun rowDescription(e: LeaderboardEntry): String = buildString {
    append("Peringkat ${e.rank}, ")
    append(if (e.isCurrentUser) "kamu" else e.displayName)
    append(", ${formatNumber(e.xp)} XP")
    if (e.currentStreak > 0) append(", beruntun ${e.currentStreak} hari")
}

private fun avatarTint(e: LeaderboardEntry): Color =
    if (e.isCurrentUser) C.PrimarySoft
    else listOf(C.StreakSoft, C.GemSoft, C.Subtle, C.Success, C.EnergySoft)[Math.floorMod(e.userId.hashCode(), 5)]

private val IdLocale = Locale.forLanguageTag("id-ID")
private fun formatNumber(n: Int): String = String.format(IdLocale, "%,d", n)

@Composable
private fun LeaderboardSkeleton() {
    Column(
        Modifier
            .fillMaxSize()
            .background(C.Page)
            .shimmer()
            .padding(horizontal = D.ScreenMargin)
            .semantics { contentDescription = "Memuat peringkat" },
    ) {
        Spacer(Modifier.height(20.dp))
        SkeletonBlock(Modifier.width(150.dp).height(32.dp))
        Spacer(Modifier.height(8.dp))
        SkeletonBlock(Modifier.fillMaxWidth(0.8f).height(14.dp))
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
            listOf(60 to 80, 76 to 104, 60 to 64).forEach { (avatar, step) ->
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SkeletonBlock(Modifier.size(avatar.dp), CircleShape)
                    SkeletonBlock(Modifier.fillMaxWidth(0.7f).height(12.dp))
                    SkeletonBlock(Modifier.fillMaxWidth().height(step.dp), RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        repeat(4) {
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                SkeletonBlock(Modifier.size(22.dp, 16.dp))
                Spacer(Modifier.width(14.dp))
                SkeletonBlock(Modifier.size(44.dp), CircleShape)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SkeletonBlock(Modifier.fillMaxWidth(0.6f).height(14.dp))
                    SkeletonBlock(Modifier.fillMaxWidth(0.4f).height(11.dp))
                }
                SkeletonBlock(Modifier.size(64.dp, 16.dp))
            }
        }
    }
}
