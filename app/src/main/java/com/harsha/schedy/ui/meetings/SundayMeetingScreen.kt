@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.schedy.ui.meetings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.harsha.schedy.data.MeetingRepository
import com.harsha.schedy.ui.components.ExpressiveBackButton
import com.harsha.schedy.ui.components.StudyTopBar
import com.harsha.schedy.ui.theme.AppTokens
import com.harsha.schedy.ui.theme.rememberAppFeedback
import com.harsha.schedy.ui.theme.revealOnEnter
import java.time.LocalDate

// ─────────────────────────────────────────────────────────────────────────────
// Sunday ("Weekend Program") page opened from the Meetings tab.
//
//   Public Talk        (amber header)     Chairman · Speaker / Theme (+ outline no. in Advanced)
//   Watchtower Study   (crimson header)   Reader · Roving Mic 1 / 2
//
// "Advanced" (top bar) = chairman mode: shows the outline number and the bottom timer bar for
// the 30-minute public talk, keeps the screen on, and asks before leaving.
// Names and talks are SAMPLE data (same as the Assignments list on the Meetings tab).
// ─────────────────────────────────────────────────────────────────────────────

private val SectionAmber = Color(0xFFC77A00)
private val SectionCrimson = Color(0xFFB3314A)

private const val TALK_LABEL = "Public Talk"
private const val TALK_MINUTES = 30

private data class SampleTalk(val number: String, val title: String)

private val SampleTalks = listOf(
    SampleTalk("No. 5", "Is There Real Hope for the Future?"),
    SampleTalk("No. 12", "Why Pray, and How?"),
    SampleTalk("No. 18", "Finding Peace in a Troubled World"),
    SampleTalk("No. 24", "Make Wise Use of Your Time"),
    SampleTalk("No. 31", "Build a Happy Family Life"),
)

private data class WeekendProgram(
    val chairman: String,
    val speaker: String,
    val talk: SampleTalk,
    val reader: String,
    val roving1: String,
    val roving2: String,
)

private fun weekendProgram(date: LocalDate) = WeekendProgram(
    chairman = pick(Brothers, date, 0),
    speaker = pick(Brothers, date, 4),
    talk = SampleTalks[Math.floorMod(Math.floorDiv(date.toEpochDay(), 7L).toInt(), SampleTalks.size)],
    reader = pick(Brothers, date, 5),
    roving1 = pick(Brothers, date, 6),
    roving2 = pick(Brothers, date, 7),
)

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
    val program = remember(date) { weekendProgram(date) }

    val timer by MeetingTimer.state.collectAsState()
    val advanced = timer.chairmanMode
    var showExitDialog by remember { mutableStateOf(false) }

    // Screen stays awake while timing; leaving the page always ends the session.
    DisposableEffect(advanced) {
        view.keepScreenOn = advanced
        onDispose { view.keepScreenOn = false }
    }
    DisposableEffect(Unit) { onDispose { MeetingTimer.stopAll() } }

    fun exit() {
        MeetingTimer.stopAll()
        onBack()
    }
    BackHandler(enabled = advanced) { showExitDialog = true }

    Scaffold(
        topBar = {
            StudyTopBar(
                title = "Weekend Program",
                subtitle = "${fullDate(date)} · ${formatTime(start % 1440)}",
                showBackupStatus = false,
                navigationIcon = { ExpressiveBackButton(onClick = { if (advanced) showExitDialog = true else exit() }) },
                actions = {
                    ModeChip(
                        label = "Advanced",
                        checked = advanced,
                        onClick = { feedback.select(); MeetingTimer.setChairmanMode(!advanced) },
                    )
                    Spacer(Modifier.width(8.dp))
                },
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = advanced,
                enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it } + fadeIn(),
                exit = slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { it } + fadeOut(),
            ) {
                TimerBar(
                    state = timer,
                    onPlayPause = {
                        feedback.click()
                        // First press starts the 30-minute public talk countdown.
                        if (!timer.active) MeetingTimer.start(TALK_LABEL, TALK_MINUTES) else MeetingTimer.playPause()
                    },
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
                // The list runs behind the curved timer bar, so only the top is inset here.
                .padding(top = padding.calculateTopPadding())
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppTokens.ScreenMargin)
                .padding(
                    top = 4.dp,
                    bottom = 40.dp + if (advanced) padding.calculateBottomPadding()
                    else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.revealOnEnter(index = 0, playOnceKey = "su-talk-head")) {
                WeekendHeader("Public Talk", SectionAmber, Icons.Outlined.Campaign)
            }
            Column(
                Modifier.revealOnEnter(index = 1, playOnceKey = "su-talk"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WeekendRow("Chairman", program.chairman, SectionAmber)
                PublicTalkCard(program, advanced)
            }

            Spacer(Modifier.height(8.dp))

            Box(Modifier.revealOnEnter(index = 2, playOnceKey = "su-wt-head")) {
                WeekendHeader("Watchtower Study", SectionCrimson, Icons.AutoMirrored.Outlined.MenuBook)
            }
            Box(Modifier.revealOnEnter(index = 3, playOnceKey = "su-wt")) {
                WatchtowerCard(program)
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            icon = { Icon(Icons.AutoMirrored.Outlined.ExitToApp, contentDescription = null) },
            title = { Text("Exit meeting screen?", textAlign = TextAlign.Center) },
            text = {
                Text(
                    "Advanced mode is on. The meeting timer will stop. Are you sure you want to exit?",
                    textAlign = TextAlign.Center,
                )
            },
            confirmButton = {
                Button(
                    onClick = { showExitDialog = false; exit() },
                    colors = ButtonDefaults.buttonColors(containerColor = c.error, contentColor = c.onError),
                ) { Text("Yes, exit") }
            },
            dismissButton = { TextButton(onClick = { showExitDialog = false }) { Text("Stay") } },
        )
    }
}

// ───────────────────────────── Components ─────────────────────────────

/** Solid colour section bar: white icon + title, centred. */
@Composable
private fun WeekendHeader(title: String, color: Color, icon: ImageVector) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = color,
        contentColor = Color.White,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, letterSpacing = (-0.2).sp)
        }
    }
}

/** Card shell: rounded surface with a thin outline and a short accent bar on the leading edge. */
@Composable
private fun AccentCard(accent: Color, barHeight: Int, content: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = c.surfaceContainerLow,
        border = BorderStroke(1.dp, c.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box {
            content()
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .width(3.5.dp)
                    .height(barHeight.dp)
                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(accent),
            )
        }
    }
}

@Composable
private fun Label(text: String, color: Color) {
    Text(text, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color, letterSpacing = 0.5.sp)
}

/** Single "label / name" line (Chairman). */
@Composable
private fun WeekendRow(label: String, name: String, accent: Color) {
    val c = MaterialTheme.colorScheme
    AccentCard(accent, barHeight = 28) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
            Label(label, accent)
            Spacer(Modifier.height(2.dp))
            Text(name.ifBlank { "—" }, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.onSurface)
        }
    }
}

@Composable
private fun PublicTalkCard(p: WeekendProgram, advanced: Boolean) {
    val c = MaterialTheme.colorScheme
    AccentCard(SectionAmber, barHeight = 40) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Label("Speaker", SectionAmber)
            Text(p.speaker.ifBlank { "—" }, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = c.onSurface)

            Spacer(Modifier.height(12.dp))
            Label("Theme", c.onSurfaceVariant)
            Text(p.talk.title.ifBlank { "—" }, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = c.onSurfaceVariant)

            // Outline number is Advanced-only, like the original screen.
            if (advanced && p.talk.number.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = c.outlineVariant)
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Label("Outline Number", c.onSurfaceVariant)
                        Text(p.talk.number, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.onSurface)
                    }
                    // Link to the outline: shown once talks carry a real link (sample data has none).
                    val link: String? = null
                    if (link != null) {
                        OutlinedButton(
                            onClick = { },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(36.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Outline", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WatchtowerCard(p: WeekendProgram) {
    val c = MaterialTheme.colorScheme
    AccentCard(SectionCrimson, barHeight = 40) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Label("Reader", SectionCrimson)
            Text(p.reader.ifBlank { "—" }, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.onSurface)

            if (p.roving1.isNotBlank() || p.roving2.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = c.outlineVariant)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f)) {
                        Label("Roving Mic 1", c.onSurfaceVariant)
                        Text(p.roving1.ifBlank { "—" }, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.onSurfaceVariant)
                    }
                    Column(Modifier.weight(1f)) {
                        Label("Roving Mic 2", c.onSurfaceVariant)
                        Text(p.roving2.ifBlank { "—" }, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
