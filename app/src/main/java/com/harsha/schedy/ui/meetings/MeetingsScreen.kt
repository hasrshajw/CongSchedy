@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.schedy.ui.meetings

import com.harsha.schedy.ui.components.PullRefreshLoadingIndicator
import androidx.compose.animation.AnimatedContent
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.VolunteerActivism
import com.harsha.schedy.ui.components.AppEmptyState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.draw.alpha
import androidx.compose.material.icons.outlined.EventBusy
import com.harsha.schedy.ui.theme.pressScale
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.harsha.schedy.ui.components.ExpressiveIconWell
import androidx.compose.animation.animateContentSize
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import java.time.temporal.ChronoUnit
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.harsha.schedy.ui.components.ExpressiveGroupedList
import com.harsha.schedy.ui.components.ExpressiveListRow
import com.harsha.schedy.ui.components.ExpressiveSectionHeader
import com.harsha.schedy.ui.components.StudyTopBar
import com.harsha.schedy.ui.theme.AppTokens
import com.harsha.schedy.ui.theme.rememberAppFeedback
import com.harsha.schedy.ui.theme.revealOnEnter
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import android.widget.Toast
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.harsha.schedy.data.AccountRepository
import com.harsha.schedy.data.FieldServiceSyncRepository
import com.harsha.schedy.data.Member
import com.harsha.schedy.data.MembersSyncRepository
import com.harsha.schedy.data.MidweekSyncRepository
import com.harsha.schedy.data.SundaySyncRepository
import com.harsha.schedy.data.SyncedItem
import com.harsha.schedy.data.int
import com.harsha.schedy.data.obj
import com.harsha.schedy.data.objs
import com.harsha.schedy.data.str
import com.harsha.schedy.telemetry.CrashReporter
import kotlinx.coroutines.launch
import org.json.JSONObject

private val GroupPill = 20.dp
private val GroupJoin = AppTokens.GroupInner
private val GroupPressed = 12.dp

/**
 * Material 3 Expressive connected button group (compact): tonal ‹ and › around a filled (primary) centre button with
 * the calendar icon and where the selected week is relative to today ("This week", "Next week"). Tapping the centre opens
 * the week picker. Outer ends are pills, inner joins are tight (2dp gaps, like the grouped lists), and every button
 * morphs its corners on press.
 */
@Composable
private fun WeekSwitcher(
    caption: String,
    onPrevious: () -> Unit,
    onPicker: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val narrow = IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Narrow)
    val pressed = RoundedCornerShape(GroupPressed)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTokens.GroupGap),
    ) {
        FilledTonalIconButton(
            onClick = onPrevious,
            modifier = Modifier.size(narrow),
            shapes = IconButtonDefaults.shapes(
                shape = RoundedCornerShape(GroupPill, GroupJoin, GroupJoin, GroupPill),
                pressedShape = pressed,
            ),
        ) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Previous week") }

        FilledIconButton(
            onClick = onPicker,
            modifier = Modifier.height(narrow.height).width(116.dp),
            shapes = IconButtonDefaults.shapes(
                shape = RoundedCornerShape(GroupJoin),
                pressedShape = pressed,
            ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = "Pick a week", modifier = Modifier.size(18.dp))
                AnimatedContent(targetState = caption, label = "weekCaption") { text ->
                    Text(text = text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        }

        FilledTonalIconButton(
            onClick = onNext,
            modifier = Modifier.size(narrow),
            shapes = IconButtonDefaults.shapes(
                shape = RoundedCornerShape(GroupJoin, GroupPill, GroupPill, GroupJoin),
                pressedShape = pressed,
            ),
        ) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Next week") }
    }
}

/** "This week", "Next week", "Last week", "In 3 weeks", "2 weeks ago" for the selected week. */
private fun weekCaption(weekStartDay: Long, thisWeekDay: Long): String {
    val weeks = Math.floorDiv(weekStartDay - thisWeekDay, 7L)
    return when {
        weeks == 0L -> "This week"
        weeks == 1L -> "Next week"
        weeks == -1L -> "Last week"
        weeks > 1L -> "In $weeks weeks"
        else -> "${-weeks} weeks ago"
    }
}

/** The three kinds of meeting. Each gets its own accent so rows and cards read as one family. */
private enum class MeetingKind(val label: String, val icon: ImageVector) {
    Midweek("Midweek meeting", Icons.Outlined.Event),
    FieldService("Field Service meeting", Icons.AutoMirrored.Outlined.DirectionsWalk),
    Sunday("Sunday meeting", Icons.Outlined.WbSunny),
}

private data class MeetingColors(val container: Color, val content: Color)

/**
 * Soft accents for the three meeting rows:
 * Midweek = blue, Field Service = teal, Sunday = rose.
 * Light fills + readable icons in both light and dark themes.
 * (Green and yellow/amber accents removed.)
 */
@Composable
private fun MeetingKind.colors(): MeetingColors {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return when (this) {
        // Blue — calm, calendar-like
        MeetingKind.Midweek -> if (dark) {
            MeetingColors(Color(0xFF1A3A5C), Color(0xFF8AB4F8))
        } else {
            MeetingColors(Color(0xFFE8F0FE), Color(0xFF1967D2))
        }
        // Teal — outdoor / field (replaces green)
        MeetingKind.FieldService -> if (dark) {
            MeetingColors(Color(0xFF1A3538), Color(0xFF80CBC4))
        } else {
            MeetingColors(Color(0xFFE0F2F1), Color(0xFF00695C))
        }
        // Rose — warm Sunday (replaces yellow/amber)
        MeetingKind.Sunday -> if (dark) {
            MeetingColors(Color(0xFF3D1F2A), Color(0xFFF48FB1))
        } else {
            MeetingColors(Color(0xFFFCE4EC), Color(0xFFC2185B))
        }
    }
}
