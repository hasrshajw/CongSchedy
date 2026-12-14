package com.harsha.schedy.ui.theme

import androidx.lifecycle.Lifecycle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.SoundEffectOnInteraction

internal val LightColorScheme = lightColorScheme(
    primary = StudyPurple,
    onPrimary = Color.White,
    primaryContainer = StudyCardLavender,
    onPrimaryContainer = StudyOnPrimaryContainer,
    // Secondary drives selected states in Expressive components (nav indicator, button groups,
    // tonal buttons). It is now a green tint instead of white, so those states are visible.
    secondary = StudySecondary,
    onSecondary = Color.White,
    secondaryContainer = StudyGreenTint,
    onSecondaryContainer = StudyDeepGreen,
    tertiary = StudyTertiary,
    onTertiary = Color.White,
    tertiaryContainer = StudyTertiaryContainer,
    onTertiaryContainer = StudyOnTertiaryContainer,
    background = StudyBackground,
    onBackground = StudyTextPrimary,
    surface = StudyBackground,
    onSurface = StudyTextPrimary,
    surfaceVariant = StudyNeutralLight,
    onSurfaceVariant = StudyIconGrey,                 // icons + secondary text
    outline = StudyOutline,
    outlineVariant = StudyOutlineVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = StudySurfaceContainerLow,   // bottom sheet – clear lift from bg
    surfaceContainer = StudySurface,
    surfaceContainerHigh = StudyPeekCard,
    surfaceContainerHighest = StudySurfaceContainerHighest,
    error = StudyError,
    onError = StudyOnError,
    errorContainer = StudyErrorContainer,
    onErrorContainer = StudyOnErrorContainer,
    surfaceDim = StudySurfaceDim,
    surfaceBright = StudySurfaceBright,
    inverseSurface = StudyInverseSurface,
    inverseOnSurface = StudyInverseOnSurface,
    inversePrimary = StudyInversePrimary,
    scrim = Color.Black,
    primaryFixed = StudyPrimaryFixed,
    primaryFixedDim = StudyPrimaryFixedDim,
    onPrimaryFixed = StudyOnPrimaryFixed,
    onPrimaryFixedVariant = StudyOnPrimaryFixedVariant,
    secondaryFixed = StudySecondaryFixed,
    secondaryFixedDim = StudySecondaryFixedDim,
    onSecondaryFixed = StudyOnSecondaryFixed,
    onSecondaryFixedVariant = StudyOnSecondaryFixedVariant,
    tertiaryFixed = StudyTertiaryFixed,
    tertiaryFixedDim = StudyTertiaryFixedDim,
    onTertiaryFixed = StudyOnTertiaryFixed,
    onTertiaryFixedVariant = StudyOnTertiaryFixedVariant,
)

internal val DarkColorScheme = darkColorScheme(
    primary = StudyDarkPrimary,
    onPrimary = StudyDarkOnPrimary,
    primaryContainer = StudyDarkPrimaryContainer,
    onPrimaryContainer = StudyDarkOnPrimaryContainer,
    secondary = StudyDarkSecondary,
    onSecondary = StudyDarkOnSecondary,
    secondaryContainer = StudyGreenTrack,
    onSecondaryContainer = StudyGreenTint,
    tertiary = StudyDarkTertiary,
    onTertiary = StudyDarkOnTertiary,
    tertiaryContainer = StudyDarkTertiaryContainer,
    onTertiaryContainer = StudyDarkOnTertiaryContainer,
    background = StudyDarkBackground,
    onBackground = StudyDarkText,
    surface = StudyDarkBackground,
    onSurface = StudyDarkText,
    surfaceVariant = StudyNeutralDark,
    onSurfaceVariant = StudyDarkTextVariant,
    outline = StudyDarkOutline,
    outlineVariant = StudyDarkOutlineVariant,
    surfaceContainerLowest = StudyDarkLowest,
    surfaceContainerLow = StudyDarkSurfaceLow,        // bottom sheet
    surfaceContainer = StudyDarkSurface,
    surfaceContainerHigh = StudyDarkSurfaceHigh,
    surfaceContainerHighest = StudyDarkSurfaceHighest,
    error = StudyDarkError,
    onError = StudyDarkOnError,
    errorContainer = StudyDarkErrorContainer,
    onErrorContainer = StudyDarkOnErrorContainer,
    surfaceDim = StudyDarkSurfaceDim,
    surfaceBright = StudyDarkSurfaceBright,
    inverseSurface = StudyDarkInverseSurface,
    inverseOnSurface = StudyDarkInverseOnSurface,
    inversePrimary = StudyDarkInversePrimary,
    scrim = Color.Black,
    primaryFixed = StudyPrimaryFixed,
    primaryFixedDim = StudyPrimaryFixedDim,
    onPrimaryFixed = StudyOnPrimaryFixed,
    onPrimaryFixedVariant = StudyOnPrimaryFixedVariant,
    secondaryFixed = StudySecondaryFixed,
    secondaryFixedDim = StudySecondaryFixedDim,
    onSecondaryFixed = StudyOnSecondaryFixed,
    onSecondaryFixedVariant = StudyOnSecondaryFixedVariant,
    tertiaryFixed = StudyTertiaryFixed,
    tertiaryFixedDim = StudyTertiaryFixedDim,
    onTertiaryFixed = StudyOnTertiaryFixed,
    onTertiaryFixedVariant = StudyOnTertiaryFixedVariant,
)

/**
 * The app's single theme (the "Study" palette). Light/dark simply follows the system setting.
 * Light mode sits on a pure white page.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme.copy(
        // Rows/cards that used to be white (and lifted off the tinted page) take the old page tint
        // instead, so they stay visible on the white background.
        background = Color.White,
        surface = Color.White,
        surfaceDim = Color.White,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = StudyBackground,
    )

    // Motion.scheme (MotionScheme.expressive(), shared with the app-level Motion specs) gives every Material component spring-based spatial/effects
    // motion (the same family as the tokens in Motion.kt).
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = Motion.scheme,
        shapes = AppShapes,
        typography = Typography,
    ) {
        // Compose 1.12+/1.13 plays the system click sound on every clickable by itself. The app already
        // plays its own click through AppFeedback (and honours the "sound effects" toggle in Customize
        // App), so silence the automatic one to avoid a double click.
        SoundEffectOnInteraction(enabled = false, content = content)
    }
}
