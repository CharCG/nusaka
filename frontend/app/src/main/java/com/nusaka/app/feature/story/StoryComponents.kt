package com.nusaka.app.feature.story

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.nusaka.app.core.ui.common.*
import com.nusaka.app.core.ui.theme.NusakaColors as C
import com.nusaka.app.core.ui.theme.NusakaDimens as D
import com.nusaka.app.core.ui.theme.NusakaType as T

internal fun formatBytes(bytes: Long): String = when {
    bytes >= 1_000_000 -> "%.1f MB".format(bytes / 1_000_000f).replace('.', ',')
    bytes >= 1_000 -> "${bytes / 1_000} KB"
    else -> "$bytes B"
}

@Composable
internal fun StoryCover(
    modifier: Modifier = Modifier,
    garuSize: Dp = 120.dp,
    warm: Boolean = false,
    animated: Boolean = true,
    imageUrl: String? = null,
) {
    var failed by remember(imageUrl) { mutableStateOf(false) }
    if (!imageUrl.isNullOrBlank() && !failed) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current).data(imageUrl).crossfade(true).build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            onError = { failed = true },
            modifier = modifier.clip(RoundedCornerShape(D.RadiusLg)),
        )
        return
    }
    Box(
        modifier.clip(RoundedCornerShape(D.RadiusLg)).background(if (warm) C.Secondary else C.Primary),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier
            .align(Alignment.TopEnd)
            .offset(x = 36.dp, y = (-28).dp)
            .size(150.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.22f)))
        Box(Modifier
            .align(Alignment.BottomStart)
            .offset(x = (-30).dp, y = 34.dp)
            .size(110.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.28f)))
        if (animated) GaruReading(Modifier.size(garuSize), tapToHop = false)
        else NIcon(NusakaIcons.Book, size = garuSize / 3, tint = C.TextPrimary)
    }
}

@Composable
internal fun OfflineBadge(modifier: Modifier = Modifier) {
    Row(
        modifier.clip(CircleShape).background(C.Success).padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NIcon(NusakaIcons.Check, size = 12.dp, tint = C.SuccessDepth)
        Spacer(Modifier.width(3.dp))
        Text("Offline", style = T.CaptionBold, color = C.SuccessDepth)
    }
}

@Composable
internal fun NoConnectionState(downloads: Int, onRetry: () -> Unit, onOpenDownloads: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(D.ScreenMargin),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        GaruReading(Modifier.size(140.dp))
        Spacer(Modifier.height(16.dp))
        Text("Yah, koneksi terputus", style = T.H3, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            if (downloads > 0) "Garu tidak bisa mengambil cerita baru. Cerita yang sudah diunduh tetap bisa dibaca."
            else "Garu tidak bisa mengambil cerita baru. Cek internetmu lalu coba lagi.",
            style = T.Body, color = C.TextSecondary, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        NusakaButton("Coba lagi", onClick = onRetry)
        if (downloads > 0) {
            Spacer(Modifier.height(12.dp))
            NusakaButton("Lihat Unduhan ($downloads)", onClick = onOpenDownloads, style = ButtonStyle.Tertiary)
        }
    }
}
