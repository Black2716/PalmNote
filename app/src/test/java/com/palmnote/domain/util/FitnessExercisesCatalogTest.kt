package com.palmnote.domain.util

import com.palmnote.domain.model.FitnessPart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 全量动作库（314 条）的数据完整性测试。
 *
 * 这些用例守的是「生成器或数据本身出问题时能立刻发现」——
 * 动作库是纯数据，错了不会崩，只会让用户搜不到、或者按部位筛出一堆错东西。
 *
 * 逐条内容是照搬 OpenFitLog 的，不能靠肉眼复核；所以这里只锁**结构与不变量**。
 */
class FitnessExercisesCatalogTest {

    @Test
    fun catalogHasFullThreeHundredFourteenEntries() {
        assertEquals("应完整移植原版 314 条", 314, FitnessExercises.all.size)
    }

    @Test
    fun idsAreUnique() {
        val dupes = FitnessExercises.all.groupBy { it.id }.filter { it.value.size > 1 }.keys
        assertTrue("动作 id 必须唯一，重复：$dupes", dupes.isEmpty())
    }

    @Test
    fun everyEntryHasRequiredText() {
        FitnessExercises.all.forEach { ex ->
            assertTrue("动作 ${ex.id} 缺名称", ex.name.isNotBlank())
            assertTrue("动作 ${ex.id} 缺器械", ex.equipment.isNotBlank())
            assertTrue("动作 ${ex.id} 缺目标肌群", ex.target.isNotBlank())
            assertTrue("动作 ${ex.id} 缺发力要点", ex.cues.isNotEmpty())
        }
    }

    @Test
    fun everyPartIsRepresented() {
        // 11 个部位都得有内容：漏一个说明生成时分组键写错了
        val expected = listOf(
            FitnessPart.CHEST, FitnessPart.BACK, FitnessPart.SHOULDERS,
            FitnessPart.BICEPS, FitnessPart.TRICEPS, FitnessPart.FOREARMS,
            FitnessPart.LEGS, FitnessPart.GLUTES, FitnessPart.CORE,
            FitnessPart.CARDIO, FitnessPart.STRETCH
        )
        expected.forEach { part ->
            assertTrue(
                "部位 ${part.key} 在动作库里没有任何动作",
                FitnessExercises.byPart(part).isNotEmpty()
            )
        }
    }

    @Test
    fun timedFlagCoversStaticHoldsAndCardio() {
        // 计时动作 = 拉伸 + 心肺 + 静态支撑（平板类）。
        // 原版 isTimedCat 只判前两类；平板支撑在原版里是 core 且按次数记，
        // 但它的"一组"实际是几十秒维持，按重量×次数记没有意义 —— 这里刻意扩了一档。
        val staticHold = setOf("0464", "0705")  // 肘撑平板支撑 / 侧平板支撑
        FitnessExercises.all.forEach { ex ->
            val shouldBeTimed = ex.part == FitnessPart.CARDIO ||
                ex.part == FitnessPart.STRETCH ||
                ex.id in staticHold
            assertEquals(
                "动作 ${ex.id}（${ex.part.key}）的 timed 标记不对",
                shouldBeTimed,
                ex.timed
            )
        }
    }

    @Test
    fun compoundFlagOnlyOnBigMuscleGroups() {
        // 复合动作只该出现在大肌群；二头/三头/前臂/核心/心肺/拉伸 不该有复合标记
        val smallParts = setOf(
            FitnessPart.BICEPS, FitnessPart.TRICEPS, FitnessPart.FOREARMS,
            FitnessPart.CORE, FitnessPart.CARDIO, FitnessPart.STRETCH
        )
        val wrong = FitnessExercises.all.filter { it.compound && it.part in smallParts }
        assertTrue("这些动作不该标为复合：${wrong.map { it.id }}", wrong.isEmpty())
    }

    @Test
    fun everyCompoundEntryIsAlsoNotTimed() {
        // 计时动作（拉伸/心肺）与复合动作是两个正交概念，不该同时为真
        val both = FitnessExercises.all.filter { it.compound && it.timed }
        assertTrue("复合与计时不应同时成立：${both.map { it.id }}", both.isEmpty())
    }

    @Test
    fun searchMatchesChineseNameAndEnglishName() {
        // 中文中段匹配
        assertTrue("搜「卧推」应命中卧推类动作", FitnessExercises.search("卧推").size > 5)
        // 英文名匹配
        assertTrue("搜 bench 应命中卧推", FitnessExercises.search("bench").isNotEmpty())
        // 器械匹配
        assertTrue("搜「哑铃」应命中哑铃动作", FitnessExercises.search("哑铃").size > 10)
        // 无匹配
        assertTrue("乱码关键词应为空", FitnessExercises.search("zzzznotexist").isEmpty())
    }

    @Test
    fun searchIsCaseInsensitive() {
        val lower = FitnessExercises.search("bench press").size
        val upper = FitnessExercises.search("BENCH PRESS").size
        assertEquals("大小写不应影响结果数", lower, upper)
    }

    @Test
    fun findReturnsSameInstanceAsAll() {
        val first = FitnessExercises.all.first()
        assertTrue("find 应返回与 all 中同一实例", FitnessExercises.find(first.id) === first)
        assertEquals(null, FitnessExercises.find("no-such-id"))
    }
}
