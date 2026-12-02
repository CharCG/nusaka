package com.nusaka.app.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nusaka.app.R

@JvmInline
value class NusakaIcon(@DrawableRes val resId: Int)

object NusakaIcons {
    val NavHome = NusakaIcon(R.drawable.icon_nav_home)
    val NavStory = NusakaIcon(R.drawable.icon_nav_story)
    val NavMission = NusakaIcon(R.drawable.icon_nav_mission)
    val NavLeaderboard = NusakaIcon(R.drawable.icon_nav_leaderboard)
    val NavProfile = NusakaIcon(R.drawable.icon_nav_profile)
    val NavHomeActive = NusakaIcon(R.drawable.icon_nav_home_active)
    val NavStoryActive = NusakaIcon(R.drawable.icon_nav_story_active)
    val NavMissionActive = NusakaIcon(R.drawable.icon_nav_mission_active)
    val NavLeaderboardActive = NusakaIcon(R.drawable.icon_nav_leaderboard_active)
    val NavProfileActive = NusakaIcon(R.drawable.icon_nav_profile_active)

    val Streak = NusakaIcon(R.drawable.icon_streak)
    val Energy = NusakaIcon(R.drawable.icon_energy)
    val Gem = NusakaIcon(R.drawable.icon_gem)
    val Xp = NusakaIcon(R.drawable.icon_xp)
    val StreakFreeze = NusakaIcon(R.drawable.icon_streak_freeze)

    val Play = NusakaIcon(R.drawable.icon_play)
    val Check = NusakaIcon(R.drawable.icon_check)
    val Lock = NusakaIcon(R.drawable.icon_lock)
    val Gift = NusakaIcon(R.drawable.icon_gift)
    val Book = NusakaIcon(R.drawable.icon_book)
    val Story = NusakaIcon(R.drawable.icon_story)
    val Target = NusakaIcon(R.drawable.icon_target)
    val Timer = NusakaIcon(R.drawable.icon_timer)
    val Trophy = NusakaIcon(R.drawable.icon_trophy)
    val Achievement = NusakaIcon(R.drawable.icon_achievement)

    val Back = NusakaIcon(R.drawable.icon_back)
    val Close = NusakaIcon(R.drawable.icon_close)
    val ChevronDown = NusakaIcon(R.drawable.icon_chevron_down)
    val Mail = NusakaIcon(R.drawable.icon_mail)
    val User = NusakaIcon(R.drawable.icon_user)
    val PasswordShow = NusakaIcon(R.drawable.icon_password_show)
    val PasswordHide = NusakaIcon(R.drawable.icon_password_hide)

    val Replay10 = NusakaIcon(R.drawable.icon_replay_10)
    val Download = NusakaIcon(R.drawable.icon_download)
    val Trash = NusakaIcon(R.drawable.icon_trash)
    val Volume = NusakaIcon(R.drawable.icon_volume)
    val WifiOff = NusakaIcon(R.drawable.icon_wifi_off)
    val ChevronRight = NusakaIcon(R.drawable.icon_chevron_right)
    val Settings = NusakaIcon(R.drawable.icon_settings)

    val Error = NusakaIcon(R.drawable.icon_error)
}

@Composable
fun NIcon(
    icon: NusakaIcon,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = Color.Unspecified,
    contentDescription: String? = null,
) {
    Image(
        painterResource(icon.resId),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        colorFilter = if (tint != Color.Unspecified) ColorFilter.tint(tint) else null,
    )
}
