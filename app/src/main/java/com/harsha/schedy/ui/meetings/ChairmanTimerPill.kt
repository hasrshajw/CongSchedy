package com.harsha.schedy.ui.meetings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.harsha.schedy.Page
import com.harsha.schedy.PageActivity
import com.harsha.schedy.services.FloatingBubbleService
import com.harsha.schedy.ui.theme.rememberAppFeedback

/**
 * True while the chairman timer pill is drawn at the top of the screen. The pill already covers the
 * status bar, so screens that read the status-bar height themselves must treat it as 0.
 */
val LocalChairmanPillShown = staticCompositionLocalOf { false }

/**
 * Wraps a whole screen. While chairman mode is on and the meeting page itself is closed (the chairman
 * went back to other screens), a full-width timer pill sits at the top and the screen is pushed down
 * below it. Tapping the pill returns to the meeting page; its buttons pause / resume or end the session.
 *
 * The content stays at the same place in the tree whether the pill is shown or not, so a screen keeps
 * its state (tab, scroll position, ...) when the pill appears or disappears.
 */
@Composable
fun ChairmanPillFrame(content: @Composable () -> Unit) {
    val timer by MeetingTimer.state.collectAsState()
    val shown = timer.chairmanMode &&
        Page.entries.any { it.name == timer.page } &&
        !PageActivity.hasTimedMeeting
    CompositionLocalProvider(LocalChairmanPillShown provides shown) {
        Column(Modifier.fillMaxSize()) {
            if (shown) ChairmanTimerPill(timer)
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    // The pill sits in the status-bar area, so the screen below must not pad for it again.
                    .then(if (shown) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier),
            ) { content() }
        }
    }
}

/**
 * Same timer as the meeting page's bottom bar, as a full-width pill:
 *   ● TIMING   3. Bible reading        ⏸  ✕
 *   04:32
 * The pill fills from the left as the part's time runs out. READY → neutral · TIMING → primary ·
 * FREE → tertiary · OVERTIME → error, like the bottom bar.
 */
@Composable
private fun ChairmanTimerPill(state: MeetingTimer.State) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    val feedback = rememberAppFeedback()
    val accent by animateColorAsState(
        when {
            state.isOverrun -> c.error
            state.isFree -> c.tertiary
            state.active -> c.primary
            else -> c.outline
        },
        label = "pillAccent",
    )
    val pulse = rememberInfiniteTransition(label = "pillPulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "pillDot",
    )
    val status = when {
        state.isOverrun -> "OVERTIME"
        state.isFree -> if (state.running) "FREE" else "PAUSED"
        state.active -> if (state.running) "TIMING" else "PAUSED"
        else -> "READY"
    }
    val title = state.label.ifBlank { "Meeting timer" }
    val fill = accent.copy(alpha = 0.22f)
    val progress = if (state.isOverrun) 1f else state.progress

    // Slides down and fades in when the pill appears (draw-only, so the layout does not jump).
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(260)) }

    Box(
        Modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .graphicsLayer {
                alpha = appear.value
                translationY = -(1f - appear.value) * 24.dp.toPx()
            },
    ) {
        Surface(
            shape = CircleShape,
            color = c.surfaceContainerHigh,
            // A thin accent outline keeps the pill readable on any page colour, light or dark.
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(CircleShape)
                    .drawBehind { drawRect(fill, size = Size(size.width * progress, size.height)) }
                    .clickable {
                        feedback.click()
                        Page.entries.firstOrNull { it.name == state.page }
                            ?.let { PageActivity.open(context, it, state.epochDay) }
                    }
                    .padding(start = 20.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = accent.copy(alpha = if (state.running) dotAlpha else 0.5f),
                            modifier = Modifier.size(8.dp),
                        ) {}
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "$status  ·  $title",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        (if (state.isOverrun) "+" else "") + state.displayTime,
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                        color = if (state.isOverrun) c.error else if (state.active) c.onSurface else c.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                FilledTonalIconButton(
                    onClick = { feedback.click(); MeetingTimer.playPause() },
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        if (state.running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (state.running) "Pause" else "Resume",
                    )
                }
                IconButton(
                    onClick = {
                        feedback.click()
                        MeetingTimer.stopAll()
                        FloatingBubbleService.stop(context)
                    },
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "End timer")
                }
            }
        }
    }
}
