package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlayerProfileEntity::class,
        LevelProgressEntity::class,
        PlantUpgradeEntity::class,
        AchievementProgressEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GardenDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        @Volatile
        private var INSTANCE: GardenDatabase? = null

        fun getInstance(context: Context): GardenDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GardenDatabase::class.java,
                    "garden_guardians_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
