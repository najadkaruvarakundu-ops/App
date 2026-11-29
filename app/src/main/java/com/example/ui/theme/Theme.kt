package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MoneyMateDarkColorScheme = darkColorScheme(
    primary = EmeraldMint,
    onPrimary = ObsidianDeep,
    primaryContainer = EmeraldDim,
    onPrimaryContainer = EmeraldMint,
    secondary = SapphireBlue,
    onSecondary = ObsidianDeep,
    secondaryContainer = SapphireDim,
    onSecondaryContainer = SapphireBlue,
    tertiary = AmberGold,
    onTertiary = ObsidianDeep,
    tertiaryContainer = AmberDim,
    onTertiaryContainer = AmberGold,
    error = CoralRose,
    onError = ObsidianDeep,
    errorContainer = CoralDim,
    onErrorContainer = CoralRose,
    background = ObsidianDeep,
    onBackground = TextPrimary,
    surface = ObsidianMid,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorderBright,
    outlineVariant = DividerGlass
)

val MoneyMateShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MoneyMateTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MoneyMateDarkColorScheme,
        typography = MoneyMateTypography,
        shapes = MoneyMateShapes,
        content = content
    )
}
