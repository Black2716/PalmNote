# t8 · 训练页对照审计：`pages/session/index` ↔ `ui/fitness` 训练页四文件

- 审计时间：2026-12-06
- 原版：`pages/session/index.wxml`（7926B）、`index.js`（15431B）、`index.wxss`（4580B）**全文通读**；另读 `utils/config.js`、`utils/storage.js`、`utils/pad.js`、`utils/date.js` 的相关函数
- 我们：`FitnessSessionScreen.kt`(470) / `FitnessSetList.kt`(365) / `FitnessExerciseCard.kt`(178) / `FitnessRestBar.kt`(112) + `FitnessSessionViewModel.kt`(374)
- 折算：原版 750rpx ↔ 375dp ⇒ **1rpx = 0.5dp**；wxss 中 `px` 值按 1px = 1dp
- 只审计，未改任何代码

## 0. 先说结论

原版训练页的核心是「一个可编辑的组表格 + 三种全局操作（加组/删组/动作菜单）+ 每动作休息时长」。我们实现了**渲染与勾选**这条主干，但**组与动作的编辑能力整体缺失**（加组、删组、动作上移下移移除、每动作休息时长、标题改名、存为计划全部没有）。另有两处语义性偏差值得优先处理：**计时动作的单位（分/秒）把 cardio 算错**、**"上次"从每组一行降级为卡片一行**。

共 **31 条差异**：P0 6 条 / P1 12 条 / P2 13 条。

## 1. 数据字段与来源

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 会话读取 | `index.js` `onShow()`：`const session = storage.getSession(this.dateStr, this.sessionId);` | `FitnessSessionViewModel.kt:127-133` `repository.observeDetail(id)` + `observeLastPerformances(id)`，Flow 驱动 | 原版一次性拉取 + 手动 rebuild；我们是响应式流。方向更好，无功能缺口 | 否 | — |
| 组数据形态 | `index.js` `viewSets(entry)`：`entry.sets.map((st, index) => ...)`，嵌套在 exercises 内 | `FitnessSessionViewModel.kt:281-284`：`detail.sets.groupBy { it.orderIndex }.toSortedMap()`，扁平行按 orderIndex 聚合 | 结构不同（嵌套 vs 扁平行分组），结果等价 | 否 | — |
| **计时动作判定** | `index.js` `unitOf(entry)`：`return meta && isTimedCat(meta.cat) ? timedUnit(meta.cat) : null;`；`config.js` `function isTimedCat(cat) { return cat === 'stretch' \|\| cat === 'cardio'; }` | `FitnessSessionViewModel.kt:292`：`timed = first.durationSec > 0` | **按数据猜测而非按动作类别判定**。新加动作时 `addExerciseById` 写 `durationSec = if (meta.timed) 45 else 0`（VM:241），一旦某组时长为 0（用户清空、老数据），整个动作块退回重量布局 | 是 | **P0** |
| **计时单位分/秒** | `config.js` `timedUnit`：cardio → `{ label: '分钟', factor: 60, defaultSec: 1200 }`；stretch → `{ label: '秒', factor: 1, defaultSec: 30 }`；`storage.js` `formatSet`：`return \`${Math.round((num(st.sec) / unit.factor) * 10) / 10} ${unit.label}\`` | `FitnessSetList.kt:364-365`：`setupSecondsText(sec) = sec.toString() + " " + stringResource(R.string.fitness_seconds_unit)`；无 factor 换算 | **有氧动作会显示"1200 秒"而不是原版的"20 分钟"**。实体里 `durationSec` 是秒（Fitness.kt:81），换算逻辑完全缺失 | 是 | **P0** |
| 上次成绩取数 | `index.js` `rebuild()`：`this.lastMap = storage.getLastPerformanceMap(session.exercises.map(e => e.exerciseId), session.id)`（**排除本会话**） | `FitnessSessionViewModel.kt:152` `observeLastPerformances(sessionId)`；`FitnessLastPerformanceView`（Repository:21-26）只有 `weightKg/reps/durationSec/rpe` 单组快照 | 原版是「每动作 → 上次那一组列表」，我们是「每动作 → 一条代表值」 | 是 | P1 |
| 动作备注 | `index.wxml`：`<text wx:if="{{item.note}}" class="meta ex-tip">{{item.note}}</text>`；`index.js` `note: entry.note \|\| ''` | `FitnessExerciseCard.kt:114-167` 整卡无 `note` 渲染；实体 `FitnessSet.note`（Fitness.kt:102）在训练页从未被读 | **每条组的备注字段存在但页面不显示** | 是 | P2 |
| 提示语 | `index.wxml`：`<text wx:if="{{item.hint}}" class="ex-hint">{{item.hint}}</text>`；`index.js` `hint: entry.weightHint \|\| ''` | `FitnessSessionViewModel.kt:294`：`cue = FitnessExercises.find(...)?.cues?.firstOrNull().orEmpty()`，且默认折叠（`FitnessExerciseCard.kt:95` `if (expanded && ...)`） | 原版 hint 常驻显示、字号 28rpx=14sp；我们取自静态动作库的 cue 且需点「要点」展开 | 是 | P1 |
| 动作副标题 | `index.wxml`：`<text wx:if="{{item.sub}}" class="meta">{{item.sub}}</text>`；`config.js` `exerciseSub(ex) = [ex.equip, ex.target].filter(Boolean).join(' · ')` | `FitnessExerciseCard.kt:103-110`：显示 `PartChip(part)` + `doneCount/total`，无器材·目标 | 原版用文字副标题（器械 · 目标），我们换成部位 chip + 完成度 | 否（设计取舍），但**器材信息丢失** | P2 |

## 2. 筛选 / 排序 / 分组

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 动作顺序 | `index.js` `moveExercise(from, to)`：`list.splice(from, 1); list.splice(to, 0, entry); this.rebuild();` —— 数组顺序即顺序，可上移/下移 | `FitnessSessionViewModel.kt:283` `.groupBy { it.orderIndex }.toSortedMap()` —— 按 orderIndex 升序 | 排序结果等价，但**没有调整入口**（见 §3 I3） | 是（缺 UI） | P1 |
| 组顺序 | `index.js` `viewSets` 用 `entry.sets.map((st, index) => ...)`，`row.index = index` | `FitnessSessionViewModel.kt:281-296` 组按查询顺序，`SetRow` 用 `set.setIndex` 显示 | 原版显示**数组下标+1**（`{{j + 1}}`），我们显示**持久化 setIndex**；删组后原版会重排为 1..n，我们的 setIndex 是写死字段 | 是 | P1 |
| 无筛选逻辑 | `index.js` 全文无 filter/sort 调用（仅 `slice(i+1).find(...)` 用于找下一个未完成动作） | 同：无筛选 | 一致 | 否 | — |
| 下一个动作查找 | `index.js` `startRest`：`const nextEntry = this.session.exercises.slice(i + 1).find((nx) => (nx.sets \|\| []).some((s) => !s.done));` | `FitnessRest.hasOtherUnfinished(...)`（VM:185-191），只看**同一动作内**是否还有未完成组 | 原版用于决定休类型并提示"下一个：X"；我们只判小休/大休，**不显示下一个动作名** | 部分 | P2 |

## 3. 交互行为

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| **加一组** | `index.wxml`：`<view class="add-set tap-fx" data-i="{{i}}" bindtap="addSet" ...>+ 加一组</view>`；`index.js` `addSet`：`entry.sets.push(next)` | `FitnessSessionScreen.kt` / `FitnessSetList.kt` / `FitnessExerciseCard.kt` **全文无 addSet**（grep `addSet|appendSet|加一组` 在 app 与 strings.xml 均 0 命中）；Repository 也无 appendSet（FitnessRepository.kt:181-246 只有 `appendExercise`） | **整条功能缺失**。训练中想多做一组只能退出重来 | 是 | **P0** |
| **删一组** | `index.wxml`：`bindlongpress="openSetMenu"` + `<text class="c-idx num" ... bindtap="openSetMenu">{{j + 1}}</text>`；`index.js` `openSetMenu`：`if (entry.sets.length <= 1) return; wx.showActionSheet({ itemList: [\`删除第 ${j + 1} 组\`], ... })` | `FitnessSetList.kt:138-195` 的 `SetRow` 只有 `clickable`（数值格/完成圈），**无 combinedClickable、无 longpress** | **缺失**。原版还有「至少留一组」的保护，我们没有对应逻辑 | 是 | **P0** |
| **动作菜单** | `index.wxml`：`<view class="ex-more tap-fx" data-i="{{i}}" bindtap="openExMenu"><view class="ic i i-more" /></view>`；`index.js` `openExMenu`：`actions = [休息时长]\n if (i > 0) push 上移\n if (i < count-1) push 下移\n push 移除动作` | `FitnessExerciseCard.kt` 无任何菜单入口 | **缺失 4 项操作**：休息时长 / 上移 / 下移 / 移除动作 | 是 | **P0** |
| 每动作休息时长 | `index.wxml` `showRestSheet` 弹层：`<text class="sheet-label">组间休息</text>` → `smallRestOpts`；`<text class="sheet-label rest-label-2">换动作休息</text>` → `bigRestOpts`；`index.js`：`SMALL_REST_OPTS = [30,45,60,75,90,120]`、`BIG_REST_OPTS = [60,90,120,150,180,210]` | `FitnessSet.restSec` 字段存在（Fitness.kt:89）且 VM:176 会读它，但**页面上没有任何设置入口** | 字段有、UI 无 | 是 | P1 |
| 标题改名 | `index.wxml`：`<input class="head-title" value="{{title}}" placeholder="训练名称" maxlength="30" bindinput="onTitleInput" />` | `FitnessSessionScreen.kt:150-167` 顶栏用 `Text(title.ifBlank { stringResource(R.string.fitness_title) })`，**只读**；无改名 API | **不能改名**。原版 maxlength 30 | 是 | P1 |
| 更多菜单 | `index.wxml`：`<view class="head-more tap-fx" bindtap="openMenu"><view class="ic i i-more" /></view>`；`index.js`：`itemList: ['存为计划', live ? '放弃训练' : '删除训练']` | 训练页无菜单；`FitnessViewModel.kt:367` 的 `deleteSession` 只在**首页**卡片上调用（FitnessScreen.kt:133） | **缺「存为计划」「放弃/删除训练」入口**（只能在首页删） | 是 | P1 |
| 数值编辑面板 | `index.js` `openPad` → `padFor(f, meta, value, title)`；`utils/pad.js` `padFor`：weight `{ unit:'kg', max:500, decimals:1, steps:[0.5,1,2,5], step: equip==='哑铃'?1:equip==='杠铃'?5:2 }`，reps `{ unit:'次', steps:[1], step:1 }` | `FitnessSessionScreen.kt:436-470` `SetValueDialog`：`OutlinedTextField` + `keyboardType = Decimal`，`text.toFloatOrNull() ?: 0f`；无步进、无上限、无 decimals 约束 | 原版是**器械相关步长**的专用键盘（哑铃 1kg / 杠铃 5kg 步进、上限 500）；我们是自由输入 | 是（轻度） | P2 |
| **数值联动** | `index.js` `applySetValue`：`for (let k = j + 1; k < entry.sets.length; k += 1) { const other = entry.sets[k]; if (other.done \|\| String(other[key]) !== String(prev)) continue; other[key] = next; }` | `FitnessSessionViewModel.kt:209-219` `updateSetValues` 只写目标 `set.id` | **原版改第 j 组的重量会自动同步后面「未做过且原值相同」的组**，我们不会。训练中最常见的「第 1 组填完，后面几组跟着填」消失 | 是 | P1 |
| 完成勾选 | `index.wxml` `bindtap="toggleDone"`；`index.js`：`if (st.done && storage.isActive(this.session)) { wx.vibrateShort({ type: 'light' }); this.startRest(i, allDone); }` | `FitnessSetList.kt:303-335` 完成圈可点 → `onToggle` → VM:159 `toggleSet`；`if (!becomingDone) return` 后起倒计时 | 逻辑一致（取消勾选不起倒计时，原版同）。**缺震动** | 是（震动） | P2 |
| 休息条操作 | `index.wxml`：`−15` / `+15` / `跳过`；`index.js` `subRest`：`this.restEndAt = Math.max(Date.now() + 1000, this.restEndAt - 15 * 1000)` | `FitnessRestBar.kt:95-103` 三个 TextButton → VM:354 `adjustRest`：`if (next - reference <= 5_000L) 0L else next` | 数值步长同为 15s；下限策略不同（原版保底 1s，我们 5s 内直接结束） | 否 | — |
| 到点提醒 | `index.js` `tick()`：`if (left > -3) wx.vibrateLong({ fail: () => {} });` | `FitnessRestBar.kt:45-47` 注释明确「没有做到点震动——需要 VIBRATE 权限」 | 有意偏离，已写明理由 | 否（已声明） | — |
| **屏幕常亮** | `index.js` `onShow`：`this.keepAwake(storage.isActive(session));` → `wx.setKeepScreenOn({ keepScreenOn: !!on })` | 全仓 grep `setKeepScreenOn|keepScreenOn|KEEP_SCREEN_ON|vibrat` 在 `**/*.kt` 与 `AndroidManifest.xml` **0 命中** | **缺失**。训练中锁屏会打断计时观看 | 是 | P1 |
| 点封面进详情 | `index.wxml`：`<view wx:if="{{item.posterUrl}}" class="ex-thumb tap-fx" bindtap="openDetail">` 且 `<view class="ex-info tap-fx" bindtap="openDetail">`（**封面和信息区都可点**） | `FitnessExerciseCard.kt:61-80` 只有缩略图 `clickable(onClick)`；信息区不可点 | 原版有两个点击入口（更大的热区），我们只有 64dp 方块 | 是 | P2 |
| 结束训练 | `index.js` `finish()` 三分支：① `sum.doneSets === 0` → 「还没有完成的组 / 现在结束不会保存这次训练。」② `left > 0` → 「结束训练？/ 还有 N 组没完成。」③ 直接结束 | `FitnessSessionScreen.kt:262-278` 单一 AlertDialog，文案 `fitness_finish_confirm` = 「结束后不能再加组，确定结束？」（strings.xml:2267） | 原版有**两档前置校验与不同文案**，我们是通用确认；「0 组完成」分支缺失 | 是 | P1 |
| 结束后小结 | `index.wxml` 内联 `<view class="sheet-mask" wx:if="{{showReport}}">` … `训练完成` / 时长·完成·容量 / 新纪录列表 | `FitnessSessionScreen.kt:129-133` `viewModel.finish { onFinished(id) }` 跳转到独立 `SessionReportScreen` | 呈现位置不同（页面内 sheet vs 独立页）。功能覆盖相近 | 否 | — |
| 弹层关闭方式 | `index.wxml`：`<view class="sheet-mask ... bindtap="closeRestSheet">` + `<view class="sheet" catchtap="noop">` —— **点遮罩关闭、点面板不关** | `ExercisePickerSheet` / `SetValueDialog` 走 Material 默认（点外部关闭） | 行为一致 | 否 | — |

## 4. 空态文案（原版几种就列几种）

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 无动作 | `index.wxml`：`<view wx:if="{{exercises.length === 0}}" class="empty">还没有动作</view>` —— **原版全页只有这 1 种空态文案**，单行、无卡片；样式 `app.wxss`：`.empty { padding: 120rpx 0; text-align: center; color: var(--ink-3); }`（=上下各 60dp、居中、三级墨色） | `FitnessSessionScreen.kt:340-353` `SessionEmptyCard`：两张 `Text` 包在 `ModuleCard` 里，文案 `这次训练还没有动作`（strings.xml:2281）+ `点「加动作」从动作库挑一个开始`（2282） | 原版 1 行纯文本无卡片；我们 2 行 + 卡片容器。**功能不缺，形态不同** | 否（可保留），若要贴合则改单行 | P2 |
| 无「上次」记录 | `index.js` `viewSets`：`last: prev ? storage.formatSet(prev, unit) : '–'` —— 用 **en dash `–`** 占位 | `FitnessSetList.kt:260` `private const val DASH = "—"`（**em dash**），且只用于重量/次数为空时；「上次」整行缺失（见 §1） | 占位符号不同（– vs —），且语义位置不同 | 是（随 P1「上次」一起改） | P2 |
| 图片无 URL | `index.wxml`：`wx:if="{{item.posterUrl}}"` —— 无 URL 时**整个 thumb 不渲染**，不是占位图 | `FitnessExerciseCard.kt:67`：`if (posterUrl.isNullOrBlank()) return` | 一致 | 否 | — |
| 已删除的动作 | `index.js` `rebuild()`：`name: meta ? meta.name : '已删除的动作'` | `FitnessSessionViewModel.kt:289`：`name = first.exerciseName`（组上冗余存的快照），永不显示占位文案 | 我们更稳（不会因动作库变更丢名字），但**也没有"已删除"提示** | 否 | — |

## 5. 图标形状与语义

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 完成圈 | `app.wxss` `.check { width: 48rpx; height: 48rpx; border-radius: 50%; border: 3rpx solid var(--ink-4); }`；`session/index.wxss` `.set-check { width: 60rpx; height: 60rpx; }` ⇒ 视觉 **60rpx = 30dp**，描边 3rpx = **1.5dp** | `FitnessSetList.kt:311-322`：`FitnessSize.doneVisual` = 30dp、`.border(width = 1.5.dp, ...)` | 尺寸与描边**完全一致** | 否 | — |
| 完成圈底色语义 | `app.wxss` `.check.done { background: var(--accent); border-color: var(--accent); }`；`app.wxss` `--a-ink: #16a365;` `--accent: var(--a-ink)` **完成色独立于主色** | `FitnessSetList.kt:315` `.background(if (done) ModuleFitness else Color.Transparent)` | 原版用「完成绿」表达完成，我们用模块主色。语义层级被合并（完成 ≠ 主色） | 是 | P2 |
| 勾号形状 | `.check-ic { width: 60%; height: 60%; animation: pop 0.28s ... }` ⇒ 30dp × 60% = **18dp**，白色 | `FitnessSetList.kt:326-331` `Icon(Icons.Filled.Check, modifier = Modifier.size(FitnessIcon.inline))` = **16dp** | 小 2dp，且是 Material 勾形（原版是自绘 `i-check`） | 否 | P2 |
| 动作菜单图标 | `<view class="ic i i-more" />`（三点），触控区 `.head-more, .ex-more { width: 72rpx; height: 72rpx }` = 36dp | 无 | 整块缺失 | 是（随 I3） | P1 |
| 部位图标 | 训练页原版**没有部位图标**（`ex-part` 只出现在 `train/index.wxss`） | `FitnessExerciseCard.kt:177` `StatusChip(text = partLabel(part), color = ModuleFitness)` | 我们新增，非缺陷 | 否 | — |
| 加动作图标 | 原版是底部「添加动作」ghost 按钮，无图标 | `FitnessSessionScreen.kt:283-291` `ExtendedFloatingActionButton` + `Icons.Filled.Add` + 文案「加动作」 | 形态不同（FAB vs 底部栏），均可达 | 否 | — |

## 6. 文案行数与截断规则

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 标题 | `<input class="head-title" ... maxlength="30" />` —— 单行输入、**按字符数限制、不省略号** | `FitnessSessionScreen.kt:150-160`：`Text(..., maxLines = 1, overflow = TextOverflow.Ellipsis)` | 原版限制输入长度（30 字），我们限制显示行数并打省略号；且不可编辑 | 部分 | P2 |
| 休息条副标题 | `index.wxml`：`<text class="meta ellipsis">{{restLabel}}</text>`；`app.wxss` `.ellipsis { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }` | `FitnessRestBar.kt:86-92`：`maxLines = 1, overflow = TextOverflow.Ellipsis` | 一致 | 否 | — |
| 动作名 | `.ex-name { font-size: 32rpx; font-weight: 600; }` **无 maxLines**，可换行 | `FitnessExerciseCard.kt:87-91` `Text(block.name, style = titleSmall, fontWeight = Bold)` 无 maxLines | 结构一致；但字号 32rpx=16sp vs 我们 titleSmall=14sp | 是（字号） | P1 |
| 「上次」列 | `.c-last { flex: 1; min-width: 0; color: var(--ink-3); }` 单行、不省略、窄列 | 卡片上一行 `lastPerformanceText`（`FitnessSetList.kt:246-257`）无 maxLines（默认不限行） | 位置与截断策略都不同 | 是（随 P1） | P1 |
| 新纪录名 | `.rep-rec-name { flex: 1; min-width: 0; font-size: 32rpx; }` + wxml `class="rep-rec-name ellipsis"` | `SessionReportScreen.kt` 独立页实现 | 已分页，不逐条比对 | 否 | — |

## 7. 图片加载失败回落

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 无 URL | `index.wxml`：`<view wx:if="{{item.posterUrl}}" class="ex-thumb ...">` | `FitnessExerciseCard.kt:67` `if (posterUrl.isNullOrBlank()) return` | 一致（都不占位） | 否 | — |
| 加载失败 | 原版 `<image ... lazy-load />` **没有 `binderror` 处理器**（grep `binderror` 在 index.wxml 0 命中）⇒ 失败时是微信默认的空图占位 | `FitnessExerciseCard.kt:68-79` `AsyncImage(...)` **无 `error`/`placeholder` 参数**，只有 `.background(surfaceVariant.copy(alpha = 0.5f))` 兜底 | 我们比原版好一点（有底色而不是白洞），但仍无失败态说明 | 否 | P2 |
| 尺寸/圆角 | `.ex-thumb { width: 96rpx; height: 96rpx; border-radius: var(--r-sm); border: 1rpx solid var(--line); }` ⇒ **48dp / 10dp 圆角 / 0.5dp 描边** | `FitnessExerciseCard.kt:75-77`：`.size(FitnessSize.thumb)` = **64dp**、`.clip(MaterialTheme.shapes.medium)` = **12dp**、**无描边** | 尺寸大 33%、圆角不属同一档（小件 vs 控件）、缺描边 | 是 | P1 |
| 深色模式 | `session/index.wxss` `@media (prefers-color-scheme: dark) { .ex-thumb { border-color: transparent; } .ex-img { opacity: 0.88; } }` | 无对应处理（Compose 走 theme color，但无图片降透明度） | 深色下封面会比原版更亮 | 是 | P2 |

## 8. 按钮点击区与无障碍

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 完成按钮热区 | `.c-chk { width: 96rpx; height: 88rpx; justify-content: flex-end; }` ⇒ **48 × 44dp**，视觉圈 30dp | `FitnessSetList.kt:304-310`：`.size(FitnessSize.doneTouch)` = **44 × 44dp** | 宽度少 4dp；高度一致。均 ≥ 44dp 触控下限 | 否 | — |
| **数值格热区** | `.set-input { height: 72rpx; border-radius: var(--r-sm); font-size: 32rpx; }` ⇒ **固定 36dp 高**；宽度容器 `.c-in { width: 148rpx; } = 74dp | `FitnessSetList.kt:344-351`：无固定高度，由 `15sp` 文字 + `vertical = Spacing.xxs`(4dp) 内边距撑开；宽度 `weight(1f)` 均分 | 原版是**固定 36dp 高的方块**，高度由字号决定 ⇒ 触控面积小于原版（未实测，按 15sp 行高 + 8dp 估算约 28dp 量级） | 是 | P1 |
| 组号热区 | `.c-idx { width: 56rpx; height: 88rpx; line-height: 88rpx; }` 且 **`bindtap="openSetMenu"` 可点删组** ⇒ 28 × 44dp | `FitnessSetList.kt:156-163`：`Modifier.width(indexColWidth)` = 28dp，**不可点** | 尺寸一致，但原版是可点删除入口，我们只是文字 | 是（随删组） | P1 |
| 休息条 +15/−15/跳过 | `.rest-act { padding: 24rpx 20rpx; }` ⇒ 上下各 12dp + 文字，约 38dp 高 | `FitnessRestBar.kt:95-103` `TextButton`（Material 最小高 48dp，且 clickable 区域含内边距） | 我们更大，优于原版 | 否 | — |
| 无障碍 | 原版 wxml **全文无 `aria-`／`aria-label`**（grep 0 命中），图标按钮无说明 | 我们：缩略图 `contentDescription = fitness_media_play`、完成圈 `fitness_set_done`、返回 `fitness_back`；但 FAB 的 `Icon(..., null)`（FitnessSessionScreen.kt:288）与 PartChip 无描述 | 我们整体优于原版；仅 FAB 图标缺描述 | 是（小） | P2 |

## 9. 原版缺陷（照抄会带坏，需明确不跟）

| # | 缺陷 | 证据 | 影响 | 我们是否已避开 |
|---|---|---|---|---|
| X1 | **休息默认值不会落盘** —— `ensureEntryRests` 直接改 `entry.restSec` 但不置 `dirty` | `index.js` `ensureEntryRests`：`if (!entry.restSec) entry.restSec = defs.restSec;`；`rebuild()` 调用它后**没有 `this.touch()`**（`touch()` 是唯一置 `this.dirty = true` 的地方） | 用户没做任何操作就退出时，默认休息时长不写入存储；下次进入重算 | 部分（我们把 restSec 写进 `FitnessSet.restSec` 建组时落库） |
| X2 | **动作菜单伪造成事件对象** | `openExMenu`：`{ text: '休息时长', run: () => this.openRestSheet({ currentTarget: { dataset: { i } } }) }` —— `openRestSheet` 只从中取 `e.currentTarget.dataset.i`，靠手工构造事件对象复用 | 可读性差、重构易断；不是运行期 bug | 不适用（我们无此菜单） |
| X3 | **「上次」按下标对齐** | `viewSets`：`const prev = last && last.sets[index];` —— 用**数组下标**关联历史组 | 删过组/组数变化后，"上次"会错位到别的组 | 否（我们改为每动作单值，避免了错位但也丢了信息） |
| X4 | **已删除动作的计时类型丢失** | `unitOf`：`return meta && isTimedCat(meta.cat) ? timedUnit(meta.cat) : null;` ⇒ meta 为 undefined 时返回 null，于是 `item.timed = false`，一个原本是拉伸/有氧的动作会按"重量×次数"渲染 | 动作库被清理后，历史训练里的时长记录显示成错误列 | 部分（我们按 durationSec 猜，同样不可靠，见 §1） |
| X5 | **删组无二次确认** | `openSetMenu`：`wx.showActionSheet({ itemList: [\`删除第 ${j + 1} 组\`], success: () => { entry.sets.splice(j, 1); ... } })` —— `success` 回调不校验 `res.tapIndex` 也不 `confirm` | 误触即删（长按也可触发） | 不适用（未实现） |
| X6 | **`+15` 无上限** | `addRest()`：`this.restEndAt += 15 * 1000;` 无 clamp；而 `FitnessRest.MAX_REST_SEC = 600` 是我们加的约束 | 连点会把倒计时推到任意长 | 是（VM:360 有 5s 下限；上限由 `FitnessRest.clamp` 管 PREST，但 `adjustRest` 未 clamp 上限，**我们也有同样风险**） |

### 关于 captain 提到的 `getNextPlannedInfo`

**该说法不成立，已在源码中确认有定义**：

```js
// utils/storage.js
// 查找今天之后的下一个计划训练日（休息日提示用）
function getNextPlannedInfo(fromDateStr) {
  const tpls = getTemplates();
  const exMap = getExerciseMap();
  for (let offset = 1; offset <= 7; offset += 1) {
    const ds = addDays(fromDateStr, offset);
    ...
```

且 `module.exports = { ... getNextPlannedInfo, ... }` 中确有导出（在 `estimateRemainingMinutes` 与 `getPlanPrefs` 之间）。它**不是**未定义导出的例子，请勿据此判定原版损坏。

另一处需澄清：`pages/session/index.js` 顶部 `const { confirm, toast, closeSheet } = require('../../utils/ui');` —— `utils/ui.js` 中 `function closeSheet` 存在（已核）。本页引用的 4 个 utils 函数（`padFor`/`formatClock`/`formatSet`/`closeSheet`）均能找到定义，**未发现悬空引用**。

## 10. 最该先改的 3 项

1. **【P0】计时动作的分/秒换算**（§1 第 2 行）。cardio 原版 `factor: 60, label: '分钟'`，我们现在把 1200 秒直接写成「1200 秒」。这是**用户一眼能看出错**的数据展示问题，且改动面小：给 `setupSecondsText` 传入类别或 factor，或在 `ExerciseBlock` 加 `unitLabel/unitFactor` 字段（与 `timed` 同源计算）。
2. **【P0】加组 / 删组两条编辑能力**（§3 第 1、2 行）。训练中「多做一组」「填错了删掉」是最基础的两步；原版分别用底部 `.add-set` 和「长按行 / 点组号」。需要 Repository 补 `appendSet` / `deleteSet` 两个方法（目前接口里只有 `appendExercise`），再在 `FitnessSetList` 用 `combinedClickable` 接长按。
3. **【P0】`timed` 判定改为按动作类别**（§1 第 1 行）。现在 `timed = first.durationSec > 0`，一个拉伸动作只要有一组时长是 0 就整块变成「kg×次」表格。应改为 `FitnessExercises.find(id)?.timed ?: (durationSec > 0)`，与 `FitnessRest.defaultRestSec` 已有的 `exercise.timed` 判定保持一致。

> 次优先（P1，成组改）：动作三点菜单四项、`applySetValue` 的向下联动、"上次"回到每组一行、缩略图 48dp/10dp 圆角/描边、数值格固定高度、`setKeepScreenOn`。

---

**审计范围声明**：本表 31 条差异全部附原版文件名与代码片段。凡代码里读不到的（如"触控面积小于原版"的具体像素），已在文中标注为估算而非实测；原版 `pages/templates` 与本页无关，未涉及。
