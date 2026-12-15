package com.palmnote.data.db.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.palmnote.data.db.entity.FitnessSession
import com.palmnote.data.db.entity.FitnessSet
import kotlinx.coroutines.flow.Flow

/**
 * 一次训练的聚合行。
 *
 * 汇总在 SQL 侧做（而不是把全部 sets 拉进内存再算）：训练记录会长期累积，
 * 列表和日历只需要四个数，没必要为它们读一遍明细。
 * 容量口径与 OpenFitLog 的 `summarizeSession` 一致 —— 只算已完成、非计时的组。
 */
data class FitnessSessionAgg(
    val sessionId: Long,
    val doneSets: Int,
    val totalSets: Int,
    val volume: Float,
    val exerciseCount: Int
)

/**
 * 某个动作「上一次练到」的那组数据。
 *
 * SQLite 的 bare-column 特性能让非聚合列取自 MAX() 命中的那一行，
 * 于是 GROUP BY exerciseId + MAX(createdAt) 一次就能取到每个动作最近一次完成组，
 * 不用为每个动作各发一条查询（训练页动辄 6 个动作）。
 */
data class FitnessLastPerformance(
    val exerciseId: String,
    val weightKg: Float,
    val reps: Int,
    val durationSec: Int,
    /** 上次的主观强度（""/easy/hard），用于推算这次该加还是该减。 */
    val rpe: String
)

/**
 * 单个动作在**某次训练**里的汇总（训练总结页逐动作对比用）。
 */
data class FitnessExerciseVolume(
    val exerciseId: String,
    val exerciseName: String,
    val part: String,
    val doneSets: Int,
    val totalReps: Int,
    val volume: Float,
    val bestWeightKg: Float
)

/**
 * 首页记录卡用的一行：某个动作在**某次训练**里的汇总，含所属会话。
 *
 * 比 [FitnessExerciseVolume] 多一个 sessionId，因为首页是批量拉取后再按
 * sessionId 分组，没有这个字段就无法归位。
 */
data class FitnessSessionExerciseLine(
    val sessionId: Long,
    val exerciseId: String,
    val exerciseName: String,
    val part: String,
    val doneSets: Int,
    val totalReps: Int,
    val volume: Float,
    val bestWeightKg: Float
)

/**
 * 某个动作在**一次训练**里的最佳表现（历史曲线的一个点）。
 */
data class FitnessExerciseHistoryPoint(
    val sessionId: Long,
    val epochDay: Long,
    /** 该次训练里这个动作的最重一组（kg）；计时动作为 0。 */
    val bestWeightKg: Float,
    /** 该次训练的容量（Σ 重量×次数）；计时动作为 0。 */
    val volume: Float,
    /** 该次训练里这个动作完成了几组。 */
    val doneSets: Int
)

/** 训练会话与组记录。 */
@Dao
interface FitnessSessionDao {

    @Query("SELECT * FROM fitness_sessions ORDER BY dateEpochDay DESC, startedAt DESC")
    fun observeAll(): Flow<List<FitnessSession>>

    @Query("SELECT * FROM fitness_sessions WHERE dateEpochDay = :epochDay ORDER BY startedAt DESC")
    fun observeByDay(epochDay: Long): Flow<List<FitnessSession>>

    @Query("SELECT * FROM fitness_sessions WHERE dateEpochDay BETWEEN :fromDay AND :toDay ORDER BY dateEpochDay ASC, startedAt ASC")
    fun observeBetween(fromDay: Long, toDay: Long): Flow<List<FitnessSession>>

    /** 有训练记录的日期集合（热力图 / 日历小圆点用）。 */
    @Query("SELECT DISTINCT dateEpochDay FROM fitness_sessions")
    fun observeTrainedDays(): Flow<List<Long>>

    /** 进行中的训练；同一时刻至多一条（开始新训练前会收尾旧的）。 */
    @Query("SELECT * FROM fitness_sessions WHERE finishedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    fun observeActiveSession(): Flow<FitnessSession?>

    @Query("SELECT * FROM fitness_sessions WHERE finishedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun activeSession(): FitnessSession?

    /** 某条组记录所属的、仍在进行中的训练；已结束或组不存在时返回 null。 */
    @Query(
        "SELECT s.* FROM fitness_sessions s " +
            "INNER JOIN fitness_sets fs ON fs.sessionId = s.id " +
            "WHERE fs.id = :setId AND s.finishedAt IS NULL LIMIT 1"
    )
    suspend fun activeSessionForSet(setId: Long): FitnessSession?

    @Query(
        "SELECT sessionId, " +
            "SUM(CASE WHEN done = 1 THEN 1 ELSE 0 END) AS doneSets, " +
            "COUNT(*) AS totalSets, " +
            "COALESCE(SUM(CASE WHEN done = 1 AND durationSec = 0 THEN weightKg * reps ELSE 0 END), 0) AS volume, " +
            "COUNT(DISTINCT CASE WHEN done = 1 THEN exerciseId END) AS exerciseCount " +
            "FROM fitness_sets GROUP BY sessionId"
    )
    fun observeAggregates(): Flow<List<FitnessSessionAgg>>

    @Query(
        "SELECT sessionId, " +
            "SUM(CASE WHEN done = 1 THEN 1 ELSE 0 END) AS doneSets, " +
            "COUNT(*) AS totalSets, " +
            "COALESCE(SUM(CASE WHEN done = 1 AND durationSec = 0 THEN weightKg * reps ELSE 0 END), 0) AS volume, " +
            "COUNT(DISTINCT CASE WHEN done = 1 THEN exerciseId END) AS exerciseCount " +
            "FROM fitness_sets WHERE sessionId = :sessionId GROUP BY sessionId"
    )
    fun observeAggregateFor(sessionId: Long): Flow<FitnessSessionAgg?>

    @Query("SELECT * FROM fitness_sets WHERE sessionId = :sessionId ORDER BY orderIndex ASC, setIndex ASC")
    fun observeSets(sessionId: Long): Flow<List<FitnessSet>>

    /**
     * 逐动作汇总（只统计已完成的组）。
     *
     * 在 SQL 侧聚合而不是把明细拉进内存：总结页只需要"每个动作做了多少"，
     * 一个 6 动作 × 4 组的训练就是 24 行明细，没必要全读。
     * 容量口径与其他地方一致：只算非计时组。
     */
    @Query(
        "SELECT exerciseId, exerciseName, part, " +
            "SUM(CASE WHEN done = 1 THEN 1 ELSE 0 END) AS doneSets, " +
            "COALESCE(SUM(CASE WHEN done = 1 AND durationSec = 0 THEN reps ELSE 0 END), 0) AS totalReps, " +
            "COALESCE(SUM(CASE WHEN done = 1 AND durationSec = 0 THEN weightKg * reps ELSE 0 END), 0) AS volume, " +
            "COALESCE(MAX(CASE WHEN done = 1 AND durationSec = 0 THEN weightKg ELSE 0 END), 0) AS bestWeightKg " +
            "FROM fitness_sets WHERE sessionId = :sessionId " +
            "GROUP BY exerciseId, exerciseName, part ORDER BY MIN(orderIndex) ASC"
    )
    fun observeExerciseVolumes(sessionId: Long): Flow<List<FitnessExerciseVolume>>

    /**
     * 同上，但**按会话批量**取（首页列表用）。
     *
     * 首页要显示 N 张记录卡，每张卡列出该次训练的动作。
     * 若逐张卡调 [observeExerciseVolumes]，N 张卡就是 N 个 Query 同时发；
     * 这里一次性拉全部，在内存里按 sessionId 分组 —— 个人量级的数据（一年几百条）
     * 一次查询完比 N 次往返便宜得多。
     */
    @Query(
        "SELECT sessionId, exerciseId, exerciseName, part, " +
            "SUM(CASE WHEN done = 1 THEN 1 ELSE 0 END) AS doneSets, " +
            "COALESCE(SUM(CASE WHEN done = 1 AND durationSec = 0 THEN reps ELSE 0 END), 0) AS totalReps, " +
            "COALESCE(SUM(CASE WHEN done = 1 AND durationSec = 0 THEN weightKg * reps ELSE 0 END), 0) AS volume, " +
            "COALESCE(MAX(CASE WHEN done = 1 AND durationSec = 0 THEN weightKg ELSE 0 END), 0) AS bestWeightKg " +
            "FROM fitness_sets GROUP BY sessionId, exerciseId, exerciseName, part " +
            "ORDER BY sessionId ASC, MIN(orderIndex) ASC"
    )
    fun observeAllExerciseVolumes(): Flow<List<FitnessSessionExerciseLine>>

    /**
     * 同一套计划（同名标题）的**上一次**已结束训练 id。
     *
     * 用标题而不是 templateId 匹配：用户可能改了计划、或直接开空训练，
     * 但"上次练同一个部位"这件事由标题表达得最直接；templateId 为空时也能比。
     */
    @Query(
        "SELECT id FROM fitness_sessions " +
            "WHERE title = :title AND finishedAt IS NOT NULL AND id != :excludeId " +
            "ORDER BY startedAt DESC LIMIT 1"
    )
    suspend fun previousSessionId(title: String, excludeId: Long): Long?

    /** 逐动作汇总的一次性读取（对比上一次训练用，不是响应式场景）。 */
    @Query(
        "SELECT exerciseId, exerciseName, part, " +
            "SUM(CASE WHEN done = 1 THEN 1 ELSE 0 END) AS doneSets, " +
            "COALESCE(SUM(CASE WHEN done = 1 AND durationSec = 0 THEN reps ELSE 0 END), 0) AS totalReps, " +
            "COALESCE(SUM(CASE WHEN done = 1 AND durationSec = 0 THEN weightKg * reps ELSE 0 END), 0) AS volume, " +
            "COALESCE(MAX(CASE WHEN done = 1 AND durationSec = 0 THEN weightKg ELSE 0 END), 0) AS bestWeightKg " +
            "FROM fitness_sets WHERE sessionId = :sessionId " +
            "GROUP BY exerciseId, exerciseName, part ORDER BY MIN(orderIndex) ASC"
    )
    suspend fun exerciseVolumes(sessionId: Long): List<FitnessExerciseVolume>

    /** 某会话的聚合行（一次性）。 */
    @Query(
        "SELECT sessionId, " +
            "SUM(CASE WHEN done = 1 THEN 1 ELSE 0 END) AS doneSets, " +
            "COUNT(*) AS totalSets, " +
            "COALESCE(SUM(CASE WHEN done = 1 AND durationSec = 0 THEN weightKg * reps ELSE 0 END), 0) AS volume, " +
            "COUNT(DISTINCT CASE WHEN done = 1 THEN exerciseId END) AS exerciseCount " +
            "FROM fitness_sets WHERE sessionId = :sessionId GROUP BY sessionId"
    )
    suspend fun aggregate(sessionId: Long): FitnessSessionAgg?

    /**
     * 某动作的**历史曲线**：每次训练一个点，按日期升序。
     *
     * 一个点 = 一次训练（而不是一组）：曲线要回答的是"这个动作这些周在往上走吗"，
     * 每组一个点会把一次训练的 4 个点挤在同一 x 上，反而看不出趋势。
     *
     * 内联接 sessions 只为取 dateEpochDay 排序 —— 组表本身不存日期，
     * 同一会话的多组共享会话的开始时间，冗余存反而有写坏的可能。
     */
    @Query(
        "SELECT s.id AS sessionId, s.dateEpochDay AS epochDay, " +
            "COALESCE(MAX(CASE WHEN fs.done = 1 AND fs.durationSec = 0 THEN fs.weightKg ELSE 0 END), 0) AS bestWeightKg, " +
            "COALESCE(SUM(CASE WHEN fs.done = 1 AND fs.durationSec = 0 THEN fs.weightKg * fs.reps ELSE 0 END), 0) AS volume, " +
            "SUM(CASE WHEN fs.done = 1 THEN 1 ELSE 0 END) AS doneSets " +
            "FROM fitness_sets fs INNER JOIN fitness_sessions s ON s.id = fs.sessionId " +
            "WHERE fs.exerciseId = :exerciseId AND s.finishedAt IS NOT NULL " +
            // 只统计**真的完成了组**的会话：空训练（0 组完成）也会因为这个动作在清单里
            // 而产出一行，其 bestWeightKg 是 COALESCE(MAX(...), 0) = 0。
            // 把这种点画进曲线，会得到一条"从 0 跳到 30"的假上升线 ——
            // 它反映的是"从没做变成做了"，不是进步。
            "AND EXISTS (SELECT 1 FROM fitness_sets f2 WHERE f2.sessionId = s.id " +
            "AND f2.exerciseId = :exerciseId AND f2.done = 1) " +
            "GROUP BY s.id, s.dateEpochDay ORDER BY s.dateEpochDay ASC, s.startedAt ASC"
    )
    fun observeExerciseHistory(exerciseId: String): Flow<List<FitnessExerciseHistoryPoint>>

    /**
     * 该动作在全部历史里最重的一次完成重量（不含本次会话）。
     *
     * 用来判断本次是否破纪录：比较用大于，第一次练某动作时历史为空（0），
     * 本次必大于 0 会被判成"破纪录" —— 这是可接受的语义，
     * 但界面会用"新动作"而不是"破纪录"措辞来区分。
     */
    @Query(
        "SELECT COALESCE(MAX(weightKg), 0) FROM fitness_sets " +
            "WHERE exerciseId = :exerciseId AND done = 1 AND durationSec = 0 " +
            "AND sessionId != :excludeSessionId"
    )
    suspend fun bestWeightEver(exerciseId: String, excludeSessionId: Long): Float

    @Query("SELECT * FROM fitness_sets WHERE sessionId = :sessionId ORDER BY orderIndex ASC, setIndex ASC")
    suspend fun setsFor(sessionId: Long): List<FitnessSet>

    @Query("SELECT * FROM fitness_sessions WHERE id = :id")
    fun observeSession(id: Long): Flow<FitnessSession?>

    @Query("SELECT * FROM fitness_sessions WHERE id = :id")
    suspend fun getSession(id: Long): FitnessSession?

    @Query("SELECT COALESCE(MAX(dateEpochDay), 0) FROM fitness_sessions")
    suspend fun latestTrainedDay(): Long

    /**
     * 本次训练里各动作「上一次」练到的数据（不含本次会话自身）。
     * 用于训练页每组右侧的「上次 30 kg × 8」参考。
     */
    @Query(
        // SQLite 的裸列规则：与 MAX() 同时出现时，其余列取自**最大值那一行**，
        // 所以 rpe / weightKg 拿到的是「最后一次」的值，不是任意一行。
        "SELECT exerciseId, weightKg, reps, durationSec, rpe, MAX(createdAt) AS createdAt " +
            "FROM fitness_sets WHERE done = 1 AND sessionId != :sessionId GROUP BY exerciseId"
    )
    fun observeLastPerformances(sessionId: Long): Flow<List<FitnessLastPerformance>>

    /** 同上的**一次性**读取（开练时算起始重量用，不是响应式场景）。 */
    @Query(
        "SELECT exerciseId, weightKg, reps, durationSec, rpe, MAX(createdAt) AS createdAt " +
            "FROM fitness_sets WHERE done = 1 AND sessionId != :sessionId GROUP BY exerciseId"
    )
    suspend fun lastPerformancesOnce(sessionId: Long): List<FitnessLastPerformance>

    @Query("SELECT COALESCE(SUM(weightKg * reps), 0) FROM fitness_sets WHERE done = 1 AND durationSec = 0")
    fun observeTotalVolume(): Flow<Float>

    @Query("SELECT COUNT(DISTINCT dateEpochDay) FROM fitness_sessions")
    fun observeTrainedDayCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM fitness_sessions")
    fun observeSessionCount(): Flow<Int>

    /** 只更新主观强度，避免为此重写整行（其余列是快照，不该被动过）。 */
    @Query("UPDATE fitness_sets SET rpe = :rpe WHERE id = :setId")
    suspend fun updateSetRpe(setId: Long, rpe: String)

    /** 某次训练里是否已有某个动作。详情页的「加入当前训练 / 回到当前训练」靠它判定。 */
    @Query("SELECT COUNT(*) > 0 FROM fitness_sets WHERE sessionId = :sessionId AND exerciseId = :exerciseId LIMIT 1")
    suspend fun hasExercise(sessionId: Long, exerciseId: String): Boolean

    @Insert
    suspend fun insertSession(session: FitnessSession): Long

    @Update
    suspend fun updateSession(session: FitnessSession)

    @Query("DELETE FROM fitness_sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)

    @Insert
    suspend fun insertSets(sets: List<FitnessSet>): List<Long>

    /**
     * 插入单组。
     *
     * 与 [insertSets] 分开：训练中「加一组」是一次一组操作，
     * 走批量接口要先把已有组重读一遍拼成列表，反而多一次查询。
     */
    @Insert
    suspend fun insertSet(set: FitnessSet): Long

    @Update
    suspend fun updateSet(set: FitnessSet)

    /**
     * 批量更新组号（删除一组后重排用）。
     *
     * 为什么需要重排：原版把组号渲染成数组下标 + 1
     * （pages/session/index.js:149 中 entry.sets.map((st, index) => ({ index, ... }))，
     * wxml:72 里显示 {{j + 1}}），删掉中间一组后后面的组号会自动向前收拢。
     * 本模块把 setIndex 落库了，不重排就会出现 1、3、4 这种断号。
     */
    @Update
    suspend fun updateSets(sets: List<FitnessSet>)

    /**
     * 把某个动作（同一 orderIndex 的全部组）整体换到另一个顺序上。
     *
     * 原版 pages/session/index.js:441-447 moveExercise 是数组 splice：
     *   const [entry] = list.splice(from, 1); list.splice(to, 0, entry);
     * 内存里换位置即可。本模块 orderIndex 落库，所以要显式改这一列。
     *
     * 只改一个方向的半边，另一半由调用方在**同一个事务里**反向调用
     * （见 FitnessRepositoryImpl.moveExercise）——两组 orderIndex 撞车会让
     * 页面把它们合并成同一个动作卡。
     */
    @Query("UPDATE fitness_sets SET orderIndex = :toOrder WHERE sessionId = :sessionId AND orderIndex = :fromOrder")
    suspend fun moveOrderIndex(sessionId: Long, fromOrder: Int, toOrder: Int)

    /** 只更新某一个动作全部组的组间休息（原版 pickSmallRest，pages/session/index.js:247-254）。 */
    @Query("UPDATE fitness_sets SET restSec = :restSec WHERE sessionId = :sessionId AND orderIndex = :orderIndex")
    suspend fun updateRestForExercise(sessionId: Long, orderIndex: Int, restSec: Int)

    @Query("DELETE FROM fitness_sets WHERE sessionId = :sessionId")
    suspend fun deleteSetsFor(sessionId: Long)

    @Query("DELETE FROM fitness_sets WHERE id = :id")
    suspend fun deleteSet(id: Long)
}
