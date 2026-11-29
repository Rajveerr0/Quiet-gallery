package com.example.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.GardenSettings
import com.example.domain.model.GardenAtmosphere
import com.example.domain.model.MoonStyle
import com.example.domain.model.ParticleQuality
import com.example.domain.model.PeaceFlowerVariety
import com.example.ui.components.FireflyParticles
import com.example.ui.components.GardenTopBar
import com.example.ui.components.GlassPanel
import com.example.ui.components.MoonBackground
import com.example.ui.theme.GardenTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: GardenSettings,
    onSetAtmosphere: (GardenAtmosphere) -> Unit,
    onSetMoonStyle: (MoonStyle) -> Unit,
    onSetLightingIntensity: (Float) -> Unit,
    onSetParticleDensity: (Float) -> Unit,
    onSetParticleQuality: (ParticleQuality) -> Unit,
    onSetPreferredFlower: (PeaceFlowerVariety) -> Unit,
    onSetFirefliesEnabled: (Boolean) -> Unit,
    onSetFallingPetalsEnabled: (Boolean) -> Unit,
    onSetWaterIntensity: (Float) -> Unit,
    onSetReduceMotion: (Boolean) -> Unit,
    onSetAmbientSound: (Boolean) -> Unit,
    onSetMusicVolume: (Float) -> Unit,
    onBuildExportText: suspend () -> String,
    onClearAllData: (onComplete: () -> Unit) -> Unit,
    onReturnToGarden: () -> Unit
) {
    val colors = GardenTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showClearConfirm by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    // Zero-permission SAF document export
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = runCatching {
                    val text = onBuildExportText()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(text.toByteArray(Charsets.UTF_8))
                    }
                }
                val msg = if (result.isSuccess) {
                    "Journal exported safely."
                } else {
                    "Could not write export file."
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        MoonBackground(
            moonStyle = settings.moonStyle,
            lightingIntensity = settings.lightingIntensity,
            reduceMotion = settings.reduceMotion
        )
        FireflyParticles(
            enabled = settings.firefliesEnabled,
            density = settings.particleDensity,
            quality = settings.particleQuality,
            reduceMotion = settings.reduceMotion
        )

        Column(modifier = Modifier.fillMaxSize()) {
            GardenTopBar(
                title = stringResource(R.string.dest_settings),
                onReturnToGarden = onReturnToGarden
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 580.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Garden Themes
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Garden Atmosphere",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "All your memories, letters, and flowers remain preserved across themes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GardenAtmosphere.entries.forEach { theme ->
                                FilterChip(
                                    selected = settings.atmosphere == theme,
                                    onClick = { onSetAtmosphere(theme) },
                                    label = { Text(theme.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.pondGlow,
                                        selectedLabelColor = colors.glowGold,
                                        labelColor = colors.textSecondary
                                    ),
                                    modifier = Modifier.testTag("theme_${theme.name}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Moon appearance", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MoonStyle.entries.forEach { moon ->
                                FilterChip(
                                    selected = settings.moonStyle == moon,
                                    onClick = { onSetMoonStyle(moon) },
                                    label = { Text(moon.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.pondGlow,
                                        selectedLabelColor = colors.accentSecondary,
                                        labelColor = colors.textSecondary
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        SliderRow(
                            label = "Ambient lighting",
                            value = settings.lightingIntensity,
                            onValueChange = onSetLightingIntensity
                        )
                    }

                    // 2. Particles, Flora & Motion
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Living Nature & Motion",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ToggleRow(
                            label = "Fireflies",
                            checked = settings.firefliesEnabled,
                            onCheckedChange = onSetFirefliesEnabled,
                            testTag = "toggle_fireflies"
                        )
                        ToggleRow(
                            label = "Falling petals",
                            checked = settings.fallingPetalsEnabled,
                            onCheckedChange = onSetFallingPetalsEnabled,
                            testTag = "toggle_petals"
                        )
                        ToggleRow(
                            label = "Reduce motion",
                            checked = settings.reduceMotion,
                            onCheckedChange = onSetReduceMotion,
                            testTag = "toggle_reduce_motion"
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        SliderRow(
                            label = "Particle density",
                            value = settings.particleDensity,
                            onValueChange = onSetParticleDensity
                        )
                        SliderRow(
                            label = "Water animation intensity",
                            value = settings.waterIntensity,
                            onValueChange = onSetWaterIntensity
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Particle quality", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ParticleQuality.entries.forEach { q ->
                                FilterChip(
                                    selected = settings.particleQuality == q,
                                    onClick = { onSetParticleQuality(q) },
                                    label = { Text(q.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.pondGlow,
                                        selectedLabelColor = colors.glowGold,
                                        labelColor = colors.textSecondary
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Preferred flower variety", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PeaceFlowerVariety.entries.forEach { v ->
                                FilterChip(
                                    selected = settings.preferredFlowerVariety == v,
                                    onClick = { onSetPreferredFlower(v) },
                                    label = { Text(v.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.pondGlow,
                                        selectedLabelColor = colors.accentSecondary,
                                        labelColor = colors.textSecondary
                                    )
                                )
                            }
                        }
                    }

                    // 3. Ambient Sound (OFF by default)
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Soundscape",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ToggleRow(
                            label = "Ambient midnight sound",
                            checked = settings.ambientSoundEnabled,
                            onCheckedChange = onSetAmbientSound,
                            testTag = "toggle_ambient_sound"
                        )
                        SliderRow(
                            label = "Music & chime volume",
                            value = settings.musicVolume,
                            onValueChange = onSetMusicVolume
                        )
                    }

                    // 4. Privacy, Export & Data Control
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Journal & Privacy",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = { exportLauncher.launch("quiet_gallery_journal.txt") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentPrimary,
                                contentColor = colors.skyTop
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("export_journal_button")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Export Journal to Text File")
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showPrivacyDialog = true },
                                border = BorderStroke(0.8.dp, colors.cardBorder),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("privacy_info_button")
                            ) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, tint = colors.accentSecondary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Privacy",
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = { showAboutDialog = true },
                                border = BorderStroke(0.8.dp, colors.cardBorder),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("about_app_button")
                            ) {
                                Icon(Icons.Outlined.Info, contentDescription = null, tint = colors.accentSecondary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "About",
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { showClearConfirm = true },
                            border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("clear_all_data_button")
                        ) {
                            Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Clear All App Data", color = MaterialTheme.colorScheme.error)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear all garden entries?") },
            text = {
                Text("This permanently erases all local memories, gratitude flowers, unsent letters, reflections, and peace wishes on this device.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearAllData {
                            Toast.makeText(context, "All local entries cleared.", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) { Text("Clear Everything", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(stringResource(R.string.privacy_title)) },
            text = { Text(stringResource(R.string.privacy_body)) },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Understood") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("The Quiet Gallery") },
            text = { Text(stringResource(R.string.about_body)) },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = GardenTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.skyTop,
                checkedTrackColor = colors.accentPrimary,
                uncheckedTrackColor = colors.hillFar
            ),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        )
    }
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    val colors = GardenTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0.1f..1.0f,
            colors = SliderDefaults.colors(
                thumbColor = colors.glowGold,
                activeTrackColor = colors.accentPrimary,
                inactiveTrackColor = colors.hillFar
            )
        )
    }
}
