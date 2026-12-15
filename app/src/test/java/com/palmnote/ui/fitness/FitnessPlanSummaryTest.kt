package com.palmnote.ui.fitness

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.palmnote.data.db.entity.FitnessTemplate
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "en")
class FitnessPlanSummaryTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun customisedPlanCardReportsCurrentGeneratedPlanCount() {
        compose.setContent {
            MaterialTheme {
                FitnessPlansScreen(
                    onBack = {},
                    onEditPlan = {},
                    onNewPlan = {},
                    onOpenWizard = {},
                    viewModel = plansViewModel()
                )
            }
        }

        compose.onNodeWithText("Customise again").assertIsDisplayed()
        compose.onNodeWithText("My plans · 2").assertIsDisplayed()
    }

    private fun plansViewModel(): FitnessViewModel {
        val viewModel = mockk<FitnessViewModel>(relaxed = true)
        every { viewModel.state } returns MutableStateFlow(
            FitnessUiState(
                ready = true,
                templates = listOf(template(1), template(2), template(99, generated = false))
            )
        )
        return viewModel
    }

    private fun template(id: Long, generated: Boolean = true) = FitnessTemplateView(
        template = FitnessTemplate(
            id = id,
            name = "Generated $id",
            generated = generated,
            itemsJson = "[]"
        ),
        itemCount = 0,
        summary = "",
        estMinutes = 0,
        items = emptyList()
    )
}
