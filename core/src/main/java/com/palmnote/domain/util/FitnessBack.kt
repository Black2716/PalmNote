package com.palmnote.domain.util

import com.palmnote.domain.model.FitnessExercise
import com.palmnote.domain.model.FitnessPart

/**
 * 背部动作（46 条），逐条移植自 OpenFitLog 的 data/exercises.js。
 *
 * 单独成文件而不是塞进一个大 object：全量动作库有 314 条、四千多行，
 * 单个类会触发 detekt 的 LargeClass；而按部位拆分后，
 * 改某一部位的动作时不需要在四千行里找位置，review 的 diff 也只落在这个文件。
 */
@Suppress("LargeClass") // 纯数据清单（每条是一个 FitnessExercise 字面量），切分只会把同一部位的动作拆散
internal object FitnessBack {

    val items: List<FitnessExercise> = listOf(
        FitnessExercise(
            id = "0248", name = "俯卧弯杆海豹划船", part = FitnessPart.BACK,
            equipment = "杠铃", target = "中上背部", nameEn = "Cambered Bar Lying Row",
            compound = true,
            cues = listOf(
                "胸口贴稳斜凳或胸托垫，双脚踩实地面，腰部不用硬撑。",
                "呼气先收肩胛骨，手肘往后拉起重量，把中背部夹紧。",
                "吸气慢慢放回，让肩胛骨顺势往前拉开背部。"
            ),
            notes = listOf(
                "拉的时候胸口别离开靠垫猛抬身，也别耸肩缩脖子。",
                "手指挂住把手就行，别死攥着屈腕，不然小臂比背先酸。"
            )
        ),
        FitnessExercise(
            id = "0027", name = "杠铃反握俯身划船", part = FitnessPart.BACK,
            equipment = "杠铃", target = "背阔肌", nameEn = "Barbell Underhand Bent-Over Row",
            compound = true,
            cues = listOf(
                "双脚与髋同宽，屁股往后推、上身前倾约 45°，腰背打直，膝盖微屈。",
                "呼气沉肩，手肘贴着身体两侧往后拉到下腹位置，夹紧后背。",
                "吸气慢慢下放到手臂自然伸直。"
            ),
            notes = listOf(
                "要是腰开始弯了就说明太重，先减点重量，别弓着背硬拉。",
                "上身尽量稳住，别靠猛抬上身把重量甩起来。"
            )
        ),
        FitnessExercise(
            id = "0095", name = "杠铃耸肩", part = FitnessPart.BACK,
            equipment = "杠铃", target = "斜方肌", nameEn = "Barbell Shrug",
            cues = listOf(
                "双手拿稳重量自然垂在身体两侧，挺胸收腹，眼睛平视前方。",
                "呼气肩膀直直往耳朵方向往上提，到最高处停 1 秒。",
                "吸气慢慢把肩膀放下来。"
            ),
            notes = listOf(
                "拿重物耸肩只做直上直下，别带着重量前后转圈绕肩。",
                "脖子别往前伸，胳膊自然伸直别弯曲借力。"
            )
        ),
        FitnessExercise(
            id = "0327", name = "俯卧上斜哑铃划船", part = FitnessPart.BACK,
            equipment = "哑铃", target = "中上背部", nameEn = "Dumbbell Incline Row",
            compound = true,
            cues = listOf(
                "胸口贴稳斜凳或胸托垫，双脚踩实地面，腰部不用硬撑。",
                "呼气先收肩胛骨，手肘往后拉起重量，把中背部夹紧。",
                "吸气慢慢放回，让肩胛骨顺势往前拉开背部。"
            ),
            notes = listOf(
                "拉的时候胸口别离开靠垫猛抬身，也别耸肩缩脖子。",
                "手指挂住把手就行，别死攥着屈腕，不然小臂比背先酸。"
            )
        ),
        FitnessExercise(
            id = "0329", name = "俯卧上斜哑铃耸肩", part = FitnessPart.BACK,
            equipment = "哑铃", target = "斜方肌", nameEn = "Dumbbell Incline Shrug",
            cues = listOf(
                "双手拿稳重量自然垂在身体两侧，挺胸收腹，眼睛平视前方。",
                "呼气肩膀直直往耳朵方向往上提，到最高处停 1 秒。",
                "吸气慢慢把肩膀放下来。"
            ),
            notes = listOf(
                "拿重物耸肩只做直上直下，别带着重量前后转圈绕肩。",
                "脖子别往前伸，胳膊自然伸直别弯曲借力。"
            )
        ),
        FitnessExercise(
            id = "1328", name = "俯卧哑铃外展后束划船", part = FitnessPart.BACK,
            equipment = "哑铃", target = "中上背部", nameEn = "Dumbbell Lying Rear Delt Row",
            cues = listOf(
                "胸口贴稳斜凳或胸托垫，双脚踩实地面，腰部不用硬撑。",
                "呼气先收肩胛骨，手肘往后拉起重量，把中背部夹紧。",
                "吸气慢慢放回，让肩胛骨顺势往前拉开背部。"
            ),
            notes = listOf(
                "拉的时候胸口别离开靠垫猛抬身，也别耸肩缩脖子。",
                "手指挂住把手就行，别死攥着屈腕，不然小臂比背先酸。"
            )
        ),
        FitnessExercise(
            id = "1330", name = "哑铃俯卧上斜对握划船", part = FitnessPart.BACK,
            equipment = "哑铃", target = "背阔肌", nameEn = "Dumbbell Hammer Grip Incline Bench Row",
            compound = true,
            cues = listOf(
                "胸口贴稳斜凳或胸托垫，双脚踩实地面，腰部不用硬撑。",
                "呼气先收肩胛骨，手肘往后拉起重量，把中背部夹紧。",
                "吸气慢慢放回，让肩胛骨顺势往前拉开背部。"
            ),
            notes = listOf(
                "拉的时候胸口别离开靠垫猛抬身，也别耸肩缩脖子。",
                "手指挂住把手就行，别死攥着屈腕，不然小臂比背先酸。"
            )
        ),
        FitnessExercise(
            id = "0293", name = "哑铃俯身双臂划船", part = FitnessPart.BACK,
            equipment = "哑铃", target = "背阔肌", nameEn = "Dumbbell Bent-Over Row",
            compound = true,
            cues = listOf(
                "双脚与髋同宽，屁股往后推、上身前倾约 45°，腰背打直，膝盖微屈。",
                "呼气沉肩，手肘贴着身体两侧往后拉到下腹位置，夹紧后背。",
                "吸气慢慢下放到手臂自然伸直。"
            ),
            notes = listOf(
                "要是腰开始弯了就说明太重，先减点重量，别弓着背硬拉。",
                "上身尽量稳住，别靠猛抬上身把重量甩起来。"
            )
        ),
        FitnessExercise(
            id = "1329", name = "哑铃俯身旋腕划船", part = FitnessPart.BACK,
            equipment = "哑铃", target = "中上背部", nameEn = "Dumbbell Palm Rotational Bent Over Row",
            compound = true,
            cues = listOf(
                "双脚与髋同宽，屁股往后推、上身前倾约 45°，腰背打直，膝盖微屈。",
                "呼气沉肩，手肘贴着身体两侧往后拉到下腹位置，夹紧后背。",
                "吸气慢慢下放到手臂自然伸直。"
            ),
            notes = listOf(
                "要是腰开始弯了就说明太重，先减点重量，别弓着背硬拉。",
                "上身尽量稳住，别靠猛抬上身把重量甩起来。"
            )
        ),
        FitnessExercise(
            id = "0406", name = "哑铃站姿耸肩", part = FitnessPart.BACK,
            equipment = "哑铃", target = "斜方肌", nameEn = "Dumbbell Shrug",
            cues = listOf(
                "双手拿稳重量自然垂在身体两侧，挺胸收腹，眼睛平视前方。",
                "呼气肩膀直直往耳朵方向往上提，到最高处停 1 秒。",
                "吸气慢慢把肩膀放下来。"
            ),
            notes = listOf(
                "拿重物耸肩只做直上直下，别带着重量前后转圈绕肩。",
                "脖子别往前伸，胳膊自然伸直别弯曲借力。"
            )
        ),
        FitnessExercise(
            id = "drv-cable-bar-lateral-pulldown-wide-shoulder-grip", name = "中宽握高位下拉", part = FitnessPart.BACK,
            equipment = "绳索", target = "背阔肌", nameEn = "Wide Grip Cable Lat Pulldown",
            compound = true,
            cues = listOf(
                "调好压腿垫卡稳大腿，双手抓稳横杆，挺胸、上身稍微后仰 10°–15°。",
                "呼气先沉肩，手肘往身体两侧下方发力，把杆拉到上胸锁骨位置。",
                "拉到底夹背停半秒，吸气慢慢放回去，把背阔肌拉开。"
            ),
            notes = listOf(
                "别靠猛往后躺用全身重量硬拽，上身角度基本稳住不动。",
                "杆一律拉到胸前锁骨位置，别往脖子后面拉，容易伤肩膀。"
            )
        ),
        FitnessExercise(
            id = "0218", name = "坐姿宽握绳索划船", part = FitnessPart.BACK,
            equipment = "绳索", target = "中上背部", nameEn = "Seated Cable Row (Wide-Grip)",
            compound = true,
            cues = listOf(
                "坐稳双脚踩实踏板，膝盖微屈，腰背挺直立住胸口。",
                "呼气沉肩往后拉，手肘贴着身体走，把手拉到下胸或上腹，用力夹紧肩胛骨。",
                "吸气保持腰背挺直，慢慢把把手送回去。"
            ),
            notes = listOf(
                "上身前后晃动别超过一点点，别弯腰往前扑再猛往后仰着拽，很伤下背。",
                "放回去的时候是把肩胛骨往前送开，腰还是直的，别耸肩。"
            )
        ),
        FitnessExercise(
            id = "0208", name = "坐姿对握绳索划船（V 把）", part = FitnessPart.BACK,
            equipment = "绳索", target = "背阔肌", nameEn = "Seated Cable Row (V-Grip)",
            compound = true,
            cues = listOf(
                "坐稳双脚踩实踏板，膝盖微屈，腰背挺直立住胸口。",
                "呼气沉肩往后拉，手肘贴着身体走，把手拉到下胸或上腹，用力夹紧肩胛骨。",
                "吸气保持腰背挺直，慢慢把把手送回去。"
            ),
            notes = listOf(
                "上身前后晃动别超过一点点，别弯腰往前扑再猛往后仰着拽，很伤下背。",
                "放回去的时候是把肩胛骨往前送开，腰还是直的，别耸肩。"
            )
        ),
        FitnessExercise(
            id = "0213", name = "坐姿高位 V 把划船", part = FitnessPart.BACK,
            equipment = "绳索", target = "背阔肌", nameEn = "Cable Seated High Row (V-bar)",
            compound = true,
            cues = listOf(
                "坐稳双脚踩实踏板，膝盖微屈，腰背挺直立住胸口。",
                "呼气沉肩往后拉，手肘贴着身体走，把手拉到下胸或上腹，用力夹紧肩胛骨。",
                "吸气保持腰背挺直，慢慢把把手送回去。"
            ),
            notes = listOf(
                "上身前后晃动别超过一点点，别弯腰往前扑再猛往后仰着拽，很伤下背。",
                "放回去的时候是把肩胛骨往前送开，腰还是直的，别耸肩。"
            )
        ),
        FitnessExercise(
            id = "0198", name = "宽握高位下拉", part = FitnessPart.BACK,
            equipment = "绳索", target = "背阔肌", nameEn = "Cable Pulldown",
            compound = true,
            cues = listOf(
                "调好压腿垫卡稳大腿，双手抓稳横杆，挺胸、上身稍微后仰 10°–15°。",
                "呼气先沉肩，手肘往身体两侧下方发力，把杆拉到上胸锁骨位置。",
                "拉到底夹背停半秒，吸气慢慢放回去，把背阔肌拉开。"
            ),
            notes = listOf(
                "别靠猛往后躺用全身重量硬拽，上身角度基本稳住不动。",
                "杆一律拉到胸前锁骨位置，别往脖子后面拉，容易伤肩膀。"
            )
        ),
        FitnessExercise(
            id = "2616", name = "龙门架单臂高位下拉", part = FitnessPart.BACK,
            equipment = "绳索", target = "背阔肌", nameEn = "Cable One Arm Lateral Pulldown",
            compound = true,
            cues = listOf(
                "调好压腿垫卡稳大腿，双手抓稳横杆，挺胸、上身稍微后仰 10°–15°。",
                "呼气先沉肩，手肘往身体两侧下方发力，把杆拉到上胸锁骨位置。",
                "拉到底夹背停半秒，吸气慢慢放回去，把背阔肌拉开。"
            ),
            notes = listOf(
                "别靠猛往后躺用全身重量硬拽，上身角度基本稳住不动。",
                "杆一律拉到胸前锁骨位置，别往脖子后面拉，容易伤肩膀。"
            )
        ),
        FitnessExercise(
            id = "0207", name = "龙门架反握高位下拉", part = FitnessPart.BACK,
            equipment = "绳索", target = "背阔肌", nameEn = "Reverse-Grip Cable Lat Pulldown",
            compound = true,
            cues = listOf(
                "调好压腿垫卡稳大腿，双手抓稳横杆，挺胸、上身稍微后仰 10°–15°。",
                "呼气先沉肩，手肘往身体两侧下方发力，把杆拉到上胸锁骨位置。",
                "拉到底夹背停半秒，吸气慢慢放回去，把背阔肌拉开。"
            ),
            notes = listOf(
                "别靠猛往后躺用全身重量硬拽，上身角度基本稳住不动。",
                "杆一律拉到胸前锁骨位置，别往脖子后面拉，容易伤肩膀。"
            )
        ),
        FitnessExercise(
            id = "0861", name = "龙门架坐姿单臂转体划船", part = FitnessPart.BACK,
            equipment = "绳索", target = "背阔肌", nameEn = "Cable One-Arm Twisting Seated Row",
            compound = true,
            cues = listOf(
                "坐稳双脚踩实踏板，膝盖微屈，腰背挺直立住胸口。",
                "呼气沉肩往后拉，手肘贴着身体走，把手拉到下胸或上腹，用力夹紧肩胛骨。",
                "吸气保持腰背挺直，慢慢把把手送回去。"
            ),
            notes = listOf(
                "上身前后晃动别超过一点点，别弯腰往前扑再猛往后仰着拽，很伤下背。",
                "放回去的时候是把肩胛骨往前送开，腰还是直的，别耸肩。"
            )
        ),
        FitnessExercise(
            id = "0238", name = "龙门架直臂下压", part = FitnessPart.BACK,
            equipment = "绳索", target = "背阔肌", nameEn = "Cable Straight Arm Pulldown",
            cues = listOf(
                "双脚与肩同宽站立，屈髋微俯身挺胸，手臂伸直但手肘留一点微屈固定住。",
                "呼气手肘角度不变，用背阔肌发力把横杆画弧线压到大腿前侧。",
                "贴腿停 1 秒收紧腋下两侧的背阔肌，吸气慢慢放回到与肩同高。"
            ),
            notes = listOf(
                "手肘全程定住别弯，一弯小臂就变成三头下压了。",
                "重量不用重，专注找腋下后方背阔肌发力的感觉。"
            )
        ),
        FitnessExercise(
            id = "0974", name = "龙门架窄握高位下拉", part = FitnessPart.BACK,
            equipment = "绳索", target = "背阔肌", nameEn = "Cable Close Grip Lat Pulldown",
            compound = true,
            cues = listOf(
                "调好压腿垫卡稳大腿，双手抓稳横杆，挺胸、上身稍微后仰 10°–15°。",
                "呼气先沉肩，手肘往身体两侧下方发力，把杆拉到上胸锁骨位置。",
                "拉到底夹背停半秒，吸气慢慢放回去，把背阔肌拉开。"
            ),
            notes = listOf(
                "别靠猛往后躺用全身重量硬拽，上身角度基本稳住不动。",
                "杆一律拉到胸前锁骨位置，别往脖子后面拉，容易伤肩膀。"
            )
        ),
        FitnessExercise(
            id = "0489", name = "45° 罗马椅山羊挺身", part = FitnessPart.BACK,
            equipment = "固定器械", target = "竖脊肌 / 下背", nameEn = "45 Degree Hyperextension",
            compound = true,
            cues = listOf(
                "先把靠垫调到大腿根位置（把胯骨露出来方便折髋），头、背、腰保持一条直线。",
                "吸气从髋部往下折俯身，感受屁股和大腿后侧被拉开。",
                "呼气臀部和下背一起发力，把上身拉回到和腿成一条直线就行。"
            ),
            notes = listOf(
                "起来到身体平直就停，别往后仰着反弓腰。",
                "全程腰背打直稳着做，别弯腰驼背上下猛晃。"
            )
        ),
        FitnessExercise(
            id = "drv-lever-t-bar-row", name = "T 杆划船机划船", part = FitnessPart.BACK,
            equipment = "固定器械", target = "背阔肌", nameEn = "Lever T-Bar Row",
            compound = true,
            cues = listOf(
                "坐稳双脚踩实踏板，膝盖微屈，腰背挺直立住胸口。",
                "呼气沉肩往后拉，手肘贴着身体走，把手拉到下胸或上腹，用力夹紧肩胛骨。",
                "吸气保持腰背挺直，慢慢把把手送回去。"
            ),
            notes = listOf(
                "上身前后晃动别超过一点点，别弯腰往前扑再猛往后仰着拽，很伤下背。",
                "放回去的时候是把肩胛骨往前送开，腰还是直的，别耸肩。"
            )
        ),
        FitnessExercise(
            id = "1349", name = "俯身胸托 T 杆器械划船", part = FitnessPart.BACK,
            equipment = "固定器械", target = "中上背部", nameEn = "Lever Reverse T-Bar Row",
            compound = true,
            cues = listOf(
                "胸口贴稳斜凳或胸托垫，双脚踩实地面，腰部不用硬撑。",
                "呼气先收肩胛骨，手肘往后拉起重量，把中背部夹紧。",
                "吸气慢慢放回，让肩胛骨顺势往前拉开背部。"
            ),
            notes = listOf(
                "拉的时候胸口别离开靠垫猛抬身，也别耸肩缩脖子。",
                "手指挂住把手就行，别死攥着屈腕，不然小臂比背先酸。"
            )
        ),
        FitnessExercise(
            id = "0673", name = "固定器械反握高位下拉", part = FitnessPart.BACK,
            equipment = "固定器械", target = "背阔肌", nameEn = "Reverse Grip Machine Lat Pulldown",
            compound = true,
            cues = listOf(
                "调好压腿垫卡稳大腿，双手抓稳横杆，挺胸、上身稍微后仰 10°–15°。",
                "呼气先沉肩，手肘往身体两侧下方发力，把杆拉到上胸锁骨位置。",
                "拉到底夹背停半秒，吸气慢慢放回去，把背阔肌拉开。"
            ),
            notes = listOf(
                "别靠猛往后躺用全身重量硬拽，上身角度基本稳住不动。",
                "杆一律拉到胸前锁骨位置，别往脖子后面拉，容易伤肩膀。"
            )
        ),
        FitnessExercise(
            id = "0573", name = "固定器械坐姿背伸展", part = FitnessPart.BACK,
            equipment = "固定器械", target = "脊柱伸肌群", nameEn = "Lever Back Extension",
            cues = listOf(
                "先把靠垫调到大腿根位置（把胯骨露出来方便折髋），头、背、腰保持一条直线。",
                "吸气从髋部往下折俯身，感受屁股和大腿后侧被拉开。",
                "呼气臀部和下背一起发力，把上身拉回到和腿成一条直线就行。"
            ),
            notes = listOf(
                "起来到身体平直就停，别往后仰着反弓腰。",
                "全程腰背打直稳着做，别弯腰驼背上下猛晃。"
            )
        ),
        FitnessExercise(
            id = "0581", name = "固定器械坐姿高位划船", part = FitnessPart.BACK,
            equipment = "固定器械", target = "中上背部", nameEn = "Lever High Row",
            compound = true,
            cues = listOf(
                "坐稳双脚踩实踏板，膝盖微屈，腰背挺直立住胸口。",
                "呼气沉肩往后拉，手肘贴着身体走，把手拉到下胸或上腹，用力夹紧肩胛骨。",
                "吸气保持腰背挺直，慢慢把把手送回去。"
            ),
            notes = listOf(
                "上身前后晃动别超过一点点，别弯腰往前扑再猛往后仰着拽，很伤下背。",
                "放回去的时候是把肩胛骨往前送开，腰还是直的，别耸肩。"
            )
        ),
        FitnessExercise(
            id = "0604", name = "固定器械站姿耸肩", part = FitnessPart.BACK,
            equipment = "固定器械", target = "斜方肌", nameEn = "Lever Shrug",
            cues = listOf(
                "双手拿稳重量自然垂在身体两侧，挺胸收腹，眼睛平视前方。",
                "呼气肩膀直直往耳朵方向往上提，到最高处停 1 秒。",
                "吸气慢慢把肩膀放下来。"
            ),
            notes = listOf(
                "拿重物耸肩只做直上直下，别带着重量前后转圈绕肩。",
                "脖子别往前伸，胳膊自然伸直别弯曲借力。"
            )
        ),
        FitnessExercise(
            id = "0752", name = "史密斯机硬拉", part = FitnessPart.BACK,
            equipment = "史密斯机", target = "竖脊肌", nameEn = "Smith Machine Deadlift",
            compound = true,
            cues = listOf(
                "双脚与髋同宽站在杆下，挺胸把腰背打直，双手握杆贴近大腿。",
                "吸气膝盖微屈，屁股往后推着把杠铃顺大腿往下放，直到大腿后侧拉紧。",
                "呼气脚掌踩地、臀部往前收紧站直还原。"
            ),
            notes = listOf(
                "史密斯机轨迹固定，先空杆试好站的前后位置，保证下放时腰背能一直打直。",
                "站起到顶夹紧臀部站直就行，别往后仰着顶腰。"
            )
        ),
        FitnessExercise(
            id = "0651", name = "与肩同宽正握引体向上", part = FitnessPart.BACK,
            equipment = "自重", target = "背阔肌", nameEn = "Shoulder-Width Pull-Up",
            compound = true,
            cues = listOf(
                "双手抓杠挂住，拉之前先把肩膀往下沉（远离耳朵），肚子和腿收紧别乱晃。",
                "呼气想着把两边手肘往肋骨方向往下拉，让上胸口去贴近横杆。",
                "吸气用 2–3 秒慢慢放下来到手臂快伸直，肩膀留一点劲别完全松垮吊着。"
            ),
            notes = listOf(
                "别靠甩腿荡秋千或伸长脖子凑下巴过杠，宁可少做两个也把动作做稳。",
                "拉不上去很正常，先套一根弹力带踩着辅助做标准全程。"
            )
        ),
        FitnessExercise(
            id = "3012", name = "双杠肩胛下沉支撑（Scapula Dips）", part = FitnessPart.BACK,
            equipment = "自重", target = "斜方肌", nameEn = "Scapula Dips",
            cues = listOf(
                "双手抓稳双杠直臂撑起身体，手肘伸直不弯，双腿自然悬空收紧核心。",
                "吸气控制肩膀慢慢往上耸（身体微微下沉），感受肩胛骨活动。",
                "呼气手臂依然不弯，用力把肩膀往下压沉，把身体顶高并停 1 秒。"
            ),
            notes = listOf(
                "全程手肘都是直的，只做肩胛骨的上下沉浮，用来练撑杠稳定性和下斜方肌。",
                "往下沉的时候别急坠，慢上慢下。"
            )
        ),
        FitnessExercise(
            id = "0499", name = "双椅支撑自重反向划船", part = FitnessPart.BACK,
            equipment = "自重", target = "背阔肌", nameEn = "Inverted Row Between Chairs",
            compound = true,
            cues = listOf(
                "双脚与髋同宽，屁股往后推、上身前倾约 45°，腰背打直，膝盖微屈。",
                "呼气沉肩，手肘贴着身体两侧往后拉到下腹位置，夹紧后背。",
                "吸气慢慢下放到手臂自然伸直。"
            ),
            notes = listOf(
                "要是腰开始弯了就说明太重，先减点重量，别弓着背硬拉。",
                "上身尽量稳住，别靠猛抬上身把重量甩起来。"
            )
        ),
        FitnessExercise(
            id = "2327", name = "反握引体向上", part = FitnessPart.BACK,
            equipment = "自重", target = "背阔肌", nameEn = "Reverse Grip Pull-Up",
            compound = true,
            cues = listOf(
                "双手抓杠挂住，拉之前先把肩膀往下沉（远离耳朵），肚子和腿收紧别乱晃。",
                "呼气想着把两边手肘往肋骨方向往下拉，让上胸口去贴近横杆。",
                "吸气用 2–3 秒慢慢放下来到手臂快伸直，肩膀留一点劲别完全松垮吊着。"
            ),
            notes = listOf(
                "别靠甩腿荡秋千或伸长脖子凑下巴过杠，宁可少做两个也把动作做稳。",
                "拉不上去很正常，先套一根弹力带踩着辅助做标准全程。"
            )
        ),
        FitnessExercise(
            id = "drv-ring-high-row", name = "吊环高位反向划船", part = FitnessPart.BACK,
            equipment = "自重", target = "菱形肌", nameEn = "Ring High Row",
            compound = true,
            cues = listOf(
                "双脚与髋同宽，屁股往后推、上身前倾约 45°，腰背打直，膝盖微屈。",
                "呼气沉肩，手肘贴着身体两侧往后拉到下腹位置，夹紧后背。",
                "吸气慢慢下放到手臂自然伸直。"
            ),
            notes = listOf(
                "要是腰开始弯了就说明太重，先减点重量，别弓着背硬拉。",
                "上身尽量稳住，别靠猛抬上身把重量甩起来。"
            )
        ),
        FitnessExercise(
            id = "1429", name = "宽握正手引体向上", part = FitnessPart.BACK,
            equipment = "自重", target = "背阔肌", nameEn = "Pull-Up (Wide Grip)",
            compound = true,
            cues = listOf(
                "双手抓杠挂住，拉之前先把肩膀往下沉（远离耳朵），肚子和腿收紧别乱晃。",
                "呼气想着把两边手肘往肋骨方向往下拉，让上胸口去贴近横杆。",
                "吸气用 2–3 秒慢慢放下来到手臂快伸直，肩膀留一点劲别完全松垮吊着。"
            ),
            notes = listOf(
                "别靠甩腿荡秋千或伸长脖子凑下巴过杠，宁可少做两个也把动作做稳。",
                "拉不上去很正常，先套一根弹力带踩着辅助做标准全程。"
            )
        ),
        FitnessExercise(
            id = "0570", name = "屈腿仰卧引体（水平引体）", part = FitnessPart.BACK,
            equipment = "自重", target = "背阔肌", nameEn = "Bench Pull-Up",
            compound = true,
            cues = listOf(
                "双手抓稳横杆或吊环，双脚踩地，收紧臀腹让身体保持一条直线。",
                "呼气先收肩胛骨，手肘往后拉，让胸口主动贴向横杆。",
                "到顶夹紧中背停 1 秒，吸气慢慢伸直手臂放回。"
            ),
            notes = listOf(
                "做的时候屁股别往下掉，也别靠仰脖子伸下巴去凑高度。",
                "脚往前走越远越难，屈膝踩近一点就更省力，按自己力量调。"
            )
        ),
        FitnessExercise(
            id = "0498", name = "悬挂带（TRX）反向划船", part = FitnessPart.BACK,
            equipment = "自重", target = "中上背部", nameEn = "Inverted Row With Straps",
            compound = true,
            cues = listOf(
                "双脚与髋同宽，屁股往后推、上身前倾约 45°，腰背打直，膝盖微屈。",
                "呼气沉肩，手肘贴着身体两侧往后拉到下腹位置，夹紧后背。",
                "吸气慢慢下放到手臂自然伸直。"
            ),
            notes = listOf(
                "要是腰开始弯了就说明太重，先减点重量，别弓着背硬拉。",
                "上身尽量稳住，别靠猛抬上身把重量甩起来。"
            )
        ),
        FitnessExercise(
            id = "drv-chin-ups-pull-ups", name = "标准引体向上", part = FitnessPart.BACK,
            equipment = "自重", target = "背阔肌", nameEn = "Pull-Up / Chin-Up",
            compound = true,
            cues = listOf(
                "双手抓杠挂住，拉之前先把肩膀往下沉（远离耳朵），肚子和腿收紧别乱晃。",
                "呼气想着把两边手肘往肋骨方向往下拉，让上胸口去贴近横杆。",
                "吸气用 2–3 秒慢慢放下来到手臂快伸直，肩膀留一点劲别完全松垮吊着。"
            ),
            notes = listOf(
                "别靠甩腿荡秋千或伸长脖子凑下巴过杠，宁可少做两个也把动作做稳。",
                "拉不上去很正常，先套一根弹力带踩着辅助做标准全程。"
            )
        ),
        FitnessExercise(
            id = "drv-commando-pull-up", name = "突击队交替偏重引体向上", part = FitnessPart.BACK,
            equipment = "自重", target = "背阔肌", nameEn = "Commando Pull-Up",
            compound = true,
            cues = listOf(
                "双手抓杠挂住，拉之前先把肩膀往下沉（远离耳朵），肚子和腿收紧别乱晃。",
                "呼气想着把两边手肘往肋骨方向往下拉，让上胸口去贴近横杆。",
                "吸气用 2–3 秒慢慢放下来到手臂快伸直，肩膀留一点劲别完全松垮吊着。"
            ),
            notes = listOf(
                "别靠甩腿荡秋千或伸长脖子凑下巴过杠，宁可少做两个也把动作做稳。",
                "拉不上去很正常，先套一根弹力带踩着辅助做标准全程。"
            )
        ),
        FitnessExercise(
            id = "2987", name = "窄距反握引体向上", part = FitnessPart.BACK,
            equipment = "自重", target = "背阔肌", nameEn = "Close Grip Chin-Up",
            compound = true,
            cues = listOf(
                "双手抓杠挂住，拉之前先把肩膀往下沉（远离耳朵），肚子和腿收紧别乱晃。",
                "呼气想着把两边手肘往肋骨方向往下拉，让上胸口去贴近横杆。",
                "吸气用 2–3 秒慢慢放下来到手臂快伸直，肩膀留一点劲别完全松垮吊着。"
            ),
            notes = listOf(
                "别靠甩腿荡秋千或伸长脖子凑下巴过杠，宁可少做两个也把动作做稳。",
                "拉不上去很正常，先套一根弹力带踩着辅助做标准全程。"
            )
        ),
        FitnessExercise(
            id = "0253", name = "窄距对握引体向上", part = FitnessPart.BACK,
            equipment = "自重", target = "中上背部", nameEn = "Chin-ups (narrow parallel grip)",
            compound = true,
            cues = listOf(
                "双手抓杠挂住，拉之前先把肩膀往下沉（远离耳朵），肚子和腿收紧别乱晃。",
                "呼气想着把两边手肘往肋骨方向往下拉，让上胸口去贴近横杆。",
                "吸气用 2–3 秒慢慢放下来到手臂快伸直，肩膀留一点劲别完全松垮吊着。"
            ),
            notes = listOf(
                "别靠甩腿荡秋千或伸长脖子凑下巴过杠，宁可少做两个也把动作做稳。",
                "拉不上去很正常，先套一根弹力带踩着辅助做标准全程。"
            )
        ),
        FitnessExercise(
            id = "drv-kettlebell-deadlift", name = "壶铃硬拉", part = FitnessPart.BACK,
            equipment = "其他", target = "臀大肌", nameEn = "Kettlebell Deadlift",
            compound = true,
            cues = listOf(
                "双脚与肩同宽把壶铃夹在两脚中间地面，挺胸打直腰背，屁股往后推屈髋屈膝双手握住壶铃把。",
                "吸气绷紧肚子，呼气双脚用力踩地站直，把壶铃贴身提起来。",
                "原路推臀往后坐，保持腰背平直把壶铃放回两脚之间。"
            ),
            notes = listOf(
                "壶铃一定放在两脚正中间，放得太靠前会拉扯下背。",
                "全程保持挺胸平背，别弓着腰像拔萝卜一样硬拽。"
            )
        ),
        FitnessExercise(
            id = "drv-band-one-leg-kickback-bent-position", name = "弹力带俯身单腿后踢臀", part = FitnessPart.BACK,
            equipment = "其他", target = "臀大肌", nameEn = "Band One-Leg Kickback (Bent Position)",
            cues = listOf(
                "双手扶稳支撑物或四足跪撑，收紧肚子稳住腰背，把弹力带套在脚掌和前侧固定处。",
                "呼气臀部发力把腿往后上方蹬出去，到顶夹紧臀大肌停 1 秒。",
                "吸气慢慢收回膝盖，做完一边换另一边。"
            ),
            notes = listOf(
                "往后蹬的时候肚子收住别塌腰，腿抬到和身体齐平就够了，不用硬往上翘。"
            )
        ),
        FitnessExercise(
            id = "0983", name = "弹力带单膝跪姿单臂下拉", part = FitnessPart.BACK,
            equipment = "其他", target = "背阔肌", nameEn = "Band Kneeling One Arm Pulldown",
            compound = true,
            cues = listOf(
                "调好压腿垫卡稳大腿，双手抓稳横杆，挺胸、上身稍微后仰 10°–15°。",
                "呼气先沉肩，手肘往身体两侧下方发力，把杆拉到上胸锁骨位置。",
                "拉到底夹背停半秒，吸气慢慢放回去，把背阔肌拉开。"
            ),
            notes = listOf(
                "别靠猛往后躺用全身重量硬拽，上身角度基本稳住不动。",
                "杆一律拉到胸前锁骨位置，别往脖子后面拉，容易伤肩膀。"
            )
        ),
        FitnessExercise(
            id = "0990", name = "弹力带坐姿划船", part = FitnessPart.BACK,
            equipment = "其他", target = "背阔肌", nameEn = "Band Seated Row",
            compound = true,
            cues = listOf(
                "双脚与髋同宽，屁股往后推、上身前倾约 45°，腰背打直，膝盖微屈。",
                "呼气沉肩，手肘贴着身体两侧往后拉到下腹位置，夹紧后背。",
                "吸气慢慢下放到手臂自然伸直。"
            ),
            notes = listOf(
                "要是腰开始弯了就说明太重，先减点重量，别弓着背硬拉。",
                "上身尽量稳住，别靠猛抬上身把重量甩起来。"
            )
        ),
        FitnessExercise(
            id = "3144", name = "弹力带直背坐姿划船", part = FitnessPart.BACK,
            equipment = "其他", target = "背阔肌", nameEn = "Band Straight-Back Seated Row",
            compound = true,
            cues = listOf(
                "双脚与髋同宽，屁股往后推、上身前倾约 45°，腰背打直，膝盖微屈。",
                "呼气沉肩，手肘贴着身体两侧往后拉到下腹位置，夹紧后背。",
                "吸气慢慢下放到手臂自然伸直。"
            ),
            notes = listOf(
                "要是腰开始弯了就说明太重，先减点重量，别弓着背硬拉。",
                "上身尽量稳住，别靠猛抬上身把重量甩起来。"
            )
        ),
        FitnessExercise(
            id = "0970", name = "弹力带辅助引体向上", part = FitnessPart.BACK,
            equipment = "其他", target = "背阔肌", nameEn = "Band Assisted Pull-up",
            compound = true,
            cues = listOf(
                "双手抓杠挂住，拉之前先把肩膀往下沉（远离耳朵），肚子和腿收紧别乱晃。",
                "呼气想着把两边手肘往肋骨方向往下拉，让上胸口去贴近横杆。",
                "吸气用 2–3 秒慢慢放下来到手臂快伸直，肩膀留一点劲别完全松垮吊着。"
            ),
            notes = listOf(
                "别靠甩腿荡秋千或伸长脖子凑下巴过杠，宁可少做两个也把动作做稳。",
                "拉不上去很正常，先套一根弹力带踩着辅助做标准全程。"
            )
        ),
    )
}
