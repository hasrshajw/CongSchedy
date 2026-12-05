@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package com.harsha.schedy.ui.meetings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.harsha.schedy.data.MeetingRepository
import com.harsha.schedy.ui.components.ExpressiveBackButton
import com.harsha.schedy.ui.components.ExpressiveGroupedList
import com.harsha.schedy.ui.components.GroupPos
import com.harsha.schedy.ui.components.StudyTopBar
import com.harsha.schedy.ui.components.rememberGroupShape
import com.harsha.schedy.ui.theme.AppTokens
import com.harsha.schedy.ui.theme.pressScale
import com.harsha.schedy.ui.theme.rememberAppFeedback
import com.harsha.schedy.ui.theme.revealOnEnter
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

// ─────────────────────────────────────────────────────────────────────────────
// Midweek meeting page — Material 3 Expressive.
//
//  • Hero card: weekday, date, Bible chapters for the week, time range and a
//    three-colour "program bar" showing how the hour is split between sections.
//  • Opening / closing: grouped rows (chairman, songs, prayers).
//  • Three sections, each with a cookie-shaped badge in its fixed colour
//    (teal / amber / crimson) and a connected group of part rows.
//  • Part rows: shaped number badge, assignee, clock time + duration pill.
//    Tap to expand scriptures, description, counsel point and roving.
//
// Names and parts are SAMPLE data until real schedules are wired in.
// ─────────────────────────────────────────────────────────────────────────────

private val SectionTeal = Color(0xFF3C7F8B)    // Treasures from God's Word
private val SectionAmber = Color(0xFFC18626)   // Apply Yourself to the Field Ministry
private val SectionCrimson = Color(0xFF942926) // Living as Christians

/** Readable variant of a fixed section colour: lifted toward white on dark surfaces. */
@Composable
private fun Color.onScheme(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) lerp(this, Color.White, 0.38f) else this

// ───────────────────────────── Model ─────────────────────────────

private data class MwPart(
    val title: String,
    val minutes: Int,
    val assignee: String,
    val icon: ImageVector,
    val scriptures: String = "",
    val description: String = "",
    val counsel: String = "",
    val roving: String = "",
    val song: String? = null, // set for song rows: the song number
) {
    val hasDetails: Boolean get() = scriptures.isNotBlank() || description.isNotBlank() || counsel.isNotBlank() || roving.isNotBlank()
}

private data class MwSection(
    val title: String,
    val color: Color?,          // null = neutral (opening / closing)
    val icon: ImageVector,
    val parts: List<MwPart>,
    val numbered: Boolean,
) {
    val minutes: Int get() = parts.sumOf { it.minutes }
}

private data class MwWeek(val chapters: String, val chairman: String, val sections: List<MwSection>)

private fun sampleWeek(date: LocalDate): MwWeek {
    val books = listOf("సామెతలు 1-3", "సామెతలు 4-6", "కీర్తనలు 90-91", "యెషయా 40-41", "మత్తయి 5-6")
    val readings = listOf("సామెతలు 3:1-18", "సామెతలు 4:10-27", "కీర్తనలు 91:1-16", "యెషయా 40:21-31", "మత్తయి 6:1-15")
    val talks = listOf(
        "యెహోవా మీద పూర్తి నమ్మకం ఉంచండి",
        "మీ హృదయాన్ని కాపాడుకోండి",
        "యెహోవా మనకు ఆశ్రయం",
        "అలసిపోయిన వాళ్లకు యెహోవా బలం ఇస్తాడు",
        "రాజ్యానికే మొదటి స్థానం ఇవ్వండి",
    )
    val weekNo = Math.floorDiv(date.toEpochDay(), 7L).toInt()
    val w = Math.floorMod(weekNo, books.size)
    fun song(salt: Int) = "${1 + Math.floorMod(weekNo * 7 + salt * 37, 158)}"
    fun sisters(a: Int, b: Int) = "${pick(Sisters, date, a)} & ${pick(Sisters, date, b)}"
    val chairman = pick(Brothers, date, 0)

    return MwWeek(
        chapters = books[w],
        chairman = chairman,
        sections = listOf(
            MwSection(
                "ఆరంభం", null, Icons.Outlined.MusicNote, numbered = false,
                parts = listOf(
                    MwPart("ఆరంభ పాట, ప్రార్థన", 5, pick(Brothers, date, 1), Icons.Outlined.MusicNote, song = song(1)),
                    MwPart("ఆరంభ మాటలు", 1, chairman, Icons.Outlined.Gavel),
                ),
            ),
            MwSection(
                "దేవుని వాక్యంలో ఉన్న సంపద", SectionTeal, Icons.Outlined.AutoStories, numbered = true,
                parts = listOf(
                    MwPart(talks[w], 10, pick(Brothers, date, 2), Icons.Outlined.Person),
                    MwPart("దేవుని వాక్యంలో రత్నాలు", 10, pick(Brothers, date, 3), Icons.Outlined.Person, roving = pick(Brothers, date, 5)),
                    MwPart(
                        "చదవాల్సిన బైబిలు భాగం", 4, pick(Brothers, date, 4), Icons.AutoMirrored.Outlined.MenuBook,
                        scriptures = readings[w], counsel = "పాఠం ${1 + Math.floorMod(w * 3, 20)}",
                    ),
                ),
            ),
            MwSection(
                "చక్కగా సువార్త ప్రకటిద్దాం", SectionAmber, Icons.AutoMirrored.Outlined.DirectionsWalk, numbered = true,
                parts = listOf(
                    MwPart("సంభాషణ మొదలుపెట్టడం", 3, sisters(0, 1), Icons.Outlined.Groups, description = "ఇంటింటి పరిచర్య", counsel = "పాఠం 1"),
                    MwPart("ఆసక్తి చూపించిన వాళ్లను మళ్లీ కలవడం", 4, sisters(2, 3), Icons.Outlined.Groups, description = "అనియత సాక్ష్యం", counsel = "పాఠం 9"),
                    MwPart("శిష్యుల్ని చేయడం", 5, sisters(4, 5), Icons.Outlined.School, counsel = "పాఠం 12"),
                ),
            ),
            MwSection(
                "మన క్రైస్తవ జీవితం", SectionCrimson, Icons.Outlined.Groups, numbered = true,
                parts = listOf(
                    MwPart("మధ్య పాట", 3, "", Icons.Outlined.MusicNote, song = song(2)),
                    MwPart("స్థానిక అవసరాలు", 15, pick(Brothers, date, 5), Icons.Outlined.Person),
                    MwPart(
                        "సంఘ బైబిలు అధ్యయనం", 30, pick(Brothers, date, 1), Icons.Outlined.AutoStories,
                        description = "చదివేవారు: ${pick(Brothers, date, 3)}", roving = pick(Brothers, date, 4),
                    ),
                ),
            ),
            MwSection(
                "ముగింపు", null, Icons.Outlined.VolunteerActivism, numbered = false,
                parts = listOf(
                    MwPart("ముగింపు మాటలు", 3, chairman, Icons.Outlined.Gavel),
                    MwPart("ముగింపు పాట, ప్రార్థన", 5, pick(Brothers, date, 2), Icons.Outlined.MusicNote, song = song(3)),
                ),
            ),
        ),
    )
}

/** Number badge shapes rotate through the Expressive shape set so the list feels alive. */
private val BadgeShapes = listOf(
    MaterialShapes.Cookie4Sided,
    MaterialShapes.Clover4Leaf,
    MaterialShapes.Sunny,
    MaterialShapes.Cookie6Sided,
    MaterialShapes.Pentagon,
    MaterialShapes.Cookie9Sided,
)

// ───────────────────────────── Screen ─────────────────────────────

/** Opened from the Midweek meeting row on the Meetings tab: the program for [date]. */
@Composable
fun MidweekMeetingScreen(date: LocalDate = LocalDate.now(), onBack: () -> Unit) {
    val context = LocalContext.current
    remember(context) { MeetingRepository.init(context); true }
    val start = MeetingRepository.prefs.midweekMinutes
    val week = remember(date) { sampleWeek(date) }
    val total = week.sections.sumOf { it.minutes }

    Scaffold(
        topBar = {
            StudyTopBar(
                title = "Midweek Meeting",
                navigationIcon = { ExpressiveBackButton(onClick = onBack) },
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppTokens.ScreenMargin)
                .padding(top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(AppTokens.SectionGap),
        ) {
            Box(Modifier.revealOnEnter(index = 0, playOnceKey = "mw2-hero")) {
                HeroCard(date, week, start, total)
            }

            var clock = start
            var number = 0
            week.sections.forEachIndexed { s, section ->
                val starts = section.parts.map { p -> clock.also { clock += p.minutes } }
                val numbers = section.parts.map { p -> if (section.numbered && p.song == null) ++number else null }
                Column(
                    Modifier.revealOnEnter(index = s + 1, playOnceKey = "mw2-sec-$s"),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SectionHeader(section)
                    ExpressiveGroupedList(items = section.parts.indices.toList()) { i, pos ->
                        PartRow(
                            part = section.parts[i],
                            number = numbers[i],
                            startMinutes = starts[i],
                            accent = section.color,
                            pos = pos,
                        )
                    }
                }
            }
        }
    }
}

// ───────────────────────────── Hero ─────────────────────────────

@Composable
private fun HeroCard(date: LocalDate, week: MwWeek, start: Int, total: Int) {
    val c = MaterialTheme.colorScheme
    val locale = Locale.getDefault()
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = c.primaryContainer,
        contentColor = c.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                // Big date "stamp" in a 9-sided cookie.
                Surface(
                    shape = MaterialShapes.Cookie9Sided.toShape(),
                    color = c.primary,
                    contentColor = c.onPrimary,
                    modifier = Modifier.size(72.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(
                            date.month.getDisplayName(TextStyle.SHORT, locale).uppercase(locale),
                            style = MaterialTheme.typography.labelSmallEmphasized,
                        )
                        Text("${date.dayOfMonth}", style = MaterialTheme.typography.headlineSmallEmphasized)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        date.dayOfWeek.getDisplayName(TextStyle.FULL, locale),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = c.onPrimaryContainer.copy(alpha = 0.75f),
                    )
                    Text("జీవితం, పరిచర్య", style = MaterialTheme.typography.headlineSmallEmphasized)
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "${formatTime(start % 1440)} – ${formatTime((start + total) % 1440)}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroChip(Icons.AutoMirrored.Outlined.MenuBook, week.chapters)
                HeroChip(Icons.Outlined.Gavel, week.chairman)
                HeroChip(Icons.Outlined.Event, "$total ని.")
            }

            ProgramBar(week.sections)
        }
    }
}

@Composable
private fun HeroChip(icon: ImageVector, text: String) {
    val c = MaterialTheme.colorScheme
    Surface(shape = CircleShape, color = c.onPrimaryContainer.copy(alpha = 0.10f)) {
        Row(
            Modifier.padding(start = 10.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(text, style = MaterialTheme.typography.labelLargeEmphasized, maxLines = 1)
        }
    }
}

/** Connected three-colour bar: each coloured section gets width by its minutes; neutral parts are grey. */
@Composable
private fun ProgramBar(sections: List<MwSection>) {
    val c = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().height(12.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            sections.forEachIndexed { i, s ->
                val shape = when (i) {
                    0 -> RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 2.dp, bottomEnd = 2.dp)
                    sections.lastIndex -> RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                    else -> RoundedCornerShape(2.dp)
                }
                Surface(
                    shape = shape,
                    color = s.color ?: c.onPrimaryContainer.copy(alpha = 0.25f),
                    modifier = Modifier.weight(s.minutes.coerceAtLeast(1).toFloat()).fillMaxSize(),
                ) {}
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            sections.filter { it.color != null }.forEach { s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = s.color!!, modifier = Modifier.size(8.dp)) {}
                    Spacer(Modifier.width(5.dp))
                    Text("${s.minutes} ని.", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

// ───────────────────────────── Sections ─────────────────────────────

@Composable
private fun SectionHeader(section: MwSection) {
    val c = MaterialTheme.colorScheme
    val accent = section.color
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = MaterialShapes.Cookie6Sided.toShape(),
            color = accent ?: c.secondaryContainer,
            contentColor = if (accent != null) Color.White else c.onSecondaryContainer,
            modifier = Modifier.size(if (accent != null) 44.dp else 36.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(section.icon, contentDescription = null, modifier = Modifier.size(if (accent != null) 22.dp else 18.dp))
            }
        }
        Text(
            section.title,
            style = if (accent != null) MaterialTheme.typography.titleMediumEmphasized else MaterialTheme.typography.labelLargeEmphasized,
            color = accent?.onScheme() ?: c.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (accent != null) {
            Surface(shape = CircleShape, color = accent.copy(alpha = 0.14f)) {
                Text(
                    "${section.minutes} ని.",
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    color = accent.onScheme(),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun PartRow(part: MwPart, number: Int?, startMinutes: Int, accent: Color?, pos: GroupPos) {
    val c = MaterialTheme.colorScheme
    val feedback = rememberAppFeedback()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    var expanded by rememberSaveable(part.title, startMinutes) { mutableStateOf(false) }
    val tint = accent?.onScheme() ?: c.primary
    val arrow by animateFloatAsState(if (expanded) 180f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "mwArrow")

    Surface(
        onClick = {
            if (part.hasDetails) {
                feedback.select()
                expanded = !expanded
            } else {
                feedback.click()
            }
        },
        shape = rememberGroupShape(pos, pressed),
        color = if (expanded) c.surfaceContainerHigh else c.surfaceContainerLow,
        interactionSource = interaction,
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction, pressedScale = 0.98f),
    ) {
        Column(
            Modifier
                .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec())
                .padding(horizontal = 14.dp, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Badge(part, number, accent)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        part.title,
                        style = MaterialTheme.typography.bodyLargeEmphasized,
                        color = c.onSurface,
                        maxLines = if (expanded) 3 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (part.assignee.isNotBlank()) {
                        Text(
                            part.assignee,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(formatTime(startMinutes % 1440), style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
                    Surface(shape = CircleShape, color = (accent ?: c.primary).copy(alpha = 0.14f)) {
                        Text(
                            "${part.minutes} ని.",
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = tint,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
                if (part.hasDetails) {
                    Icon(
                        Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = c.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp).size(20.dp).rotate(arrow),
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column(
                    Modifier.padding(start = 58.dp, top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (part.scriptures.isNotBlank()) DetailLine(Icons.AutoMirrored.Outlined.MenuBook, part.scriptures, tint)
                    if (part.description.isNotBlank()) DetailLine(Icons.Outlined.Event, part.description, c.onSurfaceVariant)
                    if (part.counsel.isNotBlank()) DetailLine(Icons.Outlined.School, "పని చేస్తున్న అంశం: ${part.counsel}", tint)
                    if (part.roving.isNotBlank()) DetailLine(Icons.Outlined.Person, "రోవింగ్: ${part.roving}", c.onSurfaceVariant)
                }
            }
        }
    }
}

/** Leading badge: song number in a pill, part number in a rotating Expressive shape, or a plain icon. */
@Composable
private fun Badge(part: MwPart, number: Int?, accent: Color?) {
    val c = MaterialTheme.colorScheme
    val size: Dp = 44.dp
    when {
        part.song != null -> Surface(
            shape = MaterialShapes.Pill.toShape(),
            color = c.primary,
            contentColor = c.onPrimary,
            modifier = Modifier.size(size),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Outlined.MusicNote, contentDescription = null, modifier = Modifier.size(12.dp))
                Text(part.song, style = MaterialTheme.typography.labelLargeEmphasized)
            }
        }
        number != null && accent != null -> {
            val shape: Shape = BadgeShapes[(number - 1) % BadgeShapes.size].toShape()
            Surface(shape = shape, color = accent, contentColor = Color.White, modifier = Modifier.size(size)) {
                Box(contentAlignment = Alignment.Center) {
                    Text("$number", style = MaterialTheme.typography.titleMediumEmphasized)
                }
            }
        }
        else -> Surface(
            shape = MaterialShapes.Cookie4Sided.toShape(),
            color = c.secondaryContainer,
            contentColor = c.onSecondaryContainer,
            modifier = Modifier.size(size),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(part.icon, contentDescription = null, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun DetailLine(icon: ImageVector, text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = color)
    }
}
