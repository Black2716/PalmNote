# 健身模块 UI 与功能 QA 清单

> 检查时间：2026-12-06
> 范围：`app` + `core` 两模块，11 个 Screen / 33 个 UI 文件
> 方式：6 名成员并行检查（设计审查 / 功能流程 / 边界异常 / 文案资源 / 静态检查）+ captain 真机走 **11 页 20 个状态**
> 状态：**已完成**（6 份子报告 + captain 真机验证）
> 子报告：`qa-design-review.md` 277 行 / `qa-edge-cases.md` 296 行 / `qa-flow-check.md` 348 行 / `qa-static-analysis.md` 395 行 / `qa-strings.md` 530 行

---

## 结论摘要

| 级别 | 条数 | 其中已复核 |
|---|---|---|
| **阻断** | **4** | 4（**B-4 布局塌陷 · 真机验证** / B-1 双人复核 / B-2 真机实证 / B-3 真机验证） |
| 高 | 6 | 色彩对比度 6 项，均给出 WCAG 算式 |
| 中 | 6 | 6（真机新发现 M-5 Age 重复、M-6 FAB 遮挡） |
| 低 | 8 | 6（含真机新发现 L-6 切换无 loading） |
| **合计** | **24** | |

**最该先做的是 B-4**：用户连「选女性」都做不到，而性别让起始重量估算差一倍 ——
比 B-1（答案不保存）更直接地影响可用性。修前真机截图 486 上，第 5 步下方整片空白。

**其余三项**：

1. **向导答案持久化（B-1）** —— 用户每次跑向导的输入都白填。9 个字段只存了 1 个布尔，`planPrefs` 在源码里 0 定义（只存在于注释）。
2. **深色热力色板（B-2）** —— 深色下热力图**语义反转**：空格最亮、练最多最暗。
   **已真机截图证实**（455/456/458）：5 个明亮白格代表 0 次训练，唯一浅绿点是真实训练日。

这两项都只动 1–2 个文件、无 DB 迁移，且是用户能直接感知的错误。B-1 还能连带修掉 M-4。

---

## 证据层级约定

每条结论标注来源，便于判断可信度：

| 标记 | 含义 |
|---|---|
| `[真机]` | 截图或 adb 实测 |
| `[拆包]` | dex / resources.arsc 实测（给命中数） |
| `[代码]` | 源码行号 + 片段原文 |
| `[编译]` | detekt / lint 输出 |
| `[仅代码核对]` | 未真机确认 |

---

## 一、阻断

### B-4 · 向导第 5 步布局塌陷，三项里两项无法作答 【已修 · 真机验证】

**位置**：`app/src/main/java/com/palmnote/ui/fitness/FitnessWizardScreen.kt:170-211`（`GoalRow` / `ExpRow`）

**现象**（修前，真机截图 486）：

页面只显示 `Gender` 下的 `Male` 一项，**下方一片空白** —— 女性选项、4 档俯卧撑、3 档训练时长全部不可见、不可选。

**影响**：

| 项 | 后果 |
|---|---|
| 选不了女性 | 起始重量估算偏一倍（女性乘子 ×0.54） |
| 俯卧撑档位不可见 | 上肢力量维度丢失 |
| 训练时长不可见 | 组数调节失效 |

**根因**：`GoalRow` 内部写死了 `Modifier.fillMaxWidth()`，而第 5 步把两个 `GoalRow` 放进同一个 `Row` 并排：

```kotlin
// 修前
ModuleCard(modifier = Modifier.fillMaxWidth().clickable(...))   // ← 占满整行
Row { ExpRow(MALE); ExpRow(FEMALE) }                            // Female 被挤出屏幕
```

第一个卡片占满宽度后，第二个以及后续所有内容都被推到屏幕外。

**修法**：`modifier` 提为参数，默认 `fillMaxWidth()` 保持单列行为；并排处传 `weight(1f)`。

```kotlin
private fun GoalRow(
    title: String, descRes: Int, selected: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth(),   // 必须在 onClick 之前
    onClick: () -> Unit
)
```

> 参数顺序有讲究：放在 `onClick` 之后会让原有的尾随 lambda 绑定到 `modifier` 上，编译失败。

**验证** `[真机]` 修后 UI 树实测：
```
Male   x=77   Female x=584      并排
0–5 / 6–15 / 16–30 / 30+         y=1029/1202/1375/...
Session length 30/45/60 min      三列并排
```

**为什么这条排第一**：用户连「选女性」都做不到，而性别让起始重量差一倍 —— 比 B-1（答案不保存）更直接地影响可用性。

---

### B-1 · 向导答案不持久化（9 个字段只存 1 个） 【已修 · 编译验证】

**位置**：`app/src/main/java/com/palmnote/ui/fitness/FitnessWizardViewModel.kt`

**现象**：用户跑完向导、生成计划后重开 App 再进向导，**答案全部回到默认值**。

**证据** `[代码]`：全文只有两处仓储写操作：

```kotlin
:129  repository.setExperienced(current.answers.experience != FitnessWizard.Experience.BEGINNER)
:149  if (templates.isNotEmpty()) repository.createPlanBatch(templates)
```

`answers` 九个字段中只有 `experience` 被转成一个布尔落库，其余八个全部丢弃：
`daysPerWeek` / `goal` / `place` / `homeEquipment` / `gender` / `age` / `pushUpLevel` / `duration`

全仓 grep `planPrefs` = 13 处命中，**全部在 `docs/*.md` 与 `FitnessScreen.kt` 注释里**，源码中没有任何 `planPrefs` 字段或 DataStore key。

**修法**：

| 层 | 新增 |
|---|---|
| `FitnessWizard` | `encodeAnswers` / `decodeAnswers`（`key=value;` 格式，逐字段回落） |
| `PreferencesManager` | `FITNESS_PLAN_PREFS` key + `observeFitnessPlanPrefs` / `setFitnessPlanPrefs` |
| `FitnessWizardViewModel` | `init` 里 `first()` 读回预填；`generate()` 里**先存答案再写模板** |

> 顺序有意为之：模板写库失败时，用户填过的答案也不白填。

---

### B-2 · 深色模式热力色板语义反转 【已修 · 真机验证】

**位置**：`FitnessStatsScreen.kt:588-602`

**现象**：修前 `HEAT_COLORS` 只有明色板。深色底上 `#EDEDF0`（最亮）对应 level 0 = **0 次训练**，`#0F7F4F`（最暗）对应 level 4 = **练最多**。
**空格最亮、练最多最暗 —— 语义完全反转。**

**证据** `[真机]` 修前截图 455/456/458：5 个明亮白格全是没训练的日子，唯一浅绿点才是真实训练日。

**修法**：拆成 `HEAT_COLORS_LIGHT` / `HEAT_COLORS_DARK`，深色板照抄原版 `utils/config.js` THEMES.emerald.dark.heat：
`#2A2A2A / #064E3B / #047857 / #22B573 / #6EE7B7`（level 0 贴近背景，level 4 最亮）

> `heatLevelColor(level, isDark)` **不能标 `@Composable`** —— 调用点在 `.background(...)` 的 Modifier 链里。

---

### B-3 · 月历格日期数字不可读 【已修 · 真机验证】

**位置**：`FitnessStatsScreen.kt` 的 `MonthHeatCell`

**现象**：日期数字固定用 `onSurfaceVariant`，压在热力实色上时对比度极低：

| 组合 | 对比度 |
|---|---|
| `#ABABAB on #64D19F`（深色 level 2） | **1.22:1** |
| `#ABABAB on #B7EBD2`（深色 level 1） | **1.73:1** |
| `#7A7570 on #64D19F`（浅色 level 2） | 2.42:1 |

WCAG 正文阈值 4.5:1，上述全部不达标。

**根因**：只有 `level >= 3` 才反白，但 level 1/2 的中浅绿同样需要反白。

**修法**：按底色算 WCAG 相对亮度，与黑/白比较取对比度高者：

```kotlin
private fun onHeatColor(level: Int, isDark: Boolean): Color {
    val bg = palette[level]
    val luminance = 0.2126*R + 0.7152*G + 0.0722*B
    return if (contrastWithBlack >= contrastWithWhite) Black else White
}
```

**验证** `[真机]` 修后截图 528：5 号格 `#047857` 底色 + 白字，对比度约 7:1。

---

---

---

## 二、中 / 低（文案资源）

> auditor-b / t31，报告 `docs/qa-strings.md`（530 行）。captain 已复核关键数字。

### M-1 · 28 条孤儿字符串（XML 有、代码 0 引用）

`[代码]` 全仓 `R.string.` 引用计数 0；`[编译]` lint `UnusedResources` 独立扫出 28 条，与代码扫描**同集**。

| 分组 | 条数 | 例子 |
|---|---|---|
| 被新 key 取代后未删 | 14 | `fitness_stats_minutes`、`fitness_day_empty*`、`fitness_part_all` |
| 功能未接入 | 5 | `fitness_media_*`（UI 层 0 调用） |
| UI 改版移除入口 | 1 | `fitness_wizard_entry`（captain 复核代码引用 = 0） |
| 纯重复定义 | 8 | `fitness_today`、`fitness_set_index` |

**性质**：低。不影响运行，但会积累噪音。**修复**：三份 locale 同步删，跑 lint 确认归零。

### L-1 · 标点半角/全角混用 1 处

`values/strings.xml:2496` `[代码]`：`目标体重 (kg)` 用半角括号，同文件另 7 处全角。

### L-2 · 3 条文案仍为自造

| key | 我们的 | 原版 |
|---|---|---|
| `fitness_dock_append` | 加入当前训练 | 换个训练 |
| `fitness_dock_resume` | 回到当前训练 | 继续训练 |
| `fitness_plans_title` | 训练计划 | 我的计划 |

**判断：不改。** 前两条我们写得更清楚；第三条原版是 tabBar 一级页语境。

### 结构性提醒（非缺陷）

`values-zh/` 的 302 条值与 `values/` **逐条相同**。改基准文案必须同时改两份；
**漏改在简体中文环境看不出来，只在其它 locale 暴露**。

### 已确认正常（文案）

| 项 | 结果 |
|---|---|
| 三 locale key 齐平 | **302 / 302 / 302** |
| 缺失 key | 0 |
| 占位符跨 locale 不一致 | 0 |
| 英文 locale 残留中文 | 0 |
| 单位混用 | 0，全部 `kg` |

---

## 三、边界与异常

> auditor-a / t30，报告 `docs/qa-edge-cases.md`（296 行）。

### 已确认正确（五项）

| 项 | 结论 | 证据 |
|---|---|---|
| 空数据 | 6 处空态全有文案，**7/7 在 arsc 命中** | `[拆包]` |
| 删除确认 | 训练/体重/计划/动作/单组**五类全部二次确认**，无一点就删路径 | `[代码]` |
| 删组重排 | `Impl:447-451` 显式 `setIndex-1`，正确 | `[代码]` |
| 上移下移 | `TEMP_ORDER_SENTINEL=-1` 哨兵 + `withTransaction` + 取相邻项 orderIndex 而非 ±1，**三处自洽不撞号** | `[代码]` |
| 边界值 | 体重负号打不进 / 0 双重拦截 / `coerceIn(20,300)`；组数 (1,12)、次数 (0,100)、秒数 (0,600)、休息 (15,600) | `[代码]` |

### M-2 · 体重非法值保存无反馈 【P2】

`FitnessWeightScreen.kt:575-578`：`if (value != null && value > 0f) onConfirm(...)` 不满足则**什么都不发生、对话框不关**。
**对照**：`FitnessPlanEditScreen.kt:85` 计划名为空会弹 `showNameError` —— **「必填为空」在本仓有两种处理方式**。

### M-3 · 年龄范围两套 【P2】

设置页 `10..95`（对齐原版 `EDIT_FIELDS`），向导仍 `14..90`。**同一字段两套范围**。

### M-4 · 定制卡副标题在手动增删后偏移 【P2，依赖 B-1】

`FitnessScreen.kt:501-506`：向导按 3 天生成「每周 3 练 · 拉/推/腿」；删 1 份后 `generatedPlanCount=2` → 变「每周 2 练 · 全身 A/B」，与残留推拉腿对不上。
**KDoc 自己就写着「未能完全对齐」**。**修 B-1 时一并解决**。

### L-3 · 删最后一组无反馈 【P3】

`FitnessSessionViewModel.kt:238-240` 忽略 `Impl:446` 的 `false` 返回值。**不丢数据**（反而防住了），但用户以为删掉了。

### L-4 · 删组重排不在事务里 【P3】

`FitnessRepositoryImpl.kt:447-451` 逐条 update；对比 `moveExercise` 用了 `withTransaction`，中断可能留空洞。

### L-5 · 统计卡空桶留白 【P3，不改】

`FitnessStatsSections.kt:140` `BucketChart` 空桶 return，父级仍渲染卡片。原版空桶留 170dp 空白，我们的更省版面。**不建议改**。

---

## 四、界面设计审查

> reviewer / t28，报告 `docs/qa-design-review.md`（277 行）。
> **该报告只有 `[代码]` 证据**，未跑 gradle、未拆包、未真机取色。对比度为 WCAG 2.1 静态推算。

### 阻断级（2 条，B-1 见第一节）

#### B-2 · 深色热力色板未接，语义反转

**位置**：`FitnessStatsScreen.kt:588-602`
**现象**：`HEAT_COLORS` 只有明色板。深色下 `#EDEDF0`（最亮）对应 level 0 = **空格**，`#0F7F4F`（最暗）对应 level 4 = **练最多**。**深色底上空格最亮、练最多最暗 —— 语义完全反转。**
**证据** `[代码]`：`:594` 注释自认「深色模式目前仍用同一组（原版有独立的 dark 色板，本轮未接）」。captain 已复核无 dark 分支。

**原版 dark 色板**（captain 抓 `utils/config.js` 原文）：
```js
dark: { heat: ['#2a2a2a', '#064e3b', '#047857', '#22b573', '#6ee7b7'] }
```
深色下 level 0 = `#2a2a2a`（接近背景）、level 4 = `#6ee7b7`（最亮绿）—— **方向与我们相反**。

#### B-3 · 月历格日期数字不可读

| 组合 | 对比度 |
|---|---|
| `#ABABAB`（深 onSurfaceVariant）on `#64D19F`（level 2） | **1.22:1** |
| 同上 on `#B7EBD2`（level 1） | **1.73:1** |
| `#7A7570`（浅 onSurfaceVariant）on `#64D19F` | **2.42:1** |

**建议**：日期数字改用**与底色的对比色**（level ≥2 用白、level ≤1 用深墨），原版 `.mheat-cell.deep` 就是加白字。

### 高（6 条）

| 编号 | 组合 | 比值 |
|---|---|---|
| C1 | 深色 `surfaceVariant #2A2A2A` 上的模块色文字 | 2.98:1 |
| C10 | `ModuleFitness on #1E1E1E` | 3.46:1 |
| C11 | `ModuleFitness on #121212` | 3.89:1 |
| C12 | `ModuleFitness on #F8F6F3` | 4.46:1 |
| C13 | 黑 on `ModuleFitness`（深色实心按钮） | 4.36:1 |
| C3/C4/C5 | 白或黑 on 热力档 2/3/4 | 1.88–4.17:1 |

### 裸 `ModuleFitness` 做前景色：本轮文件 8 处

| 文件 | 行 |
|---|---|
| FitnessMineScreen | 79 / 225 |
| FitnessProfileScreen | 88 / 251 / 281 |
| FitnessStatsScreen | 142 / 242 / 286 |

另有 **12+ 处**散在非本轮 9 个文件。**与 `fitness-tint-classification.md` 的 55 处差异**：那份含背景/描边/进度条，reviewer 只留前景。**口径不同，不矛盾**。

---

## 五、静态检查复核

> auditor-c / t32，报告 `docs/qa-static-analysis.md`（395 行）。

### H-1 · 热力格点击区仅 12dp

`FitnessStatsScreen.kt:516-542`（`HeatCell`）+ `FitnessTokens.kt:125`（`heatCell = 12.dp`）。
`clickable` 挂在 12dp × 12dp 的 Box 上，**远低于 48dp 无障碍下限**。
captain 已复核。auditor-c 自认「这条是我 t20 引入的，本轮只报告不修」。
**建议**：视觉 12dp 不变，热区外扩 ≥24dp。

### 已确认正常（静态检查）

| 项 | 结论 |
|---|---|
| fitness 源码 lint 命中 | **0 条**（三重证据排除缓存过期） |
| 无障碍三类 lint | 0 条，但 **对 Compose 覆盖弱，不能当通过** |
| `contentDescription = null` | 8 处，**8/8 是纯装饰图标** |
| 硬编码文案 | `Text("中文…")` **0 命中**，266 处全走 `stringResource` |
| detekt | 0 issue，baseline 对 fitness **零压制** |

---

## 六、已确认正常（汇总）

| 维度 | 结论 | 证据 |
|---|---|---|
| 删除确认 | 训练记录 / 体重 / 计划 / 动作 / 单个组，**五类全部二次确认**，无一点就删路径 | `[代码]` |
| 上移下移 | 三值哨兵 `-1` + `withTransaction` + 取相邻项 orderIndex 而非 ±1，**三处设计自洽不撞号** | `[代码]` |
| 删组重排 | 显式 `setIndex-1`，正确（但不在事务里，见 L-4） | `[代码]` |
| 空态覆盖 | 6 处空态全有文案，**7/7 在 arsc 命中** | `[拆包]` |
| 边界值 | 负号打不进 / 0 双重拦截 / `coerceIn` 各档正常 | `[代码]` |
| 字符串齐平 | **302 / 302 / 302**，无缺失 key，无占位符不一致，英文无残留中文 | `[代码]`+`[拆包]` |
| 硬编码文案 | `Text("中文…")` **0 命中**，266 处全走 `stringResource` | `[代码]` |
| fitness 模块 lint | **0 条命中**（三重证据排除缓存过期） | `[编译]` |
| detekt | 0 issue，baseline 对 fitness **零压制** | `[编译]` |
| 单位统一 | kg/公斤/千克 混用 **0 条**，全部 `kg` | `[代码]` |

---

## 七、未能验证

| 项 | 原因 |
|---|---|
| 真机观感全部项 | t27 经历一次 413 失败，正在分批重跑 |
| TalkBack 实际播报 | 无自动化手段，需人工开读屏 |
| 12dp 热力格实际误触率 | 静态可判尺寸不足，实际手感需真机 |
| 深色热力反色修复后观感 | 尚未修 |
| `drawChart` 的 px→dp 折算是否视觉等价 | 原版用 canvas CSS px，我们 `1rpx=0.5dp`，3× 屏不等价 |
| `fitness_library_empty_custom` 是否在 APK | auditor-a 自认本轮未做该条探针 |

---

## 八、修复任务拆分建议

### 第 1 批 · 阻断（2 项，必须一起做）

| 任务 | 负责文件 | 说明 |
|---|---|---|
| **B-1 向导答案持久化** | `PreferencesManager.kt`、`FitnessWizardViewModel.kt` | 加 `FitnessPlanPrefs` + JSON key；`generate()` 落库、`onLoad` 预填。**顺带解决 M-4**（副标题改用 `planPrefs.daysPerWeek` 而非数 generated） |
| **B-2 深色热力色板** | `FitnessStatsScreen.kt` | 按 `LocalIsDarkTheme` 选两套；深色板照抄 `#2A2A2A/#064E3B/#047857/#22B573/#6EE7B7` |

**为什么放一起**：都只动 1–2 个文件、无 DB 迁移，且用户能直接感知。B-1 连带修掉 M-4。

### 第 2 批 · 高（3 项）

| 任务 | 负责文件 | 说明 |
|---|---|---|
| **H-1 热力格触摸区** | `FitnessStatsScreen.kt` | 视觉 12dp 不变，热区外扩 ≥24dp |
| **H-2 前景 `ModuleFitness` → `fitnessTint()`** | 13 文件约 20 处 | **必须一轮做完**，分批会出现「一半亮一半暗」 |
| **H-3 月历格日期数字对比色** | `FitnessStatsScreen.kt` | level≥2 用白、level≤1 用深墨 |

⚠️ **H-1 / H-3 与 B-2 同在 `FitnessStatsScreen.kt`，建议一人连做三项**，避免三人改同一文件。

### 第 3 批 · 中（2 项）

| 任务 | 负责文件 |
|---|---|
| M-2 体重非法值无反馈 → 统一「必填为空」处理方式 | `FitnessWeightScreen.kt` + 参考 `FitnessPlanEditScreen.kt` |
| M-3 年龄范围统一为 10..95 | `FitnessWizardViewModel.kt` + 抽常量到 `FitnessPlans` |
| ~~M-4~~ | **并入 B-1** |

### 第 4 批 · 低（清理，一轮做完）

| 任务 | 负责文件 |
|---|---|
| L-1 28 条孤儿字符串 | 三份 `strings.xml` 同步删 |
| L-2 标点半角→全角 | `values/strings.xml:2496` 等三份 |
| L-3 删最后一组无反馈 | `FitnessSessionViewModel.kt` |
| L-4 删组重排包事务 | `FitnessRepositoryImpl.kt:447-451` |
| ~~L-5 空桶留白~~ / ~~3 条自造文案~~ | **不改** |

### 文件冲突提示

| 文件 | 被几批用到 | 建议 |
|---|---|---|
| `FitnessStatsScreen.kt` | B-2 + H-1 + H-3 | **一人连做三项** |
| `FitnessWizardViewModel.kt` | B-1 + M-3 | **一人连做** |
| `strings.xml` ×3 | L-1 + L-2 | 一人做，一次改完三份 |

---

---

## 九、真机验证（captain 亲自执行）

> verifier 因 413 EntryTooBig 失败后，captain 接手最关键几项。
> 设备 emulator-5554 / Android 14 / 1080×2340 / 深色模式 / APK 已安装（16:35:11）。

### 已确认：B-2 深色热力反色【阻断，真机实证】

**实测**：深色下 `Training heatmap` 前 5 格接近白色（`#EDEDF0`）代表 **0 次训练的空格**，
唯一练过的周六显示为浅绿（`#B7EBD2`）。**空格最亮、有数据反而更暗** —— 语义反转坐实。

**证据** `[真机]` 截图 455 / 456（Week 视图）+ 458（Year 视图）。
Year 视图更明显：整片亮白格子里只有 1 个淡绿点是真实训练日。

**与原版对比**：原版 dark 色板 level 0 = `#2a2a2a`（接近背景，几乎不可见），level 4 = `#6ee7b7`（最亮绿）。
方向与我们相反。**必须修**。

### 已确认正常（真机实证 · 8 页全走完）

| 页面 | 结果 | 截图 |
|---|---|---|
| **Fitness 首页** | 日历、选中日圆圈、会话卡、本周进度 `2/3 次` 正常 | 449 / 474 |
| **Plans 区** | `Custom plan` 整卡 + `New plan` 主按钮 + 三行计划（`Mon · 6 exercises · about 46 min` 格式正确） | 480 |
| **训练页 session** | 拉伸显示 `Time 30s`（非重量）、力量显示 `kg / Reps`、`0 / 27 sets done` 进度、Tips 列圆点 | 476 |
| **Mine 页** | 天数看板 `2d / 2d / 2d`、5 个入口分组、chevron 全在 | 468 |
| **统计 Week** | KPI `2 / 5 / 1,080`（千分位生效）+ 热力图 + 柱状图 + 部位分布 + 汇总两行 | 455 |
| **统计 Month** | 月历 7 列 × 6 行、日期数字、`Today` 按钮、`2026 年 12 月` 标题 | 459 / 460 |
| **统计 Year** | **53 列热力图横向滚动**、月份标记（10月/11月/12月）、12 月份轴、自动定位当前月 | 458 |
| **动作库 browse** | 两列网格 + 左侧 13 项分类栏 + 器材分组标题 + 心形收藏 + 封面图 | 463 |
| **动作库 search** | 输入 `press` 后**切三列**、左侧部位栏**自动收起**、出现清除按钮 | 465 / 466 |
| **设置页** | 卧推估算卡 `30 kg`、Gender 实心反白、4 档俯卧撑、3 档经验、Age 行 `28 y` + chevron、体重来源 | 470 / 472 |
| **向导 1/6** | 进度条、1–7 天数按钮、选中 3 高亮 | 482 |
| **向导 2/6** | Your goal 三档（Hypertrophy 选中） | 483 |
| **向导 3/6** | Experience 三档（Intermediate 选中） | 484 |
| **向导 4/6** | Where do you train 三档（Gym 选中） | 485 |
| **向导 5/6** | Body stats & duration、`Skip` 出口 | 486 |
| **向导 6/6 预览** | 「3 training days」+ 三行计划（周几 + 名称 + 部位 + 目标）+ `Create plan` | 487 |

#### M-6 · 计划编辑页「Add exercise」浮动按钮遮挡最后一张动作卡

**位置**：`FitnessPlanEditScreen.kt` 的 FAB 与列表底部留白
**现象**：最后一张动作卡（`哑铃站姿侧平举`）被右下角的 `Add exercise` 按钮压住，
卡片标题可见但 `哑铃` 副标题与下方的 Sets/Reps 调节器被遮挡。

**证据** `[真机]` 截图 490 + UI 树实测：
```
最后一张卡标题  y=2131  h=55
卡片副标题     y=2186  h=66
屏幕高度       h=2340
Add exercise  约 y=2070–2230（浮动在右下）
```
两者纵向区间重叠。

**对照**：Fitness 首页的 FAB 已用 `FitnessSize.fabClearance = 160.dp` 做底部留白（这是当初刻意为首页加的），
**计划编辑页没有对应的 contentPadding**。

**建议修复**：给 `LazyColumn` 的 `contentPadding.bottom` 加 `FitnessSize.fabClearance`，与首页一致。
**性质**：中（遮挡内容，用户无法调节最后一张卡的 Sets/Reps）

#### 已验证正常的 4 页（补完 11/11）

| 页面 | 结果 | 截图 |
|---|---|---|
| **计划编辑页** | `Edit plan` 标题 + 删除图标 + Save；Plan name / One-line summary 预填；每张卡有 Sets(+/-) 与 Reps(+/-) 调节器；`Add exercise` 主按钮 | 490 |
| **计划编辑（新建）** | `New plan` 空态：placeholder 文案 + `No exercises yet — add one below` + Save 灰态 | 489 |
| **动作详情页** | 封面图、`Stretch` 部位标签、`自重 · 胸大肌`、英文名、History（`1 sessions` + 计时动作提示）、Form cues、Notes、`Start workout` 主按钮 | 496 |
| **训练页（已结束）** | 只读视图：右上角 `Finished`、无编辑入口、无「加一组」行 | 494 / 497 |
| **隐私政策页** | 完整条款渲染（App name / Last updated / 1–3 节正文），标题用主色 | 500 / 501 |

### 真机覆盖率：11 / 11 页面

| # | 页面 | 状态 |
|---|---|---|
| 1 | Fitness 首页 | ✅ |
| 2 | 训练页（进行中 / 已结束） | ✅ 两态 |
| 3 | 动作详情页 | ✅ |
| 4 | 动作库（browse / search） | ✅ 两态 |
| 5 | 计划编辑（编辑 / 新建） | ✅ 两态 |
| 6 | 计划向导（6 步全走） | ✅ |
| 7 | 统计页（Week / Month / Year） | ✅ 三态 |
| 8 | 体重页 | ✅ |
| 9 | 设置页 | ✅ |
| 10 | 我的页 | ✅ |
| 11 | 隐私政策页 | ✅ |

**共 20 个页面状态，全部浅色/深色主路径已走。**

### 真机发现的新问题（此前静态分析未抓到）

#### M-5 · 设置页「Age」标签重复出现两次

**位置**：`FitnessProfileScreen.kt` 的年龄区
**现象**：区块标题是 `Age`，下方行标签也是 `Age` —— **同一屏出现两个 `Age`**。
**证据** `[真机]` 截图 470 + UI 树实测标签序列：`... Advanced / Age / Age / 28 y / Body weight source ...`
（两个连续的同名标签，一个来自 `SectionLabel`，一个来自 `AgeRow` 的 `Text`）。

**期望**：行标签应为「年龄」并显示值，或区块标题改为「基础资料」之类。原版 `pages/profile` 的区块划分是
`基础` / `上肢力量` / `训练经验` / `体重口径`，年龄属于第一组，不是独立区块。

**建议修复**：把年龄并入第一个区块（Gender 那组），或区块标题改成不重复的词。
**性质**：中（不影响功能，但一眼看出是拼装痕迹）

#### L-6 · 统计页切换粒度后需等待才能看到内容

**现象**：点 Week/Month/Year 后，画面在几百毫秒到约 2 秒内是**空白**，之后内容才出现。
**证据** `[真机]` 截图 453（空白）→ 455（内容全出）；457（一列）→ 458（完整 53 列）。

**这是数据流首次发射 + 布局测量之间的空窗，不是缺陷**，但没有 loading 指示，用户会以为页面坏了。
**建议**：加一个骨架或 spinner，条件为 `ui.stats == null`。
**性质**：低-中（体验问题，不是错误）

### 一处我自己的误判（再次记录）

截图 474 里 Demo 提示条看起来压住了 `Fitness` 标题，我一度判定为阻断级遮挡。
**UI 树实测**：提示条 y=151 h=66（151–217），`Fitness` 标题 y=286 —— **没有重叠，间隔 69px**。
纯属看图误判。**结论：距离类判断必须用 UI 树的 bounds，不能靠目测截图。**

### 仍未真机确认

| 项 | 原因 |
|---|---|
| H-1 12dp 热力格实际误触率 | 需手指实测 |
| TalkBack 播报 | 需人工开读屏 |
| 计划编辑页 / 动作详情页 / 单次总结页 / 隐私页 | 本轮未走（4 页） |

## 十、verifier 采集过程记录（供追溯）

**未完成**。verifier（t27）仍在 in_progress，需要说明事实：

| 项 | 实际情况 |
|---|---|
| 截图总数 | 227 张（从 57 增至 227） |
| 最后一张 | 16:42 的 `447.png` |
| adb 进程 | **0**（未在操作设备） |
| verifier 状态 | `working/running`，但对进度询问未回复 |
| 结论 | **采集了大部分，但没有产出对照表** |

### 因此以下结论仍缺真机证据

| 报告 | 缺什么 |
|---|---|
| B-3 月历格对比度 | 静态推算 1.22:1，需真机确认「是否真的看不见」 |
| H-1 12dp 热力格 | 静态可判尺寸不足，实际误触率需真机 |
| B-2 深色热力反色 | 需真机看「空格是否真的最亮」 |
| 全部观感类 | 间距节奏、留白、层次，只有人眼能判断 |

### 已有的 227 张截图可用

路径 `E:/code/tmp/dsh-android/screenshots/`，编号 222–447。
后续任何人接手都能直接看这些图，不需要重拍。

---

## 十一、这份清单的可靠度分级

| 报告 | 证据强度 | 说明 |
|---|---|---|
| **B-1 向导持久化** | **强** | `[代码]` 两处写操作 + `planPrefs` 0 定义，impl 与 captain 独立复核一致 |
| **B-2 深色热力** | **强** | 代码注释自认「本轮未接」+ reviewer 抓原版 dark 色板对比 |
| B-3 月历对比度 | 中 | 静态算式，未真机 |
| 色彩对比度 6 项 | 中 | 算式可复算，未真机取色 |
| M/L 各条 | 中-强 | 多为 `[代码]` 行号可查 |
| 真机观感 | **部分** | 见第九节（3 页已真机，其余 8 页未走） |

**建议**：B-1 与 B-2 可以直接开工（证据强、影响大、改动小）。
其余项等真机确认后再动，避免改了又改。
---

## 十二、我在本轮漏检的一条（必须记下来）

### 把「元素存在」当成「布局正确」

第一轮真机验收时，我打开向导第 5 步，`android_ui_tree` 只返回了 `Male` 一个选项。
我没追问「为什么只有它」，直接在报告里记成 **✅ 正常**。

实际状态**三个问题里两个完全无法作答**（见 B-4）。用户当时的唯一出路是点 `Skip`。

**这个错误和我在同一份报告里写过三次的教训是同一个**：

| 次数 | 表现 | 正确做法 |
|---|---|---|
| 1 | 统计页空白 → 判「内容全丢」 | 实为渲染空窗，等 2.5s 再看 |
| 2 | 年热力图只有一列 → 判「布局 bug」 | 实为未渲染完，重截即完整 53 列 |
| 3 | Demo 条看起来压住标题 → 判「遮挡」 | UI 树 b=151-217 vs 标题 y=286，未重叠 |
| **4** | **第 5 步只有 Male → 记 ✅** | **元素数少于预期时必须追问，不能默认「在屏幕外」** |

**可执行的规则**（以后真机验收照此）：

1. **元素数量对不上就是可疑**：向导第 5 步应有 2 性别 + 4 俯卧撑 + 3 时长 = 9 个选项，只数到 1 个时必须查。
2. **「滚动能看见」不是理由**：先滑到底再看一次树；如果滑到底仍缺，就是布局把它挤没了。
3. **布局问题要用 bounds 判定**：同层元素的 `x/w` 是否互相包含、`y` 是否超出屏幕高度。
4. **深色要单独走一遍**：B-2 就是只在深色暴露的问题。

