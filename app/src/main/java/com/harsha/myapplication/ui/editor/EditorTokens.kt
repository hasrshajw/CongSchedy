@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.harsha.myapplication.ui.editor

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Editor / scripture color tokens.
 *
 * Highlight pastels stay fixed (stored in notes, must remain readable on dark text).
 * Link / invalid / quote tint can follow the theme via the composable helpers below.
 */

/** Valid scripture link — light theme. Prefer [scriptureLinkColor] in UI. */
internal val ScriptureBlue = Color(0xFF1A73E8)
/** Valid scripture link — dark theme. */
internal val ScriptureBlueDark = Color(0xFF8AB4F8)

/** Invalid / missing reference — light. Prefer [scriptureInvalidColor] in UI. */
internal val ScriptureRed = Color(0xFFD93025)
internal val ScriptureRedDark = Color(0xFFF28B82)

internal val HighlightYellow = Color(0xFFFFF176)

/**
 * Highlight palette (JW Library style). Light pastels so dark text stays readable
 * in both themes. Stored arg 0 = original yellow for backward compatibility.
 */
internal val HighlightColors: List<Pair<Color, String>> = listOf(
    HighlightYellow to "Yellow",
    Color(0xFFA5D6A7) to "Green",
    Color(0xFF90CAF9) to "Blue",
    Color(0xFFF8BBD0) to "Pink",
    Color(0xFFFFCC80) to "Orange",
    Color(0xFFCE93D8) to "Purple",
)

internal fun highlightColorOf(arg: Int): Color =
    if (arg == 0) HighlightYellow else Color(arg)

/** Soft tint behind inserted scripture quotes (legacy constant). Prefer [quoteSurfaceTint]. */
internal val QuoteTint = Color(0x22808080)

/** Theme-aware valid scripture link color. */
@Composable
@ReadOnlyComposable
internal fun scriptureLinkColor(): Color {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return if (dark) ScriptureBlueDark else ScriptureBlue
}

/**
 * Theme-aware invalid reference color.
 * Uses [MaterialTheme.colorScheme.error] so it tracks dynamic / pure-black themes,
 * with a slight preference for the familiar red when luminance is mid-range.
 */
@Composable
@ReadOnlyComposable
internal fun scriptureInvalidColor(): Color = MaterialTheme.colorScheme.error

/** Soft quote background that tracks onSurface instead of a hard-coded grey. */
@Composable
@ReadOnlyComposable
internal fun quoteSurfaceTint(): Color =
    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
