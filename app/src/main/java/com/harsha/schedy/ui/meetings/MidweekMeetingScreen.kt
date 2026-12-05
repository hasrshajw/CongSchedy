@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.schedy.ui.meetings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.harsha.schedy.ui.components.ExpressiveBackButton
import com.harsha.schedy.ui.components.StudyTopBar
import java.time.LocalDate

// ─────────────────────────────────────────────────────────────────────────────
// Midweek meeting page, laid out like the publisher "MidweekViewerScreen":
// date + scriptures of the week, a chairman / opening song / prayer card, three
// coloured section banners, numbered part cards with a left accent bar, and a
// closing song / prayer card. Timer, chairman mode and floating bubble are left out.
// Names and parts are SAMPLE data until real schedules are wired in.
// ─────────────────────────────────────────────────────────────────────────────

private val SectionTeal = Color(0xFF3C7F8B)    // దేవుని వాక్యంలో ఉన్న సంపద
private val SectionAmber = Color(0xFFC18626)   // చక్కగా సువార్త ప్రకటిద్దాం
private val SectionCrimson = Color(0xFF942926) // మన క్రైస్తవ జీవితం

private data class MwSong(val number: String, val title: String = "", val scripture: String = "")

private sealed interface MwItem {
    data class Header(val title: String, val color: Color, val icon: ImageVector) : MwItem
    /** Numbered part card. [lines] are shown under the title (names, roving, etc.). */
    data class Part(
        val number: Int?,
        val title: String,
        val color: Color,
        val minutes: Int?,
        val lines: List<String>,
        val detail: String = "",      // description / scriptures (blue)
        val counsel: String = "",     // counsel point
    ) : MwItem
    data class SongCard(val label: String, val song: MwSong) : MwItem
    data object Divider : MwItem
    data class Closing(val song: MwSong?, val prayer: String?) : MwItem
}

private data class MidweekWeek(
    val scriptures: String,
    val chairman: String,
    val openingSong: MwSong,
    val openingPrayer: String,
    val items: List<MwItem>,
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
    val w = Math.floorMod(Math.floorDiv(date.toEpochDay(), 7L).toInt(), books.size)
    fun song(salt: Int) = MwSong("${1 + Math.floorMod(Math.floorDiv(date.toEpochDay(), 7L).toInt() * 7 + salt * 37, 158)}")
    fun sisters(a: Int, b: Int) = "${pick(Sisters, date, a)} & ${pick(Sisters, date, b)}"

    var n = 0
    val items = buildList {
        add(MwItem.Header("దేవుని వాక్యంలో ఉన్న సంపద", SectionTeal, Icons.Outlined.AutoStories))
        add(MwItem.Part(++n, talks[w], SectionTeal, 10, listOf(pick(Brothers, date, 2))))
        add(MwItem.Part(++n, "దేవుని వాక్యంలో రత్నాలు", SectionTeal, 10, listOf(pick(Brothers, date, 3), "రోవింగ్: ${pick(Brothers, date, 5)}")))
        add(
            MwItem.Part(
                ++n, "చదవాల్సిన బైబిలు భాగం", SectionTeal, 4, listOf(pick(Brothers, date, 4)),
                detail = readings[w], counsel = "పాఠం ${1 + Math.floorMod(w * 3, 20)}",
            ),
        )

        add(MwItem.Header("చక్కగా సువార్త ప్రకటిద్దాం", SectionAmber, Icons.AutoMirrored.Outlined.DirectionsWalk))
        add(MwItem.Part(++n, "సంభాషణ మొదలుపెట్టడం", SectionAmber, 3, listOf(sisters(0, 1)), detail = "ఇంటింటి పరిచర్య", counsel = "పాఠం 1"))
        add(MwItem.Part(++n, "ఆసక్తి చూపించిన వాళ్లను మళ్లీ కలవడం", SectionAmber, 4, listOf(sisters(2, 3)), detail = "అనియత సాక్ష్యం", counsel = "పాఠం 9"))
        add(MwItem.Part(++n, "శిష్యుల్ని చేయడం", SectionAmber, 5, listOf(sisters(4, 5)), counsel = "పాఠం 12"))

        add(MwItem.Header("మన క్రైస్తవ జీవితం", SectionCrimson, Icons.Outlined.Groups))
        add(MwItem.SongCard("మధ్య పాట", song(2)))
        add(MwItem.Part(++n, "స్థానిక అవసరాలు", SectionCrimson, 15, listOf(pick(Brothers, date, 5))))
        add(
            MwItem.Part(
                ++n, "సంఘ బైబిలు అధ్యయనం", SectionCrimson, 30,
                listOf("${pick(Brothers, date, 1)} & ${pick(Brothers, date, 3)}", "రోవింగ్: ${pick(Brothers, date, 4)}"),
            ),
        )
        add(MwItem.Divider)
        add(MwItem.Closing(song(3), pick(Brothers, date, 0)))
    }

    return MidweekWeek(
        scriptures = books[w],
        chairman = pick(Brothers, date, 0),
        openingSong = song(1),
        openingPrayer = pick(Brothers, date, 1),
        items = items,
    )
}

/** Opened from the Midweek meeting row on the Meetings tab: the program for [date]. */
@Composable
fun MidweekMeetingScreen(date: LocalDate = LocalDate.now(), onBack: () -> Unit) {
    val week = remember(date) { sampleMidweek(date) }
    val c = MaterialTheme.colorScheme
    val dateText = fullDate(date)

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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
        ) {
            item {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        dateText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = c.onSurface,
                        modifier = Modifier.weight(1f, fill = false).padding(end = 12.dp),
                    )
                    if (week.scriptures.isNotBlank()) {
                        Text(week.scriptures, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = c.primary)
                    }
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(thickness = 1.dp, color = c.outlineVariant)
                Spacer(Modifier.height(14.dp))

                InfoCard {
                    ReadOnlyRow("చైర్మన్", week.chairman)
                    SongReadOnlyRow("ఆరంభ పాట", week.openingSong)
                    ReadOnlyRow("ప్రార్థన", week.openingPrayer)
                }
                Spacer(Modifier.height(16.dp))
            }

            items(week.items) { item ->
                when (item) {
                    is MwItem.Header -> {
                        Spacer(Modifier.height(8.dp))
                        ColoredSectionHeader(item.title, item.color, item.icon)
                        Spacer(Modifier.height(4.dp))
                    }
                    is MwItem.Part -> PartCard(item)
                    is MwItem.SongCard -> SongCard(item.label, item.song)
                    MwItem.Divider -> {
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(thickness = 1.dp, color = c.outlineVariant)
                        Spacer(Modifier.height(12.dp))
                    }
                    is MwItem.Closing -> {
                        InfoCard {
                            if (item.song != null) SongReadOnlyRow("ముగింపు పాట", item.song)
                            if (item.prayer != null) ReadOnlyRow("ప్రార్థన", item.prayer)
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }

            item { Spacer(Modifier.height(32.dp)) }
        }
    }
}

// ───────────────────────────── Pieces ─────────────────────────────

/** Rounded bordered card used for the opening and closing blocks. */
@Composable
private fun InfoCard(content: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.surfaceContainerLow)
            .border(1.dp, c.outlineVariant, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

/** Card with a short coloured accent bar on the left edge (shared by part and song cards). */
@Composable
private fun AccentCard(accent: Color, content: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(c.surfaceContainerLow)
            .border(1.dp, c.outlineVariant, RoundedCornerShape(14.dp)),
    ) {
        content()
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .width(3.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                .background(accent.copy(alpha = 0.6f)),
        )
    }
}

@Composable
private fun PartCard(part: MwItem.Part) {
    val c = MaterialTheme.colorScheme
    val indent = if (part.number != null) 30.dp else 0.dp
    AccentCard(part.color) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (part.number != null) {
                    Box(
                        Modifier.size(22.dp).clip(CircleShape).background(part.color.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${part.number}", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = part.color)
                    }
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    part.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = part.color,
                    modifier = Modifier.weight(1f),
                )
                if (part.minutes != null) {
                    Text(
                        "${part.minutes} ని.",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
            Spacer(Modifier.height(5.dp))
            Column(Modifier.padding(start = indent)) {
                if (part.detail.isNotBlank()) {
                    Text(part.detail, style = MaterialTheme.typography.bodyMedium, color = c.primary)
                }
                if (part.counsel.isNotBlank()) {
                    Text("పని చేస్తున్న అంశం : ${part.counsel}", style = MaterialTheme.typography.bodyMedium, color = c.primary)
                }
                if (part.detail.isNotBlank() || part.counsel.isNotBlank()) Spacer(Modifier.height(4.dp))
                part.lines.forEachIndexed { i, line ->
                    Text(
                        line,
                        fontSize = if (i == 0) 14.sp else 12.sp,
                        color = if (i == 0) c.onSurface else c.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SongCard(label: String, song: MwSong) {
    val c = MaterialTheme.colorScheme
    AccentCard(c.primary) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            SongLabel(label, song, Modifier.weight(1f).padding(end = 12.dp))
            Text(song.number, fontSize = 15.sp, color = c.primary, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
        }
    }
}

@Composable
private fun SongLabel(label: String, song: MwSong, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    Column(modifier) {
        Text(label, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.onSurface)
        if (song.title.isNotBlank()) Text(song.title, fontSize = 12.sp, color = c.onSurfaceVariant)
        if (song.scripture.isNotBlank()) Text(song.scripture, fontSize = 11.sp, color = c.outline)
    }
}

@Composable
private fun ReadOnlyRow(label: String, name: String) {
    if (name.isBlank()) return
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Text(label, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.onSurface, modifier = Modifier.weight(1f).padding(end = 16.dp))
        Text(name, fontSize = 14.sp, color = c.onSurface, textAlign = TextAlign.End)
    }
}

@Composable
private fun SongReadOnlyRow(label: String, song: MwSong) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        SongLabel(label, song, Modifier.weight(1f).padding(end = 12.dp))
        Text(song.number, fontSize = 15.sp, color = c.primary, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
    }
}

/** Solid coloured banner with a white icon and title (section start). */
@Composable
private fun ColoredSectionHeader(title: String, backgroundColor: Color, icon: ImageVector) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(backgroundColor)
            .border(1.dp, backgroundColor.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(12.dp))
            Text(title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, letterSpacing = (-0.2).sp)
        }
    }
}
