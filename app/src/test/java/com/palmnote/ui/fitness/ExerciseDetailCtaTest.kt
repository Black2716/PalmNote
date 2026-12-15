package com.palmnote.ui.fitness

import android.app.Application
import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.palmnote.app.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "en")
class ExerciseDetailCtaTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun longTitleRemainsAvailableAsCompleteAccessibleText() {
        val title = "Dumbbell single-arm bent-over row with controlled eccentric movement"
        compose.setContent {
            MaterialTheme {
                ExerciseDetailTopBarTitle(title)
            }
        }

        compose.onNodeWithContentDescription(title).assertIsDisplayed().assertTextEquals(title)
    }

    @Test
    fun pendingOperationDisablesCtaAndFailureIsVisibleAndAnnouncedForEachMode() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cases = listOf(
            Triple(ActionMode.START, R.string.fitness_exercise_detail_start_failed, "Start workout"),
            Triple(ActionMode.APPEND, R.string.fitness_exercise_detail_append_failed, "Add to current workout"),
            Triple(ActionMode.RESUME, R.string.fitness_exercise_detail_resume_failed, "Back to current workout")
        )

        var clicks = 0
        val modeState = mutableStateOf(ActionMode.START)
        compose.setContent {
            MaterialTheme {
                ExerciseDock(
                    mode = modeState.value,
                    onStart = { clicks++ },
                    onAppend = { clicks++ },
                    onResume = { clicks++ },
                    isProcessing = true,
                    actionFailed = true
                )
            }
        }

        cases.forEach { (mode, messageRes, ctaLabel) ->
            compose.runOnIdle { modeState.value = mode }
            val failureText = context.getString(messageRes)
            compose.onNodeWithText(ctaLabel).assertIsNotEnabled()
            compose.onNodeWithText(ctaLabel).performClick()
            val failureNode = compose.onNodeWithText(failureText)
            failureNode.assertIsDisplayed()
            assertEquals(
                LiveRegionMode.Polite,
                failureNode.fetchSemanticsNode().config[SemanticsProperties.LiveRegion]
            )
            assertEquals(0, clicks)
        }
    }
}
