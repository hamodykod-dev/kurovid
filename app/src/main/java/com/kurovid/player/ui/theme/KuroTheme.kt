package com.kurovid.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kurovid.player.data.AccentPreset

/**
 * Modern 2025/2026 YouTube AMOLED Black + KUROVID Brushed Chrome palette.
 */
object KuroColors {
    val Black = Color(0xFF000000)
    val Surface = Color(0xFF0D0D0D)
    val SurfaceElevated = Color(0xFF161616)
    val SurfaceChip = Color(0xFF212121)
    val SurfaceGlass = Color(0x26FFFFFF)
    val SurfaceGlassStrong = Color(0x38FFFFFF)
    val SurfacePressed = Color(0xFF2D2D2D)
    val Divider = Color(0xFF1F1F1F)
    val Hairline = Color(0x1FFFFFFF)
    val TextPrimary = Color(0xFFF6F6F6)
    val TextSecondary = Color(0xFFB3B3B3)
    val TextTertiary = Color(0xFF8A8A8A)
    val Red = Color(0xFFFF0033)
    val Magenta = Color(0xFFFF2E63)
    val Chrome = Color(0xFFE5E9EE)
    val BadgeBg = Color(0xD9000000)
    val ScrimDark = Color(0xB3000000)
}

val LocalKuroAccent = staticCompositionLocalOf { KuroColors.Red }
val LocalKuroAccentEnd = staticCompositionLocalOf { KuroColors.Magenta }

fun accentBrush(start: Color, end: Color): Brush = Brush.horizontalGradient(listOf(start, end))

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
        letterSpacing = (-0.25).sp,
        color = KuroColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp,
        color = KuroColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 19.sp,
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
    val accentEnd = when (accentPreset) {
        AccentPreset.YOUTUBE_RED -> Color(0xFFFF2E63) // Modern YouTube red-to-magenta
        AccentPreset.PURE_WHITE -> Color(0xFFBFC6CE)  // Brushed chrome gradient
        AccentPreset.CYAN -> Color(0xFF2979FF)
        AccentPreset.AMBER -> Color(0xFFFF6D00)
        AccentPreset.NEON_PINK -> Color(0xFF9C27B0)
    }
    val onAccent = when (accentPreset) {
        AccentPreset.PURE_WHITE, AccentPreset.CYAN, AccentPreset.AMBER -> KuroColors.Black
        else -> Color.White
    }

    val colorScheme = darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        secondary = KuroColors.Chrome,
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

    CompositionLocalProvider(
        LocalKuroAccent provides accent,
        LocalKuroAccentEnd provides accentEnd
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KuroTypography,
            content = content
        )
    }
}
