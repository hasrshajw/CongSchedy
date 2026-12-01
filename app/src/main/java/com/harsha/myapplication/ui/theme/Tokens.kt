@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.myapplication.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp

/**
 * App layout tokens for Material 3 Expressive consistency.
 *
 * Corner radii that correspond to the shape scale are **derived from [ShapeScale] /
 * [AppShapes]** so changing the theme shape scale updates cards and lists automatically.
 *
 * Prefer:
 *  - [MaterialTheme.colorScheme] for color
 *  - [MaterialTheme.typography] for type
 *  - [MaterialTheme.shapes] or [AppShapes] for static corners
 *  - [AppTokens] for screen margins, group morph, icon wells
 *  - [MaterialTheme.motionScheme] / [Motion] for motion
 */
object AppTokens {

    // ── Screen layout ────────────────────────────────────────────────────────
    /** Horizontal margin used on almost every list / settings screen. */
    val ScreenMargin = 16.dp

    /** Vertical gap between major sections (e.g. "Data" → "App" in Settings). */
    val SectionGap = 24.dp

    /** Tight gap between items inside a grouped list. */
    val GroupGap = 2.dp

    /** Default vertical gap between sibling cards / blocks. */
    val ItemGap = 8.dp

    /** Comfortable gap between controls in a row (search + sort, etc.). */
    val ControlGap = 12.dp

    // ── Grouped list / card corners (linked to ShapeScale) ───────────────────
    /**
     * Outer corner of the first/last row in a grouped list, and resting corner
     * of standalone expressive cards. Same value as [ShapeScale.largeIncreased]
     * / [AppShapes.largeIncreased].
     */
    val GroupOuter = ShapeScale.largeIncreased

    /** Inner join radius between adjacent rows in a grouped list. */
    val GroupInner = 4.dp

    /**
     * Corner radius while a card / row is pressed.
     * Morphs from [GroupOuter] → this value with Motion.spatialFast.
     * Slightly above [ShapeScale.medium] so the morph stays visible.
     */
    val PressedCorner = 18.dp

    /** Profile / hero card corner. Same as [ShapeScale.extraLarge]. */
    val ProfileCorner = ShapeScale.extraLarge

    // ── Derived shapes (convenience; prefer MaterialTheme.shapes in UI) ──────
    val GroupOuterShape = RoundedCornerShape(GroupOuter)
    val PressedShape = RoundedCornerShape(PressedCorner)
    val ProfileShape = RoundedCornerShape(ProfileCorner)

    // ── Icon wells ───────────────────────────────────────────────────────────
    val IconWellSize = 44.dp
    val IconWellIconSize = 24.dp

    // ── Card padding ─────────────────────────────────────────────────────────
    /** Equal inset on all four sides of a person or note card. */
    val CardPadding = 12.dp
}

/**
 * Theme shapes from the composition. Prefer this over hard-coded [RoundedCornerShape]
 * for static (non-morphing) surfaces so they track [AppShapes].
 */
object ThemeShapes {
    val extraSmall @Composable @ReadOnlyComposable get() = MaterialTheme.shapes.extraSmall
    val small @Composable @ReadOnlyComposable get() = MaterialTheme.shapes.small
    val medium @Composable @ReadOnlyComposable get() = MaterialTheme.shapes.medium
    val large @Composable @ReadOnlyComposable get() = MaterialTheme.shapes.large
    val largeIncreased @Composable @ReadOnlyComposable get() = MaterialTheme.shapes.largeIncreased
    val extraLarge @Composable @ReadOnlyComposable get() = MaterialTheme.shapes.extraLarge
    val extraLargeIncreased @Composable @ReadOnlyComposable get() = MaterialTheme.shapes.extraLargeIncreased
}
