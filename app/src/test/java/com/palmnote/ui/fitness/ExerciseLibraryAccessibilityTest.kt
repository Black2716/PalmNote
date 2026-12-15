package com.palmnote.ui.fitness

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "en")
class ExerciseLibraryAccessibilityTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun favoriteButtonHasAtLeast48DpTargetAndExposesCurrentState() {
        val toggles = mutableIntStateOf(0)
        compose.setContent {
            MaterialTheme {
                ExerciseFavoriteButton(favorite = true, onToggleFavorite = { toggles.intValue++ })
            }
        }

        val favorite = compose.onNodeWithContentDescription("Favorite")
        favorite.assertIsOn()
        val bounds = favorite.fetchSemanticsNode().boundsInRoot
        val minimumTouch = with(compose.density) { 48.dp.toPx() }
        assertTrue("favorite target should be at least 48dp wide", bounds.width >= minimumTouch)
        assertTrue("favorite target should be at least 48dp high", bounds.height >= minimumTouch)

        favorite.performClick()
        assertTrue("favorite control should remain actionable", toggles.intValue == 1)
    }

    @Test
    fun favoriteButtonExposesNotFavoriteState() {
        compose.setContent {
            MaterialTheme {
                ExerciseFavoriteButton(favorite = false, onToggleFavorite = {})
            }
        }

        compose.onNodeWithContentDescription("Favorite").assertIsOff()
    }

    @Test
    fun categoryItemExposesSelectedState() {
        compose.setContent {
            MaterialTheme {
                RailItem(label = "Chest", active = true, onClick = {})
            }
        }

        compose.onNodeWithText("Chest").assertIsSelected()
    }
}
