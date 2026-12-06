# 对照审计：计划向导 ↔ 原版 `pages/plan-wizard/index`

**审计对象**
- 原版：`vastxie/OpenFitLog@main` → `pages/plan-wizard/index.js`（343 行）/ `.wxml`（234 行）/ `.wxss`（219 行）
- 追读依赖：`data/default-templates.js`（`getSplitSpec` / `normalizePrefs` / `buildWeeklyPlan` / `enrichPlanItem` / `estimateInitialWeight` / `GYM_POOL` / `STRETCH_PACKS`）、`utils/storage.js`（`applyGeneratedPlan` / `estimateTemplateMinutes` / `formatPlanItem`）、`utils/config.js`（`getDefaultRests` / `getPartIcon`）、`app.wxss`（`.opt` / `.opts-2/3/4` / `.check` / `.btn` / `.dock`）、`components/num-pad/*`
- 本地实现：`FitnessWizardScreen.kt`（514 行）、`FitnessWizardViewModel.kt`（158 行）、`core/.../domain/util/FitnessWizard.kt`（288 行）、`core/.../domain/util/FitnessPlans.kt`
- 版本核对：`web_fetch` 实时拉 `raw.githubusercontent.com/vastxie/OpenFitLog/main/pages/plan-wizard/index.{js,wxml}`（均 HTTP 200，344 / 235 行），与本地审计副本一致（差 1 行末尾空行）

**结论摘要：26 项差异。P0 3 项、P1 7 项、P2 8 项、需评估/需补 3 项、不改 5 项。原版缺陷 4 条。**

---

## 一、步骤数量与顺序（结构性差异）

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 总步数 | `index.js:73` `const TOTAL_STEPS = 7;`；`index.wxml:7` `{{step}} / {{totalSteps}}` | `FitnessWizardScreen.kt:477` `private const val STEP_COUNT = 6f`；`FitnessWizardViewModel.kt:37` `const val LAST_STEP = 5` | 原版 **7 步问答 + 生成中 + 结果**（三 phase）；我们 **5 步问答 + 预览**，无生成中态 | 需评估 | P2 |
| 步骤内容与顺序 | `index.wxml:12/31/54/69/96/124/138` 依次：①基本情况(性别+年龄) ②身体数据(身高/体重/目标体重) ③训练目标 ④训练基础(经验+俯卧撑) ⑤在哪练(+器材) ⑥每周哪几天 ⑦侧重与时长 | `FitnessWizardScreen.kt:113-125` 依次：`0` 天数 → `1` 目标 → `2` 经验 → `3` 场地 → `4` 身体数据(性别+俯卧撑+时长) → `5` 预览 | 顺序与分组都不同：原版先问身体数据再问目标；我们把性别/俯卧撑/时长合并到第 5 步 | 需评估 | P2 |
| **选星期 vs 选天数** | `index.wxml:124-136` 第 6 步「每周哪几天练」：`<view class="opts-4 days">` 七个可点 chip `data-dow="{{item.dow}}"` `bindtap="toggleDay"`；`index.js:217-233` `toggleDay` 直接增删 `form.weekdays` 数组 | `FitnessWizardScreen.kt:142-155` `DaysOptions`：`for (n in 1..7) ChoiceChip(... onClick = { viewModel.setDays(n) })`；`FitnessWizard.kt:102-110` `defaultWeekdays(daysPerWeek)` 自动铺开 | **架构级差异**：原版让用户**直接勾具体星期几**（可自由乱序）；我们只让选**天数**，星期由 `defaultWeekdays` 写死映射（3 天恒为周一/三/五） | 需改 | **P1** |
| 至少选一天校验 | `index.js:222-225` `if (list.length <= 1) { toast('至少选一天'); return; }` | `ChoiceChip` 单选，`setDays(n)` 恒为 1–7 之一 | 我们结构上不需要该校验 | 否 | — |

## 二、数据字段与来源

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 表单默认值与预填 | `index.js:123-139` `onLoad`：`const curWeight = prefs.weightKg \|\| (logs[0] ? logs[0].weightKg : '');` 再 `Object.assign({}, prefs, {...})` —— 从 profile / planPrefs / 最近体重三处预填 | `FitnessWizardViewModel.kt:56` `MutableStateFlow(WizardUiState())`，`answers = FitnessWizard.Answers()` 全默认值 | **我们完全不做预填**，每次从硬默认值开始 | 需改 | **P1** |
| 答案持久化 | `storage.js:480` `const profilePatch = { planPrefs: prefs, gender: prefs.gender };` + `481-483` 写入 age / heightCm / targetWeightKg | `FitnessWizardViewModel.kt:129` 只 `repository.setExperienced(...)` | **我们把答案丢弃**：只写一个布尔，天数/目标/场地/器材/时长/俯卧撑全部不落库 | 需改 | **P1** |
| 身高字段 | `index.js:9` `heightCm: { label: '身高', unit: 'cm', min: 100, max: 230, decimals: 1 }`；`index.wxml:36-40` | 全仓 `heightCm` in `*.kt` = **0 命中** | 完全没有身高（与体重页审计同一结论） | 需补 | P1 |
| 年龄字段 | `index.js:8` `age: { label: '年龄', unit: '岁', min: 10, max: 95, decimals: 0 }`；`index.wxml:23-27` | `FitnessWizard.kt:32` `val age: Int = 28`；`FitnessWizardViewModel.kt:71` `fun setAge(age: Int)` 已实现；但 `FitnessWizardScreen.kt` grep `age` = **0 处 UI 引用** | **死接口**：`setAge` 全仓 0 处调用。`ageFactor`（40+/50+ 下调）因此永远取默认 28 岁 | 需补 | **P1** |
| 目标选项 | `index.js:24-29` 四项：`hypertrophy` / `strength` / `fat_loss` / **`posture` 改善体态** | `FitnessWizard.kt:45-49` 三项 | 缺 `posture`。原版 `buildWeeklyPlan:701` 会 `maybePush(bp.extraBack \|\| bp.extraUpper)` 额外加背部动作 | 需评估 | P2 |
| 侧重点 focus | `index.js:58-63` `FOCUSES` 四项；`index.wxml:141-151` 第 7 步 | `FitnessWizard.kt` grep `focus` = **0 命中** | **完全缺失**。原版 `buildWeeklyPlan:700-703` 按 focus 追加专项动作 | 需评估 | P2 |
| 拉伸开关 withStretch | `index.js:110` `withStretch: true,`；`index.wxml:165-170` 可关闭的 `choice stretch` | `FitnessWizard.kt` 无该字段 | **缺失开关**，我们无条件挂拉伸（且挂了两次，见 §三） | 需改 | P1 |

## 三、算法等价性（`buildWeeklyPlan` ↔ `FitnessWizard.plan`）

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 天数 → 分化槽 | `default-templates.js:555-575` `getSplitSpec`：1=`full_a` / 2=`full_a,full_b` / 3=`pull,push,legs` / **4=`upper_a,lower_a,upper_b,lower_b`** / **5=`push,pull,legs,upper_a,lower_b`** / 6=推拉腿×2 / **7 含 `recovery`** | `FitnessWizard.kt:91-99` `splitFor`：4=`push,pull,legs,push` / 5=`push,pull,legs,push,pull` / 7=推拉腿×2+legs | 4/5/7 天不同：原版 4 天是**上肢/下肢分化**，我们重复推拉腿；原版 7 天有**独立拉伸恢复日**。`FitnessWizard.kt:88-90` 注释已声明是有意简化 | 需评估（已决策） | P2 |
| 分化摘要文案 | `getSplitSpec` 返回 `summary`（如 `'每周 4 练 · 上肢 / 下肢'`）；`index.js:322` `resultHeadline: getSplitSpec(prefs.weekdays.length).summary` | `FitnessWizardScreen.kt:394` `stringResource(R.string.fitness_wizard_preview_hint, ui.preview.size)` | **我们丢了分化名称**，用户看不到「上肢/下肢」还是「推拉腿」，只知道「有 4 天」 | 需改 | **P1** |
| 场地 → 动作池 | `default-templates.js:657-659` 三套**独立手写池**（`GYM_POOL` / `BODYWEIGHT_POOL` / `buildHomePool`） | `FitnessWizard.kt:172-191` `filterByPlace` 从同一份 `builtIns` 出发按 `equipment` 字段**过滤** | 实现路线不同，结果**不等价**；但我们的路线保证动作名与库一致 | 否（已决策） | — |
| 空池回落 | `buildWeeklyPlan` **无空池保护**：`const bp = pool[slotKey];` 若 slot 不在池里会抛 `Cannot read properties of undefined` | `FitnessWizard.kt:190` `return kept.ifEmpty { items.filter { it.durationSec > 0 } }` | 我们更稳 | 否 | — |
| 时长 → 组数 | `default-templates.js:636-640` `if (durationPref==='short') sets = Math.max(2, (sets\|\|3)-1); else if (durationPref==='long' && (sets\|\|3) < 4) sets = (sets\|\|3)+1;` | `FitnessWizard.kt:232-241` `applyDuration`：short→`maxOf(2, sets-1)`，long→`minOf(4, sets+1)` | **等价** | 否 | — |
| 时长 → 动作数 | `default-templates.js:687-689` `if (durationPref === 'short') { if (rawList.length > 3) rawList = rawList.slice(0, 3); }`——30 分钟**砍到 3 个动作** | `FitnessWizard.kt:232-241` 只改组数，**不截动作数** | **差异**：原版 30 分钟 = 3 动作 × 少一组；我们 = 全部动作 × 少一组。原版更贴近「30 分钟真的练得完」 | 需改 | **P1** |
| 目标 → 次数 | `default-templates.js:643-648` `if (item.weight !== 0) { if (goal==='strength' && reps<=10) reps = 8; else if (goal==='fat_loss' && reps>=10) reps = Math.min(15, reps+2); }` | `FitnessWizard.kt:257-263` 同规则 | **等价** | 否 | — |
| 目标 → 休息 | `utils/config.js:239-252` `getDefaultRests`：strength 复合 120 / 孤立 75；fat_loss 复合 60 / 孤立 45；默认复合 90 / 孤立 60（**绝对值表**） | `FitnessWizard.kt:247-254` `baseRest × 1.5`（strength）/ `× 0.7`（fat_loss）再 clamp（**倍率**） | **不等价**：力量目标下复合动作我们 120×1.5=**180s**，原版 **120s**，长约 50%。`FitnessRest.kt:9-12` 注释声明「不做目标相关分叉」，但 `applyGoal` 又做了倍率 —— 两处表述冲突 | 需改 | **P1** |
| 起始重量基准体重 | `default-templates.js:114` `const refBw = isFemale ? 54 : 70;` | `FitnessPlans.kt:100` `val refBw = if (profile.gender == Gender.FEMALE) 54f else 65f` | **男性基准不同：原版 70kg，我们 65kg**。`bwFactor = (userBw/refBw)^0.55`，分母更小 → 同一用户我们估的重量系统性**偏高约 4%** | 需改 | **P1** |
| 其余四因子 | `default-templates.js:118-129`：gender 女 0.54；`expMap {beginner:0.72, intermediate:1.0, advanced:1.25}`；`pushMap {0_5:0.82, 6_15:1.0, 16_30:1.12, 30_plus:1.22}`；`age>=50?0.85 : age>=40?0.93 : 1.0`；`strength 1.08 / fat_loss 0.9 / else 1.0` | `FitnessPlans.kt:99-114` 数值完全一致 | **逐项等价**。附注：`FitnessPlans.kt:103` 另有 `if (profile.experienced) 1.2f` 分支，原版无对应，但向导不写该字段，实际不触发 | 否 | — |
| **拉伸挂载次数** | `default-templates.js:705-707` `if (prefs.withStretch && bp.stretch && STRETCH_PACKS[bp.stretch]) { STRETCH_PACKS[bp.stretch].forEach((st) => rawList.push(cloneItem(st))); }` —— **只在末尾 push 一次** | `FitnessWizard.kt:155` `items = stretch + tuned + stretch` —— **前后各挂一次** | **我们的缺陷**：拉伸包被挂两遍。3 天计划每天多 2 条 × 2 组 × 30s，全周多 12 组无效拉伸；原版只有 6 组 | 需改 | **P0** |
| 同名分化命名 | `default-templates.js:709-714` `if (slotTotals[slotKey] > 1) { const tag = slotSeen[slotKey] === 1 ? 'A' : 'B'; planName = `${parts[0]} ${tag} · ${parts.slice(1).join(' · ')}`; }` | `FitnessWizardViewModel.kt:134-143` `name = if (count == 1) day.name else day.name + " " + count` | 原版用 **A/B 后缀**并插在名称与描述之间；我们用**数字后缀**直接拼在名尾（「推」「推 2」） | 需改 | P2 |
| 新计划写入策略 | `storage.js:461-478` `applyGeneratedPlan`：`existing.forEach(t => { if (t.generated) recordDeleted(...); else manual.push(t); })` 再 `nextList = [...generated, ...manual]`——**先删旧的自动生成计划、保留手建计划，再写新的** | `FitnessRepositoryImpl.kt:349-354` `createPlanBatch`：`val base = templateDao.maxSortOrder() ?: 0` 然后 `insertAll`——**只追加，不删旧的** | **重复生成会无限累积**：每点一次「生成计划」列表就多 N 份，旧的不会消失。原版是「替换」语义 | 需改 | **P0** |
| 向导体重 → 体重记录 | `storage.js:487-492` `if (prefs.weightKg && ... >= 25 && <= 250) { if (!logs.some(x => x.date === today)) addWeightLog({ date: today, weightKg: prefs.weightKg }); }` | 我们没有体重输入，也没有这条联动 | 缺失（随身高/体重字段一起） | 需补 | P1 |

## 四、交互行为

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 生成中动画 | `index.js:71` `GEN_STAGES = ['安排训练日', '挑选动作和组数', '估算起始重量']`；`74` `GEN_DURATION_MS = 2400`；`283-299` `setInterval(..., 80)` 推进 `genPct` 与三阶段；`index.wxml:181-194` 大号百分比 + 阶段清单 | 全仓 grep `generating\|phase\|genPct` in `fitness/*.kt` = **0 命中** | **完全没有生成中态**：点「生成计划」直接落库，界面停在预览页，`saving` 只换按钮文案（`FitnessWizardScreen.kt:508`） | 需评估 | P2 |
| 跳过按钮出现条件 | `index.js:175-181` `canSkip()`：step 1 时 `!f.age`；step 2 时 `!f.heightCm && !f.weightKg && !f.targetWeightKg`；其余 `false`——**动态**，填了就消失 | `FitnessWizardViewModel.kt:33` `val canSkip: Boolean get() = step == STEP_BASIC`；`:40` `STEP_BASIC = 4`——**静态** | **逻辑不同**：原版按「这一步的选填项是否全空」判断；我们固定第 5 步可跳，不管填没填。且我们这一步含必答项（性别/俯卧撑/时长） | 需改 | P1 |
| 上一步按钮 | `index.wxml:175` `<view wx:if="{{step > 1}}" class="btn ghost narrow" bindtap="prevStep">上一步</view>`；`app.wxss:234-236` `.btn.narrow { flex: 0 0 216rpx }` = 108dp | `FitnessWizardScreen.kt:484-513` `WizardBottomBar` **只有下一步/生成计划** | **缺失「上一步」**。我们的顶栏返回键是**退出向导**（`:89` `if (!viewModel.back()) onCancel()`），不是回上一步 | 需改 | **P1** |
| 生成后按钮 | `index.wxml:216-219` 结果页「重选条件」(`restartWizard`) + 「就用这套」(`confirmApply`) | `FitnessWizardScreen.kt:499-512` 预览页只有一个「生成计划」 | 原版是**预览→确认**两步（生成已在 result 前完成，`confirmApply` 只落库）；我们点一下即生成并落库，无「重选条件」 | 需改 | P1 |
| 步骤切换滚动复位 | `index.js:255` `wx.pageScrollTo({ scrollTop: 0, duration: 0 });`；`:325` 结果页同 | 无（`LazyColumn` 无 `rememberLazyListState`） | 切到下一步时可能停在上一屏滚动位置 | 需改 | P2 |
| 数据输入方式 | `index.wxml:223-233` `<num-pad>` 内置数字键盘，`min`/`max`/`decimals` 由 `EDIT_FIELDS` 逐项传（`index.js:7-12`） | 无数字输入（性别/俯卧撑/时长全是选项行） | 少了 4 个数字输入项（年龄/身高/体重/目标体重） | 需补（随字段） | P1 |
| 器材多选下限 | `index.js:205-208` `if (list.length <= 1) { toast('至少勾选一件器材，没器材可选「徒手训练」'); return; }`——**阻止**并引导 | `FitnessWizardViewModel.kt:88-94` `val safe = next.ifEmpty { setOf(HomeEquipment.DUMBBELL) }`——**静默回落** | 行为不同：原版解释为什么不能取消；我们静默改选为哑铃，用户会以为勾选失灵 | 需改 | P2 |
| 长按 | 原版 plan-wizard 全文**无 `bindlongpress`** | 无 | 一致 | 否 | — |
| 滑动 | 原版**无滑块/滑动选择**（全部点击） | 无 | 一致 | 否 | — |

## 五、空态文案（原版共 0 种）

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 空态 | `index.wxml` 全文无 `wx:if="...length === 0"` 类空态；`buildWeeklyPlan` 至少返回 `prefs.weekdays.length` 个模板（`default-templates.js:668`），而 `normalizePrefs:612` 保证 `days.length > 0 ? days : [1,3,5]`——结构上不可能为空 | `FitnessWizardViewModel.kt:125` `if (current.saving \|\| current.preview.isEmpty()) return`——预览为空时生成被**静默拦截** | 我们的 `preview` 也可能为空，此时点「生成计划」**按钮没反应也不报错**，是死交互 | 需改 | P2 |

## 六、图标形状与语义

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| **结果页动作清单与部位图标** | `index.wxml:201-213` `<view class="res" wx:for="{{previewDays}}">` 内嵌 `<view class="res-item" wx:for="{{item.samples}}">` → `<view class="part res-part"><view class="part-ic i i-part-{{sp.part}}" /></view>`；`index.wxss:188-192` `.res-part { width: 36px; height: 36px; margin-right: 20rpx; }`（**px 非 rpx**） | `FitnessWizardScreen.kt:402-433` `PreviewDayCard` 只有星期圆点 + 名称 + 副标题，**没有任何动作行** | **我们完全没有动作清单**。原版逐条列出（部位图标 + 动作名 + `formatPlanItem` 的「3 组 × 10 次」） | 需改 | **P0** |
| 勾选态图标 | `index.wxml:62-64` `<view class="check {{... ? 'on' : ''}}"><view wx:if="..." class="check-ic i i-check" /></view>`；`app.wxss:327-337` `.check { width: 48rpx; height: 48rpx; border: 3rpx solid; border-radius: 50%; }` = 24dp 圆 + 1.5dp 描边 | `FitnessWizardScreen.kt:251-258` `SelectionDot`：`Modifier.size(FitnessIcon.action)`(20dp) + `CircleShape` + 实心背景，**无对勾** | 两点差异：①圆 20dp vs 24dp；②原版选中时圆内出现**对勾**（`.i-check` mask SVG），我们只是变实心 | 需改 | P2 |
| 进度条轨道 | `index.wxss:6-9` `.track { height: 4rpx; }` = **2dp**；`:16-20` `.track-fill { transition: width 0.36s }` | `FitnessWizardScreen.kt:452` `Modifier.height(FitnessSize.progress)` = 4dp | 高 2 倍。`FitnessSize.progress` KDoc 已写明「原版 4rpx=2dp，取 4dp 有意偏离」 | 否（已决策） | — |
| 箭头图标 | `index.wxml:26/39/44/49/69` 数字行右侧 `.chev.i.i-chevron-right`（`app.wxss:563-567` mask SVG `M9 5l7 7-7 7`，`28rpx`=14dp） | 无（我们没有数字行） | 随字段缺失 | 需补 | P1 |

## 七、文案行数与截断规则

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 计划名截断 | `index.wxml:203` `<text class="res-name ellipsis">{{item.name}}</text>`；`app.wxss:145-149` `.ellipsis { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }` | `FitnessWizardScreen.kt:417-422` `maxLines = 1, overflow = TextOverflow.Ellipsis` | **一致** | 否 | — |
| 动作名截断 | `index.wxml:209` `<text class="res-item-name ellipsis">{{sp.name}}</text>` | 无动作行 | 随 P0 一起补 | — | — |
| 副标题截断 | 原版结果页**不显示** `bp.desc`（`index.js:719` 有 `desc` 但 wxml 未渲染） | `FitnessWizardScreen.kt:423-429` 显示 `day.subtitle`，`maxLines = 1` + Ellipsis | 我们多了副标题展示（原版只有 name + metaText） | 否 | — |
| 问题标题字号 | `index.wxss:34-39` `.q-title { font-size: 40rpx }` = **20sp** | `FitnessWizardScreen.kt:134` `MaterialTheme.typography.titleMedium` = **16sp**（`Type.kt:64`） | **偏小 4sp**。原版问题标题是全页最大的字；我们的与选项正文（`bodyLarge` 16sp）完全同级，层级消失 | 需改 | **P1** |
| 问句副标题 | `index.wxml:14/33` `<text class="meta q-sub">`；`index.wxss:136-139` `.meta { font-size: 24rpx }` = 12sp，如「用来估算起始重量，年龄可跳过」 | `QuestionBlock` 只有 title，**无副标题** | 缺每一步的说明文案 | 需改 | P2 |

## 八、图片加载失败回落

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 是否用图 | 原版三个文件全文**无 `<image>`**；唯一图形是 CSS mask（`i-check` / `i-chevron-right` / `i-part-*`） | `FitnessWizardScreen.kt` grep `AsyncImage\|coil` = **0 命中** | 两边都不用位图，无回落需求 | 否 | — |

## 九、按钮点击区

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 主操作按钮 | `app.wxss:211-222` `.btn { flex: 1; height: 96rpx; }` = **48dp** | `FitnessWizardScreen.kt:494/503` `.height(FitnessSize.primaryButton)` = 48dp | **一致** | 否 | — |
| 窄按钮（上一步） | `app.wxss:234-236` `.btn.narrow { flex: 0 0 216rpx }` = **108dp** 宽 × 48dp 高 | 无 | 随「上一步」缺失 | 需补 | P1 |
| **选项 chip 高度** | `app.wxss:290-299` `.opt { height: 88rpx; }` = **44dp 固定高** | `FitnessWizardScreen.kt:221-239` `ChoiceChip` 只有 `.padding(vertical = Spacing.xs)`(8dp) + 文字（bodyLarge 16sp，行高约 21dp）→ **实际约 37dp** | **点击区不足**：37dp < Material 推荐 48dp，也 < 原版 44dp。窄屏密集排列易点错 | 需改 | **P1** |
| 星期 chip 高度 | `index.wxml:127` `class="opts-4 days"` → `app.wxss:290` `.opt` 44dp | `DaysOptions` 用同一 `ChoiceChip` → 约 37dp | 同上一行 | 需改 | P1 |
| 选项列表行 | `app.wxss:75-81` `.choice { min-height: 120rpx }` = **60dp** | `GoalRow` 用 `ModuleCard`，高度由内容撑开 | 大致相当 | 未能确认（未读 `ModuleCard` 全文） | — |
| 跳过按钮热区 | `index.wxss:29-32` `.skip { padding: 16rpx 0 16rpx 32rpx }` = 8dp 上/下 + 16dp 左内边距 | `FitnessWizardScreen.kt:466-471` `Text` + `Modifier.clickable`，无内边距 | 热区只有文字本身（约 40×16dp），**远小于 44dp** | 需改 | P2 |

---

## 十、原版缺陷（标注证据，不照抄）

| # | 缺陷 | 证据 | 我们的做法 |
|---|---|---|---|
| D1 | **`noop() {}` 死代码** | `index.js:342` `noop() {},`；`index.wxml` 全文无 `bindtap="noop"` / `catchtouchmove="noop"` 引用 | 我们无此空函数 |
| D2 | **`enrichPlanItem` 的 `item.weight !== 0` 判断靠 `undefined` 侥幸成立** | `default-templates.js:643` `if (item.weight !== 0) {`；而 `GYM_POOL` 条目结构是 `{ exerciseId, sets, reps, note }`（如 `:142`），**没有 `weight` 字段**，`undefined !== 0` 为 `true` 才让次数调整与重量估算执行。若有人给池条目补 `weight: 0`（自重的自然表示），整段会**静默跳过**，起始重量恒为 0 | 我们用 `item.durationSec > 0` 判计时，语义明确 |
| D3 | **`applyGeneratedPlan` 的删除记录过滤依赖 id 生成规则** | `storage.js:471-476` `const newIds = new Set(generated.map(t => t.id));` 再 `del.templates = del.templates.filter(id => !newIds.has(id))`——因为 id 是 `tpl_plan_${dow}`（`default-templates.js:674`），**同星期重新生成会得到相同 id**，所以新 id 要从删除记录里摘掉。改 id 方案即静默失效 | 我们用数据库主键，无此耦合 |
| D4 | **`estimateTemplateMinutes` 用 `getProfile().planPrefs.goal` 而非传入的 prefs** | `storage.js:381` `const goal = (getProfile().planPrefs && getProfile().planPrefs.goal) || 'hypertrophy';`——预览阶段（`index.js:315` 调它算分钟数）此时 `planPrefs` **还没写入**（写入在 `confirmApply` 后的 `applyGeneratedPlan:480`），所以首次生成时永远按 `hypertrophy` 的休息值算时长。力量目标用户看到偏短的分钟数 | 我们**没做分钟估算**（`FitnessScreen.kt:515-516` 注释已声明不编造），反而避开了这个陷阱 |

---

## 十一、差异统计与优先修

**总差异 26 项。** 需改 15（P0 3 / P1 7 / P2 5）、需评估 3、需补 3、不改 5。原版缺陷 4 条。

### P0 —— 三处必须修

| # | 项 | 证据与影响 |
|---|---|---|
| **1** | **拉伸包被挂两次** | `FitnessWizard.kt:155` `items = stretch + tuned + stretch`；原版 `default-templates.js:705-707` 只在**末尾 push 一次**。3 天计划每天多 2 条 × 2 组 × 30s，全周多 12 组无效拉伸。纯代码 bug，非设计取舍 |
| **2** | **生成计划是「追加」不是「替换」** | `FitnessRepositoryImpl.kt:349-354` `createPlanBatch` 只 `insertAll` 不删旧的；原版 `storage.js:467-470` 先 `recordDeleted` 掉所有 `generated` 模板再写新的。用户每点一次生成，列表多 N 份，**无上限累积** |
| **3** | **预览页没有动作清单** | `FitnessWizardScreen.kt:402-433` `PreviewDayCard` 只渲染计划名 + 副标题；原版 `index.wxml:201-213` 逐条渲染 `samples`（部位图标 + 动作名 + 「3 组 × 10 次」）。用户点「生成计划」前**看不到会得到哪些动作**，这是「预览」的核心价值 |

### P1 —— 七项

| 项 | 一句话 |
|---|---|
| 选星期 vs 选天数 | 原版直接勾周一/三/五；我们只能选「3 天」，具体哪三天由 `defaultWeekdays` 写死 |
| 答案不持久化 | 只写 `experienced` 布尔，天数/目标/场地/器材/时长全丢；原版写 `planPrefs` |
| 无预填 | 原版 `onLoad` 从 profile/planPrefs/最近体重三处预填；我们每次从硬默认值开始 |
| 年龄是死接口 | `setAge` 全仓 0 处调用，`ageFactor`（40+/50+ 下调 7%/15%）永远不生效 |
| 缺「上一步」按钮 | 原版底部「上一步(108dp) + 下一步」；我们只有下一步，顶栏返回键是退出不是回退 |
| 力量目标休息比原版长 50% | 原版绝对值表 120/75s；我们倍率 120×1.5=180s，且与 `FitnessRest.kt:9-12` 的「不做目标分叉」注释冲突 |
| 男性基准体重 65 vs 70 | `FitnessPlans.kt:100` 65f；原版 `default-templates.js:114` 70f。起始重量系统性偏高约 4% |

### P2 —— 五项
缺 focus 侧重选择 · 缺 posture 目标 · 缺 withStretch 开关 · 缺 30 分钟截断到 3 动作 · 缺生成中动画 · 缺分化摘要文案 · 问题标题 16sp→20sp · 选中态无对勾 · 器材下限静默改选 · 切步不复位滚动 · 预览空时无提示

### 建议「不改」的差异
- **4/5/7 天分化**：`FitnessWizard.kt:88-90` 已注明理由（动作库没有上下肢池）。
- **场地→动作池实现路线**：原版三套手写池 vs 我们字段过滤；我们的路线保证动作名与库一致。
- **自绘数字键盘 vs 系统输入**：`FitnessSessionScreen.kt:56-58` 已记录为有意取舍。
- **进度条 4dp vs 原版 2dp**：`FitnessSize.progress` KDoc 已注明有意偏离。
- **未做分钟估算**：`FitnessScreen.kt:515-516` 已声明不编造，且原版该项本身有 D4 缺陷。

---

## 附：核对方法

```bash
curl -s https://raw.githubusercontent.com/vastxie/OpenFitLog/main/pages/plan-wizard/index.js   | wc -l   # 343/344
curl -s https://raw.githubusercontent.com/vastxie/OpenFitLog/main/pages/plan-wizard/index.wxml | wc -l   # 234/235
curl -s https://raw.githubusercontent.com/vastxie/OpenFitLog/main/pages/plan-wizard/index.wxss | wc -l   # 219

# 算法侧
curl -s https://raw.githubusercontent.com/vastxie/OpenFitLog/main/data/default-templates.js | sed -n "555,760p"
```

**rpx → dp 换算：1rpx = 0.5dp。** 注意 `index.wxss:189` `.res-part { width: 36px }` 是 **px 不是 rpx**，不参与换算。
