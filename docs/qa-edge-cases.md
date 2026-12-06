# 健身模块边界与异常检查（t30）

只读检查，**未改动任何代码**。每条结论标注证据层级：
`[编译]` detekt/lint 报告 · `[拆包]` APK 实测 · `[代码]` 行号+原文 · `[真机]` 截图/adb。
无法验证的显式写 `[仅代码核对，未真机确认]`。

## 0. 基线

`[编译]` `app/build/reports/detekt/detekt.md`：457 个 kt 文件，**Findings (0)**，0 code smells。
`[编译]` `app/build/reports/lint-results-debug.txt`：**0 errors, 546 warnings, 7 hints**；按四个 UI 文件 + `FitnessRepositoryImpl.kt` 的路径串检索，命中 **0** 条（其余 593 处 fitness 相关行均为其他目录的既有 warning）。
`[拆包]` APK `app/build/outputs/apk/debug/PalmNote-1.4.3.apk`，1262 entries。对 7 条空态文案做 `resources.arsc` 字符串探针（UTF-16LE / UTF-8 双编码匹配）：**7/7 命中**。

```
fitness_plans_empty        还没有计划                True
fitness_day_empty          这天还没有训练记录          True
fitness_session_empty      这次训练还没有动作          True
fitness_weight_empty       还没有体重记录             True
fitness_library_empty_fav  收藏夹是空的              True
fitness_stats_empty        这段时间还没有训练          True
fitness_weight_chart_empty 记满两次就会显示趋势线       True
HITS 7 / 7
```

`[真机]` 本轮未接设备，所有界面表现均为代码核对结论。

---

## 1. 空数据：每页显示什么

### 1.1 首页 · 删光计划后的 Plans 区（重点核实项）

**结论：已修复，删光后显示「还没有计划」文字空态，不再是「不渲染任何东西」。**

`[代码]` `FitnessScreen.kt:334-354`：

```kotlin
private fun LazyListScope.planItems(ui: FitnessUiState, actions: FitnessActions) {
    item {
        Spacer(Modifier.height(Spacing.sectionGap))
        PlansHeader(...)
    }
    if (ui.templates.isEmpty()) {
        item { PlansEmptyState() }      // ← 343-346
        return
    }
    items(ui.templates, key = { "template_${it.template.id}" }) { ... }
}
```

`[代码]` `FitnessScreen.kt:363-372` 空态本体，`fillMaxWidth()` + `padding(vertical = 60.dp)` + `textAlign = Center`：

```kotlin
@Composable
private fun PlansEmptyState() {
    Text(
        stringResource(R.string.fitness_plans_empty),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.outline,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 60.dp)
    )
}
```

`[代码]` 文案：`strings.xml:2251` `<string name="fitness_plans_empty">还没有计划</string>`；依据是原版 `pages/templates/index.wxml` 的 `<view wx:if="{{list.length === 0}}" class="empty">还没有计划</view>`（`FitnessScreen.kt:329-330` 的 KDoc 已引）。

`[拆包]` `fitness_plans_empty` 在 resources.arsc 命中 True。

**注意**：`PlansHeader` 在空态时**仍然渲染**（335-342 行在 `if` 之前），所以删光后用户看到的是「标题 + 还没有计划」，而不是一片空白。

### 1.2 首页 · 当日三种空态

`[代码]` `FitnessViewModel.kt:199-214` 的三分支判定：

```kotlin
if (sessions.any { it.dateEpochDay == selected.toEpochDay() }) return null
if (selected.isBefore(today)) return EmptyDayKind.NO_RECORD
if (templates.isEmpty()) return EmptyDayKind.NO_PLAN
return if (templates.none { it.weekday == selected.dayOfWeek.value }) {
    EmptyDayKind.REST_DAY
} else { null }
```

`[代码]` `FitnessScreen.kt:611-651` 把三种 kind 映射成三对文案，并在 `NO_PLAN / REST_DAY` 时给「开始空训练」按钮（`kind == EmptyDayKind.NO_PLAN || kind == EmptyDayKind.REST_DAY`，640 行）。

`[代码]` 文案齐全：`fitness_day_empty` / `fitness_day_empty_hint`（`strings.xml:2252-2253`）、`fitness_start_empty`（`:2236`）。

**一个顺序细节**：`selected.isBefore(today)` 的判断在 `templates.isEmpty()` **之前**（206 vs 207）。所以「过去某天 + 没有任何计划」会归为 `NO_RECORD` 而不是 `NO_PLAN`，此时不会给「开始空训练」按钮（640 行只对 NO_PLAN/REST_DAY 放行）。该分支下用户无法从空态卡直接补记 —— **这是有意的**（KDoc 607-608：「休息日和过去的日子，用户本来就不打算练，给按钮反而干扰」），但与「删光计划后想补记过去某天」这一场景有摩擦。**报告，不建议改**。

### 1.3 训练页 · 零动作

`[代码]` `FitnessSessionScreen.kt:358-371` `SessionEmptyCard()` 两行文案：`fitness_session_empty`「这次训练还没有动作」+ `fitness_session_empty_hint`「点「加动作」从动作库挑一个开始」。

`[拆包]` 两条字符串均命中。

### 1.4 体重页 · 零记录 / 零趋势

`[代码]` `FitnessWeightScreen.kt:184-204` `WeightEmptyHint(onAdd)`：`fitness_weight_empty`「还没有体重记录」+ `fitness_weight_empty_hint` + 一个带 `+` 图标的 `TextButton`（`contentPadding = PaddingValues(0.dp)`）。

`[代码]` `FitnessWeightScreen.kt:261-271` 趋势图空态：`fitness_weight_chart_empty`「记满两次就会显示趋势线」。KDoc（262-265）说明**刻意不照搬**原版 `.chart-none { height: 240rpx }` 的 120dp 占位。

### 1.5 统计页 · buckets 为空时柱状图是否 return

**结论：会 return，不画任何东西，但卡片标题与外壳仍在。**

`[代码]` `FitnessStatsSections.kt:137-140`：

```kotlin
@Composable
private fun BucketChart(buckets: List<StatsBucket>) {
    // 原版 index.js:141：if (buckets.length === 0) return;
    if (buckets.isEmpty()) return
```

`[代码]` `FitnessStatsSections.kt:107-122` 的父级 `StatsChartCard` 无条件渲染 `ModuleCard { 标题; Spacer; BucketChart(buckets) }` —— 因此 buckets 为空时留下的是「只有标题的卡片 + 8dp 空隙」，没有图表。

**与原版差异（值得记一笔）**：原版是 `<view class="card chart-card"><canvas class="chart" style="height:340rpx">`，canvas 元素**自带 340rpx 高度**，所以原版空桶时仍留一块 170dp 的空白画布区；我们 return 后卡片高度收缩到标题一行。两者都不是「画错」，只是空态观感不同。**不建议改**（我们收缩后更省版面）。

`[代码]` 部位分布有显式空守卫：`FitnessStatsSections.kt:92-94` `if (stats.parts.isNotEmpty()) { item { StatsPartsCard(...) } }` —— 空列表整块不渲染，与原版 `<block wx:if="{{stats.parts.length > 0}}">` 一致。

`[代码]` 统计页整体空态：`FitnessStatsScreen.kt:315-322` `if (stats.sessionCount == 0) { Text(fitness_stats_empty); return@ModuleCard }`。

### 1.6 动作库 · 零收藏 / 零自定义

`[代码]` `ExerciseLibraryScreen.kt:174-179` 三分支空态文案：Favorites → `fitness_library_empty_fav`，Custom → `fitness_library_empty_custom`，其余 → `fitness_library_empty`。

`[拆包]` `fitness_library_empty_fav` 命中。`fitness_library_empty_custom` 本轮**未探针**（不在 7 条探针集合内），`[仅代码核对，未真机确认]`。

---

## 2. 删除确认：有没有「一点就删」的数据丢失路径

| 对象 | 是否需要确认 | 证据 | 一点就删？ |
|---|---|---|---|
| 训练记录（整次） | 是 | `FitnessScreen.kt:123` `deleteSession = { pendingDelete = it }`；`:133-141` 弹 `DeleteSessionDialog`；`:146-160` `AlertDialog` | 否 |
| 体重记录 | 是 | `FitnessWeightScreen.kt:474` `IconButton(onClick = { confirming = true })`；`:484-493` 弹 `DeleteWeightDialog` | 否 |
| 训练计划 | 是 | `FitnessPlanEditScreen.kt:87` `onDelete = { confirmDelete = true }`；`:135-151` `AlertDialog` | 否 |
| 单个动作（移除） | 是 | `FitnessExerciseCard.kt:261` `onRemove = { onDialogChange(BlockDialog.REMOVE) }`；`:278-283` `RemoveExerciseDialog` | 否 |
| 单个动作组 | 是 | `FitnessSetList.kt:295-299` 整行 `combinedClickable(onLongClick = { confirming = true })`；`:333-342` `DeleteSetDialog` | 否 |

`[代码]` 每条确认都给「取消」，且确认按钮标红（`color = MaterialTheme.colorScheme.error`）：`FitnessScreen.kt:153`、`FitnessWeightScreen.kt:522`、`FitnessPlanEditScreen.kt:142`、`ExerciseMenuCallbacks.kt:257`。

`[代码]` 删除后的后果在确认框里写明：
- 训练记录：`fitness_delete_confirm`「删除后这次训练的全部组记录都会消失，确定删除？」（`strings.xml:2283`）
- 计划：`fitness_plan_delete_confirm`「删除后这份计划不再出现在列表里。已经练过的记录会保留。」（`:2359`）
- 体重：`fitness_weight_delete_confirm_body`「%1$s · %2$s kg 将被删除，无法恢复。」（`:2383`）
- 动作组：`fitness_delete_set`「删除第 %1$d 组」（`:2299`）

### 2.1 一处「看起来像一点就删」但实际有守卫

`[代码]` 动作组删除有两层：
1. **至少留一组** —— `FitnessRepositoryImpl.kt:446` `if (siblings.size <= 1) return false`（`siblings` 是同 `orderIndex` 的全部组，`:443-445`）。
2. **重排组号** —— `:449-451` 把删除位置之后的组 `setIndex - 1`，保持 1..n 连续。

但 `FitnessSessionViewModel.kt:238-240` 调用 `repository.deleteSet(set)` **没有使用返回值**：

```kotlin
fun deleteSet(set: FitnessSet) {
    viewModelScope.launch { repository.deleteSet(set) }
}
```

**影响**：已确认删除、点了「确认」，但因为只剩一组而被 `return false` 拦下时，**界面不会有任何提示**，用户以为删掉了。

**评级：轻微（P3）**。不构成数据丢失（反而防住了），但构成「操作无反馈」。`[仅代码核对，未真机确认]` —— 未实测点删除最后一组时的界面表现。

---

## 3. 增删后一致性

### 3.1 定制卡副标题（已知的历史问题）

**结论：仍有偏差，且源码 KDoc 已自己承认。**

`[代码]` `FitnessScreen.kt:501-506`：

```
 * 差异：原版按**问卷里选的训练日数**，本模块没有 planPrefs，用**已生成的计划数**代替 ——
 * 两者在「向导按 N 天生成」时相等；若用户事后手动增删计划，数字会偏。这一点**未能完全对齐**。
```

`[代码]` `FitnessScreen.kt:338` `generatedPlanCount = ui.templates.count { it.template.generated }` → `:509` `customised = generatedPlanCount > 0` → `:532` `FitnessPlans.splitSpecSummary(generatedPlanCount)`。

`[代码]` `FitnessPlans.kt:374-382` 的 7 分支表：1→「每周 1 练 · 全身」…6→「每周 6 练 · 推拉腿两轮」，`else`→「每周 7 练 · 含 1 天拉伸」。

**实测推演**（代码推演，非真机）：向导按 3 天生成 → 副标题「每周 3 练 · 拉 / 推 / 腿」。用户随后**删掉 1 份** → `generatedPlanCount = 2` → 副标题变「每周 2 练 · 全身 A / B」。此时实际还是「拉/推/腿」的 2 天残留，文案已失真。

**评级：P2**。非崩溃类，但用户可见的信息错误。修复需要新增 planPrefs 持久化（跨文件改动），**不在本任务范围**。

### 3.2 删组后组号是否重排

**结论：会重排，实现正确。**

`[代码]` `FitnessRepositoryImpl.kt:447-451`：

```kotlin
sessionDao.deleteSet(set.id)
// 重排：删掉的那一组之后的组号整体前移一位，保持 1..n 连续。
siblings
    .filter { it.id != set.id && it.setIndex > set.setIndex }
    .forEach { rest -> sessionDao.updateSet(rest.copy(setIndex = rest.setIndex - 1)) }
```

`[代码]` KDoc 436-439 说明为什么必须显式重排：原版 `index.js:149` 用**数组下标**当组号（`entry.sets.map((st, index) => ({ index, ... }))`），删中间一组后组号自然收拢；我们 `setIndex` 落库，不重排就会留空号。

**一个未验证的边界**：`deleteSet` 的重排**不在事务里**（对比 `moveExercise` 用了 `withTransaction`）。删除 + N 次 `updateSet` 之间若进程被杀，可能留下「少一组但组号有空洞」的状态。`[仅代码核对，未真机确认]`，且需要刻意中断才能触发。**评级：P3**。

### 3.3 上移下移 orderIndex 是否撞号

**结论：不会撞号，实现正确（三值哨兵法 + 事务）。**

`[代码]` `FitnessRepositoryImpl.kt:201-202`：`/** 上移/下移的中间态 orderIndex。负数不可能与真实顺序值（0 起）冲突。 */` `const val TEMP_ORDER_SENTINEL = -1`。

`[代码]` `FitnessRepositoryImpl.kt:463-472`：

```kotlin
override suspend fun moveExercise(sessionId: Long, fromOrder: Int, toOrder: Int) {
    if (fromOrder == toOrder) return
    appDatabase.withTransaction {
        sessionDao.moveOrderIndex(sessionId, fromOrder, TEMP_ORDER_SENTINEL)
        sessionDao.moveOrderIndex(sessionId, toOrder, fromOrder)
        sessionDao.moveOrderIndex(sessionId, TEMP_ORDER_SENTINEL, toOrder)
    }
}
```

`[代码]` DAO 侧 `FitnessSessionDao.kt:349-350`：`UPDATE fitness_sets SET orderIndex = :toOrder WHERE sessionId = :sessionId AND orderIndex = :fromOrder`。

`[代码]` 调用方用**相邻项的 orderIndex**而不是 `±1`：`FitnessSessionViewModel.kt:251-259`，`val neighbor = blocks.getOrNull(if (up) index - 1 else index + 1) ?: return` → `repository.moveExercise(current.id, block.orderIndex, neighbor.orderIndex)`。KDoc 245-249 写明理由：「orderIndex 在移除动作后会留下空号（移除第 2 个动作后变成 0、2、3）…相邻项的 orderIndex 才是真实存在的那一个」。

**边界检查**：首项上移 / 末项下移都被 `?: return` 拦下，不会越界。

### 3.4 appendExercise 的新 orderIndex

`[代码]` `FitnessRepositoryImpl.kt:491` `val nextOrder = (existing.maxOfOrNull { it.orderIndex } ?: -1) + 1` —— 取当前最大值 +1，不会撞号；空训练时 `?: -1` → 首个为 0。

**但**：`removeExercise`（`:475-481`）删完不留空位、也不重排，所以 orderIndex 会留下空洞。这与 3.3 KDoc 的描述一致，且 `moveExercise` 已按「相邻项」而非「±1」取值来兼容空洞 —— 三处设计是自洽的。

---

## 4. 边界值

| 项 | 输入 | 收敛点 | 证据 | 结果 |
|---|---|---|---|---|
| 体重 = 0 | 0 | 双重拦截 | ① `FitnessWeightScreen.kt:577` `if (value != null && value > 0f) onConfirm(...)` ② `FitnessWeightViewModel.kt:137` `if (weightKg <= 0f) return` | 静默不保存（无提示） |
| 体重 = 负 | -5 | 输入层就挡 | `FitnessWeightScreen.kt:568` `kg = t.filter { it.isDigit() || it == '.' }` —— 负号根本打不进去 | 无法输入 |
| 体重超大 | 9999 | 仓储钳制 | `FitnessRepositoryImpl.kt:736` `weightKg = weightKg.coerceIn(20f, 300f)` | 落库为 300 |
| 年龄 10 | 10 | 通过 | `FitnessProfileViewModel.kt:108` `age.coerceIn(10, 95)`；`FitnessProfileScreen.kt:261-262` `AGE_MIN = 10` / `AGE_MAX = 95` | 接受 |
| 年龄 95 | 95 | 通过 | 同上 | 接受 |
| 年龄 9 / 96 | 越界 | UI 不提交 | `FitnessProfileScreen.kt:247` `if (v != null && v in AGE_MIN..AGE_MAX) { onConfirm(v) }` —— 越界时**按钮点了没反应** | 静默拒绝 |
| 年龄（向导） | 任意 | **口径不一致** | `FitnessWizardViewModel.kt:72` `age.coerceIn(14, 90)`（个人资料页是 10..95） | 两处范围不同 |
| 组数 = 1 | 1 | 通过 | `FitnessPlanEditViewModel.kt:132` `sets.coerceIn(1, 12)` | 接受 |
| 组数 极大 | 99 | 钳到 12 | 同上 | 落库 12 |
| 次数 | 0 / 100 | `coerceIn(0, 100)` | `FitnessPlanEditViewModel.kt:134` | 接受 0 |
| 计时秒数 | 0 / 600 | `coerceIn(0, 600)` | `FitnessPlanEditViewModel.kt:137` | 接受 |
| 组间休息 | 任意 | `coerceIn(15, 600)` | `FitnessRest.kt:49-52, 89` `MIN_REST_SEC = 15` / `MAX_REST_SEC = 600` | 钳制 |
| 向导天数 | 1..7 | UI 只有 1..7 chip | `FitnessWizardScreen.kt:146-153` `for (n in 1..7)`；VM `FitnessWizardViewModel.kt:59-61` **无钳制** | UI 限制，直接调 VM 可越界 |

### 4.1 两处值得单独说明

**A. 年龄两套范围（P3）**
`FitnessProfileViewModel.kt:108` 用 `coerceIn(10, 95)`（注释 107 行写明「原版 EDIT_FIELDS.age 是 min:10 / max:95；此处原为 14..90，属我们自己收紧的范围，已对齐」），而 `FitnessWizardViewModel.kt:72` 仍是 `coerceIn(14, 90)`。
同一个 `age` 语义在两个入口给不同区间，向导生成的计划会用到 `answers.age`（`FitnessWizard.kt:137` `age = answers.age` → `FitnessPlans.Profile`）。**报告，不改**（改它属于本轮以外的口径统一）。

**B. 体重 0 / 越界全部静默（P2）**
`FitnessWeightScreen.kt:575-578` 的确认按钮：
```kotlin
onClick = {
    val value = kg.toFloatOrNull()
    if (value != null && value > 0f) onConfirm(value, note, date)
}
```
输入为空或 0 时**点击无任何反馈**，`AlertDialog` 也不关。用户会重复点。`FitnessWeightViewModel.kt:137` 里还有第二道 `if (weightKg <= 0f) return`，同样静默。
对比：`FitnessPlanEditScreen.kt:85` 在计划名为空时会弹 `showNameError` 弹窗（`fitness_plan_name_required`）。**同一个仓里对"必填为空"有两种处理方式**。
**评级：P2**，建议对齐成弹提示，但**不在本任务范围**（只读）。

**C. 体重上界只在下层提示，UI 不预告（P3）**
`coerceIn(20f, 300f)` 在仓储层（`FitnessRepositoryImpl.kt:736`），UI 输入框允许打 `9999`。用户输入 9999、保存成功、列表里却显示 300 —— 数值被静默改写。`[仅代码核对，未真机确认]`。

---

## 5. 汇总

| 级别 | 条数 | 明细 |
|---|---|---|
| P2 | 3 | 定制卡副标题失真（3.1）；体重 0/越界静默无反馈（4.1-B）；体重上界静默改写（4.1-C） |
| P3 | 4 | 删最后一组无反馈（2.1）；deleteSet 重排不在事务（3.2）；年龄两套范围（4.1-A）；过去某天+无计划不给补记按钮（1.2） |
| 已确认正确 | 5 | 删光计划有文案空态；四类删除全部二次确认；删组组号重排；上移下移哨兵+事务不撞号；appendExercise 取 max+1 |

**没有发现「一点就删」的数据丢失路径**。四类删除（记录/体重/计划/动作/组）全部经过 AlertDialog 确认，且确认框写明后果。

### 未能验证的项

- `[仅代码核对，未真机确认]`：1.2 的三种空态在真机上的实际排版；2.1 删最后一组的界面表现；3.2 的中断一致性；4.1-C 的静默改写体感。
- `fitness_library_empty_custom` 未做 APK 探针（不在本轮 7 条集合内），仅代码核对。
- 原版对拍照比对：本轮只按任务范围读我们自己的代码，未回头核对 `pages/train`、`pages/weight`、`pages/session` 原文。
