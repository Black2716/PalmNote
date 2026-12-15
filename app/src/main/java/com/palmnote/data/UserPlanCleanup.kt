package com.palmnote.data

import android.content.Context
import android.content.SharedPreferences
import androidx.room.withTransaction
import com.palmnote.data.db.AppDatabase
import com.palmnote.data.db.dao.LIFE_DEMO_META
import com.palmnote.data.db.entity.LifeItem
import com.palmnote.domain.repository.LifeItemRepository
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Retires the old automatic plan import without clearing unrelated Life records.
 * Only full-fingerprint matches are eligible for recycling. The legacy importer saved no per-row
 * source ID, so edited/ambiguous rows stay pending for retry or user resolution rather than being
 * included in a broader deletion promise.
 */
internal object UserPlanCleanup {
    private const val PREFS = "user_plan_imports"
    private const val KEY_IMPORTED = "daily_and_fitness_v1"
    private const val KEY_REMOVED = "daily_and_fitness_v1_removed"
    private const val KEY_PENDING_IDS = "daily_and_fitness_v1_cleanup_pending_ids"
    // Retained only to identify legacy rows; these plans must never be imported again.
    private const val ASSET = "personal_life_plans.json"

    suspend fun removeImportedIfNeeded(
        context: Context,
        database: AppDatabase,
        repository: LifeItemRepository
    ): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_REMOVED, false)) return 0

        val plans = readOriginalPlans(context).associateBy { it.title }
        val zone = ZoneId.systemDefault()
        val attempt = deleteIdentifiedPlans(database, repository, plans, zone, prefs)

        if (attempt.pendingItemIds.isNotEmpty()) {
            val failure = persistPendingCandidates(prefs, attempt.pendingItemIds)
            if (failure != null) {
                rollbackDeletedPlans(database, repository, attempt.deletedItemIds, failure)
                clearFailedPendingCandidates(prefs, failure)
                throw failure
            }
            error(
                "Legacy plan cleanup has unresolved candidate IDs " +
                    "${attempt.pendingItemIds.sorted().joinToString()}; cleanup remains pending"
            )
        }

        commitRemovalMarkerOrRollback(prefs, database, repository, attempt)
        return attempt.deletedItemIds.size
    }

    private suspend fun deleteIdentifiedPlans(
        database: AppDatabase,
        repository: LifeItemRepository,
        plans: Map<String, ImportedPlan>,
        zone: ZoneId,
        prefs: SharedPreferences
    ): CleanupAttempt = database.withTransaction {
        val inventory = findCandidates(database, plans, zone, prefs)
        val analysis = analyzeCandidates(inventory.exactMatches, plans, prefs)
        analysis.unresolvedItemIds += inventory.suspectedEditedIds

        if (analysis.hasRetryableCandidates) {
            analysis.matches.forEach { analysis.unresolvedItemIds += it.id }
            return@withTransaction CleanupAttempt(
                deletedItemIds = emptyList(),
                pendingItemIds = analysis.unresolvedItemIds.toList()
            )
        }

        // Use the normal deletion path: snapshots and child tasks remain recoverable.
        analysis.matches.forEach { repository.delete(it.id) }
        CleanupAttempt(
            deletedItemIds = analysis.matches.map { it.id },
            pendingItemIds = analysis.unresolvedItemIds.toList()
        )
    }

    private suspend fun findCandidates(
        database: AppDatabase,
        plans: Map<String, ImportedPlan>,
        zone: ZoneId,
        prefs: SharedPreferences
    ): CandidateInventory {
        val allItems = database.lifeItemDao().getAllItemsIncludingHidden().first()
        val pendingIds = readPendingIds(prefs)
        // Use the same visible-template query and ordering as the old importer, then select its first match.
        val templateId = database.lifeTemplateDao().getAllVisibleTemplates().first()
            .firstOrNull { it.name == "待办" }?.id
            ?: return CandidateInventory(emptyList(), pendingIds.intersect(allItems.map { it.id }.toSet()))
        val eligibleItems = allItems.filter { item ->
            item.templateId == templateId && item.parentId == null &&
                !item.isSeedSample && item.meta != LIFE_DEMO_META
        }
        val exactMatches = eligibleItems.filter { item -> plans[item.title]?.matches(item, zone) == true }
        val exactIds = exactMatches.mapTo(mutableSetOf()) { it.id }
        val plansByIndex = plans.values.associateBy { it.index }

        // The retired importer did not persist per-row source IDs or a source marker in LifeItem.meta.
        // Its only row-level provenance is the index-shaped pair (createdAt = batch timestamp + index,
        // sortOrder = index). Use that pattern solely to flag edited rows for review/retry; never use it
        // as authority to recycle a row. A shared batch base across different manifest indexes is the
        // strongest remaining signal when an imported title itself was edited.
        val possibleBatchRows = eligibleItems.mapNotNull { item ->
            val plan = plansByIndex[item.sortOrder] ?: return@mapNotNull null
            (item.createdAt - plan.index) to item
        }
        val corroboratedEditedIds = possibleBatchRows.groupBy({ it.first }, { it.second })
            .values
            .filter { rows -> rows.map { it.sortOrder }.distinct().size >= 2 }
            .flatten()
            .mapTo(mutableSetOf()) { it.id }

        val suspects = eligibleItems.asSequence()
            .filter { it.id !in exactIds }
            .filter { item ->
                // KEY_IMPORTED is batch-level, not row-level provenance. Same-title records are
                // therefore retained as unresolved when their import fingerprint has been edited.
                (prefs.getBoolean(KEY_IMPORTED, false) && item.title in plans) ||
                    item.id in corroboratedEditedIds ||
                    item.id in pendingIds
            }
            .map { it.id }
            .toSet()

        // A previously tracked row may have been moved to another template or made ineligible for
        // the conservative scan. Keep it pending while it still exists instead of silently completing.
        val liveIds = allItems.mapTo(mutableSetOf()) { it.id }
        val trackedOutsideScope = pendingIds.filterTo(mutableSetOf()) { id ->
            id in liveIds && eligibleItems.none { it.id == id } && exactIds.none { it == id }
        }
        return CandidateInventory(exactMatches, suspects + trackedOutsideScope)
    }

    private fun analyzeCandidates(
        candidates: List<LifeItem>,
        plans: Map<String, ImportedPlan>,
        prefs: SharedPreferences
    ): CandidateAnalysis {
        // No source IDs were saved. The original batch timestamp (createdAt - manifest index),
        // sortOrder, template, date, and checklist form the conservative fingerprint. Multiple
        // titles corroborate a batch even when the legacy completion preference was not saved.
        val batches = candidates.groupBy { batchBase(it, plans) }
        val basesByTitle = candidates.groupBy { it.title }.mapValues { (_, rows) ->
            rows.map { batchBase(it, plans) }.distinct()
        }
        val corroboratedBatches = batches.filterValues(::isCorroboratedBatch)
        val corroboratedTitles = corroboratedBatches.values.flatten().map { it.title }.toSet()
        val result = CandidateAnalysis()
        batches.forEach { (base, batch) ->
            val decision = classifyBatch(
                base,
                batch,
                corroboratedBatches,
                corroboratedTitles,
                basesByTitle,
                prefs
            )
            result.matches += decision.matches
            result.hasUnresolvedCandidates = result.hasUnresolvedCandidates || decision.hasUnresolvedCandidates
            result.hasRetryableCandidates = result.hasRetryableCandidates || decision.hasRetryableCandidates
            if (decision.hasUnresolvedCandidates) {
                result.unresolvedItemIds += batch.map { it.id }
            }
        }
        return result
    }

    private fun classifyBatch(
        base: Long,
        batch: List<LifeItem>,
        corroboratedBatches: Map<Long, List<LifeItem>>,
        corroboratedTitles: Set<String>,
        basesByTitle: Map<String, List<Long>>,
        prefs: SharedPreferences
    ): BatchDecision {
        // A real import cannot contain the same title twice: the importer de-duplicated titles.
        if (base in corroboratedBatches) return BatchDecision(matches = batch)

        val item = batch.singleOrNull()
        // The old importer can legitimately add only one row when all other titles were already present.
        // Require its legacy marker and unique same-title provenance before accepting that singleton.
        if (item != null && prefs.getBoolean(KEY_IMPORTED, false) && basesByTitle.getValue(item.title).size == 1) {
            return BatchDecision(matches = listOf(item))
        }
        // A same-title singleton beside a corroborated batch is ambiguous but does not block its removal.
        if (item != null && item.title in corroboratedTitles) {
            return BatchDecision(hasUnresolvedCandidates = true)
        }

        // An unmarked singleton may be a partial import whose preference write was lost; retry later.
        return BatchDecision(hasUnresolvedCandidates = true, hasRetryableCandidates = true)
    }

    private fun batchBase(item: LifeItem, plans: Map<String, ImportedPlan>): Long =
        item.createdAt - plans.getValue(item.title).index

    private fun isCorroboratedBatch(batch: List<LifeItem>): Boolean {
        val distinctTitles = batch.map { it.title }.distinct().size
        return distinctTitles >= 2 && distinctTitles == batch.size
    }

    private suspend fun commitRemovalMarkerOrRollback(
        prefs: SharedPreferences,
        database: AppDatabase,
        repository: LifeItemRepository,
        attempt: CleanupAttempt
    ) {
        // Written only after the transaction succeeds; restoring a recycled plan must not delete it again.
        val failure = persistRemovalMarker(prefs) ?: return
        rollbackDeletedPlans(database, repository, attempt.deletedItemIds, failure)
        clearFailedRemovalMarker(prefs, failure)
        throw failure
    }

    private fun persistPendingCandidates(
        prefs: SharedPreferences,
        pendingItemIds: List<Long>
    ): IllegalStateException? = try {
        val encodedIds = pendingItemIds.distinct().sorted().joinToString(",")
        if (prefs.edit().putString(KEY_PENDING_IDS, encodedIds).commit()) {
            null
        } else {
            IllegalStateException("Could not persist unresolved legacy plan cleanup candidates")
        }
    } catch (error: Exception) {
        IllegalStateException("Could not persist unresolved legacy plan cleanup candidates", error)
    }

    private fun clearFailedPendingCandidates(
        prefs: SharedPreferences,
        failure: IllegalStateException
    ) {
        try {
            if (!prefs.edit().remove(KEY_PENDING_IDS).commit()) {
                error("Could not clear the in-memory pending cleanup candidates after commit failure")
            }
        } catch (markerFailure: Exception) {
            failure.addSuppressed(markerFailure)
        }
    }

    private fun readPendingIds(prefs: SharedPreferences): Set<Long> = prefs.getString(KEY_PENDING_IDS, null)
        ?.split(',')
        ?.mapNotNull(String::toLongOrNull)
        ?.filter { it > 0L }
        ?.toSet()
        .orEmpty()

    private fun persistRemovalMarker(prefs: SharedPreferences): IllegalStateException? = try {
        if (prefs.edit().putBoolean(KEY_REMOVED, true).remove(KEY_PENDING_IDS).commit()) {
            null
        } else {
            IllegalStateException("Could not persist legacy plan cleanup marker")
        }
    } catch (error: Exception) {
        IllegalStateException("Could not persist legacy plan cleanup marker", error)
    }

    private suspend fun rollbackDeletedPlans(
        database: AppDatabase,
        repository: LifeItemRepository,
        deletedItemIds: List<Long>,
        failure: IllegalStateException
    ) {
        try {
            // commit() may fail after changing SharedPreferences' in-memory value. Restore the deleted
            // rows immediately so a retry cannot remove a plan the user restored in the meantime.
            val deletedIds = deletedItemIds.toSet()
            val snapshots = database.lifeRecycleBinDao().getTopLevel().first()
                .filter { it.originalId in deletedIds }
            database.withTransaction {
                check(snapshots.map { it.originalId }.toSet() == deletedIds) {
                    "Could not find every cleanup snapshot to roll back"
                }
                snapshots.forEach { repository.restoreRecycled(it.id) }
            }
        } catch (rollbackFailure: Exception) {
            failure.addSuppressed(rollbackFailure)
        }
    }

    private fun clearFailedRemovalMarker(
        prefs: SharedPreferences,
        failure: IllegalStateException
    ) {
        try {
            if (!prefs.edit().remove(KEY_REMOVED).commit()) {
                error("Could not clear the in-memory cleanup marker after commit failure")
            }
        } catch (markerFailure: Exception) {
            failure.addSuppressed(markerFailure)
        }
    }

    private data class CleanupAttempt(
        val deletedItemIds: List<Long>,
        val pendingItemIds: List<Long>
    )

    private data class CandidateInventory(
        val exactMatches: List<LifeItem>,
        val suspectedEditedIds: Set<Long>
    )

    private data class CandidateAnalysis(
        val matches: MutableList<LifeItem> = mutableListOf(),
        var hasUnresolvedCandidates: Boolean = false,
        var hasRetryableCandidates: Boolean = false,
        val unresolvedItemIds: MutableSet<Long> = mutableSetOf()
    )

    private data class BatchDecision(
        val matches: List<LifeItem> = emptyList(),
        val hasUnresolvedCandidates: Boolean = false,
        val hasRetryableCandidates: Boolean = false
    )

    private fun readOriginalPlans(context: Context): List<ImportedPlan> {
        val source = context.assets.open(ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val plans = JSONArray(source)
        return (0 until plans.length()).map { index ->
            val plan = plans.getJSONObject(index)
            val tasks = plan.getJSONArray("tasks")
            ImportedPlan(
                index = index,
                title = plan.getString("title"),
                date = LocalDate.parse(plan.getString("date")),
                tasks = (0 until tasks.length()).map(tasks::getString)
            )
            // The retired importer skipped duplicate titles, so only their first date could have been imported.
        }.distinctBy { it.title }
    }

    private data class ImportedPlan(val index: Int, val title: String, val date: LocalDate, val tasks: List<String>) {
        fun matches(item: LifeItem, zone: ZoneId): Boolean {
            if (item.parentId != null || item.isSeedSample || item.meta == LIFE_DEMO_META) return false
            return try {
                val fields = JSONObject(item.fieldsData)
                val deadline = fields.getLong("deadline")
                val checklist = JSONObject(fields.getString("subtasks")).getJSONArray("items")
                item.title == title && item.sortOrder == index &&
                    // The retired importer wrote directly through the DAO, so old rows usually
                    // have no mirrored dueDate; later edits may have populated it.
                    (item.dueDate == null || item.dueDate == deadline) &&
                    Instant.ofEpochMilli(deadline).atZone(zone).toLocalDate() == date &&
                    checklist.length() == tasks.size && tasks.indices.all { index ->
                        checklist.getJSONObject(index).getString("text") == tasks[index]
                    }
            } catch (_: JSONException) {
                false
            } catch (_: RuntimeException) {
                false
            }
        }
    }
}
