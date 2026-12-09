package com.palmnote.ui.navigation

import android.app.Application
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.palmnote.app.R
import com.palmnote.ui.theme.ModuleBill
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.ModuleHome
import com.palmnote.ui.theme.ModuleLife
import com.palmnote.ui.theme.PalmNoteTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "en")
class LiquidGlassBottomBarTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun shortDragReturnsLongDragSelectsOnceAndFollowingTapStillWorks() {
        val selectedEvents = mutableListOf<Int>()
        compose.setContent {
            var selected by remember { mutableIntStateOf(0) }
            PalmNoteTheme {
                LiquidGlassBottomBar(items, selected) {
                    selectedEvents += it
                    selected = it
                }
            }
        }
        compose.waitForIdle()

        dragFromHome(deltaSlots = 0.35f)
        assertEquals(emptyList<Int>(), selectedEvents)

        dragFromHome(deltaSlots = 3f)
        assertEquals(listOf(3), selectedEvents)

        compose.onNodeWithText("Life").performClick()
        assertEquals(listOf(3, 2), selectedEvents)
    }

    @Test
    fun fastReleaseDoesNotPredictivelySkipPastTheTabReachedByTheFinger() {
        val selectedEvents = mutableListOf<Int>()
        compose.setContent {
            var selected by remember { mutableIntStateOf(0) }
            PalmNoteTheme {
                LiquidGlassBottomBar(items, selected) {
                    selectedEvents += it
                    selected = it
                }
            }
        }
        compose.waitForIdle()

        dragFromHome(deltaSlots = 1.15f, frameDurationMs = 2)

        assertEquals("A fast release should settle to the nearest tab, not fling past it", listOf(1), selectedEvents)
    }

    @Test
    fun repeatedTabTapsDispatchOnlyTheTabActuallyTapped() {
        val selectedEvents = mutableListOf<Int>()
        compose.setContent {
            var selected by remember { mutableIntStateOf(0) }
            PalmNoteTheme {
                LiquidGlassBottomBar(items, selected) {
                    selectedEvents += it
                    selected = it
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("Life").performClick()
        compose.onNodeWithText("Bills").performClick()
        compose.onNodeWithText("Fitness").performClick()
        compose.waitForIdle()

        assertEquals(listOf(2, 1, 3), selectedEvents)
    }

    @Test
    fun rtlDragMovesThroughTheMirroredTabOrder() {
        val selectedEvents = mutableListOf<Int>()
        compose.setContent {
            var selected by remember { mutableIntStateOf(0) }
            androidx.compose.runtime.CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl
            ) {
                PalmNoteTheme {
                    LiquidGlassBottomBar(items, selected) {
                        selectedEvents += it
                        selected = it
                    }
                }
            }
        }
        compose.waitForIdle()

        dragFromHome(deltaSlots = -3f)

        assertEquals(listOf(3), selectedEvents)
    }

    private fun dragFromHome(deltaSlots: Float, frameDurationMs: Long = 24) {
        val step = compose.onRoot().fetchSemanticsNode().size.width / 4f
        compose.onNodeWithText("Home").performTouchInput {
            down(center)
            repeat(8) {
                moveBy(androidx.compose.ui.geometry.Offset(step * deltaSlots / 8f, 0f))
                advanceEventTime(frameDurationMs)
            }
            up()
        }
        compose.waitForIdle()
    }

    private companion object {
        val items = listOf(
            BottomNavItem(R.string.nav_dashboard, Icons.Filled.Home, Icons.Outlined.Home, ModuleHome, 26.dp),
            BottomNavItem(
                R.string.nav_bill,
                Icons.Filled.AccountBalanceWallet,
                Icons.Outlined.AccountBalanceWallet,
                ModuleBill
            ),
            BottomNavItem(R.string.nav_life, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, ModuleLife),
            BottomNavItem(
                R.string.nav_fitness,
                Icons.Filled.FitnessCenter,
                Icons.Outlined.FitnessCenter,
                ModuleFitness
            )
        )
    }
}
