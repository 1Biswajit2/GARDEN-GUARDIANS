package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val coins: Int = 100,
    val survivalBestWave: Int = 0,
    val survivalHighScore: Int = 0,
    val totalMonstersDefeated: Int = 0,
    val totalBossesDefeated: Int = 0,
    val dailyStreak: Int = 0,
    val lastDailyClaimDate: String = "",
    val musicVolume: Float = 0.65f,
    val sfxVolume: Float = 0.85f,
    val musicMuted: Boolean = false,
    val sfxMuted: Boolean = false,
    val autoCollectEnergy: Boolean = false
)

@Entity(tableName = "level_progress")
data class LevelProgressEntity(
    @PrimaryKey val levelNumber: Int,
    val worldIndex: Int,
    val unlocked: Boolean,
    val completed: Boolean = false,
    val stars: Int = 0,
    val bestScore: Int = 0
)

@Entity(tableName = "plant_upgrades")
data class PlantUpgradeEntity(
    @PrimaryKey val plantKey: String,
    val unlocked: Boolean,
    val upgradeLevel: Int = 1
)

@Entity(tableName = "achievement_progress")
data class AchievementProgressEntity(
    @PrimaryKey val achievementKey: String,
    val currentProgress: Int = 0,
    val unlocked: Boolean = false,
    val claimed: Boolean = false
)
