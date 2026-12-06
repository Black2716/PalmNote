package com.palmnote.ui.fitness

import com.palmnote.domain.repository.FitnessExerciseDelta
import com.palmnote.domain.repository.FitnessSessionReport
import java.util.Locale

/**
 * 总结页的动作分类规则。
 *
 * 从 ViewModel 里抽出来是为了**可单测**：这些规则错了不会崩，
 * 只会把"退步"显示成"进步"，而那种错误只有认真看数据才会发现。
 *
 * 四条规则的优先级（顺序即优先级，不能调换）：
 * 1. [DeltaKind.FIRST_TIME]：没有上一次数据 —— 这个动作第一次出现在同类训练里。
 *    必须排在 RECORD 之前：首次练必然"超过历史最重"（历史为 0），
 *    但把它叫"破纪录"是误导。
 * 2. [DeltaKind.RECORD]：本次最重一组超过该动作历史最重。
 * 3. [DeltaKind.IMPROVED] / [DeltaKind.DECLINED]：容量变化超出 [TOLERANCE]。
 * 4. [DeltaKind.SAME]：其余。
 */
object SessionReportRules {

    /**
     * 容量差的判定容差（kg）。
     *
     * 不设容差的话，0.1kg 的容量抖动会让每一行都显示箭头 ——
     * 那一堆箭头传达的信息量是零，反而盖住了真正有意义的进步。
     */
    const val TOLERANCE = 0.5f

    /** 展示顺序：破纪录 → 进步 → 首次 → 持平 → 退步。 */
    private val DISPLAY_ORDER = listOf(
        DeltaKind.RECORD, DeltaKind.IMPROVED, DeltaKind.FIRST_TIME,
        DeltaKind.SAME, DeltaKind.DECLINED
    )

    /** 单个动作的分类。 */
    fun classify(delta: FitnessExerciseDelta, personalRecords: List<String>): DeltaKind = when {
        delta.previousVolumeKg == null -> DeltaKind.FIRST_TIME
        personalRecords.contains(delta.name) -> DeltaKind.RECORD
        (delta.volumeDeltaKg ?: 0f) > TOLERANCE -> DeltaKind.IMPROVED
        (delta.volumeDeltaKg ?: 0f) < -TOLERANCE -> DeltaKind.DECLINED
        else -> DeltaKind.SAME
    }

    /**
     * 容量变化百分比文本，如 `+12%`；无法比较时 null。
     *
     * 整数百分比（不带小数）：总结页的价值在"涨了还是跌了"，
     * 12% 与 12.4% 在对训练决策上没有区别，多一位小数只是噪音。
     */
    fun percentText(delta: FitnessExerciseDelta): String? {
        val prev = delta.previousVolumeKg ?: return null
        if (prev <= 0f) return null
        val pct = (delta.volumeKg - prev) / prev * 100f
        val sign = if (pct >= 0f) "+" else ""
        return sign + String.format(Locale.US, "%.0f", pct) + "%"
    }

    /** 整体变化百分比（保留一位小数，因为它是页面上唯一的汇总数字）。 */
    fun totalPercentText(currentKg: Float, previousKg: Float?): String? {
        if (previousKg == null || previousKg <= 0f) return null
        val pct = (currentKg - previousKg) / previousKg * 100f
        val sign = if (pct >= 0f) "+" else ""
        return sign + String.format(Locale.US, "%.1f", pct) + "%"
    }

    /** 把报告加工成按展示顺序排好的行。 */
    fun buildRows(report: FitnessSessionReport): List<ExerciseDeltaRow> =
        report.exercises
            .map { d ->
                ExerciseDeltaRow(
                    delta = d,
                    kind = classify(d, report.personalRecords),
                    percentText = percentText(d)
                )
            }
            .sortedBy { DISPLAY_ORDER.indexOf(it.kind) }
}
