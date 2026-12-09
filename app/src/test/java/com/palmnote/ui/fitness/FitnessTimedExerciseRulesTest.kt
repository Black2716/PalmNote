package com.palmnote.ui.fitness

import com.palmnote.domain.model.FitnessPart
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FitnessTimedExerciseRulesTest {
    @Test
    fun cardioAndStretchStayTimedWhenDurationIsCleared() {
        assertTrue(isTimedExercise("custom-cardio", FitnessPart.CARDIO, 0))
        assertTrue(isTimedExercise("custom-stretch", FitnessPart.STRETCH, 0))
    }

    @Test
    fun strengthExerciseWithClearedDurationRemainsUntimed() {
        assertFalse(isTimedExercise("custom-row", FitnessPart.BACK, 0))
    }

    @Test
    fun catalogMetadataTakesPrecedenceOverDurationPresence() {
        val timedExercise = com.palmnote.domain.util.FitnessExercises.all.firstOrNull { it.timed }
            ?: error("fitness exercise catalog must contain timed exercises")
        assertTrue(isTimedExercise(timedExercise.id, timedExercise.part, 0))
    }
}
