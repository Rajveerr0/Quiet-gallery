package com.example.ui.reflectionpond

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.CompanionAction
import com.example.ai.QuietCompanionState
import com.example.data.database.ReflectionEntity
import com.example.data.preferences.GardenSettings
import com.example.domain.model.ReflectionPrompts
import com.example.domain.model.ReflectiveQuestion
import com.example.ui.components.FireflyParticles
import com.example.ui.components.FloatingPetals
import com.example.ui.components.GardenTopBar
import com.example.ui.components.GlassPanel
import com.example.ui.components.MoonBackground
import com.example.ui.components.QuietCompanionSheet
import com.example.ui.components.WaterRipple
import com.example.ui.theme.GardenTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt


@Composable
fun ReflectionPondScreen(
    settings: GardenSettings,
    reflections: List<ReflectionEntity>,
    companionState: QuietCompanionState,
    onSaveReflection: (id: Long, questionIndex: Int, answer: String) -> Unit,
    onDeleteReflection: (Long) -> Unit,
    onAskCompanion: (text: String, action: CompanionAction?, prompt: String) -> Unit,
    onResetCompanion: () -> Unit,
    onReturnToGarden: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = GardenTheme.colors
    var activeQuestion by remember { mutableStateOf<ReflectiveQuestion?>(null) }
    var editingReflection by remember { mutableStateOf<ReflectionEntity?>(null) }
    var answerDraft by remember { mutableStateOf("") }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showCompanion by remember { mutableStateOf(false) }
    var companionSeedText by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize()) {
        MoonBackground(
            moonStyle = settings.moonStyle,
            lightingIntensity = settings.lightingIntensity,
            reduceMotion = settings.reduceMotion,
            moonOffsetYFraction = 0.14f
        )

        // Circular Pond Basin Backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.pondGlow.copy(alpha = 0.45f),
                        colors.pondDeep.copy(alpha = 0.90f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.52f),
                    radius = w.coerceAtMost(h) * 0.46f
                ),
                center = Offset(w * 0.5f, h * 0.52f),
                radius = w.coerceAtMost(h) * 0.46f
            )
        }

        // Responsive Reflective Pond + Five Floating Stone Platforms (zero overlap on compact phones)
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()
            val stoneDensity = androidx.compose.ui.platform.LocalDensity.current
            val isCompactWidth = maxWidth < 360.dp
            val isCompactHeight = maxHeight < 620.dp

            val topReservePx = with(stoneDensity) { (if (isCompactHeight) 114.dp else 132.dp).toPx() }
            val bottomReservePx = with(stoneDensity) { 88.dp.toPx() }
            val safeHeightPx = (hPx - topReservePx - bottomReservePx).coerceAtLeast(220f)
            val safeCenterY = topReservePx + safeHeightPx * 0.52f

            val pondSizeDp = minOf(maxWidth * 0.46f, maxHeight * 0.27f).coerceIn(132.dp, 224.dp)
            val pondSizePx = with(stoneDensity) { pondSizeDp.toPx() }

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            ((wPx - pondSizePx) * 0.5f).roundToInt(),
                            (safeCenterY - pondSizePx * 0.5f).roundToInt()
                        )
                    }
                    .size(pondSizeDp)
            ) {
                WaterRipple(
                    waterIntensity = settings.waterIntensity,
                    reduceMotion = settings.reduceMotion,
                    showMoonReflection = true
                )
            }

            val stoneWidthDp = if (isCompactWidth) 118.dp else 142.dp
            val halfStoneW = with(stoneDensity) { (stoneWidthDp / 2f).roundToPx() }
            val estStoneH = with(stoneDensity) { (if (isCompactHeight) 74.dp else 84.dp).roundToPx() }
            val halfStoneH = estStoneH / 2
            val minSafeY = topReservePx.roundToInt() + 6
            val maxSafeY = (hPx - bottomReservePx).roundToInt() - estStoneH - 6

            val computedCenters = listOf(
                wPx * 0.50f to (topReservePx + safeHeightPx * 0.14f),
                wPx * (if (isCompactWidth) 0.79f else 0.78f) to (topReservePx + safeHeightPx * 0.42f),
                wPx * (if (isCompactWidth) 0.73f else 0.72f) to (topReservePx + safeHeightPx * 0.80f),
                wPx * (if (isCompactWidth) 0.27f else 0.28f) to (topReservePx + safeHeightPx * 0.80f),
                wPx * (if (isCompactWidth) 0.21f else 0.22f) to (topReservePx + safeHeightPx * 0.42f)
            )

            ReflectionPrompts.questions.forEachIndexed { idx, question ->
                val (cx, cy) = computedCenters[idx]
                val answerCount = reflections.count { it.questionIndex == question.index }
                val xPos = (cx.roundToInt() - halfStoneW)
                    .coerceIn(8, (wPx.roundToInt() - halfStoneW * 2 - 8).coerceAtLeast(8))
                val yPos = (cy.roundToInt() - halfStoneH)
                    .coerceIn(minSafeY, maxSafeY.coerceAtLeast(minSafeY))

                StonePlatformCard(
                    question = question,
                    answerCount = answerCount,
                    cardWidth = stoneWidthDp,
                    onClick = {
                        editingReflection = null
                        answerDraft = ""
                        activeQuestion = question
                    },
                    modifier = Modifier.offset { IntOffset(xPos, yPos) }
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

        GardenTopBar(
            title = stringResource(R.string.dest_reflection_pond),
            quote = stringResource(R.string.quote_reflection_pond),
            onReturnToGarden = onReturnToGarden,
            onOpenSettings = onOpenSettings,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Bottom Controls: Reflection History & Quiet Companion
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { showHistorySheet = true },
                shape = CircleShape,
                color = colors.cardSurface.copy(alpha = 0.90f),
                border = BorderStroke(0.8.dp, colors.cardBorder),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .minimumInteractiveComponentSize()
                    .testTag("reflection_history_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = "Reflection History",
                        tint = colors.accentSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "History (${reflections.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                onClick = {
                    companionSeedText = ""
                    onResetCompanion()
                    showCompanion = true
                },
                shape = CircleShape,
                color = colors.cardSurface.copy(alpha = 0.90f),
                border = BorderStroke(0.9.dp, colors.glowGold.copy(alpha = 0.65f)),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .minimumInteractiveComponentSize()
                    .testTag("pond_companion_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = "Quiet Companion",
                        tint = colors.glowGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Quiet Companion",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.glowGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    activeQuestion?.let { question ->
        ReflectionAnswerSheet(
            question = question,
            existingReflection = editingReflection,
            answer = answerDraft,
            onAnswerChange = { answerDraft = it },
            pastAnswers = reflections.filter { it.questionIndex == question.index },
            onSave = { id, text ->
                onSaveReflection(id, question.index, text)
                activeQuestion = null
                editingReflection = null
                answerDraft = ""
            },
            onEditExisting = {
                editingReflection = it
                answerDraft = it.answer
            },
            onDelete = { id ->
                if (editingReflection?.id == id) {
                    editingReflection = null
                    answerDraft = ""
                }
                onDeleteReflection(id)
            },
            onAskCompanion = { currentDraft ->
                companionSeedText = currentDraft
                onResetCompanion()
                showCompanion = true
            },
            onDismiss = {
                activeQuestion = null
                editingReflection = null
                answerDraft = ""
            }
        )
    }

    if (showHistorySheet) {
        ReflectionHistorySheet(
            reflections = reflections,
            onEdit = { item ->
                showHistorySheet = false
                editingReflection = item
                answerDraft = item.answer
                activeQuestion = ReflectionPrompts.questions.getOrNull(item.questionIndex)
                    ?: ReflectionPrompts.questions.first()
            },
            onDelete = onDeleteReflection,
            onDismiss = { showHistorySheet = false }
        )
    }

    if (showCompanion) {
        QuietCompanionSheet(
            initialDraft = companionSeedText,
            contextHint = activeQuestion?.prompt ?: "Self-reflection at The Reflection Pond",
            companionState = companionState,
            onRequestAction = { text, action ->
                onAskCompanion(text, action, activeQuestion?.prompt ?: "Personal reflection")
            },
            onApplySuggestion = if (activeQuestion != null) {
                { suggestion -> answerDraft = suggestion }
            } else {
                null
            },
            onDismiss = { showCompanion = false }
        )
    }
}

@Composable
private fun StonePlatformCard(
    question: ReflectiveQuestion,
    answerCount: Int,
    cardWidth: androidx.compose.ui.unit.Dp = 142.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = GardenTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = colors.cardSurface.copy(alpha = 0.88f),
        border = BorderStroke(
            width = if (answerCount > 0) 1.2.dp else 0.75.dp,
            color = if (answerCount > 0) colors.glowGold.copy(alpha = 0.75f) else colors.cardBorder
        ),
        shadowElevation = 10.dp,
        modifier = modifier
            .width(cardWidth)
            .minimumInteractiveComponentSize()
            .testTag("stone_question_${question.index}")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Text(
                text = "Stone ${question.index + 1}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.glowGold
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = question.prompt,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (answerCount > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$answerCount saved",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.accentSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReflectionAnswerSheet(
    question: ReflectiveQuestion,
    existingReflection: ReflectionEntity?,
    answer: String,
    onAnswerChange: (String) -> Unit,
    pastAnswers: List<ReflectionEntity>,
    onSave: (id: Long, answer: String) -> Unit,
    onEditExisting: (ReflectionEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onAskCompanion: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = GardenTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = question.prompt,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = colors.textSecondary)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = answer,
                onValueChange = onAnswerChange,
                label = { Text("Your private reflection") },
                placeholder = { Text("Write honestly, without judgment...") },
                minLines = 4,
                maxLines = 8,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentPrimary,
                    unfocusedBorderColor = colors.cardBorder,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reflection_answer_input")
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onAskCompanion(answer) },
                    border = BorderStroke(0.9.dp, colors.glowGold.copy(alpha = 0.7f)),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = colors.glowGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Companion", color = colors.glowGold)
                }
                Button(
                    onClick = { onSave(existingReflection?.id ?: 0L, answer) },
                    enabled = answer.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentPrimary,
                        contentColor = colors.skyTop
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("save_reflection_button")
                ) {
                    Text(if (existingReflection == null) "Save Reflection" else "Update Reflection")
                }
            }

            if (pastAnswers.isNotEmpty()) {
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "Previous reflections on this stone",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.accentSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                pastAnswers.forEach { item ->
                    GlassPanel(
                        contentPadding = 14.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = item.answer,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dateFmt.format(Date(item.updatedAt)),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Row {
                                IconButton(
                                    onClick = { onEditExisting(item) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Outlined.Edit,
                                        contentDescription = "Edit reflection",
                                        tint = colors.accentSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDelete(item.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete reflection",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReflectionHistorySheet(
    reflections: List<ReflectionEntity>,
    onEdit: (ReflectionEntity) -> Unit,
    onDelete: (Long) -> Unit,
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
                text = "Reflection History",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (reflections.isEmpty()) {
                Text(
                    text = "Tap any stone around the pond to reflect quietly.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = colors.textSecondary,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.heightIn(min = 160.dp, max = 360.dp)
                ) {
                    items(reflections, key = { it.id }) { item ->
                        GlassPanel(
                            contentPadding = 14.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEdit(item) }
                        ) {
                            Text(
                                text = item.questionText,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.glowGold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.answer,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = dateFmt.format(Date(item.updatedAt)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                                IconButton(
                                    onClick = { onDelete(item.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete reflection",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
