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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.GardenTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WaterRipple(
    modifier: Modifier = Modifier,
    waterIntensity: Float = 0.7f,
    reduceMotion: Boolean = false,
    showMoonReflection: Boolean = true
) {
    val colors = GardenTheme.colors
    val isForeground = rememberIsAppForeground()
    val animate = isForeground && !reduceMotion

    val transition = rememberInfiniteTransition(label = "water_ripple")
    val wavePhase by if (animate) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ripple_phase"
        )
    } else {
        remember { mutableStateOf(0.35f) }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.5f, h * 0.5f)

        // Deep pond basin reflection gradient
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    colors.pondGlow.copy(alpha = 0.84f),
                    colors.pondDeep.copy(alpha = 0.96f),
                    colors.skyTop.copy(alpha = 0.40f),
                    Color.Transparent
                ),
                center = center,
                radius = w * 0.54f
            ),
            topLeft = Offset(0f, 0f),
            size = Size(w, h)
        )

        // Subtle luminous shoreline rim
        drawOval(
            color = colors.accentSecondary.copy(alpha = 0.16f * waterIntensity),
            topLeft = Offset(w * 0.04f, h * 0.06f),
            size = Size(w * 0.92f, h * 0.88f),
            style = Stroke(width = 1.8f)
        )

        // Shimmering broken moonlight reflection column
        if (showMoonReflection) {
            for (i in 0 until 10) {
                val frac = i / 10f
                val sway = sin((wavePhase * 2f * PI + i * 0.85f)).toFloat() * (9f * waterIntensity)
                val breathW = 1f + 0.14f * cos((wavePhase * 2f * PI + i * 1.1f)).toFloat()
                val barW = w * (0.24f - frac * 0.13f) * breathW
                val y = h * (0.18f + frac * 0.62f)
                val alpha = ((0.22f - frac * 0.14f) * waterIntensity).coerceIn(0.03f, 0.28f)
                drawOval(
                    color = colors.textPrimary.copy(alpha = alpha),
                    topLeft = Offset(center.x - barW / 2f + sway, y),
                    size = Size(barW, 4.2f)
                )
            }

            // Tiny reflected star/firefly glints across water surface
            for (j in 0 until 5) {
                val glintPhase = (wavePhase + j * 0.21f) % 1f
                val gx = w * (0.24f + j * 0.13f)
                val gy = h * (0.34f + ((j * 3) % 4) * 0.11f)
                val gAlpha = sin(glintPhase * PI).toFloat() * 0.38f * waterIntensity
                drawCircle(
                    color = colors.glowGold.copy(alpha = gAlpha),
                    radius = 2.4f,
                    center = Offset(gx, gy)
                )
            }
        }

        // Expanding concentric ripples (paired crest + soft shadow ring)
        val rippleCount = 4
        for (i in 0 until rippleCount) {
            val localProg = (wavePhase + i / rippleCount.toFloat()) % 1f
            val rx = w * (0.10f + localProg * 0.37f)
            val ry = h * (0.10f + localProg * 0.35f)
            val alpha = (1f - localProg) * 0.32f * waterIntensity
            drawOval(
                color = colors.accentSecondary.copy(alpha = alpha),
                topLeft = Offset(center.x - rx, center.y - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 1.6f)
            )
            drawOval(
                color = colors.glowGold.copy(alpha = alpha * 0.45f),
                topLeft = Offset(center.x - rx * 0.96f, center.y - ry * 0.96f),
                size = Size(rx * 1.92f, ry * 1.92f),
                style = Stroke(width = 0.8f)
            )
        }
    }
}
