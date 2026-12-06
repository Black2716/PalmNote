package com.palmnote.domain.util

import com.palmnote.domain.model.FitnessPlanItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 「目标影响组间休息」的链路测试。
 *
 * 这条链路之前是**断的**：向导里算了 restSec，但训练页读的是
 * `FitnessRest.defaultRestSec(meta)`，从来没看过生成时写下的值 ——
 * 于是"力量目标休息更长"永远不生效。
 *
 * 现在休息值随 `FitnessPlanItem.restSec` 一路写进 `FitnessSet.restSec`，
 * 训练时优先用它。下面这几条断言守住整条链路。
 */
class FitnessRestByGoalTest {

    /** 杠铃平板卧推（复合动作，基准休息 150s）。 */
    private val compoundId = "0025"

    private fun restFor(goal: FitnessWizard.Goal): List<Int> =
        FitnessWizard.plan(FitnessWizard.Answers(3, goal = goal))
            .flatMap { it.items }
            .filter { it.durationSec == 0 }
            .map { it.restSec }

    @Test
    fun strengthGoalGivesLongerRestThanHypertrophy() {
        val strength = restFor(FitnessWizard.Goal.STRENGTH).average()
        val hyper = restFor(FitnessWizard.Goal.HYPERTROPHY).average()
        assertTrue("力量目标休息应更长，实际 $strength vs $hyper", strength > hyper)
    }

    @Test
    fun fatLossGoalGivesShorterRest() {
        val fatLoss = restFor(FitnessWizard.Goal.FAT_LOSS).average()
        val hyper = restFor(FitnessWizard.Goal.HYPERTROPHY).average()
        assertTrue("减脂休息应更短，实际 $fatLoss vs $hyper", fatLoss < hyper)
    }

    @Test
    fun everyGeneratedItemCarriesRestValue() {
        // 条目必须自带休息值，否则训练时只能回落，目标就白选了
        FitnessWizard.plan(FitnessWizard.Answers(3, goal = FitnessWizard.Goal.STRENGTH))
            .flatMap { it.items }
            .filter { it.durationSec == 0 }
            .forEach { item ->
                assertTrue("动作 ${item.exerciseName} 缺 restSec", item.restSec > 0)
            }
    }

    @Test
    fun restValueIsClampedToLegalRange() {
        // 力量倍率 1.5 作用在长休息动作上可能超出上限，必须被夹住
        restFor(FitnessWizard.Goal.STRENGTH).forEach { r ->
            assertTrue("休息 $r 应在 [${FitnessRest.MIN_REST_SEC}, ${FitnessRest.MAX_REST_SEC}] 内",
                r in FitnessRest.MIN_REST_SEC..FitnessRest.MAX_REST_SEC)
        }
    }

    @Test
    fun planItemRestWinsOverExerciseDefault() {
        // 训练页的取值规则：条目自带 > 按动作现算
        val meta = FitnessExercises.find(compoundId)
        val defaultSec = FitnessRest.defaultRestSec(meta)

        val explicit = FitnessPlanItem(
            exerciseId = compoundId,
            exerciseName = "卧推",
            partKey = "chest",
            sets = 3,
            restSec = 240
        )
        assertEquals("条目自带休息应优先", 240, FitnessRest.defaultRestSec(explicit))

        val unspecified = explicit.copy(restSec = 0)
        assertEquals("为 0 时应回落到动作默认", defaultSec, FitnessRest.defaultRestSec(unspecified))
    }
}
