package com.example

import com.example.data.AchievementProgressEntity
import com.example.data.GameDao
import com.example.data.GameProgressRepository
import com.example.data.LevelProgressEntity
import com.example.data.PlantUpgradeEntity
import com.example.data.PlayerProfileEntity
import com.example.game.model.LevelCatalog
import com.example.game.model.PlantType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class InMemoryGameDao : GameDao {
    private val profile = MutableStateFlow<PlayerProfileEntity?>(null)
    private val levels = MutableStateFlow<List<LevelProgressEntity>>(emptyList())
    private val plants = MutableStateFlow<List<PlantUpgradeEntity>>(emptyList())
    private val achievements = MutableStateFlow<List<AchievementProgressEntity>>(emptyList())

    override fun observeProfile(): Flow<PlayerProfileEntity?> = profile
    override suspend fun getProfileOnce(): PlayerProfileEntity? = profile.value
    override suspend fun upsertProfile(profile: PlayerProfileEntity) { this.profile.value = profile }

    override fun observeAllLevels(): Flow<List<LevelProgressEntity>> = levels
    override suspend fun getAllLevelsOnce(): List<LevelProgressEntity> = levels.value
    override suspend fun getLevelOnce(levelNumber: Int): LevelProgressEntity? =
        levels.value.firstOrNull { it.levelNumber == levelNumber }
    override suspend fun upsertLevels(levels: List<LevelProgressEntity>) {
        val map = this.levels.value.associateBy { it.levelNumber }.toMutableMap()
        levels.forEach { map[it.levelNumber] = it }
        this.levels.value = map.values.sortedBy { it.levelNumber }
    }
    override suspend fun upsertLevel(level: LevelProgressEntity) = upsertLevels(listOf(level))

    override fun observeAllPlants(): Flow<List<PlantUpgradeEntity>> = plants
    override suspend fun getAllPlantsOnce(): List<PlantUpgradeEntity> = plants.value
    override suspend fun getPlantOnce(plantKey: String): PlantUpgradeEntity? =
        plants.value.firstOrNull { it.plantKey == plantKey }
    override suspend fun upsertPlants(plants: List<PlantUpgradeEntity>) {
        val map = this.plants.value.associateBy { it.plantKey }.toMutableMap()
        plants.forEach { map[it.plantKey] = it }
        this.plants.value = map.values.toList()
    }
    override suspend fun upsertPlant(plant: PlantUpgradeEntity) = upsertPlants(listOf(plant))

    override fun observeAllAchievements(): Flow<List<AchievementProgressEntity>> = achievements
    override suspend fun getAllAchievementsOnce(): List<AchievementProgressEntity> = achievements.value
    override suspend fun upsertAchievements(achievements: List<AchievementProgressEntity>) {
        val map = this.achievements.value.associateBy { it.achievementKey }.toMutableMap()
        achievements.forEach { map[it.achievementKey] = it }
        this.achievements.value = map.values.toList()
    }
    override suspend fun upsertAchievement(achievement: AchievementProgressEntity) =
        upsertAchievements(listOf(achievement))
}

class GameProgressRepositoryTest {

    private lateinit var repo: GameProgressRepository

    @Before
    fun setUp() {
        repo = GameProgressRepository(InMemoryGameDao())
    }

    @Test
    fun `initializes 50 levels 6 plants and 12 achievements`() = runTest {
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

        assertEquals(60, repo.claimDailyReward(todayKey = "2026-12-05"))
        assertEquals(initialCoins + 60, repo.profileFlow.first().coins)
        assertEquals(0, repo.claimDailyReward(todayKey = "2026-12-05"))
        assertEquals(90, repo.claimDailyReward(todayKey = "2026-12-06"))
        assertEquals(2, repo.profileFlow.first().dailyStreak)
    }

    @Test
    fun `adventure victory unlocks next level plant upgrade and achievement`() = runTest {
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
        assertTrue(repo.levelsFlow.first().first { it.levelNumber == 2 }.unlocked)
        assertTrue(repo.plantsFlow.first().first { it.plantKey == PlantType.STONE_ROOT.key }.unlocked)

        assertTrue(repo.upgradePlant(PlantType.PEA_SPROUT))
        assertEquals(2, repo.plantsFlow.first().first { it.plantKey == PlantType.PEA_SPROUT.key }.upgradeLevel)

        val firstAch = repo.achievementsFlow.first().first { it.achievementKey == "first_sprout" }
        assertTrue(firstAch.unlocked)
        assertEquals(60, repo.claimAchievement("first_sprout"))
    }

    @Test
    fun `survival high scores and settings persist`() = runTest {
        repo.ensureInitialized()
        val surv = repo.recordSurvivalResult(
            wavesCleared = 6,
            score = 4500,
            monstersDefeated = 62,
            bossesDefeated = 1,
            bonusCoinsCollected = 110
        )
        assertTrue(surv.isNewSurvivalRecord)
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
