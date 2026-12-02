package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = JadePrimary,
    onPrimary = JadeOnPrimary,
    primaryContainer = JadePrimaryContainer,
    onPrimaryContainer = JadeOnPrimaryContainer,
    secondary = BaganGold,
    onSecondary = BaganOnSecondary,
    secondaryContainer = BaganSecondaryContainer,
    onSecondaryContainer = BaganOnSecondaryContainer,
    tertiary = TerracottaTertiary,
    onTertiary = JadeOnPrimary,
    tertiaryContainer = TerracottaContainer,
    onTertiaryContainer = OnTerracottaContainer,
    background = IvoryBackground,
    onBackground = LacquerInk,
    surface = IvorySurface,
    onSurface = LacquerInk,
    surfaceVariant = LimestoneSurfaceVariant,
    onSurfaceVariant = MutedStone,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    outline = WarmOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = LuminousJade,
    onPrimary = DeepJadeOnPrimary,
    primaryContainer = DeepJadeContainer,
    onPrimaryContainer = PaleJadeOnContainer,
    secondary = WarmAmberDark,
    onSecondary = DarkAmberOnSecondary,
    secondaryContainer = DarkAmberContainer,
    onSecondaryContainer = LightAmberOnContainer,
    tertiary = TerracottaContainer,
    onTertiary = OnTerracottaContainer,
    background = ObsidianBackground,
    onBackground = CrispIvoryInk,
    surface = ObsidianSurface,
    onSurface = CrispIvoryInk,
    surfaceVariant = SmokedTeakSurfaceVariant,
    onSurfaceVariant = MutedAshInk,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    outline = DarkTeakOutline
)

@Composable
fun MyanKeyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    burmeseTypography: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = if (burmeseTypography) BurmeseTypography else AppTypography,
        content = content
    )
}
