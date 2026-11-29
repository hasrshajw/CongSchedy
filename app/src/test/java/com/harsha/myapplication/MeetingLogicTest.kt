package com.harsha.myapplication

import com.harsha.myapplication.data.Meeting
import com.harsha.myapplication.data.MeetingSlot
import com.harsha.myapplication.notifications.MeetingLogic
import com.harsha.myapplication.notifications.ReminderLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class MeetingLogicTest {
    private val min = ReminderLogic.MINUTE_MS

    /** Nov 25 2026 is a Wednesday. */
    private fun at(day: Int, hour: Int, minute: Int): Long = Calendar.getInstance().apply {
        set(2026, Calendar.NOVEMBER, day, hour, minute, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private val sixPm = 18 * 60

    @Test fun beforeAndAfterForSixOClockMeeting() {
        val now = at(25, 10, 0)
        assertEquals(at(25, 17, 30), MeetingLogic.nextNotification(now, Calendar.WEDNESDAY, sixPm, MeetingLogic.offsetMinutes(MeetingLogic.PHASE_BEFORE)))
        assertEquals(at(25, 18, 5), MeetingLogic.nextNotification(now, Calendar.WEDNESDAY, sixPm, MeetingLogic.offsetMinutes(MeetingLogic.PHASE_AFTER)))
    }

    @Test fun passedNotificationsMoveToNextWeek() {
        val now = at(25, 18, 10)   // after the 6:05 nudge
        assertEquals(
            at(25, 18, 5) + 7 * 24 * 60 * min,
            MeetingLogic.nextNotification(now, Calendar.WEDNESDAY, sixPm, MeetingLogic.AFTER_MINUTES),
        )
    }

    @Test fun beforeReminderInThePastTodayStillSchedulesNextWeek() {
        val now = at(25, 17, 45)   // 5:30 already passed, meeting not started
        assertEquals(
            at(25, 17, 30) + 7 * 24 * 60 * min,
            MeetingLogic.nextNotification(now, Calendar.WEDNESDAY, sixPm, -MeetingLogic.BEFORE_MINUTES),
        )
    }

    @Test fun minLeadSkipsAnAlarmThatIsDueRightNow() {
        val now = at(25, 17, 30)
        assertEquals(
            at(25, 17, 30) + 7 * 24 * 60 * min,
            MeetingLogic.nextNotification(now, Calendar.WEDNESDAY, sixPm, -30, minLeadMs = 30_000L),
        )
    }

    @Test fun reminderBeforeAMidnightMeetingLandsOnThePreviousEvening() {
        // Thursday 12:10 AM meeting -> 30 min before is Wednesday 11:40 PM
        val now = at(25, 10, 0)
        assertEquals(at(25, 23, 40), MeetingLogic.nextNotification(now, Calendar.THURSDAY, 10, -30))
    }

    @Test fun startIsRecoveredFromTheNotificationTime() {
        val start = at(25, 18, 0)
        assertEquals(start, MeetingLogic.startFor(start - 30 * min, MeetingLogic.PHASE_BEFORE))
        assertEquals(start, MeetingLogic.startFor(start + 5 * min, MeetingLogic.PHASE_AFTER))
    }

    @Test fun matchesStartDetectsAChangedMeeting() {
        val start = at(25, 18, 0)
        assertTrue(MeetingLogic.matchesStart(start, Calendar.WEDNESDAY, sixPm))
        assertFalse(MeetingLogic.matchesStart(start, Calendar.THURSDAY, sixPm))
        assertFalse(MeetingLogic.matchesStart(start, Calendar.WEDNESDAY, sixPm + 30))
    }

    @Test fun deliverableWindows() {
        val start = at(25, 18, 0)
        assertTrue(MeetingLogic.isDeliverable(MeetingLogic.PHASE_BEFORE, start - 10 * min, start))
        assertFalse(MeetingLogic.isDeliverable(MeetingLogic.PHASE_BEFORE, start + 1, start))
        assertTrue(MeetingLogic.isDeliverable(MeetingLogic.PHASE_AFTER, start + 5 * min, start))
        assertFalse(MeetingLogic.isDeliverable(MeetingLogic.PHASE_AFTER, start + 4 * ReminderLogic.HOUR_MS, start))
    }

    @Test fun meetingsTodayOnlyReturnsTodaysMeetings() {
        val meetings = listOf(
            Meeting(MeetingSlot.Midweek, Calendar.WEDNESDAY, sixPm),
            Meeting(MeetingSlot.Sunday, Calendar.SUNDAY, 10 * 60),
        )
        assertEquals(listOf(MeetingSlot.Midweek), MeetingLogic.meetingsToday(meetings, at(25, 9, 0)).map { it.slot })
        assertEquals(listOf(MeetingSlot.Sunday), MeetingLogic.meetingsToday(meetings, at(29, 9, 0)).map { it.slot })
        assertTrue(MeetingLogic.meetingsToday(meetings, at(27, 9, 0)).isEmpty())
    }
}
