package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NourishDarkColorScheme = darkColorScheme(
    primary = NourishMint,
    onPrimary = NourishDarkText,
    primaryContainer = NourishForest,
    onPrimaryContainer = NourishOat,
    secondary = NourishNeonMint,
    onSecondary = NourishDarkText,
    secondaryContainer = NourishCardLight,
    onSecondaryContainer = NourishMint,
    tertiary = NourishElectricTeal,
    onTertiary = NourishDarkText,
    tertiaryContainer = NourishCard,
    onTertiaryContainer = NourishOat,
    background = NourishDeep,
    onBackground = NourishOat,
    surface = NourishDeep2,
    onSurface = NourishOat,
    surfaceVariant = NourishCard,
    onSurfaceVariant = NourishMuted,
    outline = NourishLine,
    outlineVariant = NourishGlassHighlight,
    error = NourishWarmCoral,
    onError = NourishDarkText
)

val NourishShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

// Nourish AI signature theme: editorial dark obsidian & botanical emerald with warm food accents and restrained Studio AI highlights
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = NourishDarkColorScheme,
        typography = Typography,
        shapes = NourishShapes,
        content = content
    )
}
