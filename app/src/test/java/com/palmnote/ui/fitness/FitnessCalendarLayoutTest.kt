package com.palmnote.ui.fitness

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "en")
class FitnessCalendarLayoutTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun selectingAnotherWeekInMonthKeepsDateCellsAndTodayButtonInPlace() {
        val today = LocalDate.of(2026, 12, 8)
        val dates = (0L..13L).map { today.minusDays(1).plusDays(it) }
        compose.setContent {
            var selectedDay by remember { mutableStateOf(today) }
            MaterialTheme {
                WeekStrip(
                    days = dates.map { date ->
                        FitnessDayCell(date, date.toEpochDay(), false, date == today, date == selectedDay, "W")
                    },
                    monthLabel = "December",
                    isTodaySelected = selectedDay == today,
                    calMode = CalMode.MONTH,
                    onPrevPeriod = {},
                    onNextPeriod = {},
                    onToggleMode = {},
                    onSelect = { selectedDay = it },
                    onBackToToday = { selectedDay = today }
                )
            }
        }

        val unselectedDay = compose.onNodeWithText("9")
        val backToToday = compose.onNodeWithContentDescription("Back to today")
        backToToday.assertIsNotEnabled()
        val originalDateBounds = unselectedDay.fetchSemanticsNode().boundsInRoot
        val originalButtonBounds = backToToday.fetchSemanticsNode().boundsInRoot

        compose.onNodeWithText("15").performClick()
        backToToday.assertIsEnabled()
        assertEquals(originalDateBounds, unselectedDay.fetchSemanticsNode().boundsInRoot)
        assertEquals(originalButtonBounds, backToToday.fetchSemanticsNode().boundsInRoot)

        backToToday.performClick()
        backToToday.assertIsNotEnabled()
        assertEquals(originalDateBounds, unselectedDay.fetchSemanticsNode().boundsInRoot)
    }
}
