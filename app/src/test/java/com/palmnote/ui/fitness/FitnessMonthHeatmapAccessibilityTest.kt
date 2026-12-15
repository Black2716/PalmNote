package com.palmnote.ui.fitness

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.palmnote.domain.repository.FitnessStatsRange
import com.palmnote.domain.repository.StatsRange
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "en")
class FitnessMonthHeatmapAccessibilityTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun adjacentMonthCellsHaveNonOverlappingMinimumTouchTargets() {
        val firstDate = LocalDate.of(2026, 12, 8)
        val cells = (0L..6L).map { offset ->
            val date = firstDate.plusDays(offset)
            StatsDayCell(
                epochDay = date.toEpochDay(),
                dayOfMonth = date.dayOfMonth,
                level = 0,
                minutes = 0
            )
        }

        compose.setContent {
            MaterialTheme {
                // 7 * 48dp + 6 * 5dp = 366dp; the month grid may scroll, but targets stay disjoint.
                Box(Modifier.width(370.dp).height(800.dp)) {
                    FitnessStatsScreen(
                        onBack = {},
                        viewModel = statsViewModel(
                            StatsUiState(
                                range = StatsRange.MONTH,
                                stats = monthStats(),
                                monthGrid = cells,
                                periodLabel = "December 2026",
                                ready = true
                            )
                        )
                    )
                }
            }
        }

        val first = compose.onNodeWithContentDescription(
            "Tuesday, December 8, 2026, 0 minutes"
        )
        val second = compose.onNodeWithContentDescription(
            "Wednesday, December 9, 2026, 0 minutes"
        )
        val firstBounds = first.fetchSemanticsNode().boundsInRoot
        val secondBounds = second.fetchSemanticsNode().boundsInRoot
        val minimum = with(compose.density) { 48.dp.toPx() }

        assertEquals(Role.Button, first.fetchSemanticsNode().config[SemanticsProperties.Role])
        assertTrue("month cell target should be at least 48dp wide", firstBounds.width >= minimum)
        assertTrue("month cell target should be at least 48dp tall", firstBounds.height >= minimum)
        assertTrue("adjacent month targets must not overlap", firstBounds.right <= secondBounds.left)

        // The public screen exposes the same click/semantic path used by the user.
        second.performClick()
    }

    private fun statsViewModel(state: StatsUiState): FitnessStatsViewModel {
        val viewModel = mockk<FitnessStatsViewModel>(relaxed = true)
        every { viewModel.state } returns MutableStateFlow(state)
        return viewModel
    }

    private fun monthStats() = FitnessStatsRange(
        range = StatsRange.MONTH,
        totalMinutes = 1,
        totalVolumeKg = 0f,
        trainedDays = 1,
        sessionCount = 1,
        dailyMinutes = emptyMap(),
        fromDay = LocalDate.of(2026, 12, 1).toEpochDay(),
        toDay = LocalDate.of(2026, 12, 31).toEpochDay()
    )
}
