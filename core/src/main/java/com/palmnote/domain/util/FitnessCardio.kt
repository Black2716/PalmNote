package com.palmnote.domain.util

import com.palmnote.domain.model.FitnessExercise
import com.palmnote.domain.model.FitnessPart

/**
 * 心肺部动作（10 条），逐条移植自 OpenFitLog 的 data/exercises.js。
 *
 * 单独成文件而不是塞进一个大 object：全量动作库有 314 条、四千多行，
 * 单个类会触发 detekt 的 LargeClass；而按部位拆分后，
 * 改某一部位的动作时不需要在四千行里找位置，review 的 diff 也只落在这个文件。
 */
internal object FitnessCardio {

    val items: List<FitnessExercise> = listOf(
        FitnessExercise(
            id = "drv-cardio-exercises-machines", name = "健身房有氧器械综合训练", part = FitnessPart.CARDIO,
            equipment = "固定器械", target = "心肺耐力", nameEn = "Cardio Machine Workouts",
            timed = true,
            cues = listOf(
                "开头先用低阻力或慢速度热身 2–3 分钟，把心率和关节活动开。",
                "中间保持腰腹微收、呼吸均匀，脚步落地轻一点。",
                "结束前留 1–2 分钟慢慢降速缓一缓，等机器停稳再下来。"
            ),
            notes = listOf(
                "用跑步机、椭圆机或爬楼机时别整个人趴在扶手上弯腰拖着走，既伤腰也没效果。",
                "刚跑完心率高的时候别马上蹲下或坐着不动，慢走两分钟让心率平缓下来。"
            )
        ),
        FitnessExercise(
            id = "2138", name = "动感单车 / 健身车有氧", part = FitnessPart.CARDIO,
            equipment = "固定器械", target = "心肺耐力", nameEn = "Stationary Bike",
            timed = true,
            cues = listOf(
                "开头先用低阻力或慢速度热身 2–3 分钟，把心率和关节活动开。",
                "中间保持腰腹微收、呼吸均匀，脚步落地轻一点。",
                "结束前留 1–2 分钟慢慢降速缓一缓，等机器停稳再下来。"
            ),
            notes = listOf(
                "用跑步机、椭圆机或爬楼机时别整个人趴在扶手上弯腰拖着走，既伤腰也没效果。",
                "刚跑完心率高的时候别马上蹲下或坐着不动，慢走两分钟让心率平缓下来。"
            )
        ),
        FitnessExercise(
            id = "2141", name = "椭圆机有氧训练", part = FitnessPart.CARDIO,
            equipment = "固定器械", target = "心肺耐力", nameEn = "Elliptical Trainer",
            timed = true,
            cues = listOf(
                "开头先用低阻力或慢速度热身 2–3 分钟，把心率和关节活动开。",
                "中间保持腰腹微收、呼吸均匀，脚步落地轻一点。",
                "结束前留 1–2 分钟慢慢降速缓一缓，等机器停稳再下来。"
            ),
            notes = listOf(
                "用跑步机、椭圆机或爬楼机时别整个人趴在扶手上弯腰拖着走，既伤腰也没效果。",
                "刚跑完心率高的时候别马上蹲下或坐着不动，慢走两分钟让心率平缓下来。"
            )
        ),
        FitnessExercise(
            id = "drv-treadmill-running", name = "跑步机快走 / 慢跑", part = FitnessPart.CARDIO,
            equipment = "固定器械", target = "心肺耐力", nameEn = "Treadmill Running",
            timed = true,
            cues = listOf(
                "开头先用低阻力或慢速度热身 2–3 分钟，把心率和关节活动开。",
                "中间保持腰腹微收、呼吸均匀，脚步落地轻一点。",
                "结束前留 1–2 分钟慢慢降速缓一缓，等机器停稳再下来。"
            ),
            notes = listOf(
                "用跑步机、椭圆机或爬楼机时别整个人趴在扶手上弯腰拖着走，既伤腰也没效果。",
                "刚跑完心率高的时候别马上蹲下或坐着不动，慢走两分钟让心率平缓下来。"
            )
        ),
        FitnessExercise(
            id = "drv-walk-wave-machine", name = "踏步登山波浪机有氧", part = FitnessPart.CARDIO,
            equipment = "固定器械", target = "心肺耐力", nameEn = "Walk Wave Machine",
            timed = true,
            cues = listOf(
                "开头先用低阻力或慢速度热身 2–3 分钟，把心率和关节活动开。",
                "中间保持腰腹微收、呼吸均匀，脚步落地轻一点。",
                "结束前留 1–2 分钟慢慢降速缓一缓，等机器停稳再下来。"
            ),
            notes = listOf(
                "用跑步机、椭圆机或爬楼机时别整个人趴在扶手上弯腰拖着走，既伤腰也没效果。",
                "刚跑完心率高的时候别马上蹲下或坐着不动，慢走两分钟让心率平缓下来。"
            )
        ),
        FitnessExercise(
            id = "new-low-impact-jumping-jack", name = "开合跳", part = FitnessPart.CARDIO,
            equipment = "自重", target = "全身协调心肺", nameEn = "Jumping Jack",
            timed = true,
            cues = listOf(
                "开头先用低阻力或慢速度热身 2–3 分钟，把心率和关节活动开。",
                "中间保持腰腹微收、呼吸均匀，脚步落地轻一点。",
                "结束前留 1–2 分钟慢慢降速缓一缓，等机器停稳再下来。"
            ),
            notes = listOf(
                "用跑步机、椭圆机或爬楼机时别整个人趴在扶手上弯腰拖着走，既伤腰也没效果。",
                "刚跑完心率高的时候别马上蹲下或坐着不动，慢走两分钟让心率平缓下来。"
            )
        ),
        FitnessExercise(
            id = "drv-cardio-exercises", name = "徒手原地有氧律动", part = FitnessPart.CARDIO,
            equipment = "自重", target = "心肺耐力", nameEn = "Cardio Exercise",
            timed = true,
            cues = listOf(
                "开头先用低阻力或慢速度热身 2–3 分钟，把心率和关节活动开。",
                "中间保持腰腹微收、呼吸均匀，脚步落地轻一点。",
                "结束前留 1–2 分钟慢慢降速缓一缓，等机器停稳再下来。"
            ),
            notes = listOf(
                "用跑步机、椭圆机或爬楼机时别整个人趴在扶手上弯腰拖着走，既伤腰也没效果。",
                "刚跑完心率高的时候别马上蹲下或坐着不动，慢走两分钟让心率平缓下来。"
            )
        ),
        FitnessExercise(
            id = "drv-running", name = "户外 / 室内跑步", part = FitnessPart.CARDIO,
            equipment = "自重", target = "心肺耐力", nameEn = "Running",
            timed = true,
            cues = listOf(
                "开头先用低阻力或慢速度热身 2–3 分钟，把心率和关节活动开。",
                "中间保持腰腹微收、呼吸均匀，脚步落地轻一点。",
                "结束前留 1–2 分钟慢慢降速缓一缓，等机器停稳再下来。"
            ),
            notes = listOf(
                "用跑步机、椭圆机或爬楼机时别整个人趴在扶手上弯腰拖着走，既伤腰也没效果。",
                "刚跑完心率高的时候别马上蹲下或坐着不动，慢走两分钟让心率平缓下来。"
            )
        ),
        FitnessExercise(
            id = "1160", name = "波比跳（Burpee）", part = FitnessPart.CARDIO,
            equipment = "自重", target = "心肺耐力", nameEn = "Burpee",
            timed = true,
            cues = listOf(
                "开头先用低阻力或慢速度热身 2–3 分钟，把心率和关节活动开。",
                "中间保持腰腹微收、呼吸均匀，脚步落地轻一点。",
                "结束前留 1–2 分钟慢慢降速缓一缓，等机器停稳再下来。"
            ),
            notes = listOf(
                "用跑步机、椭圆机或爬楼机时别整个人趴在扶手上弯腰拖着走，既伤腰也没效果。",
                "刚跑完心率高的时候别马上蹲下或坐着不动，慢走两分钟让心率平缓下来。"
            )
        ),
        FitnessExercise(
            id = "2612", name = "跳绳有氧", part = FitnessPart.CARDIO,
            equipment = "其他", target = "心肺耐力", nameEn = "Jump Rope",
            timed = true,
            cues = listOf(
                "开头先用低阻力或慢速度热身 2–3 分钟，把心率和关节活动开。",
                "中间保持腰腹微收、呼吸均匀，脚步落地轻一点。",
                "结束前留 1–2 分钟慢慢降速缓一缓，等机器停稳再下来。"
            ),
            notes = listOf(
                "用跑步机、椭圆机或爬楼机时别整个人趴在扶手上弯腰拖着走，既伤腰也没效果。",
                "刚跑完心率高的时候别马上蹲下或坐着不动，慢走两分钟让心率平缓下来。"
            )
        ),
    )
}
