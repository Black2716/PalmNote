package com.palmnote.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 向导只持久化计划偏好；个人档案字段由身体资料单独维护。 */
class FitnessWizardAnswersCodecTest {

    @Test
    fun roundTripPreservesPlanPreferenceFields() {
        val original = FitnessWizard.Answers(
            daysPerWeek = 5,
            goal = FitnessWizard.Goal.STRENGTH,
            place = FitnessWizard.Place.HOME,
            homeEquipment = setOf(FitnessWizard.HomeEquipment.DUMBBELL),
            duration = FitnessWizard.Duration.LONG
        )
        val back = FitnessWizard.decodeAnswers(FitnessWizard.encodeAnswers(original))
        assertEquals(original, back)
    }

    @Test
    fun nullOrBlankFallsBackToDefaults() {
        assertEquals(FitnessWizard.Answers(), FitnessWizard.decodeAnswers(null))
        assertEquals(FitnessWizard.Answers(), FitnessWizard.decodeAnswers(""))
    }

    @Test
    fun partialStringKeepsDefaultsForMissingPlanPreferences() {
        val back = FitnessWizard.decodeAnswers("days=6")
        assertEquals(6, back.daysPerWeek)
        assertEquals(FitnessWizard.Answers().goal, back.goal)
        assertEquals(FitnessWizard.Answers().place, back.place)
        assertEquals(FitnessWizard.Answers().duration, back.duration)
    }

    @Test
    fun illegalValuesFallBackPerField() {
        val back = FitnessWizard.decodeAnswers("days=99;goal=NOPE;place=ALIEN;dur=forever")
        assertEquals(7, back.daysPerWeek)
        assertEquals(FitnessWizard.Answers().goal, back.goal)
        assertEquals(FitnessWizard.Answers().place, back.place)
        assertEquals(FitnessWizard.Answers().duration, back.duration)
    }

    @Test
    fun oldEncodingIgnoresLegacyProfileFields() {
        val oldEncoding = "days=5;goal=STRENGTH;exp=ADVANCED;place=HOME;" +
            "equip=DUMBBELL;gender=FEMALE;age=42;pushup=L16_30;dur=long"

        assertEquals(
            FitnessWizard.Answers(
                daysPerWeek = 5,
                goal = FitnessWizard.Goal.STRENGTH,
                place = FitnessWizard.Place.HOME,
                homeEquipment = setOf(FitnessWizard.HomeEquipment.DUMBBELL),
                duration = FitnessWizard.Duration.LONG
            ),
            FitnessWizard.decodeAnswers(oldEncoding)
        )
    }

    @Test
    fun encodingContainsOnlyPlanPreferenceKeys() {
        val encoded = FitnessWizard.encodeAnswers(FitnessWizard.Answers())
        assertEquals(5, encoded.split(";").size)
        assertTrue(encoded.contains("days="))
        assertTrue(encoded.contains("goal="))
        assertTrue(encoded.contains("place="))
        assertTrue(encoded.contains("equip="))
        assertTrue(encoded.contains("dur="))
        assertFalse(encoded.contains("exp="))
        assertFalse(encoded.contains("gender="))
        assertFalse(encoded.contains("age="))
        assertFalse(encoded.contains("pushup="))
    }
}
