package com.palmnote.data.db.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 训练记录 —— 一次训练会话。
 *
 * 移植自 OpenFitLog 的 `{ date: { sessions: [...] } }` 结构，但**没有**照搬它的
 * "按月分 key 存 JSON"：那是小程序单 key 1MB 上限的权宜产物。这里落成 Room 表，
 * 与账单/生活模块同构（查询走 SQL、统计走 GROUP BY），也不再需要「月份列表」索引表。
 *
 * 设计取舍：
 * - [dateEpochDay] 冗余存在会话上（而不是从 [startedAt] 推导）：跨零点训练、
 *   以及「补记昨天的训练」两种场景都要能用**用户选的那天**归档，推导会把它们归错天。
 * - [durationSec] 在结束时冻结一次（= 最后一组完成到开始），不在读取时用 now-startedAt
 *   现算 —— 后者会让历史记录的时长随着时间推移越变越长。
 * - 没有外键约束：与本仓库既有表（FocusRecord 等）一致，级联删除由 Repository 显式处理，
 *   避免 SQLCipher + 迁移场景下外键校验带来的额外失败面。
 */
@Entity(
    tableName = "fitness_sessions",
    indices = [
        Index(value = ["dateEpochDay"], name = "idx_fitness_session_day"),
        Index(value = ["startedAt"], name = "idx_fitness_session_start")
    ]
)
@Immutable
data class FitnessSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** 归档日期（LocalDate.toEpochDay()），用户补记时可与 [startedAt] 不在同一天。 */
    val dateEpochDay: Long,
    /** 训练标题，如「推 · 胸肩三头」；空串表示没有套用计划。 */
    val title: String = "",
    val startedAt: Long,
    /** 结束时间；null = 仍在进行中（同一时刻只允许一条，由 Repository 保证）。 */
    val finishedAt: Long? = null,
    /** 净时长（秒）：开始到最后一组完成，剔除了中途挂起的空档。 */
    val durationSec: Int = 0,
    val note: String = "",
    /** 套用的计划模板 id；null = 自由训练。 */
    val planTemplateId: Long? = null,
    /** 计划在生成时定下的动作顺序快照（模板事后被改/删，不回溯影响历史训练排序）。 */
    val templateNameSnapshot: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * 训练中的「一组」记录。
 *
 * 重量与次数二选一表达：[durationSec] > 0 表示这是计时类动作（平板支撑、拉伸），
 * 此时 [weightKg] / [reps] 恒为 0。这与 OpenFitLog 的 `isTimedCat` / `timedUnit`
 * 分支是同一个意思，但在表结构上收敛成一组字段，读取端不用再查动作库才知道怎么解释。
 */
@Entity(
    tableName = "fitness_sets",
    indices = [
        Index(value = ["sessionId"], name = "idx_fitness_set_session"),
        Index(value = ["exerciseId"], name = "idx_fitness_set_exercise")
    ]
)
@Immutable
data class FitnessSet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    /** 动作标识（动作库稳定 id，如 "0047"）。 */
    val exerciseId: String,
    /** 动作名快照：动作库改版/动作下线后，历史记录仍要能原样显示。 */
    val exerciseName: String,
    /** 部位 key（chest/back/legs/...），用于按部位着色与统计。 */
    val part: String,
    /** 动作在本次训练内的顺序（同一动作的多组共享）。 */
    val orderIndex: Int,
    /** 第几组，从 1 开始。 */
    val setIndex: Int,
    val weightKg: Float = 0f,
    val reps: Int = 0,
    /** 计时类动作的时长（秒）；0 = 非计时动作。 */
    val durationSec: Int = 0,
    /**
     * 该动作的组间休息（秒）；0 = 未指定，运行时按动作属性回落。
     *
     * 落库而不是每次现算，是因为它**取决于用户选的训练目标**
     * （力量要长休息、减脂要短休息），而目标信息只存在于生成计划的那一刻 ——
     * 训练时手里只有动作元数据，那时再算就丢失了目标。
     */
    val restSec: Int = 0,
    /**
     * 用户对这一组的主观强度：""（未评）/ "easy"（轻松）/ "hard"（吃力）。
     *
     * 存两档而不是 RPE 1–10：多数人在训练中给不出可靠的细分数，
     * 而"还能再来几个 / 已经到极限"是**身体能直接感知**的判断。
     * 原版也是两档（onPickRpe 的 easy/hard）。
     *
     * 它的用途不是记录，而是**驱动下次起始重量**：
     * 连续说"轻松"却从不加重量，等于白练。见 FitnessRepositoryImpl.startSession。
     */
    val rpe: String = "",
    val done: Boolean = false,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * 训练计划模板（一次训练要做哪些动作、各几组几次）。
 *
 * OpenFitLog 把整套「问答 → 生成一周计划」的规则写在 `data/default-templates.js` 里，
 * 模板本身仍是 JSON。这里保留「模板 = 一组动作 prescribe」的本质，但动作清单存
 * [itemsJson]（kotlinx.serialization，与仓库 LifeTemplate 的 meta 字段同一做法）：
 * 清单结构会随计划规则演进，拆成独立表反而要维护一张只为它存在的表。
 *
 * [builtIn] 的内置模板在首次进入时播种（见 FitnessSeed），用户可改可删 ——
 * 与「物品/生活」模块的演示数据不同，这些是**真实可用**的计划，不是示例。
 */
@Entity(
    tableName = "fitness_templates",
    indices = [Index(value = ["weekday"], name = "idx_fitness_template_weekday")]
)
@Immutable
data class FitnessTemplate(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** 一句话说明，如「背阔 · 中背 · 后束 · 二头」。 */
    val subtitle: String = "",
    /** 建议安排在一周的第几天（ISO 1=周一 … 7=周日）；0 = 不绑定具体哪天。 */
    val weekday: Int = 0,
    /** 动作清单 JSON，见 FitnessPlanItem。 */
    val itemsJson: String,
    val builtIn: Boolean = false,
    /**
     * 是否由「计划向导」生成。
     *
     * 与 [builtIn] 是两件事：
     * - builtIn = 随 App 预置的示例模板（推/拉/腿），用户没动过
     * - generated = 用户跑了一次向导后生成的那批
     *
     * 重新生成时要「删掉上一批 generated、但保留手建的计划」，
     * 等价于原版 storage.js applyGeneratedPlan() 里 if (t.generated) recordDeleted(...)。
     * 没有这个字段就无法区分，此前每次生成都是纯追加，列表会无上限累积。
     */
    val generated: Boolean = false,
    /** 展示排序：内置模板按推/拉/腿排在前，用户自建追加在后。 */
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
