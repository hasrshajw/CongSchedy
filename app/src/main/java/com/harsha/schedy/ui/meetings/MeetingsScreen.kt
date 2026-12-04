@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.schedy.ui.meetings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.harsha.schedy.data.Meeting
import com.harsha.schedy.data.MeetingRepository
import com.harsha.schedy.ui.components.AppEmptyState
import com.harsha.schedy.ui.components.ExpressiveGroupedList
import com.harsha.schedy.ui.components.ExpressiveListRow
import com.harsha.schedy.ui.components.ExpressiveSectionHeader
import com.harsha.schedy.ui.components.StudyTopBar
import com.harsha.schedy.ui.theme.AppTokens
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Calendar
import java.util.Locale

/**
 * Meetings tab: the weekly meeting schedule at a glance.
 * [onSetupClick] opens the existing Meeting setup page, [onOpenNotesClick] jumps to the Notes tab.
 */
@Composable
fun MeetingsScreen(
    onSetupClick: () -> Unit = {},
    onOpenNotesClick: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val prefs = MeetingRepository.prefs

    Scaffold(
        topBar = { StudyTopBar(title = "Meetings") },
        containerColor = colors.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        if (!prefs.isConfigured) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = AppTokens.ScreenMargin),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                AppEmptyState(
                    title = "No meetings yet",
                    supporting = "Set your weekly meeting days and times to get reminders and a quick note for each meeting.",
                    icon = Icons.Default.Groups,
                )
                Spacer(Modifier.height(24.dp))
                Button(onClick = onSetupClick) { Text("Set up meetings") }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppTokens.ScreenMargin)
                    .padding(top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ExpressiveSectionHeader("This week")
                ExpressiveGroupedList(items = prefs.meetings, modifier = Modifier.fillMaxWidth()) { meeting, pos ->
                    ExpressiveListRow(
                        pos = pos,
                        leadingIcon = Icons.Default.Event,
                        title = meeting.slot.label,
                        subtitle = meeting.whenLabel(),
                        onClick = onSetupClick,
                        showChevron = true,
                    )
                }

                Spacer(Modifier.height(4.dp))
                ExpressiveSectionHeader("Manage")
                ExpressiveGroupedList(
                    items = listOf(0, 1),
                    modifier = Modifier.fillMaxWidth(),
                ) { item, pos ->
                    if (item == 0) {
                        ExpressiveListRow(
                            pos = pos,
                            leadingIcon = Icons.Default.Tune,
                            title = "Edit schedule",
                            subtitle = "Days, times and reminders",
                            onClick = onSetupClick,
                            showChevron = true,
                        )
                    } else {
                        ExpressiveListRow(
                            pos = pos,
                            leadingIcon = Icons.AutoMirrored.Filled.Notes,
                            title = "Meeting notes",
                            subtitle = "Open the \"${prefs.folder}\" folder in Notes",
                            onClick = onOpenNotesClick,
                            showChevron = true,
                        )
                    }
                }
            }
        }
    }
}

/** "Wednesday · 7:00 PM" for a scheduled meeting. */
private fun Meeting.whenLabel(): String {
    // java.util.Calendar: SUNDAY = 1 ... SATURDAY = 7; java.time: MONDAY = 1 ... SUNDAY = 7.
    val dow = if (dayOfWeek == Calendar.SUNDAY) DayOfWeek.SUNDAY else DayOfWeek.of(dayOfWeek - 1)
    val day = dow.getDisplayName(TextStyle.FULL, Locale.getDefault())
    val time = LocalTime.of(minutes / 60, minutes % 60)
        .format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
    return "$day · $time"
}
