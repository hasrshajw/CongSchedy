package com.harsha.schedy

import com.harsha.schedy.telemetry.CrashReporter
import android.content.Intent
import android.os.Build
import android.os.Bundle
import com.harsha.schedy.ui.security.SecuritySettingsScreen
import com.harsha.schedy.ui.security.LockScreen
import com.harsha.schedy.data.SecurityRepository
import androidx.compose.animation.scaleOut
import androidx.fragment.app.FragmentActivity
import androidx.activity.BackEventCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Note
import androidx.compose.material.icons.automirrored.outlined.Note as NoteOutlined
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.harsha.schedy.data.NotesRepository
import com.harsha.schedy.scripture.BibleData
import com.harsha.schedy.ui.about.AboutScreen
import com.harsha.schedy.notifications.AppNotifications
import com.harsha.schedy.ui.settings.CustomizeAppScreen
import com.harsha.schedy.ui.home.DailyTextScreen
import com.harsha.schedy.ui.settings.GenZModeScreen
import com.harsha.schedy.ui.home.HomeScreen
import com.harsha.schedy.ui.home.MonthlyProgressScreen
import com.harsha.schedy.data.HoursRepository
import com.harsha.schedy.ui.bible.ImportBibleScreen
import com.harsha.schedy.ui.notes.NoteEditorView
import com.harsha.schedy.ui.notes.NotesScreen
import com.harsha.schedy.ui.people.PeopleScreen
import com.harsha.schedy.ui.meetings.MeetingsScreen
import com.harsha.schedy.ui.more.MoreScreen
import com.harsha.schedy.ui.legal.PrivacyScreen
import com.harsha.schedy.ui.profile.ProfileScreen
import com.harsha.schedy.ui.settings.SettingsScreen
import com.harsha.schedy.ui.settings.NotificationSettingsScreen
import com.harsha.schedy.ui.settings.PermissionsScreen
import com.harsha.schedy.ui.settings.BackupScreen
import com.harsha.schedy.ui.settings.WidgetsSettingsScreen
import com.harsha.schedy.data.BackupRepository
import com.harsha.schedy.data.NotificationPrefsRepository
import com.harsha.schedy.notifications.NotificationNav
import com.harsha.schedy.notifications.ReminderScheduler
import com.harsha.schedy.data.HomeLayoutRepository
import com.harsha.schedy.data.FeedbackRepository
import com.harsha.schedy.data.SetupRepository
import com.harsha.schedy.ui.setup.SetupWizardScreen
import com.harsha.schedy.ui.legal.TermsScreen
import com.harsha.schedy.ui.components.AppSharedTransitionHost
import com.harsha.schedy.ui.components.PredictiveBackStack
import com.harsha.schedy.ui.components.LocalSharedBoundsEnabled
import com.harsha.schedy.ui.components.ProvideAnimatedVisibilityScope
import com.harsha.schedy.ui.components.predictiveBackPeek
import com.harsha.schedy.ui.theme.Motion
import com.harsha.schedy.ui.theme.MotionTransitions
import com.harsha.schedy.ui.theme.rememberAppFeedback
import com.harsha.schedy.ui.theme.MyApplicationTheme
import com.harsha.schedy.ui.theme.StudyBackground
import com.harsha.schedy.ui.theme.StudyDeepGreen
import com.harsha.schedy.ui.theme.StudyEmerald
import com.harsha.schedy.ui.theme.StudyGreenTint
import com.harsha.schedy.ui.theme.StudyNeutralLight
import com.harsha.schedy.ui.theme.StudyOnNeutralDark
import com.harsha.schedy.ui.theme.StudyTextPrimary
import com.harsha.schedy.ui.theme.StudyTextSecondary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Lexend font family.
// API 26+: the variable font (one file, "wght" axis 100..900), so every FontWeight is a true weight
// (SemiBold for the Emphasized styles is no longer just Bold). API 24-25 cannot apply font variation
// settings, so they keep the three static files.
private val LexendStatic = FontFamily(
    Font(R.font.lexend_regular, FontWeight.Normal),
    Font(R.font.lexend_medium, FontWeight.Medium),
    Font(R.font.lexend_bold, FontWeight.SemiBold),
    Font(R.font.lexend_bold, FontWeight.Bold),
)

private fun lexendVariable(): FontFamily = FontFamily(
    listOf(
        FontWeight.Thin, FontWeight.ExtraLight, FontWeight.Light, FontWeight.Normal, FontWeight.Medium,
        FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold, FontWeight.Black,
    ).map { weight ->
        Font(
            resId = R.font.lexend_variable,
            weight = weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
        )
    }
)

val Lexend: FontFamily =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) lexendVariable() else LexendStatic

// ---------- Legacy color aliases (kept for existing screens) ----------
// Mapped onto the new green brand palette so older screens still compile.
// Prefer MaterialTheme.colorScheme in new code.
val Purple = StudyDeepGreen                     // primary brand (was lavender)
val SearchBg = StudyGreenTint                   // soft green container
val CardBg = StudyNeutralLight
val PillBg = StudyNeutralLight
val ScreenBg = StudyBackground
val DotGray = StudyOnNeutralDark
val TextDark = StudyTextPrimary
val TextMuted = StudyTextSecondary

// ---------- Models ----------
data class DailyItem(
    val weekday: String,
    val shortDate: String,
    val title: String,
    val body: String,
    val isoDate: String = "",
)

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleNotificationIntent(intent)
        // Returns immediately: saved Bibles are read on a background thread.
        BibleData.init(applicationContext)
        // Daily text is downloaded with the Bible; read what is saved before the first frame (off the UI thread).
        com.harsha.schedy.data.DailyTextRepository.init(applicationContext)
        NotesRepository.init(applicationContext)
        // Load the saved theme BEFORE the first frame so there is no flash of the wrong theme.
        com.harsha.schedy.ui.theme.ThemeModeRepository.init(applicationContext)
        FeedbackRepository.init(applicationContext)
        SetupRepository.init(applicationContext)
        HoursRepository.init(applicationContext)
        NotificationPrefsRepository.init(applicationContext)
        com.harsha.schedy.data.MeetingRepository.init(applicationContext)
        com.harsha.schedy.data.MeetingRepository.onChanged = {
            Thread { ReminderScheduler.rescheduleAll(applicationContext) }.start()
        }
        com.harsha.schedy.data.GenZPrefsRepository.init(applicationContext)
        HomeLayoutRepository.init(applicationContext)
        AppNotifications.ensureChannel(applicationContext)
        // Wire preference changes → re-schedule all alarms
        NotificationPrefsRepository.onChanged = {
            // catchUpMissed so enabling daily text after its time still delivers today once
            Thread { ReminderScheduler.rescheduleAll(applicationContext, catchUpMissed = true) }.start()
        }
        // Schedule daily / visit / evening / weekly alarms (and catch up missed ones)
        Thread { ReminderScheduler.rescheduleAll(applicationContext, catchUpMissed = true) }.start()
        SecurityRepository.init(applicationContext)
        BackupRepository.init(applicationContext)
        BackupRepository.runAutoBackupIfDue(applicationContext)
        enableEdgeToEdge()
        setContent {
            // One palette; light/dark is the user's choice in Settings (System / Light / Dark).
            val darkTheme = com.harsha.schedy.ui.theme.ThemeModeRepository.mode.isDark(isSystemInDarkTheme())

            // Status / navigation bar icon colours must follow the IN-APP theme, not the system one
            // (kept in sync with the theme). Only the icon appearance is
            // touched; enableEdgeToEdge() is NOT called again, so the window is left alone.
            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
                // 3-button navigation: no grey contrast scrim, so the bar behind it (e.g. the Midweek
                // timer bar) shows its own colour all the way down.
                if (android.os.Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
            }

            // No Crossfade / key() around the app here: that would re-create MainAppScaffold on every
            // theme change and reset navigation to Home. MyApplicationTheme animates the colours
            // in place instead.
            MyApplicationTheme(darkTheme = darkTheme) {
                // Wizard -> app: a short cross-fade (240ms, with a tiny 96% -> 100% settle).
                // It used to be a slow spring (stiffness 300 + 500ms hold), which felt laggy while
                // Home was composing its first frame. Tweens are cheap and always finish on time.
                // ---- App lock gate ----
                // Locked: an opaque overlay swallows every touch. The app content underneath is removed
                // while locked (see below) so no popup or keyboard can show through.
                val locked = SecurityRepository.isLocked
                // Screenshots and screen recording stay allowed: the lock only gates opening the app.
                // While locked, the app content is removed from composition. That closes every dropdown, dialog
                // and sheet (they are separate windows that would otherwise float above the lock screen), and
                // the keyboard is hidden. Navigation state is kept in the holder below and restored on unlock.
                val stateHolder = rememberSaveableStateHolder()
                val focusManager = LocalFocusManager.current
                val keyboard = LocalSoftwareKeyboardController.current
                LaunchedEffect(locked) {
                    if (locked) {
                        focusManager.clearFocus(force = true)
                        keyboard?.hide()
                        WindowCompat.getInsetsController(window, view).hide(WindowInsetsCompat.Type.ime())
                    }
                }
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize()) {
                        if (!locked) stateHolder.SaveableStateProvider("app_content") {
                            AnimatedContent(
                                targetState = SetupRepository.isSetupCompleted,
                                transitionSpec = {
                                    (fadeIn(Motion.effectsDefault) +
                                        scaleIn(Motion.spatialDefault(), initialScale = 0.96f)) togetherWith
                                        fadeOut(Motion.effectsFast)
                                },
                                label = "setup_to_main",
                            ) { setupDone ->
                                if (!setupDone) {
                                    val context = LocalContext.current
                                    SetupWizardScreen(
                                        onFinished = {
                                            SetupRepository.setSetupCompleted(context, true)
                                        }
                                    )
                                } else {
                                    // ---- SharedTransition host ----
                                    // Installs SharedTransitionLayout and publishes the scope to the
                                    // CompositionLocal. Any descendant can now use
                                    // Modifier.appSharedBounds / appSharedElement.
                                    AppSharedTransitionHost {
                                        AdaptiveContentFrame {
                                            MainAppScaffold()
                                        }
                                    }
                                }
                            }
                        } // SaveableStateProvider
                    }
                    AnimatedVisibility(
                        visible = locked,
                        enter = fadeIn(Motion.effectsDefault()),
                        exit = fadeOut(Motion.effectsDefault()) + scaleOut(Motion.spatialSlow(), targetScale = 1.06f),
                    ) {
                        // Registered after the scaffold's own handlers, so it wins: Back on the lock screen sends
                        // the app to the background instead of closing screens hidden underneath.
                        BackHandler { moveTaskToBack(true) }
                        LockScreen(Modifier.pointerInput(Unit) {}) // opaque + consumes taps
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    /**
     * Handles taps from notifications and home-screen widgets.
     * - NOTIFICATION_CLICK: person profile / meeting notes
     * - WIDGET_CLICK: daily text, new note editor, or add-person form
     */
    private fun handleNotificationIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            "NOTIFICATION_CLICK" -> {
                // Meeting reminders open the Notes tab on the meeting folder.
                if (intent.getStringExtra("route") == "meeting") {
                    com.harsha.schedy.notifications.MeetingNav.open(intent.getStringExtra("folder"))
                    return
                }
                val recordId = intent.getStringExtra("recordId").orEmpty()
                if (recordId.isNotBlank()) {
                    NotificationNav.openPerson(recordId)
                }
            }
            com.harsha.schedy.widgets.WidgetNav.ACTION -> {
                val route = intent.getStringExtra(com.harsha.schedy.widgets.WidgetNav.EXTRA_ROUTE).orEmpty()
                if (route.isNotBlank()) {
                    com.harsha.schedy.notifications.WidgetDeepLink.open(route)
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        SecurityRepository.onBackgrounded()
    }

    override fun onStart() {
        super.onStart()
        SecurityRepository.onForegrounded()
    }
}

/**
 * Keeps the app readable on big windows (tablets, unfolded foldables, desktop / freeform mode):
 * content is centred and capped at the Material "expanded" width instead of stretching edge to
 * edge. On phones (and phone landscape) the window is narrower than the cap, so nothing changes.
 * The strips beside the content use the app background, so dark / light themes stay consistent.
 */
@Composable
private fun AdaptiveContentFrame(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = 840.dp)
                .fillMaxWidth(),
        ) {
            content()
        }
    }
}

/**
 * Lets any full-screen editor shown inside a tab (e.g. PersonEditScreen) hide the bottom bar
 * while it is on screen. Call with true when it appears and false when it leaves.
 */
val LocalSetBottomBarHidden = staticCompositionLocalOf<(Boolean) -> Unit> { {} }

/**
 * A full-screen editor calls this with true when it draws its own bottom bar behind the system
 * navigation bar (so the host must NOT add the nav-bar inset below it). Reset to false on leaving.
 */
val LocalSetBottomInsetHandled = staticCompositionLocalOf<(Boolean) -> Unit> { {} }

// AnimatedContent state of the Settings page (see the `targetState` mapping in MainAppScaffold).
private const val SETTINGS_STATE = 19

// The sub-screens that can appear over the tab content.
private enum class SubScreen {
    Bibles, DailyText, NoteEditor, About, Profile, GenZMode, CustomizeApp, Terms, Privacy, MonthlyProgress, Notifications, Backup, Security, Permissions, MeetingSetup, AssemblyConvention, Widgets, Settings, MidweekMeeting, FieldServiceMeeting, SundayMeeting, Members
}

// Pages opened from Settings, with their page id. They are stacked on Settings by PredictiveBackStack.
private val settingsChildIds = mapOf(
    SubScreen.Bibles to 1,
    SubScreen.About to 4,
    SubScreen.Profile to 6,
    SubScreen.GenZMode to 7,
    SubScreen.CustomizeApp to 8,
    SubScreen.Terms to 9,
    SubScreen.Privacy to 10,
    SubScreen.Notifications to 12,
    SubScreen.Backup to 13,
    SubScreen.Security to 14,
    SubScreen.Permissions to 15,
    SubScreen.Widgets to 18,
)

// ---------- Main Scaffold with Bottom Navigation ----------
@Composable
fun MainAppScaffold() {
    var selectedScreen by rememberSaveable { mutableIntStateOf(0) } // 0:Home 1:Notes 2:People 3:Meetings 4:More

    // Notification tap → People tab so PersonDetail can open
    LaunchedEffect(NotificationNav.requestPeopleTab) {
        if (NotificationNav.requestPeopleTab) {
            selectedScreen = 2
            NotificationNav.peopleTabHandled()
        }
    }
    // Meeting notification / meeting-day card tapped → Notes tab (NotesScreen then selects the meeting folder).
    LaunchedEffect(com.harsha.schedy.notifications.MeetingNav.requestCount) {
        if (com.harsha.schedy.notifications.MeetingNav.requestCount > 0) selectedScreen = 1
    }
    var showBibles by rememberSaveable { mutableStateOf(false) }
    var showDailyText by rememberSaveable { mutableStateOf(false) }
    var selectedDayIndex by rememberSaveable { mutableIntStateOf(0) }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showNoteEditor by rememberSaveable { mutableStateOf(false) }
    var editingNoteId by rememberSaveable { mutableStateOf<Int?>(null) }
    // Folder that a NEW note should start in (the folder selected in the Notes list, if any).
    var newNoteFolder by rememberSaveable { mutableStateOf<String?>(null) }
    // Auto, read-only title for a NEW note opened from the Meeting-day card (null for every other note).
    var lockedNoteTitle by rememberSaveable { mutableStateOf<String?>(null) }

    // Home-screen widget taps → open the matching screen (DailyText / Note editor / Add person).
    LaunchedEffect(com.harsha.schedy.notifications.WidgetDeepLink.requestCount) {
        val route = com.harsha.schedy.notifications.WidgetDeepLink.pendingRoute
        when (route) {
            "daily_text" -> {
                com.harsha.schedy.notifications.WidgetDeepLink.consumeRoute()
                selectedScreen = 0
                selectedDayIndex = 0
                showDailyText = true
            }
            "notes" -> {
                com.harsha.schedy.notifications.WidgetDeepLink.consumeRoute()
                selectedScreen = 1
                editingNoteId = null
                newNoteFolder = null
                lockedNoteTitle = null
                showNoteEditor = true
            }
            "add_visit" -> {
                // Switch to People tab; leave pendingRoute so PeopleScreen can open PersonEditScreen.
                selectedScreen = 2
            }
            else -> Unit
        }
    }
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var showProfile by rememberSaveable { mutableStateOf(false) }
    var showGenZMode by rememberSaveable { mutableStateOf(false) }
    var showCustomizeApp by rememberSaveable { mutableStateOf(false) }
    var showTerms by rememberSaveable { mutableStateOf(false) }
    var showPrivacy by rememberSaveable { mutableStateOf(false) }
    var showMonthlyProgress by rememberSaveable { mutableStateOf(false) }
    var showNotifications by rememberSaveable { mutableStateOf(false) }
    var showBackup by rememberSaveable { mutableStateOf(false) }
    var showSecurity by rememberSaveable { mutableStateOf(false) }
    var showPermissions by rememberSaveable { mutableStateOf(false) }
    var showMeetingSetup by rememberSaveable { mutableStateOf(false) }
    // Pages opened from the Meetings tab rows; [meetingDateDay] is the tapped meeting's date (epoch day).
    var meetingDateDay by rememberSaveable { mutableStateOf(java.time.LocalDate.now().toEpochDay()) }
    var showMidweekMeeting by rememberSaveable { mutableStateOf(false) }
    var showFieldServiceMeeting by rememberSaveable { mutableStateOf(false) }
    var showSundayMeeting by rememberSaveable { mutableStateOf(false) }
    var showWidgets by rememberSaveable { mutableStateOf(false) }
    var showMembers by rememberSaveable { mutableStateOf(false) }
    // Settings is no longer a tab: it opens from the cloud button on the Home top bar (and from More).
    var showSettings by rememberSaveable { mutableStateOf(false) }
    // Conventions / Assemblies page opened from the Notes side menu (the NotesEvent name, null = closed).
    var assemblyEvent by rememberSaveable { mutableStateOf<String?>(null) }
    // >= 0: opened from a program card in the Notes list, straight on that program (0 = Branch Representative, 1 = Circuit Overseer).
    var assemblyDirect by rememberSaveable { mutableIntStateOf(-1) }   // program index (0 / 1), -1 = normal

    // True while the Notes side menu (push drawer) is open: the bottom bar hides and the notes
    // screen grows into the space it leaves.
    var notesDrawerOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(selectedScreen) { if (selectedScreen != 1) notesDrawerOpen = false }
    // True while a full-screen editor (new / edit person) is open over a tab.
    var bottomBarHidden by remember { mutableStateOf(false) }
    var bottomInsetHandled by remember { mutableStateOf(false) }

    val tabStateHolder = rememberSaveableStateHolder()

    // Which sub-screen (if any) is currently overlaying the tabs?
    val subScreen: SubScreen? = when {
        showBibles -> SubScreen.Bibles
        showDailyText -> SubScreen.DailyText
        showNoteEditor -> SubScreen.NoteEditor
        showAbout -> SubScreen.About
        showProfile -> SubScreen.Profile
        showGenZMode -> SubScreen.GenZMode
        showCustomizeApp -> SubScreen.CustomizeApp
        showTerms -> SubScreen.Terms
        showPrivacy -> SubScreen.Privacy
        showMonthlyProgress -> SubScreen.MonthlyProgress
        showNotifications -> SubScreen.Notifications
        showBackup -> SubScreen.Backup
        showSecurity -> SubScreen.Security
        showPermissions -> SubScreen.Permissions
        showMeetingSetup -> SubScreen.MeetingSetup
        showWidgets -> SubScreen.Widgets
        showMidweekMeeting -> SubScreen.MidweekMeeting
        showFieldServiceMeeting -> SubScreen.FieldServiceMeeting
        showSundayMeeting -> SubScreen.SundayMeeting
        assemblyEvent != null -> SubScreen.AssemblyConvention
        showSettings -> SubScreen.Settings
        showMembers -> SubScreen.Members
        else -> null
    }

    // Tell Firebase which screen the user is on, so every crash / handled error shows where it happened.
    LaunchedEffect(selectedScreen, subScreen) {
        val tab = when (selectedScreen) { 0 -> "Home"; 1 -> "Notes"; 2 -> "People"; 3 -> "Meetings"; 4 -> "More"; else -> "Tab$selectedScreen" }
        CrashReporter.setScreen(if (subScreen != null) "$tab > ${subScreen.name}" else tab)
    }

    // ---- Predictive back, driven in-app ----
    // While the finger drags from the screen edge, the sub-screen itself shrinks, drifts toward
    // the finger and gains rounded corners (Android 14+ style peek). On commit the progress is
    // left where it is so the exit slide continues from the shrunken state instead of snapping
    // back to full size; on cancel it springs back to 0.
    val scope = rememberCoroutineScope()
    val backProgress = remember { Animatable(0f) }
    var backEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    // True while a back swipe is dragging a sub-screen away: the tab page underneath is shown then.
    var backGestureActive by remember { mutableStateOf(false) }
    // Same, for a tab -> Home back swipe.
    val tabBackProgress = remember { Animatable(0f) }
    var tabBackEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    var tabBackActive by remember { mutableStateOf(false) }

    fun closeSubScreen() {
        when (subScreen) {
            SubScreen.Bibles -> showBibles = false
            SubScreen.DailyText -> showDailyText = false
            SubScreen.NoteEditor -> showNoteEditor = false
            SubScreen.About -> showAbout = false
            SubScreen.Profile -> showProfile = false
            SubScreen.GenZMode -> showGenZMode = false
            SubScreen.CustomizeApp -> showCustomizeApp = false
            SubScreen.Terms -> showTerms = false
            SubScreen.Privacy -> showPrivacy = false
            SubScreen.MonthlyProgress -> showMonthlyProgress = false
            SubScreen.Notifications -> showNotifications = false
            SubScreen.Backup -> showBackup = false
            SubScreen.Security -> showSecurity = false
            SubScreen.Permissions -> showPermissions = false
            SubScreen.MeetingSetup -> showMeetingSetup = false
            SubScreen.Widgets -> showWidgets = false
            SubScreen.MidweekMeeting -> showMidweekMeeting = false
            SubScreen.FieldServiceMeeting -> showFieldServiceMeeting = false
            SubScreen.SundayMeeting -> showSundayMeeting = false
            SubScreen.Settings -> showSettings = false
            SubScreen.Members -> showMembers = false
            SubScreen.AssemblyConvention -> { assemblyEvent = null; assemblyDirect = -1 }
            null -> {}
        }
    }

    // The page currently open on top of Settings, if any. Its back gesture belongs to PredictiveBackStack.
    val settingsChild = subScreen?.takeIf { showSettings && it in settingsChildIds }

    // NoteEditor registers its own BackHandlers for the unsaved-changes dialog; those are
    // registered later, so they win and this handler never discards unsaved edits.
    PredictiveBackHandler(enabled = subScreen != null && settingsChild == null) { progressFlow ->
        try {
            progressFlow.collect { event ->
                backGestureActive = true
                backEdge = event.swipeEdge
                backProgress.snapTo(event.progress)
            }
            backGestureActive = false  // the real tabs take over now
            closeSubScreen()          // committed
        } catch (e: CancellationException) {
            scope.launch {
                backProgress.animateTo(0f, Motion.spatialDefault)
                backGestureActive = false
            }
            throw e
        }
    }

    // Reset the peek after the exit finished (and as a safety net when a sub-screen opens).
    LaunchedEffect(subScreen) {
        if (subScreen == null) {
            delay(600)
            backProgress.snapTo(0f)
        } else if (backProgress.value != 0f && !backProgress.isRunning) {
            backProgress.snapTo(0f)
        }
    }

    // On a tab other than Home, back returns to Home (animated by the tab fade-through)
    // instead of closing the app.
    // (predictive: the tab shrinks while you swipe and Home shows underneath)
    PredictiveBackHandler(enabled = subScreen == null && selectedScreen != 0) { progressFlow ->
        try {
            progressFlow.collect { event ->
                tabBackActive = true
                tabBackEdge = event.swipeEdge
                tabBackProgress.snapTo(event.progress)
            }
            tabBackActive = false
            selectedScreen = 0
            tabBackProgress.snapTo(0f)
        } catch (e: CancellationException) {
            scope.launch {
                tabBackProgress.animateTo(0f, Motion.spatialDefault)
                tabBackActive = false
            }
            throw e
        }
    }

    val haptics = LocalHapticFeedback.current
    val feedback = rememberAppFeedback()
    fun selectTab(i: Int) {
        // The bottom bar stays visible on the Conventions / Assemblies pages: tapping a tab leaves them.
        if (assemblyEvent != null) { assemblyEvent = null; assemblyDirect = -1 }
        if (selectedScreen != i) {
            feedback.select()
            selectedScreen = i
        }
    }

    val navSuiteState = rememberNavigationSuiteScaffoldState()

    // Drive NavigationSuite visibility from the same conditions that previously controlled the
    // ShortNavigationBar (sub-screens, notes drawer, full-screen editors).
    val navVisible = (subScreen == null || subScreen == SubScreen.AssemblyConvention) && !notesDrawerOpen && !bottomBarHidden
    LaunchedEffect(navVisible) {
        if (navVisible) navSuiteState.show() else navSuiteState.hide()
    }

    CompositionLocalProvider(
        LocalSetBottomBarHidden provides { bottomBarHidden = it },
        LocalSetBottomInsetHandled provides { bottomInsetHandled = it },
    ) {
        NavigationSuiteScaffold(
            modifier = Modifier.fillMaxSize(),
            state = navSuiteState,
            navigationSuiteColors = NavigationSuiteDefaults.colors(
                navigationBarContainerColor = if (selectedScreen == 3) {
                    MaterialTheme.colorScheme.surface // Settings: bar matches the screen background
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                },
            ),
            navigationSuiteItems = {
                navTabs.forEachIndexed { i, tab ->
                    val selected = selectedScreen == i
                    item(
                        selected = selected,
                        onClick = { selectTab(i) },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.icon,
                                contentDescription = null,
                            )
                        },
                        label = { Text(text = tab.label, maxLines = 1) },
                    )
                }
            },
        ) {
            // Content area. NavigationSuiteScaffold already accounts for the navigation component
            // (bar / rail / drawer) in the available space. We still apply system bar insets and
            // the previous animated bottom padding behaviour so existing screens keep working.
            val layoutDirection = LocalLayoutDirection.current
            val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            // When the suite is hidden we only need the system navigation inset; when visible the
            // suite itself has already reserved its own space, so we use a modest bottom padding.
            val contentBottom = if (navVisible || bottomInsetHandled) 0.dp else navInset
            val bottomPadding by animateDpAsState(
                targetValue = contentBottom,
                animationSpec = Motion.spatialDefaultDp,
                label = "contentBottomPadding",
            )
            // Status bar + horizontal system insets. Bottom is handled by the animated value above
            // (0 when the suite is visible, system nav inset when hidden).
            val statusBarPadding = WindowInsets.statusBars.asPaddingValues()
            val innerPadding = PaddingValues(
                start = statusBarPadding.calculateStartPadding(layoutDirection).coerceAtLeast(0.dp),
                top = statusBarPadding.calculateTopPadding().coerceAtLeast(0.dp),
                end = statusBarPadding.calculateEndPadding(layoutDirection).coerceAtLeast(0.dp),
                bottom = bottomPadding.coerceAtLeast(0.dp),
            )
            // Each screen applies this modifier itself, which pads it and marks those insets as
            // consumed so screens that call navigationBarsPadding() / statusBarsPadding() don't
            // add the same space a second time.
            // The Notes tab is the exception: it receives the padding as `contentPadding` and paints
            // its own background edge-to-edge, so the status bar and navigation bar areas always match
            // the side menu / notes colors.
            val screenInsets = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)

            // Sub-screens hide the navigation suite, so they get a FIXED bottom padding = the
            // system navigation inset. It is never animated.
            val subScreenPadding = PaddingValues(
                start = statusBarPadding.calculateStartPadding(layoutDirection),
                top = statusBarPadding.calculateTopPadding(),
                end = statusBarPadding.calculateEndPadding(layoutDirection),
                // The Conventions / Assemblies pages keep the bottom bar, so they follow the animated value.
                bottom = when (subScreen) {
                    SubScreen.AssemblyConvention -> bottomPadding.coerceAtLeast(0.dp)
                    // Midweek handles the nav-bar inset itself so its timer bar can paint behind the
                    // system navigation bar (same colour as the bar, no mismatched strip below it).
                    SubScreen.MidweekMeeting -> 0.dp
                    else -> navInset
                },   // the spring can overshoot below 0
            )
            val subScreenInsets = Modifier
                .fillMaxSize()
                .padding(subScreenPadding)
                .consumeWindowInsets(subScreenPadding)

            // The tab pages (Home / Notes / People / Settings). A lambda so the same pages can also be drawn
            // BEHIND a sub-screen while the predictive-back gesture is dragging it away.
            val tabContent: @Composable (Int) -> Unit = { screen ->
                when (screen) {
                                                0 -> Box(screenInsets) {
                                                    HomeScreen(
                                                        onNotesTabClick = { selectTab(1) },
                                                        onSettingsClick = { showSettings = true },
                                                        onBibleTabClick = { selectTab(2) },
                                                        onMonthlyProgressClick = { showMonthlyProgress = true },
                                                        onSetupMeetingsClick = { showMeetingSetup = true },
                                                        onMeetingCardClick = {
                                                            // Opens today's meeting note: titled automatically and not editable,
                                                            // like the Daily Text note. Tapping again re-opens the same note.
                                                            val meetingPrefs = com.harsha.schedy.data.MeetingRepository.prefs
                                                            val meeting = com.harsha.schedy.notifications.MeetingLogic
                                                                .meetingsToday(meetingPrefs.meetings).firstOrNull()
                                                            if (meeting != null) {
                                                                val title = NotesRepository.meetingNoteTitle(
                                                                    meeting.slot.label.substringBefore(' '),
                                                                    java.time.LocalDate.now(),
                                                                )
                                                                val existing = NotesRepository.notes.firstOrNull { it.title == title }
                                                                editingNoteId = existing?.id
                                                                newNoteFolder = meetingPrefs.folder
                                                                lockedNoteTitle = if (existing == null) title else null
                                                                showNoteEditor = true
                                                            }
                                                        },
                                                        onDailyTextClick = { index ->
                                                            selectedDayIndex = index
                                                            showDailyText = true
                                                        },
                                                        onAddNotesClick = {
                                                            editingNoteId = null
                                                            newNoteFolder = null
                                                            lockedNoteTitle = null
                                                            showNoteEditor = true
                                                        }
                                                    )
                                                }
                                                1 -> NotesScreen(
                                                    notes = NotesRepository.notes,
                                                    searchQuery = searchQuery,
                                                    onSearchQueryChange = { searchQuery = it },
                                                    onAddNoteClick = { folder ->
                                                        editingNoteId = null
                                                        newNoteFolder = folder
                                                        lockedNoteTitle = null
                                                        showNoteEditor = true
                                                    },
                                                    onNoteClick = { note ->
                                                        editingNoteId = note.id
                                                        lockedNoteTitle = null
                                                        showNoteEditor = true
                                                    },
                                                    onEventClick = { event ->
                                                        // Conventions / Assemblies open their own page; "Others" has none yet.
                                                        if (event != com.harsha.schedy.ui.notes.NotesEvent.Others) {
                                                            assemblyDirect = -1
                                                            assemblyEvent = event.name
                                                        }
                                                    },
                                                    onProgramGroupClick = {
                                                        assemblyDirect = it
                                                        assemblyEvent = com.harsha.schedy.ui.notes.NotesEvent.Assemblies.name
                                                    },
                                                    onDrawerOpenChange = { notesDrawerOpen = it },
                                                    onImportClick = { showBackup = true },
                                                    contentPadding = innerPadding,
                                                )
                                                2 -> Box(screenInsets) { PeopleScreen() }
                                                3 -> Box(screenInsets) {
                                                    MeetingsScreen(
                                                        onMidweekClick = { meetingDateDay = it.toEpochDay(); showMidweekMeeting = true },
                                                        onFieldServiceClick = { meetingDateDay = it.toEpochDay(); showFieldServiceMeeting = true },
                                                        onSundayClick = { meetingDateDay = it.toEpochDay(); showSundayMeeting = true },
                                                    )
                                                }
                                                4 -> Box(screenInsets) { MoreScreen(onMembersClick = { showMembers = true }) }
                                            }
            }

            // Every full-screen page by id (see `targetState` below).
            val pageContent: @Composable (Int) -> Unit = { pageId ->
                            when (pageId) {
                                1 -> ImportBibleScreen(onBack = { showBibles = false })
                                2 -> DailyTextScreen(
                                    initialIndex = selectedDayIndex,
                                    onBack = { showDailyText = false }
                                )
                                3 -> NoteEditorView(
                                    initialNote = editingNoteId?.let { id ->
                                        NotesRepository.notes.firstOrNull { it.id == id }
                                    },
                                    categories = NotesRepository.categories,
                                    initialFolder = newNoteFolder,
                                    lockedTitle = lockedNoteTitle,
                                    // The editor keeps its own note id after the first save, so saving a
                                    // new note twice updates the same note. Do NOT close the screen here:
                                    // after saving, the editor switches to view mode and closes through onBack.
                                    onSave = { draft, existingId -> NotesRepository.save(draft, existingId) },
                                    onBack = { showNoteEditor = false },
                                    onDelete = { id ->
                                        NotesRepository.delete(id)
                                        showNoteEditor = false
                                    }
                                )
                                4 -> AboutScreen(onBack = { showAbout = false })
                                6 -> ProfileScreen(onBack = { showProfile = false })
                                7 -> GenZModeScreen(onBack = { showGenZMode = false })
                                8 -> CustomizeAppScreen(onBack = { showCustomizeApp = false })
                                9 -> TermsScreen(onBack = { showTerms = false })
                                10 -> PrivacyScreen(onBack = { showPrivacy = false })
                                11 -> MonthlyProgressScreen(onBack = { showMonthlyProgress = false })
                                12 -> NotificationSettingsScreen(onBack = { showNotifications = false })
                                13 -> BackupScreen(onBack = { showBackup = false })
                                14 -> SecuritySettingsScreen(onBack = { showSecurity = false })
                                15 -> PermissionsScreen(onBack = { showPermissions = false })
                                16 -> com.harsha.schedy.ui.meetings.MeetingSetupScreen(onBack = { showMeetingSetup = false })
                                18 -> WidgetsSettingsScreen(onBack = { showWidgets = false })
                                20 -> com.harsha.schedy.ui.meetings.MidweekMeetingScreen(date = java.time.LocalDate.ofEpochDay(meetingDateDay), onBack = { showMidweekMeeting = false })
                                21 -> com.harsha.schedy.ui.meetings.FieldServiceMeetingScreen(date = java.time.LocalDate.ofEpochDay(meetingDateDay), onBack = { showFieldServiceMeeting = false })
                                22 -> com.harsha.schedy.ui.meetings.SundayMeetingScreen(date = java.time.LocalDate.ofEpochDay(meetingDateDay), onBack = { showSundayMeeting = false })
                                23 -> com.harsha.schedy.ui.more.MembersScreen(onBack = { showMembers = false })
                                SETTINGS_STATE -> SettingsScreen(
                                    onOpenBibles = { showBibles = true },
                                    onOpenProfile = { showProfile = true },
                                    onOpenGenZMode = { showGenZMode = true },
                                    onOpenCustomizeApp = { showCustomizeApp = true },
                                    onOpenWidgets = { showWidgets = true },
                                    onOpenTerms = { showTerms = true },
                                    onOpenPrivacy = { showPrivacy = true },
                                    onOpenNotifications = { showNotifications = true },
                                    onOpenPermissions = { showPermissions = true },
                                    onOpenBackup = { showBackup = true },
                                    onOpenSecurity = { showSecurity = true },
                                    onOpenAbout = { showAbout = true },
                                    onClose = { showSettings = false },
                                )
                                17 -> assemblyEvent
                                    ?.let { name -> com.harsha.schedy.ui.notes.NotesEvent.entries.firstOrNull { it.name == name } }
                                    ?.let { event ->
                                        com.harsha.schedy.ui.notes.AssemblyConventionScreen(
                                            event = event,
                                            onBack = { assemblyEvent = null; assemblyDirect = -1 },
                                            startAtProgram = assemblyDirect,
                                        )
                                    }
                            }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                // ---- Navigation transitions ----
                //  tabs  ↔ Daily text / Note editor : container fade (Daily text also morphs from the
                //                                     card through appSharedBoundsOrNone)
                //  tabs  ↔ Bibles                   : push / pop (hierarchical, parallax)
                // On pop the closing screen stays on top (zIndex) so you actually see it leave.
                AnimatedContent(
                    targetState = when {
                        showSettings && (subScreen == SubScreen.Settings || settingsChild != null) -> SETTINGS_STATE
                        showBibles -> 1
                        showDailyText -> 2
                        showNoteEditor -> 3
                        showAbout -> 4
                        showProfile -> 6
                        showGenZMode -> 7
                        showCustomizeApp -> 8
                        showTerms -> 9
                        showPrivacy -> 10
                        showMonthlyProgress -> 11
                        showNotifications -> 12
                        showBackup -> 13
                        showSecurity -> 14
                        showPermissions -> 15
                        showMeetingSetup -> 16
                        showWidgets -> 18
                        assemblyEvent != null -> 17
                        showSettings -> SETTINGS_STATE
                        showMidweekMeeting -> 20
                        showFieldServiceMeeting -> 21
                        showSundayMeeting -> 22
                        showMembers -> 23
                        else -> 0
                    },
                    transitionSpec = {
                        val from = initialState
                        val to = targetState
                        val forward = to > from
                        // Any page without the bottom nav -> tabs: plain fade, no scale. containerFade scales the
                        // tabs in with an overshooting spring, which made the content jump up and settle back down.
                        // (Import Bible, from == 1, used to slide back and the Settings page was visible, and
                        // bouncing, from the first frame; it now returns the same way as every other page.)
                        if (to == 0 && from >= 1) MotionTransitions.returnFade()
                        // A full-screen page opened on top of Settings (e.g. from a notification) -> back to Settings.
                        else if (to == SETTINGS_STATE && from >= 1 && from != SETTINGS_STATE) MotionTransitions.returnFade()
                        else if (to >= 2 || from >= 2) MotionTransitions.containerFade(forward)
                        else if (forward) MotionTransitions.push()
                        else MotionTransitions.pop()
                    },
                    label = "sub_screens"
                ) { state ->
                    // True only while the tabs are coming back in after a sub-screen closed. Home's cards
                    // skip the card <-> full-screen morph then (the sub-screen side already does), otherwise
                    // Home shrinks back / moves up and settles. Opening and idle are untouched.
                    val tabsReturning = transition.currentState == EnterExitState.PreEnter
                    ProvideAnimatedVisibilityScope(this) {
                        if (state == 0) {
                            CompositionLocalProvider(LocalSharedBoundsEnabled provides !tabsReturning) {
                                // ---- Tabs: siblings → Material fade-through (fade + 92% → 100% scale) ----
                                Box(Modifier.fillMaxSize()) {
                                    // Going back to Home from another tab: Home is visible underneath while the swipe shrinks this tab.
                                    if (tabBackActive && selectedScreen != 0) {
                                        CompositionLocalProvider(LocalSharedBoundsEnabled provides false) {
                                            Box(Modifier.fillMaxSize()) { tabContent(0) }
                                        }
                                    }
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .predictiveBackPeek(
                                                progress = { tabBackProgress.value },
                                                edgeSign = { if (tabBackEdge == BackEventCompat.EDGE_LEFT) 1f else -1f },
                                            )
                                    ) {
                                    AnimatedContent(
                                    targetState = selectedScreen,
                                    transitionSpec = { MotionTransitions.fadeThrough() },
                                    label = "tabs"
                                ) { screen ->
                                    tabStateHolder.SaveableStateProvider(screen) {
                                        tabContent(screen)
                                    }
                                }
                                    }
                                }
                            } // CompositionLocalProvider(LocalSharedBoundsEnabled)
                        } else if (state == SETTINGS_STATE) {
                            // ---- Settings and its pages ----
                            Box(Modifier.fillMaxSize()) {
                                // Swiping back from Settings itself shows the tab underneath.
                                if (backGestureActive && settingsChild == null) {
                                    CompositionLocalProvider(LocalSharedBoundsEnabled provides false) {
                                        Box(Modifier.fillMaxSize()) { tabContent(selectedScreen) }
                                    }
                                }
                                val pageColor = MaterialTheme.colorScheme.surface
                                PredictiveBackStack(
                                    page = settingsChild,
                                    onBack = { closeSubScreen() },
                                    background = pageColor,
                                    modifier = Modifier.predictiveBackPeek(
                                        progress = { backProgress.value },
                                        edgeSign = { if (backEdge == BackEventCompat.EDGE_LEFT) 1f else -1f },
                                    ),
                                    base = {
                                        Box(Modifier.fillMaxSize().background(pageColor)) {
                                            Box(subScreenInsets) { pageContent(SETTINGS_STATE) }
                                        }
                                    },
                                ) { child ->
                                    Box(subScreenInsets) { pageContent(settingsChildIds.getValue(child)) }
                                }
                            }
                        } else {
                            // ---- Sub-screens: carry the live predictive-back peek ----
                            // Closing a sub-screen (subScreen == null): skip the card morph so Home does not
                            // shrink back / move up and settle. Opening still morphs.
                            CompositionLocalProvider(LocalSharedBoundsEnabled provides (subScreen != null)) {
                                // The screen you are going back to, visible while the swipe shrinks this one.
                                // A page opened from Settings (Profile, Genz mode, Import Bible, ...) goes back to
                                // Settings, not to the tabs, so Settings is what shows underneath the shrinking page.
                                if (backGestureActive && subScreen != null) {
                                    CompositionLocalProvider(LocalSharedBoundsEnabled provides false) {
                                        if (showSettings && subScreen != SubScreen.Settings) {
                                            Box(subScreenInsets) {
                                                SettingsScreen(onOpenBibles = {})
                                            }
                                        } else {
                                            Box(Modifier.fillMaxSize()) { tabContent(selectedScreen) }
                                        }
                                    }
                                }
                                Box(subScreenInsets) {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .predictiveBackPeek(
                                                progress = { backProgress.value },
                                                edgeSign = { if (backEdge == BackEventCompat.EDGE_LEFT) 1f else -1f },
                                            )
                                    ) {
                                        pageContent(state)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    } // CompositionLocalProvider
}

// ---------- Adaptive navigation destinations ----------
// Shared by NavigationSuiteScaffold. On compact windows the suite renders a ShortNavigationBar;
// on medium/expanded it becomes a NavigationRail (or drawer) automatically.

private data class NavTab(
    val label: String,
    val icon: ImageVector,           // unselected (outlined)
    val selectedIcon: ImageVector,   // selected (filled)
)

private val navTabs = listOf(
    NavTab("Home", Icons.Outlined.Home, Icons.Default.Home),
    NavTab("Notes", Icons.AutoMirrored.Outlined.NoteOutlined, Icons.AutoMirrored.Filled.Note),
    NavTab("People", Icons.Outlined.People, Icons.Default.People),
    NavTab("Meetings", Icons.Outlined.Groups, Icons.Default.Groups),
    NavTab("More", Icons.Outlined.MoreHoriz, Icons.Default.MoreHoriz),
)

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun MainAppScaffoldPreview() {
    MyApplicationTheme { MainAppScaffold() }
}
