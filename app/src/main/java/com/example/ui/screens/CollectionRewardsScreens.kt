package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.AchievementCatalog
import com.example.game.model.DailyRewardCatalog
import com.example.game.model.PlantType
import com.example.ui.AppUiState
import com.example.ui.art.PlantPortrait
import com.example.ui.components.GardenSculptedButton
import com.example.ui.components.ParchmentPanel
import com.example.ui.components.WoodTopBar
import com.example.ui.theme.BoomCrimson
import com.example.ui.theme.CedarBarkDark
import com.example.ui.theme.CedarWood
import com.example.ui.theme.CreamCard
import com.example.ui.theme.InkBrown
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.MeadowGreenDark
import com.example.ui.theme.MutedBark
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldBright
import com.example.ui.theme.SunGoldDark
import com.example.ui.theme.SunlitLeaf
import com.example.ui.theme.WarmParchment

@Composable
fun PlantCollectionScreen(
    uiState: AppUiState,
    onUpgradePlant: (PlantType) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedPlant by remember { mutableStateOf(PlantType.SUN_BLOOM) }
    val infinite = rememberInfiniteTransition(label = "plant_anim")
    val animTime by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
        label = "t"
    )

    val plantMap = remember(uiState.plants) { uiState.plants.associateBy { it.plantKey } }
    val selEntity = plantMap[selectedPlant.key]
    val selUnlocked = selEntity?.unlocked ?: (selectedPlant.unlockLevel <= 1)
    val selLevel = selEntity?.upgradeLevel ?: 1
    val upgradeCost = selectedPlant.upgradeCost(selLevel)
    val canUpgrade = selUnlocked && selLevel < PlantType.MAX_PLANT_LEVEL && uiState.profile.coins >= upgradeCost

    ScreenBackdropFrame(
        title = "Plant Collection & Upgrades",
        uiState = uiState,
        onBack = onBack,
        backdropRes = R.drawable.img_env_conservatory_1796489229039
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Left: 6 Original Plants Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1.2f)
                    .fillMaxHeight()
            ) {
                items(PlantType.entries, key = { it.key }) { plant ->
                    val entity = plantMap[plant.key]
                    val unlocked = entity?.unlocked ?: (plant.unlockLevel <= 1)
                    val level = entity?.upgradeLevel ?: 1
                    val isSelected = plant == selectedPlant
                    Surface(
                        onClick = { selectedPlant = plant },
                        modifier = Modifier
                            .height(116.dp)
                            .testTag("collection_plant_${plant.key}"),
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) WarmParchment else CreamCard.copy(alpha = 0.92f),
                        border = BorderStroke(
                            width = if (isSelected) 3.dp else 2.dp,
                            color = if (isSelected) SunGold else CedarWood
                        )
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                PlantPortrait(type = plant, size = 56.dp, animTime = if (isSelected) animTime else 0f)
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = plant.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkBrown,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (unlocked) "Lvl $level • ${plant.energyCost}⚡" else "Unlocks Lvl ${plant.unlockLevel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (unlocked) MeadowGreenDark else MutedBark
                                    )
                                }
                            }
                            if (!unlocked) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Locked",
                                    tint = CedarWood,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .align(Alignment.TopEnd)
                                )
                            }
                        }
                    }
                }
            }

            // Right: Detailed Almanac & Upgrade Panel
            ParchmentPanel(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = selectedPlant.accentColor.copy(alpha = 0.2f),
                                border = BorderStroke(2.dp, selectedPlant.accentColor)
                            ) {
                                PlantPortrait(type = selectedPlant, size = 68.dp, animTime = animTime)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedPlant.displayName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = InkBrown
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = selectedPlant.accentColor
                                ) {
                                    Text(
                                        text = "${selectedPlant.roleLabel}  •  LVL $selLevel/${PlantType.MAX_PLANT_LEVEL}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = selectedPlant.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedBark
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Stat Bars
                        StatLine(
                            label = "Health",
                            valueText = "${selectedPlant.scaledHp(selLevel).toInt()}",
                            progress = (selectedPlant.scaledHp(selLevel) / 950f).coerceIn(0.1f, 1f),
                            barColor = MeadowGreen
                        )
                        Spacer(Modifier.height(6.dp))
                        if (selectedPlant == PlantType.SUN_BLOOM) {
                            StatLine(
                                label = "Energy Orb",
                                valueText = "+${selectedPlant.scaledEnergyOutput(selLevel)} ⚡",
                                progress = (selectedPlant.scaledEnergyOutput(selLevel) / 50f).coerceIn(0.2f, 1f),
                                barColor = SunGold
                            )
                        } else {
                            val dmg = selectedPlant.scaledDamage(selLevel).toInt()
                            StatLine(
                                label = "Attack Power",
                                valueText = if (dmg == 0) "Barrier" else "$dmg DMG",
                                progress = (dmg / 400f).coerceIn(0.08f, 1f),
                                barColor = BoomCrimson
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        StatLine(
                            label = "Recharge",
                            valueText = String.format("%.1fs", selectedPlant.scaledCooldown(selLevel)),
                            progress = (1f - (selectedPlant.scaledCooldown(selLevel) / 16f)).coerceIn(0.15f, 1f),
                            barColor = Color(0xFF0288D1)
                        )
                    }

                    // Upgrade CTA
                    if (!selUnlocked) {
                        GardenSculptedButton(
                            text = "UNLOCK AT ADVENTURE LEVEL ${selectedPlant.unlockLevel}",
                            icon = Icons.Filled.Lock,
                            onClick = {},
                            enabled = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (selLevel >= PlantType.MAX_PLANT_LEVEL) {
                        GardenSculptedButton(
                            text = "MAX LEVEL REACHED",
                            icon = Icons.Filled.CheckCircle,
                            onClick = {},
                            enabled = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        GardenSculptedButton(
                            text = "UPGRADE TO LVL ${selLevel + 1}  ($upgradeCost COINS)",
                            icon = Icons.Filled.ArrowUpward,
                            onClick = { onUpgradePlant(selectedPlant) },
                            enabled = canUpgrade,
                            topColor = SunGold,
                            bottomColor = SunGoldDark,
                            borderColor = SunGoldBright,
                            contentColor = InkBrown,
                            modifier = Modifier.fillMaxWidth(),
                            tag = "plant_upgrade_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatLine(label: String, valueText: String, progress: Float, barColor: Color) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = InkBrown)
            Text(text = valueText, style = MaterialTheme.typography.labelMedium, color = MutedBark)
        }
        Spacer(Modifier.height(3.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
            color = barColor,
            trackColor = Color(0xFFE0D4B8)
        )
    }
}

@Composable
fun DailyRewardsScreen(
    uiState: AppUiState,
    onClaimDaily: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val status = uiState.dailyStatus

    ScreenBackdropFrame(
        title = "7-Day Daily Garden Rewards",
        uiState = uiState,
        onBack = onBack,
        backdropRes = R.drawable.img_env_bamboo_1796489230197
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Illustrated Garden Treasure Chest Hero Header
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CedarBarkDark.copy(alpha = 0.85f),
                border = BorderStroke(2.dp, SunGoldBright),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_reward_chest_1796489232919),
                        contentDescription = "Garden treasure chest",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(104.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.5.dp, SunGold, RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Enchanted Garden Chest — Streak Day ${status.currentStreakDay}/7",
                            style = MaterialTheme.typography.titleLarge,
                            color = SunGoldBright
                        )
                        Text(
                            text = if (status.canClaimToday) "Log in daily to build your streak and unlock up to +500 bonus coins!" else "Today's treasure is safely stored in your pouch. Visit tomorrow for more!",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmParchment
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            // 7 Day Cards Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DailyRewardCatalog.days.forEach { day ->
                    val isClaimed = day.dayNumber <= status.claimedDaysCount
                    val isToday = day.dayNumber == status.currentStreakDay && status.canClaimToday
                    val cardColor = when {
                        isToday -> SunGold
                        isClaimed -> Color(0xFFC8E6C9)
                        else -> WarmParchment
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(0.88f)
                            .testTag("daily_card_${day.dayNumber}"),
                        shape = RoundedCornerShape(18.dp),
                        color = cardColor,
                        border = BorderStroke(
                            width = if (isToday) 3.dp else 2.dp,
                            color = if (isToday) Color.White else CedarWood
                        ),
                        shadowElevation = if (isToday) 8.dp else 3.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "DAY ${day.dayNumber}",
                                style = MaterialTheme.typography.labelLarge,
                                color = InkBrown
                            )
                            Icon(
                                imageVector = if (isClaimed) Icons.Filled.CheckCircle else Icons.Filled.CardGiftcard,
                                contentDescription = day.label,
                                tint = if (isClaimed) MeadowGreen else SunGoldDark,
                                modifier = Modifier.size(34.dp)
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "+${day.coins}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = InkBrown
                                )
                                Text(
                                    text = day.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedBark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                GardenSculptedButton(
                    text = if (status.canClaimToday) "CLAIM DAY ${status.currentStreakDay} REWARD (+${status.todayCoins} COINS)" else "COME BACK TOMORROW FOR DAY ${(status.claimedDaysCount % 7) + 1}!",
                    icon = if (status.canClaimToday) Icons.Filled.MonetizationOn else Icons.Filled.CheckCircle,
                    onClick = onClaimDaily,
                    enabled = status.canClaimToday,
                    topColor = SunlitLeaf,
                    bottomColor = MeadowGreen,
                    borderColor = SunGoldBright,
                    modifier = Modifier.fillMaxWidth(0.62f),
                    height = 54.dp,
                    tag = "daily_claim_button"
                )
            }
        }
    }
}

@Composable
fun AchievementsScreen(
    uiState: AppUiState,
    onClaimAchievement: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val rowMap = remember(uiState.achievements) { uiState.achievements.associateBy { it.achievementKey } }

    ScreenBackdropFrame(
        title = "Garden Achievements",
        uiState = uiState,
        onBack = onBack,
        backdropRes = R.drawable.img_env_starlight_1796489230691
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(AchievementCatalog.all, key = { it.key }) { spec ->
                val prog = rowMap[spec.key]
                val current = prog?.currentProgress ?: 0
                val unlocked = prog?.unlocked == true
                val claimed = prog?.claimed == true

                ParchmentPanel(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (unlocked) SunGold else Color(0xFFE0D4B8)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = spec.title,
                                tint = if (unlocked) InkBrown else MutedBark
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = spec.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = InkBrown
                            )
                            Text(
                                text = spec.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedBark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { (current.toFloat() / spec.target.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = if (unlocked) MeadowGreen else SunGold,
                                trackColor = Color(0xFFE0D4B8)
                            )
                            Text(
                                text = "$current / ${spec.target}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedBark
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        when {
                            claimed -> {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Claimed",
                                    tint = MeadowGreen,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            unlocked -> {
                                GardenSculptedButton(
                                    text = "+${spec.rewardCoins}",
                                    onClick = { onClaimAchievement(spec.key) },
                                    topColor = SunGold,
                                    bottomColor = SunGoldDark,
                                    borderColor = SunGoldBright,
                                    contentColor = InkBrown,
                                    height = 42.dp,
                                    tag = "claim_achievement_${spec.key}"
                                )
                            }
                            else -> {
                                Text(
                                    text = "+${spec.rewardCoins}c",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MutedBark
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    uiState: AppUiState,
    isPrivacyOptionsRequired: Boolean,
    onManageAdPrivacy: () -> Unit,
    onUpdateSettings: (Float?, Float?, Boolean?, Boolean?, Boolean?) -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var showResetConfirm by remember { mutableStateOf(false) }
    val profile = uiState.profile

    ScreenBackdropFrame(
        title = "Garden Settings",
        uiState = uiState,
        onBack = onBack,
        backdropRes = R.drawable.img_survival_banner_1796489231774
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            ParchmentPanel(
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Music Volume
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onUpdateSettings(null, null, !profile.musicMuted, null, null) },
                            modifier = Modifier.testTag("settings_music_mute")
                        ) {
                            Icon(
                                imageVector = if (profile.musicMuted) Icons.Filled.MusicOff else Icons.Filled.MusicNote,
                                contentDescription = "Toggle music mute",
                                tint = MeadowGreenDark
                            )
                        }
                        Text(
                            text = "Music Volume",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkBrown,
                            modifier = Modifier.width(124.dp)
                        )
                        Slider(
                            value = profile.musicVolume,
                            onValueChange = { onUpdateSettings(it, null, false, null, null) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_music_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = MeadowGreen,
                                activeTrackColor = SunlitLeaf
                            )
                        )
                        Text(
                            text = "${(profile.musicVolume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedBark,
                            modifier = Modifier.width(42.dp)
                        )
                    }

                    // SFX Volume
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onUpdateSettings(null, null, null, !profile.sfxMuted, null) },
                            modifier = Modifier.testTag("settings_sfx_mute")
                        ) {
                            Icon(
                                imageVector = if (profile.sfxMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                contentDescription = "Toggle SFX mute",
                                tint = MeadowGreenDark
                            )
                        }
                        Text(
                            text = "Sound Effects",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkBrown,
                            modifier = Modifier.width(124.dp)
                        )
                        Slider(
                            value = profile.sfxVolume,
                            onValueChange = { onUpdateSettings(null, it, null, false, null) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_sfx_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = SunGold,
                                activeTrackColor = SunGold
                            )
                        )
                        Text(
                            text = "${(profile.sfxVolume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedBark,
                            modifier = Modifier.width(42.dp)
                        )
                    }

                    // Auto-Collect Energy Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(CreamCard)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-Collect Energy Orbs",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkBrown
                            )
                            Text(
                                text = "Automatically gather garden energy orbs after a brief bounce.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedBark
                            )
                        }
                        Switch(
                            checked = profile.autoCollectEnergy,
                            onCheckedChange = { onUpdateSettings(null, null, null, null, it) },
                            modifier = Modifier.testTag("settings_autocollect_switch"),
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = MeadowGreen)
                        )
                    }

                    // Privacy & Ad Preferences Disclosure Card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(CreamCard)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PrivacyTip,
                            contentDescription = stringResource(R.string.settings_privacy_title),
                            tint = MeadowGreenDark,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_privacy_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = InkBrown
                            )
                            Text(
                                text = stringResource(R.string.settings_privacy_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedBark
                            )
                        }
                        if (isPrivacyOptionsRequired) {
                            GardenSculptedButton(
                                text = stringResource(R.string.btn_manage_ad_privacy),
                                onClick = onManageAdPrivacy,
                                topColor = SunlitLeaf,
                                bottomColor = MeadowGreen,
                                borderColor = MeadowGreenDark,
                                height = 48.dp,
                                tag = "settings_ad_privacy_button"
                            )
                        }
                    }

                    // Stats summary + Reset button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Monsters Defeated: ${profile.totalMonstersDefeated}  •  Bosses: ${profile.totalBossesDefeated}  •  Offline Save Active",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedBark
                        )
                        GardenSculptedButton(
                            text = "Reset Save",
                            icon = Icons.Filled.DeleteForever,
                            onClick = { showResetConfirm = true },
                            topColor = BoomCrimson,
                            bottomColor = Color(0xFFB71C1C),
                            borderColor = Color(0xFFFF8A65),
                            height = 44.dp,
                            tag = "settings_reset_button"
                        )
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Garden Progress?", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    "This clears all coins, stars, unlocked levels, plant upgrades, and achievements back to Day 1.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    onResetProgress()
                }) {
                    Text("Reset Everything", color = BoomCrimson, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ScreenBackdropFrame(
    title: String,
    uiState: AppUiState,
    onBack: () -> Unit,
    backdropRes: Int = R.drawable.img_env_meadow_1796487079357,
    content: @Composable () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = backdropRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x88152814))
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            WoodTopBar(
                title = title,
                coins = uiState.profile.coins,
                stars = uiState.totalStars,
                onBack = onBack
            )
            Box(modifier = Modifier.weight(1f)) {
                content()
            }
        }
    }
}
