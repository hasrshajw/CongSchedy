package com.harsha.myapplication.notifications

import com.harsha.myapplication.data.Meeting
import java.util.Calendar

/**
 * Pure timing rules for meeting reminders (no Android classes, so they are unit-tested on the JVM).
 *
 * Every meeting gets two notifications:
 *  - phase [PHASE_BEFORE]: [BEFORE_MINUTES] before it starts (6:00 -> 5:30)
 *  - phase [PHASE_AFTER]:  [AFTER_MINUTES] after it starts (6:00 -> 6:05), a nudge to open the notes
 */
object MeetingLogic {
    const val PHASE_BEFORE = 0
    const val PHASE_AFTER = 1
    const val BEFORE_MINUTES = 30
    const val AFTER_MINUTES = 5

    /** A late "meeting started" nudge is dropped after this long. */
    const val AFTER_STALE_MS = 3 * ReminderLogic.HOUR_MS

    fun offsetMinutes(phase: Int): Int = if (phase == PHASE_BEFORE) -BEFORE_MINUTES else AFTER_MINUTES

    /**
     * The next instant strictly after `nowMs + minLeadMs` at which this meeting's notification for
     * [offsetMin] (minutes relative to the start, may be negative) is due.
     * Works across midnight (a 12:10 AM meeting's "30 min before" belongs to the previous evening).
     */
    fun nextNotification(nowMs: Long, dayOfWeek: Int, minutes: Int, offsetMin: Int, minLeadMs: Long = 0L): Long {
        var best = Long.MAX_VALUE
        for (d in -1..8) {
            val start = Calendar.getInstance().apply {
                timeInMillis = nowMs
                add(Calendar.DAY_OF_YEAR, d)
                set(Calendar.HOUR_OF_DAY, minutes / 60)
                set(Calendar.MINUTE, minutes % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (start.get(Calendar.DAY_OF_WEEK) != dayOfWeek) continue
            val at = start.timeInMillis + offsetMin * ReminderLogic.MINUTE_MS
            if (at > nowMs + minLeadMs && at < best) best = at
        }
        return best
    }

    /** Start instant (ms) of the meeting that belongs to a notification due at [notificationMs]. */
    fun startFor(notificationMs: Long, phase: Int): Long = notificationMs - offsetMinutes(phase) * ReminderLogic.MINUTE_MS

    /** True when [startMs] still is this meeting's day and time (the user may have changed it since). */
    fun matchesStart(startMs: Long, dayOfWeek: Int, minutes: Int): Boolean {
        val c = Calendar.getInstance().apply { timeInMillis = startMs }
        return c.get(Calendar.DAY_OF_WEEK) == dayOfWeek &&
            c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE) == minutes
    }

    /** Should a notification of [phase] for a meeting starting at [startMs] still be shown at [nowMs]? */
    fun isDeliverable(phase: Int, nowMs: Long, startMs: Long): Boolean =
        if (phase == PHASE_BEFORE) nowMs < startMs else nowMs <= startMs + AFTER_STALE_MS

    /** Meetings that happen on the calendar day of [nowMs], earliest first. */
    fun meetingsToday(meetings: List<Meeting>, nowMs: Long = System.currentTimeMillis()): List<Meeting> {
        val dow = Calendar.getInstance().apply { timeInMillis = nowMs }.get(Calendar.DAY_OF_WEEK)
        return meetings.filter { it.dayOfWeek == dow }.sortedBy { it.minutes }
    }
}
