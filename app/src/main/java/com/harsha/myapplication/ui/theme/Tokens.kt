package com.harsha.myapplication.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * Shared layout & shape tokens for Material 3 Expressive consistency.
 *
 * Every screen (Settings, People, Notes, Home cards, etc.) must import these
 * instead of hard-coding 16.dp / 28.dp / 20.dp values. This is the single source
 * of truth for the Critical Consistency pass.
 */
object AppTokens {

    // ── Screen layout ────────────────────────────────────────────────────────
    /** Horizontal margin used on almost every list / settings screen. */
    val ScreenMargin = 16.dp

    /** Vertical gap between major sections (e.g. "Data" → "App" in Settings). */
    val SectionGap = 24.dp

    /** Tight gap between items inside a grouped list. */
    val GroupGap = 2.dp

    // ── Grouped list / card corners (the Settings gold standard) ─────────────
    /**
     * Outer corner of the first/last row in a grouped list, and resting corner
     * of standalone expressive cards (Person card, Gen-Z card, note card).
     * Matches largeIncreased in AppShapes.
     */
    val GroupOuter = 28.dp

    /** Inner join radius between adjacent rows in a grouped list. */
    val GroupInner = 4.dp

    /**
     * Corner radius while a card / row is pressed.
     * Morphs from GroupOuter → this value with Motion.spatialFast.
     */
    val PressedCorner = 18.dp

    /** Profile / hero card corner (slightly larger). */
    val ProfileCorner = 32.dp

    // ── Derived shapes (convenience) ─────────────────────────────────────────
    val GroupOuterShape = RoundedCornerShape(GroupOuter)
    val PressedShape = RoundedCornerShape(PressedCorner)
    val ProfileShape = RoundedCornerShape(ProfileCorner)

    // ── Icon wells ───────────────────────────────────────────────────────────
    /** Standard size of the leading icon tile on list rows and person cards. */
    val IconWellSize = 44.dp
    val IconWellIconSize = 24.dp

    // ── Person / note card padding ───────────────────────────────────────────
    /** Equal inset on all four sides of a person or note card. */
    val CardPadding = 12.dp
}
