package com.palmnote.ui.fitness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.palmnote.domain.repository.FitnessExerciseDelta
import com.palmnote.domain.repository.FitnessRepository
import com.palmnote.domain.repository.FitnessSessionReport
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** 总结页把动作按"进步 / 持平 / 退步 / 首次"分四类，顺序即展示顺序。 */
enum class DeltaKind { RECORD, IMPROVED, SAME, DECLINED, FIRST_TIME }

data class ExerciseDeltaRow(
    val delta: FitnessExerciseDelta,
    val kind: DeltaKind,
    /** 容量变化比例的文本，如 "+12.5%"；无法比较时为 null。 */
    val percentText: String?
)

data class SessionReportUiState(
    val report: FitnessSessionReport? = null,
    val rows: List<ExerciseDeltaRow> = emptyList(),
    val ready: Boolean = false
) {
    val hasPrevious: Boolean get() = report?.previousSessionId != null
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

    private val sessionId = MutableStateFlow(-1L)

    /** 会话 id → 报告（id 无效时给 null）。显式标注类型，避免两个分支推断成 Any。 */
    private val reportFlow: kotlinx.coroutines.flow.Flow<FitnessSessionReport?> =
        sessionId.flatMapLatest { id ->
            if (id <= 0) {
                kotlinx.coroutines.flow.flowOf(null)
            } else {
                repository.observeSessionReport(id)
            }
        }

    val state: StateFlow<SessionReportUiState> = reportFlow
        .map { report ->
            SessionReportUiState(
                report = report,
                rows = report?.let { SessionReportRules.buildRows(it) }.orEmpty(),
                ready = true
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SessionReportUiState())

    fun bind(id: Long) {
        sessionId.value = id
    }

}
