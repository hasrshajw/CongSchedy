@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class,
)

package com.harsha.myapplication.ui.meetings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.harsha.myapplication.data.FolderRepository
import com.harsha.myapplication.data.MeetingRepository
import com.harsha.myapplication.notifications.MeetingLogic
import com.harsha.myapplication.ui.components.StudyBarIconButton
import com.harsha.myapplication.ui.components.StudyTopBar
import com.harsha.myapplication.ui.theme.rememberAppFeedback
import com.harsha.myapplication.ui.theme.AppTokens
import com.harsha.myapplication.ui.theme.revealOnEnter
import java.util.Locale

private val ScreenMargin = AppTokens.ScreenMargin
private val CardRadius = AppTokens.GroupOuter

/**
 * One-time meeting setup (opened from the Home prompt): tap a small card to set the midweek day + time and the Sunday time, pick the notes folder.
 * Every change is saved straight away and re-registers the alarms (30 min before, 5 min after the start).
 */
@Composable
fun MeetingSetupScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    remember(context) { MeetingRepository.init(context); FolderRepository.init(context); true }
    val prefs = MeetingRepository.prefs
    val colors = MaterialTheme.colorScheme
    val feedback = rememberAppFeedback()

    Scaffold(
        topBar = {
            StudyTopBar(
                title = "Meetings",
                navigationIcon = {
                    StudyBarIconButton(
                        onClick = onBack,
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                    )
                },
            )
        },
        containerColor = colors.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenMargin)
                .padding(top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(Modifier.revealOnEnter(index = 0, playOnceKey = "meet-hero")) { HeroCard() }

            // ── Meeting timings (small cards; tap one to set its date and time) ──
            Box(Modifier.revealOnEnter(index = 1, playOnceKey = "meet-timings")) {
                MeetingTimingCards()
            }

            // ── Notes folder ──
            Box(Modifier.revealOnEnter(index = 2, playOnceKey = "meet-folder")) {
                FolderCard(
                    selected = prefs.folder,
                    onSelect = {
                        feedback.select()
                        MeetingRepository.update { p -> p.copy(folder = it) }
                    },
                )
            }

            // One-time screen: finishing it hides the Home prompt for good.
            // Afterwards, timings are changed in Settings > Customize App > Meetings.
            Button(
                onClick = {
                    feedback.confirm()
                    MeetingRepository.update { it.copy(promptDismissed = true) }
                    onBack()
                },
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (prefs.isConfigured) "Done" else "Skip for now") }
            Text(
                "You can change these any time in Settings > Customize App.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

// ───────────────────────────── Cards ─────────────────────────────

@Composable
private fun HeroCard() {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(CardRadius),
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CookieIcon(Icons.Outlined.NotificationsActive, colors.primary, colors.onPrimary, size = 56)
            Text("Never miss a meeting", style = MaterialTheme.typography.headlineSmallEmphasized)
            Text(
                "Pick your meeting day and time. You'll get a reminder ${MeetingLogic.BEFORE_MINUTES} minutes before, " +
                    "and another ${MeetingLogic.AFTER_MINUTES} minutes after it starts. " +
                    "Both open your meeting notes right away.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onPrimaryContainer.copy(alpha = 0.85f),
            )
        }
    }
}

@Composable
private fun FolderCard(selected: String, onSelect: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val names = remember(FolderRepository.folders, selected) {
        (FolderRepository.folders.map { it.name } + selected + MeetingRepository.DEFAULT_FOLDER)
            .distinctBy { it.lowercase() }
    }
    Surface(
        shape = RoundedCornerShape(CardRadius),
        color = colors.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                CookieIcon(Icons.Outlined.FolderOpen, colors.tertiaryContainer, colors.onTertiaryContainer, size = 48)
                Column(Modifier.weight(1f)) {
                    Text("Meeting notes folder", style = MaterialTheme.typography.titleMediumEmphasized, color = colors.onSurface)
                    Text(
                        "Opens when you tap a meeting reminder or the meeting card on Home.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                names.forEach { name -> Pill(name, selected = name.equals(selected, ignoreCase = true)) { onSelect(name) } }
            }
        }
    }
}

// ───────────────────────────── Pieces ─────────────────────────────

@Composable
private fun CookieIcon(
    icon: ImageVector,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
    size: Int,
) {
    Surface(shape = MaterialShapes.Cookie6Sided.toShape(), color = container, modifier = Modifier.size(size.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size((size * 0.46f).dp))
        }
    }
}

@Composable
private fun Pill(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) colors.primary else colors.surfaceContainerHighest,
        contentColor = if (selected) colors.onPrimary else colors.onSurfaceVariant,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLargeEmphasized,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

/** "Reminders: 5:30 PM and 6:05 PM" so the user sees exactly when they will be notified. */
@Composable
internal fun ReminderPreview(startMinutes: Int) {
    val colors = MaterialTheme.colorScheme
    val before = Math.floorMod(startMinutes - MeetingLogic.BEFORE_MINUTES, 1440)
    val after = (startMinutes + MeetingLogic.AFTER_MINUTES) % 1440
    Surface(shape = RoundedCornerShape(16.dp), color = colors.secondaryContainer.copy(alpha = 0.5f)) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = colors.onSecondaryContainer, modifier = Modifier.size(20.dp))
            Text(
                "Reminders at ${formatTime(before)} and ${formatTime(after)}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSecondaryContainer,
            )
        }
    }
}

internal fun formatTime(minuteOfDay: Int): String {
    val h24 = (minuteOfDay / 60) % 24
    val m = minuteOfDay % 60
    val h12 = if (h24 % 12 == 0) 12 else h24 % 12
    return String.format(Locale.getDefault(), "%d:%02d %s", h12, m, if (h24 < 12) "AM" else "PM")
}
