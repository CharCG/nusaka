package com.nusaka.app.feature.story

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.nusaka.app.feature.story.StoryCompletion
import com.nusaka.app.feature.story.StoryContent
import com.nusaka.app.feature.story.StoryPage
import com.nusaka.app.core.ui.common.*
import com.nusaka.app.core.ui.theme.NusakaColors as C
import com.nusaka.app.core.ui.theme.NusakaDimens as D
import com.nusaka.app.core.ui.theme.NusakaType as T
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun StoryReaderScreen(
    onBack: () -> Unit,
    vm: StoryReaderViewModel = hiltViewModel(),
) {
    when (val s = vm.state) {
        is UiState.Success -> {
            AnimatedContent(
                targetState = vm.completionPhase,
                contentKey = { it::class },
                transitionSpec = { fadeIn(tween(220, delayMillis = 60)) togetherWith fadeOut(tween(120)) },
                label = "story-phase",
                modifier = Modifier.fillMaxSize().background(C.Page),
            ) { phase ->
                when (phase) {
                    StoryCompletionPhase.Reading -> ReaderContent(s.data, vm, onBack)
                    StoryCompletionPhase.Submitting -> MascotLoading("Menyimpan hasilmu…")
                    is StoryCompletionPhase.Done -> StoryCompletionContent(s.data, phase.completion, vm.durationMs, onDone = onBack)
                    is StoryCompletionPhase.Error -> Column(Modifier.fillMaxSize().background(C.Page).statusBarsPadding()) {
                        NusakaIconButton(NusakaIcons.Close, "Tutup cerita", onBack, Modifier.padding(start = 8.dp, top = 8.dp))
                        ErrorBox(phase.message, onRetry = vm::finish)
                    }
                }
            }
        }
        is UiState.Loading -> ReaderSkeleton(onBack)
        else -> Column(Modifier.fillMaxSize().background(C.Page).statusBarsPadding()) {
            NusakaIconButton(NusakaIcons.Close, "Tutup cerita", onBack, Modifier.padding(start = 8.dp, top = 8.dp))
            Box(Modifier.weight(1f)) { StateContent(s, onRetry = { vm.load() }) { } }
        }
    }
}

private val PageTurn = tween<Float>(450, easing = FastOutSlowInEasing)

private val TextSizes = listOf(18.sp to 28.sp, 21.sp to 32.sp, 24.sp to 36.sp)
private val TextSizeNames = listOf("normal", "besar", "sangat besar")

@Composable
private fun ReaderContent(story: StoryContent, vm: StoryReaderViewModel, onBack: () -> Unit) {
    val pager = rememberPagerState(initialPage = vm.startPage) { story.pages.size }
    val scope = rememberCoroutineScope()
    val page = pager.currentPage
    val isLast = page == story.pages.lastIndex

    LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.collect { vm.onPageShown(it) } }

    Column(Modifier.fillMaxSize().background(C.Page).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            NusakaIconButton(NusakaIcons.Close, "Tutup cerita", onBack)
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f)) {
                Text(story.title, style = T.H4, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
                Text(
                    "Halaman ${page + 1} dari ${story.pages.size}, " + languageLabel(story.languageName, story.languageCode),
                    style = T.Caption, color = C.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                Modifier.size(48.dp).clip(CircleShape)
                    .clickable(role = Role.Button, onClickLabel = "Ganti ukuran teks", onClick = vm::cycleTextSize)
                    .semantics { contentDescription = "Ukuran teks: ${TextSizeNames[vm.textSize]}" },
                contentAlignment = Alignment.Center,
            ) { Text("Aa", style = T.H4.copy(fontSize = (18 + vm.textSize * 3).sp), color = C.SecondaryText) }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = D.ScreenMargin, end = D.ScreenMargin, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(story.pages.size) { i ->
                Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(if (i <= page) C.Primary else C.Border))
            }
        }

        HorizontalPager(pager, Modifier.weight(1f), beyondViewportPageCount = 1) { i ->
            val offset = { ((pager.currentPage - i) + pager.currentPageOffsetFraction).coerceIn(-1f, 1f) }
            StoryPageContent(
                pageOffset = offset,
                page = story.pages[i],
                textSize = vm.textSize,
                languageName = story.languageName,
                languageCode = story.languageCode,
                onWord = { vm.speakWord(it, story.languageCode) },
                coverImageUrl = story.coverImageUrl,
                index = i,
            )
        }

        Box(Modifier.fillMaxWidth().height(1.dp).background(C.Border))
        Row(
            Modifier.fillMaxWidth().padding(start = D.ScreenMargin, end = D.ScreenMargin, top = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DepthSurface(
                modifier = Modifier.width(60.dp),
                color = C.Surface,
                depthColor = if (page > 0) C.DepthNeutral else null,
                border = BorderStroke(2.dp, if (page > 0) C.DepthNeutral else C.Border),
                onClick = if (page > 0) ({ scope.launch { pager.animateScrollToPage(page - 1, animationSpec = PageTurn) }; Unit }) else null,
            ) {
                Box(Modifier.width(60.dp).height(54.dp), contentAlignment = Alignment.Center) {
                    NIcon(
                        NusakaIcons.Back,
                        size = 22.dp,
                        tint = if (page > 0) C.TextPrimary else C.TextDisabled,
                        contentDescription = "Halaman sebelumnya",
                    )
                }
            }
            NusakaButton(
                if (isLast) "Selesai" else "Berikutnya",
                onClick = { if (isLast) vm.finish() else scope.launch { pager.animateScrollToPage(page + 1, animationSpec = PageTurn) } },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StoryPageContent(
    pageOffset: () -> Float,
    page: StoryPage,
    textSize: Int,
    coverImageUrl: String?,
    index: Int,
    languageName: String,
    languageCode: String,
    onWord: (String) -> Unit,
) {
    val (size, line) = TextSizes[textSize]
    var picked by rememberSaveable(page.id) { mutableStateOf<Int?>(null) }
    val words = remember(page.content) { Regex("""\p{L}+(?:['’-]\p{L}+)*""").findAll(page.content).map { it.range }.toList() }
    val pickedRange = picked?.let { start -> words.firstOrNull { it.first == start } }
    val pickedWord = pickedRange?.let { page.content.substring(it) }

    Column(
        Modifier.fillMaxSize()
            .graphicsLayer { alpha = 1f - 0.45f * abs(pageOffset()) }
            .verticalScroll(rememberScrollState()).padding(horizontal = D.ScreenMargin, vertical = 16.dp),
    ) {
        if (index == 0) {
            StoryCover(Modifier.fillMaxWidth().aspectRatio(4f / 3f), garuSize = 140.dp, imageUrl = page.imageUrl ?: coverImageUrl)
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.clip(CircleShape).background(C.PrimarySoft).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NIcon(NusakaIcons.Volume, size = 16.dp, tint = C.SecondaryText)
                Spacer(Modifier.width(6.dp))
                Text("Ketuk kata untuk mendengar cara membacanya", style = T.CaptionBold, color = C.SecondaryText)
            }
            Spacer(Modifier.height(14.dp))
        } else {
            val pageImageUrl = page.imageUrl
            if (!pageImageUrl.isNullOrBlank()) {
                var failed by remember(pageImageUrl) { mutableStateOf(false) }
                if (!failed) {
                    Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(D.RadiusLg))) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current).data(pageImageUrl).crossfade(true).build(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            onError = { failed = true },
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                scaleX = 1.12f; scaleY = 1.12f
                                translationX = pageOffset() * this.size.width * 0.18f
                            },
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
            Text("Halaman ${index + 1}", style = T.CaptionBold, color = C.SecondaryText)
            Spacer(Modifier.height(10.dp))
        }
        Text(
            storyText(page.content, words, pickedRange, size * 1.8f) { range ->
                picked = range.first
                onWord(page.content.substring(range))
            },
            style = T.BodyLarge.copy(fontSize = size, lineHeight = line),
        )
        pickedWord?.let { w ->
            Spacer(Modifier.height(20.dp))
            WordCard(w, languageLabel(languageName, languageCode)) { onWord(w) }
        }
    }
}

private fun storyText(
    text: String, words: List<IntRange>, picked: IntRange?, capSize: TextUnit, onWord: (IntRange) -> Unit,
): AnnotatedString = buildAnnotatedString {
    append(text)
    if (text.isNotEmpty()) addStyle(SpanStyle(fontSize = capSize, fontWeight = FontWeight.Bold, color = C.SecondaryText), 0, 1)
    val plain = TextLinkStyles(SpanStyle(color = C.TextPrimary))
    words.forEach { r ->
        addLink(LinkAnnotation.Clickable("w${r.first}", plain) { onWord(r) }, r.first, r.last + 1)
    }
    picked?.let { addStyle(SpanStyle(color = C.SecondaryText, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline), it.first, it.last + 1) }
}

@Composable
private fun WordCard(word: String, language: String, onPlay: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(D.RadiusLg)).background(C.PrimarySoft)
            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(word, style = T.H3, color = C.TextPrimary)
            Text("Cara baca dalam $language", style = T.Caption, color = C.SecondaryText)
        }
        Box(
            Modifier.size(52.dp).clip(CircleShape).background(C.Primary)
                .clickable(role = Role.Button, onClickLabel = "Dengar lagi", onClick = onPlay),
            contentAlignment = Alignment.Center,
        ) { NIcon(NusakaIcons.Volume, size = 24.dp, tint = C.TextPrimary, contentDescription = "Dengar \"$word\" lagi") }
    }
}

@Composable
private fun StoryCompletionContent(
    story: StoryContent,
    completion: StoryCompletion,
    durationMs: Long,
    onDone: () -> Unit,
) {
    CompletionResultScreen(
        title = "Cerita selesai!",
        subtitle = "Kamu menyelesaikan \"${story.title}\".",
        hero = {
            Box(contentAlignment = Alignment.BottomEnd) {
                StoryCover(Modifier.width(176.dp).aspectRatio(0.78f), garuSize = 140.dp, imageUrl = story.coverImageUrl)
                Box(
                    Modifier.offset(x = 12.dp, y = 12.dp).size(48.dp).clip(CircleShape).background(C.SuccessStrong)
                        .border(4.dp, C.Page, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { NIcon(NusakaIcons.Check, size = 24.dp, tint = C.OnColor) }
            }
        },
        tiles = {
            ResultTile("XP", if (completion.xpReward > 0) "+${completion.xpReward}" else "0", C.Xp, C.XpDepth, C.OnColor, Modifier.weight(1f))
            ResultTile("Halaman", "${story.pages.size}", C.SuccessStrong, C.SuccessDepth, C.TextPrimary, Modifier.weight(1f))
            ResultTile("Waktu", formatDuration(durationMs), C.Secondary, C.SecondaryDepth, C.TextPrimary, Modifier.weight(1f))
        },
        note = if (!completion.firstCompletion) "Membaca ulang tidak menambah XP." else null,
        streakDays = completion.currentStreak,
        onContinue = onDone,
    )
}

@Composable
private fun ReaderSkeleton(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(C.Page).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            NusakaIconButton(NusakaIcons.Close, "Tutup cerita", onBack)
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f).shimmer(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SkeletonBlock(Modifier.fillMaxWidth(0.5f).height(18.dp))
                SkeletonBlock(Modifier.fillMaxWidth(0.7f).height(12.dp))
            }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().shimmer().padding(horizontal = D.ScreenMargin, vertical = 16.dp)
                .semantics { contentDescription = "Memuat cerita" },
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(4) { SkeletonBlock(Modifier.weight(1f).height(6.dp), CircleShape) } }
            SkeletonBlock(Modifier.fillMaxWidth().aspectRatio(4f / 3f), RoundedCornerShape(D.RadiusLg))
            Spacer(Modifier.height(8.dp))
            listOf(1f, 0.95f, 1f, 0.6f).forEach { SkeletonBlock(Modifier.fillMaxWidth(it).height(18.dp)) }
        }
        Row(Modifier.fillMaxWidth().shimmer().padding(D.ScreenMargin), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SkeletonBlock(Modifier.size(width = 60.dp, height = 54.dp), RoundedCornerShape(D.RadiusMd))
            SkeletonBlock(Modifier.weight(1f).height(54.dp), RoundedCornerShape(D.RadiusMd))
        }
    }
}
