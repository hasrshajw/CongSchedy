package com.harsha.myapplication.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Single numeric scale for Material 3 Expressive shapes.
 * [AppShapes] and [AppTokens] both read from here so layout radii and theme shapes never drift.
 */
object ShapeScale {
    val extraSmall: Dp = 6.dp
    val small: Dp = 10.dp
    val medium: Dp = 16.dp
    val large: Dp = 24.dp
    /** Card / grouped-list outer corner — also [AppTokens.GroupOuter]. */
    val largeIncreased: Dp = 28.dp
    /** Profile / hero — also [AppTokens.ProfileCorner]. */
    val extraLarge: Dp = 32.dp
    val extraLargeIncreased: Dp = 40.dp
    val extraExtraLarge: Dp = 48.dp
}

// Expressive shape scale installed on MaterialExpressiveTheme.
// For app-level card / grouped-list corners that morph on press, also see AppTokens
// (GroupOuter / PressedCorner), which are derived from this same scale.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(ShapeScale.extraSmall),
    small = RoundedCornerShape(ShapeScale.small),
    medium = RoundedCornerShape(ShapeScale.medium),
    large = RoundedCornerShape(ShapeScale.large),
    largeIncreased = RoundedCornerShape(ShapeScale.largeIncreased),
    extraLarge = RoundedCornerShape(ShapeScale.extraLarge),
    extraLargeIncreased = RoundedCornerShape(ShapeScale.extraLargeIncreased),
    extraExtraLarge = RoundedCornerShape(ShapeScale.extraExtraLarge),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val ShapeLargeIncreased: CornerBasedShape = AppShapes.largeIncreased

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val ShapeExtraLargeIncreased: CornerBasedShape = AppShapes.extraLargeIncreased

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val ShapeExtraExtraLarge: CornerBasedShape = AppShapes.extraExtraLarge
