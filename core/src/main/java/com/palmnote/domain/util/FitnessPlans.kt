package com.palmnote.domain.util

import com.palmnote.domain.model.FitnessPart
import com.palmnote.domain.model.FitnessPlanItem
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * 内置训练计划与起始重量估算。
 *
 * 训练设计的来源是 OpenFitLog 的 `data/default-templates.js`（推/拉/腿三分化 +
 * 相应的起始重量估算公式）。做了三处**刻意的改造**，不是照搬：
 *
 * 1. **不做问答式生成**。原版靠「性别 / 体重 / 年限 / 俯卧撑数」四问在现场生成一周计划，
 *    移植进 PalmNote 会变成一次打断式的多页引导；这里改成**三套静态分化模板**直接可选，
 *    估算所需的用户画像放到设置里（默认值中性），想要更准再去调。
 * 2. **公式保留但收窄**。原式有性别、体重、训练年限、俯卧撑、年龄、目标六个乘子；
 *    其中「俯卧撑数」在 PalmNote 里没有采集入口，改用「训练年限」做主区分（原式的
 *    expFactor 恰好是同一语义的粗粒度版），避免为了一个乘子再塞一页问卷。
 * 3. **估算值只是建议**。每组都带 [FitnessPlanItem.startWeightKg]，用户在第一组就能改，
 *    改完后续组自动跟随（见训练页的「同动作联动」）。
 */
object FitnessPlans {

    /** 性别。影响基准体重与力量系数（原版 genderFactor 女性 ×0.54）。 */
    enum class Gender { MALE, FEMALE }

    /** 训练年限。原版三档，系数 0.72 / 1.0 / 1.25。 */
    enum class Experience(val factor: Float) {
        BEGINNER(0.72f),
        INTERMEDIATE(1.0f),
        ADVANCED(1.25f)
    }

    /**
     * 俯卧撑自测档位 —— 原版用它粗估上肢力量水平（系数 0.82–1.22）。
     *
     * 为什么不问"1RM"：绝大多数人说不出自己的卧推极限，但"能做几个俯卧撑"
     * 几乎每个人都能立刻回答，且与上肢力量相关性足够。
     */
    enum class PushUpLevel(val factor: Float) {
        L0_5(0.82f),
        L6_15(1.0f),
        L16_30(1.12f),
        L30_PLUS(1.22f)
    }

    /**
     * 估算所需要的用户画像。
     *
     * 全部字段都有中性默认值 —— 缺省时等价于"65kg 男性、中级、能做 6–15 个俯卧撑、28 岁"，
     * 也就是原版的基准人。这样不填任何东西也能得到合理建议，而不是报错或给 0。
     */
    @Serializable
    data class Profile(
        val bodyWeightKg: Float = 65f,
        val gender: Gender = Gender.MALE,
        val experience: Experience = Experience.INTERMEDIATE,
        val pushUpLevel: PushUpLevel = PushUpLevel.L6_15,
        val age: Int = 28,
        /** 目标：力量 +8%、减脂 -10%（原版 goalFactor）。 */
        val goal: String = "hypertrophy",
        /** 兼容旧调用：true 等价于 ADVANCED 的一半效果，保留但不再推荐。 */
        val experienced: Boolean = false
    )

    /** 参考基准：65kg、无系统训练经验的人，各动作的安全起始重量（kg）。 */
    private val BASE_WEIGHT: Map<String, Float> = mapOf(
        "0025" to 30f, "0047" to 25f, "0314" to 10f, "0308" to 6f,
        "0576" to 25f, "drv-lever-pec-deck-fly" to 20f,
        "0198" to 30f, "0208" to 27.5f, "0027" to 25f, "0293" to 12f,
        "1349" to 25f, "0602" to 15f,
        "0289" to 8f, "0334" to 5f, "0192" to 5f, "0377" to 5f,
        "0294" to 7f, "0298" to 8f, "0190" to 7f, "1723" to 15f, "2188" to 10f,
        "1435" to 30f, "0740" to 50f, "0585" to 22.5f, "0599" to 22.5f,
        "0336" to 10f, "1760" to 14f, "0597" to 25f, "0432" to 12f, "0417" to 10f,
        "1452" to 20f
    )

    /** 单手计重的哑铃动作：估算值按偶数取整（健身房的哑铃多为 2kg 一档）。 */
    private val DUMBBELL_IDS: Set<String> = setOf(
        "0314", "0308", "0293", "0336", "1760", "0432", "0417",
        "0289", "0334", "0377", "0294", "0298", "2188"
    )

    /**
     * 估算某个动作的起始重量。
     *
     * 体重用 0.55 次幂缩放（大体重零基础不会被高估），有经验者 ×1.2，
     * 最后按器械档位取整。没有基准的动作返回 0（= 自重或计时）。
     */
    fun estimateWeight(exerciseId: String, profile: Profile): Float {
        val base = BASE_WEIGHT[exerciseId] ?: return 0f

        // 五个因子逐条移植自原版 estimateInitialWeight：
        //   raw = base × 性别 × 体重 × 经验 × 俯卧撑 × 年龄 × 目标
        // 每一项都是"修正"，缺省值让它们的乘积恒为 1（基准人就是基准重量）。
        val genderFactor = if (profile.gender == Gender.FEMALE) 0.54f else 1f
        val refBw = if (profile.gender == Gender.FEMALE) 54f else 65f
        // 体重用 0.55 次幂：大体重零基础不会被线性放大，否则 100kg 新人会被建议推 60kg
        val bwFactor = (profile.bodyWeightKg.coerceIn(35f, 160f) / refBw).pow(0.55f)
        val expFactor = if (profile.experienced) 1.2f else profile.experience.factor
        val pushFactor = profile.pushUpLevel.factor
        val ageFactor = when {
            profile.age >= 50 -> 0.85f
            profile.age >= 40 -> 0.93f
            else -> 1f
        }
        val goalFactor = when (profile.goal) {
            "strength" -> 1.08f
            "fat_loss" -> 0.9f
            else -> 1f
        }

        val raw = base * genderFactor * bwFactor * expFactor * pushFactor * ageFactor * goalFactor
        return roundToSlot(raw, DUMBBELL_IDS.contains(exerciseId))
    }

    /**
     * 上次反馈的强度 → 本次起始重量的倍率。
     *
     * 倍率刻意保守（±5%~8%）：单次主观反馈的噪声很大，
     * 一次就跳 20% 会让人第二组直接举不动或重量虚高。
     * 宁可小步快跑，也不要一次跳过头。
     *
     * 空串（未评）返回 1，等价于"没有反馈，按原样估"。
     */
    fun rpeWeightFactor(rpe: String): Float = when (rpe) {
        "easy" -> 1.05f
        "hard" -> 0.92f
        else -> 1f
    }

    /**
     * 按器械档位取整（供"算完倍率后重新贴合器械"使用）。
     *
     * 公开出来是因为 RPE 修正发生在 estimateWeight 之外：
     * 先估算、再乘倍率，结果必须重新取整，否则会出现 31.5kg 这种配不出来的重量。
     */
    fun roundForEquipment(raw: Float, exerciseId: String): Float =
        roundToSlot(raw, DUMBBELL_IDS.contains(exerciseId))

    private fun roundToSlot(raw: Float, isDumbbell: Boolean): Float {
        if (raw <= 0f) return 0f
        return if (isDumbbell) {
            if (raw <= 4f) raw.roundToInt().toFloat().coerceAtLeast(1f)
            else (raw / 2f).roundToInt().toFloat() * 2f
        } else {
            if (raw < 10f) (raw * 2f).roundToInt().toFloat() / 2f
            else (raw / 2.5f).roundToInt().toFloat() * 2.5f
        }
    }

    /**
     * 热身/拉伸包 —— 逐条移植自 OpenFitLog 的 `STRETCH_PACKS`。
     *
     * 为什么单独成包而不是混在正式动作里：它要按**训练部位**自动挂载
     * （练腿挂腿的拉伸、练背挂背的拉伸），混在一起就没法按分化挑选。
     * 这也解释了为什么原版把它做成"包"而不是"计划的一部分"。
     *
     * 每组秒数来自原版实测值：上肢 30s、下肢 35s —— 下肢肌肉体积大，
     * 拉伸到位需要更久，这个差异是有意保留的。
     */
    data class StretchEntry(val exerciseId: String, val sets: Int, val sec: Int)

    private val STRETCH_PACKS: Map<String, List<StretchEntry>> = mapOf(
        // 拉日：背阔 + 颈侧
        "pull" to listOf(
            StretchEntry("1346", 2, 30),
            StretchEntry("1403", 2, 30)
        ),
        // 推日：胸大肌 + 上胸/三头
        "push" to listOf(
            StretchEntry("1167", 2, 30),
            StretchEntry("1259", 2, 30)
        ),
        // 腿日练前：髋屈肌 + 股四头
        "legs" to listOf(
            StretchEntry("1346", 2, 35),
            StretchEntry("1167", 2, 35)
        )
    )

    /** 某分化对应的拉伸包；没有配置时返回空（不挂拉伸，而不是挂错的）。 */
    fun stretchPack(key: String): List<StretchEntry> = STRETCH_PACKS[key].orEmpty()

    /** 一个内置分化的描述。 */
    data class BuiltIn(
        val name: String,
        val subtitle: String,
        val weekday: Int,
        val sortOrder: Int,
        /** 关联的拉伸包键（见 [STRETCH_PACKS]）；空串表示不挂拉伸。 */
        val stretchKey: String = "",
        /** (动作 id, 组数, 次数, 计时秒数, 备注) */
        val entries: List<Entry>
    )

    data class Entry(
        val exerciseId: String,
        val sets: Int,
        val reps: Int = 0,
        val durationSec: Int = 0,
        val note: String = ""
    )

    /**
     * 三套内置分化：推 / 拉 / 腿。
     *
     * 动作数量刻意控制在 5–6 个（原版核心清单是 4 个动作 + 1–2 个补强），
     * 因为一次 60 分钟的训练塞太多动作，现实里只会做前面几个。
     */
    val builtIns: List<BuiltIn> = listOf(
        BuiltIn(
            name = "推 · 胸肩三头", subtitle = "上胸 · 胸大肌 · 肩中束 · 三头",
            weekday = 1, sortOrder = 10, stretchKey = "push",
            entries = listOf(
                Entry("0025", sets = 4, reps = 8, note = "热身两组空杆，正式组加到能做完 8 次"),
                Entry("0047", sets = 3, reps = 10, note = "角度不用太陡，胸口有拉伸感即可"),
                Entry("0314", sets = 3, reps = 12, note = "两只哑铃同步下放，别一高一低"),
                Entry("0334", sets = 3, reps = 15, note = "轻重量沉肩，练中束不练斜方"),
                Entry("1723", sets = 3, reps = 12, note = "大臂夹紧，只动小臂"),
                // 0464 = 肘撑平板支撑，取自 OpenFitLog 动作库（原版 id）。
                // 早前这里用的是自拟 id drv-plank，全量移植后已对齐原版。
                Entry("0464", sets = 3, durationSec = 45, note = "腰塌了就停，不硬撑时间")
            )
        ),
        BuiltIn(
            name = "拉 · 背与二头", subtitle = "背阔 · 中背 · 后束 · 二头",
            weekday = 3, sortOrder = 20, stretchKey = "pull",
            entries = listOf(
                Entry("0198", sets = 4, reps = 10, note = "挺胸沉肩，手肘往身体两侧下方带"),
                Entry("0208", sets = 4, reps = 10, note = "V 把对握，拉到底夹紧肩胛骨"),
                Entry("0602", sets = 3, reps = 15, note = "轻重量沉肩往后展，练肩后束"),
                Entry("0190", sets = 3, reps = 12, note = "大臂贴住身体，慢放别泄力"),
                Entry("0294", sets = 3, reps = 12, note = "别靠晃腰把重量甩上去")
            )
        ),
        BuiltIn(
            name = "腿 · 下肢与臀", subtitle = "股四头 · 腘绳 · 臀 · 小腿",
            weekday = 5, sortOrder = 30, stretchKey = "legs",
            entries = listOf(
                Entry("1435", sets = 4, reps = 8, note = "先用空杆热身，正式组注意护杠"),
                Entry("0740", sets = 3, reps = 12, note = "背和臀贴住靠垫，膝盖不要锁死"),
                Entry("0432", sets = 3, reps = 10, note = "髋部往后推，感觉在臀不在腰"),
                Entry("0585", sets = 3, reps = 15, note = "顶端收紧停一下再放"),
                Entry("0417", sets = 3, reps = 20, note = "下放到脚跟低于台阶，感受小腿拉伸")
            )
        )
    )

    /** 把内置分化展开成可执行的动作清单（含起始重量估算）。 */
    fun instantiate(builtIn: BuiltIn, profile: Profile): List<FitnessPlanItem> =
        builtIn.entries.mapNotNull { entry ->
            val meta = FitnessExercises.find(entry.exerciseId) ?: return@mapNotNull null
            FitnessPlanItem(
                exerciseId = meta.id,
                exerciseName = meta.name,
                partKey = meta.part.key,
                sets = entry.sets,
                reps = if (meta.timed) 0 else entry.reps,
                durationSec = if (meta.timed) entry.durationSec else 0,
                startWeightKg = if (meta.timed) 0f else estimateWeight(meta.id, profile),
                note = entry.note
            )
        }

    /**
     * 把拉伸包展开成可执行动作（计时类，按秒）。
     *
     * 与 [instantiate] 分开而不是合并：拉伸的"组"是秒数不是次数，
     * 起始重量恒为 0；合并进主清单会让调用端需要判断"这一条是不是拉伸"，
     * 而调用端（开练）其实只关心"先做什么、后做什么"。
     */
    fun instantiateStretch(key: String): List<FitnessPlanItem> =
        stretchPack(key).mapNotNull { st ->
            val meta = FitnessExercises.find(st.exerciseId) ?: return@mapNotNull null
            FitnessPlanItem(
                exerciseId = meta.id,
                exerciseName = meta.name,
                partKey = meta.part.key,
                sets = st.sets,
                reps = 0,
                durationSec = st.sec,
                startWeightKg = 0f,
                note = "拉伸"
            )
        }

    /** 内置分化的精简标签：用于训练页空状态里的一句话推荐（按星期几）。 */
    fun suggestionForWeekday(isoWeekday: Int): BuiltIn =
        builtIns.firstOrNull { it.weekday == isoWeekday } ?: builtIns.first()

    /**
     * 估算一套计划的训练时长（分钟）。
     *
     * 逐条移植 OpenFitLog `utils/storage.js` 的 `estimateTemplateMinutes`：
     * `totalSec += sets * 42 + Math.max(0, sets - 1) * smallRest + (isLast ? 0 : bigRest);`，
     * 计时动作走另一支 `sets * secPerSet + Math.max(0, sets - 1) * smallRest + (isLast ? 0 : 20)`，
     * 最后统一 `Math.max(3, Math.round(totalSec / 60))`。
     *
     * 与原版的两处**已知差异**（都因为本模块没有对应输入，不是取值不同）：
     * 1. 原版 `getDefaultRests(meta, goal)` 按增肌/力量/减脂给三套休息值；
     *    本模块没有训练目标采集入口（见 [FitnessRest] 的 KDoc），统一用 [FitnessRest.defaultRestSec]
     *    与 [FitnessRest.transitionRestSec]，即原版 hypertrophy 一档的口径。
     * 2. 原版计时动作的默认秒数来自 `timedUnit(cat).defaultSec`
     *    （`cat === 'cardio'` 时 1200，否则 30）；这里按 [FitnessPart.CARDIO] 区分同样两档。
     *    只有条目自己没写 `durationSec` 时才会用到这个回落。
     */
    fun estimateMinutes(items: List<FitnessPlanItem>): Int {
        if (items.isEmpty()) return 0
        var totalSec = 0
        var strengthCount = 0
        items.forEachIndexed { index, item ->
            val smallRest = FitnessRest.defaultRestSec(item)
            val sets = item.sets.coerceAtLeast(1)
            val isLast = index == items.lastIndex
            val transition = if (isLast) 0 else FitnessRest.transitionRestSec(smallRest)
            if (isTimed(item)) {
                val secPerSet = if (item.durationSec > 0) item.durationSec else timedDefaultSec(item)
                val tail = if (isLast) 0 else TIMED_TRANSITION_SEC
                totalSec += sets * secPerSet + (sets - 1) * smallRest + tail
            } else {
                strengthCount += 1
                totalSec += sets * STRENGTH_SEC_PER_SET + (sets - 1) * smallRest + transition
            }
        }
        // 原版：有力量动作就再加 90 秒（开场热身 / 收器械），纯拉伸不加。
        if (strengthCount > 0) totalSec += WARMUP_SEC
        return maxOf(MIN_ESTIMATE_MINUTES, (totalSec / 60f).roundToInt())
    }

    private fun isTimed(item: FitnessPlanItem): Boolean =
        FitnessExercises.find(item.exerciseId)?.timed == true

    /** 原版 `timedUnit(cat).defaultSec`：心肺 1200 秒，其余（拉伸 / 静态支撑）30 秒。 */
    private fun timedDefaultSec(item: FitnessPlanItem): Int =
        if (item.partKey == FitnessPart.CARDIO.key) CARDIO_DEFAULT_SEC else TIMED_DEFAULT_SEC

    /** 原版常量 `sets * 42`：一次力量组（含下放与起身）按 42 秒计。 */
    private const val STRENGTH_SEC_PER_SET = 42

    /** 原版常量：有力量动作时的 90 秒开场 / 收尾余量。 */
    private const val WARMUP_SEC = 90

    /** 原版计时动作之间的 20 秒过渡（`(isLast ? 0 : 20)`）。 */
    private const val TIMED_TRANSITION_SEC = 20

    /** 原版 `timedUnit` 的回落秒数：拉伸 / 静态支撑 30 秒。 */
    private const val TIMED_DEFAULT_SEC = 30

    /** 原版 `timedUnit` 的回落秒数：心肺 1200 秒。 */
    private const val CARDIO_DEFAULT_SEC = 1200

    /** 原版 `Math.max(3, ...)`：再短的计划也显示 3 分钟。 */
    private const val MIN_ESTIMATE_MINUTES = 3


    /**
     * 分化规格的说明文案。
     *
     * 逐条移植原版 data/default-templates.js 的 getSplitSpec()：
     *   switch (dayCount) { case 1: return { summary: '每周 1 练 · 全身' }; ... }
     * 原版同时返回 slots（动作池槽位名），本模块的动作池组织方式不同，
     * 只用得上 summary 这一半 —— 所以只移植文案，不搬 slots。
     *
     * 用在「定制训练计划」卡的副标题：已定制过时告诉用户当前是几练什么分化，
     * 而不是只说「已生成 N 份计划」—— 后者没说清练的是什么。
     *
     * 超出 1..6 与原版 default 分支一致，回落 7 练文案。
     */
    fun splitSpecSummary(dayCount: Int): String = when (dayCount) {
        1 -> "每周 1 练 · 全身"
        2 -> "每周 2 练 · 全身 A / B"
        3 -> "每周 3 练 · 拉 / 推 / 腿"
        4 -> "每周 4 练 · 上肢 / 下肢"
        5 -> "每周 5 练 · 推拉腿 + 上下肢"
        6 -> "每周 6 练 · 推拉腿两轮"
        else -> "每周 7 练 · 含 1 天拉伸"
    }

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun encodeItems(items: List<FitnessPlanItem>): String = json.encodeToString(items)

    fun decodeItems(raw: String): List<FitnessPlanItem> = runCatching {
        json.decodeFromString<List<FitnessPlanItem>>(raw)
    }.getOrDefault(emptyList())
}
