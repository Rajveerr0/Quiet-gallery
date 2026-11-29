package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.CompanionAction
import com.example.ai.QuietCompanionState
import com.example.ui.theme.GardenTheme

@Composable
fun GardenTopBar(
    title: String,
    quote: String? = null,
    onReturnToGarden: () -> Unit,
    onOpenSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = GardenTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                onClick = onReturnToGarden,
                shape = CircleShape,
                color = colors.cardSurface,
                border = BorderStroke(0.8.dp, colors.cardBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("garden_home_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Park,
                        contentDescription = "Return to The Living Garden",
                        tint = colors.accentSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Garden",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.cardSurface.copy(alpha = 0.72f),
                border = BorderStroke(0.6.dp, colors.cardBorder),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(horizontal = 8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }

            if (onOpenSettings != null) {
                Surface(
                    onClick = onOpenSettings,
                    shape = CircleShape,
                    color = colors.cardSurface,
                    border = BorderStroke(0.8.dp, colors.cardBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_nav_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = "Sanctuary Settings",
                        tint = colors.accentSecondary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }
        }

        if (!quote.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "“$quote”",
                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuietCompanionSheet(
    initialDraft: String,
    contextHint: String,
    companionState: QuietCompanionState,
    onRequestAction: (text: String, action: CompanionAction?) -> Unit,
    onApplySuggestion: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val colors = GardenTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var inputText by remember(initialDraft) { mutableStateOf(initialDraft) }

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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = colors.glowGold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Quiet Companion",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close Quiet Companion",
                        tint = colors.textSecondary
                    )
                }
            }

            Text(
                text = "A calm, optional guide for clarifying private words and softening emotional pressure.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                label = { Text("What are you sitting with?") },
                placeholder = { Text("Share a paragraph, draft, or quiet thought...") },
                minLines = 3,
                maxLines = 6,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentPrimary,
                    unfocusedBorderColor = colors.cardBorder,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    focusedLabelColor = colors.accentSecondary,
                    unfocusedLabelColor = colors.textSecondary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("companion_input")
            )

            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompanionAction.entries.forEach { action ->
                    val canRun = companionState !is QuietCompanionState.Loading &&
                        (action == CompanionAction.JOURNAL_PROMPT || inputText.isNotBlank())
                    AssistChip(
                        onClick = {
                            if (canRun) {
                                val textToUse = inputText.ifBlank {
                                    "I am sitting quietly in this garden and would appreciate gentle prompts to reflect."
                                }
                                onRequestAction(textToUse, action)
                            }
                        },
                        enabled = canRun,
                        label = { Text(action.label, style = MaterialTheme.typography.labelMedium) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = colors.cardSurface,
                            labelColor = colors.textPrimary
                        ),
                        border = BorderStroke(0.75.dp, colors.cardBorder)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    if (inputText.isNotBlank()) {
                        onRequestAction(inputText, null)
                    }
                },
                enabled = inputText.isNotBlank() && companionState !is QuietCompanionState.Loading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentPrimary,
                    contentColor = colors.skyTop
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("companion_ask_button")
            ) {
                Text("Reflect gently")
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedVisibility(
                visible = companionState !is QuietCompanionState.Idle,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                when (companionState) {
                    QuietCompanionState.Idle -> Unit
                    QuietCompanionState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = colors.glowGold
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Listening quietly...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                    is QuietCompanionState.Streaming -> {
                        GlassPanel(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = companionState.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary
                            )
                        }
                    }
                    is QuietCompanionState.Success -> {
                        GlassPanel(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("companion_response_panel")
                        ) {
                            Text(
                                text = companionState.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary
                            )
                            if (onApplySuggestion != null) {
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = {
                                        onApplySuggestion(companionState.text)
                                        onDismiss()
                                    },
                                    border = BorderStroke(1.dp, colors.accentSecondary),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text("Use in my draft", color = colors.accentSecondary)
                                }
                            }
                        }
                    }
                    is QuietCompanionState.Error -> {
                        GlassPanel(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = companionState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
