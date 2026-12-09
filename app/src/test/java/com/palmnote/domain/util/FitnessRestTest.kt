package com.palmnote.domain.util

import com.palmnote.domain.model.FitnessExercise
import com.palmnote.domain.model.FitnessPart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 休息时长的默认规则测试。
 *
 * 这几条覆盖的是「错了不会崩、只会给错建议」的路径 —— 练深蹲歇 45 秒、
 * 练侧平举歇 2 分钟，都不会让程序出问题，但训练质量会明显走偏。
 *
 * 另外守住三条边界：换动作的大休必须大于组间小休；
 * 所有档位必须落在 clamp 区间内；计时动作优先于复合标记。
 */
class FitnessRestTest {

    private fun ex(
        id: String,
        timed: Boolean = false,
        compound: Boolean = false,
        part: FitnessPart = FitnessPart.CHEST
    ) = FitnessExercise(
        id = id,
        name = id,
        part = part,
        equipment = "杠铃",
        target = "胸大肌",
        timed = timed,
        compound = compound
    )

    @Test
    fun compoundExercisesRestLongerThanIsolation() {
        val compound = FitnessRest.defaultRestSec(ex("a", compound = true))
        val isolation = FitnessRest.defaultRestSec(ex("b"))
        assertTrue("复合动作的组间休息应长于孤立动作", compound > isolation)
        assertEquals(FitnessRest.COMPOUND_REST_SEC, compound)
        assertEquals(FitnessRest.ISOLATION_REST_SEC, isolation)
    }

    @Test
    fun timedExerciseWinsOverCompoundFlag() {
        // 平板支撑挂着 compound 标记也应按计时档走：
        // 它的"一组"是几十秒维持，不是几次发力，恢复需求不同。
        // 非拉伸/非有氧的计时动作（核心类）落到 CARDIO 档兜底。
        val rest = FitnessRest.defaultRestSec(ex("plank", timed = true, compound = true))
        assertEquals(FitnessRest.CARDIO_REST_SEC, rest)
    }

    @Test
    fun stretchRestMatchesOriginal() {
        // 原版 utils/config.js getDefaultRests：stretch -> restSec 15。
        // 此前我们把它和有氧并成 45s，比原版长两倍。
        val rest = FitnessRest.defaultRestSec(
            ex("stretch-1", timed = true, part = FitnessPart.STRETCH)
        )
        assertEquals(15, rest)
        assertEquals(FitnessRest.STRETCH_REST_SEC, rest)
    }

    @Test
    fun cardioRestMatchesOriginal() {
        // 原版 cardio -> restSec 30。与拉伸分开，15s 对有氧太赶。
        val rest = FitnessRest.defaultRestSec(
            ex("cardio-1", timed = true, part = FitnessPart.CARDIO)
        )
        assertEquals(30, rest)
        assertEquals(FitnessRest.CARDIO_REST_SEC, rest)
    }

    @Test
    fun stretchShorterThanCardio() {
        // 两者的相对关系也要守住：拉伸歇得比有氧短。
        val stretch = FitnessRest.defaultRestSec(ex("s", timed = true, part = FitnessPart.STRETCH))
        val cardio = FitnessRest.defaultRestSec(ex("c", timed = true, part = FitnessPart.CARDIO))
        assertTrue("拉伸休息应短于有氧", stretch < cardio)
    }

    @Test
    fun unknownExerciseFallsBackToIsolation() {
        assertEquals(FitnessRest.ISOLATION_REST_SEC, FitnessRest.defaultRestSec(null))
    }

    @Test
    fun transitionRestIsLongerThanIntraSetRest() {
        val base = FitnessRest.COMPOUND_REST_SEC
        val transition = FitnessRest.transitionRestSec(base)
        assertTrue("换动作的大休必须长于组间小休", transition > base)
        assertEquals(base + FitnessRest.TRANSITION_BONUS_SEC, transition)
    }

    @Test
    fun transitionRestRespectsUpperBound() {
        // 即使底值已经到顶，换动作也不能突破 MAX（否则倒计时会一直挡着页面）
        assertEquals(FitnessRest.MAX_REST_SEC, FitnessRest.transitionRestSec(FitnessRest.MAX_REST_SEC))
    }

    @Test
    fun allPresetsAreWithinClampRange() {
        FitnessRest.PRESETS.forEach { preset ->
            assertEquals(
                "预设档 $preset 应已在合法区间内，clamp 不应改变它",
                preset,
                FitnessRest.clamp(preset)
            )
        }
    }

    @Test
    fun restAfterSetStaysShortWhenMoreSetsRemain() {
        val (sec, isTransition) = FitnessRest.restAfterSet(
            baseRestSec = FitnessRest.COMPOUND_REST_SEC,
            hasRemainingInBlock = true
        )
        assertEquals("同动作还有下一组时应按组间小休", FitnessRest.COMPOUND_REST_SEC, sec)
        assertTrue("这一组不是换动作，不应标记为大休", !isTransition)
    }

    @Test
    fun restAfterSetGrowsWhenBlockFinished() {
        val (sec, isTransition) = FitnessRest.restAfterSet(
            baseRestSec = FitnessRest.COMPOUND_REST_SEC,
            hasRemainingInBlock = false
        )
        assertEquals(
            "做完该动作最后一组后应进入换动作大休",
            FitnessRest.COMPOUND_REST_SEC + FitnessRest.TRANSITION_BONUS_SEC,
            sec
        )
        assertTrue("最后一组应标记为换动作大休", isTransition)
    }

    @Test
    fun restAfterSetIsMonotonicAcrossBranches() {
        // 任何底值下，大休都必须严格长于小休 —— 否则"换动作"反而歇得更短
        FitnessRest.PRESETS.forEach { base ->
            val (small, _) = FitnessRest.restAfterSet(base, true)
            val (big, _) = FitnessRest.restAfterSet(base, false)
            assertTrue("底值 $base：大休($big)应长于小休($small)", big > small)
        }
    }

    /**
     * 跳着勾选组的判断。
     *
     * 这是一个**静默错误**的修复：早期实现只判断"当前组之后是否还有未完成的组"，
     * 于是先勾第 3 组时会被判成"这个动作做完了"，给出换动作的大休（+30s）
     * 而不是组间小休。用户只会觉得"休息怎么突然变长了"，不会往 bug 上想。
     */
    @Test
    fun outOfOrderSetStillHasRemaining() {
        // 4 组：只有第 3 组完成，1/2/4 都还没做
        val indexes = listOf(1, 2, 3, 4)
        val done = listOf(false, false, true, false)
        assertTrue(
            "勾第 3 组时，前面 1/2 组还没做，应仍算有剩余",
            FitnessRest.hasOtherUnfinished(indexes, done, currentSetIndex = 3)
        )
    }

    @Test
    fun lastSetCompletedMeansNoRemaining() {
        val indexes = listOf(1, 2, 3)
        val done = listOf(true, true, true)
        assertTrue(
            "全部完成时不应再有剩余",
            !FitnessRest.hasOtherUnfinished(indexes, done, currentSetIndex = 3)
        )
    }

    @Test
    fun currentSetIsExcludedFromCheck() {
        // 当前这组在 state 里可能还是未完成（写库异步），
        // 因此判断必须排除它自己，否则永远"还有剩余"。
        val indexes = listOf(1)
        val done = listOf(false)
        assertTrue(
            "单组的动作，勾完它就是做完了",
            !FitnessRest.hasOtherUnfinished(indexes, done, currentSetIndex = 1)
        )
    }

    @Test
    fun mismatchedSizesFallBackToConservativelyTrue() {
        // 数据不一致时宁可给短休息也不给错的"换动作"提示
        assertTrue(
            FitnessRest.hasOtherUnfinished(listOf(1, 2), listOf(false), 1)
        )
    }

    @Test
    fun clampRejectsNonsenseValues() {
        assertEquals(FitnessRest.MIN_REST_SEC, FitnessRest.clamp(0))
        assertEquals(FitnessRest.MIN_REST_SEC, FitnessRest.clamp(-30))
        assertEquals(FitnessRest.MAX_REST_SEC, FitnessRest.clamp(9999))
    }

    @Test
    fun adjustingRestStopsNearZeroAndNeverExceedsTenMinutes() {
        assertEquals(0, FitnessRest.adjustRemainingSec(20, -15))
        assertEquals(0, FitnessRest.adjustRemainingSec(5, -15))
        assertEquals(135, FitnessRest.adjustRemainingSec(120, 15))
        assertEquals(FitnessRest.MAX_REST_SEC, FitnessRest.adjustRemainingSec(600, 15))
        assertEquals(FitnessRest.MAX_REST_SEC, FitnessRest.adjustRemainingSec(Int.MAX_VALUE, 15))
    }

    @Test
    fun catalogCompoundFlagsMatchReality() {
        // 抽查：深蹲/卧推是复合动作，弯举/侧平举是孤立动作。
        // 这两个方向判反了不会崩，但会让默认休息时长整体错位。
        assertTrue("杠铃深蹲应为复合动作", FitnessExercises.find("1435")?.compound == true)
        assertTrue("杠铃平板卧推应为复合动作", FitnessExercises.find("0025")?.compound == true)
        assertTrue("站姿哑铃弯举不应是复合动作", FitnessExercises.find("0294")?.compound != true)
        assertTrue("站姿哑铃侧平举不应是复合动作", FitnessExercises.find("0334")?.compound != true)
    }
}
