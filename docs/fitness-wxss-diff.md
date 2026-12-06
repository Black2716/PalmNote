# 健身模块 UI vs OpenFitLog 原版样式差异表

- 复核时间：2026-12-06
- 对照源：`app.wxss` + `pages/{train,session,exercises,exercise-detail,plan-wizard,summary,weight,profile,template-edit}/index.wxss`
  （raw.githubusercontent.com/vastxie/OpenFitLog/main；`pages/templates/index.wxss` 该分支只有 40B 占位，取不到，单独标注）
- 对照对象：`core/.../ui/theme/{FitnessTokens,Spacing,TypeScale,Shape}.kt` + `app/.../ui/fitness/` 11 个 Screen 与 5 个共用组件
- **折算依据**：原版设计宽度 750rpx ↔ 375dp 逻辑宽 ⇒ **1rpx = 0.5dp**。wxss 中少量 `px` 值（`.ex-part` 28px、`.poster-part` 48px、`.res-part` 36px）是逻辑像素，按 **1px = 1dp** 直取，不减半。
- 表中「当前值」为本文档成稿时的实测代码值；impl 正在并行改动，凡已修的在值后标 **（已修）**。

## 一、数值差异

| 项目 | 原版值 | 当前值 | 依据（wxss 文件:选择器） | 优先级 |
|---|---|---|---|---|
| 热力格边长 | `.heat-cell` 24rpx = **12dp** | `FitnessSize.heatCell` = 12dp（已修，原为 26dp） | summary/index.wxss `.heat-cell` | P0·已修 |
| 热力格圆角 | 4rpx = **2dp** | `FitnessStatsScreen.kt:275` 仍用 `FitnessRadius.small`(10dp)；新加的 `FitnessSize.heatCellRadius`(2dp, FitnessTokens.kt:120) **零引用** | summary/index.wxss `.heat-cell` | **P0·未修** |
| 组表表头行高 | `.set-head` 64rpx = **32dp** | `HEAD_ROW_HEIGHT` = 20dp（FitnessSessionScreen.kt:594） | session/index.wxss `.set-head` | **P0·未修** |
| 序号列 | `.c-idx` 56rpx = **28dp**，内容是裸序号 | `INDEX_COL_WIDTH` = 56dp + 文案「第 %1$d 组」（Session:597、strings.xml:2273） | session/index.wxss `.c-idx` | P1 |
| 动作缩略图 | `.ex-thumb` 96rpx = **48dp**，圆角 `--r-sm` = 10dp | `FitnessSize.thumb` = 64dp + `shapes.medium` 12dp（Session:328-329） | session/index.wxss `.ex-thumb` | **P0·未修** |
| 完成圈视觉直径 | `.set-check` 60rpx = **30dp** | `doneVisual` = 30dp（已修，原 22dp） | session/index.wxss `.set-check` | P0·已修 |
| 部位栏宽度 | `.side` 152rpx = **76dp** | `RAIL_WIDTH` = 64dp（ExerciseLibraryScreen.kt:293） | exercises/index.wxss `.side` | P1 |
| 体重折线高度 | `.chart` 360rpx = **180dp** | sparkline `height(72.dp)`（FitnessWeightScreen.kt:232） | weight/index.wxss `.chart` | **P0·未修** |
| 动作历史折线高度 | 原版无此卡（新增组件） | 88dp（ExerciseHistoryCard.kt:102） | —（新增，仅记录） | P2 |
| 进度条高度 | `.track` 4rpx = **2dp**，圆角 1dp | `FitnessSize.progress` = 4dp，token 注释已写明「有意偏离」 | plan-wizard/index.wxss `.track` | P2·已声明 |
| 热力图例色块 | `.heat-leg-dot` 20rpx = **10dp**、圆角 4rpx = 2dp | `LEGEND_SWATCH` = 10dp ✅，但圆角用了 10dp | summary/index.wxss `.heat-leg-dot` | P2 |
| 动作格封面圆角 | `.poster` `--r-ctl` = **12dp** | `FitnessRadius.small` 10dp（ExerciseLibraryScreen.kt:247） | exercises/index.wxss `.poster` | P1 |

## 二、字号差异

原版阶梯：24 / 28 / 32 / 40 / 64 rpx = **12 / 14 / 16 / 20 / 32 sp**。我们 12/14/16/20 有、**32 缺**。

| 项目 | 原版值 | 当前值 | 依据（wxss 文件:选择器） | 优先级 |
|---|---|---|---|---|
| 休息倒计时数字 | `.rest-time` 64rpx = **32sp**，字重 600 | `titleSmall` = **14sp**（FitnessRestBar.kt:78） | session/index.wxss `.rest-time` | **P0·未修** |
| 32sp 档本身 | 64rpx 用于 `.rest-time` / `.rep-num` / `.cur-num` / `.gen-pct` | `TypeScale` 最大常规档 displayL 34 / displayM 28，**无 32**；`FitnessNumerals.clock` 定义 20sp 且全模块零引用 | session / weight / plan-wizard 各 index.wxss | **P0·未修** |
| 体重当前值 | `.cur-num` 64rpx = **32sp** | `displayM` = 28sp（FitnessWeightScreen.kt:211） | weight/index.wxss `.cur-num` | P1 |
| 日期标题 | `.day-title` 40rpx = **20sp** | `titleMedium` = 16sp（FitnessScreen.kt:312） | train/index.wxss `.day-title` | **P0·未修** |
| 向导问题标题 | `.q-title` 40rpx = **20sp** | `titleMedium` = 16sp（FitnessWizardScreen.kt:134） | plan-wizard/index.wxss `.q-title` | P1 |
| 统计 KPI 数字 | `.kpi-num` 40rpx = **20sp** | `titleLarge` = 18sp（FitnessStatsScreen.kt:198） | summary/index.wxss `.kpi-num` | P1 |
| 区块标题 | `.label` 24rpx = **12sp**，padding `48rpx 0 8rpx` = 24dp 上 / 4dp 下 | `SectionHeader`：titleSmall **14sp** + top **8dp**（SettingsComponents.kt:80-85） | app.wxss `.label` | P1 |

## 三、间距与容器

| 项目 | 原版值 | 当前值 | 依据（wxss 文件:选择器） | 优先级 |
|---|---|---|---|---|
| 卡片内左右内边距 | `.card` padding `0 32rpx` = **16dp** | `ModuleCard` contentPadding 默认 **12dp**（CommonComponents.kt:73） | app.wxss `.card` | P1 |
| 卡片垂直间距 | `.card` margin-top 24rpx = **12dp** | 8dp（`Spacing.xs`）5 处：Session:366 / Stats:96 / Profile:90 / PlanEdit:183 / Wizard:111。Home(Screen:239)、Weight:147、Detail:121、Mine:91、Library:219 已是 12dp | app.wxss `.card` | P1·5 处未修 |
| 详情页视频区 | `.stage` height 422rpx = **211dp**，`margin: 0 -32rpx` **出血满宽** | `aspectRatio(16/9)` 且被 16dp 页边距内缩 ⇒ 343×193dp（ExerciseDetailScreen.kt:118-127） | exercise-detail/index.wxss `.stage` | P2 |
| 日历区块内边距 | `.cal` padding `0 20rpx` = **10dp**（比页边距窄 6dp） | 16dp（与其他区一致） | train/index.wxss `.cal` | P2 |
| 日历格高度 | `.cal-cell` 96rpx = **48dp**（星期 + 34dp 圆 + 4dp 点） | 实测约 **56dp**（`Spacing.xxs`×2 + 34dp + 点） | train/index.wxss `.cal-cell` | P2 |

## 四、Token 卫生

| 项目 | 现状 | 依据 | 优先级 |
|---|---|---|---|
| `FitnessRadius.card`(16dp) | 定义后全模块 **0 引用**（ModuleCard 走 `shapes.large`=16dp，值对但两份来源） | FitnessTokens.kt:22 | P2 |
| `FitnessIcon.hero`(24dp) | 定义后 **0 引用** | FitnessTokens.kt:46 | P2 |
| `FitnessNumerals.clock`(20sp) | 定义后 **0 引用**（倒计时实际走 titleSmall） | FitnessTokens.kt:80-84 | P1，与字号 B 项同批处理 |
| `FitnessSize.heatCellRadius`(2dp) | 新增但 **0 引用**（HeatCell 仍用 FitnessRadius.small） | FitnessTokens.kt:120 | **P0**，加了不接等于没改 |
| `Spacing.lg` / `Spacing.cardGap` | 健身模块内 **0 引用**（其他模块在用） | Spacing.kt:10、23 | P2 |
| 硬编码 dp 残留 | 真该进 token 的 13 处：`height(88.dp)`(HistoryCard:102)、`RAIL_WIDTH 64.dp`(Lib:293)、`height(72.dp)`(Weight:232)、`HEAD_ROW_HEIGHT 20.dp`(Session:594)、`INDEX_COL_WIDTH 56.dp`(Session:597)、`CHIP_MIN_WIDTH 36.dp`(Wizard:58)、`LEGEND_SWATCH 10.dp`(Stats:52)、`height(48.dp)×2`(Wizard:492/501 = `.btn` 96rpx)、`size(20.dp)`(PlanEdit:256 = FitnessIcon.action)、`bottom=96.dp ×2`、`size(4.dp)`(Calendar:213)、`padding 8/3.dp`(Weight:258) | 各文件行号如上 | P1（交 t6） |

## 五、FitnessTokens.kt 注释与 wxss 实测不符的 3 条

> 这三条是「照着注释改会继续改错」的源头。原版值均引自 session/index.wxss 原文实测。

| # | 位置 | 注释写的是 | 原版实际是 | 处置 |
|---|---|---|---|---|
| 1 | `FitnessTokens.kt:100-106`（`doneVisual`） | 原文：「完成按钮的视觉直径（原版 44rpx）」→ 22dp。**44rpx 这个值在 session/index.wxss 里根本不存在**。 | `.set-check { width: 60rpx; height: 60rpx }` ⇒ **60rpx = 30dp** | **已修**：值改 30dp，注释已写明「2026-12-06 复核 wxss 原文更正」。保留此条备案 |
| 2 | `FitnessSessionScreen.kt:753-759`（`DoneToggle` 文档注释） | 仍写：「视觉直径 22dp（原版 44rpx）…内层 22dp 圆盘」 | 同上，30dp；且实际代码已改为 `FitnessSize.doneVisual`=30dp | **未修**：注释与代码已脱节（代码 30dp / 注释 22dp），必须同步，否则下一个读注释的人会改回 22dp |
| 3 | `FitnessTokens.kt:111-116`（`heatCell`） | 原注释只写「热力图格子。比日历格小，因为它一月要放 30+ 个」——**没有任何原版依据**，值取 26dp 属凭印象估值 | `.heat-cell { width: 24rpx; height: 24rpx; border-radius: 4rpx }` ⇒ **12dp / 圆角 2dp** | **部分修**：值和注释已更正为 12dp/2dp，但圆角 token（`heatCellRadius`）尚未接到 `HeatCell` 上 |

**教训（写进规范）**：token 注释里凡出现 rpx 数字，必须能指到具体 wxss 选择器；指不到就不要写数字，写「无对应原版值，本模块自定」。

## 六、已核对一致（不复述细节，仅界定核对范围）

圆角三档 `.card`32rpx→16dp / `.btn`24rpx→12dp / `--r-sm`20rpx→10dp（FitnessRadius 三值全对）；`.page` 32rpx→16dp；`.set-row` 88rpx→44dp；`.cal-day` 68rpx→34dp；`.ic` 40rpx→20dp（FitnessIcon.action）；`.cal-dot` 8rpx→4dp（CalendarSection:213）；字号 12/14/16sp 档；exercises 网格 gap 列 16rpx=8dp / 行 24rpx=12dp；`.opts-4` gap 16rpx=8dp；profile 行 gap 16rpx=8dp。
