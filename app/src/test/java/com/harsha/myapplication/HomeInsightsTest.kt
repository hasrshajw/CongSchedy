package com.harsha.myapplication

import com.harsha.myapplication.ui.home.serviceStreakDays
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeInsightsTest {
    private val day = 24L * 60 * 60 * 1000
    private val now = 1_800_000_000_000L

    @Test fun noEntriesMeansNoStreak() = assertEquals(0, serviceStreakDays(emptyList(), now))

    @Test fun todayAndYesterdayCountAsTwo() =
        assertEquals(2, serviceStreakDays(listOf(now, now - day), now))

    @Test fun streakSurvivesUntilEndOfToday() =
        assertEquals(2, serviceStreakDays(listOf(now - day, now - 2 * day), now))

    @Test fun gapBreaksStreak() =
        assertEquals(1, serviceStreakDays(listOf(now, now - 3 * day), now))

    @Test fun oldEntriesOnlyMeansNoStreak() =
        assertEquals(0, serviceStreakDays(listOf(now - 5 * day), now))
}
