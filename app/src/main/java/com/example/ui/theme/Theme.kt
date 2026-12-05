package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val GardenLightColorScheme = lightColorScheme(
    primary = MeadowGreen,
    onPrimary = Color.White,
    primaryContainer = MintMist,
    onPrimaryContainer = MeadowGreenDark,
    secondary = SunGold,
    onSecondary = InkBrown,
    secondaryContainer = SunGlow,
    onSecondaryContainer = CedarBarkDark,
    tertiary = ShadowViolet,
    onTertiary = Color.White,
    tertiaryContainer = ShadowGlow,
    onTertiaryContainer = ShadowVioletDark,
    background = WarmParchment,
    onBackground = InkBrown,
    surface = WarmParchment,
    onSurface = InkBrown,
    surfaceVariant = CreamCard,
    onSurfaceVariant = MutedBark,
    outline = CedarWoodLight,
    outlineVariant = CedarWood,
    error = BoomCrimson,
    onError = Color.White
)

private val GardenShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GardenGuardiansTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GardenLightColorScheme,
        typography = Typography,
        shapes = GardenShapes,
        content = content
    )
}
