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

data class WeightUiState(
    val rows: List<WeightRow> = emptyList(),
    val trend: WeightTrend = WeightTrend(),
    val experienced: Boolean = false,
    /** 起始重量估算用的画像，页面上用来解释"为什么建议这个重量"。 */
    val profile: FitnessPlans.Profile = FitnessPlans.Profile(),
    /** 目标体重；null = 未设置。 */
    val targetKg: Float? = null,
    val ready: Boolean = false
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

    val state: StateFlow<WeightUiState> = combine(
        repository.observeWeights(),
        repository.observeEstimationProfile(),
        busy,
        preferences.fitnessTargetWeight
    ) { weights, profile, _, targetKg ->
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
            ready = true
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WeightUiState())

    /** 记录今天的体重；同一天重复记录会覆盖。 */
    fun record(weightKg: Float, note: String, onDone: () -> Unit) {
        if (weightKg <= 0f) return
        busy.value = true
        viewModelScope.launch {
            repository.upsertWeight(LocalDate.now().toEpochDay(), weightKg, note)
            busy.value = false
            onDone()
        }
    }

    /** 补记某一天。 */
    fun recordAt(date: LocalDate, weightKg: Float, note: String, onDone: () -> Unit) {
        if (weightKg <= 0f) return
        busy.value = true
        viewModelScope.launch {
            repository.upsertWeight(date.toEpochDay(), weightKg, note)
            busy.value = false
            onDone()
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.deleteWeight(id) }
    }

    fun setTargetWeight(weightKg: Float?) {
        viewModelScope.launch { preferences.setFitnessTargetWeight(weightKg) }
    }

    fun setExperienced(value: Boolean) {
        viewModelScope.launch { repository.setExperienced(value) }
    }
}
