package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.domain.model.ParticleQuality
import com.example.ui.theme.GardenTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private data class FireflySeed(
    val baseX: Float,
    val baseY: Float,
    val freqX: Float,
    val freqY: Float,
    val ampX: Float,
    val ampY: Float,
    val phase: Float,
    val pulseSpeed: Float,
    val size: Float,
    val depthLayer: Float
)

@Composable
fun FireflyParticles(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    density: Float = 0.7f,
    quality: ParticleQuality = ParticleQuality.BALANCED,
    parallaxOffsetX: Float = 0f,
    reduceMotion: Boolean = false
) {
    if (!enabled) return
    val colors = GardenTheme.colors
    val isForeground = rememberIsAppForeground()
    val animate = isForeground && !reduceMotion

    val count = remember(density, quality) {
        (26f * density * quality.multiplier).roundToInt().coerceIn(8, 44)
    }

    val seeds = remember(count) {
        List(count) { i ->
            val depth = 0.65f + (i % 4) * 0.14f
            FireflySeed(
                baseX = ((i * 67 + 17) % 92 + 4) / 100f,
                baseY = ((i * 43 + 21) % 68 + 20) / 100f,
                freqX = 1f + (i % 3) * 0.5f,
                freqY = 1f + ((i + 1) % 4) * 0.35f,
                ampX = 0.032f + (i % 3) * 0.015f,
                ampY = 0.025f + ((i + 2) % 3) * 0.014f,
                phase = i * 0.93f,
                pulseSpeed = 1.6f + (i % 3) * 0.6f,
                size = (2.8f + (i % 4) * 0.95f) * depth,
                depthLayer = depth
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "fireflies")
    val timePhase by if (animate) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "firefly_phase"
        )
    } else {
        remember { mutableStateOf(0.5f) }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        seeds.forEach { f ->
            // Organic Lissajous wander + subtle secondary drift
            val dx = f.ampX * (sin(timePhase * f.freqX + f.phase) + 0.42f * cos(timePhase * f.freqX * 1.65f + f.phase * 0.7f))
            val dy = f.ampY * (cos(timePhase * f.freqY + f.phase * 1.2f) + 0.38f * sin(timePhase * f.freqY * 1.4f + f.phase))
            val x = (f.baseX + dx) * w + parallaxOffsetX * (0.18f * f.depthLayer)
            val y = (f.baseY + dy) * h

            // Natural non-linear firefly glow pulse (bright burst + soft dim pause)
            val wave = 0.5f + 0.5f * sin(timePhase * f.pulseSpeed + f.phase)
            val glow = 0.14f + 0.86f * wave.pow(2.2f)

            val center = Offset(x, y)

            // Trailing motion echo for lively flight feel
            val prevX = x - cos(timePhase * f.freqX + f.phase) * 5.5f * f.depthLayer
            val prevY = y + sin(timePhase * f.freqY + f.phase * 1.2f) * 4.5f * f.depthLayer
            drawCircle(
                color = colors.glowGold.copy(alpha = 0.12f * glow),
                radius = f.size * 2.0f,
                center = Offset(prevX, prevY)
            )

            // Layered concentric glow (GPU-friendly replacement for per-particle Shader allocation)
            drawCircle(
                color = colors.glowGold.copy(alpha = 0.10f * glow),
                radius = f.size * 5.2f,
                center = center
            )
            drawCircle(
                color = colors.glowGold.copy(alpha = 0.24f * glow),
                radius = f.size * 2.8f,
                center = center
            )
            drawCircle(
                color = colors.glowGold.copy(alpha = 0.82f * glow),
                radius = f.size * 0.95f,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.92f * glow),
                radius = f.size * 0.42f,
                center = center
            )
        }
    }
}
