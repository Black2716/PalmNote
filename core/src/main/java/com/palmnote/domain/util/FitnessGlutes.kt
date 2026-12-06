package com.palmnote.domain.util

import com.palmnote.domain.model.FitnessExercise
import com.palmnote.domain.model.FitnessPart

/**
 * 臀部动作（8 条），逐条移植自 OpenFitLog 的 data/exercises.js。
 *
 * 单独成文件而不是塞进一个大 object：全量动作库有 314 条、四千多行，
 * 单个类会触发 detekt 的 LargeClass；而按部位拆分后，
 * 改某一部位的动作时不需要在四千行里找位置，review 的 diff 也只落在这个文件。
 */
internal object FitnessGlutes {

    val items: List<FitnessExercise> = listOf(
        FitnessExercise(
            id = "0593", name = "反向山羊挺身机臀腿后链伸展", part = FitnessPart.GLUTES,
            equipment = "固定器械", target = "臀大肌", nameEn = "Lever Reverse Hyperextension",
            compound = true,
            cues = listOf(
                "收紧肚子稳住骨盆和腰，支撑腿微屈站稳。",
                "呼气用臀部发力带动大腿往后蹬（往后抬 20°–30° 臀大肌就已经收紧了）。",
                "到顶夹紧臀部停 1 秒，吸气慢慢放回。"
            ),
            notes = listOf(
                "腿不是往后踢得越高越好，抬太高全是靠塌腰代偿，做完反而腰酸。",
                "上身稳住别前后乱晃，别靠甩腿惯性做。"
            )
        ),
        FitnessExercise(
            id = "0597", name = "坐姿器械髋外展（练臀中肌）", part = FitnessPart.GLUTES,
            equipment = "固定器械", target = "髋外展肌 / 臀中肌", nameEn = "Lever Seated Hip Abduction",
            cues = listOf(
                "调好起始挡位，双脚踩稳踏板，收紧肚子坐稳别歪胯。",
                "呼气用臀部外侧发力把双膝往两边推开，到顶停 1 秒。",
                "吸气慢慢合拢回来，别让配重片猛撞。"
            ),
            notes = listOf(
                "别借着惯性一弹一收地快做，慢放回来对臀中肌刺激更好。",
                "上身稳住，别靠前后晃上身借力。"
            )
        ),
        FitnessExercise(
            id = "2286", name = "站姿器械后踢臀（髋伸展）", part = FitnessPart.GLUTES,
            equipment = "固定器械", target = "臀大肌", nameEn = "Lever Standing Hip Extension",
            cues = listOf(
                "收紧肚子稳住骨盆和腰，支撑腿微屈站稳。",
                "呼气用臀部发力带动大腿往后蹬（往后抬 20°–30° 臀大肌就已经收紧了）。",
                "到顶夹紧臀部停 1 秒，吸气慢慢放回。"
            ),
            notes = listOf(
                "腿不是往后踢得越高越好，抬太高全是靠塌腰代偿，做完反而腰酸。",
                "上身稳住别前后乱晃，别靠甩腿惯性做。"
            )
        ),
        FitnessExercise(
            id = "drv-lever-standing-rear-kick", name = "站姿器械向后蹬腿练臀", part = FitnessPart.GLUTES,
            equipment = "固定器械", target = "臀大肌", nameEn = "Lever Standing Rear Kick",
            cues = listOf(
                "收紧肚子稳住骨盆和腰，支撑腿微屈站稳。",
                "呼气用臀部发力带动大腿往后蹬（往后抬 20°–30° 臀大肌就已经收紧了）。",
                "到顶夹紧臀部停 1 秒，吸气慢慢放回。"
            ),
            notes = listOf(
                "腿不是往后踢得越高越好，抬太高全是靠塌腰代偿，做完反而腰酸。",
                "上身稳住别前后乱晃，别靠甩腿惯性做。"
            )
        ),
        FitnessExercise(
            id = "0668", name = "仰撑反向臀桥", part = FitnessPart.GLUTES,
            equipment = "自重", target = "臀大肌", nameEn = "Rear Decline Bridge",
            cues = listOf(
                "坐在垫上屈膝踩地，双手在身后撑稳地面（指尖朝脚或朝外看手腕怎么舒服）。",
                "呼气手脚同时推地，把胯往上顶平，让肩膀、躯干和大腿成一张桌面一样的平面，夹紧臀部停 1 秒。",
                "吸气慢慢把屁股落回地面。"
            ),
            notes = listOf(
                "头跟着身体自然平视上方，别完全往后耷拉着甩脖子。",
                "要是觉得肩膀前侧拉得太紧，不用强求顶到完全水平，量力而行。"
            )
        ),
        FitnessExercise(
            id = "drv-hip-raise-bridge", name = "垫上徒手臀桥", part = FitnessPart.GLUTES,
            equipment = "自重", target = "臀大肌", nameEn = "Glute Bridge",
            cues = listOf(
                "仰卧屈膝，双脚与髋同宽踩实地面（顶起时小腿差不多垂直地面），微收下巴。",
                "呼气脚后跟蹬地把胯往上顶，直到肩、髋、膝连成一条直线，夹紧臀部停 1–2 秒。",
                "吸气慢慢把屁股放下来。"
            ),
            notes = listOf(
                "不用为了顶得更高去挺肚子反弓腰，肋骨收住、身体成一直线就到位了。",
                "要是做的时候大腿后侧抽筋，说明脚踩得离屁股太远，把脚往回挪一点就好。"
            )
        ),
        FitnessExercise(
            id = "3006", name = "弹力带站姿髋外展", part = FitnessPart.GLUTES,
            equipment = "其他", target = "臀中肌", nameEn = "Band Hip Abduction",
            cues = listOf(
                "调好起始挡位，双脚踩稳踏板，收紧肚子坐稳别歪胯。",
                "呼气用臀部外侧发力把双膝往两边推开，到顶停 1 秒。",
                "吸气慢慢合拢回来，别让配重片猛撞。"
            ),
            notes = listOf(
                "别借着惯性一弹一收地快做，慢放回来对臀中肌刺激更好。",
                "上身稳住，别靠前后晃上身借力。"
            )
        ),
        FitnessExercise(
            id = "0991", name = "弹力带胯下髋铰链拉（Pull Through）", part = FitnessPart.GLUTES,
            equipment = "其他", target = "臀大肌", nameEn = "Band Pull Through",
            cues = listOf(
                "收紧肚子稳住骨盆和腰，支撑腿微屈站稳。",
                "呼气用臀部发力带动大腿往后蹬（往后抬 20°–30° 臀大肌就已经收紧了）。",
                "到顶夹紧臀部停 1 秒，吸气慢慢放回。"
            ),
            notes = listOf(
                "腿不是往后踢得越高越好，抬太高全是靠塌腰代偿，做完反而腰酸。",
                "上身稳住别前后乱晃，别靠甩腿惯性做。"
            )
        ),
    )
}
