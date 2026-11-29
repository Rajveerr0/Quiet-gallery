package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.model.MoonStyle
import com.example.ui.theme.GardenTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun rememberIsAppForeground(): Boolean {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isForeground by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isForeground = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return isForeground
}

private data class StarSeed(val x: Float, val y: Float, val radius: Float, val phase: Float)

fun releasedStarPosition(index: Int): Pair<Float, Float> {
    val safeIndex = index.coerceIn(0, 23)
    val sx = 0.16f + (((safeIndex * 53 + 29) % 68) / 100f)
    val sy = 0.07f + (((safeIndex * 41 + 7) % 24) / 100f)
    return sx to sy
}

@Composable
fun MoonBackground(
    modifier: Modifier = Modifier,
    moonStyle: MoonStyle = MoonStyle.CRESCENT,
    lightingIntensity: Float = 0.75f,
    parallaxOffsetX: Float = 0f,
    reduceMotion: Boolean = false,
    moonOffsetYFraction: Float = 0.18f,
    moonScale: Float = 1f,
    extraStarProgress: Float = 0f,
    releasedStarCount: Int = 0
) {
    val colors = GardenTheme.colors
    val isForeground = rememberIsAppForeground()
    val animate = isForeground && !reduceMotion

    val infiniteTransition = rememberInfiniteTransition(label = "moon_sky")
    val driftPhase by if (animate) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 32000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sky_drift"
        )
    } else {
        remember { mutableStateOf(0.8f) }
    }

    val twinklePhase by if (animate) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "star_twinkle"
        )
    } else {
        remember { mutableStateOf(0.4f) }
    }

    val stars = remember {
        List(56) { i ->
            val h1 = ((i * 73 + 19) % 100) / 100f
            val h2 = ((i * 37 + 11) % 58) / 100f
            StarSeed(
                x = h1,
                y = 0.03f + h2,
                radius = 1.0f + (i % 4) * 0.65f,
                phase = i * 0.71f
            )
        }
    }

    val releasedStars = remember(releasedStarCount) {
        List(releasedStarCount.coerceAtMost(24)) { i ->
            val (sx, sy) = releasedStarPosition(i)
            StarSeed(sx, sy, 2.8f + (i % 2) * 1.1f, i * 0.9f)
        }
    }

    val beamPath = remember { Path() }
    val mountainPath = remember { Path() }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Deep Atmospheric Night Sky Gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        colors.skyTop,
                        colors.skyMid,
                        colors.skyHorizon,
                        colors.pondDeep
                    )
                )
            )

            val moonCenter = Offset(
                x = w * 0.72f + parallaxOffsetX * 0.05f,
                y = h * moonOffsetYFraction
            )
            val moonRadius = (w.coerceAtMost(h) * 0.118f) * moonScale
            val glowAlpha = (0.18f + lightingIntensity * 0.18f).coerceIn(0.08f, 0.42f)

            // Multi-stage Atmospheric Corona Scattering
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.accentSecondary.copy(alpha = glowAlpha * 0.95f),
                        colors.accentPrimary.copy(alpha = glowAlpha * 0.50f),
                        colors.pondGlow.copy(alpha = glowAlpha * 0.18f),
                        Color.Transparent
                    ),
                    center = moonCenter,
                    radius = w * 0.72f * moonScale
                ),
                center = moonCenter,
                radius = w * 0.72f * moonScale
            )

            // Volumetric Fanned Crepuscular Moonbeams
            val rayBreath = 0.85f + 0.15f * sin(twinklePhase * 0.7f)
            drawVolumetricMoonbeams(
                beamPath = beamPath,
                moonCenter = moonCenter,
                w = w,
                h = h,
                beamColor = colors.accentSecondary,
                alpha = 0.055f * lightingIntensity * rayBreath
            )

            // Twinkling Starfield with occasional cross-flare bright stars
            stars.forEachIndexed { idx, star ->
                val alpha = (0.20f + 0.65f * (0.5f + 0.5f * sin(twinklePhase + star.phase))) * lightingIntensity
                val sx = star.x * w + parallaxOffsetX * 0.02f
                val sy = star.y * h
                drawCircle(
                    color = colors.textPrimary.copy(alpha = alpha.coerceIn(0.05f, 0.9f)),
                    radius = star.radius,
                    center = Offset(sx, sy)
                )
                if (idx % 9 == 0) {
                    val flare = star.radius * 3.4f
                    drawLine(
                        color = colors.accentSecondary.copy(alpha = alpha * 0.45f),
                        start = Offset(sx - flare, sy),
                        end = Offset(sx + flare, sy),
                        strokeWidth = 1f
                    )
                    drawLine(
                        color = colors.accentSecondary.copy(alpha = alpha * 0.45f),
                        start = Offset(sx, sy - flare),
                        end = Offset(sx, sy + flare),
                        strokeWidth = 1f
                    )
                }
            }

            // Released peace flowers transformed into bright golden-lilac stars
            releasedStars.forEach { star ->
                val pulse = 0.65f + 0.35f * sin(twinklePhase * 1.3f + star.phase)
                val center = Offset(star.x * w + parallaxOffsetX * 0.03f, star.y * h)
                drawCircle(
                    color = colors.accentSecondary.copy(alpha = 0.18f * pulse),
                    radius = star.radius * 4.5f,
                    center = center
                )
                drawCircle(
                    color = colors.glowGold.copy(alpha = 0.45f * pulse),
                    radius = star.radius * 2.2f,
                    center = center
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.92f * pulse),
                    radius = star.radius * 0.9f,
                    center = center
                )
            }

            // Realistic Moon with atmospheric rim & subtle lunar mare shading
            drawRealisticMoon(
                center = moonCenter,
                radius = moonRadius,
                moonStyle = moonStyle,
                skyColor = colors.skyTop,
                moonColor = colors.textPrimary,
                haloColor = colors.accentSecondary,
                lightingIntensity = lightingIntensity
            )

            // High-altitude cirrus clouds (far)
            drawCloudLayer(
                w = w,
                h = h,
                driftPhase = driftPhase,
                parallax = parallaxOffsetX * 0.07f,
                tint = colors.accentSecondary.copy(alpha = 0.075f * lightingIntensity)
            )

            // Three-tier atmospheric mountain silhouettes with moonlit rim light
            drawMountains(
                mountainPath = mountainPath,
                w = w,
                h = h,
                parallax = parallaxOffsetX * 0.14f,
                farColor = colors.hillFar.copy(alpha = 0.78f),
                midColor = colors.pondGlow.copy(alpha = 0.55f),
                nearColor = colors.hillNear.copy(alpha = 0.94f),
                rimColor = colors.accentSecondary.copy(alpha = 0.22f * lightingIntensity)
            )

            // Layered drifting valley mist
            val mistShift = sin(driftPhase * 0.8f) * w * 0.05f
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.accentSecondary.copy(alpha = 0.09f * lightingIntensity),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.32f + mistShift, h * 0.58f),
                    radius = w * 0.48f
                ),
                topLeft = Offset(-w * 0.16f + mistShift, h * 0.48f),
                size = Size(w * 0.96f, h * 0.20f)
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        colors.accentPrimary.copy(alpha = 0.08f * lightingIntensity),
                        Color.Transparent
                    ),
                    startY = h * 0.43f,
                    endY = h * 0.70f
                )
            )
        }
    }
}

private fun DrawScope.drawVolumetricMoonbeams(
    beamPath: Path,
    moonCenter: Offset,
    w: Float,
    h: Float,
    beamColor: Color,
    alpha: Float
) {
    val beams = listOf(
        Triple(-0.07f, 0.04f, 0.05f to 0.32f),
        Triple(-0.01f, 0.09f, 0.30f to 0.58f),
        Triple(0.05f, 0.14f, 0.54f to 0.82f)
    )
    beams.forEach { (topL, topR, bottomSpan) ->
        beamPath.reset()
        beamPath.moveTo(moonCenter.x + w * topL, moonCenter.y + 8f)
        beamPath.lineTo(moonCenter.x + w * topR, moonCenter.y + 8f)
        beamPath.lineTo(w * bottomSpan.second, h * 0.86f)
        beamPath.lineTo(w * bottomSpan.first, h * 0.86f)
        beamPath.close()
        drawPath(
            path = beamPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    beamColor.copy(alpha = alpha),
                    beamColor.copy(alpha = alpha * 0.35f),
                    Color.Transparent
                ),
                startY = moonCenter.y,
                endY = h * 0.86f
            )
        )
    }
}

private fun DrawScope.drawRealisticMoon(
    center: Offset,
    radius: Float,
    moonStyle: MoonStyle,
    skyColor: Color,
    moonColor: Color,
    haloColor: Color,
    lightingIntensity: Float
) {
    // Soft outer corona rings (fast radial + layered glow)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                moonColor.copy(alpha = 0.48f * lightingIntensity),
                haloColor.copy(alpha = 0.18f * lightingIntensity),
                Color.Transparent
            ),
            center = center,
            radius = radius * 2.5f
        ),
        center = center,
        radius = radius * 2.5f
    )

    when (moonStyle) {
        MoonStyle.CRESCENT -> {
            // Subtle earthshine shadow disc so the unlit moon face has atmospheric depth
            drawCircle(
                color = skyColor.copy(alpha = 0.72f),
                radius = radius * 0.98f,
                center = center
            )
            // Illuminated lunar body
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        moonColor,
                        moonColor.copy(alpha = 0.94f),
                        haloColor.copy(alpha = 0.82f)
                    ),
                    center = Offset(center.x + radius * 0.25f, center.y + radius * 0.1f),
                    radius = radius * 1.1f
                ),
                radius = radius,
                center = center
            )
            // Subtle lunar mare texture spots on lit limb
            drawCircle(
                color = haloColor.copy(alpha = 0.16f),
                radius = radius * 0.22f,
                center = Offset(center.x + radius * 0.42f, center.y - radius * 0.14f)
            )
            drawCircle(
                color = haloColor.copy(alpha = 0.12f),
                radius = radius * 0.15f,
                center = Offset(center.x + radius * 0.35f, center.y + radius * 0.32f)
            )
            // Earthshine-tinted crescent cutout shadow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        skyColor,
                        skyColor.copy(alpha = 0.96f),
                        skyColor.copy(alpha = 0.88f)
                    ),
                    center = Offset(center.x - radius * 0.33f, center.y - radius * 0.17f),
                    radius = radius * 0.90f
                ),
                radius = radius * 0.89f,
                center = Offset(center.x - radius * 0.33f, center.y - radius * 0.17f)
            )
            // Faint twilight rim arc around dark limb
            drawCircle(
                color = haloColor.copy(alpha = 0.18f * lightingIntensity),
                radius = radius,
                center = center,
                style = Stroke(width = 1.4f)
            )
        }
        MoonStyle.FULL_HALO -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        moonColor,
                        moonColor.copy(alpha = 0.92f),
                        haloColor.copy(alpha = 0.78f)
                    ),
                    center = Offset(center.x - radius * 0.18f, center.y - radius * 0.18f),
                    radius = radius * 1.15f
                ),
                radius = radius * 0.92f,
                center = center
            )
            // Subtle mare shadows
            drawCircle(
                color = haloColor.copy(alpha = 0.15f),
                radius = radius * 0.26f,
                center = Offset(center.x - radius * 0.22f, center.y - radius * 0.12f)
            )
            drawCircle(
                color = haloColor.copy(alpha = 0.11f),
                radius = radius * 0.19f,
                center = Offset(center.x + radius * 0.24f, center.y + radius * 0.18f)
            )
        }
        MoonStyle.PALE_ECLIPSE -> {
            drawCircle(
                color = haloColor.copy(alpha = 0.45f * lightingIntensity),
                radius = radius * 1.08f,
                center = center
            )
            drawCircle(
                color = skyColor.copy(alpha = 0.94f),
                radius = radius * 0.96f,
                center = center
            )
            drawCircle(
                color = moonColor.copy(alpha = 0.55f * lightingIntensity),
                radius = radius * 0.98f,
                center = center,
                style = Stroke(width = 2.2f)
            )
        }
    }
}

private fun DrawScope.drawCloudLayer(
    w: Float,
    h: Float,
    driftPhase: Float,
    parallax: Float,
    tint: Color
) {
    val shift1 = sin(driftPhase) * w * 0.09f + parallax
    val shift2 = cos(driftPhase * 0.7f) * w * 0.10f + parallax * 0.65f
    drawOval(
        color = tint,
        topLeft = Offset(w * 0.04f + shift1, h * 0.12f),
        size = Size(w * 0.56f, h * 0.065f)
    )
    drawOval(
        color = tint.copy(alpha = tint.alpha * 0.8f),
        topLeft = Offset(w * 0.38f + shift2, h * 0.23f),
        size = Size(w * 0.54f, h * 0.055f)
    )
    drawOval(
        color = tint.copy(alpha = tint.alpha * 0.65f),
        topLeft = Offset(w * 0.18f - shift1 * 0.6f, h * 0.30f),
        size = Size(w * 0.44f, h * 0.045f)
    )
}

private fun DrawScope.drawMountains(
    mountainPath: Path,
    w: Float,
    h: Float,
    parallax: Float,
    farColor: Color,
    midColor: Color,
    nearColor: Color,
    rimColor: Color
) {
    // Far peaks
    mountainPath.reset()
    mountainPath.moveTo(-w * 0.25f, h * 0.70f)
    mountainPath.lineTo(w * 0.08f + parallax * 0.4f, h * 0.44f)
    mountainPath.lineTo(w * 0.34f + parallax * 0.4f, h * 0.54f)
    mountainPath.lineTo(w * 0.60f + parallax * 0.4f, h * 0.41f)
    mountainPath.lineTo(w * 0.88f + parallax * 0.4f, h * 0.51f)
    mountainPath.lineTo(w * 1.25f, h * 0.45f)
    mountainPath.lineTo(w * 1.25f, h * 0.76f)
    mountainPath.lineTo(-w * 0.25f, h * 0.76f)
    mountainPath.close()
    drawPath(mountainPath, color = farColor)

    // Mid forested ridge with subtle lunar rim line
    mountainPath.reset()
    mountainPath.moveTo(-w * 0.25f, h * 0.72f)
    mountainPath.lineTo(w * 0.16f + parallax * 0.7f, h * 0.51f)
    mountainPath.lineTo(w * 0.44f + parallax * 0.7f, h * 0.57f)
    mountainPath.lineTo(w * 0.74f + parallax * 0.7f, h * 0.48f)
    mountainPath.lineTo(w * 1.25f, h * 0.58f)
    mountainPath.lineTo(w * 1.25f, h * 0.80f)
    mountainPath.lineTo(-w * 0.25f, h * 0.80f)
    mountainPath.close()
    drawPath(mountainPath, color = midColor)

    // Near valley ridge
    mountainPath.reset()
    mountainPath.moveTo(-w * 0.25f, h * 0.74f)
    mountainPath.lineTo(w * 0.20f + parallax, h * 0.55f)
    mountainPath.lineTo(w * 0.50f + parallax, h * 0.61f)
    mountainPath.lineTo(w * 0.80f + parallax, h * 0.53f)
    mountainPath.lineTo(w * 1.25f, h * 0.62f)
    mountainPath.lineTo(w * 1.25f, h * 0.84f)
    mountainPath.lineTo(-w * 0.25f, h * 0.84f)
    mountainPath.close()
    drawPath(mountainPath, color = nearColor)

    // Faint moonlit rim highlight along near ridge
    mountainPath.reset()
    mountainPath.moveTo(w * 0.20f + parallax, h * 0.55f)
    mountainPath.lineTo(w * 0.50f + parallax, h * 0.61f)
    mountainPath.lineTo(w * 0.80f + parallax, h * 0.53f)
    drawPath(
        path = mountainPath,
        color = rimColor,
        style = Stroke(width = 2.2f, cap = StrokeCap.Round)
    )
}
