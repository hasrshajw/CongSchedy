package com.harsha.schedy.ui.components

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

private val GoogleBlue = Color(0xFF4285F4)
private val GoogleRed = Color(0xFFEA4335)
private val GoogleYellow = Color(0xFFFBBC04)
private val GoogleGreen = Color(0xFF34A853)

/**
 * The M3 Expressive pull-to-refresh LoadingIndicator (it morphs between shapes), with its colour cycling
 * blue → red → yellow → green while it spins, so it is multi-colour instead of one flat colour.
 * Used by Home, People, Members and Meetings.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PullRefreshLoadingIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "refreshColors")
    val color by transition.animateColor(
        initialValue = GoogleBlue,
        targetValue = GoogleBlue,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3200
                GoogleBlue at 0
                GoogleRed at 800
                GoogleYellow at 1600
                GoogleGreen at 2400
                GoogleBlue at 3200
            },
            repeatMode = RepeatMode.Restart,
        ),
        label = "refreshColor",
    )
    PullToRefreshDefaults.LoadingIndicator(
        state = state,
        isRefreshing = isRefreshing,
        modifier = modifier,
        color = color,
    )
}
