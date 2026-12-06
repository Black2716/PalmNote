package com.palmnote.domain.util

import com.palmnote.domain.model.FitnessExercise
import com.palmnote.domain.model.FitnessPart

/**
 * 三头部动作（25 条），逐条移植自 OpenFitLog 的 data/exercises.js。
 *
 * 单独成文件而不是塞进一个大 object：全量动作库有 314 条、四千多行，
 * 单个类会触发 detekt 的 LargeClass；而按部位拆分后，
 * 改某一部位的动作时不需要在四千行里找位置，review 的 diff 也只落在这个文件。
 */
internal object FitnessTriceps {

    val items: List<FitnessExercise> = listOf(
        FitnessExercise(
            id = "0061", name = "EZ 曲杆仰卧三头臂屈伸", part = FitnessPart.TRICEPS,
            equipment = "杠铃", target = "肱三头肌", nameEn = "EZ Bar Lying Triceps Extension",
            cues = listOf(
                "躺稳后大臂略往头顶方向斜一点（约 10°–15°）定住，三头能一直吃上劲。",
                "吸气只弯小臂，把重量慢慢放到额头或头顶后方。",
                "呼气大臂不动，伸直小臂把重量推回去。"
            ),
            notes = listOf(
                "推的时候大臂别往胸口拉，不然就变成窄距卧推了。",
                "手肘容易不舒服的话优先用曲杆或对握哑铃，选轻一点的重量慢下慢起。"
            )
        ),
        FitnessExercise(
            id = "0030", name = "杠铃窄距卧推", part = FitnessPart.TRICEPS,
            equipment = "杠铃", target = "肱三头肌", nameEn = "Barbell Close Grip Bench Press",
            cues = listOf(
                "双手与肩同宽或略窄一点就行（不用两手挨着），大臂贴近身体两侧。",
                "吸气手肘贴着身体慢慢往下放到下胸位置。",
                "呼气三头肌和胸肌一起发力推起来。"
            ),
            notes = listOf(
                "两手别握得太近甚至碰在一起，那样手腕崴得厉害，与肩同宽就足够练三头了。",
                "下放时手肘顺着身体两侧走，别突然往外撇开。"
            )
        ),
        FitnessExercise(
            id = "0330", name = "上斜哑铃仰卧臂屈伸", part = FitnessPart.TRICEPS,
            equipment = "哑铃", target = "肱三头肌", nameEn = "Dumbbell Incline Triceps Extension",
            cues = listOf(
                "躺稳后大臂略往头顶方向斜一点（约 10°–15°）定住，三头能一直吃上劲。",
                "吸气只弯小臂，把重量慢慢放到额头或头顶后方。",
                "呼气大臂不动，伸直小臂把重量推回去。"
            ),
            notes = listOf(
                "推的时候大臂别往胸口拉，不然就变成窄距卧推了。",
                "手肘容易不舒服的话优先用曲杆或对握哑铃，选轻一点的重量慢下慢起。"
            )
        ),
        FitnessExercise(
            id = "1729", name = "哑铃仰卧交替臂屈伸", part = FitnessPart.TRICEPS,
            equipment = "哑铃", target = "肱三头肌", nameEn = "Dumbbell Lying Alternate Extension",
            cues = listOf(
                "躺稳后大臂略往头顶方向斜一点（约 10°–15°）定住，三头能一直吃上劲。",
                "吸气只弯小臂，把重量慢慢放到额头或头顶后方。",
                "呼气大臂不动，伸直小臂把重量推回去。"
            ),
            notes = listOf(
                "推的时候大臂别往胸口拉，不然就变成窄距卧推了。",
                "手肘容易不舒服的话优先用曲杆或对握哑铃，选轻一点的重量慢下慢起。"
            )
        ),
        FitnessExercise(
            id = "0373", name = "哑铃仰卧旋前臂屈伸", part = FitnessPart.TRICEPS,
            equipment = "哑铃", target = "肱三头肌", nameEn = "Dumbbell Pronate-grip Triceps Extension",
            cues = listOf(
                "躺稳后大臂略往头顶方向斜一点（约 10°–15°）定住，三头能一直吃上劲。",
                "吸气只弯小臂，把重量慢慢放到额头或头顶后方。",
                "呼气大臂不动，伸直小臂把重量推回去。"
            ),
            notes = listOf(
                "推的时候大臂别往胸口拉，不然就变成窄距卧推了。",
                "手肘容易不舒服的话优先用曲杆或对握哑铃，选轻一点的重量慢下慢起。"
            )
        ),
        FitnessExercise(
            id = "0333", name = "哑铃俯身单臂臂屈伸", part = FitnessPart.TRICEPS,
            equipment = "哑铃", target = "肱三头肌", nameEn = "Dumbbell Kickback",
            cues = listOf(
                "单手单膝撑在凳上（或俯身扶稳），腰背打直，持铃侧大臂抬到和身体平行并贴稳。",
                "呼气大臂不动，伸直小臂把哑铃往后上方推直，收紧三头停半秒。",
                "吸气慢慢弯小臂放回，大臂始终保持水平不往下掉。"
            ),
            notes = listOf(
                "重量不用大，重点是大臂端平锁稳，别做成前后甩整条胳膊。",
                "肩膀放松别耸肩，左右两边做同样次数。"
            )
        ),
        FitnessExercise(
            id = "0394", name = "哑铃坐姿俯身双臂臂屈伸", part = FitnessPart.TRICEPS,
            equipment = "哑铃", target = "肱三头肌", nameEn = "Dumbbell Seated Kickback",
            cues = listOf(
                "坐在凳端俯身贴近大腿，腰背平直，双臂大臂抬平贴在身体两侧固定住。",
                "呼气同时向后伸直小臂，到顶收紧三头肌停半秒。",
                "吸气控制着只弯小臂放回，大臂高度不变。"
            ),
            notes = listOf(
                "选轻一点的哑铃慢做，别靠抬头晃上身把哑铃甩出去。",
                "大臂全程夹在体侧端平，手肘别往下掉。"
            )
        ),
        FitnessExercise(
            id = "2188", name = "哑铃坐姿双手颈后臂屈伸", part = FitnessPart.TRICEPS,
            equipment = "哑铃", target = "肱三头肌", nameEn = "Dumbbell Seated Triceps Extension",
            cues = listOf(
                "收紧腰腹别挺肚子塌腰，把大臂举到耳朵两侧固定住手肘位置。",
                "吸气弯小臂让重量慢慢落到脑后，把手臂后侧充分拉开。",
                "呼气稳住大臂不动，伸直小臂把重量推回上方。"
            ),
            notes = listOf(
                "手肘尽量朝前上方收一点，别往两边大劈叉，不然肘内侧容易别扭。",
                "手肘要是有弹响就先用轻重量热开，下放也不用勉强压太深。"
            )
        ),
        FitnessExercise(
            id = "0296", name = "哑铃窄距对握卧推", part = FitnessPart.TRICEPS,
            equipment = "哑铃", target = "肱三头肌", nameEn = "Dumbbell Close-Grip Press",
            cues = listOf(
                "双手与肩同宽或略窄一点就行（不用两手挨着），大臂贴近身体两侧。",
                "吸气手肘贴着身体慢慢往下放到下胸位置。",
                "呼气三头肌和胸肌一起发力推起来。"
            ),
            notes = listOf(
                "两手别握得太近甚至碰在一起，那样手腕崴得厉害，与肩同宽就足够练三头了。",
                "下放时手肘顺着身体两侧走，别突然往外撇开。"
            )
        ),
        FitnessExercise(
            id = "0306", name = "哑铃站姿单臂颈后臂屈伸", part = FitnessPart.TRICEPS,
            equipment = "哑铃", target = "肱三头肌", nameEn = "Dumbbell One-Arm Triceps Extension",
            cues = listOf(
                "收紧腰腹别挺肚子塌腰，把大臂举到耳朵两侧固定住手肘位置。",
                "吸气弯小臂让重量慢慢落到脑后，把手臂后侧充分拉开。",
                "呼气稳住大臂不动，伸直小臂把重量推回上方。"
            ),
            notes = listOf(
                "手肘尽量朝前上方收一点，别往两边大劈叉，不然肘内侧容易别扭。",
                "手肘要是有弹响就先用轻重量热开，下放也不用勉强压太深。"
            )
        ),
        FitnessExercise(
            id = "0351", name = "平板哑铃仰卧臂屈伸", part = FitnessPart.TRICEPS,
            equipment = "哑铃", target = "肱三头肌", nameEn = "Dumbbell Lying Triceps Extension",
            cues = listOf(
                "躺稳后大臂略往头顶方向斜一点（约 10°–15°）定住，三头能一直吃上劲。",
                "吸气只弯小臂，把重量慢慢放到额头或头顶后方。",
                "呼气大臂不动，伸直小臂把重量推回去。"
            ),
            notes = listOf(
                "推的时候大臂别往胸口拉，不然就变成窄距卧推了。",
                "手肘容易不舒服的话优先用曲杆或对握哑铃，选轻一点的重量慢下慢起。"
            )
        ),
        FitnessExercise(
            id = "1723", name = "绳索 V 把 / 直杆三头下压", part = FitnessPart.TRICEPS,
            equipment = "绳索", target = "肱三头肌", nameEn = "Cable Triceps Pushdown",
            cues = listOf(
                "站稳膝盖微屈，上身稍微前倾一点，挺胸沉肩，大臂贴在身体两侧不动。",
                "呼气只动小臂往下压直（用绳把的话到底可以顺势往两边分一点）。",
                "吸气稳住大臂，小臂慢慢回到差不多水平的位置。"
            ),
            notes = listOf(
                "最容易犯的错是大臂跟着上下晃，或者整个人压上去用体重往下摁，那就练不到三头了。",
                "手腕一直保持平直，别勾着手腕往下压。"
            )
        ),
        FitnessExercise(
            id = "0186", name = "龙门架仰卧绳索臂屈伸", part = FitnessPart.TRICEPS,
            equipment = "绳索", target = "肱三头肌", nameEn = "Cable Lying Triceps Extension",
            cues = listOf(
                "躺稳后大臂略往头顶方向斜一点（约 10°–15°）定住，三头能一直吃上劲。",
                "吸气只弯小臂，把重量慢慢放到额头或头顶后方。",
                "呼气大臂不动，伸直小臂把重量推回去。"
            ),
            notes = listOf(
                "推的时候大臂别往胸口拉，不然就变成窄距卧推了。",
                "手肘容易不舒服的话优先用曲杆或对握哑铃，选轻一点的重量慢下慢起。"
            )
        ),
        FitnessExercise(
            id = "0231", name = "龙门架单臂三头下压", part = FitnessPart.TRICEPS,
            equipment = "绳索", target = "肱三头肌", nameEn = "Cable Standing One Arm Triceps Extension",
            cues = listOf(
                "站稳膝盖微屈，上身稍微前倾一点，挺胸沉肩，大臂贴在身体两侧不动。",
                "呼气只动小臂往下压直（用绳把的话到底可以顺势往两边分一点）。",
                "吸气稳住大臂，小臂慢慢回到差不多水平的位置。"
            ),
            notes = listOf(
                "最容易犯的错是大臂跟着上下晃，或者整个人压上去用体重往下摁，那就练不到三头了。",
                "手腕一直保持平直，别勾着手腕往下压。"
            )
        ),
        FitnessExercise(
            id = "0200", name = "龙门架绳把三头下压", part = FitnessPart.TRICEPS,
            equipment = "绳索", target = "肱三头肌", nameEn = "Cable Rope Triceps Pushdown",
            cues = listOf(
                "站稳膝盖微屈，上身稍微前倾一点，挺胸沉肩，大臂贴在身体两侧不动。",
                "呼气只动小臂往下压直（用绳把的话到底可以顺势往两边分一点）。",
                "吸气稳住大臂，小臂慢慢回到差不多水平的位置。"
            ),
            notes = listOf(
                "最容易犯的错是大臂跟着上下晃，或者整个人压上去用体重往下摁，那就练不到三头了。",
                "手腕一直保持平直，别勾着手腕往下压。"
            )
        ),
        FitnessExercise(
            id = "0194", name = "龙门架高位绳把过顶臂屈伸", part = FitnessPart.TRICEPS,
            equipment = "绳索", target = "肱三头肌", nameEn = "Cable Rope Overhead Triceps Extension",
            cues = listOf(
                "收紧腰腹别挺肚子塌腰，把大臂举到耳朵两侧固定住手肘位置。",
                "吸气弯小臂让重量慢慢落到脑后，把手臂后侧充分拉开。",
                "呼气稳住大臂不动，伸直小臂把重量推回上方。"
            ),
            notes = listOf(
                "手肘尽量朝前上方收一点，别往两边大劈叉，不然肘内侧容易别扭。",
                "手肘要是有弹响就先用轻重量热开，下放也不用勉强压太深。"
            )
        ),
        FitnessExercise(
            id = "0607", name = "固定器械坐姿三头臂屈伸", part = FitnessPart.TRICEPS,
            equipment = "固定器械", target = "肱三头肌", nameEn = "Lever Triceps Extension",
            cues = listOf(
                "躺稳后大臂略往头顶方向斜一点（约 10°–15°）定住，三头能一直吃上劲。",
                "吸气只弯小臂，把重量慢慢放到额头或头顶后方。",
                "呼气大臂不动，伸直小臂把重量推回去。"
            ),
            notes = listOf(
                "推的时候大臂别往胸口拉，不然就变成窄距卧推了。",
                "手肘容易不舒服的话优先用曲杆或对握哑铃，选轻一点的重量慢下慢起。"
            )
        ),
        FitnessExercise(
            id = "1451", name = "坐姿器械下压臂屈伸", part = FitnessPart.TRICEPS,
            equipment = "固定器械", target = "肱三头肌", nameEn = "Lever Seated Dip",
            cues = listOf(
                "站稳膝盖微屈，上身稍微前倾一点，挺胸沉肩，大臂贴在身体两侧不动。",
                "呼气只动小臂往下压直（用绳把的话到底可以顺势往两边分一点）。",
                "吸气稳住大臂，小臂慢慢回到差不多水平的位置。"
            ),
            notes = listOf(
                "最容易犯的错是大臂跟着上下晃，或者整个人压上去用体重往下摁，那就练不到三头了。",
                "手腕一直保持平直，别勾着手腕往下压。"
            )
        ),
        FitnessExercise(
            id = "drv-bench-dips", name = "仰撑凳臂屈伸", part = FitnessPart.TRICEPS,
            equipment = "自重", target = "肱三头肌", nameEn = "Bench Dips",
            cues = listOf(
                "双手撑稳，沉肩挺胸，上身尽量立直（比练胸的双杠更竖直一点），主练三头肌。",
                "吸气手肘往后收着慢慢往下沉，到大臂差不多平行地面。",
                "呼气伸直手肘把身体推起来。"
            ),
            notes = listOf(
                "扶凳臂屈伸时屁股一定贴近凳子边缘直上直下，离凳太远且放太深的话肩膀前侧压力很大。",
                "撑住全程别耸肩缩脖子。"
            )
        ),
        FitnessExercise(
            id = "drv-triceps-dips", name = "双杠直体三头臂屈伸", part = FitnessPart.TRICEPS,
            equipment = "自重", target = "肱三头肌", nameEn = "Triceps Dips",
            cues = listOf(
                "双手撑稳，沉肩挺胸，上身尽量立直（比练胸的双杠更竖直一点），主练三头肌。",
                "吸气手肘往后收着慢慢往下沉，到大臂差不多平行地面。",
                "呼气伸直手肘把身体推起来。"
            ),
            notes = listOf(
                "扶凳臂屈伸时屁股一定贴近凳子边缘直上直下，离凳太远且放太深的话肩膀前侧压力很大。",
                "撑住全程别耸肩缩脖子。"
            )
        ),
        FitnessExercise(
            id = "0259", name = "窄距俯卧撑", part = FitnessPart.TRICEPS,
            equipment = "自重", target = "肱三头肌", nameEn = "Close-Grip Push-Up",
            cues = listOf(
                "双手与肩同宽或略窄一点就行（不用两手挨着），大臂贴近身体两侧。",
                "吸气手肘贴着身体慢慢往下放到下胸位置。",
                "呼气三头肌和胸肌一起发力推起来。"
            ),
            notes = listOf(
                "两手别握得太近甚至碰在一起，那样手腕崴得厉害，与肩同宽就足够练三头了。",
                "下放时手肘顺着身体两侧走，别突然往外撇开。"
            )
        ),
        FitnessExercise(
            id = "drv-old-school-reverse-extensions", name = "自重后撑反向臂屈伸", part = FitnessPart.TRICEPS,
            equipment = "自重", target = "肱三头肌", nameEn = "Old School Reverse Extensions",
            cues = listOf(
                "双手撑稳，沉肩挺胸，上身尽量立直（比练胸的双杠更竖直一点），主练三头肌。",
                "吸气手肘往后收着慢慢往下沉，到大臂差不多平行地面。",
                "呼气伸直手肘把身体推起来。"
            ),
            notes = listOf(
                "扶凳臂屈伸时屁股一定贴近凳子边缘直上直下，离凳太远且放太深的话肩膀前侧压力很大。",
                "撑住全程别耸肩缩脖子。"
            )
        ),
        FitnessExercise(
            id = "1771", name = "跪姿自重三头臂屈伸", part = FitnessPart.TRICEPS,
            equipment = "自重", target = "肱三头肌", nameEn = "Kneeling Triceps Stretch",
            cues = listOf(
                "双膝跪在垫上，双手撑地比肩略窄，小臂朝后对着膝盖方向。",
                "吸气屈肘让小臂慢慢落向地面，感受手臂后侧发力控制。",
                "呼气手掌压地伸直手肘撑起身体。"
            ),
            notes = listOf(
                "手肘往后收着走，别往两边撇开。",
                "觉得吃力就把双手往前挪远一点，或者屁股往后坐一点减重。"
            )
        ),
        FitnessExercise(
            id = "new-band-triceps-pushdown", name = "弹力带肱三头肌下压", part = FitnessPart.TRICEPS,
            equipment = "其他", target = "肱三头肌", nameEn = "Band Triceps Pushdown",
            cues = listOf(
                "站稳膝盖微屈，上身稍微前倾一点，挺胸沉肩，大臂贴在身体两侧不动。",
                "呼气只动小臂往下压直（用绳把的话到底可以顺势往两边分一点）。",
                "吸气稳住大臂，小臂慢慢回到差不多水平的位置。"
            ),
            notes = listOf(
                "最容易犯的错是大臂跟着上下晃，或者整个人压上去用体重往下摁，那就练不到三头了。",
                "手腕一直保持平直，别勾着手腕往下压。"
            )
        ),
        FitnessExercise(
            id = "new-band-overhead-triceps-extension", name = "弹力带过顶肱三头肌臂屈伸", part = FitnessPart.TRICEPS,
            equipment = "其他", target = "肱三头肌", nameEn = "Band Overhead Triceps Extension",
            cues = listOf(
                "收紧腰腹别挺肚子塌腰，把大臂举到耳朵两侧固定住手肘位置。",
                "吸气弯小臂让重量慢慢落到脑后，把手臂后侧充分拉开。",
                "呼气稳住大臂不动，伸直小臂把重量推回上方。"
            ),
            notes = listOf(
                "手肘尽量朝前上方收一点，别往两边大劈叉，不然肘内侧容易别扭。",
                "手肘要是有弹响就先用轻重量热开，下放也不用勉强压太深。"
            )
        ),
    )
}
