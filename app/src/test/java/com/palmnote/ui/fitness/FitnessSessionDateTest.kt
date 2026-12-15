package com.palmnote.ui.fitness

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class FitnessSessionDateTest {
    private val today = LocalDate.of(2026, 12, 9)

    @Test
    fun startingFromFutureScheduledDayUsesTodayAsSessionDate() {
        assertEquals(today, sessionDateForStart(today.plusDays(1), today))
    }

    @Test
    fun startingFromTodayKeepsTodayAsSessionDate() {
        assertEquals(today, sessionDateForStart(today, today))
    }

    @Test
    fun historicalDateRemainsAvailableForBackfilledWorkout() {
        assertEquals(today.minusDays(1), sessionDateForStart(today.minusDays(1), today))
    }

    @Test
    fun selectionFollowsTodayAcrossMidnight() {
        assertEquals(
            today,
            selectedDayAfterDateChange(today.minusDays(1), today.minusDays(1), today)
        )
    }

    @Test
    fun historicalSelectionDoesNotMoveAcrossMidnight() {
        assertEquals(
            today.minusDays(2),
            selectedDayAfterDateChange(today.minusDays(2), today.minusDays(1), today)
        )
    }
}
