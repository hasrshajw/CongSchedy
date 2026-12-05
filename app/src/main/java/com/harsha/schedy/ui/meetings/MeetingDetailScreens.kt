@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.schedy.ui.meetings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.harsha.schedy.data.MeetingRepository
import com.harsha.schedy.ui.components.ExpressiveBackButton
import com.harsha.schedy.ui.components.ExpressiveGroupedList
import com.harsha.schedy.ui.components.ExpressiveIconWell
import com.harsha.schedy.ui.components.ExpressiveListRow
import com.harsha.schedy.ui.components.ExpressiveSectionHeader
import com.harsha.schedy.ui.components.StudyTopBar
import com.harsha.schedy.ui.theme.AppTokens
import com.harsha.schedy.ui.theme.rememberAppFeedback
import com.harsha.schedy.ui.theme.revealOnEnter
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

// ─────────────────────────────────────────────────────────────────────────────
// Meeting program pages opened from the three rows on the Meetings tab.
// Program parts and names are SAMPLE data (same as the Assignments list on the
// Meetings tab); start times come from the user's Meeting setup when available.
// ─────────────────────────────────────────────────────────────────────────────

/** One item on a meeting program. [minutes] = 0 means no time slot (e.g. a prayer folded into a song). */
private data class ProgramPart(
    val icon: ImageVector,
    val title: String,
    val minutes: Int,
    val assignee: String? = null,
)

private data class ProgramSection(val title: String, val parts: List<ProgramPart>)

private data class Accent(val container: Color, val content: Color)

// ───────────────────────────── Shared layout ─────────────────────────────

@Composable
private fun MeetingPage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Scaffold(
        topBar = {
            StudyTopBar(
                title = title,
                navigationIcon = { ExpressiveBackButton(onClick = onBack) },
            )
        },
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
            verticalArrangement = Arrangement.spacedBy(AppTokens.SectionGap),
            content = content,
        )
    }
}

/** Big tinted card at the top: icon, meeting name, date, time range and quick facts. */
@Composable
private fun MeetingHero(
    icon: ImageVector,
    accent: Accent,
    title: String,
    date: LocalDate,
    timeRange: String,
    facts: List<String>,
) {
    Surface(
        shape = AppTokens.GroupOuterShape,
        color = accent.container,
        contentColor = accent.content,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ExpressiveIconWell(
                icon = icon,
                size = 56.dp,
                iconSize = 28.dp,
                containerColor = accent.content,
                contentColor = accent.container,
            )
            Text(title, style = MaterialTheme.typography.headlineSmallEmphasized)
            Text(
                "${fullDate(date)} · $timeRange",
                style = MaterialTheme.typography.titleSmall,
                color = accent.content.copy(alpha = 0.85f),
            )
            if (facts.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    facts.forEach { fact ->
                        Surface(shape = CircleShape, color = accent.content.copy(alpha = 0.12f)) {
                            Text(
                                fact,
                                style = MaterialTheme.typography.labelMediumEmphasized,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Program sections with a clock time per part, counted from [startMinutes]. */
@Composable
private fun ProgramList(sections: List<ProgramSection>, startMinutes: Int, accent: Accent, revealFrom: Int, key: String) {
    val feedback = rememberAppFeedback()
    var clock = startMinutes
    sections.forEachIndexed { s, section ->
        // Clock time of each part, computed before composing the rows.
        val starts = section.parts.map { part -> clock.also { clock += part.minutes } }
        Column(
            Modifier.revealOnEnter(index = revealFrom + s, playOnceKey = "$key-$s"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExpressiveSectionHeader(section.title)
            ExpressiveGroupedList(items = section.parts.indices.toList()) { i, pos ->
                val part = section.parts[i]
                ExpressiveListRow(
                    pos = pos,
                    leadingIcon = part.icon,
                    title = part.title,
                    subtitle = listOfNotNull(formatTime(starts[i] % 1440), part.assignee).joinToString(" · "),
                    leading = {
                        ExpressiveIconWell(
                            icon = part.icon,
                            containerColor = accent.container,
                            contentColor = accent.content,
                        )
                    },
                    trailing = { if (part.minutes > 0) DurationChip("${part.minutes} min") },
                    onClick = { feedback.click() },
                )
            }
        }
    }
}

@Composable
private fun DurationChip(text: String) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/** Grouped "label: value" rows (meeting details). */
@Composable
private fun DetailList(header: String, rows: List<Triple<ImageVector, String, String>>, accent: Accent) {
    val feedback = rememberAppFeedback()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ExpressiveSectionHeader(header)
        ExpressiveGroupedList(items = rows) { (icon, label, value), pos ->
            ExpressiveListRow(
                pos = pos,
                leadingIcon = icon,
                title = value,
                subtitle = label,
                leading = {
                    ExpressiveIconWell(icon = icon, containerColor = accent.container, contentColor = accent.content)
                },
                onClick = { feedback.click() },
            )
        }
    }
}

/** "Thursday, December 10" */
private fun fullDate(date: LocalDate): String {
    val locale = Locale.getDefault()
    return "${date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)}, " +
        "${date.month.getDisplayName(TextStyle.FULL, locale)} ${date.dayOfMonth}"
}

private fun totalMinutes(sections: List<ProgramSection>) = sections.sumOf { s -> s.parts.sumOf { it.minutes } }

private fun timeRange(start: Int, length: Int) = "${formatTime(start % 1440)} – ${formatTime((start + length) % 1440)}"

/** Picks a sample name that changes from week to week so pages don't all look identical. */
private fun pick(names: List<String>, date: LocalDate, salt: Int): String =
    names[Math.floorMod(Math.floorDiv(date.toEpochDay(), 7L).toInt() + salt, names.size)]

private val Brothers = listOf("Bro. Suresh Kumar", "Bro. Daniel Raju", "Bro. Prakash Rao", "Bro. John Paul", "Bro. Kiran Babu", "Bro. Samuel Reddy")
private val Sisters = listOf("Sis. Anita", "Sis. Grace", "Sis. Lydia", "Sis. Priya", "Sis. Ruth", "Sis. Esther")

// ───────────────────────────── Midweek ─────────────────────────────

private fun midweekProgram(date: LocalDate): List<ProgramSection> = listOf(
    ProgramSection(
        "Opening",
        listOf(
            ProgramPart(Icons.Outlined.VolunteerActivism, "Song and Prayer", 5, pick(Brothers, date, 1)),
            ProgramPart(Icons.Outlined.Gavel, "Opening Comments", 1, pick(Brothers, date, 0) + " (Chairman)"),
        ),
    ),
    ProgramSection(
        "Treasures from God's Word",
        listOf(
            ProgramPart(Icons.Outlined.Mic, "Talk", 10, pick(Brothers, date, 2)),
            ProgramPart(Icons.Outlined.AutoAwesome, "Spiritual Gems", 10, pick(Brothers, date, 3)),
            ProgramPart(Icons.AutoMirrored.Outlined.MenuBook, "Bible Reading", 4, pick(Brothers, date, 4)),
        ),
    ),
    ProgramSection(
        "Apply Yourself to the Field Ministry",
        listOf(
            ProgramPart(Icons.Outlined.ChatBubbleOutline, "Starting a Conversation", 3, "${pick(Sisters, date, 0)} & ${pick(Sisters, date, 1)}"),
            ProgramPart(Icons.Outlined.Refresh, "Following Up", 4, "${pick(Sisters, date, 2)} & ${pick(Sisters, date, 3)}"),
            ProgramPart(Icons.Outlined.School, "Making Disciples", 5, "${pick(Sisters, date, 4)} & ${pick(Sisters, date, 5)}"),
        ),
    ),
    ProgramSection(
        "Living as Christians",
        listOf(
            ProgramPart(Icons.Outlined.VolunteerActivism, "Song", 3),
            ProgramPart(Icons.Outlined.Mic, "Local Needs", 15, pick(Brothers, date, 5)),
            ProgramPart(Icons.Outlined.Book, "Congregation Bible Study", 30, pick(Brothers, date, 1) + " · Reader: " + pick(Brothers, date, 3)),
        ),
    ),
    ProgramSection(
        "Concluding",
        listOf(
            ProgramPart(Icons.Outlined.Gavel, "Concluding Comments", 3, pick(Brothers, date, 0)),
            ProgramPart(Icons.Outlined.VolunteerActivism, "Song and Prayer", 5, pick(Brothers, date, 4)),
        ),
    ),
)

/** Opened from the Midweek meeting row on the Meetings tab: the full program for [date]. */
@Composable
fun MidweekMeetingScreen(date: LocalDate = LocalDate.now(), onBack: () -> Unit) {
    val context = LocalContext.current
    remember(context) { MeetingRepository.init(context); true }
    val start = MeetingRepository.prefs.midweekMinutes
    val program = remember(date) { midweekProgram(date) }
    val total = totalMinutes(program)
    val c = MaterialTheme.colorScheme
    val accent = Accent(c.secondaryContainer, c.onSecondaryContainer)

    MeetingPage("Midweek Meeting", onBack) {
        Box(Modifier.revealOnEnter(index = 0, playOnceKey = "mw-hero")) {
            MeetingHero(
                icon = Icons.Outlined.Event,
                accent = accent,
                title = "Life and Ministry",
                date = date,
                timeRange = timeRange(start, total),
                facts = listOf("$total min", "${program.sumOf { it.parts.size }} parts"),
            )
        }
        ProgramList(program, start, accent, revealFrom = 1, key = "mw")
    }
}

// ───────────────────────────── Field Service ─────────────────────────────

private const val FIELD_SERVICE_START = 9 * 60 + 30 // 9:30 AM (sample)
private const val FIELD_SERVICE_LENGTH = 15

private val Territories = listOf("Territory 12 · Gandhi Nagar", "Territory 7 · Railway Colony", "Territory 21 · Market Road", "Territory 3 · Lake View")
private val MeetingPlaces = listOf("Kingdom Hall", "Home of Bro. Daniel Raju", "Home of Sis. Grace")

private val BringAlong = listOf(
    "Bible and tablet / phone charged",
    "Tracts and invitations",
    "Territory card",
    "Return visit notes",
    "Water and umbrella",
)

/** Opened from the Field Service meeting row on the Meetings tab: arrangement for [date] plus a checklist. */
@Composable
fun FieldServiceMeetingScreen(date: LocalDate = LocalDate.now(), onBack: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val accent = Accent(c.primaryContainer, c.onPrimaryContainer)
    val feedback = rememberAppFeedback()
    // Checklist resets per date; stored as a bitmask so it survives rotation.
    var checked by rememberSaveable(date.toEpochDay()) { mutableStateOf(0) }

    val program = remember(date) {
        listOf(
            ProgramSection(
                "Program",
                listOf(
                    ProgramPart(Icons.Outlined.VolunteerActivism, "Opening Prayer", 1, pick(Brothers, date, 2)),
                    ProgramPart(Icons.AutoMirrored.Outlined.MenuBook, "Daily Text & Presentation", 8, pick(Brothers, date, 2)),
                    ProgramPart(Icons.Outlined.Groups, "Groups and Territory", 5, pick(Brothers, date, 2)),
                    ProgramPart(Icons.Outlined.VolunteerActivism, "Closing Prayer", 1, pick(Brothers, date, 5)),
                ),
            ),
        )
    }

    MeetingPage("Field Service Meeting", onBack) {
        Box(Modifier.revealOnEnter(index = 0, playOnceKey = "fs-hero")) {
            MeetingHero(
                icon = Icons.AutoMirrored.Outlined.DirectionsWalk,
                accent = accent,
                title = "Meeting for Field Service",
                date = date,
                timeRange = timeRange(FIELD_SERVICE_START, FIELD_SERVICE_LENGTH),
                facts = listOf("$FIELD_SERVICE_LENGTH min", "Then ministry"),
            )
        }
        Box(Modifier.revealOnEnter(index = 1, playOnceKey = "fs-details")) {
            DetailList(
                header = "Arrangement",
                rows = listOf(
                    Triple(Icons.Outlined.Person, "Conductor", pick(Brothers, date, 2)),
                    Triple(Icons.Outlined.Home, "Meeting place", pick(MeetingPlaces, date, 0)),
                    Triple(Icons.Outlined.Event, "Territory", pick(Territories, date, 1)),
                    Triple(Icons.Outlined.Group, "Your group", "Group ${1 + Math.floorMod(date.dayOfYear, 4)}"),
                ),
                accent = accent,
            )
        }
        ProgramList(program, FIELD_SERVICE_START, accent, revealFrom = 2, key = "fs")

        Column(
            Modifier.revealOnEnter(index = 3, playOnceKey = "fs-bring"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExpressiveSectionHeader("Bring along · ${Integer.bitCount(checked)}/${BringAlong.size}")
            ExpressiveGroupedList(items = BringAlong.indices.toList()) { i, pos ->
                val isChecked = checked and (1 shl i) != 0
                val toggle = {
                    feedback.select()
                    checked = checked xor (1 shl i)
                }
                ExpressiveListRow(
                    pos = pos,
                    leadingIcon = Icons.Outlined.CheckCircle,
                    title = BringAlong[i],
                    selected = isChecked,
                    leading = {
                        ExpressiveIconWell(
                            icon = Icons.Outlined.CheckCircle,
                            containerColor = if (isChecked) accent.content else c.surfaceContainerHighest,
                            contentColor = if (isChecked) accent.container else c.onSurfaceVariant,
                        )
                    },
                    trailing = { Checkbox(checked = isChecked, onCheckedChange = { toggle() }) },
                    onClick = toggle,
                )
            }
        }
    }
}

// ───────────────────────────── Sunday ─────────────────────────────

private val TalkTitles = listOf(
    "Is There Real Hope for the Future?",
    "Why Pray, and How?",
    "Finding Peace in a Troubled World",
    "Make Wise Use of Your Time",
    "Build a Happy Family Life",
)
private val Congregations = listOf("Gandhi Nagar Cong.", "Lake View Cong.", "Hill Side Cong.", "Central Cong.")

private fun sundayProgram(date: LocalDate): List<ProgramSection> = listOf(
    ProgramSection(
        "Public Talk",
        listOf(
            ProgramPart(Icons.Outlined.VolunteerActivism, "Song and Prayer", 5, pick(Brothers, date, 3)),
            ProgramPart(Icons.Outlined.Mic, "“${pick(TalkTitles, date, 0)}”", 30, "${pick(Brothers, date, 4)} · ${pick(Congregations, date, 2)}"),
        ),
    ),
    ProgramSection(
        "Watchtower Study",
        listOf(
            ProgramPart(Icons.Outlined.VolunteerActivism, "Song", 4),
            ProgramPart(Icons.Outlined.AutoStories, "Watchtower Study", 60, pick(Brothers, date, 1) + " · Reader: " + pick(Brothers, date, 5)),
            ProgramPart(Icons.Outlined.VolunteerActivism, "Song and Prayer", 5, pick(Brothers, date, 2)),
        ),
    ),
)

/** Opened from the Sunday meeting row on the Meetings tab: public talk + Watchtower Study for [date]. */
@Composable
fun SundayMeetingScreen(date: LocalDate = LocalDate.now(), onBack: () -> Unit) {
    val context = LocalContext.current
    remember(context) { MeetingRepository.init(context); true }
    val start = MeetingRepository.prefs.sundayMinutes
    val program = remember(date) { sundayProgram(date) }
    val total = totalMinutes(program)
    val c = MaterialTheme.colorScheme
    val accent = Accent(c.tertiaryContainer, c.onTertiaryContainer)

    MeetingPage("Sunday Meeting", onBack) {
        Box(Modifier.revealOnEnter(index = 0, playOnceKey = "su-hero")) {
            MeetingHero(
                icon = Icons.Outlined.WbSunny,
                accent = accent,
                title = "Public Meeting",
                date = date,
                timeRange = timeRange(start, total),
                facts = listOf("$total min", "Chairman: ${pick(Brothers, date, 0).removePrefix("Bro. ")}"),
            )
        }
        ProgramList(program, start, accent, revealFrom = 1, key = "su")
    }
}
