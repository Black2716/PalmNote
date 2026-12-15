package com.palmnote.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class StartDestinationForTest {
    @Test
    fun fitnessPreferenceOpensFitnessTab() {
        assertEquals(TabFitness, startDestinationFor("fitness"))
    }

    @Test
    fun unknownPreferenceFallsBackToDashboard() {
        assertEquals(TabDashboard, startDestinationFor("unknown"))
    }
}
