package com.nusaka.app.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nusaka.app.R

object NusakaColors {
    val Primary = Color(0xFFFFC83D)
    val PrimaryDepth = Color(0xFFD99908)
    val PrimarySoft = Color(0xFFFFF4D6)
    val Secondary = Color(0xFFF49A21)
    val SecondaryDepth = Color(0xFFCF7410)
    val SecondaryText = Color(0xFFA85A00)
    val PrimaryInk = Color(0xFF5C4300)

    val TextPrimary = Color(0xFF302C27)
    val TextSecondary = Color(0xFF5D636B)
    val TextPlaceholder = Color(0xFF858A92)
    val TextDisabled = Color(0xFFB0B0B0)
    val OnColor = Color.White

    val Page = Color.White
    val Surface = Color.White
    val Subtle = Color(0xFFF5F6F8)
    val Border = Color(0xFFE7E8EB)
    val BorderStrong = Color(0xFF8B9098)
    val Focus = Color(0xFF2F6FEB)
    val DepthNeutral = Color(0xFFD9DBDF)

    val Success = Color(0xFFD7FFB8)
    val SuccessStrong = Color(0xFF58A700)
    val SuccessDepth = Color(0xFF478700)
    val Danger = Color(0xFFEA6168)
    val DangerDepth = Color(0xFFC54A53)
    val DangerSoft = Color(0xFFFFE3E4)
    val DangerText = Color(0xFFB3262F)

    val Energy = Color(0xFFFFC83D)
    val EnergySoft = Color(0xFFFFF4D6)
    val EnergyDepth = Color(0xFFF2D58A)
    val Streak = Color(0xFFF49A21)
    val StreakSoft = Color(0xFFFFE9CC)
    val StreakDepth = Color(0xFFF5C58A)
    val Gem = Color(0xFFE5484D)
    val GemSoft = Color(0xFFFFE3E4)
    val GemDepth = Color(0xFFF2B5B8)
    val Xp = Color(0xFF7A5AF8)
    val XpDepth = Color(0xFF5B3FD6)
    val Locked = Color(0xFFC9CBCF)
    val LockedDepth = Color(0xFFA9ACB2)
}

object NusakaDimens {
    val ScreenMargin = 20.dp
    val ControlGap = 16.dp
    val SectionGap = 24.dp
    val RadiusSm = 8.dp
    val RadiusMd = 12.dp
    val RadiusLg = 16.dp
    val RadiusXl = 24.dp
    val Depth = 4.dp
    val BottomNavClearance = 64.dp
}

data class NusakaFonts(
    val fredoka: FontFamily = FontFamily(Font(R.font.fredoka_semibold, FontWeight.SemiBold)),
    val nunito: FontFamily = FontFamily(
        Font(R.font.nunito_medium, FontWeight.Medium),
        Font(R.font.nunito_semibold, FontWeight.SemiBold),
        Font(R.font.nunito_bold, FontWeight.Bold),
    ),
)

object NusakaType {
        var fonts = NusakaFonts()

    val H1 get() = TextStyle(
        fontFamily = fonts.fredoka,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        color = NusakaColors.TextPrimary,
    )
    val H2 get() = TextStyle(
        fontFamily = fonts.fredoka,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        color = NusakaColors.TextPrimary,
    )
    val H3 get() = TextStyle(
        fontFamily = fonts.fredoka,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        color = NusakaColors.TextPrimary,
    )
    val H4 get() = TextStyle(
        fontFamily = fonts.fredoka,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        color = NusakaColors.TextPrimary,
    )
    val Button get() = TextStyle(fontFamily = fonts.fredoka, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp)
    val Stat get() = TextStyle(fontFamily = fonts.fredoka, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 24.sp)
    val BodyLarge get() = TextStyle(
        fontFamily = fonts.nunito,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 28.sp,
        color = NusakaColors.TextPrimary,
    )
    val Body get() = TextStyle(
        fontFamily = fonts.nunito,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        color = NusakaColors.TextPrimary,
    )
    val BodyBold get() = TextStyle(
        fontFamily = fonts.nunito,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        color = NusakaColors.TextPrimary,
    )
    val Label get() = TextStyle(
        fontFamily = fonts.nunito,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = NusakaColors.TextPrimary,
    )
    val Caption get() = TextStyle(
        fontFamily = fonts.nunito,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = NusakaColors.TextPrimary,
    )
    val CaptionBold get() = TextStyle(
        fontFamily = fonts.nunito,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = NusakaColors.TextPrimary,
    )
}

private val LightColors = lightColorScheme(
    primary = NusakaColors.Primary,
    onPrimary = NusakaColors.TextPrimary,
    primaryContainer = NusakaColors.PrimarySoft,
    onPrimaryContainer = NusakaColors.TextPrimary,
    secondary = NusakaColors.Secondary,
    onSecondary = NusakaColors.TextPrimary,
    background = NusakaColors.Page,
    onBackground = NusakaColors.TextPrimary,
    surface = NusakaColors.Surface,
    onSurface = NusakaColors.TextPrimary,
    surfaceVariant = NusakaColors.Subtle,
    onSurfaceVariant = NusakaColors.TextSecondary,
    outline = NusakaColors.BorderStrong,
    outlineVariant = NusakaColors.Border,
    error = NusakaColors.Danger,
)

@Composable
fun NusakaTheme(content: @Composable () -> Unit) {
    val typography = Typography(
        headlineLarge = NusakaType.H1, headlineMedium = NusakaType.H3, headlineSmall = NusakaType.H4,
        titleLarge = NusakaType.H4, titleMedium = NusakaType.BodyBold, titleSmall = NusakaType.Label,
        bodyLarge = NusakaType.BodyLarge, bodyMedium = NusakaType.Body, bodySmall = NusakaType.Caption,
        labelLarge = NusakaType.Button, labelMedium = NusakaType.Label, labelSmall = NusakaType.Caption,
    )
    val shapes = Shapes(
        small = RoundedCornerShape(NusakaDimens.RadiusSm),
        medium = RoundedCornerShape(NusakaDimens.RadiusMd),
        large = RoundedCornerShape(NusakaDimens.RadiusLg),
        extraLarge = RoundedCornerShape(NusakaDimens.RadiusXl),
    )
    MaterialTheme(colorScheme = LightColors, typography = typography, shapes = shapes, content = content)
}
