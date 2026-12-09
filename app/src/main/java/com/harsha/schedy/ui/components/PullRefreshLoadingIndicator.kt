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
 * Pull-to-refresh indicator (Material 3 Expressive LoadingIndicator). It sits on a round surface that is white in light
 * mode and the dark surface in dark mode, draws in the theme's primary colour, and its shapes start from the pentagon:
 * while you pull it morphs with the pull distance, once refreshing it keeps morphing through [RefreshPolygons].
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
            // Follows the finger: the bottom edge sits at 80dp when fully pulled; fades and scales in.
            translationY = distance * 80.dp.toPx() - size.height
            scaleX = fraction
            scaleY = fraction
            alpha = fraction
        },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,   // white in light mode, dark in dark mode
        shadowElevation = 6.dp,
    ) {
        if (isRefreshing) {
            LoadingIndicator(
                modifier = Modifier.padding(8.dp).size(40.dp),
                color = MaterialTheme.colorScheme.primary,
                polygons = RefreshPolygons,
            )
        } else {
            LoadingIndicator(
                progress = { distance.coerceIn(0f, 1f) },
                modifier = Modifier.padding(8.dp).size(40.dp),
                color = MaterialTheme.colorScheme.primary,
                polygons = RefreshPolygons,
            )
        }
    }
}
