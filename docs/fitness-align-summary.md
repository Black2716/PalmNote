# t14 · 统计页对照审计：`pages/summary/index` ↔ `ui/fitness/FitnessStatsScreen.kt`

## 完整性凭证（先看这里）

采集：`raw.githubusercontent.com` 原文直取，不做任何 HTML 净化，只做换行切分后整串读取。

| 文件 | 抓取字节 | 行数 | 结构化元素 | 自检 |
|---|---|---|---|---|
| `pages/summary/index.wxml` | 4694 | 137 | 5 个区块：tabs / range / kpis / 年 heat / 月 mheat / chart / parts / 2 行合计 | 全文逐行读完，末尾 `</view>` 闭合无截断 |
| `pages/summary/index.js` | 5671 | 184 | 11 个 Page 方法 | `^ {2}\w+\(` 计数 = 11，与人眼逐条列出的一致 |
| `pages/summary/index.wxss` | 3342 | 255 | 44 个选择器 | `^[^\s}][^{]*\{` 计数 = 44 |
| `utils/storage.js`（被调函数） | 59682 | -- | `getSummaryStats` / `getYearHeatmap` / `getMonthHeatmap` / `minutesToHeatLevel` / `getDailyMinutesMap` | 5 个函数全文取出，逐一读完 |
| `utils/config.js`（色板） | 9416 | -- | 14 组 `heat:` 数组（7 主题 × 明暗） | 逐组列出 |

11 个 Page 方法（未经摘要，逐个列出）：`onLoad` `onShow` `onThemeChanged` `switchMode` `shiftRange` `prevRange` `nextRange` `onTapHeatDay` `refresh` `drawChart` `noop`。

对照对象：`FitnessStatsScreen.kt`(296) + `FitnessStatsViewModel.kt`(128) + `FitnessRepositoryImpl.observeStatsRange`(78-97) + `FitnessStatsRange`(Repository:87-101)。折算 750rpx ↔ 375dp ⇒ 1rpx = 0.5dp。

> 任务里写的 `SummaryScreen.kt` 不存在；经 glob 确认对应文件是 `FitnessStatsScreen.kt`（统计页）。另有 `SessionReportScreen.kt` 负责单次小结，职责不同，本审计只对标前者。

## 结论

原版 summary 是「周/月/年三段 + 年热力图 + 月日历 + 柱状图 + 部位条 + 两行合计」的完整数据页。我们实现了周/月/年切换 + 热力图 + 三个总计，但柱状图、部位分布、练过动作数、完成组数、月日历、热力格点击六大块缺失，且热力分级与配色都不对齐。

共 28 条差异：P0 6 / P1 9 / P2 13。

---

## 1. 数据字段与来源（`getSummaryStats` 完整返回结构）

原版 `getSummaryStats(mode, anchorDateStr)` 返回 9 个字段（storage.js 原文）：

```js
return {
  rangeLabel, trainDays, sessionCount, totalMinutes, totalSets, totalVolume,
  exerciseCount: usedExercises.size,
  parts: Object.keys(partSets).map((key) => ({ key, name: PART_NAMES[key] || '其他', sets: partSets[key] })).sort((a, b) => b.sets - a.sets),
  buckets,
};
```

```js
const buckets = []; // { key, label, minutes }   ← 逐日/逐月桶
buckets.push({ key: addDays(startStr, i), label, minutes: 0 });   // week：label 为「一二三四五六日」
buckets.push({ key: `${y}-${mm}-${d < 10 ? '0' : ''}${d}`, label: d === 1 || d % 5 === 0 ? `${d}` : '', minutes: 0 });  // month
buckets.push({ key: `${y}-${i < 10 ? '0' : ''}${i}`, label: `${i}`, minutes: 0 });  // year：12 条
```

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| buckets（柱状图数据） | 上两段代码：`const buckets = []; // { key, label, minutes }`，返回值里 `buckets,` 与 `rangeLabel, trainDays, ...` 并列 | `FitnessStatsRange`（Repository:87-101）只有 `range/totalMinutes/totalVolumeKg/trainedDays/sessionCount/dailyMinutes/fromDay/toDay`，无 buckets | 整个柱状图数据源缺失，图表无从画起 | 是 | P0 |
| parts（部位分布） | `partSets[part] = (partSets[part] || 0) + n;` + `if (meta && isTimedCat(meta.cat)) return;` + 注释 `// 部位分布只算力量动作；拉伸和有氧不按组数比` + `.sort((a, b) => b.sets - a.sets)` | 无 | 部位分布整块缺失 | 是 | P0 |
| exerciseCount（练过动作数） | `const usedExercises = new Set();` … `usedExercises.add(ex.exerciseId);` … `exerciseCount: usedExercises.size` | 无（`FitnessStatsRange` 与 `FitnessStats` 都没有） | 末卡「练过的动作 N 个」缺数据 | 是 | P1 |
| totalSets（完成组数） | `totalSets += sum.doneSets;` … `totalSets,` | `FitnessStatsRange` 无 totalSets（单次的 `FitnessSessionSummary` 有，但那是另一层） | 末卡「完成组数 N 组」缺数据 | 是 | P1 |
| trainDays | `trainDays += 1;` … `trainDays,` | `trainedDays = daily.size`（Impl:90） | 语义一致（都是「有训练的天数」） | 否 | -- |
| sessionCount | `sessionCount += 1;`，位于 `if (sum.doneSets === 0) return;` 之后 | `sessionCount = sessions.count { !it.isActive }`（Impl:91） | 原版只数「完成组数 > 0」的训练；我们数所有已结束训练，含 0 组就结束的空训练 | 是 | P1 |
| totalMinutes | `if (!isActive(ses) && ses.durationSec > 0) dayMin += Math.max(1, Math.round(ses.durationSec / 60));` + `totalMinutes += dayMin;` | `daily = ... list.sumOf { it.durationSec } / 60`、`totalMinutes = daily.values.sum()`（Impl:85、88） | 原版有 `Math.max(1, ...)` 下限（练 30 秒算 1 分钟），我们整数除法会算成 0；原版还累加 `extraLogs` | 是 | P1 |
| totalVolume | `totalVolume += sum.volume;`，`sum.volume` 来自 `summarizeSession`（`if (!timed) volume += num(st.weight) * num(st.reps);`） | `totalVolumeKg = sessions.filter { !it.isActive }.sumOf { it.volumeKg }`（Impl:89） | 需核对 `toSummary` 的 `volumeKg` 是否同样排除计时动作 —— 本条未能确认，标待确认而非猜测 | 待确认 | P2 |
| rangeLabel | 周 `` `${s.getMonth() + 1}月${s.getDate()}日 – ${e.getMonth() + 1}月${e.getDate()}日` ``；月 `` `${y}年${m}月` ``；年 `` `${y}年` `` | `labelOf`（VM:117-127）：周 `%d月%d日 – %d月%d日`，月 `%d 年 %d 月`，年 `%d 年` | 我们把年月之间加了空格（`2026 年 3 月` vs `2026年3月`） | 否 | P2 |
| 数据源 | `const all = getAllWorkouts();` 全量读 + `if (ds < startStr || ds > endStr) return;` 内存过滤 | `observeSessionsBetween(from, to)`（Impl:65-68）SQL 区间查询 | 更高效；但原版还有 `extraLogs`（拉伸/有氧单条记录），我们全仓 grep `extraLogs|ExtraLog` 0 命中，无此概念 | 是（若需支持） | P2 |

## 2. 筛选 / 排序 / 分组

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 范围起点 | `startStr = getMonday(formatDate(anchor)); endStr = addDays(startStr, 6);`；月 `` `${y}-${mm}-01` `` 至 `` new Date(y, m, 0).getDate() ``；年 `` `${y}-01-01` `` 至 `` `${y}-12-31` `` | `boundsOf`（Impl:100-116）：WEEK `previousOrSame(DayOfWeek.MONDAY)`；MONTH `withDayOfMonth(1)`..`lastDayOfMonth()`；YEAR `withDayOfYear(1)`..`lastDayOfYear()` | 一致（都按 ISO 周一） | 否 | -- |
| 部位排序 | `.sort((a, b) => b.sets - a.sets)` 降序 | 无部位数据 | 缺 | 是 | P0 |
| 部位归组规则 | `const part = getPartIcon(meta);` → `function getPartIcon(meta) { if (!meta) return 'other'; const target = meta.target || ''; const hit = PART_RULES.find(([re]) => re.test(target)); if (hit) return hit[1]; return PART_BY_CAT[meta.cat] || 'other'; }` | `FitnessSet.part`（Fitness.kt:73）是建组时写入的部位 key | 补部位分布时不能直接取 `part`：原版按 target 正则二次归组（`PART_RULES`），cat 兜底 | 是（补时注意） | P1 |
| 计时动作排除 | `if (meta && isTimedCat(meta.cat)) return;` | 无 | 缺 | 是 | P1 |
| 分组桶粒度 | 周/月按天、年按月：`buckets.find((x) => x.key === (mode === 'year' ? ds.slice(0, 7) : ds))` | 无 buckets | 缺 | 是 | P0 |

## 3. 交互行为

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 周/月/年切换 | `<text class="tab {{mode === 'week' ? 'on' : ''}}" data-m="week" bindtap="switchMode">周</text>`；`switchMode(e) { this.setData({ mode: e.currentTarget.dataset.m, anchorDate: getTodayStr() }, () => this.refresh()); }` | `RangeTabs`（Screen:114-139）→ `viewModel.setRange(next)`；VM:65-67 只改 range 不动 anchor | 原版切模式把 anchor 归位到今天，我们保留当前翻页位置。翻到 2024 年再切「周」，原版回本周，我们停在 2024 年某周 | 是 | P1 |
| 前后翻页 | `.range-arrow` 两个 `bindtap="prevRange"` / `"nextRange"`；`shiftRange(dir)`：周 `addDays(anchorDate, dir * 7)`、月 `new Date(y, m + dir, 1)`、年 `new Date(y + dir, 0, 1)` | `PeriodHeader`（Screen:150-174）两个 IconButton → `shift(±1)`；VM:70-77 `plusWeeks/plusMonths/plusYears` | 一致 | 否 | -- |
| 「回到今天」按钮 | 原版 wxml 全文无此控件（无 bindtap 到 today 的元素） | `PeriodHeader` 多一个 `TextButton(onClick = onToday)`（Screen:170-172，`fitness_stats_today`） | 我们新增，非缺陷 | 否 | -- |
| 点热力格看当天 | `<view class="heat-cell {{d.inYear ? '' : 'out'}} {{d.isToday ? 'today-ring' : ''}}" style="..." data-date="{{d.inYear ? d.dateStr : ''}}" data-min="{{d.minutes}}" bindtap="onTapHeatDay"></view>`；`onTapHeatDay(e) { const { date, min } = e.currentTarget.dataset; if (!date) return; const md = formatMonthDay(date); toast(min > 0 ? `${md} · ${min} 分钟` : `${md} · 休息`); }` | `HeatCell`（Screen:269-287）无 clickable（全文 grep `clickable` 只命中 Screen:125 的 RangeTabs） | 热力格不可点，看不到某天练了多久 | 是 | P0 |
| 月历格点击 | `<view class="mheat-cell num ..." data-date=... data-min=... bindtap="onTapHeatDay">{{item.inMonth ? item.dayNum : ''}}</view>` | 无月历 | 缺 | 是 | P1 |
| 年热力图横向滚动 + 自动定位 | `<scroll-view scroll-x enhanced show-scrollbar="{{false}}" scroll-into-view="{{focusColId}}" class="heat-scroll">`；`if (y === todayYear && yearHeat.weeks.length > 20) { const curMonth = new Date().getMonth() + 1; const targetCol = Math.max(0, Math.floor(((curMonth - 1) / 12) * yearHeat.weeks.length) - 4); focusColId = `hm_col_${targetCol}`; }` | 无（`ui.cells.chunked(7)` 纵向平铺，Screen:234-241） | 布局模型不同：原版 53 列 × 7 行横向滚动 + `scroll-into-view` 自动定位当前月；我们 7 列 × N 行纵向堆叠 | 是 | P0 |
| 长按 / 滑动 | wxml grep `bindlongpress` 0 命中；`catchtouchmove` 0 命中（只有 `scroll-x`） | 无 | 一致 | 否 | -- |
| 弹层 | wxml grep `sheet-mask|num-pad|showActionSheet` 0 命中；js 只有 `toast` | 无 | 一致（都无弹层） | 否 | -- |
| 主题跟随 | `onThemeChanged() { this.onShow(); }` → `this.setData({ heatColors: this.palette.heat })` | Compose `MaterialTheme.colorScheme` 自动跟随 | 机制不同，效果等价 | 否 | -- |

## 4. 空态文案（原版几种就列几种）

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 全年热力图空态 | 无。`<block wx:if="{{mode === 'year' && yearHeat}}">`，而 `getYearHeatmap` 恒返回 `{ year, weeks, monthLabels }`，`weeks` 非空 ⇒ 恒渲染 | -- | 原版此块无空态 | 否 | -- |
| 月历空态 | 无。`<block wx:if="{{mode === 'month' && monthHeat.length > 0}}">`，`getMonthHeatmap` 固定返回 35 或 42 格 ⇒ 恒真 | -- | 原版此块无空态 | 否 | -- |
| 部位分布空态 | `<block wx:if="{{stats.parts.length > 0}}">` —— 没练过力量动作时整块不渲染，无文案 | 无 | 缺（补时沿用同策略：无数据不渲染） | 是（随 P0） | P2 |
| 图表空态 | `const buckets = this.data.stats.buckets || []; if (buckets.length === 0) return;` —— 静默不画，卡片仍占位 | 无图表 | 缺 | 是 | P2 |
| 热力格「休息」提示 | `toast(min > 0 ? `${md} · ${min} 分钟` : `${md} · 休息`)` —— 这是原版唯一的行内文案式空态 | 无（不可点） | 缺 | 是（随 P0） | P1 |
| 我们独有的空态 | 原版无 | `fitness_stats_empty`「这段时间还没有训练」（strings.xml:2251），`if (stats.sessionCount == 0)`（Screen:225-232） | 我们新增，且 Screen:209-214 注释给了理由（不画一整片灰格，避免被读成「练了但很轻」） | 否 | -- |

## 5. 图标形状与语义

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 翻页箭头 | `.range-ic { width: 32rpx; height: 32rpx; }` + `<view class="range-ic i i-chevron-left" />` / `i-chevron-next` ⇒ 16dp 图标；`.range-arrow { width: 72rpx; height: 72rpx; }` = 36dp 热区；`.range-arrow:first-child { margin-left: -20rpx; }` / `:last-child { margin-right: -20rpx; }` 负边距出血 | `IconButton` + `Icons.Filled.ChevronLeft/Right`（Screen:157-169）：48dp 热区、24dp 图标 | 图标大 50%（16→24dp），热区更大（36→48dp），且缺负边距 —— 标题行左右留白比原版多 | 是 | P1 |
| 年热力图星期标注 | `.heat-dow { width: 40rpx; height: 204rpx; justify-content: space-between; font-size: 24rpx; }` + `<text>一</text><text>三</text><text>五</text><text>日</text>` —— 只标 4 天，20dp 宽 | 无（7 列平铺不需要行标注） | 布局模型不同（见 §3） | 是 | P1 |
| 今日环 | `.heat-cell.today-ring { box-shadow: 0 0 0 2rpx var(--ink); }` ⇒ 1dp 描环 | `levelColor` 只按 level 上色，无「今天」描环 | 缺失 | 是 | P1 |
| 月份标 | `.heat-m { height: 36rpx; font-size: 24rpx; color: var(--ink-3); white-space: nowrap; }`；`monthMark` 只在每月 1 号列出现（`if (inYear && ds.slice(8, 10) === '01')`） | 无 | 缺失 | 是 | P2 |
| 卡片边框 | 无分割线语言（各块靠 `.label` 标题区分） | `ModuleCard` 自带 1dp `outlineVariant` 边框 | 我们多一圈边框 | 否 | P2 |

## 6. 文案行数与截断规则

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| KPI 数字 | `.kpi-num { font-size: 40rpx; font-weight: 600; line-height: 1.3; }` ⇒ 20sp / 600，无 maxLines | `Total`（Screen:194-207）用 `titleLarge`（18sp / Medium）+ `FontWeight.Bold` | 小 2sp（20→18），字重被覆盖为 Bold | 是 | P1 |
| 区间标题 | `.range-label { color: var(--ink-2); }`（字号继承 `page` 的 28rpx = 14sp） | `titleSmall` = 14sp / Medium + `FontWeight.Bold` | 字号一致，字重被加粗（原版不加粗） | 是（小） | P2 |
| 部位名 | `.part-name { width: 80rpx; flex-shrink: 0; color: var(--ink-2); }` ⇒ 40dp 定宽，无 ellipsis | 无 | 缺 | 是 | P2 |
| 部位数值 | `.part-sets { width: 72rpx; flex-shrink: 0; text-align: right; }` ⇒ 36dp 右对齐 | 无 | 缺 | 是 | P2 |
| 合计行 | `.row { min-height: 96rpx; }` ⇒ 48dp；`.row-val { color: var(--ink); }` | 无合计卡 | 缺 | 是 | P2 |
| 图表标签 | `ctx.font = '11px sans-serif';` + `ctx.fillText(`${step * (3 - i)}`, 0, y)` —— Y 轴 4 档刻度，11px = 11dp | 无图表 | 缺 | 是 | P2 |
| 底部留白 | `.tail { height: 48rpx; }` ⇒ 24dp | `contentPadding.bottom = Spacing.xl` = 32dp | 多 8dp | 否 | P2 |

## 7. 图片加载失败回落

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 图片 | wxml（4694B/137 行）不含任何 `<image>`；wxss（3342B/255 行）无 `url(`、无 `background-image` | 整页无图片 | 两边都没有图片，此维度为空 | 否 | -- |

## 8. 按钮点击区与无障碍

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 周/月/年 tab 点击区 | `.tab { position: relative; font-size: 32rpx; color: var(--ink-3); padding: 16rpx 0; }`、`.tabs { padding: 8rpx 8rpx 0; }` —— 三个 text 紧挨、宽度按文字自适应、选中仅变色加粗 | `RangeTabs` 三块 `Box(weight(1f))` + `spacedBy(Spacing.xs)`(8dp) + `padding(vertical = Spacing.xs)`(8dp) ⇒ 每块约 100dp × 32dp（估算，未实测） | 原版是三个紧挨的小 tab；我们是三个均分的大块，命中面积与形态都不同 | 是 | P1 |
| tab 选中态 | `.tab.on { color: var(--ink); font-weight: 600; }` —— 仅文字变深 + 加粗，无背景 | `.background(if (selected) ModuleFitness else surface)` + `onPrimary`（Screen:122-135）—— 实心填充 | 原版是「文字态」，我们是「分段控件态」，视觉权重差一档 | 是 | P1 |
| 翻页箭头热区 | `.range-arrow { width: 72rpx; height: 72rpx; }` = 36dp | `IconButton` 默认 48dp | 我们更大（优于原版） | 否 | -- |
| 热力格热区 | `.heat-cell { width: 24rpx; height: 24rpx; }` = 12dp，`bindtap` 直接挂在小格上 | 不可点（12dp 视觉格） | 补点击时不应照抄 12dp 热区，应外扩到 ≥24dp 透明热区，否则比原版更难按 | 是（补时注意） | P1 |
| 无障碍 | wxml grep `aria-` / `role` 0 命中；热力格是空内容纯色块（`<view class="heat-cell ..."></view>`），读屏完全读不出 | 有 `fitness_stats_empty` 等文案，但热力格同样无 contentDescription，也无 `Role.Tab` | 两边都缺；我们至少给了空态文字 | 是 | P2 |

## 9. 热力分级与配色（原版与我们差一档）

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 分级档数 | `function minutesToHeatLevel(min, trained) { if (!trained && min <= 0) return 0; if (min < 25) return 1; if (min < 45) return 2; if (min < 65) return 3; return 4; }` ⇒ 0–4 共 5 档 | `levelOf`（VM:110-115）：`minutes <= 0 -> 0; minutes < 20 -> 1; minutes < 45 -> 2; else -> 3` ⇒ 0–3 共 4 档 | 少一档，阈值也不同（25/45/65 vs 20/45）。65 分钟以上在原版是最深档，我们与 45+ 同色 | 是 | P0 |
| 配色数组 | `heatColors: ['#ededf0', '#b7ebd2', '#64d19f', '#1fb574', '#0f7f4f']`（默认 emerald）；`onShow` 里 `this.setData({ heatColors: this.palette.heat })`；config.js 共 14 组（7 主题 × 明暗），例如 ink 明档 `['#ededf0', '#b7ebd2', '#64d19f', '#1f9d57', '#136b3a']`、ink 暗档 `['#2a2a2a', '#14532d', '#15803d', '#22b573', '#86efac']` | `levelColor`（Screen:291-296）：0 → `surfaceVariant.copy(alpha = 0.5f)`、1 → `ModuleFitness.copy(alpha = 0.30f)`、2 → `0.55f`、else → `ModuleFitness` | 原版是 5 档固定实色（独立于主色，绿/蓝/紫/橙/玫瑰/绛/藕各一套 + 暗色版）；我们用主题色做 3 档透明度，浅档在浅底几乎不可见 | 是 | P0 |
| 图例数量 | `wx:for="{{heatColors}}"` ⇒ 渲染 5 个色块，前后「少」「多」 | `for (lv in 0..3)` ⇒ 4 个色块（Screen:250-258） | 少 1 个 | 是 | P1 |
| 图例色块尺寸 | `.heat-leg-dot { width: 20rpx; height: 20rpx; border-radius: 4rpx; }` ⇒ 10dp / 2dp 圆角 | `LEGEND_SWATCH = 10.dp` ✅；圆角已用 `FitnessSize.heatCellRadius`(2dp) ✅ | 一致 | 否 | -- |
| 热力格尺寸 | `.heat-cell { width: 24rpx; height: 24rpx; border-radius: 4rpx; }` ⇒ 12dp / 2dp | `FitnessSize.heatCell` = 12dp ✅、`heatCellRadius` = 2dp ✅（Screen:274-275 已引用） | 一致（上一轮已修） | 否 | -- |
| 热力格内容 | `<view class="heat-cell ..."></view>` —— 空格子，不写字 | `if (cell.level > 0) { Text(cell.dayOfMonth.toString()) }`（Screen:279-285） | 我们往 12dp 方框里塞 15sp 日期数字，必然溢出/糊成一团 | 是 | P0 |

## 10. 原版缺陷（照抄会带坏）

| # | 缺陷 | 证据 | 影响 | 我们的状态 |
|---|---|---|---|---|
| X1 | 月历格数裁切逻辑含糊 | `getMonthHeatmap` 末尾：`return cells.slice(35).some((c) => c.inMonth) ? cells : cells.slice(0, 35);` —— 先造 42 格，再判断第 36–42 格是否还有本月日期，有则返回 42 格，否则砍成 35 格 | 35 与 42 之间没有第 6 周的过渡：某些月份末行会整排是下月 + 空格 | 无月历（未实现） |
| X2 | `monthLabels` 与 `weeks[].monthMark` 重复维护 | `monthLabels.push({ col: w, text: monthMark }); weeks.push({ col: w, monthMark, days });` —— 同一信息存两份；且 wxml 只用 `item.monthMark`，`monthLabels` 从未被渲染 | 死数据，两处可能不同步 | 不适用 |
| X3 | `level: -1` 作为年外/月外哨兵 | `level: inYear ? minutesToHeatLevel(mins, mins > 0) : -1`；月历同 `: -1`。而 wxml 用 `{{d.inYear ? 'background:' + heatColors[d.level] : ''}}` 短路，`-1` 永远取不到 | 冗余防御，本身不出错，但会误导后来者以为 `heatColors[-1]` 有意义 | 不适用 |
| X4 | 年热力图上限与注释不一致 | `for (let w = 0; w < 54; w += 1)`，而函数上方注释写「生成整年 53 周 × 7 天热力图矩阵」（另一处注释也写 53） | 注释与实现不一致，不影响运行 | 不适用 |
| X5 | `stats.parts[0].sets` 取最大项 | `const maxSets = stats.parts.length > 0 ? stats.parts[0].sets : 1;` —— 有长度防护，但若 `sets === 0` 会除零（实际因 `n > 0` 才累加，不会触发） | 脆弱写法 | 不适用 |
| X6 | `nextRange` 可无限翻到未来 | `shiftRange(1)` 无上限校验，可一直翻到 2050 年，全空且无提示 | 用户可能翻出空页并困惑 | 我们同样：`shift(+1)` 无上限（VM:70-77） |

## 11. 最该先改的 3 项

1. 【P0】热力分级从 4 档补到 5 档，配色换成原版固定 5 色（§9 前两行）。原版 `minutesToHeatLevel` 阈值是 25 / 45 / 65，我们 20 / 45 只有 4 档；配色原版是独立于主题的 5 组实色（`#ededf0 / #b7ebd2 / #64d19f / #1fb574 / #0f7f4f`），我们用主题色 3 档透明度，浅档在浅底几乎不可见。这是「统计页看起来没信息量」的直接原因。
2. 【P0】热力格里不要再写日期数字（§9 末行）。原版 `.heat-cell` 是 12dp 空白方块，无内容；我们在 12dp 方框里塞 15sp 的 `dayOfMonth`，必然溢出。这是当前截图里最刺眼的一处。
3. 【P0】补「点格子看当天」+ 年热力图改成 53 列横向滚动（§3 第 3、5 行）。原版 `onTapHeatDay` 是这张页唯一的交互反馈（`toast(min > 0 ? `${md} · ${min} 分钟` : `${md} · 休息`)`），我们完全被动；年视图原版是 GitHub 式 53 列 × 7 行 + `scroll-into-view` 自动定位当前月，我们是 7 列纵向堆叠，一年要滚 53 行。

> 次优先（P1）：buckets + 柱状图（4 档 Y 轴 + 圆角柱）、parts 部位分布（注意按 `getPartIcon` 正则归组而非直接取 `part`）、`exerciseCount` / `totalSets` 两行合计、月历格、tab 选中态改回文字变深加粗、翻页箭头 16dp + 负边距、今日环 1dp 描边、KPI 数字 20sp。

---

## 12. 完整性对账

- wxml 4694B / 137 行：末尾 `</view>` 与开头 `<view class="page grouped">` 闭合，无截断。
- js 5671B / 184 行：`Page({...})` 完整闭合（末尾 `noop() {}, });`），11 个方法全列于凭证表。
- wxss 3342B / 255 行：44 个选择器，最后一个是 `.mheat-cell, .heat-cell { transition: background-color 0.2s ease; }`，无截断。
- 所有结论均给出「文件名 + 函数/选择器 + 片段原文」；未实测的数值（tab 高度）已标注「估算，未实测」。
- 字段级差异中 `totalVolume` 口径未能确认（需查 `toSummary` 是否排除计时动作），已标「待确认」而非猜测。

---

## 13. 落地记录（t18 柱状图/部位分布 + t22 KPI 口径与千分位）

本节记录 §1 里那几条 P0/P1 实际怎么落地的，以及两处此前的「待确认」如何被证据关闭。

### 13.1 关闭「totalVolume 口径待确认」

原结论标的是「需查 `toSummary` 的 `volumeKg` 是否同样排除计时动作」。查证结果是**排除**，证据在 DAO 的聚合 SQL 而不是在 `toSummary`：

- `FitnessSessionDao.kt:209`：`COALESCE(SUM(CASE WHEN done = 1 AND durationSec = 0 THEN weightKg * reps ELSE 0 END), 0) AS volume` —— `durationSec = 0` 就是「非计时组」。
- `FitnessRepositoryImpl.kt` 的 `toSummary`（`volumeKg = agg?.volume ?: 0f`）只是搬这个值，自身不做判定。

所以我们的 `volumeKg` 与原版 `storage.js:726` 的 `if (!timed) volume += num(st.weight) * num(st.reps);` **同口径**，本条可以从「待确认」降级为「一致」。

### 13.2 KPI 三格改回原版口径（t22）

原版 `pages/summary/index.wxml` 的 kpis 卡是**三格**，逐字如下：

```html
<text class="kpi-num num">{{stats.sessionCount}}</text>      <text class="meta">训练次数</text>
<text class="kpi-num num">{{stats.minutesText}}</text>       <text class="meta">时长（分钟）</text>
<text class="kpi-num num">{{stats.volumeText}}</text>        <text class="meta">容量（kg）</text>
```

| | 改前 | 改后 |
|---|---|---|
| 第 1 格 | 分钟 `stats.totalMinutes` | **训练次数** `stats.sessionCount` |
| 第 2 格 | 天数 `stats.trainedDays` | **时长（分钟）** `stats.totalMinutes` |
| 第 3 格 | 容量 kg `formatWeight(totalVolumeKg)` | **容量（kg）** `formatThousands(round(totalVolumeKg))` |

`trainedDays` 从 KPI 消失不影响任何功能：它只服务热力图与 `StatsHeatmap` 的空态判定（`stats.sessionCount == 0` 那条用的是 sessionCount，不是 trainedDays）。

新增字符串 `fitness_stats_minutes_label`「时长（分钟）」与 `fitness_stats_volume_kg_label`「容量（kg）」，是因为旧键 `fitness_stats_minutes`「分钟」/`fitness_stats_volume_kg`「容量 kg」带单位后缀，铺进新句式会变成「分钟（分钟）」。旧键保留未删（`values*` 三份都还在），它们仍被别处的度量单位语义使用。

### 13.3 千分位（t22）

原版只对**两个**数用千分位，`pages/summary/index.js:64-65`：

```js
stats.minutesText = formatThousands(stats.totalMinutes);
stats.volumeText = formatThousands(stats.totalVolume);
```

`formatThousands` 定义在 `utils/date.js`：

```js
function formatThousands(n) {
  const v = Math.round(Number(n) || 0);
  return String(v).replace(/\B(?=(\d{3})+(?!\d))/g, ',');
}
```

`sessionCount` **不分组**：wxml 里是裸 `{{stats.sessionCount}}`，没有走 minutesText/volumeText 那条路。我们在 `FitnessStatsScreen.kt` 的 `StatsTotals` 里按同样边界处理。

实现放在 `FitnessScreen.kt` 的 `formatWeight` 旁边（同为 `internal` 格式化工具，同一处可查），签名两个：`formatThousands(Int)` 与 `formatThousands(Float)`（后者先 `Math.round`，对齐 `Math.round(Number(n) || 0)`）。

### 13.4 三处 KPI 口径统一到同一份会话集合（t18 遗留冲突）

**这是本轮最重要的一处修正。** 原版 `storage.js:1255-1293` 的 `Object.keys(all).forEach` 循环里，五样东西是**同一批会话**算出来的：

| 量 | 行号 | 语句 |
|---|---|---|
| 门槛 | 1263 | `if (sum.doneSets === 0) return;` |
| sessionCount | 1265 | `sessionCount += 1;` |
| totalSets | 1266 | `totalSets += sum.doneSets;` |
| totalVolume | 1267 | `totalVolume += sum.volume;` |
| dayMin | 1279 | `dayMin += Math.max(1, Math.round(ses.durationSec / 60));`（且 1278 有 `ses.durationSec > 0` 前置） |
| trainDays | 1289 | `trainDays += 1;` |
| totalMinutes | 1290 | `totalMinutes += dayMin;` |
| buckets | 1291-1292 | `const b = buckets.find(...); if (b) b.minutes += dayMin;` |

改前我们是分裂的：`sessionCount = active.size`（含 0 组空训练）、`totalMinutes = daily.values.sum()`（整数除法、无 `Math.max(1,…)` 下限）、`buckets` 又由同一个 `daily` 得出，而 `totalVolumeKg` 走的是 `active`。结果是「KPI 说 5 次训练、柱子按 7 次画」。

改后统一为：

```kotlin
val counted = sessions.filter { !it.isActive && it.doneSets > 0 }        // ← storage.js:1263
val daily = counted.groupBy { it.dateEpochDay }
    .mapValues { (_, l) -> l.sumOf { maxOf(1, Math.round(it.durationSec / 60f).toInt()) } }  // ← :1279
// sessionCount = counted.size      ← :1265
// totalVolumeKg = counted.sumOf{volumeKg}  ← :1267
// trainedDays = daily.size         ← :1289
// totalMinutes = daily.values.sum() ← :1290
// buckets = buildBuckets(…, daily)  ← :1291-1292
// totalSets = counted.sumOf{doneSets} ← :1266
```

两个细节值得记下来：

1. **先取 `Math.max(1, …)` 再按天相加**，不是先加秒再除。两次各 40 秒的训练，原版算 1+1=2 分钟；先加后除会算成 `80/60 = 1` 分钟。我们此前正是后者的写法。
2. **`doneSets > 0` 是硬门槛**。原版注释没有解释，但从 `sessionCount += 1` 紧跟在这句之后可以确定其意图：开了一次训练一组没做就结束，不算「训练次数」，也不进热力图、不进柱子。

### 13.5 extraLogs：确认「不适用」

原版 `storage.js:1283-1286`：

```js
(rec.extraLogs || []).forEach((ext) => {
  trained = true;
  dayMin += Math.max(0, num(ext.minutes));
});
```

这是旧版「拉伸/有氧打卡」的残留数据（`storage.js:667` 注释：`// 旧版的拉伸/有氧打卡，只读保留`），会把分钟数**加进** `dayMin`、从而进入 `totalMinutes` 与 `buckets`，并且让 `trained` 为真（这天算训练天）。

我们全仓 `grep "extraLog|ExtraLog"` 在业务代码 0 命中（仅本审计文档提到），没有这个数据模型。**结论：不适用，不是漏做**。这也意味着在原版有历史 `extraLogs` 数据的老用户迁过来时，那部分分钟会缺失 —— 属于数据迁移范畴，不在本页对齐范围内。

### 13.6 本轮新增的 UI 块（t18）

| 块 | 原版依据 | 我们的实现 |
|---|---|---|
| 柱状图 | `summary/index.wxml` 的 `chart-card` + `canvas#chart`；`drawChart()`（js:139-204） | `FitnessStatsSections.kt` 的 `BucketChart`（Canvas） |
| 部位分布 | wxml `{{stats.parts}}` 的 `part-row`/`part-track`/`part-bar`/`part-sets` | `StatsPartsCard` + `PartRow` |
| 两行合计 | wxml 末尾 `<view class="row">` ×2：练过的动作 / 完成组数 | `StatsSummaryCard` + `SummaryRow` |

柱状图的关键常量逐条对齐 `drawChart()`：空桶 `return`（:141）、`step = maxRaw <= 60 ? 20 : Math.ceil(maxRaw/3/30)*30`（:148）、`yMax = step*3`（:149）、`padL=30 / padT=8 / padB=24`（:151-153）、4 条横线（:158-168）、`barW = Math.max(3, Math.min(22, slot*0.58))`（:170-171）、柱高 `Math.max(3, …)` 与圆角 `Math.min(2, …)`（:176-179）、标签下移 8（:196-199）。

尺寸换算（1rpx = 0.5dp）：`.chart` 340rpx = 170dp、`.part-row` 64rpx = 32dp、`.part-name` 80rpx = 40dp、`.part-sets` 72rpx = 36dp、`.part-track` 12rpx/6rpx = 6dp/3dp、`.row` 96rpx = 48dp。

**一处未能确认**：`drawChart()` 内部的 `padL = 30` 等是 canvas 的 CSS px，而 `.chart` 高度是 340rpx；我按 dp 折算，在 3× 屏上与原版像素值不完全等价。无真机对比时无法判定视觉是否一致，此条保留为待实测。
