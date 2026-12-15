package com.palmnote.ui.onboarding

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.palmnote.ui.theme.PalmNoteTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "en")
class OnboardingScreenRegressionTest {

    @get:Rule
    val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test
    fun `module and safety pages expose behavior accurate copy`() {
        compose.setContent {
            PalmNoteTheme {
                OnboardingScreen(onFinish = {})
            }
        }

        advanceBy(pages = 3)
        compose.onNodeWithText(
            "Biometric unlock; clear the clipboard manually after copying. The system or keyboard may retain a copy."
        ).assertExists()

        advanceBy(pages = 2)
        compose.onNodeWithText(
            "Your records are processed on this device by default; opening a workout demo may use the network " +
                "to download and cache its video."
        )
            .assertExists()
        compose.onNodeWithText(
            "A backup password is optional; without one, backups are unencrypted. Restoring an encrypted backup " +
                "on another device requires the original password set when it was created; if forgotten, it cannot be recovered."
        )
            .assertExists()
    }

    @Test
    fun `cta foreground helper chooses black for amber and white for dark accents`() {
        assertEquals(Color.Black, onboardingContentColor(Color(0xFFA67A00)))
        assertEquals(Color.White, onboardingContentColor(Color(0xFF2E7D32)))
    }

    private fun advanceBy(pages: Int) {
        repeat(pages) {
            compose.onNodeWithText("Next").performClick()
            compose.waitForIdle()
        }
    }
}
