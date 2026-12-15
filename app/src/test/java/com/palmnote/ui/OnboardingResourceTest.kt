package com.palmnote.ui

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.palmnote.app.R
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class)
class OnboardingResourceTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    @Config(qualifiers = "en")
    fun englishIncludesFitnessOnboardingCopy() {
        val res = context.resources
        assertTrue(res.getString(R.string.onboarding_mod_fitness_title).isNotBlank())
        assertTrue(res.getString(R.string.onboarding_mod_fitness_body).isNotBlank())
    }

    @Test
    @Config(qualifiers = "zh")
    fun chineseIncludesFitnessOnboardingCopy() {
        val res = context.resources
        assertTrue(res.getString(R.string.onboarding_mod_fitness_title).isNotBlank())
        assertTrue(res.getString(R.string.onboarding_mod_fitness_body).isNotBlank())
    }
}
