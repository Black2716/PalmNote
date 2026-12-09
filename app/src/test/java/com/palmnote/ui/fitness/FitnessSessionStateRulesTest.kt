package com.palmnote.ui.fitness

import org.junit.Assert.assertEquals
import org.junit.Test

class FitnessSessionStateRulesTest {
    @Test
    fun activeSessionKeepsItsRestTimer() {
        val rest = RestUiState(active = true, remainingSec = 45, exerciseName = "Squat")
        assertEquals(rest, restForSession(isActive = true, rest = rest))
    }

    @Test
    fun finishedSessionDoesNotInheritActiveSessionRestTimer() {
        val rest = RestUiState(active = true, remainingSec = 45, exerciseName = "Squat")
        assertEquals(RestUiState(), restForSession(isActive = false, rest = rest))
    }
}
