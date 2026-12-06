package com.palmnote.domain.util

import com.palmnote.domain.model.FitnessExercise
import com.palmnote.domain.model.FitnessPart

/**
 * 核心部动作（49 条），逐条移植自 OpenFitLog 的 data/exercises.js。
 *
 * 单独成文件而不是塞进一个大 object：全量动作库有 314 条、四千多行，
 * 单个类会触发 detekt 的 LargeClass；而按部位拆分后，
 * 改某一部位的动作时不需要在四千行里找位置，review 的 diff 也只落在这个文件。
 */
@Suppress("LargeClass") // 纯数据清单（每条是一个 FitnessExercise 字面量），切分只会把同一部位的动作拆散
internal object FitnessCore {

    val items: List<FitnessExercise> = listOf(
        FitnessExercise(
            id = "0562", name = "杠铃杆端站姿左右转体（Landmine 180）", part = FitnessPart.CORE,
            equipment = "杠铃", target = "腹肌核心", nameEn = "Landmine 180",
            cues = listOf(
                "站稳或坐直，收紧腰腹，背部打直别驼背。",
                "呼气用腹部两侧带动上身平稳转动（侧屈动作则向一侧弯下再拉起）。",
                "吸气慢慢回到中间位置，动作保持匀速。"
            ),
            notes = listOf(
                "转体时让胸口和肩膀一起转，别锁死胯部只拿腰去猛拧。",
                "做哑铃体侧屈只单手拿一只哑铃就够了，两手都拿会互相抵消。"
            )
        ),
        FitnessExercise(
            id = "0407", name = "哑铃单侧负重体侧屈", part = FitnessPart.CORE,
            equipment = "哑铃", target = "腹肌核心", nameEn = "Dumbbell Side Bend",
            cues = listOf(
                "站稳或坐直，收紧腰腹，背部打直别驼背。",
                "呼气用腹部两侧带动上身平稳转动（侧屈动作则向一侧弯下再拉起）。",
                "吸气慢慢回到中间位置，动作保持匀速。"
            ),
            notes = listOf(
                "转体时让胸口和肩膀一起转，别锁死胯部只拿腰去猛拧。",
                "做哑铃体侧屈只单手拿一只哑铃就够了，两手都拿会互相抵消。"
            )
        ),
        FitnessExercise(
            id = "0777", name = "哑铃站姿钟摆转体（Spell Caster）", part = FitnessPart.CORE,
            equipment = "哑铃", target = "腹肌核心", nameEn = "Spell Caster",
            cues = listOf(
                "站稳或坐直，收紧腰腹，背部打直别驼背。",
                "呼气用腹部两侧带动上身平稳转动（侧屈动作则向一侧弯下再拉起）。",
                "吸气慢慢回到中间位置，动作保持匀速。"
            ),
            notes = listOf(
                "转体时让胸口和肩膀一起转，别锁死胯部只拿腰去猛拧。",
                "做哑铃体侧屈只单手拿一只哑铃就够了，两手都拿会互相抵消。"
            )
        ),
        FitnessExercise(
            id = "0230", name = "龙门架站姿斜向转体上拉", part = FitnessPart.CORE,
            equipment = "绳索", target = "腹肌核心", nameEn = "Cable Standing Lift",
            cues = listOf(
                "站稳或坐直，收紧腰腹，背部打直别驼背。",
                "呼气用腹部两侧带动上身平稳转动（侧屈动作则向一侧弯下再拉起）。",
                "吸气慢慢回到中间位置，动作保持匀速。"
            ),
            notes = listOf(
                "转体时让胸口和肩膀一起转，别锁死胯部只拿腰去猛拧。",
                "做哑铃体侧屈只单手拿一只哑铃就够了，两手都拿会互相抵消。"
            )
        ),
        FitnessExercise(
            id = "0862", name = "龙门架站姿斜向转体（伐木）", part = FitnessPart.CORE,
            equipment = "绳索", target = "腹肌核心", nameEn = "Cable Twist (up-down)",
            cues = listOf(
                "站稳或坐直，收紧腰腹，背部打直别驼背。",
                "呼气用腹部两侧带动上身平稳转动（侧屈动作则向一侧弯下再拉起）。",
                "吸气慢慢回到中间位置，动作保持匀速。"
            ),
            notes = listOf(
                "转体时让胸口和肩膀一起转，别锁死胯部只拿腰去猛拧。",
                "做哑铃体侧屈只单手拿一只哑铃就够了，两手都拿会互相抵消。"
            )
        ),
        FitnessExercise(
            id = "0226", name = "龙门架站姿绳索卷腹", part = FitnessPart.CORE,
            equipment = "绳索", target = "腹肌核心", nameEn = "Cable Standing Crunch",
            cues = listOf(
                "背对或面对龙门架站稳，双手把绳把固定在头侧或锁骨旁，收紧臀部锁住胯部不动。",
                "呼气像鞠躬时把胸口往肚脐方向卷曲，用腹肌对抗绳索拉力往下收紧，停半秒。",
                "吸气顶住拉力一节节慢慢直起上身。"
            ),
            notes = listOf(
                "手臂只是固定绳把的挂钩，别用手往下硬拉绳子。",
                "动作是把上背往下卷圆，不是直着腰做鞠躬。"
            )
        ),
        FitnessExercise(
            id = "0175", name = "龙门架跪姿绳索卷腹", part = FitnessPart.CORE,
            equipment = "绳索", target = "腹肌核心", nameEn = "Cable Kneeling Crunch",
            cues = listOf(
                "双膝跪在软垫上，双手抓紧绳把贴在耳朵两侧固定不动，大腿和地面保持垂直。",
                "呼气把胸口往膝盖/肚脐方向往下卷圆，腹肌用力收紧停 1 秒。",
                "吸气控制配重慢慢抬起上身还原。"
            ),
            notes = listOf(
                "屁股别一上一下往脚后跟坐，胯部定住不动，只卷上半身才能练到腹肌。",
                "双手固定在头侧别动，别靠胳膊往下拽绳子。"
            )
        ),
        FitnessExercise(
            id = "1452", name = "坐姿器械卷腹", part = FitnessPart.CORE,
            equipment = "固定器械", target = "腹直肌", nameEn = "Lever Seated Crunch",
            cues = listOf(
                "坐稳在卷腹机上，双脚卡稳，双手抓好握把或贴好胸垫。",
                "呼气腹肌发力把胸口往下腹方向卷近，到最紧处停 1 秒。",
                "吸气慢慢放回，快到底时留一点劲别让配重片撞到底。"
            ),
            notes = listOf(
                "重点是胸椎往下卷曲收短腹肌，别靠手臂硬往下掰把手。",
                "配重选能慢速做满 12–15 次的重量，效果比大重量猛砸好得多。"
            )
        ),
        FitnessExercise(
            id = "drv-45-degree-bycicle-twisting-crunch", name = "45° 空中单车转体卷腹", part = FitnessPart.CORE,
            equipment = "自重", target = "腹内外斜肌", nameEn = "45-Degree Bicycle Twisting Crunch",
            cues = listOf(
                "站稳或坐直，收紧腰腹，背部打直别驼背。",
                "呼气用腹部两侧带动上身平稳转动（侧屈动作则向一侧弯下再拉起）。",
                "吸气慢慢回到中间位置，动作保持匀速。"
            ),
            notes = listOf(
                "转体时让胸口和肩膀一起转，别锁死胯部只拿腰去猛拧。",
                "做哑铃体侧屈只单手拿一只哑铃就够了，两手都拿会互相抵消。"
            )
        ),
        FitnessExercise(
            id = "0325", name = "下斜凳仰卧举腿卷臀", part = FitnessPart.CORE,
            equipment = "自重", target = "腹直肌", nameEn = "Incline Leg Hip Raise",
            cues = listOf(
                "先收紧肚子（躺着做时把下背贴死垫子，别留空隙）。",
                "呼气下腹发力带动双腿往上抬，到最高处把屁股尾骨稍微往上卷起一点，下腹才真正吃上劲。",
                "吸气慢慢放腿，感觉下背快要离开垫子前就停住起下一次。"
            ),
            notes = listOf(
                "光直着抬腿不卷骨盆、或者下放时腰拱起来悬空，基本全是胯根在发力，做完还容易腰酸。",
                "觉得难可以把膝盖弯一点减轻难度；吊在单杠上做时别前后晃荡借力。"
            )
        ),
        FitnessExercise(
            id = "drv-leg-raise-hip-lift", name = "仰卧举腿顶髋下腹训练", part = FitnessPart.CORE,
            equipment = "自重", target = "腹直肌", nameEn = "Leg Raise with Hip Lift",
            cues = listOf(
                "先收紧肚子（躺着做时把下背贴死垫子，别留空隙）。",
                "呼气下腹发力带动双腿往上抬，到最高处把屁股尾骨稍微往上卷起一点，下腹才真正吃上劲。",
                "吸气慢慢放腿，感觉下背快要离开垫子前就停住起下一次。"
            ),
            notes = listOf(
                "光直着抬腿不卷骨盆、或者下放时腰拱起来悬空，基本全是胯根在发力，做完还容易腰酸。",
                "觉得难可以把膝盖弯一点减轻难度；吊在单杠上做时别前后晃荡借力。"
            )
        ),
        FitnessExercise(
            id = "0985", name = "仰卧交替肘触膝转体卷腹", part = FitnessPart.CORE,
            equipment = "自重", target = "腹内外斜肌", nameEn = "Twisting Crunch",
            cues = listOf(
                "站稳或坐直，收紧腰腹，背部打直别驼背。",
                "呼气用腹部两侧带动上身平稳转动（侧屈动作则向一侧弯下再拉起）。",
                "吸气慢慢回到中间位置，动作保持匀速。"
            ),
            notes = listOf(
                "转体时让胸口和肩膀一起转，别锁死胯部只拿腰去猛拧。",
                "做哑铃体侧屈只单手拿一只哑铃就够了，两手都拿会互相抵消。"
            )
        ),
        FitnessExercise(
            id = "drv-lying-scissor-kick-female", name = "仰卧剪刀腿交替摆动", part = FitnessPart.CORE,
            equipment = "自重", target = "髂腰肌 / 髋屈肌", nameEn = "Lying Scissor Kick",
            cues = listOf(
                "先收紧肚子（躺着做时把下背贴死垫子，别留空隙）。",
                "呼气下腹发力带动双腿往上抬，到最高处把屁股尾骨稍微往上卷起一点，下腹才真正吃上劲。",
                "吸气慢慢放腿，感觉下背快要离开垫子前就停住起下一次。"
            ),
            notes = listOf(
                "光直着抬腿不卷骨盆、或者下放时腰拱起来悬空，基本全是胯根在发力，做完还容易腰酸。",
                "觉得难可以把膝盖弯一点减轻难度；吊在单杠上做时别前后晃荡借力。"
            )
        ),
        FitnessExercise(
            id = "drv-chest-lift-with-rotation", name = "仰卧抬胸转体卷腹", part = FitnessPart.CORE,
            equipment = "自重", target = "腹直肌", nameEn = "Chest Lift with Rotation",
            cues = listOf(
                "站稳或坐直，收紧腰腹，背部打直别驼背。",
                "呼气用腹部两侧带动上身平稳转动（侧屈动作则向一侧弯下再拉起）。",
                "吸气慢慢回到中间位置，动作保持匀速。"
            ),
            notes = listOf(
                "转体时让胸口和肩膀一起转，别锁死胯部只拿腰去猛拧。",
                "做哑铃体侧屈只单手拿一只哑铃就够了，两手都拿会互相抵消。"
            )
        ),
        FitnessExercise(
            id = "0600", name = "仰卧抬腿卷腹", part = FitnessPart.CORE,
            equipment = "自重", target = "腹直肌", nameEn = "Leg Raise Crunch",
            cues = listOf(
                "先收紧肚子（躺着做时把下背贴死垫子，别留空隙）。",
                "呼气下腹发力带动双腿往上抬，到最高处把屁股尾骨稍微往上卷起一点，下腹才真正吃上劲。",
                "吸气慢慢放腿，感觉下背快要离开垫子前就停住起下一次。"
            ),
            notes = listOf(
                "光直着抬腿不卷骨盆、或者下放时腰拱起来悬空，基本全是胯根在发力，做完还容易腰酸。",
                "觉得难可以把膝盖弯一点减轻难度；吊在单杠上做时别前后晃荡借力。"
            )
        ),
        FitnessExercise(
            id = "drv-v-up", name = "仰卧直腿 V 字两头起", part = FitnessPart.CORE,
            equipment = "自重", target = "腹直肌", nameEn = "V-Up",
            cues = listOf(
                "躺下屈膝踩稳地面，下巴微收，双手轻轻放在耳边或胸前。",
                "呼气想着把胸口往肚脐方向卷，让肩胛骨离开垫面就行，收紧腹肌停半秒。",
                "吸气把上背一节节慢放回垫子，头别彻底砸在地上松劲。"
            ),
            notes = listOf(
                "手千万别抱着后脑勺使劲掰脖子，做完脖子酸基本都是因为手在拉头。",
                "把上背卷起来腹肌就已经发力了，不用整个上身直挺挺坐起来。"
            )
        ),
        FitnessExercise(
            id = "drv-crunch-straight-leg-up", name = "仰卧竖腿触踝卷腹", part = FitnessPart.CORE,
            equipment = "自重", target = "腹直肌", nameEn = "Straight-Leg Up Crunch",
            cues = listOf(
                "躺下屈膝踩稳地面，下巴微收，双手轻轻放在耳边或胸前。",
                "呼气想着把胸口往肚脐方向卷，让肩胛骨离开垫面就行，收紧腹肌停半秒。",
                "吸气把上背一节节慢放回垫子，头别彻底砸在地上松劲。"
            ),
            notes = listOf(
                "手千万别抱着后脑勺使劲掰脖子，做完脖子酸基本都是因为手在拉头。",
                "把上背卷起来腹肌就已经发力了，不用整个上身直挺挺坐起来。"
            )
        ),
        FitnessExercise(
            id = "0705", name = "侧平板支撑（Side Plank）", part = FitnessPart.CORE,
            equipment = "自重", target = "腹内外斜肌", nameEn = "Side Plank",
            timed = true,
            cues = listOf(
                "手肘正好撑在肩膀正下方，双脚踩稳（侧平板就单肘撑地把身体侧立起来）。",
                "收紧肚子、夹紧屁股、大腿绷直，让头、背、臀、腿保持一条直线。",
                "正常均匀呼吸，别憋气。"
            ),
            notes = listOf(
                "撑到后面要是开始塌腰掉肚子、下背发酸，就直接停下来歇会儿，硬凑秒数也是拿腰硬扛。",
                "别低头垂着脖子，肩膀也别塌下去。"
            )
        ),
        FitnessExercise(
            id = "0796", name = "健腹轮站姿/跪姿前推", part = FitnessPart.CORE,
            equipment = "自重", target = "腹直肌", nameEn = "Standing Wheel Rollout",
            cues = listOf(
                "新手先从双膝跪垫开始，双手握轮放在肩下，先微含胸、夹臀收腹把腰锁稳。",
                "吸气保持肚子绷紧，量力往前慢慢推出去，能稳住多远就推多远，不用强求贴地。",
                "呼气靠腹肌发力把身体拉回来。"
            ),
            notes = listOf(
                "推出去的时候一旦塌腰掉肚子就马上收小距离，塌着腰硬推非常伤下背。",
                "拉回来时靠肚子往里收，别一屁股先往脚后跟坐回去省力。"
            )
        ),
        FitnessExercise(
            id = "drv-jack-split-crunches", name = "分腿折叠卷腹", part = FitnessPart.CORE,
            equipment = "自重", target = "腹直肌", nameEn = "Jackknife Split Crunch",
            cues = listOf(
                "躺下屈膝踩稳地面，下巴微收，双手轻轻放在耳边或胸前。",
                "呼气想着把胸口往肚脐方向卷，让肩胛骨离开垫面就行，收紧腹肌停半秒。",
                "吸气把上背一节节慢放回垫子，头别彻底砸在地上松劲。"
            ),
            notes = listOf(
                "手千万别抱着后脑勺使劲掰脖子，做完脖子酸基本都是因为手在拉头。",
                "把上背卷起来腹肌就已经发力了，不用整个上身直挺挺坐起来。"
            )
        ),
        FitnessExercise(
            id = "0474", name = "单杠悬垂直腿上举", part = FitnessPart.CORE,
            equipment = "自重", target = "腹直肌", nameEn = "Hanging Straight Leg Raise",
            cues = listOf(
                "先收紧肚子（躺着做时把下背贴死垫子，别留空隙）。",
                "呼气下腹发力带动双腿往上抬，到最高处把屁股尾骨稍微往上卷起一点，下腹才真正吃上劲。",
                "吸气慢慢放腿，感觉下背快要离开垫子前就停住起下一次。"
            ),
            notes = listOf(
                "光直着抬腿不卷骨盆、或者下放时腰拱起来悬空，基本全是胯根在发力，做完还容易腰酸。",
                "觉得难可以把膝盖弯一点减轻难度；吊在单杠上做时别前后晃荡借力。"
            )
        ),
        FitnessExercise(
            id = "drv-crunch-on-bench", name = "卧推凳仰卧卷腹", part = FitnessPart.CORE,
            equipment = "自重", target = "腹直肌", nameEn = "Bench Crunch",
            cues = listOf(
                "躺下屈膝踩稳地面，下巴微收，双手轻轻放在耳边或胸前。",
                "呼气想着把胸口往肚脐方向卷，让肩胛骨离开垫面就行，收紧腹肌停半秒。",
                "吸气把上背一节节慢放回垫子，头别彻底砸在地上松劲。"
            ),
            notes = listOf(
                "手千万别抱着后脑勺使劲掰脖子，做完脖子酸基本都是因为手在拉头。",
                "把上背卷起来腹肌就已经发力了，不用整个上身直挺挺坐起来。"
            )
        ),
        FitnessExercise(
            id = "1011", name = "坐姿直臂脊柱扭转核心训练", part = FitnessPart.CORE,
            equipment = "自重", target = "腹内外斜肌", nameEn = "Seated Straight Arm Twist",
            cues = listOf(
                "躺下屈膝踩稳地面，下巴微收，双手轻轻放在耳边或胸前。",
                "呼气想着把胸口往肚脐方向卷，让肩胛骨离开垫面就行，收紧腹肌停半秒。",
                "吸气把上背一节节慢放回垫子，头别彻底砸在地上松劲。"
            ),
            notes = listOf(
                "手千万别抱着后脑勺使劲掰脖子，做完脖子酸基本都是因为手在拉头。",
                "把上背卷起来腹肌就已经发力了，不用整个上身直挺挺坐起来。"
            )
        ),
        FitnessExercise(
            id = "0981", name = "垫上仰卧两头起", part = FitnessPart.CORE,
            equipment = "自重", target = "腹直肌", nameEn = "Jackknife Floor",
            cues = listOf(
                "躺下屈膝踩稳地面，下巴微收，双手轻轻放在耳边或胸前。",
                "呼气想着把胸口往肚脐方向卷，让肩胛骨离开垫面就行，收紧腹肌停半秒。",
                "吸气把上背一节节慢放回垫子，头别彻底砸在地上松劲。"
            ),
            notes = listOf(
                "手千万别抱着后脑勺使劲掰脖子，做完脖子酸基本都是因为手在拉头。",
                "把上背卷起来腹肌就已经发力了，不用整个上身直挺挺坐起来。"
            )
        ),
        FitnessExercise(
            id = "0865", name = "垫上仰卧屈膝/抬腿", part = FitnessPart.CORE,
            equipment = "自重", target = "腹直肌", nameEn = "Lying Leg Raise",
            cues = listOf(
                "先收紧肚子（躺着做时把下背贴死垫子，别留空隙）。",
                "呼气下腹发力带动双腿往上抬，到最高处把屁股尾骨稍微往上卷起一点，下腹才真正吃上劲。",
                "吸气慢慢放腿，感觉下背快要离开垫子前就停住起下一次。"
            ),
            notes = listOf(
                "光直着抬腿不卷骨盆、或者下放时腰拱起来悬空，基本全是胯根在发力，做完还容易腰酸。",
                "觉得难可以把膝盖弯一点减轻难度；吊在单杠上做时别前后晃荡借力。"
            )
        ),
        FitnessExercise(
            id = "1002", name = "垫上仰卧直腿抬腿", part = FitnessPart.CORE,
            equipment = "自重", target = "髂腰肌 / 髋屈肌", nameEn = "Lying Straight Leg Raise",
            cues = listOf(
                "先收紧肚子（躺着做时把下背贴死垫子，别留空隙）。",
                "呼气下腹发力带动双腿往上抬，到最高处把屁股尾骨稍微往上卷起一点，下腹才真正吃上劲。",
                "吸气慢慢放腿，感觉下背快要离开垫子前就停住起下一次。"
            ),
            notes = listOf(
                "光直着抬腿不卷骨盆、或者下放时腰拱起来悬空，基本全是胯根在发力，做完还容易腰酸。",
                "觉得难可以把膝盖弯一点减轻难度；吊在单杠上做时别前后晃荡借力。"
            )
        ),
        FitnessExercise(
            id = "0872", name = "垫上反向卷腹", part = FitnessPart.CORE,
            equipment = "自重", target = "腹直肌", nameEn = "Reverse Crunch",
            cues = listOf(
                "躺下屈膝踩稳地面，下巴微收，双手轻轻放在耳边或胸前。",
                "呼气想着把胸口往肚脐方向卷，让肩胛骨离开垫面就行，收紧腹肌停半秒。",
                "吸气把上背一节节慢放回垫子，头别彻底砸在地上松劲。"
            ),
            notes = listOf(
                "手千万别抱着后脑勺使劲掰脖子，做完脖子酸基本都是因为手在拉头。",
                "把上背卷起来腹肌就已经发力了，不用整个上身直挺挺坐起来。"
            )
        ),
        FitnessExercise(
            id = "0274", name = "垫上基础卷腹", part = FitnessPart.CORE,
            equipment = "自重", target = "腹直肌", nameEn = "Floor Crunch",
            cues = listOf(
                "躺下屈膝踩稳地面，下巴微收，双手轻轻放在耳边或胸前。",
                "呼气想着把胸口往肚脐方向卷，让肩胛骨离开垫面就行，收紧腹肌停半秒。",
                "吸气把上背一节节慢放回垫子，头别彻底砸在地上松劲。"
            ),
            notes = listOf(
                "手千万别抱着后脑勺使劲掰脖子，做完脖子酸基本都是因为手在拉头。",
                "把上背卷起来腹肌就已经发力了，不用整个上身直挺挺坐起来。"
            )
        ),
        FitnessExercise(
            id = "1764", name = "悬垂屈膝/举腿卷盆", part = FitnessPart.CORE,
            equipment = "自重", target = "腹肌核心", nameEn = "Hanging Leg Hip Raise",
            cues = listOf(
                "先收紧肚子（躺着做时把下背贴死垫子，别留空隙）。",
                "呼气下腹发力带动双腿往上抬，到最高处把屁股尾骨稍微往上卷起一点，下腹才真正吃上劲。",
                "吸气慢慢放腿，感觉下背快要离开垫子前就停住起下一次。"
            ),
            notes = listOf(
                "光直着抬腿不卷骨盆、或者下放时腰拱起来悬空，基本全是胯根在发力，做完还容易腰酸。",
                "觉得难可以把膝盖弯一点减轻难度；吊在单杠上做时别前后晃荡借力。"
            )
        ),
        FitnessExercise(
            id = "drv-corkscrew-pilates", name = "普拉提仰卧双腿画圈核心训练", part = FitnessPart.CORE,
            equipment = "自重", target = "腹直肌", nameEn = "Pilates Corkscrew",
            cues = listOf(
                "先收紧肚子（躺着做时把下背贴死垫子，别留空隙）。",
                "呼气下腹发力带动双腿往上抬，到最高处把屁股尾骨稍微往上卷起一点，下腹才真正吃上劲。",
                "吸气慢慢放腿，感觉下背快要离开垫子前就停住起下一次。"
            ),
            notes = listOf(
                "光直着抬腿不卷骨盆、或者下放时腰拱起来悬空，基本全是胯根在发力，做完还容易腰酸。",
                "觉得难可以把膝盖弯一点减轻难度；吊在单杠上做时别前后晃荡借力。"
            )
        ),
        FitnessExercise(
            id = "drv-jackknife-pilates", name = "普拉提折叠两头起", part = FitnessPart.CORE,
            equipment = "自重", target = "腹直肌", nameEn = "Jackknife",
            cues = listOf(
                "躺下屈膝踩稳地面，下巴微收，双手轻轻放在耳边或胸前。",
                "呼气想着把胸口往肚脐方向卷，让肩胛骨离开垫面就行，收紧腹肌停半秒。",
                "吸气把上背一节节慢放回垫子，头别彻底砸在地上松劲。"
            ),
            notes = listOf(
                "手千万别抱着后脑勺使劲掰脖子，做完脖子酸基本都是因为手在拉头。",
                "把上背卷起来腹肌就已经发力了，不用整个上身直挺挺坐起来。"
            )
        ),
        FitnessExercise(
            id = "drv-hundred-pilates", name = "普拉提百次拍击核心激活", part = FitnessPart.CORE,
            equipment = "自重", target = "腹直肌", nameEn = "Pilates Hundred",
            cues = listOf(
                "躺下屈膝踩稳地面，下巴微收，双手轻轻放在耳边或胸前。",
                "呼气想着把胸口往肚脐方向卷，让肩胛骨离开垫面就行，收紧腹肌停半秒。",
                "吸气把上背一节节慢放回垫子，头别彻底砸在地上松劲。"
            ),
            notes = listOf(
                "手千万别抱着后脑勺使劲掰脖子，做完脖子酸基本都是因为手在拉头。",
                "把上背卷起来腹肌就已经发力了，不用整个上身直挺挺坐起来。"
            )
        ),
        FitnessExercise(
            id = "drv-sit-ups", name = "标准仰卧起坐", part = FitnessPart.CORE,
            equipment = "自重", target = "腹直肌", nameEn = "Sit-Up",
            cues = listOf(
                "躺下屈膝踩稳地面，下巴微收，双手轻轻放在耳边或胸前。",
                "呼气想着把胸口往肚脐方向卷，让肩胛骨离开垫面就行，收紧腹肌停半秒。",
                "吸气把上背一节节慢放回垫子，头别彻底砸在地上松劲。"
            ),
            notes = listOf(
                "手千万别抱着后脑勺使劲掰脖子，做完脖子酸基本都是因为手在拉头。",
                "把上背卷起来腹肌就已经发力了，不用整个上身直挺挺坐起来。"
            )
        ),
        FitnessExercise(
            id = "0826", name = "肘托垂直举腿（罗马椅/船长椅）", part = FitnessPart.CORE,
            equipment = "自重", target = "腹肌核心", nameEn = "Vertical Leg Raise (on parallel bars)",
            cues = listOf(
                "先收紧肚子（躺着做时把下背贴死垫子，别留空隙）。",
                "呼气下腹发力带动双腿往上抬，到最高处把屁股尾骨稍微往上卷起一点，下腹才真正吃上劲。",
                "吸气慢慢放腿，感觉下背快要离开垫子前就停住起下一次。"
            ),
            notes = listOf(
                "光直着抬腿不卷骨盆、或者下放时腰拱起来悬空，基本全是胯根在发力，做完还容易腰酸。",
                "觉得难可以把膝盖弯一点减轻难度；吊在单杠上做时别前后晃荡借力。"
            )
        ),
        FitnessExercise(
            id = "0464", name = "肘撑平板支撑（Plank）", part = FitnessPart.CORE,
            equipment = "自重", target = "腹直肌", nameEn = "Front Plank",
            timed = true,
            cues = listOf(
                "手肘正好撑在肩膀正下方，双脚踩稳（侧平板就单肘撑地把身体侧立起来）。",
                "收紧肚子、夹紧屁股、大腿绷直，让头、背、臀、腿保持一条直线。",
                "正常均匀呼吸，别憋气。"
            ),
            notes = listOf(
                "撑到后面要是开始塌腰掉肚子、下背发酸，就直接停下来歇会儿，硬凑秒数也是拿腰硬扛。",
                "别低头垂着脖子，肩膀也别塌下去。"
            )
        ),
        FitnessExercise(
            id = "drv-band-decline-sit-ups", name = "弹力带抗阻下斜仰卧起坐", part = FitnessPart.CORE,
            equipment = "其他", target = "腹直肌", nameEn = "Band Resisted Decline Sit-Up",
            cues = listOf(
                "躺下屈膝踩稳地面，下巴微收，双手轻轻放在耳边或胸前。",
                "呼气想着把胸口往肚脐方向卷，让肩胛骨离开垫面就行，收紧腹肌停半秒。",
                "吸气把上背一节节慢放回垫子，头别彻底砸在地上松劲。"
            ),
            notes = listOf(
                "手千万别抱着后脑勺使劲掰脖子，做完脖子酸基本都是因为手在拉头。",
                "把上背卷起来腹肌就已经发力了，不用整个上身直挺挺坐起来。"
            )
        ),
        FitnessExercise(
            id = "0002", name = "弹力带站姿体侧屈", part = FitnessPart.CORE,
            equipment = "其他", target = "腹内外斜肌", nameEn = "Band Side Bend",
            cues = listOf(
                "站稳或坐直，收紧腰腹，背部打直别驼背。",
                "呼气用腹部两侧带动上身平稳转动（侧屈动作则向一侧弯下再拉起）。",
                "吸气慢慢回到中间位置，动作保持匀速。"
            ),
            notes = listOf(
                "转体时让胸口和肩膀一起转，别锁死胯部只拿腰去猛拧。",
                "做哑铃体侧屈只单手拿一只哑铃就够了，两手都拿会互相抵消。"
            )
        ),
        FitnessExercise(
            id = "1005", name = "弹力带站姿卷腹", part = FitnessPart.CORE,
            equipment = "其他", target = "腹肌核心", nameEn = "Band Standing Crunch",
            cues = listOf(
                "把弹力带固定在高处，站稳双手抓带贴在胸前或头侧。",
                "呼气稳住下半身，腹肌发力把胸口往下卷缩，停半秒。",
                "吸气顶住弹力带回弹力慢慢立起还原。"
            ),
            notes = listOf(
                "把上背卷曲起来收腹，别直着腰往下撅屁股。"
            )
        ),
        FitnessExercise(
            id = "1408", name = "弹力带站姿斜向伐木上举", part = FitnessPart.CORE,
            equipment = "其他", target = "腹内外斜肌", nameEn = "Band Standing Lift",
            cues = listOf(
                "站稳或坐直，收紧腰腹，背部打直别驼背。",
                "呼气用腹部两侧带动上身平稳转动（侧屈动作则向一侧弯下再拉起）。",
                "吸气慢慢回到中间位置，动作保持匀速。"
            ),
            notes = listOf(
                "转体时让胸口和肩膀一起转，别锁死胯部只拿腰去猛拧。",
                "做哑铃体侧屈只单手拿一只哑铃就够了，两手都拿会互相抵消。"
            )
        ),
        FitnessExercise(
            id = "0846", name = "手持杠铃片俄罗斯转体", part = FitnessPart.CORE,
            equipment = "其他", target = "腹内外斜肌", nameEn = "Weighted Lying Twist",
            cues = listOf(
                "站稳或坐直，收紧腰腹，背部打直别驼背。",
                "呼气用腹部两侧带动上身平稳转动（侧屈动作则向一侧弯下再拉起）。",
                "吸气慢慢回到中间位置，动作保持匀速。"
            ),
            notes = listOf(
                "转体时让胸口和肩膀一起转，别锁死胯部只拿腰去猛拧。",
                "做哑铃体侧屈只单手拿一只哑铃就够了，两手都拿会互相抵消。"
            )
        ),
        FitnessExercise(
            id = "1338", name = "瑞士球仰卧起坐", part = FitnessPart.CORE,
            equipment = "其他", target = "腹直肌", nameEn = "Exercise Ball Sit-Up",
            cues = listOf(
                "躺下屈膝踩稳地面，下巴微收，双手轻轻放在耳边或胸前。",
                "呼气想着把胸口往肚脐方向卷，让肩胛骨离开垫面就行，收紧腹肌停半秒。",
                "吸气把上背一节节慢放回垫子，头别彻底砸在地上松劲。"
            ),
            notes = listOf(
                "手千万别抱着后脑勺使劲掰脖子，做完脖子酸基本都是因为手在拉头。",
                "把上背卷起来腹肌就已经发力了，不用整个上身直挺挺坐起来。"
            )
        ),
        FitnessExercise(
            id = "0850", name = "瑞士球侧卧体侧屈", part = FitnessPart.CORE,
            equipment = "其他", target = "腹内外斜肌", nameEn = "Side Bend on Stability Ball",
            cues = listOf(
                "站稳或坐直，收紧腰腹，背部打直别驼背。",
                "呼气用腹部两侧带动上身平稳转动（侧屈动作则向一侧弯下再拉起）。",
                "吸气慢慢回到中间位置，动作保持匀速。"
            ),
            notes = listOf(
                "转体时让胸口和肩膀一起转，别锁死胯部只拿腰去猛拧。",
                "做哑铃体侧屈只单手拿一只哑铃就够了，两手都拿会互相抵消。"
            )
        ),
        FitnessExercise(
            id = "0849", name = "瑞士球坐姿转体", part = FitnessPart.CORE,
            equipment = "其他", target = "腹内外斜肌", nameEn = "Seated Twist on Stability Ball",
            cues = listOf(
                "站稳或坐直，收紧腰腹，背部打直别驼背。",
                "呼气用腹部两侧带动上身平稳转动（侧屈动作则向一侧弯下再拉起）。",
                "吸气慢慢回到中间位置，动作保持匀速。"
            ),
            notes = listOf(
                "转体时让胸口和肩膀一起转，别锁死胯部只拿腰去猛拧。",
                "做哑铃体侧屈只单手拿一只哑铃就够了，两手都拿会互相抵消。"
            )
        ),
        FitnessExercise(
            id = "drv-lying-hip-lift-on-stability-ball", name = "瑞士球搭脚仰卧臀桥", part = FitnessPart.CORE,
            equipment = "其他", target = "臀大肌", nameEn = "Lying Hip Lift on Stability Ball",
            cues = listOf(
                "仰卧在垫上双手放身体两侧撑稳，双脚搭在瑞士球上。",
                "呼气脚后跟压稳球面，把臀部往上顶起到身体成一条直线，夹紧臀部停 1 秒。",
                "吸气稳住球别乱滚，慢慢把臀部放回垫面。"
            ),
            notes = listOf(
                "球面会晃，动作放慢一点，双手掌心贴地帮着稳住身体。",
                "顶到和膝盖成直线就行，别过度挺肚子反弓腰。"
            )
        ),
        FitnessExercise(
            id = "0271", name = "瑞士球搭腿卷腹", part = FitnessPart.CORE,
            equipment = "其他", target = "腹直肌", nameEn = "Stability Ball Leg Elevated Crunch",
            cues = listOf(
                "躺下屈膝踩稳地面，下巴微收，双手轻轻放在耳边或胸前。",
                "呼气想着把胸口往肚脐方向卷，让肩胛骨离开垫面就行，收紧腹肌停半秒。",
                "吸气把上背一节节慢放回垫子，头别彻底砸在地上松劲。"
            ),
            notes = listOf(
                "手千万别抱着后脑勺使劲掰脖子，做完脖子酸基本都是因为手在拉头。",
                "把上背卷起来腹肌就已经发力了，不用整个上身直挺挺坐起来。"
            )
        ),
        FitnessExercise(
            id = "0211", name = "瑞士球直臂俄罗斯转体", part = FitnessPart.CORE,
            equipment = "其他", target = "腹内外斜肌", nameEn = "Russian Twist on Stability Ball (Arms Straight)",
            cues = listOf(
                "站稳或坐直，收紧腰腹，背部打直别驼背。",
                "呼气用腹部两侧带动上身平稳转动（侧屈动作则向一侧弯下再拉起）。",
                "吸气慢慢回到中间位置，动作保持匀速。"
            ),
            notes = listOf(
                "转体时让胸口和肩膀一起转，别锁死胯部只拿腰去猛拧。",
                "做哑铃体侧屈只单手拿一只哑铃就够了，两手都拿会互相抵消。"
            )
        ),
        FitnessExercise(
            id = "0640", name = "实心球靠墙仰卧起坐抛投", part = FitnessPart.CORE,
            equipment = "其他", target = "腹直肌", nameEn = "Medicine Ball Wall Sit-Up",
            cues = listOf(
                "躺下屈膝踩稳地面，下巴微收，双手轻轻放在耳边或胸前。",
                "呼气想着把胸口往肚脐方向卷，让肩胛骨离开垫面就行，收紧腹肌停半秒。",
                "吸气把上背一节节慢放回垫子，头别彻底砸在地上松劲。"
            ),
            notes = listOf(
                "手千万别抱着后脑勺使劲掰脖子，做完脖子酸基本都是因为手在拉头。",
                "把上背卷起来腹肌就已经发力了，不用整个上身直挺挺坐起来。"
            )
        ),
        FitnessExercise(
            id = "drv-otis-ups", name = "负重仰卧直臂推起卷腹（Otis-Up）", part = FitnessPart.CORE,
            equipment = "其他", target = "腹直肌", nameEn = "Otis-Up",
            cues = listOf(
                "躺下屈膝踩稳地面，下巴微收，双手轻轻放在耳边或胸前。",
                "呼气想着把胸口往肚脐方向卷，让肩胛骨离开垫面就行，收紧腹肌停半秒。",
                "吸气把上背一节节慢放回垫子，头别彻底砸在地上松劲。"
            ),
            notes = listOf(
                "手千万别抱着后脑勺使劲掰脖子，做完脖子酸基本都是因为手在拉头。",
                "把上背卷起来腹肌就已经发力了，不用整个上身直挺挺坐起来。"
            )
        ),
        FitnessExercise(
            id = "0832", name = "负重屈伸腿卷腹", part = FitnessPart.CORE,
            equipment = "其他", target = "腹直肌", nameEn = "Weighted Leg Extension Crunch",
            cues = listOf(
                "躺下屈膝踩稳地面，下巴微收，双手轻轻放在耳边或胸前。",
                "呼气想着把胸口往肚脐方向卷，让肩胛骨离开垫面就行，收紧腹肌停半秒。",
                "吸气把上背一节节慢放回垫子，头别彻底砸在地上松劲。"
            ),
            notes = listOf(
                "手千万别抱着后脑勺使劲掰脖子，做完脖子酸基本都是因为手在拉头。",
                "把上背卷起来腹肌就已经发力了，不用整个上身直挺挺坐起来。"
            )
        ),
    )
}
