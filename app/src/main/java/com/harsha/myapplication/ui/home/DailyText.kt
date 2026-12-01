@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
package com.harsha.myapplication.ui.home

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.Surface
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.ui.unit.dp
import com.harsha.myapplication.data.DailyEntry
import com.harsha.myapplication.data.DailyTextRepository
import com.harsha.myapplication.data.NotesRepository
import com.harsha.myapplication.scripture.BibleData
import com.harsha.myapplication.scripture.ScriptureDetector
import com.harsha.myapplication.scripture.ScriptureReference
import com.harsha.myapplication.ui.bible.ScriptureBottomSheet
import com.harsha.myapplication.ui.components.StudyBarIconButton
import com.harsha.myapplication.ui.components.StudyTopBar
import com.harsha.myapplication.ui.components.appSharedBoundsOrNone
import com.harsha.myapplication.ui.notes.NoteEditorView
import com.harsha.myapplication.ui.editor.ScriptureBlue
import com.harsha.myapplication.ui.editor.ScriptureBlueDark
import com.harsha.myapplication.ui.editor.ScriptureRed
import com.harsha.myapplication.ui.editor.ScriptureRedDark
import com.harsha.myapplication.ui.theme.revealOnEnter
import com.harsha.myapplication.ui.theme.AppTokens
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val RadiusLarge = AppTokens.GroupOuter

/**
 * Daily text screen. Swipe left / right to switch between Reading and your own note for the day; the arrows beside the
 * date move to the previous / next day.
 */
@Composable
fun DailyTextScreen(
    initialIndex: Int = 0,
    onBack: () -> Unit = {},
) {
    val context = LocalContext.current
    DailyTextRepository.init(context)
    val colors = MaterialTheme.colorScheme
    // Same language as Home: always the selected Bible's language.
    val lang = rememberBibleDailyLang()
    val dataVersion = DailyTextRepository.version
    val entries = remember(lang, dataVersion) { DailyTextRepository.window(lang) }
    var dayIndex by rememberSaveable { mutableIntStateOf(initialIndex) }
    val safeDay = dayIndex.coerceIn(0, (entries.size - 1).coerceAtLeast(0))
    val current = entries.getOrNull(safeDay)
    var selectedReference by remember { mutableStateOf<ScriptureReference?>(null) }

    // Page 0 = Reading (default), page 1 = Notes.
    val tabPager = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val scope = rememberCoroutineScope()

    Scaffold(
        modifier = Modifier.appSharedBoundsOrNone(key = "daily-card", cornerRadius = RadiusLarge),
        topBar = {
            StudyTopBar(
                title = "Daily Text",
                navigationIcon = {
                    StudyBarIconButton(
                        onClick = onBack,
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                    )
                },
                actions = {
                    StudyBarIconButton(
                        onClick = {
                            current?.let { e ->
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "“${e.scriptureText}” — ${e.scripture}\n\n${mainCommentary(e.commentary)}")
                                }
                                context.startActivity(Intent.createChooser(send, null))
                            }
                        },
                        icon = Icons.Default.Share,
                        contentDescription = "Share",
                    )
                },
            )
        },
        containerColor = colors.background,
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .revealOnEnter(index = 2)
        ) {
            if (current == null) {
                // Not downloaded yet: same card as Home (the daily text comes with the Bible).
                DailyTextDownloadCard(
                    height = 168.dp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            } else {
                ReadingNotesToggle(
                    position = {
                        (tabPager.currentPage + tabPager.currentPageOffsetFraction).coerceIn(0f, 1f)
                    },
                    onSelect = { page ->
                        scope.launch { tabPager.animateScrollToPage(page) }
                    },
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
                HorizontalPager(state = tabPager, modifier = Modifier.fillMaxSize()) { page ->
                    if (page == 0) {
                        ReadingPage(
                            e = current,
                            hasPrevious = safeDay > 0,
                            hasNext = safeDay < entries.size - 1,
                            onPrevious = { dayIndex = safeDay - 1 },
                            onNext = { dayIndex = safeDay + 1 },
                            onScriptureClick = { selectedReference = it },
                        )
                    } else {
                        NotesPage(e = current, onBack = onBack)
                    }
                }
            }
        }
    }

    // Same bottom sheet the notes open when a scripture is tapped.
    selectedReference?.let { ref ->
        ScriptureBottomSheet(
            reference = ref,
            onDismiss = { selectedReference = null },
        )
    }
}

@Composable
private fun ReadingPage(
    e: DailyEntry,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onScriptureClick: (ScriptureReference) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val body = MaterialTheme.typography.bodyLarge
    val (commentary, _) = splitCommentary(e.commentary)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // Date: English, same format as the Home card, larger than the body text.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious, enabled = hasPrevious) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day")
            }
            Text(
                e.date.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH)),
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = colors.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onNext, enabled = hasNext) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next day")
            }
        }
        Spacer(Modifier.height(12.dp))

        Column(Modifier.padding(horizontal = 8.dp)) {
            // Scripture text: same size as the commentary, but bold.
            Text(
                rememberScriptureText("“${e.scriptureText.trim()}”", onScriptureClick),
                style = body,
                fontWeight = FontWeight.Bold,
                lineHeight = body.lineHeight * 1.15f,
                color = colors.onBackground,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                rememberScriptureText(e.scripture.trim(), onScriptureClick),
                style = MaterialTheme.typography.titleMedium,
                color = colors.primary,
            )
            Spacer(Modifier.height(20.dp))
            Text(
                rememberScriptureText(commentary, onScriptureClick),
                style = body,
                lineHeight = body.lineHeight * 1.15f,
                color = colors.onBackground,
            )
        }
        Spacer(Modifier.height(32.dp))
    }
}

/** Folder the per-day notes are filed under in the Notes list. */
private const val DAILY_NOTE_FOLDER = "Daily Text"

/** One note per day; the title is never shown in the editor, it only identifies the day. */
private fun dailyNoteTitle(date: LocalDate) = NotesRepository.DAILY_TITLE_PREFIX + date

/**
 * Notes tab: the full note editor (formatting, lists, images, find, undo / redo, scripture
 * detection ...) without a title field. Every day has its own note, saved in the Notes list.
 */
@Composable
private fun NotesPage(e: DailyEntry, onBack: () -> Unit) {
    val context = LocalContext.current
    remember(context) { NotesRepository.init(context); true }
    val title = remember(e.date) { dailyNoteTitle(e.date) }
    // Bumped after a delete so the editor restarts empty for the same day.
    var resetTick by rememberSaveable { mutableIntStateOf(0) }
    val existing = remember(e.date, resetTick) {
        NotesRepository.notes.firstOrNull { it.title == title }
    }
    key(e.date, resetTick) {
        NoteEditorView(
            initialNote = existing,
            fixedTitle = title,
            embedded = true,
            categories = NotesRepository.categories,
            initialFolder = DAILY_NOTE_FOLDER,
            onSave = { draft, existingId -> NotesRepository.save(draft, existingId) },
            onBack = onBack,
            onDelete = { id ->
                NotesRepository.delete(id)
                resetTick++
            },
        )
    }
}

/**
 * Two-option pill ("Reading" | "Notes"). The filled pill follows the pager, so it slides while you
 * swipe the content and springs into place after a tap. Drag across the pill to switch as well.
 */
@Composable
private fun ReadingNotesToggle(
    position: () -> Float,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val labels = listOf("Reading", "Notes")
    val currentOnSelect by rememberUpdatedState(onSelect)
    val selected = position().roundToInt()

    BoxWithConstraints(
        modifier
            .widthIn(max = 360.dp)
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(colors.surfaceContainerHigh)
            .padding(4.dp)
    ) {
        val segmentPx = constraints.maxWidth / 2f
        Box(
            Modifier
                .offset { IntOffset((segmentPx * position()).roundToInt(), 0) }
                .width(maxWidth / 2)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(colors.primary)
        )
        Row(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        val index = (change.position.x / size.width * 2).toInt().coerceIn(0, 1)
                        if (index != position().roundToInt()) currentOnSelect(index)
                    }
                }
        ) {
            labels.forEachIndexed { i, label ->
                val textColor by animateColorAsState(
                    targetValue = if (i == selected) colors.onPrimary else colors.onSurfaceVariant,
                    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                    label = "toggleText",
                )
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClickLabel = "Show $label",
                        ) { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = MaterialTheme.typography.labelLargeEmphasized, color = textColor)
                }
            }
        }
    }
}

/**
 * [text] with every scripture reference coloured exactly like in the notes (blue; red when the
 * reference does not exist in the active Bible) and tappable. Detection runs off the main thread, so
 * the text appears immediately and the highlights follow a moment later.
 */
@Composable
private fun rememberScriptureText(
    text: String,
    onClick: (ScriptureReference) -> Unit,
): AnnotatedString {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val blue = if (dark) ScriptureBlueDark else ScriptureBlue
    val red = if (dark) ScriptureRedDark else ScriptureRed
    val bibleVersion = BibleData.version   // re-detect when the Bible is switched
    val onClickState = rememberUpdatedState(onClick)

    val found by produceState(emptyList<Pair<ScriptureReference, Boolean>>(), text, bibleVersion) {
        value = withContext(Dispatchers.Default) {
            try {
                ScriptureDetector.extractReferences(text).toList().map { it to BibleData.isValidPassage(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                emptyList()
            }
        }
    }

    return remember(text, found, blue, red) {
        buildAnnotatedString {
            append(text)
            found.forEach { (ref, valid) ->
                val start = ref.startIndex.coerceIn(0, text.length)
                val end = ref.endIndex.coerceIn(start, text.length)
                if (end > start) {
                    addLink(
                        LinkAnnotation.Clickable(
                            tag = "scripture",
                            styles = TextLinkStyles(SpanStyle(color = if (valid) blue else red)),
                            linkInteractionListener = { onClickState.value(ref) },
                        ),
                        start,
                        end,
                    )
                }
            }
        }
    }
}

/** Data files append the quoted verses as "^ (Ref) text" after the commentary; separate them. */
private fun splitCommentary(raw: String): Pair<String, List<String>> {
    val parts = raw.split(" ^ ")
    val body = parts.first().trim()
    val notes = parts.drop(1).map { it.trim() }.filter { it.isNotEmpty() }
    return body to notes
}

private fun mainCommentary(raw: String) = splitCommentary(raw).first
