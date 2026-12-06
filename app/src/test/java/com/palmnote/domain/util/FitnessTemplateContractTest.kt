package com.palmnote.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 计划与训练记录的关系约束。
 *
 * 这里固定两条**产品决定**，避免日后被当成 bug "修"掉：
 *
 * 1. **内置模板可删**。三套推/拉/腿是首次进入时的起点，不是需要保护的资产；
 *    用户只练自己的计划时，留着用不上的模板就是噪音。删光后向导能重新生成。
 *
 * 2. **训练记录与模板解耦**。历史里的动作名、部位、重量、组数都是**快照**，
 *    直接存在 fitness_sets 里，不靠模板 join 出来。所以删模板不影响历史。
 */
class FitnessTemplateContractTest {

    @Test
    fun builtInTemplatesCoverPushPullLegs() {
        // 播种给用户的是三套盘，不是一两套 —— 这是"起点"的完整性要求
        assertEquals("应有 3 套内置分化", 3, FitnessPlans.builtIns.size)
        assertTrue("应有推日", FitnessPlans.builtIns.any { it.name.startsWith("推") })
        assertTrue("应有拉日", FitnessPlans.builtIns.any { it.name.startsWith("拉") })
        assertTrue("应有腿日", FitnessPlans.builtIns.any { it.name.startsWith("腿") })
    }

    @Test
    fun everyBuiltInIsFullySelfContained() {
        // "可删"的前提是每套模板本身自洽：有名字、有拉伸键、动作能解析出来。
        // 若某个内置模板引用了不存在的动作，删掉它就等于删掉一份坏数据 ——
        // 那不是产品决定，是缺陷。所以这条必须先成立。
        FitnessPlans.builtIns.forEach { builtIn ->
            assertTrue("内置 ${builtIn.name} 缺名称", builtIn.name.isNotBlank())
            assertTrue("内置 ${builtIn.name} 缺拉伸键", builtIn.stretchKey.isNotBlank())
            val items = FitnessPlans.instantiate(builtIn, FitnessPlans.Profile())
            assertEquals(
                "内置 ${builtIn.name} 的动作数应与定义一致",
                builtIn.entries.size,
                items.size
            )
            items.forEach { item ->
                assertTrue("动作 ${item.exerciseId} 未解析出名称", item.exerciseName.isNotBlank())
            }
        }
    }

    @Test
    fun planItemsAreSelfDescribingSnapshots() {
        // 训练记录存的是快照：动作名和部位直接落在 fitness_sets 上，
        // 因此删掉模板后历史仍可读。这里验证"快照字段确实来自动作库本身"，
        // 而不是空串 —— 空串会让删模板后的历史显示成空白行。
        val builtIn = FitnessPlans.builtIns.first()
        val items = FitnessPlans.instantiate(builtIn, FitnessPlans.Profile())
        items.forEach { item ->
            assertTrue("快照缺动作名，删模板后历史会显示空白", item.exerciseName.isNotBlank())
            assertTrue("快照缺部位，删模板后分组会错", item.partKey.isNotBlank())
        }
    }

    @Test
    fun wizardCanRegenerateAfterAllTemplatesDeleted() {
        // "删光了也能重来"是允许内置可删的前提条件之一。
        // 向导不依赖库里已有的模板，只依赖内置定义与动作库。
        val plan = FitnessWizard.plan(FitnessWizard.Answers(daysPerWeek = 3))
        assertEquals("向导应能独立生成 3 天计划", 3, plan.size)
        plan.forEach { day ->
            // items 现在直接挂在 PlannedDay 上（已按场地/目标调好），
            // 不再需要回答 + Profile 二次加工。
            assertTrue("向导生成的 ${day.name} 应有动作", day.items.isNotEmpty())
        }
    }
}
