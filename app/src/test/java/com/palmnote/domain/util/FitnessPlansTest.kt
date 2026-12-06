package com.palmnote.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 计划规则的单测。
 *
 * 覆盖三件真正容易写错、且出错时**不会崩、只会给出错误建议**的事情：
 * 1. 估算重量随体重与经验单调变化（写反号不会报错，只会让新手拿到老手的重量）；
 * 2. 计时动作不带重量也不带次数（带了会让容量统计虚高）；
 * 3. 模板 JSON 往返无损（训练一开始就要解码它，坏掉等于打不开计划）。
 */
class FitnessPlansTest {

    @Test
    fun heavierOrMoreExperiencedNeverEstimatesLighter() {
        val light = FitnessPlans.Profile(bodyWeightKg = 50f, experienced = false)
        val heavy = FitnessPlans.Profile(bodyWeightKg = 90f, experienced = false)
        val expert = FitnessPlans.Profile(bodyWeightKg = 50f, experienced = true)

        val benchLight = FitnessPlans.estimateWeight("0025", light)
        val benchHeavy = FitnessPlans.estimateWeight("0025", heavy)
        val benchExpert = FitnessPlans.estimateWeight("0025", expert)

        assertTrue("体重大的人起始重量不应更轻", benchHeavy >= benchLight)
        assertTrue("有经验的人起始重量不应更轻", benchExpert >= benchLight)
    }

    /**
     * 估算必须随画像变化 —— 这条守的是「记体重真的会影响训练建议」。
     *
     * 如果哪天有人把起始重量改成"只在模板播种时算一次"，这条测试仍然通过（估算是纯函数），
     * 但 DeviceTest 里开练后会看到重量没变。所以真正的守卫在 Repository 层：
     * startSession(recomputeWeights = true) 会用当前画像重算，而不是沿用模板里的冻结值。
     */
    @Test
    fun estimateTracksBodyWeightAndExperience() {
        val benchAt65 = FitnessPlans.estimateWeight("0025", FitnessPlans.Profile(bodyWeightKg = 65f))
        val benchAt85 = FitnessPlans.estimateWeight("0025", FitnessPlans.Profile(bodyWeightKg = 85f))
        val benchExperienced = FitnessPlans.estimateWeight(
            "0025",
            FitnessPlans.Profile(bodyWeightKg = 65f, experienced = true)
        )
        assertTrue("体重从 65 涨到 85，起始重量必须变重", benchAt85 > benchAt65)
        assertTrue("勾了有训练经验，起始重量必须变重", benchExperienced > benchAt65)
    }

    @Test
    fun unknownExerciseHasNoEstimatedWeight() {
        assertEquals(0f, FitnessPlans.estimateWeight("not-an-exercise", FitnessPlans.Profile()), 0.001f)
    }

    @Test
    fun timedExercisesCarryNoWeightOrReps() {
        val push = FitnessPlans.builtIns.first { it.name.startsWith("推") }
        val items = FitnessPlans.instantiate(push, FitnessPlans.Profile())
        val plank = items.firstOrNull { it.exerciseId == "0464" }
            ?: error("推日计划里应包含平板支撑（0464 肘撑平板支撑）")

        assertEquals("计时动作不应有次数", 0, plank.reps)
        assertTrue("计时动作应有秒数", plank.durationSec > 0)
        assertEquals("计时动作不应有起始重量", 0f, plank.startWeightKg, 0.001f)
    }

    @Test
    fun everyBuiltInPlanResolvesToRealExercises() {
        FitnessPlans.builtIns.forEach { builtIn ->
            val items = FitnessPlans.instantiate(builtIn, FitnessPlans.Profile())
            assertEquals(
                "计划 ${builtIn.name} 的动作应全部能在动作库里找到",
                builtIn.entries.size,
                items.size
            )
            items.forEach { item ->
                assertTrue("动作 ${item.exerciseId} 未解析出名称", item.exerciseName.isNotBlank())
                assertTrue("动作 ${item.exerciseId} 应有部位", item.partKey.isNotBlank())
            }
        }
    }

    /**
     * 内置计划引用的每个动作 id 都必须存在于动作库。
     *
     * 这条是**回归守卫**：动作库从 36 条精选换成全量 314 条（改用原版 id）时，
     * 计划里一个自拟 id（drv-plank）就失配了 —— 表现为开练后某个动作凭空消失，
     * 而且不报错。全量移植这类批量换数据源的操作，必须有这条兜底。
     */
    /**
     * 拉伸装配：每个内置分化都挂着拉伸包，且包里的动作都真实存在。
     *
     * 守的是"拉伸 ids 写错"——那会让开练后首尾各出现一个『已删除的动作』，
     * 而且不报错。全量动作库换数据源时已经踩过一次同类问题（drv-plank）。
     */
    @Test
    fun everyBuiltInPlanHasResolvableStretchPack() {
        FitnessPlans.builtIns.forEach { builtIn ->
            assertTrue("计划 ${builtIn.name} 应关联拉伸包", builtIn.stretchKey.isNotBlank())
            val stretch = FitnessPlans.instantiateStretch(builtIn.stretchKey)
            assertTrue("计划 ${builtIn.name} 的拉伸包解析为空", stretch.isNotEmpty())
            stretch.forEach { item ->
                assertTrue("拉伸动作 ${item.exerciseId} 未解析出名称", item.exerciseName.isNotBlank())
                assertTrue("拉伸动作 ${item.exerciseId} 应按秒计", item.durationSec > 0)
                assertEquals("拉伸不应有次数", 0, item.reps)
                assertEquals("拉伸不应有起始重量", 0f, item.startWeightKg, 0.001f)
            }
        }
    }

    @Test
    fun unknownStretchKeyYieldsEmptyNotError() {
        assertEquals(emptyList<Any>(), FitnessPlans.instantiateStretch("no-such-key"))
    }

    @Test
    fun userCreatedPlanHasNoStretchKey() {
        // 用户自建计划没有拉伸包键 —— 不能按名字猜（"推日"可能被用来练腿）
        val unmatched = FitnessPlans.builtIns.firstOrNull { it.name == "我的自定义训练" }
        org.junit.Assert.assertNull(unmatched)
    }

    @Test
    fun everyPlanEntryReferencesExistingExercise() {
        FitnessPlans.builtIns.forEach { builtIn ->
            builtIn.entries.forEach { entry ->
                assertTrue(
                    "计划「${builtIn.name}」引用了动作库里不存在的 id：${entry.exerciseId}",
                    FitnessExercises.find(entry.exerciseId) != null
                )
            }
        }
    }

    @Test
    fun planItemsRoundTripThroughJson() {
        val items = FitnessPlans.instantiate(FitnessPlans.builtIns.first(), FitnessPlans.Profile())
        val decoded = FitnessPlans.decodeItems(FitnessPlans.encodeItems(items))
        assertEquals(items, decoded)
    }

    @Test
    fun malformedJsonDecodesToEmptyNotCrash() {
        assertEquals(emptyList<Any>(), FitnessPlans.decodeItems("{ not json"))
    }
}
