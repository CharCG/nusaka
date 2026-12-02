package com.nusaka.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.nusaka.app.domain.model.Language
import com.nusaka.app.domain.model.UserStats
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaDimens as D
import com.nusaka.app.ui.theme.NusakaType as T

private enum class TopBarDialog { Language, Streak, Energy }

@Composable
fun StatsTopBar(
    stats: UserStats,
    languageCode: String,
    languageName: String,
    languages: List<Language>,
    onSwitchLanguage: (String) -> Unit,
    onOpenShop: () -> Unit,
    modifier: Modifier = Modifier,
    showLanguage: Boolean = true,
    title: String? = null,
) {
    var dialog by remember { mutableStateOf<TopBarDialog?>(null) }
    val close = { dialog = null }

    when (dialog) {
        TopBarDialog.Language -> NusakaDialog(title = "Pilih bahasa", confirmText = "Tutup", onConfirm = close, onDismiss = close) {
            if (languages.isEmpty()) Text("Daftar bahasa belum bisa dimuat.", style = T.Body, color = C.TextSecondary)
            languages.forEach { lang ->
                val selected = lang.code == languageCode
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(D.RadiusMd))
                        .selectable(selected, role = Role.RadioButton) { dialog = null; if (!selected) onSwitchLanguage(lang.code) }
                        .background(if (selected) C.PrimarySoft else C.Surface).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    InitialAvatar(LanguageNames.short(lang.code, lang.name), 32.dp, bg = C.Primary)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        LanguageNames.full(lang.code, lang.name),
                        style = if (selected) T.BodyBold else T.Body,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) NIcon(NusakaIcons.Check, size = 20.dp, tint = C.SecondaryText)
                }
            }
        }
        TopBarDialog.Streak -> NusakaDialog(
            title = "${stats.currentStreak} hari beruntun", icon = NusakaIcons.Streak,
            message = "Belajar minimal satu pelajaran atau cerita setiap hari supaya beruntunmu tidak putus. " +
                "Hari yang terlewat memakai pembeku beruntun (ada di Toko) kalau kamu punya. " +
                "Rekormu: ${stats.longestStreak} hari.",
            confirmText = "Oke", onConfirm = close, onDismiss = close,
        )
        TopBarDialog.Energy -> NusakaDialog(
            title = "${stats.energy} energi", icon = NusakaIcons.Energy,
            message = "Setiap pelajaran memakai 1 energi, termasuk saat mengulang. " +
                "Dapatkan energi dari hadiah harian, misi, atau Toko.",
            confirmText = "Buka Toko", onConfirm = { dialog = null; onOpenShop() },
            dismissText = "Nanti", onDismiss = close,
        )
        null -> Unit
    }

    StatsBar(
        stats, modifier, languageName = if (showLanguage) LanguageNames.short(languageCode, languageName) else null, title = title,
        onGemsClick = onOpenShop,
        onLanguageClick = { dialog = TopBarDialog.Language },
        onStreakClick = { dialog = TopBarDialog.Streak },
        onEnergyClick = { dialog = TopBarDialog.Energy },
    )
}
