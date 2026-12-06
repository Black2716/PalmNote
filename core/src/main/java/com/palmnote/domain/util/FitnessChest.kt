package com.palmnote.domain.util

import com.palmnote.domain.model.FitnessExercise
import com.palmnote.domain.model.FitnessPart

/**
 * 胸部动作（24 条），逐条移植自 OpenFitLog 的 data/exercises.js。
 *
 * 单独成文件而不是塞进一个大 object：全量动作库有 314 条、四千多行，
 * 单个类会触发 detekt 的 LargeClass；而按部位拆分后，
 * 改某一部位的动作时不需要在四千行里找位置，review 的 diff 也只落在这个文件。
 */
internal object FitnessChest {

    val items: List<FitnessExercise> = listOf(
        FitnessExercise(
            id = "0047", name = "杠铃上斜卧推", part = FitnessPart.CHEST,
            equipment = "杠铃", target = "胸大肌", nameEn = "Barbell Incline Bench Press",
            compound = true,
            cues = listOf(
                "躺下双脚踩实地面，肩胛骨往后收紧贴住凳面，下背留自然弧度。",
                "双手略宽于肩全握杠铃，手腕立直，吸气慢慢放到胸口中下沿（上斜放锁骨下方）。",
                "呼气胸肌发力推回上方，到顶手肘留一点微屈。"
            ),
            notes = listOf(
                "手肘别架成 90° 横着下放，大臂和身体呈 45°–60° 对肩膀更友好。",
                "推的时候屁股和肩膀贴住凳子，手腕别往后折。",
                "上大重量前先调好护杠或找人看着，大拇指一定要扣住杠铃别用半握。"
            )
        ),
        FitnessExercise(
            id = "0033", name = "杠铃下斜卧推", part = FitnessPart.CHEST,
            equipment = "杠铃", target = "胸大肌", nameEn = "Barbell Decline Bench Press",
            compound = true,
            cues = listOf(
                "躺下双脚踩实地面，肩胛骨往后收紧贴住凳面，下背留自然弧度。",
                "双手略宽于肩全握杠铃，手腕立直，吸气慢慢放到胸口中下沿（上斜放锁骨下方）。",
                "呼气胸肌发力推回上方，到顶手肘留一点微屈。"
            ),
            notes = listOf(
                "手肘别架成 90° 横着下放，大臂和身体呈 45°–60° 对肩膀更友好。",
                "推的时候屁股和肩膀贴住凳子，手腕别往后折。",
                "上大重量前先调好护杠或找人看着，大拇指一定要扣住杠铃别用半握。"
            )
        ),
        FitnessExercise(
            id = "0025", name = "杠铃平板卧推", part = FitnessPart.CHEST,
            equipment = "杠铃", target = "胸大肌", nameEn = "Barbell Bench Press",
            compound = true,
            cues = listOf(
                "躺下双脚踩实地面，肩胛骨往后收紧贴住凳面，下背留自然弧度。",
                "双手略宽于肩全握杠铃，手腕立直，吸气慢慢放到胸口中下沿（上斜放锁骨下方）。",
                "呼气胸肌发力推回上方，到顶手肘留一点微屈。"
            ),
            notes = listOf(
                "手肘别架成 90° 横着下放，大臂和身体呈 45°–60° 对肩膀更友好。",
                "推的时候屁股和肩膀贴住凳子，手腕别往后折。",
                "上大重量前先调好护杠或找人看着，大拇指一定要扣住杠铃别用半握。"
            )
        ),
        FitnessExercise(
            id = "0314", name = "30° 上斜哑铃卧推", part = FitnessPart.CHEST,
            equipment = "哑铃", target = "胸大肌", nameEn = "Dumbbell Incline Bench Press",
            compound = true,
            cues = listOf(
                "凳子调到 30°–45° 上斜主练上胸，双脚踩实地面，肩胛骨收紧贴住凳面。",
                "吸气慢慢下放哑铃，大臂和身体呈 45°–60° 左右，把胸肌充分拉开。",
                "呼气往上推到肩膀正上方，到顶两只哑铃别撞在一起。"
            ),
            notes = listOf(
                "拿放重哑铃时先搁在大腿上，屈膝躺下顺势带起来，做完屈膝接住坐起来，别躺着直接往两边扔。",
                "手肘别架成 90° 平开，手腕立直保持在手肘正上方。"
            )
        ),
        FitnessExercise(
            id = "0321", name = "上斜哑铃对握卧推", part = FitnessPart.CHEST,
            equipment = "哑铃", target = "胸大肌", nameEn = "Dumbbell Incline Hammer Press",
            compound = true,
            cues = listOf(
                "凳子调到 30°–45° 上斜主练上胸，双脚踩实地面，肩胛骨收紧贴住凳面。",
                "吸气慢慢下放哑铃，大臂和身体呈 45°–60° 左右，把胸肌充分拉开。",
                "呼气往上推到肩膀正上方，到顶两只哑铃别撞在一起。"
            ),
            notes = listOf(
                "拿放重哑铃时先搁在大腿上，屈膝躺下顺势带起来，做完屈膝接住坐起来，别躺着直接往两边扔。",
                "手肘别架成 90° 平开，手腕立直保持在手肘正上方。"
            )
        ),
        FitnessExercise(
            id = "0319", name = "上斜哑铃飞鸟", part = FitnessPart.CHEST,
            equipment = "哑铃", target = "胸大肌", nameEn = "Dumbbell Incline Fly",
            cues = listOf(
                "躺稳把肩胛骨收紧贴住凳面，双手掌心相对举起哑铃，手肘留 15°–20° 微屈固定住。",
                "吸气双臂向两侧画弧线慢慢打开，放到大臂和地面差不多平行、胸口有拉开感。",
                "呼气像抱大树一样把双臂合拢回胸前上方，到顶哑铃留一点距离别相撞。"
            ),
            notes = listOf(
                "飞鸟适合用中小重量慢做找感觉，别像卧推那样冲大重量。",
                "手肘微屈的角度全程别变，放到最底下也别把胳膊完全伸直。"
            )
        ),
        FitnessExercise(
            id = "0301", name = "下斜哑铃卧推", part = FitnessPart.CHEST,
            equipment = "哑铃", target = "胸大肌", nameEn = "Decline Dumbbell Bench Press",
            compound = true,
            cues = listOf(
                "双脚踩稳地面，肩胛骨往后收紧贴在凳面上，双手拿铃停在胸口两侧。",
                "吸气慢慢下放哑铃，大臂和身体保持 45°–60° 夹角，把胸肌拉开。",
                "呼气往胸前上方推起，到顶手肘微屈，两只哑铃别撞上。"
            ),
            notes = listOf(
                "起落重哑铃用大腿借力带起和接住，别躺着直接往地上丢铃。",
                "大臂别架成 90° 平开，手腕立直别往后翻。"
            )
        ),
        FitnessExercise(
            id = "0302", name = "下斜哑铃飞鸟", part = FitnessPart.CHEST,
            equipment = "哑铃", target = "胸大肌", nameEn = "Decline Dumbbell Fly",
            cues = listOf(
                "躺稳把肩胛骨收紧贴住凳面，双手掌心相对举起哑铃，手肘留 15°–20° 微屈固定住。",
                "吸气双臂向两侧画弧线慢慢打开，放到大臂和地面差不多平行、胸口有拉开感。",
                "呼气像抱大树一样把双臂合拢回胸前上方，到顶哑铃留一点距离别相撞。"
            ),
            notes = listOf(
                "飞鸟适合用中小重量慢做找感觉，别像卧推那样冲大重量。",
                "手肘微屈的角度全程别变，放到最底下也别把胳膊完全伸直。"
            )
        ),
        FitnessExercise(
            id = "0340", name = "平板哑铃对握卧推", part = FitnessPart.CHEST,
            equipment = "哑铃", target = "胸大肌", nameEn = "Dumbbell Lying Hammer Press",
            compound = true,
            cues = listOf(
                "双脚踩稳地面，肩胛骨往后收紧贴在凳面上，双手拿铃停在胸口两侧。",
                "吸气慢慢下放哑铃，大臂和身体保持 45°–60° 夹角，把胸肌拉开。",
                "呼气往胸前上方推起，到顶手肘微屈，两只哑铃别撞上。"
            ),
            notes = listOf(
                "起落重哑铃用大腿借力带起和接住，别躺着直接往地上丢铃。",
                "大臂别架成 90° 平开，手腕立直别往后翻。"
            )
        ),
        FitnessExercise(
            id = "0308", name = "平板哑铃飞鸟", part = FitnessPart.CHEST,
            equipment = "哑铃", target = "胸大肌", nameEn = "Dumbbell Fly",
            cues = listOf(
                "躺稳把肩胛骨收紧贴住凳面，双手掌心相对举起哑铃，手肘留 15°–20° 微屈固定住。",
                "吸气双臂向两侧画弧线慢慢打开，放到大臂和地面差不多平行、胸口有拉开感。",
                "呼气像抱大树一样把双臂合拢回胸前上方，到顶哑铃留一点距离别相撞。"
            ),
            notes = listOf(
                "飞鸟适合用中小重量慢做找感觉，别像卧推那样冲大重量。",
                "手肘微屈的角度全程别变，放到最底下也别把胳膊完全伸直。"
            )
        ),
        FitnessExercise(
            id = "1278", name = "瑞士球上斜哑铃飞鸟", part = FitnessPart.CHEST,
            equipment = "哑铃", target = "胸大肌", nameEn = "Dumbbell Incline Fly On Exercise Ball",
            cues = listOf(
                "躺稳把肩胛骨收紧贴住凳面，双手掌心相对举起哑铃，手肘留 15°–20° 微屈固定住。",
                "吸气双臂向两侧画弧线慢慢打开，放到大臂和地面差不多平行、胸口有拉开感。",
                "呼气像抱大树一样把双臂合拢回胸前上方，到顶哑铃留一点距离别相撞。"
            ),
            notes = listOf(
                "飞鸟适合用中小重量慢做找感觉，别像卧推那样冲大重量。",
                "手肘微屈的角度全程别变，放到最底下也别把胳膊完全伸直。"
            )
        ),
        FitnessExercise(
            id = "1277", name = "瑞士球仰卧哑铃飞鸟", part = FitnessPart.CHEST,
            equipment = "哑铃", target = "胸大肌", nameEn = "Dumbbell Fly On Exercise Ball",
            cues = listOf(
                "躺稳把肩胛骨收紧贴住凳面，双手掌心相对举起哑铃，手肘留 15°–20° 微屈固定住。",
                "吸气双臂向两侧画弧线慢慢打开，放到大臂和地面差不多平行、胸口有拉开感。",
                "呼气像抱大树一样把双臂合拢回胸前上方，到顶哑铃留一点距离别相撞。"
            ),
            notes = listOf(
                "飞鸟适合用中小重量慢做找感觉，别像卧推那样冲大重量。",
                "手肘微屈的角度全程别变，放到最底下也别把胳膊完全伸直。"
            )
        ),
        FitnessExercise(
            id = "0620", name = "平板卧推凳龙门架绳索飞鸟", part = FitnessPart.CHEST,
            equipment = "绳索", target = "胸大肌", nameEn = "Flat Bench Cable Fly",
            cues = listOf(
                "双脚前后弓步站稳，挺胸沉肩，手肘留一点微屈固定住角度。",
                "呼气双臂在身前画弧线合拢，感受胸肌往中间挤。",
                "吸气顺着拉力慢慢打开双臂，放到大臂和身体差不多平齐就停。"
            ),
            notes = listOf(
                "上身前倾角度稳住，别前后来回晃身体借惯性甩配重。",
                "手往后放到和肩膀一平就够了，放太深肩膀前侧容易被扯得难受。"
            )
        ),
        FitnessExercise(
            id = "1269", name = "龙门架站姿绳索夹胸", part = FitnessPart.CHEST,
            equipment = "绳索", target = "胸大肌", nameEn = "Cable Standing Fly",
            cues = listOf(
                "双脚前后弓步站稳，挺胸沉肩，手肘留一点微屈固定住角度。",
                "呼气双臂在身前画弧线合拢，感受胸肌往中间挤。",
                "吸气顺着拉力慢慢打开双臂，放到大臂和身体差不多平齐就停。"
            ),
            notes = listOf(
                "上身前倾角度稳住，别前后来回晃身体借惯性甩配重。",
                "手往后放到和肩膀一平就够了，放太深肩膀前侧容易被扯得难受。"
            )
        ),
        FitnessExercise(
            id = "1299", name = "坐姿上斜悍马器械推胸", part = FitnessPart.CHEST,
            equipment = "固定器械", target = "胸大肌上束", nameEn = "Lever Incline Hammer Chest Press",
            compound = true,
            cues = listOf(
                "先调座椅高度，让握把对准胸口中下沿（上斜推胸对准锁骨下方），肩膀和后背贴紧靠垫。",
                "双脚踩稳地面，呼气往前推起到手肘微屈。",
                "吸气数 2–3 秒慢放回来，快到底时别让配重片撞上松劲。"
            ),
            notes = listOf(
                "推到顶肩膀别跟着往前送出靠垫，不然力全跑到肩膀前侧去了。",
                "手腕和小臂保持一条直线，别折手腕。"
            )
        ),
        FitnessExercise(
            id = "0576", name = "坐姿器械推胸", part = FitnessPart.CHEST,
            equipment = "固定器械", target = "胸大肌", nameEn = "Lever Chest Press",
            compound = true,
            cues = listOf(
                "先调座椅高度，让握把对准胸口中下沿（上斜推胸对准锁骨下方），肩膀和后背贴紧靠垫。",
                "双脚踩稳地面，呼气往前推起到手肘微屈。",
                "吸气数 2–3 秒慢放回来，快到底时别让配重片撞上松劲。"
            ),
            notes = listOf(
                "推到顶肩膀别跟着往前送出靠垫，不然力全跑到肩膀前侧去了。",
                "手腕和小臂保持一条直线，别折手腕。"
            )
        ),
        FitnessExercise(
            id = "0577", name = "平卧挂片器械卧推", part = FitnessPart.CHEST,
            equipment = "固定器械", target = "胸大肌", nameEn = "Lever Lying Chest Press",
            compound = true,
            cues = listOf(
                "先调座椅高度，让握把对准胸口中下沿（上斜推胸对准锁骨下方），肩膀和后背贴紧靠垫。",
                "双脚踩稳地面，呼气往前推起到手肘微屈。",
                "吸气数 2–3 秒慢放回来，快到底时别让配重片撞上松劲。"
            ),
            notes = listOf(
                "推到顶肩膀别跟着往前送出靠垫，不然力全跑到肩膀前侧去了。",
                "手腕和小臂保持一条直线，别折手腕。"
            )
        ),
        FitnessExercise(
            id = "drv-lever-pec-deck-fly", name = "蝴蝶机坐姿夹胸", part = FitnessPart.CHEST,
            equipment = "固定器械", target = "胸大肌", nameEn = "Pec Deck Fly",
            cues = listOf(
                "调好座椅让握把和胸口中间齐平，后背和肩胛骨贴实靠垫。",
                "手肘留一点微屈固定住，呼气胸肌发力带动双臂往中间合拢，到顶挤一下停 1 秒。",
                "吸气慢慢往两边打开，把胸肌拉开。"
            ),
            notes = listOf(
                "起始挡位别调得太靠后，手臂拉到身体后面太深容易扯着肩膀前侧。",
                "合拢时别耸肩探脖子，保持环抱的感觉。"
            )
        ),
        FitnessExercise(
            id = "0493", name = "上斜扶台俯卧撑", part = FitnessPart.CHEST,
            equipment = "自重", target = "胸大肌", nameEn = "Incline Push-Up",
            compound = true,
            cues = listOf(
                "双手撑地比肩略宽，收腹夹臀，让头、肩、屁股、脚踝成一条直线。",
                "吸气屈肘往下放，大臂和身体大概呈 45° 角，直到胸口接近支撑面。",
                "呼气全手掌推地撑起，到顶肩膀撑稳别塌下去。"
            ),
            notes = listOf(
                "全程别塌腰掉肚子或者低头缩脖子，腰塌下去做完很容易腰酸。",
                "手肘别往两边横着撇成一字形，往斜后方收一点更护肩护腕。"
            )
        ),
        FitnessExercise(
            id = "drv-rotate-push-up-female", name = "俯卧撑转体侧支撑（T 型俯卧撑）", part = FitnessPart.CHEST,
            equipment = "自重", target = "胸大肌", nameEn = "Rotational Push-Up",
            compound = true,
            cues = listOf(
                "双手撑地比肩略宽，收腹夹臀，让头、肩、屁股、脚踝成一条直线。",
                "吸气屈肘往下放，大臂和身体大概呈 45° 角，直到胸口接近支撑面。",
                "呼气全手掌推地撑起，到顶肩膀撑稳别塌下去。"
            ),
            notes = listOf(
                "全程别塌腰掉肚子或者低头缩脖子，腰塌下去做完很容易腰酸。",
                "手肘别往两边横着撇成一字形，往斜后方收一点更护肩护腕。"
            )
        ),
        FitnessExercise(
            id = "drv-chest-dips", name = "双杠前倾胸臂屈伸", part = FitnessPart.CHEST,
            equipment = "自重", target = "胸大肌", nameEn = "Chest Dips",
            cues = listOf(
                "双手抓稳双杠撑起身体，沉住肩膀，上身往前倾约 20°–30°。",
                "吸气慢慢屈肘往下沉，手肘自然微外展，放到大臂差不多平行地面。",
                "呼气下胸和三头一起发力把身体推起来。"
            ),
            notes = listOf(
                "下放深度以肩膀前侧舒服为准，别放太深，到底也别弹震。",
                "自重做着吃力的话，先踩弹力带或用辅助双杠机减点重。"
            )
        ),
        FitnessExercise(
            id = "1274", name = "垫高深度俯卧撑", part = FitnessPart.CHEST,
            equipment = "自重", target = "胸大肌", nameEn = "Deep Push-Up",
            compound = true,
            cues = listOf(
                "双手撑地比肩略宽，收腹夹臀，让头、肩、屁股、脚踝成一条直线。",
                "吸气屈肘往下放，大臂和身体大概呈 45° 角，直到胸口接近支撑面。",
                "呼气全手掌推地撑起，到顶肩膀撑稳别塌下去。"
            ),
            notes = listOf(
                "全程别塌腰掉肚子或者低头缩脖子，腰塌下去做完很容易腰酸。",
                "手肘别往两边横着撇成一字形，往斜后方收一点更护肩护腕。"
            )
        ),
        FitnessExercise(
            id = "drv-push-ups", name = "标准俯卧撑", part = FitnessPart.CHEST,
            equipment = "自重", target = "胸大肌", nameEn = "Push-Up",
            compound = true,
            cues = listOf(
                "双手撑地比肩略宽，收腹夹臀，让头、肩、屁股、脚踝成一条直线。",
                "吸气屈肘往下放，大臂和身体大概呈 45° 角，直到胸口接近支撑面。",
                "呼气全手掌推地撑起，到顶肩膀撑稳别塌下去。"
            ),
            notes = listOf(
                "全程别塌腰掉肚子或者低头缩脖子，腰塌下去做完很容易腰酸。",
                "手肘别往两边横着撇成一字形，往斜后方收一点更护肩护腕。"
            )
        ),
        FitnessExercise(
            id = "drv-band-high-fly", name = "弹力带高位夹胸飞鸟", part = FitnessPart.CHEST,
            equipment = "其他", target = "胸大肌", nameEn = "Resistance Band High Fly",
            cues = listOf(
                "双脚前后弓步站稳，挺胸沉肩，手肘留一点微屈固定住角度。",
                "呼气双臂在身前画弧线合拢，感受胸肌往中间挤。",
                "吸气顺着拉力慢慢打开双臂，放到大臂和身体差不多平齐就停。"
            ),
            notes = listOf(
                "上身前倾角度稳住，别前后来回晃身体借惯性甩配重。",
                "手往后放到和肩膀一平就够了，放太深肩膀前侧容易被扯得难受。"
            )
        ),
    )
}
