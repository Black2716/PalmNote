# t11 · 计划编辑页对照审计：`pages/template-edit/index` ↔ `FitnessPlanEditScreen.kt`

- 审计时间：2026-12-06
- 原版：`vastxie/OpenFitLog@main` → `pages/template-edit/index.js`（7365B）/ `index.wxml`（3823B）/ `index.wxss`（1165B）/ `index.json`，**三文件全文逐字通读**（`web_fetch` HTTP 200）。
  另读被引用的 `utils/config.js`（`isTimedCat` / `timedUnit` / `getDefaultRests`）、`utils/pad.js`（`padFor`）、`utils/storage.js`（`saveTemplate` / `getTemplateById` / `deleteTemplate`）、`utils/ui.js`（`confirm` / `toast` / `closeSheet`）、`app.wxss`（`.ellipsis` / `.empty` / `.btn` / `.dock` / `.i-more` 等）、`components/exercise-picker/index.wxml|js`、`components/num-pad/index.wxml|js`。
- 我们：`app/src/main/java/com/palmnote/ui/fitness/FitnessPlanEditScreen.kt`（424 行）+ `FitnessPlanEditViewModel.kt`（193 行）+ `ExercisePickerSheet.kt`（284 行）；模型 `core/.../domain/model/Fitness.kt`、`core/.../domain/util/FitnessRest.kt`、`core/.../ui/theme/FitnessTokens.kt`、`app/.../res/values/strings.xml`。
- 折算：原版 750rpx ↔ 375dp ⇒ **1rpx = 0.5dp**。**本文件只写源码里逐字存在的数值**；无法确认的一律写「未能确认」。
- 只审计，未改任何代码。

> 文件名说明：任务单写的是 `docs/fitness-align-templateedit.md`，队长消息写的是 `docs/fitness-align-template-edit.md`，本文件按**队长口径**落盘；需要另一个名字请直接 `mv`。

## 0. 结论摘要

**共 62 条对照项（§1–§8 逐行统计），其中「需改」37 条：P0 2 条 / P1 20 条 / P2 15 条；「不需改」25 条。**
另列 **§9 原版缺陷 6 条**（其中 1 条为「任务单说法不成立」的核实结论）、**§10 本地增补 3 条**。

| 分区 | 条目 | 需改 | P0 | P1 | P2 |
|---|---|---|---|---|---|
| §1 数据字段与来源 | 10 | 7 | 1 | 5 | 1 |
| §2 筛选/排序/分组 | 5 | 2 | 0 | 2 | 0 |
| §3 交互行为 | 20 | 12 | 1 | 9 | 2 |
| §4 空态与文案 | 6 | 5 | 0 | 1 | 4 |
| §5 图标形状与语义 | 6 | 3 | 0 | 2 | 1 |
| §6 行数与截断 | 6 | 3 | 0 | 0 | 3 |
| §7 图片失败回落 | 3 | 2 | 0 | 0 | 2 |
| §8 点击区与无障碍 | 6 | 3 | 0 | 1 | 2 |
| **合计** | **62** | **37** | **2** | **20** | **15** |

最该先改的 3 项：

1. **计时动作的单位与默认值把 cardio 算错**（§1-4 单位换算、§1-3 计时判定）——原版 `timedUnit('cardio')` 是 `{ label: '分钟', factor: 60, defaultSec: 1200 }`，我们统一按「秒」并给 45 秒，且行内标签写死 `fitness_plan_seconds`「秒数」。跑 20 分钟有氧在编辑页只能填 45 秒。
2. **未保存离开无拦截**（§3-13）——原版 `wx.enableAlertBeforeUnload({ message: '改动还没保存，确定离开吗？' })`，我们 `grep` 0 命中，改一半按返回即静默丢失。
3. **每动作休息时长无任何入口**（§3-7/3-8/3-9）——原版 `openItemMenu` 第一项就是「休息时长」，弹两层九宫格；我们 `FitnessPlanItem.restSec` 字段存在、训练页会读，但编辑页没有入口。

## 1. 数据字段与来源

| # | 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|---|
| 1-1 | 计划主体字段 | `index.js` `data: { themeStyle: '', id: '', name: '', desc: '', weekday: 0, dowOptions: DOW_OPTIONS, items: [] ` | `FitnessPlanEditViewModel.kt:21-32` `PlanEditUiState(templateId, name, subtitle, items, isNew, ready, dirty)` | `desc`→`subtitle` 改名（语义等价）；`weekday` **整字段缺失**；`dowOptions` 缺失 | 是（见 1-6） | P1 |
| 1-2 | 动作条目字段 | `index.js onPicked`：`{ exerciseId, sets: 3, reps: 10, restSec: defs.restSec, transRestSec: defs.transRestSec }`；`storage.js saveTemplate` 落库字段 `exerciseId / sets / restSec / transRestSec / note / sec 或 reps / weight` | `Fitness.kt:71-90` `FitnessPlanItem(exerciseId, exerciseName, partKey, sets, reps, durationSec, startWeightKg, restSec, note)` | 原版 `sec`（计时）与 `reps`（计数）二选一；我们两者并存用 `durationSec>0` 区分。原版 `transRestSec`（换动作休息）**我们没有字段**。我们多存 `exerciseName`/`partKey` 快照（原版不存，靠 exMap 现查） | 是（补 `transRestSec`） | P1 |
| 1-3 | 计时动作判定 | `index.js unitOf(it)`：`const meta = this.exMap[it.exerciseId]; return meta && isTimedCat(meta.cat) ? timedUnit(meta.cat) : null;`；`config.js` `function isTimedCat(cat) { return cat === 'stretch' || cat === 'cardio'; }` | `FitnessPlanEditScreen.kt:332` `val timed = item.durationSec > 0` | **按数据猜测而非按动作类别**。原版查动作库 `cat`，一旦某条 `durationSec` 为 0（清空、旧数据、新建路径漏写）整行退回重量布局 | 是 | P1 |
| 1-4 | **计时单位与换算** | `config.js timedUnit`：`return cat === 'cardio' ? { label: '分钟', factor: 60, defaultSec: 1200, defaultSets: 1 } : { label: '秒', factor: 1, defaultSec: 30, defaultSets: 2 };`；`index.js render`：`amount: unit ? Math.round((it.sec / unit.factor) * 10) / 10 : it.reps,` / `unitLabel: unit ? unit.label : '次',` | `FitnessPlanEditViewModel.kt:116-117`：`reps = if (meta.timed) 0 else 12, durationSec = if (meta.timed) 45 else 0`；`FitnessPlanEditScreen.kt:366-373` `Stepper(label = stringResource(R.string.fitness_plan_seconds), value = item.durationSec, step = 5)` | **无 factor 换算、无 cardio 分支**：有氧动作原版默认 20 分钟（1200 秒）并按「分钟」显示，我们默认 45 秒、按「秒数」显示，标签 `strings.xml:2312` 写死「秒数」 | 是 | **P0** |
| 1-5 | 休息时长默认值 | `index.js onLoad`：`const defs = getDefaultRests(this.exMap[copy.exerciseId], goal); if (!copy.restSec) copy.restSec = defs.restSec; if (!copy.transRestSec) copy.transRestSec = defs.transRestSec;`；`config.js getDefaultRests`：`if (meta.cat === 'stretch') return { restSec: 15, transRestSec: 25 };` / `if (goal === 'strength') { return compound ? { restSec: 120, transRestSec: 150 } : { restSec: 75, transRestSec: 105 }; }` | `FitnessPlanEditViewModel.kt:111-119` 加动作时**不写 restSec**（默认 0）；`FitnessRest.kt:22-24` `COMPOUND_REST_SEC = 120 / ISOLATION_REST_SEC = 75 / TIMED_REST_SEC = 45`，`FitnessRest.kt:47-52` 按 `timed > compound > 其余` 三档 | 原版按**目标（strength/fat_loss/hypertrophy）× 复合/孤立** 六组值 + 拉伸 15/25 + 有氧 30/60；我们三档且**无目标分叉**（`FitnessRest.kt:9-12` 注释说明本模块未采集目标）。无目标分叉是有意取舍，但**拉伸 15 秒这一档我们完全没有** | 部分是（补拉伸档） | P1 |
| 1-6 | **训练日 weekday** | `index.wxml`：`<picker mode="selector" range="{{dowOptions}}" value="{{weekday}}" bindchange="onDow"><view class="row tap dow-row" ...><text class="row-main row-title">训练日</text><text class="row-val">{{dowOptions[weekday]}}</text><view class="chev i i-chevron-right" /></view></picker>`；`const DOW_OPTIONS = ['不固定', '周一', '周二', '周三', '周四', '周五', '周六', '周日'];`；`index.js save()` 提交 `weekday: this.data.weekday` | `FitnessPlanEditScreen.kt` 全文无 weekday / 训练日；`FitnessPlanEditViewModel.kt:167` `weekday = 0,` 硬编码；`Fitness.kt:128` 字段存在 | **整条 UI 与保存链路缺失**：用户无法把计划排到周一，`fitness_templates.weekday` 恒为 0（`Fitness.kt:127` 注释「0 = 不绑定具体哪天」）。原版有 8 个选项 | 是 | P1 |
| 1-7 | 名称/备注长度上限 | `index.wxml`：`<input class="name" value="{{name}}" placeholder="计划名称" ... maxlength="30" bindinput="onName" />` 与 `<input class="desc" ... placeholder="备注（选填）" ... maxlength="40" bindinput="onDesc" />` | `FitnessPlanEditScreen.kt:290-307`：两个 `OutlinedTextField`，**均无 maxLength**（`grep maxLength` 在 `app/src/main/java/com/palmnote/ui/fitness` 0 命中） | 原版硬限 30 / 40 字符；我们无上限，超长名称会把行挤爆（行名有 ellipsis，顶栏与列表卡标题没有） | 是 | P2 |
| 1-8 | 重量字段 | `index.wxml`：`<view class="n-input n-weight num tap-fx {{item.weight === '' ? 'ph' : ''}}" data-i="{{i}}" data-f="weight" bindtap="openPad" ...>{{item.weight === '' ? '重量' : item.weight}}</view><text class="n-unit">kg</text>`；`pad.js padFor`：`return Object.assign(base, { unit: 'kg', max: 500, decimals: 1, steps: [0.5, 1, 2, 5], ... });` | `Fitness.kt:80` `startWeightKg: Float = 0f` 字段存在；`FitnessPlanEditScreen.kt:62-63` 注释「起始重量不在这里设」；页面无重量渲染 | **功能缺失**（有意取舍，注释已写明）。字段在模型里但编辑页永不读写 | 否（设计取舍） | P2 |
| 1-9 | 条目备注 note | `storage.js saveTemplate`：`note: it.note || '',`（页面不渲染） | `Fitness.kt:89` `note: String = ""`；编辑页不渲染 | 一致（两边都只存不显示） | 否 | — |
| 1-10 | 动作名来源 | `index.js render`：`name: this.exMap[it.exerciseId].name,` —— **每次渲染从动作库现查** | `Fitness.kt:73` `exerciseName` 随条目落库；`FitnessPlanEditScreen.kt:337` 直接渲染 `item.exerciseName` | 原版改动作库名 → 计划里的名字跟着变；我们的快照**冻结**。对历史记录更安全，但动作库改名后计划与动作库显示不一致 | 否（设计取舍） | P2 |

## 2. 筛选 / 排序 / 分组逻辑

| # | 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|---|
| 2-1 | **失效动作过滤** | `index.js onLoad`：`this.items = tpl ? tpl.items.filter((it) => this.exMap[it.exerciseId]).map((it) => { ... }) : [];` —— 动作库查不到就**静默丢弃该行** | `FitnessPlans.kt:299-301` `runCatching { json.decodeFromString<List<FitnessPlanItem>>(raw) }.getOrDefault(emptyList())` —— 只在 JSON 反序列化失败时返回空，**不按动作库过滤**；`FitnessPlanEditScreen.kt:344` `FitnessExercises.find(item.exerciseId)?.equipment.orEmpty()` 失败时静默渲染空串 | 原版删行，我们**留一行只有名字、没有器械副标题的僵尸行**，用户看不出问题 | 是 | P1 |
| 2-2 | 动作排序 | `index.js move`：`const [it] = this.items.splice(from, 1); this.items.splice(to, 0, it); this.render(); this.markDirty();` —— 数组顺序即顺序，可上移/下移 | `FitnessPlanEditScreen.kt:214` `itemsIndexed(ui.items, key = { index, item -> "item_" + index + "_" + item.exerciseId })` —— 只按 List 顺序渲染；VM 无 move 方法 | 顺序结果等价，但**没有调整入口**（见 3-11） | 是（缺 UI） | P1 |
| 2-3 | 分组 | `index.wxml`：`<view class="item" wx:for="{{items}}" wx:key="key" wx:for-index="i">` 单一 `wx:for`，无 group/section | `FitnessPlanEditScreen.kt:214` 单层 `itemsIndexed`，无分组 | 一致（两边都不分组） | 否 | — |
| 2-4 | 筛选 | `index.js` 全文无用于列表展示的 `filter`（唯一的 `filter` 是 2-1 的失效动作剔除） | 编辑页无筛选 | 一致 | 否 | — |
| 2-5 | 动作选择器内的筛选 | `components/exercise-picker/index.js refresh`：关键词命中 `ex.name / ex.en / ex.target` 三字段，`matched.slice(0, MAX_ROWS)`，`const MAX_ROWS = 80;`；分类 `if (cat === 'fav') return favSet.has(ex.id); if (cat === 'custom') return !!ex.isCustom; return ex.cat === cat;` | `ExercisePickerSheet.kt:87-110`：有关键词时单组不分组；无关键词时「收藏」置顶 + 11 个部位分组；`FitnessExercises.kt:48-57` 命中 `name / nameEn / equipment / target` 四字段 | 我们多匹配 `equipment`（器械），原版多一个「自建」分类；原版硬截断 80 行，我们 `LazyColumn` 全量（更优） | 否（增补） | — |

## 3. 交互行为（点击、长按、滑动、弹层）

| # | 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|---|
| 3-1 | **点数值弹数字键盘** | `index.wxml`：`<view class="n-input num tap-fx" data-i="{{i}}" data-f="sets" bindtap="openPad" hover-class="pressed" hover-stay-time="80">{{item.sets}}</view>`（组数/次数/重量三个格子都是 `bindtap="openPad"`）；`index.js openPad`：`const pad = padFor(field, meta, view[f], meta.name); ... this.setData({ pad: Object.assign(pad, { show: true }) });` | `FitnessPlanEditScreen.kt:359-382` 用两个 `Stepper`；`Stepper` 内数值是 `Text(value.toString())`（400-415），**不可点**，只有 ± 的 `IconButton` 可点 | 原版「点数字 → 内置九宫格键盘 + 快捷步长 + 长按清空」；我们退化为「± 单步」。改 12 组要点 11 下；原版一次输入 | 是 | P1 |
| 3-2 | 数字键盘能力 | `components/num-pad/index.wxml`：`bindlongpress="clearAll"` 清空输入；`<view class="np-adj num tap-fx" data-dir="-1" bindtap="onAdjust" ...>−{{curStep}}</view>` 两侧加减；`np-seg` 步长段选；`pad.js padFor` 给 `reps` `steps: [1], step: 1`、`sets` `steps: [1], step: 1`、重量 `steps: [0.5, 1, 2, 5]` | 本地无数字键盘组件；± 步长写死 `step = 1`（`FitnessPlanEditScreen.kt:398`），秒数 `step = 5`（371） | 快捷步长、长按清空、按器械记忆步长（`stepKey: w_...`）全部缺失 | 是（若 3-1 要做则一并） | P1 |
| 3-3 | 长按 | `components/num-pad/index.wxml`：`bindlongpress="clearAll"`（唯一的 longpress 用法） | `FitnessPlanEditScreen.kt` 全文无 `combinedClickable` / `onLongClick` | 编辑页本体两边都无长按；数字键盘上的长按清空缺失 | 否（页面本体） | P2 |
| 3-4 | 滑动 | `index.wxml` 全文无 `bindtouchstart` / `bindtouchmove` / `movable-view`；仅 `catchtouchmove="noop"`（在 `sheet-mask` 上用于**阻止**穿透滚动） | `LazyColumn` 无 `SwipeToDismiss` 等 | 一致：两边都没有滑动删除 | 否 | — |
| 3-5 | **条目「更多」菜单** | `index.wxml`：`<view class="item-more tap-fx" data-i="{{i}}" bindtap="openItemMenu" hover-class="pressed" hover-stay-time="80"><view class="ic i i-more" /></view>`；`index.js openItemMenu`：`const actions = [{ text: '休息时长', run: () => this.openRestSheet(...) }]; if (i > 0) actions.push({ text: '上移', ... }); if (i < this.items.length - 1) actions.push({ text: '下移', ... }); actions.push({ text: '移除动作', ... }); wx.showActionSheet({ itemList: actions.map((a) => a.text), success: (res) => actions[res.tapIndex].run() });` | `FitnessPlanEditScreen.kt:349-356`：`IconButton(onClick = onRemove) { Icon(Icons.Filled.Close, ...) }` —— **一个 X 直接删行**；无动作表 | **4 项操作缩成 1 项且不可逆**。原版「上移/下移」的边界条件（`i > 0`、`i < length - 1`）我们完全没有对应逻辑 | 是 | P1 |
| 3-6 | 移除动作是否需要二次确认 | `index.js openItemMenu` 的 `移除动作` 项 `run` 里直接 `this.items.splice(i, 1); this.render(); this.markDirty();` —— **本身也没有确认**，但有「点 more → 选菜单项」两步 | `FitnessPlanEditScreen.kt:349` 单击 X 立即移除，无撤销、无 Snackbar | 原版两步、我们一步。误触代价：一次点错丢一行配置 | 是（加确认或撤销） | P2 |
| 3-7 | 每动作休息弹层（结构） | `index.wxml`：`<view class="sheet-mask {{sheetOut ? 'out' : ''}}" wx:if="{{showRestSheet}}" catchtouchmove="noop" bindtap="closeRestSheet"><view class="sheet" catchtap="noop"><view class="sheet-head"><text class="sheet-title ellipsis">{{restEditName}}</text><text class="sheet-action" bindtap="closeRestSheet">完成</text></view><text class="sheet-label">组间休息</text><view class="opts-3">...</view><text class="sheet-label rest-label-2">换动作休息</text><view class="opts-3">...</view></view></view>` | 无 | **整层缺失**。点遮罩关闭、点面板内 `catchtap="noop"` 不透传、标题 `restEditName` = 动作名、右上「完成」——全部无对应实现 | 是 | P1 |
| 3-8 | 休息档位取值 | `index.js`：`const SMALL_REST_OPTS = [30, 45, 60, 75, 90, 120];` / `const BIG_REST_OPTS = [60, 90, 120, 150, 180, 210];`；选中态 `class="opt num {{restEditSmall === item ? 'on' : ''}}"` | `FitnessRest.kt:39` `val PRESETS: List<Int> = listOf(30, 45, 60, 75, 90, 120, 150, 180, 210)` —— 两档**合并成一个 9 项列表** | 原版 6+6 两档分开（换动作休息的下限是 60）；我们合并后无「小休/大休」区分，且 `transRestSec` 字段都没有 | 是 | P1 |
| 3-9 | 休息值写回 | `index.js pickSmallRest`：`this.items[i].restSec = val; this.setData({ restEditSmall: val }); this.markDirty();`；`pickBigRest` 同理写 `transRestSec` | 无入口 | 缺失 | 是 | P1 |
| 3-10 | 选择器弹层 | `index.wxml`（template-edit）：`<exercise-picker show="{{showPicker}}" bind:confirm="onPicked" bind:close="closePicker" />`；`components/exercise-picker/index.wxml`：`<text class="sheet-action" bindtap="onClose">取消</text>` + 多选 `<view class="check {{item.checked ? 'on' : ''}}">` + 底部 `{{count > 0 ? '添加 ' + count + ' 个动作' : '选择动作'}}` | `FitnessPlanEditScreen.kt:132-134` `ModalBottomSheet`；`ExercisePickerSheet.kt` 单选（点行即 `onPick`，无勾选态、无底部确认按钮） | 原版**多选一次加多个**（`onToggle` 维护 `this.picked` 顺序数组），我们点一行加一行、加完即关。原版还支持「搜索无结果时用关键词新建动作」（`creatable` + `onCreate`） | 是 | P1 |
| 3-11 | 上移 / 下移 | 见 3-5 的 `actions.push({ text: '上移', run: () => this.move(i, i - 1) })` | `FitnessPlanEditViewModel.kt` 无 move/swap 方法；页面无拖拽、无按钮 | **无法调整动作顺序** | 是 | P1 |
| 3-12 | **保存校验** | `index.js save()`：`if (!this.data.name.trim()) { toast('先填计划名称'); return; } if (this.items.length === 0) { toast('先添加动作'); return; }` —— **两条独立校验，各自 toast** | `FitnessPlanEditViewModel.kt:31` `val canSave: Boolean get() = name.isNotBlank() && items.isNotEmpty()`；`FitnessPlanEditScreen.kt:85` `if (ui.canSave) viewModel.save(onBack) else showNameError = true` | **第二条校验（空动作）没有任何提示**：动作清单为空时保存按钮是灰的，用户点下去完全无反应。原版会 toast「先添加动作」 | 是 | P1 |
| 3-13 | **未保存离开提醒** | `index.js markDirty`：`wx.enableAlertBeforeUnload({ message: '改动还没保存，确定离开吗？' });`；`clearDirty`：`wx.disableAlertBeforeUnload();`（`save`/`remove` 成功后调用） | `grep "enableAlertBeforeUnload\|BackHandler"` 在 `app/src/main/java/com/palmnote/ui/fitness` **0 命中** | 改了一半按返回 → **静默丢失全部编辑**。原版有系统级拦截 | 是 | **P0** |
| 3-14 | 删除确认 | `index.js remove()`：`const ok = await confirm({ title: '删除这套计划？', content: '之前的训练记录不受影响。', confirmText: '删除' }); if (!ok) return; storage.deleteTemplate(this.data.id); this.clearDirty(); wx.navigateBack();` | `FitnessPlanEditScreen.kt:135-151` `AlertDialog(title = fitness_plan_delete, text = fitness_plan_delete_confirm, confirmButton = 删除(error 色), dismissButton = 取消)` | 结构一致。文案见 §4-5 | 否 | — |
| 3-15 | 删除入口位置 | `index.wxml`：`<view wx:if="{{id}}" class="foot-link tap-fx" bindtap="remove" hover-class="pressed" hover-stay-time="80">删除计划</view>` —— **页面最底部文字链**；`app.wxss .foot-link { padding: 64rpx 0 32rpx; text-align: center; color: var(--ink-2); }` | `FitnessPlanEditScreen.kt:252-261` 顶栏右侧 `Icon(Icons.Outlined.Delete, tint = error)`，仅 `!isNew` 时出现 | 位置与形态都不同：原版底部低调文字链（不易误触），我们顶栏红色垃圾桶（高识别、也高误触）。条件一致（都只在编辑态出现） | 是（至少评估误触） | P2 |
| 3-16 | 底部操作栏 | `index.wxml`：`<view class="dock-space"></view><view class="dock"><view class="btn ghost" bindtap="openPicker" ...>添加动作</view><view class="btn" bindtap="save" ...>保存</view></view>`；`app.wxss .dock { position: fixed; left:0; right:0; bottom:0; z-index:10; display:flex; gap:16rpx; padding:16rpx 32rpx calc(16rpx + env(safe-area-inset-bottom)); }`、`.dock-space { height: calc(164rpx + env(safe-area-inset-bottom)); }` | `FitnessPlanEditScreen.kt:91-99` `ExtendedFloatingActionButton(添加动作)` + 顶栏 `TextButton(保存)`；`contentPadding bottom = FitnessSize.fabClearance`（`FitnessTokens.kt:159` = 160.dp） | 原版双按钮等宽固定底栏（`flex:1` 各占一半），我们是右下 FAB + 顶栏文字。净空 164rpx=82dp vs 我们 160dp（偏保守）。功能等价，但「保存」从拇指可达区移到屏幕顶部 | 否（设计取舍） | P2 |
| 3-17 | 保存成功反馈 | `index.js save()`：`storage.saveTemplate({...}); this.clearDirty(); wx.navigateBack();` —— 直接返回，无 toast | `FitnessPlanEditViewModel.kt:157-174` `repository.saveTemplate(...); onSaved()` —— 直接返回 | 一致（都无成功提示；`strings.xml:2315 fitness_plan_saved`「已保存」在本页未被引用） | 否 | — |
| 3-18 | 新建 vs 编辑标题 | `index.js onLoad`：`wx.setNavigationBarTitle({ title: tpl ? '编辑计划' : '新建计划' });` | `FitnessPlanEditScreen.kt:236-242` `stringResource(if (isNew) fitness_plan_new else fitness_plan_edit_title)` | 一致（新建计划 / 编辑计划） | 否 | — |
| 3-19 | 主题刷新时机 | `index.js onShow`：`this.setData({ themeStyle: getThemeStyle(storage.getProfile().theme) });` —— 每次显示重算 | Compose 由 `MaterialTheme` 全局驱动，无 per-page 主题字符串 | 实现机制不同，结果等价 | 否 | — |
| 3-20 | 新行入场动效 | `index.wxss`：`/* 新加的动作淡入 */ .item { animation: fadeUp 0.26s var(--ease-out) both; }`；`app.wxss @keyframes fadeUp { from { opacity: 0; transform: translateY(16rpx); } to { opacity: 1; transform: translateY(0); } }` | `FitnessPlanEditScreen.kt` 无 `animateItem` / `AnimatedVisibility` | 新增动作无淡入，列表插入是硬切 | 否 | P2 |

## 4. 空态与提示文案（原版有几种列几种，不合并）

| # | 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|---|
| 4-1 | 页面空态（动作清单为空） | `index.wxml`：`<view wx:if="{{items.length === 0}}" class="empty">还没有动作</view>`；`app.wxss .empty { padding: 120rpx 0; text-align: center; color: var(--ink-3); }` —— **5 个字，居中，无按钮** | `FitnessPlanEditScreen.kt:203-213` `ModuleCard { Text(fitness_plan_item_empty, bodySmall, onSurfaceVariant) }`；`strings.xml:2313` = 「还没有动作，点下面添加」 | 文案 5 字 → 11 字；形态从「居中纯文本、上下各留 120rpx」变成「卡片内小字」。原版没有任何引导按钮 | 是（对齐文案/形态） | P2 |
| 4-2 | 保存校验提示 1（名称为空） | `index.js save()`：`toast('先填计划名称');`；`utils/ui.js toast`：`wx.showToast({ title, icon: 'none', duration = 1800 });` —— **即时浮层，1.8s 自动消失，不阻断** | `FitnessPlanEditScreen.kt:152-163` `AlertDialog(title = fitness_plan_edit_title, text = fitness_plan_name_required「先给计划起个名字」, confirmButton = 知道了)` | 原版是 toast，我们是**需要点「知道了」的模态弹窗**（多一次点击、多一层打断）。文案也不同 | 是 | P2 |
| 4-3 | 保存校验提示 2（无动作） | `index.js save()`：`if (this.items.length === 0) { toast('先添加动作'); return; }` | 无对应文案；`canSave` 为 false 时按钮禁用（`FitnessPlanEditScreen.kt:262` `enabled = canSave`，文字色 `outline`） | **完全缺失**：用户只看到一个灰按钮，没有任何解释 | 是 | P1 |
| 4-4 | 选择器空态 · 收藏 | `components/exercise-picker/index.wxml`：`<view wx:if="{{list.length === 0 && !creatable}}" class="empty">{{cat === 'fav' ? '还没有收藏的动作' : '没有动作'}}</view>` | `ExercisePickerSheet.kt:163-172` 单一 `fitness_search_empty`；`strings.xml:2298` = 「没有匹配的动作」 | 原版**两种**（收藏页 / 分类页），我们**一种**且只在 `results.isEmpty()` 时出。本地收藏组为空时整组不渲染（`ExercisePickerSheet.kt:101` `if (favGroup.isNotEmpty()`），因此永远看不到「还没有收藏的动作」 | 是 | P2 |
| 4-5 | 删除确认文案 | `index.js remove()`：`title: '删除这套计划？', content: '之前的训练记录不受影响。'` | `strings.xml:2317` `fitness_plan_delete` = 「删除计划」（title）；`strings.xml:2318` `fitness_plan_delete_confirm` = 「删除后这份计划不再出现在列表里。已经练过的记录会保留。」 | 语义一致（都强调历史记录不受影响）；原版标题带问号、更短。我们正文 30 字偏长 | 否（措辞） | P2 |
| 4-6 | 选择器主按钮文案 | `components/exercise-picker/index.wxml`：`{{count > 0 ? '添加 ' + count + ' 个动作' : '选择动作'}}` | `ExercisePickerSheet.kt` 无底部按钮；`strings.xml:2272 fitness_add_exercise_title` = 「选择动作」（仅作标题） | 因单选而自然消失，但「已选 N 个」的反馈也没有 | 是（随 3-10） | P2 |

> 原版本页空态总数：**页面内 1 种**（`还没有动作`）+ **即时提示 2 种**（`先填计划名称` / `先添加动作`）+ **选择器 2 种**（`还没有收藏的动作` / `没有动作`）。本地对应 1 + 1（弹窗，非 toast）+ 0 + 1（`没有匹配的动作`）。

## 5. 图标形状与语义

| # | 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|---|
| 5-1 | **条目「更多」图标** | `index.wxml`：`<view class="ic i i-more" />`；`app.wxss .i-more` 的 SVG：`<circle cx="5" cy="12" r="1.2"/><circle cx="12" cy="12" r="1.2"/><circle cx="19" cy="12" r="1.2"/>` —— **横向三点**，色 `background-color: var(--ink-2)`（#666） | `FitnessPlanEditScreen.kt:349-356` `Icons.Filled.Close`（**X 叉**），`tint = MaterialTheme.colorScheme.outline` | 形状与语义都不同：三点 =「打开菜单（4 个操作）」，X 叉 =「立即删除」。用户看到 X 会以为「关闭/取消」，实际是删除 | 是 | P1 |
| 5-2 | 训练日行的指示符 | `index.wxml`：`<view class="chev i i-chevron-right" />`；`app.wxss .i-chevron-right { background-color: var(--ink-4); }`（#c8c8c8）→ 浅灰右箭头，表示「可进下一层」 | 无该行 | 随 1-6 缺失 | 是（随 1-6） | P1 |
| 5-3 | 删除图标 | 原版**无图标**，纯文字 `删除计划`（`.foot-link`，色 `var(--ink-2)`） | `Icons.Outlined.Delete`，`tint = MaterialTheme.colorScheme.error` | 图标化 + 红色告警色；原版刻意做得不显眼 | 是（评估） | P2 |
| 5-4 | 添加动作图标 | 原版 `.btn.ghost` 纯文字「添加动作」，无图标 | `androidx.compose.material3.ExtendedFloatingActionButton(icon = { Icon(Icons.Filled.Add, null) })` | 我们多一个「+」；`contentDescription = null`（FAB 有文字标签，可接受） | 否（设计取舍） | — |
| 5-5 | 图标尺寸 | `app.wxss .ic { width: 40rpx; height: 40rpx; flex-shrink: 0; }` = 20dp；`.chev { width: 28rpx; height: 28rpx; }` = 14dp | `FitnessTokens.kt:43` `FitnessIcon.action = 20.dp`（用于删除、移除、星标） | 「更多」图标 20dp 一致；chevron 14dp 因 1-6 缺失而无从体现 | 否 | — |
| 5-6 | 图标着色规则 | `app.wxss`：`.i-more` → `var(--ink-2)`（#666）；`.i-chevron-right` → `var(--ink-4)`（#c8c8c8）；`.i-close` → `var(--ink-3)`（#a3a3a3） | 移除图标 `tint = MaterialTheme.colorScheme.outline`；删除图标 `error` | 原版三档灰（`ink-2/3/4`）刻意分层；我们用 `outline`/`error`，与 `ink-3` 的对应关系**未能确认** | 否 | P2 |

## 6. 文案行数与截断规则

| # | 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|---|
| 6-1 | 动作名单行省略 | `index.wxml`：`<text class="item-name ellipsis">{{item.name}}</text>`；`index.wxss .item-name { display: block; font-size: 32rpx; }`；`app.wxss .ellipsis { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }` | `FitnessPlanEditScreen.kt:336-342` `Text(item.exerciseName, maxLines = 1, overflow = TextOverflow.Ellipsis)` | **一致**（单行 + 省略号）。字号原版 32rpx = 16sp，我们 `titleSmall`（具体 sp **未能确认**） | 否 | P2 |
| 6-2 | 副标题行（我们新增的） | 原版条目**没有第二行文字**，只有 `item-nums` 一行数字 | `FitnessPlanEditScreen.kt:343-347` `Text(FitnessExercises.find(...)?.equipment.orEmpty(), fontSize = TypeScale.chip)` —— **无 maxLines、无 overflow** | 本地增补行，但未限行：`equipment` 偏长（或动作失效时为空串留白）会换行把卡片撑高；原版该位置是固定行高 | 是（补 `maxLines = 1`） | P2 |
| 6-3 | 弹层标题截断 | `index.wxml`：`<text class="sheet-title ellipsis">{{restEditName}}</text>` —— 动作名过长时省略 | 无该弹层 | 随 3-7 缺失 | 是（随 3-7） | P2 |
| 6-4 | 选择器行名截断 | `components/exercise-picker/index.wxml`：`<text class="p-name ellipsis">{{item.name}}</text><text class="meta ellipsis">{{item.sub}}</text>` —— **两行都省略** | `ExercisePickerSheet.kt:230-237` 名称 `maxLines = 1, Ellipsis`；`253-257` `Text(exercise.target)` **无 maxLines**；器械 247-251 也无 maxLines | 名称一致；我们多出的 `target` / `equipment` 两段文字都不截断 | 是 | P2 |
| 6-5 | 数字与文本的行内排布 | `index.wxml`：`<view class="item-nums"><view class="n-input num tap-fx" ...>{{item.sets}}</view><text class="n-unit">组</text><text class="n-x">×</text>...` —— 一行「[组数] 组 × [次数] 次 [重量] kg」；`index.wxss .n-x { margin: 0 16rpx; color: var(--ink-3); }` | `FitnessPlanEditScreen.kt:359-382` 两个 `Stepper` 等宽并排，各带 label（组数 / 次数 / 秒数） | 原版是「值 + 单位」的算式串（`3 组 × 10 次`），我们是「标签 + −值+」的控件组。可读性取舍，但原版那串**一屏一行的密度**我们做不到（一行两个 Stepper 占两倍高） | 否（设计取舍） | P2 |
| 6-6 | 名称输入框占位 | `index.wxml`：`placeholder="计划名称"` / `placeholder="备注（选填）"`；`index.wxss .name { height: 76rpx; margin-top: 24rpx; font-size: 40rpx; font-weight: 600; }`、`.desc { height: 64rpx; color: var(--ink-2); }` | `FitnessPlanEditScreen.kt:289-307`：上方独立 `FieldLabel`（「计划名称」/「一句话说明」）+ `OutlinedTextField` 的 placeholder（「例如 推 · 胸肩三头」/「例如 上胸 · 胸大肌 · 肩中束」） | 原版无 label、只有 placeholder；字号 40rpx=20sp 加粗（标题感）。我们 label + 输入框两层，占位改成例文。`strings.xml:2306` 用「一句话说明」而非「备注（选填）」 | 否（设计取舍，`FitnessPlanEditScreen.kt:273-280` 注释已说明为何不用浮动 label） | P2 |

## 7. 图片加载失败回落

| # | 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|---|
| 7-1 | 编辑页本体是否有图片 | `index.wxml` 全文**无 `<image>` 标签**（只有 input / view / text / picker / exercise-picker / num-pad） | `FitnessPlanEditScreen.kt` 全文无 `Image` / `painterResource` / `AsyncImage` | 一致：两边编辑页都没有图片，**本页无回落需求** | 否 | — |
| 7-2 | 选择器里的海报图 | `components/exercise-picker/index.wxml`：`<view class="p-thumb"><image wx:if="{{item.posterUrl}}" class="p-img" src="{{item.posterUrl}}" mode="aspectFill" lazy-load data-index="{{index}}" binderror="onPosterErr" /><view wx:else class="p-part"><view class="part-ic i i-part-{{item.part}}" /></view></view>` | `ExercisePickerSheet.kt` 全文（284 行）无 `Image` composable，行首**没有缩略图**（`ExerciseRow` 217-263 只有 Text + IconButton + Divider） | 回落机制（海报 → 部位剪影）整条链没有对象；我们选择器是纯文本行 | 是（若补缩略图则必须同时补回落） | P2 |
| 7-3 | 加载失败的处理方式 | `components/exercise-picker/index.js onPosterErr`：`const index = e.currentTarget.dataset.index; if (index !== undefined) { this.setData({ [`list[${index}].posterUrl`]: '' }); }`（原文为模板字符串 `list[${index}].posterUrl`）—— **把 src 置空，让 wx:if 切到部位剪影分支** | 无对应 | 原版是「失败即降级为部位图标」，不是占位图 | 是（随 7-2） | P2 |

## 8. 按钮点击区与无障碍

| # | 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|---|
| 8-1 | 条目「更多」点击区 | `index.wxss .item-more { width: 72rpx; height: 72rpx; margin-right: -16rpx; flex-shrink: 0; display: flex; align-items: center; justify-content: center; }` = **36×36dp**（负右边距把热区推近屏幕边缘） | `IconButton`（M3 默认最小 48dp 触摸目标），`Icon.size(FitnessIcon.action)` = 20dp | 我们的热区更大（48dp vs 36dp），达标；原版 36dp 略低于 48dp 建议值 | 否（我们更好） | — |
| 8-2 | 数值格点击区 | `index.wxss .n-input { width: 96rpx; height: 64rpx; border-radius: var(--r-sm); background: var(--fill); ... }` = **48×32dp** 可点矩形；`.n-weight { width: 120rpx; margin-left: 32rpx; }` = 60dp 宽 | `Stepper` 的 ± 是 `IconButton`（48dp 热区），中间数值 `Text` **不可点** | 热区达标但**可点对象不同**：原版点「值」弹键盘，我们只能点 ± | 是（随 3-1） | P1 |
| 8-3 | 底部主按钮高度 | `app.wxss .btn { flex: 1; height: 96rpx; border-radius: var(--r-ctl); ... }` = **48dp** | `TextButton(保存)`（M3 默认 40dp 高）；`ExtendedFloatingActionButton`（56dp） | 顶栏保存按钮 40dp < 原版 48dp。屏幕顶部 + 较矮，漏点概率更高 | 是（评估） | P2 |
| 8-4 | 弹层「完成/取消」点击区 | `app.wxss .sheet-action { color: var(--ink-2); padding: 16rpx 0 16rpx 32rpx; }` —— 仅左右/上下内边距，高度由 `line-height: 1.5` × 28rpx 撑出（约 42rpx ≈ 21dp，**偏小**） | 无该弹层 | 原版此处点击区偏小（真实缺陷）；若后续实现不应照抄 | 否（不要照抄） | — |
| 8-5 | 无障碍标签 | `index.wxml` 全文无 `aria-label` / `role` / `aria-hidden` | 有：`fitness_back`、`fitness_plan_delete`、`fitness_plan_delete_item`（`FitnessPlanEditScreen.kt:246/256/352`）、`fitness_search_clear`、`fitness_favorite_toggle`（`ExercisePickerSheet.kt:204/242`） | 我们**优于**原版。但 `Stepper` 的 ± 是 `Text("−")` / `Text("+")` 无 `contentDescription`（`FitnessPlanEditScreen.kt:407-418`），读屏会念成裸符号，且**不报告这是哪个字段** | 是（补语义） | P2 |
| 8-6 | 状态变化是否播报 | `index.js` 无 `wx.announce` 之类 | 无 `semantics { liveRegion = ... }` | 一致（都缺）。增删动作后读屏无提示 | 否 | P2 |

## 9. 原版缺陷清单（不照抄）

| # | 缺陷 | 证据（原文） | 说明 | 是否照抄 |
|---|---|---|---|---|
| 9-1 | **拉伸动作的默认休息值不在任何可选档位里** | `utils/config.js`：`if (meta.cat === 'stretch') return { restSec: 15, transRestSec: 25 };`；`pages/template-edit/index.js`：`const SMALL_REST_OPTS = [30, 45, 60, 75, 90, 120];` / `const BIG_REST_OPTS = [60, 90, 120, 150, 180, 210];` | 拉伸动作的 `restSec=15`、`transRestSec=25` **都不在档位数组里**，因此打开休息弹层时 `{{restEditSmall === item ? 'on' : ''}}` 全部为假，**一个选中态都没有**；用户也只能从 30 秒起往上选，选完就再也回不到 15。这是原版真实的取值冲突 | 否。本地 `FitnessRest.PRESETS`（`FitnessRest.kt:39`）从 30 起，同样缺 15 —— 若补休息面板应把 15/25 纳入或改三段式 |
| 9-2 | `sheetOut` 未在 `data` 中声明 | `index.wxml`：`class="sheet-mask {{sheetOut ? 'out' : ''}}"`；`index.js data: { themeStyle, id, name, desc, weekday, dowOptions, items, showPicker, pad, showRestSheet, restEditIdx, restEditName, restEditSmall, restEditBig, smallRestOpts, bigRestOpts }` —— **无 sheetOut** | 首次渲染时 `sheetOut` 为 `undefined`（falsy），靠 `utils/ui.js closeSheet` 的 `page.setData({ sheetOut: true })` 才存在。功能上能跑（undefined 走 else 分支），但属隐式状态 | 否（本地用 M3 sheet 的 hide()） |
| 9-3 | `openPad` 对动作库缺失的条目会抛异常 | `index.js openPad`：`const it = this.items[i]; const meta = this.exMap[it.exerciseId]; ... const pad = padFor(field, meta, view[f], meta.name);` —— `meta.name` 无空值保护（`padFor` 内部对 `meta` 有 `(meta && meta.equip) \|\| ''` 的保护，但**调用点先解引用了 meta.name**） | `onLoad` 已 filter 掉失效动作，但若页面停留期间用户在别处删掉自建动作，再点该行的数字就 TypeError。不可达概率低但非零 | 否（本地 Stepper 只改 Int，不查动作库） |
| 9-4 | `saveTemplate` 会静默改写空名称 | `utils/storage.js saveTemplate`：`name: (tpl.name \|\| '').trim() \|\| '未命名计划',` | 页面 `save()` 已用 toast 挡住空名，这层回落正常路径不可达；从别处调用会得到「未命名计划」。属**冗余防御**，不是 bug | 否（本地 canSave 直接禁用按钮） |
| 9-5 | （**核实否**）`utils/storage.js` 导出了未定义的 `getNextPlannedInfo` | 实测该文件：**第 436 行** `function getNextPlannedInfo(fromDateStr) {`，**第 2014 行** `getNextPlannedInfo,` 在 `module.exports` 内。全文出现 2 次，定义与导出**都在** | **任务单里「导出未定义函数」的已知实例不成立**，不为凑结论而写。若别处仍沿用此说法，应据本条更正 | 否（无需处理） |
| 9-6 | `move()` 的 `to` 在 splice 前计算（逐例验算后**不构成缺陷**） | `index.js openItemMenu`：`actions.push({ text: '上移', run: () => this.move(i, i - 1) }); actions.push({ text: '下移', run: () => this.move(i, i + 1) });`；`move(from, to)`：`const [it] = this.items.splice(from, 1); this.items.splice(to, 0, it);` | `[A,B,C]` 执行 `move(0,1)` → `splice(0,1)` 得 `[B,C]` → `splice(1,0,A)` 得 `[B,A,C]`，**正确**；`move(2,1)` → `splice(2,1)` 得 `[A,B]` → `splice(1,0,C)` 得 `[A,C,B]`，**也正确**。仅记录为「易误读的写法」 | 否 |

## 10. 三条「本地增补，不建议回退」

1. **动作名/部位快照**（`Fitness.kt:72-74`）：原版靠 `exMap` 现查，动作被删后历史计划会显示空白；我们落库快照，历史可读（代价见 1-10）。
2. **动作选择器搜索多匹配器械**（`FitnessExercises.kt:54` `it.equipment.contains(q, ignoreCase = true)`）：原版只匹配 `name / en / target`。
3. **全部图标的 contentDescription**（`FitnessPlanEditScreen.kt:246/256/352` 等）：原版小程序端零 a11y 标注。

---

**未确认项（不编数值）**
- 本地 `titleSmall` / `bodySmall` / `labelSmall` 的实际 sp 值：定义在 `com.palmnote.ui.theme` 的类型阶梯文件里，本次未逐行读到，故 6-1 只写「未能确认」。
- `Icons.Outlined.Delete` 的视觉字重与原版 `.i-close` `stroke-width: 1.6` 描边的对应关系。
- 原版 `.item-more` 的 36dp 是否因 `margin-right: -16rpx` 实际只有 28dp 可点：负边距作用于布局而非点击区域，判定为仍 36dp，但**未在真机验证**。
