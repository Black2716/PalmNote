package com.palmnote.ui.fitness

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import com.palmnote.domain.model.FitnessPart
import org.junit.Test

class FitnessSetValueInputTest {
    @Test
    fun weightInputKeepsOnlyOneDecimalSeparator() {
        assertEquals("12.5", sanitizeSetEditText(SetField.WEIGHT, "1a2..5"))
        assertEquals(12.5f, parseSetEditValue(SetField.WEIGHT, "12.5"))
        assertNull(parseSetEditValue(SetField.WEIGHT, "."))
    }

    @Test
    fun repsAndDurationAcceptOnlyNonNegativeIntegers() {
        assertEquals("125", sanitizeSetEditText(SetField.REPS, "12.5x"))
        assertEquals(125f, parseSetEditValue(SetField.REPS, "125"))
        assertNull(parseSetEditValue(SetField.REPS, "1.5"))
        assertNull(parseSetEditValue(SetField.DURATION, "99999999999999999999"))
    }

    @Test
    fun cardioDurationUsesMinutesWhileOtherTimedPartsUseSeconds() {
        assertEquals("2.5", durationInputText(FitnessPart.CARDIO.key, 150))
        assertEquals("150", durationInputText(FitnessPart.STRETCH.key, 150))
        assertEquals("2.5", sanitizeSetEditText(SetField.DURATION, "2.5m", FitnessPart.CARDIO))
        assertEquals(150f, parseSetEditValue(SetField.DURATION, "2.5", FitnessPart.CARDIO))
        assertEquals(150f, parseSetEditValue(SetField.DURATION, "150", FitnessPart.STRETCH))
        assertNull(parseSetEditValue(SetField.DURATION, "2.5", FitnessPart.STRETCH))
    }

    @Test
    fun blankInputStillClearsTheFieldButInvalidWeightCannotBecomeZero() {
        assertEquals(0f, parseSetEditValue(SetField.DURATION, ""))
        assertNull(parseSetEditValue(SetField.WEIGHT, "999999999999999999999999999999999999999999999999999999"))
    }
}
