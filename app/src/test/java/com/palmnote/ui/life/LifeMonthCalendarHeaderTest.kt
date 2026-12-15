package com.palmnote.ui.life

import android.app.Application
import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.palmnote.app.R
import org.junit.Rule
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "zh")
class LifeMonthCalendarHeaderTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun selectedDateTitleIsShownWithoutASecondYearMonthDateLabel() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val selectedDateTitle = context.getString(R.string.life_home_board_selected, 12, 3)
        val duplicateMonthLabel = context.getString(R.string.life_weekly_calendar_month_header, 2026, 12)

        compose.setContent {
            MaterialTheme {
                LifeMonthCalendar(
                    title = selectedDateTitle,
                    selectedDate = LocalDate.of(2026, 12, 3),
                    weekMode = false,
                    onWeekModeChange = {},
                    dayMap = emptyMap(),
                    onSelectDate = {}
                )
            }
        }

        compose.onNodeWithText(selectedDateTitle).assertIsDisplayed()
        assertTrue(compose.onAllNodesWithText(duplicateMonthLabel).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun browsingAcrossYearShowsVisibleMonthWithoutChangingSelectedDate() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val selectedDateTitle = context.getString(R.string.life_home_board_selected, 12, 3)
        val browsedMonthLabel = context.getString(R.string.life_weekly_calendar_month_header, 2027, 1)
        var selectionChanged = false

        compose.setContent {
            MaterialTheme {
                LifeMonthCalendar(
                    title = selectedDateTitle,
                    selectedDate = LocalDate.of(2026, 12, 3),
                    weekMode = false,
                    onWeekModeChange = {},
                    dayMap = emptyMap(),
                    onSelectDate = { selectionChanged = true },
                    modifier = Modifier.width(360.dp).testTag("calendar")
                )
            }
        }

        compose.onNodeWithTag("calendar").performTouchInput { swipeLeft() }
        compose.waitForIdle()

        compose.onNodeWithText(browsedMonthLabel).assertIsDisplayed()
        compose.onNodeWithText(selectedDateTitle).assertIsDisplayed()
        assertTrue("Browsing should not change the selected board date", !selectionChanged)
    }
}
