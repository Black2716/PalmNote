package com.palmnote.domain.util

import com.palmnote.domain.model.FitnessExercise
import com.palmnote.domain.model.FitnessPlanItem

/**
 * 组间休息时长的默认值与可选项。
 *
 * 取值参考 OpenFitLog 的 `getDefaultRests(meta, goal)` 思路（按动作类型分档），
 * 但**不做目标相关分叉**：原版按增肌/力量/减脂给三套值，移植进来要先有一份
 * 「训练目标」用户画像，而这份画像在本模块里并没有采集入口（见 FitnessPlans.Profile 的说明）。
 * 只保留按复合/孤立/计时三档，用户可在训练页对单个动作即时调整。
 *
 * 三档数值来自健身房里的常见实践，不是拍脑袋：
 * - 复合 120s：深蹲、卧推这类，2 分钟内 HR 还没降下来就不该开始下一组；
 * - 孤立 75s：弯举、侧平举，60–90s 足够；
 * - 计时/核心 45s：平板支撑这类本来就不靠重量堆，休息短一点更连贯。
 */
object FitnessRest {

    /** 组间小休（同一动作的下一组）。 */
    const val COMPOUND_REST_SEC = 120
    const val ISOLATION_REST_SEC = 75

    /**
     * 拉伸的组间休息。
     *
     * 原版 utils/config.js getDefaultRests：`if (meta.cat === 'stretch') return { restSec: 15 }`。
     * 此前我们把拉伸和有氧并成一个 45s 的 TIMED 档，比原版**长两倍** ——
     * 拉伸本来就是维持几十秒的静态动作，歇 45 秒完全没必要，会把一次拉伸课拖得很长。
     */
    const val STRETCH_REST_SEC = 15

    /**
     * 有氧的组间休息。
     *
     * 原版 `if (meta.cat === 'cardio') return { restSec: 30 }`。
     * 与拉伸分开：有氧歇 30s 是合理的（心率先降一点再进下一段），15s 太赶。
     */
    const val CARDIO_REST_SEC = 30

    /** 换动作的大休：比组间小休多 30 秒，留给走位、调器械、加片。 */
    const val TRANSITION_BONUS_SEC = 30

    /** 训练页上「−15s / +15s」的步长，与原版 subRest/addRest 一致。 */
    const val ADJUST_STEP_SEC = 15

    /** 调整下限：再短就不算休息了。 */
    const val MIN_REST_SEC = 15

    /** 调整上限：超过 10 分钟基本等于忘了按，别让倒计时挡住整页。 */
    const val MAX_REST_SEC = 600

    /** 可选档位，给「每个动作单独调休息」用。 */
    val PRESETS: List<Int> = listOf(30, 45, 60, 75, 90, 120, 150, 180, 210)

    /**
     * 某动作的默认组间休息。
     *
     * 优先级：计时动作 > 复合动作 > 其余。计时动作即使挂着"复合"标记也按 45s 走，
     * 因为它的"一组"是几十秒的静态维持，不是几次发力。
     */
    fun defaultRestSec(exercise: FitnessExercise?): Int = when {
        exercise == null -> ISOLATION_REST_SEC
        // 拉伸与有氧都 timed，但休息差一倍：原版按 cat 分两档，这里同样分开。
        exercise.part == com.palmnote.domain.model.FitnessPart.STRETCH -> STRETCH_REST_SEC
        exercise.part == com.palmnote.domain.model.FitnessPart.CARDIO -> CARDIO_REST_SEC
        exercise.timed -> CARDIO_REST_SEC
        exercise.compound -> COMPOUND_REST_SEC
        else -> ISOLATION_REST_SEC
    }

    /**
     * 计划条目版本。
     *
     * 优先用条目上已存的 [FitnessPlanItem.restSec]（生成计划时按目标算好的），
     * 为 0 才回落到按动作属性现算 —— 这样"力量目标休息更长"才真的生效，
     * 而不是生成时写了、训练时又被覆盖掉。
     */
    fun defaultRestSec(item: FitnessPlanItem): Int =
        if (item.restSec > 0) item.restSec
        else defaultRestSec(FitnessExercises.find(item.exerciseId))

    /** 换动作时的大休 = 小休 + 走位时间。 */
    fun transitionRestSec(baseRestSec: Int): Int =
        (baseRestSec + TRANSITION_BONUS_SEC).coerceIn(MIN_REST_SEC, MAX_REST_SEC)

    /** 把任意输入收敛到合法区间。 */
    fun clamp(sec: Int): Int = sec.coerceIn(MIN_REST_SEC, MAX_REST_SEC)

    /**
     * 调整当前剩余休息秒数。剩余不超过 5 秒时直接结束；否则限制在 10 分钟内。
     * 返回 0 表示倒计时应当结束。
     */
    fun adjustRemainingSec(currentRemainingSec: Int, deltaSec: Int): Int {
        val adjusted = currentRemainingSec.toLong() + deltaSec
        return if (adjusted <= 5L) 0 else adjusted.coerceAtMost(MAX_REST_SEC.toLong()).toInt()
    }

    /**
     * 完成一组之后应当起多长的倒计时。
     *
     * 抽成纯函数（而不是留在 ViewModel 里）的原因：这条分支只由
     * 「同动作后面还有没有未完成的组」决定，是最容易写反、又不会报错的地方 ——
     * 写反了表现为「每做完一组都歇 2.5 分钟」，只有真练的人才会发现。
     *
     * @param baseRestSec 该动作的组间小休（见 [defaultRestSec]）
     * @param hasRemainingInBlock 同一动作是否还有未完成的组
     * @return (倒计时秒数, 是否属于换动作的大休)
     */
    fun restAfterSet(baseRestSec: Int, hasRemainingInBlock: Boolean): Pair<Int, Boolean> =
        if (hasRemainingInBlock) {
            baseRestSec to false
        } else {
            transitionRestSec(baseRestSec) to true
        }

    /**
     * 完成「某一组的第 [currentSetIndex] 组」之后，这个动作是否还有别的组没做。
     *
     * 传进来的是「这一组刚被勾上」的**编号**，而不是这一组本身 ——
     * 因为写库是异步的，此刻集合里那一组的 done 还是旧值。
     * 所以判断依据是「除它之外还有任何未完成的组」，而不是「它之后还有没有」。
     *
     * 只判「之后」的写法在跳着勾选时会出错：先勾第 3 组、前面 1/2 组没做，
     * 会被误判成"这个动作做完了"，给出换动作的大休（+30s）而不是组间小休。
     *
     * @param setIndexes 该动作所有组的编号
     * @param doneFlags 与 [setIndexes] 一一对应的完成状态
     */
    fun hasOtherUnfinished(setIndexes: List<Int>, doneFlags: List<Boolean>, currentSetIndex: Int): Boolean {
        if (setIndexes.size != doneFlags.size) return true // 数据不一致时保守：按还有剩余处理
        return setIndexes.indices.any { i ->
            setIndexes[i] != currentSetIndex && !doneFlags[i]
        }
    }
}
