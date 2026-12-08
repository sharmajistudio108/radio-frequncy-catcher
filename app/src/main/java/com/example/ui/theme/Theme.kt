package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = ElectricMint,
    onPrimary = OnElectricMint,
    primaryContainer = DeepMintContainer,
    onPrimaryContainer = ElectricMint,
    secondary = NeonViolet,
    onSecondary = Color.White,
    secondaryContainer = DeepVioletContainer,
    onSecondaryContainer = Color(0xFFE6DDFF),
    tertiary = AmberGlow,
    onTertiary = Color(0xFF281B00),
    error = CoralRose,
    onError = Color.White,
    errorContainer = DeepCoralContainer,
    onErrorContainer = Color(0xFFFFD9DF),
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = OutlineDark,
    outlineVariant = Color(0xFF1E2538)
)

private val LightColorScheme = lightColorScheme(
    primary = MintPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = MintContainerLight,
    onPrimaryContainer = Color(0xFF00201A),
    secondary = VioletSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = VioletContainerLight,
    onSecondaryContainer = Color(0xFF1C0C5E),
    tertiary = Color(0xFFAD6A00),
    onTertiary = Color.White,
    error = CoralErrorLight,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD9),
    onErrorContainer = Color(0xFF41000B),
    background = LightBg,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceHigh,
    surfaceContainerHigh = LightSurfaceHighest,
    outline = OutlineLight,
    outlineVariant = Color(0xFFE5E9F4)
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun WaveCatchTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
