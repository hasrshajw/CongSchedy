package com.harsha.schedy.ui.theme

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.annotation.SuppressLint
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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

/** The scheme a palette produces for light/dark, without dynamic color or pure black applied. */
internal fun paletteColorScheme(palette: ThemePalette, dark: Boolean): ColorScheme = when {
    // "Adaptive" with no wallpaper colors available falls back to the brand look (not a random red seed).
    palette.isBrand || palette.isDynamic -> if (dark) DarkColorScheme else LightColorScheme
    else -> seedColorScheme(
        seed = palette.seedColor,
        dark = dark,
        monochrome = palette.isMonochrome,
    )
}

/**
 * Adaptive (wallpaper) colors are available on Android 12+ through the system Material You scheme,
 * and on Android 8.1–11 by reading the wallpaper's primary color and generating a scheme from it.
 */
val isAdaptiveSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1

/**
 * Live primary color of the current wallpaper for Android 8.1–11 (null elsewhere, or if the
 * wallpaper can't be read). Re-reads when the wallpaper changes and when the app resumes.
 */
@SuppressLint("NewApi")   // guarded by `supported` (API 27..30) above
@Composable
private fun rememberWallpaperSeed(enabled: Boolean): Color? {
    val context = LocalContext.current
    var seed by remember { mutableStateOf<Color?>(null) }
    val supported = enabled &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 &&
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S
    if (!supported) return null

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(context, lifecycleOwner) {
        val wm = context.getSystemService(WallpaperManager::class.java)
        fun read(colors: WallpaperColors?) {
            seed = colors?.primaryColor?.let { Color(it.toArgb()) }
        }
        fun current() = runCatching { wm?.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull()

        read(current())
        val listener = WallpaperManager.OnColorsChangedListener { colors, which ->
            if (which and WallpaperManager.FLAG_SYSTEM != 0) read(colors ?: current())
        }
        runCatching { wm?.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper())) }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) read(current())
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            runCatching { wm?.removeOnColorsChangedListener(listener) }
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    return seed
}

/**
 * Resolves the final ColorScheme from the user's appearance choices.
 * Used by the app theme AND by the preview cards in Appearance / Setup, so they always match.
 *
 * The Adaptive palette always follows the wallpaper when it can; [dynamicColor] is only the
 * extra on/off switch under it.
 */
@Composable
fun rememberAppColorScheme(
    palette: ThemePalette,
    dark: Boolean,
    pureBlack: Boolean,
    dynamicColor: Boolean,
): ColorScheme {
    val context = LocalContext.current
    val adaptive = palette.isDynamic && dynamicColor
    val wallpaperSeed = rememberWallpaperSeed(adaptive)
    val generated = remember(palette, dark) { paletteColorScheme(palette, dark) }
    val wallpaperScheme = remember(wallpaperSeed, dark) {
        wallpaperSeed?.let { seedColorScheme(it, dark, monochrome = false) }
    }
    val base = when {
        adaptive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        adaptive && wallpaperScheme != null -> wallpaperScheme
        else -> generated
    }

    // Light mode: the whole app sits on pure white. Rows/cards that used to be white (and lifted off
    // the tinted page) take the old page tint instead, so they stay visible on the white background.
    if (!dark) {
        return base.copy(
            background = Color.White,
            surface = Color.White,
            surfaceDim = Color.White,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = StudyBackground,
        )
    }

    return if (pureBlack && dark) {
        base.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceDim = Color.Black,
        )
    } else base
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    palette: ThemePalette = DefaultPalette,   // "Study" brand palette
    // Only applies when the "Dynamic" palette is selected (Android 12+).
    dynamicColor: Boolean = false,
    pureBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = rememberAppColorScheme(palette, darkTheme, pureBlack, dynamicColor)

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
        // App), so silence the automatic one to avoid a double click and keep that toggle authoritative.
        SoundEffectOnInteraction(enabled = false, content = content)
    }
}
