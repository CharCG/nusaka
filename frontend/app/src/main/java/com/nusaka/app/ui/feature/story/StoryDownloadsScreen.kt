package com.nusaka.app.ui.feature.story

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nusaka.app.domain.model.DownloadedStory
import com.nusaka.app.domain.repository.ConnectivityMonitor
import com.nusaka.app.domain.repository.StoryRepository
import com.nusaka.app.ui.common.*
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaDimens as D
import com.nusaka.app.ui.theme.NusakaType as T
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StoryDownloadsViewModel @Inject constructor(
    private val repo: StoryRepository,
    network: ConnectivityMonitor,
) : ViewModel() {
    val downloads = repo.downloads.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val online = network.isOnline.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    var confirmRemove by mutableStateOf<DownloadedStory?>(null); private set

    fun askRemove(story: DownloadedStory?) { confirmRemove = story }
    fun remove(story: DownloadedStory) = viewModelScope.launch { confirmRemove = null; repo.removeDownload(story.id) }
}

@Composable
fun StoryDownloadsScreen(onBack: () -> Unit, onRead: (String) -> Unit, vm: StoryDownloadsViewModel = hiltViewModel()) {
    val list by vm.downloads.collectAsStateWithLifecycle()
    val online by vm.online.collectAsStateWithLifecycle()

    vm.confirmRemove?.let { story ->
        NusakaDialog(
            title = "Hapus unduhan?",
            message = "\"${story.title}\" tidak bisa dibaca tanpa internet lagi. Kamu bisa mengunduhnya kapan saja.",
            icon = NusakaIcons.Trash,
            confirmText = "Hapus", confirmStyle = ButtonStyle.Danger, onConfirm = { vm.remove(story) },
            dismissText = "Batal", onDismiss = { vm.askRemove(null) },
        )
    }

    Column(Modifier.fillMaxSize().background(C.Page).statusBarsPadding().navigationBarsPadding()) {
        TopBar("Unduhan", onBack, Modifier.padding(start = 8.dp, top = 8.dp))
        val items = list ?: run { DownloadsSkeleton(); return@Column }
        LazyColumn(
            contentPadding = PaddingValues(horizontal = D.ScreenMargin, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(D.RadiusMd))
                        .background(if (online) C.Subtle else C.PrimarySoft)
                        .padding(12.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NIcon(if (online) NusakaIcons.Download else NusakaIcons.WifiOff, size = 20.dp, tint = C.TextPrimary)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        if (online) "Cerita yang diunduh bisa dibaca dan didengar tanpa internet."
                        else "Kamu sedang offline. Cerita di bawah tetap bisa dibaca dan didengar.",
                        style = T.Label,
                    )
                }
            }
            if (items.isEmpty()) {
                item { EmptyDownloads() }
            } else {
                item {
                    Text("${items.size} cerita (${formatBytes(items.sumOf { it.sizeBytes })})", style = T.BodyBold,
                        modifier = Modifier.padding(top = 4.dp))
                }
                items(items, key = { it.id }) { story ->
                    DownloadRow(story, onOpen = { onRead(story.id) }, onRemove = { vm.askRemove(story) })
                }
                item {
                    Text("Cerita yang diunduh tersimpan di HP ini. Hapus kapan saja untuk mengosongkan ruang.",
                        style = T.Caption, color = C.TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun DownloadRow(story: DownloadedStory, onOpen: () -> Unit, onRemove: () -> Unit) {
    NusakaCard(Modifier.fillMaxWidth(), onClick = onOpen) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(D.RadiusMd)).background(C.Primary), contentAlignment = Alignment.Center) {
                val art = storyCoverRes(story.title)
                if (art != null) Image(
                    painterResource(art), contentDescription = null,
                    contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                ) else NIcon(NusakaIcons.Book, size = 24.dp, tint = C.TextPrimary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(story.title, style = T.BodyBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    LanguageNames.full(story.languageCode, story.languageName),
                    style = T.Caption, color = C.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OfflineBadge()
                    Spacer(Modifier.width(6.dp))
                    Text(
                        formatBytes(story.sizeBytes) + ", " + (story.lastReadPage?.let { "halaman $it/${story.pageCount}" } ?: "belum dibaca"),
                        style = T.Caption, color = C.TextSecondary,
                    )
                }
            }
            NusakaIconButton(NusakaIcons.Trash, "Hapus unduhan ${story.title}", onRemove, tint = C.TextSecondary)
        }
    }
}

@Composable
private fun EmptyDownloads() {
    Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        GaruReading(Modifier.size(120.dp))
        Spacer(Modifier.height(12.dp))
        Text("Belum ada unduhan", style = T.H4)
        Spacer(Modifier.height(4.dp))
        Text("Ketuk tombol unduh di pratinjau cerita supaya bisa dibaca tanpa internet.",
            style = T.Body, color = C.TextSecondary, textAlign = TextAlign.Center)
    }
}

@Composable
private fun DownloadsSkeleton() {
    Column(
        Modifier.fillMaxSize().shimmer().padding(D.ScreenMargin).semantics { contentDescription = "Memuat unduhan" },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SkeletonBlock(Modifier.width(170.dp).height(18.dp))
        repeat(3) {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                SkeletonBlock(Modifier.size(52.dp), RoundedCornerShape(D.RadiusMd))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    SkeletonBlock(Modifier.fillMaxWidth(0.6f).height(16.dp))
                    SkeletonBlock(Modifier.fillMaxWidth(0.45f).height(12.dp))
                    SkeletonBlock(Modifier.fillMaxWidth(0.35f).height(12.dp))
                }
                SkeletonBlock(Modifier.size(40.dp), CircleShape)
            }
        }
    }
}
