package com.palmnote.ui.fitness

import com.palmnote.domain.repository.StatsRange
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertTrue
import org.junit.Test

class FitnessStatsPeriodLabelTest {
    @Test
    fun crossYearWeekLabelIncludesYearForBothEndpoints() {
        val label = formatStatsPeriodLabel(
            range = StatsRange.WEEK,
            from = LocalDate.of(2026, 12, 28),
            to = LocalDate.of(2027, 1, 3),
            locale = Locale.US
        )

        assertTrue("cross-year range should include the start year", label.contains("2026"))
        assertTrue("cross-year range should include the end year", label.contains("2027"))
    }

    @Test
    fun periodFormatterUsesLocalizedMediumDatesForEnglish() {
        val label = formatStatsPeriodLabel(
            range = StatsRange.WEEK,
            from = LocalDate.of(2026, 12, 28),
            to = LocalDate.of(2027, 1, 3),
            locale = Locale.US
        )

        assertTrue(label.contains("Dec 28, 2026"))
        assertTrue(label.contains("Jan 3, 2027"))
    }
}
