package com.nusaka.app.ui.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.nusaka.app.ui.common.*
import com.nusaka.app.ui.theme.NusakaColors as C
import com.nusaka.app.ui.theme.NusakaDimens as D
import com.nusaka.app.ui.theme.NusakaType as T
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(onOpenShop: () -> Unit, onOpenSettings: () -> Unit, vm: ProfileViewModel = hiltViewModel()) {
    LifecycleResumeEffect(Unit) { vm.load(); onPauseOrDispose { } }

    StateContent(vm.state, onRetry = { vm.load() }, loading = { ProfileSkeleton() }) { data ->
        val user = data.user
        Column(
            Modifier.fillMaxSize().background(C.Page).verticalScroll(rememberScrollState())
                .padding(start = D.ScreenMargin, end = D.ScreenMargin, top = 8.dp, bottom = D.BottomNavClearance),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Profil", style = T.H2, modifier = Modifier.weight(1f).semantics { heading() })
                NusakaIconButton(NusakaIcons.Settings, "Pengaturan", onOpenSettings, tint = C.TextPrimary)
            }
            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(CircleShape).border(4.dp, C.PrimarySoft, CircleShape).padding(4.dp)) {
                    InitialAvatar(user.displayName, 72.dp, bg = C.Primary)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(user.displayName, style = T.H3, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull("@${user.username}", user.joinedAt?.let { "Bergabung " + it.format(JoinedFormat) }).joinToString("\n"),
                        style = T.Caption, color = C.TextSecondary, maxLines = 2,
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (data.languageName.isNotBlank()) Chip(data.languageName, C.PrimarySoft, C.SecondaryText)
                        data.rank?.let { Chip("Peringkat #$it", C.Subtle, C.TextPrimary) }
                        if (user.streakFreeze > 0) Chip("Pembeku ${user.streakFreeze}", C.Subtle, C.TextPrimary)
                    }
                }
            }

            SectionTitle("Statistik")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(NusakaIcons.Streak, "${user.stats.currentStreak}", "Hari beruntun", C.StreakSoft, Modifier.weight(1f))
                StatTile(NusakaIcons.Xp, "${user.stats.xp}", "Total XP", C.PrimarySoft, Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (data.storiesDone != null) {
                    StatTile(NusakaIcons.Book, "${data.storiesDone}", "Cerita selesai", C.Subtle, Modifier.weight(1f), tint = C.TextPrimary)
                } else {
                    StatTile(NusakaIcons.StreakFreeze, "${user.streakFreeze}", "Pembeku beruntun", C.Subtle, Modifier.weight(1f))
                }
                StatTile(NusakaIcons.Gem, "${user.stats.gems}", "Permata", C.GemSoft, Modifier.weight(1f), tint = C.Gem,
                    onClick = onOpenShop, clickLabel = "Buka toko")
            }

            SectionTitle("Bahasa yang dipelajari")
            LanguageCard(data)

            if (user.achievements.isNotEmpty()) {
                SectionTitle("Pencapaian")
                user.achievements.forEach { a ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).clip(CircleShape).background(C.PrimarySoft), contentAlignment = Alignment.Center) {
                            NIcon(NusakaIcons.Achievement, size = 24.dp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(a.name, style = T.BodyBold)
                            a.description?.let { Text(it, style = T.Caption, color = C.TextSecondary) }
                        }
                    }
                }
            }
        }
    }
}

private val JoinedFormat = DateTimeFormatter.ofPattern("MMM yyyy", Locale("id", "ID"))

@Composable
private fun SectionTitle(text: String) {
    Spacer(Modifier.height(D.SectionGap))
    Text(text, style = T.H4, modifier = Modifier.semantics { heading() })
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun Chip(text: String, bg: Color, fg: Color) {
    Text(text, style = T.CaptionBold, color = fg, maxLines = 1,
        modifier = Modifier.clip(CircleShape).background(bg).padding(horizontal = 10.dp, vertical = 3.dp))
}

@Composable
private fun StatTile(
    icon: NusakaIcon, value: String, label: String, soft: Color, modifier: Modifier,
    tint: Color = Color.Unspecified, onClick: (() -> Unit)? = null, clickLabel: String? = null,
) {
    NusakaCard(
        modifier.semantics(mergeDescendants = true) { clickLabel?.let { contentDescription = "$value $label. $it" } },
        onClick = onClick,
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(soft), contentAlignment = Alignment.Center) {
                NIcon(icon, size = 22.dp, tint = tint)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(value, style = T.Stat)
                Text(label, style = T.Caption, color = C.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (onClick != null) NIcon(NusakaIcons.ChevronRight, size = 16.dp, tint = C.TextSecondary)
        }
    }
}

@Composable
private fun LanguageCard(data: ProfileData) {
    val label = languageLabel(data.languageName, data.languageCode).ifBlank { "Belum dipilih" }
    val avatar = data.languageName.ifBlank { data.languageCode }.ifBlank { "?" }
    NusakaCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            InitialAvatar(avatar, 44.dp, bg = C.Primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    label,
                    style = T.BodyBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                data.unit?.let { u ->
                    Spacer(Modifier.height(6.dp))
                    NusakaProgressBar(u.fraction, Modifier.fillMaxWidth(), height = 8.dp)
                    Spacer(Modifier.height(4.dp))
                    Text("${u.done} dari ${u.total} pelajaran selesai", style = T.Caption, color = C.TextSecondary,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            data.unit?.let {
                Spacer(Modifier.width(10.dp))
                Text("Unit ${it.order}", style = T.Label, color = C.TextSecondary)
            }
        }
    }
}

@Composable
private fun ProfileSkeleton() {
    Column(
        Modifier.fillMaxSize().background(C.Page).shimmer().padding(D.ScreenMargin).semantics { contentDescription = "Memuat profil" },
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SkeletonBlock(Modifier.width(110.dp).height(32.dp))
            Spacer(Modifier.weight(1f))
            SkeletonBlock(Modifier.size(40.dp), CircleShape)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            SkeletonBlock(Modifier.size(80.dp), CircleShape)
            Spacer(Modifier.width(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonBlock(Modifier.width(160.dp).height(22.dp))
                SkeletonBlock(Modifier.width(110.dp).height(12.dp))
                SkeletonBlock(Modifier.width(140.dp).height(22.dp), CircleShape)
            }
        }
        SkeletonBlock(Modifier.width(100.dp).height(20.dp))
        repeat(2) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) { SkeletonBlock(Modifier.weight(1f).height(68.dp), RoundedCornerShape(D.RadiusLg)) }
            }
        }
        SkeletonBlock(Modifier.width(180.dp).height(20.dp))
        SkeletonBlock(Modifier.fillMaxWidth().height(80.dp), RoundedCornerShape(D.RadiusLg))
        SkeletonBlock(Modifier.width(120.dp).height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            SkeletonBlock(Modifier.size(44.dp), CircleShape)
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SkeletonBlock(Modifier.width(140.dp).height(14.dp))
                SkeletonBlock(Modifier.width(180.dp).height(11.dp))
            }
        }
    }
}
