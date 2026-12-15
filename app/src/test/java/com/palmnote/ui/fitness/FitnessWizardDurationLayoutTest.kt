package com.palmnote.ui.fitness

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "en")
class FitnessWizardDurationLayoutTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun durationCardsShareHeightWhenTitlesAndDescriptionsWrap() {
        val selectedIndex = mutableIntStateOf(-1)
        val options = listOf(
            "30 minutes", "Standard duration", "A much longer 60 minute training session"
        )
        val descriptions = listOf(
            "Fewer sets per exercise", "Use the standard number of sets", "Add an extra set to every exercise"
        )

        compose.setContent {
            MaterialTheme {
                Row(
                    modifier = Modifier.width(360.dp).height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    options.forEachIndexed { index, title ->
                        FitnessWizardDurationCard(
                            title = title,
                            description = descriptions[index],
                            selected = selectedIndex.intValue == index,
                            modifier = Modifier.weight(1f).fillMaxHeight().testTag("duration-card-$index")
                        ) { selectedIndex.intValue = index }
                    }
                }
            }
        }

        val cardHeights = options.indices.map {
            compose.onNodeWithTag("duration-card-$it").fetchSemanticsNode().boundsInRoot.height
        }
        assertEquals("all duration option cards align to the tallest wrapped card", 1, cardHeights.distinct().size)

        compose.onNodeWithTag("duration-card-2").performClick()
        assertEquals(2, selectedIndex.intValue)
    }
}
