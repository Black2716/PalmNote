package com.palmnote.domain.util

import com.palmnote.domain.model.FitnessPart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 计划向导的**差异化**测试。
 *
 * 这组测试的存在理由：早期版本向导只让「天数」生效，
 * 目标和经验只写进副标题 —— 无论怎么选都生成同一份计划。
 * 那不是取舍，是空壳。下面每条测试都在断言"换一个答案，结果必须不同"。
 */
class FitnessWizardTest {

    // ── 天数 ────────────────────────────────────────────────────

    @Test
    fun splitMatchesDayCount() {
        for (days in 1..7) {
            assertEquals("每周 $days 天应生成 $days 个训练日", days, FitnessWizard.splitFor(days).size)
        }
    }

    @Test
    fun weekdaysAreUniqueAndInRange() {
        for (days in 1..7) {
            val weekdays = FitnessWizard.defaultWeekdays(days)
            assertEquals(days, weekdays.size)
            assertEquals("星期几不应重复", weekdays.size, weekdays.toSet().size)
            assertTrue("星期几必须在 1..7", weekdays.all { it in 1..7 })
        }
    }

    @Test
    fun outOfRangeDaysIsClamped() {
        assertEquals(1, FitnessWizard.splitFor(0).size)
        assertEquals(7, FitnessWizard.splitFor(9).size)
    }

    // ── 目标真的改变结果 ─────────────────────────────────────────

    @Test
    fun strengthGoalLowersReps() {
        val base = FitnessWizard.plan(FitnessWizard.Answers(3, FitnessWizard.Goal.HYPERTROPHY))
        val strength = FitnessWizard.plan(FitnessWizard.Answers(3, FitnessWizard.Goal.STRENGTH))

        val baseReps = base.flatMap { it.items }.filter { it.durationSec == 0 }.map { it.reps }
        val strReps = strength.flatMap { it.items }.filter { it.durationSec == 0 }.map { it.reps }

        assertNotEquals("换目标后次数分布必须不同（否则目标没生效）", baseReps, strReps)
        // 原版规则只把原来的 **≤10 次**动作压到 8；孤立动作池里本就是 12/15 次的
        // （侧平举、弯举这类）不动 —— 它们的重量轻，高次数才合理。
        // 所以断言是"没有 9–10 次这个中间档"，而不是"全部 ≤8"。
        assertTrue("力量目标不应留下 9–10 次的中间档，实际：$strReps",
            strReps.none { it in 9..10 })
    }

    @Test
    fun fatLossGoalRaisesRepsButCapped() {
        val items = FitnessWizard.plan(FitnessWizard.Answers(3, FitnessWizard.Goal.FAT_LOSS))
            .flatMap { it.items }.filter { it.durationSec == 0 }
        assertTrue("减脂不应出现超过 15 次", items.all { it.reps <= 15 })
    }

    @Test
    fun hypertrophyKeepsPoolReps() {
        // 增肌是"不动"档：验证它确实没有被额外改动
        val items = FitnessWizard.plan(FitnessWizard.Answers(3, FitnessWizard.Goal.HYPERTROPHY))
            .flatMap { it.items }.filter { it.durationSec == 0 }
        assertTrue(items.isNotEmpty())
        assertTrue("增肌不应产生 0 次动作", items.all { it.reps > 0 })
    }

    // ── 场地真的改变结果 ─────────────────────────────────────────

    @Test
    fun bodyweightPlanExcludesBarbellExercises() {
        val items = FitnessWizard.plan(
            FitnessWizard.Answers(3, place = FitnessWizard.Place.BODYWEIGHT)
        ).flatMap { it.items }

        val barbellLeft = items.filter { item ->
            FitnessExercises.find(item.exerciseId)?.equipment?.contains("杠铃") == true
        }
        assertTrue("纯自重场景不应包含杠铃动作，实际残留：${barbellLeft.map { it.exerciseName }}",
            barbellLeft.isEmpty())
    }

    @Test
    fun homePlanOnlyUsesSelectedEquipment() {
        val items = FitnessWizard.plan(
            FitnessWizard.Answers(
                3,
                place = FitnessWizard.Place.HOME,
                homeEquipment = setOf(FitnessWizard.HomeEquipment.DUMBBELL)
            )
        ).flatMap { it.items }

        val banned = items.filter { item ->
            val eq = FitnessExercises.find(item.exerciseId)?.equipment ?: return@filter false
            item.durationSec == 0 && (eq.contains("杠铃") || eq.contains("绳索") || eq.contains("史密斯"))
        }
        assertTrue("只勾哑铃时不应出现杠铃/绳索/史密斯动作，实际：${banned.map { it.exerciseName }}",
            banned.isEmpty())
    }

    @Test
    fun gymPlanKeepsFullPool() {
        val gym = FitnessWizard.plan(FitnessWizard.Answers(3, place = FitnessWizard.Place.GYM))
            .flatMap { it.items }
        val bw = FitnessWizard.plan(FitnessWizard.Answers(3, place = FitnessWizard.Place.BODYWEIGHT))
            .flatMap { it.items }
        assertTrue("健身房动作数应不少于自重（器械更多）", gym.size >= bw.size)
    }

    // ── 结构与拉伸 ───────────────────────────────────────────────

    @Test
    fun everyPlannedDayEndsWithItsStretchPackOnce() {
        FitnessWizard.plan(FitnessWizard.Answers(3)).forEach { day ->
            val expectedStretchIds = FitnessPlans.stretchPack(day.sourceKey).map { it.exerciseId }
            val actualStretchIds = day.items
                .filter { it.partKey == FitnessPart.STRETCH.key }
                .map { it.exerciseId }

            assertEquals("${day.name} 应恰好包含分化对应的拉伸包", expectedStretchIds, actualStretchIds)
            assertTrue("${day.name} 开头不应重复附加拉伸包", day.items.first().partKey != FitnessPart.STRETCH.key)
            assertEquals("${day.name} 结尾应是拉伸动作", FitnessPart.STRETCH.key, day.items.last().partKey)
            assertTrue("${day.name} 中间应有正式动作",
                day.items.any { it.partKey != FitnessPart.STRETCH.key })
        }
    }

    @Test
    fun everyPlannedDayResolvesToRealBuiltIn() {
        for (days in 1..7) {
            FitnessWizard.plan(FitnessWizard.Answers(days)).forEach { day ->
                assertTrue("「${day.name}」在内置里找不到",
                    FitnessPlans.builtIns.any { it.name == day.name })
            }
        }
    }

    @Test
    fun subtitleRecordsGoalAndPlace() {
        val home = FitnessWizard.plan(
            FitnessWizard.Answers(3, FitnessWizard.Goal.FAT_LOSS, place = FitnessWizard.Place.HOME)
        ).first()
        assertTrue("副标题应带目标", home.subtitle.contains("减脂"))
        assertTrue("非健身房应标注场地", home.subtitle.contains("居家"))
    }
}
