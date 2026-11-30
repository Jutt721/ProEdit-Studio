package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ProEditDarkColorScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = ObsidianVoid,
    primaryContainer = DeepVioletContainer,
    onPrimaryContainer = OnVioletContainer,
    secondary = SapphireBlue,
    onSecondary = TextPrimary,
    secondaryContainer = SapphireContainer,
    onSecondaryContainer = OnSapphireContainer,
    tertiary = CyanSpark,
    onTertiary = ObsidianVoid,
    tertiaryContainer = CyanContainer,
    onTertiaryContainer = OnCyanContainer,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = StudioBackground,
    onSurface = TextPrimary,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = StudioBackground,
    surfaceContainer = StudioSurface,
    surfaceContainerHigh = StudioSurfaceElevated,
    surfaceContainerHighest = StudioSurfaceHighest,
    outline = StudioOutline,
    outlineVariant = StudioOutlineSubtle,
    error = StudioError,
    onError = TextPrimary,
    errorContainer = StudioErrorContainer,
    onErrorContainer = OnStudioErrorContainer
)

val ProEditShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ProEditStudioTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ProEditDarkColorScheme,
        typography = ProEditTypography,
        shapes = ProEditShapes,
        content = content
    )
}
