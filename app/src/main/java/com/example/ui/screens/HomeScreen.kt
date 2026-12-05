package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.LevelCatalog
import com.example.game.model.PlantType
import com.example.ui.AppScreen
import com.example.ui.AppUiState
import com.example.ui.art.PlantPortrait
import com.example.ui.components.CurrencyBadge
import com.example.ui.components.GardenSculptedButton
import com.example.ui.components.NotificationDot
import com.example.ui.theme.BoomCrimson
import com.example.ui.theme.BoomCrimsonDark
import com.example.ui.theme.CedarBarkDark
import com.example.ui.theme.CedarWood
import com.example.ui.theme.FrostCyan
import com.example.ui.theme.FrostCyanDark
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.MeadowGreenDark
import com.example.ui.theme.ShadowViolet
import com.example.ui.theme.ShadowVioletDark
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldBright
import com.example.ui.theme.SunGoldDark
import com.example.ui.theme.SunlitLeaf
import com.example.ui.theme.WarmParchment
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HomeScreen(
    uiState: AppUiState,
    onPlayNextLevel: () -> Unit,
    onOpenSurvival: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "home_ambient")
    val animPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sway"
    )
    val rayAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rays"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Storybook HD Garden Background
        Image(
            painter = painterResource(id = R.drawable.img_home_garden_bg_1796487080015),
            contentDescription = stringResource(R.string.cd_app_background),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Warm golden sunlit gradient atmosphere
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x66122410),
                            Color(0x281B3314),
                            Color(0x9910200E)
                        )
                    )
                )
        )

        // Floating golden bokeh fireflies + drifting blossom petals
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (i in 0 until 18) {
                val fx = ((i * 0.117f + animPhase * 0.022f) % 1f) * size.width
                val fy = ((i * 0.193f + sin(animPhase + i * 1.1f) * 0.045f + 1f) % 1f) * size.height
                val pulse = 0.55f + 0.45f * sin(animPhase * 2f + i)
                val r = (3.5f + (i % 4) * 2.2f)
                // Soft outer bokeh halo
                drawCircle(
                    color = Color(0xFFFFF59D).copy(alpha = 0.25f * pulse),
                    radius = r * 2.4f,
                    center = Offset(fx, fy)
                )
                drawCircle(
                    color = Color(0xFFFFF9C4).copy(alpha = 0.85f * pulse),
                    radius = r,
                    center = Offset(fx, fy)
                )
            }
            // Gently drifting pink/gold garden petals
            for (p in 0 until 8) {
                val px = ((p * 0.16f + animPhase * 0.04f) % 1f) * size.width
                val py = ((p * 0.23f + animPhase * 0.03f) % 1f) * size.height
                val rot = (animPhase * 45f + p * 50f) % 360f
                rotate(rot, pivot = Offset(px, py)) {
                    drawOval(
                        color = if (p % 2 == 0) Color(0xAAFFCDD2) else Color(0xAAFFF59D),
                        topLeft = Offset(px - 6f, py - 3.5f),
                        size = Size(12f, 7f)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Status Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Ornate Golden-Trimmed Carved Wood Title Crest
                Surface(
                    modifier = Modifier.shadow(8.dp, RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    color = CedarBarkDark.copy(alpha = 0.90f),
                    border = BorderStroke(
                        2.5.dp,
                        Brush.horizontalGradient(listOf(SunGoldBright, SunGold, SunGoldBright))
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.12f), Color.Transparent)
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlantPortrait(type = PlantType.SUN_BLOOM, size = 38.dp, animTime = animPhase)
                        Spacer(Modifier.width(9.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineSmall,
                                color = SunGoldBright
                            )
                            Text(
                                text = stringResource(R.string.tagline),
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmParchment.copy(alpha = 0.9f)
                            )
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                // Currencies & Glossy Settings Medallion
                CurrencyBadge(
                    icon = Icons.Filled.Star,
                    iconTint = SunGoldBright,
                    valueText = "${uiState.totalStars}/${LevelCatalog.TOTAL_LEVELS * 3}",
                    contentDescription = stringResource(R.string.cd_stars_icon)
                )
                Spacer(Modifier.width(8.dp))
                CurrencyBadge(
                    icon = Icons.Filled.MonetizationOn,
                    iconTint = SunGoldBright,
                    valueText = "${uiState.profile.coins}",
                    contentDescription = stringResource(R.string.cd_coins_icon)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    onClick = { onNavigate(AppScreen.Settings) },
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(6.dp, CircleShape)
                        .testTag("home_settings_button"),
                    shape = CircleShape,
                    color = CedarWood,
                    border = BorderStroke(2.5.dp, SunGoldBright)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(listOf(Color(0xFF795548), CedarBarkDark))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.btn_settings),
                            tint = SunGoldBright
                        )
                    }
                }
            }

            // Center Hero + Glossy Action Hub
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Glassy Storybook Hero Showcase
                val heroShape = RoundedCornerShape(26.dp)
                Box(
                    modifier = Modifier
                        .weight(1.12f)
                        .fillMaxHeight()
                        .shadow(12.dp, heroShape)
                        .clip(heroShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xCC243D1D),
                                    Color(0xE02A1D15)
                                )
                            )
                        )
                        .border(
                            3.dp,
                            Brush.verticalGradient(listOf(SunGoldBright, SunGold, CedarWood)),
                            heroShape
                        )
                ) {
                    // Rotating warm sunbeam halo behind mascots
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width * 0.5f, size.height * 0.36f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0x55FFF59D), Color(0x22FFB300), Color.Transparent),
                                center = center,
                                radius = size.minDimension * 0.55f
                            ),
                            radius = size.minDimension * 0.55f,
                            center = center
                        )
                        rotate(rayAngle, pivot = center) {
                            for (k in 0 until 8) {
                                val a = k * 45f * (Math.PI / 180.0)
                                val endX = center.x + cos(a).toFloat() * size.minDimension * 0.52f
                                val endY = center.y + sin(a).toFloat() * size.minDimension * 0.52f
                                drawLine(
                                    color = Color(0x22FFF59D),
                                    start = center,
                                    end = Offset(endX, endY),
                                    strokeWidth = 18f
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Animated Guardian Mascot Trio
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            PlantPortrait(type = PlantType.FROST_LILY, size = 64.dp, animTime = animPhase + 1.1f)
                            PlantPortrait(type = PlantType.PEA_SPROUT, size = 84.dp, animTime = animPhase)
                            PlantPortrait(type = PlantType.LASER_FERN, size = 64.dp, animTime = animPhase + 2.2f)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0x66000000),
                                border = BorderStroke(1.5.dp, SunGold.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = "NEXT ADVENTURE • LEVEL ${uiState.nextPlayableLevel}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SunGoldBright,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = if (uiState.profile.survivalBestWave > 0) {
                                    "Survival Best: Wave ${uiState.profile.survivalBestWave}  •  Score ${uiState.profile.survivalHighScore}"
                                } else {
                                    "50 Enchanted Levels  •  5 Worlds  •  Epic Boss Battles"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmParchment.copy(alpha = 0.92f),
                                modifier = Modifier.padding(top = 5.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GardenSculptedButton(
                                text = "PLAY LVL ${uiState.nextPlayableLevel}",
                                icon = Icons.Filled.PlayArrow,
                                onClick = onPlayNextLevel,
                                topColor = Color(0xFF7CB342),
                                bottomColor = MeadowGreen,
                                borderColor = MeadowGreenDark,
                                height = 56.dp,
                                modifier = Modifier.weight(1.25f),
                                tag = "home_play_button"
                            )
                            GardenSculptedButton(
                                text = stringResource(R.string.btn_survival),
                                icon = Icons.Filled.AllInclusive,
                                onClick = onOpenSurvival,
                                topColor = Color(0xFFFF7043),
                                bottomColor = BoomCrimson,
                                borderColor = BoomCrimsonDark,
                                height = 56.dp,
                                modifier = Modifier.weight(1f),
                                tag = "home_survival_button"
                            )
                        }
                    }
                }

                // Right Navigation Hub (2x2 glossy storybook gem cards)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HomeHubTile(
                            title = "Adventure Map",
                            subtitle = "${uiState.levels.count { it.completed }}/50 Cleared",
                            icon = Icons.Filled.Map,
                            artRes = R.drawable.img_env_bamboo_1796489230197,
                            topColor = Color(0xCC2E7D32),
                            bottomColor = Color(0xE6144219),
                            lipColor = Color(0xFF0E3D13),
                            onClick = { onNavigate(AppScreen.AdventureMap) },
                            modifier = Modifier.weight(1f),
                            tag = "home_adventure_map_button"
                        )
                        HomeHubTile(
                            title = "Plant Almanac",
                            subtitle = "${uiState.unlockedPlantSet.size}/6 Guardians",
                            icon = Icons.Filled.LocalFlorist,
                            artRes = R.drawable.img_env_conservatory_1796489229039,
                            topColor = Color(0xCC0288D1),
                            bottomColor = Color(0xE6014F86),
                            lipColor = Color(0xFF014773),
                            onClick = { onNavigate(AppScreen.PlantCollection) },
                            modifier = Modifier.weight(1f),
                            tag = "home_plants_button"
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HomeHubTile(
                            title = "Daily Rewards",
                            subtitle = if (uiState.dailyStatus.canClaimToday) "Day ${uiState.dailyStatus.currentStreakDay} Ready!" else "Streak Day ${uiState.dailyStatus.claimedDaysCount}",
                            icon = Icons.Filled.CardGiftcard,
                            artRes = R.drawable.img_reward_chest_1796489232919,
                            topColor = Color(0xB8FFB300),
                            bottomColor = Color(0xE6BF360C),
                            lipColor = Color(0xFF9A3400),
                            badgeText = if (uiState.dailyStatus.canClaimToday) "!" else null,
                            onClick = { onNavigate(AppScreen.DailyRewards) },
                            modifier = Modifier.weight(1f),
                            tag = "home_daily_rewards_button"
                        )
                        HomeHubTile(
                            title = "Achievements",
                            subtitle = "${uiState.achievements.count { it.unlocked }}/${uiState.achievements.size} Unlocked",
                            icon = Icons.Filled.EmojiEvents,
                            artRes = R.drawable.img_env_starlight_1796489230691,
                            topColor = Color(0xC07B1FA2),
                            bottomColor = Color(0xE62A126B),
                            lipColor = Color(0xFF1F0E5E),
                            badgeText = if (uiState.claimableAchievementsCount > 0) "${uiState.claimableAchievementsCount}" else null,
                            onClick = { onNavigate(AppScreen.Achievements) },
                            modifier = Modifier.weight(1f),
                            tag = "home_achievements_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHubTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    artRes: Int,
    topColor: Color,
    bottomColor: Color,
    lipColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    tag: String = ""
) {
    val outerShape = RoundedCornerShape(22.dp)
    val innerShape = RoundedCornerShape(19.dp)
    Box(
        modifier = modifier
            .fillMaxHeight()
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier)
            .shadow(8.dp, outerShape)
            .clip(outerShape)
            .background(lipColor)
            .clickable(onClick = onClick)
            .padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(innerShape)
                .border(1.5.dp, Color.White.copy(alpha = 0.6f), innerShape)
        ) {
            // Matching HD illustrated artwork inside the card
            Image(
                painter = painterResource(id = artRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Rich translucent storybook gradient wash for crisp text readability
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            )
            // Glossy curved upper sheen
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.45f)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.32f), Color.Transparent)
                        )
                    )
            )
            // Subtle decorative watermark icon in bottom-right
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                    .size(72.dp)
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.28f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.94f)
                    )
                }
            }
            if (badgeText != null) {
                NotificationDot(
                    countText = badgeText,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                )
            }
        }
    }
}
