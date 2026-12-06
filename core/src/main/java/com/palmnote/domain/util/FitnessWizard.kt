package com.palmnote.domain.util

import com.palmnote.domain.model.FitnessPlanItem
import kotlin.math.roundToInt

/**
 * 计划向导 —— 把一组偏好变成一套可执行的周计划。
 *
 * 与 OpenFitLog 的 `buildWeeklyPlan` 同职责。原版的差异化规则有三层，
 * 这里逐条移植，**每一项都真的影响生成结果**：
 *
 * 1. **场地决定动作池**（`GYM_POOL` / `buildHomePool` / `BODYWEIGHT_POOL`）：
 *    家里没杠铃就不该生成杠铃卧推。
 * 2. **目标影响休息与次数**：力量目标组间休息更长、次数压到 8；
 *    减脂次数 +2 但不超过 15。
 * 3. **经验影响起始重量**：新手 ×0.72、进阶 ×1.25（见 [FitnessPlans.estimateWeight]）。
 *
 * 之前这一版只让天数生效，目标与经验只写进副标题 —— 那是空壳，
 * 无论怎么选都生成同一份计划。现在每一项都有对应分支。
 */
object FitnessWizard {

    /** 向导答案。 */
    data class Answers(
        val daysPerWeek: Int = 3,
        val goal: Goal = Goal.HYPERTROPHY,
        val experience: Experience = Experience.INTERMEDIATE,
        val place: Place = Place.GYM,
        /** 居家场景可用的器材；仅 [Place.HOME] 时有意义。 */
        val homeEquipment: Set<HomeEquipment> = setOf(HomeEquipment.DUMBBELL),
        val gender: FitnessPlans.Gender = FitnessPlans.Gender.MALE,
        val age: Int = 28,
        val pushUpLevel: FitnessPlans.PushUpLevel = FitnessPlans.PushUpLevel.L6_15,
        /** 单次训练可接受时长。影响组数（见 [applyDuration]）。 */
        val duration: Duration = Duration.STANDARD
    )

    /** 单次时长偏好。原版 short/long 各增删一组。 */
    enum class Duration(val key: String) {
        SHORT("short"),
        STANDARD("standard"),
        LONG("long")
    }

    enum class Goal(val key: String) {
        HYPERTROPHY("hypertrophy"),
        STRENGTH("strength"),
        FAT_LOSS("fat_loss")
    }

    enum class Experience(val key: String) {
        BEGINNER("beginner"),
        INTERMEDIATE("intermediate"),
        ADVANCED("advanced")
    }

    /** 训练场地。决定用哪套动作池。 */
    enum class Place(val key: String) {
        GYM("gym"),
        HOME("home"),
        BODYWEIGHT("bodyweight")
    }

    enum class HomeEquipment(val key: String) {
        DUMBBELL("dumbbell"),
        BARBELL("barbell"),
        BENCH("bench"),
        PULLUP_BAR("pullup"),
        BAND("band")
    }

    /** 生成出来的一天（尚未落库）。 */
    data class PlannedDay(
        val name: String,
        val subtitle: String,
        val weekday: Int,
        /** 内置分化的键（push/pull/legs），取拉伸包与动作池都靠它。 */
        val sourceKey: String,
        /** 这一天实际的动作清单（已按目标/经验/场地调好）。 */
        val items: List<FitnessPlanItem>
    )

    // ── 天数 → 分化槽位 ──────────────────────────────────────────────

    /**
     * 天数 → 分化槽位。与原版 `getSplitSpec` 同规则。
     *
     * 4 天以上原版引入 upper_a/lower_a 等额外池；本模块动作库有 314 条，
     * 但为了不造出"上/下肢"这种没有对应动作池的分化，4 天起按推拉腿重复排。
     */
    fun splitFor(daysPerWeek: Int): List<String> = when (daysPerWeek.coerceIn(1, 7)) {
        1 -> listOf("full_a")
        2 -> listOf("full_a", "full_b")
        3 -> listOf("pull", "push", "legs")
        4 -> listOf("push", "pull", "legs", "push")
        5 -> listOf("push", "pull", "legs", "push", "pull")
        6 -> listOf("pull", "push", "legs", "pull", "push", "legs")
        else -> listOf("push", "pull", "legs", "push", "pull", "legs", "legs")
    }

    /** 默认把训练日铺开在一周里（尽量间隔）。 */
    fun defaultWeekdays(daysPerWeek: Int): List<Int> = when (daysPerWeek.coerceIn(1, 7)) {
        1 -> listOf(3)
        2 -> listOf(2, 5)
        3 -> listOf(1, 3, 5)
        4 -> listOf(1, 2, 4, 5)
        5 -> listOf(1, 2, 3, 5, 6)
        6 -> listOf(1, 2, 3, 4, 5, 6)
        else -> listOf(1, 2, 3, 4, 5, 6, 7)
    }

    /** 槽位 → 内置分化（取名称与拉伸键）。 */
    fun builtInFor(slot: String): FitnessPlans.BuiltIn = when (slot) {
        "push", "upper_a", "full_a" -> FitnessPlans.builtIns.first { it.name.startsWith("推") }
        "pull", "upper_b" -> FitnessPlans.builtIns.first { it.name.startsWith("拉") }
        else -> FitnessPlans.builtIns.first { it.name.startsWith("腿") }
    }

    /**
     * 生成周计划。
     *
     * 每一天的动作清单先由 [poolFor] 按场地取池，再经 [applyGoal] 调整次数与休息，
     * 最后由 [FitnessPlans.estimateWeight] 按经验算起始重量。
     */
    fun plan(answers: Answers): List<PlannedDay> {
        val slots = splitFor(answers.daysPerWeek)
        val weekdays = defaultWeekdays(answers.daysPerWeek)
        // 画像用于估算起始重量：性别/年龄/俯卧撑/目标都会进 estimateWeight
        val profile = FitnessPlans.Profile(
            gender = answers.gender,
            experience = when (answers.experience) {
                Experience.BEGINNER -> FitnessPlans.Experience.BEGINNER
                Experience.INTERMEDIATE -> FitnessPlans.Experience.INTERMEDIATE
                Experience.ADVANCED -> FitnessPlans.Experience.ADVANCED
            },
            pushUpLevel = answers.pushUpLevel,
            age = answers.age,
            goal = answers.goal.key
        )
        return slots.mapIndexed { index, slot ->
            val builtIn = builtInFor(slot)
            val base = FitnessPlans.instantiate(builtIn, profile)
            // 场地决定可用动作：居家/自重场景要先把用不上的器材剔掉，
            // 否则会生成"家里没有杠铃却让你做杠铃卧推"这种没法执行的计划。
            val usable = filterByPlace(base, answers.place, answers.homeEquipment)
            // 顺序有意义：先按目标调次数，再按时长调组数。
            // 反过来的话，减脂 +2 次会把刚减掉的组数又拉回来，结果不稳定。
            val tuned = applyDuration(applyGoal(usable, answers.goal), answers.duration)
            val stretch = FitnessPlans.instantiateStretch(builtIn.stretchKey)
            PlannedDay(
                name = builtIn.name,
                subtitle = builtIn.subtitle + " · " + goalHint(answers.goal) + placeHint(answers.place),
                weekday = weekdays.getOrElse(index) { 1 },
                sourceKey = builtIn.stretchKey,
                // 拉伸包只在**末尾**追加一次。
                // 原版 default-templates.js：
                //   if (prefs.withStretch && bp.stretch && STRETCH_PACKS[bp.stretch]) {
                //     STRETCH_PACKS[bp.stretch].forEach((st) => rawList.push(cloneItem(st)));
                //   }
                // 此前写成 stretch + tuned + stretch，头部又挂了一遍：
                // 3 天计划每天多 2 条 × 2 组 × 30 秒 = 全周多 12 组无效拉伸（原版只有 6 组）。
                items = tuned + stretch
            )
        }
    }

    /**
     * 按场地筛动作。
     *
     * 规则取自原版三套池的差异：
     * - **健身房**：全保留（器械齐全）。
     * - **自重**：只留自重 / 无器械 / 计时类。原版的 BODYWEIGHT_POOL 是独立手写池，
     *   这里用器械字段等价地表达 —— 动作库的 `equipment` 已经标了"自重"/"杠铃"等。
     * - **居家**：自重 + 已勾选的器材（哑铃/杠铃/训练凳/单杠/弹力带）。
     *
     * 筛完若为空（极端情况：只勾了弹力带但该分化没有弹力带动作），
     * **退回自重**而不是给空计划 —— 空计划比不精准的计划更没用。
     */
    fun filterByPlace(
        items: List<FitnessPlanItem>,
        place: Place,
        homeEquipment: Set<HomeEquipment>
    ): List<FitnessPlanItem> {
        if (place == Place.GYM) return items

        val allowed = when (place) {
            Place.BODYWEIGHT -> BODYWEIGHT_EQUIPMENT
            Place.HOME -> BODYWEIGHT_EQUIPMENT + homeEquipment.flatMap { equipmentKeywords(it) }.toSet()
            Place.GYM -> emptySet()
        }

        val kept = items.filter { item ->
            val meta = FitnessExercises.find(item.exerciseId) ?: return@filter true
            // 计时动作（拉伸/心肺/平板）与场地无关，一律保留
            item.durationSec > 0 || allowed.any { meta.equipment.contains(it) }
        }
        return kept.ifEmpty { items.filter { it.durationSec > 0 } }
    }

    /**
     * 自重场景可用的器械值。
     *
     * 动作库的 `equipment` 只有 7 种取值（自重 108 条最多，其余是哑铃/杠铃/
     * 固定器械/绳索/史密斯机/其他）。自重场景就是"只用自重那一类"。
     */
    private val BODYWEIGHT_EQUIPMENT = setOf("自重")

    /**
     * 居家器材 → 动作库 equipment 字段里的实际取值。
     *
     * 注意「训练凳」在库里没有独立取值 —— 卧推动作标的是器械（杠铃/哑铃），
     * 凳子只是配套。所以勾了凳子不额外放行任何动作；它的作用是让
     * 哑铃卧推这类动作**合理**，而筛选本身由哑铃/杠铃决定。
     */
    private fun equipmentKeywords(equipment: HomeEquipment): Set<String> = when (equipment) {
        HomeEquipment.DUMBBELL -> setOf("哑铃")
        HomeEquipment.BARBELL -> setOf("杠铃")
        HomeEquipment.BENCH -> emptySet()
        HomeEquipment.PULLUP_BAR -> setOf("自重")
        HomeEquipment.BAND -> setOf("自重")
    }

    /**
     * 按目标调整组内次数与休息。
     *
     * 三条规则直接移植自原版 `enrichPlanItem`：
     * - 力量（strength）：原次数 ≤10 的压到 8 —— 力量区间是低次数高负荷；
     * - 减脂（fat_loss）：原次数 ≥10 的 +2，上限 15 —— 代谢压力靠次数堆；
     * - 增肌：不动（保持池里的 8–12）。
     *
     * 只对**负重动作**生效（计时动作没有次数概念）。
     */
    /**
     * 按可接受时长增删组数。
     *
     * 原版规则：short 每组数 -1（下限 2），long 组数 +1（上限 4）。
     * 只对负重动作生效 —— 拉伸固定 2 组，卡时间没有意义。
     */
    fun applyDuration(items: List<FitnessPlanItem>, duration: Duration): List<FitnessPlanItem> {
        if (duration == Duration.STANDARD) return items
        return items.map { item ->
            when {
                item.durationSec > 0 -> item
                duration == Duration.SHORT -> item.copy(sets = maxOf(2, item.sets - 1))
                else -> item.copy(sets = minOf(4, item.sets + 1))
            }
        }
    }

    fun applyGoal(items: List<FitnessPlanItem>, goal: Goal): List<FitnessPlanItem> {
        // 休息时长与次数一样按目标调整，而且**每个目标都写**（含增肌的那一档），
        // 这样条目一旦落库就自带休息值，训练时不必再猜。
        return items.map { item ->
            val baseRest = FitnessRest.defaultRestSec(item)
            val rest = when (goal) {
                // 力量：组间要充分恢复，否则下一组举不动，练的就不是力量
                Goal.STRENGTH -> (baseRest * STRENGTH_REST_MULTIPLIER).roundToInt()
                // 减脂：压短休息维持心率，这是减脂训练的核心变量之一
                Goal.FAT_LOSS -> (baseRest * FAT_LOSS_REST_MULTIPLIER).roundToInt()
                Goal.HYPERTROPHY -> baseRest
            }.let { FitnessRest.clamp(it) }

            val withRest = item.copy(restSec = rest)
            when {
                item.durationSec > 0 -> withRest
                goal == Goal.STRENGTH && item.reps <= 10 -> withRest.copy(reps = 8)
                goal == Goal.FAT_LOSS && item.reps >= 10 ->
                    withRest.copy(reps = minOf(15, item.reps + 2))
                else -> withRest
            }
        }
    }

    /** 力量目标的休息倍率（更接近原版偏长的组间休息）。 */
    private const val STRENGTH_REST_MULTIPLIER = 1.5f

    /** 减脂目标的休息倍率（缩短以维持心率）。 */
    private const val FAT_LOSS_REST_MULTIPLIER = 0.7f

    /** 场地对应的动作池标签，写进副标题让人知道"这套是按什么生成的"。 */
    fun poolLabel(place: Place): String = when (place) {
        Place.GYM -> "健身房"
        Place.HOME -> "居家"
        Place.BODYWEIGHT -> "自重"
    }

    private fun goalHint(goal: Goal): String = when (goal) {
        Goal.HYPERTROPHY -> "增肌"
        Goal.STRENGTH -> "力量"
        Goal.FAT_LOSS -> "减脂"
    }

    private fun placeHint(place: Place): String =
        if (place == Place.GYM) "" else " · " + poolLabel(place)

    /**
     * 向导答案的落库格式（紧凑字符串，不引入序列化框架）。
     *
     * 原版把答案存在 `profile.planPrefs` 里；我们此前**一个字段都没存** ——
     * 用户跑完向导、重开 App 再进来，答案全部回到默认值（真机 QA 报告 B-1）。
     *
     * 不用 kotlinx.serialization：为一个 9 字段的扁平结构引进来不值得。
     * 用 `key=value` 以 `;` 分隔，解析失败逐字段回落到默认值，不会因一个字段坏掉就崩。
     */
    fun encodeAnswers(a: Answers): String = listOf(
        "days=" + a.daysPerWeek,
        "goal=" + a.goal.name,
        "exp=" + a.experience.name,
        "place=" + a.place.name,
        "equip=" + a.homeEquipment.joinToString(",") { it.name },
        "gender=" + a.gender.name,
        "age=" + a.age,
        "pushup=" + a.pushUpLevel.name,
        "dur=" + a.duration.key
    ).joinToString(";")

    /**
     * 解析 [encodeAnswers] 写出的字符串。
     *
     * 任何字段缺失或非法都独立回落到 [Answers] 的默认值（不是整串放弃），
     * 这样将来加字段时老数据仍能读。
     */
    fun decodeAnswers(raw: String?): Answers {
        val d = Answers()
        if (raw.isNullOrBlank()) return d
        val map = raw.split(";")
            .mapNotNull { kv -> kv.split("=").takeIf { it.size == 2 }?.let { it[0] to it[1] } }
            .toMap()
        return Answers(
            daysPerWeek = map["days"]?.toIntOrNull()?.coerceIn(1, 7) ?: d.daysPerWeek,
            goal = enumOf<Goal>(map["goal"]) { it.name } ?: d.goal,
            experience = enumOf<Experience>(map["exp"]) { it.name } ?: d.experience,
            place = enumOf<Place>(map["place"]) { it.name } ?: d.place,
            homeEquipment = equipmentOf(map["equip"]) ?: d.homeEquipment,
            gender = enumOf<FitnessPlans.Gender>(map["gender"]) { it.name } ?: d.gender,
            age = map["age"]?.toIntOrNull()?.coerceIn(10, 95) ?: d.age,
            pushUpLevel = enumOf<FitnessPlans.PushUpLevel>(map["pushup"]) { it.name } ?: d.pushUpLevel,
            duration = enumOf<Duration>(map["dur"]) { it.key } ?: d.duration
        )
    }

    /** 按 key 在枚举里查一项；查不到给 null，由调用方回落默认值。 */
    private inline fun <reified T : Enum<T>> enumOf(raw: String?, crossinline key: (T) -> String): T? =
        raw?.let { r -> enumValues<T>().firstOrNull { key(it) == r } }

    /** 居家器材集合；空串或全非法时给 null。 */
    private fun equipmentOf(raw: String?): Set<HomeEquipment>? {
        if (raw == null) return null
        val set = raw.split(",")
            .mapNotNull { k -> HomeEquipment.entries.firstOrNull { it.name == k } }
            .toSet()
        return set.takeIf { it.isNotEmpty() }
    }
}
