package com.kurovid.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

/**
 * Shared 2026 Liquid/Frosted Glass styling powered by Chris Banes Haze (RenderEffect blur on API 31+,
 * clean frosted translucent fallback on API 24-30) with specular rim highlight borders.
 */
object KuroGlass {
    fun rimBrush(topAlpha: Float = 0.28f, bottomAlpha: Float = 0.06f): Brush =
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = topAlpha),
            0.45f to Color.White.copy(alpha = (topAlpha + bottomAlpha) * 0.35f),
            1f to Color.White.copy(alpha = bottomAlpha)
        )

    @Composable
    fun darkGlassStyle(
        blurRadius: Dp = 26.dp,
        tintAlpha: Float = 0.62f
    ): HazeStyle = remember(blurRadius, tintAlpha) {
        HazeStyle(
            backgroundColor = Color(0xFF0A0A0C),
            tint = HazeTint(Color(0xFF0E0E12).copy(alpha = tintAlpha)),
            blurRadius = blurRadius,
            noiseFactor = 0.06f
        )
    }
}

/**
 * Real GPU backdrop-blurred glass surface fed by a sibling Modifier.haze(state).
 * Best for Floating Bottom Nav, Top Glass Bar, Filter Bar, and Floating Mini-Player.
 */
@Composable
fun Modifier.kuroGlassSurface(
    hazeState: HazeState,
    shape: Shape,
    blurRadius: Dp = 26.dp,
    tintAlpha: Float = 0.56f,
    rimTopAlpha: Float = 0.30f,
    rimWidth: Dp = 0.9.dp
): Modifier {
    val style = KuroGlass.darkGlassStyle(blurRadius = blurRadius, tintAlpha = tintAlpha)
    return this
        .clip(shape)
        .hazeChild(state = hazeState, style = style)
        .border(width = rimWidth, brush = KuroGlass.rimBrush(topAlpha = rimTopAlpha), shape = shape)
}

/**
 * Translucent specular glass surface for overlays over Video SurfaceViews, bottom sheets, and dialogs
 * (where SurfaceView frames aren't captured by Haze's graphics layer).
 */
fun Modifier.kuroFrostedOverlay(
    shape: Shape,
    fillColor: Color = Color(0xCC121216),
    rimTopAlpha: Float = 0.28f,
    rimWidth: Dp = 0.9.dp
): Modifier = this
    .clip(shape)
    .background(
        Brush.verticalGradient(
            0f to fillColor.copy(alpha = (fillColor.alpha + 0.08f).coerceAtMost(0.96f)),
            1f to fillColor
        )
    )
    .border(width = rimWidth, brush = KuroGlass.rimBrush(topAlpha = rimTopAlpha), shape = shape)
