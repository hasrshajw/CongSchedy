@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.myapplication.ui.notes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.harsha.myapplication.LocalSetBottomBarHidden
import com.harsha.myapplication.data.NoteItem
import com.harsha.myapplication.data.NotesRepository
import com.harsha.myapplication.ui.components.StudyBarIconButton
import com.harsha.myapplication.ui.components.ExpressiveBackButton
import com.harsha.myapplication.ui.components.StudyTopBar
import com.harsha.myapplication.ui.theme.rememberAppFeedback
import com.harsha.myapplication.ui.theme.pressScale
import com.harsha.myapplication.ui.theme.pressScaleClickable
import com.harsha.myapplication.ui.theme.AppTokens
import kotlinx.coroutines.launch

private const val YEAR = "2027"
private val Days = listOf("Friday", "Saturday", "Sunday")

/** One line of a printed program. */
private enum class RowKind { Break, Talk, SubTalk }   // Break = music / song / prayer: not tappable

private class ProgramRow(val time: String?, val title: String, val kind: RowKind)

private class ProgramSection(val label: String, val icon: ImageVector, val rows: List<ProgramRow>)

private fun brk(time: String, title: String) = ProgramRow(time, title, RowKind.Break)
private fun talk(time: String, title: String) = ProgramRow(time, title, RowKind.Talk)
private fun sub(title: String) = ProgramRow(null, title, RowKind.SubTalk)

private val BranchSections = listOf(
    ProgramSection(
        "Morning", Icons.Default.WbSunny,
        listOf(
            brk("9:40", "Music"),
            brk("9:50", "Song No. 7 and Prayer"),
            talk("10:00", "“Find Exquisite Delight in Jehovah”—How?"),
            talk("10:15", "“Happy Is the One . . . Whose Sin Is Forgiven”"),
            talk("10:30", "“Happy Are Those Dwelling in Your House!”"),
            brk("10:55", "Song No. 37 and Announcements"),
            talk("11:05", "‘Happy Is the Man Who Takes Refuge in Jehovah’"),
            talk("11:35", "Baptism: “Your Father Who Looks On in Secret Will Repay You”"),
            brk("12:05", "Song No. 38"),
        ),
    ),
    ProgramSection(
        "Afternoon", Icons.Default.WbTwilight,
        listOf(
            brk("1:20", "Music"),
            brk("1:30", "Song No. 111"),
            talk("1:35", "Experiences"),
            talk("1:45", "Summary of The Watchtower"),
            talk("2:15", "Symposium: Cultivate What Brings True Happiness"),
            sub("A Simple Lifestyle"),
            sub("Good Friends"),
            sub("Family Unity"),
            brk("3:00", "Song No. 88 and Announcements"),
            talk("3:10", "“Happy Is the People Whose God Is Jehovah!”"),
            brk("3:55", "Song No. 161 and Prayer"),
        ),
    ),
)

private val OverseerSections = listOf(
    ProgramSection(
        "Morning", Icons.Default.WbSunny,
        listOf(
            brk("9:40", "Music"),
            brk("9:50", "Song No. 31 and Prayer"),
            talk("10:00", "Why “Trust In Jehovah With All Your Heart”?"),
            talk("10:15", "Symposium: Imitate Those Who Trusted In Jehovah!"),
            sub("Barak"),
            sub("The Shunammite Woman"),
            sub("Daniel, Hananiah, Mishael, and Azariah"),
            brk("11:05", "Song No. 57 and Announcements"),
            talk("11:15", "Help Others Trust In the “Living and True God”"),
            talk("11:35", "Baptism: “Your Father Who Looks On in Secret Will Repay You”"),
            brk("12:05", "Song No. 29"),
        ),
    ),
    ProgramSection(
        "Afternoon", Icons.Default.WbTwilight,
        listOf(
            brk("1:20", "Music"),
            brk("1:30", "Song No. 8 and Prayer"),
            talk("1:35", "Public Bible Discourse: Whom Can You Really Trust?"),
            talk("2:05", "Summary of The Watchtower"),
            brk("2:35", "Song No. 135 and Announcements"),
            talk("2:45", "Symposium: Trust In Jehovah’s Wisdom"),
            sub("When Guiding Your Children"),
            sub("When Planning Your Future"),
            sub("When Facing Temptation"),
            talk("3:30", "“Happy Is the One Trusting In Jehovah”"),
            brk("4:00", "Song No. 54 and Prayer"),
        ),
    ),
)

/**
 * One assembly program. Each talk (tappable row) has its own note, titled with the talk's name.
 * [noteSuffix] is added to the stored title so the two programs never clash: both contain
 * "Summary of The Watchtower" and the Baptism talk. The Branch Representative titles stay plain.
 */
private class AssemblyProgram(
    val label: String,
    val barTitle: String,
    val noteSuffix: String,
    val icon: ImageVector,
    val sections: List<ProgramSection>,
) {
    /** "Circuit Assembly Program" / "Circuit Assembly", shown under the page title. */
    val kind: String get() = label.substringBefore(" with ")
    fun noteTitle(row: ProgramRow) = row.title + noteSuffix
    val noteTitles: Set<String> =
        sections.flatMap { it.rows }.filter { it.kind != RowKind.Break }.map { it.title + noteSuffix }.toSet()
}

private val AssemblyPrograms = listOf(
    AssemblyProgram(
        "Circuit Assembly Program with Branch Representative", "Branch Representative", "",
        Icons.Default.Groups, BranchSections,
    ),
    AssemblyProgram(
        "Circuit Assembly with Circuit Overseer", "Circuit Overseer", " · Circuit Overseer",
        Icons.Default.Person, OverseerSections,
    ),
)

/** Index (0 = Branch Representative, 1 = Circuit Overseer) of the program [note] belongs to, or -1 for any other note. */
fun assemblyProgramIndex(note: NoteItem): Int {
    if (!note.category.equals(NotesEvent.Assemblies.label, ignoreCase = true)) return -1
    return AssemblyPrograms.indexOfFirst { note.title in it.noteTitles }
}

fun isAssemblyProgramNote(note: NoteItem): Boolean = assemblyProgramIndex(note) >= 0

/** Number of assembly programs (one grouped card each in the Notes list). */
val AssemblyProgramCount: Int get() = AssemblyPrograms.size

/**
 * Page opened from "Conventions" / "Assemblies" in the Notes side menu.
 *
 * Conventions:  [2027] -> three tabs (Friday | Saturday | Sunday), each with its own note.
 * Assemblies:   [2027] -> two cards (Branch Representative / Circuit Overseer) -> a note page for the one tapped.
 *
 * Every note is filed in the "Conventions" / "Assemblies" folder under a fixed title, so the
 * title and the folder can't be changed in the editor (same as the Daily Text and meeting notes).
 * Back goes one level up; from the first level it closes the page.
 */
@Composable
fun AssemblyConventionScreen(
    event: NotesEvent,
    onBack: () -> Unit,
    /** 0 / 1: opened from a program card in the Notes list, straight on that program; Back then closes the page. -1: normal. */
    startAtProgram: Int = -1,
) {
    val isConvention = event == NotesEvent.Conventions
    val folder = event.label
    val direct = startAtProgram in AssemblyPrograms.indices && !isConvention
    var yearOpen by rememberSaveable { mutableStateOf(direct) }
    var program by rememberSaveable { mutableIntStateOf(if (direct) startAtProgram else -1) }   // index into AssemblyPrograms, -1 = none
    var openTalk by rememberSaveable { mutableStateOf<String?>(null) }                          // stored title of the talk whose note is open

    // Keeps the last opened talk while the editor fades out, so it is not rebuilt with an empty title.
    var shownTalk by remember { mutableStateOf("") }
    openTalk?.let { shownTalk = it }

    // The bottom navigation stays visible on every page; it only hides while a note editor is open
    // (a program talk's note, or the convention day tabs, which are note editors).
    val setBottomBarHidden = LocalSetBottomBarHidden.current
    val hideNav = openTalk != null || (isConvention && yearOpen)
    LaunchedEffect(hideNav) { setBottomBarHidden(hideNav) }
    DisposableEffect(Unit) { onDispose { setBottomBarHidden(false) } }

    fun goBack() = when {
        openTalk != null -> openTalk = null
        program >= 0 -> if (direct) onBack() else program = -1
        yearOpen -> yearOpen = false
        else -> onBack()
    }
    // While a note is open the editor handles Back itself (unsaved-changes dialog) and calls onBack.
    BackHandler(enabled = openTalk == null && (yearOpen || program >= 0)) { goBack() }

    val level = when {
        openTalk != null -> 3
        program >= 0 -> 2
        yearOpen -> 1
        else -> 0
    }
    Crossfade(targetState = level, label = "assemblyConventionLevel") { lvl ->
        when (lvl) {
            0 -> YearListPage(event = event, onBack = ::goBack, onYearClick = { yearOpen = true })
            1 -> if (isConvention) ConventionDaysPage(onBack = ::goBack)
            else CircuitProgramsPage(onBack = ::goBack, onProgramClick = { program = it })
            3 -> ProgramNoteEditor(title = shownTalk, folder = folder, onBack = { openTalk = null })
            else -> ProgramPage(
                program = AssemblyPrograms[program.coerceIn(0, AssemblyPrograms.lastIndex)],
                onBack = ::goBack,
                onTalkClick = { openTalk = it },
            )
        }
    }
}

/** Level 0: just the year. */
@Composable
private fun YearListPage(event: NotesEvent, onBack: () -> Unit, onYearClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val isConvention = event == NotesEvent.Conventions
    Scaffold(
        containerColor = colors.surface,
        topBar = { BackBar(title = event.label, onBack = onBack) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 8.dp)) {
            EventCard(
                title = YEAR,
                subtitle = if (isConvention) "Friday · Saturday · Sunday" else "2 programs",
                icon = Icons.Default.CalendarMonth,
                tile = if (isConvention) colors.tertiaryContainer else colors.primaryContainer,
                tint = if (isConvention) colors.onTertiaryContainer else colors.onPrimaryContainer,
                onClick = onYearClick,
            )
        }
    }
}

/** Conventions, level 1: three tabs at the top. */
@Composable
private fun ConventionDaysPage(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState(initialPage = 0, pageCount = { Days.size })
    Scaffold(
        containerColor = colors.surface,
        topBar = {
            Column {
                BackBar(title = "Convention $YEAR", onBack = onBack)
                PrimaryTabRow(selectedTabIndex = pager.currentPage, containerColor = colors.surface) {
                    Days.forEachIndexed { i, day ->
                        Tab(
                            selected = pager.currentPage == i,
                            onClick = { scope.launch { pager.animateScrollToPage(i) } },
                            text = { Text(day) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize().padding(padding)) { page ->
            FixedNote(noteTitle = "Convention $YEAR \u00B7 ${Days[page]}", folder = NotesEvent.Conventions.label, onBack = onBack)
        }
    }
}

/** Assemblies, level 1: the two program cards. */
@Composable
private fun CircuitProgramsPage(onBack: () -> Unit, onProgramClick: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Scaffold(
        containerColor = colors.surface,
        topBar = { BackBar(title = "Assembly $YEAR", onBack = onBack) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AssemblyPrograms.forEachIndexed { i, p ->
                EventCard(
                    title = "${i + 1}. ${p.label}",
                    subtitle = null,
                    icon = p.icon,
                    tile = colors.primaryContainer,
                    tint = colors.onPrimaryContainer,
                    onClick = { onProgramClick(i) },
                )
            }
        }
    }
}

/** Assemblies > a program: the printed program. Tap a talk to open its note. */
@Composable
private fun ProgramPage(program: AssemblyProgram, onBack: () -> Unit, onTalkClick: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    remember(context) { NotesRepository.init(context); true }
    // Talks that already have a note get a small badge.
    val withNote = remember(NotesRepository.notes) {
        NotesRepository.notes.filter(::isAssemblyProgramNote).map { it.title }.toSet()
    }
    Scaffold(
        containerColor = colors.surface,
        topBar = { BackBar(title = program.barTitle, subtitle = "${program.kind} · $YEAR", onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            program.sections.forEach { section ->
                item(key = "${program.barTitle}-${section.label}") {
                    Column {
                        Row(Modifier.padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(14.dp), color = colors.secondaryContainer, modifier = Modifier.size(40.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(section.icon, contentDescription = null, tint = colors.onSecondaryContainer)
                                }
                            }
                            Spacer(Modifier.size(12.dp))
                            Text(section.label, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                        }
                        Surface(shape = RoundedCornerShape(AppTokens.GroupOuter), color = colors.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                            Column {
                                section.rows.forEachIndexed { i, row ->
                                    if (i > 0) HorizontalDivider(Modifier.padding(horizontal = AppTokens.ScreenMargin), color = colors.outlineVariant.copy(alpha = 0.5f))
                                    ProgramRowView(row = row, hasNote = program.noteTitle(row) in withNote, onClick = { onTalkClick(program.noteTitle(row)) })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgramRowView(row: ProgramRow, hasNote: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val feedback = rememberAppFeedback()
    val tappable = row.kind != RowKind.Break
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (tappable) Modifier.pressScaleClickable(pressedScale = 0.98f) { feedback.click(); onClick() } else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (row.kind == RowKind.SubTalk) {
            Text("•  ${row.title}", style = typography.bodyLarge, fontWeight = FontWeight.Medium, color = colors.onSurface, modifier = Modifier.weight(1f))
        } else {
            Text(
                row.time.orEmpty(),
                style = typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.primary,
                modifier = Modifier.width(56.dp),
            )
            Text(
                row.title,
                style = typography.bodyLarge,
                fontWeight = if (tappable) FontWeight.Medium else FontWeight.Normal,
                color = if (tappable) colors.onSurface else colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        }
        if (hasNote) {
            Surface(shape = MaterialShapes.Cookie9Sided.toShape(), color = colors.primary, modifier = Modifier.padding(start = 8.dp).size(14.dp)) {}
        }
        if (tappable) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.onSurfaceVariant)
        }
    }
}

/** The full note editor for one talk; the title is the talk's name and cannot be changed, nor can the folder. */
@Composable
private fun ProgramNoteEditor(title: String, folder: String, onBack: () -> Unit) {
    val context = LocalContext.current
    remember(context) { NotesRepository.init(context); true }
    val existing = remember(title) {
        NotesRepository.notes.firstOrNull { isAssemblyProgramNote(it) && it.title == title }
    }
    key(title) {
        NoteEditorView(
            initialNote = existing,
            lockedTitle = title,
            initialFolder = folder,
            categories = NotesRepository.categories,
            onSave = { draft, existingId -> NotesRepository.save(draft, existingId) },
            onBack = onBack,
            onDelete = { id ->
                NotesRepository.delete(id)
                onBack()
            },
        )
    }
}

/** The single card the Notes list shows in place of all the notes of one program ([programIndex] 0 = Branch Representative, 1 = Circuit Overseer). */
@Composable
fun AssemblyProgramGroupCard(programIndex: Int, noteCount: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val p = AssemblyPrograms[programIndex.coerceIn(0, AssemblyPrograms.lastIndex)]
    EventCard(
        title = p.label,
        subtitle = "Assemblies · $YEAR · $noteCount note${if (noteCount == 1) "" else "s"}",
        icon = p.icon,
        tile = colors.primaryContainer,
        tint = colors.onPrimaryContainer,
        onClick = { onClick() },
        modifier = modifier,
    )
}

/** Title of the program's card in the Notes list (used for search). */
fun assemblyProgramLabel(programIndex: Int): String = AssemblyPrograms[programIndex.coerceIn(0, AssemblyPrograms.lastIndex)].label

/**
 * The full note editor for ONE note with a fixed title (created on first save, found again by its
 * title afterwards). The folder is fixed too, so the editor hides its folder button.
 */
@Composable
private fun FixedNote(noteTitle: String, folder: String, onBack: () -> Unit) {
    val context = LocalContext.current
    remember(context) { NotesRepository.init(context); true }
    // Bumped after a delete so the editor restarts empty for the same title.
    var resetTick by rememberSaveable { mutableIntStateOf(0) }
    val existing = remember(noteTitle, resetTick) { NotesRepository.notes.firstOrNull { it.title == noteTitle } }
    key(noteTitle, resetTick) {
        NoteEditorView(
            initialNote = existing,
            fixedTitle = noteTitle,
            embedded = true,
            categories = NotesRepository.categories,
            initialFolder = folder,
            onSave = { draft, existingId -> NotesRepository.save(draft, existingId) },
            onBack = onBack,
            onDelete = { id ->
                NotesRepository.delete(id)
                resetTick++
            },
        )
    }
}

@Composable
private fun BackBar(title: String, onBack: () -> Unit, subtitle: String? = null) {
    StudyTopBar(
        title = title,
        subtitle = subtitle,
        keepTitleInPlace = subtitle != null,
        navigationIcon = {
            ExpressiveBackButton(onClick = onBack)
        },
    )
}

@Composable
private fun EventCard(
    title: String,
    subtitle: String?,
    icon: ImageVector,
    tile: Color,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val feedback = rememberAppFeedback()
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainer,
        modifier = modifier.fillMaxWidth().clickable { feedback.click(); onClick() },
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = tile, modifier = Modifier.size(48.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, tint = tint) }
            }
            Spacer(Modifier.size(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = typography.titleMedium, color = colors.onSurface)
                if (subtitle != null) {
                    Text(subtitle, style = typography.bodyMedium, color = colors.onSurfaceVariant)
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.onSurfaceVariant)
        }
    }
}
