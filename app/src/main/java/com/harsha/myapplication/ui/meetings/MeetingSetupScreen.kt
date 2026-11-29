@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class,
)

package com.harsha.myapplication.ui.meetings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.harsha.myapplication.data.FolderRepository
import com.harsha.myapplication.data.MeetingRepository
import com.harsha.myapplication.notifications.MeetingLogic
import com.harsha.myapplication.ui.components.StudyBarIconButton
import com.harsha.myapplication.ui.components.StudyTopBar
import com.harsha.myapplication.ui.theme.rememberAppFeedback
import com.harsha.myapplication.ui.theme.revealOnEnter
import java.util.Calendar
import java.util.Locale

private val ScreenMargin = 16.dp
private val CardRadius = 28.dp

/** Midweek meeting can be any day except Sunday (Sunday has its own card). */
private val MidweekDays = listOf(
    Calendar.MONDAY to "Mon",
    Calendar.TUESDAY to "Tue",
    Calendar.WEDNESDAY to "Wed",
    Calendar.THURSDAY to "Thu",
    Calendar.FRIDAY to "Fri",
    Calendar.SATURDAY to "Sat",
)

/**
 * Meeting setup: add the midweek day + time and the Sunday time, pick the notes folder.
 * Every change is saved straight away and re-registers the alarms (30 min before, 5 min after the start).
 */
@Composable
fun MeetingSetupScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    remember(context) { MeetingRepository.init(context); FolderRepository.init(context); true }
    val prefs = MeetingRepository.prefs
    val colors = MaterialTheme.colorScheme
    val feedback = rememberAppFeedback()

    var timeTarget by rememberSaveable { mutableStateOf<String?>(null) }   // "midweek" | "sunday"

    Scaffold(
        topBar = {
            StudyTopBar(
                title = "Meetings",
                navigationIcon = {
                    StudyBarIconButton(
                        onClick = onBack,
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                    )
                },
            )
        },
        containerColor = colors.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenMargin)
                .padding(top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(Modifier.revealOnEnter(index = 0, playOnceKey = "meet-hero")) { HeroCard() }

            // ── Midweek ──
            Box(Modifier.revealOnEnter(index = 1, playOnceKey = "meet-mid")) {
                MeetingCard(
                    icon = Icons.Outlined.Groups,
                    title = "Midweek meeting",
                    enabled = prefs.midweekEnabled,
                    addLabel = "Add midweek day & time",
                    onAdd = {
                        feedback.click()
                        MeetingRepository.update { it.copy(midweekEnabled = true) }
                    },
                    onRemove = {
                        feedback.click()
                        MeetingRepository.update { it.copy(midweekEnabled = false) }
                    },
                ) {
                    Text("Day", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MidweekDays.forEach { (day, label) ->
                            Pill(label, selected = prefs.midweekDay == day) {
                                feedback.select()
                                MeetingRepository.update { it.copy(midweekDay = day) }
                            }
                        }
                    }
                    TimeButton(prefs.midweekMinutes) { feedback.click(); timeTarget = "midweek" }
                    ReminderPreview(prefs.midweekMinutes)
                }
            }

            // ── Sunday ──
            Box(Modifier.revealOnEnter(index = 2, playOnceKey = "meet-sun")) {
                MeetingCard(
                    icon = Icons.Outlined.WbSunny,
                    title = "Sunday meeting",
                    enabled = prefs.sundayEnabled,
                    addLabel = "Add Sunday time",
                    onAdd = {
                        feedback.click()
                        MeetingRepository.update { it.copy(sundayEnabled = true) }
                    },
                    onRemove = {
                        feedback.click()
                        MeetingRepository.update { it.copy(sundayEnabled = false) }
                    },
                ) {
                    TimeButton(prefs.sundayMinutes) { feedback.click(); timeTarget = "sunday" }
                    ReminderPreview(prefs.sundayMinutes)
                }
            }

            // ── Notes folder ──
            Box(Modifier.revealOnEnter(index = 3, playOnceKey = "meet-folder")) {
                FolderCard(
                    selected = prefs.folder,
                    onSelect = {
                        feedback.select()
                        MeetingRepository.update { p -> p.copy(folder = it) }
                    },
                )
            }
        }
    }

    timeTarget?.let { target ->
        val initial = if (target == "midweek") prefs.midweekMinutes else prefs.sundayMinutes
        TimeDialog(
            title = if (target == "midweek") "Midweek meeting time" else "Sunday meeting time",
            initialMinutes = initial,
            onDismiss = { timeTarget = null },
            onConfirm = { minutes ->
                MeetingRepository.update {
                    if (target == "midweek") it.copy(midweekMinutes = minutes) else it.copy(sundayMinutes = minutes)
                }
                timeTarget = null
            },
        )
    }
}

// ───────────────────────────── Cards ─────────────────────────────

@Composable
private fun HeroCard() {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(CardRadius),
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CookieIcon(Icons.Outlined.NotificationsActive, colors.primary, colors.onPrimary, size = 56)
            Text("Never miss a meeting", style = MaterialTheme.typography.headlineSmallEmphasized)
            Text(
                "Pick your meeting day and time. You'll get a reminder ${MeetingLogic.BEFORE_MINUTES} minutes before, " +
                    "and another ${MeetingLogic.AFTER_MINUTES} minutes after it starts. " +
                    "Both open your meeting notes right away.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onPrimaryContainer.copy(alpha = 0.85f),
            )
        }
    }
}

@Composable
private fun MeetingCard(
    icon: ImageVector,
    title: String,
    enabled: Boolean,
    addLabel: String,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(CardRadius),
        color = colors.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                CookieIcon(icon, colors.secondaryContainer, colors.onSecondaryContainer, size = 48)
                Text(
                    title,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (enabled) {
                    TextButton(onClick = onRemove, shapes = ButtonDefaults.shapes()) { Text("Remove") }
                }
            }
            if (enabled) content() else {
                FilledTonalButton(
                    onClick = onAdd,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(addLabel, style = MaterialTheme.typography.labelLargeEmphasized)
                }
            }
        }
    }
}

@Composable
private fun FolderCard(selected: String, onSelect: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val names = remember(FolderRepository.folders, selected) {
        (FolderRepository.folders.map { it.name } + selected + MeetingRepository.DEFAULT_FOLDER)
            .distinctBy { it.lowercase() }
    }
    Surface(
        shape = RoundedCornerShape(CardRadius),
        color = colors.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                CookieIcon(Icons.Outlined.FolderOpen, colors.tertiaryContainer, colors.onTertiaryContainer, size = 48)
                Column(Modifier.weight(1f)) {
                    Text("Meeting notes folder", style = MaterialTheme.typography.titleMediumEmphasized, color = colors.onSurface)
                    Text(
                        "Opens when you tap a meeting reminder or the meeting card on Home.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                names.forEach { name -> Pill(name, selected = name.equals(selected, ignoreCase = true)) { onSelect(name) } }
            }
        }
    }
}

// ───────────────────────────── Pieces ─────────────────────────────

@Composable
private fun CookieIcon(
    icon: ImageVector,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
    size: Int,
) {
    Surface(shape = MaterialShapes.Cookie6Sided.toShape(), color = container, modifier = Modifier.size(size.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size((size * 0.46f).dp))
        }
    }
}

@Composable
private fun Pill(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) colors.primary else colors.surfaceContainerHighest,
        contentColor = if (selected) colors.onPrimary else colors.onSurfaceVariant,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLargeEmphasized,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun TimeButton(minutes: Int, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Default.Schedule, contentDescription = null, tint = colors.primary)
            Column(Modifier.weight(1f)) {
                Text("Starts at", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                Text(formatTime(minutes), style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
            }
            Text("Change", style = MaterialTheme.typography.labelLargeEmphasized, color = colors.primary)
        }
    }
}

/** "Reminders: 5:30 PM and 6:05 PM" so the user sees exactly when they will be notified. */
@Composable
private fun ReminderPreview(startMinutes: Int) {
    val colors = MaterialTheme.colorScheme
    val before = Math.floorMod(startMinutes - MeetingLogic.BEFORE_MINUTES, 1440)
    val after = (startMinutes + MeetingLogic.AFTER_MINUTES) % 1440
    Surface(shape = RoundedCornerShape(16.dp), color = colors.secondaryContainer.copy(alpha = 0.5f)) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = colors.onSecondaryContainer, modifier = Modifier.size(20.dp))
            Text(
                "Reminders at ${formatTime(before)} and ${formatTime(after)}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun TimeDialog(title: String, initialMinutes: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val state = rememberTimePickerState(
        initialHour = initialMinutes / 60,
        initialMinute = initialMinutes % 60,
        is24Hour = false,
    )
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = MaterialTheme.shapes.extraLargeIncreased,
            color = colors.surfaceContainerHigh,
            tonalElevation = 6.dp,
        ) {
            Column(Modifier.padding(24.dp)) {
                Text(title, style = MaterialTheme.typography.titleMediumEmphasized, color = colors.onSurface)
                Spacer(Modifier.height(20.dp))
                TimePicker(state = state, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }, shapes = ButtonDefaults.shapes()) {
                        Text("OK", style = MaterialTheme.typography.labelLargeEmphasized)
                    }
                }
            }
        }
    }
}

internal fun formatTime(minuteOfDay: Int): String {
    val h24 = (minuteOfDay / 60) % 24
    val m = minuteOfDay % 60
    val h12 = if (h24 % 12 == 0) 12 else h24 % 12
    return String.format(Locale.getDefault(), "%d:%02d %s", h12, m, if (h24 < 12) "AM" else "PM")
}
