package com.palmnote.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 起始重量估算的因子测试。
 *
 * 这些乘子错了**不会报错** —— 只会给用户一个明显不合适的起始重量：
 * 女性按男性基准会被建议推自己极限两倍的重量，50 岁的新人会被当成 28 岁。
 * 所以每个因子都要有测试钉住方向和量级。
 *
 * 基准人：65kg 男性、中级、6–15 个俯卧撑、28 岁、增肌目标 —— 此时所有因子为 1，
 * 估算值应等于 BASE_WEIGHT 里的参考值（取整后）。
 */
class FitnessEstimateTest {

    /** 杠铃平板卧推：基准 65kg 男性 30kg。 */
    private val bench = "0025"

    private fun est(profile: FitnessPlans.Profile) =
        FitnessPlans.estimateWeight(bench, profile)

    @Test
    fun baselineProfileMatchesReferenceWeight() {
        val base = FitnessPlans.Profile() // 全默认 = 基准人
        assertEquals("基准人的估算应等于参考值", 30f, est(base), 0.01f)
    }

    @Test
    fun femaleEstimateIsSubstantiallyLower() {
        val male = est(FitnessPlans.Profile(gender = FitnessPlans.Gender.MALE))
        val female = est(FitnessPlans.Profile(gender = FitnessPlans.Gender.FEMALE))
        assertTrue("女性估算应显著低于男性（原版系数 0.54）", female < male)
        assertTrue("差距应明显，实际 $female vs $male", female <= male * 0.7f)
    }

    @Test
    fun heavierBodyGetsHigherEstimate() {
        val light = est(FitnessPlans.Profile(bodyWeightKg = 55f))
        val heavy = est(FitnessPlans.Profile(bodyWeightKg = 90f))
        assertTrue("体重更大应估更高", heavy > light)
    }

    @Test
    fun weightScalingIsSublinear() {
        // 0.55 次幂：体重翻倍不应让估算翻倍（否则大体重新人会被高估到危险）
        val a = est(FitnessPlans.Profile(bodyWeightKg = 65f))
        val b = est(FitnessPlans.Profile(bodyWeightKg = 130f))
        assertTrue("体重翻倍时估算不应也翻倍，实际 $a → $b", b < a * 2f)
    }

    @Test
    fun experienceRaisesEstimate() {
        val beginner = est(FitnessPlans.Profile(experience = FitnessPlans.Experience.BEGINNER))
        val inter = est(FitnessPlans.Profile(experience = FitnessPlans.Experience.INTERMEDIATE))
        val adv = est(FitnessPlans.Profile(experience = FitnessPlans.Experience.ADVANCED))
        assertTrue("新手 < 中级", beginner < inter)
        assertTrue("中级 < 进阶", inter < adv)
    }

    @Test
    fun pushUpLevelRaisesEstimate() {
        val weak = est(FitnessPlans.Profile(pushUpLevel = FitnessPlans.PushUpLevel.L0_5))
        val strong = est(FitnessPlans.Profile(pushUpLevel = FitnessPlans.PushUpLevel.L30_PLUS))
        assertTrue("俯卧撑做得多应估更高", strong > weak)
    }

    @Test
    fun ageLowersEstimateAfterForty() {
        val young = est(FitnessPlans.Profile(age = 28))
        val mid = est(FitnessPlans.Profile(age = 45))
        val old = est(FitnessPlans.Profile(age = 55))
        assertTrue("40 岁后应下调", mid < young)
        assertTrue("50 岁后应进一步下调", old < mid)
    }

    @Test
    fun strengthGoalRaisesFatLossLowers() {
        val hyper = est(FitnessPlans.Profile(goal = "hypertrophy"))
        val strength = est(FitnessPlans.Profile(goal = "strength"))
        val fatLoss = est(FitnessPlans.Profile(goal = "fat_loss"))
        assertTrue("力量目标应更高", strength > hyper)
        assertTrue("减脂目标应更低", fatLoss < hyper)
    }

    @Test
    fun unknownExerciseReturnsZero() {
        assertEquals("没有基准的动作应返回 0（自重/计时）",
            0f, FitnessPlans.estimateWeight("no-such-id", FitnessPlans.Profile()), 0.01f)
    }

    @Test
    fun dumbbellRoundingUsesEvenSlots() {
        // 哑铃按 2kg 档取整（健身房哑铃多为 2kg 一档）
        val w = FitnessPlans.estimateWeight("0314", FitnessPlans.Profile()) // 哑铃卧推类
        if (w > 4f) {
            assertEquals("哑铃重量应是 2 的倍数，实际 $w", 0f, w % 2f, 0.01f)
        }
    }

    @Test
    fun extremeBodyWeightIsClamped() {
        // 极端输入不应让估算失控
        val tiny = est(FitnessPlans.Profile(bodyWeightKg = 1f))
        val huge = est(FitnessPlans.Profile(bodyWeightKg = 999f))
        assertTrue("过小体重应被夹住", tiny > 0f)
        assertTrue("过大体重应被夹住，实际 $huge", huge < 200f)
    }
}
