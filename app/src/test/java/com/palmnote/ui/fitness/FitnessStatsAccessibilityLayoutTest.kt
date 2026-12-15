package com.palmnote.ui.fitness

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "en")
class FitnessStatsAccessibilityLayoutTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun heatCellExposesDateAndMinutesAndUsesMinimumTouchBounds() {
        val clickCount = mutableIntStateOf(0)
        val date = LocalDate.of(2026, 12, 8)
        compose.setContent {
            MaterialTheme {
                // Give the standalone cell an explicit viewport instead of relying on the host's intrinsic size.
                Box(Modifier.size(64.dp).testTag("heatmapViewport")) {
                    HeatCell(
                        cell = StatsDayCell(
                            epochDay = date.toEpochDay(),
                            dayOfMonth = date.dayOfMonth,
                            level = 2,
                            minutes = 42
                        ),
                        gateOnRange = false,
                        showTodayRing = false,
                        onClick = { clickCount.intValue++ }
                    )
                }
            }
        }

        val cell = compose.onNodeWithContentDescription("Tuesday, December 8, 2026, 42 minutes")
        // Check actual geometry instead of relying on the screenshot-based displayed assertion:
        // the semantic target must overlap both its explicit viewport and the Compose root viewport.
        val cellNode = cell.fetchSemanticsNode()
        val touchBounds = cellNode.boundsInRoot
        val localViewportBounds = compose.onNodeWithTag("heatmapViewport").fetchSemanticsNode().boundsInRoot
        val rootViewportBounds = compose.onRoot().fetchSemanticsNode().boundsInRoot
        assertTrue(
            "heatmap target should intersect its 64dp viewport",
            intersects(touchBounds, localViewportBounds)
        )
        assertTrue(
            "heatmap target should intersect the root viewport",
            intersects(touchBounds, rootViewportBounds)
        )

        val minimumTarget = with(compose.density) { 48.dp.toPx() }
        assertTrue("heatmap touch target should be at least 48dp wide", touchBounds.width >= minimumTarget)
        assertTrue("heatmap touch target should be at least 48dp tall", touchBounds.height >= minimumTarget)
        cell.performClick()
        assertEquals(1, clickCount.intValue)
    }

    @Test
    fun summaryValueStacksWhenFontScaleIsLargeAndWidthIsNarrow() {
        val observedFontScale = mutableFloatStateOf(0f)
        val label = "Training summary label with several words"
        val summary = "completed training sets across several sessions"
        compose.setContent {
            val baseDensity = LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 2f)
            ) {
                MaterialTheme {
                    val density = LocalDensity.current
                    observedFontScale.floatValue = density.fontScale

                    Column(Modifier.width(96.dp).testTag("summaryViewport")) {
                        StatsSummaryRow(
                            label = label,
                            value = summary
                        )
                    }
                }
            }
        }

        assertEquals(
            "test should apply the intended large font scale",
            2f,
            observedFontScale.floatValue,
            0.001f
        )
        val viewportBounds = compose.onNodeWithTag("summaryViewport").fetchSemanticsNode().boundsInRoot
        val labelNode = compose.onNodeWithText(label).fetchSemanticsNode()
        val value = compose.onNodeWithText(summary)
        val textBounds = value.fetchSemanticsNode().boundsInRoot
        val density = compose.density
        val availableWidthPx = with(density) { 96.dp.toPx() }
        assertTrue(
            "summary text bounds should remain within the narrow 96dp viewport",
            textBounds.width <= availableWidthPx &&
                textBounds.left >= viewportBounds.left &&
                textBounds.right <= viewportBounds.right
        )
        val labelBounds = labelNode.boundsInRoot
        assertTrue(
            "large-font summary should stack the value beneath the label in a narrow viewport",
            textBounds.top >= labelBounds.bottom
        )
    }
}

private fun intersects(first: androidx.compose.ui.geometry.Rect, second: androidx.compose.ui.geometry.Rect): Boolean =
    first.left < second.right && first.right > second.left &&
        first.top < second.bottom && first.bottom > second.top
