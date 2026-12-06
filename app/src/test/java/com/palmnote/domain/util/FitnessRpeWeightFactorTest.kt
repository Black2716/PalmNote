package com.palmnote.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * RPE → 起始重量倍率。
 *
 * 这个倍率错了不会报错，只会让重量缓慢漂移：
 * - 系数过大（比如 easy ×1.2），连续两次"轻松"就会把重量推到举不动；
 * - 系数为 0 或反向，用户每次都反馈却毫无效果，等于反馈被吞了。
 */
class FitnessRpeWeightFactorTest {

    @Test
    fun noFeedbackIsNeutral() {
        assertEquals("未评价应不改变估算", 1f, FitnessPlans.rpeWeightFactor(""), 0.0001f)
    }

    @Test
    fun unknownValueIsAlsoNeutral() {
        // 脏数据不该让重量乱跳
        assertEquals(1f, FitnessPlans.rpeWeightFactor("weird"), 0.0001f)
    }

    @Test
    fun easyRaisesWeight() {
        val f = FitnessPlans.rpeWeightFactor("easy")
        assertTrue("轻松应上调，实际 $f", f > 1f)
    }

    @Test
    fun hardLowersWeight() {
        val f = FitnessPlans.rpeWeightFactor("hard")
        assertTrue("吃力应下调，实际 $f", f < 1f)
    }

    @Test
    fun adjustmentIsConservative() {
        // ±8% 以内：单次主观反馈噪声大，跳太多会失真
        val easy = FitnessPlans.rpeWeightFactor("easy")
        val hard = FitnessPlans.rpeWeightFactor("hard")
        assertTrue("上调幅度应 ≤10%，实际 $easy", easy <= 1.10f)
        assertTrue("下调幅度应 ≤10%，实际 $hard", hard >= 0.90f)
    }

    @Test
    fun repeatedEasyGrowsGradually() {
        // 连续三次"轻松"应稳定上升，但不会暴涨
        var w = 100f
        repeat(3) { w *= FitnessPlans.rpeWeightFactor("easy") }
        assertTrue("三次轻松后应高于原始，实际 $w", w > 100f)
        assertTrue("三次轻松后不应超过 120，实际 $w", w < 120f)
    }

    @Test
    fun roundForEquipmentSnapsToRealWeights() {
        // 乘完倍率必须重新贴合器械档位，否则会出现 31.5kg 这种配不出来的重量
        val barbell = FitnessPlans.roundForEquipment(31.5f, "0025")
        assertEquals("杠铃按 2.5kg 档取整", 0f, barbell % 2.5f, 0.001f)

        val dumbbell = FitnessPlans.roundForEquipment(11f, "0314")
        if (dumbbell > 4f) {
            assertEquals("哑铃按 2kg 档取整", 0f, dumbbell % 2f, 0.001f)
        }
    }
}
