package com.nusaka.app.ui.feature.story

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nusaka.app.R
import com.nusaka.app.domain.model.Story
import com.nusaka.app.ui.common.*
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaDimens as D
import com.nusaka.app.ui.theme.NusakaType as T

internal fun Story.originLine() = LanguageNames.full(languageCode, languageName)

internal fun storyCoverRes(title: String): Int? = when (title.lowercase().filter { it.isLetter() }) {
    "malinkundang" -> R.drawable.cover_malin_kundang
    "timunmas" -> R.drawable.cover_timun_mas
    "sangkuriang" -> R.drawable.cover_sangkuriang
    "rorojonggrang" -> R.drawable.cover_roro_jonggrang
    "isiapselem" -> R.drawable.cover_i_siap_selem
    "keongmas" -> R.drawable.cover_keong_mas
    "lutungkasarung" -> R.drawable.cover_lutung_kasarung
    "naraandthequietgarden" -> R.drawable.cover_nara_quiet_garden
    else -> null
}

internal fun storyPageArt(title: String, page: Int): Int? {
    if (page <= 1) return storyCoverRes(title)
    return when (title.lowercase().filter { it.isLetter() } to page) {
        "malinkundang" to 2 -> R.drawable.page_malin_kundang_2
        "malinkundang" to 3 -> R.drawable.page_malin_kundang_3
        "malinkundang" to 4 -> R.drawable.page_malin_kundang_4
        "timunmas" to 2 -> R.drawable.page_timun_mas_2
        "timunmas" to 3 -> R.drawable.page_timun_mas_3
        "timunmas" to 4 -> R.drawable.page_timun_mas_4
        "sangkuriang" to 2 -> R.drawable.page_sangkuriang_2
        "sangkuriang" to 3 -> R.drawable.page_sangkuriang_3
        "rorojonggrang" to 2 -> R.drawable.page_roro_jonggrang_2
        "rorojonggrang" to 3 -> R.drawable.page_roro_jonggrang_3
        "isiapselem" to 2 -> R.drawable.page_i_siap_selem_2
        "isiapselem" to 3 -> R.drawable.page_i_siap_selem_3
        "keongmas" to 2 -> R.drawable.page_keong_mas_2
        "keongmas" to 3 -> R.drawable.page_keong_mas_3
        "keongmas" to 4 -> R.drawable.page_keong_mas_4
        "lutungkasarung" to 2 -> R.drawable.page_lutung_kasarung_2
        "lutungkasarung" to 3 -> R.drawable.page_lutung_kasarung_3
        "naraandthequietgarden" to 2 -> R.drawable.page_nara_quiet_garden_2
        "naraandthequietgarden" to 3 -> R.drawable.page_nara_quiet_garden_3
        "naraandthequietgarden" to 4 -> R.drawable.page_nara_quiet_garden_4
        else -> null
    }
}

internal const val STORY_COMPLETION_XP = 10

internal fun formatBytes(bytes: Long): String = when {
    bytes >= 1_000_000 -> "%.1f MB".format(bytes / 1_000_000f).replace('.', ',')
    bytes >= 1_000 -> "${bytes / 1_000} KB"
    else -> "$bytes B"
}

internal fun formatTime(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

@Composable
internal fun StoryCover(
    modifier: Modifier = Modifier,
    garuSize: Dp = 120.dp,
    warm: Boolean = false,
    animated: Boolean = true,
    title: String? = null,
) {
    title?.let(::storyCoverRes)?.let { art ->
        Image(
            painterResource(art), contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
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
internal fun TagChip(text: String, bg: Color = C.PrimarySoft, fg: Color = C.SecondaryText) {
    Text(text, style = T.CaptionBold, color = fg,
        modifier = Modifier.clip(CircleShape).background(bg).padding(horizontal = 10.dp, vertical = 4.dp))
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
