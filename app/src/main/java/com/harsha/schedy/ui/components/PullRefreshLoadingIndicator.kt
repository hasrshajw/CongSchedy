package com.harsha.schedy.ui.components

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/** Morph sequence for the pull-to-refresh indicator. Starts from the pentagon. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val RefreshPolygons = listOf(
    MaterialShapes.Pentagon,
    MaterialShapes.Pill,
    MaterialShapes.Sunny,
    MaterialShapes.Cookie4Sided,
    MaterialShapes.Oval,
    MaterialShapes.SoftBurst,
    MaterialShapes.Cookie9Sided,
)

private val GoogleBlue = Color(0xFF4285F4)
private val GoogleRed = Color(0xFFEA4335)
private val GoogleYellow = Color(0xFFFBBC04)
private val GoogleGreen = Color(0xFF34A853)
private val GoogleColors = listOf(GoogleBlue, GoogleRed, GoogleYellow, GoogleGreen)

/** Blue → red → yellow → green along [fraction] (0..1), used while the pull is morphing the shapes. */
private fun colorAt(fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f) * (GoogleColors.size - 1)
    val i = t.toInt().coerceAtMost(GoogleColors.size - 2)
    return lerp(GoogleColors[i], GoogleColors[i + 1], t - i)
}

/**
 * Pull-to-refresh indicator (Material 3 Expressive LoadingIndicator) on a round surface that is white in light mode and
 * the dark surface in dark mode. Shapes start from the pentagon and the colour moves through Google blue, red, yellow and
 * green as the shapes change: with the pull distance while dragging, and over time while refreshing.
 *
 * Motion is the standard one: it emerges from behind the top app bar and follows the finger down. Shadow note: it is
 * eased in with scale and shadow size, never `alpha`. A layer with alpha < 1 is drawn into an off-screen buffer the size of
 * the layer, which crops its shadow. The only clipping left is the content's top edge (the bar), which is what you want.
 * Used by Home, People, Members and Meetings.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PullRefreshLoadingIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
) {
    val distance = state.distanceFraction
    if (!isRefreshing && distance <= 0f) return
    val fraction = if (isRefreshing) 1f else distance.coerceIn(0f, 1f)

    Surface(
        modifier = modifier.graphicsLayer {
            // Standard pull-to-refresh motion: it starts hidden just above the content (right under the top app bar),
            // slides down with the finger, and rests with its bottom edge at the 80dp threshold while refreshing.
            translationY = distance * 80.dp.toPx() - size.height
            val scale = 0.6f + 0.4f * fraction
            scaleX = scale
            scaleY = scale
        },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,   // white in light mode, dark in dark mode
        shadowElevation = 6.dp * fraction,
    ) {
        if (isRefreshing) {
            RefreshingShapes()
        } else {
            LoadingIndicator(
                progress = { fraction },
                modifier = Modifier.padding(6.dp).size(36.dp),
                color = colorAt(fraction),
                polygons = RefreshPolygons,
            )
        }
    }
}

/** The spinning, morphing shapes while refreshing; the colour steps through the Google colours about as fast as the shape changes. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RefreshingShapes() {
    val transition = rememberInfiniteTransition(label = "refreshColors")
    val color by transition.animateColor(
        initialValue = GoogleBlue,
        targetValue = GoogleBlue,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 2600
                GoogleBlue at 0
                GoogleRed at 650
                GoogleYellow at 1300
                GoogleGreen at 1950
                GoogleBlue at 2600
            },
            repeatMode = RepeatMode.Restart,
        ),
        label = "refreshColor",
    )
    LoadingIndicator(
        modifier = Modifier.padding(6.dp).size(36.dp),
        color = color,
        polygons = RefreshPolygons,
    )
}
