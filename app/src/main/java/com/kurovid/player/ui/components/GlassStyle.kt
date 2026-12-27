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
 * Refined 2026 AMOLED Obsidian Glass styling powered by Chris Banes Haze:
 * deeper true-black tint with a subtle razor-thin specular rim (no milky gray wash or heavy shadows).
 */
object KuroGlass {
    fun rimBrush(topAlpha: Float = 0.16f, bottomAlpha: Float = 0.04f): Brush =
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = topAlpha),
            0.5f to Color.White.copy(alpha = (topAlpha + bottomAlpha) * 0.28f),
            1f to Color.White.copy(alpha = bottomAlpha)
        )

    @Composable
    fun darkGlassStyle(
        blurRadius: Dp = 24.dp,
        tintAlpha: Float = 0.72f
    ): HazeStyle = remember(blurRadius, tintAlpha) {
        HazeStyle(
            backgroundColor = Color(0xFF060608),
            tint = HazeTint(Color(0xFF08080A).copy(alpha = tintAlpha)),
            blurRadius = blurRadius,
            noiseFactor = 0.03f
        )
    }
}

/**
 * Sleek obsidian frosted glass surface fed by a sibling Modifier.haze(state).
 */
@Composable
fun Modifier.kuroGlassSurface(
    hazeState: HazeState,
    shape: Shape,
    blurRadius: Dp = 24.dp,
    tintAlpha: Float = 0.72f,
    rimTopAlpha: Float = 0.16f,
    rimWidth: Dp = 0.65.dp
): Modifier {
    val style = KuroGlass.darkGlassStyle(blurRadius = blurRadius, tintAlpha = tintAlpha)
    return this
        .clip(shape)
        .hazeChild(state = hazeState, style = style)
        .border(width = rimWidth, brush = KuroGlass.rimBrush(topAlpha = rimTopAlpha), shape = shape)
}

/**
 * Lightweight translucent glass overlay for controls over video frames, sheets, and dialogs.
 * Intentionally soft & airy so video frames stay bright and crisp without heavy shadows.
 */
fun Modifier.kuroFrostedOverlay(
    shape: Shape,
    fillColor: Color = Color(0x47000000),
    rimTopAlpha: Float = 0.16f,
    rimWidth: Dp = 0.6.dp
): Modifier = this
    .clip(shape)
    .background(fillColor)
    .border(width = rimWidth, brush = KuroGlass.rimBrush(topAlpha = rimTopAlpha), shape = shape)
