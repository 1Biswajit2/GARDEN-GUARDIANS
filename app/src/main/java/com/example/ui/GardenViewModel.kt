package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.GardenAudioManager
import com.example.audio.MusicTrack
import com.example.audio.SoundEffect
import com.example.audio.SoundEngine
import com.example.data.AchievementProgressEntity
import com.example.data.BattleRewardSummary
import com.example.data.DailyRewardStatus
import com.example.data.GameProgressRepository
import com.example.data.GardenDatabase
import com.example.data.LevelProgressEntity
import com.example.data.PlantUpgradeEntity
import com.example.data.PlayerProfileEntity
import com.example.game.engine.BattleEngine
import com.example.game.engine.BattleMode
import com.example.game.engine.BattlePhase
import com.example.game.engine.BattleSnapshot
import com.example.game.model.LevelCatalog
import com.example.game.model.PlantType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppScreen {
    data object Home : AppScreen
    data object AdventureMap : AppScreen
    data object PlantCollection : AppScreen
    data object DailyRewards : AppScreen
    data object Achievements : AppScreen
    data object Settings : AppScreen
    data class Battle(val mode: BattleMode, val levelNumber: Int = 1) : AppScreen
}

data class AppUiState(
    val isLoaded: Boolean = false,
    val profile: PlayerProfileEntity = PlayerProfileEntity(),
    val levels: List<LevelProgressEntity> = emptyList(),
    val plants: List<PlantUpgradeEntity> = emptyList(),
    val achievements: List<AchievementProgressEntity> = emptyList(),
    val dailyStatus: DailyRewardStatus = DailyRewardStatus(true, 1, 0, 60),
    val totalStars: Int = 0,
    val nextPlayableLevel: Int = 1,
    val claimableAchievementsCount: Int = 0,
    val selectedMapWorld: Int = 1
) {
    val plantLevelMap: Map<PlantType, Int>
        get() = PlantType.entries.associateWith { type ->
            plants.firstOrNull { it.plantKey == type.key }?.upgradeLevel ?: 1
        }

    val unlockedPlantSet: Set<PlantType>
        get() = plants.filter { it.unlocked }.map { PlantType.fromKey(it.plantKey) }.toSet()
            .ifEmpty { setOf(PlantType.SUN_BLOOM, PlantType.PEA_SPROUT) }
}

class GardenViewModel(application: Application) : AndroidViewModel(application) {
    private val database = GardenDatabase.getInstance(application)
    val repository = GameProgressRepository(database.gameDao())
    val audioManager: SoundEngine = GardenAudioManager()

    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.Home)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _selectedWorld = MutableStateFlow(1)

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // Active battle state
    private var activeEngine: BattleEngine? = null
    private var battleRewardPersisted = false
    private val _battleSnapshot = MutableStateFlow<BattleSnapshot?>(null)
    val battleSnapshot: StateFlow<BattleSnapshot?> = _battleSnapshot.asStateFlow()

    private val _battleRewardSummary = MutableStateFlow<BattleRewardSummary?>(null)
    val battleRewardSummary: StateFlow<BattleRewardSummary?> = _battleRewardSummary.asStateFlow()

    val uiState: StateFlow<AppUiState> = combine(
        repository.profileFlow,
        repository.levelsFlow,
        repository.plantsFlow,
        repository.achievementsFlow,
        _selectedWorld
    ) { profile, levels, plants, achievements, world ->
        audioManager.updateSettings(
            musicVolume = profile.musicVolume,
            sfxVolume = profile.sfxVolume,
            musicMuted = profile.musicMuted,
            sfxMuted = profile.sfxMuted
        )
        activeEngine?.setAutoCollect(profile.autoCollectEnergy)
        val totalStars = levels.sumOf { it.stars }
        val nextLevel = levels.lastOrNull { it.unlocked }?.levelNumber ?: 1
        val claimableAch = achievements.count { it.unlocked && !it.claimed }
        AppUiState(
            isLoaded = levels.isNotEmpty(),
            profile = profile,
            levels = levels,
            plants = plants,
            achievements = achievements,
            dailyStatus = repository.computeDailyStatus(profile),
            totalStars = totalStars,
            nextPlayableLevel = nextLevel,
            claimableAchievementsCount = claimableAch,
            selectedMapWorld = world
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun selectMapWorld(worldIndex: Int) {
        audioManager.playSfx(SoundEffect.BUTTON_CLICK)
        _selectedWorld.value = worldIndex.coerceIn(1, 5)
    }

    fun navigateTo(screen: AppScreen) {
        audioManager.playSfx(SoundEffect.BUTTON_CLICK)
        if (screen !is AppScreen.Battle) {
            activeEngine = null
            _battleSnapshot.value = null
            _battleRewardSummary.value = null
            audioManager.setMusicTrack(MusicTrack.MENU_GARDEN)
        }
        _currentScreen.value = screen
    }

    fun navigateBackToHome() {
        audioManager.playSfx(SoundEffect.BUTTON_CLICK)
        activeEngine = null
        _battleSnapshot.value = null
        _battleRewardSummary.value = null
        audioManager.setMusicTrack(MusicTrack.MENU_GARDEN)
        _currentScreen.value = AppScreen.Home
    }

    fun startAdventureLevel(levelNumber: Int) {
        val state = uiState.value
        val cfg = LevelCatalog.getLevel(levelNumber)
        _selectedWorld.value = cfg.worldIndex
        battleRewardPersisted = false
        _battleRewardSummary.value = null

        val engine = BattleEngine(
            mode = BattleMode.ADVENTURE,
            levelConfig = cfg,
            plantLevels = state.plantLevelMap,
            unlockedPlants = state.unlockedPlantSet,
            autoCollectEnergy = state.profile.autoCollectEnergy,
            soundEngine = audioManager
        )
        activeEngine = engine
        _battleSnapshot.value = engine.snapshot()
        audioManager.setMusicTrack(if (cfg.isBossLevel) MusicTrack.BATTLE_BOSS else MusicTrack.BATTLE_DAY)
        audioManager.playSfx(SoundEffect.BUTTON_CLICK)
        _currentScreen.value = AppScreen.Battle(BattleMode.ADVENTURE, levelNumber)
    }

    fun startSurvivalMode() {
        val state = uiState.value
        battleRewardPersisted = false
        _battleRewardSummary.value = null

        val engine = BattleEngine(
            mode = BattleMode.SURVIVAL,
            levelConfig = null,
            plantLevels = state.plantLevelMap,
            unlockedPlants = state.unlockedPlantSet,
            autoCollectEnergy = state.profile.autoCollectEnergy,
            soundEngine = audioManager
        )
        activeEngine = engine
        _battleSnapshot.value = engine.snapshot()
        audioManager.setMusicTrack(MusicTrack.BATTLE_DAY)
        audioManager.playSfx(SoundEffect.BUTTON_CLICK)
        _currentScreen.value = AppScreen.Battle(BattleMode.SURVIVAL, 0)
    }

    fun restartCurrentBattle() {
        val screen = _currentScreen.value
        if (screen is AppScreen.Battle) {
            if (screen.mode == BattleMode.ADVENTURE) {
                startAdventureLevel(screen.levelNumber)
            } else {
                startSurvivalMode()
            }
        }
    }

    fun tickBattle(dtSec: Float) {
        val engine = activeEngine ?: return
        engine.step(dtSec)
        val snap = engine.snapshot()
        _battleSnapshot.value = snap

        if (snap.activeBoss != null && snap.phase == BattlePhase.PLAYING) {
            audioManager.setMusicTrack(MusicTrack.BATTLE_BOSS)
        }

        if (!battleRewardPersisted && (snap.phase == BattlePhase.VICTORY || snap.phase == BattlePhase.DEFEAT)) {
            battleRewardPersisted = true
            persistBattleOutcome(snap)
        }
    }

    private fun persistBattleOutcome(snap: BattleSnapshot) {
        viewModelScope.launch {
            val summary = if (snap.mode == BattleMode.ADVENTURE) {
                if (snap.phase == BattlePhase.VICTORY) {
                    repository.recordAdventureVictory(
                        levelNumber = snap.levelNumber,
                        starsEarned = snap.computeAdventureStars(),
                        score = snap.score,
                        monstersDefeated = snap.monstersDefeated,
                        bossDefeated = snap.bossesDefeated > 0,
                        bonusCoinsCollected = snap.coinsCollected
                    )
                } else {
                    // Even on defeat, keep coins dropped by defeated monsters!
                    if (snap.coinsCollected > 0 || snap.monstersDefeated > 0) {
                        val current = uiState.value.profile
                        repository.updateAudioSettings() // ensure init
                        val coins = (snap.coinsCollected / 2).coerceAtLeast(0)
                        BattleRewardSummary(coins, 0, null, false)
                    } else {
                        BattleRewardSummary(0, 0, null, false)
                    }
                }
            } else {
                val clearedWaves = (snap.currentWave - 1).coerceAtLeast(0)
                repository.recordSurvivalResult(
                    wavesCleared = clearedWaves,
                    score = snap.score,
                    monstersDefeated = snap.monstersDefeated,
                    bossesDefeated = snap.bossesDefeated,
                    bonusCoinsCollected = snap.coinsCollected
                )
            }
            _battleRewardSummary.value = summary
        }
    }

    fun selectPlantCard(type: PlantType) {
        activeEngine?.selectPlant(type)
        activeEngine?.let { _battleSnapshot.value = it.snapshot() }
    }

    fun toggleShovel() {
        activeEngine?.toggleShovel()
        activeEngine?.let { _battleSnapshot.value = it.snapshot() }
    }

    fun toggleSpeed() {
        activeEngine?.toggleSpeed()
        activeEngine?.let { _battleSnapshot.value = it.snapshot() }
    }

    fun togglePauseBattle() {
        activeEngine?.togglePause()
        activeEngine?.let { _battleSnapshot.value = it.snapshot() }
    }

    fun setBattlePaused(paused: Boolean) {
        activeEngine?.setPaused(paused)
        activeEngine?.let { _battleSnapshot.value = it.snapshot() }
    }

    fun handleArenaTap(gridX: Float, gridY: Float) {
        val engine = activeEngine ?: return
        // First check if player tapped an energy orb
        if (engine.tryCollectOrbAt(gridX, gridY)) {
            _battleSnapshot.value = engine.snapshot()
            return
        }
        // Otherwise handle tile placement / shoveling
        val col = gridX.toInt()
        val row = gridY.toInt()
        if (engine.handleGridTap(row, col)) {
            _battleSnapshot.value = engine.snapshot()
        }
    }

    fun claimDailyReward() {
        viewModelScope.launch {
            val coins = repository.claimDailyReward()
            if (coins > 0) {
                audioManager.playSfx(SoundEffect.COIN_REWARD)
                _toastMessage.value = "Daily Reward Claimed! +$coins Coins"
            }
        }
    }

    fun upgradePlant(type: PlantType) {
        viewModelScope.launch {
            val ok = repository.upgradePlant(type)
            if (ok) {
                audioManager.playSfx(SoundEffect.UPGRADE_CHIME)
                _toastMessage.value = "${type.displayName} upgraded!"
            } else {
                audioManager.playSfx(SoundEffect.BUTTON_CLICK)
                _toastMessage.value = "Not enough coins yet!"
            }
        }
    }

    fun claimAchievement(key: String) {
        viewModelScope.launch {
            val coins = repository.claimAchievement(key)
            if (coins > 0) {
                audioManager.playSfx(SoundEffect.COIN_REWARD)
                _toastMessage.value = "Achievement Reward! +$coins Coins"
            }
        }
    }

    fun updateSettings(
        musicVolume: Float? = null,
        sfxVolume: Float? = null,
        musicMuted: Boolean? = null,
        sfxMuted: Boolean? = null,
        autoCollectEnergy: Boolean? = null
    ) {
        viewModelScope.launch {
            repository.updateAudioSettings(
                musicVolume = musicVolume,
                sfxVolume = sfxVolume,
                musicMuted = musicMuted,
                sfxMuted = sfxMuted,
                autoCollectEnergy = autoCollectEnergy
            )
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            repository.resetAllProgress()
            audioManager.playSfx(SoundEffect.BUTTON_CLICK)
            _toastMessage.value = "Progress reset to Day 1"
        }
    }

    fun onAppPause() {
        audioManager.pauseAudio()
        setBattlePaused(true)
    }

    fun onAppResume() {
        audioManager.resumeAudio()
    }

    override fun onCleared() {
        super.onCleared()
        audioManager.release()
    }
}
