package com.harsha.schedy

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import com.harsha.schedy.data.SecurityRepository
import com.harsha.schedy.telemetry.CrashReporter
import com.harsha.schedy.ui.about.AboutScreen
import com.harsha.schedy.ui.bible.ImportBibleScreen
import com.harsha.schedy.ui.legal.PrivacyScreen
import com.harsha.schedy.ui.legal.TermsScreen
import com.harsha.schedy.ui.meetings.FieldServiceMeetingScreen
import com.harsha.schedy.ui.meetings.MeetingSetupScreen
import com.harsha.schedy.ui.meetings.MidweekMeetingScreen
import com.harsha.schedy.ui.meetings.SundayMeetingScreen
import com.harsha.schedy.ui.more.MembersScreen
import com.harsha.schedy.ui.profile.ProfileScreen
import com.harsha.schedy.ui.security.LockScreen
import com.harsha.schedy.ui.security.SecuritySettingsScreen
import com.harsha.schedy.ui.settings.BackupScreen
import com.harsha.schedy.ui.settings.CustomizeAppScreen
import com.harsha.schedy.ui.settings.GenZModeScreen
import com.harsha.schedy.ui.settings.NotificationSettingsScreen
import com.harsha.schedy.ui.settings.PermissionsScreen
import com.harsha.schedy.ui.settings.SettingsScreen
import com.harsha.schedy.ui.settings.settingsPageBackground
import com.harsha.schedy.ui.settings.WidgetsSettingsScreen
import com.harsha.schedy.ui.theme.MyApplicationTheme
import com.harsha.schedy.ui.theme.ThemeModeRepository

/** Full pages that open on top of the tabs or of Settings. */
enum class Page {
    Settings, ImportBible, Profile, GenZMode, CustomizeApp, Widgets, Terms, Privacy,
    Notifications, Permissions, Backup, Security, About,
    Members, MeetingSetup, MidweekMeeting, FieldServiceMeeting, SundayMeeting,
}

/**
 * Hosts one full page. Being a separate Activity, Android itself draws the open,
 * predictive back and close animations (the same ones Google's apps get), so there is no
 * animation code here.
 */
class PageActivity : FragmentActivity() {
    /** True while this screen holds a meeting with a timer (see [hasTimedMeeting]). */
    private var timedMeeting = false
    private var counted = false
    private var epochDay = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val page = Page.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_PAGE) }
        if (page == null) {
            finish()
            return
        }
        epochDay = intent.getLongExtra(EXTRA_DATE, java.time.LocalDate.now().toEpochDay())
        timedMeeting = page == Page.MidweekMeeting || page == Page.SundayMeeting
        if (timedMeeting) { timedMeetings++; counted = true }
        // The system can restore this screen first after killing the app, without MainActivity.
        initAppData(applicationContext)
        CrashReporter.setScreen(page.name)
        enableEdgeToEdge()
        setContent {
            val darkTheme = ThemeModeRepository.mode.isDark(isSystemInDarkTheme())
            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
                if (android.os.Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
            }
            MyApplicationTheme(darkTheme = darkTheme) {
                // Keeps the page's saved state while the lock screen replaces it.
                val stateHolder = rememberSaveableStateHolder()
                if (SecurityRepository.isLocked) {
                    BackHandler { moveTaskToBack(true) }
                    LockScreen(Modifier.pointerInput(Unit) {})
                } else stateHolder.SaveableStateProvider("page") {
                    // Settings paints its own page colour; it must also fill the status-bar and navigation-bar
                    // areas, which the inset padding below would otherwise leave to the app background.
                    val edgeColor = if (page == Page.Settings) {
                        settingsPageBackground(androidx.compose.material3.MaterialTheme.colorScheme)
                    } else androidx.compose.ui.graphics.Color.Unspecified
                    AdaptiveContentFrame {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .then(
                                    if (edgeColor != androidx.compose.ui.graphics.Color.Unspecified) {
                                        Modifier.background(edgeColor)
                                    } else Modifier
                                )
                                .windowInsetsPadding(
                                    WindowInsets.statusBars.union(
                                        if (page == Page.MidweekMeeting) {
                                            WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)
                                        } else {
                                            WindowInsets.navigationBars
                                        }
                                    )
                                )
                        ) {
                            PageContent(page)
                        }
                    }
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun PageContent(page: Page) {
        val back: () -> Unit = { finish() }
        val date = java.time.LocalDate.ofEpochDay(epochDay)
        val context = LocalContext.current
        fun go(next: Page) = open(context, next)
        when (page) {
            Page.Settings -> SettingsScreen(
                onOpenBibles = { go(Page.ImportBible) },
                onOpenProfile = { go(Page.Profile) },
                onOpenGenZMode = { go(Page.GenZMode) },
                onOpenCustomizeApp = { go(Page.CustomizeApp) },
                onOpenWidgets = { go(Page.Widgets) },
                onOpenTerms = { go(Page.Terms) },
                onOpenPrivacy = { go(Page.Privacy) },
                onOpenNotifications = { go(Page.Notifications) },
                onOpenPermissions = { go(Page.Permissions) },
                onOpenBackup = { go(Page.Backup) },
                onOpenSecurity = { go(Page.Security) },
                onOpenAbout = { go(Page.About) },
                onClose = back,
            )
            Page.Members -> MembersScreen(onBack = back)
            Page.MeetingSetup -> MeetingSetupScreen(onBack = back)
            Page.MidweekMeeting -> MidweekMeetingScreen(date = date, onBack = back)
            Page.FieldServiceMeeting -> FieldServiceMeetingScreen(date = date, onBack = back)
            Page.SundayMeeting -> SundayMeetingScreen(date = date, onBack = back)
            Page.ImportBible -> ImportBibleScreen(onBack = back)
            Page.Profile -> ProfileScreen(onBack = back)
            Page.GenZMode -> GenZModeScreen(onBack = back)
            Page.CustomizeApp -> CustomizeAppScreen(onBack = back)
            Page.Widgets -> WidgetsSettingsScreen(onBack = back)
            Page.Terms -> TermsScreen(onBack = back)
            Page.Privacy -> PrivacyScreen(onBack = back)
            Page.Notifications -> NotificationSettingsScreen(onBack = back)
            Page.Permissions -> PermissionsScreen(onBack = back)
            Page.Backup -> BackupScreen(onBack = back)
            Page.Security -> SecuritySettingsScreen(onBack = back)
            Page.About -> AboutScreen(onBack = back)
        }
    }

    // Not counted any more as soon as it starts closing, so the chairman timer pill shows on the screen
    // underneath while the close / predictive-back animation is still running.
    private fun uncount() {
        if (counted) { counted = false; timedMeetings-- }
    }

    override fun finish() {
        uncount()
        super.finish()
    }

    override fun onDestroy() {
        uncount()
        super.onDestroy()
    }

    override fun onStart() {
        super.onStart()
        SecurityRepository.onForegrounded()
    }

    override fun onStop() {
        super.onStop()
        SecurityRepository.onBackgrounded()
    }

    companion object {
        private const val EXTRA_PAGE = "page"
        private const val EXTRA_DATE = "date"
        // Compose state, so the chairman timer pill reacts when the meeting page opens or closes.
        private var timedMeetings by mutableIntStateOf(0)

        /** A Midweek or Sunday meeting page is open; the chairman bubble must return to it. */
        val hasTimedMeeting: Boolean get() = timedMeetings > 0

        /** The intent that opens [page]; callers outside an Activity (the bubble service) add NEW_TASK. */
        fun intentFor(context: Context, page: Page, epochDay: Long? = null): Intent {
            // No SINGLE_TOP here: sub-pages (Settings → Notifications, ...) are opened from a PageActivity that
            // is already on top, and SINGLE_TOP would hand the intent to that screen instead of opening a new one.
            val intent = Intent(context, PageActivity::class.java)
                .putExtra(EXTRA_PAGE, page.name)
            if (epochDay != null) intent.putExtra(EXTRA_DATE, epochDay)
            return intent
        }

        private var lastOpenPage: Page? = null
        private var lastOpenAt = 0L

        /** Opens [page]. A double tap on the same entry opens it once (replaces the old SINGLE_TOP flag). */
        fun open(context: Context, page: Page, epochDay: Long? = null) {
            val now = android.os.SystemClock.elapsedRealtime()
            if (page == lastOpenPage && now - lastOpenAt < 700L) return
            lastOpenPage = page
            lastOpenAt = now
            context.startActivity(intentFor(context, page, epochDay))
        }
    }
}
