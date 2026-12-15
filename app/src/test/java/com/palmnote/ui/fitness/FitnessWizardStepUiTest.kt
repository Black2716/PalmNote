package com.palmnote.ui.fitness

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.palmnote.app.R
import com.palmnote.domain.util.FitnessWizard
import io.mockk.mockk
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "zh")
class FitnessWizardStepUiTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun durationStepKeepsPlanDurationAndDoesNotRepeatProfileQuestions() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = mockk<FitnessWizardViewModel>(relaxed = true)
        val ui = WizardUiState(step = 3)

        compose.setContent {
            MaterialTheme {
                WizardStepContent(step = 3, ui = ui, viewModel = viewModel)
            }
        }

        compose.onNodeWithText(context.getString(R.string.fitness_wizard_duration)).assertExists()
        compose.onNodeWithText(context.getString(R.string.fitness_wizard_dur_short)).assertExists()
        compose.onNodeWithText(context.getString(R.string.fitness_wizard_dur_std)).assertExists()
        compose.onNodeWithText(context.getString(R.string.fitness_wizard_dur_long)).assertExists()

        listOf(
            R.string.fitness_wizard_exp_beginner,
            R.string.fitness_wizard_gender,
            R.string.fitness_wizard_male,
            R.string.fitness_wizard_female,
            R.string.fitness_wizard_q_pushup
        ).forEach { repeatedProfileQuestion ->
            compose.onNodeWithText(context.getString(repeatedProfileQuestion)).assertDoesNotExist()
        }

        compose.onNodeWithText(context.getString(R.string.fitness_wizard_dur_short)).performClick()
        io.mockk.verify { viewModel.setDuration(FitnessWizard.Duration.SHORT) }
    }

    @Test
    fun previewProgressHeaderShowsFifthOfFiveSteps() {
        val ui = WizardUiState(step = WizardUiState.LAST_STEP)

        compose.setContent {
            MaterialTheme { WizardProgressHeader(ui = ui) }
        }

        compose.onNodeWithText("5 / 5").assertExists()
    }
}
