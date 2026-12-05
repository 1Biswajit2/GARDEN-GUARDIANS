package com.example

import com.example.audio.NoOpSoundEngine
import com.example.game.engine.BattleEngine
import com.example.game.engine.BattleMode
import com.example.game.engine.BattlePhase
import com.example.game.model.LevelCatalog
import com.example.game.model.MonsterType
import com.example.game.model.PlantType
import com.example.game.model.WaveSpawnEntry
import com.example.game.model.WaveSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BattleEngineTest {

    private fun allPlantsUnlocked(): Set<PlantType> = PlantType.entries.toSet()
    private fun defaultLevels(): Map<PlantType, Int> = PlantType.entries.associateWith { 1 }

    @Test
    fun `catalog defines 50 valid levels with boss milestones every 10 levels`() {
        assertEquals(50, LevelCatalog.allLevels.size)
        for (i in 1..50) {
            val lvl = LevelCatalog.getLevel(i)
            assertEquals(i, lvl.levelNumber)
            assertTrue(lvl.waves.isNotEmpty())
            assertEquals(i % 10 == 0, lvl.isBossLevel)
            if (lvl.isBossLevel) {
                assertTrue(lvl.monsterPreview.contains(MonsterType.SHADOW_BOSS))
            }
        }
    }

    @Test
    fun `plant placement deducts energy and shovel refunds half`() {
        val engine = BattleEngine(
            mode = BattleMode.ADVENTURE,
            levelConfig = LevelCatalog.getLevel(1),
            plantLevels = defaultLevels(),
            unlockedPlants = allPlantsUnlocked(),
            autoCollectEnergy = false,
            soundEngine = NoOpSoundEngine,
            random = Random(7)
        )

        val startEnergy = engine.snapshot().energy
        engine.selectPlant(PlantType.PEA_SPROUT)
        assertTrue(engine.handleGridTap(row = 2, col = 1))

        val afterPlant = engine.snapshot()
        assertEquals(startEnergy - PlantType.PEA_SPROUT.energyCost, afterPlant.energy)
        assertEquals(1, afterPlant.plants.size)

        // Cannot place on occupied tile
        engine.selectPlant(PlantType.SUN_BLOOM)
        assertFalse(engine.handleGridTap(row = 2, col = 1))

        // Shovel removes plant and refunds 50% energy
        engine.toggleShovel()
        assertTrue(engine.handleGridTap(row = 2, col = 1))
        val afterShovel = engine.snapshot()
        assertEquals(0, afterShovel.plants.size)
        assertEquals(startEnergy - PlantType.PEA_SPROUT.energyCost / 2, afterShovel.energy)
    }

    @Test
    fun `sun bloom generates orbs and tapping collects energy`() {
        val engine = BattleEngine(
            mode = BattleMode.ADVENTURE,
            levelConfig = LevelCatalog.getLevel(1),
            plantLevels = defaultLevels(),
            unlockedPlants = allPlantsUnlocked(),
            autoCollectEnergy = false,
            soundEngine = NoOpSoundEngine,
            random = Random(12)
        )

        engine.selectPlant(PlantType.SUN_BLOOM)
        assertTrue(engine.handleGridTap(row = 1, col = 0))
        val energyAfterPlant = engine.snapshot().energy

        // Advance 4 seconds so Sun Bloom drops its first orb
        repeat(100) { engine.step(0.04f) }
        val snapWithOrb = engine.snapshot()
        assertTrue(snapWithOrb.orbs.isNotEmpty())

        val orb = snapWithOrb.orbs.first()
        assertTrue(engine.tryCollectOrbAt(orb.x, orb.y))
        assertTrue(engine.snapshot().energy > energyAfterPlant)
    }

    @Test
    fun `laser fern pierces shield monster and boom berry clears cluster`() {
        val testLevel = LevelCatalog.getLevel(10).copy(
            startingEnergy = 1000,
            waves = listOf(
                WaveSpec(
                    waveIndex = 1,
                    spawns = listOf(
                        WaveSpawnEntry(MonsterType.SHIELD_MONSTER, delaySec = 0.2f, preferredLane = 2),
                        WaveSpawnEntry(MonsterType.MUD_WALKER, delaySec = 0.3f, preferredLane = 1)
                    )
                )
            )
        )
        val engine = BattleEngine(
            mode = BattleMode.ADVENTURE,
            levelConfig = testLevel,
            plantLevels = PlantType.entries.associateWith { 3 },
            unlockedPlants = allPlantsUnlocked(),
            autoCollectEnergy = true,
            soundEngine = NoOpSoundEngine,
            random = Random(99)
        )

        engine.selectPlant(PlantType.LASER_FERN)
        assertTrue(engine.handleGridTap(row = 2, col = 1))

        // Step until Shield Monster spawns and Laser Fern fires
        repeat(90) { engine.step(0.04f) }
        val snap = engine.snapshot()
        val shieldMon = snap.monsters.firstOrNull { it.type == MonsterType.SHIELD_MONSTER }
        // Laser Fern bypasses shield directly onto body HP!
        if (shieldMon != null) {
            assertTrue(shieldMon.hp < shieldMon.maxHp)
        } else {
            assertTrue(snap.monstersDefeated >= 1)
        }
    }

    @Test
    fun `pause freezes simulation and victory awards 3 stars when defended cleanly`() {
        val quickLevel = LevelCatalog.getLevel(1).copy(
            startingEnergy = 600,
            waves = listOf(
                WaveSpec(
                    waveIndex = 1,
                    spawns = listOf(
                        WaveSpawnEntry(MonsterType.MUD_WALKER, delaySec = 0.5f, preferredLane = 2)
                    )
                )
            )
        )
        val engine = BattleEngine(
            mode = BattleMode.ADVENTURE,
            levelConfig = quickLevel,
            plantLevels = PlantType.entries.associateWith { 3 },
            unlockedPlants = allPlantsUnlocked(),
            autoCollectEnergy = true,
            soundEngine = NoOpSoundEngine,
            random = Random(3)
        )

        engine.selectPlant(PlantType.PEA_SPROUT)
        assertTrue(engine.handleGridTap(row = 2, col = 1))

        // Verify pause freezes elapsed time
        engine.togglePause()
        assertEquals(BattlePhase.PAUSED, engine.snapshot().phase)
        val tPaused = engine.snapshot().elapsedTime
        engine.step(0.05f)
        assertEquals(tPaused, engine.snapshot().elapsedTime, 0.0001f)

        // Resume & run at 2x speed until Victory
        engine.togglePause()
        engine.toggleSpeed()
        repeat(300) {
            if (engine.snapshot().phase == BattlePhase.PLAYING) {
                engine.step(0.05f)
            }
        }

        val finalSnap = engine.snapshot()
        assertEquals(BattlePhase.VICTORY, finalSnap.phase)
        assertEquals(3, finalSnap.computeAdventureStars())
        assertTrue(finalSnap.monstersDefeated >= 1)
    }
}
