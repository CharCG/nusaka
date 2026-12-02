package com.nusaka.app.ui.feature.story

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.nusaka.app.domain.model.Story
import com.nusaka.app.ui.common.*
import com.nusaka.app.ui.common.NusakaProgressBar
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaDimens as D
import com.nusaka.app.ui.theme.NusakaType as T

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StoryPreviewSheet(
    story: Story,
    unlocking: Boolean,
    downloading: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onUnlock: () -> Unit,
    onRead: () -> Unit,
    onDownload: () -> Unit,
    onRemoveDownload: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = C.Surface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = D.ScreenMargin, end = D.ScreenMargin, bottom = 16.dp)
                .navigationBarsPadding(),
        ) {
            Box {
                CoverPreview(story)
                Text(
                    languageLabel(story.languageName, story.languageCode), style = T.CaptionBold, color = C.TextPrimary,
                    modifier = Modifier.align(Alignment.TopStart).padding(12.dp).clip(CircleShape).background(C.Surface)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
                if (!story.isUnlocked) {
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(12.dp).size(32.dp).clip(CircleShape).background(C.Surface),
                        contentAlignment = Alignment.Center,
                    ) { NIcon(NusakaIcons.Lock, size = 16.dp, tint = C.TextSecondary) }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(story.title, style = T.H2, modifier = Modifier.semantics { heading() })
            story.description?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = T.Body, color = C.TextSecondary)
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                NIcon(NusakaIcons.Book, size = 18.dp, tint = C.TextSecondary)
                Spacer(Modifier.width(6.dp))
                Text("${story.pageCount} halaman", style = T.Label, color = C.TextSecondary)
                Spacer(Modifier.width(16.dp))
                NIcon(NusakaIcons.Xp, size = 18.dp)
                Spacer(Modifier.width(6.dp))
                Text(
                    if (story.isCompleted) "XP sudah didapat" else "Dapat XP saat selesai",
                    style = T.Label, color = C.TextSecondary,
                )
            }
            if (story.isInProgress) {
                Spacer(Modifier.height(10.dp))
                val read = (story.lastReadPage ?: 1).coerceIn(1, maxOf(story.pageCount, 1))
                NusakaProgressBar(read / maxOf(story.pageCount, 1).toFloat(), Modifier.fillMaxWidth(), height = 8.dp, fill = C.Danger)
            }
            Spacer(Modifier.height(8.dp))
            StatusLine(story, downloading)
            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, style = T.Label, color = C.DangerText, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            Spacer(Modifier.height(14.dp))

            if (!story.isUnlocked) {
                NusakaButton(
                    "Buka cerita (${story.unlockPrice})", onClick = onUnlock, loading = unlocking,
                    leading = { NIcon(NusakaIcons.Gem, size = 20.dp, tint = C.Gem) },
                )
                Spacer(Modifier.height(8.dp))
                Text("Pakai permata untuk membuka cerita ini selamanya.", style = T.Caption, color = C.TextSecondary,
                    modifier = Modifier.align(Alignment.CenterHorizontally))
            } else {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NusakaButton(if (story.isInProgress) "Lanjut baca" else "Baca cerita", onClick = onRead, modifier = Modifier.weight(1f))
                    DownloadButton(story, downloading, onDownload, onRemoveDownload)
                }
                Spacer(Modifier.height(8.dp))
                Text("Ketuk kata mana saja di cerita untuk mendengar cara membacanya.", style = T.Caption, color = C.TextSecondary,
                    modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}

@Composable
private fun StatusLine(story: Story, downloading: Boolean) {
    val (text, color) = when {
        downloading -> "Mengunduh cerita…" to C.SecondaryText
        story.download != null -> ("Tersimpan offline (${formatBytes(story.download.sizeBytes)}), " +
            (story.lastReadPage?.let { "halaman $it dari ${story.pageCount}" } ?: "belum dibaca")) to C.SuccessStrong
        story.isCompleted -> "Sudah selesai dibaca. Baca lagi kapan saja!" to C.SuccessStrong
        story.isInProgress -> "Terakhir dibaca: halaman ${story.lastReadPage} dari ${story.pageCount}" to C.SecondaryText
        else -> return
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        if (story.download != null && !downloading) { NIcon(NusakaIcons.Check, size = 14.dp, tint = C.SuccessStrong); Spacer(Modifier.width(4.dp)) }
        Text(text, style = T.Label, color = color)
    }
}

@Composable
private fun DownloadButton(story: Story, downloading: Boolean, onDownload: () -> Unit, onRemove: () -> Unit) {
    val saved = story.download != null
    DepthSurface(
        modifier = Modifier.width(58.dp),
        color = if (saved) C.SuccessStrong else C.Surface,
        depthColor = if (saved) C.SuccessDepth else C.DepthNeutral,
        border = if (saved) null else BorderStroke(2.dp, C.DepthNeutral),
        onClick = when { downloading -> null; saved -> onRemove; else -> onDownload },
    ) {
        Box(Modifier.width(58.dp).height(54.dp), contentAlignment = Alignment.Center) {
            when {
                downloading -> CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 3.dp, color = C.Secondary)
                saved -> NIcon(
                    NusakaIcons.Check,
                    size = 24.dp,
                    tint = C.OnColor,
                    contentDescription = "Tersimpan offline. Ketuk untuk menghapus",
                )
                else -> NIcon(NusakaIcons.Download, size = 24.dp, tint = C.TextPrimary, contentDescription = "Unduh untuk dibaca offline")
            }
        }
    }
}

@Composable
private fun CoverPreview(story: Story) {
    val url = story.coverImageUrl
    var failed by remember(url) { mutableStateOf(false) }
    if (url.isNullOrBlank() || failed) {
        StoryCover(Modifier.fillMaxWidth().height(230.dp), garuSize = 130.dp)
        return
    }
    val model = ImageRequest.Builder(LocalContext.current).data(url).crossfade(true).build()
    Box(
        Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(D.RadiusLg)).background(C.PrimarySoft),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = model,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onError = { failed = true },
            modifier = Modifier.matchParentSize().blur(28.dp).alpha(0.6f),
        )
        AsyncImage(
            model = model,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            onError = { failed = true },
            modifier = Modifier
                .padding(vertical = 16.dp)
                .fillMaxHeight()
                .aspectRatio(0.75f, matchHeightConstraintsFirst = true)
                .clip(RoundedCornerShape(16.dp)),
        )
    }
}
