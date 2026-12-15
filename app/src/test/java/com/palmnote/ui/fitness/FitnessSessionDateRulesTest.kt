package com.palmnote.ui.fitness

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class FitnessSessionDateRulesTest {
    @Test
    fun startingFromFuturePlanUsesTodayInsteadOfRecordingInFuture() {
        val today = LocalDate.of(2026, 12, 9)
        val selectedFuturePlanDay = today.plusDays(1)

        assertEquals(today, sessionDateForStart(selectedFuturePlanDay, today))
    }

    @Test
    fun startingFromPastSelectedDayKeepsBackfillDate() {
        val today = LocalDate.of(2026, 12, 9)
        val selectedPastDay = today.minusDays(2)

        assertEquals(selectedPastDay, sessionDateForStart(selectedPastDay, today))
    }
}
