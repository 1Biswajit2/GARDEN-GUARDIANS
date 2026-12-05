package com.example.game.engine

import com.example.audio.SoundEffect
import com.example.audio.SoundEngine
import com.example.game.model.GardenEnvironment
import com.example.game.model.LevelCatalog
import com.example.game.model.LevelConfig
import com.example.game.model.MonsterType
import com.example.game.model.PlantType
import com.example.game.model.WaveSpawnEntry
import com.example.game.model.WaveSpec
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

enum class BattleMode {
    ADVENTURE,
    SURVIVAL
}

enum class BattlePhase {
    PLAYING,
    PAUSED,
    VICTORY,
    DEFEAT
}

enum class ProjectileKind {
    SEED,
    FROST_PETAL,
    BOSS_SHADOW_BOLT
}

enum class ParticleKind {
    SPARK,
    LEAF,
    FROST,
    EXPLOSION,
    SHADOW,
    RING,
    FLOATING_TEXT
}

data class PlacedPlant(
    val id: Int,
    val type: PlantType,
    val row: Int,
    val col: Int,
    val level: Int,
    val hp: Float,
    val maxHp: Float,
    val actionTimer: Float,
    val recoil: Float = 0f,
    val hitFlash: Float = 0f,
    val armProgress: Float = 0f
)

data class ActiveMonster(
    val id: Int,
    val type: MonsterType,
    val row: Int,
    val x: Float,
    val hp: Float,
    val maxHp: Float,
    val armorHp: Float,
    val maxArmorHp: Float,
    val shieldHp: Float,
    val maxShieldHp: Float,
    val speed: Float,
    val biteDps: Float,
    val chillTimer: Float = 0f,
    val hitFlash: Float = 0f,
    val walkPhase: Float = 0f,
    val isBiting: Boolean = false,
    val bossAbilityTimer: Float = 5.5f,
    val bossPhaseShifted: Boolean = false,
    val bossName: String? = null
) {
    val totalEffectiveHp: Float get() = hp + armorHp + shieldHp
    val totalMaxEffectiveHp: Float get() = maxHp + maxArmorHp + maxShieldHp
}

data class ActiveProjectile(
    val id: Int,
    val kind: ProjectileKind,
    val row: Int,
    val x: Float,
    val speed: Float,
    val damage: Float
)

data class ActiveLaserBeam(
    val id: Int,
    val row: Int,
    val startX: Float,
    val endX: Float,
    val life: Float,
    val maxLife: Float = 0.24f
)

data class EnergyOrb(
    val id: Int,
    val x: Float,
    val y: Float,
    val targetY: Float,
    val value: Int,
    val age: Float = 0f,
    val maxAge: Float = 11.5f,
    val collecting: Boolean = false,
    val collectProgress: Float = 0f,
    val startCollectX: Float = x,
    val startCollectY: Float = y
)

data class LaneSweeper(
    val lane: Int,
    val x: Float = -0.15f,
    val active: Boolean = false,
    val spent: Boolean = false
)

data class VisualParticle(
    val id: Int,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val colorHex: Long,
    val radius: Float,
    val life: Float,
    val maxLife: Float,
    val kind: ParticleKind,
    val text: String = ""
)

data class BattleSnapshot(
    val mode: BattleMode,
    val levelNumber: Int,
    val title: String,
    val environment: GardenEnvironment,
    val isBossLevel: Boolean,
    val phase: BattlePhase,
    val energy: Int,
    val score: Int,
    val coinsCollected: Int,
    val monstersDefeated: Int,
    val bossesDefeated: Int,
    val plantsLost: Int,
    val currentWave: Int,
    val totalWaves: Int, // 0 means endless survival
    val waveProgress: Float, // 0..1
    val bannerMessage: String?,
    val bannerTimer: Float,
    val selectedPlant: PlantType?,
    val shovelSelected: Boolean,
    val speedMultiplier: Int,
    val elapsedTime: Float,
    val screenShake: Float,
    val cooldownRemaining: Map<PlantType, Float>,
    val cooldownTotals: Map<PlantType, Float>,
    val plantLevels: Map<PlantType, Int>,
    val unlockedPlants: Set<PlantType>,
    val plants: List<PlacedPlant>,
    val monsters: List<ActiveMonster>,
    val projectiles: List<ActiveProjectile>,
    val laserBeams: List<ActiveLaserBeam>,
    val orbs: List<EnergyOrb>,
    val sweepers: List<LaneSweeper>,
    val particles: List<VisualParticle>,
    val activeBoss: ActiveMonster?
) {
    fun computeAdventureStars(): Int {
        val intactSweepers = sweepers.count { !it.spent && !it.active }
        return when {
            intactSweepers == BattleEngine.LANES && plantsLost <= 2 -> 3
            intactSweepers >= 3 -> 2
            else -> 1
        }
    }
}

private data class PendingSpawn(
    val spawnAtSec: Float,
    val waveIndex: Int,
    val entry: WaveSpawnEntry,
    val bannerText: String?,
    val isHugeWave: Boolean
)

/**
 * Deterministic 2D lane-based tower-defense simulation engine.
 * Runs at fixed/clamped delta steps independent of Android views for smooth 60fps & unit testing.
 */
class BattleEngine(
    private val mode: BattleMode,
    private val levelConfig: LevelConfig?,
    private val plantLevels: Map<PlantType, Int>,
    private val unlockedPlants: Set<PlantType>,
    private val autoCollectEnergy: Boolean,
    private val soundEngine: SoundEngine,
    private val random: Random = Random.Default
) {
    companion object {
        const val LANES = 5
        const val COLS = 9
    }

    private var nextId = 1
    private fun allocId(): Int = nextId++

    private val environment: GardenEnvironment =
        levelConfig?.environment ?: GardenEnvironment.SUNLIT_MEADOW
    private val title: String =
        levelConfig?.title ?: "Endless Survival"
    private val isBossLevel: Boolean = levelConfig?.isBossLevel ?: false

    private var phase: BattlePhase = BattlePhase.PLAYING
    private var energy: Int = levelConfig?.startingEnergy ?: 200
    private var score: Int = 0
    private var coinsCollected: Int = 0
    private var monstersDefeated: Int = 0
    private var bossesDefeated: Int = 0
    private var plantsLost: Int = 0

    private var currentWave: Int = 1
    private val totalWaves: Int = levelConfig?.waves?.size ?: 0
    private var survivalWaveIndex: Int = 1
    private var survivalNextWaveDelay: Float = 0f

    private var elapsedTime: Float = 0f
    private var skyOrbTimer: Float = if (environment.isNight) 9.5f else 5.0f
    private var bannerMessage: String? =
        if (mode == BattleMode.SURVIVAL) "SURVIVAL WAVE 1 — DEFEND THE GARDEN!" else levelConfig?.subtitle
    private var bannerTimer: Float = 3.2f
    private var screenShake: Float = 0f

    private var selectedPlant: PlantType? = null
    private var shovelSelected: Boolean = false
    private var speedMultiplier: Int = 1
    private var autoCollect: Boolean = autoCollectEnergy

    private val cooldownTotals: Map<PlantType, Float> = PlantType.entries.associateWith { type ->
        type.scaledCooldown(plantLevels[type] ?: 1)
    }
    private val cooldownRemaining: MutableMap<PlantType, Float> =
        PlantType.entries.associateWith { 0f }.toMutableMap()

    private val plants = mutableListOf<PlacedPlant>()
    private val monsters = mutableListOf<ActiveMonster>()
    private val projectiles = mutableListOf<ActiveProjectile>()
    private val laserBeams = mutableListOf<ActiveLaserBeam>()
    private val orbs = mutableListOf<EnergyOrb>()
    private val sweepers = MutableList(LANES) { LaneSweeper(lane = it) }
    private val particles = mutableListOf<VisualParticle>()

    private val pendingSpawns = mutableListOf<PendingSpawn>()
    private var totalSpawnsPlanned = 1
    private var spawnsDispatched = 0

    init {
        if (mode == BattleMode.ADVENTURE && levelConfig != null) {
            scheduleAdventureWaves(levelConfig.waves)
        } else {
            scheduleSurvivalWave(1, startOffsetSec = 3.5f)
        }
    }

    fun setAutoCollect(enabled: Boolean) {
        autoCollect = enabled
    }

    fun togglePause() {
        phase = when (phase) {
            BattlePhase.PLAYING -> BattlePhase.PAUSED
            BattlePhase.PAUSED -> BattlePhase.PLAYING
            else -> phase
        }
    }

    fun setPaused(paused: Boolean) {
        if (phase == BattlePhase.PLAYING && paused) {
            phase = BattlePhase.PAUSED
        } else if (phase == BattlePhase.PAUSED && !paused) {
            phase = BattlePhase.PLAYING
        }
    }

    fun toggleSpeed() {
        speedMultiplier = if (speedMultiplier == 1) 2 else 1
        soundEngine.playSfx(SoundEffect.BUTTON_CLICK)
    }

    fun selectPlant(type: PlantType) {
        if (phase != BattlePhase.PLAYING) return
        if (type !in unlockedPlants) return
        shovelSelected = false
        selectedPlant = if (selectedPlant == type) null else type
        soundEngine.playSfx(SoundEffect.BUTTON_CLICK)
    }

    fun toggleShovel() {
        if (phase != BattlePhase.PLAYING) return
        selectedPlant = null
        shovelSelected = !shovelSelected
        soundEngine.playSfx(SoundEffect.BUTTON_CLICK)
    }

    fun clearSelection() {
        selectedPlant = null
        shovelSelected = false
    }

    fun handleGridTap(row: Int, col: Int): Boolean {
        if (phase != BattlePhase.PLAYING) return false
        if (row !in 0 until LANES || col !in 0 until COLS) return false

        val existingIndex = plants.indexOfFirst { it.row == row && it.col == col }

        if (shovelSelected) {
            if (existingIndex >= 0) {
                val removed = plants.removeAt(existingIndex)
                val refund = (removed.type.energyCost * 0.5f).toInt()
                energy += refund
                shovelSelected = false
                soundEngine.playSfx(SoundEffect.SHOVEL_DIG)
                spawnFloatingText(col + 0.5f, row + 0.35f, "+$refund", 0xFFFFD54FL)
                spawnBurstParticles(col + 0.5f, row + 0.5f, 0xFF8D6E63L, 8, ParticleKind.LEAF)
                return true
            }
            shovelSelected = false
            return false
        }

        val chosen = selectedPlant ?: return false
        if (existingIndex >= 0) return false
        if (chosen !in unlockedPlants) return false
        val cd = cooldownRemaining[chosen] ?: 0f
        if (cd > 0.01f || energy < chosen.energyCost) return false

        val plantLvl = (plantLevels[chosen] ?: 1).coerceIn(1, PlantType.MAX_PLANT_LEVEL)
        val maxHp = chosen.scaledHp(plantLvl)
        energy -= chosen.energyCost
        cooldownRemaining[chosen] = cooldownTotals[chosen] ?: chosen.baseCooldownSec

        val initialTimer = when (chosen) {
            PlantType.SUN_BLOOM -> 3.2f
            PlantType.BOOM_BERRY -> chosen.actionIntervalSec
            else -> 0.45f
        }
        plants += PlacedPlant(
            id = allocId(),
            type = chosen,
            row = row,
            col = col,
            level = plantLvl,
            hp = maxHp,
            maxHp = maxHp,
            actionTimer = initialTimer
        )
        selectedPlant = null
        soundEngine.playSfx(SoundEffect.PLANT_PLACE)
        spawnBurstParticles(col + 0.5f, row + 0.65f, 0xFF8BC34AL, 10, ParticleKind.LEAF)
        return true
    }

    /**
     * Attempts to collect a nearby energy orb at normalized grid coordinates (gridX in 0..9, gridY in 0..5).
     */
    fun tryCollectOrbAt(gridX: Float, gridY: Float, hitRadius: Float = 0.72f): Boolean {
        if (phase != BattlePhase.PLAYING) return false
        val idx = orbs.indexOfFirst { orb ->
            !orb.collecting && hypot(orb.x - gridX, orb.y - gridY) <= hitRadius
        }
        if (idx < 0) return false
        startOrbCollection(idx)
        return true
    }

    private fun startOrbCollection(index: Int) {
        val orb = orbs[index]
        if (orb.collecting) return
        orbs[index] = orb.copy(
            collecting = true,
            collectProgress = 0f,
            startCollectX = orb.x,
            startCollectY = orb.y
        )
        energy += orb.value
        soundEngine.playSfx(SoundEffect.ORB_COLLECT)
        spawnFloatingText(orb.x, orb.y - 0.15f, "+${orb.value}", 0xFFFFD54FL)
    }

    fun step(rawDtSec: Float) {
        if (phase != BattlePhase.PLAYING) return
        val dt = rawDtSec.coerceIn(0f, 0.05f) * speedMultiplier
        if (dt <= 0f) return

        elapsedTime += dt
        if (bannerTimer > 0f) {
            bannerTimer = (bannerTimer - dt).coerceAtLeast(0f)
            if (bannerTimer <= 0f) bannerMessage = null
        }
        if (screenShake > 0f) {
            screenShake = (screenShake - dt * 3.5f).coerceAtLeast(0f)
        }

        updateCooldowns(dt)
        updateSkyEnergy(dt)
        updateSpawns(dt)
        updatePlants(dt)
        updateProjectiles(dt)
        updateLaserBeams(dt)
        updateMonsters(dt)
        updateSweepers(dt)
        updateOrbs(dt)
        updateParticles(dt)
        checkWinLoseConditions(dt)
    }

    private fun scheduleAdventureWaves(waves: List<WaveSpec>) {
        var cursor = 0f
        pendingSpawns.clear()
        for (wave in waves) {
            var waveBannerGiven = false
            var maxDelayInWave = 0f
            for (entry in wave.spawns) {
                val at = cursor + entry.delaySec
                pendingSpawns += PendingSpawn(
                    spawnAtSec = at,
                    waveIndex = wave.waveIndex,
                    entry = entry,
                    bannerText = if (!waveBannerGiven) wave.bannerText else null,
                    isHugeWave = wave.isHugeWave && !waveBannerGiven
                )
                waveBannerGiven = true
                if (entry.delaySec > maxDelayInWave) maxDelayInWave = entry.delaySec
            }
            cursor += maxDelayInWave + 4.8f
        }
        pendingSpawns.sortBy { it.spawnAtSec }
        totalSpawnsPlanned = pendingSpawns.size.coerceAtLeast(1)
        spawnsDispatched = 0
    }

    private fun scheduleSurvivalWave(waveNum: Int, startOffsetSec: Float) {
        survivalWaveIndex = waveNum
        currentWave = waveNum
        val isBossWave = waveNum % 5 == 0
        val count = (4 + waveNum * 2).coerceAtMost(24)
        val hpScale = 1f + (waveNum - 1) * 0.14f
        val spacing = (2.2f - waveNum * 0.07f).coerceAtLeast(0.55f)
        val pool = buildList {
            add(MonsterType.MUD_WALKER)
            if (waveNum >= 2) add(MonsterType.FOREST_RUNNER)
            if (waveNum >= 3) add(MonsterType.IRON_HELMET)
            if (waveNum >= 4) add(MonsterType.SHIELD_MONSTER)
            if (waveNum >= 6) add(MonsterType.GIANT_ROOT_EATER)
        }

        var t = elapsedTime + startOffsetSec
        for (i in 0 until count) {
            val type = pool[random.nextInt(pool.size)]
            val banner = if (i == 0) {
                if (isBossWave) "SURVIVAL WAVE $waveNum — SHADOW BOSS APPROACHES!"
                else "SURVIVAL WAVE $waveNum!"
            } else null
            pendingSpawns += PendingSpawn(
                spawnAtSec = t,
                waveIndex = waveNum,
                entry = WaveSpawnEntry(
                    monsterType = type,
                    delaySec = 0f,
                    preferredLane = random.nextInt(LANES),
                    hpMultiplier = hpScale
                ),
                bannerText = banner,
                isHugeWave = i == 0 && (isBossWave || waveNum % 3 == 0)
            )
            t += spacing
        }
        if (isBossWave) {
            pendingSpawns += PendingSpawn(
                spawnAtSec = elapsedTime + startOffsetSec + 2.5f,
                waveIndex = waveNum,
                entry = WaveSpawnEntry(
                    monsterType = MonsterType.SHADOW_BOSS,
                    delaySec = 0f,
                    preferredLane = 2,
                    hpMultiplier = 0.9f + (waveNum / 5) * 0.45f
                ),
                bannerText = null,
                isHugeWave = false
            )
        }
        pendingSpawns.sortBy { it.spawnAtSec }
    }

    private fun updateCooldowns(dt: Float) {
        for (type in PlantType.entries) {
            val rem = cooldownRemaining[type] ?: 0f
            if (rem > 0f) {
                cooldownRemaining[type] = (rem - dt).coerceAtLeast(0f)
            }
        }
    }

    private fun updateSkyEnergy(dt: Float) {
        skyOrbTimer -= dt
        if (skyOrbTimer <= 0f) {
            skyOrbTimer = if (environment.isNight) 11.0f else 6.8f
            val x = 1.0f + random.nextFloat() * 7.2f
            val targetY = 0.8f + random.nextFloat() * 3.4f
            orbs += EnergyOrb(
                id = allocId(),
                x = x,
                y = -0.35f,
                targetY = targetY,
                value = 25
            )
        }
    }

    private fun updateSpawns(dt: Float) {
        val iterator = pendingSpawns.iterator()
        while (iterator.hasNext()) {
            val next = iterator.next()
            if (next.spawnAtSec <= elapsedTime) {
                iterator.remove()
                spawnsDispatched++
                if (next.waveIndex > currentWave) {
                    currentWave = next.waveIndex
                }
                if (next.bannerText != null) {
                    bannerMessage = next.bannerText
                    bannerTimer = 3.2f
                    if (next.isHugeWave) {
                        soundEngine.playSfx(SoundEffect.WAVE_HORN)
                    }
                }
                spawnMonster(next.entry)
            } else {
                break
            }
        }

        if (mode == BattleMode.SURVIVAL && pendingSpawns.isEmpty() && monsters.isEmpty()) {
            survivalNextWaveDelay += dt
            if (survivalNextWaveDelay >= 2.2f) {
                survivalNextWaveDelay = 0f
                val waveBonus = 20 + survivalWaveIndex * 5
                coinsCollected += waveBonus
                score += survivalWaveIndex * 250
                spawnFloatingText(4.5f, 2.2f, "WAVE CLEAR! +$waveBonus COINS", 0xFFFFD54FL)
                soundEngine.playSfx(SoundEffect.COIN_REWARD)
                scheduleSurvivalWave(survivalWaveIndex + 1, startOffsetSec = 1.5f)
            }
        }
    }

    private fun spawnMonster(entry: WaveSpawnEntry) {
        val type = entry.monsterType
        val lane = entry.preferredLane?.coerceIn(0, LANES - 1) ?: random.nextInt(LANES)
        val hp = type.baseHp * entry.hpMultiplier
        val armor = type.armorHp * entry.hpMultiplier
        val shield = type.shieldHp * entry.hpMultiplier
        monsters += ActiveMonster(
            id = allocId(),
            type = type,
            row = lane,
            x = 9.35f,
            hp = hp,
            maxHp = hp,
            armorHp = armor,
            maxArmorHp = armor,
            shieldHp = shield,
            maxShieldHp = shield,
            speed = type.speedCellsPerSec,
            biteDps = type.biteDps,
            bossName = if (type.isBoss) levelConfig?.bossTitle ?: "Shadow Boss" else null
        )
    }

    private fun updatePlants(dt: Float) {
        val toRemoveIds = mutableSetOf<Int>()
        for (i in plants.indices) {
            var plant = plants[i]
            val newRecoil = (plant.recoil - dt * 3.8f).coerceAtLeast(0f)
            val newFlash = (plant.hitFlash - dt * 4.5f).coerceAtLeast(0f)
            var timer = plant.actionTimer - dt
            var armProg = plant.armProgress

            when (plant.type) {
                PlantType.SUN_BLOOM -> {
                    if (timer <= 0f) {
                        timer = plant.type.actionIntervalSec
                        val orbVal = plant.type.scaledEnergyOutput(plant.level)
                        val offsetX = (random.nextFloat() - 0.5f) * 0.55f
                        val startX = (plant.col + 0.5f + offsetX).coerceIn(0.4f, COLS - 0.4f)
                        orbs += EnergyOrb(
                            id = allocId(),
                            x = startX,
                            y = plant.row + 0.25f,
                            targetY = (plant.row + 0.62f).coerceAtMost(LANES - 0.35f),
                            value = orbVal
                        )
                        plant = plant.copy(recoil = 1f)
                        spawnBurstParticles(plant.col + 0.5f, plant.row + 0.35f, 0xFFFFD54FL, 6, ParticleKind.SPARK)
                    }
                }

                PlantType.PEA_SPROUT -> {
                    val hasTarget = monsters.any { it.row == plant.row && it.x > plant.col + 0.25f && it.x < 9.3f }
                    if (timer <= 0f && hasTarget) {
                        timer = plant.type.actionIntervalSec
                        val dmg = plant.type.scaledDamage(plant.level)
                        projectiles += ActiveProjectile(
                            id = allocId(),
                            kind = ProjectileKind.SEED,
                            row = plant.row,
                            x = plant.col + 0.78f,
                            speed = 5.4f,
                            damage = dmg
                        )
                        plant = plant.copy(recoil = 1f)
                        soundEngine.playSfx(SoundEffect.PEA_SHOOT)
                    } else if (!hasTarget && timer < 0.2f) {
                        timer = 0.2f
                    }
                }

                PlantType.FROST_LILY -> {
                    val hasTarget = monsters.any { it.row == plant.row && it.x > plant.col + 0.25f && it.x < 9.3f }
                    if (timer <= 0f && hasTarget) {
                        timer = plant.type.actionIntervalSec
                        val dmg = plant.type.scaledDamage(plant.level)
                        projectiles += ActiveProjectile(
                            id = allocId(),
                            kind = ProjectileKind.FROST_PETAL,
                            row = plant.row,
                            x = plant.col + 0.78f,
                            speed = 4.9f,
                            damage = dmg
                        )
                        plant = plant.copy(recoil = 1f)
                        soundEngine.playSfx(SoundEffect.FROST_SHOOT)
                    } else if (!hasTarget && timer < 0.2f) {
                        timer = 0.2f
                    }
                }

                PlantType.STONE_ROOT -> {
                    // Pure defensive tank — no periodic attack
                }

                PlantType.BOOM_BERRY -> {
                    armProg = (1f - (timer / plant.type.actionIntervalSec)).coerceIn(0f, 1f)
                    if (timer <= 0f) {
                        val blastDmg = plant.type.scaledDamage(plant.level)
                        val centerX = plant.col + 0.5f
                        detonateBoomBerry(plant.row, centerX, blastDmg)
                        toRemoveIds += plant.id
                    }
                }

                PlantType.LASER_FERN -> {
                    val hasTarget = monsters.any { it.row == plant.row && it.x > plant.col + 0.2f && it.x < 9.35f }
                    if (timer <= 0f && hasTarget) {
                        timer = plant.type.actionIntervalSec
                        val dmg = plant.type.scaledDamage(plant.level)
                        fireLaserBeam(plant.row, plant.col + 0.72f, dmg)
                        plant = plant.copy(recoil = 1f)
                    } else if (!hasTarget && timer < 0.25f) {
                        timer = 0.25f
                    }
                }
            }

            plants[i] = plant.copy(
                actionTimer = timer,
                recoil = if (plant.recoil == 1f) 1f else newRecoil,
                hitFlash = newFlash,
                armProgress = armProg
            )
        }
        if (toRemoveIds.isNotEmpty()) {
            plants.removeAll { it.id in toRemoveIds }
        }
    }

    private fun detonateBoomBerry(centerRow: Int, centerX: Float, damage: Float) {
        soundEngine.playSfx(SoundEffect.BOOM_EXPLODE)
        screenShake = 1f
        particles += VisualParticle(
            id = allocId(),
            x = centerX,
            y = centerRow + 0.5f,
            vx = 0f,
            vy = 0f,
            colorHex = 0xFFFF5722L,
            radius = 1.6f,
            life = 0.42f,
            maxLife = 0.42f,
            kind = ParticleKind.RING
        )
        spawnBurstParticles(centerX, centerRow + 0.5f, 0xFFFF5722L, 22, ParticleKind.EXPLOSION)
        spawnBurstParticles(centerX, centerRow + 0.5f, 0xFFFFD54FL, 12, ParticleKind.SPARK)

        for (i in monsters.indices) {
            val m = monsters[i]
            if (abs(m.row - centerRow) <= 1 && abs(m.x - centerX) <= 1.75f) {
                monsters[i] = applyDamageToMonster(m, damage, piercesShield = true, applyChill = false)
            }
        }
        cleanupDefeatedMonsters()
    }

    private fun fireLaserBeam(row: Int, startX: Float, damage: Float) {
        soundEngine.playSfx(SoundEffect.LASER_FIRE)
        laserBeams += ActiveLaserBeam(
            id = allocId(),
            row = row,
            startX = startX,
            endX = 9.35f,
            life = 0.24f
        )
        for (i in monsters.indices) {
            val m = monsters[i]
            if (m.row == row && m.x >= startX - 0.25f) {
                monsters[i] = applyDamageToMonster(m, damage, piercesShield = true, applyChill = false)
                spawnBurstParticles(m.x, row + 0.5f, 0xFF00E676L, 5, ParticleKind.SPARK)
            }
        }
        cleanupDefeatedMonsters()
    }

    private fun updateProjectiles(dt: Float) {
        val toRemove = mutableSetOf<Int>()
        for (i in projectiles.indices) {
            val proj = projectiles[i]
            val newX = proj.x + proj.speed * dt
            if (newX > 9.6f || newX < -0.4f) {
                toRemove += proj.id
                continue
            }

            if (proj.kind == ProjectileKind.BOSS_SHADOW_BOLT) {
                // Moves left and hits first plant in its row
                val hitPlantIdx = plants.indexOfFirst { p ->
                    p.row == proj.row && abs((p.col + 0.5f) - newX) <= 0.42f
                }
                if (hitPlantIdx >= 0) {
                    val target = plants[hitPlantIdx]
                    val nextHp = target.hp - proj.damage
                    spawnBurstParticles(target.col + 0.5f, target.row + 0.5f, 0xFF7E57C2L, 8, ParticleKind.SHADOW)
                    if (nextHp <= 0f) {
                        plants.removeAt(hitPlantIdx)
                        plantsLost++
                    } else {
                        plants[hitPlantIdx] = target.copy(hp = nextHp, hitFlash = 1f)
                    }
                    toRemove += proj.id
                } else {
                    projectiles[i] = proj.copy(x = newX)
                }
            } else {
                // Player projectile moves right and hits closest monster in lane
                var hitIdx = -1
                var bestDist = 0.46f
                for (mIdx in monsters.indices) {
                    val m = monsters[mIdx]
                    if (m.row == proj.row) {
                        val d = abs(m.x - newX)
                        if (d < bestDist) {
                            bestDist = d
                            hitIdx = mIdx
                        }
                    }
                }
                if (hitIdx >= 0) {
                    val target = monsters[hitIdx]
                    val isFrost = proj.kind == ProjectileKind.FROST_PETAL
                    monsters[hitIdx] = applyDamageToMonster(
                        monster = target,
                        damage = proj.damage,
                        piercesShield = false,
                        applyChill = isFrost
                    )
                    if (isFrost) {
                        spawnBurstParticles(target.x, target.row + 0.45f, 0xFF29B6F6L, 6, ParticleKind.FROST)
                    } else {
                        spawnBurstParticles(target.x, target.row + 0.45f, 0xFF8BC34AL, 4, ParticleKind.SPARK)
                    }
                    toRemove += proj.id
                } else {
                    projectiles[i] = proj.copy(x = newX)
                }
            }
        }
        if (toRemove.isNotEmpty()) {
            projectiles.removeAll { it.id in toRemove }
        }
        cleanupDefeatedMonsters()
    }

    private fun applyDamageToMonster(
        monster: ActiveMonster,
        damage: Float,
        piercesShield: Boolean,
        applyChill: Boolean
    ): ActiveMonster {
        var hp = monster.hp
        var armor = monster.armorHp
        var shield = monster.shieldHp
        var remaining = damage

        if (shield > 0f && !piercesShield) {
            // Shield softens front hits by 30%
            val absorbed = (remaining * 0.7f).coerceAtMost(shield)
            shield = (shield - absorbed).coerceAtLeast(0f)
            remaining = (remaining - absorbed / 0.7f).coerceAtLeast(0f)
            soundEngine.playSfx(SoundEffect.ARMOR_CLANG)
        } else if (armor > 0f && !piercesShield) {
            val absorbed = remaining.coerceAtMost(armor)
            armor = (armor - absorbed).coerceAtLeast(0f)
            remaining -= absorbed
            soundEngine.playSfx(SoundEffect.ARMOR_CLANG)
        } else {
            soundEngine.playSfx(SoundEffect.MONSTER_HIT)
        }

        if (remaining > 0f) {
            hp -= remaining
        }

        return monster.copy(
            hp = hp,
            armorHp = armor,
            shieldHp = shield,
            chillTimer = if (applyChill) 4.2f else monster.chillTimer,
            hitFlash = 1f
        )
    }

    private fun cleanupDefeatedMonsters() {
        val defeated = monsters.filter { it.hp <= 0f }
        if (defeated.isEmpty()) return
        for (m in defeated) {
            monstersDefeated++
            if (m.type.isBoss) {
                bossesDefeated++
                screenShake = 1f
            }
            score += m.type.scoreValue
            coinsCollected += m.type.coinDrop
            soundEngine.playSfx(SoundEffect.MONSTER_DEFEAT)
            val color = if (m.type.isBoss) 0xFF7E57C2L else 0xFFFFD54FL
            spawnBurstParticles(m.x, m.row + 0.5f, color, if (m.type.isBoss) 26 else 10, ParticleKind.SPARK)
            spawnFloatingText(m.x, m.row + 0.25f, "+${m.type.coinDrop}c", 0xFFFFD54FL)
        }
        monsters.removeAll { it.hp <= 0f }
    }

    private fun updateLaserBeams(dt: Float) {
        for (i in laserBeams.indices) {
            laserBeams[i] = laserBeams[i].copy(life = laserBeams[i].life - dt)
        }
        laserBeams.removeAll { it.life <= 0f }
    }

    private fun updateMonsters(dt: Float) {
        val spawnedSummons = mutableListOf<ActiveMonster>()
        for (i in monsters.indices) {
            var m = monsters[i]
            val chill = (m.chillTimer - dt).coerceAtLeast(0f)
            val flash = (m.hitFlash - dt * 5f).coerceAtLeast(0f)
            val speedFactor = if (chill > 0f) 0.55f else 1f

            // Check if blocked by a plant in the same lane right ahead
            val blockerIdx = plants.indexOfFirst { p ->
                p.row == m.row && m.x - (p.col + 0.5f) in 0.05f..0.68f
            }

            if (blockerIdx >= 0) {
                val target = plants[blockerIdx]
                val nextPlantHp = target.hp - m.biteDps * speedFactor * dt
                if (nextPlantHp <= 0f) {
                    plants.removeAt(blockerIdx)
                    plantsLost++
                    spawnBurstParticles(target.col + 0.5f, target.row + 0.5f, 0xFF66BB6AL, 8, ParticleKind.LEAF)
                } else {
                    plants[blockerIdx] = target.copy(hp = nextPlantHp, hitFlash = 0.5f)
                }
                m = m.copy(
                    chillTimer = chill,
                    hitFlash = flash,
                    isBiting = true,
                    walkPhase = m.walkPhase + dt * 6f
                )
            } else {
                val nextX = m.x - m.speed * speedFactor * dt
                m = m.copy(
                    x = nextX,
                    chillTimer = chill,
                    hitFlash = flash,
                    isBiting = false,
                    walkPhase = m.walkPhase + dt * 4.5f * speedFactor
                )
            }

            // Shadow Boss special abilities
            if (m.type.isBoss) {
                val rage = m.hp < m.maxHp * 0.55f
                var abilityTimer = m.bossAbilityTimer - dt * (if (rage) 1.35f else 1f)
                if (abilityTimer <= 0f) {
                    abilityTimer = 6.2f
                    soundEngine.playSfx(SoundEffect.BOSS_ABILITY)
                    screenShake = 0.7f

                    // Ability 1: Shadow Bolt down current lane
                    projectiles += ActiveProjectile(
                        id = allocId(),
                        kind = ProjectileKind.BOSS_SHADOW_BOLT,
                        row = m.row,
                        x = m.x - 0.3f,
                        speed = -3.8f,
                        damage = if (rage) 95f else 65f
                    )

                    // Ability 2: Summon 2 Mud Walkers on adjacent lanes
                    val lanesToSummon = listOf((m.row + 1) % LANES, (m.row + LANES - 1) % LANES)
                    for (summonLane in lanesToSummon) {
                        val summonX = (m.x + 0.35f).coerceAtMost(9.1f)
                        spawnedSummons += ActiveMonster(
                            id = allocId(),
                            type = MonsterType.MUD_WALKER,
                            row = summonLane,
                            x = summonX,
                            hp = MonsterType.MUD_WALKER.baseHp * 0.85f,
                            maxHp = MonsterType.MUD_WALKER.baseHp * 0.85f,
                            armorHp = 0f,
                            maxArmorHp = 0f,
                            shieldHp = 0f,
                            maxShieldHp = 0f,
                            speed = MonsterType.MUD_WALKER.speedCellsPerSec,
                            biteDps = MonsterType.MUD_WALKER.biteDps
                        )
                        spawnBurstParticles(summonX, summonLane + 0.5f, 0xFF7E57C2L, 10, ParticleKind.SHADOW)
                    }

                    // Ability 3: Phase lane shift when damaged
                    if (m.hp < m.maxHp * 0.75f && !m.bossPhaseShifted) {
                        val targetLane = (m.row + 2) % LANES
                        spawnBurstParticles(m.x, m.row + 0.5f, 0xFF7E57C2L, 14, ParticleKind.SHADOW)
                        m = m.copy(row = targetLane, bossPhaseShifted = true)
                        spawnBurstParticles(m.x, targetLane + 0.5f, 0xFFD1C4E9L, 14, ParticleKind.SHADOW)
                        bannerMessage = "SHADOW BOSS SHIFTED LANES!"
                        bannerTimer = 2.0f
                    } else if (rage && random.nextFloat() < 0.45f) {
                        val targetLane = random.nextInt(LANES)
                        if (targetLane != m.row) {
                            spawnBurstParticles(m.x, m.row + 0.5f, 0xFF7E57C2L, 10, ParticleKind.SHADOW)
                            m = m.copy(row = targetLane)
                            spawnBurstParticles(m.x, targetLane + 0.5f, 0xFFD1C4E9L, 10, ParticleKind.SHADOW)
                        }
                    }
                }
                m = m.copy(bossAbilityTimer = abilityTimer)
            }

            monsters[i] = m
        }
        if (spawnedSummons.isNotEmpty()) {
            monsters.addAll(spawnedSummons)
        }
    }

    private fun updateSweepers(dt: Float) {
        for (lane in 0 until LANES) {
            var sw = sweepers[lane]
            if (!sw.active && !sw.spent) {
                val breacher = monsters.any { it.row == lane && it.x <= 0.14f }
                if (breacher) {
                    sw = sw.copy(active = true, x = 0.0f)
                    soundEngine.playSfx(SoundEffect.WAVE_HORN)
                    screenShake = 0.6f
                    bannerMessage = "GUARDIAN SWEEPER ACTIVATED!"
                    bannerTimer = 1.8f
                }
            }
            if (sw.active) {
                val nextX = sw.x + 6.8f * dt
                for (i in monsters.indices) {
                    val m = monsters[i]
                    if (m.row == lane && m.x <= nextX + 0.45f && m.x >= nextX - 0.6f) {
                        monsters[i] = m.copy(hp = 0f, armorHp = 0f, shieldHp = 0f)
                    }
                }
                sw = if (nextX > 9.8f) {
                    sw.copy(active = false, spent = true, x = nextX)
                } else {
                    sw.copy(x = nextX)
                }
            }
            sweepers[lane] = sw
        }
        cleanupDefeatedMonsters()
    }

    private fun updateOrbs(dt: Float) {
        val toRemove = mutableSetOf<Int>()
        for (i in orbs.indices) {
            var orb = orbs[i]
            if (orb.collecting) {
                val nextP = (orb.collectProgress + dt * 2.8f).coerceAtMost(1f)
                val curX = orb.startCollectX + (0.4f - orb.startCollectX) * nextP
                val curY = orb.startCollectY + (-0.4f - orb.startCollectY) * nextP
                orb = orb.copy(x = curX, y = curY, collectProgress = nextP)
                if (nextP >= 1f) toRemove += orb.id
            } else {
                val nextY = if (orb.y < orb.targetY) {
                    (orb.y + 1.35f * dt).coerceAtMost(orb.targetY)
                } else {
                    orb.y
                }
                val nextAge = orb.age + dt
                orb = orb.copy(y = nextY, age = nextAge)
                if (autoCollect && nextAge >= 1.15f && nextY >= orb.targetY - 0.05f) {
                    orbs[i] = orb
                    startOrbCollection(i)
                    continue
                }
                if (nextAge >= orb.maxAge) {
                    toRemove += orb.id
                }
            }
            orbs[i] = orb
        }
        if (toRemove.isNotEmpty()) {
            orbs.removeAll { it.id in toRemove }
        }
    }

    private fun updateParticles(dt: Float) {
        for (i in particles.indices) {
            val p = particles[i]
            particles[i] = p.copy(
                x = p.x + p.vx * dt,
                y = p.y + p.vy * dt,
                life = p.life - dt
            )
        }
        particles.removeAll { it.life <= 0f }
    }

    private fun checkWinLoseConditions(@Suppress("UNUSED_PARAMETER") dt: Float) {
        // Lose condition: monster crosses home gate in a lane whose sweeper was already spent
        val breached = monsters.any { m ->
            m.x <= -0.05f && sweepers[m.row].spent
        }
        if (breached) {
            phase = BattlePhase.DEFEAT
            soundEngine.playSfx(SoundEffect.DEFEAT_MELODY)
            return
        }

        // Win condition (Adventure mode only): all waves dispatched & all monsters defeated
        if (mode == BattleMode.ADVENTURE && pendingSpawns.isEmpty() && monsters.isEmpty()) {
            phase = BattlePhase.VICTORY
            soundEngine.playSfx(SoundEffect.VICTORY_FANFARE)
        }
    }

    private fun spawnBurstParticles(x: Float, y: Float, colorHex: Long, count: Int, kind: ParticleKind) {
        repeat(count) {
            val angle = random.nextFloat() * 6.28318f
            val speed = 0.6f + random.nextFloat() * 2.2f
            val life = 0.35f + random.nextFloat() * 0.35f
            particles += VisualParticle(
                id = allocId(),
                x = x,
                y = y,
                vx = kotlin.math.cos(angle) * speed,
                vy = kotlin.math.sin(angle) * speed - 0.3f,
                colorHex = colorHex,
                radius = 4f + random.nextFloat() * 5f,
                life = life,
                maxLife = life,
                kind = kind
            )
        }
    }

    private fun spawnFloatingText(x: Float, y: Float, text: String, colorHex: Long) {
        particles += VisualParticle(
            id = allocId(),
            x = x,
            y = y,
            vx = 0f,
            vy = -0.85f,
            colorHex = colorHex,
            radius = 14f,
            life = 1.05f,
            maxLife = 1.05f,
            kind = ParticleKind.FLOATING_TEXT,
            text = text
        )
    }

    fun snapshot(): BattleSnapshot {
        val progress = if (mode == BattleMode.ADVENTURE) {
            (spawnsDispatched.toFloat() / totalSpawnsPlanned.toFloat()).coerceIn(0f, 1f)
        } else {
            val rem = pendingSpawns.size
            if (rem == 0) 1f else (1f - (rem / 24f)).coerceIn(0.08f, 0.95f)
        }
        return BattleSnapshot(
            mode = mode,
            levelNumber = levelConfig?.levelNumber ?: 0,
            title = title,
            environment = environment,
            isBossLevel = isBossLevel,
            phase = phase,
            energy = energy,
            score = score,
            coinsCollected = coinsCollected,
            monstersDefeated = monstersDefeated,
            bossesDefeated = bossesDefeated,
            plantsLost = plantsLost,
            currentWave = currentWave,
            totalWaves = totalWaves,
            waveProgress = progress,
            bannerMessage = bannerMessage,
            bannerTimer = bannerTimer,
            selectedPlant = selectedPlant,
            shovelSelected = shovelSelected,
            speedMultiplier = speedMultiplier,
            elapsedTime = elapsedTime,
            screenShake = screenShake,
            cooldownRemaining = cooldownRemaining.toMap(),
            cooldownTotals = cooldownTotals,
            plantLevels = plantLevels,
            unlockedPlants = unlockedPlants,
            plants = plants.toList(),
            monsters = monsters.toList(),
            projectiles = projectiles.toList(),
            laserBeams = laserBeams.toList(),
            orbs = orbs.toList(),
            sweepers = sweepers.toList(),
            particles = particles.toList(),
            activeBoss = monsters.firstOrNull { it.type.isBoss }
        )
    }
}
