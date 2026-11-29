package com.example.ui.garden

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.LocalFlorist
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.GardenSettings
import com.example.domain.model.GardenDestination
import com.example.ui.SanctuaryCounts
import com.example.ui.components.FireflyParticles
import com.example.ui.components.FloatingPetals
import com.example.ui.components.MoonBackground
import com.example.ui.components.WaterRipple
import com.example.ui.components.rememberIsAppForeground
import com.example.ui.theme.GardenTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class PortalNode(
    val destination: GardenDestination,
    val label: String,
    val badge: String,
    val xFraction: Float,
    val yFraction: Float,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun LivingGardenScreen(
    settings: GardenSettings,
    counts: SanctuaryCounts,
    onNavigateToDestination: (GardenDestination) -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = GardenTheme.colors
    val density = LocalDensity.current
    val isForeground = rememberIsAppForeground()
    var rawPanTarget by remember { mutableFloatStateOf(0f) }
    var selectedPortal by remember { mutableStateOf<PortalNode?>(null) }

    val smoothPan by animateFloatAsState(
        targetValue = rawPanTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "smooth_pan"
    )

    val portals = remember(counts) {
        listOf(
            PortalNode(
                destination = GardenDestination.MEMORY_TREE,
                label = "Memory Tree",
                badge = "${counts.memories} orbs",
                xFraction = 0.22f,
                yFraction = 0.34f,
                icon = Icons.Outlined.Park,
                testTag = "portal_memory_tree"
            ),
            PortalNode(
                destination = GardenDestination.GRATITUDE_GARDEN,
                label = "Gratitude",
                badge = "${counts.gratitude} blooms",
                xFraction = 0.78f,
                yFraction = 0.36f,
                icon = Icons.Outlined.LocalFlorist,
                testTag = "portal_gratitude_garden"
            ),
            PortalNode(
                destination = GardenDestination.LETTER_PAVILION,
                label = "Letter Pavilion",
                badge = "${counts.letters} letters",
                xFraction = 0.23f,
                yFraction = 0.64f,
                icon = Icons.Outlined.EditNote,
                testTag = "portal_letter_pavilion"
            ),
            PortalNode(
                destination = GardenDestination.REFLECTION_POND,
                label = "Reflection Pond",
                badge = "${counts.reflections} notes",
                xFraction = 0.50f,
                yFraction = 0.50f,
                icon = Icons.Outlined.WaterDrop,
                testTag = "portal_reflection_pond"
            ),
            PortalNode(
                destination = GardenDestination.PEACE_GARDEN,
                label = "Garden of Peace",
                badge = "${counts.peaceBlooms + counts.peaceStars} wishes",
                xFraction = 0.77f,
                yFraction = 0.64f,
                icon = Icons.Outlined.NightsStay,
                testTag = "portal_peace_garden"
            )
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "garden_ambient")
    val ambientPhase by if (isForeground && !settings.reduceMotion) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 14000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "garden_sway"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    val waterfallPhase by if (isForeground && !settings.reduceMotion) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "waterfall_flow"
        )
    } else {
        remember { mutableStateOf(0.25f) }
    }

    // Gentle cinematic camera breathing drift when idle
    val idleDriftX = if (settings.reduceMotion || selectedPortal != null) 0f else sin(ambientPhase) * 14f
    val idleDriftY = if (settings.reduceMotion || selectedPortal != null) 0f else cos(ambientPhase * 0.7f) * 6f
    val effectivePan = smoothPan + idleDriftX

    // Cinematic 3-axis camera glide toward selected portal
    val cameraScale by animateFloatAsState(
        targetValue = if (selectedPortal != null) 1.48f else 1.0f,
        animationSpec = tween(
            durationMillis = if (settings.reduceMotion) 180 else 680,
            easing = FastOutSlowInEasing
        ),
        label = "portal_zoom"
    )
    val cameraPitchX by animateFloatAsState(
        targetValue = if (selectedPortal != null) 5.5f else 0f,
        animationSpec = tween(durationMillis = if (settings.reduceMotion) 150 else 640),
        label = "camera_pitch_x"
    )
    val targetYawY = when {
        selectedPortal != null -> (0.5f - selectedPortal!!.xFraction) * 14f
        else -> (-effectivePan / 160f) * 3.8f
    }
    val cameraYawY by animateFloatAsState(
        targetValue = targetYawY,
        animationSpec = tween(durationMillis = if (settings.reduceMotion) 150 else 540),
        label = "camera_yaw_y"
    )

    val focusX = selectedPortal?.xFraction ?: 0.5f
    val focusY = selectedPortal?.yFraction ?: 0.5f
    val scenePath = remember { Path() }
    val fgBranchPath = remember { Path() }

    LaunchedEffect(selectedPortal) {
        val target = selectedPortal ?: return@LaunchedEffect
        delay(if (settings.reduceMotion) 180L else 620L)
        onNavigateToDestination(target.destination)
        selectedPortal = null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dragAmount ->
                    rawPanTarget = (rawPanTarget + dragAmount * 0.48f).coerceIn(-150f, 150f)
                }
            }
    ) {
        // World Camera Container with 3D Perspective
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = cameraScale
                    scaleY = cameraScale
                    rotationX = cameraPitchX
                    rotationY = cameraYawY
                    translationY = idleDriftY
                    cameraDistance = 18f * density.density
                    transformOrigin = TransformOrigin(focusX, focusY)
                }
        ) {
            val widthPx = constraints.maxWidth.toFloat()
            val heightPx = constraints.maxHeight.toFloat()

            // LAYER 1: Deep Sky, Realistic Moon, Volumetric Moonbeams & 3-Tier Mountains
            MoonBackground(
                moonStyle = settings.moonStyle,
                lightingIntensity = settings.lightingIntensity,
                parallaxOffsetX = effectivePan,
                reduceMotion = settings.reduceMotion,
                releasedStarCount = counts.peaceStars
            )

            // LAYER 2: Atmospheric Sanctuary Painting Blend (Mid-Far Depth)
            Image(
                painter = painterResource(id = R.drawable.img_garden_sanctuary_1795965892423),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = 0.28f * settings.lightingIntensity
                        translationX = effectivePan * 0.14f
                    }
            )

            // LAYER 3: 3D Floating Islands, Animated Waterfalls, Stepping Stones & Island Architecture
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val pxShift = effectivePan * 0.24f

                // Distant floating spirit islets in upper valley
                drawFloatingIsland(
                    rockPath = scenePath,
                    center = Offset(w * 0.36f + pxShift * 0.65f, h * 0.29f + sin(ambientPhase * 1.1f) * 4f),
                    width = w * 0.13f,
                    depthHeight = h * 0.05f,
                    topColor = colors.hillFar,
                    rockColor = colors.skyTop,
                    rimColor = colors.accentSecondary.copy(alpha = 0.30f),
                    vineSway = sin(ambientPhase) * 3f
                )
                drawFloatingIsland(
                    rockPath = scenePath,
                    center = Offset(w * 0.64f + pxShift * 0.65f, h * 0.27f + cos(ambientPhase * 0.9f) * 4f),
                    width = w * 0.12f,
                    depthHeight = h * 0.045f,
                    topColor = colors.hillFar,
                    rockColor = colors.skyTop,
                    rimColor = colors.accentSecondary.copy(alpha = 0.30f),
                    vineSway = cos(ambientPhase) * 3f
                )

                // Animated multi-ribbon waterfalls cascading toward the central pond
                drawAnimatedWaterfall(
                    x = w * 0.22f + pxShift,
                    topY = h * 0.39f,
                    height = h * 0.14f,
                    flowPhase = waterfallPhase,
                    waterColor = colors.accentSecondary,
                    mistColor = colors.textPrimary
                )
                drawAnimatedWaterfall(
                    x = w * 0.78f + pxShift,
                    topY = h * 0.41f,
                    height = h * 0.13f,
                    flowPhase = (waterfallPhase + 0.4f) % 1f,
                    waterColor = colors.accentSecondary,
                    mistColor = colors.textPrimary
                )

                // Perspective Stone Stepping Pathway connecting all sanctuaries
                drawSteppingStonePaths(
                    w = w,
                    h = h,
                    pxShift = pxShift,
                    stoneColor = colors.accentSecondary,
                    rimGold = colors.glowGold
                )

                // Sculpted 3D Floating Islands under each Sanctuary Portal
                portals.forEachIndexed { idx, node ->
                    val levitation = if (settings.reduceMotion) 0f else sin(ambientPhase + idx * 1.1f) * 5f
                    val islandCenter = Offset(
                        x = w * node.xFraction + pxShift,
                        y = h * node.yFraction + levitation + 24f
                    )
                    val isSelected = selectedPortal == node
                    val isDimmed = selectedPortal != null && !isSelected
                    val alphaScale = if (isDimmed) 0.38f else 1f
                    val islandW = if (node.destination == GardenDestination.REFLECTION_POND) w * 0.34f else w * 0.27f

                    drawFloatingIsland(
                        rockPath = scenePath,
                        center = islandCenter,
                        width = islandW,
                        depthHeight = h * 0.07f,
                        topColor = colors.hillNear.copy(alpha = 0.94f * alphaScale),
                        rockColor = colors.pondDeep.copy(alpha = 0.96f * alphaScale),
                        rimColor = (if (isSelected) colors.glowGold else colors.accentSecondary)
                            .copy(alpha = (if (isSelected) 0.70f else 0.35f) * alphaScale),
                        vineSway = if (settings.reduceMotion) 0f else sin(ambientPhase + idx) * 5f
                    )

                    // Subtle architectural silhouette anchored to each island
                    drawSanctuarySilhouette(
                        shapePath = scenePath,
                        destination = node.destination,
                        anchor = Offset(islandCenter.x, islandCenter.y - 16f),
                        accent = colors.accentSecondary.copy(alpha = 0.55f * alphaScale),
                        gold = colors.glowGold.copy(alpha = 0.70f * alphaScale),
                        sway = if (settings.reduceMotion) 0f else sin(ambientPhase + idx) * 4f
                    )
                }
            }

            // LAYER 4: Central Glowing Reflective Pond
            val pondWidth = (maxWidth * 0.56f).coerceIn(160.dp, 230.dp)
            val pondHeight = (maxHeight * 0.18f).coerceIn(92.dp, 128.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset { IntOffset((effectivePan * 0.24f).roundToInt(), 0) }
                    .size(width = pondWidth, height = pondHeight)
            ) {
                WaterRipple(
                    waterIntensity = settings.waterIntensity,
                    reduceMotion = settings.reduceMotion,
                    showMoonReflection = true
                )
            }

            // LAYER 5: Five Interactive Sanctuary Portals (Density-Centered & Safe)
            val badgeWidthDp = if (maxWidth < 360.dp) 104.dp else 124.dp
            val halfBadgeW = with(density) { (badgeWidthDp / 2f).roundToPx() }
            val halfBadgeH = with(density) { 46.dp.roundToPx() }
            val minPortalY = with(density) { 96.dp.roundToPx() }
            val maxPortalY = (heightPx.roundToInt() - with(density) { 176.dp.roundToPx() })
                .coerceAtLeast(minPortalY)
            portals.forEachIndexed { index, node ->
                val isSelected = selectedPortal == node
                val isDimmed = selectedPortal != null && !isSelected
                val portalAlpha by animateFloatAsState(
                    targetValue = if (isDimmed) 0.28f else 1f,
                    animationSpec = tween(300),
                    label = "portal_alpha_$index"
                )
                val hoverFloat = if (settings.reduceMotion) 0f else sin(ambientPhase + index * 1.1f) * 5f

                val rawX = (widthPx * node.xFraction + effectivePan * 0.24f).roundToInt() - halfBadgeW
                val maxX = (widthPx.roundToInt() - halfBadgeW * 2).coerceAtLeast(0)
                val xPos = rawX.coerceIn(0, maxX)
                val yPos = ((heightPx * node.yFraction + hoverFloat).roundToInt() - halfBadgeH)
                    .coerceIn(minPortalY, maxPortalY)

                Box(
                    modifier = Modifier
                        .offset { IntOffset(xPos, yPos) }
                        .graphicsLayer { alpha = portalAlpha }
                ) {
                    SanctuaryPortalBadge(
                        node = node,
                        isIlluminated = isSelected,
                        badgeWidth = badgeWidthDp,
                        onClick = {
                            if (selectedPortal == null) {
                                selectedPortal = node
                            }
                        }
                    )
                }
            }

            // LAYER 6: Natural Fireflies & 3D Tumbling Lavender Petals
            FireflyParticles(
                enabled = settings.firefliesEnabled,
                density = settings.particleDensity,
                quality = settings.particleQuality,
                parallaxOffsetX = effectivePan,
                reduceMotion = settings.reduceMotion
            )
            FloatingPetals(
                enabled = settings.fallingPetalsEnabled,
                density = settings.particleDensity,
                quality = settings.particleQuality,
                parallaxOffsetX = effectivePan,
                reduceMotion = settings.reduceMotion
            )

            // LAYER 7: Foreground Animated Leaves, Swaying Framing Branches & Lavender Meadow (0.42x Parallax)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val fgShift = effectivePan * 0.42f
                val breeze = if (settings.reduceMotion) 0f else sin(ambientPhase * 1.3f)

                // Top-left & Top-right swaying framing branches with animated leaves
                drawFramingBranchWithLeaves(
                    branchPath = fgBranchPath,
                    start = Offset(-20f + fgShift * 0.5f, h * 0.14f),
                    end = Offset(w * 0.24f + fgShift * 0.5f + breeze * 10f, h * 0.23f),
                    branchColor = colors.skyTop.copy(alpha = 0.85f),
                    leafColor = colors.hillNear.copy(alpha = 0.90f),
                    highlightColor = colors.accentSecondary.copy(alpha = 0.28f),
                    breeze = breeze
                )
                drawFramingBranchWithLeaves(
                    branchPath = fgBranchPath,
                    start = Offset(w + 20f + fgShift * 0.5f, h * 0.16f),
                    end = Offset(w * 0.78f + fgShift * 0.5f - breeze * 10f, h * 0.25f),
                    branchColor = colors.skyTop.copy(alpha = 0.85f),
                    leafColor = colors.hillNear.copy(alpha = 0.90f),
                    highlightColor = colors.accentSecondary.copy(alpha = 0.28f),
                    breeze = -breeze
                )

                // Foreground bioluminescent lavender meadow stalks swaying in the breeze
                for (i in 0..13) {
                    val fx = w * (0.04f + i * 0.072f) + fgShift
                    val fy = h * (0.79f + (i % 3) * 0.035f)
                    val stalkSway = breeze * (7f + (i % 3) * 3f) + sin(ambientPhase + i * 0.7f) * 4f
                    val top = Offset(fx + stalkSway, fy - 24f - (i % 3) * 6f)

                    drawLine(
                        color = Color(0xFF2D594B).copy(alpha = 0.88f),
                        start = Offset(fx, fy + 28f),
                        end = top,
                        strokeWidth = 3.2f,
                        cap = StrokeCap.Round
                    )
                    // Blossoms cluster
                    val bloomColor = if (i % 3 == 0) colors.glowGold else colors.accentPrimary
                    drawCircle(
                        color = bloomColor.copy(alpha = 0.28f),
                        radius = 11f,
                        center = top
                    )
                    drawCircle(
                        color = bloomColor.copy(alpha = 0.85f),
                        radius = 4.2f,
                        center = top
                    )
                    drawCircle(
                        color = colors.accentSecondary.copy(alpha = 0.72f),
                        radius = 3.0f,
                        center = Offset(top.x - stalkSway * 0.15f, top.y + 7f)
                    )
                }

                // Subtle cinematic bottom vignette so bottom compass remains crisp & legible
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, colors.skyTop.copy(alpha = 0.78f)),
                        startY = h * 0.76f,
                        endY = h
                    )
                )
            }
        }

        // Top Sanctuary Header + Settings Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_title_display),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
            Surface(
                onClick = onOpenSettings,
                shape = CircleShape,
                color = colors.cardSurface,
                border = BorderStroke(0.8.dp, colors.cardBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("open_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = "Sanctuary Settings",
                    tint = colors.glowGold,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Illuminated destination title reveal during zoom transition
        AnimatedVisibility(
            visible = selectedPortal != null,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            selectedPortal?.let { node ->
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.cardSurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, colors.glowGold.copy(alpha = 0.75f))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = node.destination.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = node.destination.subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = colors.accentSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Bottom Sanctuary Compass Bar
        LazyRow(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(portals, key = { it.destination.route }) { node ->
                Surface(
                    onClick = {
                        if (selectedPortal == null) selectedPortal = node
                    },
                    shape = RoundedCornerShape(22.dp),
                    color = colors.cardSurface.copy(alpha = 0.86f),
                    border = BorderStroke(0.75.dp, colors.cardBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("compass_${node.destination.route}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = node.icon,
                            contentDescription = node.destination.title,
                            tint = colors.accentSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = node.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SanctuaryPortalBadge(
    node: PortalNode,
    isIlluminated: Boolean,
    badgeWidth: androidx.compose.ui.unit.Dp = 124.dp,
    onClick: () -> Unit
) {
    val colors = GardenTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(badgeWidth)
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag(node.testTag)
    ) {
        Surface(
            shape = CircleShape,
            color = if (isIlluminated) colors.pondGlow else colors.cardSurface.copy(alpha = 0.88f),
            border = BorderStroke(
                width = if (isIlluminated) 1.8.dp else 0.9.dp,
                color = if (isIlluminated) colors.glowGold else colors.accentPrimary.copy(alpha = 0.72f)
            ),
            shadowElevation = if (isIlluminated) 16.dp else 8.dp,
            modifier = Modifier.size(56.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = node.icon,
                    contentDescription = node.destination.title,
                    tint = if (isIlluminated) colors.glowGold else colors.accentSecondary,
                    modifier = Modifier.size(25.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.cardSurface.copy(alpha = 0.86f),
            border = BorderStroke(0.6.dp, colors.cardBorder)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = node.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = node.badge,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.glowGold.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

private fun DrawScope.drawFloatingIsland(
    rockPath: Path,
    center: Offset,
    width: Float,
    depthHeight: Float,
    topColor: Color,
    rockColor: Color,
    rimColor: Color,
    vineSway: Float
) {
    val halfW = width * 0.5f
    // Tapered rocky floating underside
    rockPath.reset()
    rockPath.moveTo(center.x - halfW * 0.88f, center.y + 4f)
    rockPath.lineTo(center.x - halfW * 0.42f, center.y + depthHeight * 0.78f)
    rockPath.lineTo(center.x, center.y + depthHeight * 1.15f)
    rockPath.lineTo(center.x + halfW * 0.44f, center.y + depthHeight * 0.74f)
    rockPath.lineTo(center.x + halfW * 0.88f, center.y + 4f)
    rockPath.close()
    drawPath(path = rockPath, color = rockColor)

    // Subtle glowing crystalline root veins
    drawLine(
        color = rimColor.copy(alpha = rimColor.alpha * 0.55f),
        start = Offset(center.x - halfW * 0.22f, center.y + 8f),
        end = Offset(center.x - halfW * 0.06f, center.y + depthHeight * 0.92f),
        strokeWidth = 1.6f
    )
    drawLine(
        color = rimColor.copy(alpha = rimColor.alpha * 0.45f),
        start = Offset(center.x + halfW * 0.25f, center.y + 10f),
        end = Offset(center.x + halfW * 0.08f, center.y + depthHeight * 0.85f),
        strokeWidth = 1.4f
    )

    // Hanging swaying moss vines
    for (v in -1..1) {
        val vx = center.x + v * halfW * 0.42f
        val vy = center.y + depthHeight * 0.55f
        drawLine(
            color = topColor.copy(alpha = 0.75f),
            start = Offset(vx, vy - 6f),
            end = Offset(vx + vineSway, vy + depthHeight * 0.45f),
            strokeWidth = 2f,
            cap = StrokeCap.Round
        )
    }

    // Mossy upper terrace ellipse
    drawOval(
        color = topColor,
        topLeft = Offset(center.x - halfW, center.y - 16f),
        size = Size(width, 36f)
    )
    // Moonlit upper rim highlight
    drawOval(
        color = rimColor,
        topLeft = Offset(center.x - halfW, center.y - 16f),
        size = Size(width, 36f),
        style = Stroke(width = 1.6f)
    )
}

private fun DrawScope.drawSanctuarySilhouette(
    shapePath: Path,
    destination: GardenDestination,
    anchor: Offset,
    accent: Color,
    gold: Color,
    sway: Float
) {
    when (destination) {
        GardenDestination.MEMORY_TREE -> {
            drawLine(
                color = accent,
                start = Offset(anchor.x, anchor.y + 6f),
                end = Offset(anchor.x, anchor.y - 26f),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = accent.copy(alpha = accent.alpha * 0.42f),
                radius = 22f,
                center = Offset(anchor.x + sway * 0.3f, anchor.y - 30f)
            )
            drawCircle(color = gold, radius = 2.8f, center = Offset(anchor.x - 10f, anchor.y - 24f))
            drawCircle(color = gold, radius = 2.5f, center = Offset(anchor.x + 11f, anchor.y - 28f))
        }
        GardenDestination.GRATITUDE_GARDEN -> {
            for (i in -1..1) {
                val fx = anchor.x + i * 11f
                drawLine(
                    color = accent,
                    start = Offset(fx, anchor.y + 6f),
                    end = Offset(fx + sway * 0.4f, anchor.y - 12f),
                    strokeWidth = 2f
                )
                drawCircle(color = gold, radius = 3.2f, center = Offset(fx + sway * 0.4f, anchor.y - 12f))
            }
        }
        GardenDestination.LETTER_PAVILION -> {
            // Curved pagoda roof + warm lantern glow
            shapePath.reset()
            shapePath.moveTo(anchor.x - 20f, anchor.y - 14f)
            shapePath.quadraticTo(anchor.x, anchor.y - 28f, anchor.x + 20f, anchor.y - 14f)
            shapePath.close()
            drawPath(shapePath, color = accent)
            drawCircle(color = gold, radius = 4.2f, center = Offset(anchor.x, anchor.y - 8f))
        }
        GardenDestination.REFLECTION_POND -> {
            drawOval(
                color = accent.copy(alpha = accent.alpha * 0.5f),
                topLeft = Offset(anchor.x - 24f, anchor.y - 4f),
                size = Size(48f, 14f),
                style = Stroke(width = 1.8f)
            )
        }
        GardenDestination.PEACE_GARDEN -> {
            // Luminous moon-archway
            shapePath.reset()
            shapePath.moveTo(anchor.x - 14f, anchor.y + 4f)
            shapePath.lineTo(anchor.x - 14f, anchor.y - 16f)
            shapePath.quadraticTo(anchor.x, anchor.y - 28f, anchor.x + 14f, anchor.y - 16f)
            shapePath.lineTo(anchor.x + 14f, anchor.y + 4f)
            drawPath(shapePath, color = gold, style = Stroke(width = 2.4f, cap = StrokeCap.Round))
        }
        else -> Unit
    }
}

private fun DrawScope.drawAnimatedWaterfall(
    x: Float,
    topY: Float,
    height: Float,
    flowPhase: Float,
    waterColor: Color,
    mistColor: Color
) {
    // Soft luminous water stream
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                waterColor.copy(alpha = 0.42f),
                waterColor.copy(alpha = 0.18f),
                Color.Transparent
            ),
            startY = topY,
            endY = topY + height
        ),
        topLeft = Offset(x - 10f, topY),
        size = Size(20f, height)
    )

    // Animated falling water streaks
    for (i in 0..3) {
        val localY = topY + ((flowPhase + i * 0.25f) % 1f) * height * 0.85f
        val sx = x - 6f + i * 4f
        drawLine(
            color = mistColor.copy(alpha = 0.42f),
            start = Offset(sx, localY),
            end = Offset(sx, (localY + 14f).coerceAtMost(topY + height)),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round
        )
    }

    // Rising splash mist at base
    drawOval(
        color = mistColor.copy(alpha = 0.16f),
        topLeft = Offset(x - 18f, topY + height - 10f),
        size = Size(36f, 14f)
    )
}

private fun DrawScope.drawSteppingStonePaths(
    w: Float,
    h: Float,
    pxShift: Float,
    stoneColor: Color,
    rimGold: Color
) {
    val links = listOf(
        Offset(w * 0.22f + pxShift, h * 0.36f) to Offset(w * 0.50f + pxShift, h * 0.50f),
        Offset(w * 0.78f + pxShift, h * 0.38f) to Offset(w * 0.50f + pxShift, h * 0.50f),
        Offset(w * 0.23f + pxShift, h * 0.64f) to Offset(w * 0.50f + pxShift, h * 0.50f),
        Offset(w * 0.77f + pxShift, h * 0.64f) to Offset(w * 0.50f + pxShift, h * 0.50f)
    )

    links.forEach { (start, end) ->
        val steps = 6
        for (s in 1 until steps) {
            val t = s / steps.toFloat()
            val sx = start.x + (end.x - start.x) * t
            val sy = start.y + (end.y - start.y) * t + sin(t * PI).toFloat() * 14f
            // Perspective scaling: lower stones appear slightly larger
            val perspective = 0.75f + (sy / h) * 0.65f
            val stoneW = 16f * perspective
            val stoneH = 8f * perspective
            drawOval(
                color = stoneColor.copy(alpha = 0.22f),
                topLeft = Offset(sx - stoneW * 0.5f, sy - stoneH * 0.5f),
                size = Size(stoneW, stoneH)
            )
            drawOval(
                color = rimGold.copy(alpha = 0.28f),
                topLeft = Offset(sx - stoneW * 0.5f, sy - stoneH * 0.5f),
                size = Size(stoneW, stoneH),
                style = Stroke(width = 1.0f)
            )
        }
    }
}

private fun DrawScope.drawFramingBranchWithLeaves(
    branchPath: Path,
    start: Offset,
    end: Offset,
    branchColor: Color,
    leafColor: Color,
    highlightColor: Color,
    breeze: Float
) {
    val ctrl = Offset((start.x + end.x) * 0.5f, (start.y + end.y) * 0.5f + 16f + breeze * 6f)
    branchPath.reset()
    branchPath.moveTo(start.x, start.y)
    branchPath.quadraticTo(ctrl.x, ctrl.y, end.x, end.y)
    drawPath(
        path = branchPath,
        color = branchColor,
        style = Stroke(width = 8f, cap = StrokeCap.Round)
    )

    for (i in 1..6) {
        val t = i / 6f
        val lx = (1 - t) * (1 - t) * start.x + 2 * (1 - t) * t * ctrl.x + t * t * end.x
        val ly = (1 - t) * (1 - t) * start.y + 2 * (1 - t) * t * ctrl.y + t * t * end.y
        val leafAngle = (if (i % 2 == 0) 28f else -32f) + breeze * 14f
        rotate(degrees = leafAngle, pivot = Offset(lx, ly)) {
            drawOval(
                color = leafColor,
                topLeft = Offset(lx - 5f, ly),
                size = Size(10f, 20f)
            )
            drawOval(
                color = highlightColor,
                topLeft = Offset(lx - 5f, ly),
                size = Size(10f, 20f),
                style = Stroke(width = 0.9f)
            )
        }
    }
}
