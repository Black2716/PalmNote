package com.palmnote.domain.repository

import com.palmnote.data.db.dao.FitnessSessionExerciseLine
import com.palmnote.data.db.entity.FitnessSession
import com.palmnote.data.db.entity.FitnessSet
import com.palmnote.data.db.entity.FitnessTemplate
import com.palmnote.data.db.entity.FitnessWeight
import com.palmnote.domain.model.FitnessPart
import com.palmnote.domain.model.FitnessPlanItem
import com.palmnote.domain.model.FitnessSessionSummary
import com.palmnote.domain.util.FitnessPlans
import kotlinx.coroutines.flow.Flow

/** 训练详情：会话本体 + 全部组明细 + 汇总。 */
data class FitnessSessionDetail(
    val session: FitnessSession,
    val sets: List<FitnessSet>,
    val summary: FitnessSessionSummary
)

/** 某动作上一次练到的数值（训练页「上次」列用）。 */
data class FitnessLastPerformanceView(
    val weightKg: Float,
    val reps: Int,
    val durationSec: Int,
    /** 上次这一组的主观强度：""/easy/hard。驱动本次起始重量微调。 */
    val rpe: String = ""
)

/** 单个动作在总结页里的一行：本次 vs 上次。 */
data class FitnessExerciseDelta(
    val exerciseId: String,
    val name: String,
    val partKey: String,
    val doneSets: Int,
    val totalReps: Int,
    val volumeKg: Float,
    val bestWeightKg: Float,
    /** 上一次同动作的容量；null = 本次是这个动作第一次练（或上次没有它）。 */
    val previousVolumeKg: Float? = null,
    /** 容量变化量；两者任一为空时为 null。 */
    val volumeDeltaKg: Float? = null
)

/** 一次训练的总结：整体指标 + 逐动作对比。 */
data class FitnessSessionReport(
    val summary: FitnessSessionSummary,
    val exercises: List<FitnessExerciseDelta>,
    /** 对比的上一次训练 id；null = 没有可比对象。 */
    val previousSessionId: Long? = null,
    val totalVolumeKg: Float = 0f,
    val previousTotalVolumeKg: Float? = null,
    /** 本次训练创造了"最重一组"新纪录的动作名（可为空）。 */
    val personalRecords: List<String> = emptyList()
)

/** 某动作在单次训练里的表现（历史曲线的一个点）。 */
data class FitnessHistoryPoint(
    val sessionId: Long,
    val epochDay: Long,
    val bestWeightKg: Float,
    val volumeKg: Float,
    val doneSets: Int
)

/** 某动作的全部历史（供详情页画曲线）。 */
data class FitnessExerciseHistory(
    val exerciseId: String,
    val points: List<FitnessHistoryPoint>,
    /** 历史最重一组；空历史时为 0。 */
    val bestWeightKg: Float = 0f,
    /** 最近一次的最重一组；空历史时为 0。 */
    val latestWeightKg: Float = 0f,
    /** 首末两次的重量差（kg）；不足两次为 null。 */
    val weightGainKg: Float? = null
)

/** 统计区间的粒度。 */
enum class StatsRange { WEEK, MONTH, YEAR }

/**
 * 柱状图的一根柱子。
 *
 * 对齐 OpenFitLog `utils/storage.js` 的 `getSummaryStats`：
 *   `const buckets = []; // { key, label, minutes }`（storage.js:1215）
 * 三种粒度分别建桶：周 = 7 根（一~日），月 = 当月每一天，年 = 12 根。
 *
 * [label] 为空串表示这根下方不写字（原版月视图只在 1 号与 5 的倍数处标数字，
 * 见 storage.js:1234 的 label 取值逻辑：d 为 1 或 5 的倍数时取日期字符串，否则空串），
 * 由 UI 决定画不画，而不是在这里丢掉。
 */
data class StatsBucket(
    /** 桶标识：周/月为 epochDay，年为「1..12」的月份号；与 [label] 一起构成 key。 */
    val key: String,
    val label: String,
    val minutes: Int
)

/**
 * 各部位的组数分布（原版 `parts`）。
 *
 * 原版 storage.js:1272-1276 只统计**力量动作**：
 *   `// 部位分布只算力量动作；拉伸和有氧不按组数比`
 *   `if (meta && isTimedCat(meta.cat)) return;`
 * 排序为组数降序（storage.js:1305 `.sort((a, b) => b.sets - a.sets)`）。
 */
data class StatsPartSlice(
    val part: FitnessPart,
    val sets: Int
)

/**
 * 某区间内的训练统计。
 *
 * [dailyMinutes] 按 epochDay 给「那天练了多少分钟」，热力图直接用它。
 * 同一天多次训练在这里**已经合并**（一天一个键），
 * 否则热力图上同一天会画出两个点。
 */
data class FitnessStatsRange(
    val range: StatsRange,
    /** 区间内完成的训练总分钟数。 */
    val totalMinutes: Int,
    /** 区间内总容量（kg）。 */
    val totalVolumeKg: Float,
    /** 区间内有训练的天数。 */
    val trainedDays: Int,
    /** 区间内的训练次数。 */
    val sessionCount: Int,
    /** epochDay → 当天训练分钟数；只含有训练的日子。 */
    val dailyMinutes: Map<Long, Int>,
    /** 区间起点与终点（含），供 UI 显示「11月3日 – 11月9日」。 */
    val fromDay: Long,
    val toDay: Long,
    /**
     * 柱状图的桶，顺序即绘制顺序。
     *
     * 原版 storage.js:1306 把它与 rangeLabel/trainDays 并列返回；UI 侧 summary/index.js:127
     * 读 `this.data.stats.buckets || []`，空数组时 drawChart 直接 return（index.js:140-141）。
     */
    val buckets: List<StatsBucket> = emptyList(),
    /** 各部位组数，已按组数降序；空表示区间内没有任何力量组。 */
    val parts: List<StatsPartSlice> = emptyList(),
    /** 区间内练过的**去重动作数**（原版 `exerciseCount: usedExercises.size`，storage.js:1302）。 */
    val exerciseCount: Int = 0,
    /** 区间内完成的总组数（原版 `totalSets`，storage.js:1300）。 */
    val totalSets: Int = 0
)

/** 训练模块的累计统计。 */
data class FitnessStats(
    val totalVolumeKg: Float = 0f,
    val trainedDays: Int = 0,
    val sessionCount: Int = 0
)

/**
 * 健身训练的仓储契约。
 *
 * 全部本地读写（local-first）：没有网络、没有云同步入口，模块内不存在任何权限请求 ——
 * 这是与 OpenFitLog 的又一处刻意分叉（原版留了可选的云同步面板与服务端目录）。
 */
interface FitnessRepository {

    /** 进行中的训练；没有则 null。 */
    fun observeActiveSession(): Flow<FitnessSessionSummary?>

    /** 指定区间（epochDay）内的训练，按日期升序。 */
    fun observeSessionsBetween(fromDay: Long, toDay: Long): Flow<List<FitnessSessionSummary>>

    fun observeAllSessions(): Flow<List<FitnessSessionSummary>>

    fun observeTrainedDays(): Flow<Set<Long>>

    fun observeTemplates(): Flow<List<FitnessTemplate>>

    fun observeStats(): Flow<FitnessStats>

    /**
     * 每次训练的逐动作摘要，按 sessionId 分组。
     *
     * 首页记录卡要「一行一个动作」，而 [FitnessSessionSummary] 只有汇总数字。
     * 返回 Map 而不是 List：调用方几乎总是按会话取，分组一次省掉每张卡的过滤。
     */
    fun observeSessionExerciseLines(): Flow<Map<Long, List<FitnessSessionExerciseLine>>>

    /**
     * 某区间的统计（周/月/年）。
     *
     * [anchorDay] 是区间内的任意一天 —— 由它推出整周/整月/整年的边界，
     * 这样"翻到上一周"只需要改 anchor，不必让调用方自己算边界。
     */
    fun observeStatsRange(range: StatsRange, anchorDay: Long): Flow<FitnessStatsRange>

    fun observeDetail(sessionId: Long): Flow<FitnessSessionDetail?>

    /** 各动作上一次（不含本次会话）练到的数据，key = exerciseId。 */
    fun observeLastPerformances(sessionId: Long): Flow<Map<String, FitnessLastPerformanceView>>

    /**
     * 训练总结：整体指标 + 逐动作与上一次同标题训练的对比。
     *
     * "与上一次比"而不是"与历史最佳比"：练完当下最想知道的是
     * 「这次比上次多做了多少」，最佳纪录是另一个问题（已在 [personalRecords] 里单列）。
     */
    fun observeSessionReport(sessionId: Long): Flow<FitnessSessionReport?>

    /**
     * 某动作的历史曲线。
     *
     * 只统计**已结束**的训练（未结束的会话在库里还是"进行中"，把它的点画上去，
     * 曲线会随用户每组操作上下跳 —— 那是噪声不是趋势）。
     */
    fun observeExerciseHistory(exerciseId: String): Flow<FitnessExerciseHistory>

    /**
     * 开始一次训练。会先把上一次未收尾的训练结束掉（不允许两条并存），
     * 返回新会话 id。
     */
    /**
     * 开始一次训练。
     *
     * [recomputeWeights] 默认 true：开练时按当前画像（最近体重 + 经验档位）**重新估算**
     * 每个动作的起始重量，而不是沿用计划里冻结的旧值。模板只负责结构与组次数，
     * 重量必须每次现算 —— 否则记了体重也不会影响训练建议。
     */
    suspend fun startSession(
        dateEpochDay: Long,
        title: String,
        items: List<FitnessPlanItem>,
        templateId: Long?,
        recomputeWeights: Boolean = true
    ): Long

    /** 结束训练：冻结时长、写入 finishedAt。已结束的会话重复调用无副作用。 */
    suspend fun finishSession(sessionId: Long)

    suspend fun deleteSession(sessionId: Long)

    /** 更新一组的重量/次数/完成状态；同动作后续未完成的组会跟随新的重量与次数。 */
    suspend fun updateSet(
        setId: Long,
        weightKg: Float,
        reps: Int,
        durationSec: Int,
        done: Boolean,
        followSameExercise: Boolean = true
    )

    /** 给进行中的训练追加一个动作（训练中临时加练）。 */
    suspend fun appendExercise(sessionId: Long, item: FitnessPlanItem)

    /**
     * 给某个动作追加一组（原版 pages/session/index.js:392 addSet）。
     *
     * 新组复制上一组的重量/次数/时长/休息，done = false ——
     * 原版同一处：next = { weight: prev ? prev.weight : 0, reps: prev ? prev.reps : 10, done: false }。
     * 组号由调用方按「现有最大 setIndex + 1」给出。
     */
    suspend fun insertSet(set: FitnessSet): Long

    /**
     * 删除一组并重排剩余组号（原版 pages/session/index.js:410 openSetMenu）。
     *
     * 原版守卫：if (entry.sets.length <= 1) return; —— 至少留一组。
     * 返回 false 表示因守卫未执行删除（调用方据此决定是否提示）。
     */
    suspend fun deleteSet(set: FitnessSet): Boolean

    /**
     * 把某个动作上移 / 下移一位（原版 pages/session/index.js:441-447 moveExercise）。
     *
     * 原版是数组 splice：`const [entry] = list.splice(from, 1); list.splice(to, 0, entry);`。
     * 本模块 orderIndex 落库，等价的写法是**交换两个 orderIndex**，
     * 且必须放在同一事务里 —— 两次 update 中间崩溃会让两个动作撞到同一个 orderIndex，
     * 而页面是按 orderIndex 分组的，撞车后它们会合成一张卡。
     */
    suspend fun moveExercise(sessionId: Long, fromOrder: Int, toOrder: Int)

    /**
     * 移除一个动作（连同它的全部组）。
     *
     * 原版 pages/session/index.js:449-459 removeExercise：先 confirm 再 splice。
     * 确认在 UI 层，这里只负责删。
     */
    suspend fun removeExercise(sessionId: Long, orderIndex: Int)

    /**
     * 改某个动作的组间休息（原版 pages/session/index.js:247-254 pickSmallRest）。
     *
     * 只改 restSec（组间小休），不动换动作大休 ——
     * 后者的绝对值在原版里是按动作类型查表算的，本模块用 `restSec + 30` 现算，没有落库字段。
     */
    suspend fun updateExerciseRest(sessionId: Long, orderIndex: Int, restSec: Int)

    /** 某次训练里是否已有某个动作（详情页主按钮状态判定用）。 */
    suspend fun hasExercise(sessionId: Long, exerciseId: String): Boolean

    /** 首次使用时播种内置计划模板；已有模板则不动。 */
    suspend fun ensureBuiltInTemplates()

    /** 单个计划模板（编辑页用）。 */
    fun observeTemplate(templateId: Long): Flow<FitnessTemplate?>

    /**
     * 新建或更新计划模板。
     *
     * id 为 0 表示新建；返回落库后的 id。内置模板也可以改（用户自己的计划自己作主），
     * 但改过之后 [FitnessTemplate.builtIn] 保持原值，便于以后区分来源。
     */
    suspend fun saveTemplate(template: FitnessTemplate): Long

    /**
     * 删除计划模板。**内置模板同样可删**（有意为之，不是遗漏）。
     *
     * 理由：内置的三套推/拉/腿是首次进入时播种的「起点」，不是需要保护的资产。
     * 用户可能只练自己的计划，留着三套用不上的排在列表里就是噪音。
     * 删光之后列表为空，但向导随时能重新生成一套。
     *
     * 不级联删除训练记录：历史里的动作名/重量/组数都是快照，与模板无关。
     */
    /** 记录某一组的主观强度；空串 = 取消评价。 */
    suspend fun updateSetRpe(setId: Long, rpe: String)

    suspend fun deleteTemplate(templateId: Long)

    /**
     * 向导生成：一次性写入多份计划模板。
     *
     * 批量而不是逐个 saveTemplate：生成周计划是**一个动作**，
     * 中途失败留下半个周计划比什么都不写更糟（用户会看到"练了 2 天"的计划）。
     */
    suspend fun createPlanBatch(templates: List<FitnessTemplate>): List<Long>

    // ── 体重与身体数据 ───────────────────────────────────────────

    /** 全部体重记录，按日期倒序。 */
    fun observeWeights(): Flow<List<FitnessWeight>>

    /** 最近一条体重；null = 还没记过。 */
    fun observeLatestWeight(): Flow<FitnessWeight?>

    /**
     * 记录（或覆盖）某天的体重。
     *
     * 同一天重复调用是更新而非追加，见 [FitnessWeight] 的类注释。
     */
    suspend fun upsertWeight(epochDay: Long, weightKg: Float, note: String = "")

    suspend fun deleteWeight(id: Long)

    /**
     * 起始重量估算用的用户画像。
     *
     * 体重取**最近一条记录**（没有就退回 65kg 的中性默认）；
     * 训练经验来自偏好设置。这样「记了体重」之后，下次开练的建议重量会立刻跟着变 ——
     * 这正是把体重数据接进来的理由：它不该只是一条孤立的记录。
     */
    fun observeEstimationProfile(): Flow<FitnessPlans.Profile>

    /** 更新训练经验档位（保存到偏好）。 */
    suspend fun setExperienced(value: Boolean)
}
