package com.kurovid.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kurovid.player.data.AccentPreset

object KuroColors {
    val Black = Color(0xFF000000)
    val Surface = Color(0xFF0A0A0A)
    val SurfaceElevated = Color(0xFF141414)
    val SurfaceChip = Color(0xFF1F1F1F)
    val SurfacePressed = Color(0xFF282828)
    val Divider = Color(0xFF1E1E1E)
    val Hairline = Color(0x26FFFFFF)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFAAAAAA)
    val TextTertiary = Color(0xFF717171)
    val Red = Color(0xFFFF0033)
    val BadgeBg = Color(0xCC000000)
    val ScrimDark = Color(0x99000000)
    val Success = Color(0xFF2ECC71)
}

val LocalKuroAccent = staticCompositionLocalOf { KuroColors.Red }

private val KuroTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp,
        color = KuroColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp,
        color = KuroColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        color = KuroColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
        color = KuroColors.TextPrimary
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal,
        color = KuroColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum",
        color = KuroColors.TextPrimary
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum",
        color = KuroColors.TextPrimary
    )
)

@Composable
fun KuroTheme(
    accentPreset: AccentPreset = AccentPreset.YOUTUBE_RED,
    content: @Composable () -> Unit
) {
    val accent = Color(accentPreset.hex)
    val onAccent = if (accentPreset == AccentPreset.PURE_WHITE || accentPreset == AccentPreset.CYAN || accentPreset == AccentPreset.AMBER) {
        KuroColors.Black
    } else {
        KuroColors.TextPrimary
    }

    val colorScheme = darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        secondary = KuroColors.TextPrimary,
        onSecondary = KuroColors.Black,
        background = KuroColors.Black,
        onBackground = KuroColors.TextPrimary,
        surface = KuroColors.Surface,
        onSurface = KuroColors.TextPrimary,
        surfaceVariant = KuroColors.SurfaceElevated,
        onSurfaceVariant = KuroColors.TextSecondary,
        outline = KuroColors.Divider,
        outlineVariant = KuroColors.Hairline,
        error = Color(0xFFFF4D67),
        onError = KuroColors.Black
    )

    CompositionLocalProvider(LocalKuroAccent provides accent) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KuroTypography,
            content = content
        )
    }
}
