# t13 · 画像设置页对照审计：`pages/profile/index` ↔ `ui/fitness/FitnessProfileScreen.kt`

## 完整性凭证（先看这里）

采集方式：`raw.githubusercontent.com` 原文直取，**不做任何 HTML 净化**（不跑正则删标签），解析只做整串读取 + 换行切分。

| 文件 | 抓取字节 | 行数 | 结构化元素 | 自检 |
|---|---|---|---|---|
| `pages/profile/index.wxml` | **1346** | 37 | 3 个可编辑行 + 1 个 `<num-pad>` | 全文逐行读完，末行 `</view>` 后无截断 |
| `pages/profile/index.js` | **1281** | 54 | **5 个 Page 方法** | `^ {2}\w+\(` 计数 = 5，与逐个人眼列出的一致 |
| `pages/profile/index.wxss` | **487** | 44 | **9 个选择器** | `^[^\s}][^{]*\{` 计数 = 9，与逐个列出的一致 |

> 三文件合计 3114 字节，是全 12 个页面里最小的一个，**已 100% 覆盖**，没有抽样空间。

对照对象：`FitnessProfileScreen.kt`(295 行) + `FitnessProfileViewModel.kt`(159 行) + `FitnessProfilePrefs`(PreferencesManager.kt:31-37)。折算：750rpx ↔ 375dp ⇒ **1rpx = 0.5dp**。

## 结论

原版这一页极简：一张卡、三行（性别 seg / 年龄 / 身高），没有标题栏、没有空态、没有图片、没有保存按钮。我们做成了「健身设置」多区块页（估算卡 + 性别 + 俯卧撑 + 经验 + 体重口径）。

**最严重的一条：原版的「年龄」「身高」两行我们没有——不是样式不同，是功能不存在。** `setAge` 在 `FitnessProfileViewModel.kt:107` 有定义，但全项目 **0 个调用者**；`FitnessProfilePrefs` 里**根本没有 heightCm 字段**。

共 **22 条差异**：P0 3 / P1 7 / P2 12。

---

## 1. 数据字段与来源

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| **年龄可编辑** | `index.wxml`：`<view class="row tap" data-k="age" bindtap="openEdit">` … `<text class="row-val num {{age ? 'set' : ''}}">{{age ? age + ' 岁' : '未填'}}</text><view class="chev i i-chevron-right" /></view>`；`index.js` `EDIT_FIELDS.age = { label: '年龄', unit: '岁', min: 10, max: 95, decimals: 0 }` | `FitnessProfileUiState.age`（VM:22）有值，但 `FitnessProfileScreen.kt` **整页无年龄行**；`setAge`（VM:107）全项目 grep **0 调用者** | **字段有、UI 无、不可改**，只能靠向导间接改 | 是 | **P0** |
| **身高** | `index.wxml` 同上，`data-k="heightCm"`，显示 `{{heightCm ? heightCm + ' cm' : '未填'}}`；`EDIT_FIELDS.heightCm = { label: '身高', unit: 'cm', min: 100, max: 230, decimals: 1 }` | `FitnessProfilePrefs`（PreferencesManager.kt:31-37）只有 `genderKey / age / pushUpLevelKey / bodyWeightKg / experienced`，**无 heightCm**；fitness 包 grep「身高」「heightCm」**0 命中** | **数据模型层就缺字段**，不是漏了 UI | 是（先建字段） | **P0** |
| 年龄范围 | `min: 10, max: 95`（index.js EDIT_FIELDS） | `setAge(age: Int) = patch(age = age.coerceIn(14, 90))`（VM:107） | 范围不同（10–95 vs 14–90），接上 UI 后校验也不一致 | 是 | P1 |
| 性别 | `index.wxml`：`<view class="opt seg-item {{gender === 'male' ? 'on' : ''}}" data-g="male" bindtap="pickGender">男</view>` … 女 | `profileSections` 里 `for (g in FitnessPlans.Gender.entries) { OptionRow(男/女) }`（Screen:112-122） | 功能一致，呈现形态不同（见 §5） | 否 | — |
| 性别默认值 | `index.js` `onLoad`：`gender: p.gender \|\| 'male'`；`storage.js` `DEFAULT_PROFILE = { gender: 'male', age: '', heightCm: '', targetWeightKg: '', theme: 'ink' }` | VM:63-67：female→FEMALE，male→MALE，else→MALE | 一致（都默认男） | 否 | — |
| 年龄默认值 | `DEFAULT_PROFILE.age = ''`（空，页面显示「未填」）；估算 `const age = Number(prefs.age) \|\| 28;`（data/default-templates.js） | `prefs.age ?: 28`（VM:88、VM:93） | 存储语义不同（空串 vs null），**估算回落都是 28**，结果一致 | 否 | — |
| 数据源 | `storage.getProfile()` → `Object.assign({}, DEFAULT_PROFILE, safeGet(KEYS.PROFILE, {}))` | `preferences.fitnessProfilePrefs` + `observeWeights()` 三流合并（VM:56-101） | 我们多合并体重记录供估算卡用；原版此页不读体重 | 否（增量） | — |
| 目标体重 | `DEFAULT_PROFILE.targetWeightKg = ''`；写入在 plan-wizard：`if (prefs.targetWeightKg) profilePatch.targetWeightKg = prefs.targetWeightKg;` | `FitnessProfilePrefs` 无此字段（目标体重在体重模块） | 存储位置不同，非缺失 | 否 | P2 |
| 俯卧撑/经验/体重口径/估算卡 | 原版 `index.wxml` **全文 37 行只有 3 个 row + 1 个 num-pad** | Screen:126-152 四个 Section + `ProfileEstimateCard` | 我们**新增 4 块**，属产品扩展不是缺陷 | 否 | — |

## 2. 筛选 / 排序 / 分组

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 结构分组 | `index.wxml`：单个 `<view class="card">` 包 `.form-row`（性别）+ 两个 `.row`（年龄/身高），**无分组标题** | `profileSections`（Screen:104-152）：4 个 `SectionLabel` + 4 张 `ModuleCard` | 原版 1 卡 3 行；我们 4 卡 + 4 个区块标题 | 否（扩展所致） | — |
| 排序 | 固定文档流：性别 → 年龄 → 身高 | 估算卡 → 性别 → 俯卧撑 → 经验 → 体重口径 | 性别之后原版紧跟年龄/身高，我们换成俯卧撑/经验 | 部分 | P2 |
| 筛选 | 原版 0 处（无列表、无 `wx:if` 过滤） | 0 处 | 一致 | 否 | — |

## 3. 交互行为

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| **点行弹数字键盘** | `index.wxml`：`<num-pad show="{{editing}}" title="{{edit.label}}" unit="{{edit.unit}}" value="{{edit.value}}" min="{{edit.min}}" max="{{edit.max}}" decimals="{{edit.decimals}}" bind:confirm="confirmEdit" bind:close="closeEdit" />`；`index.js` `openEdit`：`this.setData({ edit: Object.assign({ key, value: this.data[key] }, EDIT_FIELDS[key]), editing: true })` | 无对应行，也就没有弹层 | 缺失（随 P0 两行一起补） | 是 | P0 |
| 改完立即存 | `index.js` 注释原文：`// 每一项改完立即保存，不需要再点保存`；`confirmEdit` 里直接 `storage.updateProfile({ [key]: value })` | VM:135-153 `patch(...)` 每次改动立即 `preferences.setFitnessProfile(merged)` | 一致 | 否 | — |
| **同值早退** | `index.js` `pickGender`：`if (g === this.data.gender) return;` | `setGender(gender)` 无条件 `patch(genderKey = ...)`（VM:103-105） | 重复点同一项会多一次 DataStore 写 + 多一次流发射 | 是 | P2 |
| 按压反馈 | 每个可点行 `hover-class="pressed" hover-stay-time="80"`；`app.wxss` `.pressed { opacity: 0.5 !important; transition-duration: 0s !important; }` | Compose `clickable` 默认 ripple | 形态不同（不透明度 vs 涟漪），均有效 | 否 | P2 |
| 长按 / 滑动 | `index.wxml` 全文 grep `bindlongpress` / `catchtouchmove` / `swiper` **0 命中** | 无 | 一致（都没有） | 否 | — |
| 关闭弹层 | `index.js` `closeEdit() { this.setData({ editing: false }); }` 不写库 | 无对应 | 补行时用「取消 = 不写」 | — | — |

## 4. 空态文案（原版几种就列几种）

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 页面级空态 | **0 种**。`index.wxml` 全文 37 行无任何 `wx:if` 空态块，也无 `.empty` 类 | 0 种 | 一致 | 否 | — |
| **行内「未填」占位** | `{{age ? age + ' 岁' : '未填'}}` 与 `{{heightCm ? heightCm + ' cm' : '未填'}}` —— 原版共 **2 处**「未填」 | 无对应行 | **2 处占位文案缺失**（连带 P0 两行） | 是 | P1 |
| 未填的视觉降级 | `index.wxss`：`.row-val { color: var(--ink-3); }` + `.row-val.set { color: var(--ink); }` —— 未填三级墨色、已填一级墨色 | 无对应 | 缺失（补齐时未填用 onSurfaceVariant、已填用 onSurface） | 是 | P1 |
| 我们独有的提示 | 原版无 | `fitness_profile_weight_no_record`「还没有体重记录，用的是默认 65 kg」（strings.xml:2383） | 我们新增 | 否 | — |

## 5. 图标形状与语义

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| **行尾 chevron** | `index.wxml`：`<view class="chev i i-chevron-right" />`；`app.wxss` `.chev { display: block; width: 28rpx; height: 28rpx; flex-shrink: 0; margin-left: 8rpx; }` ⇒ **14dp / 左距 4dp**；`.i-chevron-right { background-color: var(--ink-4); mask-image: url("data:image/svg+xml;base64,…") }`（24×24 viewBox、stroke-width 1.6、path `M9 5l7 7-7 7`） | 无（没有可点行） | 缺失；补齐时对应 `Icons.AutoMirrored.Filled.KeyboardArrowRight`，14dp + 4dp，tint = outline | 是 | P1 |
| **选中态语义（性别）** | `app.wxss` `.opt.on { background: var(--primary); color: var(--on-primary); font-weight: 600; }` ⇒ **实心主色 + 反白文字** | `OptionRow`：`.background(if (selected) ModuleFitness.copy(alpha = 0.12f) else surface)` + 文字 `ModuleFitness`（Screen:229-243） | **原版实心块，我们是 12% 淡底 + 彩色文字**，二选一的可辨识度明显弱 | 是 | P1 |
| 性别按钮尺寸 | `index.wxss` `.seg-item { width: 120rpx; height: 64rpx; }` ⇒ **60 × 32dp**；圆角继承 `app.wxss` `.opt { border-radius: var(--r-ctl); }` = 12dp | `OptionRow` 无固定宽高，`weight(1f)` 均分，高度由 16sp 文字 + 8dp 垂直内边距撑开 | 原版是右侧两个 60dp 小方块（`.seg { margin-left: auto }`）；我们拉满整行 | 部分 | P2 |
| 圆形选中点 | 原版此页**无**此形态 | `ProfileOption` 右侧 20dp 圆点：已选 `ModuleFitness`、未选 `surfaceVariant`（Screen:216-222） | 我们新增（俯卧撑/经验列表用），非缺陷 | 否 | — |
| 区块标题图标 | 原版此页无区块标题 | `SectionHeader(title, icon = Icons.Filled.Settings)`（SettingsComponents.kt:79）—— **默认图标是齿轮**，画像页 4 个区块全显示齿轮 | 4 个语义不同的区块共用同一齿轮，属图标误用 | 是 | P1 |

## 6. 文案行数与截断规则

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 标签列宽与字号 | `index.wxss` `.form-label { width: 180rpx; flex-shrink: 0; font-size: 32rpx; }` ⇒ **90dp 固定列 / 16sp** | 无独立标签列（性别用区块标题「性别」而非行内标签） | 补齐年龄/身高行时需 90dp 标签列 + 16sp | 是 | P1 |
| 值文本截断 | `.row-val { flex-shrink: 0; color: var(--ink-2); margin-left: 24rpx; }`（app.wxss）+ profile 覆写色 —— **无 maxLines/ellipsis**，靠 `flex-shrink: 0` 防压缩 | 无对应 | 补齐时值文本不设 maxLines，左距 24rpx = 12dp | 否 | P2 |
| 我们新增行的行数 | 原版无副标题 | `ProfileOption`：标题 `bodyMedium` + 副标题 `labelSmall`（Screen:209-214），**两者都无 maxLines** | 副标题（如 `fitness_wizard_pushup_6_15_desc`）窄屏会折行且无省略号 | 是 | P2 |
| 区块标题文案 | 原版无（`.label { font-size: 24rpx; color: var(--ink-3); }` 只用于其他页） | 复用 `SectionHeader` = `titleSmall` + Bold | 12sp 三级墨色不加粗 vs 14sp 加粗，层级更重 | 是 | P2 |

## 7. 图片加载失败回落

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 图片 | `index.wxml` 全文（1346 字节 / 37 行）**不含任何 `<image>`**；`index.wxss` 487 字节全文**无 `url(`** | 整页无图片 | **两边都没有图片，此维度为空**，无需回落策略 | 否 | — |

## 8. 按钮点击区与无障碍

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 行点击区高度 | `index.wxss` `.form-row { min-height: 108rpx; }` 与 `.card .row { min-height: 108rpx; }` ⇒ **54dp 整行可点** | `ProfileOption`：两行文字 + `padding(vertical = Spacing.xs)`(8dp) ≈ 44–56dp（**估算，未实测**） | 原版明确 54dp；我们无显式下限 | 部分 | P2 |
| **性别按钮点击区** | `.seg-item { width: 120rpx; height: 64rpx; }` ⇒ **32dp 高**，低于 44dp 触控建议（原版自身就偏小） | `OptionRow` ≈ 32dp 高（同上估算） | 两边都偏小；**不应照抄 32dp**，建议取 44dp | 否（别抄） | P2 |
| 性别按钮宽度 | `.seg { margin-left: auto; display: flex; gap: 16rpx; }` + `width: 120rpx` ⇒ 靠右两个 60dp 方块、间距 8dp | `Row(spacedBy(Spacing.xs))` + 每个 `Box(Modifier.weight(1f))` | 我们撑满整行（各约 160dp） | 是 | P2 |
| 无障碍 | `index.wxml` 全文 **无 `aria-` / `aria-label` / `role`**（grep 0 命中） | 顶栏返回有 `contentDescription = fitness_back`；`OptionRow`/`ProfileOption` 有可见文字但**无 selected 语义**（圆点 Box 无 contentDescription，未用 `selectable`/`Role.RadioButton`） | 我们比原版好（有返回描述），但**选中态对读屏不可见** | 是 | P1 |

## 9. 原版缺陷（照抄会带坏）

| # | 缺陷 | 证据 | 影响 | 我们的状态 |
|---|---|---|---|---|
| X1 | **「身高」是死字段**：存了从不参与计算 | `utils/storage.js`（59682B）中 `heightCm` 共 **4 处**，全是 `DEFAULT_PROFILE` 声明与 `applyGeneratedPlan` 的 `profilePatch.heightCm` 写入；`utils/config.js`（9416B）全文 **0 命中**；估算在 `data/default-templates.js`，因子链为 `const expFactor = expMap[prefs.experience] …` / `const pushMap = { '0_5': 0.82, '6_15': 1.0, '16_30': 1.12, '30_plus': 1.22 }` / `const age = Number(prefs.age) \|\| 28` / `const goalFactor = …` —— **无 any height 项** | 用户填身高对任何结果无影响；仅 `pages/mine` 拿它拼 `profileText` 标签展示 | 我们没抄（连字段都没有）。**若要补，先定它参与什么计算** |
| X2 | **`confirmEdit` 缺 key 存在性校验** | `index.js`：`confirmEdit(e) { const key = this.data.edit.key; const value = e.detail.value; storage.updateProfile({ [key]: value }); … }`；`data: { edit: {}, editing: false }`，而 `closeEdit` 只置 `editing: false` 不清 `key`。若 confirm 在未 openEdit 时触发，`key` 为 undefined，计算属性名退化成字符串 `"undefined"`，`Object.assign({}, getProfile(), patch)` 会把它写进 profile 并持久化 | **条件触发的潜在缺陷**（正常路径 openEdit→confirm 成对，不会触发）。提醒：补这两行时**不要照搬「从 data 回读 key」**，应把 key 随弹层显式传递 | 我们未实现该交互，尚无此问题 |
| X3 | **目标体重在 profile 页不可见** | `DEFAULT_PROFILE` 含 `targetWeightKg: ''`，plan-wizard 会写（`if (prefs.targetWeightKg) profilePatch.targetWeightKg = …`），但 `pages/profile/index.wxml` 只有性别/年龄/身高三项可编辑 | 设过的目标体重在这页看不到、改不了 | 我们放在体重模块，职责更合理，非缺陷 |
| X4 | **性别切换无确认即落库** | `pickGender`：`storage.updateProfile({ gender: g }); this.setData({ gender: g });` 无二次确认 | 误触即改，连带影响起始重量估算（女性 ×0.54） | 我们同样立即写（VM:103），**风险相同**；要防误触两边都该加 |

## 10. 最该先改的 3 项

1. **【P0】补「年龄」行并接上 `setAge`**（§1 第 1 行）。字段、VM 方法、估算因子 `ageFactor` 全都在，唯独没有 UI —— 用户改不了那个能让估重差 15% 的变量。同时把 `coerceIn(14, 90)` 对齐原版 `min: 10, max: 95`。
2. **【P0】先决定「身高」的去留再动手**（§1 第 2 行 + §9 X1）。原版自己就没让它参与任何计算，我们连字段都没有。**不要盲目补齐**：要么明确它进某个公式（BMI/形态系数），要么不做 —— 抄一个死字段是最坏结果。这条建议先和产品口径对齐。
3. **【P1】性别选中态改成实心主色**（§5 第 2 行）。原版 `.opt.on { background: var(--primary); color: var(--on-primary); }` 是实心反白；我们是 12% 淡底 + 彩字，二选一辨识度不足。改动最小、视觉收益最直接。

> 次优先（P1）：chevron 14dp + `--ink-4`、未填态三级墨色 `--ink-3`、`SectionHeader` 齿轮图标误用、选中态补 `Role.RadioButton`/`selectable` 语义。

---

## 11. 对 captain「字节数自检」方案的确认

方案可行，本页已按此格式执行（见文首）。补两点让它真正防得住：

1. **只比对「抓取长度 vs 解析长度」不够** —— 两者都是同一个已损坏字符串的长度，会一起变小、互相印证。必须加**独立计数**：函数名数、选择器数、`<tag>` 数，用与正文不同的实现（正则计数）去数，再与「人眼读到的条目」对账。本页 5 个方法 = 5、9 个选择器 = 9，这才叫凭证。
2. **禁止用正则净化 HTML**。`replace(/<[^>]+>/g, "")` 已证明会吃掉 `a < b`、`=>`。raw 直取后整串读取、只做换行切分即可 —— WXML/JS/WXSS 都不是 HTML，根本不需要去标签。

**一处任务口径不一致需要你确认**：当前派给我的 t13 任务正文仍是「Profile ↔ pages/profile」（attempt 2），不是你消息里说的 train 页。我按任务正文审了 Profile。等你把 t13 改成 train、t14 改成 summary 的改派真正落到我的任务列表，我再以同样的「完整性凭证 + 全文直取 + 函数名全列」方式重做那两页（train/index.js 14147B、summary/index.js 5671B）。
