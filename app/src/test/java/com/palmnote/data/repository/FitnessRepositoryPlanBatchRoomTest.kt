package com.palmnote.data.repository

import android.app.Application
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.palmnote.data.db.AppDatabase
import com.palmnote.data.db.entity.FitnessTemplate
import com.palmnote.data.datastore.FitnessProfilePrefs
import com.palmnote.data.datastore.PreferencesManager
import com.palmnote.domain.model.FitnessPlanItem
import com.palmnote.domain.util.FitnessPlans
import com.palmnote.domain.util.FitnessWizard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 计划向导批量替换的原子性验收：生产 Repository 跑在真实 in-memory Room 上，
 * 用 SQLite trigger 在批量插入中途制造失败，验证之前删除的生成计划会随事务回滚。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class)
class FitnessRepositoryPlanBatchRoomTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: FitnessRepositoryImpl
    private lateinit var preferences: PreferencesManager

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        preferences = PreferencesManager(context, CoroutineScope(Dispatchers.IO))
        repository = FitnessRepositoryImpl(
            db.fitnessSessionDao(),
            db.fitnessTemplateDao(),
            db.fitnessWeightDao(),
            preferences,
            db
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `体重估算依据优先使用手动覆盖而不是最近记录`() = runBlocking {
        db.fitnessWeightDao().upsert(
            com.palmnote.data.db.entity.FitnessWeight(epochDay = 20_000L, weightKg = 65f)
        )
        preferences.setFitnessProfile(FitnessProfilePrefs(bodyWeightKg = 80f))

        val profile = repository.observeEstimationProfile().first()

        assertEquals(80f, profile.bodyWeightKg, 0.001f)
    }

    @Test
    fun `三档新手经验用于实际开练和体重页估算画像`() = runBlocking {
        db.fitnessWeightDao().upsert(
            com.palmnote.data.db.entity.FitnessWeight(epochDay = 20_000L, weightKg = 65f)
        )
        preferences.setFitnessProfile(
            FitnessProfilePrefs(
                genderKey = "female",
                age = 45,
                pushUpLevelKey = "0_5",
                bodyWeightKg = 80f
            )
        )
        preferences.setFitnessExperience("beginner")

        val estimateProfile = repository.observeEstimationProfile().first()
        assertEquals(80f, estimateProfile.bodyWeightKg, 0.001f)
        assertEquals(FitnessPlans.Gender.FEMALE, estimateProfile.gender)
        assertEquals(45, estimateProfile.age)
        assertEquals(FitnessPlans.PushUpLevel.L0_5, estimateProfile.pushUpLevel)
        assertEquals(FitnessPlans.Experience.BEGINNER, estimateProfile.experience)
        assertEquals(false, estimateProfile.experienced)

        val sessionId = repository.startSession(
            dateEpochDay = 20_001L,
            title = "新手估算验证",
            items = listOf(
                FitnessPlanItem(
                    exerciseId = "0025",
                    exerciseName = "杠铃平板卧推",
                    partKey = "chest",
                    sets = 1,
                    reps = 8
                )
            ),
            templateId = null,
            recomputeWeights = true
        )
        val actualWeight = db.fitnessSessionDao().observeSets(sessionId).first().single().weightKg
        val expectedWeight = FitnessPlans.estimateWeight("0025", estimateProfile)
        assertEquals(expectedWeight, actualWeight, 0.001f)
        assertEquals(
            false,
            actualWeight == FitnessPlans.estimateWeight(
                "0025",
                estimateProfile.copy(experience = FitnessPlans.Experience.INTERMEDIATE)
            )
        )
    }

    @Test
    fun `计划预览的目标重量与相同画像下实际开练一致`() = runBlocking {
        val profile = repository.observeEstimationProfile().first()
        val day = FitnessWizard.plan(
            FitnessWizard.Answers(daysPerWeek = 3, goal = FitnessWizard.Goal.STRENGTH),
            profile
        ).first()

        val sessionId = repository.startSession(
            dateEpochDay = 20_009L,
            title = day.name,
            items = day.items,
            templateId = 1L,
            recomputeWeights = true
        )
        val actualSets = db.fitnessSessionDao().observeSets(sessionId).first()
        assertEquals(day.items.sumOf { it.sets }, actualSets.size)
        day.items.forEachIndexed { index, item ->
            val actualWeights = actualSets.filter { it.orderIndex == index }.map { it.weightKg }.distinct()
            assertEquals("${item.exerciseName} 的组重应一致", 1, actualWeights.size)
            assertEquals("${item.exerciseName} 预览/开练重量应一致", item.startWeightKg, actualWeights.single(), 0.001f)
        }
    }

    @Test
    fun `动作目标影响开练重估且旧无目标计划沿用默认目标`() = runBlocking {
        val profile = repository.observeEstimationProfile().first()
        val goals = listOf("strength", "fat_loss", null)
        val actualWeights = goals.mapIndexed { index, goalKey ->
            val sessionId = repository.startSession(
                dateEpochDay = 20_010L + index,
                title = "目标重估验证 $index",
                items = listOf(benchPress(goalKey)),
                templateId = null,
                recomputeWeights = true
            )
            db.fitnessSessionDao().observeSets(sessionId).first().single().weightKg
        }

        val strengthWeight = FitnessPlans.estimateWeight("0025", profile.copy(goal = "strength"))
        val fatLossWeight = FitnessPlans.estimateWeight("0025", profile.copy(goal = "fat_loss"))
        val defaultWeight = FitnessPlans.estimateWeight("0025", profile)

        assertEquals(false, strengthWeight == fatLossWeight)
        assertEquals(strengthWeight, actualWeights[0], 0.001f)
        assertEquals(fatLossWeight, actualWeights[1], 0.001f)
        // 老计划没有目标 metadata，必须保留 Profile 默认目标（hypertrophy）。
        assertEquals(defaultWeight, actualWeights[2], 0.001f)
    }

    @Test
    fun `混合目标 metadata 中动作目标优先且空目标使用 session fallback`() = runBlocking {
        val profile = repository.observeEstimationProfile().first()
        val sessionId = repository.startSession(
            dateEpochDay = 20_020L,
            title = "混合目标 metadata 验证",
            // 第一个有效目标建立 session fallback；显式 fat_loss 仍应覆盖它。
            items = listOf(
                benchPress(goalKey = "strength"),
                benchPress(goalKey = null),
                benchPress(goalKey = "fat_loss")
            ),
            templateId = null,
            recomputeWeights = true
        )

        val actualByOrder = db.fitnessSessionDao().observeSets(sessionId).first()
            .sortedBy { it.orderIndex }
            .map { it.weightKg }
        val strengthWeight = FitnessPlans.estimateWeight("0025", profile.copy(goal = "strength"))
        val fatLossWeight = FitnessPlans.estimateWeight("0025", profile.copy(goal = "fat_loss"))

        assertEquals(false, strengthWeight == fatLossWeight)
        assertEquals(strengthWeight, actualByOrder[0], 0.001f)
        assertEquals(strengthWeight, actualByOrder[1], 0.001f)
        assertEquals(fatLossWeight, actualByOrder[2], 0.001f)
    }

    @Test
    fun `关闭重量重估时保留计划重量即使动作带目标`() = runBlocking {
        val plannedWeight = 17.5f
        val sessionId = repository.startSession(
            dateEpochDay = 20_030L,
            title = "不重估重量验证",
            items = listOf(benchPress(goalKey = "strength").copy(startWeightKg = plannedWeight)),
            templateId = null,
            recomputeWeights = false
        )

        val actualWeight = db.fitnessSessionDao().observeSets(sessionId).first().single().weightKg

        assertEquals(plannedWeight, actualWeight, 0.001f)
    }

    @Test
    fun `批量插入中途失败时旧生成计划和手动计划都保留`() = runBlocking {
        val dao = db.fitnessTemplateDao()
        dao.insert(template(name = "旧生成计划", generated = true))
        dao.insert(template(name = "手动计划"))
        db.openHelper.writableDatabase.execSQL(
            """CREATE TRIGGER fail_fitness_template_insert
                BEFORE INSERT ON fitness_templates
                WHEN NEW.name = '触发失败'
                BEGIN SELECT RAISE(ABORT, 'forced insert failure'); END"""
        )

        try {
            repository.createPlanBatch(
                listOf(
                    template(name = "新计划一"),
                    template(name = "触发失败")
                )
            )
            throw AssertionError("期望批量插入失败")
        } catch (expected: Exception) {
            assertEquals("旧生成计划", dao.observeAll().first().single { it.generated }.name)
            assertEquals(
                setOf("旧生成计划", "手动计划"),
                dao.observeAll().first().map { it.name }.toSet()
            )
        }
    }

    private fun template(name: String, generated: Boolean = false) = FitnessTemplate(
        name = name,
        itemsJson = "[]",
        generated = generated
    )

    private fun benchPress(goalKey: String?) = FitnessPlanItem(
        exerciseId = "0025",
        exerciseName = "杠铃平板卧推",
        partKey = "chest",
        sets = 1,
        reps = 8,
        goalKey = goalKey
    )
}
