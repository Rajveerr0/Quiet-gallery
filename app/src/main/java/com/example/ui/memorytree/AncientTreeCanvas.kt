package com.example.ui.memorytree

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import com.example.ui.theme.GardenTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal data class TreeBranchSpec(
    val startX: Float,
    val startY: Float,
    val ctrlX: Float,
    val ctrlY: Float,
    val endX: Float,
    val endY: Float,
    val thickness: Float,
    val swayFactor: Float,
    val phaseOffset: Float,
    val orbT: Float = 0.86f
)

private data class CanopyClusterSpec(
    val xFrac: Float,
    val yFrac: Float,
    val rxFrac: Float,
    val ryFrac: Float,
    val swayWeight: Float,
    val tintIndex: Int
)

private data class FloatingLeafSeed(
    val startX: Float,
    val startY: Float,
    val speed: Float,
    val swayAmp: Float,
    val size: Float,
    val phase: Float,
    val depth: Float,
    val tintGold: Boolean
)

internal val ancientTreeBranches = listOf(
    // Lower sweeping boughs
    TreeBranchSpec(0.47f, 0.54f, 0.30f, 0.49f, 0.14f, 0.44f, 15f, 1.0f, 0.2f, 0.78f),
    TreeBranchSpec(0.53f, 0.53f, 0.70f, 0.48f, 0.86f, 0.43f, 15f, 1.0f, 1.4f, 0.78f),
    // Mid grand boughs
    TreeBranchSpec(0.48f, 0.48f, 0.33f, 0.38f, 0.18f, 0.32f, 13f, 1.15f, 0.8f, 0.80f),
    TreeBranchSpec(0.52f, 0.47f, 0.67f, 0.37f, 0.82f, 0.31f, 13f, 1.15f, 2.0f, 0.80f),
    // High crown boughs
    TreeBranchSpec(0.49f, 0.44f, 0.40f, 0.31f, 0.31f, 0.21f, 10f, 1.3f, 1.1f, 0.82f),
    TreeBranchSpec(0.51f, 0.44f, 0.60f, 0.30f, 0.69f, 0.20f, 10f, 1.3f, 2.5f, 0.82f),
    // Inner canopy twigs
    TreeBranchSpec(0.48f, 0.46f, 0.38f, 0.41f, 0.34f, 0.38f, 8f, 0.85f, 1.7f, 0.88f),
    TreeBranchSpec(0.52f, 0.45f, 0.62f, 0.40f, 0.66f, 0.37f, 8f, 0.85f, 2.9f, 0.88f),
    // Central high spires & secondary forks
    TreeBranchSpec(0.50f, 0.42f, 0.46f, 0.28f, 0.45f, 0.18f, 8f, 1.2f, 0.5f, 0.76f),
    TreeBranchSpec(0.50f, 0.42f, 0.55f, 0.29f, 0.58f, 0.24f, 8f, 1.2f, 2.2f, 0.80f),
    TreeBranchSpec(0.47f, 0.57f, 0.34f, 0.56f, 0.26f, 0.52f, 9f, 0.75f, 1.9f, 0.86f),
    TreeBranchSpec(0.53f, 0.56f, 0.66f, 0.55f, 0.74f, 0.51f, 9f, 0.75f, 0.9f, 0.86f)
)

private val canopyClusters = listOf(
    CanopyClusterSpec(0.50f, 0.24f, 0.26f, 0.10f, 0.7f, 0),
    CanopyClusterSpec(0.32f, 0.28f, 0.21f, 0.09f, 1.0f, 1),
    CanopyClusterSpec(0.68f, 0.27f, 0.21f, 0.09f, 1.0f, 1),
    CanopyClusterSpec(0.20f, 0.37f, 0.17f, 0.08f, 1.15f, 2),
    CanopyClusterSpec(0.80f, 0.36f, 0.17f, 0.08f, 1.15f, 2),
    CanopyClusterSpec(0.42f, 0.33f, 0.18f, 0.075f, 0.8f, 0),
    CanopyClusterSpec(0.59f, 0.32f, 0.18f, 0.075f, 0.8f, 0)
)

/**
 * Returns the animated world-space coordinate on branch [branchIndex] so hanging memory orbs
 * stay physically attached as the ancient fantasy branches sway in the breeze.
 */
internal fun computeAnimatedBranchAnchor(
    branchIndex: Int,
    widthPx: Float,
    heightPx: Float,
    swayPhase: Float,
    reduceMotion: Boolean
): Offset {
    val branch = ancientTreeBranches[branchIndex % ancientTreeBranches.size]
    val swayX = if (reduceMotion) 0f else sin(swayPhase + branch.phaseOffset) * 11f * branch.swayFactor
    val swayY = if (reduceMotion) 0f else cos(swayPhase * 0.8f + branch.phaseOffset) * 4.5f * branch.swayFactor

    val sx = widthPx * branch.startX
    val sy = heightPx * branch.startY
    val cx = widthPx * branch.ctrlX + swayX * 0.45f
    val cy = heightPx * branch.ctrlY + swayY * 0.45f
    val ex = widthPx * branch.endX + swayX
    val ey = heightPx * branch.endY + swayY

    val t = branch.orbT
    val oneMinusT = 1f - t
    val x = oneMinusT * oneMinusT * sx + 2f * oneMinusT * t * cx + t * t * ex
    val y = oneMinusT * oneMinusT * sy + 2f * oneMinusT * t * cy + t * t * ey
    return Offset(x, y)
}

@Composable
fun AncientTreeCanvas(
    swayPhase: Float,
    leafDriftProgress: Float,
    lightingIntensity: Float,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = GardenTheme.colors

    val trunkPath = remember { Path() }
    val branchPath = remember { Path() }
    val twigPath = remember { Path() }
    val rootPath = remember { Path() }
    val leafPath = remember { Path() }

    val floatingLeaves = remember {
        List(24) { i ->
            val depth = 0.65f + (i % 4) * 0.15f
            FloatingLeafSeed(
                startX = 0.14f + (((i * 53 + 11) % 72) / 100f),
                startY = 0.20f + (((i * 37 + 5) % 45) / 100f),
                speed = (0.45f + (i % 4) * 0.16f) * depth,
                swayAmp = 0.04f + (i % 3) * 0.018f,
                size = (7.5f + (i % 3) * 2.4f) * depth,
                phase = i * 1.12f,
                depth = depth,
                tintGold = i % 4 == 0
            )
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val rootCenter = Offset(w * 0.5f, h * 0.88f)
        val sapPulse = 0.65f + 0.35f * sin(swayPhase * 1.5f)

        // 1. Enchanted Canopy Bioluminescent Aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    colors.accentPrimary.copy(alpha = 0.28f * lightingIntensity),
                    colors.pondGlow.copy(alpha = 0.16f * lightingIntensity),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.35f),
                radius = w * 0.55f
            ),
            center = Offset(w * 0.5f, h * 0.35f),
            radius = w * 0.55f
        )

        // 2. Layered Atmospheric Canopy Foliage Behind & Around Upper Boughs
        canopyClusters.forEachIndexed { idx, cluster ->
            val driftX = if (reduceMotion) 0f else sin(swayPhase + idx * 0.9f) * 8f * cluster.swayWeight
            val driftY = if (reduceMotion) 0f else cos(swayPhase * 0.7f + idx) * 3.5f * cluster.swayWeight
            val cx = w * cluster.xFrac + driftX
            val cy = h * cluster.yFrac + driftY
            val rx = w * cluster.rxFrac
            val ry = h * cluster.ryFrac

            val foliageColor = when (cluster.tintIndex) {
                0 -> colors.hillNear.copy(alpha = 0.82f)
                1 -> colors.pondGlow.copy(alpha = 0.58f)
                else -> colors.hillFar.copy(alpha = 0.74f)
            }
            drawOval(
                color = foliageColor,
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f)
            )
            // Soft lunar rim along top edge of canopy crown
            drawOval(
                color = colors.accentSecondary.copy(alpha = 0.14f * lightingIntensity),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 1.4f)
            )
        }

        // 3. Mossy Sanctuary Mound & Spreading Ancient Roots
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    colors.hillNear.copy(alpha = 0.96f),
                    colors.pondDeep.copy(alpha = 0.65f),
                    Color.Transparent
                ),
                center = rootCenter,
                radius = w * 0.48f
            ),
            topLeft = Offset(w * 0.06f, h * 0.79f),
            size = Size(w * 0.88f, h * 0.20f)
        )

        // Spreading gnarled roots with glowing sap veins
        val roots = listOf(
            Triple(Offset(w * 0.45f, h * 0.82f), Offset(w * 0.34f, h * 0.86f), Offset(w * 0.23f, h * 0.92f)),
            Triple(Offset(w * 0.48f, h * 0.84f), Offset(w * 0.41f, h * 0.89f), Offset(w * 0.34f, h * 0.94f)),
            Triple(Offset(w * 0.55f, h * 0.82f), Offset(w * 0.66f, h * 0.86f), Offset(w * 0.77f, h * 0.92f)),
            Triple(Offset(w * 0.52f, h * 0.84f), Offset(w * 0.59f, h * 0.89f), Offset(w * 0.66f, h * 0.94f))
        )
        roots.forEach { (s, c, e) ->
            rootPath.reset()
            rootPath.moveTo(s.x, s.y)
            rootPath.quadraticTo(c.x, c.y, e.x, e.y)
            drawPath(
                path = rootPath,
                color = Color(0xFF1F1C2C),
                style = Stroke(width = 14f, cap = StrokeCap.Round)
            )
            drawPath(
                path = rootPath,
                color = colors.accentSecondary.copy(alpha = 0.24f * sapPulse),
                style = Stroke(width = 2.4f, cap = StrokeCap.Round)
            )
        }

        // 4. Sculpted Ancient Gnarled Trunk + Glowing Heartwood Runes/Sap Veins
        trunkPath.reset()
        trunkPath.moveTo(w * 0.40f, h * 0.90f)
        trunkPath.cubicTo(
            w * 0.45f, h * 0.77f,
            w * 0.47f, h * 0.62f,
            w * 0.46f, h * 0.42f
        )
        trunkPath.lineTo(w * 0.54f, h * 0.42f)
        trunkPath.cubicTo(
            w * 0.53f, h * 0.62f,
            w * 0.55f, h * 0.77f,
            w * 0.61f, h * 0.90f
        )
        trunkPath.close()

        drawPath(
            path = trunkPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF2F2A42), Color(0xFF211E30), Color(0xFF131722)),
                startY = h * 0.40f,
                endY = h * 0.91f
            )
        )

        // Moonlit bark rim on left & glowing ascending sap veins inside trunk
        branchPath.reset()
        branchPath.moveTo(w * 0.475f, h * 0.87f)
        branchPath.cubicTo(w * 0.495f, h * 0.72f, w * 0.485f, h * 0.58f, w * 0.495f, h * 0.43f)
        drawPath(
            path = branchPath,
            color = colors.accentPrimary.copy(alpha = 0.34f * sapPulse * lightingIntensity),
            style = Stroke(width = 3.0f, cap = StrokeCap.Round)
        )
        branchPath.reset()
        branchPath.moveTo(w * 0.528f, h * 0.88f)
        branchPath.cubicTo(w * 0.508f, h * 0.73f, w * 0.518f, h * 0.58f, w * 0.510f, h * 0.44f)
        drawPath(
            path = branchPath,
            color = colors.glowGold.copy(alpha = 0.24f * sapPulse * lightingIntensity),
            style = Stroke(width = 2.0f, cap = StrokeCap.Round)
        )

        // 5. Animated Swaying Fantasy Branches + Branching Secondary Twigs + Glow Veins
        ancientTreeBranches.forEachIndexed { idx, branch ->
            val swayX = if (reduceMotion) 0f else sin(swayPhase + branch.phaseOffset) * 11f * branch.swayFactor
            val swayY = if (reduceMotion) 0f else cos(swayPhase * 0.8f + branch.phaseOffset) * 4.5f * branch.swayFactor

            val start = Offset(w * branch.startX, h * branch.startY)
            val ctrl = Offset(w * branch.ctrlX + swayX * 0.45f, h * branch.ctrlY + swayY * 0.45f)
            val end = Offset(w * branch.endX + swayX, h * branch.endY + swayY)

            branchPath.reset()
            branchPath.moveTo(start.x, start.y)
            branchPath.quadraticTo(ctrl.x, ctrl.y, end.x, end.y)

            // Outer bark shadow
            drawPath(
                path = branchPath,
                color = Color(0xFF272338),
                style = Stroke(width = branch.thickness, cap = StrokeCap.Round)
            )
            // Luminous pulsing sap vein along branch core
            val veinPulse = 0.58f + 0.42f * sin(swayPhase * 1.4f + idx * 0.7f)
            drawPath(
                path = branchPath,
                color = colors.accentSecondary.copy(alpha = 0.36f * veinPulse * lightingIntensity),
                style = Stroke(width = (branch.thickness * 0.24f).coerceAtLeast(2.2f), cap = StrokeCap.Round)
            )
            // Delicate golden-lilac bud glow at tip
            drawCircle(
                color = colors.glowGold.copy(alpha = 0.22f * veinPulse * lightingIntensity),
                radius = 12f,
                center = end
            )
            drawCircle(
                color = colors.accentSecondary.copy(alpha = 0.65f * veinPulse),
                radius = 3.2f,
                center = end
            )

            // Small secondary offshoot twig + leaf buds
            val twigStart = Offset((ctrl.x + end.x) * 0.5f, (ctrl.y + end.y) * 0.5f)
            val dirX = if (branch.endX < 0.5f) -1f else 1f
            val twigEnd = Offset(twigStart.x + dirX * w * 0.045f + swayX * 0.3f, twigStart.y - h * 0.035f)
            twigPath.reset()
            twigPath.moveTo(twigStart.x, twigStart.y)
            twigPath.quadraticTo(
                (twigStart.x + twigEnd.x) * 0.5f,
                twigStart.y - h * 0.01f,
                twigEnd.x,
                twigEnd.y
            )
            drawPath(
                path = twigPath,
                color = Color(0xFF2D2840),
                style = Stroke(width = (branch.thickness * 0.42f).coerceAtLeast(3.5f), cap = StrokeCap.Round)
            )
            drawPath(
                path = twigPath,
                color = colors.accentPrimary.copy(alpha = 0.28f * veinPulse),
                style = Stroke(width = 1.4f, cap = StrokeCap.Round)
            )
        }

        // 6. Floating Bioluminescent Leaves Drifting Through Canopy & Air
        floatingLeaves.forEach { leaf ->
            val cycleY = (leaf.startY + leafDriftProgress * leaf.speed) % 0.92f
            val sway = sin((leafDriftProgress * 2f * PI * leaf.speed + leaf.phase).toDouble()).toFloat()
            val cx = ((leaf.startX + sway * leaf.swayAmp + leafDriftProgress * 0.07f) % 0.94f) * w
            val cy = (0.14f + cycleY) * h
            val angle = sway * 55f + leaf.phase * 32f
            val tumbleScale = (0.35f + 0.65f * abs(cos((leafDriftProgress * 3.2f * PI + leaf.phase).toDouble()))).toFloat()
            val alpha = (0.28f + 0.48f * sin((cycleY / 0.92f) * PI).toFloat()) * leaf.depth.coerceAtMost(1f)
            val leafTint = if (leaf.tintGold) colors.glowGold else Color(0xFF69AE96)
            val center = Offset(cx, cy)

            rotate(degrees = angle, pivot = center) {
                scale(scaleX = tumbleScale, scaleY = 1f, pivot = center) {
                    leafPath.reset()
                    leafPath.moveTo(cx, cy - leaf.size)
                    leafPath.quadraticTo(cx + leaf.size * 0.72f, cy, cx, cy + leaf.size)
                    leafPath.quadraticTo(cx - leaf.size * 0.72f, cy, cx, cy - leaf.size)
                    leafPath.close()
                    drawPath(
                        path = leafPath,
                        color = leafTint.copy(alpha = alpha.coerceIn(0.10f, 0.78f))
                    )
                    drawLine(
                        color = Color.White.copy(alpha = alpha * 0.35f),
                        start = Offset(cx, cy - leaf.size * 0.7f),
                        end = Offset(cx, cy + leaf.size * 0.68f),
                        strokeWidth = 0.9f
                    )
                }
            }
        }
    }
}
