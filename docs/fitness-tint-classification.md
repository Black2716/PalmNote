# ModuleFitness 用法分类清单

**用途**：深色主题下，只有「压在深色底上的文字与图标」需要提亮成 `fitnessTint()`；
实心色块、描边、进度条、圆点继续用 `ModuleFitness` —— 色块不承担文字对比度，
提亮反而会让它与上面的白色图标/文字对比变差。

**测量依据**：`#5C7A52` 在深色底 `#121212` 上对比度 **3.89:1**，低于 WCAG 正文线 4.5:1；
`fitnessTint()`（向白色 lerp 0.3 = `#8DA286`）为 **6.82:1**。

统计口径：`grep -rn 'ModuleFitness' app/src/main/java/com/palmnote/ui/fitness/ | wc -l` = 109 行，
扣掉 17 行 `import` 与 2 行已替换处的注释引用，**实际使用 90 处**：
**55 处需要 `fitnessTint()`，35 处保持 `ModuleFitness`**。

---

## A. 需要 fitnessTint()（文字 / 图标，55 处）

| 文件 | 行 | 内容 |
|---|---|---|
| ExerciseDetailScreen.kt | 101 | 顶栏标题 |
| ExerciseDetailScreen.kt | 259 | `StatusChip` 部位徽标（见 §C 说明） |
| ExerciseHistoryCard.kt | 104 | 迷你折线线条 |
| ExerciseHistoryCard.kt | 111 | 最佳成绩数值 |
| ExerciseLibraryScreen.kt | 101 | 顶栏标题 |
| ExerciseLibraryScreen.kt | 184 | 部位栏选中项文字 |
| ExerciseLibraryScreen.kt | 271 | 收藏星标图标 |
| ExercisePickerSheet.kt | 145 | 分组标题文字 |
| ExercisePickerSheet.kt | 243 | 收藏星标图标 |
| FitnessCalendarSection.kt | 90 | 「月/周」切换文字 |
| FitnessCalendarSection.kt | 102 | 「回到今天」文字 |
| FitnessCalendarSection.kt | 266 | 统计小卡数值 |
| FitnessExerciseCard.kt | 108 | 完成度 `3/4` 文字 |
| FitnessExerciseCard.kt | 177 | `StatusChip` 部位徽标（见 §C） |
| FitnessMineScreen.kt | 70 | 顶栏标题 |
| FitnessMineScreen.kt | 148 | 列表行图标 |
| FitnessPlanEditScreen.kt | 159 | 弹窗确认文字 |
| FitnessPlanEditScreen.kt | 241 | 顶栏标题 |
| FitnessPlanEditScreen.kt | 265 | 「保存」文字 |
| FitnessPlanEditScreen.kt | 408 | 加减器「−」 |
| FitnessPlanEditScreen.kt | 417 | 加减器「+」 |
| FitnessProfileScreen.kt | 72 | 顶栏标题 |
| FitnessProfileScreen.kt | 168 | 说明文字 |
| FitnessProfileScreen.kt | 242 | 选项行选中文字 |
| FitnessRestBar.kt | 83 | **倒计时大字**（32sp，最需要注意的一处） |
| FitnessRestBar.kt | 96 | 「−」按钮 |
| FitnessRestBar.kt | 99 | 「+」按钮 |
| FitnessScreen.kt | 170 | 顶栏标题 |
| FitnessScreen.kt | 189 | 人形图标 |
| FitnessScreen.kt | 196 | 「开始空训练」文字 |
| FitnessScreen.kt | 404 | 进行中训练卡标题 |
| FitnessScreen.kt | 627 | 图标 |
| FitnessSessionScreen.kt | 157 | 顶栏标题 |
| FitnessSessionScreen.kt | 176 | 「结束」文字 |
| FitnessSessionScreen.kt | 269 | 结束确认弹窗文字 |
| FitnessSessionScreen.kt | 371 | 进度卡行文字 |
| FitnessSessionScreen.kt | 464 | 「保存」文字 |
| FitnessSetList.kt | 101 | 「要点」展开按钮文字 |
| FitnessSetList.kt | 239 | RPE chip 选中文字 |
| FitnessStatsScreen.kt | 77 | 顶栏标题 |
| FitnessStatsScreen.kt | 171 | 「今天」文字 |
| FitnessStatsScreen.kt | 199 | 总计数值 |
| FitnessWeightScreen.kt | 96 | 顶栏标题 |
| FitnessWeightScreen.kt | 106 | 「记录」文字 |
| FitnessWeightScreen.kt | 237 | 体重折线线条 |
| FitnessWeightScreen.kt | 298 | 「设定目标」文字 |
| FitnessWeightScreen.kt | 351 | 「保存」文字 |
| FitnessWeightScreen.kt | 478 | 「保存」文字 |
| FitnessWizardScreen.kt | 85 | 顶栏标题 |
| FitnessWizardScreen.kt | 412 | 星期标签文字 |
| FitnessWizardScreen.kt | 469 | 「跳过」文字 |
| SessionReportScreen.kt | 79 | 顶栏标题 |
| SessionReportScreen.kt | 128 | 总容量大数字 |
| SessionReportScreen.kt | 185 | 图标 |
| SessionReportScreen.kt | 193 | 「PR」文字 |
| SessionReportScreen.kt | 243 | 纪录徽标色（见 §C） |

## B. 保持 ModuleFitness（色块 / 描边 / 进度条，35 处）

| 文件 | 行 | 内容 | 为什么不动 |
|---|---|---|---|
| ExerciseLibraryScreen.kt | 175 | 部位栏选中底 `.copy(0.12f)` | 半透明底 |
| FitnessCalendarSection.kt | 191 | 日历格选中底 | 实心色块 |
| FitnessCalendarSection.kt | 192 | 今日格底 `.copy(0.10f)` | 半透明底 |
| FitnessCalendarSection.kt | 220 | 训练标记圆点 | 小色点 |
| FitnessExerciseCard.kt | 130 | 整卡 tint `.copy(0.05f)` | 半透明底 |
| FitnessPlanEditScreen.kt | 94 | FAB 容器色 | 实心底 + 白字，提亮会降对比 |
| FitnessProfileScreen.kt | 157 | 卡片 tint `.copy(0.10f)` | 半透明底 |
| FitnessProfileScreen.kt | 221 | 选项选中底 | 实心色块 |
| FitnessProfileScreen.kt | 232 | 选项底 `.copy(0.12f)` | 半透明底 |
| FitnessRestBar.kt | 60 | 休息条底色 `.copy(0.10f)` | 半透明底 |
| FitnessRestBar.kt | 64 | 休息条描边 `.copy(0.35f)` | 描边 |
| FitnessScreen.kt | 395 | 训练卡描边 `.copy(0.45f)` | 描边 |
| FitnessScreen.kt | 397 | 训练卡 tint `.copy(0.08f)` | 半透明底 |
| FitnessScreen.kt | 620 | 小标签底 `.copy(0.12f)` | 半透明底 |
| FitnessSessionScreen.kt | 286 | FAB 容器色 | 实心底 + 白字 |
| FitnessSessionScreen.kt | 381 | 进度条前景色 | 进度条 |
| FitnessSessionScreen.kt | 382 | 进度条轨道 `.copy(0.16f)` | 轨道 |
| FitnessSetList.kt | 230 | RPE chip 选中底 `.copy(0.16f)` | 半透明底 |
| FitnessSetList.kt | 315 | 完成圈实心填充 | 实心圆 + 白勾 |
| FitnessSetList.kt | 320 | 完成圈描边 | 描边 |
| FitnessStatsScreen.kt | 123 | 时间范围选中底 | 实心底 + 白字 |
| FitnessStatsScreen.kt | 293 | 热力格 level 1 `.copy(0.30f)` | 色块 |
| FitnessStatsScreen.kt | 294 | 热力格 level 2 `.copy(0.55f)` | 色块 |
| FitnessStatsScreen.kt | 295 | 热力格 level 3 | 色块 |
| FitnessWeightScreen.kt | 388 | Switch 轨道色 | 控件色块 |
| FitnessWizardScreen.kt | 175 | 卡片 tint `.copy(0.10f)` | 半透明底 |
| FitnessWizardScreen.kt | 225 | 选项选中底 | 实心色块 |
| FitnessWizardScreen.kt | 231 | 选项描边 | 描边 |
| FitnessWizardScreen.kt | 256 | 数字 chip 选中底 | 实心色块 |
| FitnessWizardScreen.kt | 409 | 星期圆底 `.copy(0.12f)` | 半透明底 |
| FitnessWizardScreen.kt | 453 | 进度条前景色 | 进度条 |
| FitnessWizardScreen.kt | 454 | 进度条轨道 `.copy(0.15f)` | 轨道 |
| FitnessWizardScreen.kt | 495 | 主按钮容器色 | 实心底 + 白字 |
| FitnessWizardScreen.kt | 504 | 主按钮容器色 | 实心底 + 白字 |
| SessionReportScreen.kt | 179 | 卡片 tint `.copy(0.10f)` | 半透明底 |

## C. 需要单独判断的三类（§A 内已标注，替换时注意）

1. **`StatusChip`（Detail:259 / Card:177）**
   组件内部把传入色同时用作**底**（`color.copy(alpha=0.12f)`）与**文字色**（`color`）。
   传 `fitnessTint()` 会同时提亮两者 —— 这正是想要的：12% 的深绿底在深色下几乎看不见，
   提亮后底仍然很淡、文字更清楚。

2. **`DeltaKind.RECORD`（Report:243）**
   颜色被传入 `StatusChip`，同 1。

3. **折线（History:104 / Weight:237）**
   `FitnessSparkline` 的 `color` 画的是 2.5dp 细线。细线比实心块更怕低对比，
   深色下用 `ModuleFitness` 会"陷进背景"，所以归入 §A 提亮。

## D. 执行建议

下一轮照 §A 机械替换即可，**不要碰 §B**。
替换后建议只跑一次 `:app:compileDebugKotlin` + `detekt`，不需要逐文件编译 ——
全是对同一函数调用的等价替换，出错只有"漏 import `fitnessTint`"这一种。
