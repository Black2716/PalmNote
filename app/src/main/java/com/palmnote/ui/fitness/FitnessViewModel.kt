package com.palmnote.ui.fitness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.core.os.LocaleListCompat
import com.palmnote.data.db.entity.FitnessTemplate
import com.palmnote.domain.model.FitnessPlanItem
import com.palmnote.domain.model.FitnessSessionSummary
import com.palmnote.domain.repository.FitnessRepository
import com.palmnote.domain.repository.FitnessStats
import com.palmnote.domain.util.FitnessPlans
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

/** 开练操作不能把现在开始的训练记录到未来；历史日期仍允许用于补录。 */
internal fun sessionDateForStart(selectedDay: LocalDate, today: LocalDate): LocalDate =
    if (selectedDay.isAfter(today)) today else selectedDay

/** AppCompat can set an app language that differs from the device language. */
internal fun fitnessDisplayLocale(): Locale =
    LocaleListCompat.getDefault().get(0) ?: Locale.getDefault()

/** 跨开练入口共享的异步门闩；失败或取消时也会释放，允许后续重试。 */
internal class FitnessSessionStartGate {
    private val starting = AtomicBoolean(false)

    suspend fun runIfIdle(action: suspend () -> Unit): Boolean {
        if (!starting.compareAndSet(false, true)) return false
        try {
            action()
            return true
        } finally {
            starting.set(false)
        }
    }
}
/** 空动作模板在开始弹层里不可启动，因此不能算作有可训练计划。 */
internal fun hasRunnablePlanForWeekday(templates: List<FitnessTemplate>, weekday: Int): Boolean =
    templates.any { template ->
        template.weekday == weekday && FitnessPlans.decodeItems(template.itemsJson).isNotEmpty()
    }

/** 只有从今天看次日计划时才称「明天」；浏览未来日期时用星期几避免相对日期误导。 */
internal fun nextPlanDayLabel(
    offset: Long,
    selectedDay: LocalDate,
    today: LocalDate,
    weekdayLabel: String,
    tomorrowLabel: String = "明天"
): String = if (offset == 1L && selectedDay == today) tomorrowLabel else weekdayLabel

/** 日期跨天时，只有仍停留在上一个「今天」的选择才自动跟随；历史浏览不跳日。 */
internal fun selectedDayAfterDateChange(
    selectedDay: LocalDate,
    previousToday: LocalDate,
    today: LocalDate
): LocalDate = if (selectedDay == previousToday) today else selectedDay

/** 周条上的一天。 */
data class FitnessDayCell(
    val date: LocalDate,
    val epochDay: Long,
    val trained: Boolean,
    val isToday: Boolean,
    val isSelected: Boolean,
    val weekdayLabel: String,
    /** 月视图非本月日 / 跨月周非锚定月日：灰字且不带训练点。 */
    val isInDisplayedPeriod: Boolean = true
) {
    val dayOfMonth: Int get() = date.dayOfMonth
}

/**
 * 计划模板在列表里的视图（带展开后的动作摘要）。
 *
 * [estMinutes] 来自 [FitnessPlans.estimateMinutes]（逐条移植 OpenFitLog 的
 * `estimateTemplateMinutes`），[summary] 是计划区列表行用的副标题：
 * 原版 `pages/templates/index.js` 的 `parts.push(...)` 产出「周X · N 个动作 · 约 M 分钟」。
 * 这里只把各段拼好，周几的文案由 UI 侧用 string resource 给（见 `FitnessScreen.PlanRow`）。
 */
data class FitnessTemplateView(
    val template: FitnessTemplate,
    val itemCount: Int,
    val summary: String,
    val estMinutes: Int,
    val items: List<FitnessPlanItem>
)

/** 日历的展示粒度。原版 train 页 toggleCalMode 的两种模式。 */
enum class CalMode { WEEK, MONTH }

/**
 * 无记录时的空态种类。
 *
 * 原版 train/index.js 分三种，文案不同、含义也不同：
 * - [NO_PLAN]：一个计划都没有 → 「还没有训练计划」
 * - [REST_DAY]：有计划但今天没排 → 「今天休息」/「休息日」
 * - [NO_RECORD]：过去的日期没有记录 → 「这天没有记录」
 * 混成一句会让用户不知道是该去建计划、还是这天本来就休息。
 */
enum class EmptyDayKind { NO_PLAN, REST_DAY, NO_RECORD }

data class FitnessUiState(
    /** 当前日历粒度。周模式下 weekDays 只放 7 天，月模式放整月并对齐到周一。 */
    val calMode: CalMode = CalMode.WEEK,
    val weekDays: List<FitnessDayCell> = emptyList(),
    /** 当前选中日。日期标题层要显示「12月6日 · 周六」。 */
    val selectedDay: LocalDate = LocalDate.now(),
    val isToday: Boolean = true,
    /** 日历标题的年月：跨年时必须显示年份，否则 12 月与次年 1 月分不清。 */
    val calendarYear: Int = 0,
    val calendarMonth: Int = 0,
    val activeSession: FitnessSessionSummary? = null,
    val daySessions: List<FitnessSessionSummary> = emptyList(),
    /**
     * 当天各次训练的逐动作摘要（sessionId → 动作行）。
     *
     * 记录卡要「一行一个动作」，而这些明细不在 [FitnessSessionSummary] 里。
     * 只装当天的，不装全部：列表只渲染当天，装全量会让每次切换日期都白算一遍。
     */
    val sessionLines: Map<Long, List<com.palmnote.data.db.dao.FitnessSessionExerciseLine>> = emptyMap(),
    /**
     * 本周进度文字，如「本周 2 / 4 次」。
     *
     * 原版 train/index.js：weekText = planned > 0 ? '本周 done / planned 次'
     *   : done > 0 ? '本周 done 次' : ''，且仅当选中日在**本周内**才显示。
     * 空串表示不显示。
     */
    val weekProgressText: String = "",
    /**
     * 无记录时要显示的计划预览（原版 planPreview）。
     *
     * 原版逻辑：没有记录且选中日 >= 今天时，取当天排的计划；
     * 有计划就显示预览卡（可直接开练），而不是显示空态。
     */
    val plannedPreview: FitnessTemplateView? = null,
    /** 无记录时的空态种类。原版有三种文案，不能混成一个。 */
    val emptyKind: EmptyDayKind? = null,
    /**
     * 休息日时提示「下次训练：明天 推 · 胸肩三头」。空串表示不显示。
     *
     * 原版 train/index.js 在**休息日分支**里调 storage.getNextPlannedInfo(selectedDate)，
     * 后者从明天起最多找 7 天，取第一个排了计划的日子（见 storage.js 的实现）。
     *
     * 此前我曾误判这个函数「没有定义」，因而跳过了整条功能 —— 那是文档抓取被截断导致的错误结论，
     * 已纠正（storage.js 全文 59,682 字节，定义在 11,908 字节处）。
     */
    val nextPlanText: String = "",
    val templates: List<FitnessTemplateView> = emptyList(),
    val stats: FitnessStats = FitnessStats(),
    val suggestion: String = "",
    val ready: Boolean = false
)

/**
 * 健身首页的状态源。
 *
 * 只做三件事：把「当前这一周 7 天 + 训练过哪天」拼成周条、把选中那天的会话列出来、
 * 把计划模板展开成一句话摘要。所有聚合都在 DAO 的 SQL 侧完成（见 FitnessSessionDao），
 * 首页不读明细组记录 —— 它不需要知道每一组的重量。
 *
 * 会话列表用 observeAllSessions 一次拿全量再在内存里按日过滤：健身记录是**个人量级**
 * （一年最多几百条），比每切一天就重订阅一个区间查询更省事，也不会在切日时闪一下空态。
 */
@HiltViewModel
class FitnessViewModel @Inject constructor(
    private val repository: FitnessRepository
) : ViewModel() {

    private val selectedDay = MutableStateFlow(LocalDate.now())
    private val sessionStartGate = FitnessSessionStartGate()

    /** 即使数据库没有变化，也要在跨午夜后刷新「今天」标记与本周提示。 */
    private val lastObservedToday = MutableStateFlow(LocalDate.now())
    private val currentDay = flow {
        while (true) {
            val today = LocalDate.now()
            val previousToday = lastObservedToday.value
            if (today != previousToday) {
                selectedDay.value = selectedDayAfterDateChange(
                    selectedDay = selectedDay.value,
                    previousToday = previousToday,
                    today = today
                )
                lastObservedToday.value = today
            }
            emit(today)
            delay(DAY_REFRESH_INTERVAL_MS)
        }
    }

    /** 日历粒度。放 ViewModel 而不是 remember：切页回来应当保持上次的模式。 */
    private val calMode = MutableStateFlow(CalMode.WEEK)

    /**
     * 本周进度文字。
     *
     * 原版 train/index.js：
     *   const monday = getMonday(todayStr);
     *   if (selectedDate >= monday && selectedDate <= <本周日>) {
     *     const done = <本周已练天数>;
     *     const planned = <本周排了计划的天数>;
     *     weekText = planned > 0 ? `本周 ${done} / ${planned} 次` : done > 0 ? `本周 ${done} 次` : '';
     *   }
     * 选中日不在本周时返回空串（不显示）。
     */
    private fun weekProgress(
        trained: Set<Long>,
        templates: List<FitnessTemplate>,
        today: LocalDate,
        selected: LocalDate
    ): String {
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val sunday = monday.plusDays(6)
        if (selected.isBefore(monday) || selected.isAfter(sunday)) return ""
        // 已练天数：本周内落在 trained 集合里的日子
        val done = (0L..6L).count { trained.contains(monday.plusDays(it).toEpochDay()) }
        // 计划天数：排在本周任一周几的计划去重计数（weekday 0 = 未排期，不计）
        val planned = templates.map { it.weekday }.filter { it in 1..7 }.distinct().size
        return when {
            planned > 0 -> "本周 $done / $planned 次"
            done > 0 -> "本周 $done 次"
            else -> ""
        }
    }

    /**
     * 无记录时的计划预览。
     *
     * 原版：const plannedTpl = selectedDate >= todayStr ? getPlannedTemplateForDate(selectedDate) : null;
     * 其中 getPlannedTemplateForDate 按 weekday 匹配（storage.js 里有确切实现）。
     * 过去的日期不预告计划（那没有意义）。
     */
    private fun plannedPreview(
        templates: List<FitnessTemplate>,
        selected: LocalDate,
        today: LocalDate,
        sessions: List<FitnessSessionSummary>
    ): FitnessTemplateView? {
        if (selected.isBefore(today)) return null
        if (sessions.any { it.dateEpochDay == selected.toEpochDay() }) return null
        val tpl = templates.firstOrNull {
            it.weekday == selected.dayOfWeek.value &&
                FitnessPlans.decodeItems(it.itemsJson).isNotEmpty()
        } ?: return null
        val items = FitnessPlans.decodeItems(tpl.itemsJson)
        return FitnessTemplateView(
            template = tpl,
            itemCount = items.size,
            summary = items.take(MAX_SUMMARY_ITEMS).joinToString(" · ") { it.exerciseName },
            estMinutes = FitnessPlans.estimateMinutes(items),
            items = items
        )
    }

    /**
     * 空态种类。只有在既没有记录、也没有计划预览时才产生。
     * 三种文案对应原版三种情况，见 [EmptyDayKind]。
     */
    private fun emptyKind(
        templates: List<FitnessTemplate>,
        selected: LocalDate,
        today: LocalDate,
        sessions: List<FitnessSessionSummary>
    ): EmptyDayKind? {
        if (sessions.any { it.dateEpochDay == selected.toEpochDay() }) return null
        if (selected.isBefore(today)) return EmptyDayKind.NO_RECORD
        if (templates.none { FitnessPlans.decodeItems(it.itemsJson).isNotEmpty() }) {
            return EmptyDayKind.NO_PLAN
        }
        // 有可训练计划且今天没排 = 休息日；有计划且排了 = 有计划预览，不算空态
        return if (!hasRunnablePlanForWeekday(templates, selected.dayOfWeek.value)) {
            EmptyDayKind.REST_DAY
        } else {
            null
        }
    }

    /**
     * 休息日的「下次训练」提示。
     *
     * 等价于原版 storage.js 的 getNextPlannedInfo：从明天起最多找 7 天，
     * 取第一个排了计划的日子；offset==1 时标签是「明天」，否则用星期几。
     * 只在**休息日空态**下显示（原版调用点也在这个分支里）。
     */
    private fun nextPlanText(
        templates: List<FitnessTemplate>,
        selected: LocalDate,
        today: LocalDate,
        sessions: List<FitnessSessionSummary>
    ): String {
        // 四种情况都不该提示，合并成一个守卫（detekt ReturnCount 上限 4）：
        // 已有记录 / 过去日期 / 一个计划都没有 / 今天本来就排了计划
        val restDay = sessions.none { it.dateEpochDay == selected.toEpochDay() } &&
            !selected.isBefore(today) &&
            templates.any { FitnessPlans.decodeItems(it.itemsJson).isNotEmpty() } &&
            !hasRunnablePlanForWeekday(templates, selected.dayOfWeek.value)
        if (!restDay) return ""
        for (offset in 1L..7L) {
            val d = selected.plusDays(offset)
            val tpl = templates.firstOrNull {
                it.weekday == d.dayOfWeek.value &&
                    FitnessPlans.decodeItems(it.itemsJson).isNotEmpty()
            } ?: continue
            val label = nextPlanDayLabel(
                offset = offset,
                selectedDay = selected,
                today = today,
                weekdayLabel = d.dayOfWeek.getDisplayName(TextStyle.SHORT, fitnessDisplayLocale()),
                tomorrowLabel = if (fitnessDisplayLocale().language == Locale.CHINESE.language) {
                    "明天"
                } else {
                    "Tomorrow"
                }
            )
            val prefix = if (fitnessDisplayLocale().language == Locale.CHINESE.language) "下次训练：" else "Next workout: "
            return prefix + label + " " + tpl.name
        }
        return ""
    }


    /**
     * 日历展示月的锚点，与生活模块 weekAnchorMonth 同口径：
     * 选中日在本周内取选中月，否则今天在本周内取今天月，否则取周首日所在月。
     * 月视图直接取选中日所在月。标题和「非本月灰字」共用它，避免两处口径打架。
     */
    private fun weekAnchorMonth(weekStart: LocalDate, selected: LocalDate, today: LocalDate): YearMonth {
        val weekEnd = weekStart.plusDays(6)
        return when {
            selected >= weekStart && selected <= weekEnd -> YearMonth.from(selected)
            today >= weekStart && today <= weekEnd -> YearMonth.from(today)
            else -> YearMonth.from(weekStart)
        }
    }

    /** 周/月切换（原版 toggleCalMode）。 */
    fun toggleCalMode() {
        calMode.value = if (calMode.value == CalMode.WEEK) CalMode.MONTH else CalMode.WEEK
    }

    // 把"选中的日期"和"日历粒度"合成一个流：combine 的重载最多 5 个，
    // 已经用满；再拆一个流就得嵌套 combine，可读性反而更差。
    private val view = combine(selectedDay, calMode) { day, mode -> day to mode }

    val state: StateFlow<FitnessUiState> = combine(
        view,
        repository.observeTrainedDays(),
        repository.observeActiveSession(),
        repository.observeTemplates(),
        repository.observeAllSessions(),
        combine(repository.observeStats(), repository.observeSessionExerciseLines()) { s, l -> s to l },
        currentDay
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val first = values[0] as Pair<LocalDate, CalMode>
        val (day, mode) = first
        val trained = values[1] as Set<Long>
        val active = values[2] as FitnessSessionSummary?
        val templates = values[3] as List<FitnessTemplate>
        val sessions = values[4] as List<FitnessSessionSummary>
        @Suppress("UNCHECKED_CAST")
        val statsAndLines = values[5] as Pair<FitnessStats, Map<Long, List<com.palmnote.data.db.dao.FitnessSessionExerciseLine>>>
        val stats = statsAndLines.first
        val allLines = statsAndLines.second
        val today = values[6] as LocalDate
        val monday = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val displayMonth = when (mode) {
            CalMode.WEEK -> weekAnchorMonth(monday, day, today)
            CalMode.MONTH -> YearMonth.from(day)
        }

        // 周模式：7 天；月模式：整月，并向前对齐到周一、向后补齐整行，
        // 否则月历每一行都会错位（第一行从周三开始、最后一行缺格）。
        val days: List<LocalDate> = if (mode == CalMode.WEEK) {
            (0L..6L).map { monday.plusDays(it) }
        } else {
            val first = day.withDayOfMonth(1)
            val start = first.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val last = day.with(TemporalAdjusters.lastDayOfMonth())
            val end = last.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
            generateSequence(start) { d -> if (d < end) d.plusDays(1) else null }.toList()
        }

        FitnessUiState(
            calMode = mode,
            selectedDay = day,
            isToday = day == today,
            weekDays = days.map { date ->
                FitnessDayCell(
                    date = date,
                    epochDay = date.toEpochDay(),
                    trained = trained.contains(date.toEpochDay()),
                    isToday = date == today,
                    isSelected = date == day,
                    weekdayLabel = date.dayOfWeek.getDisplayName(TextStyle.SHORT, fitnessDisplayLocale()),
                    isInDisplayedPeriod = YearMonth.from(date) == displayMonth
                )
            },
            // 标题与「非本月灰字」共用 displayMonth：跨月周锚定选中日所在月，
            // 月视图锚定选中日所在月，不再用「出现天数最多」的近似口径。
            calendarYear = displayMonth.year,
            calendarMonth = displayMonth.monthValue,
            activeSession = active,
            daySessions = sessions.filter { it.dateEpochDay == day.toEpochDay() },
            sessionLines = sessions
                .filter { it.dateEpochDay == day.toEpochDay() }
                .mapNotNull { s -> allLines[s.id]?.let { s.id to it } }
                .toMap(),
            templates = templates
                .sortedWith(
                    // 原版 `pages/templates/index.js`：
                    // `.sort((a, b) => (a.weekday || 99) - (b.weekday || 99))`
                    // 注释原文「排了训练日的在前（周一到周日），没排的在后」。
                    // 即按周几升序，未排期（weekday = 0）当作 99 压到最后。
                    // 之前用的是「选中日那天顶到最前」，与原版口径不符，已改正。
                    // 稳定排序：同 weekday（含全部 weekday = 0）内保持 DAO 的 sortOrder 原序。
                    compareBy<FitnessTemplate> { if (it.weekday in 1..7) it.weekday else UNASSIGNED_WEEKDAY }
                )
                .map { template ->
                    val items = FitnessPlans.decodeItems(template.itemsJson)
                    FitnessTemplateView(
                        template = template,
                        itemCount = items.size,
                        summary = items.take(MAX_SUMMARY_ITEMS).joinToString(" · ") { it.exerciseName },
                        estMinutes = FitnessPlans.estimateMinutes(items),
                        items = items
                    )
                },
            // 本周进度（原版 weekText）。只在本周内显示。
            weekProgressText = weekProgress(
                trained = trained, templates = templates, today = today, selected = day
            ),
            plannedPreview = plannedPreview(templates, day, today, sessions),
            emptyKind = emptyKind(templates, day, today, sessions),
            nextPlanText = nextPlanText(templates, day, today, sessions),
            stats = stats,
            suggestion = FitnessPlans.suggestionForWeekday(day.dayOfWeek.value).name,
            ready = true
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FitnessUiState())

    /** 训练记录条数（用于空态判断，避免 UI 再组合一次 stats）。 */
    val hasAnySession: StateFlow<Boolean> = repository.observeAllSessions()
        .map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    init {
        viewModelScope.launch { repository.ensureBuiltInTemplates() }
    }

    fun selectDay(date: LocalDate) {
        selectedDay.value = date
    }

    fun moveWeek(offsetWeeks: Int) {
        selectedDay.value = selectedDay.value.plusWeeks(offsetWeeks.toLong())
    }

    /** 日历左右滑动：周视图按周移动，月视图按月移动。 */
    fun moveCalendarPeriod(offset: Int) {
        selectedDay.value = when (calMode.value) {
            CalMode.WEEK -> selectedDay.value.plusWeeks(offset.toLong())
            CalMode.MONTH -> selectedDay.value.plusMonths(offset.toLong())
        }
    }

    /** 回到今天。 */
    fun backToToday() {
        selectedDay.value = LocalDate.now()
    }

    /**
     * 用某个计划模板开始训练。
     *
     * 清单 = **拉伸（练前）+ 正式动作 + 拉伸（练后）**，与原版一致：
     * 原版给每个蓝图带一个 `stretch` 键，开练时自动把对应拉伸包挂到首尾。
     *
     * 为什么首尾各挂一次：练前是为了把关节活动开（静态拉伸放在练前其实有争议，
     * 但这是原版的做法，且这些动作幅度温和），练后那次才是主要的。
     * 拉伸的组是同两套秒数，不去重 —— 重复的仪式感本身是训练流程的一部分。
     */
    fun startFromTemplate(template: FitnessTemplateView, onStarted: (Long) -> Unit) {
        if (template.items.isEmpty()) return
        val stretch = FitnessPlans.instantiateStretch(stretchKeyOf(template.template.name))
        val startDate = sessionDateForStart(selectedDay.value, LocalDate.now())
        viewModelScope.launch {
            sessionStartGate.runIfIdle {
                val id = repository.startSession(
                    dateEpochDay = startDate.toEpochDay(),
                    title = template.template.name,
                    items = stretch + template.items + stretch,
                    templateId = template.template.id
                )
                onStarted(id)
            }
        }
    }

    /**
     * 计划对应的拉伸包键。
     *
     * 内置模板按名字匹配 [FitnessPlans.builtIns]；用户自建的计划没有键，
     * 返回空串 —— **不猜**（"推日"这种名字用户可能用来练腿）。
     */
    private fun stretchKeyOf(templateName: String): String =
        FitnessPlans.builtIns.firstOrNull { it.name == templateName }?.stretchKey.orEmpty()

    /** 开一次空训练（进去再加动作）。 */
    fun startEmpty(onStarted: (Long) -> Unit) {
        val startDate = sessionDateForStart(selectedDay.value, LocalDate.now())
        viewModelScope.launch {
            sessionStartGate.runIfIdle {
                val id = repository.startSession(
                    dateEpochDay = startDate.toEpochDay(),
                    title = "",
                    items = emptyList(),
                    templateId = null
                )
                onStarted(id)
            }
        }
    }

    fun finishSession(sessionId: Long) {
        viewModelScope.launch { repository.finishSession(sessionId) }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch { repository.deleteSession(sessionId) }
    }

    private companion object {
        const val DAY_REFRESH_INTERVAL_MS = 60_000L
        /**
         * 计划摘要里最多列几个动作名。
         *
         * 这个摘要只服务 [FitnessTemplateView.summary] 的兜底用途（原版对应字段是
         * `sub` 一行文本）；计划区列表行本身已改成「周X · N 个动作 · 约 M 分钟」口径，
         * 不再读它。取 4 与预览卡 `MAX_PREVIEW_ITEMS` 对齐，避免两处口径分叉。
         */
        const val MAX_SUMMARY_ITEMS = 4

        /**
         * 未排期计划在排序里的替代周几。
         *
         * 原版 `(a.weekday || 99)`：weekday 为 0（未排期）时取 99，自然排到周一至周日之后。
         * 这里用同一个数，保证列表顺序与原版逐行一致。
         */
        const val UNASSIGNED_WEEKDAY = 99
    }
}
