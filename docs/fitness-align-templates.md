# 计划列表页源码对照审计：Templates ↔ FitnessScreen.PlansHeader + PlanRow

- 审计对象（原版）：`pages/templates/index.js` / `index.wxml` / `index.wxss` / `index.json`（repo: vastxie/OpenFitLog@main）
- 审计对象（当前实现）：`app/src/main/java/com/palmnote/ui/fitness/FitnessScreen.kt`（`PlansHeader` L391-421、`PlanRow` L686-746、计划区挂载 L313-323）、`FitnessViewModel.kt`（L37-42、L158-174、L274-282）
- 只读审计，未改任何代码。
- 通读范围：三个文件**全文**（index.js 全文 1060B、index.wxml 全文 1398B、index.wxss 全文 40B）+ 其依赖 `app.wxss`（全局 .row/.card/.empty/.chev/.btn/.dock 规则）、`utils/storage.js`（getTemplates / normalizeTemplate / estimateTemplateMinutes / isAssessed / getPlanPrefs / getNextPlannedInfo）、`data/default-templates.js`（DOW_LABELS / getSplitSpec / DEFAULT_PLAN_PREFS）、以及 `pages/train/index.js`（三态空文案的真实归属页，见 E4）。

> ## 前置更正（先看这条）
>
> 任务书里「已知实例：utils/storage.js 导出 getNextPlannedInfo 但全文无定义」**与源码不符**。
> 实测 `utils/storage.js` 第 11908 字节处存在定义：
> ```js
> // 查找今天之后的下一个计划训练日（休息日提示用）
> function getNextPlannedInfo(fromDateStr) {
>   const tpls = getTemplates();
>   const exMap = getExerciseMap();
>   for (let offset = 1; offset <= 7; offset += 1) {
> ```
> 全文 `getNextPlannedInfo` 出现 **2 次**：1 次定义 + 1 次在 `module.exports` 中导出。**不是未定义函数**，该结论不成立，不应作为依据写进结论表。
> 本审计发现的**真实原版缺陷**见 §3（`getSplitSpec(0)` 落 default 分支、`pages/templates/index.wxss` 是 40 字节空壳、向导行 `.meta` 缺 `.ellipsis`、`.dock-space` 与 `.btn` 高度无联动）。

---

## 0. 原版该页的真实结构（先对齐认知）

`pages/templates/index.wxml` 全文只有 **三块**：一张「定制计划」入口卡、一块「计划列表」卡（或空态）、一个固定底栏。

```xml
<view class="page grouped" style="{{themeStyle}}">
  <view class="card">
    <view class="row tap" bindtap="openWizard" hover-class="pressed" hover-stay-time="80">
      <view class="row-main">
        <text class="row-title">{{planSummary ? '重新定制计划' : '定制训练计划'}}</text>
        <text class="meta">{{planSummary || '按场地、器材和每周时间排课'}}</text>
      </view>
      <view class="chev i i-chevron-right" />
    </view>
  </view>

  <view wx:if="{{list.length === 0}}" class="empty">还没有计划</view>

  <view wx:else class="card">
    <view class="row tap" wx:for="{{list}}" wx:key="id" data-id="{{item.id}}" bindtap="edit" hover-class="pressed" hover-stay-time="80">
      <view class="row-main">
        <text class="row-title ellipsis">{{item.name}}</text>
        <text class="meta ellipsis num">{{item.sub}}</text>
      </view>
      <view class="chev i i-chevron-right" />
    </view>
  </view>

  <view class="dock-space"></view>
  <view class="dock">
    <view class="btn" bindtap="create" hover-class="pressed" hover-stay-time="80">新建计划</view>
  </view>
</view>
```

`index.json`：`"navigationBarTitleText": "我的计划"` —— **页面标题在导航栏，内容区没有任何标题文字**。

---

## 1. 差异总表

格式：项 | 原版依据（文件名 + 片段）| 当前实现 | 差异 | 需改 | 优先级

### 1.1 数据字段与来源

| 项 | 原版依据 | 当前实现 | 差异 | 需改 | 优先级 |
|---|---|---|---|---|---|
| D1 计划数据源 | index.js：`const sorted = storage.getTemplates().slice().sort((a, b) => (a.weekday \|\| 99) - (b.weekday \|\| 99));` | `repository.observeTemplates()` → FitnessViewModel L258 `val templates = values[3] as List<FitnessTemplate>` | 等价（均取全量模板），无差异 | 否 | — |
| D2 列表项字段 | index.js：`return { id: tpl.id, name: tpl.name, sub: parts.join(' · ') };` | FitnessViewModel L37-42：`data class FitnessTemplateView(val template: FitnessTemplate, val itemCount: Int, val summary: String, val items: List<FitnessPlanItem>)` | 原版三项扁平（id/name/sub），sub 是**一行合成串**；我们保留整实体 + 动作清单，summary 语义完全不同 | 是 | P1 |
| D3 副标题内容 | index.js：`parts.push(`${validCount} 个动作`, `约 ${storage.estimateTemplateMinutes(tpl, exMap)} 分钟`);` | FitnessViewModel L279：`summary = items.take(4).joinToString(" · ") { it.exerciseName }` | 原版 =「周X · N 个动作 · 约 M 分钟」（**计数 + 时长**）；我们 =「动作名1 · 动作名2 · …（前 4 个）」（**名字拼接**）。信息类型不同，用户读到的不是同一句话 | 是 | **P0** |
| D4 动作数口径 | index.js：`const validCount = (tpl.items \|\| []).filter((it) => exMap[it.exerciseId]).length;` | L279 用 `items.size`（来自 `FitnessPlans.decodeItems`，见 L276-281） | 原版只数**动作库仍存在**的条目；我们数全部解码条目。动作被删后原版计数下降，我们不变 | 是 | P2 |
| D5 计划名归一 | storage.js `normalizeTemplate`：`const stripped = copy.name.replace(/^周[一二三四五六日]\\s*[·\\-—]\\s*/, '').trim();` + `copy.name = SHORT_PLAN_TITLES[stripped] \|\| stripped;` | 无归一，直接渲染 `template.template.name`（L695） | 原版把生成计划的「周一 · 推」剥前缀并映射短标题；我们没有这层，历史模板名可能带「周一 ·」原样上屏 | 是 | P2 |
| D6 分钟估算 | storage.js `estimateTemplateMinutes`：`totalSec += sets * 42 + Math.max(0, sets - 1) * smallRest + (isLast ? 0 : bigRest);` … `return Math.max(3, Math.round(totalSec / 60));` | 未实现（FitnessScreen L526-527 注释自述：`我们没有做分钟估算`） | 原版副标题含「约 M 分钟」；我们没有。属**已知功能缺口**，非臆造 | 是 | **P0** |
| D7 周几来源 | default-templates.js：`const DOW_LABELS = ['', '周一', '周二', '周三', '周四', '周五', '周六', '周日'];` + index.js：`if (tpl.weekday) parts.push(DOW_LABELS[tpl.weekday]);` | `FitnessTemplate.weekday`（core entity Fitness.kt L128）存在，但 `PlanRow` 全函数（L686-746）**从未读取 weekday** | 原版副标题第一个 token 是周几；我们完全没有周几。用户看不出这份计划排在哪天 | 是 | **P0** |
| D8 旧数据兜底 | storage.js：`if (copy.weekday === undefined) { copy.weekday = LEGACY_WEEKDAY[copy.id] \|\| 0; }` | 无对应逻辑（Room 列自带默认 0） | 数据库层保证字段存在，无需迁移；差异可接受 | 否 | — |
| D9 名称/备注清洗 | storage.js：`if (copy.desc) copy.desc = sanitizeNote(copy.desc);` | 无 | 原版对模板描述与每动作 note 做 sanitize；我们导入路径无同款清洗（归计划编辑页，不在本页范围） | 否 | — |
| D10 副标题独立字段 | 原版 wxml 只有两行文本（row-title / meta），**无第三行** | 我们有第三行 `template.template.subtitle`（L699-707） | 我们多一行「一句话说明」；原版把同类信息压进 sub 一行。行数 2 → 3，卡片明显更高 | 是 | P1 |

### 1.2 筛选 / 排序 / 分组逻辑

| 项 | 原版依据 | 当前实现 | 差异 | 需改 | 优先级 |
|---|---|---|---|---|---|
| S1 排序键 | index.js：`.sort((a, b) => (a.weekday \|\| 99) - (b.weekday \|\| 99));`，注释 `// 排了训练日的在前（周一到周日），没排的在后` | DAO `FitnessTemplateDao.kt` L14：`SELECT * FROM fitness_templates ORDER BY sortOrder ASC, id ASC`；再经 ViewModel L270-273 `compareByDescending { it.weekday != 0 && it.weekday == day.dayOfWeek.value }` | 原版按**周几升序**（周一→周日，未排期压尾）；我们按 **sortOrder**，只把「选中日那天」顶到最前。整体顺序不同 | 是 | **P0** |
| S2 未排期计划位置 | 同上 `\|\| 99` → weekday=0 恒排最后 | weekday=0 的位置由 sortOrder（内置 10/20/30）决定，可以排最前 | 原版保证「没排期的沉底」，我们不保证 | 是 | P1 |
| S3 分组 | wxml：`<view wx:else class="card">` 单张卡包住 `wx:for` 全部行 | `items(ui.templates) { PlanRow(...) }`，每行一个 `ModuleCard`（L691） | 原版 = **一张卡 N 行 + 行间 1rpx 分割线**；我们 = **N 张独立卡 + 卡间距**。视觉节奏与「同属一组」的暗示都不同 | 是 | P1 |
| S4 分割线 | app.wxss：`.row { ... border-bottom: 1rpx solid var(--line); }` + `.card > .row:last-child { border-bottom: none; }` | 无行内分割线；靠 `ModuleCard` 1dp 描边 + `Arrangement.spacedBy(Spacing.sm)`（L291） | 原版靠分割线分组，我们靠卡片描边分组 | 是 | P2 |
| S5 筛选 / 搜索 | index.js 全文无 filter/search；`refresh()` 只做 sort + map | 同样无 | 一致 | 否 | — |
| S6 空列表处理 | wxml：`<view wx:if="{{list.length === 0}}" class="empty">还没有计划</view>` | `items(ui.templates)` 为空时**不渲染任何东西**（L317 前后无 empty 分支） | 原版有专属空态；我们列表为空时页面没有任何提示 | 是 | **P0** |

### 1.3 交互行为（点击 / 长按 / 滑动 / 弹层 / toast）

| 项 | 原版依据 | 当前实现 | 差异 | 需改 | 优先级 |
|---|---|---|---|---|---|
| I1 行点击 | wxml：`<view class="row tap" ... data-id="{{item.id}}" bindtap="edit"` + index.js：`edit(e) { wx.navigateTo({ url: `/pages/template-edit/index?id=${e.currentTarget.dataset.id}` }); }` | `PlanRow` 整卡**不可点**；右侧 `IconButton(onClick = onEdit)`（L721） | 原版整行一个热区、一次跳转；我们只有 48dp 图标可点。误触率与可发现性不同 | 是 | P1 |
| I2 行内次要动作 | 原版**没有**行内开练按钮；开练入口在 `pages/train` 的 start sheet | `Box{PlayArrow}` → `onStart`（L729-743） | 我们多一个「按计划开练」动作。功能是增强，但与原版交互模型不一致 | 否（产品决策） | P2 |
| I3 编辑入口 | 同 I1（整行 → 编辑页） | `Icons.Outlined.Edit` + `contentDescription = fitness_plan_edit`（L722-727） | 语义一致（进编辑），载体不同 | 是 | P1 |
| I4 新建计划 | wxml：`<view class="dock"><view class="btn" bindtap="create" ...>新建计划</view></view>` + index.js：`create() { wx.navigateTo({ url: '/pages/template-edit/index' }); }` | `PlansHeader` 里 `TextButton(onClick = onNewPlan)`，文案 `fitness_plan_new`（L413-419） | 原版是**固定底栏主按钮**（`.btn` 高 96rpx=48dp、主色填充、整宽）；我们是**标题行右侧文字按钮**。位置、权重、可点面积全不同 | 是 | **P0** |
| I5 定制计划入口 | wxml 第一张卡 `bindtap="openWizard"`，标题 `{{planSummary ? '重新定制计划' : '定制训练计划'}}`，副文案 `{{planSummary \|\| '按场地、器材和每周时间排课'}}` | `PlansHeader` 第二个 `TextButton`，文案恒为 `fitness_wizard_entry` =「向导」（values-zh/strings.xml L2364） | 原版是**整行卡**、主副两行文案、标题随是否评估过变化；我们是一个恒定两字文字按钮。信息量差一整行 | 是 | **P0** |
| I6 向导行副文案 | index.js：`planSummary: storage.isAssessed() ? getSplitSpec(storage.getPlanPrefs().weekdays.length).summary : '',` + wxml 回落 `'按场地、器材和每周时间排课'` | 无对应文案 | 原版未评估时告诉用户「这功能解决什么」；我们完全没有这句说明 | 是 | P1 |
| I7 按压反馈 | wxml 三处 `hover-class="pressed" hover-stay-time="80"`；app.wxss：`.pressed { opacity: 0.5 !important; transition-duration: 0s !important; }` | Compose 默认 ripple（`clickable` / `IconButton` / `TextButton`） | 原版 = **瞬时 0.5 透明**、无扩散；我们 = 水波纹。观感不同，属设计语言差异 | 是 | P2 |
| I8 长按 | index.js 全文无 `bindlongpress` / `bindlongtap`；wxml 无 `bindlongpress` | `FitnessScreen.kt` 中 `combinedClickable` / `onLongClick` / `detectTapGestures` **零命中**（grep 无结果） | 双方都没有长按。一致 | 否 | — |
| I9 滑动 | wxml 无 `bindtouchmove` / `movable-view` / swiper | 本页无 swipe 手势（grep `pointerInput|swipe` 无命中） | 双方都没有滑动。一致 | 否 | — |
| I10 弹层 / sheet | index.js 全文无 `wx.showActionSheet` / `closeSheet` / sheet 状态字段，只有 navigateTo | 本页唯一的 Dialog 是删除训练记录（L129-137、L142-154），**与计划无关** | 计划相关弹层：双方都没有。一致 | 否 | — |
| I11 Toast | index.js 全文无 `wx.showToast` | 计划区无 toast | 一致 | 否 | — |
| I12 刷新时机 | index.js：`onShow() { this.refresh(); }` —— 每次页面可见都重算 | `observeTemplates()` 是 Flow，数据变更自动推送（不依赖 onShow） | 机制不同但结果等价（更实时）。无需改 | 否 | — |

### 1.4 空态文案（原版有几种列几种，不合并）

| 项 | 原版依据 | 当前实现 | 差异 | 需改 | 优先级 |
|---|---|---|---|---|---|
| E1 计划列表空 | index.wxml（pages/templates）：`<view wx:if="{{list.length === 0}}" class="empty">还没有计划</view>` | **无**（`items(ui.templates)` 空则直接不渲染） | 原版 templates 页**只有这 1 种**空态；我们连这 1 种都缺失 | 是 | **P0** |
| E2 空态样式 | app.wxss：`.empty { padding: 120rpx 0; text-align: center; color: var(--ink-3); }` | 无 | 原版空态 = 60dp 上下留白 + 居中 + 三级墨色；我们无对应视觉 | 是 | P2 |
| E3 空态实现方式 | `class="empty"` 由 app.wxss 全局定义，templates 页只写文案（无页面级 wxss，见 F2） | 无 | 无 | 否 | — |
| E4 三态空文案（**归属说明**） | `pages/train/index.js`：`emptyText = '还没有训练计划';` / `emptyText = isToday ? '今天休息' : '休息日';` / `emptyText = '这天没有记录';` | `EmptyDayCard`（L479-520）+ `EmptyDayKind`（FitnessViewModel L56）已实现三态 | **这三条属 `pages/train`，不属 `pages/templates`**。我们已正确移植，合并到首页后归属不变。不算差异，但对照表必须标明出处，避免把 train 的空态算到 templates 头上 | 否 | — |
| E5 休息日副文案 | train/index.js：`const next = storage.getNextPlannedInfo(selectedDate); if (next) nextText = `下次训练：${next.dayLabel} ${next.tpl.name}`;` | `FitnessViewModel.nextPlanText()`（L214-234）：`return "下次训练：" + label + " " + tpl.name` | 逐字一致（含「明天」/周几的 label 规则），仅承载页不同 | 否 | — |
| E6 空态按钮 | templates 空态**无按钮**（新建按钮始终在固定 dock 里，与空态并存） | `EmptyDayCard` 在 NO_PLAN / REST_DAY 时给「开始空训练」TextButton（L508-518） | 归属不同页；注意原版空态与 dock 是**并存**的，不靠空态里的按钮。若照搬，应保留 dock 主按钮而非塞进空态卡 | 是（若按原版调整） | P2 |

### 1.5 图标形状与语义

| 项 | 原版依据 | 当前实现 | 差异 | 需改 | 优先级 |
|---|---|---|---|---|---|
| C1 行尾图标形状 | wxml：`<view class="chev i i-chevron-right" />`；app.wxss：`.i-chevron-right { background-color: var(--ink-4); ... }`，SVG `<path d="M9 5l7 7-7 7"/>`，`stroke-width="1.6"`，`stroke-linecap="round"` | `Icons.Outlined.Edit`（铅笔）+ `Icons.Filled.PlayArrow`（实心三角） | 原版行尾只有**一个右向 chevron（细线 1.6、圆头）**；我们是铅笔 + 实心三角两个图标。形状与数量都不同 | 是 | P1 |
| C2 图标尺寸 | app.wxss：`.chev { display: block; width: 28rpx; height: 28rpx; flex-shrink: 0; margin-left: 8rpx; }`（28rpx = 14dp） | `FitnessIcon.action` = 20.dp（FitnessTokens.kt L43）；`FitnessSize.doneVisual` = 30.dp（L114） | 原版 chevron 14dp；我们图标 20dp、圆底 30dp。大 43%~114% | 是 | P2 |
| C3 图标颜色 | app.wxss：`.i-chevron-right { background-color: var(--ink-4); ... }`，`--ink-4: #c8c8c8;` | Edit: `MaterialTheme.colorScheme.outline`；Play: `fitnessTint()` | 原版用最浅一档墨色（#c8c8c8，比 --ink-3 #a3a3a3 更淡）；我们 Play 用品牌强调色，视觉重量远高于原版 | 是 | P2 |
| C4 图标语义 | 唯一语义 =「这一行还有下一级，点进去」（chevron 惯例），配合整行 tap | Edit =「编辑结构」、Play =「开始训练」，两个**及物动作** | 语义模型不同：原版是导航（弱），我们是操作（强）。这是 I1/I2 分歧的根因 | 是 | P1 |
| C5 图标实现 | app.wxss：`mask-image: url("data:image/svg+xml;base64,...")` + `background-color` 取主题色 | Compose `Icons.Outlined/ Filled` 矢量 | 手段不同（正常），但原版 stroke 1.6 的细线质感换成了 M3 实心/描边图标，笔画粗细不同 | 是 | P3 |

### 1.6 文案行数与截断规则

| 项 | 原版依据 | 当前实现 | 差异 | 需改 | 优先级 |
|---|---|---|---|---|---|
| T1 标题行数 | wxml：`<text class="row-title ellipsis">{{item.name}}</text>`；app.wxss：`.ellipsis { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }` | L694-698：`Text(template.template.name, style = titleSmall, fontWeight = Bold)` —— **无 maxLines、无 overflow** | 原版标题**严格单行省略号**；我们的标题会折行，长名字把行撑高并与右侧按钮抢高度 | 是 | **P0** |
| T2 副标题行数 | wxml：`<text class="meta ellipsis num">{{item.sub}}</text>`（同时带 ellipsis 与 num） | L709-716：`maxLines = 1, overflow = TextOverflow.Ellipsis` | 一致（都是单行省略）。但我们这行承载动作名拼接（D3），截断后信息更早丢失 | 否 | — |
| T3 中段说明行 | 原版无此行 | L699-707：`subtitle`，`maxLines = 1` + Ellipsis | 原版没有第三行；我们加的这行也做了单行截断，规则自洽 | 是（是否保留见 D10） | P1 |
| T4 数字对齐 | app.wxss：`.num { font-variant-numeric: tabular-nums; }`，用于 sub（含「N 个动作」「M 分钟」） | `summary` 用 `labelSmall`，**未套** `FitnessNumerals` | 原版副标题数字等宽（分钟数跳动不抖）；我们 summary 含数字但没开 tnum | 是 | P2 |
| T5 字号阶梯 | app.wxss：`.row-title { font-size: 32rpx; }`（=16sp）；`.meta { font-size: 24rpx; }`（=12sp） | 标题 `titleSmall` = 14.sp（Type.kt L68-74）；副标题 `labelSmall` = 10.sp（L110-116） | 原版 16/12sp；我们 14/10sp。标题小 2sp、副标题小 2sp，整体比原版轻一档 | 是 | P1 |
| T6 行高 / 内边距 | app.wxss：`.row { ... min-height: 108rpx; padding: 20rpx 0; ... }`（54dp 最小高、上下各 10dp） | `ModuleCard` 默认 `contentPadding = PaddingValues(12.dp)`（CommonComponents.kt L73） | 原版是**行级**最小高 + 行内 10dp；我们是**卡片级** 12dp 内边距、无最小高。两行文本 + 12dp×2 时高度接近，但节奏不同 | 是 | P2 |

### 1.7 图片加载失败回落

| 项 | 原版依据 | 当前实现 | 差异 | 需改 | 优先级 |
|---|---|---|---|---|---|
| M1 是否存在图片 | `pages/templates/index.wxml` 全文（1060B）中 `<image` 出现 **0 次**，全文只有 `<view>` 与 `<text>` | `PlanRow`（L686-746）无 `AsyncImage` / `Image(` | 双方都**没有图片节点** | 否 | — |
| M2 回落策略 | 无（无图片即无回落需求） | 无 | 原版该页不存在「图片加载失败」场景，**本维度无差异也无从对齐**。不要为对齐强行加占位图 | 否 | — |
| M3 图标降级 | 图标是 `mask-image` + 背景色，**无网络依赖**（base64 内联） | `material-icons` 随包编译进 APK | 都不会加载失败。一致 | 否 | — |

### 1.8 按钮点击区与无障碍

| 项 | 原版依据 | 当前实现 | 差异 | 需改 | 优先级 |
|---|---|---|---|---|---|
| B1 行热区 | app.wxss：`.row { display: flex; align-items: center; min-height: 108rpx; padding: 20rpx 0; border-bottom: 1rpx solid var(--line); }` —— 整行是 `bindtap` 热区，最小高 54dp | 整卡不可点；`IconButton` 默认 48×48dp；`Box{PlayArrow}` 用 `FitnessSize.doneVisual` = **30.dp** | 原版热区 = 整行 × 54dp 高（远超 44dp 下限）；我们开练热区只有 **30dp**，低于 44/48dp 可达性下限，是**明确的点击区缺陷** | 是 | **P0** |
| B2 主按钮热区 | app.wxss：`.btn { flex: 1; height: 96rpx; border-radius: var(--r-ctl); background: var(--primary); color: var(--on-primary); font-size: 32rpx; font-weight: 600; display: flex; align-items: center; justify-content: center; }`（96rpx = 48dp，整宽） | `PlansHeader` 的 `TextButton`（M3 默认最小 48dp 高，但宽度仅包字） | 原版「新建计划」是**整宽 48dp 主按钮**；我们是窄文字按钮。热区面积差数倍，主次层级反转 | 是 | **P0** |
| B3 底部净空 | app.wxss：`.dock-space { height: calc(164rpx + env(safe-area-inset-bottom)); }`（82dp + 安全区）+ `.dock { position: fixed; ... }` | `contentPadding bottom = FitnessSize.fabClearance` = **160.dp**（FitnessScreen L289；值见 FitnessTokens.kt L159） | 我们净空是原版（82dp）的近 2 倍，而**本页没有 FAB**（`Scaffold` L99-127 未传 `floatingActionButton`）。底部多出约 78dp 空白滚动区 | 是 | P1 |
| B4 无障碍标签 | wxml 图标为 `<view>` 空节点，**无 aria-label / aria-role** | Edit：`contentDescription = stringResource(R.string.fitness_plan_edit)`（「编辑计划」）；Play：`contentDescription = stringResource(R.string.fitness_start_from_plan)`（「按计划开练」） | 我们**优于**原版（两个图标都有语义标签）。无需降级对齐 | 否 | — |
| B5 语义重叠 | 原版整行可点，行内无重复控件 | `PlanRow` 两个相邻圆形控件都指向「这份计划」，TalkBack 焦点密度高于原版；且 Play 的 30dp 圆底与 Edit 的 48dp 方底**不等高**，视觉不齐 | 是 | P2 |
| B6 文字按钮对比度 | 原版 `.btn` 用 `var(--primary)` / `var(--on-primary)`，实心主按钮天然高对比 | `TextButton` 文字用 `fitnessTint()`（L409、L416）；代码注释自述深色底上「橄榄绿只有 3.89:1」（L404-405） | 原版主按钮不吃这个风险；我们两个文字按钮的对比度是已知弱点（注释即证据） | 是 | P1 |

---

## 2. 结构性差异（不属单行 diff，但影响最大）

| # | 结构 | 原版 | 当前 | 影响 |
|---|---|---|---|---|
| X1 | 页面归属 | 独立页 `pages/templates`，导航栏标题「我的计划」 | 首页 `FitnessScreen` 底部区块 | 无法承载页面级结构：原版三块（入口卡 / 列表卡 / 固定 dock）在首页会被日历与当日记录挤走，**固定 dock 尤其不可能** |
| X2 | 内容区标题 | **没有**（标题在导航栏） | `PlansHeader`：`fitness_plans_title`「训练计划」+ 两个文字按钮（L391-421） | 多一层页内标题作为锚点，但顺带把「新建/向导」从「整宽主按钮 + 整行卡」降级成两个小文字按钮 |
| X3 | 主操作位置 | 屏幕底部固定（`.dock` `position: fixed`） | 列表上方标题行右侧 | 单手可达性下降；且 `fabClearance`=160dp 的底部空白失去对应按钮 |

---

## 3. 原版缺陷（真实存在，附证据；**不要照抄**）

| # | 缺陷 | 证据 | 后果 | 我们的处理 |
|---|---|---|---|---|
| F1 | `getSplitSpec(0)` 落 `default`，宣称「每周 7 练」 | default-templates.js：`default: return { slots: [...], summary: '每周 7 练 · 含 1 天拉伸' };` + `normalizePrefs` 里 weekdays 只过滤排序、**不保证非空**：`.map(Number).filter((d) => d >= 1 && d <= 7)` | 用户清空每周天数（或旧数据 weekdays 全非法）时，templates 页 `planSummary` 会渲染成「每周 7 练 · 含 1 天拉伸」，与事实相反 | 我们没有 planSummary 机制，**未继承**该缺陷。若补，必须对 `dayCount == 0` 单独返回空串 |
| F2 | `pages/templates/index.wxss` 是**空壳文件** | 实测全文仅 `page {\n  background: var(--bg-group);\n}`（40 字节，GitHub Contents API `size: 40`） | 该页样式全部寄生在 `app.wxss` 全局类（.card/.row/.empty/.dock/.chev）。任何全局改动都会同时改到列表页、详情页、设置页 —— 这正是「改一处崩三处」的结构性原因 | 我们已用 `FitnessTokens` + `ModuleCard` 收敛，**不要**为对齐去重建全局类 |
| F3 | 向导行 `.meta` 未加 `.ellipsis` | wxml：`<text class="meta">{{planSummary || '按场地、器材和每周时间排课'}}</text>`，对比列表行 `<text class="meta ellipsis num">`，此处**缺 ellipsis** | `planSummary` 较长时（如「每周 5 练 · 推拉腿 + 上下肢」）折行，撑高整行并与右侧 chevron 垂直居中对不齐 | 我们没有该行（见 I5/I6）。若补，**必须**给 `maxLines = 1` |
| F4 | `.dock-space` 高度写死，与 `.btn` 高度无联动 | app.wxss：`.dock-space { height: calc(164rpx + env(safe-area-inset-bottom)); }` vs `.btn { height: 96rpx; }` + `.dock { padding: 16rpx 32rpx calc(16rpx + env(safe-area-inset-bottom)); }` | 96 + 16×2 = 128rpx 的 dock 实高 vs 164rpx 预留，靠 36rpx 经验余量兜底；按钮改高或加第二个按钮就会盖住最后一行 | 我们同理：`fabClearance` 是常量，且本页无 FAB（B3） |

> **关于 `getNextPlannedInfo`**：见文首更正 —— 它**已定义**（utils/storage.js），不是缺陷。唯一可疑点是 `estimateTemplateMinutes` 对计时类动作只加固定 20 秒过渡、忽略 `bigRest`（`totalSec += sets * secPerSet + Math.max(0, sets - 1) * smallRest + (isLast ? 0 : 20);`），属估算精度问题，非崩溃级缺陷。

---

## 4. 差异统计

| 维度 | 条目 | 需改=是 | 需改=否 | P0 |
|---|---|---|---|---|
| 数据字段与来源（D1-D10） | 10 | 7 | 3 | 3 |
| 筛选/排序/分组（S1-S6） | 6 | 5 | 1 | 2 |
| 交互行为（I1-I12） | 12 | 6 | 6 | 2 |
| 空态文案（E1-E6） | 6 | 3 | 3 | 1 |
| 图标形状与语义（C1-C5） | 5 | 5 | 0 | 0 |
| 文案行数与截断（T1-T6） | 6 | 5 | 1 | 1 |
| 图片加载失败回落（M1-M3） | 3 | 0 | 3 | 0 |
| 按钮点击区与无障碍（B1-B6） | 6 | 5 | 1 | 2 |
| **合计** | **54** | **36** | **18** | **11** |

- **总条目 54 行**，其中**需改 36 条**、确认无差异 18 条（含 M1-M3 三项「不适用」）、**P0 共 11 条**；另有结构性差异 3 条（X1-X3）、原版缺陷 4 条（F1-F4）+ 1 条更正（getNextPlannedInfo 非缺陷）。
- 图片维度**无实体可对齐**（原版该页无 `<image>`），已如实记为「不适用」，未编造回落策略。

---

## 5. 最该先改的 3 项

1. **D3 + D6 + D7 —— 副标题口径整体错位（P0）。**
   原版副标题是 `周X · N 个动作 · 约 M 分钟`（index.js 两处 parts.push 是唯一依据），我们渲染的是动作名前 4 个拼接。这一行是计划列表唯一的信息行：原版能一眼看到「哪天练 / 几个动作 / 要多久」，我们一项都给不出。修法：按 `DOW_LABELS + itemCount + estimateTemplateMinutes 等价实现` 重排 summary；分钟估算若暂不做，至少出「周X · N 个动作」，不要用动作名顶替。
2. **E1 + S6 —— 计划列表空态缺失（P0）。**
   原版有一句 `还没有计划`（index.wxml 唯一空态），我们列表为空时页面完全没有提示。用户删光计划后，页面从「训练计划」标题直接跳到空白，无从判断是加载失败还是没有数据。修法：`ui.templates.isEmpty()` 时渲染 `还没有计划`（对应 `var(--ink-3)`，Compose 用 `onSurfaceVariant`/`outline`）。
3. **B1 + I4 —— 点击区与主入口层级（P0）。**
   两处硬伤：① 开练热区 `FitnessSize.doneVisual` = 30dp，低于 44dp 可达性下限（原版整行 54dp）；② 原版「新建计划」是整宽 48dp 主按钮（`.btn { flex: 1; height: 96rpx; }`），我们降级为标题行窄文字按钮，且文字用 `fitnessTint()`（注释自承深色底 3.89:1）。修法：开练热区至少 48dp（保留 30dp 视觉圆、外层包 48dp 可点区），新建计划提升为整宽按钮或 FAB，并与 `fabClearance`=160dp 的空白统一计一次。

---

## 6. 审计方法与可复现性

- 原版文件：`https://raw.githubusercontent.com/vastxie/OpenFitLog/main/pages/templates/index.{js,wxml,json}`；`index.wxss` 直连返回 40B 空壳，改用 `https://api.github.com/repos/vastxie/OpenFitLog/contents/pages/templates/index.wxss` base64 解码确认。
- 样式依据来自 `app.wxss`（102,931 B）—— 因为 `index.wxss` 是空壳（F2），该页所有生效规则都在全局样式里。
- 当前实现依据：`FitnessScreen.kt`（783 行，逐行通读 L255-325 / L388-421 / L470-520 / L605-746）、`FitnessViewModel.kt`（L30-42 / L158-234 / L245-293 / L320-330）、`FitnessTokens.kt`、`Type.kt`、`FitnessTemplateDao.kt`、`CommonComponents.kt`、`values/strings.xml`、`values-zh/strings.xml`、`values-en/strings.xml`、`core/.../entity/Fitness.kt`。
- 所有数值均取自上述文件原文（rpx→dp 按 750rpx = 375dp 折算，即 1rpx = 0.5dp）；未出现估算或凭印象的数值。未能确认的项（如原版模板 store 中 `weekday` 的实际分布）已标注归属文件，不做推测。
