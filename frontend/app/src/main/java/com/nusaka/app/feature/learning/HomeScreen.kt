package com.nusaka.app.feature.learning

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.nusaka.app.core.ui.common.*
import com.nusaka.app.core.ui.theme.NusakaColors as C
import com.nusaka.app.core.ui.theme.NusakaDimens as D
import com.nusaka.app.core.ui.theme.NusakaType as T
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    onOpenLesson: (String) -> Unit,
    onOpenShop: () -> Unit,
    vm: HomeViewModel = hiltViewModel(),
) {
    LifecycleResumeEffect(Unit) { vm.load(); onPauseOrDispose { } }

    StateContent(vm.state, onRetry = { vm.load() }, loading = { HomeSkeleton() }) { data ->

        val language = data.languageName.ifBlank { data.languageCode }
        val list = rememberLazyListState()
        val currentKey = data.items.getOrNull(data.currentIndex)?.key
        var lastCurrent by rememberSaveable { mutableStateOf<String?>(null) }
        var popKey by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(data.languageCode, currentKey) {
            val tag = "${data.languageCode}:$currentKey"
            val target = (data.currentIndex - 1).coerceAtLeast(0)
            val previous = lastCurrent
            if (previous == null || previous.substringBefore(':') != data.languageCode) {
                if (data.currentIndex > 0) list.scrollToItem(target)
            } else if (previous != tag && currentKey != null) {
                popKey = currentKey
                list.animateScrollToItem(target)
            }
            lastCurrent = tag
        }
        val unitInView by remember(data) {
            derivedStateOf { data.items.getOrNull(list.firstVisibleItemIndex)?.unit ?: data.units.firstOrNull() }
        }
        var open by rememberSaveable { mutableStateOf<String?>(null) }

        Column(Modifier.fillMaxSize().background(C.Page)) {
            StatsTopBar(
                data.user.stats, data.languageCode, data.languageName, vm.languages,
                onSwitchLanguage = vm::switchLanguage, onOpenShop = onOpenShop, modifier = Modifier.statusBarsPadding(),
            )
            val currentUnit = unitInView
            if (currentUnit == null) {
                Column(
                    Modifier.fillMaxSize().padding(horizontal = D.ScreenMargin).padding(bottom = D.BottomNavClearance),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    GaruReading(Modifier.size(140.dp))
                    Spacer(Modifier.height(16.dp))
                    Text("Pelajaran Bahasa $language sedang disiapkan", style = T.H3, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Kamu bisa ganti bahasa di pojok kiri atas atau baca cerita dulu.",
                        style = T.Body, color = C.TextSecondary, textAlign = TextAlign.Center,
                    )
                }
            } else {
                UnitBanner(currentUnit, language)
                LazyColumn(
                    state = list,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 12.dp, bottom = D.BottomNavClearance + 8.dp),
                ) {
                    items(data.items, key = { it.key }) { item ->
                        PathRow(
                            item = item, energy = data.user.stats.energy, isOpen = open == item.key, pop = popKey == item.key,
                            onToggle = { open = if (open == item.key) null else item.key },
                            onStartLesson = { open = null; onOpenLesson(it) },
                            onOpenShop = onOpenShop,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UnitBanner(unit: UnitInfo, language: String) {
    AnimatedContent(unit, transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) }, label = "unit-banner",
        contentKey = { it.order }) { u ->
        DepthSurface(
            modifier = Modifier.fillMaxWidth().padding(start = D.ScreenMargin, end = D.ScreenMargin, top = 12.dp),
            color = C.Primary, depthColor = C.PrimaryDepth, shape = RoundedCornerShape(20.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp)
                    .semantics(mergeDescendants = true) { heading() },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("UNIT ${u.order} BAHASA ${language.uppercase()}", style = T.CaptionBold, color = BannerInk)
                    Text(u.title, style = T.H3, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NusakaProgressBar(if (u.total == 0) 0f else u.done / u.total.toFloat(), Modifier.width(88.dp),
                            height = 10.dp, track = C.Surface, fill = C.TextPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("${u.done} dari ${u.total} pelajaran", style = T.CaptionBold, color = BannerInk)
                    }
                }
                val pose = Modifier.size(88.dp)
                when (u.index % 5) {
                    0 -> GaruWithFlag(pose)
                    1 -> GaruReading(pose)
                    2 -> GaruWithBell(pose)
                    3 -> GaruRelaxed(pose)
                    else -> GaruWithLetter(pose)
                }
            }
        }
    }
}

private val BannerInk = C.PrimaryInk

private val NodeSize = 72.dp
private val CurrentSize = 80.dp
private val RingStroke = 6.dp
private val RingGap = 7.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PathRow(
    item: PathItem,
    energy: Int,
    isOpen: Boolean,
    pop: Boolean,
    onToggle: () -> Unit,
    onStartLesson: (String) -> Unit,
    onOpenShop: () -> Unit,
) {
    if (item is PathItem.Divider) { UnitDivider(item.unit); return }

    val offset = if (item is PathItem.Lesson) item.offset else 0

    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(isOpen) { if (isOpen) { delay(230); requester.bringIntoView() } }

    Column(Modifier.fillMaxWidth().bringIntoViewRequester(requester).padding(vertical = 10.dp)) {
        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.align(Alignment.Center).offset(x = offset.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Node(item, onToggle, pop)
            }
        }
        AnimatedVisibility(
            isOpen,
            enter = expandVertically(tween(200)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(150)) + fadeOut(tween(120)),
        ) {
            Column {
                Popover(item, offset, energy, onStartLesson, onOpenShop)
                Spacer(Modifier.height(56.dp))
            }
        }
    }
}

private data class NodeLook(val face: Color, val depth: Color, val icon: NusakaIcon, val tint: Color, val size: Dp, val label: String)

private fun look(item: PathItem): NodeLook = when (item) {
    is PathItem.Lesson -> when (item.state) {
        NodeState.Done -> NodeLook(C.Primary, C.PrimaryDepth, NusakaIcons.Check, C.TextPrimary, NodeSize, "selesai")
        NodeState.Current -> NodeLook(C.Primary, C.PrimaryDepth, NusakaIcons.Play, C.TextPrimary, CurrentSize, "pelajaran berikutnya")
        NodeState.Open -> NodeLook(C.Primary, C.PrimaryDepth, NusakaIcons.Play, C.TextPrimary, NodeSize, "terbuka")
        NodeState.Locked -> NodeLook(C.Border, C.LockedDepth, NusakaIcons.Lock, C.BorderStrong, NodeSize, "terkunci")
    }.let { it.copy(label = "Pelajaran ${item.number}: ${item.lesson.title}, ${it.label}") }
    is PathItem.Divider -> error("no node")
}

@Composable
private fun Node(item: PathItem, onClick: () -> Unit, pop: Boolean) {
    val l = look(item)
    val current = item is PathItem.Lesson && item.state == NodeState.Current
    val face by animateColorAsState(l.face, tween(450), label = "node-face")
    val depth by animateColorAsState(l.depth, tween(450), label = "node-depth")
    val tint by animateColorAsState(l.tint, tween(450), label = "node-tint")
    val reduced = rememberReducedMotion()

    val popScale = remember { Animatable(1f) }
    LaunchedEffect(pop) {
        if (pop && !reduced) { popScale.snapTo(0.6f); popScale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 380f)) }
    }
    val breath = if (current && !reduced) {
        rememberInfiniteTransition(label = "node-breath").animateFloat(
            1f, 1.05f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breath",
        ).value
    } else 1f

    val ringSize = l.size + 6.dp + RingGap * 2 + RingStroke * 2
    Box(
        Modifier.then(if (current) Modifier.size(ringSize) else Modifier.size(l.size, l.size + 6.dp))
            .graphicsLayer { scaleX = popScale.value * breath; scaleY = popScale.value * breath },
        contentAlignment = Alignment.Center,
    ) {
        if (current) {
            val unit = item.unit
            val progress = if (unit.total == 0) 0f else unit.done / unit.total.toFloat()
            val sweep by animateFloatAsState(progress * 360f, tween(700), label = "ring")
            Canvas(Modifier.matchParentSize().clearAndSetSemantics { }) {
                val stroke = RingStroke.toPx()
                val inset = stroke / 2
                val arc = Size(size.width - stroke, size.height - stroke)
                val topLeft = Offset(inset, inset)
                drawArc(C.Border, 0f, 360f, false, topLeft, arc, style = Stroke(stroke))
                if (sweep > 0f) drawArc(C.Primary, -90f, sweep, false, topLeft, arc,
                    style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        DepthSurface(
            modifier = Modifier.size(l.size, l.size + 6.dp)
                .semantics { contentDescription = l.label },
            color = face, depthColor = depth, shape = CircleShape, depth = 6.dp, onClick = onClick,
        ) {
            Box(Modifier.size(l.size), contentAlignment = Alignment.Center) {
                NIcon(l.icon, size = l.size * 0.4f, tint = tint)
            }
        }
    }
}

@Composable
private fun Popover(
    item: PathItem,
    offset: Int,
    energy: Int,
    onStartLesson: (String) -> Unit,
    onOpenShop: () -> Unit,
) {
    val active = when (item) {
        is PathItem.Lesson -> item.state != NodeState.Locked
        else -> false
    }
    val face = if (active) C.Primary else C.Subtle
    val depth = if (active) C.PrimaryDepth else C.DepthNeutral
    val ink = if (active) BannerInk else C.TextSecondary

    Column(Modifier.fillMaxWidth().padding(horizontal = D.ScreenMargin).semantics { liveRegion = LiveRegionMode.Polite }) {
        Canvas(Modifier.fillMaxWidth().height(10.dp)) {
            val cx = size.width / 2 + offset.dp.toPx()
            val w = 11.dp.toPx()
            drawPath(Path().apply { moveTo(cx - w, size.height); lineTo(cx + w, size.height); lineTo(cx, 0f); close() }, face)
        }
        DepthSurface(Modifier.fillMaxWidth(), color = face, depthColor = depth, shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                when (item) {
                    is PathItem.Lesson -> {
                        Text(item.lesson.title, style = T.H4)
                        when (item.state) {
                            NodeState.Locked -> Text(
                                "${item.lesson.exerciseCount} latihan · Selesaikan pelajaran sebelumnya.",
                                style = T.Label,
                                color = ink,
                            )
                            NodeState.Done -> {
                                Text("Selesai · 1 energi (tanpa XP tambahan)", style = T.Label, color = ink)
                                Spacer(Modifier.height(4.dp))
                                if (energy < 1) {
                                    Text("Energi habis. Isi di Toko atau ambil hadiah harian.", style = T.Label, color = C.DangerText)
                                    NusakaButton("Isi energi di Toko", onClick = onOpenShop, style = ButtonStyle.Outline)
                                } else {
                                    NusakaButton("Ulangi", onClick = { onStartLesson(item.lesson.id) }, style = ButtonStyle.Outline)
                                }
                            }
                            else -> {
                                Text("${item.lesson.exerciseCount} latihan · 1 energi", style = T.Label, color = ink)
                                Spacer(Modifier.height(4.dp))
                                if (energy < 1) {
                                    Text("Energi habis. Isi di Toko atau ambil hadiah harian.", style = T.Label, color = C.DangerText)
                                    NusakaButton("Isi energi di Toko", onClick = onOpenShop, style = ButtonStyle.Outline)
                                } else {
                                    NusakaButton("Mulai", onClick = { onStartLesson(item.lesson.id) }, style = ButtonStyle.Outline)
                                }
                            }
                        }
                    }
                    is PathItem.Divider -> Unit
                }
            }
        }
    }
}

@Composable
private fun UnitDivider(unit: UnitInfo) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = D.ScreenMargin, vertical = 20.dp)
            .semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).height(2.dp).background(C.Border))
        Row(
            Modifier.padding(horizontal = 10.dp).clip(CircleShape).background(C.Surface).border(2.dp, C.Border, CircleShape)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!unit.isOpen) { NIcon(NusakaIcons.Lock, size = 14.dp, tint = C.TextSecondary); Spacer(Modifier.width(6.dp)) }
            Text("UNIT ${unit.order}: ${unit.title.uppercase()}", style = T.CaptionBold, color = C.TextSecondary,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.weight(1f).height(2.dp).background(C.Border))
    }
}

@Composable
private fun HomeSkeleton() {
    Column(
        Modifier.fillMaxSize().background(C.Page).statusBarsPadding().shimmer()
            .semantics { contentDescription = "Memuat Beranda" },
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SkeletonBlock(Modifier.size(104.dp, 44.dp), CircleShape)
            Spacer(Modifier.weight(1f))
            repeat(3) { SkeletonBlock(Modifier.padding(start = 8.dp).size(60.dp, 40.dp), CircleShape) }
        }
        SkeletonBlock(
            Modifier.padding(horizontal = D.ScreenMargin).fillMaxWidth().height(116.dp),
            RoundedCornerShape(20.dp),
        )
        Spacer(Modifier.height(28.dp))
        listOf(0, 60, 80, 60, 0).forEach { x ->
            Box(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                SkeletonBlock(Modifier.align(Alignment.Center).offset(x = x.dp).size(72.dp), CircleShape)
            }
        }
    }
}
