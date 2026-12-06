# 健身模块 功能主流程核查（t29）

**性质**：只读核查，**未改任何代码**。所有结论标注证据层级。
**核查时间**：2026-12-06 16:40 前后。

## 证据层级说明

| 标记 | 含义 |
|---|---|
| `[编译]` | detekt / lint 报告实测 |
| `[拆包]` | APK 内 dex / resources.arsc 实测（python zipfile） |
| `[代码]` | 源文件行号 + 片段原文 |
| `[仅代码核对，未真机确认]` | 读到了代码路径，但没有真机运行过 |

**本轮没有跑 gradle**（窗口给了 verifier）。`[编译]` 与 `[拆包]` 用的是现有产物，见 §0。

---

## 0. 基线产物实测

`[拆包]` APK：`app/build/outputs/apk/debug/PalmNote-1.4.3.apk`，**42,930,726 B，15:44:35**。
用 python zipfile 读 `resources.arsc`，按字节搜 key 名，命中数：

| 搜的字符串 | 命中 |
|---|---|
| `fitness_weight_date` | **1** |
| `fitness_weight_chart_empty` | **1** |
| `fitness_weight_delete_confirm_title` | **1** |
| `fitness_weight_delete_confirm_body` | **1** |
| `fitness_add_set` | **1** |
| `fitness_ex_menu_rest` | **1** |
| `fitness_rest_sheet_small` | **1** |

→ 说明 t17（加组删组）、t21（三点菜单）、t25（体重页四项）的**新增文案全部进了 APK**。
APK 共 1262 个 entry，含多个 `classes*.dex` 与 `resources.arsc`。

`[编译]` detekt：`app/build/reports/detekt/detekt.txt` **0 行**、`core/.../detekt.txt` **0 行**。
`[编译]` lint：`app/build/reports/lint-results-debug.txt` → **0 errors, 547 warnings, 7 hints**。

**注意**：这两份报告是别人上次构建留下的，不是本轮产出；但它们对应的源码与当前工作区一致（见下条），可作参考。
`[拆包]` 最新源码 mtime 14:08:55（`ExerciseDetailScreen.kt`）早于 APK 的 15:44:35 → 报告与源码同批。

---

## 1. 导航链路（逐个页面，起点 → 中间 → 终点）

路由定义 `[代码]` `ui/navigation/Routes.kt`：
- `Fitness`（:146）、`FitnessSession(sessionId)`（:150）、`FitnessPlanEdit(templateId)`（:154）、
  `FitnessWeight`（:163）、`FitnessExerciseDetail(exerciseId)`（:167）、`FitnessReport(sessionId)`（:177）、
  `FitnessWizard`（:181）、`FitnessProfile`（:185）、`FitnessStats`（:189）、
  `FitnessLibraryBrowse`（:193）、`FitnessMine`（:197）

`Routes.kt:140-143` 明确写了**刻意不做第四个 tab**：「健身模块本身不需要那样强的常驻入口 —— 首页快捷动作与设置页都能进」。

### 1.1 健身首页 `Fitness`

`[代码]` `AppNavigation.kt:384-397`：
```kotlin
composable<Fitness> {
    FitnessScreen(
        onBack = { navController.popBackStack() },
        onOpenSession = { sessionId -> navController.navigate(FitnessSession(sessionId)) },
        onEditPlan = { templateId -> navController.navigate(FitnessPlanEdit(templateId)) },
        onNewPlan = { navController.navigate(FitnessPlanEdit(0L)) },
        onOpenMine = { navController.navigate(FitnessMine) },
        onOpenWizard = { navController.navigate(FitnessWizard) }
    )
}
```
入口链路：`Dashboard.onNavigateToFitness`（`AppNavigation.kt:909`）→ `Fitness`。

### 1.2 → 我的 `FitnessMine`（体重/统计/库/设置/隐私的中转）

`[代码]` `AppNavigation.kt:425-434`，五个出口：
```kotlin
onOpenWeight = { navController.navigate(FitnessWeight) },
onOpenStats = { navController.navigate(FitnessStats) },
onOpenProfile = { navController.navigate(FitnessProfile) },
onOpenLibrary = { navController.navigate(FitnessLibraryBrowse) },
onOpenPrivacy = { navController.navigate(PrivacyPolicy) }
```
`[代码]` `FitnessMineScreen.kt:130-139` 五个 `MineEntry` 与上述一一对应。

### 1.3 体重页 `FitnessWeight`

`[代码]` `AppNavigation.kt:467-469` `FitnessWeightScreen(onBack = { navController.popBackStack() })`。
**唯一入口**是 `FitnessMine`（`FitnessMineScreen.kt:130`）。
`[仅代码核对，未真机确认]` 从健身首页到体重页要经过「我的」中转，不是一跳直达。

### 1.4 统计页 `FitnessStats`

`[代码]` `AppNavigation.kt:417-419`。入口：`FitnessMineScreen.kt:131`（「我的」里）。

### 1.5 设置页 `FitnessProfile`

`[代码]` `AppNavigation.kt:421-423`。入口：`FitnessMineScreen.kt:137`。

### 1.6 动作库 `FitnessLibraryBrowse`

`[代码]` `AppNavigation.kt:437-442`，浏览模式：点卡片进详情。
```kotlin
composable<FitnessLibraryBrowse> {
    ExerciseLibraryScreen(
        onBack = { navController.popBackStack() },
        onOpenDetail = { id -> navController.navigate(FitnessExerciseDetail(id)) }
    )
}
```
入口：`FitnessMineScreen.kt:134`。

### 1.7 计划向导 `FitnessWizard`

`[代码]` `AppNavigation.kt:444-449`：
```kotlin
onCancel = { navController.popBackStack() },
onGenerated = { navController.popBackStack() }
```
入口：`FitnessScreen` 的 `onOpenWizard`（`AppNavigation.kt:395`）。
`[仅代码核对，未真机确认]` 生成成功后 `popBackStack()` 回到首页，**不自动进入新计划**，需要用户自己在列表里找到它。
（原版 `index.js:328-336` 是 `wx.navigateBack({ fail: () => wx.switchTab(...) })`，同样回列表。）

### 1.8 计划编辑 `FitnessPlanEdit`

`[代码]` `AppNavigation.kt:471-477`。入口两个：
- 新建：`onNewPlan = { navController.navigate(FitnessPlanEdit(0L)) }`（`AppNavigation.kt:393`）
- 编辑已有：`onEditPlan = { templateId -> navController.navigate(FitnessPlanEdit(templateId)) }`（:390-392）

保存后 `[代码]` `FitnessPlanEditViewModel.kt:157-174` `save(onSaved)` → `repository.saveTemplate(...)` → `onSaved()`，
而 `onSaved` 在 Screen 里接的是 `onBack`（`FitnessPlanEditScreen.kt:85` `viewModel.save(onBack)`）→ 回到首页。**闭环成立**。

### 1.9 训练页 `FitnessSession`

`[代码]` `AppNavigation.kt:399-415`。入口：`FitnessScreen` 的 `onOpenSession`（:387-389）。
两个来源：
- 空训练：`FitnessViewModel.startEmpty(onStarted)`（`FitnessViewModel.kt:401`）
- 按计划开练：`actions.startTemplate(preview)`（`FitnessScreen.kt:256/350`）

### 1.10 动作详情 `FitnessExerciseDetail`

`[代码]` `AppNavigation.kt:459-465`。入口两个：
- 训练页缩略图：`onOpenMediaDetail = { id -> navController.navigate(FitnessExerciseDetail(id)) }`（:404-406）
- 动作库卡片：`onOpenDetail = { id -> navController.navigate(FitnessExerciseDetail(id)) }`（:440）

### 1.11 训练总结 `FitnessReport`

`[代码]` `AppNavigation.kt:451-457` + 结束链路（:409-413）：
```kotlin
onFinished = { id ->
    navController.navigate(FitnessReport(id)) {
        popUpTo<FitnessSession> { inclusive = true }
    }
}
```
→ **结束训练会把训练页从回退栈移除**，从总结页返回不会回到「已结束的训练」。设计正确。

### 1.12 导航链路小结

| 页面 | 可达 | 入口数 | 出发路径 |
|---|---|---|---|
| Fitness | 是 | 1 | Dashboard 快捷入口（:909） |
| FitnessMine | 是 | 1 | 首页顶栏（:394） |
| FitnessWeight | 是 | 1 | 我的 → 体重 |
| FitnessStats | 是 | 1 | 我的 → 统计 |
| FitnessProfile | 是 | 1 | 我的 → 设置 |
| FitnessLibraryBrowse | 是 | 1 | 我的 → 动作库 |
| FitnessWizard | 是 | 1 | 首页「向导」 |
| FitnessPlanEdit | 是 | 2 | 首页「新建」/ 计划行「编辑」 |
| FitnessSession | 是 | 2 | 空训练 / 按计划开练 |
| FitnessExerciseDetail | 是 | 2 | 训练页缩略图 / 动作库卡片 |
| FitnessReport | 是 | 1 | 训练结束（自动跳转，训练页出栈） |

**无孤立页面**：11 个路由全部有至少一个入口。

---

## 2. 状态持久化

### 2.1 向导答案：**未持久化**（重要缺口）

`[代码]` `FitnessWizardViewModel.kt` 全文 grep `repository\.` 只有两处写操作：
```kotlin
:129  repository.setExperienced(current.answers.experience != FitnessWizard.Experience.BEGINNER)
:149  if (templates.isNotEmpty()) repository.createPlanBatch(templates)
```

`answers` 的九个字段（`FitnessWizard.kt:24-36`）中，**只有 `experience` 被间接转成一个布尔落库**，其余八个：
`daysPerWeek` / `goal` / `place` / `homeEquipment` / `gender` / `age` / `pushUpLevel` / `duration` **全部丢弃**。

`[代码]` 全仓 grep `planPrefs` / `PlanPrefs`：**13 处命中，全部在 `docs/*.md` 与 `FitnessScreen.kt` 的注释里**，
源文件中**没有任何 planPrefs 字段或 DataStore key**。
`PreferencesManager.kt:136-168` 的健身相关 key 只有：`FITNESS_EXPERIENCED` / `FITNESS_GENDER` / `FITNESS_AGE` /
`FITNESS_PUSHUP_LEVEL` / `FITNESS_BODY_WEIGHT` / `FITNESS_FAVORITE_IDS` / `FITNESS_TARGET_WEIGHT`，**没有 planPrefs**。

**后果**：用户答完向导、生成计划后，重开 App 再进向导 —— 所有答案回到 `FitnessWizard.Answers()` 的硬默认值
（`daysPerWeek = 3` / `goal = HYPERTROPHY` / `experience = INTERMEDIATE` / `place = GYM` / `homeEquipment = {DUMBBELL}` /
`gender = MALE` / `age = 28` / `pushUpLevel = L6_15` / `duration = STANDARD`，见 `FitnessWizard.kt:24-36`）。

**与 captain 的判断一致**：确实只落了 experienced 布尔，planPrefs 不存在。
**级别**：**高**（不是数据丢失，但「答过的问卷全忘」会让用户每次重答九项）。
原版对照见 `docs/fitness-align-planwizard.md:27`：原版 `storage.js:480` 写 `planPrefs`。

### 2.2 体重目标：持久化

`[代码]` `PreferencesManager.kt:647-656`：`fitnessTargetWeight` 读 `FITNESS_TARGET_WEIGHT`，
`setFitnessTargetWeight` 写入 / `null` 时 `remove`。→ 重启后仍在。

### 2.3 收藏：持久化

`[代码]` `PreferencesManager.kt:659-688`：`FITNESS_FAVORITE_IDS` 逗号分隔字符串，
`toggleFitnessFavorite` 增删后 `joinToString(",")` 写回。
`FitnessSessionViewModel.kt:92-96` 读 `preferences.fitnessFavoriteIds`、写 `preferences.toggleFitnessFavorite`。
→ 重启后仍在。

### 2.4 体重记录：持久化（Room）

`[代码]` `FitnessWeightDao.observeAll()` → `SELECT * FROM fitness_weights ORDER BY epochDay DESC`；
仓储 `FitnessRepositoryImpl` 的 `upsertWeight` 走 Room。→ 重启后仍在。

### 2.5 计划模板：持久化（Room）

`[代码]` `FitnessPlanEditViewModel.kt:162` `repository.saveTemplate(...)`；
`createPlanBatch`（`FitnessRepositoryImpl.kt:349`）写 `fitness_templates` 表。→ 重启后仍在。

### 2.6 经验开关：持久化

`[代码]` `PreferencesManager.kt:622-627` `FITNESS_EXPERIENCED` + `setFitnessExperienced`。

### 2.7 健身画像其余字段：可写但无调用方

`[代码]` `PreferencesManager.kt:690-697` `setFitnessProfile(prefs)` 只写四个：
`FITNESS_GENDER` / `FITNESS_AGE` / `FITNESS_PUSHUP_LEVEL` / `FITNESS_BODY_WEIGHT`。
**可写**，但 `[代码]` 全仓 grep `setFitnessProfile` 只在 `PreferencesManager` 自身定义处出现，**调用方为 0**。
`[仅代码核对，未真机确认]` 设置页（`FitnessProfileScreen`）是否通过别的路径落库，需单独确认。

---

## 3. 日期与预填

### 3.1 体重弹层：默认今天 / 上限今天 / 预填最新值，三项齐全

`[代码]` `FitnessWeightScreen.kt`：
```kotlin
:134  initialKg = ui.trend.latestKg,
:552      initialKg: Float?,
:556      var kg by remember { mutableStateOf(initialKg?.let { formatWeight(it) } ?: "") }
:558      var date by remember { mutableStateOf(LocalDate.now()) }
:668      val todayUtc = remember { LocalDate.now().toEpochDay() * MILLIS_PER_DAY }
:670      initialSelectedDateMillis = current.toEpochDay() * MILLIS_PER_DAY,
:672          override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= todayUtc
:679      state.selectedDateMillis?.let { millis ->
:680          onPick(LocalDate.ofEpochDay(millis / MILLIS_PER_DAY))
:697  private const val MILLIS_PER_DAY = 86_400_000L
```
默认今天（:558）、上限今天（:672 `<= todayUtc`）、预填最新值（:134/:556）。
`[拆包]` 四条相关文案在 APK 内命中各 1 次（§0）。

### 3.2 引导页 / 训练页选中日一致性

`[代码]` `FitnessViewModel.kt`：
```kotlin
:132  private val selectedDay = MutableStateFlow(LocalDate.now())
:355  selectedDay.value = date
:359  selectedDay.value = selectedDay.value.plusWeeks(offsetWeeks.toLong())
:364  selectedDay.value = LocalDate.now()   // 「回到今天」
:382  dateEpochDay = selectedDay.value.toEpochDay(),
```
→ 首页选中日**确实**通过 `startSession` 传给了会话（:382）。

但**训练页本身不显示日期**：`FitnessSessionScreen` 入参只有 `sessionId`（`Routes.kt:150`），
日期只存在会话行里。所以「引导页与训练页选中日一致」在 UI 层**无法直接观测** ——
用户看到的是会话标题，不是日期。
`[仅代码核对，未真机确认]` 需真机验证：在某个历史日期开练 → 结束后总结页显示的日期是否与所选一致。

---

## 4. 主流程连走：建计划 → 开练 → 记录组 → 结束 → 看总结

| 步骤 | 代码路径 | 状态 |
|---|---|---|
| 1. 建计划 | `FitnessPlanEditScreen` → `FitnessPlanEditViewModel.save()`（:157）→ `saveTemplate` → `onSaved()` = `onBack` | 闭环 |
| 2. 从计划开练 | `FitnessScreen` `PlanRowActions`（:893-909）→ `actions.startTemplate(preview)`（:256/350） | 通 |
| 3. 进训练页 | `FitnessViewModel.startEmpty/startTemplate` → `onStarted(sessionId)` → `navigate(FitnessSession(id))` | 通 |
| 4. 记录组 | `SetRow` 点击 → `onEdit` → `SetValueDialog` → `updateSetValues`；完成 → `DoneToggle` → `toggleSet` → `updateSet` | 通 |
| 5. 加/删组 | `AddSetRow` → `insertSet`；长按/点组号 → `DeleteSetDialog` → `deleteSet`（至少留一组） | 通（t17 落地，`[拆包]` `fitness_add_set` 命中 1） |
| 6. 结束 | `SessionTopBar`「结束」→ `confirmFinish` → `viewModel.finish { onFinished(id) }`（:288-291 `finishSession`） | 通 |
| 7. 跳总结 | `onFinished` → `navigate(FitnessReport(id))` + `popUpTo<FitnessSession>{inclusive=true}`（:409-413） | 通，训练页出栈 |
| 8. 总结页 | `SessionReportScreen(sessionId)` | 渲染，**但空态缺失**，见 4.1 |

### 4.1 总结页空态缺失（Routes.kt 注释已自认）

`[代码]` `Routes.kt:172-174` 注释原文：
> 注意「对比」只在**逐动作数据非空时**才渲染（见 SessionReportScreen 的 items(ui.rows)）。
> 空数据时页面只剩一张汇总卡、下方大片留白 —— 2026-12-06 真机截图发现该空态无提示，需要补空态文案。

`[代码]` `SessionReportScreen.kt:100-105`：
```kotlin
if (ui.report?.personalRecords?.isNotEmpty() == true) { item { PersonalRecordCard(ui) } }
items(ui.rows, key = { "d_" + it.delta.exerciseId }) { row -> DeltaRowCard(row) }
```
`[代码]` grep `fitness_report_empty` / `rows.isEmpty` / `empty` in `SessionReportScreen.kt` → **0 命中**。

**结论**：训练时一组都没做（或全部动作无可比数据）时，总结页只有一张汇总卡、下方空白、无任何提示。
`[仅代码核对，未真机确认]` 级别：中（不影响功能，影响观感与「页面是不是坏了」的误判）。
（captain 在 t21 时说过「summary 页空白这条我来定」，此处仅记录现状。）

### 4.2 主流程无断点

`[仅代码核对，未真机确认]` 八步之间每一跳都有明确导航回调，未发现「点了没反应」的死按钮。
唯一需真机确认的是 3.2 的日期一致性。

---

## 5. 汇总

| # | 项 | 结论 | 级别 |
|---|---|---|---|
| 1 | 11 个路由全部可达，无孤立页 | 通过 | — |
| 2 | **向导答案未持久化**（8/9 字段丢弃，无 planPrefs） | 不通过 | **高** |
| 3 | 体重目标 / 收藏 / 体重记录 / 计划模板 / 经验开关 | 持久化 | — |
| 4 | `setFitnessProfile` 调用方为 0 | 待查 | 中 |
| 5 | 体重弹层：默认今天 + 上限今天 + 预填最新值 | 三项齐全 | — |
| 6 | 首页选中日传给会话（`dateEpochDay`） | 通过 | — |
| 7 | 训练页不显示日期，一致性只能真机验 | 未确认 | — |
| 8 | 主流程 8 步无断点 | 通过 | — |
| 9 | 总结页空态缺失 | 已知缺陷 | 中 |

### 最该处理的两项

1. **向导答案不落库**（高）—— 用户每次重进向导都要重答九项。
   最小改动：给 `PreferencesManager` 加一组 `FITNESS_PLAN_*` key，在 `generate()` 时写入 `answers`。
   修法详见 `docs/fitness-align-planwizard.md` §二。
2. **总结页空态**（中）—— 补一句「本次没有可对比的动作」即可。

---

## 附：本轮核查方法

```bash
# 导航
grep -n "composable<Fitness" app/src/main/java/com/palmnote/ui/navigation/AppNavigation.kt
# 持久化
grep -rn "planPrefs\|PlanPrefs" --include=*.kt .        # 0 处源文件命中
grep -n "FITNESS_" core/src/main/java/com/palmnote/data/datastore/PreferencesManager.kt
# 拆包（不跑 gradle）
python -c "import zipfile; z=zipfile.ZipFile('app/build/outputs/apk/debug/PalmNote-1.4.3.apk'); print(z.read('resources.arsc').count(b'fitness_weight_date'))"
```

**未做的事**：没跑 gradle（窗口给 verifier）、没真机点击、没读他人正在编辑的文件的未提交状态。
