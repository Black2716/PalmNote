package com.palmnote.domain.util

import com.palmnote.domain.model.FitnessExercise
import com.palmnote.domain.model.FitnessPart

/**
 * 内置动作库 —— 全量 314 条，逐条移植自 OpenFitLog 的 data/exercises.js。
 *
 * 数据原样保留（名称 / 英文名 / 部位 / 器械 / 目标肌群 / 发力要点 / 注意事项），
 * 只做三处结构调整：
 *  1. cat 映射到 [FitnessPart]，并补上原版有、本模块原先缺的 FOREARMS 与 STRETCH；
 *  2. 原版 m / f 两个演示媒体标识不移植 —— 它们指向 fit-media.lightai.io 的 3D 视频，
 *     本模块 local-first、零网络权限，搬进来只是一堆取不到的 URL；
 *  3. 按部位拆到 [FitnessChest] 等文件里，这里只保留索引与搜索，
 *     避免单个类四千多行（detekt LargeClass）且便于按部位 review。
 *
 * 计时动作（timed）：拉伸 + 心肺 + 静态支撑（平板类）。
 * 原版 isTimedCat 只判前两类；平板在原版按次数记，但它的"一组"实为几十秒维持，
 * 按重量×次数记没有意义，这里刻意扩了这一档。
 *
 * 复合动作（compound）：原版没有此字段，这里按「多关节参与」逐条标注，
 * 用于决定默认组间休息时长（见 [FitnessRest]）。
 */
object FitnessExercises {

    /** 全部内置动作，按部位顺序拼接（胸→背→肩→手臂→腿→臀→核心→心肺→拉伸）。 */
    val all: List<FitnessExercise> = listOf(
        FitnessChest.items, FitnessBack.items, FitnessShoulders.items,
        FitnessBiceps.items, FitnessTriceps.items, FitnessForearms.items,
        FitnessLegs.items, FitnessGlutes.items, FitnessCore.items,
        FitnessCardio.items, FitnessStretch.items
    ).flatten()

    private val byId: Map<String, FitnessExercise> = all.associateBy { it.id }

    fun find(id: String): FitnessExercise? = byId[id]

    fun byPart(part: FitnessPart): List<FitnessExercise> = all.filter { it.part == part }


    /**
     * 按关键词搜索：命中名称、英文名、器械或目标肌群任意一项即可。
     *
     * 做包含匹配而不是前缀匹配：中文里「卧推」常出现在名称中段（杠铃平板卧推），
     * 前缀匹配会让最该出现的结果一个都不出来。英文名一并参与匹配，
     * 这样输入 bench 也能找到杠铃平板卧推。
     */
    fun search(query: String): List<FitnessExercise> {
        val q = query.trim()
        if (q.isEmpty()) return all
        return all.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.nameEn.contains(q, ignoreCase = true) ||
                it.equipment.contains(q, ignoreCase = true) ||
                it.target.contains(q, ignoreCase = true)
        }
    }
}
