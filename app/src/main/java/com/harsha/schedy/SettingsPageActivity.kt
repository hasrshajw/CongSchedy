package com.harsha.schedy

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import com.harsha.schedy.data.SecurityRepository
import com.harsha.schedy.telemetry.CrashReporter
import com.harsha.schedy.ui.about.AboutScreen
import com.harsha.schedy.ui.bible.ImportBibleScreen
import com.harsha.schedy.ui.legal.PrivacyScreen
import com.harsha.schedy.ui.legal.TermsScreen
import com.harsha.schedy.ui.profile.ProfileScreen
import com.harsha.schedy.ui.security.LockScreen
import com.harsha.schedy.ui.security.SecuritySettingsScreen
import com.harsha.schedy.ui.settings.BackupScreen
import com.harsha.schedy.ui.settings.CustomizeAppScreen
import com.harsha.schedy.ui.settings.GenZModeScreen
import com.harsha.schedy.ui.settings.NotificationSettingsScreen
import com.harsha.schedy.ui.settings.PermissionsScreen
import com.harsha.schedy.ui.settings.WidgetsSettingsScreen
import com.harsha.schedy.ui.theme.MyApplicationTheme
import com.harsha.schedy.ui.theme.ThemeModeRepository

/** The pages opened from Settings. */
enum class SettingsPage {
    ImportBible, Profile, GenZMode, CustomizeApp, Widgets, Terms, Privacy,
    Notifications, Permissions, Backup, Security, About,
}

/**
 * Hosts one page opened from Settings. Being a separate Activity, Android itself draws the open,
 * predictive back and close animations (the same ones Google's apps get), so there is no
 * animation code here.
 */
class SettingsPageActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val page = SettingsPage.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_PAGE) }
        if (page == null) {
            finish()
            return
        }
        // The system can restore this screen first after killing the app, without MainActivity.
        initAppData(applicationContext)
        CrashReporter.setScreen("Settings > ${page.name}")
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
                if (SecurityRepository.isLocked) {
                    BackHandler { moveTaskToBack(true) }
                    LockScreen(Modifier.pointerInput(Unit) {})
                } else {
                    AdaptiveContentFrame {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.navigationBars))
                        ) {
                            PageContent(page)
                        }
                    }
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun PageContent(page: SettingsPage) {
        val back: () -> Unit = { finish() }
        when (page) {
            SettingsPage.ImportBible -> ImportBibleScreen(onBack = back)
            SettingsPage.Profile -> ProfileScreen(onBack = back)
            SettingsPage.GenZMode -> GenZModeScreen(onBack = back)
            SettingsPage.CustomizeApp -> CustomizeAppScreen(onBack = back)
            SettingsPage.Widgets -> WidgetsSettingsScreen(onBack = back)
            SettingsPage.Terms -> TermsScreen(onBack = back)
            SettingsPage.Privacy -> PrivacyScreen(onBack = back)
            SettingsPage.Notifications -> NotificationSettingsScreen(onBack = back)
            SettingsPage.Permissions -> PermissionsScreen(onBack = back)
            SettingsPage.Backup -> BackupScreen(onBack = back)
            SettingsPage.Security -> SecuritySettingsScreen(onBack = back)
            SettingsPage.About -> AboutScreen(onBack = back)
        }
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

        fun open(context: Context, page: SettingsPage) {
            context.startActivity(
                Intent(context, SettingsPageActivity::class.java)
                    .putExtra(EXTRA_PAGE, page.name)
                    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)   // a double tap opens it once
            )
        }
    }
}
