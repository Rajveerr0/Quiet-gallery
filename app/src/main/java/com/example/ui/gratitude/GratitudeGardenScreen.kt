package com.example.ui.gratitude

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.database.GratitudeFlowerEntity
import com.example.data.preferences.GardenSettings
import com.example.domain.model.GratitudeCategory
import com.example.domain.model.GratitudeSpecies
import com.example.ui.components.FireflyParticles
import com.example.ui.components.FloatingPetals
import com.example.ui.components.GardenTopBar
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlowingFlower
import com.example.ui.components.MoonBackground
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import com.example.ui.components.flowerLifecycleStageLabel
import com.example.ui.theme.GardenTheme
import kotlin.math.roundToInt

private val gratitudeColorPalette = listOf(
    0xFFA995C9L to "Lavender",
    0xFFD3C2E8L to "Lilac",
    0xFFF4F0EAL to "Moonlight",
    0xFFE8D69CL to "Firefly Gold",
    0xFF8FB8A8L to "Silver Sage",
    0xFF8AB4E8L to "Bluebell"
)

@Composable
fun GratitudeGardenScreen(
    settings: GardenSettings,
    flowers: List<GratitudeFlowerEntity>,
    newlyPlantedId: Long?,
    onPlantFlower: (note: String, species: GratitudeSpecies, colorHex: Long, category: GratitudeCategory, customPosX: Float?, customPosY: Float?) -> Unit,
    onUpdateFlower: (GratitudeFlowerEntity) -> Unit,
    onDeleteFlower: (Long) -> Unit,
    onReturnToGarden: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = GardenTheme.colors
    var selectedFlower by remember { mutableStateOf<GratitudeFlowerEntity?>(null) }
    var editingFlower by remember { mutableStateOf<GratitudeFlowerEntity?>(null) }
    var showPlantSheet by remember { mutableStateOf(false) }
    var pendingPlantSpot by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var replayFlowerId by remember { mutableStateOf<Long?>(null) }
    var replayVersion by remember { mutableIntStateOf(0) }
    var activeStageLabel by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = selectedFlower != null) {
        selectedFlower = null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        MoonBackground(
            moonStyle = settings.moonStyle,
            lightingIntensity = settings.lightingIntensity,
            reduceMotion = settings.reduceMotion,
            moonOffsetYFraction = 0.16f
        )

        // Garden Clearing Ground Glow (becomes richer as more flowers bloom)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val richness = (0.28f + (flowers.size * 0.05f)).coerceAtMost(0.75f)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.hillNear.copy(alpha = 0.95f),
                        colors.accentPrimary.copy(alpha = 0.14f * richness),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.72f),
                    radius = w * 0.72f
                ),
                topLeft = Offset(-w * 0.1f, h * 0.42f),
                size = androidx.compose.ui.geometry.Size(w * 1.2f, h * 0.65f)
            )
        }

        // Planted Botanical Flowers (plus Tap-to-Plant Meadow Selection)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(selectedFlower, showPlantSheet) {
                    detectTapGestures { tapOffset ->
                        if (selectedFlower == null && !showPlantSheet && size.width > 0 && size.height > 0) {
                            val yFrac = tapOffset.y / size.height.toFloat()
                            if (yFrac in 0.40f..0.76f) {
                                val xFrac = (tapOffset.x / size.width.toFloat()).coerceIn(0.12f, 0.88f)
                                val clampedY = yFrac.coerceIn(0.44f, 0.74f)
                                pendingPlantSpot = xFrac to clampedY
                                editingFlower = null
                                showPlantSheet = true
                            }
                        }
                    }
                }
        ) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()
            val flowerDensity = LocalDensity.current
            val halfFlowerPx = with(flowerDensity) { 42.dp.roundToPx() }
            val stemOffsetPx = with(flowerDensity) { 76.dp.roundToPx() }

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

            flowers.forEachIndexed { idx, flower ->
                val isNewlyPlanted = flower.id == newlyPlantedId
                val flowerReplayVersion = if (flower.id == replayFlowerId) replayVersion else 0
                val isNew = isNewlyPlanted || flowerReplayVersion > 0
                val animProgress = remember(flower.id) {
                    Animatable(if (isNew) 0f else 1f)
                }
                LaunchedEffect(flower.id, isNewlyPlanted, flowerReplayVersion) {
                    if (isNewlyPlanted || flowerReplayVersion > 0) {
                        animProgress.snapTo(0f)
                        activeStageLabel = flowerLifecycleStageLabel(0f)
                        animProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = if (settings.reduceMotion) 350 else 2800,
                                easing = LinearEasing
                            )
                        ) {
                            activeStageLabel = flowerLifecycleStageLabel(value)
                        }
                        activeStageLabel = null
                        if (replayFlowerId == flower.id) replayFlowerId = null
                    } else if (animProgress.value < 1f) {
                        animProgress.snapTo(1f)
                    }
                }

                val petalCount = when (flower.species) {
                    GratitudeSpecies.MOON_LOTUS.name -> 8
                    GratitudeSpecies.STAR_LILY.name -> 5
                    GratitudeSpecies.SILVER_FERN.name -> 7
                    else -> 6
                }

                val xPos = ((wPx * flower.posX).roundToInt() - halfFlowerPx)
                    .coerceIn(0, (wPx.roundToInt() - halfFlowerPx * 2).coerceAtLeast(0))
                val yPos = ((hPx * flower.posY).roundToInt() - stemOffsetPx).coerceAtLeast(0)

                Box(
                    modifier = Modifier
                        .offset { IntOffset(xPos, yPos) }
                        .clickable { selectedFlower = flower }
                        .minimumInteractiveComponentSize()
                        .testTag("gratitude_flower_${flower.id}")
                ) {
                    GlowingFlower(
                        petalColor = Color(flower.colorHex),
                        size = 84.dp,
                        growthProgress = animProgress.value,
                        petalCount = petalCount,
                        isHighlighted = selectedFlower?.id == flower.id,
                        reduceMotion = settings.reduceMotion,
                        swayOffset = idx * 0.7f
                    )
                }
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

        GardenTopBar(
            title = stringResource(R.string.dest_gratitude_garden),
            quote = stringResource(R.string.quote_gratitude),
            onReturnToGarden = onReturnToGarden,
            onOpenSettings = onOpenSettings,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        if (flowers.isEmpty() && selectedFlower == null) {
            GlassPanel(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 28.dp)
                    .widthIn(max = 440.dp)
            ) {
                Text(
                    text = "“${stringResource(R.string.quote_gratitude)}”",
                    style = MaterialTheme.typography.titleLarge.copy(fontStyle = FontStyle.Italic),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Plant a glowing flower for each kindness or lesson you want to honor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Selected Gratitude Flower Note Overlay
        selectedFlower?.let { flower ->
            val categoryLabel = GratitudeCategory.entries
                .firstOrNull { it.name == flower.category }?.displayName ?: flower.category
            val speciesLabel = GratitudeSpecies.entries
                .firstOrNull { it.name == flower.species }?.displayName ?: flower.species

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f))
                    .clickable { selectedFlower = null },
                contentAlignment = Alignment.Center
            ) {
                GlassPanel(
                    borderColor = Color(flower.colorHex).copy(alpha = 0.75f),
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 460.dp)
                        .clickable(enabled = false) {}
                        .testTag("gratitude_note_panel")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$categoryLabel • $speciesLabel",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(flower.colorHex)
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
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = flower.note,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                replayFlowerId = flower.id
                                replayVersion += 1
                                selectedFlower = null
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            border = BorderStroke(0.8.dp, colors.cardBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("replay_gratitude_bloom_button")
                        ) {
                            Icon(
                                Icons.Outlined.Refresh,
                                contentDescription = "Replay Bloom",
                                tint = colors.accentSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onDeleteFlower(flower.id)
                                    selectedFlower = null
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("delete_gratitude_button")
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Delete", color = MaterialTheme.colorScheme.error)
                            }
                            Button(
                                onClick = {
                                    editingFlower = flower
                                    selectedFlower = null
                                    showPlantSheet = true
                                },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accentPrimary,
                                    contentColor = colors.skyTop
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("edit_gratitude_button")
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit")
                            }
                        }
                    }
                }
            }
        }

        // Lifecycle Stage Pill during active planting or replay
        AnimatedVisibility(
            visible = (newlyPlantedId != null || replayFlowerId != null) && activeStageLabel != null,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(320)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 20.dp, bottom = 24.dp)
        ) {
            activeStageLabel?.let { label ->
                Surface(
                    shape = CircleShape,
                    color = colors.cardSurface.copy(alpha = 0.88f),
                    border = BorderStroke(0.8.dp, colors.glowGold.copy(alpha = 0.65f)),
                    modifier = Modifier.testTag("gratitude_lifecycle_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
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

        // Plant a Gratitude Flower FAB
        ExtendedFloatingActionButton(
            onClick = {
                pendingPlantSpot = null
                editingFlower = null
                showPlantSheet = true
            },
            containerColor = colors.accentPrimary,
            contentColor = colors.skyTop,
            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
            text = { Text("Plant Gratitude") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(20.dp)
                .minimumInteractiveComponentSize()
                .testTag("plant_gratitude_button")
        )
    }

    if (showPlantSheet) {
        PlantGratitudeSheet(
            initial = editingFlower,
            onConfirm = { note, species, colorHex, category ->
                val existing = editingFlower
                if (existing == null) {
                    onPlantFlower(note, species, colorHex, category, pendingPlantSpot?.first, pendingPlantSpot?.second)
                } else {
                    onUpdateFlower(
                        existing.copy(
                            note = note,
                            species = species.name,
                            colorHex = colorHex,
                            category = category.name
                        )
                    )
                }
                pendingPlantSpot = null
                showPlantSheet = false
                editingFlower = null
            },
            onDismiss = {
                pendingPlantSpot = null
                showPlantSheet = false
                editingFlower = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PlantGratitudeSheet(
    initial: GratitudeFlowerEntity?,
    onConfirm: (note: String, species: GratitudeSpecies, colorHex: Long, category: GratitudeCategory) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = GardenTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var note by remember(initial) { mutableStateOf(initial?.note.orEmpty()) }
    var species by remember(initial) {
        mutableStateOf(
            GratitudeSpecies.entries.firstOrNull { it.name == initial?.species }
                ?: GratitudeSpecies.LAVENDER_SPRIG
        )
    }
    var colorHex by remember(initial) { mutableLongStateOf(initial?.colorHex ?: 0xFFA995C9L) }
    var category by remember(initial) {
        mutableStateOf(
            GratitudeCategory.entries.firstOrNull { it.name == initial?.category }
                ?: GratitudeCategory.FRIENDSHIP
        )
    }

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
                text = if (initial == null) "Plant a Gratitude Flower" else "Edit Gratitude Note",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("What are you grateful for?") },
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
                    .testTag("gratitude_note_input")
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text("Category", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GratitudeCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.pondGlow,
                            selectedLabelColor = colors.glowGold,
                            labelColor = colors.textSecondary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text("Flower species", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GratitudeSpecies.entries.forEach { sp ->
                    FilterChip(
                        selected = species == sp,
                        onClick = { species = sp },
                        label = { Text(sp.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.pondGlow,
                            selectedLabelColor = colors.accentSecondary,
                            labelColor = colors.textSecondary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text("Bloom color", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                gratitudeColorPalette.forEach { (hex, label) ->
                    val isSelected = colorHex == hex
                    Surface(
                        onClick = { colorHex = hex },
                        shape = CircleShape,
                        color = Color(hex),
                        border = BorderStroke(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) colors.textPrimary else colors.cardBorder
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("gratitude_color_$label")
                    ) {}
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = { onConfirm(note, species, colorHex, category) },
                enabled = note.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentPrimary,
                    contentColor = colors.skyTop
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_plant_gratitude_button")
            ) {
                Text(if (initial == null) "Plant Seed" else "Save Changes")
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
