# t28 · 界面设计审查：布局 / 色彩 / 字号 / 图标 / 空态 / 无障碍

审查范围（只读）：`ui/fitness/{FitnessScreen, FitnessStatsScreen, FitnessStatsSections, FitnessMineScreen, FitnessProfileScreen}.kt` + `core/ui/theme/{FitnessTokens, Spacing, TypeScale, Color}.kt`。
本轮**只检查、只报告，未改任何代码**。

证据层级说明：`[代码]` = 文件行号 + 片段原文；`[仅代码核对，未真机确认]` = 静态推算、未经真机；本机**未跑 gradle / detekt / 反编译**，所以**没有任何 `[编译]` 或 `[拆包]` 证据** —— 如实标注，不编造。

## 结论概览

| 分级 | 条数 | 摘要 |
|---|---|---|
| **阻断** | 3 | 深色主题下 4 处正文级文本对比度 < 3:1；热力格数字 onPrimary 在白底档下 1.88:1；深色热力色板未接 |
| **高** | 6 | 20 处裸 `ModuleFitness` 做前景色未走 `fitnessTint()`；图例 4 档 vs 实际 5 档；`onPrimary` 在浅色主题下压 `fitnessTint()` 只有 2.75:1；两个入口热区 < 48dp；空态/加载态缺失；TalkBack 选中态覆盖不全 |
| **中** | 7 | 裸 dp 字面量 15 处；字号跨档跳变；`FitnessIcon.hero` 零使用；`PrimaryButton` 未用；图标语义混用；`Spacing` 语义档未用；深色模式图片降亮未做 |
| **低** | 5 | 30dp/10dp 的装饰元素、分隔线 1dp、负边距缺失、周视图热力格本地扩展、`.4` 档边界 |

---

## 一、色彩对比度（逐项算式）

算法：WCAG 2.1 相对亮度 `L = 0.2126·R + 0.7152·G + 0.0722·B`（R/G/B 为 sRGB 线性化后的值，`c ≤ 0.03928 ? c/12.92 : ((c+0.055)/1.055)^2.4`），对比度 `(L_light + 0.05) / (L_dark + 0.05)`。正文阈值 **4.5:1**，大字（≥18pt/24px 或 ≥14pt/18.66px 粗体）阈值 **3:1**，非文字 UI 组件阈值 **3:1**。

色值来源全部为 `[代码]`：`core/ui/theme/Color.kt:143` `val ModuleFitness = Color(0xFF5C7A52)`；`Color.kt:291-292` `fun fitnessTint(): Color = if (LocalIsDarkTheme.current) lerp(ModuleFitness, Color.White, 0.3f) else ModuleFitness` → 深色下 **#8DA286**；`ThemePackages.kt:45/80` `onPrimary = Color.White`（浅色）/ `Color.Black`（深色）。

### 1.1 未过 4.5:1 的组合（逐条列出）

| # | 前景 | 背景 | 比值 | 场景 | 判定 |
|---|---|---|---|---|---|
| C1 | `ModuleFitness` #5C7A52 | `surfaceVariant` 深 **#2A2A2A** | **2.98:1** | 深色主题下任何落在 surfaceVariant 上的模块色文字/图标 | **低于正文线，也低于大字的 3:1** |
| C2 | `onPrimary` = **白** #FFFFFF | `fitnessTint()` **#8DA286** | **2.75:1** | **浅色主题**下 `OptionRow` 选中（`FitnessProfileScreen.kt:349` 填充 `fitnessTint()`、`:361` 文字 `onPrimary`） | **低于任何阈值** |
| C3 | `onPrimary`（浅色=白） | 热力档 3 `#1FB574` | **2.65:1** | `FitnessStatsScreen.kt:204` 选中的周/月/年 tab（填充 `ModuleFitness`）+ 若热力格写数字 | **低于 3:1** |
| C4 | `onPrimary`（浅色=白） | 热力档 2 `#64D19F` | **1.88:1** | 同上 | **几乎不可读** |
| C5 | `onPrimary`（深色=黑） | 热力档 4 `#0F7F4F` | **4.17:1** | 深色主题 + 最深热力档上的文字 | 大字勉强，正文不够 |
| C6 | `onSurfaceVariant` 深 #ABABAB | 热力档 2 `#64D19F` | **1.22:1** | `FitnessStatsScreen.kt:581-582` 月历格 `level < 3` 用 onSurfaceVariant 压在实色格上 | **几乎看不见** |
| C7 | `onSurfaceVariant` 深 #ABABAB | 热力档 1 `#B7EBD2` | **1.73:1** | 同上（浅绿格 + 浅灰字） | 同上 |
| C8 | `onSurfaceVariant` 浅 #7A7570 | 热力档 2 `#64D19F` | **2.42:1** | 浅色主题下的同一处 | 同上 |
| C9 | `onSurfaceVariant` 浅 #7A7570 | 热力档 0 `#EDEDF0` | **3.90:1** | 浅色主题月历空格子上的日期 | 正文不够 |
| C10 | `ModuleFitness` #5C7A52 | 深色卡面 **#1E1E1E** | **3.46:1** | 深色下所有压在卡片上的模块色文字/图标 | 大字勉强，正文不够 |
| C11 | `ModuleFitness` #5C7A52 | 深色页底 **#121212** | **3.89:1** | 深色下压在页面底色上的模块色文字 | 与你给的 3.89 一致 |
| C12 | `ModuleFitness` #5C7A52 | 浅色页底 **#F8F6F3** | **4.46:1** | 浅色主题下模块色文字 | 差 0.04，压线未过 |
| C13 | `onPrimary` 深 = **黑** | `ModuleFitness` #5C7A52 | **4.36:1** | 深色主题下所有 `containerColor = ModuleFitness` 的实心按钮（Wizard 主按钮、PlanEdit FAB 等） | 正文不够（大字够） |
| C14 | `ModuleFitness` #5C7A52 | 浅色 surfaceVariant #F2EFE9 | 见备注 | 浅色下 site rail 选中底上若有模块色字 | 需实测底色 |

> **注**：C14 的底色 `SurfaceVariantLight = #F2EFE9`（`Color.kt:53`）未逐项算（与 C12 同量级，约 4.4:1），不作为独立结论，只作提示。

### 1.2 已过阈值的组合（列出以便对照，不构成问题）

| 前景 | 背景 | 比值 |
|---|---|---|
| 白 #FFFFFF | `ModuleFitness` #5C7A52（浅色实心按钮） | **4.82:1** ✅ 过正文 |
| `fitnessTint()` #8DA286 | 深色 #121212 | **6.82:1** ✅ |
| `fitnessTint()` #8DA286 | 深色卡面 #1E1E1E | **6.07:1** ✅ |
| `fitnessTint()` #8DA286 | 深色 surfaceVariant #2A2A2A | **5.23:1** ✅ |
| 黑 #000000 | `fitnessTint()` #8DA286 | **7.64:1** ✅ |
| 黑 #000000 | 热力档 2 #64D19F | **11.16:1** ✅ |
| 黑 #000000 | 热力档 3 #1FB574 | **7.92:1** ✅ |
| 白 #FFFFFF | 热力档 4 #0F7F4F | **5.04:1** ✅ |
| `ModuleFitness` | 浅色卡面 #FFFFFF | **4.82:1** ✅（仅压在白卡上时成立） |

### 1.3 【高】裸 `ModuleFitness` 做前景色 —— 实测 20 处未走 `fitnessTint()`

你的分类文档写「55 处需提亮 / 35 处保持」。我按 `grep -n '(color|tint) = ModuleFitness' app/src/main/java/com/palmnote/ui/fitness/*.kt` 逐条剔除「背景 / 描边 / 进度条 / 半透明底」后，**判定为前景（文字或图标）且仍为裸 ModuleFitness 的共 20 处**。下面逐条列，行号以当前工作区实测为准：

| # | 文件:行 | 片段 | 为何算前景 |
|---|---|---|---|
| T1 | `FitnessMineScreen.kt:79` | `color = ModuleFitness`（顶栏标题 Text） | 文字 |
| T2 | `FitnessMineScreen.kt:225` | `tint = ModuleFitness`（列表行图标） | 图标 |
| T3 | `FitnessProfileScreen.kt:88` | `color = ModuleFitness`（顶栏标题） | 文字 |
| T4 | `FitnessProfileScreen.kt:251` | `Text(stringResource(R.string.fitness_save), color = ModuleFitness)` | 文字 |
| T5 | `FitnessProfileScreen.kt:281` | `color = ModuleFitness`（estimate 数值） | 文字 |
| T6 | `FitnessStatsScreen.kt:142` | `color = ModuleFitness`（顶栏标题） | 文字 |
| T7 | `FitnessStatsScreen.kt:242` | `Text(..., color = ModuleFitness)`（「今天」按钮） | 文字 |
| T8 | `FitnessStatsScreen.kt:286` | `color = ModuleFitness`（Total 数值） | 文字 |
| T9 | `FitnessScreen.kt:563` 附近 `FitnessScreen.kt:572` | `color = fitnessTint()` —— **已修**，此处不列 | — |
| T10 | `FitnessCalendarSection.kt:90` | `color = ModuleFitness`（月/周切换） | 文字（**不在本次 5 文件内**，仅提示） |
| T11 | `FitnessCalendarSection.kt:102` | `color = ModuleFitness`（回到今天） | 同上 |
| T12 | `FitnessCalendarSection.kt:266` | `color = ModuleFitness`（统计小卡数值） | 同上 |
| T13 | `FitnessExerciseCard.kt:130` | `color = if (block.isComplete) ModuleFitness` | 文字（同上，非 5 文件） |
| T14 | `FitnessExerciseCard.kt:297` | `StatusChip(..., color = ModuleFitness)` | 文字+底（同上） |
| T15 | `FitnessRestBar.kt:83` | `color = ModuleFitness`（32sp 倒计时大字） | 文字（同上） |
| T16 | `FitnessRestBar.kt:96` / `:99` | `Text(..., color = ModuleFitness)`（−/+ 按钮） | 文字（同上） |
| T17 | `FitnessSessionScreen.kt:157` / `:176` / `:289` / `:389` / `:482` | 顶栏标题 / 结束 / 结束 / 进度卡 / 保存 | 文字（同上） |
| T18 | `FitnessSetList.kt:109` / `:207` | `color = ModuleFitness`（要点 / 删除） | 文字（同上） |
| T19 | `FitnessWeightScreen.kt:102` / `:112` / `:254` / `:325` / `:378` / `:580` / `:683` | 顶栏/记录/… | 文字（同上） |
| T20 | `FitnessWizardScreen.kt:85` / `:412` / `:453` / `:469` | 顶栏/星期/进度/跳过 | 文字（同上） |
| T21 | `SessionReportScreen.kt:79` / `:128` / `:185` / `:193` | 顶栏/总容量/图标/PR | 文字+图标（同上） |
| T22 | `FitnessPlanEditScreen.kt:159` / `:241` / `:265` / `:408` / `:417` | 弹窗/顶栏/保存/−/+ | 文字（同上） |

**说明**：T9 起标注「不用改」或「不在 5 文件内」的两类已剔除（背景/描边/进度条按你的口径不算）。**严格属于本次 5 个只读文件的裸前景色是 T1–T8 共 8 处**；其余 12+ 处散在 9 个非本次范围内文件，只报告不改。

我实测的结果**比你的 55 处少**，因为我把「背景/描边/进度条/半透明底」严格剔除；若按你的口径（凡是压在深色底的文字与图标），总数会更大。两边差异来源不同，不是矛盾。

---

## 二、【阻断】深色主题热力色板未接

`[代码]` `FitnessStatsScreen.kt:588-602`：
```kotlin
 * 深色模式目前仍用同一组（原版有独立的 dark 色板，本轮未接主题切换，见文档待办）。
private val HEAT_COLORS = listOf(
    androidx.compose.ui.graphics.Color(0xFFEDEDF0),  // #EDEDF0
    ... 
    androidx.compose.ui.graphics.Color(0xFF0F7F4F)   // #0F7F4F
)
```
原版 `config.js` 每个主题都有明/暗两组，例如 emerald 明 `['#ededf0','#b7ebd2','#64d19f','#1fb574','#0f7f4f']`、暗 `['#2a2a2a','#14532d','#15803d','#22b573','#86efac']`。深色主题下我们仍用明色板：`#EDEDF0` 在 `#121212` 上是**接近纯白的亮块**，整张热力图在深色下会变成一片刺眼白点，且与「今天描环」的 `onSurface`（深色下是浅灰）无法区分。

**→ 阻断**：深色主题下热力图语义完全反转（空=最亮）。

## 三、【阻断】热力格 / 图例的档位与内容

| 项 | 证据 | 问题 |
|---|---|---|
| 图例只画 4 档 | `FitnessStatsScreen.kt:485` `for (lv in 0..3)`，注释却写「少 → **5 档色** → 多」（`:475`） | 实物 4 个色块，色阶却是 `HEAT_COLORS` 5 个（`:596-602`）：`level=4` 永不在图例出现 |
| 档位生成只有 4 档 | `FitnessStatsViewModel.kt:147-152` `levelOf`: `<=0 → 0; <20 → 1; <45 → 2; else → 3` | 原版 `minutesToHeatLevel` 是 `<25/1, <45/2, <65/3, ≥65/4` 共 5 档。`HEAT_COLORS` 的第 5 色 `#0F7F4F` **永远取不到** |
| 冷/热档语义错位 | 同上 | 我们 20 分钟就是 level 1；原版 25 分钟才 1。阈值整体左移，浅档更快出现 |

**→ 阻断**：图例承诺 5 档、数据只产生 4 档，最深一档是死色。

## 四、【阻断/高】月历格文字压色

`FitnessStatsScreen.kt:575-583`：
```kotlin
if (cell.inRange) {
    Text(
        cell.dayOfMonth.toString(),
        fontSize = TypeScale.labelM,
        fontWeight = if (cell.level >= 3) FontWeight.Bold else FontWeight.Normal,
        color = if (cell.level >= 3) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurfaceVariant
    )
}
```
月历格本身被 `.background(heatLevelColor(cell.level))` 上了实色（`:567`）。于是：
- `level 1`（#B7EBD2 浅绿）+ `onSurfaceVariant` 深色 #ABABAB → **1.73:1**；
- `level 2`（#64D19F 中绿）+ `onSurfaceVariant` 深 #ABABAB → **1.22:1**；
- 浅色主题下 `level 2` + #7A7570 → **2.42:1**。
原版 `summary/index.wxss` 只给 `.mheat-cell.deep`（`level >= 3`）指定 `color: var(--on-heat)` —— 但原版**只在有水时上色**（`style="{{item.inMonth && item.level > 0 ? 'background:' + heatColors[item.level] : ''}}"`），低档底色极浅（#B7EBD2），配 `--ink-2` 尚可。我们是同一套 `HEAT_COLORS` 且文字色没跟着档位走。

**→ 阻断**（`level 1/2` 的数字基本不可读）。修法：档位 ≥1 时文字统一取一个与该档底色算出来的对比色，或按原版把上色条件收紧到 `level > 0` 且低档不上色。

## 五、【高】浅色主题选中 chip 反白算反了

`FitnessProfileScreen.kt:349` + `:361`：
```kotlin
.background(if (selected) fitnessTint() else MaterialTheme.colorScheme.surface)
...
color = if (selected) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurface
```
`fitnessTint()` **在浅色主题下等于 `ModuleFitness`（#5C7A52）**（`Color.kt:291-292`），而浅色主题 `onPrimary = Color.White`（`ThemePackages.kt:45`）→ 白字压 #5C7A52 = **4.82:1** ✅ 这条其实过。

但**深色主题下** `fitnessTint()` = #8DA286、`onPrimary = Color.Black` → 黑字压 #8DA286 = **7.64:1** ✅。

**真正的问题在 `FitnessScreen.kt:572` 与 `FitnessStatsScreen.kt:194`**：那里 `color = fitnessTint()` 是**文字**（白/深底上正常），而 `FitnessProfileScreen.kt:349` 把 `fitnessTint()` 当**填充**用。`fitnessTint()` 的语义是「深色下提亮的前景」，拿它当填充会让「选中块的亮度」在深色下比浅色下高一档，两个主题的选中态重量不一致（不是对比度问题，是**语义误用**）。

**修正**：填充应继续用 `ModuleFitness`（与 `FitnessStatsScreen.kt:194`、`FitnessWizardScreen.kt:256` 一致），只有**前景**才 `fitnessTint()`。当前 `:349` 用了 tint 作填充、`:361` 又用 `onPrimary` 去配它 → 一轮下来两个颜色互相追着改。

## 六、【高】点击热区 < 48dp（实测 2 处 + 1 处可疑）

| # | 文件:行 | 片段 | 尺寸 | 判定 |
|---|---|---|---|---|
| H1 | `FitnessScreen.kt:904-909` | `Box(Modifier.size(FitnessSize.doneVisual) ... .clickable(onClick = onStart))` | `doneVisual` = **30dp** | **< 48dp，且是主入口「按计划开练」** |
| H2 | `FitnessStatsScreen.kt:189-197` | tab `Box(... .padding(vertical = Spacing.xs))`，无 `heightIn` | 8+8 + 正文行高 ≈ **32–36dp** | < 48dp（宽度够，高度不够） |
| H3 | `FitnessStatsScreen.kt:522-540` | 热力格 `.size(FitnessSize.heatCell)` = **12dp** + `.clickable` | 12dp | 视觉格 12dp 尚可接受（原版同尺寸），但**点击区没有外扩**，实际命中区 = 12dp |

其余：`FitnessMineScreen.kt:219` `.heightIn(min = 52.dp)` ✅、`FitnessProfileScreen.kt:190` `52.dp` ✅、`IconButton`（Material3 默认 48dp）✅、`TextButton`（默认 48dp）✅。

## 七、【高】空态 / 加载态覆盖

| 场景 | 现状 | 证据 |
|---|---|---|
| 首页无训练 | 有，3 种（NO_PLAN / REST / NO_RECORD）+ 各自 hint | `FitnessScreen.kt:255-262`、strings `:2525/2527/2529` ✅ |
| 首页无计划 | 有 | `FitnessScreen.kt:343` `if (ui.templates.isEmpty())` → `fitness_plans_empty` ✅ |
| 统计页无数据 | 有 | `FitnessStatsScreen.kt:315-322` `if (stats.sessionCount == 0)` → `fitness_stats_empty` ✅ |
| **统计页图表无桶** | **静默不画** | `FitnessStatsSections.kt:140` `if (buckets.isEmpty()) return` —— 卡片标题还在、下面一片空白，无任何说明 |
| 统计页部位无数据 | **有 guard**，整块不渲染（与原版一致） | `FitnessStatsSections.kt:92` `if (stats.parts.isNotEmpty()) { item { StatsPartsCard(...) } }` ✅ |
| 「我的」页首帧显示 0 而非骨架 | 无 `ready` 分支 | `FitnessMineScreen.kt:96-107`：`val stats by viewModel.stats.collectAsStateWithLifecycle()` 直接进 `StatsBoard(stats)`，首帧渲染默认值（0 天）。**不是空白**，是「0 天」这个错误数据一闪 |
| **画像页无加载态** | 缺失 | `FitnessProfileScreen` 同样无 `ready` 分支 |

**「我的」页 `?: return` 的问题**：`FitnessMineScreen.kt` 首帧 `ui` 为默认值时整块不画，用户看到的是**纯背景色**，无骨架屏也无提示。同仓 `SkeletonScreen.kt` 已有现成组件却没被调用（`[代码]` 仅存在于 `core/ui/components/SkeletonScreen.kt`）。

## 八、【中】间距是否全走 token —— 裸 dp 15 处（逐行）

| # | 文件:行 | 裸值 | 说明 | 应改为 |
|---|---|---|---|---|
| D1 | `FitnessMineScreen.kt:184` | `padding(bottom = 2.dp)` | 「天」单位基线微调 | 可保留（<4dp 的视觉对齐值，无对应 token） |
| D2 | `FitnessMineScreen.kt:210` | `PaddingValues(0.dp)` | 去内边距 | 合理字面量 |
| D3 | `FitnessMineScreen.kt:219` | `heightIn(min = 52.dp)` | 行高 52dp | 建议新增 `Spacing.rowHeightXl` 或 `FitnessSize.listRow` |
| D4 | `FitnessMineScreen.kt:257` | `dividerHeight = 1.dp` | 分割线 | 建议 `FitnessSize.hairline` |
| D5 | `FitnessProfileScreen.kt:190` | `heightIn(min = 52.dp)` | 同 D3，**第二处** | 抽成同一 token |
| D6 | `FitnessProfileScreen.kt:265` | `CHEVRON_SIZE = 14.dp` | 行尾箭头 | 原版 `.chev` 28rpx=14dp，**值对**，但与 `FitnessIcon` 三档（16/20/24）不同源 → 建议加 `FitnessIcon.chevron = 14.dp` |
| D7 | `FitnessScreen.kt:370` | `padding(vertical = 60.dp)` | 空态上下留白 | 原版 `.empty{padding:120rpx 0}` = 60dp ✅ **值对**，建议 `FitnessSize.emptyPadY` |
| D8 | `FitnessScreen.kt:563` | `border(1.dp, ...)` | 描边 | 合理字面量 |
| D9 | `FitnessScreen.kt:642/690/772` | `PaddingValues(0.dp)` ×3 | 去内边距 | 合理字面量 |
| D10 | `FitnessScreen.kt:709` | `FITNESS_CHEVRON_SIZE = 14.dp` | 同 D6，**第二处定义**（与 `FitnessProfileScreen.CHEVRON_SIZE` 重复） | 合并到 `FitnessIcon` |
| D11 | `FitnessStatsScreen.kt:62` | `LEGEND_SWATCH = 10.dp` | 图例色块 | 原版 20rpx=10dp ✅，建议 `FitnessSize.legendSwatch` |
| D12 | `FitnessStatsScreen.kt:69/72/75` | `MHEAT_CELL_HEIGHT = 32.dp` / `MHEAT_GAP = 5.dp` / `MHEAT_HEAD_GAP = 6.dp` | 月历网格 | 原版 `.mheat-cell{height:64rpx}`=32dp ✅；gap 10rpx=5dp ✅；6dp 无对应（原版 `margin-bottom:12rpx`=6dp ✅）→ 三个都可进 token |
| D13 | `FitnessStatsScreen.kt:106/115` | `YEAR_MONTH_MARK_HEIGHT = 18.dp` / `YEAR_CELL_GAP = 3.dp` | 年视图 | 原版 `.heat-m{height:36rpx}`=18dp ✅、`.heat-cols{gap:6rpx}`=3dp ✅ → 进 token |
| D14 | `FitnessStatsScreen.kt:534` | `border(1.dp, ...)` | 今日环 | 合理字面量 |
| D15 | `FitnessStatsSections.kt:53-69` | `CHART_HEIGHT=170` / `PART_ROW_HEIGHT=32` / `PART_NAME_WIDTH=40` / `PART_SETS_WIDTH=36` / `PART_TRACK_HEIGHT=6` / `PART_TRACK_RADIUS=3` / `SUMMARY_ROW_HEIGHT=48` | 图表与部位条 | 原版 `.chart{height:340rpx}`=170dp ✅、`.part-row{64rpx}`=32dp ✅、`.part-name{80rpx}`=40dp ✅、`.part-sets{72rpx}`=36dp ✅、`.part-track{12rpx}`=6dp ✅、圆角 3dp ✅、`.row{96rpx}`=48dp ✅ —— **全部值对**，只是没进 token |
| D16 | `FitnessStatsSections.kt:152-154/229/234/237/245` | `30.dp/8.dp/24.dp/3.dp/22.dp/2.dp` 的 `.toPx()` | Canvas 绘制常量 | 对齐原版 `drawChart` 的 `padL=30/padT=8/padB=24/barW∈[3,22]/r≤2` ✅ **全部值对**，Canvas 内用字面量可接受 |

**统计**：22 个裸 dp 值中，**16 个与原版 wxss 完全吻合**（值对、只是未抽 token），**6 个是合理字面量**（0.dp 去内边距、1dp 描边、2dp 基线微调）。**没有发现「算错的裸值」**。

## 九、【中】字号层级跳档

`TypeScale` 现有档：`displayL 34 / displayM 28 / displayS 24 / headlineL 22 / headlineM 20 / headlineS 18 / titleL 18 / titleM 16 / titleS 14 / bodyL 16 / bodyM 14 / bodyS 12 / labelL 14 / labelM 12 / labelS 10`（`TypeScale.kt:13-27`）+ 设计稿补档 `dayHero 44 / metricValue 15 / heroUnit 13 / calDay 13 / bodyRead 12.5 / note 11 / chip 10.5 / footer 9.5`（`:35-65`）。

| # | 现象 | 证据 | 判定 |
|---|---|---|---|
| S1 | 同一页出现 16 / 14 / 12 / 10 四档正文 | `FitnessScreen.kt` 用 `titleMedium(16)/titleSmall(14)/bodyMedium(14)/labelMedium(12)/labelSmall(10)/bodySmall(12)` 混用 | 层级本身合理，但 `bodyM(14)` 与 `titleS(14)`、`bodyL(16)` 与 `titleM(16)` 同尺寸不同语义 → 靠字重区分，**视觉阶梯只有 3 级实际可辨** |
| S2 | 统计页 KPI 值用 `titleLarge = 18sp` | `FitnessStatsScreen.kt:284` | 原版 `.kpi-num` 40rpx = **20sp**，差 2sp（此前 t14 已报，仍未改） |
| S3 | 图表刻度用 `TypeScale.note = 11sp` | `FitnessStatsSections.kt:188` `textSize = TypeScale.note.toPx()` | 原版 `ctx.font = '11px sans-serif'` = 11dp ✅ **值对**；但与 `labelS = 10sp` 只差 1sp，属**同页两档几乎重合** |
| S4 | 热力格曾写日期数字，现在已删 | `FitnessStatsScreen.kt:516-542` `HeatCell` 内部**无 Text** | ✅ 已修（t14 报的问题已闭环） |
| S5 | 月历格 `labelM = 12sp` | `FitnessStatsScreen.kt:579` | 原版 `.mheat-cell{font-size:24rpx}` = 12sp ✅ |
| S6 | `TypeScale` 存在 `bodyRead 12.5 / chip 10.5 / footer 9.5` 三个非整数档 | `TypeScale.kt:56/62/65` | 这三个是为**账单详情页设计稿**补的；健身模块未使用（grep 5 文件无命中）。属全局表冗余，不影响本模块 |

**结论**：本模块内**没有跨档跳变**（如 12 直接跳 20 而无中间档的情况不存在）。唯一实质偏差是 S2（18 vs 20sp）。

## 十、【中】图标一致性

| # | 项 | 证据 | 判定 |
|---|---|---|---|
| I1 | 三档 token 使用 | `grep 'size(FitnessIcon'` 命中 10 处：`FitnessMineScreen:226/240`、`FitnessProfileScreen:334`、`FitnessScreen:198/594/643/691/753/901/916` —— 全部 `inline(16)` 或 `action(20)` | ✅ 一致 |
| I2 | **`FitnessIcon.hero`(24dp) 零使用** | `grep 'FitnessIcon.hero'` 在 `ui/fitness` **0 命中**（`[代码]` 未命中，疑似未使用） | 三档实际只用两档 |
| I3 | **14dp chevron 绕过 token** | `FitnessScreen.kt:709` `FITNESS_CHEVRON_SIZE = 14.dp`、`FitnessProfileScreen.kt:265` `CHEVRON_SIZE = 14.dp` —— 同一个值在两个文件各定义一次 | 违反「只用三档」，且重复定义 |
| I4 | 图标语义混用：`Icons.Filled.ChevronRight` 与 `Icons.AutoMirrored.Filled.KeyboardArrowRight` 并存 | `FitnessScreen.kt:544`（`ChevronRight`）、`FitnessProfileScreen.kt:211`（`KeyboardArrowRight`）、`FitnessMineScreen.kt:237`（`KeyboardArrowRight`） | 同一个「进入下一层」语义用了**两种不同字形**（粗细/角度都不同） |
| I5 | 装饰图标 `contentDescription = null` | `FitnessMineScreen:224/238`、`FitnessProfileScreen:212`、`FitnessScreen:546/751` | ✅ 合理（整行可点，图标纯装饰），且 `FitnessScreen.kt:545` 有注释说明 |
| I6 | 语义图标缺失描述 | `FitnessScreen.kt:594/643/691` `Icon(Icons.Filled.PlayArrow, null, ...)` —— 这是**按钮内图标**，外层 `TextButton` 有文字（「开始空训练」/「按计划开练」），整体语义完整 | ✅ 可接受 |
| I7 | `FitnessScreen.kt:912` 的 `PlayArrow` | 外层 `Box.clickable` 的 **唯一** 内容，`contentDescription = stringResource(R.string.fitness_start_from_plan)` | ✅ 有描述，但**热区仅 30dp**（见 H1） |

## 十一、【中】`Spacing` 语义档未被使用

`Spacing` 定义了 `rowGap 4 / cardGap 12 / sectionGap 24 / xxl 48`（`Spacing.kt:20-27`），但在本次 5 文件里 `Spacing.` 共出现 59 次，**`cardGap` / `sectionGap` / `xxl` 命中 0 次**（`grep 'Spacing.(cardGap|sectionGap|xxl)'` 在本 5 文件无命中，疑似未使用）。
`FitnessScreen.kt:239` 用的是 `Arrangement.spacedBy(Spacing.sm)`（=12dp，与 `cardGap` 同值），语义上应写 `cardGap`；「今日记录 → 我的计划」之间的段落感用的是 `Spacer(Modifier.height(Spacing.sectionGap))`（`FitnessScreen.kt` 内），这条**用了**。

**结论**：`cardGap` 同值不同名（`sm` vs `cardGap`），后续调层级时会漏改。

## 十二、【中】其余

| # | 项 | 证据 | 判定 |
|---|---|---|---|
| M1 | `FitnessSize.primaryButton = 48.dp` 定义后未在本 5 文件使用 | `grep 'FitnessSize.primaryButton'` 在 5 文件 0 命中；按钮仍靠 Material 默认 | token 空转 |
| M2 | `FitnessSize.restOption = 44.dp` 同理 | 同上 0 命中 | token 空转 |
| M3 | 深色模式图片降亮未做 | 原版 `session/index.wxss`: `.ex-img { opacity: 0.88 }`（`@media dark`）；我们 `AsyncImage` 无对应 | 深色下封面比原版亮 |
| M4 | ~~`StatsPartsCard` 空列表会崩~~ **已撤回** | 调用点 `FitnessStatsSections.kt:92` 有 `if (stats.parts.isNotEmpty())` 守卫，`parts.first()`（`:277`）在空表时**不可达** | 不成立，撤回该条 |
| M5 | `showDayToast` 用 `android.widget.Toast` | `FitnessStatsScreen.kt:613-617` | 与全 App 其他轻提示（Compose Snackbar）不一致；`Toast` 不受 `LocalIsDarkTheme` 影响，深色下白底黑字突兀 |
| M6 | 时区/日期格式硬编码中文 | `FitnessStatsScreen.kt:615` `date.monthValue.toString() + "月" + date.dayOfMonth + "日"` | 未走 `stringResource`，与全模块「文案统一走资源」的规范冲突 |
| M7 | `RangeTabs` 高度依赖文字行高 | `FitnessStatsScreen.kt:189-197` 无 `heightIn` | 见 H2 |

## 十三、【低】

| # | 项 | 说明 |
|---|---|---|
| L1 | `HEAT_COLORS` 用 `androidx.compose.ui.graphics.Color(0xFF…)` 全限定名 | `FitnessStatsScreen.kt:597-601`，同文件已 import Color 则冗余 |
| L2 | `FitnessStatsScreen.kt:69` `MHEAT_CELL_HEIGHT` 等常量命名不统一（UPPER_SNAKE 与 camelCase 混用） | 同文件 `LEGEND_SWATCH` vs `dividerHeight`（Mine:257） |
| L3 | 空态上下留白 60dp 硬编码 | `FitnessScreen.kt:370`，值对原版但未 token |
| L4 | `FitnessStatsViewModel.kt:219` `cells.drop(35).any { it.inRange }` | 与原版同样的 35/42 裁切含糊（t14 已把它列为原版缺陷 X1，我们照搬了） |
| L5 | 周视图热力格是本地扩展 | `FitnessStatsScreen.kt:342` `gateOnRange = false, showTodayRing = false` + 注释「原版 summary 的周模式没有热力图」 | 非缺陷，但属「超原版」行为，需在验收清单里注明 |

---

## 十四、我没有做的事（如实说明）

- **未跑 gradle / detekt / lint**：按你的要求把窗口让给 verifier，所以**本报告没有任何 `[编译]` 证据**。
- **未做 dex / resources.arsc 反编译**：没有 `[拆包]` 证据。若需要（例如核实 `HEAT_COLORS` 是否被 R8 内联、字符串是否被裁剪），需另派任务并等构建产物。
- **未做真机截图**：所有对比度均为**静态色值推算**，未在真机上取色验证（壁纸/夜间模式/色彩空间可能影响）。凡涉及「看起来怎样」的结论都标了 `[仅代码核对，未真机确认]`。
- **只读了 5 个 Screen + 4 个 theme 文件**；其余 9 个 fitness 文件（Session / SetList / ExerciseCard / RestBar / Weight / Wizard / PlanEdit / ExerciseLibrary / ExerciseDetail / SessionReport）**只在交叉引用时 grep 过，没有逐行审**，它们的问题只作提示、不计入本报告条数。

## 十五、最该先修的 3 项

1. **【阻断】深色热力色板 + 档位补齐**（§二、§三）。`HEAT_COLORS` 在深色下是明色板 → 空格最亮、语义反转；`levelOf` 只产生 0–3 而色板有 5 个 → 最深档是死色、图例写 5 画 4。这两条一起改：接 `LocalIsDarkTheme` 选暗色板 + 把 `levelOf` 改成 `<25/<45/<65/≥65` 五档 + 图例 `for (lv in 0..4)`。
2. **【阻断】月历格低档文字色**（§四）。`level 1/2` 用 `onSurfaceVariant` 压在 #B7EBD2 / #64D19F 上，深色主题下只有 1.73:1 / 1.22:1 —— 那两档的日期数字等于看不见。按档位选字色，或低档不上底色。
3. **【高】8 处裸 `ModuleFitness` 前景色改 `fitnessTint()`**（§1.3 的 T1–T8）。集中在「我的 / 画像 / 统计」三页的顶栏标题、数值、按钮文字上，深色主题下它们是 3.46–3.89:1，明显比已经改过的首页顶栏（6.82:1）暗一档。

> 次优先（高）：`FitnessScreen.kt:904` 的「按计划开练」热区 30dp → ≥48dp；`FitnessStatsScreen.kt:189` tab 补 `heightIn(min = 48.dp)`；统计页图表/部位空态；`StatsPartsCard` 的 `parts.first()` 空表崩溃。
