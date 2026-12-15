package com.palmnote.ui.fitness

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.palmnote.data.db.entity.FitnessSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "en")
class FitnessSetIndexAccessibilityTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun setIndexHasLargeTapTargetAndStillRequiresDeleteConfirmation() {
        val deleteRequests = mutableIntStateOf(0)
        compose.setContent {
            MaterialTheme {
                SetRow(
                    set = FitnessSet(
                        sessionId = 1,
                        exerciseId = "row",
                        exerciseName = "Cable row",
                        part = "back",
                        orderIndex = 0,
                        setIndex = 1
                    ),
                    timed = false,
                    editable = true,
                    onToggle = {},
                    onEdit = {},
                    onRpe = {},
                    onRequestDelete = { deleteRequests.intValue++ }
                )
            }
        }

        val setIndex = compose.onNodeWithText("1")
        val bounds = setIndex.fetchSemanticsNode().boundsInRoot
        val minimumTouch = with(compose.density) { 44.dp.toPx() }
        assertTrue("set index should have a 44dp tap target", bounds.width >= minimumTouch)
        assertTrue("set index should have a 44dp tap target", bounds.height >= minimumTouch)

        val labeledDeleteAction = compose.onAllNodesWithContentDescription(
            "Set 1, tap or long press to open delete confirmation"
        )
        labeledDeleteAction.assertCountEquals(1)
        labeledDeleteAction[0].assertHasClickAction()
        labeledDeleteAction[0].performClick()
        assertEquals("tap should ask for confirmation first", 0, deleteRequests.intValue)
        compose.onNodeWithText("Delete").performClick()
        assertEquals(1, deleteRequests.intValue)
    }

    @Test
    fun setIndexLongPressExposesDeleteConfirmationAction() {
        compose.setContent {
            MaterialTheme {
                SetRow(
                    set = FitnessSet(
                        sessionId = 1,
                        exerciseId = "row",
                        exerciseName = "Cable row",
                        part = "back",
                        orderIndex = 0,
                        setIndex = 2
                    ),
                    timed = false,
                    editable = true,
                    onToggle = {},
                    onEdit = {},
                    onRpe = {},
                    onRequestDelete = {}
                )
            }
        }

        compose.onAllNodesWithContentDescription(
            "Set 2, tap or long press to open delete confirmation"
        )[0].performTouchInput { longClick() }
        compose.onAllNodesWithText("Delete set 2").assertCountEquals(1)
    }

    @Test
    fun onlySetDoesNotExposeDeleteAction() {
        compose.setContent {
            MaterialTheme {
                SetRow(
                    set = FitnessSet(
                        sessionId = 1,
                        exerciseId = "row",
                        exerciseName = "Cable row",
                        part = "back",
                        orderIndex = 0,
                        setIndex = 1
                    ),
                    timed = false,
                    editable = true,
                    canDelete = false,
                    onToggle = {},
                    onEdit = {},
                    onRpe = {},
                    onRequestDelete = {}
                )
            }
        }

        compose.onNodeWithText("1").assertIsNotEnabled()
        assertTrue(compose.onAllNodesWithText("Delete set 1").fetchSemanticsNodes().isEmpty())
    }
}
