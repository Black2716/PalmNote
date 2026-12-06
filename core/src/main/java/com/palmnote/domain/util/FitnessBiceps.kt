package com.palmnote.domain.util

import com.palmnote.domain.model.FitnessExercise
import com.palmnote.domain.model.FitnessPart

/**
 * 二头部动作（20 条），逐条移植自 OpenFitLog 的 data/exercises.js。
 *
 * 单独成文件而不是塞进一个大 object：全量动作库有 314 条、四千多行，
 * 单个类会触发 detekt 的 LargeClass；而按部位拆分后，
 * 改某一部位的动作时不需要在四千行里找位置，review 的 diff 也只落在这个文件。
 */
internal object FitnessBiceps {

    val items: List<FitnessExercise> = listOf(
        FitnessExercise(
            id = "2407", name = "EZ 曲杆杠铃弯举", part = FitnessPart.BICEPS,
            equipment = "杠铃", target = "肱二头肌", nameEn = "EZ Bar Biceps Curl",
            cues = listOf(
                "站稳（或背靠凳面），挺胸沉肩，大臂贴在身体两侧别乱动。",
                "呼气弯曲手肘往上举，到最高处收紧二头肌停一下。",
                "吸气慢放 2–3 秒下到底，别让手臂直接掉下去。"
            ),
            notes = listOf(
                "别靠晃腰挺胯把重量甩上去，甩不动就减一点重量。",
                "手腕保持平直别往后塌，直杆震手腕的话换 EZ 曲杆更舒服。"
            )
        ),
        FitnessExercise(
            id = "0072", name = "杠铃俯卧上斜弯举（蜘蛛弯举）", part = FitnessPart.BICEPS,
            equipment = "杠铃", target = "肱二头肌", nameEn = "Barbell Prone Incline Curl",
            cues = listOf(
                "把大臂后侧贴实斜托垫或大腿内侧，腋下卡稳，固定住手肘位置。",
                "呼气向上弯举，到最高处挤紧二头肌停半秒。",
                "吸气慢慢往下放，快伸直时留一点微屈就停，保持二头绷着劲。"
            ),
            notes = listOf(
                "下到底别突然松劲把胳膊完全抻直，托垫弯举底端拉得紧，猛放容易伤肌腱。",
                "往上举的时候屁股别离开坐垫，肩膀也别耸起来借力。"
            )
        ),
        FitnessExercise(
            id = "0031", name = "杠铃站姿弯举", part = FitnessPart.BICEPS,
            equipment = "杠铃", target = "肱二头肌", nameEn = "Barbell Curl",
            cues = listOf(
                "站稳（或背靠凳面），挺胸沉肩，大臂贴在身体两侧别乱动。",
                "呼气弯曲手肘往上举，到最高处收紧二头肌停一下。",
                "吸气慢放 2–3 秒下到底，别让手臂直接掉下去。"
            ),
            notes = listOf(
                "别靠晃腰挺胯把重量甩上去，甩不动就减一点重量。",
                "手腕保持平直别往后塌，直杆震手腕的话换 EZ 曲杆更舒服。"
            )
        ),
        FitnessExercise(
            id = "0038", name = "杠铃贴身拖拽弯举", part = FitnessPart.BICEPS,
            equipment = "杠铃", target = "肱二头肌", nameEn = "Barbell Drag Curl",
            cues = listOf(
                "站稳（或背靠凳面），挺胸沉肩，大臂贴在身体两侧别乱动。",
                "呼气弯曲手肘往上举，到最高处收紧二头肌停一下。",
                "吸气慢放 2–3 秒下到底，别让手臂直接掉下去。"
            ),
            notes = listOf(
                "别靠晃腰挺胯把重量甩上去，甩不动就减一点重量。",
                "手腕保持平直别往后塌，直杆震手腕的话换 EZ 曲杆更舒服。"
            )
        ),
        FitnessExercise(
            id = "0318", name = "上斜凳哑铃仰卧弯举", part = FitnessPart.BICEPS,
            equipment = "哑铃", target = "肱二头肌", nameEn = "Dumbbell Incline Curl",
            cues = listOf(
                "站稳（或背靠凳面），挺胸沉肩，大臂贴在身体两侧别乱动。",
                "呼气弯曲手肘往上举，到最高处收紧二头肌停一下。",
                "吸气慢放 2–3 秒下到底，别让手臂直接掉下去。"
            ),
            notes = listOf(
                "别靠晃腰挺胯把重量甩上去，甩不动就减一点重量。",
                "手腕保持平直别往后塌，直杆震手腕的话换 EZ 曲杆更舒服。"
            )
        ),
        FitnessExercise(
            id = "0322", name = "上斜凳哑铃双臂弯举", part = FitnessPart.BICEPS,
            equipment = "哑铃", target = "肱二头肌", nameEn = "Dumbbell Incline Biceps Curl",
            cues = listOf(
                "站稳（或背靠凳面），挺胸沉肩，大臂贴在身体两侧别乱动。",
                "呼气弯曲手肘往上举，到最高处收紧二头肌停一下。",
                "吸气慢放 2–3 秒下到底，别让手臂直接掉下去。"
            ),
            notes = listOf(
                "别靠晃腰挺胯把重量甩上去，甩不动就减一点重量。",
                "手腕保持平直别往后塌，直杆震手腕的话换 EZ 曲杆更舒服。"
            )
        ),
        FitnessExercise(
            id = "0320", name = "上斜凳哑铃锤式弯举", part = FitnessPart.BICEPS,
            equipment = "哑铃", target = "肱二头肌", nameEn = "Dumbbell Incline Hammer Curl",
            cues = listOf(
                "掌心相对（大拇指朝上）握住哑铃，挺胸站稳，大臂贴在身体两侧。",
                "呼气保持大拇指朝上往上弯举，能同时练到二头外侧和小臂。",
                "吸气用 2 秒慢慢放回，身体别跟着前后晃。"
            ),
            notes = listOf(
                "手腕锁稳别上下甩腕，大臂也别跟着往前抬。",
                "左右手交替做的时候上身站直，别左右扭腰借力。"
            )
        ),
        FitnessExercise(
            id = "0374", name = "俯卧上斜哑铃集中弯举", part = FitnessPart.BICEPS,
            equipment = "哑铃", target = "肱二头肌", nameEn = "Dumbbell Prone Incline Curl",
            cues = listOf(
                "把大臂后侧贴实斜托垫或大腿内侧，腋下卡稳，固定住手肘位置。",
                "呼气向上弯举，到最高处挤紧二头肌停半秒。",
                "吸气慢慢往下放，快伸直时留一点微屈就停，保持二头绷着劲。"
            ),
            notes = listOf(
                "下到底别突然松劲把胳膊完全抻直，托垫弯举底端拉得紧，猛放容易伤肌腱。",
                "往上举的时候屁股别离开坐垫，肩膀也别耸起来借力。"
            )
        ),
        FitnessExercise(
            id = "1672", name = "哑铃单臂牧师凳佐特曼弯举", part = FitnessPart.BICEPS,
            equipment = "哑铃", target = "肱二头肌", nameEn = "Dumbbell One Arm Zottman Preacher Curl",
            cues = listOf(
                "把大臂后侧贴实斜托垫或大腿内侧，腋下卡稳，固定住手肘位置。",
                "呼气向上弯举，到最高处挤紧二头肌停半秒。",
                "吸气慢慢往下放，快伸直时留一点微屈就停，保持二头绷着劲。"
            ),
            notes = listOf(
                "下到底别突然松劲把胳膊完全抻直，托垫弯举底端拉得紧，猛放容易伤肌腱。",
                "往上举的时候屁股别离开坐垫，肩膀也别耸起来借力。"
            )
        ),
        FitnessExercise(
            id = "0285", name = "哑铃坐姿交替弯举", part = FitnessPart.BICEPS,
            equipment = "哑铃", target = "肱二头肌", nameEn = "Seated Alternating Dumbbell Curl",
            cues = listOf(
                "站稳（或背靠凳面），挺胸沉肩，大臂贴在身体两侧别乱动。",
                "呼气弯曲手肘往上举，到最高处收紧二头肌停一下。",
                "吸气慢放 2–3 秒下到底，别让手臂直接掉下去。"
            ),
            notes = listOf(
                "别靠晃腰挺胯把重量甩上去，甩不动就减一点重量。",
                "手腕保持平直别往后塌，直杆震手腕的话换 EZ 曲杆更舒服。"
            )
        ),
        FitnessExercise(
            id = "0402", name = "哑铃坐姿牧师凳双臂弯举", part = FitnessPart.BICEPS,
            equipment = "哑铃", target = "肱二头肌", nameEn = "Dumbbell Seated Preacher Curl",
            cues = listOf(
                "把大臂后侧贴实斜托垫或大腿内侧，腋下卡稳，固定住手肘位置。",
                "呼气向上弯举，到最高处挤紧二头肌停半秒。",
                "吸气慢慢往下放，快伸直时留一点微屈就停，保持二头绷着劲。"
            ),
            notes = listOf(
                "下到底别突然松劲把胳膊完全抻直，托垫弯举底端拉得紧，猛放容易伤肌腱。",
                "往上举的时候屁股别离开坐垫，肩膀也别耸起来借力。"
            )
        ),
        FitnessExercise(
            id = "0297", name = "哑铃坐姿集中弯举", part = FitnessPart.BICEPS,
            equipment = "哑铃", target = "肱二头肌", nameEn = "Dumbbell Concentration Curl",
            cues = listOf(
                "把大臂后侧贴实斜托垫或大腿内侧，腋下卡稳，固定住手肘位置。",
                "呼气向上弯举，到最高处挤紧二头肌停半秒。",
                "吸气慢慢往下放，快伸直时留一点微屈就停，保持二头绷着劲。"
            ),
            notes = listOf(
                "下到底别突然松劲把胳膊完全抻直，托垫弯举底端拉得紧，猛放容易伤肌腱。",
                "往上举的时候屁股别离开坐垫，肩膀也别耸起来借力。"
            )
        ),
        FitnessExercise(
            id = "0294", name = "哑铃站姿双臂弯举", part = FitnessPart.BICEPS,
            equipment = "哑铃", target = "肱二头肌", nameEn = "Dumbbell Biceps Curl",
            cues = listOf(
                "站稳（或背靠凳面），挺胸沉肩，大臂贴在身体两侧别乱动。",
                "呼气弯曲手肘往上举，到最高处收紧二头肌停一下。",
                "吸气慢放 2–3 秒下到底，别让手臂直接掉下去。"
            ),
            notes = listOf(
                "别靠晃腰挺胯把重量甩上去，甩不动就减一点重量。",
                "手腕保持平直别往后塌，直杆震手腕的话换 EZ 曲杆更舒服。"
            )
        ),
        FitnessExercise(
            id = "0298", name = "哑铃胸前交叉锤式弯举", part = FitnessPart.BICEPS,
            equipment = "哑铃", target = "肱二头肌", nameEn = "Dumbbell Cross Body Hammer Curl",
            cues = listOf(
                "掌心相对（大拇指朝上）握住哑铃，挺胸站稳，大臂贴在身体两侧。",
                "呼气保持大拇指朝上往上弯举，能同时练到二头外侧和小臂。",
                "吸气用 2 秒慢慢放回，身体别跟着前后晃。"
            ),
            notes = listOf(
                "手腕锁稳别上下甩腕，大臂也别跟着往前抬。",
                "左右手交替做的时候上身站直，别左右扭腰借力。"
            )
        ),
        FitnessExercise(
            id = "0350", name = "平躺哑铃双臂弯举", part = FitnessPart.BICEPS,
            equipment = "哑铃", target = "肱二头肌", nameEn = "Supine Dumbbell Biceps Curl",
            cues = listOf(
                "站稳（或背靠凳面），挺胸沉肩，大臂贴在身体两侧别乱动。",
                "呼气弯曲手肘往上举，到最高处收紧二头肌停一下。",
                "吸气慢放 2–3 秒下到底，别让手臂直接掉下去。"
            ),
            notes = listOf(
                "别靠晃腰挺胯把重量甩上去，甩不动就减一点重量。",
                "手腕保持平直别往后塌，直杆震手腕的话换 EZ 曲杆更舒服。"
            )
        ),
        FitnessExercise(
            id = "1673", name = "瑞士球托臂哑铃弯举", part = FitnessPart.BICEPS,
            equipment = "哑铃", target = "肱二头肌", nameEn = "Dumbbell Preacher Curl Over Exercise Ball",
            cues = listOf(
                "把大臂后侧贴实斜托垫或大腿内侧，腋下卡稳，固定住手肘位置。",
                "呼气向上弯举，到最高处挤紧二头肌停半秒。",
                "吸气慢慢往下放，快伸直时留一点微屈就停，保持二头绷着劲。"
            ),
            notes = listOf(
                "下到底别突然松劲把胳膊完全抻直，托垫弯举底端拉得紧，猛放容易伤肌腱。",
                "往上举的时候屁股别离开坐垫，肩膀也别耸起来借力。"
            )
        ),
        FitnessExercise(
            id = "0190", name = "龙门架单臂绳索弯举", part = FitnessPart.BICEPS,
            equipment = "绳索", target = "肱二头肌", nameEn = "Cable One Arm Curl",
            cues = listOf(
                "站稳（或背靠凳面），挺胸沉肩，大臂贴在身体两侧别乱动。",
                "呼气弯曲手肘往上举，到最高处收紧二头肌停一下。",
                "吸气慢放 2–3 秒下到底，别让手臂直接掉下去。"
            ),
            notes = listOf(
                "别靠晃腰挺胯把重量甩上去，甩不动就减一点重量。",
                "手腕保持平直别往后塌，直杆震手腕的话换 EZ 曲杆更舒服。"
            )
        ),
        FitnessExercise(
            id = "0229", name = "龙门架双臂高位内收弯举", part = FitnessPart.BICEPS,
            equipment = "绳索", target = "肱二头肌", nameEn = "Cable Standing Inner Curl",
            cues = listOf(
                "站稳（或背靠凳面），挺胸沉肩，大臂贴在身体两侧别乱动。",
                "呼气弯曲手肘往上举，到最高处收紧二头肌停一下。",
                "吸气慢放 2–3 秒下到底，别让手臂直接掉下去。"
            ),
            notes = listOf(
                "别靠晃腰挺胯把重量甩上去，甩不动就减一点重量。",
                "手腕保持平直别往后塌，直杆震手腕的话换 EZ 曲杆更舒服。"
            )
        ),
        FitnessExercise(
            id = "0592", name = "牧师凳固定器械弯举", part = FitnessPart.BICEPS,
            equipment = "固定器械", target = "肱二头肌", nameEn = "Lever Preacher Curl",
            cues = listOf(
                "把大臂后侧贴实斜托垫或大腿内侧，腋下卡稳，固定住手肘位置。",
                "呼气向上弯举，到最高处挤紧二头肌停半秒。",
                "吸气慢慢往下放，快伸直时留一点微屈就停，保持二头绷着劲。"
            ),
            notes = listOf(
                "下到底别突然松劲把胳膊完全抻直，托垫弯举底端拉得紧，猛放容易伤肌腱。",
                "往上举的时候屁股别离开坐垫，肩膀也别耸起来借力。"
            )
        ),
        FitnessExercise(
            id = "0853", name = "杠铃片负重站姿弯举", part = FitnessPart.BICEPS,
            equipment = "其他", target = "肱二头肌", nameEn = "Weighted Standing Curl",
            cues = listOf(
                "站稳（或背靠凳面），挺胸沉肩，大臂贴在身体两侧别乱动。",
                "呼气弯曲手肘往上举，到最高处收紧二头肌停一下。",
                "吸气慢放 2–3 秒下到底，别让手臂直接掉下去。"
            ),
            notes = listOf(
                "别靠晃腰挺胯把重量甩上去，甩不动就减一点重量。",
                "手腕保持平直别往后塌，直杆震手腕的话换 EZ 曲杆更舒服。"
            )
        ),
    )
}
