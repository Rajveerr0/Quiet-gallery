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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import com.example.domain.model.ParticleQuality
import com.example.ui.theme.GardenTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class PetalSeed(
    val startX: Float,
    val startY: Float,
    val speed: Float,
    val swayAmp: Float,
    val size: Float,
    val phase: Float,
    val depthLayer: Float
)

@Composable
fun FloatingPetals(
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
        (18f * density * quality.multiplier).roundToInt().coerceIn(5, 34)
    }

    val petals = remember(count) {
        List(count) { i ->
            val depth = if (i % 3 == 0) 1.25f else 0.78f
            PetalSeed(
                startX = ((i * 59 + 13) % 98) / 100f,
                startY = ((i * 31 + 7) % 100) / 100f,
                speed = (0.60f + (i % 4) * 0.22f) * depth,
                swayAmp = 0.032f + (i % 3) * 0.018f,
                size = (6.8f + (i % 4) * 2.2f) * depth,
                phase = i * 1.15f,
                depthLayer = depth
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "petals")
    val progress by if (animate) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 19000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "petal_fall"
        )
    } else {
        remember { mutableStateOf(0.25f) }
    }

    val petalPath = remember { Path() }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        petals.forEachIndexed { idx, p ->
            val yFrac = (p.startY + progress * p.speed) % 1.12f - 0.06f
            val sway = sin((progress * 2f * PI * p.speed + p.phase).toDouble()).toFloat()
            val xFrac = (p.startX + sway * p.swayAmp + progress * 0.11f) % 1.06f

            val cx = xFrac * w + parallaxOffsetX * (0.28f * p.depthLayer)
            val cy = yFrac * h
            val center = Offset(cx, cy)

            val angle = sway * 48f + p.phase * 28f
            // 3D tumbling foreshortening along local petal axis
            val tumbleScale = (0.38f + 0.62f * abs(cos((progress * 3f * PI + p.phase).toDouble()))).toFloat()
            val alpha = (0.32f + 0.36f * (1f - yFrac.coerceIn(0f, 1f))) * (if (p.depthLayer > 1f) 0.9f else 0.65f)
            val baseColor = if (idx % 2 == 0) colors.accentSecondary else colors.accentPrimary

            rotate(degrees = angle, pivot = center) {
                scale(scaleX = tumbleScale, scaleY = 1f, pivot = center) {
                    petalPath.reset()
                    petalPath.moveTo(cx, cy - p.size)
                    petalPath.cubicTo(
                        cx + p.size * 0.95f, cy - p.size * 0.3f,
                        cx + p.size * 0.85f, cy + p.size * 0.65f,
                        cx, cy + p.size
                    )
                    petalPath.cubicTo(
                        cx - p.size * 0.72f, cy + p.size * 0.55f,
                        cx - p.size * 0.78f, cy - p.size * 0.35f,
                        cx, cy - p.size
                    )
                    petalPath.close()
                    drawPath(
                        path = petalPath,
                        color = baseColor.copy(alpha = alpha.coerceIn(0.14f, 0.78f))
                    )
                    // Subtle luminous center vein highlight
                    drawLine(
                        color = colors.textPrimary.copy(alpha = alpha * 0.38f),
                        start = Offset(cx, cy - p.size * 0.6f),
                        end = Offset(cx, cy + p.size * 0.55f),
                        strokeWidth = 1f
                    )
                }
            }
        }
    }
}
