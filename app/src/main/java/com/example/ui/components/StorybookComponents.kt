package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CedarBarkDark
import com.example.ui.theme.CedarWood
import com.example.ui.theme.CedarWoodLight
import com.example.ui.theme.InkBrown
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.MeadowGreenDark
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldBright
import com.example.ui.theme.SunGoldDark
import com.example.ui.theme.SunlitLeaf
import com.example.ui.theme.WarmParchment

@Composable
fun GardenSculptedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    topColor: Color = SunlitLeaf,
    bottomColor: Color = MeadowGreen,
    borderColor: Color = MeadowGreenDark,
    contentColor: Color = Color.White,
    enabled: Boolean = true,
    height: Dp = 52.dp,
    tag: String = ""
) {
    val outerShape = RoundedCornerShape(18.dp)
    val innerShape = RoundedCornerShape(15.dp)
    val bgBrush = if (enabled) {
        Brush.verticalGradient(listOf(topColor, bottomColor))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFBDBDBD), Color(0xFF8E8E8E)))
    }
    val lipColor = if (enabled) borderColor else Color(0xFF616161)

    // 3D sculpted storybook button with bottom bevel lip + glossy top highlight sheen
    Box(
        modifier = modifier
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier)
            .height(height)
            .shadow(if (enabled) 7.dp else 1.dp, outerShape)
            .clip(outerShape)
            .background(lipColor)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(innerShape)
                .background(bgBrush)
                .border(1.2.dp, Color.White.copy(alpha = if (enabled) 0.45f else 0.15f), innerShape),
            contentAlignment = Alignment.Center
        ) {
            // Glossy top glass reflection strip
            if (enabled) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.46f)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.34f), Color.Transparent)
                            )
                        )
                )
            }
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun CurrencyBadge(
    icon: ImageVector,
    iconTint: Color,
    valueText: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.shadow(4.dp, RoundedCornerShape(50)),
        shape = RoundedCornerShape(50),
        color = CedarBarkDark.copy(alpha = 0.92f),
        border = BorderStroke(2.dp, Brush.horizontalGradient(listOf(SunGoldBright, SunGold)))
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.12f), Color.Transparent)
                    )
                )
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = WarmParchment
            )
        }
    }
}

@Composable
fun WoodTopBar(
    title: String,
    coins: Int,
    stars: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailingContent: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(CedarWoodLight, CedarWood, CedarBarkDark))
            )
            .border(2.dp, SunGold.copy(alpha = 0.65f))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onBack,
            modifier = Modifier
                .size(48.dp)
                .shadow(4.dp, CircleShape)
                .testTag("top_back_button"),
            shape = CircleShape,
            color = SunGold,
            border = BorderStroke(2.5.dp, SunGoldBright)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(SunGoldBright, SunGold, SunGoldDark))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.btn_back),
                    tint = InkBrown
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = WarmParchment,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailingContent != null) {
            trailingContent()
            Spacer(Modifier.width(10.dp))
        }
        CurrencyBadge(
            icon = Icons.Filled.Star,
            iconTint = SunGoldBright,
            valueText = "$stars",
            contentDescription = stringResource(R.string.cd_stars_icon)
        )
        Spacer(Modifier.width(8.dp))
        CurrencyBadge(
            icon = Icons.Filled.MonetizationOn,
            iconTint = SunGoldBright,
            valueText = "$coins",
            contentDescription = stringResource(R.string.cd_coins_icon)
        )
    }
}

@Composable
fun StarRatingRow(
    stars: Int,
    maxStars: Int = 3,
    starSize: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..maxStars) {
            val earned = i <= stars
            Icon(
                imageVector = if (earned) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = null,
                tint = if (earned) SunGoldBright else Color(0x88FFFFFF),
                modifier = Modifier.size(starSize)
            )
        }
    }
}

@Composable
fun ParchmentPanel(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Surface(
        modifier = modifier.shadow(10.dp, shape),
        shape = shape,
        color = WarmParchment,
        border = BorderStroke(3.dp, Brush.verticalGradient(listOf(SunGold, CedarWood, CedarBarkDark)))
    ) {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFFFCF2), WarmParchment, Color(0xFFF6E7C8))
                )
            )
        ) {
            content()
        }
    }
}

@Composable
fun NotificationDot(
    countText: String = "!",
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(24.dp)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFFFF5252), Color(0xFFC62828))))
            .border(2.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = countText,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold
        )
    }
}
