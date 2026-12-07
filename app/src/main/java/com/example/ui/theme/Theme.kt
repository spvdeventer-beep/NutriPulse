package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = DeepEmerald,
    onPrimary = Color.White,
    primaryContainer = SoftSageContainer,
    onPrimaryContainer = OnSoftSage,
    secondary = CitrusLime,
    onSecondary = Color.White,
    secondaryContainer = LimeContainer,
    onSecondaryContainer = OnLimeContainer,
    tertiary = PersimmonCoral,
    onTertiary = Color.White,
    tertiaryContainer = WarmCoralLight,
    onTertiaryContainer = OnCoralContainer,
    background = WarmIvoryBackground,
    onBackground = DeepSlateInk,
    surface = PurePorcelain,
    onSurface = DeepSlateInk,
    surfaceVariant = WarmSandSurface,
    onSurfaceVariant = MutedOliveInk,
    outline = SoftWarmOutline,
    outlineVariant = Color(0xFFE5E0D6)
)

private val DarkColorScheme = darkColorScheme(
    primary = MintGlowPrimary,
    onPrimary = OnMintPrimary,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = SoftSageContainer,
    secondary = ElectricLime,
    onSecondary = OnLimeContainer,
    secondaryContainer = Color(0xFF283D0B),
    onSecondaryContainer = LimeContainer,
    tertiary = BrightAmberDark,
    onTertiary = OnCoralContainer,
    tertiaryContainer = Color(0xFF4F2206),
    onTertiaryContainer = WarmCoralLight,
    background = DarkObsidianBg,
    onBackground = SoftIvoryInk,
    surface = DarkMossSurface,
    onSurface = SoftIvoryInk,
    surfaceVariant = DarkCardElevated,
    onSurfaceVariant = MutedSageInk,
    outline = DarkOutline,
    outlineVariant = Color(0xFF24352C)
)

@Composable
fun NutriPulseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
