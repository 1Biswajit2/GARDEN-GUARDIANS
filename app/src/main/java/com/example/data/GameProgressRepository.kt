package com.example.data

import com.example.game.model.AchievementCatalog
import com.example.game.model.DailyRewardCatalog
import com.example.game.model.LevelCatalog
import com.example.game.model.PlantType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class DailyRewardStatus(
    val canClaimToday: Boolean,
    val currentStreakDay: Int, // 1..7 next or current day
    val claimedDaysCount: Int,
    val todayCoins: Int
)

data class BattleRewardSummary(
    val coinsEarned: Int,
    val starsEarned: Int,
    val unlockedPlant: PlantType?,
    val isNewSurvivalRecord: Boolean
)

object LocalDateHelper {
    private fun formatter(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayKey(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return formatter().format(cal.time)
    }

    fun daysBetween(previousDateKey: String, currentDateKey: String): Int {
        if (previousDateKey.isBlank() || currentDateKey.isBlank()) return -1
        return try {
            val prev = formatter().parse(previousDateKey) ?: return -1
            val curr = formatter().parse(currentDateKey) ?: return -1
            val diffMs = curr.time - prev.time
            (diffMs / (24L * 60L * 60L * 1000L)).toInt()
        } catch (_: Exception) {
            -1
        }
    }
}

class GameProgressRepository(private val dao: GameDao) {

    val profileFlow: Flow<PlayerProfileEntity> =
        dao.observeProfile().map { it ?: PlayerProfileEntity() }

    val levelsFlow: Flow<List<LevelProgressEntity>> = dao.observeAllLevels()

    val plantsFlow: Flow<List<PlantUpgradeEntity>> = dao.observeAllPlants()

    val achievementsFlow: Flow<List<AchievementProgressEntity>> = dao.observeAllAchievements()

    suspend fun ensureInitialized() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(PlayerProfileEntity())
        }
        val existingLevels = dao.getAllLevelsOnce()
        if (existingLevels.size < LevelCatalog.TOTAL_LEVELS) {
            val existingMap = existingLevels.associateBy { it.levelNumber }
            val fullList = LevelCatalog.allLevels.map { cfg ->
                existingMap[cfg.levelNumber] ?: LevelProgressEntity(
                    levelNumber = cfg.levelNumber,
                    worldIndex = cfg.worldIndex,
                    unlocked = cfg.levelNumber == 1
                )
            }
            dao.upsertLevels(fullList)
        }
        val existingPlants = dao.getAllPlantsOnce()
        if (existingPlants.size < PlantType.entries.size) {
            val existingMap = existingPlants.associateBy { it.plantKey }
            val fullPlants = PlantType.entries.map { type ->
                existingMap[type.key] ?: PlantUpgradeEntity(
                    plantKey = type.key,
                    unlocked = type.unlockLevel <= 1,
                    upgradeLevel = 1
                )
            }
            dao.upsertPlants(fullPlants)
        }
        val existingAchievements = dao.getAllAchievementsOnce()
        if (existingAchievements.size < AchievementCatalog.all.size) {
            val existingMap = existingAchievements.associateBy { it.achievementKey }
            val fullAch = AchievementCatalog.all.map { spec ->
                existingMap[spec.key] ?: AchievementProgressEntity(
                    achievementKey = spec.key,
                    currentProgress = 0,
                    unlocked = false,
                    claimed = false
                )
            }
            dao.upsertAchievements(fullAch)
        }
    }

    fun computeDailyStatus(
        profile: PlayerProfileEntity,
        todayKey: String = LocalDateHelper.todayKey()
    ): DailyRewardStatus {
        val last = profile.lastDailyClaimDate
        if (last.isBlank()) {
            return DailyRewardStatus(
                canClaimToday = true,
                currentStreakDay = 1,
                claimedDaysCount = 0,
                todayCoins = DailyRewardCatalog.days[0].coins
            )
        }
        val diff = LocalDateHelper.daysBetween(last, todayKey)
        return when {
            diff == 0 -> {
                val claimed = profile.dailyStreak.coerceIn(1, 7)
                DailyRewardStatus(
                    canClaimToday = false,
                    currentStreakDay = claimed,
                    claimedDaysCount = claimed,
                    todayCoins = DailyRewardCatalog.days[claimed - 1].coins
                )
            }
            diff == 1 -> {
                val nextDay = (profile.dailyStreak % 7) + 1
                DailyRewardStatus(
                    canClaimToday = true,
                    currentStreakDay = nextDay,
                    claimedDaysCount = if (nextDay == 1) 0 else profile.dailyStreak.coerceIn(0, 6),
                    todayCoins = DailyRewardCatalog.days[nextDay - 1].coins
                )
            }
            else -> {
                // Streak reset after missing a day
                DailyRewardStatus(
                    canClaimToday = true,
                    currentStreakDay = 1,
                    claimedDaysCount = 0,
                    todayCoins = DailyRewardCatalog.days[0].coins
                )
            }
        }
    }

    suspend fun claimDailyReward(todayKey: String = LocalDateHelper.todayKey()): Int {
        ensureInitialized()
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val status = computeDailyStatus(profile, todayKey)
        if (!status.canClaimToday) return 0

        val updated = profile.copy(
            coins = profile.coins + status.todayCoins,
            dailyStreak = status.currentStreakDay,
            lastDailyClaimDate = todayKey
        )
        dao.upsertProfile(updated)
        return status.todayCoins
    }

    suspend fun upgradePlant(plantType: PlantType): Boolean {
        ensureInitialized()
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val plant = dao.getPlantOnce(plantType.key) ?: return false
        if (!plant.unlocked || plant.upgradeLevel >= PlantType.MAX_PLANT_LEVEL) return false
        val cost = plantType.upgradeCost(plant.upgradeLevel)
        if (profile.coins < cost) return false

        val newLevel = plant.upgradeLevel + 1
        dao.upsertProfile(profile.copy(coins = profile.coins - cost))
        dao.upsertPlant(plant.copy(upgradeLevel = newLevel))
        refreshAchievements()
        return true
    }

    suspend fun recordAdventureVictory(
        levelNumber: Int,
        starsEarned: Int,
        score: Int,
        monstersDefeated: Int,
        bossDefeated: Boolean,
        bonusCoinsCollected: Int
    ): BattleRewardSummary {
        ensureInitialized()
        val cfg = LevelCatalog.getLevel(levelNumber)
        val existingLevel = dao.getLevelOnce(levelNumber) ?: LevelProgressEntity(
            levelNumber = levelNumber,
            worldIndex = cfg.worldIndex,
            unlocked = true
        )
        val firstClear = !existingLevel.completed
        val baseReward = if (firstClear) cfg.rewardCoins else (cfg.rewardCoins * 0.45f).toInt().coerceAtLeast(25)
        val starBonus = starsEarned * 15
        val totalCoins = baseReward + starBonus + bonusCoinsCollected

        dao.upsertLevel(
            existingLevel.copy(
                unlocked = true,
                completed = true,
                stars = maxOf(existingLevel.stars, starsEarned.coerceIn(1, 3)),
                bestScore = maxOf(existingLevel.bestScore, score)
            )
        )

        // Unlock next level
        if (levelNumber < LevelCatalog.TOTAL_LEVELS) {
            val next = dao.getLevelOnce(levelNumber + 1)
            if (next != null && !next.unlocked) {
                dao.upsertLevel(next.copy(unlocked = true))
            }
        }

        // Unlock milestone plant if newly unlocked
        var newlyUnlockedPlant: PlantType? = null
        val unlockPlant = cfg.unlockPlantOnComplete
        if (unlockPlant != null) {
            val plantRow = dao.getPlantOnce(unlockPlant.key)
            if (plantRow != null && !plantRow.unlocked) {
                dao.upsertPlant(plantRow.copy(unlocked = true))
                newlyUnlockedPlant = unlockPlant
            }
        }

        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(
            profile.copy(
                coins = profile.coins + totalCoins,
                totalMonstersDefeated = profile.totalMonstersDefeated + monstersDefeated,
                totalBossesDefeated = profile.totalBossesDefeated + if (bossDefeated) 1 else 0
            )
        )

        refreshAchievements()
        return BattleRewardSummary(
            coinsEarned = totalCoins,
            starsEarned = starsEarned,
            unlockedPlant = newlyUnlockedPlant,
            isNewSurvivalRecord = false
        )
    }

    suspend fun recordSurvivalResult(
        wavesCleared: Int,
        score: Int,
        monstersDefeated: Int,
        bossesDefeated: Int,
        bonusCoinsCollected: Int
    ): BattleRewardSummary {
        ensureInitialized()
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val isNewRecord = wavesCleared > profile.survivalBestWave || score > profile.survivalHighScore
        val totalCoins = (wavesCleared * 22 + bonusCoinsCollected).coerceAtLeast(10)

        dao.upsertProfile(
            profile.copy(
                coins = profile.coins + totalCoins,
                survivalBestWave = maxOf(profile.survivalBestWave, wavesCleared),
                survivalHighScore = maxOf(profile.survivalHighScore, score),
                totalMonstersDefeated = profile.totalMonstersDefeated + monstersDefeated,
                totalBossesDefeated = profile.totalBossesDefeated + bossesDefeated
            )
        )
        refreshAchievements()
        return BattleRewardSummary(
            coinsEarned = totalCoins,
            starsEarned = 0,
            unlockedPlant = null,
            isNewSurvivalRecord = isNewRecord
        )
    }

    suspend fun claimAchievement(achievementKey: String): Int {
        ensureInitialized()
        val spec = AchievementCatalog.all.firstOrNull { it.key == achievementKey } ?: return 0
        val allRows = dao.getAllAchievementsOnce()
        val row = allRows.firstOrNull { it.achievementKey == achievementKey } ?: return 0
        if (!row.unlocked || row.claimed) return 0

        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(profile.copy(coins = profile.coins + spec.rewardCoins))
        dao.upsertAchievement(row.copy(claimed = true))
        return spec.rewardCoins
    }

    suspend fun updateAudioSettings(
        musicVolume: Float? = null,
        sfxVolume: Float? = null,
        musicMuted: Boolean? = null,
        sfxMuted: Boolean? = null,
        autoCollectEnergy: Boolean? = null
    ) {
        ensureInitialized()
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(
            profile.copy(
                musicVolume = musicVolume?.coerceIn(0f, 1f) ?: profile.musicVolume,
                sfxVolume = sfxVolume?.coerceIn(0f, 1f) ?: profile.sfxVolume,
                musicMuted = musicMuted ?: profile.musicMuted,
                sfxMuted = sfxMuted ?: profile.sfxMuted,
                autoCollectEnergy = autoCollectEnergy ?: profile.autoCollectEnergy
            )
        )
    }

    suspend fun resetAllProgress() {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(
            PlayerProfileEntity(
                musicVolume = current.musicVolume,
                sfxVolume = current.sfxVolume,
                musicMuted = current.musicMuted,
                sfxMuted = current.sfxMuted,
                autoCollectEnergy = current.autoCollectEnergy
            )
        )
        dao.upsertLevels(
            LevelCatalog.allLevels.map { cfg ->
                LevelProgressEntity(
                    levelNumber = cfg.levelNumber,
                    worldIndex = cfg.worldIndex,
                    unlocked = cfg.levelNumber == 1
                )
            }
        )
        dao.upsertPlants(
            PlantType.entries.map { type ->
                PlantUpgradeEntity(
                    plantKey = type.key,
                    unlocked = type.unlockLevel <= 1,
                    upgradeLevel = 1
                )
            }
        )
        dao.upsertAchievements(
            AchievementCatalog.all.map { spec ->
                AchievementProgressEntity(
                    achievementKey = spec.key,
                    currentProgress = 0,
                    unlocked = false,
                    claimed = false
                )
            }
        )
    }

    private suspend fun refreshAchievements() {
        val profile = dao.getProfileOnce() ?: return
        val levels = dao.getAllLevelsOnce()
        val plants = dao.getAllPlantsOnce()
        val existing = dao.getAllAchievementsOnce().associateBy { it.achievementKey }

        val completedLevels = levels.count { it.completed }
        val totalStars = levels.sumOf { it.stars }
        val maxPlantLevel = plants.maxOfOrNull { it.upgradeLevel } ?: 1

        val updated = AchievementCatalog.all.map { spec ->
            val currentRow = existing[spec.key] ?: AchievementProgressEntity(spec.key)
            val progress = when (spec.key) {
                "first_sprout", "meadow_hero", "botanical_master", "garden_legend" -> completedLevels
                "star_gazer", "constellation" -> totalStars
                "monster_hunter", "monster_slayer" -> profile.totalMonstersDefeated
                "boss_breaker", "boss_champion" -> profile.totalBossesDefeated
                "survivalist" -> profile.survivalBestWave
                "green_thumb" -> maxPlantLevel
                else -> currentRow.currentProgress
            }
            val isUnlocked = currentRow.unlocked || progress >= spec.target
            currentRow.copy(
                currentProgress = progress.coerceAtMost(spec.target),
                unlocked = isUnlocked
            )
        }
        dao.upsertAchievements(updated)
    }
}
