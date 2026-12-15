package com.palmnote.ui.fitness

import android.app.Application
import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.palmnote.app.R
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "en")
class FitnessTrainFutureDateConfirmationTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun onlyDatesAfterTodayRequireConfirmation() {
        val today = LocalDate.of(2026, 12, 10)

        assertTrue(requiresFutureSessionStartConfirmation(today.plusDays(1), today))
        assertFalse(requiresFutureSessionStartConfirmation(today, today))
        assertFalse(requiresFutureSessionStartConfirmation(today.minusDays(1), today))
    }

    @Test
    fun dialogExplainsTodayDateAndRequiresExplicitConfirmation() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var confirmed = 0
        var dismissed = 0
        compose.setContent {
            MaterialTheme {
                FutureSessionDateConfirmationDialog(
                    onConfirm = { confirmed++ },
                    onDismiss = { dismissed++ }
                )
            }
        }

        compose.onNodeWithText(context.getString(R.string.fitness_future_start_message)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.fitness_future_start_confirm)).performClick()

        assertEquals(1, confirmed)
        assertEquals(0, dismissed)
    }

    @Test
    fun dialogCanBeDismissedWithoutStarting() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var confirmed = 0
        var dismissed = 0
        compose.setContent {
            MaterialTheme {
                FutureSessionDateConfirmationDialog(
                    onConfirm = { confirmed++ },
                    onDismiss = { dismissed++ }
                )
            }
        }

        compose.onNodeWithText(context.getString(R.string.cancel)).performClick()

        assertEquals(0, confirmed)
        assertEquals(1, dismissed)
    }
}
