package com.palmnote.domain.model

import kotlinx.serialization.Serializable

/**
 * 健身模块的领域模型。
 *
 * 移植自 OpenFitLog，但按 PalmNote 的分层重排：动作库从它的 `data/exercises.js`
 * （314 条 JSON）收敛为**内置常量目录**，计划规则从 `data/default-templates.js`
 * 的问答生成器收敛为**静态计划模板 + 起始重量估算**。UI 只认这里的类型，
 * 不直接碰实体或 JSON。
 */

/** 训练部位。key 与 OpenFitLog 的 `cat` 对齐，便于日后校对数据。 */
enum class FitnessPart(val key: String) {
    CHEST("chest"),
    BACK("back"),
    SHOULDERS("shoulders"),
    BICEPS("biceps"),
    TRICEPS("triceps"),
    LEGS("legs"),
    GLUTES("glutes"),
    /** 前臂。单独一档是因为原版动作库里有 5 条腕弯举/腕伸类动作，归进二头或三头都不准确。 */
    FOREARMS("forearms"),
    CORE("core"),
    CARDIO("cardio"),
    /**
     * 拉伸。与心肺并列的独立一档：
     * 它在训练结构里占的是「练前热身 / 练后放松」的位置，不是「练哪块肌肉」，
     * 归进任何一个肌群都会让按肌群筛选的结果变脏。
     */
    STRETCH("stretch"),
    ;

    companion object {
        fun fromKey(key: String): FitnessPart = entries.firstOrNull { it.key == key } ?: CORE
    }
}

/** 单个动作的静态元数据。 */
@Serializable
data class FitnessExercise(
    val id: String,
    val name: String,
    /** 英文名，来自原版 `en` 字段。用于英文关键词搜索（输入 bench 能找到平板卧推）。 */
    val nameEn: String = "",
    val part: FitnessPart,
    /** 器械，如「杠铃」「哑铃」「器械」「自重」。 */
    val equipment: String,
    /** 目标肌群，如「胸大肌」。 */
    val target: String,
    /** 计时类动作（平板支撑、拉伸）用秒计数，而不是重量×次数。 */
    val timed: Boolean = false,
    /**
     * 是否为多关节复合动作（深蹲、卧推、划船这类）。
     *
     * 这个标记只服务一件事：决定默认组间休息时长。复合动作一次调动更多肌群、
     * 恢复更慢，健身房里实测的普遍差距是 2–3 分钟 vs 60–90 秒。
     * 不靠「器械是杠铃」推断 —— 杠铃弯举是孤立动作，杠铃深蹲是复合动作，
     * 用器械推断会把这两者判成同一类。
     */
    val compound: Boolean = false,
    /** 主要发力要点，1–3 条短句。 */
    val cues: List<String> = emptyList(),
    /** 注意事项；空表示没有额外提醒。 */
    val notes: List<String> = emptyList()
)

/** 计划里对某个动作的处方。 */
@Serializable
data class FitnessPlanItem(
    val exerciseId: String,
    val exerciseName: String,
    val partKey: String,
    val sets: Int,
    val reps: Int = 0,
    /** 计时动作的每组秒数（非计时动作为 0）。 */
    val durationSec: Int = 0,
    /** 起始重量建议（kg）；0 = 自重或计时动作。 */
    val startWeightKg: Float = 0f,
    /**
     * 组间休息秒数；0 = 未指定，运行时按动作属性回落（见 [com.palmnote.domain.util.FitnessRest.defaultRestSec]）。
     *
     * 单独存一份而不是每次现算，是因为**目标会改变它**：
     * 力量目标的组间休息要明显长于减脂，因此生成计划时同时保存休息值与目标元数据。
     */
    val restSec: Int = 0,
    val note: String = "",
    /** 生成该计划时选择的目标；旧计划没有此字段时保持 null。 */
    val goalKey: String? = null
)

/** 训练计划（从模板实例化出来的、可直接开练的清单）。 */
@Serializable
data class FitnessPlan(
    val name: String,
    val subtitle: String = "",
    val items: List<FitnessPlanItem>
)

/** 训练过程中一组的可编辑状态（UI 直接绑定）。 */
data class FitnessSetEntry(
    val exerciseId: String,
    val exerciseName: String,
    val part: FitnessPart,
    val orderIndex: Int,
    val setIndex: Int,
    val weightKg: Float,
    val reps: Int,
    val durationSec: Int,
    val done: Boolean,
    val timed: Boolean
) {
    /** 容量贡献：计时动作不计容量（与 OpenFitLog 的 summarizeSession 同口径）。 */
    val volume: Float get() = if (timed) 0f else weightKg * reps
}

/** 一次训练在列表/详情里的汇总视图。 */
data class FitnessSessionSummary(
    val id: Long,
    val dateEpochDay: Long,
    val title: String,
    val startedAt: Long,
    val finishedAt: Long?,
    val durationSec: Int,
    val doneSets: Int,
    val totalSets: Int,
    val volumeKg: Float,
    val exerciseCount: Int
) {
    val isActive: Boolean get() = finishedAt == null
}
