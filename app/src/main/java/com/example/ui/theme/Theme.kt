package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ArcadeCandyColorScheme =
  darkColorScheme(
    primary = CandyPinkPrimary,
    onPrimary = TextPrimary,
    primaryContainer = SurfaceCardElevated,
    onPrimaryContainer = TextPrimary,
    secondary = CandyGoldAccent,
    onSecondary = PlumVoid,
    secondaryContainer = SurfaceCard,
    onSecondaryContainer = CandyGoldAccent,
    tertiary = CandyCyanAccent,
    onTertiary = PlumVoid,
    background = PlumVoid,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCardElevated,
    onSurfaceVariant = TextSecondary,
    error = CandyCoralDanger,
    onError = TextPrimary,
    outline = BoardBorderGlow,
  )

private val AppShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
  )

@Composable
fun SugarPopTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = ArcadeCandyColorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
