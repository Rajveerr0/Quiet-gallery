package com.example.ui.letterpavilion

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.CompanionAction
import com.example.ai.QuietCompanionState
import com.example.data.database.LetterEntity
import com.example.data.preferences.GardenSettings
import com.example.ui.components.FloatingPetals
import com.example.ui.components.GardenTopBar
import com.example.ui.components.GlassPanel
import com.example.ui.components.QuietCompanionSheet
import com.example.ui.components.rememberIsAppForeground
import com.example.ui.theme.GardenTheme
import com.example.ui.theme.HandwrittenFontFamily
import com.example.ui.theme.PlayfairDisplayFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LetterPavilionScreen(
    settings: GardenSettings,
    letters: List<LetterEntity>,
    searchQuery: String,
    companionState: QuietCompanionState,
    onSearchQueryChange: (String) -> Unit,
    onSaveLetter: (id: Long, title: String, body: String, isDraft: Boolean, useHandwriting: Boolean) -> Unit,
    onDeleteLetter: (Long) -> Unit,
    onAskCompanion: (text: String, action: CompanionAction?) -> Unit,
    onResetCompanion: () -> Unit,
    onReturnToGarden: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = GardenTheme.colors
    val isForeground = rememberIsAppForeground()
    var activeLetter by remember { mutableStateOf<LetterEntity?>(null) }
    var isWritingNew by remember { mutableStateOf(false) }
    var draftTitle by remember { mutableStateOf("") }
    var draftBody by remember { mutableStateOf("") }
    var draftUseHandwriting by remember { mutableStateOf(false) }
    var companionSeedDraft by remember { mutableStateOf("") }
    var showCompanion by remember { mutableStateOf(false) }

    val inEditorMode = isWritingNew || activeLetter != null

    BackHandler(enabled = inEditorMode && !showCompanion) {
        activeLetter = null
        isWritingNew = false
    }

    val filteredLetters = remember(letters, searchQuery) {
        if (searchQuery.isBlank()) letters
        else letters.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.body.contains(searchQuery, ignoreCase = true)
        }
    }

    // Gentle rain animation outside the pavilion
    val infiniteTransition = rememberInfiniteTransition(label = "pavilion_rain")
    val rainProgress by if (isForeground && !settings.reduceMotion) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "rain_fall"
        )
    } else {
        remember { mutableStateOf(0.2f) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Wooden Pavilion Artwork + Atmospheric Tint
        Image(
            painter = painterResource(id = R.drawable.img_pavilion_lantern_1795965894507),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 0.72f }
        )

        // Warm lantern gradient & gentle rain streaks
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        colors.skyTop.copy(alpha = 0.72f),
                        colors.skyMid.copy(alpha = 0.48f),
                        colors.skyTop.copy(alpha = 0.88f)
                    )
                )
            )
            // Warm lantern radial pool
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.glowGold.copy(alpha = 0.16f * settings.lightingIntensity),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.50f, h * 0.28f),
                    radius = w * 0.50f
                ),
                center = Offset(w * 0.50f, h * 0.28f),
                radius = w * 0.50f
            )

            // Gentle rain outside
            val rainColor = colors.accentSecondary.copy(alpha = 0.15f)
            for (i in 0..28) {
                val rx = ((i * 47 + 19) % 100) / 100f * w
                val ry = (((i * 29) / 100f + rainProgress) % 1f) * h
                drawLine(
                    color = rainColor,
                    start = Offset(rx, ry),
                    end = Offset(rx - 5f, ry + 26f),
                    strokeWidth = 1.4f
                )
            }
        }

        FloatingPetals(
            enabled = settings.fallingPetalsEnabled,
            density = settings.particleDensity * 0.6f,
            quality = settings.particleQuality,
            reduceMotion = settings.reduceMotion
        )

        Column(modifier = Modifier.fillMaxSize()) {
            GardenTopBar(
                title = stringResource(R.string.dest_letter_pavilion),
                quote = stringResource(R.string.quote_letter_pavilion),
                onReturnToGarden = onReturnToGarden,
                onOpenSettings = onOpenSettings
            )

            AnimatedContent(
                targetState = inEditorMode,
                label = "pavilion_mode",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { editingMode ->
                if (editingMode) {
                    val editorKey = activeLetter?.id ?: -1L
                    UnfoldingLetterEditor(
                        editorKey = editorKey,
                        letterId = activeLetter?.id ?: 0L,
                        isExisting = activeLetter != null,
                        title = draftTitle,
                        body = draftBody,
                        useHandwriting = draftUseHandwriting,
                        reduceMotion = settings.reduceMotion,
                        onTitleChange = { draftTitle = it },
                        onBodyChange = { draftBody = it },
                        onToggleHandwriting = { draftUseHandwriting = !draftUseHandwriting },
                        onSave = { id, title, body, isDraft, useHandwriting ->
                            onSaveLetter(id, title, body, isDraft, useHandwriting)
                            activeLetter = null
                            isWritingNew = false
                        },
                        onDelete = { id ->
                            onDeleteLetter(id)
                            activeLetter = null
                            isWritingNew = false
                        },
                        onOpenCompanion = { liveDraft ->
                            companionSeedDraft = liveDraft
                            onResetCompanion()
                            showCompanion = true
                        },
                        onBack = {
                            activeLetter = null
                            isWritingNew = false
                        }
                    )
                } else {
                    LetterDeskBrowser(
                        letters = filteredLetters,
                        searchQuery = searchQuery,
                        onSearchQueryChange = onSearchQueryChange,
                        onOpenLetter = { letter ->
                            activeLetter = letter
                            isWritingNew = false
                            draftTitle = letter.title
                            draftBody = letter.body
                            draftUseHandwriting = letter.useHandwriting
                        },
                        onNewLetter = {
                            activeLetter = null
                            draftTitle = ""
                            draftBody = ""
                            draftUseHandwriting = false
                            isWritingNew = true
                        },
                        onOpenCompanion = {
                            companionSeedDraft = ""
                            onResetCompanion()
                            showCompanion = true
                        }
                    )
                }
            }
        }
    }

    if (showCompanion) {
        QuietCompanionSheet(
            initialDraft = companionSeedDraft,
            contextHint = "Private unsent letter inside The Letter Pavilion",
            companionState = companionState,
            onRequestAction = onAskCompanion,
            onApplySuggestion = { suggestion ->
                draftBody = suggestion
                if (!inEditorMode) {
                    activeLetter = null
                    draftTitle = ""
                    draftUseHandwriting = false
                    isWritingNew = true
                }
            },
            onDismiss = { showCompanion = false }
        )
    }
}

@Composable
private fun LetterDeskBrowser(
    letters: List<LetterEntity>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onOpenLetter: (LetterEntity) -> Unit,
    onNewLetter: () -> Unit,
    onOpenCompanion: () -> Unit
) {
    val colors = GardenTheme.colors
    val dateFmt = remember { SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 560.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = "Search letters...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.cardSurface,
                        unfocusedContainerColor = colors.cardSurface.copy(alpha = 0.85f),
                        focusedBorderColor = colors.accentPrimary,
                        unfocusedBorderColor = colors.cardBorder,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("search_letters_input")
                )

                Surface(
                    onClick = onOpenCompanion,
                    shape = RoundedCornerShape(20.dp),
                    color = colors.cardSurface,
                    border = BorderStroke(0.9.dp, colors.glowGold.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pavilion_companion_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "Open Quiet Companion",
                            tint = colors.glowGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Companion",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.glowGold,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onNewLetter,
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentPrimary,
                    contentColor = colors.skyTop
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("new_letter_button")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Unfold Fresh Paper")
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (letters.isEmpty()) {
                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (searchQuery.isBlank()) {
                            "Your cedar desk is quiet and private. Every letter written here remains unsent."
                        } else {
                            "No saved letters match \"$searchQuery\"."
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = colors.textSecondary
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(letters, key = { it.id }) { letter ->
                        Surface(
                            onClick = { onOpenLetter(letter) },
                            shape = RoundedCornerShape(20.dp),
                            color = colors.cardSurface.copy(alpha = 0.88f),
                            border = BorderStroke(0.75.dp, colors.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("letter_card_${letter.id}")
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = letter.title.ifBlank { "Unsent Letter" },
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (letter.isDraft) colors.pondGlow else colors.hillNear
                                    ) {
                                        Text(
                                            text = if (letter.isDraft) "Draft • Unsent" else "Private • Unsent",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.glowGold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = letter.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = dateFmt.format(Date(letter.updatedAt)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.accentSecondary.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnfoldingLetterEditor(
    editorKey: Long,
    letterId: Long,
    isExisting: Boolean,
    title: String,
    body: String,
    useHandwriting: Boolean,
    reduceMotion: Boolean,
    onTitleChange: (String) -> Unit,
    onBodyChange: (String) -> Unit,
    onToggleHandwriting: () -> Unit,
    onSave: (id: Long, title: String, body: String, isDraft: Boolean, useHandwriting: Boolean) -> Unit,
    onDelete: (Long) -> Unit,
    onOpenCompanion: (String) -> Unit,
    onBack: () -> Unit
) {
    val colors = GardenTheme.colors
    val density = LocalDensity.current.density
    var unfolded by remember(editorKey) { mutableStateOf(false) }

    LaunchedEffect(editorKey) {
        unfolded = true
    }

    val foldProgress by animateFloatAsState(
        targetValue = if (unfolded) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 120 else 650,
            easing = FastOutSlowInEasing
        ),
        label = "paper_unfold"
    )

    val textRevealAlpha by animateFloatAsState(
        targetValue = if (unfolded) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 120 else 720,
            delayMillis = if (reduceMotion) 0 else 220
        ),
        label = "ink_reveal"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 580.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("letter_editor_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back to desk",
                        tint = colors.textPrimary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    FilterChip(
                        selected = useHandwriting,
                        onClick = onToggleHandwriting,
                        label = {
                            Text(
                                text = "Handwritten",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Outlined.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.pondGlow,
                            selectedLabelColor = colors.glowGold,
                            labelColor = colors.textSecondary
                        ),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .testTag("toggle_handwriting_chip")
                    )
                    OutlinedButton(
                        onClick = { onOpenCompanion(body) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        border = BorderStroke(0.9.dp, colors.glowGold.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("editor_companion_button")
                    ) {
                        Icon(
                            Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = colors.glowGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Companion",
                            color = colors.glowGold,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Unfolding Cream Paper Sheet with soft shadow
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.paperBackground,
                shadowElevation = 18.dp,
                border = BorderStroke(1.dp, colors.glowGold.copy(alpha = 0.45f)),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleY = 0.35f + 0.65f * foldProgress
                        rotationX = (1f - foldProgress) * 28f
                        transformOrigin = TransformOrigin(0.5f, 0f)
                        cameraDistance = 12f * density
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                        .graphicsLayer { alpha = textRevealAlpha }
                ) {
                    Text(
                        text = "PRIVATE • UNSENT",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.paperInk.copy(alpha = 0.55f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    BasicTextField(
                        value = title,
                        onValueChange = onTitleChange,
                        textStyle = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = PlayfairDisplayFontFamily,
                            color = colors.paperInk
                        ),
                        cursorBrush = SolidColor(colors.paperInk),
                        decorationBox = { inner ->
                            if (title.isEmpty()) {
                                Text(
                                    text = "Title of this letter...",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = PlayfairDisplayFontFamily,
                                        color = colors.paperInk.copy(alpha = 0.4f)
                                    )
                                )
                            }
                            inner()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("letter_title_input")
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    val bodyStyle = if (useHandwriting) {
                        MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = HandwrittenFontFamily,
                            fontSize = 22.sp,
                            lineHeight = 30.sp,
                            color = colors.paperInk
                        )
                    } else {
                        MaterialTheme.typography.bodyLarge.copy(
                            color = colors.paperInk,
                            lineHeight = 25.sp
                        )
                    }

                    BasicTextField(
                        value = body,
                        onValueChange = onBodyChange,
                        textStyle = bodyStyle,
                        cursorBrush = SolidColor(colors.paperInk),
                        decorationBox = { inner ->
                            if (body.isEmpty()) {
                                Text(
                                    text = "Write freely without needing to send these words...",
                                    style = bodyStyle.copy(color = colors.paperInk.copy(alpha = 0.4f))
                                )
                            }
                            inner()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp)
                            .testTag("letter_body_input")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isExisting) {
                    OutlinedButton(
                        onClick = { onDelete(letterId) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_letter_button")
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete letter",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }

                OutlinedButton(
                    onClick = { onSave(letterId, title, body, true, useHandwriting) },
                    enabled = title.isNotBlank() || body.isNotBlank(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    border = BorderStroke(0.9.dp, colors.accentSecondary),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("save_draft_button")
                ) {
                    Text(
                        text = "Save Draft",
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = { onSave(letterId, title, body, false, useHandwriting) },
                    enabled = title.isNotBlank() || body.isNotBlank(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentPrimary,
                        contentColor = colors.skyTop
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("save_letter_button")
                ) {
                    Text(
                        text = "Keep Letter",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
