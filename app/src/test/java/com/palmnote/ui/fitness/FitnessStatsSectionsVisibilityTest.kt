package com.palmnote.ui.fitness

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.palmnote.domain.repository.FitnessStatsRange
import com.palmnote.domain.repository.StatsBucket
import com.palmnote.domain.repository.StatsRange
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "en")
class FitnessStatsSectionsVisibilityTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun allZeroBucketsHideTheWholeChartCard() {
        compose.setContent {
            MaterialTheme {
                FitnessStatsScreen(
                    onBack = {},
                    viewModel = statsViewModel(StatsUiState(stats = statsWithMinutes(0)))
                )
            }
        }

        compose.onAllNodesWithText("Minutes per day").assertCountEquals(0)
        compose.onNodeWithText("No workouts in this period").assertIsDisplayed()
    }

    @Test
    fun nonZeroBucketsKeepTheChartCardVisible() {
        compose.setContent {
            MaterialTheme {
                FitnessStatsScreen(
                    onBack = {},
                    viewModel = statsViewModel(StatsUiState(stats = statsWithMinutes(30)))
                )
            }
        }

        compose.onNodeWithText("Minutes per day").assertIsDisplayed()
    }

    private fun statsViewModel(state: StatsUiState): FitnessStatsViewModel {
        val viewModel = mockk<FitnessStatsViewModel>(relaxed = true)
        every { viewModel.state } returns MutableStateFlow(state)
        return viewModel
    }

    private fun statsWithMinutes(minutes: Int) = FitnessStatsRange(
        range = StatsRange.WEEK,
        totalMinutes = minutes,
        totalVolumeKg = 0f,
        trainedDays = if (minutes > 0) 1 else 0,
        sessionCount = if (minutes > 0) 1 else 0,
        dailyMinutes = emptyMap(),
        fromDay = LocalDate.of(2026, 12, 7).toEpochDay(),
        toDay = LocalDate.of(2026, 12, 13).toEpochDay(),
        buckets = (1..7).map { index ->
            StatsBucket(key = index.toString(), label = index.toString(), minutes = minutes)
        }
    )
}
