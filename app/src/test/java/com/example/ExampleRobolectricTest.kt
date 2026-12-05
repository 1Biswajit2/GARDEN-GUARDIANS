package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.GameProgressRepository
import com.example.data.GardenDatabase
import com.example.game.model.LevelCatalog
import com.example.game.model.PlantType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var db: GardenDatabase
    private lateinit var repo: GameProgressRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, GardenDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = GameProgressRepository(db.gameDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `app name matches Garden Guardians`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Garden Guardians", context.getString(R.string.app_name))
    }

    @Test
    fun `repository initializes 50 levels 6 plants and 12 achievements`() = runTest {
        repo.ensureInitialized()
        val levels = repo.levelsFlow.first()
        val plants = repo.plantsFlow.first()
        val achievements = repo.achievementsFlow.first()

        assertEquals(LevelCatalog.TOTAL_LEVELS, levels.size)
        assertTrue(levels.first { it.levelNumber == 1 }.unlocked)
        assertFalse(levels.first { it.levelNumber == 2 }.unlocked)
        assertEquals(PlantType.entries.size, plants.size)
        assertTrue(plants.first { it.plantKey == PlantType.SUN_BLOOM.key }.unlocked)
        assertTrue(plants.first { it.plantKey == PlantType.PEA_SPROUT.key }.unlocked)
        assertFalse(plants.first { it.plantKey == PlantType.LASER_FERN.key }.unlocked)
        assertEquals(12, achievements.size)
    }

    @Test
    fun `daily rewards grant coins once per day and advance streak`() = runTest {
        repo.ensureInitialized()
        val initialCoins = repo.profileFlow.first().coins

        val day1Coins = repo.claimDailyReward(todayKey = "2026-12-05")
        assertEquals(60, day1Coins)
        assertEquals(initialCoins + 60, repo.profileFlow.first().coins)

        // Same day double-claim returns 0
        assertEquals(0, repo.claimDailyReward(todayKey = "2026-12-05"))

        // Next consecutive day awards Day 2 (90 coins)
        val day2Coins = repo.claimDailyReward(todayKey = "2026-12-06")
        assertEquals(90, day2Coins)
        assertEquals(2, repo.profileFlow.first().dailyStreak)
    }

    @Test
    fun `adventure victory unlocks next level milestone plant upgrades and achievements`() = runTest {
        repo.ensureInitialized()

        val summary = repo.recordAdventureVictory(
            levelNumber = 1,
            starsEarned = 3,
            score = 1200,
            monstersDefeated = 10,
            bossDefeated = false,
            bonusCoinsCollected = 40
        )

        assertEquals(3, summary.starsEarned)
        assertEquals(PlantType.STONE_ROOT, summary.unlockedPlant)

        val levels = repo.levelsFlow.first()
        assertTrue(levels.first { it.levelNumber == 1 }.completed)
        assertEquals(3, levels.first { it.levelNumber == 1 }.stars)
        assertTrue(levels.first { it.levelNumber == 2 }.unlocked)

        val plants = repo.plantsFlow.first()
        assertTrue(plants.first { it.plantKey == PlantType.STONE_ROOT.key }.unlocked)

        // Upgrade Pea Sprout (costs 120 coins; player now has plenty)
        val upgraded = repo.upgradePlant(PlantType.PEA_SPROUT)
        assertTrue(upgraded)
        assertEquals(2, repo.plantsFlow.first().first { it.plantKey == PlantType.PEA_SPROUT.key }.upgradeLevel)

        // First Sprout achievement should be unlocked & claimable
        val firstAch = repo.achievementsFlow.first().first { it.achievementKey == "first_sprout" }
        assertTrue(firstAch.unlocked)
        val claimedCoins = repo.claimAchievement("first_sprout")
        assertEquals(60, claimedCoins)
    }

    @Test
    fun `survival high scores and audio settings persist`() = runTest {
        repo.ensureInitialized()
        val surv = repo.recordSurvivalResult(
            wavesCleared = 6,
            score = 4500,
            monstersDefeated = 62,
            bossesDefeated = 1,
            bonusCoinsCollected = 110
        )
        assertTrue(surv.isNewSurvivalRecord)
        assertNotNull(surv)

        repo.updateAudioSettings(
            musicVolume = 0.4f,
            sfxVolume = 0.7f,
            musicMuted = true,
            sfxMuted = false,
            autoCollectEnergy = true
        )

        val profile = repo.profileFlow.first()
        assertEquals(6, profile.survivalBestWave)
        assertEquals(4500, profile.survivalHighScore)
        assertEquals(0.4f, profile.musicVolume, 0.01f)
        assertTrue(profile.musicMuted)
        assertTrue(profile.autoCollectEnergy)
    }
}
