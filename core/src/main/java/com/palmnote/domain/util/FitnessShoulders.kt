package com.palmnote.domain.util

import com.palmnote.domain.model.FitnessExercise
import com.palmnote.domain.model.FitnessPart

/**
 * 肩部动作（30 条），逐条移植自 OpenFitLog 的 data/exercises.js。
 *
 * 单独成文件而不是塞进一个大 object：全量动作库有 314 条、四千多行，
 * 单个类会触发 detekt 的 LargeClass；而按部位拆分后，
 * 改某一部位的动作时不需要在四千行里找位置，review 的 diff 也只落在这个文件。
 */
internal object FitnessShoulders {

    val items: List<FitnessExercise> = listOf(
        FitnessExercise(
            id = "0445", name = "EZ 曲杆俯卧上斜前推", part = FitnessPart.SHOULDERS,
            equipment = "杠铃", target = "三角肌中前束", nameEn = "EZ Barbell Anti Gravity Press",
            cues = listOf(
                "胸腹趴稳在上斜凳上，双手握住曲杆停在肩前。",
                "呼气沉住肩膀，顺着斜前方把杠铃平稳推出去，练三角肌前束和上胸。",
                "吸气慢慢原路收回肩前，胸口一直贴稳凳面。"
            ),
            notes = listOf(
                "这个变式吃力臂很大，先从空杆或很轻的重量试起。",
                "推出去时别耸肩，胸口也别抬离斜凳借力。"
            )
        ),
        FitnessExercise(
            id = "0075", name = "杠铃俯身后束提拉", part = FitnessPart.SHOULDERS,
            equipment = "杠铃", target = "三角肌中前束", nameEn = "Barbell Rear Delt Raise",
            cues = listOf(
                "先把肩膀往下沉住，手肘微屈，注意力放在肩膀后侧。",
                "呼气大臂往身体两侧后方打开（做面拉就拉向额头两侧），到顶停半秒。",
                "吸气原路慢放回去，别让配重直接撞到底。"
            ),
            notes = listOf(
                "肩后束是很小的肌群，重量别贪大，太重就全被斜方肌和中背抢走了。",
                "打开时别耸肩，也别仰脖子使劲。"
            )
        ),
        FitnessExercise(
            id = "0041", name = "杠铃前平举", part = FitnessPart.SHOULDERS,
            equipment = "杠铃", target = "三角肌中前束", nameEn = "Barbell Front Raise",
            cues = listOf(
                "站稳收紧肚子，双手拿稳重量放在大腿前侧，手肘留一点微屈。",
                "呼气沉住肩膀，把手臂往前上方平抬到视线高度。",
                "吸气慢慢放回原位，身体别跟着前后晃。"
            ),
            notes = listOf(
                "别靠挺胯后仰把重量甩上去，容易借力的话可以背靠斜凳做。",
                "抬到和肩膀齐平就够了，抬太高肩膀容易卡着难受。"
            )
        ),
        FitnessExercise(
            id = "drv-barbell-seated-behind-head-military-press", name = "杠铃坐姿颈后推举", part = FitnessPart.SHOULDERS,
            equipment = "杠铃", target = "三角肌", nameEn = "Barbell Seated Behind-The-Neck Press",
            compound = true,
            cues = listOf(
                "坐稳挺胸收紧腰腹，握距比肩宽一点，用轻重量来做。",
                "吸气慢慢放到耳朵高度就停，不用硬往下放到脖子根。",
                "呼气稳稳往上推起，到顶手肘留一点微屈。"
            ),
            notes = listOf(
                "这个动作很挑肩膀柔韧度，平时有圆肩或者觉得别扭的话，直接换普通的颈前推肩更好。",
                "下放时头别往前缩着躲杠铃，免得压迫颈椎。"
            )
        ),
        FitnessExercise(
            id = "0123", name = "杠铃宽握直立划船", part = FitnessPart.SHOULDERS,
            equipment = "杠铃", target = "三角肌", nameEn = "Barbell Wide-Grip Upright Row",
            compound = true,
            cues = listOf(
                "双手与肩同宽或略宽一点握住重量，自然垂在大腿前侧。",
                "呼气手肘带头往上提，拉到胸口高度（大臂差不多平行地面）就停。",
                "吸气慢慢放回大腿前侧。"
            ),
            notes = listOf(
                "两手别握得太窄，也别硬拉到下巴以上，不然肩膀容易夹着难受。",
                "要是提起来肩膀有卡顿感，就再握宽一点或者直接换侧平举。"
            )
        ),
        FitnessExercise(
            id = "0553", name = "杠铃站姿推举（实力推）", part = FitnessPart.SHOULDERS,
            equipment = "杠铃", target = "三角肌", nameEn = "Military Press",
            compound = true,
            cues = listOf(
                "收紧臀腹（坐姿就把后背贴紧靠垫），双手把重量举在肩膀上方，小臂垂直地面。",
                "手肘稍微往前收一点（大概 30°，别完全横在身体两侧），呼气直直往上推过头顶。",
                "吸气慢慢放回到下巴到锁骨之间的高度。"
            ),
            notes = listOf(
                "推不动时别靠大幅塌腰挺肚子硬顶，很容易伤下背。",
                "手腕立直别往后翻，推到顶手肘留一点微屈。"
            )
        ),
        FitnessExercise(
            id = "0326", name = "俯卧上斜哑铃反向飞鸟", part = FitnessPart.SHOULDERS,
            equipment = "哑铃", target = "三角肌中前束", nameEn = "Dumbbell Incline Rear Lateral Raise",
            cues = listOf(
                "先把肩膀往下沉住，手肘微屈，注意力放在肩膀后侧。",
                "呼气大臂往身体两侧后方打开（做面拉就拉向额头两侧），到顶停半秒。",
                "吸气原路慢放回去，别让配重直接撞到底。"
            ),
            notes = listOf(
                "肩后束是很小的肌群，重量别贪大，太重就全被斜方肌和中背抢走了。",
                "打开时别耸肩，也别仰脖子使劲。"
            )
        ),
        FitnessExercise(
            id = "0310", name = "哑铃交替/双臂前平举", part = FitnessPart.SHOULDERS,
            equipment = "哑铃", target = "三角肌中前束", nameEn = "Dumbbell Front Raise",
            cues = listOf(
                "站稳收紧肚子，双手拿稳重量放在大腿前侧，手肘留一点微屈。",
                "呼气沉住肩膀，把手臂往前上方平抬到视线高度。",
                "吸气慢慢放回原位，身体别跟着前后晃。"
            ),
            notes = listOf(
                "别靠挺胯后仰把重量甩上去，容易借力的话可以背靠斜凳做。",
                "抬到和肩膀齐平就够了，抬太高肩膀容易卡着难受。"
            )
        ),
        FitnessExercise(
            id = "0377", name = "哑铃俯身后束宽划船", part = FitnessPart.SHOULDERS,
            equipment = "哑铃", target = "三角肌中前束", nameEn = "Dumbbell Rear Delt Row",
            compound = true,
            cues = listOf(
                "先把肩膀往下沉住，手肘微屈，注意力放在肩膀后侧。",
                "呼气大臂往身体两侧后方打开（做面拉就拉向额头两侧），到顶停半秒。",
                "吸气原路慢放回去，别让配重直接撞到底。"
            ),
            notes = listOf(
                "肩后束是很小的肌群，重量别贪大，太重就全被斜方肌和中背抢走了。",
                "打开时别耸肩，也别仰脖子使劲。"
            )
        ),
        FitnessExercise(
            id = "0332", name = "哑铃十字平举（Iron Cross）", part = FitnessPart.SHOULDERS,
            equipment = "哑铃", target = "三角肌中前束", nameEn = "Dumbbell Iron Cross",
            cues = listOf(
                "站稳挺胸收腹，上身稍微前倾一点点，手肘微屈固定住。",
                "呼气先沉住肩膀，想着把两边手肘往远处推开，抬到大臂和肩膀齐平。",
                "吸气数 2–3 秒慢慢放下，快贴腿时留一点劲马上起下一次。"
            ),
            notes = listOf(
                "大臂抬平就已经练到位了，抬太高容易变成耸肩练斜方肌。",
                "别靠屈膝晃身体甩哑铃，手腕放平别翘得比手肘高。"
            )
        ),
        FitnessExercise(
            id = "0355", name = "哑铃单臂扶物侧平举", part = FitnessPart.SHOULDERS,
            equipment = "哑铃", target = "三角肌中前束", nameEn = "Dumbbell One Arm Lateral Raise",
            cues = listOf(
                "站稳挺胸收腹，上身稍微前倾一点点，手肘微屈固定住。",
                "呼气先沉住肩膀，想着把两边手肘往远处推开，抬到大臂和肩膀齐平。",
                "吸气数 2–3 秒慢慢放下，快贴腿时留一点劲马上起下一次。"
            ),
            notes = listOf(
                "大臂抬平就已经练到位了，抬太高容易变成耸肩练斜方肌。",
                "别靠屈膝晃身体甩哑铃，手腕放平别翘得比手肘高。"
            )
        ),
        FitnessExercise(
            id = "0396", name = "哑铃坐姿侧平举", part = FitnessPart.SHOULDERS,
            equipment = "哑铃", target = "三角肌中前束", nameEn = "Dumbbell Seated Lateral Raise",
            cues = listOf(
                "站稳挺胸收腹，上身稍微前倾一点点，手肘微屈固定住。",
                "呼气先沉住肩膀，想着把两边手肘往远处推开，抬到大臂和肩膀齐平。",
                "吸气数 2–3 秒慢慢放下，快贴腿时留一点劲马上起下一次。"
            ),
            notes = listOf(
                "大臂抬平就已经练到位了，抬太高容易变成耸肩练斜方肌。",
                "别靠屈膝晃身体甩哑铃，手腕放平别翘得比手肘高。"
            )
        ),
        FitnessExercise(
            id = "0392", name = "哑铃坐姿前平举", part = FitnessPart.SHOULDERS,
            equipment = "哑铃", target = "三角肌中前束", nameEn = "Dumbbell Seated Front Raise",
            cues = listOf(
                "站稳收紧肚子，双手拿稳重量放在大腿前侧，手肘留一点微屈。",
                "呼气沉住肩膀，把手臂往前上方平抬到视线高度。",
                "吸气慢慢放回原位，身体别跟着前后晃。"
            ),
            notes = listOf(
                "别靠挺胯后仰把重量甩上去，容易借力的话可以背靠斜凳做。",
                "抬到和肩膀齐平就够了，抬太高肩膀容易卡着难受。"
            )
        ),
        FitnessExercise(
            id = "0437", name = "哑铃直立划船", part = FitnessPart.SHOULDERS,
            equipment = "哑铃", target = "三角肌中前束", nameEn = "Dumbbell Upright Row",
            compound = true,
            cues = listOf(
                "双手与肩同宽或略宽一点握住重量，自然垂在大腿前侧。",
                "呼气手肘带头往上提，拉到胸口高度（大臂差不多平行地面）就停。",
                "吸气慢慢放回大腿前侧。"
            ),
            notes = listOf(
                "两手别握得太窄，也别硬拉到下巴以上，不然肩膀容易夹着难受。",
                "要是提起来肩膀有卡顿感，就再握宽一点或者直接换侧平举。"
            )
        ),
        FitnessExercise(
            id = "0361", name = "哑铃站姿交替推肩", part = FitnessPart.SHOULDERS,
            equipment = "哑铃", target = "三角肌", nameEn = "Dumbbell Alternating Shoulder Press",
            compound = true,
            cues = listOf(
                "收紧臀腹（坐姿就把后背贴紧靠垫），双手把重量举在肩膀上方，小臂垂直地面。",
                "手肘稍微往前收一点（大概 30°，别完全横在身体两侧），呼气直直往上推过头顶。",
                "吸气慢慢放回到下巴到锁骨之间的高度。"
            ),
            notes = listOf(
                "推不动时别靠大幅塌腰挺肚子硬顶，很容易伤下背。",
                "手腕立直别往后翻，推到顶手肘留一点微屈。"
            )
        ),
        FitnessExercise(
            id = "0334", name = "哑铃站姿侧平举", part = FitnessPart.SHOULDERS,
            equipment = "哑铃", target = "三角肌中前束", nameEn = "Dumbbell Lateral Raise",
            cues = listOf(
                "站稳挺胸收腹，上身稍微前倾一点点，手肘微屈固定住。",
                "呼气先沉住肩膀，想着把两边手肘往远处推开，抬到大臂和肩膀齐平。",
                "吸气数 2–3 秒慢慢放下，快贴腿时留一点劲马上起下一次。"
            ),
            notes = listOf(
                "大臂抬平就已经练到位了，抬太高容易变成耸肩练斜方肌。",
                "别靠屈膝晃身体甩哑铃，手腕放平别翘得比手肘高。"
            )
        ),
        FitnessExercise(
            id = "2137", name = "哑铃阿诺德推举", part = FitnessPart.SHOULDERS,
            equipment = "哑铃", target = "三角肌中前束", nameEn = "Dumbbell Arnold Press",
            compound = true,
            cues = listOf(
                "收紧臀腹（坐姿就把后背贴紧靠垫），双手把重量举在肩膀上方，小臂垂直地面。",
                "手肘稍微往前收一点（大概 30°，别完全横在身体两侧），呼气直直往上推过头顶。",
                "吸气慢慢放回到下巴到锁骨之间的高度。"
            ),
            notes = listOf(
                "推不动时别靠大幅塌腰挺肚子硬顶，很容易伤下背。",
                "手腕立直别往后翻，推到顶手肘留一点微屈。"
            )
        ),
        FitnessExercise(
            id = "0289", name = "坐姿哑铃推肩", part = FitnessPart.SHOULDERS,
            equipment = "哑铃", target = "三角肌", nameEn = "Seated Dumbbell Shoulder Press",
            compound = true,
            cues = listOf(
                "收紧臀腹（坐姿就把后背贴紧靠垫），双手把重量举在肩膀上方，小臂垂直地面。",
                "手肘稍微往前收一点（大概 30°，别完全横在身体两侧），呼气直直往上推过头顶。",
                "吸气慢慢放回到下巴到锁骨之间的高度。"
            ),
            notes = listOf(
                "推不动时别靠大幅塌腰挺肚子硬顶，很容易伤下背。",
                "手腕立直别往后翻，推到顶手肘留一点微屈。"
            )
        ),
        FitnessExercise(
            id = "0154", name = "龙门架交叉反向飞鸟", part = FitnessPart.SHOULDERS,
            equipment = "绳索", target = "三角肌中前束", nameEn = "Cable Crossover Reverse Fly",
            cues = listOf(
                "先把肩膀往下沉住，手肘微屈，注意力放在肩膀后侧。",
                "呼气大臂往身体两侧后方打开（做面拉就拉向额头两侧），到顶停半秒。",
                "吸气原路慢放回去，别让配重直接撞到底。"
            ),
            notes = listOf(
                "肩后束是很小的肌群，重量别贪大，太重就全被斜方肌和中背抢走了。",
                "打开时别耸肩，也别仰脖子使劲。"
            )
        ),
        FitnessExercise(
            id = "0192", name = "龙门架单臂侧平举", part = FitnessPart.SHOULDERS,
            equipment = "绳索", target = "三角肌中前束", nameEn = "Cable One Arm Lateral Raise",
            cues = listOf(
                "站稳挺胸收腹，上身稍微前倾一点点，手肘微屈固定住。",
                "呼气先沉住肩膀，想着把两边手肘往远处推开，抬到大臂和肩膀齐平。",
                "吸气数 2–3 秒慢慢放下，快贴腿时留一点劲马上起下一次。"
            ),
            notes = listOf(
                "大臂抬平就已经练到位了，抬太高容易变成耸肩练斜方肌。",
                "别靠屈膝晃身体甩哑铃，手腕放平别翘得比手肘高。"
            )
        ),
        FitnessExercise(
            id = "0162", name = "龙门架单臂绳索前平举", part = FitnessPart.SHOULDERS,
            equipment = "绳索", target = "三角肌前束", nameEn = "Cable One Arm Front Raise",
            cues = listOf(
                "站稳收紧肚子，双手拿稳重量放在大腿前侧，手肘留一点微屈。",
                "呼气沉住肩膀，把手臂往前上方平抬到视线高度。",
                "吸气慢慢放回原位，身体别跟着前后晃。"
            ),
            notes = listOf(
                "别靠挺胯后仰把重量甩上去，容易借力的话可以背靠斜凳做。",
                "抬到和肩膀齐平就够了，抬太高肩膀容易卡着难受。"
            )
        ),
        FitnessExercise(
            id = "0178", name = "龙门架双臂绳索侧平举", part = FitnessPart.SHOULDERS,
            equipment = "绳索", target = "三角肌中前束", nameEn = "Cable Lateral Raise",
            cues = listOf(
                "站稳挺胸收腹，上身稍微前倾一点点，手肘微屈固定住。",
                "呼气先沉住肩膀，想着把两边手肘往远处推开，抬到大臂和肩膀齐平。",
                "吸气数 2–3 秒慢慢放下，快贴腿时留一点劲马上起下一次。"
            ),
            notes = listOf(
                "大臂抬平就已经练到位了，抬太高容易变成耸肩练斜方肌。",
                "别靠屈膝晃身体甩哑铃，手腕放平别翘得比手肘高。"
            )
        ),
        FitnessExercise(
            id = "0203", name = "龙门架绳索面拉 / 后束划船", part = FitnessPart.SHOULDERS,
            equipment = "绳索", target = "三角肌中前束", nameEn = "Cable Rear Delt Row (with rope)",
            compound = true,
            cues = listOf(
                "先把肩膀往下沉住，手肘微屈，注意力放在肩膀后侧。",
                "呼气大臂往身体两侧后方打开（做面拉就拉向额头两侧），到顶停半秒。",
                "吸气原路慢放回去，别让配重直接撞到底。"
            ),
            notes = listOf(
                "肩后束是很小的肌群，重量别贪大，太重就全被斜方肌和中背抢走了。",
                "打开时别耸肩，也别仰脖子使劲。"
            )
        ),
        FitnessExercise(
            id = "0584", name = "固定器械坐姿侧平举", part = FitnessPart.SHOULDERS,
            equipment = "固定器械", target = "三角肌中前束", nameEn = "Lever Lateral Raise",
            cues = listOf(
                "站稳挺胸收腹，上身稍微前倾一点点，手肘微屈固定住。",
                "呼气先沉住肩膀，想着把两边手肘往远处推开，抬到大臂和肩膀齐平。",
                "吸气数 2–3 秒慢慢放下，快贴腿时留一点劲马上起下一次。"
            ),
            notes = listOf(
                "大臂抬平就已经练到位了，抬太高容易变成耸肩练斜方肌。",
                "别靠屈膝晃身体甩哑铃，手腕放平别翘得比手肘高。"
            )
        ),
        FitnessExercise(
            id = "0602", name = "蝴蝶机坐姿反向飞鸟", part = FitnessPart.SHOULDERS,
            equipment = "固定器械", target = "三角肌中前束", nameEn = "Lever Seated Reverse Fly",
            cues = listOf(
                "先把肩膀往下沉住，手肘微屈，注意力放在肩膀后侧。",
                "呼气大臂往身体两侧后方打开（做面拉就拉向额头两侧），到顶停半秒。",
                "吸气原路慢放回去，别让配重直接撞到底。"
            ),
            notes = listOf(
                "肩后束是很小的肌群，重量别贪大，太重就全被斜方肌和中背抢走了。",
                "打开时别耸肩，也别仰脖子使劲。"
            )
        ),
        FitnessExercise(
            id = "0765", name = "史密斯机坐姿推肩", part = FitnessPart.SHOULDERS,
            equipment = "史密斯机", target = "三角肌中前束", nameEn = "Smith Seated Shoulder Press",
            compound = true,
            cues = listOf(
                "收紧臀腹（坐姿就把后背贴紧靠垫），双手把重量举在肩膀上方，小臂垂直地面。",
                "手肘稍微往前收一点（大概 30°，别完全横在身体两侧），呼气直直往上推过头顶。",
                "吸气慢慢放回到下巴到锁骨之间的高度。"
            ),
            notes = listOf(
                "推不动时别靠大幅塌腰挺肚子硬顶，很容易伤下背。",
                "手腕立直别往后翻，推到顶手肘留一点微屈。"
            )
        ),
        FitnessExercise(
            id = "drv-band-bent-over-rear-lateral-raise", name = "弹力带俯身反向飞鸟", part = FitnessPart.SHOULDERS,
            equipment = "其他", target = "三角肌后束", nameEn = "Band Bent-Over Rear Lateral Raise",
            cues = listOf(
                "先把肩膀往下沉住，手肘微屈，注意力放在肩膀后侧。",
                "呼气大臂往身体两侧后方打开（做面拉就拉向额头两侧），到顶停半秒。",
                "吸气原路慢放回去，别让配重直接撞到底。"
            ),
            notes = listOf(
                "肩后束是很小的肌群，重量别贪大，太重就全被斜方肌和中背抢走了。",
                "打开时别耸肩，也别仰脖子使劲。"
            )
        ),
        FitnessExercise(
            id = "1017", name = "弹力带单臂前平举", part = FitnessPart.SHOULDERS,
            equipment = "其他", target = "三角肌前束", nameEn = "Band One Arm Front Raise",
            cues = listOf(
                "站稳收紧肚子，双手拿稳重量放在大腿前侧，手肘留一点微屈。",
                "呼气沉住肩膀，把手臂往前上方平抬到视线高度。",
                "吸气慢慢放回原位，身体别跟着前后晃。"
            ),
            notes = listOf(
                "别靠挺胯后仰把重量甩上去，容易借力的话可以背靠斜凳做。",
                "抬到和肩膀齐平就够了，抬太高肩膀容易卡着难受。"
            )
        ),
        FitnessExercise(
            id = "1022", name = "弹力带站姿后束划船", part = FitnessPart.SHOULDERS,
            equipment = "其他", target = "三角肌中前束", nameEn = "Band Standing Rear Delt Row",
            compound = true,
            cues = listOf(
                "先把肩膀往下沉住，手肘微屈，注意力放在肩膀后侧。",
                "呼气大臂往身体两侧后方打开（做面拉就拉向额头两侧），到顶停半秒。",
                "吸气原路慢放回去，别让配重直接撞到底。"
            ),
            notes = listOf(
                "肩后束是很小的肌群，重量别贪大，太重就全被斜方肌和中背抢走了。",
                "打开时别耸肩，也别仰脖子使劲。"
            )
        ),
        FitnessExercise(
            id = "0128", name = "战绳甩动（Battling Ropes）", part = FitnessPart.SHOULDERS,
            equipment = "其他", target = "三角肌中前束", nameEn = "Battling Ropes",
            cues = listOf(
                "双脚比肩略宽呈半蹲姿势站稳，收紧腰腹挺直后背，双手抓稳绳头。",
                "用肩和手臂带动绳子做连续交替或同步上下甩动，呼吸保持节奏。",
                "下肢踩稳地面稳住重心，让绳波一直传到固定端。"
            ),
            notes = listOf(
                "累了也别弯腰驼背或者憋气，膝盖始终留一点弹性微屈。",
                "手抓稳绳头就行，小臂和肩膀别绷得太死。"
            )
        ),
    )
}
