package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.GardenEnvironment
import com.example.game.model.LevelCatalog
import com.example.ui.AppUiState
import com.example.ui.art.MonsterPortrait
import com.example.ui.art.PlantPortrait
import com.example.ui.components.GardenSculptedButton
import com.example.ui.components.ParchmentPanel
import com.example.ui.components.StarRatingRow
import com.example.ui.components.WoodTopBar
import com.example.ui.theme.BoomCrimson
import com.example.ui.theme.BoomCrimsonDark
import com.example.ui.theme.CedarBarkDark
import com.example.ui.theme.CedarWood
import com.example.ui.theme.CreamCard
import com.example.ui.theme.InkBrown
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.MeadowGreenDark
import com.example.ui.theme.MutedBark
import com.example.ui.theme.ShadowViolet
import com.example.ui.theme.ShadowVioletDark
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldBright
import com.example.ui.theme.SunlitLeaf
import com.example.ui.theme.WarmParchment

@Composable
fun AdventureMapScreen(
    uiState: AppUiState,
    onSelectWorld: (Int) -> Unit,
    onStartLevel: (Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val currentWorld = uiState.selectedMapWorld
    val env = GardenEnvironment.forWorld(currentWorld)
    val worldLevels = remember(currentWorld) { LevelCatalog.getLevelsForWorld(currentWorld) }
    val progressMap = remember(uiState.levels) { uiState.levels.associateBy { it.levelNumber } }

    var inspectedLevelNum by remember(currentWorld) {
        val lastUnlockedInWorld = worldLevels.lastOrNull { progressMap[it.levelNumber]?.unlocked == true }
        mutableIntStateOf(lastUnlockedInWorld?.levelNumber ?: worldLevels.first().levelNumber)
    }
    val inspectedConfig = LevelCatalog.getLevel(inspectedLevelNum)
    val inspectedProgress = progressMap[inspectedLevelNum]

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = env.backdropRes),
            contentDescription = env.worldName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x99121E14))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            WoodTopBar(
                title = "Adventure Map — 50 Levels",
                coins = uiState.profile.coins,
                stars = uiState.totalStars,
                onBack = onBack
            )

            // 5 World Selector Tabs
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(GardenEnvironment.entries) { worldEnv ->
                    val selected = worldEnv.worldIndex == currentWorld
                    val wLevels = uiState.levels.filter { it.worldIndex == worldEnv.worldIndex }
                    val wStars = wLevels.sumOf { it.stars }
                    Surface(
                        onClick = { onSelectWorld(worldEnv.worldIndex) },
                        modifier = Modifier.testTag("world_tab_${worldEnv.worldIndex}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) worldEnv.accentBadgeColor else CedarBarkDark.copy(alpha = 0.85f),
                        border = BorderStroke(2.dp, if (selected) SunGoldBright else CedarWood)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "W${worldEnv.worldIndex}: ${worldEnv.worldName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "★$wStars/30",
                                style = MaterialTheme.typography.labelSmall,
                                color = SunGoldBright
                            )
                        }
                    }
                }
            }

            // Main Split: 10 Level Nodes Grid (Left) + Briefing & Launch Card (Right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Level Nodes Grid (5x2 landscape grid for 10 levels in world)
                Surface(
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight()
                        .padding(bottom = 10.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = CedarBarkDark.copy(alpha = 0.78f),
                    border = BorderStroke(2.5.dp, env.accentBadgeColor)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "World $currentWorld: ${env.worldName}",
                                style = MaterialTheme.typography.titleLarge,
                                color = SunGoldBright
                            )
                            Text(
                                text = env.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmParchment.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(5),
                            contentPadding = PaddingValues(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(worldLevels, key = { it.levelNumber }) { lvl ->
                                val prog = progressMap[lvl.levelNumber]
                                val unlocked = prog?.unlocked == true
                                val stars = prog?.stars ?: 0
                                val selected = lvl.levelNumber == inspectedLevelNum
                                val nodeShape = RoundedCornerShape(16.dp)
                                val bg = when {
                                    !unlocked -> Brush.verticalGradient(listOf(Color(0xFF4E4E4E), Color(0xFF333333)))
                                    lvl.isBossLevel -> Brush.verticalGradient(listOf(ShadowViolet, ShadowVioletDark))
                                    prog?.completed == true -> Brush.verticalGradient(listOf(SunlitLeaf, MeadowGreen))
                                    else -> Brush.verticalGradient(listOf(SunGold, Color(0xFFE65100)))
                                }
                                Box(
                                    modifier = Modifier
                                        .height(86.dp)
                                        .testTag("level_node_${lvl.levelNumber}")
                                        .clip(nodeShape)
                                        .background(bg)
                                        .border(
                                            width = if (selected) 3.dp else 2.dp,
                                            color = if (selected) Color.White else Color(0x88FFFFFF),
                                            shape = nodeShape
                                        )
                                        .clickable { inspectedLevelNum = lvl.levelNumber }
                                        .padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        if (lvl.isBossLevel) {
                                            Text(
                                                text = "BOSS",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SunGoldBright
                                            )
                                        }
                                        if (!unlocked) {
                                            Icon(
                                                imageVector = Icons.Filled.Lock,
                                                contentDescription = stringResource(R.string.label_locked),
                                                tint = Color(0xFFBDBDBD),
                                                modifier = Modifier.size(22.dp)
                                            )
                                        } else {
                                            Text(
                                                text = "${lvl.levelNumber}",
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = Color.White
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        if (unlocked) {
                                            StarRatingRow(stars = stars, starSize = 14.dp)
                                        } else {
                                            Text(
                                                text = "Lvl ${lvl.levelNumber}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFBDBDBD)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Right Level Briefing Card
                ParchmentPanel(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(bottom = 10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                        ) {
                            if (inspectedConfig.isBossLevel) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(62.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(2.dp, ShadowViolet, RoundedCornerShape(12.dp))
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_boss_banner_1796487080836),
                                        contentDescription = stringResource(R.string.cd_boss_banner),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(0x66220033)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "BOSS LEVEL ${inspectedConfig.levelNumber}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = SunGoldBright
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = inspectedConfig.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = InkBrown,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CreamCard,
                                    border = BorderStroke(1.dp, SunGold)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Filled.MonetizationOn,
                                            contentDescription = null,
                                            tint = SunGold,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = "+${inspectedConfig.rewardCoins}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkBrown
                                        )
                                    }
                                }
                            }

                            Text(
                                text = inspectedConfig.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedBark,
                                maxLines = 2
                            )

                            Spacer(Modifier.height(8.dp))

                            // Monster Preview Strip
                            Text(
                                text = "Enemies (${inspectedConfig.waves.size} Waves)",
                                style = MaterialTheme.typography.labelMedium,
                                color = InkBrown
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                inspectedConfig.monsterPreview.take(5).forEach { mType ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Surface(
                                            shape = CircleShape,
                                            color = CreamCard,
                                            border = BorderStroke(1.dp, CedarWood)
                                        ) {
                                            MonsterPortrait(type = mType, size = 36.dp)
                                        }
                                        Text(
                                            text = mType.displayName.substringBefore(" "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MutedBark
                                        )
                                    }
                                }
                            }

                            // Unlock reward callout
                            val unlockPlant = inspectedConfig.unlockPlantOnComplete
                            if (unlockPlant != null) {
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFE8F5E9),
                                    border = BorderStroke(1.5.dp, MeadowGreen)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        PlantPortrait(type = unlockPlant, size = 30.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Clears to unlock: ${unlockPlant.displayName}!",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MeadowGreenDark
                                        )
                                    }
                                }
                            }
                        }

                        val isUnlocked = inspectedProgress?.unlocked == true
                        GardenSculptedButton(
                            text = if (isUnlocked) "START LEVEL ${inspectedConfig.levelNumber}" else "COMPLETE LEVEL ${inspectedConfig.levelNumber - 1} FIRST",
                            icon = if (isUnlocked) Icons.Filled.PlayArrow else Icons.Filled.Lock,
                            onClick = { if (isUnlocked) onStartLevel(inspectedConfig.levelNumber) },
                            enabled = isUnlocked,
                            topColor = if (inspectedConfig.isBossLevel) BoomCrimson else SunlitLeaf,
                            bottomColor = if (inspectedConfig.isBossLevel) BoomCrimsonDark else MeadowGreen,
                            borderColor = if (inspectedConfig.isBossLevel) SunGoldBright else MeadowGreenDark,
                            modifier = Modifier.fillMaxWidth(),
                            tag = "map_start_level_button"
                        )
                    }
                }
            }
        }
    }
}
