# 对照审计：体重页 ↔ 原版 `pages/weight/index`

**审计对象**
- 原版：`vastxie/OpenFitLog@main` → `pages/weight/index.js`（241 行）/ `.wxml`（74 行）/ `.wxss`（65 行），
  另涉及 `utils/storage.js`、`utils/date.js`、`components/num-pad/*`、`app.wxss`。
- 本地实现：`app/src/main/java/com/palmnote/ui/fitness/FitnessWeightScreen.kt`（485 行）、
  `FitnessWeightViewModel.kt`（157 行）、`core/.../db/dao/FitnessWeightDao.kt`、
  `core/.../db/entity/FitnessWeight.kt`。
- 版本核对：已用 `web_fetch` 实时取 `raw.githubusercontent.com/vastxie/OpenFitLog/main/pages/weight/index.js`
  与 `.wxml`（HTTP 200），行数与本地审计副本一致（242 / 75，差 1 行为末尾空行）。
  **以下所有引用均出自这两个来源，值与片段逐字抄录。**

**结论摘要：19 项差异，3 项建议优先修，4 项原版缺陷不建议照抄，1 项无法确认。**

---

## 一、数据字段与来源

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 记录字段 | `storage.js:1432-1437` `const item = { id: ...wt_..., date: date || getTodayStr(), weightKg: Number(w.toFixed(1)), note: '' }` | `FitnessWeight.kt:24-29` `data class FitnessWeight(... val epochDay: Long, val weightKg: Float, val note: String = "")` | 结构等价：id / 日期 / 体重 / 备注四项齐全。原版日期是 `YYYY-MM-DD` 字符串，我们是 epochDay 整型 | 否 | — |
| note 是否可见 | `pages/weight/index.js` 全文 0 处 `.note` 使用（只有 `addWeightLog` 定义里 `note: ''`） | `FitnessWeightScreen.kt:417-423` `if (row.record.note.isNotBlank()) { Text(row.record.note, ...) }` | **我们多了备注展示与输入**；原版存 note 但界面从不显示、也不让用户填（写死空串） | 否（我们更完整） | — |
| 排序 | `storage.js:1423-1425` `return list.sort((a, b) => a.date === b.date ? b.id.localeCompare(a.id) : b.date.localeCompare(a.date))` | `FitnessWeightDao.kt:14` `SELECT * FROM fitness_weights ORDER BY epochDay DESC` | 等价：都是日期倒序。原版同日再按 id 倒序；我们同日只可能一条（见下） | 否 | — |
| 一天多条 | `storage.js:1460-1464` 注释 `// 同一天多条时取最新一条`，随后 `const byDate = {}; filtered.forEach((x) => { byDate[x.date] = x.weightKg; });` | `FitnessWeight.kt:21` `indices = [Index(value = ["epochDay"], unique = true, name = "idx_fitness_weight_day")]`；`FitnessRepositoryImpl.kt:522-532` 先 `byDay(epochDay)?.id` 复用 id 再 upsert | **原版允许一天多条**（`addWeightLog` 无去重，直接 `list.unshift(item)`，只在画图时折叠）。我们数据库层禁止（唯一索引 + 覆盖写） | 需评估（见 §九 D2） | P2 |
| 目标体重存储 | `storage.js:82` `targetWeightKg: '',`（在 profile 内）；`index.js:126` `storage.updateProfile({ targetWeightKg: w === '' ? '' : Number(w.toFixed(1)) })` | `FitnessWeightViewModel.kt:150-152` `preferences.setFitnessTargetWeight(weightKg)` | 等价：都存在 profile/preferences 侧，不落在体重记录表 | 否 | — |
| 身高 / BMI 数据源 | `index.js:81` `bmiText: bmiText(overview.current, prof.heightCm)`；`storage.js:81` `heightCm: '',` | 全仓 `heightCm` in `*.kt` = **0 命中**；`BMI` 仅命中 `LifeDataSeeder`（生活模块，与健身无关）与测试 | **我们完全没有身高字段，也没有 BMI** | 需补 | **P1** |

## 二、筛选 / 排序 / 分组

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 时间范围切换 | `index.js:28-34` `ranges: [{ days: 30, name: '30 天' }, { days: 90, name: '90 天' }, { days: 365, name: '一年' }, { days: 0, name: '全部' }]`；`index.wxml:9-17` 四个 `<text class="tab">` | `FitnessWeightScreen.kt` grep `rangeDays|StatsRange|RangeTab|365` = **0 命中** | **完全缺失**，只有未分档的全量列表 | 需补 | **P1** |
| 范围过滤算法 | `storage.js:1455-1459` `let filtered = logs.slice().reverse(); if (rangeDays > 0) { const minDate = addDays(getTodayStr(), -(rangeDays - 1)); filtered = filtered.filter((x) => x.date >= minDate); }` | 无对应实现 | 缺失 | 需补（同上） | P1 |
| 折线点数来源 | `storage.js:1460-1467` 按 `byDate` 折叠后 `Object.keys(byDate).sort().map((ds) => ({ label: ..., value: byDate[ds] }))` | `FitnessWeightScreen.kt:233` `values = ui.rows.map { it.record.weightKg }.reversed()` | 原版按当前范围过滤后再画；我们**画全部记录**，数据量大时点位会挤在一起 | 需改 | P2 |
| 记录列表是否受范围影响 | `index.js:82` `logs: overview.logs.map(...)`，而 `overview.logs` 是 `storage.js:1474` 的 `logs,`（**过滤前的全量**） | `ui.rows` 全量 | 一致：两边列表都不受范围影响 | 否 | — |

## 三、交互行为

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 新增入口位置 | `index.wxml:46-48` `<view class="dock"><view class="btn" bindtap="openAdd">记录体重</view></view>`；`app.wxss:240-251` `.dock { position: fixed; bottom: 0; ... }` | `FitnessWeightScreen.kt:105-107` 顶栏 `TextButton`；`:184` 空态内 `TextButton` | 位置不同：原版**底部固定通栏主按钮**，我们顶栏文字按钮 | 需评估 | P2 |
| 新增弹层形态 | `index.wxml:51-73` `<num-pad>` 全屏底部面板：3×12 自绘键盘 + 大号数字 + 范围提示 | `FitnessWeightScreen.kt:442-485` `AlertDialog` + `OutlinedTextField` | 形态完全不同。这是**有意**的技术选型（`FitnessSessionScreen.kt:56-58` 已写明不复制小程序自绘键盘） | 否（已决策） | — |
| 日期选择 | `index.wxml:64-72` `<picker slot="top" wx:if="{{sheet === 'log'}}" mode="date" value="{{form.date}}" end="{{todayStr}}" bindchange="onDate">`——可补记历史日期，且**限制不能选未来** | `FitnessWeightScreen.kt:440-485` `WeightDialog` 只有 kg + note，**无日期选择器**；`ViewModel.record()` 写死 `LocalDate.now().toEpochDay()` | **缺失补记功能**。注意 `FitnessWeightViewModel.kt:136` 已有 `recordAt(date, ...)`，但全仓 **0 处调用**——接口在、入口没接 | 需补 | **P1** |
| 删除交互 | `index.js:134-143` `wx.showActionSheet({ itemList: ['删除记录'], success: () => { storage.deleteWeightLog(id); this.refresh(); } })`——点整行 → ActionSheet 二次确认 | `FitnessWeightScreen.kt:428-435` 行尾常驻 `IconButton(Icons.Outlined.Delete)`，**点击立即删除，无确认** | 两点差异：①原版整行可点，我们专用图标；②**我们无二次确认，误触即丢数据** | 需改 | **P0** |
| 新增弹层默认值 | `index.js:105` `form: { date: today, weightKg: this.data.overview.current || '' }`——预填**当前体重** | `FitnessWeightScreen.kt:446` `var kg by remember { mutableStateOf("") }`——空 | 原版预填上次值（便于快速微调），我们每次从零输入 | 需改 | P2 |
| 目标体重弹层 | `index.js:110` `form: { date: '', weightKg: this.targetW || '' }`；`index.wxml:59` `allow-empty="{{sheet === 'target'}}"` | `FitnessWeightScreen.kt:325-358` `TargetDialog`；`:349` `onConfirm(if (value != null && value > 0f) value else null)` | 一致：都支持「清空 = 取消目标」 | 否 | — |
| 范围切换交互 | `index.js:93-95` `switchRange(e) { this.setData({ rangeDays: Number(e.currentTarget.dataset.d) }, () => this.refresh()); }` | 无 | 缺失（随 P1 一起） | 需补 | P1 |
| 长按行为 | 原版 weight 页**无长按**（`bindlongpress` 只出现在 `components/num-pad/index.wxml:40`，用于清空输入） | 无 | 一致 | 否 | — |

## 四、空态文案（原版共 3 种）

| # | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 1 | `index.wxml:19-20` `<canvas wx:if="{{overview.points.length >= 2}}" .../>` / `<view wx:else class="chart-none">记满两次就会显示趋势线</view>`——**点数 < 2 时的折线占位** | 全仓 grep `趋势线|记满|chart_none|chartNone` in `*.xml` = **0 命中**；`TrendCard` 里 `if (ui.trend.count >= 2)` 不满足时**直接不画任何东西** | **缺失这句文案**。我们只有 0 条时给空态；**恰好 1 条时卡片下方是一片空白**，用户不知道还差什么 | 需补 | **P1** |
| 2 | `index.js:56` `let subText = '还没有记录';` | `FitnessWeightScreen.kt:174` `stringResource(R.string.fitness_weight_empty)` = 「还没有体重记录」 | 文案几乎相同（我们多「体重」二字），语义一致 | 否 | — |
| 3 | `index.js:66` `let targetText = '未设置';` | `FitnessWeightScreen.kt:314` `stringResource(R.string.fitness_weight_target_unset)` = 「还没有设目标」 | 措辞不同但语义一致 | 否 | — |

## 五、图标形状与语义

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 目标行右侧箭头 | `index.wxml:27` `<view class="chev i i-chevron-right" />`；`app.wxss:563-567` mask SVG 路径 `M9 5l7 7-7 7`（右尖括号），色 `var(--ink-4)`；`app.wxss:196-202` `.chev { width: 28rpx; height: 28rpx; }` = 14dp | `FitnessWeightScreen.kt:292-300` 只有 `TextButton` 文字（「设目标」/「修改」），**无箭头** | 原版是「整行可点 + 右箭头」的导航语义；我们是「行内按钮」。少一个指向性图形 | 需评估 | P2 |
| 删除图标 | 原版**无删除图标**（删除藏在 ActionSheet） | `Icons.Outlined.Delete`（Material outlined trash），尺寸 `FitnessIcon.action`(20dp) | 见 §三「删除交互」 | 需改（随 P0） | P0 |
| 新增按钮图标 | `index.wxml:47` `<view class="btn" bindtap="openAdd">记录体重</view>`——**纯文字，无图标** | `FitnessWeightScreen.kt:185` `Icon(Icons.Filled.Add, null, Modifier.size(FitnessIcon.inline))` + 文字 | 我们多了加号；`contentDescription = null`，但同级有文字，读屏可读 | 否 | — |
| 数字键盘退格 | `index.wxml:44` `<view wx:if="{{item === 'del'}}" class="np-del i i-backspace" />`；`app.wxss:527-531` backspace mask SVG（宽高 44rpx = 22dp） | 无自绘键盘 | 不适用 | 否 | — |

## 六、文案行数与截断规则

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 当前体重数值 | `index.wxml:4` `<text class="cur-num num">{{overview.current || '–'}}</text>`——**无记录时显示 `–`**；`index.wxss:14-18` `.cur-num { font-size: 64rpx }` = 32sp | `FitnessWeightScreen.kt:212` `Text(formatWeight(ui.trend.latestKg ?: 0f), fontSize = TypeScale.displayM)`；但 `:198` `if (!ui.hasData) { WeightEmptyHint(...); return@ModuleCard }` | 无数据时表现不同：原版仍显示大号 `–` + 副标题；我们整卡换成空态提示。属设计选择差异，非缺陷 | 否 | — |
| 记录行日期格式 | `index.js:6-10` `function dateText(dateStr) { ... return dt.getFullYear() === new Date().getFullYear() ? md : ...年...; }`，`utils/date.js:97` `formatMonthDay` | `FitnessWeightScreen.kt:401` `Text(row.date.toString(), ...)` → `java.time.LocalDate.toString()` = **`2026-12-06`** ISO 格式 | **格式不同**：原版「12月6日」/ 跨年「2025年12月6日」；我们裸 ISO，在中文界面里观感生硬 | 需改 | **P1** |
| 记录行文案截断 | `app.wxss:145-149` `.ellipsis { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }`（全局可用类，weight 页**未使用**） | 无 `maxLines`（默认不截断） | 原版 weight 页也未用 `.ellipsis`；两边都不截断 | 否 | — |
| 记录 note 截断 | 原版不显示 note | `FitnessWeightScreen.kt:417-423` 无 `maxLines`，note 可任意长 | 我们新增的展示未限行数，长备注会撑高卡片 | 需改 | P2 |
| 目标提示文案 | `index.js:70-71` `const gap = Math.abs(overview.current - this.targetW); targetText += gap < 0.2 ? ' · 已达到' : ...还差...` | `FitnessWeightScreen.kt:313-321` `val gap = ui.toTargetKg ?: ...`；`if (gap > 0f) 还差 else 已经达到目标`；`ViewModel:52-57` `toTargetKg = latestKg - targetKg`（**带符号**） | **判定口径不同**：①原版用 `Math.abs` 取绝对值后 `gap < 0.2` 才判已达到（0.2kg 容差）；我们无容差，`gap` 只要 `> 0` 就说「还差 0.1 kg」。②原版取绝对值丢失方向，**体重低于目标（超额完成）也显示「还差 5.0 kg」**，属原版缺陷（见 §九 D3） | 需改（只补容差） | **P1** |

## 七、图片加载失败回落

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 页面是否用图 | 原版三个文件全文**无 `<image>`**；`index.wxml` 74 行内唯一图形是 `i-chevron-right`（`index.wxml:27`）与 `i-backspace`（`index.wxml:44`），均为 CSS mask，非图片资源 | `FitnessWeightScreen.kt` grep `AsyncImage|coil` = **0 命中** | 两边都不用图片，无回落需求 | 否 | — |

## 八、按钮点击区

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 底部主按钮 | `app.wxss:211-222` `.btn { flex: 1; height: 96rpx; ... }` = **48dp** 全宽；`app.wxss:253-255` `.dock-space { height: calc(164rpx + env(safe-area-inset-bottom)) }` 为其让位 | 无底部按钮（顶栏 `TextButton`） | `TextButton` 默认高 40dp，**低于 Material 48dp 推荐** | 需改（随 P2 布局调整） | P2 |
| 记录行点击区 | `app.wxss:159-165` `.row { min-height: 108rpx; padding: 20rpx 0; }` = **54dp 最小高**；`index.wxml:38` `bindtap="onLogTap" hover-class="pressed" hover-stay-time="80"` 整行可点 + 按压反馈 | `WeightRowCard` 用 `ModuleCard` 包裹，行内只有 `IconButton` 可点；行本身不响应点击、**无按压反馈** | 原版整行 54dp 可点；我们只有删除图标可点 | 需改（随 P0） | P0 |
| 数字键盘按键 | `components/num-pad/index.wxss:117-125` `.np-key { height: 100rpx; }` = **50dp**，3 列 × 4 行 | 无自绘键盘 | 不适用 | 否 | — |
| 范围 tab | `index.wxml:10-16` 四个 `<text class="tab">`；`.tabs` / `.tab` 定义在 `app.wxss`（本次未展开该区块） | 无 | 缺失（随 P1） | 需补 | P1 |

---

## 九、原版缺陷（明确标注，**不建议照抄**）

| # | 缺陷 | 证据 | 我们的做法 |
|---|---|---|---|
| D1 | **`noop() {}` 是死代码** | `index.js:240` `noop() {},`；`index.wxml` 全文无任何 `bindtap="noop"` 引用（`catchtouchmove="noop"` 只存在于 `components/num-pad/index.wxml:1`，属另一个组件） | 我们无此空函数 |
| D2 | **同一天多条时「当前体重」与折线点不一致** | `storage.js:1451` `const current = logs.length > 0 ? logs[0] : null;` 取**最新一条**（`getWeightLogs` 已倒序）；而 `storage.js:1455-1464` 折线先 `logs.slice().reverse()`（转为升序）再 `byDate[x.date] = x.weightKg`，**同名 key 被后写入者覆盖 = 取最早一条**。同一天记 65 与 63.5 时：卡片显示 63.5，折线该点却是 65 | 我们用唯一索引从根上消灭了这个不一致（见 §一「一天多条」） |
| D3 | **`targetText` 取绝对值导致方向丢失** | `index.js:70` `const gap = Math.abs(overview.current - this.targetW);`——减重超过目标 5kg 时仍显示「还差 5.0 kg」，用户看不出「已超额完成」 | 我们用带符号差值 `toTargetKg = latestKg - targetKg`，方向保留 |
| D4 | **只有一条记录时副标题是半个句子** | `index.js:56-64`：有 current 时 `subText = dateText(overview.currentDate)`；仅当 `overview.prevDiff !== null` 才追加「· 较上次 …」，而 `storage.js:1453` 只有 `logs.length > 1` 才给 prevDiff。结果：单条记录时副标题只有「12月6日」 | 我们用「当前」标签 + 数值，无此问题 |

> 复核声明：曾怀疑 `drawChart` 的 `if (pts.length < 2) return;`（`index.js:147`）与 `index.wxml:19` 的 `wx:if` 是两套判断可能不一致，经核对两者都读 `overview.points.length`，**判定为非缺陷**，记录于此避免重复怀疑。

---

## 十、无法确认的项

| 项 | 说明 |
|---|---|
| 原版 `.tabs` / `.tab` 的具体尺寸与间距 | 这两个类定义在 `app.wxss`，本次审计的 `pages/weight/index.wxss`（65 行）未包含。**未能确认，不编造数值。** |

已确认（非未确认）：原版**只支持 kg，无 lb 换算**——`index.wxml:54` `unit="kg"` 写死，全文 grep `lb|pound|磅` 无命中。

---

## 十一、差异统计与优先修

**总差异 19 项。** 按维度分布（有重叠项按主维度计）：
数据层 5 · 筛选排序 4 · 交互 8 · 空态 3 · 图标 4 · 文案 4 · 点击区 4。
其中 **需改 12 项**（P0 2 / P1 5 / P2 5）、**需评估 3 项**、**不改 4 项**（含已决策的弹层形态）。

### 最该先修的 3 项

| 排序 | 项 | 为什么先修 |
|---|---|---|
| **1** | **删除无二次确认**（§三「删除交互」） | 唯一的**数据丢失风险**。原版 `wx.showActionSheet` 二次确认（`index.js:136`），我们常驻图标一点就删。与视觉无关，是可用性事故 |
| **2** | **缺「记满两次就会显示趋势线」空态**（§四-1） | 恰好 1 条记录时卡片下方是**纯空白**，用户不知道还差什么。原版有明确引导（`index.wxml:20`）。文案现成、改动极小 |
| **3** | **无法补记历史日期**（§三「日期选择」） | 原版 `<picker mode="date" end="{{todayStr}}">` 允许补记且禁未来（`index.wxml:64`）。我们写死今天——**漏称一天就永久缺一个数据点**，而 `ViewModel.recordAt()` 已存在却无人调用（死接口） |

### P1 其余
- BMI + 身高字段整体缺失（`heightCm` 全仓 0 命中）
- 时间范围切换（30 / 90 / 365 / 全部）整体缺失
- 记录行日期格式 `2026-12-06` → 「12月6日」（跨年带年份）
- 目标达成缺 0.2kg 容差

### P2
- 新增入口位置（底部 dock vs 顶栏按钮）
- 新增弹层预填当前体重
- note 展示缺 `maxLines`
- 目标行缺右箭头（导航语义）
- 折线只画当前范围的点，而非全部

### 建议「不改」的差异
- **一天多条**：原版允许，但其自身在 D2 有数据不一致缺陷。我们唯一索引更正确，**保持现状**，仅在文档记录差异合理性。
- **自绘数字键盘 vs 系统输入法**：已在 `FitnessSessionScreen.kt:56-58` 写明是有意取舍。
- **无数据时整卡换空态 vs 显示 `–`**：两者都合理。
- **note 字段我们更完整**（原版存不用）。

---

## 附：核对方法

```bash
# 原版（实时对照，确认本地副本未过期）
curl -s https://raw.githubusercontent.com/vastxie/OpenFitLog/main/pages/weight/index.js   | wc -l   # 241/242
curl -s https://raw.githubusercontent.com/vastxie/OpenFitLog/main/pages/weight/index.wxml | wc -l   # 74/75
curl -s https://raw.githubusercontent.com/vastxie/OpenFitLog/main/pages/weight/index.wxss | wc -l   # 65

# 本实现
grep -n "rangeDays\|recordAt\|heightCm" app/src/main/java/com/palmnote/ui/fitness/FitnessWeight*.kt
```

**rpx → dp 换算：1rpx = 0.5dp**（750rpx 设计稿 / 375dp 逻辑宽）。
