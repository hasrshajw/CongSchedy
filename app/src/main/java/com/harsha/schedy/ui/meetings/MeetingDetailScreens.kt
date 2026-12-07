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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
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
import com.harsha.schedy.data.FieldServiceSyncRepository
import com.harsha.schedy.data.ScheduleSync
import com.harsha.schedy.data.SyncedItem
import com.harsha.schedy.data.str
import org.json.JSONObject

// ─────────────────────────────────────────────────────────────────────────────
// Field Service and Sunday pages opened from the Meetings tab (Midweek lives in MidweekMeetingScreen.kt).
// Content comes only from the arrangements downloaded from Firestore (FieldServiceSyncRepository);
// nothing for the date → "No data found". Pull down to refresh.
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
private fun MeetingPage(
    title: String,
    onBack: () -> Unit,
    sync: ScheduleSync? = null,   // when set: pull-to-refresh, sync on open and "No data found" below
    hasData: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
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
        val body: @Composable (Modifier) -> Unit = { base ->
            Column(
                modifier = base
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppTokens.ScreenMargin)
                    .padding(top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(AppTokens.SectionGap),
                content = content,
            )
        }
        if (sync == null) body(Modifier.padding(innerPadding))
        else SyncedBox(sync, hasData, innerPadding.calculateTopPadding()) { body(Modifier) }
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
internal fun fullDate(date: LocalDate): String {
    val locale = Locale.getDefault()
    return "${date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)}, " +
        "${date.month.getDisplayName(TextStyle.FULL, locale)} ${date.dayOfMonth}"
}

private fun totalMinutes(sections: List<ProgramSection>) = sections.sumOf { s -> s.parts.sumOf { it.minutes } }

private fun timeRange(start: Int, length: Int) = "${formatTime(start % 1440)} – ${formatTime((start + length) % 1440)}"

// ───────────────────────────── Field Service ─────────────────────────────

private const val FIELD_SERVICE_DEFAULT_START = 9 * 60 + 30 // used when the arrangement has no time
private const val FIELD_SERVICE_LENGTH = 15

private val BringAlong = listOf(
    "Bible and tablet / phone charged",
    "Tracts and invitations",
    "Territory card",
    "Return visit notes",
    "Water and umbrella",
)

/** One downloaded field-service arrangement (fields: see docs/MIDWEEK_SYNC.md, "Field service"). */
private class FieldServiceDay(
    val startMinutes: Int,
    val conductor: String,
    val place: String,
    val territory: String,
    val group: String,
    val openingPrayer: String,
    val dailyText: String,
    val groupsTerritory: String,
    val closingPrayer: String,
)

/** "09:30" → minutes after midnight; null when blank or malformed. */
private fun parseClock(text: String): Int? {
    val m = Regex("""^(\d{1,2}):(\d{2})$""").matchEntire(text.trim()) ?: return null
    val h = m.groupValues[1].toInt(); val min = m.groupValues[2].toInt()
    return if (h in 0..23 && min in 0..59) h * 60 + min else null
}

private fun buildFieldService(item: SyncedItem): FieldServiceDay {
    val d = try { JSONObject(item.json) } catch (_: Exception) { JSONObject() }
    return FieldServiceDay(
        startMinutes = parseClock(d.str("time")) ?: FIELD_SERVICE_DEFAULT_START,
        conductor = d.str("conductor"), place = d.str("place"), territory = d.str("territory"), group = d.str("group"),
        openingPrayer = d.str("openingPrayer"), dailyText = d.str("dailyText"),
        groupsTerritory = d.str("groupsTerritory"), closingPrayer = d.str("closingPrayer"),
    )
}

/** Opened from the Field Service meeting row on the Meetings tab: the arrangement downloaded for [date] plus a checklist. */
@Composable
fun FieldServiceMeetingScreen(date: LocalDate = LocalDate.now(), onBack: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val accent = Accent(c.primaryContainer, c.onPrimaryContainer)
    val feedback = rememberAppFeedback()
    // Checklist resets per date; stored as a bitmask so it survives rotation.
    var checked by rememberSaveable(date.toEpochDay()) { mutableStateOf(0) }

    // Only what was downloaded from Firestore (published arrangements). Null = nothing for this date.
    val schedules = FieldServiceSyncRepository.schedules
    val day = remember(date, schedules) { FieldServiceSyncRepository.findIn(schedules, date)?.let(::buildFieldService) }

    MeetingPage("Field Service Meeting", onBack, sync = FieldServiceSyncRepository, hasData = day != null) {
        if (day == null) return@MeetingPage
        val program = listOf(
            ProgramSection(
                "Program",
                listOf(
                    ProgramPart(Icons.Outlined.VolunteerActivism, "Opening Prayer", 1, day.openingPrayer.ifEmpty { null }),
                    ProgramPart(Icons.AutoMirrored.Outlined.MenuBook, "Daily Text & Presentation", 8, day.dailyText.ifEmpty { null }),
                    ProgramPart(Icons.Outlined.Groups, "Groups and Territory", 5, day.groupsTerritory.ifEmpty { null }),
                    ProgramPart(Icons.Outlined.VolunteerActivism, "Closing Prayer", 1, day.closingPrayer.ifEmpty { null }),
                ),
            ),
        )
        val details = listOf(
            Triple(Icons.Outlined.Person, "Conductor", day.conductor),
            Triple(Icons.Outlined.Home, "Meeting place", day.place),
            Triple(Icons.Outlined.Event, "Territory", day.territory),
            Triple(Icons.Outlined.Group, "Your group", day.group),
        ).filter { it.third.isNotBlank() }

        Box(Modifier.revealOnEnter(index = 0, playOnceKey = "fs-hero")) {
            MeetingHero(
                icon = Icons.AutoMirrored.Outlined.DirectionsWalk,
                accent = accent,
                title = "Meeting for Field Service",
                date = date,
                timeRange = timeRange(day.startMinutes, FIELD_SERVICE_LENGTH),
                facts = listOf("$FIELD_SERVICE_LENGTH min", "Then ministry"),
            )
        }
        if (details.isNotEmpty()) {
            Box(Modifier.revealOnEnter(index = 1, playOnceKey = "fs-details")) {
                DetailList(header = "Arrangement", rows = details, accent = accent)
            }
        }
        ProgramList(program, day.startMinutes, accent, revealFrom = 2, key = "fs")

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
