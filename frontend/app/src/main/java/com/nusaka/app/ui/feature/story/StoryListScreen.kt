package com.nusaka.app.ui.feature.story

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.nusaka.app.domain.model.Story
import com.nusaka.app.ui.common.*
import com.nusaka.app.ui.common.NusakaProgressBar
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaDimens as D
import com.nusaka.app.ui.theme.NusakaType as T

@Composable
fun StoryListScreen(
    onRead: (String) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenShop: () -> Unit,
    vm: StoryListViewModel = hiltViewModel(),
) {
    LifecycleResumeEffect(Unit) { vm.load(); onPauseOrDispose { } }
    val downloads by vm.downloadCount.collectAsStateWithLifecycle()

    vm.preview?.let { story ->
        StoryPreviewSheet(
            story = story,
            unlocking = vm.unlocking,
            downloading = vm.downloading == story.id,
            error = vm.sheetError,
            onDismiss = vm::closePreview,
            onUnlock = { vm.unlock(story) },
            onRead = { vm.closePreview(); onRead(story.id) },
            onDownload = { vm.download(story) },
            onRemoveDownload = { vm.askRemove(story) },
        )
    }
    vm.confirmRemove?.let { story ->
        NusakaDialog(
            title = "Hapus unduhan?",
            message = "\"${story.title}\" tidak bisa dibaca tanpa internet lagi. Kamu bisa mengunduhnya kapan saja.",
            icon = NusakaIcons.Trash,
            confirmText = "Hapus", confirmStyle = ButtonStyle.Danger, onConfirm = { vm.remove(story) },
            dismissText = "Batal", onDismiss = { vm.askRemove(null) },
        )
    }

    Column(Modifier.fillMaxSize().background(C.Page)) {
    val st = vm.stats
    if (st != null) {
        StatsTopBar(
            st, "", "", emptyList(),
            onSwitchLanguage = {}, onOpenShop = onOpenShop,
            showLanguage = false, title = "Cerita",
        )
    } else {
        Column(Modifier.fillMaxWidth().background(C.Surface)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Cerita", style = T.H2, modifier = Modifier.semantics { heading() })
            }
            Box(Modifier.fillMaxWidth().height(2.dp).background(C.Border))
        }
    }
    Box(Modifier.fillMaxSize().weight(1f)) {
        when (val s = vm.state) {
            is UiState.Loading -> StoryListSkeleton()
            is UiState.Error ->
                if (vm.offline) NoConnectionState(downloads, onRetry = { vm.load() }, onOpenDownloads = onOpenDownloads)
                else ErrorBox(s.message, onRetry = { vm.load() })
            is UiState.Success -> StoryLibrary(
                stories = s.data,
                onOpen = vm::openPreview,
                bottomSpace = GaruClearance + 8.dp + (if (downloads > 0) 72.dp else 0.dp),
            )
        }
        if (downloads > 0) {
            DownloadsButton(
                downloads, onOpenDownloads,
                Modifier.align(Alignment.BottomEnd).padding(end = D.ScreenMargin, bottom = 16.dp),
            )
        }
    }
    }
}

private val GaruClearance = D.BottomNavClearance - 12.dp

@Composable
private fun StoryLibrary(
    stories: List<Story>,
    onOpen: (Story) -> Unit,
    bottomSpace: Dp,
) {
    val groups = remember(stories) {
        listOf(
            "Lanjutkan membaca" to stories.filter { it.isInProgress },
            "Siap dibaca" to stories.filter { it.isUnlocked && !it.isCompleted && !it.isInProgress },
            "Terkunci" to stories.filter { !it.isUnlocked },
            "Selesai" to stories.filter { it.isCompleted },
        ).filter { it.second.isNotEmpty() }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 4.dp, bottom = bottomSpace)) {
        if (stories.isEmpty()) {
            item { Text("Belum ada cerita.", style = T.Body, color = C.TextSecondary, modifier = Modifier.padding(D.ScreenMargin)) }
        }
        groups.forEach { (title, list) ->
            item(key = "title-$title") {
                Row(
                    Modifier.fillMaxWidth().padding(start = D.ScreenMargin, end = D.ScreenMargin, top = 16.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(title, style = T.H3, modifier = Modifier.semantics { heading() })
                    Spacer(Modifier.width(8.dp))
                    Text("${list.size}", style = T.Label, color = C.TextSecondary, modifier = Modifier.padding(bottom = 2.dp))
                }
            }
            items(list, key = { it.id }) { story ->
                StoryCard(story, Modifier.padding(horizontal = D.ScreenMargin).padding(bottom = 12.dp)) { onOpen(story) }
            }
        }
    }
}

private data class CoverStyle(val face: Color, val depth: Color, val ink: Color)

private fun coverStyle(story: Story): CoverStyle = when {
    !story.isUnlocked -> CoverStyle(C.Border, C.LockedDepth, C.TextSecondary)
    story.isInProgress -> CoverStyle(C.Danger, C.DangerDepth, C.OnColor)
    story.isCompleted || story.download != null -> CoverStyle(C.SuccessStrong, C.SuccessDepth, C.OnColor)
    else -> CoverStyle(C.Primary, C.PrimaryDepth, C.TextPrimary)
}

private fun Story.describe(): String = buildString {
    append("$title, ${languageLabel(languageName, languageCode)}, ")
    append(when {
        !isUnlocked -> "terkunci, $unlockPrice permata"
        isCompleted -> "selesai"
        isInProgress -> "halaman ${lastReadPage ?: 1} dari $pageCount"
        else -> "belum dibaca, $pageCount halaman"
    })
    if (download != null) append(", tersimpan offline")
}

@Composable
private fun StoryCard(story: Story, modifier: Modifier, onClick: () -> Unit) {
    val c = coverStyle(story)
    DepthSurface(
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = story.describe() },
        color = C.Surface, depthColor = C.DepthNeutral, shape = RoundedCornerShape(D.RadiusLg), onClick = onClick,
        border = BorderStroke(2.dp, C.Border),
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp)) {
            BookCover(story, c)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f).heightIn(min = 112.dp)) {
                Text(
                    languageLabel(story.languageName, story.languageCode),
                    style = T.CaptionBold,
                    color = C.TextSecondary,
                    maxLines = 1,
                )
                Text(story.title, style = T.H4, color = C.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                story.description?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.height(2.dp))
                    Text(it, style = T.Label, color = C.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (story.isInProgress) {
                    Spacer(Modifier.height(8.dp))
                    val page = (story.lastReadPage ?: 1).coerceIn(1, maxOf(story.pageCount, 1))
                    NusakaProgressBar(
                        page / maxOf(story.pageCount, 1).toFloat(),
                        Modifier.fillMaxWidth(),
                        height = 8.dp,
                        track = C.Border,
                        fill = C.Danger,
                    )
                }
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${story.pageCount} halaman", style = T.CaptionBold, color = C.TextSecondary, modifier = Modifier.weight(1f))
                    StatePill(story, c)
                }
            }
        }
    }
}

@Composable
private fun BookCover(story: Story, c: CoverStyle) {
    val url = story.coverImageUrl
    var failed by remember(url) { mutableStateOf(false) }
    Box(Modifier.size(width = 84.dp, height = 112.dp).clip(RoundedCornerShape(12.dp)).background(c.face)) {
        if (!url.isNullOrBlank() && !failed) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current).data(url).crossfade(true).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = if (story.isUnlocked) null
                    else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }),
                onError = { failed = true },
                modifier = Modifier.fillMaxSize().padding(start = 6.dp).alpha(if (story.isUnlocked) 1f else 0.7f),
            )
        } else {
            Text(
                story.title.trim().take(1).uppercase(), color = c.ink,
                style = T.H2.copy(fontSize = 44.sp, lineHeight = 48.sp),
                modifier = Modifier.align(Alignment.Center).padding(start = 8.dp),
            )
        }
        Box(Modifier.fillMaxHeight().width(6.dp).background(c.face))
        Box(Modifier.fillMaxHeight().padding(start = 6.dp).width(2.dp).background(c.depth))
        if (!story.isUnlocked) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(6.dp).size(26.dp).clip(CircleShape).background(C.Surface),
                contentAlignment = Alignment.Center,
            ) {
                NIcon(NusakaIcons.Lock, size = 14.dp, tint = C.TextSecondary)
            }
        }
    }
}

@Composable
private fun StatePill(story: Story, c: CoverStyle) {
    val show = !story.isUnlocked || story.isInProgress || (story.download != null && !story.isCompleted)
    if (!show) return
    Row(
        Modifier.clip(CircleShape).background(c.face).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            !story.isUnlocked -> {
                NIcon(NusakaIcons.Gem, size = 14.dp, tint = C.Gem)
                Spacer(Modifier.width(3.dp))
                Text("${story.unlockPrice}", style = T.CaptionBold, color = C.DangerText)
            }
            story.isInProgress -> Text("Halaman ${story.lastReadPage ?: 1}/${story.pageCount}", style = T.CaptionBold, color = c.ink)
            else -> {
                NIcon(NusakaIcons.Download, size = 14.dp, tint = c.ink)
                Spacer(Modifier.width(4.dp))
                Text("Tersimpan", style = T.CaptionBold, color = c.ink)
            }
        }
    }
}

@Composable
private fun DownloadsButton(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.size(62.dp), contentAlignment = Alignment.Center) {
        DepthSurface(
            modifier = Modifier.size(56.dp).semantics { contentDescription = "Unduhan, $count cerita" },
            color = C.Surface, depthColor = C.DepthNeutral, shape = CircleShape, depth = 4.dp,
            border = BorderStroke(2.dp, C.DepthNeutral), onClick = onClick,
        ) {
            Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) { NIcon(NusakaIcons.Download, size = 24.dp, tint = C.TextPrimary) }
        }
        if (count > 0) {
            Box(
                Modifier.align(Alignment.TopEnd).size(20.dp).clip(CircleShape).background(C.Secondary).clearAndSetSemantics { },
                contentAlignment = Alignment.Center,
            ) { Text("$count", style = T.CaptionBold, color = C.TextPrimary) }
        }
    }
}

@Composable
private fun StoryListSkeleton() {
    Column(
        Modifier.fillMaxSize().shimmer().padding(horizontal = D.ScreenMargin).semantics { contentDescription = "Memuat cerita" },
    ) {
        Spacer(Modifier.height(20.dp))
        SkeletonBlock(Modifier.width(190.dp).height(26.dp))
        Spacer(Modifier.height(14.dp))
        repeat(4) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(D.RadiusLg))
                    .border(2.dp, C.Border, RoundedCornerShape(D.RadiusLg)).padding(12.dp),
            ) {
                SkeletonBlock(Modifier.size(width = 84.dp, height = 112.dp), RoundedCornerShape(12.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonBlock(Modifier.fillMaxWidth(0.4f).height(12.dp))
                    SkeletonBlock(Modifier.fillMaxWidth(0.75f).height(18.dp))
                    SkeletonBlock(Modifier.fillMaxWidth().height(12.dp))
                    SkeletonBlock(Modifier.fillMaxWidth(0.85f).height(12.dp))
                    Spacer(Modifier.height(4.dp))
                    SkeletonBlock(Modifier.width(90.dp).height(24.dp), CircleShape)
                }
            }
        }
    }
}
