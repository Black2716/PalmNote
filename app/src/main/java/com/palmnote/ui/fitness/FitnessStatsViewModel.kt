package com.palmnote.ui.fitness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.palmnote.domain.repository.FitnessRepository
import com.palmnote.domain.repository.FitnessStatsRange
import com.palmnote.domain.repository.StatsRange
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** 年视图自动定位时，当月那列左侧预留的列数（原版 `- 4`）。 */
private const val FOCUS_LEAD_COLUMNS = 4

/** 统计页状态。 */
data class StatsUiState(
    val range: StatsRange = StatsRange.WEEK,
    val stats: FitnessStatsRange? = null,
    /**
     * 区间内逐日格子，**周视图专用**（按 7 个一行换行）。
     *
     * 月视图读 [monthGrid]、年视图读 [yearColumns]：三者起点与补齐规则不同
     * （周视图从区间首日对齐到周一，月视图固定 42/35 格，年视图按自然周分列），
     * 复用同一份 `cells` 会让月视图多出上月的整周。
     */
    val cells: List<StatsDayCell> = emptyList(),
    /**
     * 年视图：一周一列。
     *
     * 原版 `utils/storage.js` `getYearHeatmap`：`for (let w = 0; w < 54; w += 1) {
     * if (cur > dec31Str) break; ...` —— 上限 54，实际列数由 `break` 决定，
     * 同一年可能是 53 或 54 列（首列对齐到元旦所在周的周一，末列同样铺满 7 天，
     * 只有落在本年内的日子 `inYear` 为真）。
     */
    val yearColumns: List<StatsHeatColumn> = emptyList(),
    /**
     * 月视图：固定 7 列，行数 5 或 6。
     *
     * 原版 `getMonthHeatmap` 先铺 42 格，再
     * `cells.slice(35).some((c) => c.inMonth) ? cells : cells.slice(0, 35)`
     * —— 末行有本月日期就留 6 行，否则砍成 5 行。
     */
    val monthGrid: List<StatsDayCell> = emptyList(),
    /** 年视图横向滚动的目标列（原版 `focusColId`）；null = 不自动定位。 */
    val focusColumn: Int? = null,
    val periodLabel: String = "",
    val ready: Boolean = false
)

/** 热力图的一格。 */
data class StatsDayCell(
    val epochDay: Long,
    val dayOfMonth: Int,
    /** 0 = 没练；1..3 = 强度档。 */
    val level: Int,
    val minutes: Int,
    /**
     * 是否属于当前展示区间。
     *
     * 原版年视图的 `d.inYear` 与月视图的 `item.inMonth` 是同一件事：
     * 区间外的格子画成透明（`.heat-cell.out` / `.mheat-cell.out` 都是
     * `background: transparent`），且 `data-date` 传空串，点了没有反应。
     */
    val inRange: Boolean = true,
    /** 原版 `isToday`：年视图给今天描一圈（`.heat-cell.today-ring`）。 */
    val isToday: Boolean = false
)

/** 年视图的一列 = 一个自然周（周一起）。 */
data class StatsHeatColumn(
    /** 列头的月份标记（`1月`…`12月`）；非月初所在的列为空串。 */
    val monthMark: String,
    val days: List<StatsDayCell>
)

/**
 * 训练统计。
 *
 * 与原版 pages/summary 同职责：周/月/年切换 + 热力图 + 总计。
 * 它和 SessionReportViewModel 是**两件事**：
 * 那个是「刚刚这次练得怎么样」，这个是「这段时间练得怎么样」。
 */
@HiltViewModel
class FitnessStatsViewModel @Inject constructor(
    private val repository: FitnessRepository
) : ViewModel() {

    private val range = MutableStateFlow(StatsRange.WEEK)
    private val anchor = MutableStateFlow(LocalDate.now().toEpochDay())

    val state: StateFlow<StatsUiState> = combine(range, anchor) { r, a -> r to a }
        .flatMapLatest { (r, a) -> repository.observeStatsRange(r, a) }
        .combine(range) { stats, r -> toUiState(stats, r) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())

    fun setRange(next: StatsRange) {
        range.value = next
    }

    /** 按当前粒度前后翻一页。 */
    fun shift(direction: Int) {
        val current = LocalDate.ofEpochDay(anchor.value)
        anchor.value = when (range.value) {
            StatsRange.WEEK -> current.plusWeeks(direction.toLong())
            StatsRange.MONTH -> current.plusMonths(direction.toLong())
            StatsRange.YEAR -> current.plusYears(direction.toLong())
        }.toEpochDay()
    }

    fun backToToday() {
        anchor.value = LocalDate.now().toEpochDay()
    }

    /**
     * 把区间摊成逐日格子。
     *
     * 起点对齐到**周一**：热力图按 7 列排，若从区间首日（可能是周三）开始，
     * 每一行都会错位，看不出"这周练了几天"。
     */
    private fun buildCells(stats: FitnessStatsRange): List<StatsDayCell> {
        val from = LocalDate.ofEpochDay(stats.fromDay)
        val alignedStart = from.minusDays((from.dayOfWeek.value - 1).toLong())
        val end = LocalDate.ofEpochDay(stats.toDay)
        val cells = mutableListOf<StatsDayCell>()
        var day = alignedStart
        while (day <= end) {
            val epoch = day.toEpochDay()
            val minutes = stats.dailyMinutes[epoch] ?: 0
            cells += StatsDayCell(
                epochDay = epoch,
                dayOfMonth = day.dayOfMonth,
                level = levelOf(minutes),
                minutes = minutes
            )
            day = day.plusDays(1)
        }
        return cells
    }

    /** 分钟数 → 热度档。分档而非线性：热力图要一眼分出"练了/练得久"。 */
    private fun levelOf(minutes: Int): Int = when {
        minutes <= 0 -> 0
        minutes < 20 -> 1
        minutes < 45 -> 2
        else -> 3
    }

    /** 把一次查询结果摊成页面状态。抽成独立函数只为守住 detekt 的方法长度阈值。 */
    private fun toUiState(stats: FitnessStatsRange, range: StatsRange): StatsUiState {
        val columns = if (range == StatsRange.YEAR) buildYearColumns(stats) else emptyList()
        return StatsUiState(
            range = range,
            stats = stats,
            cells = buildCells(stats),
            yearColumns = columns,
            monthGrid = if (range == StatsRange.MONTH) buildMonthGrid(stats) else emptyList(),
            focusColumn = if (range == StatsRange.YEAR) focusColumnOf(stats, columns) else null,
            periodLabel = labelOf(stats),
            ready = true
        )
    }

    /**
     * 年视图的列。
     *
     * 原版 `getYearHeatmap`：起点是元旦所在周的周一，每轮铺 7 天，
     * 列头在遇到某月 1 号时写 `m月`（`if (inYear && ds.slice(8, 10) === '01')`），
     * 循环到 `cur > dec31Str` 为止。这里逐条对齐，包括「末列整列超出本年也照样铺满，
     * 只是把那几天标成 `inRange = false`」。
     */
    private fun buildYearColumns(stats: FitnessStatsRange): List<StatsHeatColumn> {
        val from = LocalDate.ofEpochDay(stats.fromDay)
        val end = LocalDate.ofEpochDay(stats.toDay)
        val today = LocalDate.now()
        val columns = mutableListOf<StatsHeatColumn>()
        var colStart = from.minusDays((from.dayOfWeek.value - 1).toLong())
        var lastLabeledMonth = 0
        while (colStart <= end) {
            val days = (0..6).map { offset ->
                dayCell(colStart.plusDays(offset.toLong()), from, end, today, stats.dailyMinutes)
            }
            var mark = ""
            for (cell in days) {
                val day = LocalDate.ofEpochDay(cell.epochDay)
                if (cell.inRange && day.dayOfMonth == 1 && day.monthValue != lastLabeledMonth) {
                    mark = day.monthValue.toString() + "月"
                    lastLabeledMonth = day.monthValue
                }
            }
            // 原版兜底 `if (!monthMark && w === 0) { monthMark = '1月'; ... }`。
            // 1 月 1 日必定落在首列，所以这条分支实际不可达，保留只为与原文对齐。
            if (mark.isEmpty() && columns.isEmpty()) mark = "1月"
            columns += StatsHeatColumn(monthMark = mark, days = days)
            colStart = colStart.plusWeeks(1)
        }
        return columns
    }

    /**
     * 月视图的格子。
     *
     * 原版 `getMonthHeatmap`：从「本月 1 号所在周的周一」起铺 42 格，
     * 若末行（第 36–42 格）里没有本月日期就砍到 35 格。
     */
    private fun buildMonthGrid(stats: FitnessStatsRange): List<StatsDayCell> {
        val from = LocalDate.ofEpochDay(stats.fromDay)
        val end = LocalDate.ofEpochDay(stats.toDay)
        val today = LocalDate.now()
        val gridStart = from.minusDays((from.dayOfWeek.value - 1).toLong())
        val cells = (0 until 42).map { i ->
            dayCell(gridStart.plusDays(i.toLong()), from, end, today, stats.dailyMinutes)
        }
        return if (cells.drop(35).any { it.inRange }) cells else cells.take(35)
    }

    /** 单格取值。区间外的日子 `minutes` 给 0 —— 原版 `inYear ? minMap[ds] || 0 : 0` 同构。 */
    private fun dayCell(
        date: LocalDate,
        from: LocalDate,
        end: LocalDate,
        today: LocalDate,
        dailyMinutes: Map<Long, Int>
    ): StatsDayCell {
        val inRange = !date.isBefore(from) && !date.isAfter(end)
        val epoch = date.toEpochDay()
        val minutes = if (inRange) dailyMinutes[epoch] ?: 0 else 0
        return StatsDayCell(
            epochDay = epoch,
            dayOfMonth = date.dayOfMonth,
            level = if (inRange) levelOf(minutes) else 0,
            minutes = minutes,
            inRange = inRange,
            isToday = date == today
        )
    }

    /**
     * 年视图打开时横向滚到当前月附近。
     *
     * 原版 `pages/summary/index.js` `refresh()`：
     * `if (y === todayYear && yearHeat.weeks.length > 20) { const curMonth =
     * new Date().getMonth() + 1; const targetCol = Math.max(0,
     * Math.floor(((curMonth - 1) / 12) * yearHeat.weeks.length) - 4);
     * focusColId = ...; }` —— 减 4 是让当月那列左侧留出几列做上下文。
     */
    private fun focusColumnOf(stats: FitnessStatsRange, columns: List<StatsHeatColumn>): Int? {
        if (columns.size <= 20) return null
        val today = LocalDate.now()
        if (LocalDate.ofEpochDay(stats.fromDay).year != today.year) return null
        val raw = ((today.monthValue - 1) / 12.0 * columns.size).toInt() - FOCUS_LEAD_COLUMNS
        return raw.coerceAtLeast(0)
    }

    private fun labelOf(stats: FitnessStatsRange): String {
        val from = LocalDate.ofEpochDay(stats.fromDay)
        val to = LocalDate.ofEpochDay(stats.toDay)
        return when (stats.range) {
            StatsRange.WEEK -> "%d月%d日 – %d月%d日".format(
                from.monthValue, from.dayOfMonth, to.monthValue, to.dayOfMonth
            )
            StatsRange.MONTH -> "%d 年 %d 月".format(from.year, from.monthValue)
            StatsRange.YEAR -> "%d 年".format(from.year)
        }
    }
}
