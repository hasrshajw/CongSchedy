package com.harsha.myapplication

import com.harsha.myapplication.data.PersonRecord
import com.harsha.myapplication.data.dateFormat
import com.harsha.myapplication.ui.home.HomeSheetEmpty
import com.harsha.myapplication.ui.home.homeSheetEmpty
import com.harsha.myapplication.ui.home.spotlight
import com.harsha.myapplication.ui.home.spotlightTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/**
 * Which empty state the Home bottom sheet shows. homeSheetEmpty() is only called when nothing is
 * overdue / due today / due in the next 2 days, so these cover the first-run vs "All caught up" split
 * and which future visit is surfaced under "All caught up".
 */
class HomeSheetEmptyTest {

    /** A person whose next visit is [daysFromNow] days from today (negative = overdue, null = no date). */
    private fun person(id: String, daysFromNow: Int?, type: String = "rv", time: String? = null) = PersonRecord(
        id = id,
        name = id,
        type = type,
        nextVisitDate = daysFromNow?.let {
            // Calendar arithmetic (not +N*24h) so a DST change cannot shift the day.
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, it) }
            dateFormat().format(cal.time)
        } ?: "",
        nextVisitTime = time,
    )

    @Test fun noPeopleIsFirstRun() {
        assertEquals(HomeSheetEmpty.NoPeople, homeSheetEmpty(emptyList()))
    }

    @Test fun peopleWithNothingLaterIsAllClearWithoutUpNext() {
        val state = homeSheetEmpty(listOf(person("a", null), person("b", 1)))
        assertEquals(HomeSheetEmpty.AllClear(upNext = null), state)
    }

    @Test fun inactivePeopleAreNeverUpNext() {
        val state = homeSheetEmpty(listOf(person("old", 10, type = "inactive")))
        assertTrue(state is HomeSheetEmpty.AllClear)
        assertNull((state as HomeSheetEmpty.AllClear).upNext)
    }

    @Test fun upNextIsTheSoonestFutureVisit() {
        val state = homeSheetEmpty(listOf(person("later", 9), person("sooner", 5), person("latest", 30)))
        assertEquals("sooner", (state as HomeSheetEmpty.AllClear).upNext?.id)
    }

    @Test fun upNextStartsAtThreeDaysBecauseTwoIsInUpcoming() {
        val three = homeSheetEmpty(listOf(person("three", 3)))
        val two = homeSheetEmpty(listOf(person("two", 2)))
        assertEquals("three", (three as HomeSheetEmpty.AllClear).upNext?.id)
        assertNull((two as HomeSheetEmpty.AllClear).upNext)
    }

    @Test fun overdueVisitsAreNotUpNext() {
        val state = homeSheetEmpty(listOf(person("late", -4), person("future", 6)))
        assertEquals("future", (state as HomeSheetEmpty.AllClear).upNext?.id)
    }

    @Test fun sameDayTiesGoToTheEarlierTime() {
        val state = homeSheetEmpty(
            listOf(person("pm", 4, time = "6:00 PM"), person("am", 4, time = "9:00 AM")),
        )
        assertEquals("am", (state as HomeSheetEmpty.AllClear).upNext?.id)
    }

    @Test fun spotlightFollowsTheState() {
        val p = person("x", 7)
        assertNull(HomeSheetEmpty.NoPeople.spotlight)
        assertNull(HomeSheetEmpty.AllClear(null).spotlight)
        assertEquals(p, HomeSheetEmpty.AllClear(p).spotlight)
        assertEquals("Up next", HomeSheetEmpty.AllClear(p).spotlightTitle)
    }
}
