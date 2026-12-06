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
    val templateCount: Int = 0,
    /** 身体资料摘要，如「男 · 28 岁」（原版 profileText）。 */
    val profileText: String = ""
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
    repository: FitnessRepository,
    private val preferences: com.palmnote.data.datastore.PreferencesManager
) : ViewModel() {

    /**
     * 入口行右侧的值。
     *
     * 原版 pages/mine/index.js 的 onShow 里三处：
     *   weightText   = 最新一条体重的 "68.5 kg"，无记录时 "未记录"
     *   templateCount= getAllTemplates().length
     *   profileText  = 性别 + 年龄拼的「男 · 28 岁」
     * 这三样都在「我的」第一屏可见，不用点进去就知道现状。
     */
    val rowValues: StateFlow<MineRowValues> = combine(
        repository.observeWeights(),
        repository.observeTemplates(),
        preferences.fitnessProfilePrefs
    ) { weights, templates, profile ->
        MineRowValues(
            // observeWeights 按日期倒序返回；没有记录时给 null。
            latestWeightKg = weights.firstOrNull()?.weightKg,
            templateCount = templates.size,
            profileText = listOfNotNull(
                // genderKey 存的是 "male"/"female"；null = 用户没设过。
                profile.genderKey?.let { if (it == "male") "男" else "女" },
                profile.age?.let { it.toString() + " 岁" }
            ).joinToString(" · ")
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
