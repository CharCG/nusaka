package com.nusaka.app.ui.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.nusaka.app.R
import com.nusaka.app.domain.model.DailyRewardClaim
import com.nusaka.app.ui.common.*
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaDimens as D
import com.nusaka.app.ui.theme.NusakaType as T
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun HomeScreen(
    onOpenLesson: (String) -> Unit,
    onOpenShop: () -> Unit,
    vm: HomeViewModel = hiltViewModel(),
) {
    LifecycleResumeEffect(Unit) { vm.load(); onPauseOrDispose { } }

    vm.rewardMessage?.let {
        NusakaDialog(
            title = if (vm.rewardIsError) "Gagal" else "Hadiah",
            message = it,
            icon = if (vm.rewardIsError) NusakaIcons.Close else NusakaIcons.Gift,
            confirmText = "Oke",
            onConfirm = vm::dismissReward,
            onDismiss = vm::dismissReward,
        )
    }
    if (vm.dailyOffer) DailyRewardScreen(vm.dailyClaim, vm.claiming, onOpen = vm::claimDaily, onDone = vm::dismissDaily)

    StateContent(vm.state, onRetry = { vm.load() }, loading = { HomeSkeleton() }) { data ->

        val language = LanguageNames.short(data.languageCode, data.languageName)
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
    val isCurrent = item is PathItem.Lesson && item.state == NodeState.Current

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
                        val count = "Pelajaran ${item.number} dari ${item.unit.total}, ${item.lesson.exerciseCount} latihan"
                        when (item.state) {
                            NodeState.Locked -> Text(
                                "$count. Selesaikan pelajaran sebelumnya untuk membuka ini.",
                                style = T.Label,
                                color = ink,
                            )
                            NodeState.Done -> {
                                Text(count, style = T.Label, color = ink)
                                Text("Sudah selesai. Mengulang memakai 1 energi dan tidak menambah XP.", style = T.Label, color = ink)
                                Spacer(Modifier.height(4.dp))
                                if (energy < 1) {
                                    Text("Energimu habis. Isi di Toko atau ambil hadiah harian.", style = T.Label, color = C.DangerText)
                                    NusakaButton("Isi energi di Toko", onClick = onOpenShop, style = ButtonStyle.Outline)
                                } else {
                                    NusakaButton("Ulangi", onClick = { onStartLesson(item.lesson.id) }, style = ButtonStyle.Outline)
                                }
                            }
                            else -> {
                                Text("$count (memakai 1 energi)", style = T.Label, color = ink)
                                Spacer(Modifier.height(4.dp))
                                if (energy < 1) {
                                    Text("Energimu habis. Isi di Toko atau ambil hadiah harian.", style = T.Label, color = C.DangerText)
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
private fun RewardPill(icon: NusakaIcon, text: String, bg: Color, fg: Color) {
    Row(
        Modifier.clip(CircleShape).background(bg).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NIcon(icon, size = 18.dp)
        Spacer(Modifier.width(6.dp))
        Text(text, style = T.Label, color = fg)
    }
}

@Composable
private fun HomeSkeleton() {
    val block = C.Subtle
    Column(
        Modifier.fillMaxSize().background(C.Page).statusBarsPadding()
            .semantics { contentDescription = "Memuat Beranda" },
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(104.dp, 44.dp).clip(CircleShape).background(block))
            Spacer(Modifier.weight(1f))
            repeat(3) { Box(Modifier.padding(start = 8.dp).size(60.dp, 40.dp).clip(CircleShape).background(block)) }
        }
        Box(Modifier.padding(horizontal = D.ScreenMargin).fillMaxWidth().height(116.dp).clip(RoundedCornerShape(20.dp)).background(block))
        Spacer(Modifier.height(28.dp))
        listOf(0, 60, 80).forEach { x ->
            Box(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                Box(Modifier.align(Alignment.Center).offset(x = x.dp).size(72.dp).clip(CircleShape).background(block))
            }
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.padding(D.ScreenMargin), verticalAlignment = Alignment.CenterVertically) {
            GaruReading(Modifier.size(56.dp), tapToHop = false)
            Spacer(Modifier.width(10.dp))
            Text("Garu sedang menyiapkan pelajaranmu…", style = T.Label, color = C.TextSecondary)
        }
        Spacer(Modifier.height(D.BottomNavClearance))
    }
}

private fun dailyResetTime(): String =
    LocalDate.now(ZoneOffset.UTC).atStartOfDay(ZoneOffset.UTC)
        .withZoneSameInstant(ZoneId.systemDefault()).toLocalTime()
        .format(DateTimeFormatter.ofPattern("HH.mm"))

@Composable
private fun DailyRewardScreen(
    claim: DailyRewardClaim?,
    opening: Boolean,
    onOpen: () -> Unit,
    onDone: () -> Unit,
) {
    val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Dialog(
        onDismissRequest = { if (claim != null) onDone() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        val reduced = rememberReducedMotion()
        val opened = claim != null
        val t = if (reduced) 0f else rememberInfiniteTransition(label = "gift").animateFloat(
            0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "gift-clock",
        ).value
        val twoPi = 2f * PI.toFloat()
        val bob = if (reduced || opened) 0f else sin(t * twoPi) * 6f
        val wiggle = when {
            reduced || opened -> 0f
            opening -> sin(t * twoPi * 18f) * 8f
            t < 0.2f -> sin(t / 0.2f * twoPi * 2f) * 7f * (1f - t / 0.2f)
            else -> 0f
        }
        val lid = remember { Animatable(0f) }
        LaunchedEffect(opened) {
            if (opened) { if (reduced) lid.snapTo(1f) else lid.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
        }
        val reveal by animateFloatAsState(if (opened) 1f else 0f, tween(350, delayMillis = if (reduced) 0 else 300), label = "gift-reveal")
        val glow by animateFloatAsState(if (opened) 1f else 0.6f, tween(450), label = "gift-glow")
        val tapAnywhere = remember { MutableInteractionSource() }
        val tapGift = remember { MutableInteractionSource() }
        val giftPress by tapGift.collectIsPressedAsState()
        val press by animateFloatAsState(if (giftPress) 0.94f else 1f, tween(120), label = "gift-press")
        val warm = C.Primary

        Column(
            Modifier.fillMaxSize().background(C.TextPrimary)
                .clickable(tapAnywhere, indication = null, enabled = opened, onClickLabel = "Lanjut", onClick = onDone)
                .padding(bottom = maxOf(navBar, 48.dp) + 24.dp)
                .padding(horizontal = D.ScreenMargin, vertical = D.ScreenMargin)
                .semantics { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            Text("HADIAH HARIAN", style = T.CaptionBold, color = C.Primary)
            Spacer(Modifier.height(6.dp))
            Text(
                if (opened) "Hadiahmu sudah masuk!" else "Ada hadiah untukmu!",
                style = T.H2, color = C.OnColor, textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier.size(280.dp)
                    .clickable(tapGift, indication = null, enabled = !opened && !opening, role = Role.Button,
                        onClickLabel = "Buka hadiah", onClick = onOpen)
                    .semantics { contentDescription = if (opened) "Hadiah terbuka" else "Hadiah, ketuk untuk membuka" },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.matchParentSize()) {
                    drawCircle(
                        Brush.radialGradient(listOf(warm.copy(alpha = 0.45f * glow), warm.copy(alpha = 0f))),
                        radius = size.minDimension / 2,
                    )
                }
                Box(
                    Modifier.size(210.dp).graphicsLayer {
                        translationY = bob.dp.toPx(); rotationZ = wiggle; scaleX = press; scaleY = press
                        transformOrigin = TransformOrigin(0.5f, 0.9f)
                    },
                ) {
                    Image(painterResource(R.drawable.gift_box), contentDescription = null, modifier = Modifier.fillMaxSize())
                    Image(
                        painterResource(R.drawable.gift_lid), contentDescription = null,
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            translationY = -lid.value * 170.dp.toPx(); translationX = lid.value * 30.dp.toPx()
                            rotationZ = 24f * lid.value; alpha = 1f - lid.value
                        },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(96.dp), contentAlignment = Alignment.TopCenter) {
                if (opened) {
                    Column(
                        Modifier.graphicsLayer { alpha = reveal; scaleX = 0.8f + 0.2f * reveal; scaleY = 0.8f + 0.2f * reveal },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            RewardPill(NusakaIcons.Energy, "+${claim!!.energy} energi", C.EnergySoft, C.TextPrimary)
                            RewardPill(NusakaIcons.Gem, "+${claim.gems} permata", C.GemSoft, C.DangerText)
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Kembali besok pukul ${dailyResetTime()} untuk hadiah baru.", style = T.Body, color = C.Border,
                            textAlign = TextAlign.Center)
                    }
                } else {
                    Text(if (opening) "Membuka hadiah..." else "Ketuk hadiahnya untuk membuka", style = T.BodyBold, color = C.Border)
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                "Ketuk di mana saja untuk lanjut", style = T.Label, color = C.Border,
                modifier = Modifier.graphicsLayer { alpha = reveal },
            )
        }
    }
}
