package com.palmnote.domain.util

import com.palmnote.domain.model.FitnessExercise
import com.palmnote.domain.model.FitnessPart

/**
 * 腿部动作（43 条），逐条移植自 OpenFitLog 的 data/exercises.js。
 *
 * 单独成文件而不是塞进一个大 object：全量动作库有 314 条、四千多行，
 * 单个类会触发 detekt 的 LargeClass；而按部位拆分后，
 * 改某一部位的动作时不需要在四千行里找位置，review 的 diff 也只落在这个文件。
 */
internal object FitnessLegs {

    val items: List<FitnessExercise> = listOf(
        FitnessExercise(
            id = "0054", name = "杠铃弓步蹲", part = FitnessPart.LEGS,
            equipment = "杠铃", target = "臀大肌", nameEn = "Barbell Lunge",
            compound = true,
            cues = listOf(
                "收紧腰腹站稳，前脚全脚掌踩实地面（重心放在脚跟和脚掌外侧）。",
                "吸气往下蹲，上身可以稍微前倾一点，前膝顺着脚尖方向走。",
                "呼气靠前腿臀腿发力蹬起来，稳住身体别左右晃。"
            ),
            notes = listOf(
                "最需要注意前膝别往里扣，蹲起全程膝盖都对准脚尖方向。",
                "刚开始站不稳可以先手扶架子，空手把动作走顺了再拿重量。"
            )
        ),
        FitnessExercise(
            id = "0116", name = "杠铃直腿硬拉", part = FitnessPart.LEGS,
            equipment = "杠铃", target = "腘绳肌（大腿后侧）", nameEn = "Barbell Straight Leg Deadlift",
            compound = true,
            cues = listOf(
                "双脚与髋同宽站稳，挺胸沉肩让杆或哑铃贴着大腿前侧，膝盖微屈固定住。",
                "吸气腰背打直，屁股直直往后推，下放到大腿后侧明显拉紧（大概在膝盖下到小腿中段）。",
                "呼气脚掌踩地，臀部往前收紧站直。"
            ),
            notes = listOf(
                "动作核心是屁股往后推，下放深度看腰背能不能一直保持平直，腰一弯就该停了。",
                "站直夹紧臀部就行，到顶别往前顶肚子反弓腰，低头抬头跟着上身角度自然走。"
            )
        ),
        FitnessExercise(
            id = "0028", name = "杠铃翻站推举（高翻实力推）", part = FitnessPart.LEGS,
            equipment = "杠铃", target = "股四头肌（大腿前侧）", nameEn = "Barbell Clean And Press",
            compound = true,
            cues = listOf(
                "双脚与髋同宽站稳，腰背打直握杠，蹬地发力顺势耸肩翻腕把杠铃接到锁骨前侧。",
                "站稳收紧臀腹，呼气把杠铃从肩前直直推过头顶。",
                "吸气先稳稳放回锁骨位置，再顺势放回起始高度。"
            ),
            notes = listOf(
                "翻起杠铃时让杆贴近身体往上走，别离身体太远往前抡，伤腰又砸手腕。",
                "推过头顶时肚子绷紧，别靠大幅后仰塌腰硬顶。"
            )
        ),
        FitnessExercise(
            id = "0042", name = "杠铃颈前深蹲", part = FitnessPart.LEGS,
            equipment = "杠铃", target = "股四头肌（大腿前侧）", nameEn = "Barbell Front Squat",
            compound = true,
            cues = listOf(
                "双脚与肩同宽或稍宽，脚尖朝外转 15°–30°；吸气把肚子绷紧，挺胸背打直。",
                "屁股和膝盖同时动往下蹲，膝盖主动顺着脚尖方向往外撑，蹲到大腿差不多平行地面。",
                "全脚掌踩实地面蹬起来，起来后再呼气。"
            ),
            notes = listOf(
                "蹲起全程膝盖都别往里扣，起身瞬间胸口和屁股一起往上走，别光抬屁股不抬上身。",
                "脚后跟一直踩死地面别踮起来，杠铃上重量记得在深蹲架护杠里练。"
            )
        ),
        FitnessExercise(
            id = "1435", name = "杠铃颈后深蹲", part = FitnessPart.LEGS,
            equipment = "杠铃", target = "股四头肌（大腿前侧）", nameEn = "Barbell Back Squat",
            compound = true,
            cues = listOf(
                "双脚与肩同宽或稍宽，脚尖朝外转 15°–30°；吸气把肚子绷紧，挺胸背打直。",
                "屁股和膝盖同时动往下蹲，膝盖主动顺着脚尖方向往外撑，蹲到大腿差不多平行地面。",
                "全脚掌踩实地面蹬起来，起来后再呼气。"
            ),
            notes = listOf(
                "蹲起全程膝盖都别往里扣，起身瞬间胸口和屁股一起往上走，别光抬屁股不抬上身。",
                "脚后跟一直踩死地面别踮起来，杠铃上重量记得在深蹲架护杠里练。"
            )
        ),
        FitnessExercise(
            id = "0343", name = "俯卧夹哑铃腿弯举", part = FitnessPart.LEGS,
            equipment = "哑铃", target = "腘绳肌（大腿后侧）", nameEn = "Dumbbell Lying Leg Curl",
            cues = listOf(
                "趴在平凳或垫上，双脚脚心夹稳一只哑铃，双手抓稳凳沿，胯部贴紧垫面。",
                "呼气弯曲膝盖把哑铃往臀部方向勾起，收紧大腿后侧停 1 秒。",
                "吸气慢慢往下放回，快到底时留一点微屈别松脚。"
            ),
            notes = listOf(
                "双脚内侧一定要夹紧哑铃盘片，选轻一点的重量并请同伴帮忙递放到脚上最稳妥。",
                "勾腿时屁股贴住凳面别撅起来，免得下背发紧。"
            )
        ),
        FitnessExercise(
            id = "1757", name = "单只哑铃直腿硬拉", part = FitnessPart.LEGS,
            equipment = "哑铃", target = "腘绳肌（大腿后侧）", nameEn = "Single Dumbbell Stiff-Leg Deadlift",
            compound = true,
            cues = listOf(
                "双脚与髋同宽站稳，挺胸沉肩让杆或哑铃贴着大腿前侧，膝盖微屈固定住。",
                "吸气腰背打直，屁股直直往后推，下放到大腿后侧明显拉紧（大概在膝盖下到小腿中段）。",
                "呼气脚掌踩地，臀部往前收紧站直。"
            ),
            notes = listOf(
                "动作核心是屁股往后推，下放深度看腰背能不能一直保持平直，腰一弯就该停了。",
                "站直夹紧臀部就行，到顶别往前顶肚子反弓腰，低头抬头跟着上身角度自然走。"
            )
        ),
        FitnessExercise(
            id = "0300", name = "哑铃传统硬拉", part = FitnessPart.LEGS,
            equipment = "哑铃", target = "臀大肌", nameEn = "Dumbbell Deadlift",
            compound = true,
            cues = listOf(
                "双脚与髋同宽站稳，挺胸沉肩让杆或哑铃贴着大腿前侧，膝盖微屈固定住。",
                "吸气腰背打直，屁股直直往后推，下放到大腿后侧明显拉紧（大概在膝盖下到小腿中段）。",
                "呼气脚掌踩地，臀部往前收紧站直。"
            ),
            notes = listOf(
                "动作核心是屁股往后推，下放深度看腰背能不能一直保持平直，腰一弯就该停了。",
                "站直夹紧臀部就行，到顶别往前顶肚子反弓腰，低头抬头跟着上身角度自然走。"
            )
        ),
        FitnessExercise(
            id = "0411", name = "哑铃单腿深蹲（单腿蹲辅助）", part = FitnessPart.LEGS,
            equipment = "哑铃", target = "臀大肌", nameEn = "Dumbbell Single Leg Squat",
            compound = true,
            cues = listOf(
                "收紧腰腹站稳，前脚全脚掌踩实地面（重心放在脚跟和脚掌外侧）。",
                "吸气往下蹲，上身可以稍微前倾一点，前膝顺着脚尖方向走。",
                "呼气靠前腿臀腿发力蹬起来，稳住身体别左右晃。"
            ),
            notes = listOf(
                "最需要注意前膝别往里扣，蹲起全程膝盖都对准脚尖方向。",
                "刚开始站不稳可以先手扶架子，空手把动作走顺了再拿重量。"
            )
        ),
        FitnessExercise(
            id = "0409", name = "哑铃单腿站姿提踵", part = FitnessPart.LEGS,
            equipment = "哑铃", target = "小腿三头肌", nameEn = "Dumbbell Single Leg Calf Raise",
            cues = listOf(
                "前脚掌踩稳踏板或垫块边缘，脚后跟悬空，手扶稳支撑保持平衡。",
                "吸气慢慢把脚后跟往下压到最低，拉开小腿和跟腱停半秒。",
                "呼气用力踮起脚尖到最高处，收紧小腿肚停 1 秒。"
            ),
            notes = listOf(
                "别上下快节奏一颠一颠地弹，那样全靠跟腱弹性省力了，慢起慢落才有效。",
                "站姿提踵膝盖自然伸直但留一点微屈，别往后顶死。"
            )
        ),
        FitnessExercise(
            id = "0336", name = "哑铃原地/行进弓步蹲", part = FitnessPart.LEGS,
            equipment = "哑铃", target = "臀大肌", nameEn = "Dumbbell Lunge",
            compound = true,
            cues = listOf(
                "收紧腰腹站稳，前脚全脚掌踩实地面（重心放在脚跟和脚掌外侧）。",
                "吸气往下蹲，上身可以稍微前倾一点，前膝顺着脚尖方向走。",
                "呼气靠前腿臀腿发力蹬起来，稳住身体别左右晃。"
            ),
            notes = listOf(
                "最需要注意前膝别往里扣，蹲起全程膝盖都对准脚尖方向。",
                "刚开始站不稳可以先手扶架子，空手把动作走顺了再拿重量。"
            )
        ),
        FitnessExercise(
            id = "0417", name = "哑铃双腿站姿提踵", part = FitnessPart.LEGS,
            equipment = "哑铃", target = "小腿三头肌", nameEn = "Dumbbell Standing Calf Raise",
            cues = listOf(
                "前脚掌踩稳踏板或垫块边缘，脚后跟悬空，手扶稳支撑保持平衡。",
                "吸气慢慢把脚后跟往下压到最低，拉开小腿和跟腱停半秒。",
                "呼气用力踮起脚尖到最高处，收紧小腿肚停 1 秒。"
            ),
            notes = listOf(
                "别上下快节奏一颠一颠地弹，那样全靠跟腱弹性省力了，慢起慢落才有效。",
                "站姿提踵膝盖自然伸直但留一点微屈，别往后顶死。"
            )
        ),
        FitnessExercise(
            id = "1379", name = "哑铃坐姿提踵", part = FitnessPart.LEGS,
            equipment = "哑铃", target = "小腿三头肌", nameEn = "Dumbbell Seated Calf Raise",
            cues = listOf(
                "前脚掌踩稳踏板或垫块边缘，脚后跟悬空，手扶稳支撑保持平衡。",
                "吸气慢慢把脚后跟往下压到最低，拉开小腿和跟腱停半秒。",
                "呼气用力踮起脚尖到最高处，收紧小腿肚停 1 秒。"
            ),
            notes = listOf(
                "别上下快节奏一颠一颠地弹，那样全靠跟腱弹性省力了，慢起慢落才有效。",
                "站姿提踵膝盖自然伸直但留一点微屈，别往后顶死。"
            )
        ),
        FitnessExercise(
            id = "new-dumbbell-sumo-squat", name = "哑铃相扑深蹲（宽距）", part = FitnessPart.LEGS,
            equipment = "哑铃", target = "臀大肌", nameEn = "Dumbbell Sumo Squat",
            compound = true,
            cues = listOf(
                "双脚与肩同宽或稍宽，脚尖朝外转 15°–30°；吸气把肚子绷紧，挺胸背打直。",
                "屁股和膝盖同时动往下蹲，膝盖主动顺着脚尖方向往外撑，蹲到大腿差不多平行地面。",
                "全脚掌踩实地面蹬起来，起来后再呼气。"
            ),
            notes = listOf(
                "蹲起全程膝盖都别往里扣，起身瞬间胸口和屁股一起往上走，别光抬屁股不抬上身。",
                "脚后跟一直踩死地面别踮起来，杠铃上重量记得在深蹲架护杠里练。"
            )
        ),
        FitnessExercise(
            id = "0413", name = "哑铃站姿深蹲", part = FitnessPart.LEGS,
            equipment = "哑铃", target = "臀大肌", nameEn = "Dumbbell Squat",
            compound = true,
            cues = listOf(
                "双脚与肩同宽或稍宽，脚尖朝外转 15°–30°；吸气把肚子绷紧，挺胸背打直。",
                "屁股和膝盖同时动往下蹲，膝盖主动顺着脚尖方向往外撑，蹲到大腿差不多平行地面。",
                "全脚掌踩实地面蹬起来，起来后再呼气。"
            ),
            notes = listOf(
                "蹲起全程膝盖都别往里扣，起身瞬间胸口和屁股一起往上走，别光抬屁股不抬上身。",
                "脚后跟一直踩死地面别踮起来，杠铃上重量记得在深蹲架护杠里练。"
            )
        ),
        FitnessExercise(
            id = "0432", name = "哑铃罗马尼亚硬拉 / 直腿硬拉", part = FitnessPart.LEGS,
            equipment = "哑铃", target = "臀大肌", nameEn = "Dumbbell Stiff Leg Deadlift",
            compound = true,
            cues = listOf(
                "双脚与髋同宽站稳，挺胸沉肩让杆或哑铃贴着大腿前侧，膝盖微屈固定住。",
                "吸气腰背打直，屁股直直往后推，下放到大腿后侧明显拉紧（大概在膝盖下到小腿中段）。",
                "呼气脚掌踩地，臀部往前收紧站直。"
            ),
            notes = listOf(
                "动作核心是屁股往后推，下放深度看腰背能不能一直保持平直，腰一弯就该停了。",
                "站直夹紧臀部就行，到顶别往前顶肚子反弓腰，低头抬头跟着上身角度自然走。"
            )
        ),
        FitnessExercise(
            id = "1760", name = "哑铃高脚杯深蹲", part = FitnessPart.LEGS,
            equipment = "哑铃", target = "股四头肌（大腿前侧）", nameEn = "Dumbbell Goblet Squat",
            compound = true,
            cues = listOf(
                "双脚与肩同宽或稍宽，脚尖朝外转 15°–30°；吸气把肚子绷紧，挺胸背打直。",
                "屁股和膝盖同时动往下蹲，膝盖主动顺着脚尖方向往外撑，蹲到大腿差不多平行地面。",
                "全脚掌踩实地面蹬起来，起来后再呼气。"
            ),
            notes = listOf(
                "蹲起全程膝盖都别往里扣，起身瞬间胸口和屁股一起往上走，别光抬屁股不抬上身。",
                "脚后跟一直踩死地面别踮起来，杠铃上重量记得在深蹲架护杠里练。"
            )
        ),
        FitnessExercise(
            id = "0738", name = "45° 倒蹬机脚尖提踵", part = FitnessPart.LEGS,
            equipment = "固定器械", target = "小腿三头肌", nameEn = "Sled 45 Degree Calf Press",
            cues = listOf(
                "前脚掌踩稳踏板或垫块边缘，脚后跟悬空，手扶稳支撑保持平衡。",
                "吸气慢慢把脚后跟往下压到最低，拉开小腿和跟腱停半秒。",
                "呼气用力踮起脚尖到最高处，收紧小腿肚停 1 秒。"
            ),
            notes = listOf(
                "别上下快节奏一颠一颠地弹，那样全靠跟腱弹性省力了，慢起慢落才有效。",
                "站姿提踵膝盖自然伸直但留一点微屈，别往后顶死。"
            )
        ),
        FitnessExercise(
            id = "0740", name = "45° 倒蹬腿举", part = FitnessPart.LEGS,
            equipment = "固定器械", target = "股四头肌（大腿前侧）", nameEn = "Sled 45 Degree Wide Leg Press",
            compound = true,
            cues = listOf(
                "屁股和下背紧紧贴住靠垫，双脚与肩同宽踩在踏板中间偏上，膝盖对准脚尖。",
                "松开安全扣，吸气慢慢下放踏板到大小腿约呈 90°，保证屁股和下背一直贴在垫子上。",
                "呼气全脚掌发力蹬起，到顶膝盖一定留一点微屈。"
            ),
            notes = listOf(
                "推到顶千万别把膝盖完全蹬直锁死，大重量下锁死膝盖非常危险。",
                "下放太深要是屁股跟着往上卷离靠垫，压力全在腰椎上，宁可少放一点；练完先确认安全扣挂稳再松脚。"
            )
        ),
        FitnessExercise(
            id = "0586", name = "俯卧器械腿弯举", part = FitnessPart.LEGS,
            equipment = "固定器械", target = "腘绳肌（大腿后侧）", nameEn = "Lever Lying Leg Curl",
            cues = listOf(
                "调好器械位置让膝盖对准转轴，滚垫卡在脚后跟上方、小腿肚下沿，胯部贴紧垫面。",
                "呼气发力弯腿把滚垫勾到底，收紧大腿后侧停 1 秒。",
                "吸气慢慢放回原位，到底留一点微屈别猛松劲。"
            ),
            notes = listOf(
                "俯卧勾腿时屁股别往上撅，一撅屁股下背就会跟着发紧。",
                "放回去的时候慢一点，别让配重带着膝盖猛弹直。"
            )
        ),
        FitnessExercise(
            id = "0743", name = "哈克深蹲机深蹲", part = FitnessPart.LEGS,
            equipment = "固定器械", target = "臀大肌", nameEn = "Sled Hack Squat",
            compound = true,
            cues = listOf(
                "双脚与肩同宽或稍宽，脚尖朝外转 15°–30°；吸气把肚子绷紧，挺胸背打直。",
                "屁股和膝盖同时动往下蹲，膝盖主动顺着脚尖方向往外撑，蹲到大腿差不多平行地面。",
                "全脚掌踩实地面蹬起来，起来后再呼气。"
            ),
            notes = listOf(
                "蹲起全程膝盖都别往里扣，起身瞬间胸口和屁股一起往上走，别光抬屁股不抬上身。",
                "脚后跟一直踩死地面别踮起来，杠铃上重量记得在深蹲架护杠里练。"
            )
        ),
        FitnessExercise(
            id = "0605", name = "固定器械站姿提踵", part = FitnessPart.LEGS,
            equipment = "固定器械", target = "小腿三头肌", nameEn = "Lever Standing Calf Raise",
            cues = listOf(
                "前脚掌踩稳踏板或垫块边缘，脚后跟悬空，手扶稳支撑保持平衡。",
                "吸气慢慢把脚后跟往下压到最低，拉开小腿和跟腱停半秒。",
                "呼气用力踮起脚尖到最高处，收紧小腿肚停 1 秒。"
            ),
            notes = listOf(
                "别上下快节奏一颠一颠地弹，那样全靠跟腱弹性省力了，慢起慢落才有效。",
                "站姿提踵膝盖自然伸直但留一点微屈，别往后顶死。"
            )
        ),
        FitnessExercise(
            id = "0594", name = "坐姿器械提踵", part = FitnessPart.LEGS,
            equipment = "固定器械", target = "小腿三头肌", nameEn = "Lever Seated Calf Raise",
            cues = listOf(
                "前脚掌踩稳踏板或垫块边缘，脚后跟悬空，手扶稳支撑保持平衡。",
                "吸气慢慢把脚后跟往下压到最低，拉开小腿和跟腱停半秒。",
                "呼气用力踮起脚尖到最高处，收紧小腿肚停 1 秒。"
            ),
            notes = listOf(
                "别上下快节奏一颠一颠地弹，那样全靠跟腱弹性省力了，慢起慢落才有效。",
                "站姿提踵膝盖自然伸直但留一点微屈，别往后顶死。"
            )
        ),
        FitnessExercise(
            id = "0585", name = "坐姿器械腿屈伸", part = FitnessPart.LEGS,
            equipment = "固定器械", target = "股四头肌（大腿前侧）", nameEn = "Lever Leg Extension",
            cues = listOf(
                "调好靠背和滚垫，让膝盖侧面正好对准器械转轴，滚垫卡在脚背上方的小腿下端，双手抓紧两边把手坐稳。",
                "呼气大腿前侧发力平稳踢直小腿，到顶绷紧停 1 秒。",
                "吸气用 2–3 秒慢慢放下来。"
            ),
            notes = listOf(
                "别屁股离开坐垫借力猛踢猛放，动作太猛膝盖前侧容易不舒服。",
                "膝盖一定要和器械转轴对齐，位置偏了膝盖容易别着劲。"
            )
        ),
        FitnessExercise(
            id = "0599", name = "坐姿器械腿弯举", part = FitnessPart.LEGS,
            equipment = "固定器械", target = "腘绳肌（大腿后侧）", nameEn = "Lever Seated Leg Curl",
            cues = listOf(
                "调好器械位置让膝盖对准转轴，滚垫卡在脚后跟上方、小腿肚下沿，胯部贴紧垫面。",
                "呼气发力弯腿把滚垫勾到底，收紧大腿后侧停 1 秒。",
                "吸气慢慢放回原位，到底留一点微屈别猛松劲。"
            ),
            notes = listOf(
                "俯卧勾腿时屁股别往上撅，一撅屁股下背就会跟着发紧。",
                "放回去的时候慢一点，别让配重带着膝盖猛弹直。"
            )
        ),
        FitnessExercise(
            id = "0598", name = "坐姿器械髋内收（大腿内侧）", part = FitnessPart.LEGS,
            equipment = "固定器械", target = "大腿内收肌", nameEn = "Lever Seated Hip Adduction",
            cues = listOf(
                "后背贴稳靠垫，起始张开幅度调到自己舒服的位置就行，不用硬掰到最大。",
                "呼气大腿内侧发力往中间合拢，到顶停 1 秒。",
                "吸气控制着慢慢打开，别突然松劲。"
            ),
            notes = listOf(
                "重量别一下子挂太重，打开到底如果突然泄力容易拉到大腿根。",
                "做的时候屁股和后背一直贴稳座椅。"
            )
        ),
        FitnessExercise(
            id = "2611", name = "水平蹬腿机腿举", part = FitnessPart.LEGS,
            equipment = "固定器械", target = "股四头肌（大腿前侧）", nameEn = "Lever Horizontal Leg Press",
            compound = true,
            cues = listOf(
                "屁股和下背紧紧贴住靠垫，双脚与肩同宽踩在踏板中间偏上，膝盖对准脚尖。",
                "松开安全扣，吸气慢慢下放踏板到大小腿约呈 90°，保证屁股和下背一直贴在垫子上。",
                "呼气全脚掌发力蹬起，到顶膝盖一定留一点微屈。"
            ),
            notes = listOf(
                "推到顶千万别把膝盖完全蹬直锁死，大重量下锁死膝盖非常危险。",
                "下放太深要是屁股跟着往上卷离靠垫，压力全在腰椎上，宁可少放一点；练完先确认安全扣挂稳再松脚。"
            )
        ),
        FitnessExercise(
            id = "drv-close-feet-leg-press", name = "窄距倒蹬腿举（偏股四外侧）", part = FitnessPart.LEGS,
            equipment = "固定器械", target = "股四头肌（大腿前侧）", nameEn = "Close Feet Leg Press",
            compound = true,
            cues = listOf(
                "屁股和下背紧紧贴住靠垫，双脚与肩同宽踩在踏板中间偏上，膝盖对准脚尖。",
                "松开安全扣，吸气慢慢下放踏板到大小腿约呈 90°，保证屁股和下背一直贴在垫子上。",
                "呼气全脚掌发力蹬起，到顶膝盖一定留一点微屈。"
            ),
            notes = listOf(
                "推到顶千万别把膝盖完全蹬直锁死，大重量下锁死膝盖非常危险。",
                "下放太深要是屁股跟着往上卷离靠垫，压力全在腰椎上，宁可少放一点；练完先确认安全扣挂稳再松脚。"
            )
        ),
        FitnessExercise(
            id = "0582", name = "跪姿单腿器械腿弯举", part = FitnessPart.LEGS,
            equipment = "固定器械", target = "腘绳肌（大腿后侧）", nameEn = "Lever Kneeling Leg Curl",
            cues = listOf(
                "调好器械位置让膝盖对准转轴，滚垫卡在脚后跟上方、小腿肚下沿，胯部贴紧垫面。",
                "呼气发力弯腿把滚垫勾到底，收紧大腿后侧停 1 秒。",
                "吸气慢慢放回原位，到底留一点微屈别猛松劲。"
            ),
            notes = listOf(
                "俯卧勾腿时屁股别往上撅，一撅屁股下背就会跟着发紧。",
                "放回去的时候慢一点，别让配重带着膝盖猛弹直。"
            )
        ),
        FitnessExercise(
            id = "0748", name = "史密斯机仰卧蹬腿", part = FitnessPart.LEGS,
            equipment = "史密斯机", target = "股四头肌（大腿前侧）", nameEn = "Smith Machine Leg Press",
            cues = listOf(
                "屁股和下背紧紧贴住靠垫，双脚与肩同宽踩在踏板中间偏上，膝盖对准脚尖。",
                "松开安全扣，吸气慢慢下放踏板到大小腿约呈 90°，保证屁股和下背一直贴在垫子上。",
                "呼气全脚掌发力蹬起，到顶膝盖一定留一点微屈。"
            ),
            notes = listOf(
                "推到顶千万别把膝盖完全蹬直锁死，大重量下锁死膝盖非常危险。",
                "下放太深要是屁股跟着往上卷离靠垫，压力全在腰椎上，宁可少放一点；练完先确认安全扣挂稳再松脚。"
            )
        ),
        FitnessExercise(
            id = "1393", name = "史密斯机站姿提踵", part = FitnessPart.LEGS,
            equipment = "史密斯机", target = "小腿三头肌", nameEn = "Smith Machine Calf Raise",
            cues = listOf(
                "前脚掌踩稳踏板或垫块边缘，脚后跟悬空，手扶稳支撑保持平衡。",
                "吸气慢慢把脚后跟往下压到最低，拉开小腿和跟腱停半秒。",
                "呼气用力踮起脚尖到最高处，收紧小腿肚停 1 秒。"
            ),
            notes = listOf(
                "别上下快节奏一颠一颠地弹，那样全靠跟腱弹性省力了，慢起慢落才有效。",
                "站姿提踵膝盖自然伸直但留一点微屈，别往后顶死。"
            )
        ),
        FitnessExercise(
            id = "0750", name = "史密斯机靠前椅式深蹲", part = FitnessPart.LEGS,
            equipment = "史密斯机", target = "股四头肌（大腿前侧）", nameEn = "Smith Chair Squat",
            compound = true,
            cues = listOf(
                "双脚与肩同宽或稍宽，脚尖朝外转 15°–30°；吸气把肚子绷紧，挺胸背打直。",
                "屁股和膝盖同时动往下蹲，膝盖主动顺着脚尖方向往外撑，蹲到大腿差不多平行地面。",
                "全脚掌踩实地面蹬起来，起来后再呼气。"
            ),
            notes = listOf(
                "蹲起全程膝盖都别往里扣，起身瞬间胸口和屁股一起往上走，别光抬屁股不抬上身。",
                "脚后跟一直踩死地面别踮起来，杠铃上重量记得在深蹲架护杠里练。"
            )
        ),
        FitnessExercise(
            id = "0284", name = "俯身骑人提踵（驴式提踵）", part = FitnessPart.LEGS,
            equipment = "自重", target = "小腿三头肌", nameEn = "Donkey Calf Raise",
            cues = listOf(
                "前脚掌踩稳踏板或垫块边缘，脚后跟悬空，手扶稳支撑保持平衡。",
                "吸气慢慢把脚后跟往下压到最低，拉开小腿和跟腱停半秒。",
                "呼气用力踮起脚尖到最高处，收紧小腿肚停 1 秒。"
            ),
            notes = listOf(
                "别上下快节奏一颠一颠地弹，那样全靠跟腱弹性省力了，慢起慢落才有效。",
                "站姿提踵膝盖自然伸直但留一点微屈，别往后顶死。"
            )
        ),
        FitnessExercise(
            id = "drv-squat", name = "徒手深蹲", part = FitnessPart.LEGS,
            equipment = "自重", target = "股四头肌（大腿前侧）", nameEn = "Squat",
            compound = true,
            cues = listOf(
                "双脚与肩同宽或稍宽，脚尖朝外转 15°–30°；吸气把肚子绷紧，挺胸背打直。",
                "屁股和膝盖同时动往下蹲，膝盖主动顺着脚尖方向往外撑，蹲到大腿差不多平行地面。",
                "全脚掌踩实地面蹬起来，起来后再呼气。"
            ),
            notes = listOf(
                "蹲起全程膝盖都别往里扣，起身瞬间胸口和屁股一起往上走，别光抬屁股不抬上身。",
                "脚后跟一直踩死地面别踮起来，杠铃上重量记得在深蹲架护杠里练。"
            )
        ),
        FitnessExercise(
            id = "drv-jump-step-up", name = "跳箱交替蹬阶跳", part = FitnessPart.LEGS,
            equipment = "自重", target = "股四头肌（大腿前侧）", nameEn = "Jump Step-Up",
            cues = listOf(
                "收紧腰腹站稳，前脚全脚掌踩实地面（重心放在脚跟和脚掌外侧）。",
                "吸气往下蹲，上身可以稍微前倾一点，前膝顺着脚尖方向走。",
                "呼气靠前腿臀腿发力蹬起来，稳住身体别左右晃。"
            ),
            notes = listOf(
                "最需要注意前膝别往里扣，蹲起全程膝盖都对准脚尖方向。",
                "刚开始站不稳可以先手扶架子，空手把动作走顺了再拿重量。"
            )
        ),
        FitnessExercise(
            id = "0976", name = "弹力带俯卧腿弯举", part = FitnessPart.LEGS,
            equipment = "其他", target = "腘绳肌（大腿后侧）", nameEn = "Band Prone Leg Curl",
            cues = listOf(
                "把弹力带一端固定在低处，另一端套在脚踝上，俯卧趴稳在垫上。",
                "呼气弯腿把脚后跟往臀部方向勾起，收紧大腿后侧停 1 秒。",
                "吸气顶住弹力带的拉力慢慢放回。"
            ),
            notes = listOf(
                "起始位置稍微往外挪一点，保证腿伸直时弹力带也有张力。",
                "趴稳别撅屁股借力。"
            )
        ),
        FitnessExercise(
            id = "0980", name = "弹力带坐姿腿屈伸", part = FitnessPart.LEGS,
            equipment = "其他", target = "股四头肌（大腿前侧）", nameEn = "Band Seated Leg Extension",
            cues = listOf(
                "调好靠背和滚垫，让膝盖侧面正好对准器械转轴，滚垫卡在脚背上方的小腿下端，双手抓紧两边把手坐稳。",
                "呼气大腿前侧发力平稳踢直小腿，到顶绷紧停 1 秒。",
                "吸气用 2–3 秒慢慢放下来。"
            ),
            notes = listOf(
                "别屁股离开坐垫借力猛踢猛放，动作太猛膝盖前侧容易不舒服。",
                "膝盖一定要和器械转轴对齐，位置偏了膝盖容易别着劲。"
            )
        ),
        FitnessExercise(
            id = "0988", name = "弹力带站姿单腿弯举", part = FitnessPart.LEGS,
            equipment = "其他", target = "腘绳肌（大腿后侧）", nameEn = "Band Standing Leg Curl",
            cues = listOf(
                "双脚踩稳或套稳弹力带，手扶墙或架子站稳，两边大腿并齐不动。",
                "呼气单侧向后弯小腿把脚后跟勾向臀部，停 1 秒。",
                "吸气控制着慢慢放下，做完一侧换另一侧。"
            ),
            notes = listOf(
                "勾腿时大腿保持垂直别往前抬，上身也别跟着前倾借力。"
            )
        ),
        FitnessExercise(
            id = "0999", name = "弹力带站姿提踵", part = FitnessPart.LEGS,
            equipment = "其他", target = "小腿三头肌", nameEn = "Band Standing Calf Raise",
            cues = listOf(
                "前脚掌踩稳踏板或垫块边缘，脚后跟悬空，手扶稳支撑保持平衡。",
                "吸气慢慢把脚后跟往下压到最低，拉开小腿和跟腱停半秒。",
                "呼气用力踮起脚尖到最高处，收紧小腿肚停 1 秒。"
            ),
            notes = listOf(
                "别上下快节奏一颠一颠地弹，那样全靠跟腱弹性省力了，慢起慢落才有效。",
                "站姿提踵膝盖自然伸直但留一点微屈，别往后顶死。"
            )
        ),
        FitnessExercise(
            id = "drv-band-hip-adduction", name = "弹力带站姿髋内收", part = FitnessPart.LEGS,
            equipment = "其他", target = "大腿内收肌", nameEn = "Band Hip Adduction",
            cues = listOf(
                "后背贴稳靠垫，起始张开幅度调到自己舒服的位置就行，不用硬掰到最大。",
                "呼气大腿内侧发力往中间合拢，到顶停 1 秒。",
                "吸气控制着慢慢打开，别突然松劲。"
            ),
            notes = listOf(
                "重量别一下子挂太重，打开到底如果突然泄力容易拉到大腿根。",
                "做的时候屁股和后背一直贴稳座椅。"
            )
        ),
        FitnessExercise(
            id = "0353", name = "瑞士球仰卧勾腿弯举", part = FitnessPart.LEGS,
            equipment = "其他", target = "腘绳肌（大腿后侧）", nameEn = "Stability Ball Leg Curl",
            cues = listOf(
                "仰卧在垫上双手放身体两侧撑稳，双脚脚后跟搭在瑞士球顶上，先把臀部抬起让身体成直线。",
                "呼气保持胯部不往下掉，双脚勾着球往屁股方向拉进来，大腿后侧会非常吃劲。",
                "吸气慢慢把腿伸直把球推出去，全程臀部悬空。"
            ),
            notes = listOf(
                "拉球时如果屁股掉回地面就省力了，觉得太难可以先只做臀桥抬起再慢慢练勾球。",
                "大腿后侧容易抽筋的话先减小幅度，慢慢适应。"
            )
        ),
        FitnessExercise(
            id = "3639", name = "瑞士球屈膝仰卧转体", part = FitnessPart.LEGS,
            equipment = "其他", target = "腹内外斜肌", nameEn = "Bent Knee Lying Twist on Stability Ball",
            cues = listOf(
                "仰卧在垫上双手扶稳地面，小腿搭在瑞士球上并夹稳，下背贴实地面。",
                "吸气控制双腿带着球慢慢倒向一侧，对侧肩膀始终贴住地面不翘起。",
                "呼气用腹部两侧发力把球拉回正中间，再换另一侧。"
            ),
            notes = listOf(
                "往旁边倒的幅度以两边肩膀都不离地为准，倒太深容易拧着下腰。",
                "全程慢放慢收，别靠惯性左右乱甩。"
            )
        ),
        FitnessExercise(
            id = "0851", name = "负重西西深蹲（Sissy Squat）", part = FitnessPart.LEGS,
            equipment = "其他", target = "股四头肌（大腿前侧）", nameEn = "Weighted Sissy Squat",
            compound = true,
            cues = listOf(
                "一手扶稳立柱，收紧腹臀让大腿到肩膀成一条直线。",
                "吸气踮起脚尖，膝盖往前送、上身同步往后倾，把负荷集中在大腿前侧。",
                "在可控深度停住，呼气大腿前侧发力拉回站直。"
            ),
            notes = listOf(
                "这个动作对膝盖压力大，膝盖平时不舒服的话直接换普通深蹲或腿屈伸。",
                "先空手扶稳少放一点深度，千万别突然泄力蹲到底。"
            )
        ),
    )
}
