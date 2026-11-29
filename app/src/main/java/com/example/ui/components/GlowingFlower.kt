package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GardenTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

fun flowerLifecycleStageLabel(growthProgress: Float): String = when {
    growthProgress < 0.08f -> "Planting seed…"
    growthProgress < 0.24f -> "Seed falling softly…"
    growthProgress < 0.38f -> "Sprout emerging…"
    growthProgress < 0.62f -> "Growing stem & leaves…"
    growthProgress < 0.86f -> "Revealing petals…"
    else -> "Glowing in full bloom"
}

/**
 * Draws a bioluminescent flower with a complete 6-stage lifecycle (growthProgress 0f..1f)
 * and a multi-phase Let It Float transformation into a glowing star (releaseProgress 0f..1f):
 *
 * Lifecycle (growthProgress 0f..1f):
 * 1. 0.00..0.08: Seed planted at sky point with golden target aura
 * 2. 0.06..0.24: Seed falling with stardust trail onto mossy soil
 * 3. 0.22..0.38: Soil impact ripple & tender cotyledon sprouts emerging
 * 4. 0.34..0.64: Curved stem growing upward with dual veined leaves & bud
 * 5. 0.58..0.88: Layered petals opening with calyx & golden stamen
 * 6. 0.78..1.00: Bioluminescent pollen particles rising around the bloom
 *
 * Let It Float (releaseProgress 0f..1f):
 * - 0.00..0.38: Ground farewell ripple & stem gently fading away
 * - 0.04..0.72: Leaves detach and drift sideways/downward with tumbling sway
 * - 0.10..0.90: Ascending stardust trail beneath the rising flower
 * - 0.35..1.00: Blossom morphs smoothly into a radiant 8-ray glowing star
 */
@Composable
fun GlowingFlower(
    petalColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    growthProgress: Float = 1f,
    releaseProgress: Float = 0f,
    petalCount: Int = 6,
    isHighlighted: Boolean = false,
    reduceMotion: Boolean = false,
    swayOffset: Float = 0f
) {
    val colors = GardenTheme.colors
    val isForeground = rememberIsAppForeground()
    val animate = isForeground && !reduceMotion

    val transition = rememberInfiniteTransition(label = "flower_sway")
    val swayPhase by if (animate) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sway_angle"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    // Reusable Path objects to eliminate per-frame allocations on mid-range devices
    val stemPath = remember { Path() }
    val leafPath = remember { Path() }
    val petalPath = remember { Path() }
    val starPath = remember { Path() }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val base = Offset(w * 0.5f, h * 0.90f)
        val rp = releaseProgress.coerceIn(0f, 1f)
        val p = growthProgress.coerceIn(0f, 1f)
        val swayDeg = if (reduceMotion) 0f else sin(swayPhase + swayOffset) * (4.2f * (1f - rp * 0.6f))

        // Subtle mossy base shadow
        if (rp < 0.35f) {
            val baseAlpha = 0.30f * (1f - (rp / 0.35f))
            drawOval(
                color = colors.pondDeep.copy(alpha = baseAlpha),
                topLeft = Offset(base.x - w * 0.22f, base.y - h * 0.03f),
                size = Size(w * 0.44f, h * 0.07f)
            )
        }

        // Farewell launch ripple when Let It Float begins
        if (rp in 0.001f..0.38f) {
            val rippleT = (rp / 0.38f).coerceIn(0f, 1f)
            val rx = w * (0.14f + rippleT * 0.34f)
            val ry = h * (0.04f + rippleT * 0.10f)
            drawOval(
                color = colors.glowGold.copy(alpha = (1f - rippleT) * 0.65f),
                topLeft = Offset(base.x - rx, base.y - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 1.6f)
            )
        }

        // STAGE 1 & 2: Seed Planted + Seed Falling with Stardust Trail (0.00..0.24)
        if (p < 0.25f && rp == 0f) {
            val appearAlpha = (p / 0.06f).coerceIn(0f, 1f)
            val fallT = ((p - 0.05f) / 0.19f).coerceIn(0f, 1f)
            val easedFall = fallT * fallT // gentle gravity acceleration
            val seedY = h * 0.12f + (base.y - h * 0.12f) * easedFall
            val seedX = base.x + sin(fallT * PI.toFloat() * 1.5f) * w * 0.035f * (1f - fallT)
            val seedCenter = Offset(seedX, seedY)

            // Ground aim glow while waiting/falling
            drawOval(
                color = colors.glowGold.copy(alpha = 0.24f * appearAlpha),
                topLeft = Offset(base.x - w * 0.16f, base.y - h * 0.025f),
                size = Size(w * 0.32f, h * 0.055f),
                style = Stroke(width = 1.2f)
            )

            // Falling stardust trail
            if (fallT > 0.04f) {
                for (tIdx in 1..4) {
                    val trailT = (fallT - tIdx * 0.05f).coerceAtLeast(0f)
                    val ty = h * 0.12f + (base.y - h * 0.12f) * (trailT * trailT)
                    val tx = base.x + sin(trailT * PI.toFloat() * 1.5f) * w * 0.035f
                    drawCircle(
                        color = colors.accentSecondary.copy(alpha = (0.55f - tIdx * 0.11f) * appearAlpha),
                        radius = w * (0.026f - tIdx * 0.004f),
                        center = Offset(tx, ty)
                    )
                }
            }

            // Glowing seed body + soft aura
            drawCircle(
                color = colors.glowGold.copy(alpha = 0.25f * appearAlpha),
                radius = w * 0.11f,
                center = seedCenter
            )
            drawOval(
                color = colors.glowGold.copy(alpha = 0.95f * appearAlpha),
                topLeft = Offset(seedCenter.x - w * 0.038f, seedCenter.y - h * 0.046f),
                size = Size(w * 0.076f, h * 0.092f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.85f * appearAlpha),
                radius = w * 0.018f,
                center = Offset(seedCenter.x - w * 0.01f, seedCenter.y - h * 0.015f)
            )
        }

        // STAGE 3a: Soil Impact Ripple & Dust Burst (0.21..0.39)
        if (p in 0.21f..0.40f && rp == 0f) {
            val burstT = ((p - 0.21f) / 0.19f).coerceIn(0f, 1f)
            drawOval(
                color = colors.glowGold.copy(alpha = (1f - burstT) * 0.6f),
                topLeft = Offset(base.x - w * (0.08f + 0.24f * burstT), base.y - h * 0.035f),
                size = Size(w * (0.16f + 0.48f * burstT), h * 0.07f),
                style = Stroke(width = 1.4f)
            )
            for (i in 0 until 6) {
                val angle = -PI * (0.14 + i * 0.145)
                val dist = w * 0.24f * burstT
                val px = base.x + cos(angle).toFloat() * dist
                val py = base.y + sin(angle).toFloat() * dist
                drawCircle(
                    color = colors.glowGold.copy(alpha = (1f - burstT) * 0.85f),
                    radius = w * 0.025f,
                    center = Offset(px, py)
                )
            }
        }

        // STAGE 3b: Tender Sprout Emerging (0.23..0.48, gently subsumed as stem rises)
        if (p >= 0.23f && rp < 0.30f) {
            val emergeT = ((p - 0.23f) / 0.15f).coerceIn(0f, 1f)
            val sproutFade = (1f - ((p - 0.42f) / 0.16f).coerceIn(0f, 1f)) * (1f - (rp / 0.30f))
            if (sproutFade > 0.01f) {
                val sproutH = h * 0.11f * emergeT
                drawSproutLeaf(
                    path = leafPath,
                    origin = base,
                    dx = -w * 0.10f * emergeT,
                    dy = -sproutH,
                    color = Color(0xFF5FA58B).copy(alpha = 0.92f * sproutFade)
                )
                drawSproutLeaf(
                    path = leafPath,
                    origin = base,
                    dx = w * 0.10f * emergeT,
                    dy = -sproutH,
                    color = Color(0xFF5FA58B).copy(alpha = 0.92f * sproutFade)
                )
            }
        }

        // STAGE 4, 5, 6 & LET IT FLOAT TRANSFORMATION
        if (p >= 0.32f) {
            val rawStemT = ((p - 0.32f) / 0.30f).coerceIn(0f, 1f)
            val stemT = 1f - (1f - rawStemT).pow(2) // smooth cubic-like ease-out
            val stemAlpha = if (rp > 0f) (1f - ((rp - 0.04f) / 0.32f).coerceIn(0f, 1f)) else 1f
            val leafDriftT = if (rp > 0f) ((rp - 0.04f) / 0.68f).coerceIn(0f, 1f) else 0f

            rotate(degrees = swayDeg, pivot = base) {
                val topY = base.y - h * 0.52f * stemT
                val stemTop = Offset(base.x + w * 0.03f * stemT, topY)

                // Stem fades gently when flower rises in Let It Float
                if (stemAlpha > 0.02f) {
                    stemPath.reset()
                    stemPath.moveTo(base.x, base.y)
                    stemPath.quadraticTo(
                        base.x - w * 0.075f * stemT,
                        (base.y + topY) * 0.52f,
                        stemTop.x,
                        stemTop.y
                    )
                    drawPath(
                        path = stemPath,
                        color = Color(0xFF4F8773).copy(alpha = stemAlpha),
                        style = Stroke(width = w * 0.048f, cap = StrokeCap.Round)
                    )
                    // Subtle moonlit highlight along stem
                    drawPath(
                        path = stemPath,
                        color = Color(0xFF83BFA8).copy(alpha = 0.35f * stemAlpha),
                        style = Stroke(width = w * 0.016f, cap = StrokeCap.Round)
                    )
                }

                // Side Leaves: unfold during stem growth, detach & drift away during Let It Float
                val leftLeafGrowth = ((p - 0.42f) / 0.16f).coerceIn(0f, 1f)
                val rightLeafGrowth = ((p - 0.48f) / 0.16f).coerceIn(0f, 1f)
                val leafDriftAlpha = (1f - leafDriftT).coerceIn(0f, 1f)

                if (leftLeafGrowth > 0.01f && leafDriftAlpha > 0.01f) {
                    val anchorL = Offset(base.x - w * 0.015f, base.y - h * 0.19f * stemT)
                    val driftOffsetL = Offset(
                        x = -w * 0.44f * leafDriftT + sin(leafDriftT * 9f) * w * 0.05f,
                        y = h * 0.25f * leafDriftT
                    )
                    val originL = anchorL + driftOffsetL
                    rotate(degrees = -leafDriftT * 110f, pivot = originL) {
                        drawSproutLeaf(
                            path = leafPath,
                            origin = originL,
                            dx = -w * 0.20f * leftLeafGrowth,
                            dy = -h * 0.095f * leftLeafGrowth,
                            color = Color(0xFF3E6F60).copy(alpha = 0.94f * leafDriftAlpha)
                        )
                    }
                }

                if (rightLeafGrowth > 0.01f && leafDriftAlpha > 0.01f) {
                    val anchorR = Offset(base.x + w * 0.015f, base.y - h * 0.28f * stemT)
                    val driftOffsetR = Offset(
                        x = w * 0.46f * leafDriftT + cos(leafDriftT * 8f) * w * 0.05f,
                        y = h * 0.22f * leafDriftT
                    )
                    val originR = anchorR + driftOffsetR
                    rotate(degrees = leafDriftT * 125f, pivot = originR) {
                        drawSproutLeaf(
                            path = leafPath,
                            origin = originR,
                            dx = w * 0.20f * rightLeafGrowth,
                            dy = -h * 0.088f * rightLeafGrowth,
                            color = Color(0xFF477D6C).copy(alpha = 0.94f * leafDriftAlpha)
                        )
                    }
                }

                // Extra fluttering small leaf wisps during Let It Float detachment
                if (rp in 0.06f..0.76f) {
                    val wispT = ((rp - 0.06f) / 0.70f).coerceIn(0f, 1f)
                    val wispAlpha = sin(wispT * PI).toFloat() * 0.75f
                    val wisp1 = Offset(
                        stemTop.x - w * (0.14f + 0.34f * wispT),
                        stemTop.y + h * (0.18f + 0.22f * wispT)
                    )
                    rotate(degrees = -40f - wispT * 140f, pivot = wisp1) {
                        drawSproutLeaf(
                            path = leafPath,
                            origin = wisp1,
                            dx = -w * 0.11f,
                            dy = -h * 0.05f,
                            color = colors.accentSecondary.copy(alpha = wispAlpha * 0.7f)
                        )
                    }
                    val wisp2 = Offset(
                        stemTop.x + w * (0.12f + 0.30f * wispT),
                        stemTop.y + h * (0.24f + 0.20f * wispT)
                    )
                    rotate(degrees = 35f + wispT * 130f, pivot = wisp2) {
                        drawSproutLeaf(
                            path = leafPath,
                            origin = wisp2,
                            dx = w * 0.10f,
                            dy = -h * 0.045f,
                            color = Color(0xFF5FA58B).copy(alpha = wispAlpha)
                        )
                    }
                }

                // Stage 4b: Closed Flower Bud before petals open (0.50..0.66)
                if (p in 0.50f..0.68f && rp == 0f) {
                    val budGrow = ((p - 0.50f) / 0.10f).coerceIn(0f, 1f)
                    val budFade = 1f - ((p - 0.60f) / 0.08f).coerceIn(0f, 1f)
                    drawOval(
                        color = petalColor.copy(alpha = 0.85f * budGrow * budFade),
                        topLeft = Offset(stemTop.x - w * 0.048f * budGrow, stemTop.y - h * 0.08f * budGrow),
                        size = Size(w * 0.096f * budGrow, h * 0.11f * budGrow)
                    )
                }

                // STAGE 5: Reveal the Petals + Morph to Star in Let It Float
                if (p >= 0.58f) {
                    val rawBloomT = ((p - 0.58f) / 0.30f).coerceIn(0f, 1f)
                    val bloomT = 1f - (1f - rawBloomT).pow(2)
                    val morphT = if (rp > 0f) ((rp - 0.35f) / 0.45f).coerceIn(0f, 1f) else 0f
                    val petalAlpha = (1f - morphT * 0.88f).coerceIn(0f, 1f)
                    val activePetalColor = lerp(petalColor, colors.glowGold, morphT)

                    // Multi-ring soft bioluminescent halo (zero Shader allocation)
                    val haloMult = 1f + morphT * 0.55f + (if (isHighlighted) 0.22f else 0f)
                    drawCircle(
                        color = activePetalColor.copy(alpha = 0.12f * bloomT * haloMult),
                        radius = w * 0.42f * bloomT * haloMult,
                        center = stemTop
                    )
                    drawCircle(
                        color = activePetalColor.copy(alpha = 0.24f * bloomT * haloMult),
                        radius = w * 0.27f * bloomT * haloMult,
                        center = stemTop
                    )

                    if (petalAlpha > 0.02f) {
                        val petalLen = w * 0.245f * bloomT * (1f - morphT * 0.35f)
                        val petalWid = w * 0.118f * bloomT * (1f - morphT * 0.55f)
                        val unfurlSpin = (1f - bloomT) * 20f + morphT * 36f

                        for (i in 0 until petalCount) {
                            val deg = (360f / petalCount) * i + unfurlSpin
                            rotate(degrees = deg, pivot = stemTop) {
                                petalPath.reset()
                                petalPath.moveTo(stemTop.x, stemTop.y)
                                petalPath.quadraticTo(
                                    stemTop.x + petalWid,
                                    stemTop.y - petalLen * 0.56f,
                                    stemTop.x,
                                    stemTop.y - petalLen
                                )
                                petalPath.quadraticTo(
                                    stemTop.x - petalWid,
                                    stemTop.y - petalLen * 0.56f,
                                    stemTop.x,
                                    stemTop.y
                                )
                                petalPath.close()
                                drawPath(
                                    path = petalPath,
                                    color = activePetalColor.copy(alpha = 0.90f * petalAlpha)
                                )
                                // Soft inner petal highlight
                                drawLine(
                                    color = Color.White.copy(alpha = 0.34f * petalAlpha * bloomT),
                                    start = stemTop,
                                    end = Offset(stemTop.x, stemTop.y - petalLen * 0.72f),
                                    strokeWidth = 1.2f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        // Warm golden stamen center
                        drawCircle(
                            color = colors.glowGold.copy(alpha = 0.95f * bloomT * petalAlpha),
                            radius = w * 0.056f * bloomT,
                            center = stemTop
                        )
                    }

                    // STAGE 6: Bioluminescent Glowing Particles rising gently around bloom (0.78..1.00+)
                    if (p >= 0.78f && rp < 0.40f) {
                        val particleAlpha = ((p - 0.78f) / 0.22f).coerceIn(0f, 1f) * (1f - rp / 0.40f)
                        for (m in 0 until 7) {
                            val localPhase = (swayPhase / (2f * PI.toFloat()) + m * 0.143f) % 1f
                            val orbitX = sin(swayPhase + m * 1.4f) * w * (0.14f + (m % 3) * 0.06f)
                            val riseY = -h * (0.04f + localPhase * 0.34f)
                            val moteAlpha = sin(localPhase * PI).toFloat() * particleAlpha * 0.85f
                            val moteCenter = Offset(stemTop.x + orbitX, stemTop.y + riseY)
                            val moteColor = if (m % 2 == 0) colors.glowGold else colors.accentSecondary
                            drawCircle(
                                color = moteColor.copy(alpha = moteAlpha * 0.35f),
                                radius = w * 0.042f,
                                center = moteCenter
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = moteAlpha),
                                radius = w * 0.015f,
                                center = moteCenter
                            )
                        }
                    }

                    // LET IT FLOAT: Radiant 8-Ray Star Transformation & Ascending Stardust Trail
                    if (rp > 0.10f) {
                        // Trailing stardust sparkles falling below ascending flower
                        if (rp < 0.92f) {
                            val trailAlpha = sin(((rp - 0.10f) / 0.82f).coerceIn(0f, 1f) * PI).toFloat()
                            for (s in 0 until 6) {
                                val sx = stemTop.x + sin(rp * 14f + s * 1.3f) * w * 0.13f
                                val sy = stemTop.y + h * (0.10f + s * 0.075f)
                                val fade = (1f - s / 6f) * trailAlpha
                                drawCircle(
                                    color = colors.glowGold.copy(alpha = 0.55f * fade),
                                    radius = w * (0.026f - s * 0.002f),
                                    center = Offset(sx, sy)
                                )
                            }
                        }

                        // Morph into radiant glowing star (0.32..1.00)
                        if (rp >= 0.32f) {
                            val starT = ((rp - 0.32f) / 0.56f).coerceIn(0f, 1f)
                            val shimmer = 0.88f + 0.12f * sin(rp * 18f)
                            val starRadius = w * (0.10f + 0.28f * starT) * shimmer
                            val starInner = starRadius * 0.18f

                            // Luminous stellar corona
                            drawCircle(
                                color = colors.accentSecondary.copy(alpha = 0.24f * starT),
                                radius = starRadius * 1.45f,
                                center = stemTop
                            )
                            drawCircle(
                                color = colors.glowGold.copy(alpha = 0.45f * starT),
                                radius = starRadius * 0.85f,
                                center = stemTop
                            )

                            // 4-point primary sharp star + 4 diagonal light rays
                            rotate(degrees = rp * 35f, pivot = stemTop) {
                                starPath.reset()
                                starPath.moveTo(stemTop.x, stemTop.y - starRadius)
                                starPath.lineTo(stemTop.x + starInner, stemTop.y - starInner)
                                starPath.lineTo(stemTop.x + starRadius, stemTop.y)
                                starPath.lineTo(stemTop.x + starInner, stemTop.y + starInner)
                                starPath.lineTo(stemTop.x, stemTop.y + starRadius)
                                starPath.lineTo(stemTop.x - starInner, stemTop.y + starInner)
                                starPath.lineTo(stemTop.x - starRadius, stemTop.y)
                                starPath.lineTo(stemTop.x - starInner, stemTop.y - starInner)
                                starPath.close()
                                drawPath(
                                    path = starPath,
                                    color = colors.glowGold.copy(alpha = 0.96f * starT)
                                )

                                // Diagonal flare rays
                                val diag = starRadius * 0.52f
                                drawLine(
                                    color = Color.White.copy(alpha = 0.80f * starT),
                                    start = Offset(stemTop.x - diag, stemTop.y - diag),
                                    end = Offset(stemTop.x + diag, stemTop.y + diag),
                                    strokeWidth = w * 0.022f,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = Color.White.copy(alpha = 0.80f * starT),
                                    start = Offset(stemTop.x + diag, stemTop.y - diag),
                                    end = Offset(stemTop.x - diag, stemTop.y + diag),
                                    strokeWidth = w * 0.022f,
                                    cap = StrokeCap.Round
                                )
                            }

                            // Crisp starlight white core
                            drawCircle(
                                color = Color.White.copy(alpha = 0.98f * starT),
                                radius = w * 0.052f * starT,
                                center = stemTop
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawSproutLeaf(
    path: Path,
    origin: Offset,
    dx: Float,
    dy: Float,
    color: Color
) {
    path.reset()
    path.moveTo(origin.x, origin.y)
    path.quadraticTo(
        origin.x + dx * 0.72f,
        origin.y + dy * 1.38f,
        origin.x + dx,
        origin.y + dy
    )
    path.quadraticTo(
        origin.x + dx * 0.28f,
        origin.y - dy * 0.18f,
        origin.x,
        origin.y
    )
    path.close()
    drawPath(path = path, color = color)

    // Delicate lighter leaf mid-vein
    drawLine(
        color = Color.White.copy(alpha = color.alpha * 0.22f),
        start = origin,
        end = Offset(origin.x + dx * 0.78f, origin.y + dy * 0.78f),
        strokeWidth = 1f,
        cap = StrokeCap.Round
    )
}
