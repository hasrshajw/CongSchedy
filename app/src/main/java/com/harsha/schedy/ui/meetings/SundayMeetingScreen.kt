@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.schedy.ui.meetings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.outlined.Person
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.harsha.schedy.data.MeetingRepository
import com.harsha.schedy.services.FloatingBubbleService
import com.harsha.schedy.ui.components.ExpressiveBackButton
import com.harsha.schedy.ui.components.StudyTopBar
import com.harsha.schedy.ui.theme.AppTokens
import com.harsha.schedy.ui.theme.rememberAppFeedback
import com.harsha.schedy.ui.theme.revealOnEnter
import java.time.LocalDate
import com.harsha.schedy.data.SundaySyncRepository
import com.harsha.schedy.data.SyncedItem
import com.harsha.schedy.data.obj
import com.harsha.schedy.data.str
import org.json.JSONObject

// ─────────────────────────────────────────────────────────────────────────────
// Sunday meeting page, in the same printed-workbook style as the Midweek page
// (MidweekMeetingScreen.kt): date + time, chairman line, then the Public Talk and Watchtower Study sections
// (title + divider, no icon tiles, no cards, no songs), per-part "▶ 30m" buttons in Timer mode
// (which also hides the "(N ని.)" durations) and the bottom TimerBar.
//
//   డిసెంబరు 13 · 10:00 AM
//   ───────────────
//   Chairman: name
//   Public Talk
//   ───────────────
//   Talk (30 ని.)                       [▶ 30m]
//   Watchtower Study
//   ───────────────
//   Study (60 ని.): reader + roving     [▶ 60m]
//
// Content comes only from the published Sunday meetings downloaded from Firestore (SundaySyncRepository);
// nothing for the week → "No data found". Pull down to refresh.
// ─────────────────────────────────────────────────────────────────────────────

private val SectionTeal = Color(0xFF3C7F8B)     // బహిరంగ ప్రసంగం
private val SectionCrimson = Color(0xFF942926)  // కావలికోట అధ్యయనం

private data class SundayProgram(
    val opening: List<MwPart>,
    val sections: List<MwSection>,
)

/** Builds the page from one downloaded Sunday meeting document (fields: see docs/MIDWEEK_SYNC.md, "Sunday"). */
private fun buildSunday(item: SyncedItem): SundayProgram {
    val d = try { JSONObject(item.json) } catch (_: Exception) { JSONObject() }
    val talk = d.obj("talk")
    val study = d.obj("study")
    val speaker = listOf(talk.str("speaker"), talk.str("congregation")).filter { it.isNotEmpty() }.joinToString(" · ")

    // No part numbers → no dropdown: everything is shown on the line itself.
    return SundayProgram(
        opening = listOf(MwPart("చైర్మన్", assignee = d.str("chairman"))),
        sections = listOf(
            MwSection(
                "బహిరంగ ప్రసంగం", SectionTeal, Icons.Outlined.Campaign,
                listOf(MwPart(talk.str("title"), 30, speaker)),
                workbook = true,
            ),
            MwSection(
                "కావలికోట అధ్యయనం", SectionCrimson, Icons.AutoMirrored.Outlined.MenuBook,
                listOf(
                    // No conductor: just the reader and the roving mics.
                    MwPart(
                        "కావలికోట అధ్యయనం", 60,
                        labeledLines(
                            "చదివేవారు" to study.str("reader"),
                            "రోవింగ్" to listOf(study.str("roving1"), study.str("roving2")).filter { it.isNotEmpty() }.joinToString(" / "),
                        ),
                    ),
                ),
                workbook = true,
            ),
        ),
    )
}

/** Opened from the Sunday meeting row on the Meetings tab: public talk + Watchtower Study for [date]. */
@Composable
fun SundayMeetingScreen(date: LocalDate = LocalDate.now(), onBack: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val c = MaterialTheme.colorScheme
    val feedback = rememberAppFeedback()
    remember(context) { MeetingRepository.init(context); true }
    LaunchedEffect(Unit) { MeetingTimer.attach(context) }   // lets the timer vibrate at zero

    val start = MeetingRepository.prefs.sundayMinutes
    // Only what was downloaded from Firestore (published Sunday meetings). Null = nothing for this week.
    val schedules = SundaySyncRepository.schedules
    val program = remember(date, schedules) { SundaySyncRepository.findIn(schedules, date)?.let(::buildSunday) }

    // ── Chairman mode + timer (shared with the floating bubble) ──
    val timer by MeetingTimer.state.collectAsState()
    val chairman = timer.chairmanMode

    var canOverlay by remember { mutableStateOf(FloatingBubbleService.canShow(context)) }
    var bubbleOn by rememberSaveable { mutableStateOf(false) }
    var bubbleRequested by rememberSaveable { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<MwPart?>(null) } // part waiting on the "timer running" dialog

    // Back from the "Display over other apps" settings page: turn the bubble on if it was just granted.
    LifecycleResumeEffect(Unit) {
        canOverlay = FloatingBubbleService.canShow(context)
        if (bubbleRequested && canOverlay) {
            bubbleOn = true
            bubbleRequested = false
        }
        onPauseOrDispose { }
    }
    // Chairman mode pins the bubble on (when allowed); turning it off closes the bubble.
    LaunchedEffect(chairman, canOverlay) {
        if (chairman && canOverlay) bubbleOn = true
        if (!chairman) bubbleOn = false
    }
    LaunchedEffect(bubbleOn) {
        if (bubbleOn) FloatingBubbleService.start(context) else FloatingBubbleService.stop(context)
    }
    // Screen stays awake while chairing.
    DisposableEffect(chairman) {
        view.keepScreenOn = chairman
        onDispose { view.keepScreenOn = false }
    }
    // Leaving the page always ends the meeting session.
    DisposableEffect(Unit) {
        onDispose {
            MeetingTimer.stopAll()
            FloatingBubbleService.stop(context)
        }
    }

    fun exit() {
        MeetingTimer.stopAll()
        FloatingBubbleService.stop(context)
        onBack()
    }
    fun requestExit() {
        if (chairman) showExitDialog = true else exit()
    }
    BackHandler(enabled = chairman) { showExitDialog = true }

    fun timerLabel(part: MwPart) = part.number?.let { "$it. ${part.title}" } ?: part.title
    fun onTimePart(part: MwPart) {
        val mins = part.minutes ?: return
        feedback.click()
        if (timer.running && timer.isCountdown && timer.label != timerLabel(part)) pending = part
        else MeetingTimer.start(timerLabel(part), mins)
    }
    val timing = if (chairman) Timing(activeLabel = timer.label, label = ::timerLabel, onTime = ::onTimePart) else null
    val actions = MwActions(
        openLink = { url ->
            feedback.click()
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) { }
        },
        openNotes = {
            feedback.click()
            Toast.makeText(context, "Meeting notes are coming soon", Toast.LENGTH_SHORT).show()
        },
        hasNote = { false },
    )

    Scaffold(
        topBar = {
            StudyTopBar(
                title = "Sunday",
                showBackupStatus = false,
                navigationIcon = { ExpressiveBackButton(onClick = { requestExit() }) },
                actions = {
                    ModeChip(
                        label = "Bubble",
                        checked = bubbleOn,
                        locked = chairman && bubbleOn,
                        onClick = {
                            feedback.select()
                            when {
                                chairman && bubbleOn -> Unit // pinned while chairing
                                !canOverlay -> {
                                    bubbleRequested = true
                                    context.startActivity(
                                        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")),
                                    )
                                }
                                else -> bubbleOn = !bubbleOn
                            }
                        },
                    )
                    Spacer(Modifier.width(8.dp))
                    ModeChip(
                        label = "Timer",
                        checked = chairman,
                        onClick = {
                            feedback.select()
                            MeetingTimer.setChairmanMode(!chairman)
                        },
                    )
                    Spacer(Modifier.width(8.dp))
                },
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = chairman,
                enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it } + fadeIn(),
                exit = slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { it } + fadeOut(),
            ) {
                TimerBar(
                    state = timer,
                    onPlayPause = { feedback.click(); MeetingTimer.playPause() },
                    onReset = { feedback.click(); MeetingTimer.reset() },
                )
            }
        },
        containerColor = c.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        SyncedBox(SundaySyncRepository, hasData = program != null, topPadding = padding.calculateTopPadding()) {
            if (program != null) {
            Column(
                Modifier
                    .fillMaxSize()
                    // The list runs BEHIND the curved timer bar, so the bar's rounded top corners show the list.
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppTokens.ScreenMargin)
                    // The bar's height is added here so the last part can still scroll fully above it.
                    .padding(
                        top = 4.dp,
                        bottom = 40.dp + if (chairman) padding.calculateBottomPadding()
                        else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                    ),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                // Date and time, then the chairman, then the two sections (no icon tiles, no songs).
                Box(Modifier.revealOnEnter(index = 0, playOnceKey = "su5-head")) {
                    SundayHeader(date, formatTime(start % 1440), program.opening[0])
                }

                program.sections.forEachIndexed { i, section ->
                    Section(section, revealIndex = i + 2, timing = timing, actions = actions, keyPrefix = "su5", showIcon = false)
                }
            }

            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            icon = { Icon(Icons.AutoMirrored.Outlined.ExitToApp, contentDescription = null) },
            title = { Text("Exit meeting?", textAlign = TextAlign.Center) },
            text = {
                Text(
                    "Timer mode is on. The timer will stop and the floating bubble will close.",
                    textAlign = TextAlign.Center,
                )
            },
            confirmButton = {
                Button(
                    onClick = { showExitDialog = false; exit() },
                    colors = ButtonDefaults.buttonColors(containerColor = c.error, contentColor = c.onError),
                ) { Text("Exit") }
            },
            dismissButton = { TextButton(onClick = { showExitDialog = false }) { Text("Stay") } },
        )
    }

    pending?.let { next ->
        AlertDialog(
            onDismissRequest = { pending = null },
            icon = { Icon(Icons.Outlined.Timer, contentDescription = null) },
            title = { Text("Timer running", textAlign = TextAlign.Center) },
            text = {
                Text(
                    "“${timer.label}” is still running. Start a new timer for “${timerLabel(next)}”?",
                    textAlign = TextAlign.Center,
                )
            },
            confirmButton = {
                Button(onClick = {
                    pending = null
                    MeetingTimer.start(timerLabel(next), next.minutes)
                }) { Text("Start new") }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Keep current") } },
        )
    }
}

/** Top of the page, same look as the Midweek header: big date + time, a rule, then the chairman. */
@Composable
private fun SundayHeader(date: LocalDate, time: String, chairman: MwPart) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        Text(
            "${TeluguMonths[date.monthValue - 1]} ${date.dayOfMonth} · $time",
            style = MaterialTheme.typography.headlineMediumEmphasized,
            fontWeight = FontWeight.Bold,
            color = c.onSurface,
        )
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(thickness = 2.dp, color = c.outlineVariant)
        Spacer(Modifier.height(12.dp))
        chairman.assignee.takeIf { it.isNotBlank() }?.let {
            LabeledName(chairman.title, it, c.onSurfaceVariant, Icons.Outlined.Person)
        }
    }
}
