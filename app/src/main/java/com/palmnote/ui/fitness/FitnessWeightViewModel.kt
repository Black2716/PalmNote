package com.palmnote.ui.fitness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.palmnote.data.db.entity.FitnessWeight
import com.palmnote.domain.model.FitnessSessionSummary
import com.palmnote.domain.repository.FitnessRepository
import com.palmnote.domain.util.FitnessPlans
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/** 持久化体重记录支持的范围；界面校验之外再守一道 ViewModel 边界。 */
internal fun isValidRecordedWeightKg(weightKg: Float): Boolean =
    weightKg.isFinite() && weightKg in MIN_RECORDED_WEIGHT_KG..MAX_RECORDED_WEIGHT_KG

private const val MIN_RECORDED_WEIGHT_KG = 20f
private const val MAX_RECORDED_WEIGHT_KG = 300f

/** 体重页上的一次称重（带相对变化，供列表直接渲染）。 */
data class WeightRow(
    val record: FitnessWeight,
    /** 相对**上一条记录**的变化（kg）；null = 这是最早的一条，没有可比对象。 */
    val deltaKg: Float?,
    val date: LocalDate
)

/** 体重趋势摘要。 */
data class WeightTrend(
    val latestKg: Float? = null,
    /** 相对最早一条的变化。 */
    val totalDeltaKg: Float? = null,
    /** 记录条数。 */
    val count: Int = 0,
    /** 跨度天数（最早到最新）。 */
    val spanDays: Long = 0,
    /** 最低 / 最高，用于画折线时定纵向范围。 */
    val minKg: Float? = null,
    val maxKg: Float? = null
)

private data class WeightMutationState(
    val saving: Boolean,
    val saveFailed: Boolean,
    val targetSaving: Boolean,
    val targetSaveFailed: Boolean,
    val deleteFailedId: Long?
)

data class WeightUiState(
    val rows: List<WeightRow> = emptyList(),
    val trend: WeightTrend = WeightTrend(),
    val experienced: Boolean = false,
    /** 起始重量估算用的画像，页面上用来解释"为什么建议这个重量"。 */
    val profile: FitnessPlans.Profile = FitnessPlans.Profile(),
    /** 目标体重；null = 未设置。 */
    val targetKg: Float? = null,
    val ready: Boolean = false,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
    val targetSaving: Boolean = false,
    val targetSaveFailed: Boolean = false,
    val deleteFailedId: Long? = null
) {
    /** 距目标还差多少（正数 = 还要减）。未设目标或没有记录时为 null。 */
    val toTargetKg: Float?
        get() = if (targetKg != null && trend.latestKg != null) {
            trend.latestKg - targetKg
        } else {
            null
        }

    val hasData: Boolean get() = rows.isNotEmpty()
}

/**
 * 体重 / 身体数据页的状态源。
 *
 * 这里不只是"记个数"：页面同时展示
 * - 逐条记录与逐条相对变化（相邻两条相减，比"和第一天比"更能反映近期趋势）；
 * - 一条折线要用的 min/max —— 折线画在这里而不是另开统计页；
 * - **当前画像如何影响起始重量**。这一项是本次把体重接进来的目的：
 *   记完体重，下次开练的建议重量会立刻跟着变。
 *
 * 变化量用 Float 相减后保留一位小数，不做四舍五入到整公斤 ——
 * 体重的日常波动本来就是 0.3kg 这个量级，抹掉小数就看不出趋势了。
 */
@HiltViewModel
class FitnessWeightViewModel @Inject constructor(
    private val repository: FitnessRepository,
    private val preferences: com.palmnote.data.datastore.PreferencesManager
) : ViewModel() {

    private val busy = MutableStateFlow(false)
    private val saveFailed = MutableStateFlow(false)
    private val targetBusy = MutableStateFlow(false)
    private val targetSaveFailed = MutableStateFlow(false)
    private val deleteBusy = MutableStateFlow(false)
    private val deleteFailedId = MutableStateFlow<Long?>(null)

    private val mutationState = combine(
        busy,
        saveFailed,
        targetBusy,
        targetSaveFailed,
        deleteFailedId
    ) { saving, failed, targetSaving, targetFailed, failedDeleteId ->
        WeightMutationState(saving, failed, targetSaving, targetFailed, failedDeleteId)
    }

    val state: StateFlow<WeightUiState> = combine(
        repository.observeWeights(),
        repository.observeEstimationProfile(),
        mutationState,
        preferences.fitnessTargetWeight
    ) { weights, profile, mutation, targetKg ->
        // observeWeights 按日期倒序：最后一条是最早的
        val rows = weights.mapIndexed { index, record ->
            val previous = weights.getOrNull(index + 1)
            WeightRow(
                record = record,
                deltaKg = previous?.let { record.weightKg - it.weightKg },
                date = LocalDate.ofEpochDay(record.epochDay)
            )
        }
        val latest = weights.firstOrNull()
        val earliest = weights.lastOrNull()
        WeightUiState(
            rows = rows,
            trend = WeightTrend(
                latestKg = latest?.weightKg,
                totalDeltaKg = if (latest != null && earliest != null && latest !== earliest) {
                    latest.weightKg - earliest.weightKg
                } else {
                    null
                },
                count = weights.size,
                spanDays = if (latest != null && earliest != null) {
                    latest.epochDay - earliest.epochDay
                } else {
                    0L
                },
                minKg = weights.minOfOrNull { it.weightKg },
                maxKg = weights.maxOfOrNull { it.weightKg }
            ),
            experienced = profile.experienced,
            profile = profile,
            targetKg = targetKg,
            ready = true,
            saving = mutation.saving,
            saveFailed = mutation.saveFailed,
            targetSaving = mutation.targetSaving,
            targetSaveFailed = mutation.targetSaveFailed,
            deleteFailedId = mutation.deleteFailedId
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WeightUiState())

    /** 记录今天的体重；同一天重复记录会覆盖。 */
    fun record(weightKg: Float, note: String, onDone: () -> Unit) =
        saveWeight(LocalDate.now(), weightKg, note, onDone)

    /** 补记某一天。 */
    fun recordAt(date: LocalDate, weightKg: Float, note: String, onDone: () -> Unit) =
        saveWeight(date, weightKg, note, onDone)

    private fun saveWeight(date: LocalDate, weightKg: Float, note: String, onDone: () -> Unit) {
        if (!isValidRecordedWeightKg(weightKg) || !busy.compareAndSet(false, true)) return
        saveFailed.value = false
        viewModelScope.launch {
            val saved = try {
                repository.upsertWeight(date.toEpochDay(), weightKg, note)
                true
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                saveFailed.value = true
                false
            } finally {
                busy.value = false
            }
            if (saved) onDone()
        }
    }

    fun delete(id: Long) {
        if (!deleteBusy.compareAndSet(false, true)) return
        deleteFailedId.value = null
        viewModelScope.launch {
            try {
                repository.deleteWeight(id)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                deleteFailedId.value = id
            } finally {
                deleteBusy.value = false
            }
        }
    }

    /** 目标值统一以 kg 持久化；null 表示明确清除。回调只在写入成功后执行。 */
    fun setTargetWeight(weightKg: Float?, onDone: () -> Unit = {}) {
        if (weightKg != null && (!weightKg.isFinite() || weightKg <= 0f)) return
        if (!targetBusy.compareAndSet(false, true)) return
        targetSaveFailed.value = false
        viewModelScope.launch {
            val saved = try {
                preferences.setFitnessTargetWeight(weightKg)
                true
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                targetSaveFailed.value = true
                false
            } finally {
                targetBusy.value = false
            }
            if (saved) onDone()
        }
    }

    fun setExperienced(value: Boolean) {
        viewModelScope.launch { repository.setExperienced(value) }
    }
}
