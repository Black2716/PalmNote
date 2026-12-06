# 动作详情页对照审计：ExerciseDetail ↔ pages/exercise-detail/index

审计对象：原版微信小程序 `pages/exercise-detail/index.{js,wxml,wxss}` ↔ 当前 Android 实现 `app/src/main/java/com/palmnote/ui/fitness/ExerciseDetailScreen.kt`。

## 0. 方法与边界

**完整通读的原版文件（全文，非抽样）**，均取自 `https://raw.githubusercontent.com/vastxie/OpenFitLog/main/`：

- `pages/exercise-detail/index.js` — 326 行
- `pages/exercise-detail/index.wxml` — 116 行
- `pages/exercise-detail/index.wxss` — 204 行

**为定位依据而额外通读的原版文件**：`utils/config.js`（getMediaUrls / CATEGORY_LABELS / BODY_PARTS / getThemeStyle）、`utils/storage.js`（2046 行，逐函数定位）、`utils/ui.js`（confirm / toast）、`app.json`、`app.wxss`（714 行，.btn/.dock/.i-heart/.page 等）。

**对照的当前实现文件**：`ExerciseDetailScreen.kt`（276 行）、`ExerciseDetailViewModel.kt`（59 行）、`ExerciseHistoryCard.kt`（148 行）、`components/FitnessSparkline.kt`（114 行）；数据层 `FitnessMediaRepositoryImpl.kt`、`FitnessRepositoryImpl.kt`、`FitnessSessionDao.kt`、`domain/model/Fitness.kt`；资源 `res/values/strings.xml`；组件 `ui/components/TopAppBars.kt`、`CommonComponents.kt`；token `ui/theme/FitnessTokens.kt`、`Spacing.kt`、`Shape.kt`。

**本次只做审计，未改动任何代码。** 行号为拉取/读取时的文件行号，可复现。

## 1. 结论摘要

- 差异条目 **54 条**，其中判定「需改」**37 条**（P1 级 14 条、P2 级 19 条、P3 级 4 条），「不需改／无实际影响」17 条。
- 三处不是样式差异而是**整块功能缺失**：底部主操作按钮（三态）、男女演示切换、最近记录列表。三者都在原版 wxml 里有独立节点，当前实现里根本没有对应 Composable。
- 当前实现的「记录」区块是**另一种信息结构**（曲线 + 最重/最近/变化三指标 + 日期区间），原版是（best 大字 + 累计组数 + 最近 8 条逐条）。二者不能靠调间距对齐，需要重新取舍。
- 原版确实存在缺陷，但**任务交代的那个已知实例不成立**：`storage.js` 的 `getNextPlannedInfo` 有完整定义（见 §3.1）。另有两处真实问题（§3.3、§3.4）值得记录，不建议照抄。

## 2. 差异总表

图例：需改 = 是／否；优先级 P1（用户可感知的功能或文案错误）> P2（结构/文案/尺寸不一致）> P3（细节或平台差异）。

### 2.1 数据字段与来源（A，10 条）

| 项 | 原版依据（文件名 + 片段） | 当前实现 | 差异 | 需改 | 优先级 |
| --- | --- | --- | --- | --- | --- |
| A1 动作查找与「动作不存在」处理 | index.js:34-41 `onLoad(options) { const ex = storage.getExerciseById(options.id); if (!ex) { toast('动作已删除'); wx.navigateBack(); return; }` | `val exercise = remember(exerciseId) { viewModel.exercise(exerciseId) }`（Screen.kt:88）；`FitnessExercises.find(id)` 来自内置常量表（ViewModel.kt:34）；为 null 时页面照常渲染，顶栏回落成 `R.string.fitness_title`＝「健身」（Screen.kt:99），正文整段为空 | 原版「取不到就提示并退出」；当前「取不到就留一个空页面」 | 是 | P1 |
| A2 标题位置与形态 | index.wxml:60-64 `<view class="title-row"><text class="title">{{ex.name}}</text><view class="title-fav" bindtap="toggleFav">`；index.wxss:73-77 `.title { flex: 1; font-size: 40rpx; font-weight: 600; line-height: 1.3; }`；导航栏标题来自 app.json 全局 `"navigationBarTitleText": "OpenFitLog"`，页面无独立 index.json，js 里无 `setNavigationBarTitle` | 标题放在 Scaffold 顶栏：`SecondaryTopAppBar(title = { Text(exercise?.name ?: ..., maxLines = 1, overflow = TextOverflow.Ellipsis) })`（Screen.kt:96-105） | 原版标题是内容区 40rpx（=20dp）大字，与收藏按钮同一行；当前被收进顶栏，正文没有标题行，收藏按钮也就失去容器 | 是 | P2 |
| A3 英文名位置 | index.wxml:66 `<text wx:if="{{ex.en}}" class="en">{{ex.en}}</text>`（紧随 title-row，在 facts 之前）；index.wxss:90-94 `.en { display: block; font-size: 24rpx; color: var(--ink-3); }` | `ExerciseMetaCard` 内先 `Text(exercise.equipment + " · " + exercise.target)`，再 `if (exercise.nameEn.isNotBlank()) Text(exercise.nameEn)`（Screen.kt:239-252） | 顺序相反（原版 en 在 facts 上、当前在下），字号档位也不同（原版 12dp/ink-3，当前 labelSmall + outline） | 是 | P2 |
| A4 事实行 facts 的三段构成 | index.js:54 `facts: [CATEGORY_LABELS[ex.cat], ex.equip, ex.target].filter(Boolean).join(' · '),`；config.js: `const CATEGORY_LABELS = BODY_PARTS.reduce(...)` | `exercise.equipment + " · " + exercise.target`（Screen.kt:240） | 原版三段（部位中文名 · 器械 · 目标肌群）并过滤空值；当前只有两段且不做空值过滤，器械或目标为空时会留下裸分隔符 | 是 | P1 |
| A5 历史数据结构 | storage.js:1082-1088 `return { timed: !!unit, best, totalDoneSets, recent, trend: points.slice(0, 12).reverse() };`；storage.js:1075-1077 `if (recent.length < 8) { recent.push({ key: ..., date: ds, summary: formatSetsSummary(done, unit) }); }` | `FitnessExerciseHistory(exerciseId, points, bestWeightKg, latestWeightKg, weightGainKg)`（FitnessRepository.kt:66-75；实现 FitnessRepositoryImpl.kt:451-477） | 缺 `recent`（最近 8 条逐条日期+摘要）、缺 `totalDoneSets`、缺 `best.reps` 与 `best.date`；多出原版没有的 `latestWeightKg` / `weightGainKg` | 是 | P1 |
| A6 计时动作的历史展示 | storage.js:1051 `const unit = meta && isTimedCat(meta.cat) ? timedUnit(meta.cat) : null;`；storage.js:1066 `if (!unit) { ...points.push... }`；storage.js:1075 `if (recent.length < 8) { recent.push({... summary: formatSetsSummary(done, unit) }); }` | `if (weights.all { it <= 0f }) { Text(fitness_history_timed_only); return }`（ExerciseHistoryCard.kt:91-99） | 原版计时动作只是不画曲线、不显示 best，**仍然显示**累计组数与最近 8 条（用秒/分钟记）；当前直接整段替换成一句「计时类动作按秒记，不画重量曲线」，历史全丢 | 是 | P2 |
| A7 主题色来源 | index.js:123-127 `this.palette = getPalette(prof.theme); ... themeStyle: getThemeStyle(prof.theme)`；config.js `getThemeStyle` 返回 `--primary:var(--p-KEY);...` | 固定品牌色 `ModuleFitness`（Screen.kt:101、259；ExerciseHistoryCard.kt:104、111） | 原版跟随用户全局主题（墨黑/翡翠/海蓝/藤紫/暖橙/蔷薇/豆沙），当前一律品牌色 | 否（模块级统一配色是有意分叉） | — |
| A8 收藏状态 | index.js:60 `isFav: storage.getFavorites().includes(ex.id),`；index.js:265-267 `toggleFav() { const favs = storage.toggleFavorite(this.data.ex.id); this.setData({ isFav: favs.includes(this.data.ex.id) }); }`；storage.js:283-290 立刻持久化并返回全量 | 详情页没有任何收藏入口；`fitness_favorite_toggle` 字符串只在动作库网格里用（ExerciseLibraryScreen.kt:360-371） | 原版详情页可收藏/取消收藏；当前只能回列表页收藏 | 是 | P1 |
| A9 分享 | index.js:77-82 `onShareAppMessage() { ... path: ex && !ex.isCustom ? '/pages/exercise-detail/index?id=' + ex.id : '/pages/exercises/index' }` | 无 | 小程序分享机制，Android 无等价；且原版对自定义动作会分享到列表页 | 否 | P3 |
| A10 部位中文名文案 | config.js `BODY_PARTS`：`{ key: 'chest', name: '胸部' }, { key: 'shoulders', name: '肩膀' }, { key: 'back', name: '背部' }, { key: 'biceps', name: '二头' }, ... { key: 'forearms', name: '小臂' }, { key: 'legs', name: '腿部' }, { key: 'glutes', name: '臀部' }, { key: 'core', name: '核心' }, { key: 'cardio', name: '有氧' }` | `fitness_part_chest`=「胸」、`fitness_part_back`=「背」、`fitness_part_shoulders`=「肩」、`fitness_part_legs`=「腿」、`fitness_part_glutes`=「臀」、`fitness_part_forearms`=「前臂」、`fitness_part_cardio`=「心肺」（strings.xml:2287-2295、2346） | 同一部位两套叫法：原版「胸部/肩膀/背部/腿部/臀部/小臂/有氧」，当前「胸/肩/背/腿/臀/前臂/心肺」 | 是 | P2 |

### 2.2 筛选／排序／分组逻辑（B，6 条）

| 项 | 原版依据（文件名 + 片段） | 当前实现 | 差异 | 需改 | 优先级 |
| --- | --- | --- | --- | --- | --- |
| B1 历史条数与曲线点数量上限 | storage.js:1053 `const dates = Object.keys(all).sort().reverse();`；storage.js:1075 `if (recent.length < 8)`；storage.js:1087 `trend: points.slice(0, 12).reverse()` | SQL 全量升序：`ORDER BY s.dateEpochDay ASC, s.startedAt ASC`（FitnessSessionDao.kt:237），无 LIMIT；`points` 全量进曲线（ExerciseHistoryCard.kt:55、91） | 原版「最近 8 条列表 + 最近 12 点曲线」；当前两个上限都没有，练一年后曲线点可上百 | 是 | P2 |
| B2 列表排序方向 | storage.js:1053 日期倒序；storage.js:1059-1060 `(all[ds].sessions \|\| []).slice().reverse()` → recent 新→旧；storage.js:1087 `points.slice(0, 12).reverse()` → trend 旧→新 | `points` 升序（DAO:237），卡片用 `points.first()/last()` 当区间端点（ExerciseHistoryCard.kt:129） | 曲线方向一致（升序）；原版那种「新→旧的逐条列表」在当前实现中不存在 | 是（随 A5/B1 一起） | P2 |
| B3 最重一组（best）的取值口径 | storage.js:1038-1047 `topSet(sets)`：`if (!st.done \|\| num(st.reps) <= 0 \|\| num(st.weight) <= 0) return;` 且同重量时 `num(st.reps) > num(best.reps)` 才替换 | `COALESCE(MAX(CASE WHEN fs.done = 1 AND fs.durationSec = 0 THEN fs.weightKg ELSE 0 END), 0) AS bestWeightKg`（FitnessSessionDao.kt:226） | 原版要求 reps>0 且同重量取次数更多的一组；当前只取 MAX(weight)，既不过滤 reps=0 的组，也不带次数 | 是 | P2 |
| B4 区块先后顺序 | index.wxml:69-86（要点 → 注意）→ index.wxml:89-101（记录） | `ExerciseMetaCard` → `ExerciseHistoryCard` → 要点 → 注意事项（Screen.kt:130-139） | 原版「记录」在最后，要点/注意紧贴标题下方；当前记录被提到要点之前 | 是 | P2 |
| B5 要点行的序号形态 | index.wxml:72-74 要点：`<text class="guide-idx num">{{index + 1}}</text>`（数字）；index.wxml:82-84 注意：`<text class="guide-idx">·</text>`（圆点） | `TextBlock` 对两类都用同一前缀 `"· " + line`（Screen.kt:267-273） | 原版要点有序号（1/2/3…）与注意（·）在视觉上可区分；当前两者一律圆点，丢掉「第几条要点」 | 是 | P2 |
| B6 空列表整块不渲染 | index.wxml:69 `<block wx:if="{{cueList.length > 0}}">`；index.wxml:79 `<block wx:if="{{noteList.length > 0}}">` | `if (ex.cues.isNotEmpty())` / `if (ex.notes.isNotEmpty())`（Screen.kt:133、136） | 一致 | 否 | P3 |

### 2.3 交互行为（C，9 条）

| 项 | 原版依据（文件名 + 片段） | 当前实现 | 差异 | 需改 | 优先级 |
| --- | --- | --- | --- | --- | --- |
| C1 底部主操作三态按钮 | index.wxml:106-113 `wx:if="{{actionMode !== 'none'}}"><view class="dock-space"></view><view class="dock">` 内 `wx:if start` → 「开始训练」`bindtap="startQuick"`、`wx:elif append` → 「加入当前训练」`bindtap="addToActive"`、`wx:elif resume` → 「回到当前训练」`bindtap="goActiveSession"` | 详情页无任何按钮；`ExerciseDetailScreen` 全文只有 `IconButton(onClick = onBack)`（Screen.kt:107），grep `onClick\|clickable\|Button` 仅命中该处与 PlayerView 的 next/previous 开关 | 整块功能缺失：原版进详情页的**主要目的**就是开练/加入/回训练 | 是 | P1 |
| C2 男女演示切换 | index.wxml:55-57 `<view wx:if="{{hasBothModels}}" class="model"><text class="model-opt {{gender === 'male' ? 'on' : ''}}" data-g="male" bindtap="switchGender">男</text> ... 女</text></view>`；index.js:215-225 `switchGender` 懒挂载另一性别（`patch['mounted.male'] = true`） | 固定取男版：`val poster = remember(exerciseId) { viewModel.posterUrl(exerciseId) }` → `media.posterUrl(id)` 走默认参数 `gender: String = "male"`（FitnessMediaRepository.kt:59、ViewModel.kt:36-38） | 整块功能缺失：原版可临时切看女版解剖演示且不改写个人资料性别 | 是 | P1 |
| C3 收藏点击 + 动画 | index.wxml:62 `<view class="title-fav" bindtap="toggleFav">`；index.wxss:201-203 `.title-fav .i-heart-fill { animation: pop 0.3s var(--ease-pop) both; }`；app.wxss `@keyframes pop { from { opacity: 0; transform: scale(0.4); } ... }` | 无（见 A8） | 缺收藏交互，也缺选中时 0.3s 由 0.4 倍放大的 pop 动效 | 是 | P1 |
| C4 自定义动作删除 | index.wxml:104 `<view wx:if="{{ex.isCustom}}" class="foot-link tap-fx" bindtap="removeCustom" ...>删除动作</view>`；index.js:315-323 `confirm({ title: '删除动作？', content: '之前的训练记录会保留，不再显示原动作名。', confirmText: '删除' })` 后 `storage.deleteCustomExercise` + `navigateBack` | 模块不支持自定义动作：`// 自定义动作：本模块不做用户创建（产品决定），此分类给出明确空态而非假装为空`（ExerciseLibraryScreen.kt:161），`fitness_library_empty_custom`＝「还不支持自定义动作」 | 有意分叉，需要产品确认；若确认不做，此条长期保持「否」 | 否（待产品确认） | — |
| C5 长按／滑动／手势 | index.wxml 全文交互事件只有 `bindtap`（toggleFav / switchGender / removeCustom / startQuick / addToActive / goActiveSession）、`bindloadeddata` / `bindplay` / `bindtimeupdate` / `binderror`；另 index.wxml:19 `enable-progress-gesture="{{false}}"` **显式禁用**视频进度手势。全文无 `bindlongpress` / `bindlongtap` / `swiper` / `movable` | 无长按/滑动（grep `combinedClickable\|onLongClick\|pointerInput\|detectTapGestures\|draggable\|swipe` 在 Screen.kt 零命中） | 一致（两边都没有长按与滑动） | 否 | P3 |
| C6 弹层 | index.js 全页只有 `confirm()`（wx.showModal 系统弹窗，utils/ui.js `wx.showModal`），三文件均无 `sheet` / `mask` / `popup` 类名 | 无 | 一致：原版详情页没有任何自定义底部面板 | 否 | P3 |
| C7 Toast 文案 | index.js:37 `toast('动作已删除');`；index.js:289 `toast('已加入当前训练');`；utils/ui.js `function toast(title, duration = 1800) { wx.showToast({ title, icon: 'none', duration }); }` | 无 toast（grep `Snackbar\|Toast` 在 ui/fitness 零命中） | 两处提示都没有 | 是 | P2 |
| C8 跳转训练页 | index.js:271-281 `startQuick()` → `wx.redirectTo({ url: '/pages/session/index?date=' + dateStr + '&id=' + session.id })`，带 `this.navigating` 防重入与 `fail` 解锁；index.js:299-313 `goActiveSession()` 同构 | 无 | 与 C1 同源：缺按钮也就缺跳转 | 是 | P1 |
| C9 按压反馈 | index.wxml:104、109-111 `hover-class="pressed" hover-stay-time="80"`；app.wxss `.row.tap, .btn, .tap-fx { transition: opacity 0.2s ease, ... }` 与 `.pressed { opacity: 0.5 !important; transition-duration: 0s !important; }` | 无按钮，故无按压态 | 新增按钮时需一并补上「按下立即变淡、松开 0.2s 恢复」 | 是 | P3 |

### 2.4 空态文案（D，4 条；原版共 2 种本页空态 + 1 个不渲染规则）

| 项 | 原版依据（文件名 + 片段） | 当前实现 | 差异 | 需改 | 优先级 |
| --- | --- | --- | --- | --- | --- |
| D1 无训练记录 | index.wxml:90 `<view wx:if="{{history.recent.length === 0}}" class="none">还没有记录</view>`；index.wxss:143-145 `.none { color: var(--ink-3); }` | `fitness_history_empty`＝「还没练过这个动作」（strings.xml:2369；ExerciseHistoryCard.kt:81-88） | 文案不同（「还没有记录」vs「还没练过这个动作」），且原版判定条件是 `recent.length === 0`（最近 8 条为空），当前判定是 `points.isEmpty()` | 是 | P1 |
| D2 动作已被删除 | index.js:36-39 `if (!ex) { toast('动作已删除'); wx.navigateBack(); return; }` | 无（见 A1） | 缺这条提示 | 是 | P1 |
| D3 计时动作的空态 | 原版无此文案：storage.js:1066 `if (!unit) {` 只跳过曲线点，wxml 里 `wx:if="{{history.best}}"`（index.wxml:92）与 `wx:if="{{history.trend.length >= 2}}"`（index.wxml:96）自然不渲染 | `fitness_history_timed_only`＝「计时类动作按秒记，不画重量曲线」（strings.xml:2370；ExerciseHistoryCard.kt:93-99） | 当前新增了原版没有的一句解释性文案，并且用它**替代**了原版仍会显示的累计组数与最近 8 条 | 是 | P2 |
| D4 要点／注意为空 / 加载中 | index.wxml:69、79 两处 `wx:if` 直接不渲染整块；全页无 skeleton、无「加载中」文案；原版也没有「正在加载」态（storage 同步返回） | 同样不渲染（Screen.kt:133、136）；无骨架屏 | 一致；另 `ExerciseDetailViewModel.history` 初值是 `null`（ViewModel.kt:54），而 `ExerciseHistoryCard(null)` 会直接走「还没练过这个动作」——异步第一帧与真空态**不可区分**（原版不存在这个问题，因为数据同步可得） | 否（记录风险） | P3 |

### 2.5 图标形状与语义（E，5 条）

| 项 | 原版依据（文件名 + 片段） | 当前实现 | 差异 | 需改 | 优先级 |
| --- | --- | --- | --- | --- | --- |
| E1 收藏图标形状 | app.wxss `.i-heart { background-color: var(--ink-3); ... }` + base64 SVG：`fill="none" stroke="#a3a3a3" stroke-width="1.6"`，路径 `M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.6-7 10-7 10z`（空心心形，描边 1.6）；`.i-heart-fill` 同路径但 `fill="#111111" stroke-width="1.8"`（实心心形） | 详情页无；动作库用 Material `Icons.Filled.Favorite` / `Icons.Outlined.FavoriteBorder`（ExerciseLibraryScreen.kt:361），尺寸 `FitnessIcon.action`＝20dp | 语义对（心形，非星形）；形状来源不同（自绘描边 SVG vs Material 实心/描边字形），详情页缺失 | 是 | P1 |
| E2 收藏图标的显示尺寸 | app.wxss `.ic { width: 40rpx; height: 40rpx; flex-shrink: 0; }`＝20dp；`.i` 用 `mask-size: contain` | 库页 20dp（`FitnessIcon.action`，FitnessTokens.kt:43）；详情页无 | 尺寸一致（40rpx=20dp），仅缺详情页那一个 | 是（随 C3） | P2 |
| E3 部位徽标（当前独有） | 原版详情页**没有**部位图标或徽标：部位只以文字出现在 `facts`（index.js:54 `CATEGORY_LABELS[ex.cat]`）里；`getPartIcon` 只被统计页/库页使用（config.js `getPartIcon` 注释「统计页的部位分布用」） | `PartBadge(exercise)` → `StatusChip(text = partLabel(exercise.part), color = ModuleFitness)`（Screen.kt:236-237、257-260） | 当前新增了一个原版没有的胶囊徽标 | 否（保留，但需与 A4 的 facts 段共存，避免部位讲两遍） | — |
| E4 返回图标 | 原版无自定义返回：app.json `"window"` 只有 `navigationBarBackgroundColor` / `navigationBarTitleText` / `navigationBarTextStyle`，无 `navigationStyle: custom`，返回由系统导航栏提供 | `IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.fitness_back)) }`（Screen.kt:106-110） | 平台差异（Android 用 TopAppBar 返回），保留合理 | 否 | P3 |
| E5 男女切换是文字不是图标 | index.wxml:56-57 用 `<text>`「男」「女」；index.wxss:108-118 `.model-opt { padding: 16rpx 0 16rpx 32rpx; font-size: 24rpx; color: var(--ink-3); }` / `.model-opt.on { color: var(--ink); font-weight: 600; }` | 无 | 需要新增时按文字方案做，不要引入图标按钮 | 是（随 C2） | P2 |

### 2.6 文案行数与截断规则（F，5 条）

| 项 | 原版依据（文件名 + 片段） | 当前实现 | 差异 | 需改 | 优先级 |
| --- | --- | --- | --- | --- | --- |
| F1 标题是否截断 | index.wxml:61 `<text class="title">{{ex.name}}</text>`（无 `max-lines`、无 `overflow`）；index.wxss:73-77 `.title { flex: 1; font-size: 40rpx; font-weight: 600; line-height: 1.3; }` | `maxLines = 1, overflow = TextOverflow.Ellipsis`（Screen.kt:102-103） | 原版允许长标题换行（line-height 1.3 已为多行预留）；当前强制单行省略 | 是 | P2 |
| F2 英文名截断 | index.wxss:90-94 `.en { display: block; font-size: 24rpx; color: var(--ink-3); }`（无截断规则） | `Text(exercise.nameEn, style = labelSmall, ...)` 无 `maxLines`（Screen.kt:247-251） | 两边都默认换行，一致 | 否 | P3 |
| F3 要点／注意行距 | index.wxss:120-141 `.guide-list { gap: 16rpx; }` / `.guide-row { display: flex; align-items: flex-start; }` / `.guide-idx { width: 40rpx; flex-shrink: 0; line-height: 1.7; }` / `.guide-txt { flex: 1; line-height: 1.7; }`（无截断） | `Text("· " + line, style = bodySmall, modifier = Modifier.padding(bottom = Spacing.xxs))`（Screen.kt:267-273），无 `maxLines` | 行距实现方式不同（原版 line-height 1.7 + 16rpx 间距；当前 bodySmall 默认行高 + 4dp 下间距），均不截断 | 否 | P3 |
| F4 历史行两端对齐 | index.wxss:171-187 `.hist-row { display: flex; justify-content: space-between; padding: 20rpx 0; border-bottom: 1rpx solid var(--line); }` / `.hist-date { flex-shrink: 0; color: var(--ink-2); }` / `.hist-sets { margin-left: 32rpx; text-align: right; }` | 无逐条历史行（见 A5）；指标行用 `Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md))`（ExerciseHistoryCard.kt:107） | 缺「日期左、摘要右」的两端对齐行，以及每行 1rpx 分隔线 | 是 | P2 |
| F5 累计组数行 | index.js:108 `const parts = [`累计 ${history.totalDoneSets} 组`];`；index.js:127 `historySum: parts.join(' · '),`；index.wxml:97 `<text class="hist-sum meta num">{{historySum}}</text>`；index.wxss:166-169 `.hist-sum { display: block; padding-bottom: 8rpx; }` | 无对应元素（只在标题旁给 `fitness_history_count`＝「%1$d 次记录」，ExerciseHistoryCard.kt:64-70） | 原版显示「累计 N 组」（组数口径）；当前显示「N 次记录」（次数口径），且没有 totalDoneSets 字段 | 是 | P2 |

### 2.7 图片／视频加载失败回落（G，4 条）

| 项 | 原版依据（文件名 + 片段） | 当前实现 | 差异 | 需改 | 优先级 |
| --- | --- | --- | --- | --- | --- |
| G1 媒体出错 → 移除整个舞台 | index.wxml:2 `<view class="stage" wx:if="{{hasVideo}}">`；index.js:259-262 `onMediaErr() { if (this.data.hasVideo \|\| this.data.hasBothModels) { this.setData({ hasVideo: false, hasBothModels: false }); } }`；两个 `<video>` 都挂 `binderror="onMediaErr"`（index.wxml:21、46） | 无错误监听：`ExoPlayer` + `Player.Listener` 只重写 `onRenderedFirstFrame`（Screen.kt:186-191），没有 `onPlayerError`；出错后 `AndroidView` 仍在，`alpha` 保持 0 或残留 | 原版「一次失败即整块消失、回落到纯文字页」；当前**没有**错误回落路径 | 是 | P1 |
| G2 封面图失败时的底色 | index.wxss:2-9 `.stage { ... background: #ffffff; overflow: hidden; border-bottom: 1rpx solid var(--line); }`；index.wxss:48-62 `.stage-cover { ... background: #ffffff; opacity: 1; }`（加载前与失败时都是白底 + 海报层） | `Box(... .background(MaterialTheme.colorScheme.surfaceVariant))`（Screen.kt:157-163）+ `AsyncImage` 无 `error`/`placeholder` 参数（Screen.kt:222-231） | 原版失败=白底；当前失败=surfaceVariant 灰底（主题色，深色下更深） | 是 | P2 |
| G3 完全没有媒体时不占位 | index.wxml:2 `wx:if="{{hasVideo}}"`：`getMediaUrls` 返回空串（config.js `if (!base \|\| !exercise \|\| exercise.isCustom) { return { posterUrl: '', videoUrl: '', ... } }`）时整个 `.stage` 不渲染，页面直接从标题开始 | `item { StageVideo(videoUrl = video, posterUrl = poster, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) }`（Screen.kt:123-129），**无条件**渲染；`StageVideo` 内部 `PosterOnly(posterUrl)` 空则只剩背景色，但 16:9 的方块仍然占位 | 原版无媒体=没有视频区；当前=一个 16:9 的灰色空块 | 是 | P1 |
| G4 双模型海报预载 | index.wxml:3 `<image wx:if="{{preloadPoster}}" class="stage-preload" src="{{preloadPoster}}" />`；index.js:44-49 `const preloadPoster = hasBothModels ? gender === 'male' ? femaleMedia.posterUrl : maleMedia.posterUrl : '';`；index.wxss:11-17 `.stage-preload { position: absolute; width: 2rpx; height: 2rpx; opacity: 0; pointer-events: none; }` | 单模型，不需要预载 | 仅在实现 C2 双模型时才需要这条 2rpx 隐形预载技巧 | 是（依赖 C2） | P3 |

### 2.8 按钮点击区与无障碍（H，7 条）

| 项 | 原版依据（文件名 + 片段） | 当前实现 | 差异 | 需改 | 优先级 |
| --- | --- | --- | --- | --- | --- |
| H1 收藏按钮的点击区 | index.wxss:80-88 `.title-fav { width: 72rpx; height: 72rpx; margin: -8rpx -16rpx 0 0; flex-shrink: 0; display: flex; align-items: center; justify-content: center; }` —— 图标 40rpx，容器 72rpx（36dp×36dp），并用负 margin 抵到右边距外 | 详情页无；库页刻意用 `clickable` 而非 `IconButton` 以避开 48dp 最小触摸区（ExerciseLibraryScreen.kt:368-370） | 原版 36dp 的点击区比 Material 的 48dp 小；当前库页做法与「44/48dp 可点」的通行规范冲突，两处需统一口径 | 是 | P2 |
| H2 底部主按钮尺寸 | app.wxss `.btn { flex: 1; height: 96rpx; border-radius: var(--r-ctl); background: var(--primary); color: var(--on-primary); font-size: 32rpx; font-weight: 600; display: flex; align-items: center; justify-content: center; }`（96rpx=48dp）；`.dock { position: fixed; left: 0; right: 0; bottom: 0; z-index: 10; display: flex; gap: 16rpx; padding: 16rpx 32rpx calc(16rpx + env(safe-area-inset-bottom)); ... }` | 无按钮；`FitnessSize.primaryButton = 48.dp` 已定义（FitnessTokens.kt:151）但详情页未用 | 尺寸口径已具备（48dp），缺实现 | 是 | P1 |
| H3 删除动作的点击区 | index.wxss `.foot-link { padding: 64rpx 0 32rpx; text-align: center; color: var(--ink-2); }`（上下 padding 撑出约 48dp 高的整行可点区） | 无（见 C4） | 若实现删除，需保留同样的整行热区而非只点文字 | 否（随 C4） | — |
| H4 按压态给了但没给无障碍语义 | index.wxml:104 / 109-111 `hover-class="pressed" hover-stay-time="80"`；`<view>` 无 `role` / `aria-label`，小程序不自动产出按钮语义 | `IconButton` 有 `contentDescription = stringResource(R.string.fitness_back)`（Screen.kt:108） | 原版更弱（无标签），当前返回键更规范；新增按钮时需同时补 `contentDescription` 与按压反馈 | 是（仅新增部分） | P3 |
| H5 视频自身不可交互 | index.wxml:10-21 `controls="{{false}}" show-center-play-btn="{{false}}" show-loading="{{false}}" enable-progress-gesture="{{false}}"` + `autoplay loop muted` | `useController = false`、`setShowNextButton(false)`、`setShowPreviousButton(false)`、`volume = 0f`、`repeatMode = REPEAT_MODE_ONE`、`playWhenReady = true`（Screen.kt:176-210） | 对齐；PlayerView 无「居中播放按钮」也没有 loading 指示，与原版一致 | 否 | P3 |
| H6 底部留白 | index.wxml:107 `<view class="dock-space"></view>` + app.wxss `.dock-space { height: calc(164rpx + env(safe-area-inset-bottom)); }`（有按钮时）；index.wxml:114 `<view wx:else class="tail"></view>` + index.wxss:188-190 `.tail { height: 96rpx; }`（无按钮时） | `contentPadding = PaddingValues(start = Spacing.md, end = Spacing.md, top = Spacing.xs, bottom = Spacing.xl)`（Screen.kt:117-120），即到底恒定 32dp | 原版是「有按钮留 82dp + 安全区、无按钮留 48dp」两种；当前恒定 32dp，加按钮后最后一张卡会被压住 | 是 | P2 |
| H7 舞台高度与出血 | index.wxss:2-9 `.stage { position: relative; height: 422rpx; margin: 0 -32rpx; ... }`（422rpx=211dp 固定高，左右出血抵满屏，因 `.page { padding: 0 32rpx; }`）；index.wxss:193-198 深色下改为 `margin: 16rpx 0 0; border-radius: var(--r-card); border-bottom: none;`（收成圆角卡片） | `Modifier.fillMaxWidth().aspectRatio(16f / 9f)`（Screen.kt:127）＋固定 `RoundedCornerShape(FitnessRadius.control)`＝12dp（Screen.kt:161），且左右被 16dp contentPadding 内缩 | 原版 211dp 固定高、通栏出血、浅色无圆角/深色变圆角卡片；当前按 16:9 自适应、两侧留白、恒 12dp 圆角 | 是 | P2 |

### 2.9 原版缺陷与前提纠正（I，4 条）

| 项 | 原版依据（文件名 + 片段） | 结论 | 差异 | 需改 | 优先级 |
| --- | --- | --- | --- | --- | --- |
| I1 `getNextPlannedInfo` 是否「导出未定义」 | storage.js:436-453 `// 查找今天之后的下一个计划训练日（休息日提示用）` / `function getNextPlannedInfo(fromDateStr) { const tpls = getTemplates(); ... return null; }` | **任务交代的已知实例不成立**：该函数有完整定义（storage.js:436），并在 storage.js:2014 被导出。不能据此认定 storage.js 存在「导出未定义函数」的缺陷 | 纠正前提；本页未调用该函数，与本页对齐无关 | 否 | — |
| I2 导出表里确实有一个非本地定义的名字 | storage.js:1978-2045 export 列表含 `DOW_LABELS`（第 2004 行）；但全文无 `function DOW_LABELS` / `const DOW_LABELS` 定义，它来自 storage.js:3-9 `const { DOW_LABELS, DEFAULT_PLAN_PREFS, normalizePrefs, estimateInitialWeight, buildWeeklyPlan } = require('../data/default-templates');`，而 data/default-templates.js:8 有 `const DOW_LABELS = ['', '周一', '周二', '周三', '周四', '周五', '周六', '周日'];` | 属**解构再导出**，运行时有效，不是缺陷；但如果用「导出名是否在本文件有定义」的机械规则扫，会误报这一条。记下来避免下一轮误判 | 无实际影响 | 否 | — |
| I3 一个视频 404 会连带隐藏性别切换器 | index.js:259-262 `onMediaErr() { if (this.data.hasVideo \|\| this.data.hasBothModels) { this.setData({ hasVideo: false, hasBothModels: false }); } }` —— `hasBothModels` 被一起置 false，而切换器 `wx:if="{{hasBothModels}}"`（index.wxml:55）随之消失 | 真实缺陷：任意一侧视频加载失败，男女切换器整块消失，即使另一侧媒体是好的。实现 C2 时**不要**照抄这个联动，应只隐藏失败的那一侧 | 建议偏离原版 | 否（实现时注意） | — |
| I4 `removeCustom` 无重入锁 | index.js:271-281 `startQuick()` 有 `if (this.navigating) return; this.navigating = true;`；index.js:315-323 `async removeCustom()` 连点会连续弹两次 confirm、连续 `navigateBack` 两次 | 轻微缺陷：删除入口重复确认/双重返回。实现删除时补防重入 | 建议偏离原版 | 否 | — |

## 3. 统计与优先级

| 维度 | 条目 | 需改 | P1 |
| --- | --- | --- | --- |
| A 数据字段与来源 | 10 | 8 | 4（A1 A4 A5 A8） |
| B 筛选／排序／分组 | 6 | 5 | 0 |
| C 交互行为 | 9 | 6 | 4（C1 C2 C3 C8） |
| D 空态文案 | 4 | 3 | 2（D1 D2） |
| E 图标形状与语义 | 5 | 3 | 1（E1） |
| F 文案行数与截断 | 5 | 3 | 0 |
| G 图片加载失败回落 | 4 | 4 | 2（G1 G3） |
| H 按钮点击区与无障碍 | 7 | 5 | 1（H2） |
| I 原版缺陷 | 4 | 0 | 0 |
| **合计** | **54** | **37** | **14** |

## 4. 最该先改的 3 项

1. **C1／C8 —— 底部三态主操作（P1）**。原版 index.wxml:106-113 的 `actionMode` 四态（start／append／resume／none）与 index.js:115-119 的判定逻辑是本页的核心用途；当前详情页连一个按钮都没有，进来只能看。补这块同时要接 `FitnessViewModel.startSession`（FitnessViewModel.kt:380、402）那侧的入口，并复用已定义但闲置的 `FitnessSize.primaryButton = 48.dp`（FitnessTokens.kt:151）与 H6 的 82dp 底部留白。
2. **A1／D2 —— 「动作不存在」的出口（P1）**。当前 `FitnessExercises.find(id)` 返回 null 时页面渲染成顶栏写「健身」的空页（Screen.kt:88-99、130），用户看到的是"坏掉的 App"。按原版 index.js:36-39 补提示 + 返回，并顺手给「动作已删除」这条文案（strings.xml 目前没有）。
3. **G3／G1 —— 媒体区的占位与失败回落（P1）**。原版 `wx:if="{{hasVideo}}"`（index.wxml:2）让无媒体时整块消失，`onMediaErr`（index.js:259-262）让加载失败后整块消失；当前 `StageVideo` 无条件渲染 16:9 灰块（Screen.kt:123-129），且 `Player.Listener` 只监听 `onRenderedFirstFrame`（Screen.kt:187-189），失败时既不移除也不提示。这两条现在就能改，且不依赖任何新数据字段。

紧随其后的第 4、5 位（供排期参考）：**A5／B1** 补齐 `recent`（最近 8 条）与 `totalDoneSets`（当前数据层完全没有这两个字段，需动 DAO）；**C2** 男女演示切换（依赖 C2→G4 的预载技巧，且要避开 §3 I3 的缺陷）。
