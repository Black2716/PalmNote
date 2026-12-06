# t32 · 静态检查复核：554 条 lint 告警分类

- 审计时间：2026-12-06
- 数据源：`app/build/reports/lint-results-debug.xml`（15:47:43，679,885 B）· `app/build/reports/detekt/`（15:37:34）· `config/detekt/baseline.xml`（604 行）· APK 拆包
- **本轮只检查、只报告，未改任何代码。**

## 0. 先说结论

| 层 | 事实 |
|---|---|
| `[编译]` | lint 共 **554 条**：**547 Warning + 7 Hint，0 Error**（与任务书一致） |
| `[编译]` | 其中 **fitness 模块源码（`ui/fitness/*.kt`，33 文件 / 10,030 行）命中 0 条** |
| `[编译]` | fitness 相关只有 **28 条 `UnusedResources`**，全部指向 `res/values/strings.xml` 的 `fitness_*` 字符串 |
| `[编译]` | detekt 全项目 **0 issue**（`detekt.txt` 0 字节，`detekt.xml` 空 checkstyle） |
| `[编译]` | detekt baseline **没有任何 fitness 模块的 suppression** |
| `[代码]` | fitness 目录 **HardcodedText 0 处**；三语 `fitness_*` key 各 **302 个，完全对齐** |
| `[代码]` | **发现 1 处真缺陷 P1**：热力格 12dp 直接挂 `clickable`，触摸区远低于 48dp —— 且我们自己的文档早已警告（§5.1） |

**「0 errors」确实不等于没问题，但问题不在 lint 能看见的地方**：fitness 的 lint 源码级告警是 0，唯一可操作的是 28 条未使用字符串；真正的缺陷要靠代码核对（§5）与真机（本轮未做）。

---

## 1. lint 告警总账（`[编译]`）

### 1.1 按严重度

| severity | 条数 |
|---|---|
| Warning | 547 |
| Hint | 7 |
| Error | **0** |

### 1.2 按 category

| category | 条数 | 主要 issue id |
|---|---|---|
| Correctness | 199 | UnusedAttribute 157 · NewerVersionAvailable 16 · GradleDependency 8 · ModifierParameter 6 · InlinedApi 3 · DiscouragedApi 3 · 其余各 1 |
| Performance | 141 | UnusedResources 95 · DisableBaselineAlignment 13 · NestedWeights 12 · ObsoleteSdkInt 7 · AutoboxingStateCreation 7 · UseCompoundDrawables 2 · UselessParent 2 · StaticFieldLeak/UsableSpace/UselessLeaf 各 1 |
| Usability | 53 | **SmallSp 53** |
| Correctness:Messages | 47 | 全部 `PluralsCandidate` |
| Productivity | 47 | 全部 `UseKtx` |
| Internationalization | 42 | **HardcodedText 41 · SetTextI18n 1** |
| Usability:Icons | 20 | IconDuplicates 18 · MonochromeLauncherIcon 2 |
| Security | 2 | — |
| Usability:Typography | 2 | TypographyDashes 2 |
| Correctness:Chrome OS | 1 | ChromeOsAbiSupport 1 |

### 1.3 按 issue id（全量降序）

| id | 条数 |
|---|---|
| UnusedAttribute | 157 |
| UnusedResources | 95 |
| SmallSp | 53 |
| UseKtx | 47 |
| HardcodedText | 41 |
| PluralsCandidate | 25 |
| UnusedQuantity | 22 |
| IconDuplicates | 18 |
| NewerVersionAvailable | 16 |
| DisableBaselineAlignment | 13 |
| NestedWeights | 12 |
| GradleDependency | 8 |
| ObsoleteSdkInt | 7 |
| AutoboxingStateCreation | 7 |
| ModifierParameter | 6 |
| InlinedApi · DiscouragedApi | 3 · 3 |
| UseCompoundDrawables · UselessParent · TypographyDashes · MonochromeLauncherIcon | 2 · 2 · 2 · 2 |
| ApplySharedPref · OldTargetApi · BatteryLife · SourceLockedOrientationActivity · ComposableNaming · PxUsage · ChromeOsAbiSupport · UnprotectedSMSBroadcastReceiver · DataExtractionRules · StaticFieldLeak · UsableSpace · UselessLeaf · SetTextI18n | 各 1 |

### 1.4 按包分布（fitness 确实不在里面）

| 包 | 条数 |
|---|---|
| ui/settings | 16 |
| ui/life | 13 |
| ui/widget | 13 |
| feature/autobill | 11 |
| ui/backup | 6 |
| data | 6 |
| feature/vault | 5 |
| data/backup | 4 |
| ui/bills | 2 |
| MainActivity.kt / PalmNoteApp.kt / data/worker | 各 1 |
| **ui/fitness** | **0** |

### 1.5 报告确实覆盖了 fitness 新代码（交叉验证）

报告时间 **15:47:43**，晚于 fitness 全部源文件的 mtime：

| 文件 | mtime |
|---|---|
| `FitnessWeightScreen.kt` | 15:36:53 |
| `core/.../FitnessPlans.kt` | 15:28:57 |
| `FitnessViewModel.kt` | 15:22:37 |
| `core/.../FitnessRest.kt` | 15:06:19 |
| `FitnessStatsScreen.kt` / `FitnessScreen.kt` | 更早 |

所以「fitness 源码 0 条」**不是缓存过期**。原始 XML 里直接搜 `FitnessScreen` / `FitnessStats` / `FitnessPlanEdit` / `ExercisePickerSheet` / `FitnessWeightScreen` 字面量，**全部未命中**。

---

## 2. 无障碍类（任务重点之一）

### 2.1 lint 结果：相关 id 全部 0

| id | 条数 |
|---|---|
| `ContentDescription` | **0** |
| `ClickableViewAccessibility` | **0** |
| `TouchTargetSizeCheck` | **0** |

**这不代表无障碍没问题** —— 这三个检查器主要面向传统 View 体系与 XML 布局；Compose 的图标语义走 `Modifier.semantics`，lint 没有对应检查器。只能靠代码核对。

### 2.2 代码核对：8 处 `contentDescription = null`，逐处看过上下文

| # | 位置 | 上下文 | 判定 |
|---|---|---|---|
| 1 | `ExercisePickerSheet.kt:198` | 搜索框 `leadingIcon` | 装饰，可忽略 —— 输入框有 placeholder |
| 2 | `FitnessMineScreen.kt:224` | 入口行行首图标 | 装饰，可忽略 —— 同行 `entry.title` 是正文 |
| 3 | `FitnessMineScreen.kt:238` | 入口行行尾箭头 | 装饰，可忽略 —— 整行可点，`heightIn(min = 52.dp)` |
| 4 | `FitnessProfileScreen.kt:212` | 资料行行尾箭头 | 装饰，可忽略 —— 同行有 label + 数值 |
| 5 | `FitnessScreen.kt:546` | 定制计划卡箭头 | 装饰，可忽略 —— 整卡可点、主副标题齐 |
| 6 | `FitnessScreen.kt:751` | 训练记录卡箭头 | 装饰，可忽略 —— 整卡可点 |
| 7 | `SessionReportScreen.kt:184` | 破纪录卡 `EmojiEvents` | 装饰，可忽略 —— 紧邻 `fitness_report_pr` 文字 |
| 8 | `ExerciseDetailScreen.kt:271` | `AsyncImage` 海报 | 装饰，可忽略 —— 纯视觉背景 |

> **8/8 都是纯装饰图标，没有一处是「唯一语义载体」**，不需要补 `contentDescription`。

### 2.3 「图标无描述但整行可点」模式核对

`[代码]` fitness 目录 **42 处 `.clickable`**。凡「图标在可点容器内且无描述」的，容器内都有可读文本：

- `FitnessMineScreen.kt:216` `.clickable(onClick = entry.onClick)` + `229` `Text(entry.title…)`
- `FitnessProfileScreen.kt:189` `.clickable { editing = true }` + 同行 label 与数值
- `FitnessScreen.kt:510` `ModuleCard(... .clickable(onClick = onClick))` + 主副两行文本

**未发现「只有一个无描述图标、且没有可读文本」的可点控件。**

---

## 3. 国际化类（任务重点之二）

### 3.1 lint 结果：fitness 0 条

| id | 条数 | 分布 |
|---|---|---|
| `HardcodedText` | 41 | **全部在 `res/layout/widget_*.xml`**（widget_todo_preview 8、widget_bill_v22_bar 4、widget_net_v22_bar 4、widget_habit_v22_bar 3、widget_todo_unified 3…）；**fitness 0** |
| `SetTextI18n` | 1 | `feature/autobill/PaymentConfirmAccessibilityService.kt` |
| `MissingTranslation` | **0** | — |

### 3.2 代码核对：fitness 硬编码中文

`[代码]` 精确 grep `Text\("[^"]*[\u4e00-\u9fff]` 在 `ui/fitness` → **0 命中**。

`[代码]` 对照 `grep "stringResource\(R\.string\.fitness_[a-z_]+\)"` → **266 处**。可见文案全部走 `strings.xml`。

### 3.3 三语文案对齐（精确计数）

| 文件 | `fitness_*` key 数 |
|---|---|
| `values/strings.xml` | **302** |
| `values-zh/strings.xml` | **302** |
| `values-en/strings.xml` | **302** |
| 并集 | **302**（三方完全一致，无一方缺失） |

> **fitness 的国际化是干净的**：无硬编码中文、无缺失翻译、三语 key 完全对齐。

---

## 4. fitness 独有的 28 条 UnusedResources

### 4.1 清单（lint 原文）

`UnusedResources` 全项目 95 条，其中 message 含 `fitness_` 的 **28 条**：

| # | key | 行号（values/strings.xml） |
|---|---|---|
| 1 | `fitness_entry_sub` | 2228 |
| 2 | `fitness_today` | 2229 |
| 3 | `fitness_plans_count` | 2239 |
| 4 | `fitness_day_empty` | 2252 |
| 5 | `fitness_day_empty_hint` | 2253 |
| 6 | `fitness_stats_minutes` | 2259 |
| 7 | `fitness_stats_days_count` | 2260 |
| 8 | `fitness_stats_volume_kg` | 2261 |
| 9 | `fitness_volume_unit` | 2278 |
| 10 | `fitness_set_index` | 2294 |
| 11 | `fitness_rest_sheet_big` | 2311 |
| 12 | `fitness_part_all` | 2327 |
| 13 | `fitness_plan_saved` | 2356 |
| 14 | `fitness_rest_done` | 2366 |
| 15 | `fitness_weight_note` | 2370 |
| 16 | `fitness_weight_delta_total` | 2373 |
| 17 | `fitness_weight_today` | 2388 |
| 18 | `fitness_profile_desc` | 2390 |
| 19 | `fitness_profile_desc_unknown` | 2391 |
| 20 | `fitness_profile_experienced` | 2392 |
| 21 | `fitness_profile_experienced_sub` | 2393 |
| 22 | `fitness_media_downloading` | 2397 |
| 23 | `fitness_media_unavailable` | 2398 |
| 24 | `fitness_media_size_hint` | 2399 |
| 25 | `fitness_media_clear` | 2400 |
| 26 | `fitness_media_hide` | 2401 |
| 27 | `fitness_wizard_entry` | 2433 |
| 28 | `fitness_profile_unset` | 2542 |

### 4.2 独立复核（不依赖 lint 结论）

Python 扫全部源码集（排除 `build/`）：665 个 `.kt` + 所有 `res/**/*.xml`，正则 `R.string.(\w+)` 与 `@string/(\w+)`，共收集 **2,335** 个被引用 key。

对 28 个逐个比对：**0 个被引用**，28 个全部确认未使用。lint 结论正确。

### 4.3 它们仍在 APK 里（`[拆包]`）

`python zipfile` 读 `resources.arsc`（638,992 B），逐 key 搜 UTF-8 字面量：

| key | 在 `resources.arsc` 中 |
|---|---|
| `fitness_wizard_entry` | **True** |
| `fitness_plan_saved` | **True** |
| `fitness_stats_minutes` | **True** |
| `fitness_media_hide` | **True** |
| `fitness_profile_unset` | **True** |

抽样 5 个全部命中 —— **未使用字符串会被编进 APK**，占资源表体积但不影响运行。

### 4.4 判定：**真缺陷但可忽略（P3）**

1. **不影响任何可见行为** —— 无代码引用，删了界面不变。
2. **不是「该显示却没显示」** —— 对应被后续重构替换掉的旧文案（`fitness_wizard_entry`「向导」已被 t24 整行卡替代；`fitness_plan_saved`「已保存」从未被引用）。
3. **代价**：3 份 locale × 28 key = 84 行冗余 + 资源表少量字符串。
4. **清理有风险** —— 删 key 要同步改三份文件；若某 key 其实走 `getIdentifier` 动态拼名会静默失效。

**建议**：单独开 cleanup 任务，逐个 `git log -S` 确认引入时间后再删。本轮**不建议贸然删**。

---

## 5. 代码核对发现的真缺陷（lint 看不见的部分）

### 5.1 【真缺陷 · P1】热力格 12dp 直接挂 clickable

`[代码]` `FitnessStatsScreen.kt:516-542` `HeatCell`：

```kotlin
Box(
    modifier = Modifier
        .size(FitnessSize.heatCell)          // 12.dp（FitnessTokens.kt:125）
        .clip(RoundedCornerShape(FitnessSize.heatCellRadius))
        .then(...)
        .then(...)
        .clickable(enabled = !gateOnRange || cell.inRange, onClick = onClick)
)
```

- 触摸目标 **12dp × 12dp**（`FitnessTokens.kt:125` `val heatCell = 12.dp`）
- Material 无障碍下限 **48dp**
- 原版同样是 12dp 直接 `bindtap`（`pages/summary/index.wxml` `heat-cell { width: 24rpx; height: 24rpx; }`）—— **原版也不达标**
- **但我们自己的审计文档早写明不能照抄**：`docs/fitness-align-summary.md:132` ——「补点击时不应照抄 12dp 热区，应外扩到 ≥24dp 透明热区，否则比原版更难按」

> **这条是 t20 引入的**：补 `clickable` 时直接挂在 12dp Box 上，没按既有文档建议外扩。**报告，不在本轮修**（t32 只读）。

**修复建议**：外层包一个 `.size(24.dp)` 透明 Box 承载 `clickable`。24dp 是可点的最低实践值；48dp 在 53 列横向滚动里会把列宽顶到 48dp，破坏 `YEAR_CELL_GAP = 3.dp` 的等比关系。

### 5.2 【真缺陷 · P2】月视图格子 32dp 高，同样低于 48dp

`[代码]` `FitnessStatsScreen.kt:558-574` `MonthHeatCell`：

```kotlin
Box(
    modifier = modifier
        .height(MHEAT_CELL_HEIGHT)     // 32.dp（Screen:69）
        .clip(RoundedCornerShape(FitnessRadius.small))
        .then(...)
        .clickable(enabled = cell.inRange, onClick = onClick),
```

- 高 **32dp**（原版 `.mheat-cell { height: 64rpx; }` = 32dp，**逐字对齐**）
- 宽由 `Modifier.weight(1f)` 撑开，7 列下约 44dp
- 最短边 32dp < 48dp

**判定：原版就这样，我们不比原版差。** 7×5/6 排布下做到 48dp 会让整卡高度涨到 ~340dp。可忽略，记录在案。

### 5.3 【非缺陷 · 已正确规避】训练页完成圈

`[代码]` `FitnessSetList.kt:451-457` `DoneToggle`：视觉 `doneVisual = 30.dp`，外层 `.size(FitnessSize.doneTouch = 44.dp)` 承载 `clickable`，内层才是 30dp 圆盘。

注释（445-448 行）：「视觉直径 22dp（原版 44rpx），但**触摸区仍是 44dp** —— 训练中手指在动，22dp 的可点区域太小」。**这是本模块处理触摸区的正确范式**，5.1 应照它改。

### 5.4 【非缺陷】日历日格

`[代码]` `FitnessCalendarSection.kt:170-176` `DayColumn`：`clickable` 挂在整个 `Column`（星期文字 + 34dp 圆盘 + 训练点），不是只挂 34dp 圆盘。行高 ≈ 14 + 4 + 34 + 4 + 4 ≈ 60dp。**达标。**

---

## 6. 性能与正确性类：fitness 0 条

| 关注点 | 全项目 | fitness |
|---|---|---|
| `UnusedResources` | 95 | 资源侧 28（§4），源码侧 0 |
| `NestedWeights` | 12 | **0**（XML 专用检查；Compose 不适用，不代表更干净） |
| `AutoboxingStateCreation` | 7 | **0** —— fitness 13 处 `mutableStateOf(false)` 都是 `Boolean`（不装箱）。逐条核对：无 `mutableStateOf(0/0L/0f)` |
| `ModifierParameter` | 6 | **0**（全在 bills/life/settings） |
| `ComposableNaming` | 1 | **0** |
| `StaticFieldLeak` | 1 | **0** |
| `DisableBaselineAlignment` | 13 | **0**（全部 XML） |
| `ApplySharedPref` | 1 | **0** |

**说明**：`NestedWeights` / `DisableBaselineAlignment` / `UseCompoundDrawables` / `UselessParent` 是 **XML 布局专用检查**，Compose 天然不产生 —— 「fitness 0 条」只代表**检查器不适用**。

---

## 7. detekt：0 issue，fitness 未被压制

### 7.1 结果

- `detekt.txt` → **0 字节**
- `detekt.xml` → `<checkstyle version="4.3"></checkstyle>`（空）
- `detekt.md` → 只有 Metrics：457 kt files / 779 classes / 4,619 functions / 8,089 properties，无 issue 段

### 7.2 baseline 里有没有 fitness 的 suppression

`config/detekt/baseline.xml` **604 行**，搜 `Fitness|fitness` → **仅 2 处**：

| 行 | ID 前缀 | 实际归属 |
|---|---|---|
| 35 | `CyclomaticComplexMethod:DashboardScreen.kt$…` | **DashboardScreen**，非 fitness |
| 90 | `LongMethod:DashboardScreen.kt$…` | **DashboardScreen**，非 fitness |

两条命中是因为 Dashboard 的 `onNavigateToFitness` 参数名含 "fitness"，被 grep 误捞。**baseline 里没有一条针对 `ui/fitness` 的压制。**

### 7.3 源码内 @Suppress（4 处，逐条判断）

| 位置 | 抑制项 | 判定 |
|---|---|---|
| `FitnessPlanEditScreen.kt:423` | `Suppress("unused")` | 可忽略 —— 私有 `partKeyOf` 暂未调用，注释说明保留给未来的分组视图 |
| `FitnessWeightScreen.kt:604` | `Suppress("LongParameterList")` | 可忽略 —— Compose 组件惯用豁免 |
| `FitnessViewModel.kt:262` | `Suppress("UNCHECKED_CAST")` | 需留意 —— Flow `combine` 参数元组强转，Flow 常见写法但是类型不安全点 |
| `FitnessViewModel.kt:269` | `Suppress("UNCHECKED_CAST")` | 同上 |

**没有「为过检查而压制真问题」的情况。**

---

## 8. 7 条 Hint（全部不在 fitness）

7 条全是 `AutoboxingStateCreation`：

| 位置 | 建议 |
|---|---|
| `ui/settings/AppLockSettingsScreen.kt:415` | mutableIntStateOf |
| `ui/life/LifeDetailHero.kt:1251` | mutableLongStateOf |
| `ui/life/LifeDetailSections.kt:1018` | mutableIntStateOf |
| `ui/life/LifeEditKit.kt:311` | mutableFloatStateOf |
| `ui/life/LifeRecordPreviewKit.kt:121` | mutableIntStateOf |
| `ui/life/LifeScreen.kt:913` | mutableFloatStateOf |
| `feature/vault/vault/VaultSettingsScreen.kt:509` | mutableIntStateOf |

**fitness 0 条** —— 已逐条核对 fitness 的 13 处 `mutableStateOf` 目标类型（见 §6）。

---

## 9. 逐项判定汇总

| 项 | 条数 | 层级 | 真缺陷？ | 理由 |
|---|---|---|---|---|
| fitness 源码 lint 告警 | **0** | `[编译]` | — | 报告 15:47:43 晚于所有源文件 mtime；原始 XML 搜符号名 0 命中 |
| fitness 未使用字符串 | **28** | `[编译]`+`[代码]`+`[拆包]` | **真但可忽略 P3** | 独立扫描 2,335 个引用确认 0 引用；仍编进 arsc；删了不影响行为，但清理有风险 |
| 热力格 12dp 点击区 | **1** | `[代码]` | **真缺陷 P1** | 12dp « 48dp；align 文档 summary:132 早警告过；t20 引入 |
| 月视图格 32dp 高 | **1** | `[代码]` | **真但等同原版** | 原版 `64rpx = 32dp` 逐字对齐；抬高破坏 7 列排布；可忽略 |
| `contentDescription = null` | **8** | `[代码]` | **全部可忽略** | 逐处核对，8/8 是纯装饰，容器内都有可读文本 |
| HardcodedText（fitness） | **0** | `[编译]`+`[代码]` | — | lint 0；`Text("中文…")` grep 0；266 处全走 `stringResource` |
| MissingTranslation | **0** | `[编译]`+`[代码]` | — | 三语 `fitness_*` 各 302，并集 302 |
| SmallSp（fitness） | **0** | `[编译]` | — | 53 条全在 XML；fitness 用 `TypeScale`，`fontSize = \d+\.sp` 字面量 0 |
| detekt baseline 压制 fitness | **0** | `[编译]` | — | 604 行里 2 处命中是 DashboardScreen 参数名误捞 |
| detekt issue（全项目） | **0** | `[编译]` | — | txt 0 字节、xml 空 |

---

## 10. 未能验证的部分（如实标注）

| 项 | 状态 |
|---|---|
| 触摸区真实手感（12dp 是否真的难按） | **[仅代码核对，未真机确认]** —— 本轮无模拟器截图 |
| TalkBack 是否会跳过 8 个无描述图标 | **[仅代码核对，未真机确认]** |
| 运行时性能 | 本轮只做静态，未做 profile |
| 刷新一次 `:app:lintDebug` 是否仍是 554 | **未执行** —— 现有报告 15:47:43 已晚于所有 fitness 源码 mtime，预计结果相同；且需占用构建窗口 |

---

## 11. 建议的处置顺序

1. **P1 · 修热力格触摸区**（§5.1）—— 照 `FitnessSetList.kt:451-457` 的 `DoneToggle` 范式：外层 24dp 透明热区 + 内层 12dp 视觉格。只改 `FitnessStatsScreen.kt` 一个函数。
2. **P3 · 清理 28 条未使用字符串**（§4）—— 单独开任务，逐个 `git log -S` 确认后删三份 locale。
3. **不处理**：月视图 32dp（等同原版）、8 处装饰图标 `contentDescription = null`（全部合理）。
