package com.palmnote.ui.fitness

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "en")
class FitnessTrainTopBarTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun sharedHeaderKeepsFitnessTitleAndBothActionsReachable() {
        val libraryClicks = mutableIntStateOf(0)
        val mineClicks = mutableIntStateOf(0)
        compose.setContent {
            MaterialTheme {
                TrainTopBar(
                    onOpenLibrary = { libraryClicks.intValue++ },
                    onOpenMine = { mineClicks.intValue++ }
                )
            }
        }

        compose.onNodeWithText("Fitness").assertIsDisplayed()
        val library = compose.onNodeWithContentDescription("Exercises")
        val mine = compose.onNodeWithContentDescription("Mine")
        library.assertIsDisplayed().performClick()
        mine.assertIsDisplayed().performClick()

        assertEquals(1, libraryClicks.intValue)
        assertEquals(1, mineClicks.intValue)
    }
}
