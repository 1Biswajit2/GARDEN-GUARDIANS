package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BattleRewardSummary
import com.example.game.engine.BattleEngine
import com.example.game.engine.BattleMode
import com.example.game.engine.BattlePhase
import com.example.game.engine.BattleSnapshot
import com.example.game.engine.ParticleKind
import com.example.game.engine.ProjectileKind
import com.example.game.model.LevelCatalog
import com.example.game.model.PlantType
import com.example.ui.art.PlantPortrait
import com.example.ui.art.drawEnergyOrb
import com.example.ui.art.drawLaneSweeper
import com.example.ui.art.drawMonsterCharacter
import com.example.ui.art.drawPlantCharacter
import com.example.ui.components.GardenSculptedButton
import com.example.ui.components.ParchmentPanel
import com.example.ui.components.StarRatingRow
import com.example.ui.theme.BoomCrimson
import com.example.ui.theme.BoomCrimsonDark
import com.example.ui.theme.CedarBarkDark
import com.example.ui.theme.CedarWood
import com.example.ui.theme.CedarWoodLight
import com.example.ui.theme.CreamCard
import com.example.ui.theme.FrostCyan
import com.example.ui.theme.HealthAmber
import com.example.ui.theme.HealthGreen
import com.example.ui.theme.HealthRed
import com.example.ui.theme.InkBrown
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.MeadowGreenDark
import com.example.ui.theme.MutedBark
import com.example.ui.theme.ShadowViolet
import com.example.ui.theme.ShadowVioletDark
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldBright
import com.example.ui.theme.SunGoldDark
import com.example.ui.theme.SunlitLeaf
import com.example.ui.theme.WarmParchment
import kotlin.math.sin

@Composable
fun BattleScreen(
    snapshot: BattleSnapshot,
    rewardSummary: BattleRewardSummary?,
    onTick: (Float) -> Unit,
    onSelectPlant: (PlantType) -> Unit,
    onToggleShovel: () -> Unit,
    onToggleSpeed: () -> Unit,
    onTogglePause: () -> Unit,
    onArenaTap: (Float, Float) -> Unit,
    onRestart: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onExitBattle: () -> Unit
) {
    // Hardware back button pauses active gameplay or resumes from pause
    BackHandler {
        when (snapshot.phase) {
            BattlePhase.PLAYING -> onTogglePause()
            BattlePhase.PAUSED -> onTogglePause()
            BattlePhase.VICTORY, BattlePhase.DEFEAT -> onExitBattle()
        }
    }

    // Smooth 60fps simulation driver tied to Compose frame clock
    LaunchedEffect(snapshot.phase) {
        if (snapshot.phase == BattlePhase.PLAYING) {
            var lastNanos = 0L
            while (true) {
                withFrameNanos { frameNanos ->
                    if (lastNanos != 0L) {
                        val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        onTick(dtSec)
                    }
                    lastNanos = frameNanos
                }
            }
        }
    }

    val floatingTextPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
            textSize = 30f
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.BLACK)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // World environment or dedicated Survival sunset fortress horizon artwork
        val bgRes = if (snapshot.mode == BattleMode.SURVIVAL) {
            R.drawable.img_survival_banner_1796489231774
        } else {
            snapshot.environment.backdropRes
        }
        Image(
            painter = painterResource(id = bgRes),
            contentDescription = snapshot.environment.worldName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Top Carved-Wood Battle HUD
            BattleHudBar(
                snapshot = snapshot,
                onSelectPlant = onSelectPlant,
                onToggleShovel = onToggleShovel,
                onToggleSpeed = onToggleSpeed,
                onTogglePause = onTogglePause
            )

            // Active 5-Lane Garden Battlefield
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                var canvasSize by remember { mutableStateOf(IntSize.Zero) }
                val leftMarginFraction = 0.068f
                val rightMarginFraction = 0.025f
                val topMarginFraction = 0.04f
                val bottomMarginFraction = 0.04f

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("battle_arena_canvas")
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                if (canvasSize.width > 0 && canvasSize.height > 0) {
                                    val boardLeft = canvasSize.width * leftMarginFraction
                                    val boardRight = canvasSize.width * (1f - rightMarginFraction)
                                    val boardTop = canvasSize.height * topMarginFraction
                                    val boardBottom = canvasSize.height * (1f - bottomMarginFraction)
                                    val cellW = (boardRight - boardLeft) / BattleEngine.COLS
                                    val cellH = (boardBottom - boardTop) / BattleEngine.LANES
                                    if (cellW > 0f && cellH > 0f) {
                                        val gx = (offset.x - boardLeft) / cellW
                                        val gy = (offset.y - boardTop) / cellH
                                        onArenaTap(gx, gy)
                                    }
                                }
                            }
                        }
                ) {
                    val shakeX = if (snapshot.screenShake > 0.01f) {
                        sin(snapshot.elapsedTime * 55f) * snapshot.screenShake * 10f
                    } else 0f
                    val shakeY = if (snapshot.screenShake > 0.01f) {
                        sin(snapshot.elapsedTime * 71f) * snapshot.screenShake * 6f
                    } else 0f

                    val boardLeft = size.width * leftMarginFraction + shakeX
                    val boardRight = size.width * (1f - rightMarginFraction) + shakeX
                    val boardTop = size.height * topMarginFraction + shakeY
                    val boardBottom = size.height * (1f - bottomMarginFraction) + shakeY
                    val boardW = boardRight - boardLeft
                    val boardH = boardBottom - boardTop
                    val cellW = boardW / BattleEngine.COLS
                    val cellH = boardH / BattleEngine.LANES
                    val unitR = minOf(cellW, cellH) * 0.36f

                    // Outer garden carved-wood border frame with warm golden highlight
                    drawRoundRect(
                        color = snapshot.environment.borderColor.copy(alpha = 0.92f),
                        topLeft = Offset(boardLeft - 11f, boardTop - 9f),
                        size = Size(boardW + 22f, boardH + 18f),
                        cornerRadius = CornerRadius(20f, 20f)
                    )
                    drawRoundRect(
                        color = SunGold.copy(alpha = 0.45f),
                        topLeft = Offset(boardLeft - 11f, boardTop - 9f),
                        size = Size(boardW + 22f, boardH + 18f),
                        cornerRadius = CornerRadius(20f, 20f),
                        style = Stroke(2.2f)
                    )

                    // Left ornate wooden sanctuary fence posts with glowing lantern crystals
                    for (r in 0 until BattleEngine.LANES) {
                        val fy = boardTop + r * cellH
                        val postLeft = boardLeft - cellW * 0.56f
                        val postTop = fy + cellH * 0.10f
                        val postW = cellW * 0.48f
                        val postH = cellH * 0.80f
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(Color(0xFF8D6E63), Color(0xFF5D4037), Color(0xFF3E2723)),
                                startY = postTop,
                                endY = postTop + postH
                            ),
                            topLeft = Offset(postLeft, postTop),
                            size = Size(postW, postH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        drawRoundRect(
                            color = Color(0xFF2B1B12),
                            topLeft = Offset(postLeft, postTop),
                            size = Size(postW, postH),
                            cornerRadius = CornerRadius(10f, 10f),
                            style = Stroke(2.4f)
                        )
                        // Glowing sanctuary crystal gem on post
                        val gemCenter = Offset(postLeft + postW * 0.5f, postTop + postH * 0.25f)
                        val gemGlow = 0.7f + 0.3f * sin(snapshot.elapsedTime * 3.5f + r)
                        drawCircle(
                            color = Color(0xFFFFD54F).copy(alpha = 0.4f * gemGlow),
                            radius = unitR * 0.28f,
                            center = gemCenter
                        )
                        drawCircle(
                            color = Color(0xFFFFF59D),
                            radius = unitR * 0.13f,
                            center = gemCenter
                        )
                    }

                    // 5x9 Painterly Checkerboard Grass Grid with tiny wildflowers & sunlit sweep
                    val occupiedSet = snapshot.plants.map { it.row * 100 + it.col }.toSet()
                    val placingPlant = snapshot.selectedPlant != null
                    for (row in 0 until BattleEngine.LANES) {
                        for (col in 0 until BattleEngine.COLS) {
                            val tileLeft = boardLeft + col * cellW
                            val tileTop = boardTop + row * cellH
                            val isLight = (row + col) % 2 == 0
                            val tileColor = if (isLight) snapshot.environment.lawnLight else snapshot.environment.lawnDark
                            drawRect(
                                color = tileColor.copy(alpha = 0.93f),
                                topLeft = Offset(tileLeft, tileTop),
                                size = Size(cellW, cellH)
                            )
                            // Subtle top-edge highlight for plush turf depth
                            drawLine(
                                color = Color.White.copy(alpha = 0.08f),
                                start = Offset(tileLeft, tileTop + 1f),
                                end = Offset(tileLeft + cellW, tileTop + 1f),
                                strokeWidth = 1.5f
                            )

                            // Charming tiny meadow flowers & clover tufts
                            val seed = row * 13 + col * 7
                            if (seed % 4 == 0) {
                                val fx = tileLeft + cellW * 0.78f
                                val fy = tileTop + cellH * 0.78f
                                val petalColor = when {
                                    snapshot.environment.isNight -> Color(0x9980DEEA)
                                    seed % 8 == 0 -> Color(0xCCFFF59D)
                                    else -> Color(0xBBFFCDD2)
                                }
                                drawCircle(petalColor, unitR * 0.12f, Offset(fx, fy))
                                drawCircle(Color(0xDDFFB300), unitR * 0.055f, Offset(fx, fy))
                            }

                            // Interactive placement/shovel grid highlight
                            val isOccupied = (row * 100 + col) in occupiedSet
                            if (placingPlant && !isOccupied) {
                                drawRect(
                                    color = Color(0x30FFF59D),
                                    topLeft = Offset(tileLeft + 2f, tileTop + 2f),
                                    size = Size(cellW - 4f, cellH - 4f)
                                )
                                drawRect(
                                    color = Color(0xAAFFF59D),
                                    topLeft = Offset(tileLeft + 2f, tileTop + 2f),
                                    size = Size(cellW - 4f, cellH - 4f),
                                    style = Stroke(2.2f)
                                )
                            } else if (snapshot.shovelSelected && isOccupied) {
                                drawRect(
                                    color = Color(0x44FF5252),
                                    topLeft = Offset(tileLeft + 2f, tileTop + 2f),
                                    size = Size(cellW - 4f, cellH - 4f)
                                )
                                drawRect(
                                    color = Color(0xDDFF5252),
                                    topLeft = Offset(tileLeft + 2f, tileTop + 2f),
                                    size = Size(cellW - 4f, cellH - 4f),
                                    style = Stroke(2.5f)
                                )
                            }
                        }
                    }

                    // Soft atmospheric sunlit/moonlit diagonal wash across the whole lawn
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = if (snapshot.environment.isNight) {
                                listOf(Color(0x1E80DEEA), Color.Transparent, Color(0x22311B92))
                            } else {
                                listOf(Color(0x24FFF9C4), Color.Transparent, Color(0x141B5E20))
                            },
                            start = Offset(boardLeft, boardTop),
                            end = Offset(boardRight, boardBottom)
                        ),
                        topLeft = Offset(boardLeft, boardTop),
                        size = Size(boardW, boardH)
                    )

                    // Gently drifting ambient fireflies / pollen motes
                    for (mote in 0 until 9) {
                        val mx = boardLeft + (((mote * 0.17f + snapshot.elapsedTime * 0.025f) % 1f) * boardW)
                        val my = boardTop + (((mote * 0.29f + sin(snapshot.elapsedTime * 1.4f + mote) * 0.06f + 1f) % 1f) * boardH)
                        val moteAlpha = 0.45f + 0.4f * sin(snapshot.elapsedTime * 3.2f + mote * 2f)
                        val moteColor = if (snapshot.environment.isNight) Color(0xFF80DEEA) else Color(0xFFFFF59D)
                        drawCircle(moteColor.copy(alpha = moteAlpha * 0.35f), 9f, Offset(mx, my))
                        drawCircle(moteColor.copy(alpha = moteAlpha), 3.2f, Offset(mx, my))
                    }

                    // Guardian Lane Sweepers on the left edge
                    for (sw in snapshot.sweepers) {
                        if (!sw.spent) {
                            val sx = boardLeft + sw.x * cellW
                            val sy = boardTop + (sw.lane + 0.54f) * cellH
                            drawLaneSweeper(
                                center = Offset(sx, sy),
                                radius = unitR * 0.84f,
                                spinningAngle = if (sw.active) snapshot.elapsedTime * 720f else 0f
                            )
                        }
                    }

                    // Placed Plants
                    for (plant in snapshot.plants) {
                        val cx = boardLeft + (plant.col + 0.5f) * cellW
                        val cy = boardTop + (plant.row + 0.54f) * cellH
                        drawPlantCharacter(
                            type = plant.type,
                            center = Offset(cx, cy),
                            radius = unitR,
                            time = snapshot.elapsedTime + plant.id * 0.7f,
                            recoil = plant.recoil,
                            hitFlash = plant.hitFlash,
                            hpRatio = (plant.hp / plant.maxHp).coerceIn(0f, 1f),
                            armProgress = plant.armProgress
                        )
                        // Health bar when damaged
                        if (plant.hp < plant.maxHp * 0.98f) {
                            val ratio = (plant.hp / plant.maxHp).coerceIn(0f, 1f)
                            val bw = cellW * 0.66f
                            val bh = 6f
                            val bx = cx - bw / 2f
                            val by = boardTop + plant.row * cellH + 5f
                            drawRoundRect(Color(0xAA000000), Offset(bx, by), Size(bw, bh), CornerRadius(3f, 3f))
                            drawRoundRect(
                                color = when {
                                    ratio > 0.55f -> HealthGreen
                                    ratio > 0.25f -> HealthAmber
                                    else -> HealthRed
                                },
                                topLeft = Offset(bx, by),
                                size = Size(bw * ratio, bh),
                                cornerRadius = CornerRadius(3f, 3f)
                            )
                        }
                    }

                    // Active Monsters (sorted by lane for crisp layering)
                    for (monster in snapshot.monsters.sortedBy { it.row * 100f + it.x }) {
                        val mx = boardLeft + monster.x * cellW
                        val my = boardTop + (monster.row + 0.52f) * cellH
                        drawMonsterCharacter(
                            type = monster.type,
                            center = Offset(mx, my),
                            radius = unitR,
                            walkPhase = monster.walkPhase,
                            hasArmor = monster.armorHp > 0f,
                            shieldRatio = if (monster.maxShieldHp > 0f) (monster.shieldHp / monster.maxShieldHp).coerceIn(0f, 1f) else 0f,
                            chilled = monster.chillTimer > 0f,
                            hitFlash = monster.hitFlash,
                            enraged = monster.type.isBoss && monster.hp < monster.maxHp * 0.55f
                        )
                        // Monster HP bar (non-bosses show local bar when damaged)
                        if (!monster.type.isBoss && monster.totalEffectiveHp < monster.totalMaxEffectiveHp * 0.99f) {
                            val ratio = (monster.totalEffectiveHp / monster.totalMaxEffectiveHp).coerceIn(0f, 1f)
                            val bw = cellW * 0.72f
                            val bh = 6f
                            val bx = mx - bw / 2f
                            val by = my - unitR * 1.15f
                            drawRoundRect(Color(0xBB000000), Offset(bx, by), Size(bw, bh), CornerRadius(3f, 3f))
                            drawRoundRect(
                                color = if (monster.chillTimer > 0f) FrostCyan else HealthRed,
                                topLeft = Offset(bx, by),
                                size = Size(bw * ratio, bh),
                                cornerRadius = CornerRadius(3f, 3f)
                            )
                        }
                    }

                    // Piercing Laser Fern Beams
                    for (beam in snapshot.laserBeams) {
                        val alpha = (beam.life / beam.maxLife).coerceIn(0f, 1f)
                        val y = boardTop + (beam.row + 0.44f) * cellH
                        val x1 = boardLeft + beam.startX * cellW
                        val x2 = boardLeft + beam.endX * cellW
                        drawLine(
                            color = Color(0xFF00E676).copy(alpha = alpha * 0.5f),
                            start = Offset(x1, y),
                            end = Offset(x2, y),
                            strokeWidth = unitR * 0.85f * alpha,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color(0xFFA7FFEB).copy(alpha = alpha),
                            start = Offset(x1, y),
                            end = Offset(x2, y),
                            strokeWidth = unitR * 0.34f * alpha,
                            cap = StrokeCap.Round
                        )
                    }

                    // Projectiles
                    for (proj in snapshot.projectiles) {
                        val px = boardLeft + proj.x * cellW
                        val py = boardTop + (proj.row + 0.44f) * cellH
                        when (proj.kind) {
                            ProjectileKind.SEED -> {
                                drawCircle(Color(0xFF8BC34A), unitR * 0.28f, Offset(px, py))
                                drawCircle(Color(0xFF2E7D32), unitR * 0.28f, Offset(px, py), style = Stroke(2.5f))
                                drawCircle(Color(0xFFE8F5E9), unitR * 0.09f, Offset(px - unitR * 0.08f, py - unitR * 0.08f))
                            }
                            ProjectileKind.FROST_PETAL -> {
                                drawCircle(Color(0x6629B6F6), unitR * 0.45f, Offset(px, py))
                                drawCircle(Color(0xFFB3E5FC), unitR * 0.27f, Offset(px, py))
                                drawCircle(Color(0xFF0277BD), unitR * 0.27f, Offset(px, py), style = Stroke(2.2f))
                            }
                            ProjectileKind.BOSS_SHADOW_BOLT -> {
                                drawCircle(Color(0x887E57C2), unitR * 0.5f, Offset(px, py))
                                drawCircle(Color(0xFF311B92), unitR * 0.32f, Offset(px, py))
                                drawCircle(Color(0xFFFFD54F), unitR * 0.12f, Offset(px, py))
                            }
                        }
                    }

                    // Collectible Energy Orbs
                    for (orb in snapshot.orbs) {
                        val ox = boardLeft + orb.x * cellW
                        val oy = boardTop + orb.y * cellH
                        val orbR = unitR * (if (orb.collecting) 0.56f else 0.70f)
                        drawEnergyOrb(center = Offset(ox, oy), radius = orbR, time = snapshot.elapsedTime + orb.id)
                    }

                    // Particles & Floating Text Popups
                    for (p in snapshot.particles) {
                        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                        val px = boardLeft + p.x * cellW
                        val py = boardTop + p.y * cellH
                        val baseColor = Color(p.colorHex)
                        when (p.kind) {
                            ParticleKind.RING -> {
                                val expand = (1f - alpha) * cellW * p.radius + cellW * 0.35f
                                drawCircle(
                                    color = baseColor.copy(alpha = alpha * 0.85f),
                                    radius = expand,
                                    center = Offset(px, py),
                                    style = Stroke(width = 10f * alpha)
                                )
                            }
                            ParticleKind.FLOATING_TEXT -> {
                                floatingTextPaint.color = android.graphics.Color.argb(
                                    (alpha * 255).toInt().coerceIn(0, 255),
                                    (baseColor.red * 255).toInt(),
                                    (baseColor.green * 255).toInt(),
                                    (baseColor.blue * 255).toInt()
                                )
                                drawContext.canvas.nativeCanvas.drawText(p.text, px, py, floatingTextPaint)
                            }
                            else -> {
                                drawCircle(
                                    color = baseColor.copy(alpha = alpha),
                                    radius = p.radius * (0.5f + alpha * 0.7f),
                                    center = Offset(px, py)
                                )
                            }
                        }
                    }
                }

                // Active Boss Health Bar Overlay
                val boss = snapshot.activeBoss
                if (boss != null) {
                    val ratio = (boss.hp / boss.maxHp).coerceIn(0f, 1f)
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp)
                            .fillMaxWidth(0.56f),
                        shape = RoundedCornerShape(14.dp),
                        color = ShadowVioletDark.copy(alpha = 0.92f),
                        border = BorderStroke(2.dp, SunGoldBright)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = boss.bossName ?: "Shadow Boss",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SunGoldBright
                                )
                                Text(
                                    text = "${boss.hp.toInt()} / ${boss.maxHp.toInt()} HP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = if (ratio < 0.55f) BoomCrimson else ShadowViolet,
                                trackColor = Color(0x44FFFFFF)
                            )
                        }
                    }
                }

                // Wave & Event Banner Ribbon
                androidx.compose.animation.AnimatedVisibility(
                    visible = snapshot.bannerMessage != null && snapshot.phase == BattlePhase.PLAYING,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CedarBarkDark.copy(alpha = 0.92f),
                        border = BorderStroke(2.5.dp, SunGoldBright),
                        shadowElevation = 6.dp
                    ) {
                        Text(
                            text = snapshot.bannerMessage.orEmpty(),
                            style = MaterialTheme.typography.titleMedium,
                            color = SunGoldBright,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // Pause, Victory, and Defeat Modals
        when (snapshot.phase) {
            BattlePhase.PAUSED -> {
                BattlePauseOverlay(
                    snapshot = snapshot,
                    onResume = onTogglePause,
                    onRestart = onRestart,
                    onExit = onExitBattle
                )
            }
            BattlePhase.VICTORY -> {
                BattleResultOverlay(
                    isVictory = true,
                    snapshot = snapshot,
                    rewardSummary = rewardSummary,
                    onNextLevel = {
                        if (snapshot.levelNumber < LevelCatalog.TOTAL_LEVELS) {
                            onNextLevel(snapshot.levelNumber + 1)
                        } else {
                            onExitBattle()
                        }
                    },
                    onRestart = onRestart,
                    onExit = onExitBattle
                )
            }
            BattlePhase.DEFEAT -> {
                BattleResultOverlay(
                    isVictory = false,
                    snapshot = snapshot,
                    rewardSummary = rewardSummary,
                    onNextLevel = {},
                    onRestart = onRestart,
                    onExit = onExitBattle
                )
            }
            BattlePhase.PLAYING -> Unit
        }
    }
}

@Composable
private fun BattleHudBar(
    snapshot: BattleSnapshot,
    onSelectPlant: (PlantType) -> Unit,
    onToggleShovel: () -> Unit,
    onToggleSpeed: () -> Unit,
    onTogglePause: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(CedarWoodLight, CedarWood, CedarBarkDark)))
            .border(2.dp, SunGold.copy(alpha = 0.6f))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Glossy Golden Energy Counter
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF2B1B12),
            border = BorderStroke(2.5.dp, Brush.verticalGradient(listOf(SunGoldBright, SunGold))),
            modifier = Modifier.testTag("battle_energy_counter")
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(listOf(Color(0x33FFD54F), Color.Transparent))
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = stringResource(R.string.cd_energy_icon),
                        tint = SunGoldBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${snapshot.energy}",
                        style = MaterialTheme.typography.titleLarge,
                        color = SunGoldBright
                    )
                }
                Text(
                    text = "ENERGY",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmParchment.copy(alpha = 0.85f)
                )
            }
        }

        // 6 Glossy Storybook Plant Seed Cards
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlantType.entries.forEach { plant ->
                val unlocked = plant in snapshot.unlockedPlants
                val plantLvl = snapshot.plantLevels[plant] ?: 1
                val cdRem = snapshot.cooldownRemaining[plant] ?: 0f
                val cdTot = (snapshot.cooldownTotals[plant] ?: plant.baseCooldownSec).coerceAtLeast(0.1f)
                val affordable = snapshot.energy >= plant.energyCost
                val ready = unlocked && cdRem <= 0.01f && affordable
                val selected = snapshot.selectedPlant == plant

                val shape = RoundedCornerShape(13.dp)
                val cardBrush = when {
                    !unlocked -> Brush.verticalGradient(listOf(Color(0xFF4A4440), Color(0xFF2E2A28)))
                    selected -> Brush.verticalGradient(listOf(Color(0xFFFFF59D), SunGoldBright, SunGold))
                    ready -> Brush.verticalGradient(listOf(Color(0xFFFFFCF2), WarmParchment, Color(0xFFF3E2BE)))
                    else -> Brush.verticalGradient(listOf(Color(0xFFE0D6CC), Color(0xFFC4B6A9)))
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .testTag("seed_card_${plant.key}")
                        .clip(shape)
                        .background(cardBrush)
                        .border(
                            width = if (selected) 3.dp else 1.8.dp,
                            color = when {
                                selected -> Color.White
                                ready -> plant.accentColor.copy(alpha = 0.85f)
                                else -> CedarWoodLight
                            },
                            shape = shape
                        )
                        .clickable(enabled = unlocked) { onSelectPlant(plant) }
                ) {
                    // Subtle glossy sheen across upper card
                    if (unlocked) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.42f)
                                .align(Alignment.TopCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.White.copy(alpha = 0.35f), Color.Transparent)
                                    )
                                )
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(if (ready || selected) 1f else 0.56f)
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (unlocked) {
                            PlantPortrait(type = plant, size = 34.dp)
                            Text(
                                text = "${plant.energyCost}⚡",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (affordable) InkBrown else BoomCrimson,
                                fontWeight = FontWeight.ExtraBold
                            )
                        } else {
                            Icon(
                                Icons.Filled.Lock,
                                contentDescription = "Locked",
                                tint = Color(0xFFBDBDBD),
                                modifier = Modifier
                                    .padding(top = 8.dp)
                                    .size(20.dp)
                            )
                            Text(
                                text = "L${plant.unlockLevel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFBDBDBD)
                            )
                        }
                    }

                    // Plant upgrade level badge in top-right corner
                    if (unlocked && plantLvl > 1) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(plant.accentColor)
                                .padding(horizontal = 3.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "★$plantLvl",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }

                    // Recharge Curtain Overlay
                    if (unlocked && cdRem > 0.01f) {
                        val frac = (cdRem / cdTot).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(frac)
                                .align(Alignment.BottomCenter)
                                .background(Color(0x99000000))
                        )
                    }
                }
            }
        }

        // Shovel Removal Tool
        Surface(
            onClick = onToggleShovel,
            modifier = Modifier
                .size(48.dp)
                .testTag("battle_shovel_button"),
            shape = RoundedCornerShape(12.dp),
            color = if (snapshot.shovelSelected) BoomCrimson else CedarWoodLight,
            border = BorderStroke(2.dp, if (snapshot.shovelSelected) Color.White else SunGold)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Construction,
                    contentDescription = stringResource(R.string.cd_shovel_tool),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Wave & Score Status
        Column(
            modifier = Modifier.width(96.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (snapshot.mode == BattleMode.ADVENTURE) {
                    "L${snapshot.levelNumber} • W${snapshot.currentWave}/${snapshot.totalWaves}"
                } else {
                    "Wave ${snapshot.currentWave}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = WarmParchment,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            LinearProgressIndicator(
                progress = { snapshot.waveProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50)),
                color = SunGoldBright,
                trackColor = Color(0x44FFFFFF)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${snapshot.score} pts",
                style = MaterialTheme.typography.labelSmall,
                color = SunGoldBright
            )
        }

        // 1x / 2x Speed Toggle
        Surface(
            onClick = onToggleSpeed,
            modifier = Modifier
                .size(48.dp)
                .testTag("battle_speed_button"),
            shape = RoundedCornerShape(12.dp),
            color = if (snapshot.speedMultiplier == 2) SunGold else Color(0xFF455A64),
            border = BorderStroke(2.dp, WarmParchment)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "${snapshot.speedMultiplier}x",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (snapshot.speedMultiplier == 2) InkBrown else Color.White
                )
            }
        }

        // Pause Button
        Surface(
            onClick = onTogglePause,
            modifier = Modifier
                .size(48.dp)
                .testTag("battle_pause_button"),
            shape = CircleShape,
            color = SunGold,
            border = BorderStroke(2.dp, SunGoldDark)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Pause,
                    contentDescription = stringResource(R.string.btn_pause),
                    tint = InkBrown
                )
            }
        }
    }
}

@Composable
private fun BattlePauseOverlay(
    snapshot: BattleSnapshot,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA101812))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        ParchmentPanel(modifier = Modifier.width(340.dp)) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.label_paused),
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkBrown
                )
                Text(
                    text = "${snapshot.title}  •  Wave ${snapshot.currentWave}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedBark
                )
                GardenSculptedButton(
                    text = stringResource(R.string.btn_resume),
                    icon = Icons.Filled.PlayArrow,
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth(),
                    tag = "pause_resume_button"
                )
                GardenSculptedButton(
                    text = stringResource(R.string.btn_restart),
                    icon = Icons.Filled.Refresh,
                    onClick = onRestart,
                    topColor = SunGold,
                    bottomColor = SunGoldDark,
                    borderColor = SunGoldBright,
                    contentColor = InkBrown,
                    modifier = Modifier.fillMaxWidth(),
                    tag = "pause_restart_button"
                )
                GardenSculptedButton(
                    text = stringResource(R.string.btn_exit_battle),
                    icon = Icons.Filled.Home,
                    onClick = onExit,
                    topColor = BoomCrimson,
                    bottomColor = BoomCrimsonDark,
                    borderColor = Color(0xFFFF8A65),
                    modifier = Modifier.fillMaxWidth(),
                    tag = "pause_exit_button"
                )
            }
        }
    }
}

@Composable
private fun BattleResultOverlay(
    isVictory: Boolean,
    snapshot: BattleSnapshot,
    rewardSummary: BattleRewardSummary?,
    onNextLevel: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit
) {
    val stars = if (isVictory) snapshot.computeAdventureStars() else 0
    val isSurvival = snapshot.mode == BattleMode.SURVIVAL

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBB0D1610))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        ParchmentPanel(modifier = Modifier.width(420.dp)) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isVictory) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(2.dp, SunGold, RoundedCornerShape(14.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_reward_chest_1796489232919),
                            contentDescription = "Victory garden treasure chest",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Text(
                    text = when {
                        isSurvival -> stringResource(R.string.label_survival_over)
                        isVictory -> stringResource(R.string.label_victory)
                        else -> stringResource(R.string.label_defeat)
                    },
                    style = MaterialTheme.typography.headlineLarge,
                    color = if (isVictory) MeadowGreenDark else BoomCrimsonDark
                )

                if (isVictory && !isSurvival) {
                    StarRatingRow(stars = stars, starSize = 36.dp)
                }

                // Reward & Score Summary Strip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CreamCard,
                    border = BorderStroke(1.5.dp, CedarWoodLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("SCORE", style = MaterialTheme.typography.labelSmall, color = MutedBark)
                            Text("${snapshot.score}", style = MaterialTheme.typography.titleLarge, color = InkBrown)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("DEFEATED", style = MaterialTheme.typography.labelSmall, color = MutedBark)
                            Text("${snapshot.monstersDefeated}", style = MaterialTheme.typography.titleLarge, color = InkBrown)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("COINS", style = MaterialTheme.typography.labelSmall, color = MutedBark)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.MonetizationOn, null, tint = SunGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "+${rewardSummary?.coinsEarned ?: snapshot.coinsCollected}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = SunGoldDark
                                )
                            }
                        }
                    }
                }

                if (rewardSummary?.isNewSurvivalRecord == true) {
                    Text(
                        text = "NEW SURVIVAL HIGH SCORE!",
                        style = MaterialTheme.typography.labelLarge,
                        color = SunGoldDark
                    )
                }

                // Newly unlocked plant showcase
                val unlockedPlant = rewardSummary?.unlockedPlant
                if (unlockedPlant != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFE8F5E9),
                        border = BorderStroke(2.dp, MeadowGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlantPortrait(type = unlockedPlant, size = 44.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "NEW PLANT UNLOCKED!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MeadowGreenDark
                                )
                                Text(
                                    text = "${unlockedPlant.displayName} — ${unlockedPlant.roleLabel}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkBrown
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GardenSculptedButton(
                        text = "Map",
                        icon = Icons.Filled.Home,
                        onClick = onExit,
                        topColor = CedarWoodLight,
                        bottomColor = CedarWood,
                        borderColor = CedarBarkDark,
                        modifier = Modifier.weight(0.9f),
                        tag = "result_exit_button"
                    )
                    GardenSculptedButton(
                        text = stringResource(R.string.btn_retry),
                        icon = Icons.Filled.Refresh,
                        onClick = onRestart,
                        topColor = SunGold,
                        bottomColor = SunGoldDark,
                        borderColor = SunGoldBright,
                        contentColor = InkBrown,
                        modifier = Modifier.weight(1f),
                        tag = "result_retry_button"
                    )
                    if (isVictory && !isSurvival && snapshot.levelNumber < LevelCatalog.TOTAL_LEVELS) {
                        GardenSculptedButton(
                            text = "Next",
                            icon = Icons.Filled.SkipNext,
                            onClick = onNextLevel,
                            topColor = SunlitLeaf,
                            bottomColor = MeadowGreen,
                            borderColor = MeadowGreenDark,
                            modifier = Modifier.weight(1.1f),
                            tag = "result_next_button"
                        )
                    }
                }
            }
        }
    }
}
