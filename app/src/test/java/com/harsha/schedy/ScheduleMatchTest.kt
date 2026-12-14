package com.harsha.schedy

import com.harsha.schedy.data.DateMatch
import com.harsha.schedy.data.ScheduleKind
import com.harsha.schedy.data.ScheduleSync
import com.harsha.schedy.data.SyncedItem
import com.harsha.schedy.data.SyncedSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ScheduleMatchTest {
    private fun sync(match: DateMatch) = ScheduleSync(ScheduleKind("t", "c", "i", "m", "p", match))
    private fun list(vararg dates: String) =
        listOf(SyncedSchedule("s", "S", dates.map { SyncedItem(it, it, "{}") }))

    @Test fun sameWeekPrefersExactDate() {
        val s = sync(DateMatch.SAME_WEEK)
        val l = list("2026-12-10", "2026-12-13")
        assertEquals("2026-12-13", s.findIn(l, LocalDate.of(2026, 12, 13))?.id)
    }

    @Test fun sameWeekFindsAnyDayOfThatWeek() {
        val s = sync(DateMatch.SAME_WEEK)
        assertEquals("2026-12-10", s.findIn(list("2026-12-10"), LocalDate.of(2026, 12, 13))?.id)   // Thu vs Sun, same Mon-Sun week
        assertNull(s.findIn(list("2026-12-10"), LocalDate.of(2026, 12, 14)))                       // next Monday = next week
    }

    @Test fun exactNeverMatchesAnotherDay() {
        val s = sync(DateMatch.EXACT)
        assertNull(s.findIn(list("2026-12-10"), LocalDate.of(2026, 12, 11)))
        assertEquals("2026-12-10", s.findIn(list("2026-12-10"), LocalDate.of(2026, 12, 10))?.id)
    }

    @Test fun nothingDownloadedMeansNull() {
        assertNull(sync(DateMatch.SAME_WEEK).findIn(emptyList(), LocalDate.of(2026, 12, 10)))
    }
}
