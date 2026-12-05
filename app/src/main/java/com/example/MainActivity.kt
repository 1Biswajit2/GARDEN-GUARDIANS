package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppScreen
import com.example.ui.GardenViewModel
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.AdventureMapScreen
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.DailyRewardsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PlantCollectionScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CedarBarkDark
import com.example.ui.theme.GardenGuardiansTheme
import com.example.ui.theme.SunGoldBright
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val viewModel: GardenViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GardenGuardiansTheme {
                GardenGuardiansApp(viewModel = viewModel)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppPause()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResume()
    }
}

@Composable
fun GardenGuardiansApp(viewModel: GardenViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val battleSnapshot by viewModel.battleSnapshot.collectAsStateWithLifecycle()
    val rewardSummary by viewModel.battleRewardSummary.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2400)
            viewModel.clearToast()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val screen = currentScreen) {
            is AppScreen.Home -> {
                HomeScreen(
                    uiState = uiState,
                    onPlayNextLevel = { viewModel.startAdventureLevel(uiState.nextPlayableLevel) },
                    onOpenSurvival = { viewModel.startSurvivalMode() },
                    onNavigate = { viewModel.navigateTo(it) }
                )
            }

            is AppScreen.AdventureMap -> {
                AdventureMapScreen(
                    uiState = uiState,
                    onSelectWorld = { viewModel.selectMapWorld(it) },
                    onStartLevel = { viewModel.startAdventureLevel(it) },
                    onBack = { viewModel.navigateBackToHome() }
                )
            }

            is AppScreen.PlantCollection -> {
                PlantCollectionScreen(
                    uiState = uiState,
                    onUpgradePlant = { viewModel.upgradePlant(it) },
                    onBack = { viewModel.navigateBackToHome() }
                )
            }

            is AppScreen.DailyRewards -> {
                DailyRewardsScreen(
                    uiState = uiState,
                    onClaimDaily = { viewModel.claimDailyReward() },
                    onBack = { viewModel.navigateBackToHome() }
                )
            }

            is AppScreen.Achievements -> {
                AchievementsScreen(
                    uiState = uiState,
                    onClaimAchievement = { viewModel.claimAchievement(it) },
                    onBack = { viewModel.navigateBackToHome() }
                )
            }

            is AppScreen.Settings -> {
                SettingsScreen(
                    uiState = uiState,
                    onUpdateSettings = { mv, sv, mm, sm, ac ->
                        viewModel.updateSettings(mv, sv, mm, sm, ac)
                    },
                    onResetProgress = { viewModel.resetProgress() },
                    onBack = { viewModel.navigateBackToHome() }
                )
            }

            is AppScreen.Battle -> {
                val snap = battleSnapshot
                if (snap != null) {
                    BattleScreen(
                        snapshot = snap,
                        rewardSummary = rewardSummary,
                        onTick = { viewModel.tickBattle(it) },
                        onSelectPlant = { viewModel.selectPlantCard(it) },
                        onToggleShovel = { viewModel.toggleShovel() },
                        onToggleSpeed = { viewModel.toggleSpeed() },
                        onTogglePause = { viewModel.togglePauseBattle() },
                        onArenaTap = { gx, gy -> viewModel.handleArenaTap(gx, gy) },
                        onRestart = { viewModel.restartCurrentBattle() },
                        onNextLevel = { viewModel.startAdventureLevel(it) },
                        onExitBattle = {
                            if (screen.mode == com.example.game.engine.BattleMode.ADVENTURE) {
                                viewModel.navigateTo(AppScreen.AdventureMap)
                            } else {
                                viewModel.navigateBackToHome()
                            }
                        }
                    )
                }
            }
        }

        // Global Storybook Toast Pill
        AnimatedVisibility(
            visible = toastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 22.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = CedarBarkDark.copy(alpha = 0.94f),
                border = BorderStroke(2.dp, SunGoldBright),
                shadowElevation = 8.dp
            ) {
                Text(
                    text = toastMessage.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    color = SunGoldBright,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp)
                )
            }
        }
    }
}
