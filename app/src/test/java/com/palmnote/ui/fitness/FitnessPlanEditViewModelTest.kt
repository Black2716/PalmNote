package com.palmnote.ui.fitness

import com.palmnote.data.db.entity.FitnessTemplate
import com.palmnote.domain.model.FitnessPlanItem
import com.palmnote.domain.repository.FitnessRepository
import com.palmnote.domain.repository.FitnessStats
import com.palmnote.domain.util.FitnessPlans
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 回归测试：编辑与删除应使用原模板，保存不应丢失训练安排。 */
class FitnessPlanEditViewModelTest {

    /**
     * ViewModel 内部用 viewModelScope.launch；换成 Unconfined 测试调度器后，
     * launch 会**立即执行到第一个挂起点**，断言时不必再等。
     * 这比 runBlocking + advanceUntilIdle 更直接：后者需要 TestScope 上下文。
     */
    private val dispatcher = kotlinx.coroutines.test.UnconfinedTestDispatcher()

    @org.junit.Before
    fun setUp() {
        kotlinx.coroutines.Dispatchers.setMain(dispatcher)
    }

    @org.junit.After
    fun tearDown() {
        kotlinx.coroutines.Dispatchers.resetMain()
    }

    /** 只记录调用的假仓储：本测试不关心落库细节。 */
    private class FakeRepo(seed: FitnessTemplate?) : FitnessRepository {
        val saved = mutableListOf<FitnessTemplate>()
        var saveBarrier: CompletableDeferred<Unit>? = null
        var saveFailure: Exception? = null
        val deleted = mutableListOf<Long>()
        private val templates = MutableStateFlow(seed?.let { listOf(it) } ?: emptyList())

        override fun observeTemplate(templateId: Long): Flow<FitnessTemplate?> =
            flowOf(templates.value.firstOrNull { it.id == templateId })

        override suspend fun saveTemplate(template: FitnessTemplate): Long {
            saveFailure?.let { throw it }
            saved += template
            saveBarrier?.await()
            return if (template.id == 0L) 99L else template.id
        }

        override suspend fun deleteTemplate(templateId: Long) {
            deleted += templateId
        }

        override suspend fun updateSetRpe(setId: Long, rpe: String) = Unit

        // 以下为 t17/t21 新增的接口方法。FakeRepo 只服务计划编辑页的测试，
        // 这些方法在该页不会被调用，给最小实现即可。
        override fun observeSessionExerciseLines() =
            kotlinx.coroutines.flow.flowOf(emptyMap<Long, List<com.palmnote.data.db.dao.FitnessSessionExerciseLine>>())

        override suspend fun insertSet(set: com.palmnote.data.db.entity.FitnessSet): Long = 0L

        override suspend fun deleteSet(set: com.palmnote.data.db.entity.FitnessSet): Boolean = false

        override suspend fun moveExercise(sessionId: Long, fromOrder: Int, toOrder: Int) = Unit

        override suspend fun removeExercise(sessionId: Long, orderIndex: Int) = Unit

        override suspend fun updateExerciseRest(sessionId: Long, orderIndex: Int, restSec: Int) = Unit

        override suspend fun hasExercise(sessionId: Long, exerciseId: String): Boolean = false

        override fun observeStatsRange(
            range: com.palmnote.domain.repository.StatsRange,
            anchorDay: Long
        ) = flowOf(
            com.palmnote.domain.repository.FitnessStatsRange(
                range = range,
                totalMinutes = 0,
                totalVolumeKg = 0f,
                trainedDays = 0,
                sessionCount = 0,
                dailyMinutes = emptyMap(),
                fromDay = anchorDay,
                toDay = anchorDay
            )
        )

        // 其余成员与本测试无关
        override fun observeActiveSession() = flowOf(null)
        override fun observeSessionsBetween(fromDay: Long, toDay: Long) =
            flowOf(emptyList<com.palmnote.domain.model.FitnessSessionSummary>())
        override fun observeAllSessions() = flowOf(emptyList<com.palmnote.domain.model.FitnessSessionSummary>())
        override fun observeTrainedDays() = flowOf(emptySet<Long>())
        override fun observeTemplates(): Flow<List<FitnessTemplate>> = templates
        override fun observeStats() = flowOf(FitnessStats())
        override fun observeDetail(sessionId: Long) = flowOf(null)
        override fun observeLastPerformances(sessionId: Long) =
            flowOf(emptyMap<String, com.palmnote.domain.repository.FitnessLastPerformanceView>())
        override fun observeSessionReport(sessionId: Long) =
            flowOf(null as com.palmnote.domain.repository.FitnessSessionReport?)
        override fun observeExerciseHistory(exerciseId: String) =
            flowOf(com.palmnote.domain.repository.FitnessExerciseHistory(exerciseId, emptyList()))
        override suspend fun startSession(
            dateEpochDay: Long, title: String, items: List<FitnessPlanItem>,
            templateId: Long?, recomputeWeights: Boolean
        ) = 1L
        override suspend fun finishSession(sessionId: Long) = Unit
        override suspend fun deleteSession(sessionId: Long) = Unit
        override suspend fun updateSet(
            setId: Long, weightKg: Float, reps: Int, durationSec: Int,
            done: Boolean, followSameExercise: Boolean
        ) = Unit
        override suspend fun appendExercise(sessionId: Long, item: FitnessPlanItem) = Unit
        override suspend fun ensureBuiltInTemplates() = Unit
        override suspend fun createPlanBatch(templates: List<FitnessTemplate>) =
            templates.mapIndexed { i, _ -> (i + 1).toLong() }
        override fun observeWeights() = flowOf(emptyList<com.palmnote.data.db.entity.FitnessWeight>())
        override fun observeLatestWeight() = flowOf(null)
        override suspend fun upsertWeight(epochDay: Long, weightKg: Float, note: String) = Unit
        override suspend fun deleteWeight(id: Long) = Unit
        override fun observeEstimationProfile() = flowOf(FitnessPlans.Profile())
        override suspend fun setExperienced(value: Boolean) = Unit
    }

    private fun seed() = FitnessTemplate(
        id = 42L,
        name = "推 · 胸肩三头",
        subtitle = "上胸",
        weekday = 1,
        itemsJson = FitnessPlans.encodeItems(
            listOf(
                FitnessPlanItem(
                    exerciseId = "0025", exerciseName = "杠铃平板卧推",
                    partKey = "chest", sets = 3, reps = 8
                )
            )
        ),
        generated = true,
        sortOrder = 20,
        createdAt = 1234L
    )

    @Test
    fun deleteUsesRealIdNotZero() = runBlocking {
        val repo = FakeRepo(seed())
        val vm = FitnessPlanEditViewModel(repo)
        vm.bind(42L)
        var deleted = false
        vm.delete { deleted = true }

        // 关键断言：必须真的带着 42 去删。
        // 早期实现读 draft.templateId（恒 0）→ 直接 return，界面完全没反应。
        assertEquals("删除应把真实模板 id 传给仓储", listOf(42L), repo.deleted)
        assertTrue("删除后应回调", deleted)
    }

    @Test
    fun deleteOnNewPlanDoesNothing() = runBlocking {
        val repo = FakeRepo(null)
        val vm = FitnessPlanEditViewModel(repo)
        vm.bind(0L)
        var deleted = false
        vm.delete { deleted = true }
        assertTrue("新建页没有可删的东西", repo.deleted.isEmpty())
        assertTrue("不应回调", !deleted)
    }

    @Test
    fun editingExistingPlanPreservesScheduleAndMetadata() = runBlocking {
        val original = seed()
        val repo = FakeRepo(original)
        val vm = FitnessPlanEditViewModel(repo)
        vm.bind(original.id)
        val job = launch { vm.state.collect { } }
        kotlinx.coroutines.yield()

        vm.updateSets(0, 5)
        vm.updateName("Updated plan")
        vm.save {}
        kotlinx.coroutines.yield()
        job.cancel()

        val updatedItems = FitnessPlans.decodeItems(original.itemsJson).map { it.copy(sets = 5) }
        assertEquals(
            original.copy(name = "Updated plan", itemsJson = FitnessPlans.encodeItems(updatedItems)),
            repo.saved.single()
        )
    }

    @Test
    fun repeatedSaveWhileInsertIsInFlightOnlyWritesOnce() = runBlocking {
        val repo = FakeRepo(null).apply { saveBarrier = CompletableDeferred() }
        val vm = FitnessPlanEditViewModel(repo)
        val collector = launch { vm.state.collect { } }
        kotlinx.coroutines.yield()
        vm.updateName("New plan")
        vm.addExercise("0025")
        var callbacks = 0

        vm.save { callbacks++ }
        vm.save { callbacks++ }

        assertEquals("重复点击不能重复插入", 1, repo.saved.size)
        assertTrue(vm.isSaving.value)
        repo.saveBarrier?.complete(Unit)
        kotlinx.coroutines.yield()
        assertEquals(1, callbacks)
        assertTrue("成功回调导航前保持防重入状态", vm.isSaving.value)
        collector.cancel()
    }

    @Test
    fun failedSaveRestoresButtonAndExposesRetryFeedback() = runBlocking {
        val repo = FakeRepo(null).apply { saveFailure = IllegalStateException("disk full") }
        val vm = FitnessPlanEditViewModel(repo)
        val collector = launch { vm.state.collect { } }
        kotlinx.coroutines.yield()
        vm.updateName("New plan")
        vm.addExercise("0025")

        vm.save {}

        assertTrue(!vm.isSaving.value)
        assertTrue(vm.hasOperationFailed.value)
        vm.consumeOperationFailure()
        assertTrue(!vm.hasOperationFailed.value)
        collector.cancel()
    }


    @Test
    fun addingSameExerciseTwiceKeepsOnlyOneNewPlanItem() = runBlocking {
        val vm = FitnessPlanEditViewModel(FakeRepo(null))
        val collector = launch { vm.state.collect { } }
        kotlinx.coroutines.yield()
        vm.updateName("New plan")

        assertTrue(vm.addExercise("0025"))
        assertTrue("重复动作不能再次添加", !vm.addExercise("0025"))

        assertEquals(listOf("0025"), vm.state.value.items.map { it.exerciseId })
        collector.cancel()
    }

    @Test
    fun legacyDuplicateItemsRemainEditableAndAreSavedIndependently() = runBlocking {
        val first = FitnessPlans.decodeItems(seed().itemsJson).single().copy(sets = 3)
        val second = first.copy(sets = 5, reps = 10)
        val legacy = seed().copy(itemsJson = FitnessPlans.encodeItems(listOf(first, second)))
        val repo = FakeRepo(legacy)
        val vm = FitnessPlanEditViewModel(repo)
        vm.bind(legacy.id)
        val collector = launch { vm.state.collect { } }
        kotlinx.coroutines.yield()

        assertEquals("旧计划里的重复动作必须完整显示", listOf(first, second), vm.state.value.items)
        assertTrue("已存在重复动作仍不可新增同一动作", !vm.addExercise(first.exerciseId))
        vm.updateSets(0, 4)
        vm.removeItem(1)
        vm.save {}
        kotlinx.coroutines.yield()
        collector.cancel()

        assertEquals(listOf(first.copy(sets = 4)), FitnessPlans.decodeItems(repo.saved.single().itemsJson))
        assertEquals(legacy.weekday, repo.saved.single().weekday)
        assertEquals(legacy.generated, repo.saved.single().generated)
        assertEquals(legacy.sortOrder, repo.saved.single().sortOrder)
    }

    @Test
    fun newPlanIsUnscheduledByDefault() = runBlocking {
        val repo = FakeRepo(null)
        val vm = FitnessPlanEditViewModel(repo)
        val job = launch { vm.state.collect { } }
        kotlinx.coroutines.yield()

        vm.updateName("New plan")
        vm.addExercise("0025")
        vm.save {}
        kotlinx.coroutines.yield()
        job.cancel()

        val saved = repo.saved.single()
        assertEquals(0L, saved.id)
        assertEquals(0, saved.weekday)
        assertEquals("0025", FitnessPlans.decodeItems(saved.itemsJson).single().exerciseId)
    }
}
