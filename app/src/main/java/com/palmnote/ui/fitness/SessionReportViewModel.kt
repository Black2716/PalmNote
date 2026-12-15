package com.palmnote.ui.fitness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.palmnote.data.db.entity.FitnessSet
import com.palmnote.domain.repository.FitnessExerciseDelta
import com.palmnote.domain.repository.FitnessRepository
import com.palmnote.domain.repository.FitnessSessionReport
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/** 总结页把动作按"进步 / 持平 / 退步 / 首次"分四类，顺序即展示顺序。 */
enum class DeltaKind { RECORD, IMPROVED, SAME, DECLINED, FIRST_TIME }

data class ExerciseDeltaRow(
    val delta: FitnessExerciseDelta,
    val kind: DeltaKind,
    /** 容量变化比例的文本，如 "+12.5%"；无法比较时为 null。 */
    val percentText: String?,
    /** Total duration of completed timed sets for this exercise. */
    val totalDurationSec: Int = 0
)

data class SessionReportUiState(
    val report: FitnessSessionReport? = null,
    val rows: List<ExerciseDeltaRow> = emptyList(),
    val isLoading: Boolean = true,
    val isError: Boolean = false
) {
    val hasPrevious: Boolean get() = report?.previousSessionId != null
    val hasError: Boolean get() = !isLoading && isError
    val hasNoReportData: Boolean get() = !isLoading && report == null && !isError
    /** 整体容量变化百分比文本；没有可比对象时为 null。 */
    val totalPercentText: String?
        get() = report?.let {
            SessionReportRules.totalPercentText(it.totalVolumeKg, it.previousTotalVolumeKg)
        }
}

/**
 * 训练总结页的状态源。
 *
 * 本页唯一的"加工"就是把每个动作归到 [DeltaKind] 并算百分比 ——
 * 原始数据（容量、最重一组、上一次的容量）全部来自仓储的一次查询。
 *
 * 分类规则：
 * - [DeltaKind.FIRST_TIME]：没有上一次数据（这个动作第一次出现在同类训练里）
 * - [DeltaKind.RECORD]：本次最重一组超过该动作历史最重（含首次，见仓储注释）
 * - [DeltaKind.IMPROVED] / [DECLINED]：容量比上次增加 / 减少超过 0.5kg
 *   （留 0.5kg 的容差，否则 0.1kg 的抖动会让每一行都显示箭头）
 */
@HiltViewModel
class SessionReportViewModel @Inject constructor(
    private val repository: FitnessRepository
) : ViewModel() {

    private val sessionId = MutableStateFlow<Long?>(null)
    private val retryGeneration = MutableStateFlow(0)

    /** The report is primary data; detail lines are best-effort enrichment for timed exercises. */
    private val reportFlow: Flow<SessionReportUiState> =
        combine(sessionId, retryGeneration) { id, _ -> id }
            .flatMapLatest { id ->
                if (id == null) {
                    flowOf(SessionReportUiState(isLoading = true))
                } else if (id <= 0) {
                    flowOf(SessionReportUiState(isLoading = false))
                } else {
                    val report = flow {
                        emitAll(repository.observeSessionReport(id))
                    }.map<FitnessSessionReport?, ReportLoadState> { ReportLoadState.Data(it) }
                        .catch { emit(ReportLoadState.Error) }
                    val detail = flow {
                        emitAll(repository.observeDetail(id))
                    }.onStart { emit(null) }
                        .catch { emit(null) }

                    combine(report, detail) { reportResult, sessionDetail ->
                        when (reportResult) {
                            ReportLoadState.Error -> SessionReportUiState(isLoading = false, isError = true)
                            is ReportLoadState.Data -> reportResult.report?.let { sessionReport ->
                                val completedSets: List<FitnessSet> = sessionDetail?.sets.orEmpty()
                                val durations = completedTimedDurationByExercise(completedSets)
                                SessionReportUiState(
                                    report = sessionReport,
                                    rows = SessionReportRules.buildRows(sessionReport).map { row ->
                                        row.copy(totalDurationSec = durations[row.delta.exerciseId] ?: 0)
                                    },
                                    isLoading = false
                                )
                            } ?: SessionReportUiState(isLoading = false)
                        }
                    }.onStart { emit(SessionReportUiState(isLoading = true)) }
                }
            }
    val state: StateFlow<SessionReportUiState> = reportFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SessionReportUiState())

    fun bind(id: Long) {
        sessionId.value = id
    }

    fun retry() {
        retryGeneration.update { it + 1 }
    }

}

private sealed interface ReportLoadState {
    data class Data(val report: FitnessSessionReport?) : ReportLoadState
    data object Error : ReportLoadState
}

/** Sum the actual duration of completed timed sets, grouped by exercise. */
internal fun completedTimedDurationByExercise(sets: List<FitnessSet>): Map<String, Int> =
    sets.asSequence()
        .filter { it.done && it.durationSec > 0 }
        .groupBy { it.exerciseId }
        .mapValues { (_, exerciseSets) -> exerciseSets.sumOf { it.durationSec } }
