package com.example.ui.peacegarden

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.database.PeaceFlowerEntity
import com.example.data.preferences.GardenSettings
import com.example.domain.model.PeaceFlowerVariety
import com.example.ui.components.FireflyParticles
import com.example.ui.components.FloatingPetals
import com.example.ui.components.GardenTopBar
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlowingFlower
import com.example.ui.components.MoonBackground
import com.example.ui.components.WaterRipple
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import com.example.ui.components.flowerLifecycleStageLabel
import com.example.ui.components.releasedStarPosition
import com.example.ui.theme.GardenTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun PeaceGardenScreen(
    settings: GardenSettings,
    peaceFlowers: List<PeaceFlowerEntity>,
    newlyPlantedId: Long?,
    floatingFlowerId: Long?,
    onPlantFlower: (PeaceFlowerVariety, String, Float?, Float?) -> Unit,
    onLetItFloat: (PeaceFlowerEntity) -> Unit,
    onDeleteFlower: (Long) -> Unit,
    onReturnToGarden: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = GardenTheme.colors
    var selectedFlower by remember { mutableStateOf<PeaceFlowerEntity?>(null) }
    var showPlantSheet by remember { mutableStateOf(false) }
    var showStarArchive by remember { mutableStateOf(false) }
    var confirmDeleteTarget by remember { mutableStateOf<PeaceFlowerEntity?>(null) }
    var pendingPlantSpot by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var replayFlowerId by remember { mutableStateOf<Long?>(null) }
    var replayVersion by remember { mutableIntStateOf(0) }
    var activeStageLabel by remember { mutableStateOf<String?>(null) }
    var activeFloatProgress by remember { mutableStateOf(0f) }

    val bloomingFlowers = remember(peaceFlowers) { peaceFlowers.filter { !it.isFloatingStar } }
    val starredFlowers = remember(peaceFlowers) { peaceFlowers.filter { it.isFloatingStar } }
    val riverPath = remember { Path() }

    BackHandler(enabled = selectedFlower != null) {
        selectedFlower = null
    }

    // Camera gently moves backward and lifts slightly during "Let It Float"
    val cameraPullBackScale by animateFloatAsState(
        targetValue = if (floatingFlowerId != null) 0.92f else 1.0f,
        animationSpec = tween(
            durationMillis = if (settings.reduceMotion) 300 else 3200,
            easing = FastOutSlowInEasing
        ),
        label = "peace_camera_pullback"
    )
    val cameraLiftY by animateFloatAsState(
        targetValue = if (floatingFlowerId != null) 28f else 0f,
        animationSpec = tween(
            durationMillis = if (settings.reduceMotion) 300 else 3200,
            easing = FastOutSlowInEasing
        ),
        label = "peace_camera_lift"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Panoramic World Container with gentle pullback camera
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(selectedFlower, floatingFlowerId, showPlantSheet) {
                    detectTapGestures { tapOffset ->
                        if (selectedFlower == null && floatingFlowerId == null && !showPlantSheet && size.width > 0 && size.height > 0) {
                            val yFrac = tapOffset.y / size.height.toFloat()
                            if (yFrac in 0.44f..0.76f) {
                                val xFrac = (tapOffset.x / size.width.toFloat()).coerceIn(0.14f, 0.86f)
                                val clampedY = yFrac.coerceIn(0.50f, 0.74f)
                                pendingPlantSpot = xFrac to clampedY
                                showPlantSheet = true
                            }
                        }
                    }
                }
                .graphicsLayer {
                    scaleX = cameraPullBackScale
                    scaleY = cameraPullBackScale
                    translationY = cameraLiftY
                    transformOrigin = TransformOrigin(0.5f, 0.22f)
                }
        ) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()

            MoonBackground(
                moonStyle = settings.moonStyle,
                lightingIntensity = settings.lightingIntensity,
                reduceMotion = settings.reduceMotion,
                moonOffsetYFraction = 0.16f,
                moonScale = 1.18f,
                releasedStarCount = starredFlowers.size
            )

            // Dreamlike Sanctuary Backdrop
            Image(
                painter = painterResource(id = R.drawable.img_garden_sanctuary_1795965892423),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 0.34f * settings.lightingIntensity }
            )

            // Floating Islands, Reflective River, Waterfalls & Bioluminescent Flora
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Floating sanctuary islands in the distance
                drawOval(
                    color = colors.hillNear.copy(alpha = 0.82f),
                    topLeft = Offset(w * 0.08f, h * 0.36f),
                    size = Size(w * 0.26f, h * 0.055f)
                )
                drawOval(
                    color = colors.hillNear.copy(alpha = 0.78f),
                    topLeft = Offset(w * 0.68f, h * 0.33f),
                    size = Size(w * 0.24f, h * 0.05f)
                )

                // Small waterfalls cascading from floating islands
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            colors.accentSecondary.copy(alpha = 0.42f),
                            colors.accentPrimary.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        startY = h * 0.39f,
                        endY = h * 0.54f
                    ),
                    topLeft = Offset(w * 0.19f, h * 0.39f),
                    size = Size(16f, h * 0.15f)
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            colors.accentSecondary.copy(alpha = 0.36f),
                            Color.Transparent
                        ),
                        startY = h * 0.36f,
                        endY = h * 0.51f
                    ),
                    topLeft = Offset(w * 0.78f, h * 0.36f),
                    size = Size(14f, h * 0.15f)
                )

                // Winding reflective river
                riverPath.reset()
                riverPath.moveTo(w * 0.28f, h * 0.52f)
                riverPath.quadraticTo(w * 0.62f, h * 0.58f, w * 0.42f, h * 0.68f)
                riverPath.quadraticTo(w * 0.20f, h * 0.78f, w * 0.60f, h * 0.96f)
                riverPath.lineTo(w * 0.84f, h * 0.96f)
                riverPath.quadraticTo(w * 0.42f, h * 0.78f, w * 0.64f, h * 0.68f)
                riverPath.quadraticTo(w * 0.80f, h * 0.58f, w * 0.36f, h * 0.52f)
                riverPath.close()
                drawPath(
                    path = riverPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            colors.pondGlow.copy(alpha = 0.55f),
                            colors.pondDeep.copy(alpha = 0.88f)
                        ),
                        startY = h * 0.50f,
                        endY = h
                    )
                )

                // Bioluminescent foreground meadow glow
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colors.accentPrimary.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, h * 0.76f),
                        radius = w * 0.55f
                    ),
                    topLeft = Offset(0f, h * 0.55f),
                    size = Size(w, h * 0.45f)
                )
            }

            // Reflective River Surface Shimmer
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = 65.dp)
                    .size(width = 240.dp, height = 110.dp)
            ) {
                WaterRipple(
                    waterIntensity = settings.waterIntensity,
                    reduceMotion = settings.reduceMotion,
                    showMoonReflection = true
                )
            }

            // Pending Tap-to-Plant Target Ring on the Meadow
            pendingPlantSpot?.let { (tx, ty) ->
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * tx
                    val cy = size.height * ty
                    drawOval(
                        color = colors.glowGold.copy(alpha = 0.28f),
                        topLeft = Offset(cx - 32f, cy - 12f),
                        size = Size(64f, 24f)
                    )
                    drawOval(
                        color = colors.glowGold.copy(alpha = 0.80f),
                        topLeft = Offset(cx - 32f, cy - 12f),
                        size = Size(64f, 24f),
                        style = Stroke(width = 2f)
                    )
                }
            }

            // Blooming Flowers & Any Flower Currently Floating Toward the Night Sky
            val peaceDensity = LocalDensity.current
            val halfPeaceW = with(peaceDensity) { 43.dp.roundToPx() }
            val stemPeaceH = with(peaceDensity) { 77.dp.roundToPx() }
            val bloomHeadOffset = with(peaceDensity) { 33.dp.roundToPx() }
            val (targetStarXFrac, targetStarYFrac) = remember(starredFlowers.size) {
                releasedStarPosition(starredFlowers.size)
            }

            bloomingFlowers.forEachIndexed { idx, flower ->
                val variety = PeaceFlowerVariety.entries
                    .firstOrNull { it.name == flower.variety } ?: PeaceFlowerVariety.LAVENDER_FLOWER
                val isNewlyPlanted = flower.id == newlyPlantedId
                val flowerReplayVersion = if (flower.id == replayFlowerId) replayVersion else 0
                val isNew = isNewlyPlanted || flowerReplayVersion > 0
                val isFloating = flower.id == floatingFlowerId

                val growthAnim = remember(flower.id) {
                    Animatable(if (isNew) 0f else 1f)
                }
                LaunchedEffect(flower.id, isNewlyPlanted, flowerReplayVersion) {
                    if (isNewlyPlanted || flowerReplayVersion > 0) {
                        growthAnim.snapTo(0f)
                        activeStageLabel = flowerLifecycleStageLabel(0f)
                        growthAnim.animateTo(
                            1f,
                            tween(
                                durationMillis = if (settings.reduceMotion) 350 else 2800,
                                easing = LinearEasing
                            )
                        ) {
                            activeStageLabel = flowerLifecycleStageLabel(value)
                        }
                        activeStageLabel = null
                        if (replayFlowerId == flower.id) replayFlowerId = null
                    } else if (growthAnim.value < 1f) {
                        growthAnim.snapTo(1f)
                    }
                }

                val floatProgress = remember(flower.id, isFloating) { Animatable(0f) }
                LaunchedEffect(isFloating) {
                    if (isFloating) {
                        floatProgress.snapTo(0f)
                        activeFloatProgress = 0f
                        floatProgress.animateTo(
                            1f,
                            tween(
                                durationMillis = if (settings.reduceMotion) 550 else 3600,
                                easing = FastOutSlowInEasing
                            )
                        ) {
                            activeFloatProgress = value
                        }
                    }
                }

                val fp = floatProgress.value

                val startX = wPx * flower.posX
                val startY = hPx * flower.posY
                val starX = wPx * targetStarXFrac
                val starY = hPx * targetStarYFrac

                // Gentle curved arc ascent into the night sky
                val arcDir = if (flower.posX < 0.5f) 1f else -1f
                val arcSwingX = sin(fp * PI).toFloat() * wPx * 0.065f * arcDir
                val interpX = startX + (starX - startX) * fp + arcSwingX
                val interpY = startY + (starY - startY) * fp
                val verticalAnchorOffset = ((1f - fp) * stemPeaceH + fp * bloomHeadOffset).roundToInt()

                val curX = (interpX.roundToInt() - halfPeaceW)
                    .coerceIn(0, (wPx.roundToInt() - halfPeaceW * 2).coerceAtLeast(0))
                val curY = (interpY.roundToInt() - verticalAnchorOffset).coerceAtLeast(0)
                val flowerScale = if (isFloating) (1f - fp * 0.28f).coerceAtLeast(0.72f) else 1f

                Box(
                    modifier = Modifier
                        .offset { IntOffset(curX, curY) }
                        .graphicsLayer {
                            scaleX = flowerScale
                            scaleY = flowerScale
                        }
                        .clickable(enabled = floatingFlowerId == null) { selectedFlower = flower }
                        .minimumInteractiveComponentSize()
                        .testTag("peace_flower_${flower.id}")
                ) {
                    GlowingFlower(
                        petalColor = Color(variety.defaultHex),
                        size = 86.dp,
                        growthProgress = growthAnim.value,
                        releaseProgress = fp,
                        petalCount = if (variety == PeaceFlowerVariety.BLUEBELL) 5 else 6,
                        isHighlighted = isFloating || selectedFlower?.id == flower.id,
                        reduceMotion = settings.reduceMotion,
                        swayOffset = idx * 0.6f
                    )
                }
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

        GardenTopBar(
            title = stringResource(R.string.dest_peace_garden),
            quote = stringResource(R.string.quote_peace_garden),
            onReturnToGarden = onReturnToGarden,
            onOpenSettings = onOpenSettings,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        if (bloomingFlowers.isEmpty() && floatingFlowerId == null && selectedFlower == null) {
            GlassPanel(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 28.dp)
                    .widthIn(max = 440.dp)
            ) {
                Text(
                    text = "“${stringResource(R.string.quote_peace_garden)}”",
                    style = MaterialTheme.typography.titleLarge.copy(fontStyle = FontStyle.Italic),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Plant a wish in the midnight meadow, or gently release one into the sky.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Lifecycle Stage Pill or Let It Float Poetic Caption
        val statusText = when {
            floatingFlowerId != null -> if (activeFloatProgress < 0.65f) {
                "Rising softly into the night sky…"
            } else {
                "Transforming into a glowing star…"
            }
            newlyPlantedId != null || replayFlowerId != null -> activeStageLabel
            else -> null
        }
        AnimatedVisibility(
            visible = statusText != null,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(320)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp)
        ) {
            statusText?.let { label ->
                Surface(
                    shape = CircleShape,
                    color = colors.cardSurface.copy(alpha = 0.88f),
                    border = BorderStroke(0.8.dp, colors.glowGold.copy(alpha = 0.65f)),
                    modifier = Modifier.testTag("flower_lifecycle_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = colors.glowGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }

        // Bottom Controls: Starred Wishes Archive + Plant a Flower FAB
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { showStarArchive = true },
                shape = CircleShape,
                color = colors.cardSurface.copy(alpha = 0.90f),
                border = BorderStroke(0.8.dp, colors.cardBorder),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(end = 8.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("starred_wishes_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.StarOutline,
                        contentDescription = "Starred Releases",
                        tint = colors.glowGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Sky Stars (${starredFlowers.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }

            ExtendedFloatingActionButton(
                onClick = {
                    pendingPlantSpot = null
                    showPlantSheet = true
                },
                containerColor = colors.accentPrimary,
                contentColor = colors.skyTop,
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = {
                    Text(
                        text = stringResource(R.string.action_plant_flower),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("plant_peace_flower_button")
            )
        }

        // Selected Peace Flower Detail + "Let It Float" Action
        selectedFlower?.let { flower ->
            val variety = PeaceFlowerVariety.entries
                .firstOrNull { it.name == flower.variety } ?: PeaceFlowerVariety.LAVENDER_FLOWER

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable { selectedFlower = null },
                contentAlignment = Alignment.Center
            ) {
                GlassPanel(
                    borderColor = Color(variety.defaultHex).copy(alpha = 0.78f),
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 460.dp)
                        .clickable(enabled = false) {}
                        .testTag("peace_flower_panel")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = variety.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color(variety.defaultHex)
                        )
                        IconButton(
                            onClick = { selectedFlower = null },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close", tint = colors.textSecondary)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = flower.message.ifBlank { "A quiet wish held in stillness." },
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Releasing this flower transforms it into a star while safely keeping your note in Sky Stars.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    confirmDeleteTarget = flower
                                    selectedFlower = null
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("delete_peace_flower_button")
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    replayFlowerId = flower.id
                                    replayVersion += 1
                                    selectedFlower = null
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                border = BorderStroke(0.8.dp, colors.cardBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("replay_peace_bloom_button")
                            ) {
                                Icon(
                                    Icons.Outlined.Refresh,
                                    contentDescription = "Replay Bloom",
                                    tint = colors.accentSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val target = flower
                                selectedFlower = null
                                onLetItFloat(target)
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.glowGold,
                                contentColor = colors.skyTop
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("let_it_float_button")
                        ) {
                            Icon(Icons.Outlined.NorthEast, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_let_it_float))
                        }
                    }
                }
            }
        }
    }

    if (showPlantSheet) {
        PlantPeaceFlowerSheet(
            defaultVariety = settings.preferredFlowerVariety,
            onConfirm = { variety, message ->
                onPlantFlower(variety, message, pendingPlantSpot?.first, pendingPlantSpot?.second)
                pendingPlantSpot = null
                showPlantSheet = false
            },
            onDismiss = {
                pendingPlantSpot = null
                showPlantSheet = false
            }
        )
    }

    if (showStarArchive) {
        StarredWishesSheet(
            starredFlowers = starredFlowers,
            onRequestDelete = { flower -> confirmDeleteTarget = flower },
            onDismiss = { showStarArchive = false }
        )
    }

    confirmDeleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeleteTarget = null },
            title = { Text("Remove this private note?") },
            text = { Text("This will permanently remove the note from your local garden.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteFlower(target.id)
                        confirmDeleteTarget = null
                    }
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteTarget = null }) { Text("Keep") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PlantPeaceFlowerSheet(
    defaultVariety: PeaceFlowerVariety,
    onConfirm: (PeaceFlowerVariety, String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = GardenTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedVariety by remember(defaultVariety) { mutableStateOf(defaultVariety) }
    var message by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.skyMid,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Plant a Peace Flower",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))

            Text("Flower variety", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PeaceFlowerVariety.entries.forEach { variety ->
                    FilterChip(
                        selected = selectedVariety == variety,
                        onClick = { selectedVariety = variety },
                        label = { Text(variety.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.pondGlow,
                            selectedLabelColor = Color(variety.defaultHex),
                            labelColor = colors.textSecondary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text("Private wish or thought (optional)") },
                placeholder = { Text("A gentle hope, blessing, or release...") },
                minLines = 3,
                maxLines = 5,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentPrimary,
                    unfocusedBorderColor = colors.cardBorder,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("peace_message_input")
            )

            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = { onConfirm(selectedVariety, message) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentPrimary,
                    contentColor = colors.skyTop
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_plant_peace_button")
            ) {
                Text("Plant in the Meadow")
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StarredWishesSheet(
    starredFlowers: List<PeaceFlowerEntity>,
    onRequestDelete: (PeaceFlowerEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = GardenTheme.colors
    val dateFmt = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.skyMid,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = colors.glowGold)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Sky Stars — Released Notes",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Symbolic release sends the bloom to the stars while preserving your private words here.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (starredFlowers.isEmpty()) {
                Text(
                    text = "No flowers have been released into the night sky yet.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = colors.textSecondary,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.heightIn(min = 160.dp, max = 320.dp)
                ) {
                    items(starredFlowers, key = { it.id }) { item ->
                        val variety = PeaceFlowerVariety.entries
                            .firstOrNull { it.name == item.variety }?.displayName ?: item.variety
                        GlassPanel(contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = variety,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.glowGold
                                )
                                IconButton(
                                    onClick = { onRequestDelete(item) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete note",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = item.message.ifBlank { "Released silently to the moon." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                            item.releasedAt?.let { rel ->
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Released ${dateFmt.format(Date(rel))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
