@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.schedy.ui.meetings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
 * went back to other screens), the timer shows on every screen. With "Display over other apps" allowed it
 * is the floating bubble (it also shows the time inside Schedy), so no pill is needed. Without that
 * permission a full-width timer pill sits at the top instead and the screen is pushed down below it. Tapping the pill returns to the meeting page; its buttons pause / resume or end the session.
 *
 * The content stays at the same place in the tree whether the pill is shown or not, so a screen keeps
 * its state (tab, scroll position, ...) when the pill appears or disappears.
 */
@Composable
fun ChairmanPillFrame(content: @Composable () -> Unit) {
    val timer by MeetingTimer.state.collectAsState()
    val context = LocalContext.current
    val sessionAway = timer.chairmanMode &&
        Page.entries.any { it.name == timer.page } &&
        !PageActivity.hasTimedMeeting
    // The floating bubble replaces the pill whenever it is on screen.
    val shown = sessionAway && !FloatingBubbleService.running
    // After the app was restarted with a chairman session still running, bring the bubble back.
    LaunchedEffect(sessionAway) {
        if (sessionAway && !FloatingBubbleService.running && FloatingBubbleService.canShow(context)) {
            FloatingBubbleService.start(context)
        }
    }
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
 * Material 3 Expressive version of the meeting page's bottom timer bar, as a full-width pill:
 *
 *   ✿  TIMING · 3. Bible reading        ( ⏸ )  ( ✕ )
 *      04:32
 *      ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~     ← wavy progress (part countdowns only)
 *
 *  • a slowly turning 9-sided cookie holds the timer icon, in the state colour
 *  • emphasized type styles for the status line and the time
 *  • play/pause and end are shape-morphing icon buttons (round → squircle while pressed)
 *  • state colour (READY neutral · TIMING primary · FREE tertiary · OVERTIME error) tints the cookie,
 *    the status text, the play button, the progress and a thin outline
 */
@Composable
private fun ChairmanTimerPill(state: MeetingTimer.State) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    val feedback = rememberAppFeedback()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val accent by animateColorAsState(
        when {
            state.isOverrun -> c.error
            state.isFree -> c.tertiary
            state.active -> c.primary
            else -> c.outline
        },
        effects, label = "pillAccent",
    )
    val onAccent = when {
        state.isOverrun -> c.onError
        state.isFree -> c.onTertiary
        state.active -> c.onPrimary
        else -> c.surface
    }
    val status = when {
        state.isOverrun -> "OVERTIME"
        state.isFree -> if (state.running) "FREE" else "PAUSED"
        state.active -> if (state.running) "TIMING" else "PAUSED"
        else -> "READY"
    }
    val title = state.label.ifBlank { "Meeting timer" }

    // The cookie turns slowly (a full turn in 18 s).
    val spin = rememberInfiniteTransition(label = "pillSpin")
    val rotation by spin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(18_000, easing = LinearEasing), RepeatMode.Restart),
        label = "pillRotation",
    )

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
            Column(
                Modifier
                    .clip(CircleShape)
                    .clickable {
                        feedback.click()
                        Page.entries.firstOrNull { it.name == state.page }
                            ?.let { PageActivity.open(context, it, state.epochDay) }
                    }
                    .padding(start = 10.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Turning cookie with the timer icon on top (the icon itself does not turn).
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Surface(
                            shape = MaterialShapes.Cookie9Sided.toShape(),
                            color = accent,
                            modifier = Modifier
                                .size(48.dp)
                                .graphicsLayer { rotationZ = rotation },
                        ) {}
                        Icon(
                            Icons.Outlined.Timer,
                            contentDescription = null,
                            tint = onAccent,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "$status  ·  $title",
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            (if (state.isOverrun) "+" else "") + state.displayTime,
                            style = MaterialTheme.typography.headlineSmallEmphasized.copy(fontFeatureSettings = "tnum"),
                            color = if (state.isOverrun) c.error else if (state.active) c.onSurface else c.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    FilledIconButton(
                        onClick = { feedback.click(); MeetingTimer.playPause() },
                        shapes = IconButtonDefaults.shapes(),
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = accent, contentColor = onAccent),
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            if (state.running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (state.running) "Pause" else "Resume",
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    FilledTonalIconButton(
                        onClick = {
                            feedback.click()
                            MeetingTimer.stopAll()
                            FloatingBubbleService.stop(context)
                        },
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "End timer")
                    }
                }
                if (state.isCountdown) {
                    LinearWavyProgressIndicator(
                        progress = { if (state.isOverrun) 1f else state.progress },
                        color = accent,
                        trackColor = c.surfaceContainerHighest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                    )
                }
            }
        }
    }
}
