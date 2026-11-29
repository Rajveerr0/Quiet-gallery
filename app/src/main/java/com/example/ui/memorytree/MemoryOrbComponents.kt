package com.example.ui.memorytree

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.database.MemoryEntity
import com.example.domain.model.MemoryOrbTheme
import com.example.ui.components.GlassPanel
import com.example.ui.theme.GardenTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Immutable
internal data class UniqueOrbSignature(
    val theme: MemoryOrbTheme,
    val primaryGlow: Color,
    val secondaryGlow: Color,
    val filamentLengthDp: Dp,
    val pulsePhase: Float,
    val tiltDeg: Float,
    val scaleFactor: Float
)

internal fun rememberOrbSignature(memory: MemoryEntity): UniqueOrbSignature {
    val theme = MemoryOrbTheme.entries.firstOrNull { it.name == memory.orbTheme }
        ?: MemoryOrbTheme.LIGHT_ORB
    val seed = abs((memory.id * 7919L + memory.title.hashCode().toLong() * 31L + memory.dateMillis).toInt())
    val blend = (seed % 100) / 100f

    val (baseA, baseB) = when (theme) {
        MemoryOrbTheme.GLOWING_LEAF -> Color(0xFF6FE0B8) to Color(0xFFD6E89C)
        MemoryOrbTheme.TINY_STAR -> Color(0xFFE8D69C) to Color(0xFFFFF4D2)
        MemoryOrbTheme.GLASS_DROPLET -> Color(0xFF8FD8F8) to Color(0xFFD3C2E8)
        MemoryOrbTheme.LIGHT_ORB -> Color(0xFFBFA6EA) to Color(0xFFE8D69C)
    }

    val primary = lerp(baseA, baseB, blend * 0.55f)
    val secondary = lerp(baseB, Color.White, 0.25f + blend * 0.25f)
    val filament = (12 + (seed % 11)).dp
    val phase = ((seed % 628) / 100f)
    val tilt = ((seed % 32) - 16).toFloat()
    val scale = 0.94f + ((seed % 13) / 100f)

    return UniqueOrbSignature(
        theme = theme,
        primaryGlow = primary,
        secondaryGlow = secondary,
        filamentLengthDp = filament,
        pulsePhase = phase,
        tiltDeg = tilt,
        scaleFactor = scale
    )
}

@Composable
internal fun UniqueMemoryOrb(
    memory: MemoryEntity,
    swayPhase: Float,
    isSelected: Boolean,
    reduceMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = GardenTheme.colors
    val sig = remember(memory.id, memory.title, memory.orbTheme, memory.dateMillis) {
        rememberOrbSignature(memory)
    }
    val orbSize = (54f * sig.scaleFactor).dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(116.dp)
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag("memory_orb_${memory.id}")
    ) {
        // Luminous hanging silk filament connecting orb to branch tip
        Box(
            modifier = Modifier
                .width(1.6.dp)
                .height(sig.filamentLengthDp)
                .background(sig.primaryGlow.copy(alpha = 0.65f))
        )

        OrbEmblemCanvas(
            signature = sig,
            swayPhase = swayPhase,
            isSelected = isSelected,
            reduceMotion = reduceMotion,
            size = orbSize
        )

        Spacer(modifier = Modifier.height(3.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.cardSurface.copy(alpha = if (isSelected) 0.94f else 0.80f),
            border = BorderStroke(
                width = if (isSelected) 1.dp else 0.6.dp,
                color = sig.primaryGlow.copy(alpha = if (isSelected) 0.85f else 0.32f)
            )
        ) {
            Text(
                text = memory.title,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
internal fun OrbEmblemCanvas(
    signature: UniqueOrbSignature,
    swayPhase: Float,
    isSelected: Boolean,
    reduceMotion: Boolean,
    size: Dp = 54.dp,
    modifier: Modifier = Modifier
) {
    val colors = GardenTheme.colors
    val emblemPath = remember { Path() }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val center = Offset(w * 0.5f, h * 0.5f)
        val radius = w * 0.32f
        val pulse = if (reduceMotion) 0.85f else 0.72f + 0.28f * sin(swayPhase * 1.4f + signature.pulsePhase)
        val highlightBoost = if (isSelected) 1.32f else 1f

        // Layered breathing outer glow corona (GPU-friendly concentric circles)
        drawCircle(
            color = signature.primaryGlow.copy(alpha = (0.14f * pulse * highlightBoost).coerceAtMost(0.45f)),
            radius = radius * 1.68f,
            center = center
        )
        drawCircle(
            color = signature.primaryGlow.copy(alpha = (0.28f * pulse * highlightBoost).coerceAtMost(0.60f)),
            radius = radius * 1.28f,
            center = center
        )

        // Crystal sphere body
        drawCircle(
            color = colors.pondDeep.copy(alpha = 0.78f),
            radius = radius,
            center = center
        )
        drawCircle(
            color = signature.primaryGlow.copy(alpha = 0.34f * pulse),
            radius = radius * 0.92f,
            center = center
        )

        // Unique inner keepsake motif
        when (signature.theme) {
            MemoryOrbTheme.GLOWING_LEAF -> {
                rotate(degrees = signature.tiltDeg + sin(swayPhase + signature.pulsePhase) * 6f, pivot = center) {
                    emblemPath.reset()
                    emblemPath.moveTo(center.x, center.y - radius * 0.54f)
                    emblemPath.quadraticTo(center.x + radius * 0.44f, center.y, center.x, center.y + radius * 0.54f)
                    emblemPath.quadraticTo(center.x - radius * 0.44f, center.y, center.x, center.y - radius * 0.54f)
                    emblemPath.close()
                    drawPath(emblemPath, color = signature.secondaryGlow.copy(alpha = 0.88f))
                    drawLine(
                        color = Color.White.copy(alpha = 0.65f),
                        start = Offset(center.x, center.y - radius * 0.4f),
                        end = Offset(center.x, center.y + radius * 0.42f),
                        strokeWidth = 1.2f
                    )
                }
            }
            MemoryOrbTheme.TINY_STAR -> {
                val rOut = radius * 0.58f
                val rIn = radius * 0.14f
                rotate(degrees = signature.tiltDeg + swayPhase * 18f, pivot = center) {
                    emblemPath.reset()
                    emblemPath.moveTo(center.x, center.y - rOut)
                    emblemPath.lineTo(center.x + rIn, center.y - rIn)
                    emblemPath.lineTo(center.x + rOut, center.y)
                    emblemPath.lineTo(center.x + rIn, center.y + rIn)
                    emblemPath.lineTo(center.x, center.y + rOut)
                    emblemPath.lineTo(center.x - rIn, center.y + rIn)
                    emblemPath.lineTo(center.x - rOut, center.y)
                    emblemPath.lineTo(center.x - rIn, center.y - rIn)
                    emblemPath.close()
                    drawPath(emblemPath, color = signature.secondaryGlow.copy(alpha = 0.94f))
                    drawCircle(color = Color.White, radius = radius * 0.12f, center = center)
                }
            }
            MemoryOrbTheme.GLASS_DROPLET -> {
                emblemPath.reset()
                emblemPath.moveTo(center.x, center.y - radius * 0.54f)
                emblemPath.quadraticTo(center.x + radius * 0.48f, center.y + radius * 0.15f, center.x, center.y + radius * 0.50f)
                emblemPath.quadraticTo(center.x - radius * 0.48f, center.y + radius * 0.15f, center.x, center.y - radius * 0.54f)
                emblemPath.close()
                drawPath(emblemPath, color = signature.secondaryGlow.copy(alpha = 0.88f))
                drawCircle(
                    color = Color.White.copy(alpha = 0.78f),
                    radius = radius * 0.12f,
                    center = Offset(center.x - radius * 0.1f, center.y + radius * 0.14f)
                )
            }
            MemoryOrbTheme.LIGHT_ORB -> {
                drawCircle(
                    color = signature.secondaryGlow.copy(alpha = 0.45f * pulse),
                    radius = radius * 0.52f,
                    center = center,
                    style = Stroke(width = 1.6f)
                )
                drawCircle(
                    color = signature.secondaryGlow.copy(alpha = 0.90f),
                    radius = radius * 0.24f,
                    center = center
                )
                val orbitAngle = swayPhase * 1.3f + signature.pulsePhase
                val ox = center.x + cos(orbitAngle) * radius * 0.52f
                val oy = center.y + sin(orbitAngle) * radius * 0.52f
                drawCircle(
                    color = Color.White.copy(alpha = 0.90f),
                    radius = radius * 0.11f,
                    center = Offset(ox, oy)
                )
            }
        }

        // Frosted glass rim & moonlit specular crescent
        drawCircle(
            color = signature.secondaryGlow.copy(alpha = if (isSelected) 0.95f else 0.72f),
            radius = radius,
            center = center,
            style = Stroke(width = if (isSelected) 2.1f else 1.3f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.65f),
            radius = radius * 0.16f,
            center = Offset(center.x - radius * 0.40f, center.y - radius * 0.38f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MemoryRevealPanel(
    memory: MemoryEntity,
    branchNumber: Int,
    hasMultipleMemories: Boolean,
    swayPhase: Float,
    reduceMotion: Boolean,
    onPreviousMemory: () -> Unit,
    onNextMemory: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = GardenTheme.colors
    val dateFmt = remember { SimpleDateFormat("MMMM d, yyyy", Locale.getDefault()) }
    val signature = remember(memory.id, memory.title, memory.orbTheme, memory.dateMillis) {
        rememberOrbSignature(memory)
    }

    GlassPanel(
        borderColor = signature.primaryGlow.copy(alpha = 0.72f),
        contentPadding = 18.dp,
        modifier = modifier
            .padding(16.dp)
            .widthIn(max = 480.dp)
            .clickable(enabled = false) {}
            .testTag("memory_detail_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header with miniature glowing orb emblem + date + close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    OrbEmblemCanvas(
                        signature = signature,
                        swayPhase = swayPhase,
                        isSelected = true,
                        reduceMotion = reduceMotion,
                        size = 44.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = signature.theme.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = signature.primaryGlow
                        )
                        Text(
                            text = "${dateFmt.format(Date(memory.dateMillis))} • Branch #$branchNumber",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close memory",
                        tint = colors.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = signature.primaryGlow.copy(alpha = 0.24f), thickness = 0.8.dp)
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = memory.title,
                style = MaterialTheme.typography.headlineLarge,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = memory.description.ifBlank { "A quiet keepsake resting among the glowing boughs." },
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary.copy(alpha = 0.92f)
            )

            Spacer(modifier = Modifier.height(18.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hasMultipleMemories) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = onPreviousMemory,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("prev_memory_orb_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = "Previous memory orb",
                                tint = colors.accentSecondary
                            )
                        }
                        IconButton(
                            onClick = onNextMemory,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("next_memory_orb_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = "Next memory orb",
                                tint = colors.accentSecondary
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDelete,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_memory_button")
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
                        onClick = onEdit,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = signature.primaryGlow,
                            contentColor = colors.skyTop
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_memory_button")
                    ) {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit")
                    }
                }
            }
        }
    }
}

internal fun orbIconFor(theme: MemoryOrbTheme) = when (theme) {
    MemoryOrbTheme.GLOWING_LEAF -> Icons.Outlined.Eco
    MemoryOrbTheme.TINY_STAR -> Icons.Outlined.StarOutline
    MemoryOrbTheme.GLASS_DROPLET -> Icons.Outlined.WaterDrop
    MemoryOrbTheme.LIGHT_ORB -> Icons.Outlined.AutoAwesome
}
