package com.palmnote.ui.fitness

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableIntStateOf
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
}
