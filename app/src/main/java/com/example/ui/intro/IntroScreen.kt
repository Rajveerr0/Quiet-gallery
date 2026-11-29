package com.example.ui.intro

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.GardenSettings
import com.example.ui.components.FireflyParticles
import com.example.ui.components.FloatingPetals
import com.example.ui.components.MoonBackground
import com.example.ui.components.WaterRipple
import com.example.ui.components.rememberIsAppForeground
import com.example.ui.theme.GardenTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun IntroScreen(
    settings: GardenSettings,
    onEnterGarden: () -> Unit
) {
    val colors = GardenTheme.colors
    val density = LocalDensity.current.density
    val isForeground = rememberIsAppForeground()
    var isEntering by remember { mutableStateOf(false) }

    val gateOpenProgress by animateFloatAsState(
        targetValue = if (isEntering) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (settings.reduceMotion) 300 else 1500,
            easing = FastOutSlowInEasing
        ),
        label = "gate_open"
    )

    val cameraZoom by animateFloatAsState(
        targetValue = if (isEntering) 1.55f else 1.0f,
        animationSpec = tween(
            durationMillis = if (settings.reduceMotion) 300 else 1600,
            easing = FastOutSlowInEasing
        ),
        label = "intro_camera_zoom"
    )

    val sceneFadeAlpha by animateFloatAsState(
        targetValue = if (isEntering) 0f else 1f,
        animationSpec = tween(
            durationMillis = if (settings.reduceMotion) 250 else 1500,
            delayMillis = if (settings.reduceMotion) 0 else 450
        ),
        label = "intro_scene_fade"
    )

    LaunchedEffect(isEntering) {
        if (isEntering) {
            delay(if (settings.reduceMotion) 320L else 1550L)
            onEnterGarden()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "intro_sway")
    val branchSway by if (isForeground && !settings.reduceMotion) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "branch_sway"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    val scenePath = remember { Path() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = sceneFadeAlpha.coerceIn(0.08f, 1f) }
    ) {
        val isCompactHeight = maxHeight < 620.dp
        val isCompactWidth = maxWidth < 360.dp
        val gateHeight = (maxHeight * 0.21f).coerceIn(96.dp, 140.dp)
        val gateTopPadding = if (isCompactHeight) 24.dp else 60.dp

        // Camera zoom layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = cameraZoom
                    scaleY = cameraZoom
                    transformOrigin = TransformOrigin(0.5f, 0.54f)
                }
        ) {
            MoonBackground(
                moonStyle = settings.moonStyle,
                lightingIntensity = settings.lightingIntensity,
                reduceMotion = settings.reduceMotion,
                moonOffsetYFraction = 0.17f,
                moonScale = 1.22f
            )

            // Distant waterfall & swaying willow silhouette + pond reflection
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Distant waterfall shimmer
                val wfX = w * 0.22f
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            colors.accentSecondary.copy(alpha = 0.26f),
                            colors.accentPrimary.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        startY = h * 0.48f,
                        endY = h * 0.67f
                    ),
                    topLeft = Offset(wfX, h * 0.48f),
                    size = Size(w * 0.032f, h * 0.19f)
                )

                // Softly moving framing tree branches
                val sway = sin(branchSway) * 14f
                scenePath.reset()
                scenePath.moveTo(0f, h * 0.18f)
                scenePath.quadraticTo(w * 0.18f + sway, h * 0.24f, w * 0.28f + sway, h * 0.34f)
                scenePath.moveTo(0f, h * 0.26f)
                scenePath.quadraticTo(w * 0.12f + sway * 0.7f, h * 0.31f, w * 0.22f + sway * 0.8f, h * 0.42f)
                drawPath(
                    path = scenePath,
                    color = colors.hillNear,
                    style = Stroke(width = 7f, cap = StrokeCap.Round)
                )

                scenePath.reset()
                scenePath.moveTo(w, h * 0.21f)
                scenePath.quadraticTo(w * 0.84f - sway, h * 0.26f, w * 0.75f - sway, h * 0.36f)
                drawPath(
                    path = scenePath,
                    color = colors.hillNear,
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )

                // Garden stone archway frame around the gate
                val archLeft = w * 0.33f
                val archRight = w * 0.67f
                val archTop = h * 0.39f
                val archBottom = h * 0.69f
                scenePath.reset()
                scenePath.moveTo(archLeft, archBottom)
                scenePath.lineTo(archLeft, h * 0.50f)
                scenePath.quadraticTo(w * 0.5f, archTop - h * 0.05f, archRight, h * 0.50f)
                scenePath.lineTo(archRight, archBottom)
                // Luminous portal glow inside arch
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colors.glowGold.copy(alpha = 0.28f + gateOpenProgress * 0.25f),
                            colors.accentPrimary.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, h * 0.55f),
                        radius = w * 0.30f
                    ),
                    topLeft = Offset(w * 0.22f, h * 0.35f),
                    size = Size(w * 0.56f, h * 0.40f)
                )
                drawPath(
                    path = scenePath,
                    color = colors.accentSecondary.copy(alpha = 0.55f),
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )

                // Stone path leading to the gate
                scenePath.reset()
                scenePath.moveTo(w * 0.42f, archBottom)
                scenePath.lineTo(w * 0.58f, archBottom)
                scenePath.quadraticTo(w * 0.64f, h * 0.84f, w * 0.72f, h)
                scenePath.lineTo(w * 0.28f, h)
                scenePath.quadraticTo(w * 0.36f, h * 0.84f, w * 0.42f, archBottom)
                scenePath.close()
                drawPath(
                    path = scenePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            colors.pondGlow.copy(alpha = 0.5f),
                            colors.hillFar.copy(alpha = 0.9f)
                        ),
                        startY = archBottom,
                        endY = h
                    )
                )
            }

            // Gentle pond reflection below the archway
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isCompactHeight) 104.dp else 140.dp)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (isCompactHeight) 12.dp else 18.dp)
            ) {
                WaterRipple(
                    waterIntensity = settings.waterIntensity,
                    reduceMotion = settings.reduceMotion,
                    showMoonReflection = true
                )
            }

            // 3D Perspective Wrought-Iron Garden Gate Doors
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = gateTopPadding, bottom = if (isCompactHeight) 150.dp else 120.dp),
                contentAlignment = Alignment.Center
            ) {
                GateDoors(
                    openProgress = gateOpenProgress,
                    density = density,
                    accentColor = colors.accentSecondary,
                    goldColor = colors.glowGold,
                    gateHeight = gateHeight
                )
            }

            FireflyParticles(
                enabled = settings.firefliesEnabled,
                density = settings.particleDensity,
                quality = settings.particleQuality,
                reduceMotion = settings.reduceMotion
            )
            FloatingPetals(
                enabled = settings.fallingPetalsEnabled,
                density = settings.particleDensity,
                quality = settings.particleQuality,
                reduceMotion = settings.reduceMotion
            )
        }

        // Skip Intro top right
        AnimatedVisibility(
            visible = !isEntering,
            exit = fadeOut(tween(300)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            TextButton(
                onClick = onEnterGarden,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("skip_intro_button")
            ) {
                Text(
                    text = stringResource(R.string.skip_intro),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
            }
        }

        // Title & Enter the Garden CTA
        AnimatedVisibility(
            visible = !isEntering,
            exit = fadeOut(tween(420)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    horizontal = if (isCompactWidth) 18.dp else 24.dp,
                    vertical = if (isCompactHeight) 20.dp else 36.dp
                )
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.widthIn(max = 520.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_title_display),
                    style = if (isCompactWidth || isCompactHeight) {
                        MaterialTheme.typography.displayMedium
                    } else {
                        MaterialTheme.typography.displayLarge
                    },
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(if (isCompactHeight) 6.dp else 10.dp))
                Text(
                    text = "“${stringResource(R.string.app_tagline)}”",
                    style = (if (isCompactWidth) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
                        .copy(fontStyle = FontStyle.Italic),
                    color = colors.accentSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(if (isCompactHeight) 16.dp else 26.dp))
                Button(
                    onClick = { isEntering = true },
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.cardSurface.copy(alpha = 0.88f),
                        contentColor = colors.textPrimary
                    ),
                    border = BorderStroke(1.dp, colors.glowGold.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(if (isCompactHeight) 50.dp else 54.dp)
                        .testTag("enter_garden_button")
                ) {
                    Text(
                        text = stringResource(R.string.enter_garden),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GateDoors(
    openProgress: Float,
    density: Float,
    accentColor: Color,
    goldColor: Color,
    gateHeight: androidx.compose.ui.unit.Dp = 140.dp
) {
    Box(
        modifier = Modifier
            .fillMaxWidth(0.32f)
            .height(gateHeight)
    ) {
        // Left Gate Leaf
        Canvas(
            modifier = Modifier
                .fillMaxWidth(0.5f)
                .height(gateHeight)
                .align(Alignment.CenterStart)
                .graphicsLayer {
                    rotationY = -openProgress * 78f
                    transformOrigin = TransformOrigin(0f, 0.5f)
                    cameraDistance = 14f * density
                    alpha = 1f - openProgress * 0.45f
                }
        ) {
            drawRect(
                color = accentColor.copy(alpha = 0.45f),
                style = Stroke(width = 3f)
            )
            for (i in 1..3) {
                val x = size.width * (i / 4f)
                drawLine(
                    color = accentColor.copy(alpha = 0.35f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 2f
                )
            }
            drawCircle(
                color = goldColor.copy(alpha = 0.75f),
                radius = 4f,
                center = Offset(size.width * 0.82f, size.height * 0.52f)
            )
        }

        // Right Gate Leaf
        Canvas(
            modifier = Modifier
                .fillMaxWidth(0.5f)
                .height(gateHeight)
                .align(Alignment.CenterEnd)
                .graphicsLayer {
                    rotationY = openProgress * 78f
                    transformOrigin = TransformOrigin(1f, 0.5f)
                    cameraDistance = 14f * density
                    alpha = 1f - openProgress * 0.45f
                }
        ) {
            drawRect(
                color = accentColor.copy(alpha = 0.45f),
                style = Stroke(width = 3f)
            )
            for (i in 1..3) {
                val x = size.width * (i / 4f)
                drawLine(
                    color = accentColor.copy(alpha = 0.35f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 2f
                )
            }
            drawCircle(
                color = goldColor.copy(alpha = 0.75f),
                radius = 4f,
                center = Offset(size.width * 0.18f, size.height * 0.52f)
            )
        }
    }
}
