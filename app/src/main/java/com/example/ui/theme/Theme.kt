package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val StudioDarkColorScheme = darkColorScheme(
    primary = TealElectric,
    onPrimary = TealDeep,
    primaryContainer = TealContainerDark,
    onPrimaryContainer = TealLightTint,
    secondary = AmberPrecision,
    onSecondary = AmberDeep,
    secondaryContainer = AmberContainerDark,
    onSecondaryContainer = AmberLightTint,
    tertiary = SkySignal,
    onTertiary = SkyDeep,
    tertiaryContainer = SkyContainerDark,
    onTertiaryContainer = SkyLightTint,
    background = ObsidianBg,
    onBackground = SlateTextPrimary,
    surface = ObsidianSurface,
    onSurface = SlateTextPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = SlateTextSecondary,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceVariant,
    surfaceContainerHigh = ObsidianSurfaceElevated,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = CoralError,
    onError = Color(0xFF4C0519),
    errorContainer = CoralContainerDark,
    onErrorContainer = Color(0xFFFFD9DF)
)

private val StudioLightColorScheme = lightColorScheme(
    primary = TealPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = TealContainerLight,
    onPrimaryContainer = TealOnContainerLight,
    secondary = AmberSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = AmberContainerLight,
    onSecondaryContainer = AmberOnContainerLight,
    tertiary = SkyTertiaryLight,
    onTertiary = Color.White,
    tertiaryContainer = SkyContainerLight,
    onTertiaryContainer = SkyOnContainerLight,
    background = StudioLightBg,
    onBackground = LightTextPrimary,
    surface = StudioLightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = StudioLightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = StudioLightOutline,
    outlineVariant = StudioLightOutlineSubtle,
    error = RoseErrorLight,
    onError = Color.White,
    errorContainer = RoseContainerLight,
    onErrorContainer = Color(0xFF881337)
)

private val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun Av1StudioTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) StudioDarkColorScheme else StudioLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = StudioShapes,
        content = content
    )
}
