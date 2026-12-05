package com.example.game.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

enum class PlantType(
    val key: String,
    val displayName: String,
    val roleLabel: String,
    val description: String,
    val energyCost: Int,
    val baseHp: Float,
    val baseDamage: Float,
    val baseCooldownSec: Float,
    val actionIntervalSec: Float,
    val unlockLevel: Int,
    val accentColor: Color
) {
    SUN_BLOOM(
        key = "sun_bloom",
        displayName = "Sun Bloom",
        roleLabel = "Energy Producer",
        description = "Radiant golden blossom that generates glowing garden energy orbs.",
        energyCost = 50,
        baseHp = 95f,
        baseDamage = 0f,
        baseCooldownSec = 4.5f,
        actionIntervalSec = 8.5f,
        unlockLevel = 1,
        accentColor = Color(0xFFFFB300)
    ),
    PEA_SPROUT(
        key = "pea_sprout",
        displayName = "Pea Sprout",
        roleLabel = "Rapid Shooter",
        description = "Plucky twin-leaf shooter firing crisp energy seeds straight down its lane.",
        energyCost = 100,
        baseHp = 115f,
        baseDamage = 24f,
        baseCooldownSec = 4.2f,
        actionIntervalSec = 1.35f,
        unlockLevel = 1,
        accentColor = Color(0xFF43A047)
    ),
    STONE_ROOT(
        key = "stone_root",
        displayName = "Stone Root",
        roleLabel = "Heavy Barrier",
        description = "Moss-covered ancient boulder root that blocks hungry monsters in their tracks.",
        energyCost = 50,
        baseHp = 520f,
        baseDamage = 0f,
        baseCooldownSec = 8.5f,
        actionIntervalSec = 999f,
        unlockLevel = 2,
        accentColor = Color(0xFF78909C)
    ),
    FROST_LILY(
        key = "frost_lily",
        displayName = "Frost Lily",
        roleLabel = "Frost Control",
        description = "Crystalline ice blossom whose frost petals damage and chill monsters by 45%.",
        energyCost = 150,
        baseHp = 115f,
        baseDamage = 22f,
        baseCooldownSec = 5.5f,
        actionIntervalSec = 1.55f,
        unlockLevel = 4,
        accentColor = Color(0xFF29B6F6)
    ),
    BOOM_BERRY(
        key = "boom_berry",
        displayName = "Boom Berry",
        roleLabel = "3x3 Blast",
        description = "Volatile ruby berry cluster that detonates in a huge 3x3 area-of-effect blast.",
        energyCost = 150,
        baseHp = 120f,
        baseDamage = 320f,
        baseCooldownSec = 14.0f,
        actionIntervalSec = 0.85f,
        unlockLevel = 6,
        accentColor = Color(0xFFFF5722)
    ),
    LASER_FERN(
        key = "laser_fern",
        displayName = "Laser Fern",
        roleLabel = "Lane Pierce",
        description = "Arcane emerald fern that fires a piercing beam through every monster and shield in its lane.",
        energyCost = 200,
        baseHp = 130f,
        baseDamage = 48f,
        baseCooldownSec = 7.0f,
        actionIntervalSec = 2.0f,
        unlockLevel = 8,
        accentColor = Color(0xFF00E676)
    );

    fun scaledHp(level: Int): Float = baseHp * (1f + (level.coerceIn(1, MAX_PLANT_LEVEL) - 1) * 0.22f)

    fun scaledDamage(level: Int): Float = baseDamage * (1f + (level.coerceIn(1, MAX_PLANT_LEVEL) - 1) * 0.25f)

    fun scaledEnergyOutput(level: Int): Int {
        if (this != SUN_BLOOM) return 0
        return 25 + (level.coerceIn(1, MAX_PLANT_LEVEL) - 1) * 5
    }

    fun scaledCooldown(level: Int): Float =
        (baseCooldownSec * (1f - (level.coerceIn(1, MAX_PLANT_LEVEL) - 1) * 0.08f)).coerceAtLeast(1.8f)

    fun upgradeCost(currentLevel: Int): Int = when (currentLevel) {
        1 -> 120
        2 -> 240
        3 -> 420
        4 -> 680
        else -> 0
    }

    companion object {
        const val MAX_PLANT_LEVEL = 5

        fun fromKey(key: String): PlantType =
            entries.firstOrNull { it.key == key } ?: PEA_SPROUT
    }
}

enum class MonsterType(
    val key: String,
    val displayName: String,
    val description: String,
    val baseHp: Float,
    val armorHp: Float,
    val shieldHp: Float,
    val speedCellsPerSec: Float,
    val biteDps: Float,
    val coinDrop: Int,
    val scoreValue: Int,
    val isBoss: Boolean = false
) {
    MUD_WALKER(
        key = "mud_walker",
        displayName = "Mud Walker",
        description = "Steady bog prowler marching toward the garden gate.",
        baseHp = 95f,
        armorHp = 0f,
        shieldHp = 0f,
        speedCellsPerSec = 0.26f,
        biteDps = 22f,
        coinDrop = 4,
        scoreValue = 100
    ),
    FOREST_RUNNER(
        key = "forest_runner",
        displayName = "Forest Runner",
        description = "Nimble thorny sprinter that dashes rapidly down undefended lanes.",
        baseHp = 75f,
        armorHp = 0f,
        shieldHp = 0f,
        speedCellsPerSec = 0.48f,
        biteDps = 24f,
        coinDrop = 6,
        scoreValue = 140
    ),
    IRON_HELMET(
        key = "iron_helmet",
        displayName = "Iron Helmet",
        description = "Tough bruiser wearing a riveted iron helm that absorbs heavy damage.",
        baseHp = 115f,
        armorHp = 135f,
        shieldHp = 0f,
        speedCellsPerSec = 0.24f,
        biteDps = 26f,
        coinDrop = 8,
        scoreValue = 200
    ),
    SHIELD_MONSTER(
        key = "shield_monster",
        displayName = "Shield Monster",
        description = "Carries an ironbound tower shield that softens front shots; Laser Fern pierces straight through!",
        baseHp = 120f,
        armorHp = 0f,
        shieldHp = 165f,
        speedCellsPerSec = 0.25f,
        biteDps = 28f,
        coinDrop = 10,
        scoreValue = 240
    ),
    GIANT_ROOT_EATER(
        key = "giant_root_eater",
        displayName = "Giant Root Eater",
        description = "Colossal mossy brute with massive health and crushing bites.",
        baseHp = 430f,
        armorHp = 0f,
        shieldHp = 0f,
        speedCellsPerSec = 0.17f,
        biteDps = 62f,
        coinDrop = 18,
        scoreValue = 450
    ),
    SHADOW_BOSS(
        key = "shadow_boss",
        displayName = "Shadow Boss",
        description = "Twilight overlord that summons Mud Walkers, hurls shadow bolts, and shifts lanes!",
        baseHp = 1250f,
        armorHp = 0f,
        shieldHp = 0f,
        speedCellsPerSec = 0.11f,
        biteDps = 95f,
        coinDrop = 80,
        scoreValue = 1500,
        isBoss = true
    )
}

enum class GardenEnvironment(
    val worldIndex: Int,
    val worldName: String,
    val subtitle: String,
    val isNight: Boolean,
    val lawnLight: Color,
    val lawnDark: Color,
    val borderColor: Color,
    val accentBadgeColor: Color,
    @DrawableRes val backdropRes: Int
) {
    SUNLIT_MEADOW(
        worldIndex = 1,
        worldName = "Sunlit Meadow",
        subtitle = "Lush golden hills & gentle morning breezes",
        isNight = false,
        lawnLight = Color(0xFF7CB342),
        lawnDark = Color(0xFF689F38),
        borderColor = Color(0xFF4E342E),
        accentBadgeColor = Color(0xFF43A047),
        backdropRes = R.drawable.img_env_meadow_1796487079357
    ),
    BAMBOO_GROVE(
        worldIndex = 2,
        worldName = "Bamboo Grove",
        subtitle = "Whispering jade stalks & nimble forest runners",
        isNight = false,
        lawnLight = Color(0xFF66BB6A),
        lawnDark = Color(0xFF4CAF50),
        borderColor = Color(0xFF33691E),
        accentBadgeColor = Color(0xFF00897B),
        backdropRes = R.drawable.img_env_bamboo_1796489230197
    ),
    ORCHID_CONSERVATORY(
        worldIndex = 3,
        worldName = "Dewdrop Conservatory",
        subtitle = "Sun-dappled terrace guarded by armored foes",
        isNight = false,
        lawnLight = Color(0xFF81C784),
        lawnDark = Color(0xFF66BB6A),
        borderColor = Color(0xFF5D4037),
        accentBadgeColor = Color(0xFF0288D1),
        backdropRes = R.drawable.img_env_conservatory_1796489229039
    ),
    TWILIGHT_HOLLOW(
        worldIndex = 4,
        worldName = "Twilight Hollow",
        subtitle = "Bioluminescent mushrooms under starry dusk",
        isNight = true,
        lawnLight = Color(0xFF2E5C4E),
        lawnDark = Color(0xFF244B40),
        borderColor = Color(0xFF1A237E),
        accentBadgeColor = Color(0xFF7E57C2),
        backdropRes = R.drawable.img_env_twilight_1796487081026
    ),
    STARLIGHT_COURTYARD(
        worldIndex = 5,
        worldName = "Starlight Courtyard",
        subtitle = "Ancient stone sanctuary of the Shadow Overlords",
        isNight = true,
        lawnLight = Color(0xFF37475E),
        lawnDark = Color(0xFF2B394D),
        borderColor = Color(0xFF311B92),
        accentBadgeColor = Color(0xFFD81B60),
        backdropRes = R.drawable.img_env_starlight_1796489230691
    );

    companion object {
        fun forWorld(worldIndex: Int): GardenEnvironment =
            entries.firstOrNull { it.worldIndex == worldIndex } ?: SUNLIT_MEADOW
    }
}

data class WaveSpawnEntry(
    val monsterType: MonsterType,
    val delaySec: Float,
    val preferredLane: Int? = null,
    val hpMultiplier: Float = 1f
)

data class WaveSpec(
    val waveIndex: Int,
    val isHugeWave: Boolean = false,
    val bannerText: String? = null,
    val spawns: List<WaveSpawnEntry>
)

data class LevelConfig(
    val levelNumber: Int,
    val worldIndex: Int,
    val environment: GardenEnvironment,
    val title: String,
    val subtitle: String,
    val startingEnergy: Int,
    val isBossLevel: Boolean,
    val bossTitle: String?,
    val rewardCoins: Int,
    val unlockPlantOnComplete: PlantType?,
    val monsterPreview: List<MonsterType>,
    val waves: List<WaveSpec>
)

object LevelCatalog {
    const val TOTAL_LEVELS = 50
    const val LEVELS_PER_WORLD = 10

    val allLevels: List<LevelConfig> by lazy {
        (1..TOTAL_LEVELS).map { buildLevel(it) }
    }

    fun getLevel(levelNumber: Int): LevelConfig =
        allLevels[(levelNumber - 1).coerceIn(0, TOTAL_LEVELS - 1)]

    fun getLevelsForWorld(worldIndex: Int): List<LevelConfig> =
        allLevels.filter { it.worldIndex == worldIndex }

    private fun buildLevel(level: Int): LevelConfig {
        val worldIndex = ((level - 1) / LEVELS_PER_WORLD) + 1
        val stageInWorld = ((level - 1) % LEVELS_PER_WORLD) + 1
        val env = GardenEnvironment.forWorld(worldIndex)
        val isBoss = stageInWorld == 10

        val unlockOnComplete = when (level) {
            1 -> PlantType.STONE_ROOT
            3 -> PlantType.FROST_LILY
            5 -> PlantType.BOOM_BERRY
            7 -> PlantType.LASER_FERN
            else -> null
        }

        val bossTitle = when (level) {
            10 -> "Shadow Stalker of the Meadow"
            20 -> "Bamboo Shade Sovereign"
            30 -> "Ironclad Conservatory Lord"
            40 -> "Twilight Spore Overlord"
            50 -> "Eternal Shadow Emperor"
            else -> null
        }

        val title = if (isBoss) {
            "Boss: ${bossTitle ?: "Shadow Boss"}"
        } else {
            "${env.worldName} $worldIndex-$stageInWorld"
        }

        val subtitle = when {
            level == 1 -> "Plant Sun Blooms and Pea Sprouts to guard the meadow!"
            level == 2 -> "Use Stone Root walls to hold back oncoming Mud Walkers."
            level == 4 -> "Frost Lily chills speedy Forest Runners in their tracks."
            level == 6 -> "Detonate Boom Berry to clear crowded monster clusters."
            level == 8 -> "Laser Fern pierces straight through Shield Monsters!"
            isBoss -> "Defeat the mighty Shadow Boss and its summoned horde!"
            stageInWorld == 5 -> "Mid-world surge! Brace for heavy multi-lane waves."
            else -> env.subtitle
        }

        val startingEnergy = when {
            level == 1 -> 150
            isBoss -> 250 + worldIndex * 25
            env.isNight -> 175 + worldIndex * 10
            else -> 150 + (worldIndex - 1) * 15
        }

        val hpScale = 1f + (level - 1) * 0.032f
        val waveCount = when {
            level == 1 -> 3
            level <= 3 -> 4
            isBoss -> 5
            level <= 15 -> 5
            level <= 35 -> 6
            else -> 7
        }

        val pool = monsterPoolForLevel(level)
        val waves = mutableListOf<WaveSpec>()

        for (w in 1..waveCount) {
            val isFinalWave = w == waveCount
            val isMidSurge = !isFinalWave && w == (waveCount / 2 + 1) && waveCount >= 5
            val isHuge = isFinalWave || isMidSurge
            val baseCount = when {
                level == 1 -> 2 + w
                level == 2 -> 3 + w
                isBoss && isFinalWave -> 5 + worldIndex
                else -> (3 + (level / 6) + w + if (isHuge) 2 else 0).coerceAtMost(18)
            }

            val spawns = mutableListOf<WaveSpawnEntry>()
            val spacing = (2.7f - level * 0.022f - if (isHuge) 0.35f else 0f).coerceAtLeast(0.75f)
            var currentDelay = if (w == 1) 4.2f else 2.0f

            for (i in 0 until baseCount) {
                val chosen = pickMonster(pool, level, w, i, isHuge)
                spawns += WaveSpawnEntry(
                    monsterType = chosen,
                    delaySec = currentDelay,
                    preferredLane = (level * 7 + w * 3 + i * 2) % 5,
                    hpMultiplier = hpScale
                )
                currentDelay += spacing * (if (i % 3 == 0) 0.72f else 1.0f)
            }

            if (isBoss && isFinalWave) {
                spawns += WaveSpawnEntry(
                    monsterType = MonsterType.SHADOW_BOSS,
                    delaySec = 2.6f,
                    preferredLane = 2,
                    hpMultiplier = 0.85f + worldIndex * 0.32f
                )
            }

            val banner = when {
                isBoss && isFinalWave -> "BOSS APPROACHING: ${bossTitle?.uppercase() ?: "SHADOW BOSS"}"
                isFinalWave -> "FINAL WAVE INCOMING!"
                isMidSurge -> "HUGE WAVE APPROACHING!"
                else -> null
            }

            waves += WaveSpec(
                waveIndex = w,
                isHugeWave = isHuge,
                bannerText = banner,
                spawns = spawns
            )
        }

        val rewardCoins = 45 + level * 8 + if (isBoss) 180 + worldIndex * 40 else 0
        val preview = (pool + if (isBoss) listOf(MonsterType.SHADOW_BOSS) else emptyList()).distinct()

        return LevelConfig(
            levelNumber = level,
            worldIndex = worldIndex,
            environment = env,
            title = title,
            subtitle = subtitle,
            startingEnergy = startingEnergy,
            isBossLevel = isBoss,
            bossTitle = bossTitle,
            rewardCoins = rewardCoins,
            unlockPlantOnComplete = unlockOnComplete,
            monsterPreview = preview,
            waves = waves
        )
    }

    private fun monsterPoolForLevel(level: Int): List<MonsterType> = buildList {
        add(MonsterType.MUD_WALKER)
        if (level >= 3) add(MonsterType.FOREST_RUNNER)
        if (level >= 5) add(MonsterType.IRON_HELMET)
        if (level >= 8) add(MonsterType.SHIELD_MONSTER)
        if (level >= 14) add(MonsterType.GIANT_ROOT_EATER)
    }

    private fun pickMonster(
        pool: List<MonsterType>,
        level: Int,
        wave: Int,
        index: Int,
        isHuge: Boolean
    ): MonsterType {
        if (pool.size == 1) return MonsterType.MUD_WALKER
        val hash = (level * 31 + wave * 17 + index * 13) % 100
        return when {
            MonsterType.GIANT_ROOT_EATER in pool && (isHuge || wave >= 3) && hash < (10 + level / 4).coerceAtMost(24) ->
                MonsterType.GIANT_ROOT_EATER
            MonsterType.SHIELD_MONSTER in pool && hash < 42 ->
                MonsterType.SHIELD_MONSTER
            MonsterType.IRON_HELMET in pool && hash < 65 ->
                MonsterType.IRON_HELMET
            MonsterType.FOREST_RUNNER in pool && hash < 84 ->
                MonsterType.FOREST_RUNNER
            else -> MonsterType.MUD_WALKER
        }
    }
}

data class AchievementSpec(
    val key: String,
    val title: String,
    val description: String,
    val target: Int,
    val rewardCoins: Int
)

object AchievementCatalog {
    val all: List<AchievementSpec> = listOf(
        AchievementSpec("first_sprout", "First Sprout", "Complete Adventure Level 1", 1, 60),
        AchievementSpec("meadow_hero", "Meadow Hero", "Complete 10 Adventure levels", 10, 150),
        AchievementSpec("botanical_master", "Botanical Master", "Complete 25 Adventure levels", 25, 320),
        AchievementSpec("garden_legend", "Garden Legend", "Complete all 50 Adventure levels", 50, 750),
        AchievementSpec("star_gazer", "Star Collector", "Earn 30 total stars across levels", 30, 180),
        AchievementSpec("constellation", "Golden Constellation", "Earn 90 total stars across levels", 90, 400),
        AchievementSpec("monster_hunter", "Bug Buster", "Defeat 100 garden monsters", 100, 120),
        AchievementSpec("monster_slayer", "Garden Protector", "Defeat 500 garden monsters", 500, 300),
        AchievementSpec("boss_breaker", "Shadow Banisher", "Defeat your first Boss Monster", 1, 200),
        AchievementSpec("boss_champion", "Overlord Vanquisher", "Defeat 5 Boss Monsters", 5, 450),
        AchievementSpec("survivalist", "Endless Guardian", "Reach Wave 10 in Survival Mode", 10, 260),
        AchievementSpec("green_thumb", "Master Botanist", "Upgrade any plant to Level 5", 5, 300)
    )
}

data class DailyRewardDay(
    val dayNumber: Int,
    val coins: Int,
    val label: String
)

object DailyRewardCatalog {
    val days: List<DailyRewardDay> = listOf(
        DailyRewardDay(1, 60, "Dew Pouch"),
        DailyRewardDay(2, 90, "Seed Bag"),
        DailyRewardDay(3, 130, "Sun Chest"),
        DailyRewardDay(4, 175, "Bloom Crate"),
        DailyRewardDay(5, 240, "Emerald Box"),
        DailyRewardDay(6, 320, "Guardian Vault"),
        DailyRewardDay(7, 500, "Golden Crown")
    )
}
