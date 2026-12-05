@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.schedy.ui.meetings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
// type, theme surfaces. No dropdowns or extra controls.
// Names and parts are SAMPLE data until real schedules are wired in.
// ─────────────────────────────────────────────────────────────────────────────

private val SectionTeal = Color(0xFF3C7F8B)    // దేవుని వాక్యంలో ఉన్న సంపద
private val SectionAmber = Color(0xFFC18626)   // చక్కగా సువార్త ప్రకటిద్దాం
private val SectionCrimson = Color(0xFF942926) // మన క్రైస్తవ జీవితం

/** Section colour for text: a bit darker on light surfaces, lighter on dark ones, so it stays readable. */
@Composable
private fun Color.forText(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) lerp(this, Color.White, 0.38f)
    else lerp(this, Color.Black, 0.22f)

/** One line of the program. [note] = scriptures / study point / reader, shown small under the title. */
private data class MwPart(
    val title: String,
    val minutes: Int? = null,
    val assignee: String = "",
    val note: String = "",
    val number: Int? = null,
    val song: Boolean = false,
)

private data class MwSection(val title: String, val color: Color, val parts: List<MwPart>)

private data class MwWeek(
    val chapters: String,
    val opening: List<MwPart>,
    val sections: List<MwSection>,
    val closing: List<MwPart>,
)

private fun sampleWeek(date: LocalDate): MwWeek {
    val books = listOf("సామెతలు 1-3", "సామెతలు 4-6", "కీర్తనలు 90-91", "యెషయా 40-41", "మత్తయి 5-6")
    val readings = listOf("సామె 3:1-18", "సామె 4:10-27", "కీర్త 91:1-16", "యెష 40:21-31", "మత్త 6:1-15")
    val talks = listOf(
        "యెహోవా మీద పూర్తి నమ్మకం ఉంచండి",
        "మీ హృదయాన్ని కాపాడుకోండి",
        "యెహోవా మనకు ఆశ్రయం",
        "అలసిపోయిన వాళ్లకు యెహోవా బలం ఇస్తాడు",
        "రాజ్యానికే మొదటి స్థానం ఇవ్వండి",
    )
    val weekNo = Math.floorDiv(date.toEpochDay(), 7L).toInt()
    val w = Math.floorMod(weekNo, books.size)
    fun song(salt: Int) = 1 + Math.floorMod(weekNo * 7 + salt * 37, 158)
    fun sisters(a: Int, b: Int) = "${pick(Sisters, date, a)} / ${pick(Sisters, date, b)}"
    val chairman = pick(Brothers, date, 0)

    return MwWeek(
        chapters = books[w],
        opening = listOf(
            MwPart("పాట ${song(1)}, ప్రార్థన", assignee = pick(Brothers, date, 1), song = true),
            MwPart("ఆరంభ మాటలు", 1, chairman),
        ),
        sections = listOf(
            MwSection(
                "దేవుని వాక్యంలో ఉన్న సంపద", SectionTeal,
                listOf(
                    MwPart(talks[w], 10, pick(Brothers, date, 2), number = 1),
                    MwPart("దేవుని వాక్యంలో రత్నాలు", 10, pick(Brothers, date, 3), number = 2),
                    MwPart("బైబిలు పఠనం", 4, pick(Brothers, date, 4), "${readings[w]} (పాఠం ${1 + Math.floorMod(w * 3, 20)})", number = 3),
                ),
            ),
            MwSection(
                "చక్కగా సువార్త ప్రకటిద్దాం", SectionAmber,
                listOf(
                    MwPart("సంభాషణ మొదలుపెట్టడం", 3, sisters(0, 1), "ఇంటింటి పరిచర్య (పాఠం 1)", number = 4),
                    MwPart("మళ్లీ కలవడం", 4, sisters(2, 3), "అనియత సాక్ష్యం (పాఠం 9)", number = 5),
                    MwPart("శిష్యుల్ని చేయడం", 5, sisters(4, 5), "(పాఠం 12)", number = 6),
                ),
            ),
            MwSection(
                "మన క్రైస్తవ జీవితం", SectionCrimson,
                listOf(
                    MwPart("పాట ${song(2)}", song = true),
                    MwPart("స్థానిక అవసరాలు", 15, pick(Brothers, date, 5), number = 7),
                    MwPart("సంఘ బైబిలు అధ్యయనం", 30, pick(Brothers, date, 1), "చదివేవారు: ${pick(Brothers, date, 3)}", number = 8),
                ),
            ),
        ),
        closing = listOf(
            MwPart("ముగింపు మాటలు", 3, chairman),
            MwPart("పాట ${song(3)}, ప్రార్థన", assignee = pick(Brothers, date, 2), song = true),
        ),
    )
}

/** "DECEMBER 8-14", or "DECEMBER 29 – JANUARY 4" when the week crosses a month. */
private fun weekRange(date: LocalDate): String {
    val locale = Locale.getDefault()
    val mon = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val sun = mon.plusDays(6)
    fun month(d: LocalDate) = d.month.getDisplayName(TextStyle.FULL, locale).uppercase(locale)
    return if (mon.month == sun.month) "${month(mon)} ${mon.dayOfMonth}-${sun.dayOfMonth}"
    else "${month(mon)} ${mon.dayOfMonth} – ${month(sun)} ${sun.dayOfMonth}"
}

/** Opened from the Midweek meeting row on the Meetings tab: the program for [date]. */
@Composable
fun MidweekMeetingScreen(date: LocalDate = LocalDate.now(), onBack: () -> Unit) {
    val week = remember(date) { sampleWeek(date) }
    val c = MaterialTheme.colorScheme

    Scaffold(
        topBar = {
            StudyTopBar(
                title = "Midweek",
                navigationIcon = { ExpressiveBackButton(onClick = onBack) },
            )
        },
        containerColor = c.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppTokens.ScreenMargin)
                .padding(top = 4.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Week header, as printed at the top of each workbook week.
            Column(Modifier.padding(horizontal = 4.dp).revealOnEnter(index = 0, playOnceKey = "mw4-head")) {
                Text(weekRange(date), style = MaterialTheme.typography.labelLargeEmphasized, color = c.primary)
                Text(week.chapters, style = MaterialTheme.typography.headlineSmallEmphasized, color = c.onSurface)
            }

            Plain(week.opening, revealIndex = 1)
            week.sections.forEachIndexed { i, section -> Section(section, revealIndex = i + 2) }
            Plain(week.closing, revealIndex = 5)
        }
    }
}

/** Opening / closing block: a plain rounded card, no header. */
@Composable
private fun Plain(parts: List<MwPart>, revealIndex: Int) {
    Surface(
        shape = RoundedCornerShape(AppTokens.GroupOuter),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().revealOnEnter(index = revealIndex, playOnceKey = "mw4-$revealIndex"),
    ) {
        PartList(parts, accent = null)
    }
}

/** Workbook section: a separate solid colour heading bar, then its own card of parts below. */
@Composable
private fun Section(section: MwSection, revealIndex: Int) {
    Column(
        Modifier.fillMaxWidth().revealOnEnter(index = revealIndex, playOnceKey = "mw4-$revealIndex"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(AppTokens.GroupOuter),
            color = section.color,
            contentColor = Color.White,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                section.title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
        Surface(
            shape = RoundedCornerShape(AppTokens.GroupOuter),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            PartList(section.parts, accent = section.color)
        }
    }
}

@Composable
private fun PartList(parts: List<MwPart>, accent: Color?) {
    Column(Modifier.padding(vertical = 4.dp)) {
        parts.forEachIndexed { i, part ->
            if (i > 0) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            PartLine(part, accent)
        }
    }
}

/**
 * One program line, workbook style:
 *   1. Title (10 ని.)
 *      note (scripture / study point)
 *      Assignee
 */
@Composable
private fun PartLine(part: MwPart, accent: Color?) {
    val c = MaterialTheme.colorScheme
    val numberColor = accent?.forText() ?: c.primary
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        // Fixed-width lead so titles line up: part number, music note for songs, nothing otherwise.
        Row(Modifier.width(28.dp)) {
            when {
                part.number != null -> Text(
                    "${part.number}.",
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = numberColor,
                )
                part.song -> Icon(
                    Icons.Outlined.MusicNote,
                    contentDescription = null,
                    tint = numberColor,
                    modifier = Modifier.padding(top = 1.dp).size(18.dp),
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                buildString {
                    append(part.title)
                    if (part.minutes != null) append(" (${part.minutes} ని.)")
                },
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = c.onSurface,
            )
            if (part.note.isNotBlank()) {
                Text(part.note, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            }
            if (part.assignee.isNotBlank()) {
                Spacer(Modifier.size(2.dp))
                Text(part.assignee, style = MaterialTheme.typography.bodyMedium, color = numberColor)
            }
        }
    }
}
