package com.palmnote.data

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.palmnote.data.db.AppDatabase
import com.palmnote.data.db.dao.LIFE_DEMO_META
import com.palmnote.data.db.entity.LifeItem
import com.palmnote.data.db.entity.LifeTemplate
import com.palmnote.data.datastore.PreferencesManager
import com.palmnote.data.event.EventBusImpl
import com.palmnote.data.repository.LifeItemRepositoryImpl
import com.palmnote.data.repository.LifeTemplateRepositoryImpl
import com.palmnote.domain.repository.LifeItemRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class)
class UserPlanCleanupTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: LifeItemRepositoryImpl
    private var todoTemplateId: Long = 0L
    private var otherTemplateId: Long = 0L

    private val prefs by lazy {
        context.getSharedPreferences("user_plan_imports", Context.MODE_PRIVATE)
    }

    @Before
    fun setUp() = runBlocking {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        prefs.edit().clear().putBoolean(KEY_IMPORTED, true).commit()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        todoTemplateId = database.lifeTemplateDao().insertTemplate(template("待办"))
        otherTemplateId = database.lifeTemplateDao().insertTemplate(template("其它模板"))
        val templateRepository = LifeTemplateRepositoryImpl(
            database.lifeTemplateDao(), database.lifeItemDao(), database.fieldValueDao(),
            database.lifeRecycleBinDao(), database
        )
        repository = LifeItemRepositoryImpl(
            database.lifeItemDao(), database.fieldValueDao(), database, templateRepository,
            PreferencesManager(context, CoroutineScope(Dispatchers.IO)), EventBusImpl(),
            database.lifeRecycleBinDao()
        )
    }

    @After
    fun tearDown() {
        database.close()
        prefs.edit().clear().commit()
    }

    @Test
    fun `recycles only corroborated imports`() = runBlocking {
        val fixture = insertCorroboratedBatchAndLookalikes()

        assertNotNull("ambiguous clones must keep cleanup pending", attemptCleanup())
        val remainingIds = database.lifeItemDao().getAllItemsIncludingHidden().first().map { it.id }.toSet()
        assertEquals(setOf(fixture.manualCloneId) + fixture.protectedIds, remainingIds)
        val snapshots = database.lifeRecycleBinDao().getTopLevel().first()
        assertEquals(fixture.importedIds, snapshots.map { it.originalId }.toSet())
        assertFalse(prefs.getBoolean(KEY_REMOVED, false))
        assertEquals(
            fixture.pendingIds.sorted().joinToString(","),
            prefs.getString(KEY_PENDING_IDS, null)
        )

        // Restoring an imported row must not make a later cleanup delete it again.
        val snapshot = snapshots.first { it.originalId == fixture.importedIds.first() }
        repository.restoreRecycled(snapshot.id)
        assertNotNull("the tracked ambiguous row remains pending", attemptCleanup())
        assertNotNull(database.lifeItemDao().getItemById(fixture.importedIds.first()))
        assertEquals(1, database.lifeRecycleBinDao().getTopLevel().first().size)
    }

    private suspend fun insertCorroboratedBatchAndLookalikes(): CleanupFixture {
        val plans = originalPlans()
        val first = plans[0]
        val base = 1_700_000_000_000L
        val importedIds = setOf(
            insertPlan(first, base, PlanOptions(status = "COMPLETED", doneTasks = true)),
            insertPlan(plans[1], base)
        )
        val manualCloneId = insertPlan(first, base + 50_000L)
        val wrongDateId = insertPlan(first, base + 200_000L, PlanOptions(date = first.date.plusDays(1)))
        val wrongTasksId = insertPlan(first, base + 300_000L, PlanOptions(tasks = first.tasks + "手动任务"))
        val wrongTemplateId = insertPlan(first, base + 400_000L, PlanOptions(templateId = otherTemplateId))
        val wrongIndexId = insertPlan(first, base + 500_000L, PlanOptions(sortOrder = first.index + 1))
        val demoId = insertPlan(first, base, PlanOptions(meta = LIFE_DEMO_META))
        val sampleId = insertPlan(first, base, PlanOptions(isSeedSample = true))
        val parentId = database.lifeItemDao().insertItem(
            LifeItem(templateId = todoTemplateId, title = "手动父条目", fieldsData = "{}")
        )
        val childId = insertPlan(first, base, PlanOptions(parentId = parentId))
        val protectedIds = setOf(
            wrongDateId, wrongTasksId, wrongTemplateId, wrongIndexId, demoId, sampleId, parentId, childId
        )
        val pendingIds = setOf(manualCloneId, wrongDateId, wrongTasksId, wrongIndexId)
        return CleanupFixture(importedIds, manualCloneId, protectedIds, pendingIds)
    }

    private suspend fun attemptCleanup(): IllegalStateException? = try {
        UserPlanCleanup.removeImportedIfNeeded(context, database, repository)
        null
    } catch (error: IllegalStateException) {
        error
    }

    private data class CleanupFixture(
        val importedIds: Set<Long>,
        val manualCloneId: Long,
        val protectedIds: Set<Long>,
        val pendingIds: Set<Long>
    )

    @Test
    fun `keeps an edited legacy import tracked and does not complete the cleanup`() = runBlocking {
        val plans = originalPlans().take(2)
        val base = 1_719_000_000_000L
        val untouchedId = insertPlan(plans[0], base)
        val editedId = insertPlan(plans[1], base)
        val edited = requireNotNull(database.lifeItemDao().getItemById(editedId))

        // Model a user editing the title after the legacy importer wrote its index/timestamp pair.
        database.lifeItemDao().updateItem(
            id = edited.id,
            title = "我自己改过的计划名",
            fieldsData = edited.fieldsData,
            status = edited.status,
            note = edited.note,
            sortOrder = edited.sortOrder,
            isFavorite = edited.isFavorite,
            dueDate = edited.dueDate,
            dueTime = edited.dueTime,
            recurring = edited.recurring,
            recurringEndType = edited.recurringEndType,
            recurringEndCount = edited.recurringEndCount,
            recurringEndDate = edited.recurringEndDate,
            parentId = edited.parentId,
            remindAt = edited.remindAt,
            meta = edited.meta
        )

        var cleanupFailure: IllegalStateException? = null
        try {
            UserPlanCleanup.removeImportedIfNeeded(context, database, repository)
        } catch (error: IllegalStateException) {
            cleanupFailure = error
        }

        assertNotNull("an edited row must be reported as unresolved", cleanupFailure)
        assertTrue("the independently verified original row may be recycled", database.lifeItemDao().getItemById(untouchedId) == null)
        assertNotNull("the edited row must never be deleted by a fuzzy match", database.lifeItemDao().getItemById(editedId))
        assertEquals(setOf(untouchedId), database.lifeRecycleBinDao().getTopLevel().first().map { it.originalId }.toSet())
        assertFalse("unresolved candidates must not complete the migration", prefs.getBoolean(KEY_REMOVED, false))
        assertEquals(editedId.toString(), prefs.getString(KEY_PENDING_IDS, null))

        // The pending ID survives later launches even though deleting the verified sibling removed
        // the batch corroboration. Only explicit user resolution lets the migration complete.
        cleanupFailure = null
        try {
            UserPlanCleanup.removeImportedIfNeeded(context, database, repository)
        } catch (error: IllegalStateException) {
            cleanupFailure = error
        }
        assertNotNull(cleanupFailure)
        assertNotNull(database.lifeItemDao().getItemById(editedId))
        assertEquals(editedId.toString(), prefs.getString(KEY_PENDING_IDS, null))

        database.lifeItemDao().deleteItem(editedId)
        assertEquals(0, UserPlanCleanup.removeImportedIfNeeded(context, database, repository))
        assertTrue(prefs.getBoolean(KEY_REMOVED, false))
        assertFalse(prefs.contains(KEY_PENDING_IDS))
    }

    @Test
    fun `uses the legacy import marker to track a same-title row with an edited checklist`() = runBlocking {
        val plan = originalPlans().first()
        val importedId = insertPlan(plan, 1_719_500_000_000L)
        val imported = requireNotNull(database.lifeItemDao().getItemById(importedId))
        val editedChecklist = JSONObject().put("v", 1).put("items", JSONArray().apply {
            (plan.tasks + "我后来添加的任务").forEach { task ->
                put(JSONObject().put("text", task).put("done", false))
            }
        }).toString()
        val editedFields = JSONObject(imported.fieldsData).put("subtasks", editedChecklist).toString()
        database.lifeItemDao().updateFieldsData(importedId, editedFields)

        var cleanupFailure: IllegalStateException? = null
        try {
            UserPlanCleanup.removeImportedIfNeeded(context, database, repository)
        } catch (error: IllegalStateException) {
            cleanupFailure = error
        }

        assertNotNull("the batch import marker should keep an edited same-title row reviewable", cleanupFailure)
        assertNotNull(database.lifeItemDao().getItemById(importedId))
        assertTrue(database.lifeRecycleBinDao().getTopLevel().first().isEmpty())
        assertFalse(prefs.getBoolean(KEY_REMOVED, false))
        assertEquals(importedId.toString(), prefs.getString(KEY_PENDING_IDS, null))
    }

    @Test
    fun `matches legacy rows whose execution dueDate was never mirrored`() = runBlocking {
        val plans = originalPlans()
        val base = 1_730_000_000_000L
        val firstId = insertPlan(plans[0], base, PlanOptions(dueDateMissing = true))
        val secondId = insertPlan(plans[1], base, PlanOptions(dueDateMissing = true))

        assertEquals(2, UserPlanCleanup.removeImportedIfNeeded(context, database, repository))
        assertTrue(database.lifeItemDao().getItemById(firstId) == null)
        assertTrue(database.lifeItemDao().getItemById(secondId) == null)
    }

    @Test
    fun `does not touch fresh data and respects a completed cleanup marker`() = runBlocking {
        val first = originalPlans()[0]
        val base = 1_710_000_000_000L
        prefs.edit().remove(KEY_IMPORTED).commit()

        assertEquals(0, UserPlanCleanup.removeImportedIfNeeded(context, database, repository))
        assertTrue(prefs.getBoolean(KEY_REMOVED, false))
        assertTrue(database.lifeItemDao().getAllItemsIncludingHidden().first().isEmpty())

        val firstId = insertPlan(first, base)
        val secondId = insertPlan(originalPlans()[1], base)
        prefs.edit().putBoolean(KEY_IMPORTED, true).putBoolean(KEY_REMOVED, true).commit()
        assertEquals(0, UserPlanCleanup.removeImportedIfNeeded(context, database, repository))
        assertEquals(2, database.lifeItemDao().getAllItemsIncludingHidden().first().size)
        assertEquals(0, database.lifeRecycleBinDao().getTopLevel().first().size)
    }

    @Test
    fun `cleans a corroborated partial import even if legacy completion marker was not saved`() = runBlocking {
        val plans = originalPlans().take(2)
        val base = 1_715_000_000_000L
        val ids = plans.map { insertPlan(it, base) }.toSet()
        prefs.edit().remove(KEY_IMPORTED).commit()

        assertEquals(2, UserPlanCleanup.removeImportedIfNeeded(context, database, repository))
        assertTrue(ids.all { database.lifeItemDao().getItemById(it) == null })
        assertTrue(prefs.getBoolean(KEY_REMOVED, false))
    }

    @Test
    fun `cleans a single imported row when its legacy importer marker and full fingerprint match`() = runBlocking {
        val plan = originalPlans().first()
        val importedId = insertPlan(plan, 1_716_000_000_000L)

        assertEquals(1, UserPlanCleanup.removeImportedIfNeeded(context, database, repository))
        assertTrue(database.lifeItemDao().getItemById(importedId) == null)
        assertEquals(importedId, database.lifeRecycleBinDao().getTopLevel().first().single().originalId)
        assertTrue(prefs.getBoolean(KEY_REMOVED, false))
    }

    @Test
    fun `leaves an uncorroborated singleton pending instead of permanently marking it complete`() = runBlocking {
        val plan = originalPlans().first()
        val candidateId = insertPlan(plan, 1_716_500_000_000L)
        prefs.edit().remove(KEY_IMPORTED).commit()

        var failure: IllegalStateException? = null
        try {
            UserPlanCleanup.removeImportedIfNeeded(context, database, repository)
        } catch (error: IllegalStateException) {
            failure = error
        }
        assertNotNull("an uncorroborated singleton must remain visibly pending", failure)
        assertNotNull(database.lifeItemDao().getItemById(candidateId))
        assertTrue(database.lifeRecycleBinDao().getTopLevel().first().isEmpty())
        assertFalse(prefs.getBoolean(KEY_REMOVED, false))
    }

    @Test
    fun `only searches the first visible todo template used by the old importer`() = runBlocking {
        val plans = originalPlans().take(3)
        val secondVisibleTodoId = database.lifeTemplateDao().insertTemplate(template("待办").copy(sortOrder = 1))
        val hiddenTodoId = database.lifeTemplateDao().insertTemplate(template("待办", isHidden = true))
        val base = 1_717_000_000_000L
        val importedId = insertPlan(plans[0], base)
        val secondVisibleId = insertPlan(plans[1], base, PlanOptions(templateId = secondVisibleTodoId))
        val hiddenId = insertPlan(plans[2], base, PlanOptions(templateId = hiddenTodoId))

        assertEquals(1, UserPlanCleanup.removeImportedIfNeeded(context, database, repository))
        val remainingIds = database.lifeItemDao().getAllItemsIncludingHidden().first().map { it.id }.toSet()
        assertEquals(setOf(secondVisibleId, hiddenId), remainingIds)
        assertTrue(database.lifeItemDao().getItemById(importedId) == null)
    }

    @Test
    fun `failed marker commit rolls back deletions and leaves cleanup safely retryable`() = runBlocking {
        val plan = originalPlans().first()
        val importedId = insertPlan(plan, 1_718_000_000_000L)
        val failingContext = mockk<Context>()
        val failingPrefs = mockk<SharedPreferences>()
        val failingEditor = mockk<SharedPreferences.Editor>()
        // One attempt has two commits: marker write, then clearing that marker after rollback.
        // A safe retry adds a third successful marker write.
        val commitResults = listOf(false, true, true)
        var commitCalls = 0
        var removedMarker = false
        var pendingRemovedMarker: Boolean? = null
        every { failingContext.assets } returns context.assets
        every { failingContext.getSharedPreferences("user_plan_imports", Context.MODE_PRIVATE) } returns failingPrefs
        every { failingPrefs.getBoolean(KEY_REMOVED, false) } answers { removedMarker }
        every { failingPrefs.getBoolean(KEY_IMPORTED, false) } returns true
        every { failingPrefs.getString(KEY_PENDING_IDS, null) } returns null
        every { failingPrefs.edit() } returns failingEditor
        every { failingEditor.putBoolean(KEY_REMOVED, true) } answers {
            pendingRemovedMarker = true
            failingEditor
        }
        every { failingEditor.remove(KEY_REMOVED) } answers {
            pendingRemovedMarker = false
            failingEditor
        }
        every { failingEditor.remove(KEY_PENDING_IDS) } returns failingEditor
        every { failingEditor.commit() } answers {
            val result = commitResults.getOrNull(commitCalls)
                ?: throw AssertionError("Unexpected SharedPreferences.Editor.commit() call #${commitCalls + 1}")
            commitCalls++
            // Android may expose a failed commit's in-memory change, so model that conservatively.
            pendingRemovedMarker?.let { removedMarker = it }
            pendingRemovedMarker = null
            result
        }

        var failure: IllegalStateException? = null
        try {
            UserPlanCleanup.removeImportedIfNeeded(failingContext, database, repository)
        } catch (error: IllegalStateException) {
            failure = error
        }

        assertNotNull("a failed completion-marker commit must not report success", failure)
        verify(exactly = 2) { failingEditor.commit() }
        assertFalse("the in-memory marker must be cleared after rollback", removedMarker)
        assertNotNull(database.lifeItemDao().getItemById(importedId))
        assertTrue(database.lifeRecycleBinDao().getTopLevel().first().isEmpty())
        assertFalse(prefs.getBoolean(KEY_REMOVED, false))

        // A later startup can retry against the same preferences; the failed attempt left the source row intact.
        assertEquals(1, UserPlanCleanup.removeImportedIfNeeded(failingContext, database, repository))
        verify(exactly = 3) { failingEditor.commit() }
        assertTrue(database.lifeItemDao().getItemById(importedId) == null)
        assertTrue(removedMarker)
    }

    @Test
    fun `rolls back a multi-row cleanup and does not mark it complete when deletion fails`() = runBlocking {
        val plans = originalPlans().take(2)
        val base = 1_720_000_000_000L
        val candidateIds = plans.map { insertPlan(it, base) }.toSet()
        var deleteCalls = 0
        val failingRepository = object : LifeItemRepository by repository {
            override suspend fun delete(id: Long) {
                deleteCalls++
                if (deleteCalls == 2) error("injected second-delete failure")
                repository.delete(id)
            }
        }

        var failure: IllegalStateException? = null
        try {
            UserPlanCleanup.removeImportedIfNeeded(context, database, failingRepository)
        } catch (error: IllegalStateException) {
            failure = error
        }

        assertNotNull("the injected repository failure should escape cleanup", failure)
        assertEquals("both corroborating candidates must be attempted", 2, deleteCalls)
        assertEquals(candidateIds, database.lifeItemDao().getAllItemsIncludingHidden().first().map { it.id }.toSet())
        assertTrue(database.lifeRecycleBinDao().getTopLevel().first().isEmpty())
        assertFalse("failed cleanup must remain retryable", prefs.getBoolean(KEY_REMOVED, false))
    }

    private suspend fun insertPlan(
        plan: ManifestPlan,
        batchBase: Long,
        options: PlanOptions = PlanOptions()
    ): Long {
        val date = options.date ?: plan.date
        val dueDate = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val subtasks = JSONObject().put("v", 1).put("items", JSONArray().apply {
            (options.tasks ?: plan.tasks).forEach { task ->
                put(JSONObject().put("text", task).put("done", options.doneTasks))
            }
        }).toString()
        val fieldsData = JSONObject().put("deadline", dueDate).put("subtasks", subtasks).toString()
        return database.lifeItemDao().insertItem(
            LifeItem(
                templateId = options.templateId ?: todoTemplateId,
                title = plan.title,
                fieldsData = fieldsData,
                status = options.status,
                dueDate = dueDate.takeUnless { options.dueDateMissing },
                createdAt = batchBase + plan.index,
                updatedAt = batchBase + plan.index,
                sortOrder = options.sortOrder ?: plan.index,
                meta = options.meta,
                isSeedSample = options.isSeedSample,
                parentId = options.parentId
            )
        )
    }

    private fun originalPlans(): List<ManifestPlan> {
        val manifest = context.assets.open(ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val array = JSONArray(manifest)
        val seenTitles = mutableSetOf<String>()
        return (0 until array.length()).mapNotNull { index ->
            val plan = array.getJSONObject(index)
            val title = plan.getString("title")
            if (!seenTitles.add(title)) return@mapNotNull null
            ManifestPlan(
                index = index,
                title = title,
                date = LocalDate.parse(plan.getString("date")),
                tasks = plan.getJSONArray("tasks").let { tasks ->
                    (0 until tasks.length()).map(tasks::getString)
                }
            )
        }
    }

    private fun template(name: String, isHidden: Boolean = false) = LifeTemplate(
        name = name,
        category = "计划",
        icon = "checklist",
        color = "#0891B2",
        fieldsConfig = "[]",
        layoutType = "card",
        availableLayouts = "[]",
        statusFlowConfig = "{}",
        linkConfig = "{}",
        isHidden = isHidden
    )

    private data class ManifestPlan(
        val index: Int,
        val title: String,
        val date: LocalDate,
        val tasks: List<String>
    )

    private data class PlanOptions(
        val templateId: Long? = null,
        val status: String = "ACTIVE",
        val date: LocalDate? = null,
        val tasks: List<String>? = null,
        val sortOrder: Int? = null,
        val doneTasks: Boolean = false,
        val meta: String? = null,
        val isSeedSample: Boolean = false,
        val parentId: Long? = null,
        val dueDateMissing: Boolean = false
    )

    private companion object {
        const val ASSET = "personal_life_plans.json"
        const val KEY_IMPORTED = "daily_and_fitness_v1"
        const val KEY_REMOVED = "daily_and_fitness_v1_removed"
        const val KEY_PENDING_IDS = "daily_and_fitness_v1_cleanup_pending_ids"
    }
}
