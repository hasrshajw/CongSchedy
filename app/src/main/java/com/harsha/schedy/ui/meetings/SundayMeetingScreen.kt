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
import androidx.compose.ui.Alignment
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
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
import java.util.Locale

// ─────────────────────────────────────────────────────────────────────────────
// Sunday meeting page, in the same printed-workbook style as the Midweek page
// (MidweekMeetingScreen.kt): big date + blue talk title + rule + chairman, workbook sections
// (coloured icon tile + title, divider, no cards), a closing song, per-part "▶ 30m" buttons in
// Timer mode (which also hides the "(N ని.)" durations) and the bottom TimerBar.
//
//   డిసెంబరు 13 · 10:00 AM
//   Talk title                          ← blue
//   ───────────────
//   Chairman: name
//   [■] Public Talk
//   ───────────────
//   Talk (30 ని.)                       [▶ 30m]
//   [■] Watchtower Study
//   ───────────────
//   ♫ Song · Study (60 ని.): reader + roving
//   ───────────────
//   ♫ Song
//
// Names and talks are SAMPLE data until real schedules are wired in.
// ─────────────────────────────────────────────────────────────────────────────

private val SectionAmber = Color(0xFFC18626)    // బహిరంగ ప్రసంగం
private val SectionCrimson = Color(0xFF942926)  // కావలికోట అధ్యయనం

private data class SampleTalk(val number: Int, val title: String)

private val SampleTalks = listOf(
    SampleTalk(5, "భవిష్యత్తు గురించి నిజమైన నిరీక్షణ ఉందా?"),
    SampleTalk(12, "ఎందుకు ప్రార్థించాలి, ఎలా?"),
    SampleTalk(18, "కల్లోలంగా ఉన్న లోకంలో శాంతి"),
    SampleTalk(24, "మీ సమయాన్ని తెలివిగా ఉపయోగించండి"),
    SampleTalk(31, "సంతోషకరమైన కుటుంబ జీవితం నిర్మించుకోండి"),
)
private val Congregations = listOf("గాంధీ నగర్ సంఘం", "లేక్ వ్యూ సంఘం", "హిల్ సైడ్ సంఘం", "సెంట్రల్ సంఘం")

private data class SundayProgram(
    val headline: String,
    val opening: List<MwPart>,
    val sections: List<MwSection>,
    val closing: List<MwPart>,
)

private fun sundayProgram(date: LocalDate): SundayProgram {
    val weekNo = Math.floorDiv(date.toEpochDay(), 7L).toInt()
    val talk = SampleTalks[Math.floorMod(weekNo, SampleTalks.size)]
    fun song(salt: Int) = 1 + Math.floorMod(weekNo * 7 + salt * 37, 158)

    // No part numbers → no dropdown: everything is shown on the line itself.
    return SundayProgram(
        headline = talk.title,
        opening = listOf(
            MwPart("చైర్మన్", assignee = pick(Brothers, date, 0)),
        ),
        sections = listOf(
            MwSection(
                "బహిరంగ ప్రసంగం", SectionAmber, Icons.Outlined.Campaign,
                listOf(
                    MwPart(talk.title, 30, "${pick(Brothers, date, 4)} · ${pick(Congregations, date, 2)}"),
                ),
                workbook = true,
            ),
            MwSection(
                "కావలికోట అధ్యయనం", SectionCrimson, Icons.AutoMirrored.Outlined.MenuBook,
                listOf(
                    MwPart("పాట ${song(2)}", song = true),
                    // No conductor: just the reader and the two roving mics.
                    MwPart(
                        "కావలికోట అధ్యయనం", 60,
                        "చదివేవారు: ${pick(Brothers, date, 5)}\n" +
                            "రోవింగ్: ${pick(Brothers, date, 6)} / ${pick(Brothers, date, 7)}",
                    ),
                ),
                workbook = true,
            ),
        ),
        closing = listOf(
            MwPart("పాట ${song(3)}", song = true),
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
    val program = remember(date) { sundayProgram(date) }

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
        Column(
            Modifier
                .fillMaxSize()
                // Only the top is inset: the list runs BEHIND the curved timer bar, so the bar's
                // rounded top corners are transparent (they show the list, not a flat background).
                .padding(top = padding.calculateTopPadding())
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
            // Header, as at the top of each Midweek week.
            Box(Modifier.revealOnEnter(index = 0, playOnceKey = "su5-head")) {
                SundayHeader(date, formatTime(start % 1440), program.headline, program.opening[0])
            }

            program.sections.forEachIndexed { i, section ->
                Section(section, revealIndex = i + 2, timing = timing, actions = actions, keyPrefix = "su5")
            }
            Box(Modifier.revealOnEnter(index = 4, playOnceKey = "su5-4")) {
                SundayClosing(program.closing[0])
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

/** Top of the page, same look as the Midweek workbook header: big date, blue talk title, a rule, chairman. */
@Composable
private fun SundayHeader(date: LocalDate, time: String, headline: String, chairman: MwPart) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        Text(
            "${TeluguMonths[date.monthValue - 1]} ${date.dayOfMonth} · $time",
            style = MaterialTheme.typography.headlineMediumEmphasized,
            fontWeight = FontWeight.Bold,
            color = c.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            headline,
            style = MaterialTheme.typography.titleMediumEmphasized,
            fontWeight = FontWeight.Bold,
            color = workbookBlue(),
        )
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(thickness = 2.dp, color = c.outlineVariant)
        Spacer(Modifier.height(12.dp))
        chairman.assignee.takeIf { it.isNotBlank() }?.let {
            LabeledName(chairman.title, it, c.onSurfaceVariant, Icons.Outlined.Person)
        }
    }
}

/** Closing song, same look as the Midweek workbook closing: a rule, then the music note and song. */
@Composable
private fun SundayClosing(song: MwPart) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        HorizontalDivider(thickness = 2.dp, color = c.outlineVariant)
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = c.onSurfaceVariant, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Text(song.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = workbookBlue())
        }
    }
}
