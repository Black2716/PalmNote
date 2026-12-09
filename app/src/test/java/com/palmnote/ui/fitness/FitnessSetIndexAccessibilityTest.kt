package com.palmnote.ui.fitness

import android.app.Application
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

        setIndex.performClick()
        assertEquals("tap should ask for confirmation first", 0, deleteRequests.intValue)
        compose.onNodeWithText("Delete").performClick()
        assertEquals(1, deleteRequests.intValue)
    }
}
