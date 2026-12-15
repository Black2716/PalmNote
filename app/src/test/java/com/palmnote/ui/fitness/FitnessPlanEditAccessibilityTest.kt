package com.palmnote.ui.fitness

import android.app.Application
import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.palmnote.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "en")
class FitnessPlanEditAccessibilityTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun emptyPlanNameShowsInlineRequiredErrorAndClearsWhenValid() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = mutableStateOf("")
        compose.setContent {
            MaterialTheme {
                PlanMetaFields(
                    name = name.value,
                    subtitle = "",
                    onNameChange = { name.value = it },
                    showNameError = name.value.isBlank(),
                    onSubtitleChange = {}
                )
            }
        }

        val requiredMessage = context.getString(R.string.fitness_plan_name_required)
        compose.onNodeWithText(requiredMessage).assertIsDisplayed()

        compose.runOnIdle { name.value = "Push day" }
        val remainingErrors = compose.onAllNodesWithText(requiredMessage).fetchSemanticsNodes()
        assertTrue("The required-name error should clear when the name is valid", remainingErrors.isEmpty())
    }

    @Test
    fun stepperButtonsDescribeActionFieldStepAndCurrentValue() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var changedValue = 3
        compose.setContent {
            MaterialTheme {
                Stepper(
                    label = context.getString(R.string.fitness_plan_sets),
                    value = 3,
                    step = 1,
                    onChange = { changedValue = it }
                )
            }
        }

        val decreaseDescription = context.getString(
            R.string.fitness_plan_stepper_decrease,
            context.getString(R.string.fitness_plan_sets),
            1,
            3
        )
        val increaseDescription = context.getString(
            R.string.fitness_plan_stepper_increase,
            context.getString(R.string.fitness_plan_sets),
            1,
            3
        )

        compose.onNodeWithContentDescription(decreaseDescription).assertIsDisplayed().performClick()
        assertEquals(2, changedValue)
        compose.onNodeWithContentDescription(increaseDescription).assertIsDisplayed().performClick()
        assertEquals(4, changedValue)
    }
}
