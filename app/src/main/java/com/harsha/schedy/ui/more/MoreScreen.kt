@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.schedy.ui.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.harsha.schedy.ui.components.ExpressiveGroupedList
import com.harsha.schedy.ui.components.ExpressiveListRow
import com.harsha.schedy.ui.components.ExpressiveSectionHeader
import com.harsha.schedy.ui.components.StudyTopBar
import com.harsha.schedy.ui.theme.AppTokens
import com.harsha.schedy.ui.theme.rememberAppFeedback

private data class MoreItem(
    val icon: ImageVector,
    val title: String,
    val subtitle: String?,
    val onClick: () -> Unit,
)

/**
 * "More" tab (last tab, far right): shortcuts to everything that does not have its own tab.
 * Settings now lives here and behind the cloud button on the Home top bar.
 */
@Composable
fun MoreScreen(
    onOpenSettings: () -> Unit = {},
    onOpenMonthlyProgress: () -> Unit = {},
    onOpenBibles: () -> Unit = {},
    onOpenWidgets: () -> Unit = {},
    onOpenBackup: () -> Unit = {},
    onOpenAppearance: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val feedback = rememberAppFeedback()
    fun go(action: () -> Unit): () -> Unit = { feedback.click(); action() }

    val tools = listOf(
        MoreItem(Icons.Default.Settings, "Settings", "Profile, notifications, security", go(onOpenSettings)),
        MoreItem(Icons.Default.BarChart, "Monthly progress", "Your hours this month", go(onOpenMonthlyProgress)),
        MoreItem(Icons.Default.AutoStories, "Bibles", "Import and manage translations", go(onOpenBibles)),
        MoreItem(Icons.Default.Widgets, "Widgets", "Home-screen widgets", go(onOpenWidgets)),
        MoreItem(Icons.Default.Backup, "Backup", "Protect your notes and progress", go(onOpenBackup)),
        MoreItem(Icons.Default.Wallpaper, "Appearance", "Theme and colours", go(onOpenAppearance)),
    )
    val about = listOf(
        MoreItem(Icons.Default.Info, "About", null, go(onOpenAbout)),
        MoreItem(Icons.Default.Description, "Terms of service", null, go(onOpenTerms)),
        MoreItem(Icons.Default.PrivacyTip, "Privacy policy", null, go(onOpenPrivacy)),
    )

    Scaffold(
        topBar = { StudyTopBar(title = "More") },
        containerColor = colors.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppTokens.ScreenMargin)
                .padding(top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ExpressiveSectionHeader("Tools")
            MoreGroup(tools)
            ExpressiveSectionHeader("About")
            MoreGroup(about)
        }
    }
}

@Composable
private fun MoreGroup(items: List<MoreItem>) {
    ExpressiveGroupedList(items = items, modifier = Modifier.fillMaxWidth()) { item, pos ->
        ExpressiveListRow(
            pos = pos,
            leadingIcon = item.icon,
            title = item.title,
            subtitle = item.subtitle,
            onClick = item.onClick,
            showChevron = true,
        )
    }
}
