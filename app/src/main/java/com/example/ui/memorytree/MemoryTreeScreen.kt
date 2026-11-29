package com.example.ui.memorytree

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.database.MemoryEntity
import com.example.data.preferences.GardenSettings
import com.example.domain.model.MemoryOrbTheme
import com.example.ui.components.FireflyParticles
import com.example.ui.components.FloatingPetals
import com.example.ui.components.GardenTopBar
import com.example.ui.components.GlassPanel
import com.example.ui.components.MoonBackground
import com.example.ui.components.rememberIsAppForeground
import com.example.ui.theme.GardenTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt

@Composable
fun MemoryTreeScreen(
    settings: GardenSettings,
    memories: List<MemoryEntity>,
    onSaveMemory: (id: Long, title: String, description: String, dateMillis: Long, theme: MemoryOrbTheme) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onReturnToGarden: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = GardenTheme.colors
    val density = LocalDensity.current
    val isForeground = rememberIsAppForeground()
    var selectedMemoryId by remember { mutableStateOf<Long?>(null) }
    var editingMemory by remember { mutableStateOf<MemoryEntity?>(null) }
    var showCreateEditor by remember { mutableStateOf(false) }
    var showBrowseSheet by remember { mutableStateOf(false) }

    val selectedIndex = remember(memories, selectedMemoryId) {
        if (selectedMemoryId == null) -1 else memories.indexOfFirst { it.id == selectedMemoryId }
    }
    val selectedMemory = if (selectedIndex >= 0) memories[selectedIndex] else null
    val visibleOrbs = remember(memories) { memories.take(ancientTreeBranches.size) }

    BackHandler(enabled = selectedMemory != null) {
        selectedMemoryId = null
    }

    // Determine branch focal target so camera gently zooms toward the selected orb
    val focusBranchSpec = if (selectedIndex >= 0) {
        ancientTreeBranches[selectedIndex % ancientTreeBranches.size]
    } else {
        null
    }
    val focusOriginX by animateFloatAsState(
        targetValue = focusBranchSpec?.endX?.coerceIn(0.22f, 0.78f) ?: 0.5f,
        animationSpec = tween(durationMillis = if (settings.reduceMotion) 120 else 520, easing = FastOutSlowInEasing),
        label = "camera_focus_x"
    )
    val focusOriginY by animateFloatAsState(
        targetValue = focusBranchSpec?.endY?.coerceIn(0.22f, 0.62f) ?: 0.42f,
        animationSpec = tween(durationMillis = if (settings.reduceMotion) 120 else 520, easing = FastOutSlowInEasing),
        label = "camera_focus_y"
    )
    val zoomScale by animateFloatAsState(
        targetValue = if (selectedMemory != null) 1.24f else 1.0f,
        animationSpec = tween(
            durationMillis = if (settings.reduceMotion) 150 else 560,
            easing = FastOutSlowInEasing
        ),
        label = "memory_tree_zoom"
    )
    val cameraTiltY by animateFloatAsState(
        targetValue = if (selectedMemory != null && focusBranchSpec != null) (0.5f - focusBranchSpec.endX) * 8f else 0f,
        animationSpec = tween(durationMillis = if (settings.reduceMotion) 150 else 520),
        label = "memory_tree_tilt"
    )
    val backdropBlur by animateDpAsState(
        targetValue = if (selectedMemory != null) 8.dp else 0.dp,
        animationSpec = tween(durationMillis = if (settings.reduceMotion) 140 else 420),
        label = "memory_tree_blur"
    )

    val transition = rememberInfiniteTransition(label = "tree_atmosphere")
    val swayPhase by if (isForeground && !settings.reduceMotion) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "branch_sway_phase"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    val leafDriftProgress by if (isForeground && !settings.reduceMotion) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 17000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "tree_leaf_drift"
        )
    } else {
        remember { mutableStateOf(0.25f) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Enchanted Tree World Container with Gentle Camera Zoom & Smooth Backdrop Blur
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdropBlur > 0.dp) Modifier.blur(backdropBlur) else Modifier)
                .graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    rotationY = cameraTiltY
                    cameraDistance = 18f * density.density
                    transformOrigin = TransformOrigin(focusOriginX, focusOriginY)
                }
        ) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()

            MoonBackground(
                moonStyle = settings.moonStyle,
                lightingIntensity = settings.lightingIntensity,
                reduceMotion = settings.reduceMotion,
                moonOffsetYFraction = 0.14f
            )

            // Ancient Fantasy Tree with Animated Branches, Glowing Sap Veins & Floating Leaves
            AncientTreeCanvas(
                swayPhase = swayPhase,
                leafDriftProgress = leafDriftProgress,
                lightingIntensity = settings.lightingIntensity,
                reduceMotion = settings.reduceMotion
            )

            // Hanging Unique Light Orbs Synchronized with Swaying Branch Tips
            val halfOrbW = with(density) { 58.dp.roundToPx() }
            val topOrbAnchorOffset = with(density) { 2.dp.roundToPx() }
            visibleOrbs.forEachIndexed { index, memory ->
                val anchor = computeAnimatedBranchAnchor(
                    branchIndex = index,
                    widthPx = wPx,
                    heightPx = hPx,
                    swayPhase = swayPhase,
                    reduceMotion = settings.reduceMotion
                )
                val xPx = (anchor.x.roundToInt() - halfOrbW)
                    .coerceIn(0, (wPx.roundToInt() - halfOrbW * 2).coerceAtLeast(0))
                val yPx = (anchor.y.roundToInt() - topOrbAnchorOffset).coerceAtLeast(0)

                UniqueMemoryOrb(
                    memory = memory,
                    swayPhase = swayPhase,
                    isSelected = selectedMemory?.id == memory.id,
                    reduceMotion = settings.reduceMotion,
                    onClick = { selectedMemoryId = memory.id },
                    modifier = Modifier.offset { IntOffset(xPx, yPx) }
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

        // Top Bar
        GardenTopBar(
            title = stringResource(R.string.dest_memory_tree),
            onReturnToGarden = onReturnToGarden,
            onOpenSettings = onOpenSettings,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Empty State Quote when no memories exist yet
        if (memories.isEmpty() && selectedMemory == null) {
            GlassPanel(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, bottom = 96.dp)
                    .widthIn(max = 460.dp)
            ) {
                Text(
                    text = "“${stringResource(R.string.quote_memory_tree)}”",
                    style = MaterialTheme.typography.titleLarge.copy(fontStyle = FontStyle.Italic),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Hang your first quiet keepsake upon a glowing branch.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Bottom Controls: Browse List + Add Memory FAB
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { showBrowseSheet = true },
                shape = CircleShape,
                color = colors.cardSurface.copy(alpha = 0.90f),
                border = BorderStroke(0.8.dp, colors.cardBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("browse_memories_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.FormatListBulleted,
                        contentDescription = "Browse memories",
                        tint = colors.accentSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Browse (${memories.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary
                    )
                }
            }

            ExtendedFloatingActionButton(
                onClick = {
                    editingMemory = null
                    showCreateEditor = true
                },
                containerColor = colors.accentPrimary,
                contentColor = colors.skyTop,
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("Add Memory") },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("add_memory_button")
            )
        }

        // Smooth Dimmed Backdrop & Illuminated Memory Reveal Panel
        AnimatedVisibility(
            visible = selectedMemory != null,
            enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.88f) + slideInVertically(initialOffsetY = { it / 10 }),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.92f) + slideOutVertically(targetOffsetY = { it / 12 }),
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.44f))
                .clickable { selectedMemoryId = null }
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                selectedMemory?.let { memory ->
                    MemoryRevealPanel(
                        memory = memory,
                        branchNumber = (selectedIndex % ancientTreeBranches.size) + 1,
                        hasMultipleMemories = memories.size > 1,
                        swayPhase = swayPhase,
                        reduceMotion = settings.reduceMotion,
                        onPreviousMemory = {
                            if (memories.isNotEmpty()) {
                                val prevIdx = if (selectedIndex <= 0) memories.lastIndex else selectedIndex - 1
                                selectedMemoryId = memories[prevIdx].id
                            }
                        },
                        onNextMemory = {
                            if (memories.isNotEmpty()) {
                                val nextIdx = (selectedIndex + 1) % memories.size
                                selectedMemoryId = memories[nextIdx].id
                            }
                        },
                        onEdit = {
                            editingMemory = memory
                            selectedMemoryId = null
                            showCreateEditor = true
                        },
                        onDelete = {
                            onDeleteMemory(memory.id)
                            selectedMemoryId = null
                        },
                        onClose = { selectedMemoryId = null }
                    )
                }
            }
        }
    }

    if (showCreateEditor) {
        MemoryEditorDialog(
            initial = editingMemory,
            onSave = { title, desc, dateMillis, theme ->
                onSaveMemory(editingMemory?.id ?: 0L, title, desc, dateMillis, theme)
                showCreateEditor = false
                editingMemory = null
            },
            onDismiss = {
                showCreateEditor = false
                editingMemory = null
            }
        )
    }

    if (showBrowseSheet) {
        BrowseMemoriesSheet(
            memories = memories,
            swayPhase = swayPhase,
            reduceMotion = settings.reduceMotion,
            onSelect = { mem ->
                showBrowseSheet = false
                selectedMemoryId = mem.id
            },
            onDismiss = { showBrowseSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MemoryEditorDialog(
    initial: MemoryEntity?,
    onSave: (title: String, description: String, dateMillis: Long, theme: MemoryOrbTheme) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = GardenTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember(initial) { mutableStateOf(initial?.description.orEmpty()) }
    var dateMillis by remember(initial) { mutableLongStateOf(initial?.dateMillis ?: System.currentTimeMillis()) }
    var orbTheme by remember(initial) {
        mutableStateOf(
            MemoryOrbTheme.entries.firstOrNull { it.name == initial?.orbTheme }
                ?: MemoryOrbTheme.LIGHT_ORB
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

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
                text = if (initial == null) "Hang a New Memory" else "Edit Memory",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Memory title") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentPrimary,
                    unfocusedBorderColor = colors.cardBorder,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("memory_title_input")
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("What do you want to remember?") },
                minLines = 3,
                maxLines = 6,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentPrimary,
                    unfocusedBorderColor = colors.cardBorder,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("memory_description_input")
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = { showDatePicker = true },
                border = BorderStroke(0.8.dp, colors.cardBorder),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Date: ${dateFmt.format(Date(dateMillis))}", color = colors.textPrimary)
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Keepsake form",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MemoryOrbTheme.entries.forEach { option ->
                    FilterChip(
                        selected = orbTheme == option,
                        onClick = { orbTheme = option },
                        label = { Text(option.displayName) },
                        leadingIcon = {
                            Icon(
                                imageVector = orbIconFor(option),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.pondGlow,
                            selectedLabelColor = colors.glowGold,
                            labelColor = colors.textSecondary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = { onSave(title, description, dateMillis, orbTheme) },
                enabled = title.isNotBlank() || description.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentPrimary,
                    contentColor = colors.skyTop
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("save_memory_button")
            ) {
                Text("Save to the Tree")
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { dateMillis = it }
                        showDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrowseMemoriesSheet(
    memories: List<MemoryEntity>,
    swayPhase: Float,
    reduceMotion: Boolean,
    onSelect: (MemoryEntity) -> Unit,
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
            Text(
                text = "All Hanging Memories",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (memories.isEmpty()) {
                Text(
                    text = stringResource(R.string.quote_memory_tree),
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = colors.textSecondary,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.heightIn(min = 160.dp, max = 340.dp)
                ) {
                    items(memories, key = { it.id }) { item ->
                        val sig = remember(item.id, item.title, item.orbTheme, item.dateMillis) {
                            rememberOrbSignature(item)
                        }
                        Surface(
                            onClick = { onSelect(item) },
                            shape = RoundedCornerShape(16.dp),
                            color = colors.cardSurface,
                            border = BorderStroke(0.75.dp, sig.primaryGlow.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OrbEmblemCanvas(
                                    signature = sig,
                                    swayPhase = swayPhase,
                                    isSelected = false,
                                    reduceMotion = reduceMotion,
                                    size = 38.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "${sig.theme.displayName} • ${dateFmt.format(Date(item.dateMillis))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
