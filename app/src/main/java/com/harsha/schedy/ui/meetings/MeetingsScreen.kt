@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.schedy.ui.meetings

import com.harsha.schedy.ui.components.PullRefreshLoadingIndicator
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
import androidx.compose.ui.graphics.luminance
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
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import android.widget.Toast
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.harsha.schedy.data.AccountRepository
import com.harsha.schedy.data.FieldServiceSyncRepository
import com.harsha.schedy.data.Member
import com.harsha.schedy.data.MembersSyncRepository
import com.harsha.schedy.data.MidweekSyncRepository
import com.harsha.schedy.data.SundaySyncRepository
import com.harsha.schedy.data.SyncedItem
import com.harsha.schedy.data.int
import com.harsha.schedy.data.obj
import com.harsha.schedy.data.objs
import com.harsha.schedy.data.str
import com.harsha.schedy.telemetry.CrashReporter
import kotlinx.coroutines.launch
import org.json.JSONObject

private val GroupPill = 20.dp
private val GroupJoin = AppTokens.GroupInner
private val GroupPressed = 12.dp

/**
 * Material 3 Expressive connected button group (compact): tonal ‹ and › around a filled (primary) centre button with
 * the calendar icon and where the selected week is relative to today ("This week", "Next week"). Tapping the centre opens
 * the week picker. Outer ends are pills, inner joins are tight (2dp gaps, like the grouped lists), and every button
 * morphs its corners on press.
 */
@Composable
private fun WeekSwitcher(
    caption: String,
    onPrevious: () -> Unit,
    onPicker: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val narrow = IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Narrow)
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
            modifier = Modifier.height(narrow.height).width(116.dp),
            shapes = IconButtonDefaults.shapes(
                shape = RoundedCornerShape(GroupJoin),
                pressedShape = pressed,
            ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = "Pick a week", modifier = Modifier.size(18.dp))
                AnimatedContent(targetState = caption, label = "weekCaption") { text ->
                    Text(text = text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        }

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

/** "This week", "Next week", "Last week", "In 3 weeks", "2 weeks ago" for the selected week. */
private fun weekCaption(weekStartDay: Long, thisWeekDay: Long): String {
    val weeks = Math.floorDiv(weekStartDay - thisWeekDay, 7L)
    return when {
        weeks == 0L -> "This week"
        weeks == 1L -> "Next week"
        weeks == -1L -> "Last week"
        weeks > 1L -> "In $weeks weeks"
        else -> "${-weeks} weeks ago"
    }
}

/** The three kinds of meeting. Each gets its own accent so rows and cards read as one family. */
private enum class MeetingKind(val label: String, val icon: ImageVector) {
    Midweek("Midweek meeting", Icons.Outlined.Event),
    FieldService("Field Service meeting", Icons.AutoMirrored.Outlined.DirectionsWalk),
    Sunday("Sunday meeting", Icons.Outlined.WbSunny),
}

private data class MeetingColors(val container: Color, val content: Color)

/**
 * Soft accents for the three meeting rows:
 * Midweek = blue, Field Service = teal, Sunday = rose.
 * Light fills + readable icons in both light and dark themes.
 * (Green and yellow/amber accents removed.)
 */
@Composable
private fun MeetingKind.colors(): MeetingColors {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return when (this) {
        // Blue — calm, calendar-like
        MeetingKind.Midweek -> if (dark) {
            MeetingColors(Color(0xFF1A3A5C), Color(0xFF8AB4F8))
        } else {
            MeetingColors(Color(0xFFE8F0FE), Color(0xFF1967D2))
        }
        // Teal — outdoor / field (replaces green)
        MeetingKind.FieldService -> if (dark) {
            MeetingColors(Color(0xFF1A3538), Color(0xFF80CBC4))
        } else {
            MeetingColors(Color(0xFFE0F2F1), Color(0xFF00695C))
        }
        // Rose — warm Sunday (replaces yellow/amber)
        MeetingKind.Sunday -> if (dark) {
            MeetingColors(Color(0xFF3D1F2A), Color(0xFFF48FB1))
        } else {
            MeetingColors(Color(0xFFFCE4EC), Color(0xFFC2185B))
        }
    }
}

/** Cookie icon well tinted for a [MeetingKind] (Expressive shape, same family as the app's lists). */
@Composable
private fun MeetingKindWell(kind: MeetingKind, icon: ImageVector = kind.icon) {
    val colors = kind.colors()
    ExpressiveIconWell(icon = icon, containerColor = colors.container, contentColor = colors.content)
}

/**
 * One meeting of the selected week as its own card (same look as the People cards: low surface, big corners that
 * squarer on press, spring press-scale). [off] = nothing scheduled: muted, with an "No meeting" tag and no chevron.
 */
@Composable
private fun MeetingCard(
    kind: MeetingKind,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    off: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val kindColors = kind.colors()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed) AppTokens.PressedCorner else AppTokens.GroupOuter,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "meetingCardCorner",
    )
    // Full-card tint when scheduled; muted surface when off.
    val cardBg = if (off) colors.surfaceContainerLow else kindColors.container
    val titleColor = if (off) colors.onSurface else kindColors.content
    val secondaryColor = if (off) colors.onSurfaceVariant else kindColors.content.copy(alpha = 0.72f)
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .then(if (off) Modifier.alpha(0.7f) else Modifier)
            .pressScale(interaction, pressedScale = 0.98f),
        shape = RoundedCornerShape(corner),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        interactionSource = interaction,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppTokens.CardPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (off) {
                ExpressiveIconWell(
                    icon = Icons.Outlined.EventBusy,
                    containerColor = colors.surfaceContainerHighest,
                    contentColor = colors.onSurfaceVariant,
                )
            } else {
                // Stronger well on the tinted card so the icon still pops
                ExpressiveIconWell(
                    icon = kind.icon,
                    containerColor = kindColors.content.copy(alpha = 0.18f),
                    contentColor = kindColors.content,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    kind.label,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = titleColor,
                    maxLines = 1,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondaryColor,
                    maxLines = 1,
                )
            }
            if (off) {
                Text("No meeting", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            } else {
                Icon(
                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = secondaryColor,
                )
            }
        }
    }
}

/**
 * Everything on this screen comes from what the admin published (downloaded by the Midweek / Sunday / Field Service
 * sync) and from the signed-in person's link to a member. Nothing is made up.
 */
private sealed interface WeekSlot {
    data class On(val date: LocalDate) : WeekSlot
    /** No meeting that week; [reason] says so. */
    data class Off(val reason: String) : WeekSlot
}

private data class WeekRow(val kind: MeetingKind, val slot: WeekSlot)

private const val NOTHING_SCHEDULED = "Nothing scheduled this week"

private fun parseIso(iso: String): LocalDate? = try { LocalDate.parse(iso) } catch (_: Exception) { null }

/** The published meetings in the Monday-Sunday week of [weekStart], earliest first; one "Off" row when there are none. */
private fun slotsFor(items: List<SyncedItem>, weekStart: LocalDate): List<WeekSlot> {
    val days = items.mapNotNull { parseIso(it.date) }.filter { weekStartOf(it) == weekStart }.distinct().sorted()
    return if (days.isEmpty()) listOf(WeekSlot.Off(NOTHING_SCHEDULED)) else days.map { WeekSlot.On(it) }
}

private data class Assignment(
    val icon: ImageVector,
    val part: String,
    val kind: MeetingKind,
    val date: LocalDate,
    val duration: String?,
    val person: String?, // a family member's name; null = the user
    val role: String?,   // e.g. "Assistant", "Roving mic"
) {
    /** Who + role + which meeting; the date is shown by the group header. */
    val subtitle: String get() = listOfNotNull(person ?: "You", role, kind.label).joinToString(" · ")
}

/** One person-part of a downloaded meeting, before it is matched to the user or the family. */
private data class PartSlot(
    val icon: ImageVector,
    val part: String,
    val role: String?,
    val name: String,
    val memberId: String,
    val minutes: Int?,
)

/** Every part of [item] that has a person on it. [memberId] is blank when the admin typed a name instead of picking a member. */
private fun partsOf(kind: MeetingKind, item: SyncedItem): List<PartSlot> {
    val json = try { JSONObject(item.json) } catch (_: Exception) { return emptyList() }
    val out = ArrayList<PartSlot>()
    fun add(icon: ImageVector, part: String, role: String?, o: JSONObject, key: String, minutes: Int? = null) {
        val name = o.str(key)
        if (name.isNotEmpty()) out += PartSlot(icon, part, role, name, o.str(key + "Id"), minutes)
    }
    when (kind) {
        MeetingKind.Midweek -> {
            val opening = json.obj("opening")
            add(Icons.Outlined.Gavel, "Chairman", null, opening, "chairman")
            add(Icons.Outlined.VolunteerActivism, "Opening Prayer", null, opening, "prayer")
            val treasures = json.obj("treasures")
            val talk = treasures.obj("talk")
            add(Icons.Outlined.Mic, talk.str("title").ifEmpty { "Treasures Talk" }, null, talk, "conductor")
            val gems = treasures.obj("gems")
            add(Icons.Outlined.AutoStories, "Spiritual Gems", null, gems, "conductor")
            add(Icons.Outlined.AutoStories, "Spiritual Gems", "Roving mic", gems, "roving")
            add(Icons.AutoMirrored.Outlined.MenuBook, "Bible Reading", null, treasures.obj("reading"), "reader")
            json.objs("ministry").forEach { p ->
                val title = p.str("title").ifEmpty { "Ministry part" }
                add(Icons.Outlined.ChatBubbleOutline, title, null, p, "conductor", p.int("minutes"))
                add(Icons.Outlined.ChatBubbleOutline, title, "Assistant", p, "assistant", p.int("minutes"))
            }
            val living = json.obj("living")
            living.objs("parts").forEach { p ->
                val title = p.str("title").ifEmpty { "Living as Christians" }
                add(Icons.Outlined.Mic, title, null, p, "conductor", p.int("minutes"))
                add(Icons.Outlined.Mic, title, "Roving mic", p, "roving", p.int("minutes"))
            }
            val study = living.obj("bibleStudy")
            add(Icons.Outlined.School, "Congregation Bible Study", "Conductor", study, "conductor")
            add(Icons.Outlined.School, "Congregation Bible Study", "Reader", study, "reader")
            add(Icons.Outlined.School, "Congregation Bible Study", "Roving mic", study, "roving")
            add(Icons.Outlined.VolunteerActivism, "Closing Prayer", null, json.obj("closing"), "prayer")
        }
        MeetingKind.Sunday -> {
            add(Icons.Outlined.Gavel, "Chairman", null, json, "chairman")
            add(Icons.Outlined.Mic, "Public Talk", null, json.obj("talk"), "speaker", 30)
            val study = json.obj("study")
            add(Icons.Outlined.AutoStories, "Watchtower Reader", null, study, "reader")
            add(Icons.Outlined.AutoStories, "Watchtower Study", "Roving mic", study, "roving1")
            add(Icons.Outlined.AutoStories, "Watchtower Study", "Roving mic", study, "roving2")
        }
        MeetingKind.FieldService -> {
            add(Icons.AutoMirrored.Outlined.DirectionsWalk, "Field Service Conductor", null, json, "conductor")
            add(Icons.Outlined.VolunteerActivism, "Field Service Prayer", "Opening", json, "openingPrayer")
            add(Icons.Outlined.VolunteerActivism, "Field Service Prayer", "Closing", json, "closingPrayer")
        }
    }
    return out
}

private fun normName(s: String) = s.trim().lowercase()

/** Is this part [m]'s? By member id when the admin picked a member; by name for parts that only have a typed name. */
private fun PartSlot.isFor(m: Member): Boolean =
    if (memberId.isNotEmpty()) memberId == m.id else normName(name) == normName(m.name)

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

/**
 * Every part of the signed-in member ([me]) and of their [family], from [today] through the next [weeks] weeks, soonest first.
 * Empty until the admin has linked the person's email to a member.
 */
private fun upcomingAssignments(
    today: LocalDate,
    weeks: Int,
    items: Map<MeetingKind, List<SyncedItem>>,
    me: Member?,
    family: List<Member>,
): List<Assignment> {
    if (me == null) return emptyList()
    val end = weekStartOf(today).plusWeeks(weeks.toLong())
    val out = ArrayList<Assignment>()
    for ((kind, list) in items) for (item in list) {
        val date = parseIso(item.date) ?: continue
        if (date.isBefore(today) || !date.isBefore(end)) continue
        for (p in partsOf(kind, item)) {
            val person: String? = if (p.isFor(me)) null else (family.firstOrNull { p.isFor(it) }?.name ?: continue)
            out += Assignment(
                icon = p.icon,
                part = p.part,
                kind = kind,
                date = date,
                duration = p.minutes?.let { "$it min" },
                person = person,
                role = p.role,
            )
        }
    }
    return out.sortedBy { it.date }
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val feedback = rememberAppFeedback()
    var refreshing by remember { mutableStateOf(false) }
    val pullRefreshState = rememberPullToRefreshState()

    // Selected week (Monday), stored as epoch day so it survives rotation.
    var weekStartDay by rememberSaveable { mutableLongStateOf(weekStartOf(LocalDate.now()).toEpochDay()) }
    var showPicker by rememberSaveable { mutableStateOf(false) }
    val weekStart = LocalDate.ofEpochDay(weekStartDay)
    val today = remember { LocalDate.now() }
    val thisWeekDay = remember { weekStartOf(today).toEpochDay() }
    var weeksShown by rememberSaveable { mutableIntStateOf(WEEKS_PER_PAGE) }
    var filter by rememberSaveable { mutableIntStateOf(0) } // 0 = All, 1 = Yours, 2 = Family

    // The published schedules, the members list and who this phone's user is. All read from the synced copies.
    val midweek = MidweekSyncRepository.schedules
    val sunday = SundaySyncRepository.schedules
    val fieldService = FieldServiceSyncRepository.schedules
    val itemsByKind = remember(midweek, sunday, fieldService) {
        mapOf(
            MeetingKind.Midweek to midweek.flatMap { it.items },
            MeetingKind.FieldService to fieldService.flatMap { it.items },
            MeetingKind.Sunday to sunday.flatMap { it.items },
        )
    }
    val members = MembersSyncRepository.members
    val linkedId = AccountRepository.linkedMemberId
    val me = members.firstOrNull { it.id == linkedId }
    val family = remember(members, me) {
        me?.takeIf { it.familyId.isNotEmpty() }
            ?.let { m -> members.filter { it.familyId == m.familyId && it.id != m.id } }
            .orEmpty()
    }
    val weekRows = remember(weekStart, itemsByKind) {
        MeetingKind.entries.flatMap { kind -> slotsFor(itemsByKind[kind].orEmpty(), weekStart).map { WeekRow(kind, it) } }
    }

    // Pull down = the same sync as app open (1 read per type when nothing changed).
    fun refresh() {
        if (refreshing) return
        scope.launch {
            refreshing = true
            var failed = false
            val steps = listOf<suspend () -> Unit>(
                { MidweekSyncRepository.sync() },
                { SundaySyncRepository.sync() },
                { FieldServiceSyncRepository.sync() },
                { MembersSyncRepository.sync() },
                { AccountRepository.refresh() },
            )
            for (step in steps) {
                try { step() } catch (e: Exception) { failed = true; CrashReporter.record("MeetingsRefresh", e, "Refresh failed") }
            }
            if (failed) Toast.makeText(context, "Couldn't refresh. Check your connection.", Toast.LENGTH_SHORT).show()
            refreshing = false
        }
    }

    Scaffold(
        topBar = { StudyTopBar(title = "Meetings") },
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = ::refresh,
            state = pullRefreshState,
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            indicator = {
                // M3 Expressive morphing LoadingIndicator, same as Home, People and Members.
                PullRefreshLoadingIndicator(
                    state = pullRefreshState,
                    isRefreshing = refreshing,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            },
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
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

                    // Right: connected button group ‹ calendar + "This week" ›.
                    WeekSwitcher(
                        caption = weekCaption(weekStartDay, thisWeekDay),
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
                // Separate cards, like People: one per meeting, with a gap between them.
                Column(verticalArrangement = Arrangement.spacedBy(AppTokens.ItemGap)) {
                    weekRows.forEach { row ->
                        val kind = row.kind
                        when (val slot = row.slot) {
                            is WeekSlot.On -> MeetingCard(
                                kind = kind,
                                subtitle = dateHeader(slot.date),
                                onClick = {
                                    feedback.click()
                                    when (kind) {
                                        MeetingKind.Midweek -> onMidweekClick(slot.date)
                                        MeetingKind.FieldService -> onFieldServiceClick(slot.date)
                                        MeetingKind.Sunday -> onSundayClick(slot.date)
                                    }
                                },
                            )
                            is WeekSlot.Off -> MeetingCard(
                                kind = kind,
                                subtitle = slot.reason,
                                off = true,
                                onClick = { feedback.click() },
                            )
                        }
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

                val upcoming = remember(weeksShown, itemsByKind, me, family) { upcomingAssignments(today, weeksShown, itemsByKind, me, family) }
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
                    val signedInEmail = AccountRepository.email
                    AppEmptyState(
                        title = if (me == null) "Link your account" else "No upcoming assignments",
                        supporting = when {
                            me == null && signedInEmail == null ->
                                "Sign in with Google from your profile, then ask your admin to link your email to your name."
                            me == null -> "Ask your admin to link $signedInEmail to your name in the Members list."
                            filter == 1 -> "Nothing assigned to you"
                            filter == 2 -> if (family.isEmpty()) "You aren't in a family yet" else "Nothing assigned to your family"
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
                                            a.duration?.let { duration ->
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                ) {
                                                    Text(
                                                        text = duration,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    )
                                                }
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
