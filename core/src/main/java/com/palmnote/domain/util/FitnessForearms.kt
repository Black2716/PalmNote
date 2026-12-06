package com.palmnote.domain.util

import com.palmnote.domain.model.FitnessExercise
import com.palmnote.domain.model.FitnessPart

/**
 * 前臂部动作（5 条），逐条移植自 OpenFitLog 的 data/exercises.js。
 *
 * 单独成文件而不是塞进一个大 object：全量动作库有 314 条、四千多行，
 * 单个类会触发 detekt 的 LargeClass；而按部位拆分后，
 * 改某一部位的动作时不需要在四千行里找位置，review 的 diff 也只落在这个文件。
 */
internal object FitnessForearms {

    val items: List<FitnessExercise> = listOf(
        FitnessExercise(
            id = "0082", name = "杠铃正握反弯举（练前臂伸肌）", part = FitnessPart.FOREARMS,
            equipment = "杠铃", target = "前臂伸肌群", nameEn = "Barbell Reverse Wrist Curl",
            cues = listOf(
                "双脚与髋同宽站稳，手背朝上正握杠铃，大臂贴在身体两侧不动。",
                "呼气手腕保持平直，屈肘把杠铃往上举到胸前，练小臂外侧和肱肌。",
                "吸气用 2–3 秒慢慢放回大腿前侧。"
            ),
            notes = listOf(
                "正握比普通反握弯举难不少，重量减轻一点，别晃腰借力。",
                "手腕一定要端平锁稳，别往下耷拉着举。"
            )
        ),
        FitnessExercise(
            id = "0104", name = "杠铃背后腕弯举", part = FitnessPart.FOREARMS,
            equipment = "杠铃", target = "前臂肌群", nameEn = "Barbell Standing Back Wrist Curl",
            cues = listOf(
                "把小臂平放在大腿或凳面上垫稳，只把手腕露在边沿外面。",
                "吸气慢慢松手腕让重量往下沉，把小臂肌肉拉开。",
                "呼气手腕发力往上卷起，到顶停 1 秒。"
            ),
            notes = listOf(
                "手腕关节比较娇气，选每组能稳做 12–20 次的轻重量就行，别拿大重量猛甩。",
                "练的时候手腕要是觉得别扭就停下，别硬顶着做。"
            )
        ),
        FitnessExercise(
            id = "0397", name = "哑铃坐姿锤式腕弯举", part = FitnessPart.FOREARMS,
            equipment = "哑铃", target = "肱二头肌", nameEn = "Dumbbell Seated Neutral Wrist Curl",
            cues = listOf(
                "把小臂平放在大腿或凳面上垫稳，只把手腕露在边沿外面。",
                "吸气慢慢松手腕让重量往下沉，把小臂肌肉拉开。",
                "呼气手腕发力往上卷起，到顶停 1 秒。"
            ),
            notes = listOf(
                "手腕关节比较娇气，选每组能稳做 12–20 次的轻重量就行，别拿大重量猛甩。",
                "练的时候手腕要是觉得别扭就停下，别硬顶着做。"
            )
        ),
        FitnessExercise(
            id = "0369", name = "哑铃托凳正握腕弯举", part = FitnessPart.FOREARMS,
            equipment = "哑铃", target = "前臂肌群", nameEn = "Dumbbell Over Bench Wrist Curl",
            cues = listOf(
                "把小臂平放在大腿或凳面上垫稳，只把手腕露在边沿外面。",
                "吸气慢慢松手腕让重量往下沉，把小臂肌肉拉开。",
                "呼气手腕发力往上卷起，到顶停 1 秒。"
            ),
            notes = listOf(
                "手腕关节比较娇气，选每组能稳做 12–20 次的轻重量就行，别拿大重量猛甩。",
                "练的时候手腕要是觉得别扭就停下，别硬顶着做。"
            )
        ),
        FitnessExercise(
            id = "0364", name = "哑铃背后腕弯举", part = FitnessPart.FOREARMS,
            equipment = "哑铃", target = "前臂肌群", nameEn = "Dumbbell Behind-the-Back Wrist Curl",
            cues = listOf(
                "把小臂平放在大腿或凳面上垫稳，只把手腕露在边沿外面。",
                "吸气慢慢松手腕让重量往下沉，把小臂肌肉拉开。",
                "呼气手腕发力往上卷起，到顶停 1 秒。"
            ),
            notes = listOf(
                "手腕关节比较娇气，选每组能稳做 12–20 次的轻重量就行，别拿大重量猛甩。",
                "练的时候手腕要是觉得别扭就停下，别硬顶着做。"
            )
        ),
    )
}
