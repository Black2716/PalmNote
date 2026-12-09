package com.palmnote.ui.fitness

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.palmnote.app.R
import com.palmnote.domain.model.FitnessPart
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "en")
class FitnessExerciseHeaderTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun longExerciseTitleKeepsMetadataAndMenuOnSeparateVisibleRow() {
        val title = "Cable Row With Extra Long Localized Exercise Name 背部训练动作"
        val openCount = mutableIntStateOf(0)
        compose.setContent {
            MaterialTheme {
                Box(Modifier.width(280.dp)) {
                    ExerciseBlockHeader(
                        block = ExerciseBlock(
                            exerciseId = "cable_row",
                            name = title,
                            part = FitnessPart.BACK,
                            orderIndex = 0,
                            timed = false,
                            sets = emptyList()
                        ),
                        expanded = false,
                        onOpenMenu = { openCount.intValue++ }
                    )
                }
            }
        }

        val titleBounds = compose.onNodeWithText(title).fetchSemanticsNode().boundsInRoot
        val metadataBounds = compose.onNodeWithText("0/0").fetchSemanticsNode().boundsInRoot
        assertTrue("metadata row should be below title", metadataBounds.top >= titleBounds.bottom)
        compose.onNodeWithContentDescription(
            "Exercise options"
        ).also { node ->
            assertTrue("menu hit target should be at least 48dp",
                node.fetchSemanticsNode().boundsInRoot.height >= with(compose.density) { 48.dp.toPx() })
        }.performClick()
        assertTrue("menu action remains reachable", openCount.intValue == 1)
    }
}
