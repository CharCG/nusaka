package com.nusaka.app.feature.profile

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.nusaka.app.core.model.WeekDay
import com.nusaka.app.feature.profile.Achievement
import com.nusaka.app.core.ui.common.*
import com.nusaka.app.core.ui.theme.NusakaColors as C
import com.nusaka.app.core.ui.theme.NusakaDimens as D
import com.nusaka.app.core.ui.theme.NusakaType as T
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ProfileScreen(onOpenShop: () -> Unit, onOpenSettings: () -> Unit, vm: ProfileViewModel = hiltViewModel()) {
    LifecycleResumeEffect(Unit) { vm.load(); onPauseOrDispose { } }

    StateContent(vm.state, onRetry = { vm.load() }, loading = { ProfileSkeleton() }) { data ->
        val user = data.user
        val pagePad = Modifier.padding(horizontal = D.ScreenMargin)
        Column(
            Modifier.fillMaxSize().background(C.Page).verticalScroll(rememberScrollState())
                .padding(top = 8.dp, bottom = D.BottomNavClearance),
        ) {
            Row(pagePad, verticalAlignment = Alignment.CenterVertically) {
                Text("Profil", style = T.H2, modifier = Modifier.weight(1f).semantics { heading() })
                NusakaIconButton(NusakaIcons.Settings, "Pengaturan", onOpenSettings, tint = C.TextPrimary)
            }
            Spacer(Modifier.height(12.dp))

            Row(pagePad, verticalAlignment = Alignment.CenterVertically) {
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
                }
            }

            SectionTitle("Statistik", pagePad)
            Row(pagePad.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(NusakaIcons.Streak, "${user.stats.currentStreak}", "Hari beruntun", C.StreakSoft, Modifier.weight(1f))
                StatTile(NusakaIcons.Xp, "${user.stats.xp}", "Total XP", C.PrimarySoft, Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(pagePad.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(NusakaIcons.Book, "${data.storiesDone ?: 0}", "Cerita selesai", C.Subtle, Modifier.weight(1f), tint = C.TextPrimary)
                StatTile(NusakaIcons.Gem, "${user.stats.gems}", "Permata", C.GemSoft, Modifier.weight(1f), tint = C.Gem,
                    onClick = onOpenShop, clickLabel = "Buka toko")
            }

            if (data.week.isNotEmpty()) {
                SectionTitle("Minggu ini", pagePad)
                WeeklyStreakCard(data.week, pagePad)
            }

            SectionTitle("Bahasa yang dipelajari", pagePad)
            LanguageCard(data, pagePad)

            if (user.achievements.isNotEmpty()) {
                SectionTitle("Pencapaian", pagePad)
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = D.ScreenMargin),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    user.achievements.forEach { a -> AchievementCard(a) }
                }
            }
        }
    }
}

private val JoinedFormat = DateTimeFormatter.ofPattern("MMM yyyy", Locale("id", "ID"))

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Spacer(Modifier.height(D.SectionGap))
    Text(text, style = T.H4, modifier = modifier.semantics { heading() })
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun WeeklyStreakCard(days: List<WeekDay>, modifier: Modifier = Modifier) {
    NusakaCard(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            days.forEach { day ->
                Column(
                    Modifier.weight(1f).semantics(mergeDescendants = true) {
                        contentDescription = dayDescription(day)
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(day.label, style = T.Caption, color = C.TextSecondary, maxLines = 1)
                    Spacer(Modifier.height(8.dp))
                    WeekDayCircle(day.state)
                }
            }
        }
    }
}

@Composable
private fun WeekDayCircle(state: WeekDay.State) {
    when (state) {
        WeekDay.State.DONE -> Box(
            Modifier.size(34.dp).clip(CircleShape).background(C.Streak),
            contentAlignment = Alignment.Center,
        ) { NIcon(NusakaIcons.Streak, size = 18.dp, tint = C.OnColor) }
        WeekDay.State.TODAY -> Box(
            Modifier.size(34.dp).clip(CircleShape).background(C.PrimarySoft),
            contentAlignment = Alignment.Center,
        ) { Box(Modifier.size(6.dp).clip(CircleShape).background(C.SecondaryText)) }
        WeekDay.State.MISSED, WeekDay.State.FUTURE -> Box(
            Modifier.size(34.dp).clip(CircleShape).background(C.Subtle),
        )
    }
}

private fun dayDescription(day: WeekDay): String = when (day.state) {
    WeekDay.State.DONE -> "${day.label}: selesai"
    WeekDay.State.TODAY -> "${day.label}: hari ini"
    WeekDay.State.MISSED -> "${day.label}: belum"
    WeekDay.State.FUTURE -> "${day.label}: mendatang"
}

@Composable
private fun AchievementCard(achievement: Achievement, modifier: Modifier = Modifier) {
    NusakaCard(modifier.semantics(mergeDescendants = true) {}) {
        Column(
            Modifier.size(136.dp).padding(14.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                achievement.name,
                style = T.BodyBold,
                color = C.TextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            achievement.description?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(6.dp))
                Text(
                    it,
                    style = T.Caption,
                    color = C.TextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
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
private fun LanguageCard(data: ProfileData, modifier: Modifier = Modifier) {
    val label = languageLabel(data.languageName, data.languageCode).ifBlank { "Belum dipilih" }
    val avatar = data.languageName.ifBlank { data.languageCode }.ifBlank { "?" }
    NusakaCard(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            InitialAvatar(avatar, 44.dp, bg = C.Primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        label,
                        style = T.BodyBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    data.unit?.let {
                        Spacer(Modifier.width(8.dp))
                        Text("Unit ${it.order}", style = T.Label, color = C.TextSecondary)
                    }
                }
                data.unit?.let { u ->
                    val fraction = u.fraction.coerceIn(0f, 1f)
                    val completed = u.total > 0 && u.done >= u.total
                    val animated by animateFloatAsState(fraction, tween(500), label = "language-progress")
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        NusakaProgressBar(
                            progress = animated,
                            modifier = Modifier.weight(1f).semantics {
                                contentDescription = "${(fraction * 100).toInt()} persen"
                            },
                            height = 10.dp,
                            track = C.Border,
                            fill = if (completed) C.SuccessStrong else C.Primary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${u.done}/${u.total} pelajaran",
                            style = T.CaptionBold,
                            color = C.TextSecondary,
                            maxLines = 1,
                        )
                    }
                }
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
            }
        }
        SkeletonBlock(Modifier.width(100.dp).height(20.dp))
        repeat(2) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) { SkeletonBlock(Modifier.weight(1f).height(68.dp), RoundedCornerShape(D.RadiusLg)) }
            }
        }
        SkeletonBlock(Modifier.width(110.dp).height(20.dp))
        SkeletonBlock(Modifier.fillMaxWidth().height(92.dp), RoundedCornerShape(D.RadiusLg))
        SkeletonBlock(Modifier.width(180.dp).height(20.dp))
        SkeletonBlock(Modifier.fillMaxWidth().height(80.dp), RoundedCornerShape(D.RadiusLg))
        SkeletonBlock(Modifier.width(120.dp).height(20.dp))
        SkeletonBlock(Modifier.size(136.dp), RoundedCornerShape(D.RadiusLg))
    }
}
