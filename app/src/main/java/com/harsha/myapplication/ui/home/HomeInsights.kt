package com.harsha.myapplication.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.harsha.myapplication.data.HoursRepository
import com.harsha.myapplication.data.PersonRecord
import com.harsha.myapplication.data.SetupRepository
import com.harsha.myapplication.ui.people.PersonCard
import com.harsha.myapplication.ui.people.daysFromToday
import com.harsha.myapplication.ui.people.visitTimeMinutes
import java.util.Calendar
import java.util.Locale
import kotlin.math.max

// Sections that replaced "Recommended for today" at the bottom of Home.
// Everything here is derived from data already on the phone (people, visit logs, hours).

private val InsightMargin = 16.dp
private const val DAY_MS = 24L * 60 * 60 * 1000

/** Days without a logged visit before someone shows up under "Needs a follow-up". */
private const val FOLLOW_UP_AFTER_DAYS = 14

// ── This week ───────────────────────────────────────────────────────────────

/** Today + the next 6 days as chips with a count of people due; tap a day to list them. */
@Composable
internal fun WeekPlanStrip(
    people: List<PersonRecord>,
    onPersonClick: (String) -> Unit,
) {
    val byDay = remember(people) {
        (0..6).associateWith { offset -> people.filter { daysFromToday(it) == offset }.sortedBy { visitTimeMinutes(it) } }
    }
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    val colors = MaterialTheme.colorScheme

    Column(Modifier.padding(horizontal = InsightMargin)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (0..6).forEach { offset ->
                val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
                val count = byDay[offset].orEmpty().size
                val isSelected = selected == offset
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { selected = if (isSelected) null else offset },
                    shape = RoundedCornerShape(16.dp),
                    color = when {
                        isSelected -> colors.primary
                        count > 0 -> colors.primaryContainer
                        else -> colors.surfaceContainerHigh
                    },
                    contentColor = when {
                        isSelected -> colors.onPrimary
                        count > 0 -> colors.onPrimaryContainer
                        else -> colors.onSurfaceVariant
                    },
                ) {
                    Column(
                        Modifier.padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            if (offset == 0) "Today"
                            else cal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, Locale.getDefault()).orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            cal.get(Calendar.DAY_OF_MONTH).toString(),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            if (count > 0) count.toString() else "·",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }

        val day = selected
        if (day != null) {
            Spacer(Modifier.height(10.dp))
            val list = byDay[day].orEmpty()
            if (list.isEmpty()) {
                Text(
                    "Nothing planned for this day",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    list.forEach { record -> PersonCard(record) { onPersonClick(record.id) } }
                }
            }
        }
    }
}

// ── Needs a follow-up ───────────────────────────────────────────────────────

internal data class FollowUp(val record: PersonRecord, val daysSince: Int?)

/**
 * People who are not inactive, have no visit planned in the next 7 days and have not been seen for
 * [FOLLOW_UP_AFTER_DAYS]+ days (or never logged). Longest-waiting first, at most 5.
 */
internal fun followUpCandidates(people: List<PersonRecord>, now: Long = System.currentTimeMillis()): List<FollowUp> =
    people.asSequence()
        .filter { it.type != "inactive" }
        .filter { r -> daysFromToday(r)?.let { it !in 0..7 } ?: true }
        .map { r ->
            val last = r.visitLogs.maxOfOrNull { it.timestamp }?.takeIf { it > 0L }
            FollowUp(r, last?.let { ((now - it) / DAY_MS).toInt() })
        }
        .filter { it.daysSince == null || it.daysSince >= FOLLOW_UP_AFTER_DAYS }
        .sortedByDescending { it.daysSince ?: Int.MAX_VALUE }
        .take(5)
        .toList()

@Composable
internal fun FollowUpList(
    items: List<FollowUp>,
    onPersonClick: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.padding(horizontal = InsightMargin),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { item ->
            Column {
                Text(
                    item.daysSince?.let { "Last visit $it days ago" } ?: "No visit logged yet",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                )
                PersonCard(item.record) { onPersonClick(item.record.id) }
            }
        }
    }
}

// ── Your pace ───────────────────────────────────────────────────────────────

/** Hours still needed per remaining day to reach the monthly goal, plus a service-day streak. */
@Composable
internal fun GoalPaceCard() {
    val colors = MaterialTheme.colorScheme
    val now = Calendar.getInstance()
    val goalMinutes = SetupRepository.monthlyGoalHours.coerceAtLeast(1) * 60
    val doneMinutes = HoursRepository.minutesInMonth(now.get(Calendar.YEAR), now.get(Calendar.MONTH))
    val daysLeft = now.getActualMaximum(Calendar.DAY_OF_MONTH) - now.get(Calendar.DAY_OF_MONTH) + 1
    val remaining = max(goalMinutes - doneMinutes, 0)
    val streak = serviceStreakDays(HoursRepository.entries.map { it.dateMillis })

    val pace = if (remaining == 0) "Goal reached this month"
    else "%.1f h/day needed for the next %d days".format(Locale.US, remaining / 60.0 / daysLeft, daysLeft)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = InsightMargin),
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(pace, style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
            LinearProgressIndicator(
                progress = { (doneMinutes.toFloat() / goalMinutes).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
            )
            Text(
                when {
                    streak >= 2 -> "$streak-day service streak"
                    streak == 1 -> "Logged today. Keep it going tomorrow"
                    else -> "Log hours today to start a streak"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

/**
 * Consecutive days (ending today, or yesterday if today has no entry yet) with at least one logged
 * entry. Returns 0 when neither today nor yesterday has one.
 */
internal fun serviceStreakDays(dateMillis: List<Long>, now: Long = System.currentTimeMillis()): Int {
    fun dayOf(ms: Long): Long {
        val c = Calendar.getInstance().apply { timeInMillis = ms }
        // Local calendar day number, so DST and timezone offsets do not shift entries.
        return (c.timeInMillis + c.get(Calendar.ZONE_OFFSET) + c.get(Calendar.DST_OFFSET)) / DAY_MS
    }
    val days = dateMillis.map(::dayOf).toSet()
    var day = dayOf(now)
    if (day !in days) day -= 1
    var streak = 0
    while (day in days) {
        streak++
        day -= 1
    }
    return streak
}
