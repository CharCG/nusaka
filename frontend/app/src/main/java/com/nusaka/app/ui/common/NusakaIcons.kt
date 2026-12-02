package com.nusaka.app.ui.common

import android.annotation.SuppressLint
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class NusakaIcon(val drawable: String, val emoji: String)

object NusakaIcons {
    val NavHome = NusakaIcon("icon_nav_home", "🏠")
    val NavStory = NusakaIcon("icon_nav_story", "📜")
    val NavMission = NusakaIcon("icon_nav_mission", "🎯")
    val NavLeaderboard = NusakaIcon("icon_nav_leaderboard", "🏆")
    val NavProfile = NusakaIcon("icon_nav_profile", "👤")
    val NavHomeActive = NusakaIcon("icon_nav_home_active", "🏠")
    val NavStoryActive = NusakaIcon("icon_nav_story_active", "📜")
    val NavMissionActive = NusakaIcon("icon_nav_mission_active", "🎯")
    val NavLeaderboardActive = NusakaIcon("icon_nav_leaderboard_active", "🏆")
    val NavProfileActive = NusakaIcon("icon_nav_profile_active", "👤")

    val Streak = NusakaIcon("icon_streak", "🔥")
    val Energy = NusakaIcon("icon_energy", "⚡")
    val Gem = NusakaIcon("icon_gem", "◆")
    val Xp = NusakaIcon("icon_xp", "⭐")
    val StreakFreeze = NusakaIcon("icon_streak_freeze", "🧊")

    val Play = NusakaIcon("icon_play", "▶")
    val Check = NusakaIcon("icon_check", "✓")
    val Lock = NusakaIcon("icon_lock", "🔒")
    val Gift = NusakaIcon("icon_gift", "🎁")
    val Book = NusakaIcon("icon_book", "📖")
    val Story = NusakaIcon("icon_story", "📜")
    val Target = NusakaIcon("icon_target", "🎯")
    val Timer = NusakaIcon("icon_timer", "⏱")
    val Trophy = NusakaIcon("icon_trophy", "🏆")
    val Achievement = NusakaIcon("icon_achievement", "🏅")

    val Back = NusakaIcon("icon_back", "←")
    val Close = NusakaIcon("icon_close", "✕")
    val ChevronDown = NusakaIcon("icon_chevron_down", "▾")
    val Mail = NusakaIcon("icon_mail", "✉️")
    val User = NusakaIcon("icon_user", "👤")
    val Google = NusakaIcon("ic_google", "G")
    val PasswordShow = NusakaIcon("icon_password_show", "👁")
    val PasswordHide = NusakaIcon("icon_password_hide", "🙈")

    val Replay10 = NusakaIcon("icon_replay_10", "↺")
    val Download = NusakaIcon("icon_download", "↓")
    val Trash = NusakaIcon("icon_trash", "🗑")
    val Volume = NusakaIcon("icon_volume", "🔊")
    val WifiOff = NusakaIcon("icon_wifi_off", "📵")
    val ChevronRight = NusakaIcon("icon_chevron_right", "›")
    val Settings = NusakaIcon("icon_settings", "⚙")

    val Celebrate = NusakaIcon("icon_celebrate", "🎉")
    val Error = NusakaIcon("icon_error", "😵")
}

@SuppressLint("DiscouragedApi")
@Composable
fun NIcon(
    icon: NusakaIcon,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = Color.Unspecified,
    contentDescription: String? = null,
) {
    val context = LocalContext.current
    val id = remember(icon.drawable) { context.resources.getIdentifier(icon.drawable, "drawable", context.packageName) }
    if (id != 0) {
        Image(
            painterResource(id),
            contentDescription = contentDescription,
            modifier = modifier.size(size),
            colorFilter = if (tint != Color.Unspecified) ColorFilter.tint(tint) else null,
        )
    } else {
        val fontSize = with(LocalDensity.current) { (size * 0.9f).toSp() }
        Box(modifier.size(size), contentAlignment = Alignment.Center) {
            Text(
                icon.emoji,
                style = TextStyle(fontSize = fontSize, lineHeight = fontSize, textAlign = TextAlign.Center),
                color = tint,
            )
        }
    }
}
