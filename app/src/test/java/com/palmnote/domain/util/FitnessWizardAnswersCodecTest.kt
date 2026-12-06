package com.palmnote.domain.util

import com.palmnote.domain.util.FitnessPlans.Gender
import com.palmnote.domain.util.FitnessPlans.PushUpLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 向导答案编解码（B-1 持久化的基础）。
 *
 * 这条链路此前完全缺失：用户跑完向导、重开 App 再进来，九个字段全回默认值。
 * 现在存在 DataStore 里，**编码与解码必须严格对称**，否则「存进去了但读回来不对」
 * 比「没存」更难排查 —— 前者看起来像持久化已经做了。
 */
class FitnessWizardAnswersCodecTest {

    @Test
    fun roundTripPreservesEveryField() {
        val original = FitnessWizard.Answers(
            daysPerWeek = 5,
            goal = FitnessWizard.Goal.STRENGTH,
            experience = FitnessWizard.Experience.ADVANCED,
            place = FitnessWizard.Place.HOME,
            homeEquipment = setOf(FitnessWizard.HomeEquipment.DUMBBELL),
            gender = Gender.FEMALE,
            age = 42,
            pushUpLevel = PushUpLevel.L16_30,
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
    fun partialStringKeepsDefaultsForMissingFields() {
        // 只有 days：其余字段应各自回落到默认值，而不是整串放弃。
        val back = FitnessWizard.decodeAnswers("days=6")
        assertEquals(6, back.daysPerWeek)
        assertEquals(FitnessWizard.Answers().goal, back.goal)
        assertEquals(FitnessWizard.Answers().gender, back.gender)
    }

    @Test
    fun illegalValuesFallBackPerField() {
        val back = FitnessWizard.decodeAnswers("days=99;age=999;goal=NOPE;gender=ALIEN")
        // 越界被 coerceIn 收回来，非法枚举回默认
        assertEquals(7, back.daysPerWeek)
        assertEquals(95, back.age)
        assertEquals(FitnessWizard.Answers().goal, back.goal)
        assertEquals(FitnessWizard.Answers().gender, back.gender)
    }

    @Test
    fun encodeIsStableForDefaults() {
        val encoded = FitnessWizard.encodeAnswers(FitnessWizard.Answers())
        assertTrue("应包含全部九个键", encoded.split(";").size == 9)
        assertEquals(FitnessWizard.Answers(), FitnessWizard.decodeAnswers(encoded))
    }
}
