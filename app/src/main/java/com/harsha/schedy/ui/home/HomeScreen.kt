@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.schedy.ui.home

import com.harsha.schedy.ui.components.PullRefreshLoadingIndicator
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.layout.ContentScale
import com.harsha.schedy.data.BackupRepository
import com.harsha.schedy.ui.settings.rememberRemoteImage
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.*
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import com.harsha.schedy.data.DailyLang
import com.harsha.schedy.data.DailyTextRepository
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.lerp as lerpColor   // alias: ui.util.lerp (Float) is also imported
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.harsha.schedy.*
import com.harsha.schedy.ui.components.appSharedBoundsOrNone
import com.harsha.schedy.ui.theme.AppShapes
import com.harsha.schedy.ui.theme.ShapeScale
import com.harsha.schedy.ui.theme.AppTokens
import com.harsha.schedy.ui.theme.StudyDeepGreen
import com.harsha.schedy.ui.theme.StudyGreenTint
import com.harsha.schedy.ui.theme.StudyGreenTrack
import com.harsha.schedy.ui.theme.ThemeShapes
import com.harsha.schedy.ui.theme.Motion
import com.harsha.schedy.ui.theme.StudyDeepGreenDarkMode
import com.harsha.schedy.ui.theme.StudyEmerald
import com.harsha.schedy.ui.theme.pressScale
import com.harsha.schedy.ui.theme.pressScaleClickable
import com.harsha.schedy.ui.theme.rememberAppFeedback
import com.harsha.schedy.ui.settings.NotificationBlockedBanner
import com.harsha.schedy.ui.settings.NotificationAlarmsBanner
import com.harsha.schedy.ui.theme.revealOnEnter
import com.harsha.schedy.data.HomeCard
import com.harsha.schedy.data.HomeLayoutRepository
import com.harsha.schedy.data.HoursRepository
import com.harsha.schedy.data.PeopleRepository
import com.harsha.schedy.data.SetupRepository
import com.harsha.schedy.data.PersonRecord
import com.harsha.schedy.ui.components.StudyTopBar
import com.harsha.schedy.ui.components.BackupStatusAction
import com.harsha.schedy.ui.components.StudyBarIconButton
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import com.harsha.schedy.ui.people.PersonCard
import com.harsha.schedy.ui.people.PersonDetailScreen
import com.harsha.schedy.ui.people.PersonEditScreen
import com.harsha.schedy.ui.people.daysFromToday
import com.harsha.schedy.ui.people.startOfDay
import com.harsha.schedy.ui.people.visitTimeMinutes
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.outlined.Book
import androidx.compose.ui.unit.IntSize
import androidx.core.content.ContextCompat
import com.harsha.schedy.scripture.BibleData
import com.harsha.schedy.scripture.BibleDownloads
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

// ── Design tokens (kept in sync with M3 + brand) ────────────────────────────
private val ScreenMargin = AppTokens.ScreenMargin
private val RadiusLarge = AppTokens.GroupOuter          // 28.dp — matches AppShapes.largeIncreased
// The sheet's top corners: Material 3 Expressive "extra large" (32dp, one step up from the 28dp cards), so
// the sheet reads as a distinct, larger surface than the cards inside it.
private val SheetTopRadius = ShapeScale.extraLarge
private val RadiusSmall = AppTokens.PressedCorner       // 18.dp — was 20; aligned with People/Settings press morph
private val DailyCardHeight = 168.dp
private val SheetFirstGap = 4.dp
private val HeroCollapseRange = 200.dp
private val SheetSectionGap = AppTokens.SectionGap
private val SheetTitleToContent = 10.dp
private val SheetCardGap = AppTokens.ItemGap
// Last people list loaded for Home, kept for the process so returning to Home shows it instantly
// (the real reload still runs on every resume).
private var lastLoadedPeople: List<PersonRecord>? = null
private const val OverdueCollapsedCount = 5   // overdue list shows this many until "Show all"
private val MonthlyCardHeight = 128.dp

// ── Palette-aware colors for the Monthly progress + Daily text cards ─────────
@Immutable
private data class HomeCardColors(
    val container: Color,    // card background
    val onContainer: Color,  // main text on the card
    val accent: Color,       // ring progress, "Completed", verse reference
    val track: Color,        // unfilled ring track
)

/** Colors for the Monthly progress and Daily text cards: the deep green look, light or dark. */
@Composable
private fun rememberHomeCardColors(): HomeCardColors {
    val dark = isSystemInDarkTheme()
    return remember(dark) {
        HomeCardColors(
            container = if (dark) StudyDeepGreenDarkMode else StudyDeepGreen,
            onContainer = Color.White,
            accent = StudyEmerald,
            track = StudyGreenTrack,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Suppress("UNUSED_PARAMETER")
@Composable
fun HomeScreen(
    daily: List<DailyItem> = rememberDailyItems(),
    onPersonalStudyClick: () -> Unit = {},
    onNotesTabClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onBibleTabClick: () -> Unit = {},
    onAddNotesClick: () -> Unit = {},
    onAddHoursClick: () -> Unit = {},
    onLogHours: (hours: Double, date: Date) -> Unit = { _, _ -> },
    onMonthlyProgressClick: () -> Unit = {},
    onSetupMeetingsClick: () -> Unit = {},
    onMeetingCardClick: () -> Unit = {},
    onAddPersonClick: () -> Unit = {},
    onEditLogClick: () -> Unit = {},
    onViewMoreClick: () -> Unit = {},
    onDailyTextClick: (Int) -> Unit = {},
) {
    // The daily text always follows the selected Bible language.
    val dailyLang = rememberBibleDailyLang()
    LaunchedEffect(dailyLang) {
        // Keep the Daily Text screen (and the day index Home passes to it) on the same language.
        if (DailyTextRepository.language != dailyLang && DailyTextRepository.hasData(dailyLang)) {
            DailyTextRepository.selectLanguage(dailyLang)
        }
    }
    val todayIndex = remember(daily, dailyLang) {
        val anchor = DailyTextRepository.anchorDate(lang = dailyLang)?.toString()
        daily.indexOfFirst { it.isoDate == anchor }.takeIf { it >= 0 } ?: 0
    }
    var dayIndex by remember(daily) { mutableIntStateOf(todayIndex) }
    var showAddHoursSheet by remember { mutableStateOf(false) }
    var showAddPerson by rememberSaveable { mutableStateOf(false) }
    var showDailyDownloadSheet by rememberSaveable { mutableStateOf(false) }
    var overdueExpanded by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    // People are parsed from JSON in SharedPreferences, so they load off the main thread. The last
    // result is cached for the process: coming back to Home shows the list at once (no pop-in, and no
    // "empty" flash) while the fresh copy loads. Bump [peopleReload] to reload.
    var people by remember { mutableStateOf(lastLoadedPeople ?: emptyList()) }
    var peopleLoaded by remember { mutableStateOf(lastLoadedPeople != null) }
    var peopleReload by remember { mutableIntStateOf(0) }
    var selectedPersonId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(peopleReload) {
        val loaded = withContext(Dispatchers.IO) { PeopleRepository.load(context) }
        lastLoadedPeople = loaded
        people = loaded
        peopleLoaded = true
    }

    // Overdue / Today / Upcoming depend on today's date, not only on the people list. Without this key a
    // reload that returns the same people would not recompute them after midnight.
    var todayKey by remember { mutableLongStateOf(startOfDay(Date())) }
    LifecycleResumeEffect(Unit) {
        todayKey = startOfDay(Date())
        if (peopleLoaded) peopleReload++   // first load is already running from the effect above
        onPauseOrDispose {}
    }
    // Also roll over if the app stays open across midnight (no resume happens then).
    LaunchedEffect(todayKey) {
        val nextMidnight = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        delay((nextMidnight - System.currentTimeMillis()).coerceAtLeast(1_000L))
        todayKey = startOfDay(Date())
    }
    // Visits whose date has passed. Most overdue first.
    val overdue = remember(people, todayKey) {
        people.filter { (daysFromToday(it) ?: 0) < 0 }
            .sortedWith(compareBy({ daysFromToday(it) }, { visitTimeMinutes(it) }))
    }
    val dueToday = remember(people, todayKey) {
        people.filter { daysFromToday(it) == 0 }.sortedBy { visitTimeMinutes(it) }
    }
    val upcoming = remember(people, todayKey) {
        people.filter { daysFromToday(it) in 1..2 }
            .sortedWith(compareBy({ it.nextVisitDate }, { visitTimeMinutes(it) }))
    }

    // Which top cards appear, and in what order, comes from Customize App.
    val cards = HomeLayoutRepository.layout.visibleCards
    val sectionPager = rememberPagerState(
        initialPage = HomeLayoutRepository.layout.startIndex(),
        pageCount = { cards.size },
    )
    val scope = rememberCoroutineScope()
    val feedback = rememberAppFeedback()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    // ── Pull-to-refresh (M3 LoadingIndicator) ───────────────────────────────
    var isRefreshing by remember { mutableStateOf(false) }
    val pullRefreshState = rememberPullToRefreshState()
    val onRefresh: () -> Unit = {
        isRefreshing = true
        scope.launch {
            // Keep the indicator up for a minimum time so it never just flashes.
            val minimumShown = launch { delay(600) }
            todayKey = startOfDay(Date())
            val loaded = withContext(Dispatchers.IO) { PeopleRepository.load(context) }
            lastLoadedPeople = loaded
            people = loaded
            peopleLoaded = true
            // ── Add any other Home refresh work here (daily text, hours, ...) ──
            minimumShown.join()
            isRefreshing = false
        }
    }

    val pageScroll = rememberScrollState()
    var heroHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val collapseRangePx = remember(density) { with(density) { HeroCollapseRange.toPx() } }

    val fullSheetPx by remember {
        derivedStateOf { minOf(heroHeightPx, pageScroll.maxValue) }
    }
    val canScrollSheet by remember { derivedStateOf { fullSheetPx > 0 } }
    val sheetRaised by remember {
        derivedStateOf { fullSheetPx > 0 && pageScroll.value > fullSheetPx / 2 }
    }
    val toggleSheet: () -> Unit = {
        feedback.tick()
        scope.launch {
            pageScroll.animateScrollTo(
                value = if (sheetRaised) 0 else fullSheetPx,
                animationSpec = Motion.spatialDefault,
            )
        }
    }

    // Snap sheet to only two resting positions
    val isDragging by pageScroll.interactionSource.collectIsDraggedAsState()
    var dragStartValue by remember { mutableIntStateOf(0) }
    LaunchedEffect(isDragging) {
        if (isDragging) {
            dragStartValue = pageScroll.value
        } else {
            snapshotFlow { pageScroll.isScrollInProgress }.first { !it }
            val full = fullSheetPx
            val v = pageScroll.value
            if (full > 0 && v in 1 until full) {
                val target = when {
                    v > dragStartValue -> full
                    v < dragStartValue -> 0
                    else -> if (v > full / 2) full else 0
                }
                pageScroll.animateScrollTo(target, Motion.spatialDefault)
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .background(colors.background)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
        ) {
            StudyTopBar(
                title = "Home",
                scrollBehavior = scrollBehavior,
                // Theme surface: pure white in light mode (see MyApplicationTheme), the dark surface in dark mode.
                containerColor = colors.surface,
                scrolledContainerColor = colors.surface,   // keeps the same colour when content scrolls under it
                // Backup cloud first, Google account avatar (opens Settings) to its right.
                showBackupStatus = false,
                actions = {
                    BackupStatusAction()
                    AccountAvatarButton(onClick = onSettingsClick)
                },
            )

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                state = pullRefreshState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                indicator = {
                    PullRefreshLoadingIndicator(
                        state = pullRefreshState,
                        isRefreshing = isRefreshing,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                },
            ) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val viewportHeight = maxHeight
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(pageScroll)
                    ) {
                        // ── Hero ────────────────────────────────────────────────
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .onSizeChanged { heroHeightPx = it.height }
                                .graphicsLayer {
                                    val y = pageScroll.value.toFloat()
                                    val f = (y / collapseRangePx).coerceIn(0f, 1f)
                                    translationY = y.coerceAtMost(collapseRangePx * 2f) * 0.45f
                                    alpha = 1f - f
                                    val s = lerp(1f, 0.94f, f)
                                    scaleX = s
                                    scaleY = s
                                    transformOrigin = TransformOrigin(0.5f, 0f)
                                }
                        ) {
                            HorizontalPager(
                                state = sectionPager,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .revealOnEnter(index = 0, playOnceKey = "home-pager"),
                                verticalAlignment = Alignment.Top,
                            ) { page ->
                                Box(
                                    Modifier.graphicsLayer {
                                        val o = ((sectionPager.currentPage - page) + sectionPager.currentPageOffsetFraction)
                                            .absoluteValue.coerceIn(0f, 1f)
                                        val sc = 1f - 0.06f * o
                                        scaleX = sc
                                        scaleY = sc
                                        alpha = 1f - 0.5f * o
                                    }
                                ) {
                                    when (cards.getOrNull(page) ?: HomeCard.Ministry) {
                                        HomeCard.Notes -> Column(Modifier.fillMaxWidth()) {
                                            SectionTitle("Personal study", icon = Icons.Default.PushPin)
                                            PinnedCard(
                                                height = DailyCardHeight,
                                                icon = Icons.Outlined.PushPin,
                                                message = "Pin a note to keep it always here",
                                                buttonLabel = "Pin a note",
                                                onClick = onPersonalStudyClick,
                                            )
                                        }
                                        HomeCard.Ministry -> Column(Modifier.fillMaxWidth()) {
                                            SectionTitle("Monthly progress")
                                            MonthlyProgressPanel(height = DailyCardHeight, onClick = { feedback.click(); onMonthlyProgressClick() })
                                        }
                                        HomeCard.DailyText -> Column(Modifier.fillMaxWidth()) {
                                            SectionTitle("Daily text")
                                            if (daily.isEmpty()) {
                                                // No daily text on this device yet: it downloads with the Bible.
                                                DailyTextPremiumDownloadCard(
                                                    height = DailyCardHeight,
                                                    onDownloadClick = {
                                                        feedback.click()
                                                        showDailyDownloadSheet = true
                                                    },
                                                    modifier = Modifier.padding(horizontal = ScreenMargin),
                                                )
                                            } else {
                                                DailyTextRow(
                                                    items = daily,
                                                    index = dayIndex,
                                                    todayIndex = todayIndex,
                                                    height = DailyCardHeight,
                                                    onIndexChange = { dayIndex = it },
                                                    onDailyTextClick = onDailyTextClick,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(20.dp))
                            DotIndicator(
                                count = cards.size,
                                selected = sectionPager.currentPage,
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .revealOnEnter(index = 2, playOnceKey = "home-dots"),
                                onDotClick = {
                                    feedback.select()
                                    scope.launch {
                                        sectionPager.animateScrollToPage(it, animationSpec = Motion.spatialDefault)
                                    }
                                },
                            )
                            Spacer(Modifier.height(20.dp))

                            Box(Modifier.revealOnEnter(index = 3, playOnceKey = "home-actions")) {
                                ActionButtons(
                                    onAddNotesClick = {
                                        feedback.click()
                                        onAddNotesClick()
                                    },
                                    onAddHoursClick = {
                                        feedback.click()
                                        showAddHoursSheet = true
                                    },
                                    onAddPersonClick = {
                                        feedback.click()
                                        showAddPerson = true
                                        onAddPersonClick()
                                    },
                                )
                            }
                            Spacer(Modifier.height(24.dp))
                        }

                        // ── Bottom sheet ────────────────────────────────────────
                        val hasOverdue = overdue.isNotEmpty()
                        val hasToday = dueToday.isNotEmpty()
                        val hasUpcoming = upcoming.isNotEmpty()

                        // Nothing overdue / due: first-run screen or "All caught up".
                        val showEmpty = peopleLoaded && !hasOverdue && !hasToday && !hasUpcoming
                        // An empty sheet should not be raisable (there is nothing under the hero worth
                        // revealing), so it only fills the space below the hero. With content, it keeps the
                        // full viewport height so it can be raised over the hero as before.
                        val heroDp = with(density) { heroHeightPx.toDp() }
                        val sheetMinHeight by animateDpAsState(
                            targetValue = if (showEmpty) maxOf(0.dp, viewportHeight - heroDp) else viewportHeight,
                            animationSpec = Motion.spatialDefaultDp,
                            label = "sheetMinHeight",
                        )

                        // Separation from the hero behind it, the Material way: a soft elevation shadow (level 4,
                        // stronger than the default so it is visible along the top edge, which the default light
                        // angle barely lights) plus a hairline edge that keeps the boundary visible in dark theme,
                        // where shadows disappear.
                        val sheetDark = colors.surface.luminance() < 0.5f
                        val sheetShape = RoundedCornerShape(topStart = SheetTopRadius, topEnd = SheetTopRadius)
                        val sheetShadow = Color.Black.copy(alpha = if (sheetDark) 0.55f else 0.30f)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = sheetMinHeight)
                                .revealOnEnter(index = 4, playOnceKey = "home-people-sheet")
                                .shadow(
                                    elevation = 16.dp,
                                    shape = sheetShape,
                                    clip = false,
                                    ambientColor = sheetShadow,
                                    spotColor = sheetShadow,
                                ),
                            shape = sheetShape,
                            color = colors.surfaceContainerLowest,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                            border = BorderStroke(
                                1.dp,
                                colors.outlineVariant.copy(alpha = if (sheetDark) 0.55f else 0.35f),
                            ),
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                // Handle
                                val handleSource = remember { MutableInteractionSource() }
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(24.dp)
                                        .clickable(
                                            interactionSource = handleSource,
                                            indication = null,
                                            enabled = canScrollSheet,
                                            onClickLabel = if (sheetRaised) "Lower sheet" else "Raise sheet",
                                            role = Role.Button,
                                            onClick = toggleSheet,
                                        ),
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    Box(
                                        Modifier
                                            .padding(top = 10.dp)
                                            .width(36.dp)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(colors.onSurfaceVariant.copy(alpha = 0.28f))
                                    )
                                }

                                // Notification problems (hidden unless Android is blocking reminders).
                                NotificationBlockedBanner(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(start = ScreenMargin, end = ScreenMargin, bottom = 8.dp)
                                )
                                NotificationAlarmsBanner(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(start = ScreenMargin, end = ScreenMargin, bottom = 8.dp)
                                )

                                // Meetings: a setup prompt until configured, a "Meeting today" card on meeting days.
                                val meetingPrefs = com.harsha.schedy.data.MeetingRepository.prefs
                                val meetingsToday = com.harsha.schedy.notifications.MeetingLogic
                                    .meetingsToday(meetingPrefs.meetings)
                                if (!meetingPrefs.isConfigured && !meetingPrefs.promptDismissed) {
                                    MeetingSetupCard(
                                        onSetup = { feedback.click(); onSetupMeetingsClick() },
                                        modifier = Modifier.padding(start = ScreenMargin, end = ScreenMargin, bottom = 8.dp),
                                    )
                                }
                                if (meetingsToday.isNotEmpty()) {
                                    MeetingDayCard(
                                        meetings = meetingsToday,
                                        onClick = { feedback.click(); onMeetingCardClick() },
                                        modifier = Modifier.padding(start = ScreenMargin, end = ScreenMargin, bottom = 8.dp),
                                    )
                                }

                                if (hasOverdue) {
                                    SheetSectionTitle("Overdue", topGap = SheetFirstGap)
                                    // A long backlog must not push Today/Upcoming off screen: collapse to the
                                    // most overdue few, with a toggle for the rest.
                                    Column(Modifier.animateContentSize(Motion.spatialDefault<IntSize>())) {
                                        DueCards(
                                            people = if (overdueExpanded) overdue else overdue.take(OverdueCollapsedCount),
                                            onPersonClick = { id: String -> feedback.click(); selectedPersonId = id },
                                        )
                                        if (overdue.size > OverdueCollapsedCount) {
                                            TextButton(
                                                onClick = { feedback.click(); overdueExpanded = !overdueExpanded },
                                                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                                            ) {
                                                Text(
                                                    if (overdueExpanded) "Show less" else "Show all (${overdue.size})",
                                                    style = typography.labelLargeEmphasized,
                                                )
                                            }
                                        }
                                    }
                                }

                                if (hasToday) {
                                    SheetSectionTitle(
                                        "Today",
                                        topGap = if (hasOverdue) SheetSectionGap else SheetFirstGap,
                                    )
                                    DueCards(
                                        people = dueToday,
                                        onPersonClick = { id: String -> feedback.click(); selectedPersonId = id },
                                    )
                                }

                                if (hasUpcoming) {
                                    SheetSectionTitle(
                                        "Upcoming",
                                        topGap = if (hasOverdue || hasToday) SheetSectionGap else SheetFirstGap,
                                    )
                                    DueCards(
                                        people = upcoming,
                                        onPersonClick = { id: String -> feedback.click(); selectedPersonId = id },
                                    )
                                }

                                // Nothing overdue, due today, or due in the next 2 days: first-run screen if the
                                // user has no people yet, otherwise "All caught up".
                                AnimatedVisibility(
                                    visible = showEmpty,
                                    enter = fadeIn(Motion.effectsDefault) +
                                        expandVertically(Motion.spatialDefault<IntSize>()),
                                    exit = fadeOut(Motion.effectsDefault) +
                                        shrinkVertically(Motion.spatialDefault<IntSize>()),
                                ) {
                                    val emptyState = remember(people, todayKey) { homeSheetEmpty(people) }
                                    Column(Modifier.fillMaxWidth()) {
                                        // Not a dead end: the visit that matters next goes first (real card, same as
                                        // Today/Upcoming), then the "All caught up" message under it.
                                        emptyState.spotlight?.let { person ->
                                            SheetSectionTitle(emptyState.spotlightTitle, topGap = SheetFirstGap)
                                            DueCards(
                                                people = listOf(person),
                                                onPersonClick = { id: String -> feedback.click(); selectedPersonId = id },
                                            )
                                        }
                                        HomeSheetEmptyState(state = emptyState)
                                    }
                                }

                                Spacer(Modifier.height(24.dp))
                            }
                        }
                    }
                } // BoxWithConstraints
            } // PullToRefreshBox
        }

        if (showAddHoursSheet) {
            AddHoursSheet(
                onDismiss = { showAddHoursSheet = false },
                onSave = { hours, date ->
                    HoursRepository.add(context, hours, date)   // feeds the Monthly progress card
                    onLogHours(hours, date)
                    showAddHoursSheet = false
                },
            )
        }

        if (showDailyDownloadSheet) {
            DailyTextDownloadSheet(onDismiss = { showDailyDownloadSheet = false })
        }

        if (showAddPerson) {
            // Same screen PeopleScreen opens for a new profile.
            PersonEditScreen(
                onDismiss = { showAddPerson = false },
                onSaved = {
                    showAddPerson = false
                    peopleReload++   // refresh Overdue / Today / Upcoming
                },
            )
        }

        selectedPersonId?.let { id ->
            PersonDetailScreen(
                recordId = id,
                onDismiss = {
                    selectedPersonId = null
                    peopleReload++
                },
            )
        }
    }
}

// ── Section title ───────────────────────────────────────────────────────────
@Composable
private fun SectionTitle(title: String, icon: ImageVector? = null) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenMargin, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            title,
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = colors.onSurface,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
private fun SheetSectionTitle(title: String, topGap: Dp) {
    Text(
        title,
        style = MaterialTheme.typography.titleMediumEmphasized,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .padding(start = ScreenMargin, end = ScreenMargin, top = topGap, bottom = SheetTitleToContent)
            .semantics { heading() },
    )
}

// ── Action buttons: three equal, fixed-colour tonal buttons, none dominant ──────────────────────────────────────
@Composable
private fun ActionButtons(
    onAddNotesClick: () -> Unit,
    onAddHoursClick: () -> Unit,
    onAddPersonClick: () -> Unit,
) {
    // Fixed Google-style tonal colours (yellow / blue / green), independent of the app theme, so the
    // three buttons stay colourful and equally important however the theme changes.
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val notesBg = if (dark) Color(0xFF5B4A00) else Color(0xFFFFDFA0)
    val notesFg = if (dark) Color(0xFFFFDFA0) else Color(0xFF402D00)
    val hoursBg = if (dark) Color(0xFF0842A0) else Color(0xFFD8E2FF)
    val hoursFg = if (dark) Color(0xFFD8E2FF) else Color(0xFF002E69)
    val personBg = if (dark) StudyGreenTrack else StudyGreenTint
    val personFg = if (dark) StudyGreenTint else StudyDeepGreen
    // One connected group: big (24dp) outer corners, small (12dp) joins, 6dp gaps.
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenMargin),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ActionChip(
            label = "Notes",
            icon = Icons.Default.Edit,
            container = notesBg,
            content = notesFg,
            onClick = onAddNotesClick,
            position = ChipPosition.Start,
            modifier = Modifier.weight(1f),
        )
        ActionChip(
            label = "Hours",
            icon = Icons.Default.MoreTime,
            container = hoursBg,
            content = hoursFg,
            onClick = onAddHoursClick,
            position = ChipPosition.Middle,
            modifier = Modifier.weight(1f),
        )
        ActionChip(
            label = "Person",
            icon = Icons.Default.PersonAdd,
            container = personBg,
            content = personFg,
            onClick = onAddPersonClick,
            position = ChipPosition.End,
            modifier = Modifier.weight(1f),
        )
    }
}

private enum class ChipPosition { Start, Middle, End }

/** Connected-group button: 24dp outer / 12dp inner corners at rest, squarer corners while pressed (spring morph). */
@Composable
private fun ActionChip(
    label: String,
    icon: ImageVector,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    position: ChipPosition,
    modifier: Modifier = Modifier,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val outer by animateDpAsState(
        targetValue = if (pressed) AppTokens.PressedCorner else 24.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "actionOuterCorner",
    )
    val inner by animateDpAsState(
        targetValue = if (pressed) AppTokens.PressedCorner else 12.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "actionInnerCorner",
    )
    val shape = when (position) {
        ChipPosition.Start -> RoundedCornerShape(topStart = outer, bottomStart = outer, topEnd = inner, bottomEnd = inner)
        ChipPosition.Middle -> RoundedCornerShape(inner)
        ChipPosition.End -> RoundedCornerShape(topStart = inner, bottomStart = inner, topEnd = outer, bottomEnd = outer)
    }
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(52.dp)
            .pressScale(src, pressedScale = 0.95f),
        shape = shape,
        color = container,
        contentColor = content,
        interactionSource = src,
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelLargeEmphasized,
                maxLines = 1,
            )
        }
    }
}

// ── Due cards (uses the shared PersonCard from PeopleScreen) ─────────────────
@Composable
private fun DueCards(
    people: List<PersonRecord>,
    onPersonClick: (String) -> Unit,
) {
    if (people.isEmpty()) return
    Column(
        Modifier.padding(horizontal = ScreenMargin),
        verticalArrangement = Arrangement.spacedBy(SheetCardGap),
    ) {
        people.forEach { record ->
            PersonCard(record) { onPersonClick(record.id) }   // shared with PeopleScreen
        }
    }
}


// ── Monthly progress ────────────────────────────────────────────────────────
@Composable
private fun MonthlyGoalCard(
    monthLabel: String,
    completedMinutes: Int,
    goalHours: Int,
    daysLeft: Int,
    modifier: Modifier = Modifier,
    shape: Shape = AppShapes.largeIncreased,
) {
    val card = rememberHomeCardColors()
    val progress = (completedMinutes / 60f / goalHours).coerceIn(0f, 1f)
    val percentage = (progress * 100).roundToInt()
    val completedText = if (completedMinutes % 60 == 0) {
        "${completedMinutes / 60}"
    } else {
        String.format(Locale.US, "%.1f", completedMinutes / 60.0)
    }
    val remainingHours = (goalHours - completedMinutes / 60.0).coerceAtLeast(0.0)
    val perDayText = if (daysLeft > 0 && remainingHours > 0) {
        String.format(Locale.US, "%.1fh / day left", remainingHours / daysLeft)
    } else {
        "Goal reached"
    }

    val animatedProgress = remember { Animatable(0f) }
    LaunchedEffect(progress) {
        animatedProgress.animateTo(progress, Motion.spatialDefault)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = card.container,
        contentColor = card.onContainer,
    ) {
        Box(Modifier.fillMaxSize()) {
            // Top-right directed icon (circle background)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 10.dp, end = 10.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.ArrowOutward,
                    contentDescription = "View monthly progress",
                    tint = card.onContainer.copy(alpha = 0.90f),
                    modifier = Modifier.size(18.dp),
                )
            }
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(100.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val strokeWidthPx = 8.5.dp.toPx()
                        val diameter = size.minDimension - strokeWidthPx
                        val topLeft = Offset(
                            (size.width - diameter) / 2f,
                            (size.height - diameter) / 2f,
                        )
                        val arcSize = Size(diameter, diameter)
                        val stroke = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                        val progressAngle = (animatedProgress.value * 360f).coerceIn(0f, 360f)
                        val gapAngle = 14f

                        when {
                            progressAngle <= 0f -> {
                                drawArc(
                                    color = card.track,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = stroke,
                                )
                                drawCircle(
                                    color = card.accent,
                                    radius = strokeWidthPx / 2f,
                                    center = Offset(size.width / 2f, topLeft.y),
                                )
                            }
                            progressAngle >= 360f -> drawArc(
                                color = card.accent,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = stroke,
                            )
                            else -> {
                                drawArc(
                                    color = card.accent,
                                    startAngle = -90f,
                                    sweepAngle = progressAngle,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = stroke,
                                )
                                val trackSweep = 360f - progressAngle - 2 * gapAngle
                                if (trackSweep > 0f) {
                                    drawArc(
                                        color = card.track,
                                        startAngle = -90f + progressAngle + gapAngle,
                                        sweepAngle = trackSweep,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = stroke,
                                    )
                                }
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$percentage%",
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            color = card.onContainer,
                            letterSpacing = (-0.5).sp,
                        )
                        Text(
                            text = "Completed",
                            style = MaterialTheme.typography.labelSmallEmphasized,
                            color = card.accent,
                        )
                    }
                }

                Spacer(Modifier.width(18.dp))

                Column(Modifier.weight(1f)) {
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.labelSmallEmphasized,
                        letterSpacing = 1.8.sp,
                        color = card.onContainer.copy(alpha = 0.60f),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "$completedText / ${goalHours}h",
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        letterSpacing = (-0.8).sp,
                        color = card.onContainer,
                    )
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0x20FFFFFF),
                    ) {
                        Text(
                            text = perDayText,
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = card.onContainer.copy(alpha = 0.90f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }  // Box
    }
}

@Composable
private fun MonthlyProgressPanel(height: Dp, onClick: () -> Unit) {
    val panelColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val panelTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    // Real data: hours logged through AddHoursSheet against the goal chosen in Setup.
    val now = Calendar.getInstance()
    val goalHours = SetupRepository.monthlyGoalHours.coerceAtLeast(1)
    val completedMinutes = HoursRepository.minutesInMonth(now.get(Calendar.YEAR), now.get(Calendar.MONTH))
    val daysLeft = now.getActualMaximum(Calendar.DAY_OF_MONTH) - now.get(Calendar.DAY_OF_MONTH) + 1
    val monthLabel = SimpleDateFormat("MMM yyyy", Locale.ENGLISH).format(now.time).uppercase(Locale.ENGLISH)

    val remainingMinutes = (goalHours * 60 - completedMinutes).coerceAtLeast(0)
    val message = if (remainingMinutes > 0) {
        val h = remainingMinutes / 60
        val m = remainingMinutes % 60
        val left = when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
        "$left left to reach your ${goalHours}h goal"
    } else {
        "Goal reached. Great work this month!"
    }

    // Press scale must wrap the WHOLE panel (background included). Previously pressScale sat after
    // clip/background, so only the inner green card shrank while the grey panel stayed put.
    val pressSrc = remember { MutableInteractionSource() }

    Column(
        Modifier
            .padding(horizontal = ScreenMargin)
            // Same container-transform as the Daily text card: the card grows into the page.
            .appSharedBoundsOrNone(key = "monthly-card", cornerRadius = RadiusLarge)
            .fillMaxWidth()
            .height(height)
            .pressScale(pressSrc, pressedScale = 0.97f)      // scales everything drawn below
            .clip(ThemeShapes.largeIncreased)
            .background(panelColor)
            .clickable(
                interactionSource = pressSrc,
                indication = LocalIndication.current,
                onClickLabel = "Open monthly progress",
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        MonthlyGoalCard(
            monthLabel = monthLabel,
            completedMinutes = completedMinutes,
            goalHours = goalHours,
            daysLeft = daysLeft,
            modifier = Modifier.height(MonthlyCardHeight),
            shape = ThemeShapes.largeIncreased,
        )
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = AppTokens.ScreenMargin),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                message,
                style = MaterialTheme.typography.labelMedium,
                color = panelTextColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PinnedCard(
    height: Dp,
    icon: ImageVector,
    message: String,
    buttonLabel: String,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val pressSrc = remember { MutableInteractionSource() }
    Column(
        Modifier
            .padding(horizontal = ScreenMargin)
            .fillMaxWidth()
            .height(height)
            .pressScale(pressSrc, pressedScale = 0.97f)      // same fix: scale the whole card
            .clip(ThemeShapes.largeIncreased)
            .background(colors.surfaceContainerHigh)
            .clickable(
                interactionSource = pressSrc,
                indication = LocalIndication.current,
                onClickLabel = buttonLabel,
                role = Role.Button,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = colors.onSurface,
            modifier = Modifier.size(32.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        FilledTonalButton(onClick = onClick, shapes = ButtonDefaults.shapes()) {
            Text(buttonLabel, style = MaterialTheme.typography.labelLargeEmphasized)
        }
    }
}

// ── Daily text morphing row ─────────────────────────────────────────────────
private val PillWidth = 36.dp
private val PillGap = 6.dp

@Composable
private fun DailyTextRow(
    items: List<DailyItem>,
    index: Int,
    todayIndex: Int,
    height: Dp,
    onIndexChange: (Int) -> Unit,
    onDailyTextClick: (Int) -> Unit,
) {
    val feedback = rememberAppFeedback()

    BoxWithConstraints(
        Modifier
            .padding(horizontal = ScreenMargin)
            .fillMaxWidth()
            .height(height)
    ) {
        val rowWidth = maxWidth
        val centerWidth = rowWidth - (PillWidth + PillGap) * 2

        items.forEachIndexed { i, item ->
            key(i) {
                DayShape(
                    item = item,
                    rel = i - index,
                    isToday = i == todayIndex,
                    rowWidth = rowWidth,
                    centerWidth = centerWidth,
                    onClick = {
                        val rel = i - index
                        if (rel == 0) {
                            feedback.click()
                            onDailyTextClick(i)
                        } else {
                            feedback.select()
                            onIndexChange(i)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun DayShape(
    item: DailyItem,
    isToday: Boolean,
    rel: Int,
    rowWidth: Dp,
    centerWidth: Dp,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val card = rememberHomeCardColors()
    val sideFill = colors.surfaceContainerHigh
    val sideText = colors.onSurfaceVariant
    val density = LocalDensity.current
    val pillPx = with(density) { PillWidth.toPx() }
    val gapPx = with(density) { PillGap.toPx() }
    val rowPx = with(density) { rowWidth.toPx() }
    val centerPx = with(density) { centerWidth.toPx() }

    val targetX = when {
        rel <= -2 -> -(pillPx + gapPx)
        rel == -1 -> 0f
        rel == 0 -> pillPx + gapPx
        rel == 1 -> rowPx - pillPx
        else -> rowPx + gapPx
    }
    val targetW = if (rel == 0) centerPx else pillPx

    val sharedBounds = if (rel == 0) {
        Modifier.appSharedBoundsOrNone(key = "daily-card", cornerRadius = RadiusLarge)
    } else Modifier
    val pressSrc = remember { MutableInteractionSource() }

    val xState = animateFloatAsState(targetX, Motion.spatialFast, label = "dayX")
    val wState = animateFloatAsState(targetW, Motion.spatialFast, label = "dayWidth")
    val aState = animateFloatAsState(
        targetValue = if (rel in -1..1) 1f else 0f,
        animationSpec = Motion.effectsFast,
        label = "dayAlpha",
    )
    val fillState = animateColorAsState(
        targetValue = if (isToday) card.container else sideFill,
        animationSpec = motion.defaultEffectsSpec(),
        label = "dayFill",
    )

    val progress = { ((wState.value - pillPx) / (centerPx - pillPx)).coerceIn(0f, 1f) }

    Box(
        Modifier
            .offset { IntOffset(xState.value.roundToInt(), 0) }
            .then(sharedBounds)
            .layout { measurable, constraints ->
                val w = wState.value.roundToInt().coerceAtLeast(0)
                val placeable = measurable.measure(Constraints.fixed(w, constraints.maxHeight))
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
            .pressScale(pressSrc, pressedScale = if (rel == 0) 0.97f else 0.92f)
            .graphicsLayer {
                alpha = aState.value
                shape = RoundedCornerShape(
                    (RadiusSmall.value + (RadiusLarge.value - RadiusSmall.value) * progress()).dp
                )
                clip = true
            }
            .drawBehind { drawRect(fillState.value) }
            .clickable(
                interactionSource = pressSrc,
                indication = LocalIndication.current,
                enabled = rel in -1..1,
                role = Role.Button,
                onClickLabel = if (rel == 0) "Open ${item.shortDate}" else "Show ${item.shortDate}",
                onClick = onClick,
            ),
    ) {
        // Pill content
        Box(
            Modifier
                .width(PillWidth)
                .fillMaxHeight()
                .graphicsLayer { alpha = (1f - progress() * 3f).coerceIn(0f, 1f) },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                item.shortDate,
                modifier = Modifier
                    .rotate(90f)
                    .wrapContentSize(unbounded = true),
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = if (isToday) card.onContainer else sideText,
                maxLines = 1,
                softWrap = false,
            )
        }

        // Card content
        Column(
            Modifier
                .requiredWidth(centerWidth)
                .fillMaxHeight()
                .graphicsLayer { alpha = ((progress() - 0.45f) * 2.5f).coerceIn(0f, 1f) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                item.weekday,
                style = MaterialTheme.typography.labelLarge,
                color = if (isToday) card.onContainer.copy(alpha = 0.75f) else sideText.copy(alpha = 0.75f),
            )
            Spacer(Modifier.height(6.dp))
            val (verse, reference) = splitVerse(item.body)
            var verseSize by remember(verse) { mutableFloatStateOf(14f) }
            Text(
                verse,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                style = MaterialTheme.typography.titleMediumEmphasized,
                fontSize = verseSize.sp,
                lineHeight = (verseSize * 1.6f).sp,
                textAlign = TextAlign.Center,
                color = if (isToday) card.onContainer else sideText,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { result ->
                    if (result.hasVisualOverflow && verseSize > 11f) verseSize -= 1f
                },
            )
            if (reference.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    reference.replace(' ', '\u00A0'),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isToday) card.accent else colors.secondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun DotIndicator(
    count: Int,
    selected: Int,
    modifier: Modifier = Modifier,
    onDotClick: ((Int) -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val inactive = colors.secondaryContainer
    if (count <= 1) return   // a single page needs no dots
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { i ->
            val active = i == selected
            val width by animateDpAsState(
                targetValue = if (active) 21.dp else 8.dp,
                animationSpec = Motion.spatialFastDp,
                label = "dotWidth",
            )
            val color by animateColorAsState(
                targetValue = if (active) colors.primary else inactive,
                animationSpec = motion.defaultEffectsSpec(),
                label = "dotColor",
            )
            Box(
                Modifier
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color)
                    .then(
                        if (onDotClick != null)
                            Modifier.clickable(
                                role = Role.Button,
                                onClickLabel = "Go to page ${i + 1}",
                            ) { onDotClick(i) }
                        else Modifier
                    )
            )
        }
    }
}

// ── Daily text data (downloaded with the Bible) ──────────────────────────────
/**
 * Language of the daily text shown on Home: always the selected (active) Bible's language.
 * Only if that language has no daily text on the device does it fall back to what is available.
 */
@Composable
internal fun rememberBibleDailyLang(): DailyLang {
    DailyTextRepository.init(LocalContext.current)
    val activeBible = BibleData.currentTranslationName
    val bibleVersion = BibleData.version
    val repoLang = DailyTextRepository.language
    val dataVersion = DailyTextRepository.version
    return remember(activeBible, bibleVersion, repoLang, dataVersion) {
        DailyLang.entries.firstOrNull {
            it.name.equals(activeBible, ignoreCase = true) && DailyTextRepository.hasData(it)
        } ?: repoLang
    }
}

@Composable
internal fun rememberDailyItems(): List<DailyItem> {
    DailyTextRepository.init(LocalContext.current)
    val lang = rememberBibleDailyLang()
    // Reading `version` makes Home swap the download card for the daily text as soon as it arrives.
    val dataVersion = DailyTextRepository.version
    return remember(lang, dataVersion) {
        DailyTextRepository.window(lang).map { e ->
            DailyItem(
                // Dates stay in English even when the Telugu text is active.
                weekday = e.date.format(java.time.format.DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH)),
                shortDate = e.date.format(java.time.format.DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)),
                title = "",
                body = "“${e.scriptureText.trim()}”—${e.scripture.trim()}",
                isoDate = e.date.toString(),
            )
        }
    }
}

// Helper used by DayShape
private fun splitVerse(body: String): Pair<String, String> {
    val idx = body.lastIndexOf("—")
    return if (idx >= 0) {
        body.substring(0, idx).trim() to body.substring(idx + 1).trim()
    } else {
        body to ""
    }
}


// ═══════════════════════════════════════════════════════════════════════════
// Daily text: premium download card + download bottom sheet
// ═══════════════════════════════════════════════════════════════════════════

private val DownloadSheetCardRadius = AppTokens.GroupOuter
private val DownloadSheetGroupInner = 4.dp
private val DownloadSheetGroupGap = AppTokens.GroupGap

private enum class DailyDownloadPhase { Idle, Downloading, Importing, Failed, Done }

/**
 * Shown on Home while no daily text is on the device. Uses the same look as the real daily text
 * card (deep palette-aware container, weekday label, verse-style headline, accent line) plus a
 * Download button that opens [DailyTextDownloadSheet]. While a download runs it shows live progress.
 */
@Composable
private fun DailyTextPremiumDownloadCard(
    height: Dp,
    onDownloadClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val card = rememberHomeCardColors()
    val typography = MaterialTheme.typography
    val pressSrc = remember { MutableInteractionSource() }
    val weekday = remember {
        SimpleDateFormat("EEEE, MMMM d", Locale.ENGLISH).format(Date())
    }

    // Live status of the catalog downloads (state lives in BibleDownloads, so it survives screens).
    val states = BibleDownloads.catalog.map { BibleDownloads.states[it.id] }
    val downloading = states.firstOrNull { it is BibleDownloads.State.Downloading } as? BibleDownloads.State.Downloading
    val importing = states.any { it is BibleDownloads.State.Importing }
    val busy = downloading != null || importing
    val rawProgress = downloading?.progress ?: -1f
    val determinate = downloading != null && rawProgress >= 0f
    val progress by animateFloatAsState(
        targetValue = rawProgress.coerceIn(0f, 1f),
        animationSpec = tween(250, easing = LinearEasing),
        label = "dailyDlProgress",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .pressScale(pressSrc, pressedScale = 0.97f),
        shape = ThemeShapes.largeIncreased,
        color = card.container,
        contentColor = card.onContainer,
        onClick = onDownloadClick,
        interactionSource = pressSrc,
    ) {
        Box(Modifier.fillMaxSize()
        ) {
            // Top-right badge (same position as the arrow badge on the Monthly card)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = 12.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.Book,
                    contentDescription = null,
                    tint = card.onContainer.copy(alpha = 0.90f),
                    modifier = Modifier.size(18.dp),
                )
            }

            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    weekday,
                    style = typography.labelLarge,
                    color = card.onContainer.copy(alpha = 0.75f),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (busy) "Downloading daily text" else "Get your daily text",
                    style = typography.titleMediumEmphasized,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center,
                    color = card.onContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (busy) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        when {
                            importing -> "Importing… this may take a moment"
                            determinate -> "${(progress * 100).toInt()}%"
                            else -> "Starting…"
                        },
                        style = typography.labelLarge,
                        color = card.accent,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(12.dp))

                if (busy) {
                    val barModifier = Modifier
                        .fillMaxWidth(0.7f)
                        .height(10.dp)
                    if (determinate) {
                        LinearWavyProgressIndicator(
                            progress = { progress },
                            modifier = barModifier,
                            color = card.accent,
                            trackColor = card.track,
                        )
                    } else {
                        LinearWavyProgressIndicator(
                            modifier = barModifier,
                            color = card.accent,
                            trackColor = card.track,
                        )
                    }
                } else {
                    Button(
                        onClick = onDownloadClick,
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = card.accent,
                            contentColor = card.container,
                        ),
                        modifier = Modifier.height(40.dp),
                    ) {
                        Icon(
                            Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Download", style = typography.labelLargeEmphasized)
                    }
                }
            }
        }
    }
}

/** Bottom sheet listing the downloadable Bibles (English, Telugu). The daily text comes with them. */
@Composable
private fun DailyTextDownloadSheet(onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var refreshKey by remember { mutableIntStateOf(0) }
    val dataVersion = BibleData.version
    val importedBibles = remember(refreshKey, dataVersion) { BibleData.importedBibles }
    val activeName = remember(refreshKey, dataVersion) { BibleData.currentTranslationName }
    var pendingDelete by remember { mutableStateOf<String?>(null) }

    // Android 13+: ask once so the progress notification can be shown. The download does not depend on it.
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    val startDownload: (BibleDownloads.Source) -> Unit = { source ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        BibleDownloads.start(context, source)
    }

    // Keep the rows in sync when a background download finishes.
    LaunchedEffect(Unit) {
        BibleDownloads.events.collect {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            refreshKey++
        }
    }

    pendingDelete?.let { name ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = colors.error) },
            title = { Text("Remove $name?", style = typography.headlineSmallEmphasized) },
            text = {
                Text(
                    "It will be deleted from this device.",
                    style = typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        BibleData.removeBible(name)
                        refreshKey++
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                    shapes = ButtonDefaults.shapes(),
                ) { Text("Remove", style = typography.labelLargeEmphasized) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }, shapes = ButtonDefaults.shapes()) {
                    Text("Cancel", style = typography.labelLarge)
                }
            },
            shape = MaterialTheme.shapes.extraLargeIncreased,
            containerColor = colors.surfaceContainerHigh,
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenMargin)
                .padding(bottom = 24.dp),
        ) {
            Text(
                "Download daily text",
                style = typography.titleLargeEmphasized,
                color = colors.onSurface,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "The daily text comes with the Bible. Pick a language to download it.",
                style = typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Spacer(Modifier.height(20.dp))

            Text(
                "Available to download",
                style = typography.labelLargeEmphasized,
                color = colors.primary,
                modifier = Modifier.padding(start = 8.dp),
            )
            Spacer(Modifier.height(10.dp))

            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(DownloadSheetGroupGap)) {
                BibleDownloads.catalog.forEachIndexed { index, source ->
                    DailyDownloadBibleRow(
                        source = source,
                        imported = importedBibles.any { it.name == source.language },
                        isActive = activeName == source.language,
                        state = BibleDownloads.states[source.id],
                        index = index,
                        count = BibleDownloads.catalog.size,
                        onStart = {
                            startDownload(source)
                            onDismiss()   // progress is shown on the Daily text card instead
                        },
                        onSelect = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            BibleData.setActiveBible(source.language)
                            refreshKey++
                        },
                        onDelete = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            pendingDelete = source.language
                        },
                    )
                }
            }
        }
    }
}

// ── Same card design as ImportBibleScreen → "Available to download" ─────────

private fun downloadGroupShape(index: Int, count: Int, inner: Dp = DownloadSheetGroupInner): Shape {
    val safe = inner.coerceAtLeast(0.dp)
    val top = if (index == 0) DownloadSheetCardRadius else safe
    val bottom = if (index == count - 1) DownloadSheetCardRadius else safe
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

@Composable
private fun DownloadShapeTile(
    shape: Shape,
    container: Color,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    rotation: Float = 0f,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .rotate(rotation)
                .clip(shape)
                .background(container)
        )
        content()
    }
}

@Composable
private fun DailyDownloadBibleRow(
    source: BibleDownloads.Source,
    imported: Boolean,
    isActive: Boolean,
    state: BibleDownloads.State?,
    index: Int,
    count: Int,
    onStart: () -> Unit,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    val phase = when {
        imported -> DailyDownloadPhase.Done
        state is BibleDownloads.State.Downloading -> DailyDownloadPhase.Downloading
        state is BibleDownloads.State.Importing -> DailyDownloadPhase.Importing
        state is BibleDownloads.State.Failed -> DailyDownloadPhase.Failed
        else -> DailyDownloadPhase.Idle
    }
    val busy = phase == DailyDownloadPhase.Downloading || phase == DailyDownloadPhase.Importing
    val rawProgress = (state as? BibleDownloads.State.Downloading)?.progress ?: -1f
    val determinate = phase == DailyDownloadPhase.Downloading && rawProgress >= 0f
    val progress by animateFloatAsState(
        targetValue = rawProgress.coerceIn(0f, 1f),
        animationSpec = tween(250, easing = LinearEasing),
        label = "dlProgress",
    )
    val percent = (progress * 100).toInt()

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val inner by animateDpAsState(
        if (pressed) 20.dp else DownloadSheetGroupInner,
        Motion.spatialFastDp,
        label = "groupInner",
    )
    val shape = downloadGroupShape(index, count, inner)

    val tileShape = MaterialShapes.Cookie9Sided.toShape()
    val spin by rememberInfiniteTransition(label = "dlSpin").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2_400, easing = LinearEasing), RepeatMode.Restart),
        label = "dlSpinAngle",
    )
    val highlighted = phase == DailyDownloadPhase.Done && isActive
    val tileColor by animateColorAsState(
        if (highlighted) colors.primary else colors.secondaryContainer,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1600f),
        label = "dlTile",
    )
    val tileContent by animateColorAsState(
        if (highlighted) colors.onPrimary else colors.onSecondaryContainer,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1600f),
        label = "dlTileContent",
    )

    Surface(
        onClick = if (phase == DailyDownloadPhase.Done) onSelect else onStart,
        enabled = !busy,
        interactionSource = interaction,
        shape = shape,
        color = colors.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction, pressedScale = 0.97f),
    ) {
        Column {
            ListItem(
                headlineContent = {
                    Text(
                        source.nativeName ?: source.language,
                        style = typography.titleMediumEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                supportingContent = {
                    Text(
                        when (phase) {
                            DailyDownloadPhase.Idle -> "${source.language} · ${source.subtitle}"
                            DailyDownloadPhase.Downloading ->
                                if (determinate) "Downloading… $percent%" else "Downloading…"
                            DailyDownloadPhase.Importing -> "Importing… this may take a moment"
                            DailyDownloadPhase.Failed -> "Failed · tap to retry"
                            DailyDownloadPhase.Done ->
                                if (isActive) "${source.language} · Active" else "${source.language} · Downloaded"
                        },
                        style = typography.bodyMedium,
                        color = when (phase) {
                            DailyDownloadPhase.Done -> if (isActive) colors.primary else colors.onSurfaceVariant
                            DailyDownloadPhase.Failed -> colors.error
                            else -> colors.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingContent = {
                    DownloadShapeTile(
                        shape = tileShape,
                        container = tileColor,
                        size = 44.dp,
                        rotation = if (busy) spin else 0f,
                    ) {
                        Icon(
                            Icons.Outlined.Book,
                            contentDescription = null,
                            tint = tileContent,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
                trailingContent = {
                    AnimatedContent(
                        targetState = phase,
                        transitionSpec = {
                            (fadeIn(Motion.effectsDefault) + scaleIn(Motion.spatialFast, initialScale = 0.4f)) togetherWith
                                (fadeOut(Motion.effectsFast) + scaleOut(targetScale = 0.4f))
                        },
                        label = "dlTrailing",
                    ) { p ->
                        Box(Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp), contentAlignment = Alignment.Center) {
                            when (p) {
                                DailyDownloadPhase.Idle -> FilledTonalButton(
                                    onClick = onStart,
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    shapes = ButtonDefaults.shapes(),
                                ) {
                                    Icon(
                                        Icons.Default.Download,
                                        contentDescription = "Download ${source.language} Bible",
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Get")
                                }

                                DailyDownloadPhase.Downloading -> {
                                    if (determinate) {
                                        CircularWavyProgressIndicator(
                                            progress = { progress },
                                            modifier = Modifier.size(44.dp),
                                            trackColor = colors.secondaryContainer,
                                        )
                                        Text(
                                            "$percent",
                                            style = typography.labelSmallEmphasized,
                                            color = colors.onSurface,
                                        )
                                    } else {
                                        LoadingIndicator(modifier = Modifier.size(44.dp))
                                    }
                                }

                                DailyDownloadPhase.Importing -> LoadingIndicator(modifier = Modifier.size(44.dp))

                                DailyDownloadPhase.Failed -> FilledTonalButton(
                                    onClick = onStart,
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    shapes = ButtonDefaults.shapes(),
                                ) { Text("Retry") }

                                DailyDownloadPhase.Done -> DailyDownloadRowActions(
                                    name = source.language,
                                    isActive = isActive,
                                    onSelect = onSelect,
                                    onDelete = onDelete,
                                )
                            }
                        }
                    }
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.fillMaxWidth(),
            )
            AnimatedVisibility(
                visible = busy,
                enter = fadeIn(Motion.effectsFast) + expandVertically(Motion.spatialDefault<IntSize>()),
                exit = fadeOut(Motion.effectsFast) + shrinkVertically(Motion.spatialFast<IntSize>()),
            ) {
                val barModifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppTokens.ScreenMargin)
                    .padding(bottom = 14.dp)
                if (determinate) {
                    LinearWavyProgressIndicator(progress = { progress }, modifier = barModifier)
                } else {
                    LinearWavyProgressIndicator(modifier = barModifier)
                }
            }
        }
    }
}

@Composable
private fun DailyDownloadRowActions(
    name: String,
    isActive: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilledIconToggleButton(
            checked = isActive,
            onCheckedChange = { if (!isActive) onSelect() },
            shapes = IconButtonDefaults.toggleableShapes(),
            colors = IconButtonDefaults.filledIconToggleButtonColors(
                containerColor = colors.surfaceContainerHighest,
                contentColor = colors.onSurfaceVariant,
                checkedContainerColor = colors.primary,
                checkedContentColor = colors.onPrimary,
            ),
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                Icons.Default.Check,
                contentDescription = if (isActive) "$name is active" else "Select $name",
                modifier = Modifier.size(20.dp),
            )
        }
        FilledTonalIconButton(
            onClick = onDelete,
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = colors.errorContainer,
                contentColor = colors.onErrorContainer,
            ),
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                Icons.Default.Delete,
                contentDescription = "Remove $name",
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * Top-bar account button, like the Google apps: the signed-in Google profile photo in a circle
 * (first letter of the email while the photo loads, a person icon when signed out). Tapping opens
 * Settings, which is where the account lives.
 */
@Composable
private fun AccountAvatarButton(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val prefs = BackupRepository.prefs
    val photo = rememberRemoteImage(prefs.drivePhoto)
    val initial = prefs.driveAccount?.firstOrNull { it.isLetterOrDigit() }?.uppercase()

    // 48dp touch target around a 36dp avatar (same footprint as the other top-bar buttons).
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick, role = androidx.compose.ui.semantics.Role.Button),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (photo != null) colors.surfaceContainerHighest else colors.primaryContainer)
                // Thin ring so a white / light photo still reads against the top bar.
                .border(1.dp, colors.outlineVariant, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            when {
                photo != null -> Image(
                    bitmap = photo,
                    contentDescription = "Account and settings",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                initial != null -> Text(
                    initial,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onPrimaryContainer,
                )
                else -> Icon(
                    Icons.Default.Person,
                    contentDescription = "Account and settings",
                    tint = colors.onPrimaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
