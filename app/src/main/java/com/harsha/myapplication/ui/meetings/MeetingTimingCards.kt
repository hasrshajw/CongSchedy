@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)

package com.harsha.myapplication.ui.meetings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.harsha.myapplication.ui.theme.Motion
import com.harsha.myapplication.ui.theme.pressScale
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import com.harsha.myapplication.ui.people.SharedPickerCard
import com.harsha.myapplication.ui.theme.rememberAppFeedback
import java.text.DateFormatSymbols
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

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        val slots = MeetingSlot.values()
        slots.forEachIndexed { index, slot ->
            TimingCard(
                slot = slot,
                index = index,
                count = slots.size,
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

/** Same look as the Instagram / Telegram rows in About: grouped rows whose joined corners open while pressed. */
@Composable
private fun TimingCard(slot: MeetingSlot, index: Int, count: Int, summary: String, configured: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val inner by animateDpAsState(if (pressed) 20.dp else 4.dp, Motion.spatialFastDp, label = "groupInner")
    val outer = 28.dp
    val top = if (index == 0) outer else inner.coerceAtLeast(0.dp)
    val bottom = if (index == count - 1) outer else inner.coerceAtLeast(0.dp)
    val icon: ImageVector = if (slot == MeetingSlot.Sunday) Icons.Outlined.WbSunny else Icons.Outlined.Groups

    Surface(
        onClick = onClick,
        interactionSource = source,
        shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom),
        color = colors.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(source, pressedScale = 0.97f),
    ) {
        ListItem(
            headlineContent = {
                Text(slot.label, style = typography.titleMediumEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            supportingContent = {
                Text(
                    summary,
                    style = typography.bodyMedium,
                    color = if (configured) colors.primary else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingContent = {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(MaterialShapes.Cookie9Sided.toShape())
                        .background(colors.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = colors.onSecondaryContainer, modifier = Modifier.size(22.dp))
                }
            },
            trailingContent = {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Customize ${slot.label}",
                    tint = colors.onSurfaceVariant,
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            modifier = Modifier.fillMaxWidth(),
        )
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
                    Text("Set the day and time", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }

            if (!isSunday) {
                Text("Day", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MidweekDays.forEach { d ->
                        DayChip(shortDayName(d), selected = day == d, modifier = Modifier.weight(1f)) {
                            feedback.select()
                            day = d
                        }
                    }
                }
            }
            SharedPickerCard(Icons.Default.Schedule, formatTime(minutes), { showTime = true }, Modifier.fillMaxWidth())

            Text(
                "Repeats every ${dayName(day)}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            ReminderPreview(minutes)

            val height = ButtonDefaults.MediumContainerHeight
            Button(
                onClick = {
                    feedback.confirm()
                    MeetingRepository.update {
                        if (isSunday) it.copy(sundayEnabled = true, sundayMinutes = minutes)
                        else it.copy(midweekEnabled = true, midweekDay = day, midweekMinutes = minutes)
                    }
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = height),
                shapes = ButtonDefaults.shapes(),
                contentPadding = ButtonDefaults.contentPaddingFor(height),
            ) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.iconSizeFor(height)),
                )
                Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(height)))
                Text(if (configured) "Save meeting" else "Add meeting", style = ButtonDefaults.textStyleFor(height), maxLines = 1)
            }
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
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) { Text("Remove meeting") }
            }
        }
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

/** Midweek meeting can be any day except Sunday (Sunday has its own card). */
private val MidweekDays = listOf(
    Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY,
)

@Composable
private fun DayChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.primary else colors.surfaceContainerHighest,
        contentColor = if (selected) colors.onPrimary else colors.onSurfaceVariant,
        interactionSource = interaction,
        modifier = modifier.pressScale(interaction, pressedScale = 0.96f),
    ) {
        Box(Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLargeEmphasized, maxLines = 1)
        }
    }
}

private fun shortDayName(calendarDay: Int): String =
    DateFormatSymbols.getInstance(Locale.getDefault()).shortWeekdays.getOrNull(calendarDay).orEmpty()

private fun summaryFor(prefs: MeetingPrefs, slot: MeetingSlot): String {
    val m = prefs.meetingFor(slot) ?: return "Not set · tap to add"
    return "${dayName(m.dayOfWeek)} · ${formatTime(m.minutes)}"
}

private fun dayName(calendarDay: Int): String =
    DateFormatSymbols.getInstance(Locale.getDefault()).weekdays.getOrNull(calendarDay).orEmpty()

private fun parseMinutes(text: String, fallback: Int): Int = runCatching {
    val cal = Calendar.getInstance().apply { time = timeFormat().parse(text)!! }
    cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
}.getOrDefault(fallback)
