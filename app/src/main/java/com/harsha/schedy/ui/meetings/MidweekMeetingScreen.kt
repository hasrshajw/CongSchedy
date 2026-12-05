@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.schedy.ui.meetings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.School
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MusicNote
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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

// ─────────────────────────────────────────────────────────────────────────────
// Midweek meeting page: same layout as the publisher "MidweekViewerScreen"
// (date + scriptures of the week, chairman / opening song / prayer card, three
// coloured section banners, numbered part cards with a left accent bar, closing
// song / prayer card), restyled with Material 3 Expressive:
//  • connected grouped cards (large outer / tight inner corners, morph + scale on press)
//  • Expressive shapes (cookie / clover / sunny) for number badges and banner icons
//  • emphasized typography and theme tokens, staggered reveal on enter
// Timer, chairman mode and floating bubble are intentionally left out.
// Names and parts are SAMPLE data until real schedules are wired in.
// ─────────────────────────────────────────────────────────────────────────────

private val SectionTeal = Color(0xFF3C7F8B)    // దేవుని వాక్యంలో ఉన్న సంపద
private val SectionAmber = Color(0xFFC18626)   // చక్కగా సువార్త ప్రకటిద్దాం
private val SectionCrimson = Color(0xFF942926) // మన క్రైస్తవ జీవితం

/** Text-safe variant of a fixed section colour: lifted toward white on dark surfaces. */
@Composable
private fun Color.readable(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) lerp(this, Color.White, 0.38f) else this

private data class MwSong(val number: String, val title: String = "", val scripture: String = "")

private sealed interface MwRow {
    /** Numbered part: title + assignee always visible; the rest opens in a dropdown. */
    data class Part(
        val number: Int,
        val title: String,
        val minutes: Int?,
        val assignee: String,
        val detail: String = "",      // scriptures / description  (dropdown)
        val counsel: String = "",     // counsel point             (dropdown)
        val roving: String = "",      // roving mic                (dropdown)
        val reader: String = "",      // reader                    (dropdown)
    ) : MwRow {
        val hasDetails: Boolean get() = detail.isNotBlank() || counsel.isNotBlank() || roving.isNotBlank() || reader.isNotBlank()
    }
    data class Song(val label: String, val song: MwSong) : MwRow
}

private data class MwSection(val title: String, val color: Color, val icon: ImageVector, val rows: List<MwRow>)

private data class MidweekWeek(
    val scriptures: String,
    val chairman: String,
    val openingSong: MwSong,
    val openingPrayer: String,
    val sections: List<MwSection>,
    val closingSong: MwSong,
    val closingPrayer: String,
)

/** Builds the sample week (deterministic per date so each week looks different). */
private fun sampleMidweek(date: LocalDate): MidweekWeek {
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
    fun song(salt: Int) = MwSong("${1 + Math.floorMod(weekNo * 7 + salt * 37, 158)}")
    fun sisters(a: Int, b: Int) = "${pick(Sisters, date, a)} & ${pick(Sisters, date, b)}"

    var n = 0
    val sections = listOf(
        MwSection(
            "దేవుని వాక్యంలో ఉన్న సంపద", SectionTeal, Icons.Outlined.AutoStories,
            listOf(
                MwRow.Part(++n, talks[w], 10, pick(Brothers, date, 2)),
                MwRow.Part(++n, "దేవుని వాక్యంలో రత్నాలు", 10, pick(Brothers, date, 3), roving = pick(Brothers, date, 5)),
                MwRow.Part(
                    ++n, "చదవాల్సిన బైబిలు భాగం", 4, pick(Brothers, date, 4),
                    detail = readings[w], counsel = "పాఠం ${1 + Math.floorMod(w * 3, 20)}",
                ),
            ),
        ),
        MwSection(
            "చక్కగా సువార్త ప్రకటిద్దాం", SectionAmber, Icons.AutoMirrored.Outlined.DirectionsWalk,
            listOf(
                MwRow.Part(++n, "సంభాషణ మొదలుపెట్టడం", 3, sisters(0, 1), detail = "ఇంటింటి పరిచర్య", counsel = "పాఠం 1"),
                MwRow.Part(++n, "ఆసక్తి చూపించిన వాళ్లను మళ్లీ కలవడం", 4, sisters(2, 3), detail = "అనియత సాక్ష్యం", counsel = "పాఠం 9"),
                MwRow.Part(++n, "శిష్యుల్ని చేయడం", 5, sisters(4, 5), counsel = "పాఠం 12"),
            ),
        ),
        MwSection(
            "మన క్రైస్తవ జీవితం", SectionCrimson, Icons.Outlined.Groups,
            listOf(
                MwRow.Song("మధ్య పాట", song(2)),
                MwRow.Part(++n, "స్థానిక అవసరాలు", 15, pick(Brothers, date, 5)),
                MwRow.Part(
                    ++n, "సంఘ బైబిలు అధ్యయనం", 30, pick(Brothers, date, 1),
                    reader = pick(Brothers, date, 3), roving = pick(Brothers, date, 4),
                ),
            ),
        ),
    )

    return MidweekWeek(
        scriptures = books[w],
        chairman = pick(Brothers, date, 0),
        openingSong = song(1),
        openingPrayer = pick(Brothers, date, 1),
        sections = sections,
        closingSong = song(3),
        closingPrayer = pick(Brothers, date, 2),
    )
}

/** Number badges cycle through Expressive shapes. */
private val BadgeShapes = listOf(
    MaterialShapes.Cookie4Sided,
    MaterialShapes.Clover4Leaf,
    MaterialShapes.Sunny,
    MaterialShapes.Cookie6Sided,
)

/** Opened from the Midweek meeting row on the Meetings tab: the program for [date]. */
@Composable
fun MidweekMeetingScreen(date: LocalDate = LocalDate.now(), onBack: () -> Unit) {
    val week = remember(date) { sampleMidweek(date) }
    val c = MaterialTheme.colorScheme

    Scaffold(
        topBar = {
            StudyTopBar(
                title = "Midweek",
                subtitle = fullDate(date),
                keepTitleInPlace = true,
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
                .padding(top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(AppTokens.SectionGap),
        ) {
            // ── Date + scriptures of the week, then chairman / opening song / prayer ──
            Column(
                Modifier.revealOnEnter(index = 0, playOnceKey = "mw3-top"),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(shape = CircleShape, color = c.primaryContainer, contentColor = c.onPrimaryContainer) {
                        Row(
                            Modifier.padding(start = 10.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(week.scriptures, style = MaterialTheme.typography.labelLargeEmphasized)
                        }
                    }
                }

                ExpressiveGroupedList(items = listOf(0, 1, 2)) { i, pos ->
                    when (i) {
                        0 -> InfoRow(pos, Icons.Outlined.Gavel, "చైర్మన్", week.chairman)
                        1 -> SongInfoRow(pos, "ఆరంభ పాట", week.openingSong)
                        else -> InfoRow(pos, Icons.Outlined.VolunteerActivism, "ప్రార్థన", week.openingPrayer)
                    }
                }
            }

            // ── Three coloured sections ──
            week.sections.forEachIndexed { s, section ->
                Column(
                    Modifier.revealOnEnter(index = s + 1, playOnceKey = "mw3-sec-$s"),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SectionBanner(section.title, section.color, section.icon)
                    ExpressiveGroupedList(items = section.rows) { row, pos ->
                        when (row) {
                            is MwRow.Part -> PartCard(pos, row, section.color)
                            is MwRow.Song -> SongCard(pos, row.label, row.song)
                        }
                    }
                }
            }

            // ── Closing song + prayer ──
            Box(Modifier.revealOnEnter(index = 4, playOnceKey = "mw3-close")) {
                ExpressiveGroupedList(items = listOf(0, 1)) { i, pos ->
                    if (i == 0) SongInfoRow(pos, "ముగింపు పాట", week.closingSong)
                    else InfoRow(pos, Icons.Outlined.VolunteerActivism, "ప్రార్థన", week.closingPrayer)
                }
            }
        }
    }
}

// ───────────────────────────── Pieces ─────────────────────────────

/** Connected group card: corners follow [pos] and morph while pressed; slight scale on press. */
@Composable
private fun GroupCard(
    pos: GroupPos,
    accent: Color?,
    container: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val feedback = rememberAppFeedback()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Surface(
        onClick = onClick ?: { feedback.click() },
        shape = rememberGroupShape(pos, pressed),
        color = container,
        interactionSource = interaction,
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction, pressedScale = 0.98f),
    ) {
        Box {
            content()
            // Left accent bar (as in the original layout).
            if (accent != null) {
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .width(4.dp)
                        .height(28.dp)
                        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(accent.copy(alpha = 0.7f)),
                )
            }
        }
    }
}

/** Coloured section banner: tonal container in the section colour with a cookie icon well. */
@Composable
private fun SectionBanner(title: String, color: Color, icon: ImageVector) {
    Surface(
        shape = RoundedCornerShape(AppTokens.GroupOuter),
        color = color,
        contentColor = Color.White,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        ) {
            Surface(
                shape = MaterialShapes.Cookie9Sided.toShape(),
                color = Color.White.copy(alpha = 0.18f),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
                }
            }
            Text(title, style = MaterialTheme.typography.titleMediumEmphasized, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun PartCard(pos: GroupPos, part: MwRow.Part, color: Color) {
    val c = MaterialTheme.colorScheme
    val feedback = rememberAppFeedback()
    val tint = color.readable()
    var expanded by rememberSaveable(part.number) { mutableStateOf(false) }
    val arrow by animateFloatAsState(
        if (expanded) 180f else 0f,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "mwPartArrow",
    )
    val container by animateColorAsState(
        if (expanded) c.surfaceContainerHigh else c.surfaceContainerLow,
        MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "mwPartContainer",
    )

    GroupCard(
        pos = pos,
        accent = color,
        container = container,
        onClick = if (part.hasDetails) {
            { feedback.select(); expanded = !expanded }
        } else null,
    ) {
        Column(
            Modifier
                .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec())
                .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = BadgeShapes[(part.number - 1) % BadgeShapes.size].toShape(),
                    color = color,
                    contentColor = Color.White,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("${part.number}", style = MaterialTheme.typography.titleSmallEmphasized)
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(part.title, style = MaterialTheme.typography.titleSmallEmphasized, color = tint)
                    if (part.assignee.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(part.assignee, style = MaterialTheme.typography.bodyMedium, color = c.onSurface)
                    }
                }
                if (part.minutes != null) {
                    Surface(shape = CircleShape, color = color.copy(alpha = 0.14f), modifier = Modifier.padding(start = 8.dp)) {
                        Text(
                            "${part.minutes} ని.",
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = tint,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                if (part.hasDetails) {
                    Surface(
                        shape = CircleShape,
                        color = if (expanded) color.copy(alpha = 0.16f) else c.surfaceContainerHighest,
                        modifier = Modifier.padding(start = 6.dp).size(28.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.ExpandMore,
                                contentDescription = if (expanded) "Hide details" else "Show details",
                                tint = if (expanded) tint else c.onSurfaceVariant,
                                modifier = Modifier.size(20.dp).rotate(arrow),
                            )
                        }
                    }
                }
            }

            // Dropdown: scriptures / description, counsel point, reader, roving.
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = color.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth().padding(start = 54.dp, top = 12.dp),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (part.detail.isNotBlank()) DetailLine(Icons.AutoMirrored.Outlined.MenuBook, part.detail, c.primary)
                        if (part.counsel.isNotBlank()) DetailLine(Icons.Outlined.School, "పని చేస్తున్న అంశం : ${part.counsel}", c.primary)
                        if (part.reader.isNotBlank()) DetailLine(Icons.Outlined.RecordVoiceOver, "చదివేవారు: ${part.reader}", c.onSurfaceVariant)
                        if (part.roving.isNotBlank()) DetailLine(Icons.Outlined.Mic, "రోవింగ్: ${part.roving}", c.onSurfaceVariant)
                    }
                }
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

@Composable
private fun SongCard(pos: GroupPos, label: String, song: MwSong) {
    GroupCard(pos, MaterialTheme.colorScheme.primary) {
        SongContent(label, song, Modifier.padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 14.dp))
    }
}

@Composable
private fun SongInfoRow(pos: GroupPos, label: String, song: MwSong) {
    GroupCard(pos, accent = null) {
        SongContent(label, song, Modifier.padding(horizontal = 16.dp, vertical = 14.dp))
    }
}

/** Music cookie + label (+ title / scripture) on the left, song number pill on the right. */
@Composable
private fun SongContent(label: String, song: MwSong, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = MaterialShapes.Cookie6Sided.toShape(),
            color = c.primaryContainer,
            contentColor = c.onPrimaryContainer,
            modifier = Modifier.size(32.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(label, style = MaterialTheme.typography.titleSmallEmphasized, color = c.onSurface)
            if (song.title.isNotBlank()) Text(song.title, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            if (song.scripture.isNotBlank()) Text(song.scripture, style = MaterialTheme.typography.labelSmall, color = c.outline)
        }
        Surface(shape = CircleShape, color = c.primary, contentColor = c.onPrimary) {
            Text(
                song.number,
                style = MaterialTheme.typography.labelLargeEmphasized,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }
}

/** Label on the left, name on the right (chairman / prayer). */
@Composable
private fun InfoRow(pos: GroupPos, icon: ImageVector, label: String, name: String) {
    val c = MaterialTheme.colorScheme
    GroupCard(pos, accent = null) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = MaterialShapes.Cookie6Sided.toShape(),
                color = c.secondaryContainer,
                contentColor = c.onSecondaryContainer,
                modifier = Modifier.size(32.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.titleSmallEmphasized, color = c.onSurface, modifier = Modifier.weight(1f).padding(end = 16.dp))
            Text(name, style = MaterialTheme.typography.bodyLarge, color = c.onSurface, textAlign = TextAlign.End)
        }
    }
}
