package com.harsha.schedy.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// ============================================================================
//  Brand palette
//  - Green (Person / general): deep green #002726 + emerald #34C375
//  - Notes accent: yellow #FFDFA0 / #5B4A00
//  - Hours accent: blue #D8E2FF / #0842A0
//  Domain chips on Home and matching screens use the three accent families so the
//  app is multi-colour, not mono-green. Material primary remains green.
// ============================================================================
val StudyEmerald = Color(0xFF34C375)            // progress ring, "Completed", active dots
val StudyEmeraldDeep = Color(0xFF239556)        // emerald for icons / text on light surfaces (better contrast)
val StudyDeepGreen = Color(0xFF002726)          // today's Daily text card, Monthly progress card
val StudyDeepGreenDarkMode = Color(0xFF1A1A1A)  // Monthly progress card in dark theme
val StudyGreenTrack = Color(0xFF163B36)         // unfilled ring track, inactive dots (dark)
val StudyGreenTint = Color(0xFFC3DFD1)          // inactive dots (light), soft green container

val StudyNeutralLight = Color(0xFFE2E5E3)       // Daily text side pills / Monthly panel (light)
val StudyOnNeutralLight = Color(0xFF3A4140)
val StudyNeutralDark = Color(0xFF2B302F)        // Daily text side pills / Monthly panel (dark)
val StudyOnNeutralDark = Color(0xFFC9CFCD)

// ============================================================================
//  Domain accents from the Home action chips (Notes / Hours / Person).
//  These stay fixed (not driven by Material primary) so the three domains stay
//  equally colourful in light and dark. Person reuses the green brand tokens.
// ============================================================================
// Notes — yellow
val NotesAccentLight = Color(0xFFFFDFA0)
val NotesAccentDark = Color(0xFF5B4A00)
val NotesOnAccentLight = Color(0xFF402D00)
val NotesOnAccentDark = Color(0xFFFFDFA0)
// Hours — blue
val HoursAccentLight = Color(0xFFD8E2FF)
val HoursAccentDark = Color(0xFF0842A0)
val HoursOnAccentLight = Color(0xFF002E69)
val HoursOnAccentDark = Color(0xFFD8E2FF)
// Person — green (aliases of brand tokens for clarity at call sites)
val PersonAccentLight = StudyGreenTint          // #C3DFD1
val PersonAccentDark = StudyGreenTrack          // #163B36
val PersonOnAccentLight = StudyDeepGreen        // #002726
val PersonOnAccentDark = StudyGreenTint         // #C3DFD1

// ============================================================================
//  Theme palette. Names are unchanged (Theme.kt keeps compiling); the values are now the
//  green / neutral Home palette instead of the old lavender one.
// ============================================================================

// ---- Light palette (Study brand) ----
val StudyBackground = Color(0xFFF0F3F8)          // app background
val StudyButtonContainer = Color(0xFFFFFFFF)     // buttons + list rows / sheets sitting on the background
val StudyIconGrey = Color(0xFF454746)            // icons + secondary content color
val StudySurface = Color(0xFFEEF1EF)
// Surface container ladder (lowest → highest). Bottom sheet uses Low so it
// sits clearly above the page background without looking like a second card.
val StudySurfaceContainerLow = StudyButtonContainer // sheet / list rows: white, lifts off the background
val StudySurfaceContainerHighest = Color(0xFFDCE0DE) // icon wells, strongest fill
val StudyCardLavender = StudyGreenTint          // (legacy name) primary container
val StudyPeekCard = StudyNeutralLight           // (legacy name) card / pill grey, same as Home
val StudyTextPrimary = Color(0xFF191C1B)
val StudyTextSecondary = StudyOnNeutralLight
val StudyPurple = StudyDeepGreen                // (legacy name) primary
val StudyOnPrimaryContainer = StudyDeepGreen
val StudyOutlineVariant = StudyOnNeutralDark

// ---- Dark palette ----
val StudyDarkBackground = Color(0xFF121413)
val StudyDarkLowest = Color(0xFF0D100F)
val StudyDarkSurface = Color(0xFF1A1D1C)
val StudyDarkSurfaceLow = Color(0xFF161918)     // sheet in dark
val StudyDarkSurfaceHigh = StudyNeutralDark
val StudyDarkSurfaceHighest = Color(0xFF323735) // icon wells in dark
val StudyDarkPrimary = StudyEmerald
val StudyDarkOnPrimary = StudyDeepGreen
val StudyDarkPrimaryContainer = StudyGreenTrack
val StudyDarkOnPrimaryContainer = StudyGreenTint
val StudyDarkText = Color(0xFFE3E8E6)
val StudyDarkTextVariant = StudyOnNeutralDark
val StudyDarkOutlineVariant = StudyOnNeutralLight
// ============================================================================
//  Material 3 Expressive additions: secondary / tertiary / outline roles.
//  Expressive components lean on these (selected states, loaders, button groups),
//  and any role left unset falls back to the stock purple baseline.
// ============================================================================
val StudySecondary = Color(0xFF396556)
val StudyTertiary = Color(0xFF2E6B73)
val StudyTertiaryContainer = Color(0xFFCDE8EC)
val StudyOnTertiaryContainer = Color(0xFF0B3A41)
val StudyOutline = Color(0xFF727975)

val StudyDarkSecondary = Color(0xFFA5CFBA)
val StudyDarkOnSecondary = Color(0xFF0F332D)
val StudyDarkTertiary = Color(0xFF8CCFD8)
val StudyDarkOnTertiary = Color(0xFF00363C)
val StudyDarkTertiaryContainer = Color(0xFF1F4E55)
val StudyDarkOnTertiaryContainer = Color(0xFFCDE8EC)
val StudyDarkOutline = Color(0xFF8B938F)

// ============================================================================
//  Remaining Material 3 roles. Anything not set in the scheme falls back to the stock purple
//  baseline, which clashed with the green brand in error dialogs, snackbars and elevated surfaces.
// ============================================================================

// ---- Error (standard M3 red; reads clearly against the green brand) ----
val StudyError = Color(0xFFBA1A1A)
val StudyOnError = Color(0xFFFFFFFF)
val StudyErrorContainer = Color(0xFFFFDAD6)
val StudyOnErrorContainer = Color(0xFF410002)
val StudyDarkError = Color(0xFFFFB4AB)
val StudyDarkOnError = Color(0xFF690005)
val StudyDarkErrorContainer = Color(0xFF93000A)
val StudyDarkOnErrorContainer = Color(0xFFFFDAD6)

// ---- Surface dim / bright (the page itself is StudyBackground / StudyDarkBackground) ----
val StudySurfaceDim = Color(0xFFD6DAD8)
val StudySurfaceBright = Color(0xFFF8FAF9)
val StudyDarkSurfaceDim = StudyDarkLowest
val StudyDarkSurfaceBright = Color(0xFF383D3B)

// ---- Inverse (snackbars, tooltips: a dark chip on light, a light chip on dark) ----
val StudyInverseSurface = Color(0xFF2E3130)
val StudyInverseOnSurface = Color(0xFFEFF1EF)
val StudyInversePrimary = StudyEmerald               // action text on the dark chip
val StudyDarkInverseSurface = StudyDarkText
val StudyDarkInverseOnSurface = Color(0xFF2E3130)
val StudyDarkInversePrimary = Color(0xFF117840)      // action text on the light chip

// ---- Fixed roles: identical in light and dark, for content that must not change with the theme ----
val StudyPrimaryFixed = StudyGreenTint
val StudyPrimaryFixedDim = Color(0xFFA7CDB9)
val StudyOnPrimaryFixed = StudyDeepGreen
val StudyOnPrimaryFixedVariant = StudyGreenTrack
val StudySecondaryFixed = Color(0xFFC4E9D5)
val StudySecondaryFixedDim = StudyDarkSecondary
val StudyOnSecondaryFixed = Color(0xFF00201F)
val StudyOnSecondaryFixedVariant = Color(0xFF224F43)
val StudyTertiaryFixed = StudyTertiaryContainer
val StudyTertiaryFixedDim = StudyDarkTertiary
val StudyOnTertiaryFixed = Color(0xFF001F23)
val StudyOnTertiaryFixedVariant = StudyDarkTertiaryContainer


/**
 * Domain accent colours (Notes yellow / Hours blue / Person green).
 * Prefer these over hard-coded hex so Home, Notes, Hours and People stay in sync.
 */
object AppAccents {
    private val isDark: Boolean
        @Composable @ReadOnlyComposable get() =
            MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val notesContainer: Color
        @Composable @ReadOnlyComposable get() =
            if (isDark) NotesAccentDark else NotesAccentLight
    val notesContent: Color
        @Composable @ReadOnlyComposable get() =
            if (isDark) NotesOnAccentDark else NotesOnAccentLight

    val hoursContainer: Color
        @Composable @ReadOnlyComposable get() =
            if (isDark) HoursAccentDark else HoursAccentLight
    val hoursContent: Color
        @Composable @ReadOnlyComposable get() =
            if (isDark) HoursOnAccentDark else HoursOnAccentLight

    val personContainer: Color
        @Composable @ReadOnlyComposable get() =
            if (isDark) PersonAccentDark else PersonAccentLight
    val personContent: Color
        @Composable @ReadOnlyComposable get() =
            if (isDark) PersonOnAccentDark else PersonOnAccentLight
}
