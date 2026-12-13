package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val EmeraldDarkColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = EmeraldDeep,
    primaryContainer = EmeraldSurfaceElevated,
    onPrimaryContainer = ChampagneGoldBright,
    secondary = CrimsonRuby,
    onSecondary = AmanoIvoryTop,
    tertiary = EmeraldWinnable,
    onTertiary = EmeraldDeep,
    background = EmeraldDeep,
    onBackground = AmanoIvoryTop,
    surface = EmeraldSurface,
    onSurface = AmanoIvoryTop,
    surfaceVariant = EmeraldSurfaceElevated,
    onSurfaceVariant = AmanoIvoryBottom,
    outline = EmeraldStroke,
    error = RoseUnwinnable,
    onError = EmeraldDeep,
)

val VelvetShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(22.dp),
)

@Composable
fun VelvetSolitaireTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = EmeraldDarkColorScheme,
        typography = VelvetTypography,
        shapes = VelvetShapes,
        content = content,
    )
}
