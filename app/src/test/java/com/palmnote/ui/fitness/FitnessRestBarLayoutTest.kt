package com.palmnote.ui.fitness

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "en")
class FitnessRestBarLayoutTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun compactLayoutKeepsTimerAndAllRestActionsReachable() {
        val subCount = mutableIntStateOf(0)
        val addCount = mutableIntStateOf(0)
        val skipCount = mutableIntStateOf(0)
        compose.setContent {
            MaterialTheme {
                Box(Modifier.width(320.dp)) {
                    RestBar(
                        rest = RestUiState(
                            active = true,
                            remainingSec = 185,
                            exerciseName = "Cable row"
                        ),
                        onSub = { subCount.intValue++ },
                        onAdd = { addCount.intValue++ },
                        onSkip = { skipCount.intValue++ }
                    )
                }
            }
        }

        val skip = compose.onNodeWithText("Skip").fetchSemanticsNode().boundsInRoot
        val exerciseName = compose.onNodeWithText("Cable row").fetchSemanticsNode().boundsInRoot
        val subNode = compose.onNodeWithText("−15s")
        val addNode = compose.onNodeWithText("+15s")
        val sub = subNode.fetchSemanticsNode().boundsInRoot
        val add = addNode.fetchSemanticsNode().boundsInRoot
        val minimumTouchHeight = with(compose.density) { 48.dp.toPx() }

        assertTrue("skip remains on the timer row", skip.top < exerciseName.bottom)
        assertTrue("adjustment buttons move below timer and exercise", sub.top >= exerciseName.bottom && add.top >= exerciseName.bottom)
        listOf(skip, sub, add).forEach { bounds ->
            assertTrue("rest actions keep a 48dp touch target", bounds.height >= minimumTouchHeight)
        }

        compose.onNodeWithText("Skip").performClick()
        subNode.performClick()
        addNode.performClick()
        assertEquals(1, skipCount.intValue)
        assertEquals(1, subCount.intValue)
        assertEquals(1, addCount.intValue)
    }
}
