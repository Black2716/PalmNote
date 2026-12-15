package com.palmnote.ui.fitness

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
class FitnessSetActionTouchTargetTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun rpeAndAddSetActionsKeepAtLeast44dpTargetsAndRemainClickable() {
        val rpePicks = mutableIntStateOf(0)
        val addSetPicks = mutableIntStateOf(0)
        compose.setContent {
            MaterialTheme {
                Column {
                    SetRow(
                        set = FitnessSet(
                            sessionId = 1,
                            exerciseId = "row",
                            exerciseName = "Cable row",
                            part = "back",
                            orderIndex = 0,
                            setIndex = 1,
                            done = true
                        ),
                        timed = false,
                        editable = true,
                        onToggle = {},
                        onEdit = {},
                        onRpe = { rpePicks.intValue++ },
                        onRequestDelete = {}
                    )
                    AddSetRow(editable = true) { addSetPicks.intValue++ }
                }
            }
        }

        val easy = compose.onNodeWithText("Easy")
        val easyBounds = easy.fetchSemanticsNode().boundsInRoot
        val addSet = compose.onNodeWithText("+ Add set")
        val addSetBounds = addSet.fetchSemanticsNode().boundsInRoot
        val minimumTarget = with(compose.density) { 44.dp.toPx() }
        assertTrue("RPE chip target should be at least 44dp wide", easyBounds.width >= minimumTarget)
        assertTrue("RPE chip target should be at least 44dp tall", easyBounds.height >= minimumTarget)
        assertTrue("add-set row target should be at least 44dp tall", addSetBounds.height >= minimumTarget)

        easy.performClick()
        addSet.performClick()
        assertEquals(1, rpePicks.intValue)
        assertEquals(1, addSetPicks.intValue)
    }
    @Test
    fun rpeOptionsAreExposedAsOneSelectableGroup() {
        compose.setContent {
            MaterialTheme {
                SetRow(
                    set = FitnessSet(
                        sessionId = 1,
                        exerciseId = "row",
                        exerciseName = "Cable row",
                        part = "back",
                        orderIndex = 0,
                        setIndex = 1,
                        done = true
                    ),
                    timed = false,
                    editable = false,
                    onToggle = {},
                    onEdit = {},
                    onRpe = {},
                    onRequestDelete = {}
                )
            }
        }

        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup)).fetchSemanticsNode()
        compose.onNodeWithText("Easy").assertIsOff().assertIsNotEnabled()
        compose.onNodeWithText("Hard").assertIsOff().assertIsNotEnabled()
    }

    @Test
    fun rpeSelectionIsExposedSemanticallyWithoutChangingCompletionState() {
        compose.setContent {
            MaterialTheme {
                SetRow(
                    set = FitnessSet(
                        sessionId = 1,
                        exerciseId = "row",
                        exerciseName = "Cable row",
                        part = "back",
                        orderIndex = 0,
                        setIndex = 1,
                        done = true,
                        rpe = "easy"
                    ),
                    timed = false,
                    editable = false,
                    onToggle = {},
                    onEdit = {},
                    onRpe = {},
                    onRequestDelete = {}
                )
            }
        }

        compose.onNodeWithText("Easy").assertIsOn().assertIsNotEnabled()
        compose.onNodeWithContentDescription("Mark set as incomplete").assertIsOn()
    }

    @Test
    fun cueToggleExposesExpandedState() {
        val expanded = androidx.compose.runtime.mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                SetHeadRow(timed = false, cueExpanded = expanded.value) {
                    expanded.value = !expanded.value
                }
            }
        }

        val cueToggle = compose.onNodeWithContentDescription("Form cues")
        cueToggle.assertIsOff()
        cueToggle.performClick()
        compose.onNodeWithContentDescription("Form cues").assertIsOn()
    }

    @Test
    fun completedSetToggleExposesStateAndLocalizedActionLabel() {
        val toggles = mutableIntStateOf(0)
        compose.setContent {
            MaterialTheme {
                SetRow(
                    set = FitnessSet(
                        sessionId = 1,
                        exerciseId = "row",
                        exerciseName = "Cable row",
                        part = "back",
                        orderIndex = 0,
                        setIndex = 1,
                        done = true
                    ),
                    timed = false,
                    editable = true,
                    onToggle = { toggles.intValue++ },
                    onEdit = {},
                    onRpe = {},
                    onRequestDelete = {}
                )
            }
        }

        val toggle = compose.onNodeWithContentDescription("Mark set as incomplete")
        toggle.assertIsOn()
        toggle.performClick()
        assertEquals("completed set should remain operable", 1, toggles.intValue)
    }

    @Test
    fun historicalSetToggleIsDisabled() {
        compose.setContent {
            MaterialTheme {
                SetRow(
                    set = FitnessSet(
                        sessionId = 1,
                        exerciseId = "row",
                        exerciseName = "Cable row",
                        part = "back",
                        orderIndex = 0,
                        setIndex = 1,
                        done = false
                    ),
                    timed = false,
                    editable = false,
                    onToggle = {},
                    onEdit = {},
                    onRpe = {},
                    onRequestDelete = {}
                )
            }
        }

        compose.onNodeWithContentDescription("Mark set as complete").assertIsNotEnabled()
    }
}
