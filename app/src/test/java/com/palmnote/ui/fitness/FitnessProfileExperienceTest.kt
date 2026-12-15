package com.palmnote.ui.fitness

import com.palmnote.domain.util.FitnessPlans
import org.junit.Assert.assertEquals
import org.junit.Test

class FitnessProfileExperienceTest {
    @Test
    fun `three-way profile experience selection is preserved`() {
        assertEquals(FitnessPlans.Experience.BEGINNER, profileExperience("beginner", false))
        assertEquals(FitnessPlans.Experience.INTERMEDIATE, profileExperience("intermediate", false))
        assertEquals(FitnessPlans.Experience.ADVANCED, profileExperience("advanced", true))
    }

    @Test
    fun `legacy boolean is mapped when no three-way value exists`() {
        assertEquals(FitnessPlans.Experience.INTERMEDIATE, profileExperience(null, false))
        assertEquals(FitnessPlans.Experience.ADVANCED, profileExperience(null, true))
    }
}
