package com.harsha.schedy.ui.components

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

/**
 * Pull-to-refresh indicator (Material 3 Expressive LoadingIndicator) on a round surface that is white in light mode and
 * the dark surface in dark mode. Shapes start from the pentagon; the colour is the theme's primary (the Material standard,
 * a single colour).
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
            LoadingIndicator(
                modifier = Modifier.padding(6.dp).size(36.dp),
                color = MaterialTheme.colorScheme.primary,
                polygons = RefreshPolygons,
            )
        } else {
            LoadingIndicator(
                progress = { fraction },
                modifier = Modifier.padding(6.dp).size(36.dp),
                color = MaterialTheme.colorScheme.primary,
                polygons = RefreshPolygons,
            )
        }
    }
}
