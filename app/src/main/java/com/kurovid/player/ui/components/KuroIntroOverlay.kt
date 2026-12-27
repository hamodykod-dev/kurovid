package com.kurovid.player.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.kurovid.player.R
import com.kurovid.player.ui.theme.LocalKuroAccent
import com.kurovid.player.ui.theme.LocalKuroAccentEnd
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Cinema-grade KUROVID cold-launch intro reveal (~1.05s total):
 * - Expanding ambient obsidian-crimson radial halo
 * - Frameless metallic K-play emblem springs in with elastic precision
 * - Liquid-chrome diagonal light shimmer sweeps across the emblem
 * - Wordmark slides cleanly beneath and the whole splash melts smoothly into Home
 */
@Composable
fun KuroIntroOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalKuroAccent.current
    val accentEnd = LocalKuroAccentEnd.current

    val logoScale = remember { Animatable(0.62f) }
    val logoAlpha = remember { Animatable(0f) }
    val shimmer = remember { Animatable(-0.6f) }
    val wordAlpha = remember { Animatable(0f) }
    val wordOffsetY = remember { Animatable(26f) }
    val haloScale = remember { Animatable(0.35f) }
    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // Phase 1: Emblem pops in + ambient halo expands
        launch {
            logoAlpha.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch {
            haloScale.animateTo(1.25f, tween(680, easing = FastOutSlowInEasing))
        }
        // Phase 2: Liquid chrome shimmer sweep + wordmark slide up
        delay(180L)
        launch {
            shimmer.animateTo(1.8f, tween(520, easing = FastOutSlowInEasing))
        }
        launch {
            wordAlpha.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
        }
        launch {
            wordOffsetY.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium))
        }
        // Phase 3: Crisp dissolve into live 2x2 video grid
        delay(560L)
        launch {
            exitScale.animateTo(1.09f, tween(280, easing = FastOutSlowInEasing))
        }
        exitAlpha.animateTo(0f, tween(280, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = exitAlpha.value
                scaleX = exitScale.value
                scaleY = exitScale.value
            }
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        // Subtle expanding radial ambient glow
        Box(
            modifier = Modifier
                .size(280.dp)
                .graphicsLayer {
                    scaleX = haloScale.value
                    scaleY = haloScale.value
                    alpha = (1f - (haloScale.value - 0.35f) * 0.45f).coerceIn(0f, 0.55f)
                }
                .background(
                    Brush.radialGradient(
                        0f to accent.copy(alpha = 0.35f),
                        0.45f to Color(0x28FFFFFF),
                        1f to Color.Transparent
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Frameless metallic K-play emblem with diagonal specular shimmer sweep
            Box(
                modifier = Modifier
                    .size(106.dp)
                    .graphicsLayer {
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                        alpha = logoAlpha.value
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        val sweepX = size.width * shimmer.value
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.62f),
                                    Color.Transparent
                                ),
                                start = Offset(sweepX - 80f, 0f),
                                end = Offset(sweepX + 80f, size.height)
                            ),
                            blendMode = BlendMode.SrcAtop
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.kurovid_emblem),
                    contentDescription = "KUROVID",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(96.dp)
                )
            }

            Spacer(Modifier.height(18.dp))

            // Wordmark slide-up reveal
            Image(
                painter = painterResource(id = R.drawable.kurovid_wordmark),
                contentDescription = "KUROVID",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(26.dp)
                    .graphicsLayer {
                        alpha = wordAlpha.value
                        translationY = wordOffsetY.value
                    }
            )

            Spacer(Modifier.height(14.dp))

            // Thin glowing gradient light bar
            Box(
                modifier = Modifier
                    .width(92.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .graphicsLayer {
                        alpha = wordAlpha.value * 0.85f
                        scaleX = wordAlpha.value
                    }
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, accent, accentEnd, Color.Transparent)))
            )
        }
    }
}
