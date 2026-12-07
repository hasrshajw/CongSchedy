@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.schedy.ui.meetings

import android.content.Intent
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.Gavel
import android.widget.Toast
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.style.TextDecoration
import java.time.temporal.IsoFields
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.harsha.schedy.services.FloatingBubbleService
import com.harsha.schedy.ui.theme.rememberAppFeedback
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.layout
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.foundation.layout.height
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.harsha.schedy.ui.components.ExpressiveBackButton
import com.harsha.schedy.ui.components.StudyTopBar
import com.harsha.schedy.ui.theme.AppTokens
import com.harsha.schedy.ui.theme.revealOnEnter
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.rememberCoroutineScope
import com.harsha.schedy.telemetry.CrashReporter
import kotlinx.coroutines.launch
import com.harsha.schedy.data.MidweekSchedule
import com.harsha.schedy.data.MidweekSyncRepository
import com.harsha.schedy.data.MidweekWeek
import org.json.JSONArray
import org.json.JSONObject

// ─────────────────────────────────────────────────────────────────────────────
// Midweek meeting page, laid out like the printed Life and Ministry workbook:
//
//   DECEMBER 8-14
//   సామెతలు 1-3                       ← week header
//   ┌ Song · Prayer · Opening comments ┐
//   (█████ దేవుని వాక్యంలో ఉన్న సంపద █████)  ← separate solid colour bar
//   ┌ 1. Talk title (10 ని.)            ┐  ← parts card below it
//   │    Assignee                       │
//   └───────────────────────────────────┘
//   … three sections, then concluding comments · song · prayer.
//
// Material 3 Expressive only in the finish: rounded section cards, emphasized
// type, theme surfaces.
//
// Normal mode: number, title and name only; tap a part to open its dropdown
// (scriptures, study point, material links, reader, roving) and a Notes button
// (future: opens that part's note page, like Assembly notes). Links open in
// JW Library when installed, otherwise the browser.
//
// Chairman mode (top bar) is for timers only: each timed part gets a "▶ 10m" button, a timer bar
// slides up at the bottom (countdown → overtime, or a free count-up timer), the
// screen stays awake, and a floating bubble shows the time over JW Library.
// Content comes only from the published schedules downloaded from Firestore (MidweekSyncRepository);
// when nothing was downloaded for the week the page shows "No data found".
// ─────────────────────────────────────────────────────────────────────────────

private val SectionTeal = Color(0xFF3C7F8B)    // దేవుని వాక్యంలో ఉన్న సంపద
private val SectionAmber = Color(0xFFC18626)   // చక్కగా సువార్త ప్రకటిద్దాం
private val SectionCrimson = Color(0xFF942926) // మన క్రైస్తవ జీవితం

/** Section colour for text: a bit darker on light surfaces, lighter on dark ones, so it stays readable. */
@Composable
private fun Color.forText(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) lerp(this, Color.White, 0.38f)
    else lerp(this, Color.Black, 0.22f)

/**
 * One detail line inside a part's dropdown. [url] opens in JW Library when it is installed
 * (it handles jw.org / wol.jw.org links), otherwise in the browser. People (reader, roving) have no url.
 */
internal data class MwDetail(val kind: DetailKind, val text: String, val url: String? = null)

internal enum class DetailKind { Scripture, Study, Material, Person, Question }

/** One line of the program: number + title + assignee always; [details] in the dropdown. */
internal data class MwPart(
    val title: String,
    val minutes: Int? = null,
    val assignee: String = "",
    val details: List<MwDetail> = emptyList(),
    val number: Int? = null,
    val song: Boolean = false,
    val icon: ImageVector? = null, // lead icon for un-numbered lines (chairman, prayer)
    val body: List<MwSpan> = emptyList(), // workbook-style description (see MwSection.workbook)
)

/** A run of text in a workbook-style body. Blue when it is a [link] or has a [url] (tap opens it). */
internal data class MwSpan(
    val text: String,
    val url: String? = null,
    val link: Boolean = false,
    val italic: Boolean = false,
)

/** [workbook] = printed-workbook look: divider under the heading, no card, title + "(N ని.) body" per part. */
internal data class MwSection(
    val title: String,
    val color: Color,
    val icon: ImageVector,
    val parts: List<MwPart>,
    val workbook: Boolean = false,
)

private data class MwWeek(
    val chapters: String,
    val opening: List<MwPart>,
    val sections: List<MwSection>,
    val closing: List<MwPart>,
)

// ── Real data: the week comes only from the schedules downloaded from Firestore ──

private fun JSONObject.str(key: String): String = if (isNull(key)) "" else optString(key).trim()
private fun JSONObject.int(key: String): Int? = if (isNull(key)) null else optInt(key).takeIf { it > 0 }
private fun JSONObject.obj(key: String): JSONObject = optJSONObject(key) ?: JSONObject()

private fun mondayOf(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

private fun parseDate(iso: String): LocalDate? = try { LocalDate.parse(iso) } catch (_: Exception) { null }

/**
 * The published week for [date] (same Monday-to-Sunday week), or null when nothing was downloaded for it.
 * An exact date match wins over another day of the same week.
 */
private fun findWeek(schedules: List<MidweekSchedule>, date: LocalDate): MidweekWeek? {
    val weeks = schedules.flatMap { it.weeks }
    val monday = mondayOf(date)
    return weeks.firstOrNull { parseDate(it.date) == date }
        ?: weeks.firstOrNull { parseDate(it.date)?.let(::mondayOf) == monday }
}

/** "name" + optional second line, e.g. "రోవింగ్: name". Blank values are left out. */
private fun names(vararg lines: Pair<String?, String>): String =
    lines.filter { it.second.isNotBlank() }
        .joinToString("\n") { (label, name) -> if (label == null) name else "$label: $name" }

private fun songTitle(n: Int?) = if (n != null) "పాట $n" else "పాట"

/** Builds the page model from one downloaded week document (see the admin page for the field layout). */
private fun buildWeek(w: MidweekWeek): MwWeek {
    val d = try { JSONObject(w.json) } catch (_: Exception) { JSONObject() }
    val opening = d.obj("opening")
    val treasures = d.obj("treasures")
    val talk = treasures.obj("talk")
    val gems = treasures.obj("gems")
    val reading = treasures.obj("reading")
    val living = d.obj("living")
    val bibleStudy = living.obj("bibleStudy")
    val closing = d.obj("closing")
    val chairman = opening.str("chairman")

    var number = 3                                   // parts 1-3 are the Treasures parts
    val ministry = d.optJSONArray("ministry") ?: JSONArray()
    val ministryParts = (0 until ministry.length()).mapNotNull { ministry.optJSONObject(it) }.map { p ->
        val assignee = listOf(p.str("conductor"), p.str("assistant")).filter { it.isNotEmpty() }.joinToString(" / ")
        MwPart(p.str("title"), p.int("minutes"), assignee, number = ++number)
    }
    val livingArr = living.optJSONArray("parts") ?: JSONArray()
    val livingParts = (0 until livingArr.length()).mapNotNull { livingArr.optJSONObject(it) }.map { p ->
        MwPart(
            p.str("title"), p.int("minutes"),
            names(null to p.str("conductor"), "రోవింగ్" to p.str("roving")),
            number = ++number,
        )
    }

    return MwWeek(
        chapters = d.str("chapters").ifEmpty { w.chapters },
        opening = listOf(
            MwPart("చైర్మన్", assignee = chairman),
            MwPart(songTitle(opening.int("song")), song = true),
            MwPart("ప్రార్థన", assignee = opening.str("prayer")),
            MwPart("ఆరంభ మాటలు", 1, chairman),
        ),
        sections = listOf(
            MwSection(
                "దేవుని వాక్యంలో ఉన్న సంపద", SectionTeal, Icons.Outlined.Diamond,
                listOf(
                    MwPart(talk.str("title"), 10, talk.str("conductor"), number = 1),
                    MwPart(
                        "దేవుని వాక్యంలో రత్నాలు", 10,
                        names(null to gems.str("conductor"), "రోవింగ్" to gems.str("roving")),
                        number = 2,
                    ),
                    MwPart("బైబిలు పఠనం", 4, reading.str("reader"), number = 3),
                ),
                workbook = true,
            ),
            MwSection("చక్కగా సువార్త ప్రకటిద్దాం", SectionAmber, Icons.Outlined.Eco, ministryParts, workbook = true),
            MwSection(
                "మన క్రైస్తవ జీవితం", SectionCrimson, Icons.Outlined.VolunteerActivism,
                listOf(MwPart(songTitle(living.int("song")), song = true)) + livingParts + MwPart(
                    "సంఘ బైబిలు అధ్యయనం", 30,
                    names(
                        null to bibleStudy.str("conductor"),
                        "చదివేవారు" to bibleStudy.str("reader"),
                        "రోవింగ్" to bibleStudy.str("roving"),
                    ),
                    number = ++number,
                ),
                workbook = true,
            ),
        ),
        closing = listOf(
            MwPart("ముగింపు మాటలు", 3, chairman),
            MwPart(songTitle(closing.int("song")), song = true),
            MwPart("ప్రార్థన", assignee = closing.str("prayer")),
        ),
    )
}

internal val TeluguMonths = listOf(
    "జనవరి", "ఫిబ్రవరి", "మార్చి", "ఏప్రిల్", "మే", "జూన్",
    "జూలై", "ఆగస్టు", "సెప్టెంబరు", "అక్టోబరు", "నవంబరు", "డిసెంబరు",
)

/** "డిసెంబరు 7-13", or "డిసెంబరు 28 – జనవరి 3" when the week crosses a month. */
private fun weekRange(date: LocalDate): String {
    val mon = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val sun = mon.plusDays(6)
    fun month(d: LocalDate) = TeluguMonths[d.monthValue - 1]
    return if (mon.month == sun.month) "${month(mon)} ${mon.dayOfMonth}-${sun.dayOfMonth}"
    else "${month(mon)} ${mon.dayOfMonth} – ${month(sun)} ${sun.dayOfMonth}"
}

/**
 * Top of the page, like the printed workbook: big date, blue scripture, a rule, then one line
 * "♫ పాట 71, ప్రార్థన | ఆరంభ మాటలు (1 ని.)". Names sit under it in small type. In chairman mode the
 * opening remarks get their "▶ 1m" timer button.
 *
 * [opening] order (see buildWeek): chairman, song, prayer, opening remarks.
 */
/** Workbook blue for scripture, song numbers and links; lighter on dark surfaces for contrast. */
@Composable
internal fun workbookBlue(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFF9DB8EE) else Color(0xFF3B5E9E)

/** One person line: role icon, muted "label:" (optional) and the name in bold so it is the first thing you see. */
@Composable
internal fun LabeledName(label: String?, name: String, accent: Color, icon: ImageVector) {
    val c = MaterialTheme.colorScheme
    // "రోవింగ్: A / B": the names stack, the second one starting exactly under the first one.
    val names = if (label != null) name.split(" / ").map { it.trim() }.filter { it.isNotEmpty() } else emptyList()
    if (names.size > 1) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.padding(top = 4.dp).size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                "$label: ",
                style = MaterialTheme.typography.bodyLarge,
                lineHeight = 26.sp,
                color = c.onSurfaceVariant,
            )
            Column {
                names.forEach {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyLarge,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.onSurface,
                    )
                }
            }
        }
        return
    }
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.padding(top = 4.dp).size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            buildAnnotatedString {
                if (label != null) {
                    withStyle(SpanStyle(color = c.onSurfaceVariant, fontWeight = FontWeight.Normal)) { append("$label: ") }
                }
                withStyle(SpanStyle(color = c.onSurface, fontWeight = FontWeight.Bold)) { append(name) }
            },
            style = MaterialTheme.typography.bodyLarge,
            lineHeight = 26.sp,
        )
    }
}

/** An assignee string ("name" or "name\nరోవింగ్: name") as stacked [LabeledName] lines. */
@Composable
internal fun NameLines(assignee: String, accent: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        assignee.split("\n").filter { it.isNotBlank() }.forEach { line ->
            val sep = line.indexOf(": ")
            val label = if (sep > 0) line.substring(0, sep) else null
            val value = if (sep > 0) line.substring(sep + 2) else line
            LabeledName(
                label, value, accent,
                when (label) {
                    "రోవింగ్" -> Icons.Outlined.Mic
                    "చదివేవారు" -> Icons.AutoMirrored.Outlined.MenuBook
                    else -> Icons.Outlined.Person
                },
            )
        }
    }
}

@Composable
private fun WorkbookClosing(closing: List<MwPart>, timing: Timing?) {
    val c = MaterialTheme.colorScheme
    val remarks = closing[0]
    val song = closing[1]
    val prayer = closing[2]
    val isTiming = timing != null && remarks.minutes != null && timing.activeLabel == timing.label(remarks)

    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        HorizontalDivider(thickness = 2.dp, color = c.outlineVariant)
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(remarks.title) }
                    if (remarks.minutes != null && timing == null) append(" (${remarks.minutes} ని.)")
                    append(" ")
                    withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) { append("|") }
                },
                style = MaterialTheme.typography.titleMedium,
                color = c.onSurface,
            )
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = c.onSurfaceVariant, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = workbookBlue())) { append(song.title) }
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(", ${prayer.title}") }
                },
                style = MaterialTheme.typography.titleMedium,
                color = c.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (timing != null && remarks.minutes != null) {
                Spacer(Modifier.width(8.dp))
                PartTimerButton(remarks.minutes, isTiming, c.primary) { timing.onTime(remarks) }
            }
        }
        if (prayer.assignee.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            LabeledName(prayer.title, prayer.assignee, c.onSurfaceVariant, Icons.Outlined.Person)
        }
    }
}

@Composable
private fun WorkbookHeader(date: LocalDate, chapters: String, opening: List<MwPart>, timing: Timing?) {
    val c = MaterialTheme.colorScheme
    val chairman = opening[0]
    val song = opening[1]
    val prayer = opening[2]
    val remarks = opening[3]
    val isTiming = timing != null && remarks.minutes != null && timing.activeLabel == timing.label(remarks)

    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        Text(
            weekRange(date),
            style = MaterialTheme.typography.headlineMediumEmphasized,
            fontWeight = FontWeight.Bold,
            color = c.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            chapters,
            style = MaterialTheme.typography.titleMediumEmphasized,
            fontWeight = FontWeight.Bold,
            color = workbookBlue(),
        )
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(thickness = 2.dp, color = c.outlineVariant)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = c.onSurfaceVariant, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = workbookBlue())) { append(song.title) }
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(", ${prayer.title}") }
                    append(" ")
                    withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) { append("|") }
                    append(" ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(remarks.title) }
                    if (remarks.minutes != null && timing == null) append(" (${remarks.minutes} ని.)")
                },
                style = MaterialTheme.typography.titleMedium,
                lineHeight = 28.sp,
                color = c.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (timing != null && remarks.minutes != null) {
                Spacer(Modifier.width(8.dp))
                PartTimerButton(remarks.minutes, isTiming, c.primary) { timing.onTime(remarks) }
            }
        }
        // Chairman, then the prayer on its own line below.
        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            chairman.assignee.takeIf { it.isNotBlank() }?.let {
                LabeledName(chairman.title, it, c.onSurfaceVariant, Icons.Outlined.Person)
            }
            prayer.assignee.takeIf { it.isNotBlank() }?.let {
                LabeledName(prayer.title, it, c.onSurfaceVariant, Icons.Outlined.Person)
            }
        }
    }
}

/** Opened from the Midweek meeting row on the Meetings tab: the program for [date]. */
@Composable
fun MidweekMeetingScreen(
    date: LocalDate = LocalDate.now(),
    onBack: () -> Unit,
    // Future: open the part's note page (like Assembly notes). Null = not built yet → "coming soon".
    onOpenNotes: ((noteTitle: String) -> Unit)? = null,
    // Future: titles that already have a note, so those parts show a dot.
    notedTitles: Set<String> = emptySet(),
) {
    // Only what was downloaded from Firestore (published schedules). Null = nothing for this week.
    val schedules = MidweekSyncRepository.schedules
    val week = remember(date, schedules) { findWeek(schedules, date)?.let(::buildWeek) }
    LaunchedEffect(Unit) { MidweekSyncRepository.syncInBackground() }   // 1 read when nothing changed

    // Pull down = the same sync the app runs on open (1 read of the version doc; more only if it changed).
    val scope = rememberCoroutineScope()
    var refreshing by remember { mutableStateOf(false) }
    fun refresh() {
        if (refreshing) return
        scope.launch {
            refreshing = true
            try { MidweekSyncRepository.sync() }
            catch (e: Exception) {
                CrashReporter.record("MidweekSync", e, "Midweek refresh failed")
                Toast.makeText(context, "Couldn't refresh. Check your connection.", Toast.LENGTH_SHORT).show()
            } finally { refreshing = false }
        }
    }
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    val view = LocalView.current
    val feedback = rememberAppFeedback()
    LaunchedEffect(Unit) { MeetingTimer.attach(context) }   // lets the timer vibrate at zero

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
        openNotes = { part ->
            feedback.click()
            val title = midweekNoteTitle(date, part)
            if (onOpenNotes != null) onOpenNotes(title)
            else Toast.makeText(context, "Meeting notes are coming soon", Toast.LENGTH_SHORT).show()
        },
        hasNote = { part -> midweekNoteTitle(date, part) in notedTitles },
    )

    Scaffold(
        topBar = {
            StudyTopBar(
                title = "Midweek",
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
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = ::refresh,
            modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
        ) {
            if (week == null) {
                // Scrollable so the pull-down gesture works on the empty page too.
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = AppTokens.ScreenMargin),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "No data found",
                        style = MaterialTheme.typography.titleMedium,
                        color = c.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        // The list runs BEHIND the curved timer bar, so the bar's rounded top corners show the list.
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = AppTokens.ScreenMargin)
                        // The bar's height is added here so the last part can still scroll fully above it.
                        .padding(
                            top = 4.dp,
                            // Timer bar height (it already includes the nav-bar inset); without the bar, the nav inset.
                            bottom = 40.dp + if (chairman) padding.calculateBottomPadding()
                            else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                        ),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    // Week header, as printed at the top of each workbook week.
                    Box(Modifier.revealOnEnter(index = 0, playOnceKey = "mw4-head")) {
                        WorkbookHeader(date, week.chapters, week.opening, timing)
                    }

                    week.sections.forEachIndexed { i, section -> Section(section, revealIndex = i + 2, timing = timing, actions = actions) }
                    Box(Modifier.revealOnEnter(index = 5, playOnceKey = "mw4-5")) {
                        WorkbookClosing(week.closing, timing)
                    }
                }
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

/** Link / notes callbacks handed down to every line. */
internal class MwActions(
    val openLink: (String) -> Unit,
    val openNotes: (MwPart) -> Unit,
    val hasNote: (MwPart) -> Boolean,
)

/**
 * Title of a part's note, stable per week (like Assembly notes use the talk title):
 * "Midweek 2026-12-07 · 1. Talk title". The Monday of the week keeps it the same all week.
 */
private fun midweekNoteTitle(date: LocalDate, part: MwPart): String {
    val mon = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return "Midweek $mon · ${part.number?.let { "$it. " } ?: ""}${part.title}"
}

/** "Notes" pill at the bottom of a part's dropdown; future: opens that part's note page. */
@Composable
private fun NotesButton(hasNote: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = c.secondaryContainer,
        contentColor = c.onSecondaryContainer,
        modifier = Modifier.padding(top = 4.dp),
    ) {
        Row(
            Modifier.padding(start = 12.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(if (hasNote) "Open notes" else "Take notes", style = MaterialTheme.typography.labelLargeEmphasized)
        }
    }
}

/** Chairman-mode hooks handed to each line (null when chairman mode is off). */
internal class Timing(
    val activeLabel: String,
    val label: (MwPart) -> String,
    val onTime: (MwPart) -> Unit,
)

/** Small on/off pill for the top bar (Bubble / Chairman). Shows a lock while pinned on. */
@Composable
internal fun ModeChip(label: String, checked: Boolean, onClick: () -> Unit, locked: Boolean = false) {
    FilterChip(
        selected = checked,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelLargeEmphasized) },
        leadingIcon = if (checked) {
            {
                Icon(
                    if (locked) Icons.Outlined.Lock else Icons.Outlined.Check,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            }
        } else null,
        shape = CircleShape,
    )
}

/** Opening / closing block: a plain rounded card, no header. */
@Composable
internal fun Plain(parts: List<MwPart>, revealIndex: Int, timing: Timing?, actions: MwActions, keyPrefix: String = "mw4") {
    Surface(
        shape = RoundedCornerShape(AppTokens.GroupOuter),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().revealOnEnter(index = revealIndex, playOnceKey = "$keyPrefix-$revealIndex"),
    ) {
        PartList(parts, accent = null, timing = timing, actions = actions)
    }
}

/** Workbook section: icon tile + coloured title, then its own card of parts below. */
@Composable
internal fun Section(
    section: MwSection, revealIndex: Int, timing: Timing?, actions: MwActions, keyPrefix: String = "mw4",
    showIcon: Boolean = true,
) {
    Column(
        Modifier.fillMaxWidth().revealOnEnter(index = revealIndex, playOnceKey = "$keyPrefix-$revealIndex"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Workbook heading: coloured icon tile + large title in the section colour.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showIcon) {
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(6.dp)).background(section.color),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(section.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(14.dp))
            }
            Text(
                section.title,
                style = MaterialTheme.typography.titleLargeEmphasized,
                fontWeight = FontWeight.Bold,
                color = section.color.forText(),
                modifier = Modifier.weight(1f),
            )
        }
        if (section.workbook) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                section.parts.forEach { WorkbookPart(it, section.color, timing, actions) }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(AppTokens.GroupOuter),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                PartList(section.parts, accent = section.color, timing = timing, actions = actions)
            }
        }
    }
}

/**
 * Printed-workbook part: bold section-colour title with its duration ("4. మొదటిసారి మాట్లాడేటప్పుడు (3 ని.)"),
 * then the assignee in small type. Chairman mode only adds the "▶ 3m" timer button to the title row.
 */
@Composable
internal fun WorkbookPart(part: MwPart, accent: Color, timing: Timing?, actions: MwActions) {
    val c = MaterialTheme.colorScheme
    val titleColor = accent.forText()
    if (part.song) {
        // "♫ పాట 161"
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = c.onSurfaceVariant, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Text(part.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = workbookBlue())
        }
        return
    }
    val isTiming = timing != null && part.minutes != null && timing.activeLabel == timing.label(part)
    val rowTint by animateColorAsState(
        if (isTiming) accent.copy(alpha = 0.10f) else Color.Transparent,
        MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "mwWorkbookTiming",
    )
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(rowTint)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Duration sits at the end of the title line: "1. Title (10 ని.)".
            Text(
                buildAnnotatedString {
                    append((part.number?.let { "$it. " } ?: "") + part.title)
                    if (part.minutes != null && timing == null) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Normal)) { append(" (${part.minutes} ని.)") }
                    }
                },
                style = MaterialTheme.typography.titleMediumEmphasized,
                fontWeight = FontWeight.Bold,
                lineHeight = 28.sp,
                color = titleColor,
                modifier = Modifier.weight(1f),
            )
            if (timing != null && part.minutes != null) {
                Spacer(Modifier.width(8.dp))
                PartTimerButton(part.minutes, isTiming, accent) { timing.onTime(part) }
            }
        }
        if (part.assignee.isNotBlank()) {
            Box(Modifier.padding(start = 4.dp, top = 2.dp)) { NameLines(part.assignee, titleColor) }
        }
    }
}

@Composable
private fun PartList(parts: List<MwPart>, accent: Color?, timing: Timing?, actions: MwActions) {
    Column(Modifier.padding(vertical = 4.dp)) {
        parts.forEachIndexed { i, part ->
            if (i > 0) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            PartLine(part, accent, timing, actions)
        }
    }
}

/**
 * One program line, workbook style. Always shown:
 *        ┌ Title (10 ని.)              [▶ 10m] ⌄
 *   1.   ┤                                       ← number centred on the title + name block
 *        └ Assignee
 * Tap to open the dropdown (scriptures, study point, material, reader, roving); links open in
 * JW Library or the browser. Chairman mode does not change the dropdowns (it only adds the timer).
 */
@Composable
private fun PartLine(part: MwPart, accent: Color?, timing: Timing?, actions: MwActions) {
    val c = MaterialTheme.colorScheme
    val feedback = rememberAppFeedback()
    val numberColor = accent?.forText() ?: c.primary
    // Numbered parts always get a dropdown: it holds the Notes button even when there are no details.
    val canNote = part.number != null
    val hasDetails = part.details.isNotEmpty() || canNote
    var open by rememberSaveable(part.title, part.number) { mutableStateOf(false) }
    val expanded = hasDetails && open
    val isTiming = timing != null && part.minutes != null && timing.activeLabel == timing.label(part)
    val rowTint by animateColorAsState(
        if (isTiming) (accent ?: c.primary).copy(alpha = 0.10f) else Color.Transparent,
        MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "mwTimingRow",
    )
    val arrow by animateFloatAsState(
        if (expanded) 180f else 0f,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "mwArrow",
    )

    Column(
        Modifier
            .fillMaxWidth()
            .background(rowTint)
            .then(
                if (hasDetails) {
                    Modifier.clickable { feedback.select(); open = !open }
                } else Modifier,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Fixed-width lead, vertically centred on the part: number, music note for songs, or empty.
            Box(Modifier.width(28.dp)) {
                when {
                    part.number != null -> Text(
                        "${part.number}.",
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = numberColor,
                    )
                    part.song || part.icon != null -> Icon(
                        part.icon ?: Icons.Outlined.MusicNote,
                        contentDescription = null,
                        tint = numberColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    buildString {
                        append(part.title)
                        if (part.minutes != null && timing == null) append(" (${part.minutes} ని.)")
                    },
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = c.onSurface,
                )
                if (part.assignee.isNotBlank()) {
                    NameLines(part.assignee, numberColor)
                }
                if (canNote && actions.hasNote(part)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = MaterialShapes.Cookie9Sided.toShape(), color = c.primary, modifier = Modifier.size(10.dp)) {}
                        Spacer(Modifier.width(6.dp))
                        Text("Notes", style = MaterialTheme.typography.labelSmall, color = c.primary)
                    }
                }
            }
            if (timing != null && part.minutes != null) {
                Spacer(Modifier.width(8.dp))
                PartTimerButton(part.minutes, isTiming, accent ?: c.primary) { timing.onTime(part) }
            }
            if (hasDetails) {
                Icon(
                    Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Hide details" else "Show details",
                    tint = c.onSurfaceVariant,
                    modifier = Modifier.padding(start = 6.dp).size(22.dp).rotate(arrow),
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(
                Modifier.padding(start = 28.dp, top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                part.details.forEach { DetailLink(it, actions.openLink) }
                if (canNote) NotesButton(hasNote = actions.hasNote(part)) { actions.openNotes(part) }
            }
        }
    }
}

/** A dropdown line: tappable link (underlined, opens JW Library / browser) or a plain person line. */
@Composable
private fun DetailLink(detail: MwDetail, openLink: (String) -> Unit) {
    val c = MaterialTheme.colorScheme
    val icon = when (detail.kind) {
        DetailKind.Scripture -> Icons.AutoMirrored.Outlined.MenuBook
        DetailKind.Study -> Icons.Outlined.School
        DetailKind.Material -> Icons.Outlined.Link
        DetailKind.Person -> Icons.Outlined.Person
        DetailKind.Question -> Icons.AutoMirrored.Outlined.HelpOutline
    }
    val url = detail.url
    val color = if (url != null) c.primary else c.onSurfaceVariant
    Row(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .then(if (url != null) Modifier.clickable { openLink(url) } else Modifier)
            .padding(vertical = 4.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        // Icon stays beside the first line only (long questions wrap underneath, not beside it).
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.padding(top = 2.dp).size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            detail.text,
            style = MaterialTheme.typography.bodyMedium,
            color = color,
            textDecoration = if (url != null) TextDecoration.Underline else TextDecoration.None,
        )
        if (url != null) {
            Spacer(Modifier.width(4.dp))
            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "Open", tint = color, modifier = Modifier.padding(top = 3.dp).size(14.dp))
        }
    }
}

/** "▶ 10m" pill on each timed part in chairman mode; filled while that part is being timed. */
@Composable
private fun PartTimerButton(minutes: Int, active: Boolean, accent: Color, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(
        // Takes at most one title line of height in the layout (it may overhang a little, centred), so
        // switching Timer mode on never makes a row taller: spacing between titles/sections stays the same.
        modifier = Modifier.layout { measurable, constraints ->
            val p = measurable.measure(constraints)
            val h = minOf(p.height, 28.dp.roundToPx())
            layout(p.width, h) { p.place(0, (h - p.height) / 2) }
        },
        onClick = onClick,
        shape = CircleShape,
        color = if (active) accent else c.surfaceContainerHighest,
        contentColor = if (active) Color.White else c.onSurface,
    ) {
        Row(
            Modifier.padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                if (active) Icons.Outlined.Timer else Icons.Filled.PlayArrow,
                contentDescription = "Start timer",
                modifier = Modifier.size(16.dp),
            )
            Text("${minutes}m", style = MaterialTheme.typography.labelLargeEmphasized)
        }
    }
}

// ───────────────────────────── Timer bar ─────────────────────────────

/**
 * Bottom timer bar (chairman mode), built like the Person edit screen's save bar:
 * edge-to-edge, 32dp top corners, surfaceContainerLow, 8dp shadow, 16/12dp padding and
 * 56dp (medium) buttons. The state colour only tints the accents (chip, time, progress, play):
 *   READY → neutral · TIMING → primary · FREE → tertiary · OVERTIME → error.
 *
 *   ● TIMING                             ← status only
 *   04:32            [ ⟲ ]  [ ⏸ Pause ]  ← time, reset, play/pause (56dp)
 *   ~~~~~~~~~~~~~~~~~~~~~~~~~            ← wavy progress for part countdowns
 */
@Composable
internal fun TimerBar(state: MeetingTimer.State, onPlayPause: () -> Unit, onReset: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val accent by animateColorAsState(
        when {
            state.isOverrun -> c.error
            state.isFree -> c.tertiary
            state.active -> c.primary
            else -> c.outline
        },
        effects, label = "timerAccent",
    )
    val onAccent = when {
        state.isOverrun -> c.onError
        state.isFree -> c.onTertiary
        state.active -> c.onPrimary
        else -> c.surface
    }
    val pulse = rememberInfiniteTransition(label = "timerPulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "timerDot",
    )
    val status = when {
        state.isOverrun -> "OVERTIME"
        state.isFree -> if (state.running) "FREE" else "PAUSED"
        state.active -> if (state.running) "TIMING" else "PAUSED"
        else -> "READY"
    }
    val height = ButtonDefaults.MediumContainerHeight

    Surface(
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        color = c.surfaceContainerLow,
        shadowElevation = 8.dp,
    ) {
        Column(
            Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.isCountdown) {
                LinearWavyProgressIndicator(
                    progress = { if (state.isOverrun) 1f else state.progress },
                    color = accent,
                    trackColor = c.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = accent.copy(alpha = if (state.running) dotAlpha else 0.5f),
                            modifier = Modifier.size(8.dp),
                        ) {}
                        Spacer(Modifier.width(6.dp))
                        Text(status, style = MaterialTheme.typography.labelMediumEmphasized, color = accent)
                    }
                    Text(
                        (if (state.isOverrun) "+" else "") + state.displayTime,
                        style = MaterialTheme.typography.headlineLargeEmphasized.copy(fontFeatureSettings = "tnum"),
                        color = if (state.isOverrun) c.error else if (state.active) c.onSurface else c.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.width(12.dp))
                FilledTonalIconButton(
                    onClick = onReset,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(height),
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Reset")
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onPlayPause,
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                    modifier = Modifier.heightIn(min = height),
                    contentPadding = ButtonDefaults.contentPaddingFor(height),
                ) {
                    Icon(
                        if (state.running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.iconSizeFor(height)),
                    )
                    Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(height)))
                    Text(
                        if (state.running) "Pause" else if (state.active) "Resume" else "Start",
                        style = ButtonDefaults.textStyleFor(height),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
