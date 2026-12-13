package com.harsha.schedy.ui.components

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlin.math.sign
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

// Values from the Android predictive back design guidance.
private val GestureEasing = CubicBezierEasing(0f, 0f, 0f, 1f)     // gesture progress -> preview
private val SettleEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)  // open / commit
private const val MIN_SCALE = 0.9f
private const val SCRIM_ALPHA = 0.32f

/**
 * A list page with one child page on top, moving the way Google's apps do:
 *  - open: the child slides in a short distance from the right while fading in;
 *  - back swipe: the child shrinks into a rounded card that follows the finger, [base] is visible
 *    underneath behind a dim;
 *  - release: the card slides off and fades out (also used, without the card, by the back arrow);
 *  - cancelled swipe: the card grows back.
 *
 * [base] stays composed while a child is open, so it keeps its scroll position.
 *
 * @param page the open child, or null when only [base] is showing.
 * @param onBack close the child (set [page] to null).
 */
@Composable
fun <T : Any> PredictiveBackStack(
    page: T?,
    onBack: () -> Unit,
    background: Color,
    modifier: Modifier = Modifier,
    base: @Composable () -> Unit,
    content: @Composable (T) -> Unit,
) {
    // The child being drawn; outlives [page] until its exit has finished.
    var shown by remember { mutableStateOf(page) }
    val open = remember { Animatable(if (page != null) 1f else 0f) }
    val drag = remember { Animatable(0f) }
    var edgeSign by remember { mutableFloatStateOf(1f) }   // +1 left-edge swipe, -1 right-edge
    var fingerDy by remember { mutableFloatStateOf(0f) }   // px moved vertically since the swipe began
    val scope = rememberCoroutineScope()
    val latestOnBack by rememberUpdatedState(onBack)

    // Registered before the child is composed, so a child's own BackHandler takes priority.
    PredictiveBackHandler(enabled = page != null) { events ->
        var startY: Float? = null
        try {
            events.collect { event ->
                edgeSign = if (event.swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
                val y0 = startY ?: event.touchY.also { startY = it }
                fingerDy = event.touchY - y0
                drag.snapTo(event.progress)
            }
            latestOnBack()
        } catch (e: CancellationException) {
            scope.launch { drag.animateTo(0f, tween(200, easing = SettleEasing)) }
            throw e
        }
    }

    LaunchedEffect(page) {
        if (page != null) {
            if (shown != page) {
                open.snapTo(0f)
                shown = page
            }
            drag.snapTo(0f)
            edgeSign = 1f
            fingerDy = 0f
            open.animateTo(1f, tween(400, easing = SettleEasing))
        } else if (shown != null) {
            val exit = tween<Float>(300, easing = SettleEasing)
            coroutineScope {
                if (drag.value > 0f) launch { drag.animateTo(1f, exit) }
                open.animateTo(0f, exit)
            }
            shown = null
            drag.snapTo(0f)
        }
    }

    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .then(if (shown != null) Modifier.clearAndSetSemantics {} else Modifier)
        ) { base() }

        val current = shown
        if (current != null) {
            // Dim over the page underneath, only while a swiped card is showing.
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = SCRIM_ALPHA * (drag.value * 8f).coerceIn(0f, 1f) * open.value }
                    .background(Color.Black)
            )

            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = GestureEasing.transform(drag.value.coerceIn(0f, 1f))
                        val o = open.value.coerceIn(0f, 1f)
                        val margin = 8.dp.toPx()

                        val scale = 1f - (1f - MIN_SCALE) * p
                        scaleX = scale
                        scaleY = scale

                        val maxX = (size.width / 20f - margin).coerceAtLeast(0f)
                        translationX = edgeSign * (maxX * p + 96.dp.toPx() * (1f - o))

                        val maxY = (size.height / 20f - margin).coerceAtLeast(0f)
                        val dy = if (size.height > 0f) (fingerDy / size.height).coerceIn(-1f, 1f) else 0f
                        translationY = sign(dy) * GestureEasing.transform(abs(dy)) * maxY * p

                        alpha = o
                        if (p > 0f) {
                            shape = RoundedCornerShape(24.dp * (p * 4f).coerceAtMost(1f))
                            clip = true
                        }
                    }
                    .background(background)
                    .pointerInput(Unit) {}   // touches must not reach the page underneath
            ) {
                key(current) { content(current) }
            }
        }
    }
}
