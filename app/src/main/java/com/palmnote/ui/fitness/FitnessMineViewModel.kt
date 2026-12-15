package com.palmnote.ui.fitness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.palmnote.domain.repository.FitnessRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** 「我的」页顶部的训练天数看板。 */
data class MineStatsUiState(
    val weekDays: Int = 0,
    val monthDays: Int = 0,
    val totalDays: Int = 0
)

/** 入口行右侧要显示的值（原版 .row-val）。 */
data class MineRowValues(
    /** 体重，null = 还没记过。 */
    val latestWeightKg: Float? = null,
    /** 计划份数（原版 templateCount）。 */
    val templateCount: Int = 0
)

/**
 * 「我的」页的状态源。
 *
 * 只有一件事：训练天数看板（本周 / 本月 / 累计）。
 *
 * 原版 pages/mine 的第一张卡就是这个三列看板（整卡可点进统计页）：
 *   weekDays  = trained 里落在本周（周一..周日）的天数
 *   monthDays = trained 里本年本月前缀的天数
 *   totalDays = trained 总天数
 * 见 utils/storage.js 的 getOverviewCounts()。
 *
 * 我们之前把这一层完全省了，用户进「我的」看不到任何数据 —— 这是那次审计里最大的缺口。
 */
@HiltViewModel
class FitnessMineViewModel @Inject constructor(
    repository: FitnessRepository
) : ViewModel() {

    /** 「我的」列表仅展示体重和计划数量；身体资料在建计划流程中使用。 */
    val rowValues: StateFlow<MineRowValues> = combine(
        repository.observeWeights(),
        repository.observeTemplates()
    ) { weights, templates ->
        MineRowValues(
            // observeWeights 按日期倒序返回；没有记录时给 null。
            latestWeightKg = weights.firstOrNull()?.weightKg,
            templateCount = templates.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MineRowValues())

    /** 全部训练会话，供「导出数据」用。 */
    val allSessions: StateFlow<List<com.palmnote.domain.model.FitnessSessionSummary>> =
        repository.observeAllSessions()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val stats: StateFlow<MineStatsUiState> = repository.observeTrainedDays()
        .map { days ->
            val today = LocalDate.now()
            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val weekEnd = monday.plusDays(6)
            val week = days.count { d ->
                val date = LocalDate.ofEpochDay(d)
                !date.isBefore(monday) && !date.isAfter(weekEnd)
            }
            val month = days.count { d ->
                val date = LocalDate.ofEpochDay(d)
                date.year == today.year && date.monthValue == today.monthValue
            }
            MineStatsUiState(weekDays = week, monthDays = month, totalDays = days.count())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MineStatsUiState())
}
