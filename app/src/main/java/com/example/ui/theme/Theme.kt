package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.game.model.AppLanguage

private val HaftKhanDarkScheme = darkColorScheme(
    primary = BurnishedGold,
    onPrimary = ObsidianNight,
    primaryContainer = LapisBlue,
    onPrimaryContainer = BrightGold,
    secondary = TurquoiseGem,
    onSecondary = ObsidianNight,
    secondaryContainer = TurquoiseDeep,
    onSecondaryContainer = ParchmentCream,
    tertiary = CrimsonPomegranate,
    onTertiary = ParchmentCream,
    background = ObsidianNight,
    onBackground = ParchmentCream,
    surface = StoneSurface,
    onSurface = ParchmentCream,
    surfaceVariant = StoneSurfaceElevated,
    onSurfaceVariant = MutedBronze,
    outline = BurnishedGold.copy(alpha = 0.45f),
    error = CrimsonEmber,
    onError = Color.White
)

private val HaftKhanShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun HaftKhanTheme(
    language: AppLanguage = AppLanguage.EN,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HaftKhanDarkScheme,
        typography = typographyFor(language),
        shapes = HaftKhanShapes,
        content = content
    )
}
