package com.palmnote.domain.util

import com.palmnote.domain.model.FitnessExercise
import com.palmnote.domain.model.FitnessPart

/**
 * 拉伸部动作（54 条），逐条移植自 OpenFitLog 的 data/exercises.js。
 *
 * 单独成文件而不是塞进一个大 object：全量动作库有 314 条、四千多行，
 * 单个类会触发 detekt 的 LargeClass；而按部位拆分后，
 * 改某一部位的动作时不需要在四千行里找位置，review 的 diff 也只落在这个文件。
 */
@Suppress("LargeClass") // 纯数据清单（每条是一个 FitnessExercise 字面量），切分只会把同一部位的动作拆散
internal object FitnessStretch {

    val items: List<FitnessExercise> = listOf(
        FitnessExercise(
            id = "1419", name = "仰卧十字转体腰腹拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "腹内外斜肌", nameEn = "Iron Cross Stretch",
            timed = true,
            cues = listOf(
                "先吸气把背立直延展开，别弓着腰直接拧。",
                "呼气顺势把胸口和肩膀慢慢转向一侧，停留 25–35 秒。",
                "每次呼气放松一点点，做完慢慢回正再换边。"
            ),
            notes = listOf(
                "幅度按自己柔韧度来，别用手硬扳着猛拧下腰。",
                "全程正常深呼吸，别憋气也别一顿一顿地弹压。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-single-straight-leg-stretch", name = "仰卧单直腿抬高腘绳肌拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "腘绳肌（大腿后侧）", nameEn = "Single Straight Leg Stretch",
            timed = true,
            cues = listOf(
                "背部尽量打直（往前俯身时从胯根往下折，不用硬弓着背去够脚尖）。",
                "呼气慢慢加深幅度或勾起脚尖，直到大腿后侧或小腿肚有舒服的酸胀感，保持 30 秒左右。",
                "均匀呼吸，做完慢慢起身。"
            ),
            notes = listOf(
                "别为了手摸到脚尖一上一下猛压，越猛弹肌肉反而绷得越紧。",
                "拉到六七分微酸就够了，不用硬压到难受。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-single-leg-stretch-bent-knee", name = "仰卧单膝抱胸臀髋松解拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "髂腰肌 / 髋屈肌", nameEn = "Single Leg Stretch (Bent Knee)",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-flexion-leg-sit-up", name = "仰卧抱膝蜷身下背拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "腹直肌", nameEn = "Flexion Leg Sit-Up Stretch",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-chin-to-chest-stretch", name = "低头颈后肌群拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "颈部肌群", nameEn = "Chin-to-Chest Stretch",
            timed = true,
            cues = listOf(
                "坐直或站稳，先把要拉那一侧的肩膀往下沉住（手可以背在身后帮着固定肩膀）。",
                "另一只手轻轻搭在头侧面，呼气慢慢把头歪向对侧，保持 25–35 秒。",
                "松手前先把头慢慢扶正，再换另一边。"
            ),
            notes = listOf(
                "手只是轻轻搭着给一点引导，千万别使劲往下掰头。",
                "保持均匀呼吸，对侧肩膀也别跟着耸起来。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-quadriceps-lying-stretch", name = "侧卧抓踝股四头肌拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "股四头肌（大腿前侧）", nameEn = "Lying Quadriceps Stretch",
            timed = true,
            cues = listOf(
                "侧躺在垫上，下面那条腿微屈垫稳，上面的手抓住同侧脚背或脚踝。",
                "先把屁股和下腹微微收紧稳住腰，再把脚后跟慢慢往屁股方向拉，大腿往后带一点点。",
                "感受大腿前侧舒服地拉开，均匀呼吸保持 30 秒后翻身换边。"
            ),
            notes = listOf(
                "拉的时候膝盖尽量朝下和另一条腿并拢，别往上翘得太高，腰也别往后反弓。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-plyo-side-lunge-stretch", name = "侧弓步动态内收肌拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "大腿内收肌", nameEn = "Plyometric Side Lunge Stretch",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "1564", name = "俯卧拉带股四头与髂腰肌拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "股四头肌（大腿前侧）", nameEn = "Hip Flexor and Quadriceps Stretch",
            timed = true,
            cues = listOf(
                "摆好姿势后，先收紧屁股和下腹把骨盆稳住，别塌腰。",
                "保持屁股收紧的状态，把胯稍微往前送一点点，马上就能拉到大腿根前侧。",
                "深呼吸保持 30 秒左右，再换另一侧。"
            ),
            notes = listOf(
                "最容易做成不收臀直接大跨步往前顶肚子，那样根本拉不到大腿根，全在挤下腰。",
                "单膝跪地时膝盖底下垫块软垫，免得硌膝盖。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-hip-extension-stretch", name = "俯撑后抬腿髋伸展激活", part = FitnessPart.STRETCH,
            equipment = "自重", target = "髂腰肌 / 髋屈肌", nameEn = "Hip Extension Stretch",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-crossover-kneeling-hip-flexor-stretch", name = "单膝跪姿髂腰肌拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "髂腰肌 / 髋屈肌", nameEn = "Crossover Kneeling Hip Flexor Stretch",
            timed = true,
            cues = listOf(
                "摆好姿势后，先收紧屁股和下腹把骨盆稳住，别塌腰。",
                "保持屁股收紧的状态，把胯稍微往前送一点点，马上就能拉到大腿根前侧。",
                "深呼吸保持 30 秒左右，再换另一侧。"
            ),
            notes = listOf(
                "最容易做成不收臀直接大跨步往前顶肚子，那样根本拉不到大腿根，全在挤下腰。",
                "单膝跪地时膝盖底下垫块软垫，免得硌膝盖。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-stairs-calf-stretch", name = "台阶悬跟小腿跟腱拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "小腿三头肌", nameEn = "Stairs Calf Stretch",
            timed = true,
            cues = listOf(
                "背部尽量打直（往前俯身时从胯根往下折，不用硬弓着背去够脚尖）。",
                "呼气慢慢加深幅度或勾起脚尖，直到大腿后侧或小腿肚有舒服的酸胀感，保持 30 秒左右。",
                "均匀呼吸，做完慢慢起身。"
            ),
            notes = listOf(
                "别为了手摸到脚尖一上一下猛压，越猛弹肌肉反而绷得越紧。",
                "拉到六七分微酸就够了，不用硬压到难受。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-hip-flexor-stretch-rear-foot-elevated", name = "后脚垫高保加利亚式髂腰肌拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "髂腰肌 / 髋屈肌", nameEn = "Rear Foot Elevated Hip Flexor Stretch",
            timed = true,
            cues = listOf(
                "摆好姿势后，先收紧屁股和下腹把骨盆稳住，别塌腰。",
                "保持屁股收紧的状态，把胯稍微往前送一点点，马上就能拉到大腿根前侧。",
                "深呼吸保持 30 秒左右，再换另一侧。"
            ),
            notes = listOf(
                "最容易做成不收臀直接大跨步往前顶肚子，那样根本拉不到大腿根，全在挤下腰。",
                "单膝跪地时膝盖底下垫块软垫，免得硌膝盖。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-kneeling-back-rotation-stretch", name = "四足跪姿胸椎旋转拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "胸椎与上背", nameEn = "Kneeling Back Rotation Stretch",
            timed = true,
            cues = listOf(
                "先吸气把背立直延展开，别弓着腰直接拧。",
                "呼气顺势把胸口和肩膀慢慢转向一侧，停留 25–35 秒。",
                "每次呼气放松一点点，做完慢慢回正再换边。"
            ),
            notes = listOf(
                "幅度按自己柔韧度来，别用手硬扳着猛拧下腰。",
                "全程正常深呼吸，别憋气也别一顿一顿地弹压。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-all-fours-squad-stretch", name = "四足跪姿青蛙开髋内收肌拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "大腿内收肌", nameEn = "All Fours Groin Stretch",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-sitting-bent-over-back-stretch", name = "坐姿俯身抱腿下背部拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "竖脊肌", nameEn = "Seated Bent Over Back Stretch",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "0690", name = "坐姿俯身腰方肌与下背拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "竖脊肌 / 下背", nameEn = "Seated Lower Back Stretch",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "1363", name = "坐姿前伸圆背脊柱拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "竖脊肌", nameEn = "Spine Stretch",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "1390", name = "坐姿勾脚尖小腿后侧拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "小腿三头肌", nameEn = "Seated Calf Stretch",
            timed = true,
            cues = listOf(
                "背部尽量打直（往前俯身时从胯根往下折，不用硬弓着背去够脚尖）。",
                "呼气慢慢加深幅度或勾起脚尖，直到大腿后侧或小腿肚有舒服的酸胀感，保持 30 秒左右。",
                "均匀呼吸，做完慢慢起身。"
            ),
            notes = listOf(
                "别为了手摸到脚尖一上一下猛压，越猛弹肌肉反而绷得越紧。",
                "拉到六七分微酸就够了，不用硬压到难受。"
            )
        ),
        FitnessExercise(
            id = "2203", name = "坐姿后撑挺胸肩前束与胸肌拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "三角肌", nameEn = "Seated Shoulder Flexor, Depressor, Retractor Stretch",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-boat-stretch", name = "坐姿抓脚V字腿后侧拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "大腿内收肌", nameEn = "Seated Boat Stretch",
            timed = true,
            cues = listOf(
                "背部尽量打直（往前俯身时从胯根往下折，不用硬弓着背去够脚尖）。",
                "呼气慢慢加深幅度或勾起脚尖，直到大腿后侧或小腿肚有舒服的酸胀感，保持 30 秒左右。",
                "均匀呼吸，做完慢慢起身。"
            ),
            notes = listOf(
                "别为了手摸到脚尖一上一下猛压，越猛弹肌肉反而绷得越紧。",
                "拉到六七分微酸就够了，不用硬压到难受。"
            )
        ),
        FitnessExercise(
            id = "1388", name = "坐姿腓骨肌与脚踝外侧拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "腓骨肌（小腿外侧）", nameEn = "Peroneals Stretch",
            timed = true,
            cues = listOf(
                "放松身体平稳呼吸，在舒服的幅度里慢慢活动关节或轻柔拉开。",
                "静态拉伸保持 20–30 秒，转圈热身就放慢速度把圆画顺。",
                "做完一边换另一边，两边次数和时间一致。"
            ),
            notes = listOf(
                "手腕脚踝这些小关节劲儿一定放轻，别猛掰硬压。",
                "转到某个角度要是咔哒响或者不舒服，就收小一点幅度绕开。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-feet-and-ankles-stretch", name = "坐姿足背与踝关节屈伸拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "小腿三头肌", nameEn = "Feet and Ankles Stretch",
            timed = true,
            cues = listOf(
                "放松身体平稳呼吸，在舒服的幅度里慢慢活动关节或轻柔拉开。",
                "静态拉伸保持 20–30 秒，转圈热身就放慢速度把圆画顺。",
                "做完一边换另一边，两边次数和时间一致。"
            ),
            notes = listOf(
                "手腕脚踝这些小关节劲儿一定放轻，别猛掰硬压。",
                "转到某个角度要是咔哒响或者不舒服，就收小一点幅度绕开。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-seated-twist-straight-arm", name = "坐姿跨腿扭转臀腰拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "腹内外斜肌", nameEn = "Seated Twist Stretch (Straight Arm)",
            timed = true,
            cues = listOf(
                "先吸气把背立直延展开，别弓着腰直接拧。",
                "呼气顺势把胸口和肩膀慢慢转向一侧，停留 25–35 秒。",
                "每次呼气放松一点点，做完慢慢回正再换边。"
            ),
            notes = listOf(
                "幅度按自己柔韧度来，别用手硬扳着猛拧下腰。",
                "全程正常深呼吸，别憋气也别一顿一顿地弹压。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-feet-and-ankles-rotation-stretch", name = "坐姿踝关节环绕活动度拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "小腿三头肌", nameEn = "Feet and Ankles Rotation Stretch",
            timed = true,
            cues = listOf(
                "放松身体平稳呼吸，在舒服的幅度里慢慢活动关节或轻柔拉开。",
                "静态拉伸保持 20–30 秒，转圈热身就放慢速度把圆画顺。",
                "做完一边换另一边，两边次数和时间一致。"
            ),
            notes = listOf(
                "手腕脚踝这些小关节劲儿一定放轻，别猛掰硬压。",
                "转到某个角度要是咔哒响或者不舒服，就收小一点幅度绕开。"
            )
        ),
        FitnessExercise(
            id = "1587", name = "坐角式分腿内收肌与背部拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "大腿内收肌", nameEn = "Seated Wide Angle Pose Sequence",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-adductor-stretch", name = "宽距侧压腿大腿内侧拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "大腿内收肌", nameEn = "Standing Adductor Stretch",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "0721", name = "手腕屈肌/伸肌对拉放松拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "前臂肌群", nameEn = "Side Wrist Pull Stretch",
            timed = true,
            cues = listOf(
                "放松身体平稳呼吸，在舒服的幅度里慢慢活动关节或轻柔拉开。",
                "静态拉伸保持 20–30 秒，转圈热身就放慢速度把圆画顺。",
                "做完一边换另一边，两边次数和时间一致。"
            ),
            notes = listOf(
                "手腕脚踝这些小关节劲儿一定放轻，别猛掰硬压。",
                "转到某个角度要是咔哒响或者不舒服，就收小一点幅度绕开。"
            )
        ),
        FitnessExercise(
            id = "1428", name = "手腕环绕活动热身", part = FitnessPart.STRETCH,
            equipment = "自重", target = "前臂肌群", nameEn = "Wrist Circles",
            timed = true,
            cues = listOf(
                "放松身体平稳呼吸，在舒服的幅度里慢慢活动关节或轻柔拉开。",
                "静态拉伸保持 20–30 秒，转圈热身就放慢速度把圆画顺。",
                "做完一边换另一边，两边次数和时间一致。"
            ),
            notes = listOf(
                "手腕脚踝这些小关节劲儿一定放轻，别猛掰硬压。",
                "转到某个角度要是咔哒响或者不舒服，就收小一点幅度绕开。"
            )
        ),
        FitnessExercise(
            id = "1259", name = "抱头屈肘过顶上胸与三头拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "胸大肌", nameEn = "Overhead Chest Stretch",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "1494", name = "束角式蝴蝶开髋拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "大腿内收肌", nameEn = "Butterfly Yoga Pose",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "0672", name = "眼镜蛇式 / 俯撑胸肩前侧拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "肱三头肌", nameEn = "Reverse Dip Stretch",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-standing-reach-up-back-rotation-stretch", name = "站姿上举转体开胸背拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "胸大肌", nameEn = "Standing Reach Up Back Rotation Stretch",
            timed = true,
            cues = listOf(
                "先吸气把背立直延展开，别弓着腰直接拧。",
                "呼气顺势把胸口和肩膀慢慢转向一侧，停留 25–35 秒。",
                "每次呼气放松一点点，做完慢慢回正再换边。"
            ),
            notes = listOf(
                "幅度按自己柔韧度来，别用手硬扳着猛拧下腰。",
                "全程正常深呼吸，别憋气也别一顿一顿地弹压。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-slopes-towards-stretch", name = "站姿举臂体侧屈背阔与侧腰拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "腹内外斜肌", nameEn = "Side Bend Stretch",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-standing-back-rotation-stretch", name = "站姿交叉胸腰旋转拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "腹内外斜肌", nameEn = "Standing Back Rotation Stretch",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-front-toe-touch", name = "站姿体前屈摸脚尖腘绳肌拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "腘绳肌（大腿后侧）", nameEn = "Front Toe Touch Stretch",
            timed = true,
            cues = listOf(
                "背部尽量打直（往前俯身时从胯根往下折，不用硬弓着背去够脚尖）。",
                "呼气慢慢加深幅度或勾起脚尖，直到大腿后侧或小腿肚有舒服的酸胀感，保持 30 秒左右。",
                "均匀呼吸，做完慢慢起身。"
            ),
            notes = listOf(
                "别为了手摸到脚尖一上一下猛压，越猛弹肌肉反而绷得越紧。",
                "拉到六七分微酸就够了，不用硬压到难受。"
            )
        ),
        FitnessExercise(
            id = "0484", name = "站姿单腿提膝抱腿拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "髂腰肌 / 髋屈肌", nameEn = "Standing Knee Raise Stretch",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "0257", name = "站姿叉腰髋关节环绕热身", part = FitnessPart.STRETCH,
            equipment = "自重", target = "髂腰肌 / 髋屈肌", nameEn = "Hip Circles Stretch",
            timed = true,
            cues = listOf(
                "放松身体平稳呼吸，在舒服的幅度里慢慢活动关节或轻柔拉开。",
                "静态拉伸保持 20–30 秒，转圈热身就放慢速度把圆画顺。",
                "做完一边换另一边，两边次数和时间一致。"
            ),
            notes = listOf(
                "手腕脚踝这些小关节劲儿一定放轻，别猛掰硬压。",
                "转到某个角度要是咔哒响或者不舒服，就收小一点幅度绕开。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-ceiling-look-stretch", name = "站姿后仰腹部与髂腰肌拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "髂腰肌 / 髋屈肌", nameEn = "Standing Hip Flexor and Abdominal Stretch",
            timed = true,
            cues = listOf(
                "摆好姿势后，先收紧屁股和下腹把骨盆稳住，别塌腰。",
                "保持屁股收紧的状态，把胯稍微往前送一点点，马上就能拉到大腿根前侧。",
                "深呼吸保持 30 秒左右，再换另一侧。"
            ),
            notes = listOf(
                "最容易做成不收臀直接大跨步往前顶肚子，那样根本拉不到大腿根，全在挤下腰。",
                "单膝跪地时膝盖底下垫块软垫，免得硌膝盖。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-standing-side-bend-bent-arm", name = "站姿屈肘体侧屈拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "腹内外斜肌", nameEn = "Standing Side Bend Stretch (Bent Arm)",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "1167", name = "站姿扩胸展肩胸大肌拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "胸大肌", nameEn = "Dynamic Chest Stretch",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-quadriceps-stretch", name = "站姿抓踝大腿前侧拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "股四头肌（大腿前侧）", nameEn = "Standing Quadriceps Stretch",
            timed = true,
            cues = listOf(
                "一手扶墙或器械立柱站稳，另一只手向后抓住同侧脚背或脚踝，两边膝盖靠拢。",
                "先收紧臀部稳住骨盆别塌腰，再慢慢把脚后跟贴向臀部。",
                "大腿前侧有温和酸胀感后保持 30 秒，再换另一条腿。"
            ),
            notes = listOf(
                "手一定要扶稳东西再拉，单脚硬站着跳来跳去根本拉不开。",
                "膝盖并拢朝正下方指，别往外撇开。"
            )
        ),
        FitnessExercise(
            id = "1405", name = "站姿抱臂拱背中背部拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "中背部 / 菱形肌", nameEn = "Middle Back Stretch",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "1511", name = "站姿搭脚腘绳肌拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "腘绳肌（大腿后侧）", nameEn = "Standing Hamstring Stretch",
            timed = true,
            cues = listOf(
                "背部尽量打直（往前俯身时从胯根往下折，不用硬弓着背去够脚尖）。",
                "呼气慢慢加深幅度或勾起脚尖，直到大腿后侧或小腿肚有舒服的酸胀感，保持 30 秒左右。",
                "均匀呼吸，做完慢慢起身。"
            ),
            notes = listOf(
                "别为了手摸到脚尖一上一下猛压，越猛弹肌肉反而绷得越紧。",
                "拉到六七分微酸就够了，不用硬压到难受。"
            )
        ),
        FitnessExercise(
            id = "0669", name = "站姿横拉手臂三角肌后束拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "三角肌后束", nameEn = "Rear Deltoid Stretch",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "0794", name = "站姿过顶侧弯腰背拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "腹内外斜肌", nameEn = "Standing Lateral Stretch",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "1403", name = "背手沉肩颈侧与上斜方肌拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "颈侧与上斜方肌", nameEn = "Neck Side Stretch",
            timed = true,
            cues = listOf(
                "坐直或站稳，先把要拉那一侧的肩膀往下沉住（手可以背在身后帮着固定肩膀）。",
                "另一只手轻轻搭在头侧面，呼气慢慢把头歪向对侧，保持 25–35 秒。",
                "松手前先把头慢慢扶正，再换另一边。"
            ),
            notes = listOf(
                "手只是轻轻搭着给一点引导，千万别使劲往下掰头。",
                "保持均匀呼吸，对侧肩膀也别跟着耸起来。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-bridge-pose-setu-bandhasana", name = "臀桥式伸展（瑜伽桥式）", part = FitnessPart.STRETCH,
            equipment = "自重", target = "臀大肌", nameEn = "Bridge Pose (Setu Bandhasana)",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "1585", name = "跑步者交叉腿体前屈后链拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "髂腰肌 / 髋屈肌", nameEn = "Runner's Stretch",
            timed = true,
            cues = listOf(
                "背部尽量打直（往前俯身时从胯根往下折，不用硬弓着背去够脚尖）。",
                "呼气慢慢加深幅度或勾起脚尖，直到大腿后侧或小腿肚有舒服的酸胀感，保持 30 秒左右。",
                "均匀呼吸，做完慢慢起身。"
            ),
            notes = listOf(
                "别为了手摸到脚尖一上一下猛压，越猛弹肌肉反而绷得越紧。",
                "拉到六七分微酸就够了，不用硬压到难受。"
            )
        ),
        FitnessExercise(
            id = "1346", name = "跪姿儿童式背阔肌拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "背阔肌", nameEn = "Kneeling Lat Stretch",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-standing-bench-calf-stretch", name = "踩凳前压小腿腓肠肌拉伸", part = FitnessPart.STRETCH,
            equipment = "自重", target = "小腿三头肌", nameEn = "Standing Bench Calf Stretch",
            timed = true,
            cues = listOf(
                "背部尽量打直（往前俯身时从胯根往下折，不用硬弓着背去够脚尖）。",
                "呼气慢慢加深幅度或勾起脚尖，直到大腿后侧或小腿肚有舒服的酸胀感，保持 30 秒左右。",
                "均匀呼吸，做完慢慢起身。"
            ),
            notes = listOf(
                "别为了手摸到脚尖一上一下猛压，越猛弹肌肉反而绷得越紧。",
                "拉到六七分微酸就够了，不用硬压到难受。"
            )
        ),
        FitnessExercise(
            id = "1599", name = "伸展带辅助坐姿小腿拉伸", part = FitnessPart.STRETCH,
            equipment = "其他", target = "小腿三头肌", nameEn = "Calf Stretch with Strap",
            timed = true,
            cues = listOf(
                "背部尽量打直（往前俯身时从胯根往下折，不用硬弓着背去够脚尖）。",
                "呼气慢慢加深幅度或勾起脚尖，直到大腿后侧或小腿肚有舒服的酸胀感，保持 30 秒左右。",
                "均匀呼吸，做完慢慢起身。"
            ),
            notes = listOf(
                "别为了手摸到脚尖一上一下猛压，越猛弹肌肉反而绷得越紧。",
                "拉到六七分微酸就够了，不用硬压到难受。"
            )
        ),
        FitnessExercise(
            id = "drv-stretching-band-warm-up-shoulder-stretch", name = "弹力带过顶绕肩热身拉伸", part = FitnessPart.STRETCH,
            equipment = "其他", target = "三角肌", nameEn = "Band Shoulder Warm-Up Stretch",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
        FitnessExercise(
            id = "1378", name = "弹力绳辅助坐姿小腿拉伸", part = FitnessPart.STRETCH,
            equipment = "其他", target = "小腿三头肌", nameEn = "Calf Stretch with Rope",
            timed = true,
            cues = listOf(
                "背部尽量打直（往前俯身时从胯根往下折，不用硬弓着背去够脚尖）。",
                "呼气慢慢加深幅度或勾起脚尖，直到大腿后侧或小腿肚有舒服的酸胀感，保持 30 秒左右。",
                "均匀呼吸，做完慢慢起身。"
            ),
            notes = listOf(
                "别为了手摸到脚尖一上一下猛压，越猛弹肌肉反而绷得越紧。",
                "拉到六七分微酸就够了，不用硬压到难受。"
            )
        ),
        FitnessExercise(
            id = "1339", name = "瑞士球后仰脊柱与胸腹拉伸", part = FitnessPart.STRETCH,
            equipment = "其他", target = "竖脊肌 / 下背", nameEn = "Exercise Ball Spinal Stretch",
            timed = true,
            cues = listOf(
                "先摆稳姿势，吸气准备，随着呼气慢慢进入拉伸角度。",
                "感受目标部位被温和拉开，保持深长均匀的呼吸 30 秒左右。",
                "时间到了慢慢收回来，别猛一下弹起。"
            ),
            notes = listOf(
                "拉伸时别憋气，也别一顿一顿地往下硬压，身体放松肌肉才拉得开。",
                "有一点酸胀感刚好，要是关节里面觉得挤着不舒服就减小幅度。"
            )
        ),
    )
}
