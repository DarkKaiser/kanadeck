package com.darkkaiser.kanadeck.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.darkkaiser.kanadeck.data.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = IndigoLightPrimary,
    onPrimary = IndigoLightOnPrimary,
    primaryContainer = IndigoLightPrimaryContainer,
    onPrimaryContainer = IndigoLightOnPrimaryContainer,
    secondary = AkaneLightSecondary,
    onSecondary = AkaneLightOnSecondary,
    secondaryContainer = AkaneLightSecondaryContainer,
    onSecondaryContainer = AkaneLightOnSecondaryContainer,
    tertiary = PineLightTertiary,
    onTertiary = PineLightOnTertiary,
    tertiaryContainer = PineLightTertiaryContainer,
    onTertiaryContainer = PineLightOnTertiaryContainer,
    background = WashiLightBackground,
    onBackground = WashiLightOnBackground,
    surface = WashiLightSurface,
    onSurface = WashiLightOnSurface,
    surfaceVariant = WashiLightSurfaceVariant,
    onSurfaceVariant = WashiLightOnSurfaceVariant,
    surfaceContainer = WashiLightSurfaceContainer,
    surfaceContainerHigh = WashiLightSurfaceContainerHigh,
    outline = WashiLightOutline,
    outlineVariant = WashiLightOutlineVariant,
    error = ErrorLight,
    errorContainer = ErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = IndigoDarkPrimary,
    onPrimary = IndigoDarkOnPrimary,
    primaryContainer = IndigoDarkPrimaryContainer,
    onPrimaryContainer = IndigoDarkOnPrimaryContainer,
    secondary = AkaneDarkSecondary,
    onSecondary = AkaneDarkOnSecondary,
    secondaryContainer = AkaneDarkSecondaryContainer,
    onSecondaryContainer = AkaneDarkOnSecondaryContainer,
    tertiary = PineDarkTertiary,
    onTertiary = PineDarkOnTertiary,
    tertiaryContainer = PineDarkTertiaryContainer,
    onTertiaryContainer = PineDarkOnTertiaryContainer,
    background = SlateDarkBackground,
    onBackground = SlateDarkOnBackground,
    surface = SlateDarkSurface,
    onSurface = SlateDarkOnSurface,
    surfaceVariant = SlateDarkSurfaceVariant,
    onSurfaceVariant = SlateDarkOnSurfaceVariant,
    surfaceContainer = SlateDarkSurfaceContainer,
    surfaceContainerHigh = SlateDarkSurfaceContainerHigh,
    outline = SlateDarkOutline,
    outlineVariant = SlateDarkOutlineVariant,
    error = ErrorDark,
    errorContainer = ErrorContainerDark
)

@Composable
fun KanaDeckTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme,
        typography = KanaDeckTypography,
        content = content
    )
}
