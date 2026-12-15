package com.palmnote.data.repository

import com.palmnote.data.db.dao.FitnessExerciseVolume
import com.palmnote.data.db.dao.FitnessSessionAgg
import com.palmnote.data.db.AppDatabase
import com.palmnote.data.db.dao.FitnessSessionDao
import androidx.room.withTransaction
import com.palmnote.data.db.dao.FitnessTemplateDao
import com.palmnote.data.db.dao.FitnessWeightDao
import com.palmnote.data.db.entity.FitnessWeight
import com.palmnote.data.datastore.FitnessProfilePrefs
import com.palmnote.data.datastore.PreferencesManager
import com.palmnote.data.db.entity.FitnessSession
import com.palmnote.data.db.entity.FitnessSet
import com.palmnote.data.db.entity.FitnessTemplate
import com.palmnote.domain.model.FitnessPlanItem
import com.palmnote.domain.model.FitnessPart
import com.palmnote.domain.model.FitnessSessionSummary
import com.palmnote.domain.repository.FitnessRepository
import com.palmnote.domain.repository.FitnessLastPerformanceView
import com.palmnote.data.db.dao.FitnessSessionExerciseLine
import com.palmnote.domain.repository.FitnessExerciseDelta
import com.palmnote.domain.repository.FitnessStatsRange
import com.palmnote.domain.repository.StatsBucket
import com.palmnote.domain.repository.StatsPartSlice
import com.palmnote.domain.repository.StatsRange
import com.palmnote.domain.repository.FitnessExerciseHistory
import com.palmnote.domain.repository.FitnessHistoryPoint
import com.palmnote.domain.repository.FitnessSessionDetail
import com.palmnote.domain.repository.FitnessSessionReport
import com.palmnote.domain.repository.FitnessStats
import com.palmnote.domain.util.FitnessPlans
import kotlinx.coroutines.flow.Flow
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 健身训练仓储实现。
 *
 * 两条实现层面的约定，值得写在这里而不是散落在调用端：
 *
 * 1. **进行中的训练只允许一条**。`startSession` 会先收尾还没结束的旧会话，
 *    否则「再开一次训练」会让两条记录同时挂在 `finishedAt IS NULL` 上，
 *    首页的活动卡片和计时器就不知道该跟哪一条。
 * 2. **结束时长按最后一次落笔算**。时长 = 最后一组的写入时间 − 开始时间，而不是
 *    「点结束的那一刻 − 开始时间」：练完忘了点结束、隔几小时才回来收尾时，
 *    后者会把一段挂机时间也算进训练时长里。这一点照搬 OpenFitLog 的 IDLE_CUTOFF 意图。
 */
@Singleton
class FitnessRepositoryImpl @Inject constructor(
    private val sessionDao: FitnessSessionDao,
    private val templateDao: FitnessTemplateDao,
    private val weightDao: FitnessWeightDao,
    private val preferences: PreferencesManager,
    /**
     * 只为 withTransaction 而注入：动作上移/下移要连着改两组 orderIndex，
     * 中途失败会让两个动作撞号并合成一张卡。其余方法仍只经 DAO。
     */
    private val appDatabase: AppDatabase
) : FitnessRepository {

    override fun observeActiveSession(): Flow<FitnessSessionSummary?> =
        combine(sessionDao.observeActiveSession(), sessionDao.observeAggregates()) { session, aggs ->
            session?.let { toSummary(it, aggs) }
        }

    override fun observeSessionsBetween(fromDay: Long, toDay: Long): Flow<List<FitnessSessionSummary>> =
        combine(sessionDao.observeBetween(fromDay, toDay), sessionDao.observeAggregates()) { sessions, aggs ->
            sessions.map { toSummary(it, aggs) }
        }

    /**
     * 区间统计。
     *
     * 复用 [observeSessionsBetween] 再在内存里聚合，而不是新写一条 SQL：
     * 健身记录是**个人量级**（一年最多几百条），一次区间查询的结果本就不大，
     * 而多一条聚合 SQL 就要多维护一处 dateEpochDay 边界逻辑（周起始是周一还是周日、
     * 闰年、跨月）。边界只在 [boundsOf] 里算一次，比散在 SQL 里可靠。
     */
    override fun observeStatsRange(range: StatsRange, anchorDay: Long): Flow<FitnessStatsRange> {
        val (from, to) = boundsOf(range, anchorDay)
        // 逐动作行与区间会话必须成对出现：部位分布要 part，练过动作数要 exerciseId，
        // 二者都只在 FitnessSessionExerciseLine 里，而分钟/容量在 FitnessSessionSummary 里。
        return combine(
            observeSessionsBetween(from, to),
            sessionDao.observeAllExerciseVolumes()
        ) { sessions, lines ->
            // **同一份会话集合**：原版 trainDays / sessionCount / totalMinutes / totalVolume / buckets
            // 全在 storage.js:1255-1293 的同一个循环里算出，且都被 storage.js:1263 的
            // `if (sum.doneSets === 0) return;` 挡过一遍 —— 空训练（0 组完成）四样都不计。
            // 分开各算各的，就会出现「KPI 说 5 次训练、柱子按 7 次画」。
            val counted = sessions.filter { !it.isActive && it.doneSets > 0 }
            // 同一天多次训练合并成一天：热力图一天只该有一个格子。
            // 每条会话先取 Math.max(1, round(秒/60))（原版 storage.js:1279），
            // 再按天相加 —— 先加后除会把「两次各 40 秒」算成 1 分钟，原版是 1+1。
            val daily = counted
                .groupBy { it.dateEpochDay }
                .mapValues { (_, list) -> list.sumOf { maxOf(1, Math.round(it.durationSec / 60f).toInt()) } }
            // 逐动作行是**全库**批量（observeAllExerciseVolumes 无 WHERE 边界），
            // 必须先按会话 id 收敛到本区间，否则部位分布会把区间外的训练也算进来。
            val inRangeIds = counted.map { it.id }.toSet()
            val inRange = lines.filter { it.sessionId in inRangeIds }
            FitnessStatsRange(
                range = range,
                totalMinutes = daily.values.sum(),
                // 原版 storage.js:1267 `totalVolume += sum.volume;` 也在 doneSets>0 之后、
                // 同一个循环里累加；sum.volume 来自 storage.js:726
                // `if (!timed) volume += num(st.weight) * num(st.reps);`（计时动作不计容量）。
                totalVolumeKg = counted.sumOf { it.volumeKg.toDouble() }.toFloat(),
                trainedDays = daily.size,
                sessionCount = counted.size,
                dailyMinutes = daily,
                fromDay = from,
                toDay = to,
                buckets = buildBuckets(range, from, to, daily),
                parts = buildParts(inRange),
                // 原版 storage.js:1269-1271 只在 `n > 0`（该动作至少完成一组）时才
                // usedExercises.add(ex.exerciseId)；没做成的动作不算「练过」。
                exerciseCount = inRange.filter { it.doneSets > 0 }.map { it.exerciseId }.toSet().size,
                totalSets = counted.sumOf { it.doneSets }
            )
        }
    }

    /**
     * 柱状图的桶。三种粒度的划分照抄原版 storage.js:1217-1245：
     * 周 = 7 天（label 为「一」~「日」），月 = 当月每一天（1 号与 5 的倍数为数字，其余空串），
     * 年 = 12 个月（label 为月份号）。
     *
     * 原版按日期字符串匹配 `buckets.find((x) => x.key === (mode === 'year' ? ds.slice(0, 7) : ds))`
     * （storage.js:1291）；这里用 epochDay / 月份号直接累加，等价但不需要格式化字符串。
     */
    private fun buildBuckets(
        range: StatsRange,
        from: Long,
        to: Long,
        daily: Map<Long, Int>
    ): List<StatsBucket> {
        val start = LocalDate.ofEpochDay(from)
        return when (range) {
            StatsRange.WEEK -> (0L..6L).map { offset ->
                val day = start.plusDays(offset)
                StatsBucket(
                    key = day.toString(),
                    // Weekday labels are presentation text; the stats UI resolves them
                    // through string resources so English does not inherit Chinese labels.
                    label = (offset + 1L).toString(),
                    minutes = daily[day.toEpochDay()] ?: 0
                )
            }
            StatsRange.MONTH -> {
                val lastDay = LocalDate.ofEpochDay(to).dayOfMonth
                (1..lastDay).map { d ->
                    val day = start.withDayOfMonth(d)
                    StatsBucket(
                        key = day.toString(),
                        // 原版 storage.js:1234 `label: d === 1 || d % 5 === 0 ? `${d}` : ''`
                        label = if (d == 1 || d % 5 == 0) d.toString() else "",
                        minutes = daily[day.toEpochDay()] ?: 0
                    )
                }
            }
            StatsRange.YEAR -> (1..12).map { m ->
                StatsBucket(
                    key = m.toString(),
                    label = m.toString(),
                    minutes = daily.filterKeys { LocalDate.ofEpochDay(it).monthValue == m }.values.sum()
                )
            }
        }
    }

    /**
     * 各部位组数，按组数降序（原版 storage.js:1303-1305）。
     *
     * 只统计力量动作：原版 storage.js:1272-1276 明确写着
     *   `// 部位分布只算力量动作；拉伸和有氧不按组数比` / `if (meta && isTimedCat(meta.cat)) return;`
     * 这里的等价物是「该动作是计时动作」——[FitnessSessionExerciseLine] 不带 timed 标记，
     * 但计时动作的组 durationSec > 0、重量恒为 0，于是 totalReps 与 volume 全为 0；
     * 用它判定既不需要额外查表，也与 SQL 里的 `durationSec = 0` 口径一致。
     */
    private fun buildParts(lines: List<FitnessSessionExerciseLine>): List<StatsPartSlice> {
        return lines
            // 未做成的组不计；计时动作 totalReps 恒为 0，一并被这条排除
            // （原版 if (meta && isTimedCat(meta.cat)) return; 的等价物）。
            .filter { it.doneSets > 0 && it.totalReps > 0 }
            .groupBy { FitnessPart.fromKey(it.part) }
            .map { (part, group) -> StatsPartSlice(part = part, sets = group.sumOf { it.doneSets }) }
            .sortedByDescending { it.sets }
    }

    private companion object {
        /** 上移/下移的中间态 orderIndex。负数不可能与真实顺序值（0 起）冲突。 */
        const val TEMP_ORDER_SENTINEL = -1
    }

    /** 区间边界。周一为一周之首（ISO），与原版一致。 */
    private fun boundsOf(range: StatsRange, anchorDay: Long): Pair<Long, Long> {
        val anchor = LocalDate.ofEpochDay(anchorDay)
        return when (range) {
            StatsRange.WEEK -> {
                val monday = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                monday.toEpochDay() to monday.plusDays(6).toEpochDay()
            }
            StatsRange.MONTH -> {
                val first = anchor.withDayOfMonth(1)
                first.toEpochDay() to anchor.with(TemporalAdjusters.lastDayOfMonth()).toEpochDay()
            }
            StatsRange.YEAR -> {
                val first = anchor.withDayOfYear(1)
                first.toEpochDay() to anchor.with(TemporalAdjusters.lastDayOfYear()).toEpochDay()
            }
        }
    }

    override fun observeSessionExerciseLines(): Flow<Map<Long, List<FitnessSessionExerciseLine>>> =
        sessionDao.observeAllExerciseVolumes().map { rows -> rows.groupBy { it.sessionId } }

    override fun observeAllSessions(): Flow<List<FitnessSessionSummary>> =
        combine(sessionDao.observeAll(), sessionDao.observeAggregates()) { sessions, aggs ->
            sessions.map { toSummary(it, aggs) }
        }

    override fun observeTrainedDays(): Flow<Set<Long>> =
        sessionDao.observeTrainedDays().map { it.toSet() }

    override fun observeTemplates(): Flow<List<FitnessTemplate>> = templateDao.observeAll()

    override fun observeStats(): Flow<FitnessStats> =
        combine(
            sessionDao.observeTotalVolume(),
            sessionDao.observeTrainedDayCount(),
            sessionDao.observeSessionCount()
        ) { volume, days, count -> FitnessStats(volume, days, count) }

    override fun observeLastPerformances(sessionId: Long): Flow<Map<String, FitnessLastPerformanceView>> =
        sessionDao.observeLastPerformances(sessionId).map { rows ->
            rows.associate {
                it.exerciseId to FitnessLastPerformanceView(
                    weightKg = it.weightKg,
                    reps = it.reps,
                    durationSec = it.durationSec,
                    rpe = it.rpe
                )
            }
        }

    override fun observeDetail(sessionId: Long): Flow<FitnessSessionDetail?> =
        combine(
            sessionDao.observeSession(sessionId),
            sessionDao.observeSets(sessionId),
            sessionDao.observeAggregateFor(sessionId)
        ) { session, sets, agg ->
            session?.let {
                FitnessSessionDetail(
                    session = it,
                    sets = sets,
                    summary = toSummary(it, listOfNotNull(agg))
                )
            }
        }

    /**
     * 开始一次训练。
     *
     * [recomputeWeights] = true 时（默认），每个动作的起始重量会**按当前画像重新估算**，
     * 而不是沿用模板里冻结的 [FitnessPlanItem.startWeightKg]。
     *
     * 这一条是必须的：模板在首次播种时就写入了当时的估算值（用的是 65kg 中性基准），
     * 之后用户记了体重、或者勾了「有训练经验」，模板里的数字不会自己变 ——
     * 若开练时直接沿用，体重功能就只是躺在另一个页面上的一条记录，对训练毫无影响。
     * 模板保留的是**结构与组次数**，重量每次开练现算。
     */
    override suspend fun startSession(
        dateEpochDay: Long,
        title: String,
        items: List<FitnessPlanItem>,
        templateId: Long?,
        recomputeWeights: Boolean
    ): Long {
        // 收尾遗留的进行中训练：用它的最后一组时间冻结时长，不把挂机算进去。
        sessionDao.activeSession()?.let { stale -> finishSession(stale.id) }

        val now = System.currentTimeMillis()
        val sessionId = sessionDao.insertSession(
            FitnessSession(
                dateEpochDay = dateEpochDay,
                title = title,
                startedAt = now,
                planTemplateId = templateId,
                templateNameSnapshot = title,
                createdAt = now
            )
        )
        val profile = estimateProfile()
        // 向导生成的计划目标保存在动作上；编辑计划新增的动作可能没有目标，
        // 因此先从本 session 的动作集合中找首个有效目标作为 fallback。
        val sessionGoal = items.firstNotNullOfOrNull { item ->
            item.goalKey?.takeIf(::isValidGoalKey)
        }
        // 上次各动作的反馈：只看 RPE，用它的倍率微调本次起始重量。
        // 放在这里而不是 estimateWeight 内部，是因为估算是纯函数（只依赖画像），
        // 而 RPE 是"历史数据"，混进去会让纯函数变成有状态的。
        val lastRpe = if (recomputeWeights) {
            sessionDao.lastPerformancesOnce(0L).associate { it.exerciseId to it.rpe }
        } else {
            emptyMap()
        }
        val sets = items.flatMapIndexed { orderIndex, item ->
            val part = FitnessPart.fromKey(item.partKey)
            val weight = if (recomputeWeights && item.durationSec == 0) {
                val goal = item.goalKey?.takeIf(::isValidGoalKey) ?: sessionGoal ?: profile.goal
                val base = FitnessPlans.estimateWeight(item.exerciseId, profile.copy(goal = goal))
                // 负重量已扣过器材档位取整，这里再乘一次倍率后重新取整，
                // 否则会出现 31.5kg 这种健身房配不出来的重量。
                val factor = FitnessPlans.rpeWeightFactor(lastRpe[item.exerciseId].orEmpty())
                FitnessPlans.roundForEquipment(base * factor, item.exerciseId)
            } else {
                item.startWeightKg
            }
            (1..item.sets.coerceAtLeast(1)).map { setIndex ->
                FitnessSet(
                    sessionId = sessionId,
                    exerciseId = item.exerciseId,
                    exerciseName = item.exerciseName,
                    part = part.key,
                    orderIndex = orderIndex,
                    setIndex = setIndex,
                    weightKg = weight,
                    reps = item.reps,
                    durationSec = item.durationSec,
                    // 把生成计划时按目标算好的休息写进每一组：
                    // 训练时只看得到动作元数据，看不到"用户选的是什么目标"。
                    restSec = item.restSec,
                    done = false,
                    createdAt = now
                )
            }
        }
        if (sets.isNotEmpty()) sessionDao.insertSets(sets)
        return sessionId
    }

    override suspend fun finishSession(sessionId: Long) {
        val session = sessionDao.getSession(sessionId) ?: return
        if (session.finishedAt != null) return
        val sets = sessionDao.setsFor(sessionId)
        val lastTouched = sets.maxOfOrNull { it.createdAt } ?: session.startedAt
        val elapsedSec = ((lastTouched - session.startedAt).coerceAtLeast(0L) / 1000L).toInt()
        sessionDao.updateSession(
            session.copy(
                finishedAt = System.currentTimeMillis(),
                // 至少记 1 分钟：开了就关也给个非零时长，避免列表里出现「0 分钟」的怪记录。
                durationSec = elapsedSec.coerceAtLeast(60)
            )
        )
    }

    override suspend fun deleteSession(sessionId: Long) {
        sessionDao.deleteSetsFor(sessionId)
        sessionDao.deleteSession(sessionId)
    }

    override suspend fun updateSet(
        setId: Long,
        weightKg: Float,
        reps: Int,
        durationSec: Int,
        done: Boolean,
        followSameExercise: Boolean
    ) {
        val session = sessionDao.activeSessionForSet(setId) ?: return
        val sets = sessionDao.setsFor(session.id)
        val target = sets.firstOrNull { it.id == setId } ?: return
        sessionDao.updateSet(
            target.copy(
                weightKg = weightKg,
                reps = reps,
                durationSec = durationSec,
                done = done,
                createdAt = System.currentTimeMillis()
            )
        )
        // 同动作联动：改了重量/次数后，后面还没做的组跟着改，避免一组组重填。
        if (followSameExercise) {
            sets.filter {
                it.id != setId &&
                    it.exerciseId == target.exerciseId &&
                    it.orderIndex == target.orderIndex &&
                    it.setIndex > target.setIndex &&
                    !it.done
            }.forEach { follower ->
                sessionDao.updateSet(
                    follower.copy(weightKg = weightKg, reps = reps, durationSec = durationSec)
                )
            }
        }
    }

    /**
     * 给某个动作追加一组。
     *
     * 原版 pages/session/index.js:392-407 addSet：新组复制**最后一组**的数值，done = false。
     * 这里同样取同 orderIndex 的最后一条作为模板；该动作尚无组时按 0 重量 / 10 次兜底
     * （原版 `reps: prev ? prev.reps : 10` 的同一兜底值）。
     */
    override suspend fun insertSet(set: FitnessSet): Long {
        val session = sessionDao.getSession(set.sessionId) ?: return -1L
        val siblings = sessionDao.setsFor(session.id).filter { it.orderIndex == set.orderIndex }
        val prev = siblings.maxByOrNull { it.setIndex }
        return sessionDao.insertSet(
            FitnessSet(
                sessionId = session.id,
                exerciseId = set.exerciseId,
                exerciseName = set.exerciseName,
                part = set.part,
                orderIndex = set.orderIndex,
                // 组号接在最后一条之后；原版靠数组下标自然递增，我们落库所以要显式给。
                setIndex = (prev?.setIndex ?: 0) + 1,
                weightKg = prev?.weightKg ?: 0f,
                reps = prev?.reps ?: 10,
                durationSec = prev?.durationSec ?: 0,
                restSec = prev?.restSec ?: 0,
                done = false,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    /**
     * 删除一组并重排剩余组号。
     *
     * 原版 pages/session/index.js:410-426 openSetMenu 的两条关键语义：
     * 1. `if (entry.sets.length <= 1) return;` —— 至少留一组，删到 0 组会让这个动作在页面上消失；
     * 2. 删除后调 `this.viewSets(entry)` 重渲染，而 viewSets 用**数组下标**当组号
     *    （index.js:149 `entry.sets.map((st, index) => ({ index, ... }))`），
     *    所以原版删中间一组后组号会自然收拢。本模块 setIndex 落库，必须显式重排。
     */
    override suspend fun deleteSet(set: FitnessSet): Boolean {
        val session = sessionDao.activeSessionForSet(set.id) ?: return false
        val siblings = sessionDao.setsFor(session.id)
            .filter { it.orderIndex == set.orderIndex }
            .sortedBy { it.setIndex }
        if (siblings.size <= 1) return false
        sessionDao.deleteSet(set.id)
        // 重排：删掉的那一组之后的组号整体前移一位，保持 1..n 连续。
        siblings
            .filter { it.id != set.id && it.setIndex > set.setIndex }
            .forEach { rest -> sessionDao.updateSet(rest.copy(setIndex = rest.setIndex - 1)) }
        return true
    }

    /**
     * 动作上移 / 下移。
     *
     * 原版 pages/session/index.js:441-447：`splice(from,1)` 再 `splice(to,0,entry)`，
     * 本质是交换两个位置。这里等价地交换两组 orderIndex，**放在同一事务里** ——
     * 两次 UPDATE 之间若失败，两个动作会共用同一个 orderIndex，
     * 而页面按 orderIndex 分组（FitnessSessionViewModel 的 groupBy），撞号即合成一张卡。
     */
    override suspend fun moveExercise(sessionId: Long, fromOrder: Int, toOrder: Int) {
        if (fromOrder == toOrder) return
        appDatabase.withTransaction {
            // 先挪到临时负值：直接把 from 改成 to 会与目标撞号，
            // 中间态必须是一个不可能与现有值相等的数。
            sessionDao.moveOrderIndex(sessionId, fromOrder, TEMP_ORDER_SENTINEL)
            sessionDao.moveOrderIndex(sessionId, toOrder, fromOrder)
            sessionDao.moveOrderIndex(sessionId, TEMP_ORDER_SENTINEL, toOrder)
        }
    }

    /** 移除一个动作的全部组（原版 pages/session/index.js:449-459 removeExercise）。 */
    override suspend fun removeExercise(sessionId: Long, orderIndex: Int) {
        appDatabase.withTransaction {
            sessionDao.setsFor(sessionId)
                .filter { it.orderIndex == orderIndex }
                .forEach { sessionDao.deleteSet(it.id) }
        }
    }

    /** 改组间休息（原版 pages/session/index.js:247-254 pickSmallRest）。 */
    override suspend fun updateExerciseRest(sessionId: Long, orderIndex: Int, restSec: Int) {
        sessionDao.updateRestForExercise(sessionId, orderIndex, restSec)
    }

    override suspend fun appendExercise(sessionId: Long, item: FitnessPlanItem) {
        val session = sessionDao.getSession(sessionId) ?: return
        val existing = sessionDao.setsFor(sessionId)
        val nextOrder = (existing.maxOfOrNull { it.orderIndex } ?: -1) + 1
        val now = System.currentTimeMillis()
        val sets = (1..item.sets.coerceAtLeast(1)).map { setIndex ->
            FitnessSet(
                sessionId = session.id,
                exerciseId = item.exerciseId,
                exerciseName = item.exerciseName,
                part = FitnessPart.fromKey(item.partKey).key,
                orderIndex = nextOrder,
                setIndex = setIndex,
                weightKg = item.startWeightKg,
                reps = item.reps,
                durationSec = item.durationSec,
                done = false,
                createdAt = now
            )
        }
        sessionDao.insertSets(sets)
    }

    override suspend fun ensureBuiltInTemplates() {
        if (templateDao.count() > 0) return
        val profile = FitnessPlans.Profile()
        templateDao.insertAll(
            FitnessPlans.builtIns.map { builtIn ->
                FitnessTemplate(
                    name = builtIn.name,
                    subtitle = builtIn.subtitle,
                    weekday = builtIn.weekday,
                    itemsJson = FitnessPlans.encodeItems(FitnessPlans.instantiate(builtIn, profile)),
                    builtIn = true,
                    sortOrder = builtIn.sortOrder
                )
            }
        )
    }

    override fun observeTemplate(templateId: Long): Flow<FitnessTemplate?> =
        templateDao.observeById(templateId)

    override suspend fun saveTemplate(template: FitnessTemplate): Long {
        if (template.id == 0L) {
            // 新建的模板排在最后：sortOrder 取现有最大值 + 10，留出插空余地
            val nextOrder = (templateDao.maxSortOrder() ?: 0) + 10
            return templateDao.insert(template.copy(sortOrder = nextOrder))
        }
        templateDao.update(template)
        return template.id
    }

    /**
     * 批量写入向导生成的计划。
     *
     * **先删上一批 generated，再写新的** —— 等价于原版 storage.js applyGeneratedPlan()：
     *   existing.forEach(t => { if (t.generated) recordDeleted(...); else manual.push(t); });
     *   const nextList = [...generated, ...manual];
     *
     * 此前只 insertAll：每点一次「生成计划」列表就多 N 份，无上限累积。
     * 手建与预置模板（generated = 0）不受影响。
     */
    override suspend fun createPlanBatch(templates: List<FitnessTemplate>): List<Long> {
        if (templates.isEmpty()) return emptyList()
        return appDatabase.withTransaction {
            templateDao.deleteGenerated()
            val base = templateDao.maxSortOrder() ?: 0
            val ordered = templates.mapIndexed { i, template ->
                template.copy(generated = true, sortOrder = base + (i + 1) * 10)
            }
            templateDao.insertAll(ordered)
        }
    }

    /**
     * 删除计划模板。
     *
     * **不级联删除训练记录**：[FitnessSession.planTemplateId] 是可空的普通列，
     * 不是外键。这是有意的 —— 删掉一份计划不该抹掉用户已经练过的历史；
     * 历史里的动作名、重量、组数都是快照，本来就与模板无关。
     * 删除后那些会话的 planTemplateId 悬空，但没有任何查询依赖它做连接。
     */
    override suspend fun hasExercise(sessionId: Long, exerciseId: String): Boolean =
        sessionDao.hasExercise(sessionId, exerciseId)

    override suspend fun updateSetRpe(setId: Long, rpe: String) {
        // 只接受两个合法档位与空串，其余一律当"取消评价"。
        // 静默纠正而不是抛错：这是 UI 边的输入，用户不该看到崩溃。
        val normalized = when (rpe) {
            "easy", "hard" -> rpe
            else -> ""
        }
        sessionDao.updateSetRpe(setId, normalized)
    }

    override suspend fun deleteTemplate(templateId: Long) {
        templateDao.delete(templateId)
    }

    /**
     * 训练总结。
     *
     * 实现要点：
     * - 逐动作汇总走 SQL（[FitnessSessionDao.observeExerciseVolumes]），不读明细；
     * - 「上一次」用标题匹配（见 DAO 注释），它允许 templateId 为空；
     * - 个人纪录按动作与**全部历史**比较，不受"上一次"影响 ——
     *   这是两件并列的事，混在一起会让人看不出哪个是进步、哪个是破纪录。
     */
    override fun observeSessionReport(sessionId: Long): Flow<FitnessSessionReport?> =
        sessionDao.observeSession(sessionId).flatMapLatest { session ->
            if (session == null) return@flatMapLatest flowOf(null)
            combine(
                sessionDao.observeExerciseVolumes(sessionId),
                sessionDao.observeAggregateFor(sessionId)
            ) { current, agg ->
                buildReport(session, current, agg)
            }
        }

    /**
     * 组装一次训练总结。
     *
     * 这里是 suspend 而不是纯函数：要额外查"上一次训练"和"历史最重"。
     * 两者都是一次性查询（不是响应式流），因为它们的输入（已结束的会话）不会再变。
     */
    private suspend fun buildReport(
        session: FitnessSession,
        current: List<FitnessExerciseVolume>,
        agg: FitnessSessionAgg?
    ): FitnessSessionReport {
        val previousId = sessionDao.previousSessionId(session.title, session.id)
        val prevVolumes = previousId?.let { sessionDao.exerciseVolumes(it) }.orEmpty()
            .associateBy { it.exerciseId }
        val prevAgg = previousId?.let { sessionDao.aggregate(it) }

        // 只列出**真正做了的**动作：一组都没完成的动作留在总结里只是噪音
        // （一次训练清单可能 8 个动作，实际只做了 2 个；
        //  把 6 个 "0 sets" 排上去，等于把"这次练了什么"这件事说糊）。
        val performed = current.filter { it.doneSets > 0 }

        val deltas = performed.map { row ->
            val prev = prevVolumes[row.exerciseId]
            FitnessExerciseDelta(
                exerciseId = row.exerciseId,
                name = row.exerciseName,
                partKey = row.part,
                doneSets = row.doneSets,
                totalReps = row.totalReps,
                volumeKg = row.volume,
                bestWeightKg = row.bestWeightKg,
                previousVolumeKg = prev?.volume,
                volumeDeltaKg = prev?.let { row.volume - it.volume }
            )
        }

        // 破纪录：本次最重一组严格大于该动作在**其它所有会话**里的最重一组。
        // 历史为 0（首次练）也会命中，因此界面上用"新动作"措辞区分。
        val records = deltas.filter { d ->
            d.bestWeightKg > 0f &&
                d.bestWeightKg > sessionDao.bestWeightEver(d.exerciseId, session.id)
        }.map { it.name }

        return FitnessSessionReport(
            summary = toSummary(session, listOfNotNull(agg)),
            exercises = deltas,
            previousSessionId = previousId,
            totalVolumeKg = deltas.fold(0f) { acc, d -> acc + d.volumeKg },
            previousTotalVolumeKg = prevAgg?.volume,
            personalRecords = records
        )
    }

    override fun observeExerciseHistory(exerciseId: String): Flow<FitnessExerciseHistory> =
        sessionDao.observeExerciseHistory(exerciseId).map { rows ->
            val points = rows.map {
                FitnessHistoryPoint(
                    sessionId = it.sessionId,
                    epochDay = it.epochDay,
                    bestWeightKg = it.bestWeightKg,
                    volumeKg = it.volume,
                    doneSets = it.doneSets
                )
            }
            FitnessExerciseHistory(
                exerciseId = exerciseId,
                points = points,
                bestWeightKg = points.maxOfOrNull { it.bestWeightKg } ?: 0f,
                latestWeightKg = points.lastOrNull()?.bestWeightKg ?: 0f,
                // 重量差只在首末都不是 0 时给：计时动作全程为 0，
                // 那时"没有变化"是对的，但显示 "0 kg" 容易被读成"没进步"。
                weightGainKg = if (points.size >= 2) {
                    val first = points.first().bestWeightKg
                    val last = points.last().bestWeightKg
                    if (first > 0f && last > 0f) last - first else null
                } else {
                    null
                }
            )
        }

    private fun isValidGoalKey(goalKey: String): Boolean =
        goalKey == "hypertrophy" || goalKey == "strength" || goalKey == "fat_loss"

    /** 当前生效的估算画像；画像字段使用同一套解析逻辑供开练与体重页复用。 */
    private suspend fun estimateProfile(): FitnessPlans.Profile {
        val prefs = preferences.fitnessProfilePrefs.first()
        val latestWeight = if (prefs.bodyWeightKg == null) weightDao.latest()?.weightKg else null
        return prefs.toEstimationProfile(latestWeight)
    }

    /**
     * experienceKey 是三档经验的唯一来源；缺失时只兼容旧布尔值，避免把旧 false
     * 静默解释成 BEGINNER。旧 true 保留原 experienced=true 估算倍率。
     */
    private fun FitnessProfilePrefs.toEstimationProfile(
        latestWeightKg: Float?
    ): FitnessPlans.Profile {
        val fallback = FitnessPlans.Profile()
        return FitnessPlans.Profile(
            bodyWeightKg = bodyWeightKg ?: latestWeightKg ?: fallback.bodyWeightKg,
            gender = genderKey.toEstimationGender(fallback.gender),
            experience = experienceKey.toEstimationExperience(fallback.experience),
            experienced = experienceKey == null && experienced,
            pushUpLevel = pushUpLevelKey.toEstimationPushUpLevel(fallback.pushUpLevel),
            age = age ?: fallback.age
        )
    }

    private fun String?.toEstimationExperience(
        fallback: FitnessPlans.Experience
    ): FitnessPlans.Experience = when (this) {
        "beginner" -> FitnessPlans.Experience.BEGINNER
        "intermediate" -> FitnessPlans.Experience.INTERMEDIATE
        "advanced" -> FitnessPlans.Experience.ADVANCED
        else -> fallback
    }

    private fun String?.toEstimationGender(
        fallback: FitnessPlans.Gender
    ): FitnessPlans.Gender = when (this) {
        "female" -> FitnessPlans.Gender.FEMALE
        "male" -> FitnessPlans.Gender.MALE
        else -> fallback
    }

    private fun String?.toEstimationPushUpLevel(
        fallback: FitnessPlans.PushUpLevel
    ): FitnessPlans.PushUpLevel = when (this) {
        "0_5" -> FitnessPlans.PushUpLevel.L0_5
        "6_15" -> FitnessPlans.PushUpLevel.L6_15
        "16_30" -> FitnessPlans.PushUpLevel.L16_30
        "30_plus" -> FitnessPlans.PushUpLevel.L30_PLUS
        else -> fallback
    }

    override fun observeWeights(): Flow<List<FitnessWeight>> = weightDao.observeAll()

    override fun observeLatestWeight(): Flow<FitnessWeight?> = weightDao.observeLatest()

    override suspend fun upsertWeight(epochDay: Long, weightKg: Float, note: String) {
        weightDao.upsert(
            FitnessWeight(
                // 同一天的旧记录先取出来复用它的 id，让 REPLACE 走更新而不是新插一行
                id = weightDao.byDay(epochDay)?.id ?: 0L,
                epochDay = epochDay,
                weightKg = weightKg.coerceIn(20f, 300f),
                note = note.trim()
            )
        )
    }

    override suspend fun deleteWeight(id: Long) = weightDao.delete(id)

    override fun observeEstimationProfile(): Flow<FitnessPlans.Profile> =
        combine(
            weightDao.observeLatest(),
            preferences.fitnessProfilePrefs
        ) { latest, prefs -> prefs.toEstimationProfile(latest?.weightKg) }

    override suspend fun setExperienced(value: Boolean) {
        preferences.setFitnessExperienced(value)
    }

    private fun toSummary(
        session: FitnessSession,
        aggs: List<com.palmnote.data.db.dao.FitnessSessionAgg>
    ): FitnessSessionSummary {
        val agg = aggs.firstOrNull { it.sessionId == session.id }
        return FitnessSessionSummary(
            id = session.id,
            dateEpochDay = session.dateEpochDay,
            title = session.title,
            startedAt = session.startedAt,
            finishedAt = session.finishedAt,
            durationSec = session.durationSec,
            doneSets = agg?.doneSets ?: 0,
            totalSets = agg?.totalSets ?: 0,
            volumeKg = agg?.volume ?: 0f,
            exerciseCount = agg?.exerciseCount ?: 0
        )
    }
}
