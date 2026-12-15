package com.palmnote.ui.fitness

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FitnessSessionLoadingStateTest {
    @Test
    fun loadingSessionDoesNotShowEmptyWorkoutMessage() {
        assertFalse(shouldShowSessionEmptyState(ready = false, hasBlocks = false))
    }

    @Test
    fun loadedEmptySessionShowsEmptyWorkoutMessage() {
        assertTrue(shouldShowSessionEmptyState(ready = true, hasBlocks = false))
    }

    @Test
    fun loadedSessionWithExercisesDoesNotShowEmptyWorkoutMessage() {
        assertFalse(shouldShowSessionEmptyState(ready = true, hasBlocks = true))
    }
}
