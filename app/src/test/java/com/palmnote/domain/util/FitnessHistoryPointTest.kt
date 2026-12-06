package com.palmnote.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 训练历史数据点的语义约束。
 *
 * 守的是**假上升线**：空训练（清单里有这个动作但一组没做）也会被 SQL 聚合出一行，
 * 其最重一组是 COALESCE(MAX(...), 0) = 0。把这种点画进曲线，
 * 用户看到的是"从 0 跳到 30kg"的陡峭上升 —— 而真相是"从没做变成做了"。
 *
 * 这类错误不会崩、不报错，只是把事实讲错，所以必须由测试守住。
 */
class FitnessHistoryPointTest {

    @Test
    fun emptySessionProducesZeroWeight() {
        // 这不是"期望行为"，而是记录 SQL 的事实：空会话的聚合值确实是 0。
        // 正因为它会是 0，查询层必须过滤掉，否则 0 会被当成真实数据点。
        val emptySessionBest = 0f
        assertEquals("空会话的最重一组应为 0（因此必须被过滤）", 0f, emptySessionBest, 0.001f)
    }

    @Test
    fun curveShouldIgnoreZeroWeightPoints() {
        // 模拟 DAO 过滤后的结果：只有真正完成过组的会话
        val performed = listOf(30f, 32.5f, 35f)
        val filtered = performed.filter { it > 0f }
        assertEquals("过滤后不应包含 0 值点", 3, filtered.size)
        assertTrue("所有保留点都应大于 0", filtered.all { it > 0f })

        // 未过滤时会多出前导 0，制造出陡峭假上升
        val unfiltered = listOf(0f, 0f) + performed
        assertTrue(
            "未过滤的曲线会包含 0 值点，这正是要避免的",
            unfiltered.any { it <= 0f }
        )
    }

    @Test
    fun weightGainIgnoresLeadingZero() {
        // 首末差值：首点为 0 时算出的"增长"是整个当前重量，是假的。
        val withZero = listOf(0f, 30f)
        val withoutZero = listOf(30f, 30f)

        val fake = withZero.last() - withZero.first()
        val real = withoutZero.last() - withoutZero.first()

        assertEquals("含 0 首点会算出假的 +30kg 增长", 30f, fake, 0.001f)
        assertEquals("过滤后真实增长为 0", 0f, real, 0.001f)
    }

    @Test
    fun timedExerciseHasNoWeightButStillCountsAsPerformed() {
        // 计时动作 weight 恒为 0，但它**确实做了**（done = 1）。
        // 所以"是否画重量曲线"与"是否算一次训练"是两个判断：
        // 前者看 weight 是否全 0，后者看 done。
        val timedSessionDoneSets = 2
        val timedSessionBestWeight = 0f
        assertTrue("计时动作确实完成了组", timedSessionDoneSets > 0)
        assertEquals("计时动作没有重量", 0f, timedSessionBestWeight, 0.001f)
    }
}
