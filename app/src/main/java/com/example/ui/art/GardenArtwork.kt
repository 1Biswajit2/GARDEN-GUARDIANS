package com.example.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.model.MonsterType
import com.example.game.model.PlantType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val OutlineInk = Color(0xFF2B1B12)

@Composable
fun PlantPortrait(
    type: PlantType,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    animTime: Float = 0f
) {
    Canvas(modifier = modifier.size(size)) {
        drawPlantCharacter(
            type = type,
            center = Offset(this.size.width * 0.5f, this.size.height * 0.56f),
            radius = this.size.minDimension * 0.34f,
            time = animTime,
            recoil = 0f,
            hitFlash = 0f,
            hpRatio = 1f,
            armProgress = 0f
        )
    }
}

@Composable
fun MonsterPortrait(
    type: MonsterType,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    animTime: Float = 0f
) {
    Canvas(modifier = modifier.size(size)) {
        drawMonsterCharacter(
            type = type,
            center = Offset(this.size.width * 0.5f, this.size.height * 0.58f),
            radius = this.size.minDimension * 0.34f,
            walkPhase = animTime * 3.5f,
            hasArmor = type.armorHp > 0f,
            shieldRatio = if (type.shieldHp > 0f) 1f else 0f,
            chilled = false,
            hitFlash = 0f,
            enraged = false
        )
    }
}

fun DrawScope.drawPlantCharacter(
    type: PlantType,
    center: Offset,
    radius: Float,
    time: Float,
    recoil: Float,
    hitFlash: Float,
    hpRatio: Float,
    armProgress: Float
) {
    val sway = sin(time * 3.2f) * radius * 0.08f
    val bob = sin(time * 4.5f) * radius * 0.05f
    val recoilX = -recoil * radius * 0.24f
    val strokeW = (radius * 0.11f).coerceAtLeast(1.8f)

    // Soft ground shadow
    drawOval(
        color = Color(0x44000000),
        topLeft = Offset(center.x - radius * 0.85f, center.y + radius * 0.62f),
        size = Size(radius * 1.7f, radius * 0.44f)
    )

    val headCenter = Offset(center.x + sway + recoilX, center.y - radius * 0.12f + bob)

    when (type) {
        PlantType.SUN_BLOOM -> {
            // Leaf collar
            drawLeafPair(center, radius, Color(0xFF43A047), strokeW)
            // Golden petals
            val petalCount = 10
            val pulse = 1f + sin(time * 4f) * 0.06f + recoil * 0.22f
            for (i in 0 until petalCount) {
                val angleDeg = i * (360f / petalCount) + time * 14f
                rotate(angleDeg, pivot = headCenter) {
                    drawOval(
                        color = if (i % 2 == 0) Color(0xFFFFCA28) else Color(0xFFFFB300),
                        topLeft = Offset(headCenter.x - radius * 0.24f * pulse, headCenter.y - radius * 1.12f * pulse),
                        size = Size(radius * 0.48f * pulse, radius * 0.62f * pulse)
                    )
                    drawOval(
                        color = OutlineInk,
                        topLeft = Offset(headCenter.x - radius * 0.24f * pulse, headCenter.y - radius * 1.12f * pulse),
                        size = Size(radius * 0.48f * pulse, radius * 0.62f * pulse),
                        style = Stroke(width = strokeW * 0.7f)
                    )
                }
            }
            // Warm glowing center face
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFFF59D), Color(0xFFFFA000), Color(0xFFE65100)),
                    center = Offset(headCenter.x - radius * 0.15f, headCenter.y - radius * 0.15f),
                    radius = radius * 0.9f
                ),
                radius = radius * 0.68f,
                center = headCenter
            )
            drawCircle(OutlineInk, radius * 0.68f, headCenter, style = Stroke(strokeW))
            drawCuteFace(headCenter, radius * 0.65f, happy = true)
        }

        PlantType.PEA_SPROUT -> {
            // Stem & basal leaves
            drawLeafPair(center, radius, Color(0xFF2E7D32), strokeW)
            drawLine(
                color = Color(0xFF43A047),
                start = Offset(center.x, center.y + radius * 0.62f),
                end = headCenter,
                strokeWidth = radius * 0.34f,
                cap = StrokeCap.Round
            )
            // Seed cannon snout pointing right
            val snoutRectTop = headCenter.y - radius * 0.28f
            val snoutLeft = headCenter.x + radius * 0.28f
            drawRoundRect(
                color = Color(0xFF66BB6A),
                topLeft = Offset(snoutLeft, snoutRectTop),
                size = Size(radius * 0.84f, radius * 0.56f),
                cornerRadius = CornerRadius(radius * 0.22f, radius * 0.22f)
            )
            drawRoundRect(
                color = OutlineInk,
                topLeft = Offset(snoutLeft, snoutRectTop),
                size = Size(radius * 0.84f, radius * 0.56f),
                cornerRadius = CornerRadius(radius * 0.22f, radius * 0.22f),
                style = Stroke(strokeW)
            )
            // Muzzle opening
            drawOval(
                color = Color(0xFF1B5E20),
                topLeft = Offset(snoutLeft + radius * 0.66f, snoutRectTop + radius * 0.1f),
                size = Size(radius * 0.2f, radius * 0.36f)
            )
            // Round sprout head
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFA5D6A7), Color(0xFF43A047), Color(0xFF1B5E20)),
                    center = Offset(headCenter.x - radius * 0.2f, headCenter.y - radius * 0.25f),
                    radius = radius * 1.0f
                ),
                radius = radius * 0.72f,
                center = headCenter
            )
            drawCircle(OutlineInk, radius * 0.72f, headCenter, style = Stroke(strokeW))
            // Little top crest leaf
            rotate(-24f, pivot = Offset(headCenter.x - radius * 0.15f, headCenter.y - radius * 0.65f)) {
                drawOval(
                    color = Color(0xFF8BC34A),
                    topLeft = Offset(headCenter.x - radius * 0.45f, headCenter.y - radius * 1.1f),
                    size = Size(radius * 0.55f, radius * 0.32f)
                )
            }
            // Determined eye
            val eyePos = Offset(headCenter.x + radius * 0.16f, headCenter.y - radius * 0.12f)
            drawCircle(Color.White, radius * 0.20f, eyePos)
            drawCircle(OutlineInk, radius * 0.11f, Offset(eyePos.x + radius * 0.05f, eyePos.y))
            drawCircle(Color.White, radius * 0.045f, Offset(eyePos.x + radius * 0.08f, eyePos.y - radius * 0.04f))
        }

        PlantType.FROST_LILY -> {
            drawLeafPair(center, radius, Color(0xFF00838F), strokeW)
            // Ice crystal petals
            for (i in 0 until 6) {
                val angle = i * 60f + sin(time * 2f) * 8f
                rotate(angle, pivot = headCenter) {
                    val path = Path().apply {
                        moveTo(headCenter.x, headCenter.y - radius * 1.12f)
                        lineTo(headCenter.x + radius * 0.28f, headCenter.y - radius * 0.35f)
                        lineTo(headCenter.x, headCenter.y)
                        lineTo(headCenter.x - radius * 0.28f, headCenter.y - radius * 0.35f)
                        close()
                    }
                    drawPath(path, color = if (i % 2 == 0) Color(0xFF81D4FA) else Color(0xFF29B6F6))
                    drawPath(path, color = OutlineInk, style = Stroke(strokeW * 0.7f))
                }
            }
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFE1F5FE), Color(0xFF29B6F6), Color(0xFF0277BD)),
                    center = Offset(headCenter.x - radius * 0.1f, headCenter.y - radius * 0.15f),
                    radius = radius * 0.85f
                ),
                radius = radius * 0.58f,
                center = headCenter
            )
            drawCircle(OutlineInk, radius * 0.58f, headCenter, style = Stroke(strokeW))
            drawCuteFace(headCenter, radius * 0.54f, happy = true)
        }

        PlantType.STONE_ROOT -> {
            // Sturdy mossy boulder body
            val bodyTop = center.y - radius * 0.86f
            val bodySize = Size(radius * 1.62f, radius * 1.62f)
            val bodyLeft = center.x - radius * 0.81f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF90A4AE), Color(0xFF607D8B), Color(0xFF455A64)),
                    startY = bodyTop,
                    endY = bodyTop + bodySize.height
                ),
                topLeft = Offset(bodyLeft, bodyTop),
                size = bodySize,
                cornerRadius = CornerRadius(radius * 0.45f, radius * 0.45f)
            )
            drawRoundRect(
                color = OutlineInk,
                topLeft = Offset(bodyLeft, bodyTop),
                size = bodySize,
                cornerRadius = CornerRadius(radius * 0.45f, radius * 0.45f),
                style = Stroke(strokeW)
            )
            // Moss crown on top
            drawOval(
                color = Color(0xFF66BB6A),
                topLeft = Offset(center.x - radius * 0.65f, bodyTop - radius * 0.12f),
                size = Size(radius * 1.3f, radius * 0.42f)
            )
            drawCuteFace(Offset(center.x, center.y + radius * 0.02f), radius * 0.65f, happy = hpRatio > 0.5f)
            // Progressive damage cracks
            if (hpRatio < 0.68f) {
                val crack = Path().apply {
                    moveTo(center.x - radius * 0.55f, center.y - radius * 0.45f)
                    lineTo(center.x - radius * 0.25f, center.y - radius * 0.15f)
                    lineTo(center.x - radius * 0.42f, center.y + radius * 0.12f)
                }
                drawPath(crack, OutlineInk, style = Stroke(strokeW * 0.9f, cap = StrokeCap.Round))
            }
            if (hpRatio < 0.35f) {
                val crack2 = Path().apply {
                    moveTo(center.x + radius * 0.52f, center.y - radius * 0.35f)
                    lineTo(center.x + radius * 0.22f, center.y + radius * 0.05f)
                    lineTo(center.x + radius * 0.48f, center.y + radius * 0.42f)
                }
                drawPath(crack2, OutlineInk, style = Stroke(strokeW * 1.0f, cap = StrokeCap.Round))
            }
        }

        PlantType.BOOM_BERRY -> {
            val swell = 1f + armProgress * 0.38f + sin(time * 16f) * 0.05f * armProgress
            val berryR = radius * 0.56f * swell
            val leftBerry = Offset(center.x - radius * 0.34f, center.y + radius * 0.12f)
            val rightBerry = Offset(center.x + radius * 0.34f, center.y + radius * 0.16f)

            // Connecting fiery vine stem
            drawLine(
                color = Color(0xFF2E7D32),
                start = Offset(leftBerry.x, leftBerry.y - berryR * 0.6f),
                end = Offset(center.x, center.y - radius * 0.78f),
                strokeWidth = strokeW * 1.4f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF2E7D32),
                start = Offset(rightBerry.x, rightBerry.y - berryR * 0.6f),
                end = Offset(center.x, center.y - radius * 0.78f),
                strokeWidth = strokeW * 1.4f,
                cap = StrokeCap.Round
            )
            // Sparkling fuse
            drawCircle(
                color = Color(0xFFFFEB3B),
                radius = radius * (0.22f + armProgress * 0.18f),
                center = Offset(center.x, center.y - radius * 0.85f)
            )
            // Twin crimson berries
            for (bPos in listOf(leftBerry, rightBerry)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFF8A65), Color(0xFFFF3D00), Color(0xFFB71C1C)),
                        center = Offset(bPos.x - berryR * 0.25f, bPos.y - berryR * 0.25f),
                        radius = berryR * 1.2f
                    ),
                    radius = berryR,
                    center = bPos
                )
                drawCircle(OutlineInk, berryR, bPos, style = Stroke(strokeW))
                drawCuteFace(bPos, berryR * 0.75f, happy = false)
            }
        }

        PlantType.LASER_FERN -> {
            // Sweeping emerald-teal fronds
            for (angle in listOf(-52f, -24f, 0f, 24f, 52f)) {
                rotate(angle + sway * 0.4f, pivot = Offset(center.x, center.y + radius * 0.55f)) {
                    val frond = Path().apply {
                        moveTo(center.x, center.y + radius * 0.55f)
                        quadraticTo(
                            center.x - radius * 0.24f,
                            center.y - radius * 0.35f,
                            center.x,
                            center.y - radius * 1.05f
                        )
                        quadraticTo(
                            center.x + radius * 0.24f,
                            center.y - radius * 0.35f,
                            center.x,
                            center.y + radius * 0.55f
                        )
                        close()
                    }
                    drawPath(frond, color = Color(0xFF00897B))
                    drawPath(frond, color = OutlineInk, style = Stroke(strokeW * 0.65f))
                }
            }
            // Glowing arcane orb core
            val orbCenter = Offset(headCenter.x + radius * 0.1f, headCenter.y)
            val glowR = radius * (0.56f + sin(time * 6f) * 0.05f + recoil * 0.25f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFFFFFF), Color(0xFF00E676), Color(0x0000E676)),
                    center = orbCenter,
                    radius = glowR * 1.55f
                ),
                radius = glowR * 1.55f,
                center = orbCenter
            )
            drawCircle(
                color = Color(0xFF69F0AE),
                radius = radius * 0.48f,
                center = orbCenter
            )
            drawCircle(OutlineInk, radius * 0.48f, orbCenter, style = Stroke(strokeW))
            drawCircle(Color.White, radius * 0.16f, Offset(orbCenter.x + radius * 0.1f, orbCenter.y - radius * 0.1f))
        }
    }

    // White hit flash overlay when bitten
    if (hitFlash > 0.05f) {
        drawCircle(
            color = Color.White.copy(alpha = (hitFlash * 0.48f).coerceIn(0f, 0.5f)),
            radius = radius * 0.92f,
            center = headCenter
        )
    }
}

private fun DrawScope.drawLeafPair(center: Offset, radius: Float, leafColor: Color, strokeW: Float) {
    val base = Offset(center.x, center.y + radius * 0.6f)
    rotate(-28f, pivot = base) {
        drawOval(
            color = leafColor,
            topLeft = Offset(base.x - radius * 0.92f, base.y - radius * 0.28f),
            size = Size(radius * 0.92f, radius * 0.44f)
        )
        drawOval(
            color = OutlineInk,
            topLeft = Offset(base.x - radius * 0.92f, base.y - radius * 0.28f),
            size = Size(radius * 0.92f, radius * 0.44f),
            style = Stroke(strokeW * 0.75f)
        )
    }
    rotate(28f, pivot = base) {
        drawOval(
            color = leafColor,
            topLeft = Offset(base.x, base.y - radius * 0.28f),
            size = Size(radius * 0.92f, radius * 0.44f)
        )
        drawOval(
            color = OutlineInk,
            topLeft = Offset(base.x, base.y - radius * 0.28f),
            size = Size(radius * 0.92f, radius * 0.44f),
            style = Stroke(strokeW * 0.75f)
        )
    }
}

private fun DrawScope.drawCuteFace(center: Offset, r: Float, happy: Boolean) {
    val eyeOffsetX = r * 0.34f
    val eyeY = center.y - r * 0.12f
    for (dir in listOf(-1f, 1f)) {
        val ex = center.x + dir * eyeOffsetX
        drawCircle(OutlineInk, r * 0.15f, Offset(ex, eyeY))
        drawCircle(Color.White, r * 0.055f, Offset(ex - r * 0.04f, eyeY - r * 0.04f))
    }
    // Rosy cheeks
    drawCircle(Color(0x66FF5252), r * 0.13f, Offset(center.x - r * 0.5f, center.y + r * 0.12f))
    drawCircle(Color(0x66FF5252), r * 0.13f, Offset(center.x + r * 0.5f, center.y + r * 0.12f))
    // Smile or fierce mouth
    val mouth = Path().apply {
        moveTo(center.x - r * 0.24f, center.y + r * 0.18f)
        if (happy) {
            quadraticTo(center.x, center.y + r * 0.44f, center.x + r * 0.24f, center.y + r * 0.18f)
        } else {
            quadraticTo(center.x, center.y + r * 0.02f, center.x + r * 0.24f, center.y + r * 0.18f)
        }
    }
    drawPath(mouth, OutlineInk, style = Stroke(width = (r * 0.11f).coerceAtLeast(1.5f), cap = StrokeCap.Round))
}

fun DrawScope.drawMonsterCharacter(
    type: MonsterType,
    center: Offset,
    radius: Float,
    walkPhase: Float,
    hasArmor: Boolean,
    shieldRatio: Float,
    chilled: Boolean,
    hitFlash: Float,
    enraged: Boolean
) {
    val scale = when (type) {
        MonsterType.GIANT_ROOT_EATER -> 1.24f
        MonsterType.SHADOW_BOSS -> 1.42f
        MonsterType.FOREST_RUNNER -> 0.94f
        else -> 1.0f
    }
    val r = radius * scale
    val waddle = sin(walkPhase) * r * 0.09f
    val bob = abs(sin(walkPhase)) * r * 0.1f
    val strokeW = (r * 0.1f).coerceAtLeast(1.8f)

    // Ground shadow
    drawOval(
        color = Color(0x50000000),
        topLeft = Offset(center.x - r * 0.85f, center.y + r * 0.62f),
        size = Size(r * 1.7f, r * 0.42f)
    )

    val bodyCenter = Offset(center.x + waddle * 0.35f, center.y - r * 0.08f - bob)

    // Boss shadow aura
    if (type == MonsterType.SHADOW_BOSS) {
        val auraColor = if (enraged) Color(0x88FF1744) else Color(0x887E57C2)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(auraColor, Color.Transparent),
                center = bodyCenter,
                radius = r * 1.45f
            ),
            radius = r * 1.45f,
            center = bodyCenter
        )
    }

    val primaryBody = when (type) {
        MonsterType.MUD_WALKER -> Color(0xFF795548)
        MonsterType.FOREST_RUNNER -> Color(0xFF558B2F)
        MonsterType.IRON_HELMET -> Color(0xFF6D4C41)
        MonsterType.SHIELD_MONSTER -> Color(0xFF4E342E)
        MonsterType.GIANT_ROOT_EATER -> Color(0xFF3E4A26)
        MonsterType.SHADOW_BOSS -> if (enraged) Color(0xFF4A148C) else Color(0xFF281848)
    }
    val bodyColor = if (chilled) Color(0xFF4FC3F7).copy(alpha = 0.85f) else primaryBody

    // Feet waddling
    val leftFootX = center.x - r * 0.36f + sin(walkPhase) * r * 0.18f
    val rightFootX = center.x + r * 0.30f - sin(walkPhase) * r * 0.18f
    drawOval(OutlineInk, Offset(leftFootX - r * 0.22f, center.y + r * 0.46f), Size(r * 0.44f, r * 0.26f))
    drawOval(OutlineInk, Offset(rightFootX - r * 0.22f, center.y + r * 0.46f), Size(r * 0.44f, r * 0.26f))

    // Torso / Body silhouette
    val torsoTop = bodyCenter.y - r * 0.65f
    drawRoundRect(
        color = bodyColor,
        topLeft = Offset(bodyCenter.x - r * 0.66f, torsoTop),
        size = Size(r * 1.32f, r * 1.3f),
        cornerRadius = CornerRadius(r * 0.5f, r * 0.5f)
    )
    drawRoundRect(
        color = OutlineInk,
        topLeft = Offset(bodyCenter.x - r * 0.66f, torsoTop),
        size = Size(r * 1.32f, r * 1.3f),
        cornerRadius = CornerRadius(r * 0.5f, r * 0.5f),
        style = Stroke(strokeW)
    )

    // Monster-specific features
    when (type) {
        MonsterType.FOREST_RUNNER -> {
            // Swept thorny leaf crest
            val crest = Path().apply {
                moveTo(bodyCenter.x - r * 0.1f, torsoTop)
                lineTo(bodyCenter.x + r * 0.72f, torsoTop - r * 0.42f)
                lineTo(bodyCenter.x + r * 0.48f, torsoTop + r * 0.12f)
                close()
            }
            drawPath(crest, Color(0xFF9CCC65))
            drawPath(crest, OutlineInk, style = Stroke(strokeW * 0.75f))
        }

        MonsterType.GIANT_ROOT_EATER -> {
            // Twisted gnarled horns
            for (dir in listOf(-1f, 1f)) {
                drawLine(
                    color = Color(0xFF5D4037),
                    start = Offset(bodyCenter.x + dir * r * 0.42f, torsoTop + r * 0.1f),
                    end = Offset(bodyCenter.x + dir * r * 0.85f, torsoTop - r * 0.46f),
                    strokeWidth = r * 0.22f,
                    cap = StrokeCap.Round
                )
            }
        }

        MonsterType.SHADOW_BOSS -> {
            // Twin jagged twilight horns & glowing crown gem
            for (dir in listOf(-1f, 1f)) {
                val horn = Path().apply {
                    moveTo(bodyCenter.x + dir * r * 0.28f, torsoTop + r * 0.12f)
                    lineTo(bodyCenter.x + dir * r * 0.85f, torsoTop - r * 0.55f)
                    lineTo(bodyCenter.x + dir * r * 0.52f, torsoTop + r * 0.22f)
                    close()
                }
                drawPath(horn, Color(0xFF7E57C2))
                drawPath(horn, OutlineInk, style = Stroke(strokeW * 0.8f))
            }
            drawCircle(
                color = if (enraged) Color(0xFFFF5252) else Color(0xFFFFD54F),
                radius = r * 0.18f,
                center = Offset(bodyCenter.x, torsoTop + r * 0.05f)
            )
        }

        else -> Unit
    }

    // Angry glowing eyes facing left (toward plants)
    val eyeColor = when (type) {
        MonsterType.SHADOW_BOSS -> Color(0xFFFFD54F)
        MonsterType.GIANT_ROOT_EATER -> Color(0xFFFF7043)
        else -> Color(0xFFFFF176)
    }
    val leftEye = Offset(bodyCenter.x - r * 0.34f, bodyCenter.y - r * 0.12f)
    val rightEye = Offset(bodyCenter.x + r * 0.04f, bodyCenter.y - r * 0.12f)
    drawCircle(eyeColor, r * 0.16f, leftEye)
    drawCircle(eyeColor, r * 0.16f, rightEye)
    drawCircle(OutlineInk, r * 0.08f, Offset(leftEye.x - r * 0.04f, leftEye.y))
    drawCircle(OutlineInk, r * 0.08f, Offset(rightEye.x - r * 0.04f, rightEye.y))

    // Jagged chomping grin
    val grin = Path().apply {
        moveTo(bodyCenter.x - r * 0.44f, bodyCenter.y + r * 0.24f)
        lineTo(bodyCenter.x - r * 0.26f, bodyCenter.y + r * 0.38f)
        lineTo(bodyCenter.x - r * 0.08f, bodyCenter.y + r * 0.24f)
        lineTo(bodyCenter.x + r * 0.12f, bodyCenter.y + r * 0.38f)
        lineTo(bodyCenter.x + r * 0.28f, bodyCenter.y + r * 0.24f)
    }
    drawPath(grin, Color.White, style = Stroke(strokeW * 0.85f, cap = StrokeCap.Round))

    // Iron Helmet overlay (visible while armorHp > 0)
    if (hasArmor) {
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFFCFD8DC), Color(0xFF78909C), Color(0xFF455A64)),
                startY = torsoTop - r * 0.32f,
                endY = torsoTop + r * 0.38f
            ),
            topLeft = Offset(bodyCenter.x - r * 0.72f, torsoTop - r * 0.26f),
            size = Size(r * 1.44f, r * 0.62f),
            cornerRadius = CornerRadius(r * 0.28f, r * 0.28f)
        )
        drawRoundRect(
            color = OutlineInk,
            topLeft = Offset(bodyCenter.x - r * 0.72f, torsoTop - r * 0.26f),
            size = Size(r * 1.44f, r * 0.62f),
            cornerRadius = CornerRadius(r * 0.28f, r * 0.28f),
            style = Stroke(strokeW)
        )
        // Rivets
        for (rx in listOf(-0.42f, 0f, 0.42f)) {
            drawCircle(Color(0xFFECEFF1), r * 0.07f, Offset(bodyCenter.x + rx * r, torsoTop + r * 0.18f))
        }
    }

    // Tower Shield in front (left side) while shieldRatio > 0
    if (shieldRatio > 0f) {
        val shieldLeft = bodyCenter.x - r * 1.02f
        val shieldTop = bodyCenter.y - r * 0.56f
        val shieldSize = Size(r * 0.5f, r * 1.25f)
        drawRoundRect(
            brush = Brush.horizontalGradient(
                listOf(Color(0xFF90A4AE), Color(0xFF5D4037)),
                startX = shieldLeft,
                endX = shieldLeft + shieldSize.width
            ),
            topLeft = Offset(shieldLeft, shieldTop),
            size = shieldSize,
            cornerRadius = CornerRadius(r * 0.16f, r * 0.16f)
        )
        drawRoundRect(
            color = OutlineInk,
            topLeft = Offset(shieldLeft, shieldTop),
            size = shieldSize,
            cornerRadius = CornerRadius(r * 0.16f, r * 0.16f),
            style = Stroke(strokeW)
        )
        if (shieldRatio < 0.55f) {
            drawLine(
                color = OutlineInk,
                start = Offset(shieldLeft + r * 0.1f, shieldTop + r * 0.25f),
                end = Offset(shieldLeft + r * 0.4f, shieldTop + r * 0.85f),
                strokeWidth = strokeW * 0.9f
            )
        }
    }

    // Frost shimmer overlay
    if (chilled) {
        drawCircle(
            color = Color(0x4481D4FA),
            radius = r * 0.9f,
            center = bodyCenter
        )
    }

    // White hit flash
    if (hitFlash > 0.05f) {
        drawCircle(
            color = Color.White.copy(alpha = (hitFlash * 0.52f).coerceIn(0f, 0.52f)),
            radius = r * 0.88f,
            center = bodyCenter
        )
    }
}

fun DrawScope.drawEnergyOrb(
    center: Offset,
    radius: Float,
    time: Float
) {
    val pulse = 1f + sin(time * 6.5f) * 0.09f
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xCCFFF59D), Color(0x66FFB300), Color.Transparent),
            center = center,
            radius = radius * 1.85f * pulse
        ),
        radius = radius * 1.85f * pulse,
        center = center
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFFFFF), Color(0xFFFFEE58), Color(0xFFFFA000)),
            center = Offset(center.x - radius * 0.2f, center.y - radius * 0.2f),
            radius = radius * 1.1f
        ),
        radius = radius * pulse,
        center = center
    )
    drawCircle(
        color = Color(0xFFE65100),
        radius = radius * pulse,
        center = center,
        style = Stroke(width = (radius * 0.14f).coerceAtLeast(1.8f))
    )
}

fun DrawScope.drawLaneSweeper(
    center: Offset,
    radius: Float,
    spinningAngle: Float
) {
    val strokeW = (radius * 0.1f).coerceAtLeast(1.6f)
    // Enchanted wooden garden cart body
    drawRoundRect(
        color = Color(0xFF8D6E63),
        topLeft = Offset(center.x - radius * 0.7f, center.y - radius * 0.42f),
        size = Size(radius * 1.25f, radius * 0.68f),
        cornerRadius = CornerRadius(radius * 0.2f, radius * 0.2f)
    )
    drawRoundRect(
        color = OutlineInk,
        topLeft = Offset(center.x - radius * 0.7f, center.y - radius * 0.42f),
        size = Size(radius * 1.25f, radius * 0.68f),
        cornerRadius = CornerRadius(radius * 0.2f, radius * 0.2f),
        style = Stroke(strokeW)
    )
    // Spinning flower wheel
    val wheelCenter = Offset(center.x + radius * 0.3f, center.y + radius * 0.35f)
    rotate(spinningAngle, pivot = wheelCenter) {
        drawCircle(Color(0xFFFFCA28), radius * 0.36f, wheelCenter)
        drawCircle(OutlineInk, radius * 0.36f, wheelCenter, style = Stroke(strokeW))
        for (k in 0 until 4) {
            val rad = k * (PI / 2.0)
            drawLine(
                OutlineInk,
                Offset(wheelCenter.x - cos(rad).toFloat() * radius * 0.3f, wheelCenter.y - sin(rad).toFloat() * radius * 0.3f),
                Offset(wheelCenter.x + cos(rad).toFloat() * radius * 0.3f, wheelCenter.y + sin(rad).toFloat() * radius * 0.3f),
                strokeWidth = strokeW * 0.8f
            )
        }
    }
    // Leaf crest
    drawOval(
        color = Color(0xFF66BB6A),
        topLeft = Offset(center.x - radius * 0.45f, center.y - radius * 0.72f),
        size = Size(radius * 0.82f, radius * 0.38f)
    )
}
