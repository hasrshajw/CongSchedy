@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)

package com.harsha.myapplication.ui.meetings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.harsha.myapplication.data.MeetingPrefs
import com.harsha.myapplication.data.MeetingRepository
import com.harsha.myapplication.data.MeetingSlot
import com.harsha.myapplication.data.timeFormat
import com.harsha.myapplication.ui.people.DatePickerSheet
import com.harsha.myapplication.ui.people.SharedPickerCard
import com.harsha.myapplication.ui.theme.rememberAppFeedback
import java.text.DateFormatSymbols
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Calendar
import java.util.Locale

/**
 * The two meeting timings as small cards. Tapping one opens [MeetingTimingSheet] to set the date and
 * time. Used in Settings > Customize App and on the Meetings screen.
 */
@Composable
fun MeetingTimingCards(modifier: Modifier = Modifier) {
    val prefs = MeetingRepository.prefs
    val feedback = rememberAppFeedback()
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }   // MeetingSlot.id

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MeetingSlot.values().forEach { slot ->
            TimingCard(
                slot = slot,
                summary = summaryFor(prefs, slot),
                configured = prefs.meetingFor(slot) != null,
                onClick = { feedback.click(); editing = slot.id },
            )
        }
    }

    MeetingSlot.values().firstOrNull { it.id == editing }?.let { slot ->
        MeetingTimingSheet(slot = slot, onDismiss = { editing = null })
    }
}

// ───────────────────────────── Small card ─────────────────────────────

@Composable
private fun TimingCard(slot: MeetingSlot, summary: String, configured: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SlotIcon(slot, size = 38)
            Column(Modifier.weight(1f)) {
                Text(
                    slot.label,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (configured) colors.primary else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Customize ${slot.label}",
                tint = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SlotIcon(slot: MeetingSlot, size: Int) {
    val colors = MaterialTheme.colorScheme
    val icon: ImageVector = if (slot == MeetingSlot.Sunday) Icons.Outlined.WbSunny else Icons.Outlined.Groups
    Surface(shape = MaterialShapes.Cookie6Sided.toShape(), color = colors.secondaryContainer, modifier = Modifier.size(size.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = colors.onSecondaryContainer, modifier = Modifier.size((size * 0.52f).dp))
        }
    }
}

// ───────────────────────────── Customization sheet ─────────────────────────────

/**
 * Date + time customization. Same pickers as the visit date/time in the person editor
 * ([PickerCard] → date picker dialog / time picker dialog).
 * A weekly meeting only needs the weekday, so the picked date is turned into "every <weekday>".
 */
@Composable
private fun MeetingTimingSheet(slot: MeetingSlot, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val feedback = rememberAppFeedback()
    val prefs = MeetingRepository.prefs
    val isSunday = slot == MeetingSlot.Sunday
    val configured = prefs.meetingFor(slot) != null

    var day by rememberSaveable(slot.id) {
        mutableIntStateOf(if (isSunday) Calendar.SUNDAY else prefs.midweekDay)
    }
    var minutes by rememberSaveable(slot.id) {
        mutableIntStateOf(if (isSunday) prefs.sundayMinutes else prefs.midweekMinutes)
    }
    var showDate by rememberSaveable { mutableStateOf(false) }
    var showTime by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceContainerLow,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SlotIcon(slot, size = 44)
                Column(Modifier.weight(1f)) {
                    Text(slot.label, style = MaterialTheme.typography.titleMediumEmphasized, color = colors.onSurface)
                    Text("Set the date and time", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!isSunday) {
                    SharedPickerCard(Icons.Default.CalendarToday, dayName(day), { showDate = true }, Modifier.weight(1f))
                }
                SharedPickerCard(Icons.Default.Schedule, formatTime(minutes), { showTime = true }, Modifier.weight(1f))
            }

            Text(
                "Repeats every ${dayName(day)}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            ReminderPreview(minutes)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (configured) {
                    TextButton(
                        onClick = {
                            feedback.click()
                            MeetingRepository.update {
                                if (isSunday) it.copy(sundayEnabled = false) else it.copy(midweekEnabled = false)
                            }
                            onDismiss()
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) { Text("Remove") }
                }
                Button(
                    onClick = {
                        feedback.confirm()
                        MeetingRepository.update {
                            if (isSunday) it.copy(sundayEnabled = true, sundayMinutes = minutes)
                            else it.copy(midweekEnabled = true, midweekDay = day, midweekMinutes = minutes)
                        }
                        onDismiss()
                    },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(if (configured) "Save" else "Add meeting", modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }

    if (showDate) {
        DatePickerSheet(
            initial = nextDateFor(day).toString(),
            selectableDates = NotSunday,
            onConfirm = { picked ->
                runCatching { LocalDate.parse(picked) }.getOrNull()?.let { day = toCalendarDay(it.dayOfWeek) }
                showDate = false
            },
            onDismiss = { showDate = false },
        )
    }
    if (showTime) {
        com.harsha.myapplication.ui.people.SharedTimePickerSheet(
            initial = formatTime(minutes),
            onConfirm = { picked ->
                minutes = parseMinutes(picked, fallback = minutes)
                showTime = false
            },
            onDismiss = { showTime = false },
        )
    }
}

// ───────────────────────────── Helpers ─────────────────────────────

/** The midweek meeting can be any day except Sunday (Sunday has its own card). */
private val NotSunday = object : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean =
        Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).dayOfWeek != DayOfWeek.SUNDAY
}

private fun summaryFor(prefs: MeetingPrefs, slot: MeetingSlot): String {
    val m = prefs.meetingFor(slot) ?: return "Not set · tap to add"
    return "${dayName(m.dayOfWeek)} · ${formatTime(m.minutes)}"
}

private fun dayName(calendarDay: Int): String =
    DateFormatSymbols.getInstance(Locale.getDefault()).weekdays.getOrNull(calendarDay).orEmpty()

private fun toCalendarDay(d: DayOfWeek): Int = (d.value % 7) + 1   // Mon=2 … Sat=7, Sun=1

/** The next calendar date (today included) that falls on [calendarDay], used to open the date picker on it. */
private fun nextDateFor(calendarDay: Int): LocalDate {
    var date = LocalDate.now()
    repeat(7) { if (toCalendarDay(date.dayOfWeek) == calendarDay) return date else date = date.plusDays(1) }
    return LocalDate.now()
}

private fun parseMinutes(text: String, fallback: Int): Int = runCatching {
    val cal = Calendar.getInstance().apply { time = timeFormat().parse(text)!! }
    cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
}.getOrDefault(fallback)
