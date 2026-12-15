package com.palmnote.domain.util

import com.palmnote.domain.model.FitnessPart
import com.palmnote.domain.model.FitnessPlanItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import org.junit.Test

/** 计划偏好与个人档案共同决定计划；偏好本身不再携带个人档案字段。 */
class FitnessWizardTest {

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

    @Test
    fun plannedItemsPersistSelectedGoalIncludingStretch() {
        for (goal in FitnessWizard.Goal.entries) {
            val items = FitnessWizard.plan(FitnessWizard.Answers(3, goal = goal))
                .flatMap { it.items }
            assertTrue("计划应包含动作", items.isNotEmpty())
            assertTrue("每个动作项都应保存所选目标 ${goal.key}", items.all { it.goalKey == goal.key })
        }
    }

    @Test
    fun legacyPlanItemJsonDefaultsMissingGoalKeyToNull() {
        val legacyJson = """{"exerciseId":"bench_press","exerciseName":"卧推","partKey":"chest","sets":3}"""

        val item = Json.decodeFromString<FitnessPlanItem>(legacyJson)
        val decodedTemplateItems = FitnessPlans.decodeItems("[$legacyJson]")

        assertEquals("旧 JSON 缺少目标元数据时应兼容为 null", null, item.goalKey)
        assertEquals("旧计划模板经生产解码器读取后应保留动作", 1, decodedTemplateItems.size)
        assertEquals("旧计划模板经生产解码器读取后应沿用 null 目标", null, decodedTemplateItems.single().goalKey)
    }

    @Test
    fun strengthGoalLowersReps() {
        val base = FitnessWizard.plan(FitnessWizard.Answers(3, FitnessWizard.Goal.HYPERTROPHY))
        val strength = FitnessWizard.plan(FitnessWizard.Answers(3, FitnessWizard.Goal.STRENGTH))
        val baseReps = base.flatMap { it.items }.filter { it.durationSec == 0 }.map { it.reps }
        val strReps = strength.flatMap { it.items }.filter { it.durationSec == 0 }.map { it.reps }

        assertNotEquals("换目标后次数分布必须不同（否则目标没生效）", baseReps, strReps)
        assertTrue("力量目标不应留下 9–10 次的中间档，实际：$strReps", strReps.none { it in 9..10 })
    }

    @Test
    fun fatLossGoalRaisesRepsButCapped() {
        val items = FitnessWizard.plan(FitnessWizard.Answers(3, FitnessWizard.Goal.FAT_LOSS))
            .flatMap { it.items }.filter { it.durationSec == 0 }
        assertTrue("减脂不应出现超过 15 次", items.all { it.reps <= 15 })
    }

    @Test
    fun hypertrophyKeepsPoolReps() {
        val items = FitnessWizard.plan(FitnessWizard.Answers(3, FitnessWizard.Goal.HYPERTROPHY))
            .flatMap { it.items }.filter { it.durationSec == 0 }
        assertTrue(items.isNotEmpty())
        assertTrue("增肌不应产生 0 次动作", items.all { it.reps > 0 })
    }

    @Test
    fun samePreferencesUseDifferentProfilesForStartingWeights() {
        val preferences = FitnessWizard.Answers(daysPerWeek = 3)
        val beginner = FitnessWizard.plan(
            preferences,
            FitnessPlans.Profile(experience = FitnessPlans.Experience.BEGINNER)
        )
        val advanced = FitnessWizard.plan(
            preferences,
            FitnessPlans.Profile(experience = FitnessPlans.Experience.ADVANCED)
        )

        val beginnerWeights = beginner.flatMap { it.items }
            .filter { it.startWeightKg > 0f }
            .map { it.exerciseId to it.startWeightKg }
        val advancedWeights = advanced.flatMap { it.items }
            .filter { it.startWeightKg > 0f }
            .map { it.exerciseId to it.startWeightKg }

        assertTrue("测试计划应包含可估算重量的动作", beginnerWeights.isNotEmpty())
        assertNotEquals("相同计划偏好应采用传入档案计算起始重量", beginnerWeights, advancedWeights)
    }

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
