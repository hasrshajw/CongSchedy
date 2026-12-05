@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.schedy.ui.meetings

import androidx.compose.animation.AnimatedContent
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.VolunteerActivism
import com.harsha.schedy.ui.components.AppEmptyState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.draw.alpha
import androidx.compose.material.icons.outlined.EventBusy
import com.harsha.schedy.ui.theme.pressScale
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.ui.graphics.Color
import com.harsha.schedy.ui.components.ExpressiveIconWell
import androidx.compose.animation.animateContentSize
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import java.time.temporal.ChronoUnit
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.harsha.schedy.ui.components.ExpressiveGroupedList
import com.harsha.schedy.ui.components.ExpressiveListRow
import com.harsha.schedy.ui.components.ExpressiveSectionHeader
import com.harsha.schedy.ui.components.StudyTopBar
import com.harsha.schedy.ui.theme.AppTokens
import com.harsha.schedy.ui.theme.rememberAppFeedback
import com.harsha.schedy.ui.theme.revealOnEnter
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private val GroupPill = 20.dp
private val GroupJoin = AppTokens.GroupInner
private val GroupPressed = 12.dp

/**
 * Material 3 Expressive connected button group: tonal ‹ and › around a filled (primary) calendar button.
 * Wide centre button gives the group a clear focal point; 2dp gaps match [AppTokens.GroupGap].
 */
@Composable
private fun WeekSwitcher(
    onPrevious: () -> Unit,
    onPicker: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val narrow = IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Narrow)
    val wide = IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide)
    val pressed = RoundedCornerShape(GroupPressed)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTokens.GroupGap),
    ) {
        FilledTonalIconButton(
            onClick = onPrevious,
            modifier = Modifier.size(narrow),
            shapes = IconButtonDefaults.shapes(
                shape = RoundedCornerShape(GroupPill, GroupJoin, GroupJoin, GroupPill),
                pressedShape = pressed,
            ),
        ) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Previous week") }

        FilledIconButton(
            onClick = onPicker,
            modifier = Modifier.size(wide),
            shapes = IconButtonDefaults.shapes(
                shape = RoundedCornerShape(GroupJoin),
                pressedShape = pressed,
            ),
        ) { Icon(Icons.Outlined.CalendarMonth, contentDescription = "Pick a week") }

        FilledTonalIconButton(
            onClick = onNext,
            modifier = Modifier.size(narrow),
            shapes = IconButtonDefaults.shapes(
                shape = RoundedCornerShape(GroupJoin, GroupPill, GroupPill, GroupJoin),
                pressedShape = pressed,
            ),
        ) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Next week") }
    }
}

/** The three kinds of meeting. Each gets its own accent so rows and cards read as one family. */
private enum class MeetingKind(val label: String, val icon: ImageVector, val dayOffset: Long) {
    Midweek("Midweek meeting", Icons.Outlined.Event, 3),          // Thursday
    FieldService("Field Service meeting", Icons.AutoMirrored.Outlined.DirectionsWalk, 5), // Saturday
    Sunday("Sunday meeting", Icons.Outlined.WbSunny, 6),          // Sunday
}

private data class MeetingColors(val container: Color, val content: Color)

@Composable
private fun MeetingKind.colors(): MeetingColors {
    val c = MaterialTheme.colorScheme
    return when (this) {
        MeetingKind.Midweek -> MeetingColors(c.secondaryContainer, c.onSecondaryContainer)
        MeetingKind.FieldService -> MeetingColors(c.primaryContainer, c.onPrimaryContainer)
        MeetingKind.Sunday -> MeetingColors(c.tertiaryContainer, c.onTertiaryContainer)
    }
}

/** Cookie icon well tinted for a [MeetingKind] (Expressive shape, same family as the app's lists). */
@Composable
private fun MeetingKindWell(kind: MeetingKind, icon: ImageVector = kind.icon) {
    val colors = kind.colors()
    ExpressiveIconWell(icon = icon, containerColor = colors.container, contentColor = colors.content)
}

/** Whether a meeting happens in a given week. Sample logic; replace with real schedule data. */
private sealed interface WeekSlot {
    data class On(val date: LocalDate) : WeekSlot
    /** No meeting that week; [reason] explains why (special week, or nothing arranged yet). */
    data class Off(val reason: String) : WeekSlot
}

private fun slotFor(kind: MeetingKind, weekStart: LocalDate): WeekSlot {
    val week = Math.floorDiv(weekStart.toEpochDay(), 7L).toInt()
    return when {
        kind != MeetingKind.FieldService && Math.floorMod(week, 9) == 4 -> WeekSlot.Off("Circuit assembly week")
        kind == MeetingKind.Midweek && Math.floorMod(week, 13) == 7 -> WeekSlot.Off("Memorial week")
        kind == MeetingKind.FieldService && Math.floorMod(week, 6) == 2 -> WeekSlot.Off("No arrangement yet")
        else -> WeekSlot.On(weekStart.plusDays(kind.dayOffset))
    }
}

private data class Assignment(
    val icon: ImageVector,
    val part: String,
    val kind: MeetingKind,
    val date: LocalDate,
    val duration: String,
    val person: String? = null, // family member; null = the user
) {
    /** Who + which meeting; the date is shown by the group header. */
    val subtitle: String get() = "${person ?: "You"} · ${kind.label}"
}

private data class PartTemplate(val icon: ImageVector, val part: String, val kind: MeetingKind, val duration: String)

private val PartPool = listOf(
    PartTemplate(Icons.AutoMirrored.Outlined.MenuBook, "Bible Reading", MeetingKind.Midweek, "4 min"),
    PartTemplate(Icons.Outlined.ChatBubbleOutline, "Initial Call", MeetingKind.Midweek, "3 min"),
    PartTemplate(Icons.Outlined.Refresh, "Return Visit", MeetingKind.Midweek, "4 min"),
    PartTemplate(Icons.Outlined.School, "Bible Study Demonstration", MeetingKind.Midweek, "5 min"),
    PartTemplate(Icons.Outlined.Mic, "Student Talk", MeetingKind.Midweek, "5 min"),
    PartTemplate(Icons.AutoMirrored.Outlined.DirectionsWalk, "Field Service Conductor", MeetingKind.FieldService, "10 min"),
    PartTemplate(Icons.Outlined.VolunteerActivism, "Field Service Prayer", MeetingKind.FieldService, "1 min"),
    PartTemplate(Icons.Outlined.Gavel, "Chairman", MeetingKind.Sunday, "5 min"),
    PartTemplate(Icons.Outlined.AutoStories, "Watchtower Reader", MeetingKind.Sunday, "30 min"),
    PartTemplate(Icons.Outlined.VolunteerActivism, "Opening Prayer", MeetingKind.Sunday, "1 min"),
    PartTemplate(Icons.Outlined.Mic, "Public Talk", MeetingKind.Sunday, "30 min"),
)

private val FamilyMembers = listOf("Anita (Wife)", "Ravi (Son)", "Meena (Daughter)")

/**
 * Sample data only: a deterministic set of parts per week so every week looks different.
 * Replace with real data later. Every 5th week is empty to show the empty state.
 */
private fun assignmentsFor(weekStart: LocalDate): List<Assignment> =
    (partsFor(weekStart, family = false) + partsFor(weekStart, family = true)).sortedBy { it.date }

private fun partsFor(weekStart: LocalDate, family: Boolean): List<Assignment> {
    val seed = Math.floorDiv(weekStart.toEpochDay(), 7L).toInt() + if (family) 11 else 0
    if (Math.floorMod(seed, 5) == 0) return emptyList()

    val count = 1 + Math.floorMod(seed, 3) // 1..3 parts
    return (0 until count).mapNotNull { i ->
        val t = PartPool[Math.floorMod(seed * 3 + i * 4, PartPool.size)]
        if (slotFor(t.kind, weekStart) is WeekSlot.Off) return@mapNotNull null
        Assignment(
            icon = t.icon,
            part = t.part,
            kind = t.kind,
            date = weekStart.plusDays(t.kind.dayOffset),
            duration = t.duration,
            person = if (family) FamilyMembers[Math.floorMod(seed + i, FamilyMembers.size)] else null,
        )
    }
}

/** Same pill as People's filter row (copied so both screens look identical). */
@Composable
private fun FilterPill(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val motion = MaterialTheme.motionScheme

    val selectedContent = colors.onPrimary
    val container by animateColorAsState(
        if (selected) colors.primary else colors.surfaceContainerLow,
        motion.defaultEffectsSpec(),
        label = "pillBg",
    )
    val content by animateColorAsState(
        if (selected) selectedContent else colors.onSurfaceVariant,
        motion.defaultEffectsSpec(),
        label = "pillFg",
    )
    val badge by animateColorAsState(
        if (selected) selectedContent.copy(alpha = 0.18f) else colors.surfaceContainerHighest,
        motion.defaultEffectsSpec(),
        label = "pillBadge",
    )
    // Pill when idle, squarer when selected; the spring gives the morph its bounce.
    val corner by animateDpAsState(
        if (selected) 14.dp else 20.dp,
        motion.fastSpatialSpec(),
        label = "pillCorner",
    )
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        modifier = Modifier
            .height(40.dp)
            .pressScale(interaction, pressedScale = 0.96f),
        shape = RoundedCornerShape(corner),
        color = container,
        contentColor = content,
        border = if (selected) null else BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Row(
            Modifier.padding(start = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                label,
                style = if (selected) typography.labelLargeEmphasized else typography.labelLarge,
                maxLines = 1,
            )
            Box(
                Modifier
                    .defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)
                    .clip(CircleShape)
                    .background(badge),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    count.toString(),
                    style = typography.labelMediumEmphasized,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }
        }
    }
}

private const val WEEKS_PER_PAGE = 4

/** Every assignment (yours + family) from [today] through the next [weeks] weeks, soonest first. */
private fun upcomingAssignments(today: LocalDate, weeks: Int): List<Assignment> {
    val thisWeek = weekStartOf(today)
    return (0 until weeks)
        .flatMap { assignmentsFor(thisWeek.plusWeeks(it.toLong())) }
        .filter { !it.date.isBefore(today) }
        .sortedBy { it.date }
}

/** Date heading with a Today / Tomorrow tag. */
@Composable
private fun DateHeader(date: LocalDate, today: LocalDate) {
    val tag = when (ChronoUnit.DAYS.between(today, date)) {
        0L -> "Today"
        1L -> "Tomorrow"
        else -> null
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        ExpressiveSectionHeader(dateHeader(date))
        if (tag != null) {
            Spacer(Modifier.width(8.dp))
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                Text(
                    tag,
                    style = MaterialTheme.typography.labelSmallEmphasized,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}

/** "Thursday, Nov 5" */
private fun dateHeader(date: LocalDate): String {
    val locale = Locale.getDefault()
    return "${date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)}, " +
        "${date.month.getDisplayName(TextStyle.SHORT, locale)} ${date.dayOfMonth}"
}

private fun weekStartOf(date: LocalDate): LocalDate =
    date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

/**
 * Monday–Sunday range. One month: "November 2–8" (full name).
 * Two months: short names, "Nov 30 – Dec 6".
 */
private fun weekLabel(start: LocalDate): String {
    val end = start.plusDays(6)
    val locale = Locale.getDefault()
    return if (start.month == end.month) {
        "${start.month.getDisplayName(TextStyle.FULL, locale)} ${start.dayOfMonth}–${end.dayOfMonth}"
    } else {
        "${start.month.getDisplayName(TextStyle.SHORT, locale)} ${start.dayOfMonth} – " +
            "${end.month.getDisplayName(TextStyle.SHORT, locale)} ${end.dayOfMonth}"
    }
}

/**
 * Meetings tab: "Meetings" heading with the week range under it and a ‹ calendar › button group on the right,
 * then the same grouped-list rows as Settings / Customize App.
 * Tapping a meeting row opens that meeting's page for the date shown in the row.
 */
@Composable
fun MeetingsScreen(
    onMidweekClick: (LocalDate) -> Unit = {},
    onFieldServiceClick: (LocalDate) -> Unit = {},
    onSundayClick: (LocalDate) -> Unit = {},
) {
    val feedback = rememberAppFeedback()

    // Selected week (Monday), stored as epoch day so it survives rotation.
    var weekStartDay by rememberSaveable { mutableLongStateOf(weekStartOf(LocalDate.now()).toEpochDay()) }
    var showPicker by rememberSaveable { mutableStateOf(false) }
    val weekStart = LocalDate.ofEpochDay(weekStartDay)
    val today = remember { LocalDate.now() }
    val thisWeekDay = remember { weekStartOf(today).toEpochDay() }
    var weeksShown by rememberSaveable { mutableIntStateOf(WEEKS_PER_PAGE) }
    var filter by rememberSaveable { mutableIntStateOf(0) } // 0 = All, 1 = Yours, 2 = Family

    val kinds = MeetingKind.entries // Midweek, Field Service, Sunday
    val actions = listOf(onMidweekClick, onFieldServiceClick, onSundayClick)

    Scaffold(
        topBar = { StudyTopBar(title = "Meetings") },
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppTokens.ScreenMargin)
                .padding(top = 8.dp, bottom = 32.dp),
        ) {
            Column(Modifier.revealOnEnter(index = 0, playOnceKey = "meetings-list")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Left: heading with the week range right below it.
                    Column {
                        ExpressiveSectionHeader("Meetings")
                        AnimatedContent(
                            targetState = weekLabel(weekStart),
                            label = "weekLabel",
                        ) { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }

                    // Right: connected button group ‹ calendar ›. Outer ends are pills, inner joins are
                    // tight (like the grouped lists); every button morphs its corners on press.
                    WeekSwitcher(
                        onPrevious = { feedback.click(); weekStartDay -= 7 },
                        onPicker = { feedback.click(); showPicker = true },
                        onNext = { feedback.click(); weekStartDay += 7 },
                    )
                }
                AnimatedVisibility(visible = weekStartDay != thisWeekDay) {
                    AssistChip(
                        onClick = { feedback.click(); weekStartDay = thisWeekDay },
                        label = { Text("Back to this week") },
                        leadingIcon = { Icon(Icons.Outlined.Today, contentDescription = null) },
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                // One row per meeting for the selected week. A week without a meeting stays in the
                // list (so the layout never jumps) but is muted and says why.
                ExpressiveGroupedList(items = kinds.indices.toList()) { index, pos ->
                    val kind = kinds[index]
                    when (val slot = slotFor(kind, weekStart)) {
                        is WeekSlot.On -> ExpressiveListRow(
                            pos = pos,
                            leadingIcon = kind.icon,
                            title = kind.label,
                            subtitle = dateHeader(slot.date),
                            showChevron = true,
                            leading = { MeetingKindWell(kind) },
                            onClick = { feedback.click(); actions[index](slot.date) },
                        )
                        is WeekSlot.Off -> ExpressiveListRow(
                            pos = pos,
                            leadingIcon = Icons.Outlined.EventBusy,
                            title = kind.label,
                            subtitle = slot.reason,
                            leading = {
                                ExpressiveIconWell(
                                    icon = Icons.Outlined.EventBusy,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            trailing = {
                                Text(
                                    "No meeting",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            modifier = Modifier.alpha(0.7f),
                            onClick = { feedback.click() },
                        )
                    }
                }
            }

            Spacer(Modifier.height(AppTokens.SectionGap))

            Column(Modifier.revealOnEnter(index = 1, playOnceKey = "meetings-assignments")) {
                ExpressiveSectionHeader("Assignments")
                Text(
                    "Upcoming for you and your family",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp, top = 2.dp),
                )
                Spacer(Modifier.height(12.dp))

                val upcoming = remember(weeksShown) { upcomingAssignments(today, weeksShown) }
                val yoursCount = upcoming.count { it.person == null }

                // Filter pills copied from the People screen: round when idle, squarer when selected
                // (Expressive toggle-button morph), with a count badge.
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val filterLabels = listOf("All", "Yours", "Family")
                    val filterCounts = listOf(upcoming.size, yoursCount, upcoming.size - yoursCount)
                    filterLabels.forEachIndexed { index, label ->
                        FilterPill(
                            label = label,
                            count = filterCounts[index],
                            selected = filter == index,
                            onClick = {
                                feedback.select()
                                filter = index
                            },
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))

                val byDate = remember(upcoming, filter) {
                    upcoming
                        .filter {
                            when (filter) {
                                1 -> it.person == null
                                2 -> it.person != null
                                else -> true
                            }
                        }
                        .groupBy { it.date }
                        .toSortedMap()
                }
                if (byDate.isEmpty()) {
                    AppEmptyState(
                        title = "No upcoming assignments",
                        supporting = when (filter) {
                            1 -> "Nothing assigned to you"
                            2 -> "Nothing assigned to your family"
                            else -> "Nothing assigned to you or your family"
                        },
                        icon = Icons.Outlined.EventAvailable,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    )
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(AppTokens.SectionGap),
                        modifier = Modifier.animateContentSize(),
                    ) {
                        byDate.forEach { (date, parts) ->
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DateHeader(date, today)
                                ExpressiveGroupedList(items = parts) { a, pos ->
                                    ExpressiveListRow(
                                        pos = pos,
                                        leadingIcon = a.icon,
                                        title = a.part,
                                        subtitle = a.subtitle,
                                        leading = { MeetingKindWell(a.kind, a.icon) },
                                        onClick = { feedback.click() },
                                        trailing = {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            ) {
                                                Text(
                                                    text = a.duration,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        }
                        TextButton(
                            onClick = { feedback.click(); weeksShown += WEEKS_PER_PAGE },
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        ) { Text("Show more") }
                    }
                }
            }
        }
    }

    if (showPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = weekStart.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        weekStartDay = weekStartOf(picked).toEpochDay()
                    }
                    showPicker = false
                }) { Text("Select") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Cancel") } },
        ) {
            DatePicker(state = pickerState)
        }
    }
}
