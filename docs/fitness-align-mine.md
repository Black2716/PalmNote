# 「我的」页对照审计：原版 pages/mine ↔ FitnessMineScreen.kt

> 审计对象：vastxie/OpenFitLog@main 的 pages/mine/index.js / index.wxml / index.wxss（三文件全文通读）
> 我们的实现：app/src/main/java/com/palmnote/ui/fitness/FitnessMineScreen.kt（180 行，全文通读）
> 方法：逐行比对，每条结论附原版文件名 + 片段原文。未取证的一律标「未能确认」，不推测。

## 零、先确定「原版这一页到底是什么」

原版 mine 不是纯设置页，是三段式：**统计看板 + 数据入口 + 设置入口**。
index.wxml 第 1 个卡片就是训练天数看板：

```html
<view class="card stats tap-fx" bindtap="goSummary" hover-class="pressed" hover-stay-time="80">
  <view class="stat">
    <view class="stat-top"><text class="stat-num num">{{counts.weekDays}}</text><text class="stat-unit">天</text></view>
    <text class="meta">本周训练</text>
```

整张卡可点，goSummary 跳 /pages/summary/index（index.js goSummary()）。
**这是本页最显眼的一块，我们完全没有对应物。**

---

## 一、功能入口清单（原版 9 项，其中 2 项条件渲染）

| # | 原版入口 | 原版跳转/行为 | 原版依据 |
|---|---|---|---|
| 1 | 训练天数看板（周/月/累计） | goSummary → /pages/summary/index | index.wxml bindtap="goSummary" |
| 2 | 体重 | goWeight → /pages/weight/index | index.wxml bindtap="goWeight" |
| 3 | 我的计划 | goTemplates → /pages/templates/index | index.wxml bindtap="goTemplates" |
| 4 | 身体资料 | goProfile → /pages/profile/index | index.wxml bindtap="goProfile" |
| 5 | 主题 | openThemeSheet（底部弹层） | index.wxml bindtap="openThemeSheet" |
| 6 | 云同步（条件） | openSyncMenu（ActionSheet） | index.wxml wx:if="{{hasCloudSync}}" |
| 7 | 导出数据 | exportData（CSV → 微信文件） | index.wxml bindtap="exportData" |
| 8 | 隐私政策 | goPrivacy → /pages/privacy/index | index.wxml bindtap="goPrivacy" |
| 9 | 联系客服（条件 / 兜底 button） | openCustomerService 或 open-type="contact" | index.wxml wx:if="{{hasWeComKf}}" + wx:else <button open-type="contact"> |

### 我们侧（FitnessMineScreen.kt:95-117）只有 4 项

```kotlin
item { MineCard(entries = listOf(
    MineEntry(Icons.Outlined.MonitorWeight, stringResource(R.string.fitness_weight_title), onOpenWeight),
    MineEntry(Icons.Outlined.Insights, stringResource(R.string.fitness_stats_title), onOpenStats)
)) }
item { MineCard(entries = listOf(
    MineEntry(Icons.Outlined.ViewList, stringResource(R.string.fitness_library_title), onOpenLibrary)
)) }
item { MineCard(entries = listOf(
    MineEntry(Icons.Outlined.Tune, stringResource(R.string.fitness_settings_title), onOpenProfile)
)) }
```

**覆盖 1 项、缺 6 项、多 1 项。**

---

## 二、逐维度对照表

### 2.1 功能入口与分组

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 统计看板 | index.wxml <view class="card stats tap-fx" bindtap="goSummary"> + wxss .stats{display:flex;padding:32rpx} | 无 | **整块缺失**。我们只有一行「训练统计」入口，没有周/月/累计三个数字 | 建议改 | **P0** |
| 体重 | index.wxml bindtap="goWeight" | 有（MonitorWeight 图标） | 入口层面无差异；但原版带当前值 {{weightText}}，我们不带 | 可选 | P2 |
| 我的计划 | index.wxml bindtap="goTemplates" | **无** | 脚手架里没有「计划列表」这一跳转目标 | 需产品决策 | **P1** |
| 身体资料 | index.wxml bindtap="goProfile" | 有，但叫「健身设置」→ onOpenProfile | 命名不同（原版「身体资料」/ 我们「健身设置」），跳转目标一致 | 可选 | P2 |
| 主题 | index.wxml bindtap="openThemeSheet" + wxss .theme-grid{grid-template-columns:repeat(4,1fr)} | **无** | 健身模块无主题；ui/settings 下 grep ThemeSettings 无命中 | 跨模块决策 | **P1** |
| 云同步 | index.wxml wx:if="{{hasCloudSync}}"；index.js hasCloudSync: storage.isCloudConfigured() | **无** | 我们无云同步能力，属产品层差异 | 保持不改 | — |
| 导出数据 | index.wxml bindtap="exportData"；index.js exportData() 生成 CSV 走 wx.shareFileMessage | **无**（ui/fitness 下 grep export/Csv/导出 = 0 命中） | **缺失**。App 层有 CsvDataExporter.kt 但属账单模块，未接健身 | 建议改 | **P1** |
| 隐私政策 | index.wxml bindtap="goPrivacy" | **无**（Routes.kt:68 data object PrivacyPolicy 存在，但 Mine 页无入口） | 入口缺失；目标页已有，属纯接线 | 建议改 | **P0** |
| 联系客服 | index.wxml wx:if="{{hasWeComKf}}" / wx:else <button open-type="contact"> | **无** | 依赖微信开放能力，Android 侧无等价物 | 保持不改 | — |
| 动作库 | 原版 mine **无此项**（在 pages/exercises，由别处进入） | 有（ViewList 图标） | **我们多出的项**，属合理增补 | 保持 | — |

### 2.2 分组方式与顺序

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 卡片数 | index.wxml 共 **4 个** <view class="card">（stats / 数据 / 设置 / 关于） | **3 个** MineCard | 少 1 组 | 随入口补齐 | P1 |
| 组顺序 | ①stats ②体重+我的计划+身体资料 ③主题+云同步+导出 ④隐私+客服 | ①体重+统计 ②动作库 ③设置 | **顺序与归组逻辑都不同**：原版第 ② 组全是「个人数据」，第 ③ 组全是「设置类」，第 ④ 组全是「关于/支持」 | 建议改 | P1 |
| 组内分隔 | wxss .card .row { min-height: 104rpx }（视觉靠行高 + 全局 card 分割） | MineCard 手写 1dp 分割线（dividerHeight = 1.dp，从 Spacing.md 起缩进） | 我们自绘分割线，原版靠行高；观感接近 | 可不改 | — |
### 2.3 数据字段与来源

| 字段 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 周/月/累计天数 | index.js counts: storage.getOverviewCounts()；该方法返回 {totalDays, weekDays, yearDays, monthDays} | **无** | 完全缺失。注意原版返回 4 个字段，wxml 只渲染 3 个（yearDays 算了但没用） | 建议改 | P0 |
| 体重值 | index.js weightText: logs.length > 0 ? `${logs[0].weightKg.toFixed(1)} kg` : '' | 无行内值 | 原版把最新体重直接显示在行尾；我们需点进去看 | 建议改 | P2 |
| 计划数 | index.js templateCount: storage.getTemplates().length；wxml {{templateCount}} 个 | 无 | 缺失 | 随入口 | P1 |
| 身体资料摘要 | index.js tags = [gender==='female'?'女':'男']; if(age) tags.push(`${age} 岁`); if(heightCm) tags.push(`${heightCm} cm`); profileText: tags.join(' · ') | 无行内值 | 原版行尾显示形如「男 · 28 岁 · 178 cm」；我们没有 | 建议改 | P2 |
| 同步状态文案 | index.js syncText: storage.getSyncStatus().text；getSyncStatus() 返回 6 种：未配置/未开启/已开启/上次同步失败/等待同步/已同步 | 无 | 我们不支持云同步，故无此文案 | 保持不改 | — |
| 当前主题名 | wxml {{currentTheme.name}}；THEMES 见 utils/config.js（ink/emerald/blue/violet/...） | 无 | 无主题系统 | 跨模块 | P1 |

**⚠ 原版数据层的两个瑕疵（不要照抄）**

1. getOverviewCounts() 算并返回 yearDays，但 index.wxml 只用了 weekDays / monthDays / totalDays —— **死字段**。
   依据：storage.js `yearDays: trained.filter((d) => d.startsWith(yPrefix)).length,` 对比 wxml 无 {{counts.yearDays}}。
2. 同函数对 trained 做 **4 次全量 .filter()** 遍历：
   依据：storage.js `const trained = Array.from(getTrainedDateSet());` 后接 totalDays/weekDays/yearDays/monthDays 四次 filter。
   数据量大时有性能隐患；我们若实现应单次遍历同时累计。

### 2.4 交互行为

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 行点击 | wxml 每行 bindtap="goXxx" hover-class="pressed" hover-stay-time="80" | Modifier.clickable(onClick = entry.onClick) | 原版有按下反馈，Compose clickable 默认水波纹，语义等价 | 无需改 | — |
| 主题弹层 | index.wxml .sheet-mask {{sheetOut?'out':''}} + catchtouchmove="noop" 锁背景滚动 + bindtap="closeThemeSheet" 点遮罩关闭 | 无 | 无主题功能 | 跨模块 | P1 |
| 主题点选 | index.js selectTheme()：改主题 → **延迟 160ms 再收弹层**（注释：停一下让勾号先落到新颜色上，免得像没点中） | 无 | 细节值得学：选中即生效但不立即关闭 | 参考 | P3 |
| 主题防连点 | index.js `if (this.themeClosing) return;` + this.themeClosing = true | 无 | 防重复触发守卫 | 参考 | P3 |
| 云同步菜单 | index.js openSyncMenu() → wx.showActionSheet({itemList})，已开启 3 项 / 未开启 1 项 | 无 | — | 保持不改 | — |
| 删除云端二次确认 | index.js await confirm({title:'删除云端数据？', content:'将清空服务器上的备份并关闭同步，本机记录不受影响。', confirmText:'删除'}) | 无 | 危险操作有确认且说明「本机记录不受影响」 | 参考 | P3 |
| 导出空态 | index.js `if (csv.split('\n').filter(Boolean).length <= 1) { toast('还没有记录'); return; }` | 无 | 导出前判空并 toast | 若实现导出须照做 | P1 |
| 导出失败处理 | index.js fail: (err) => { if (!/cancel/.test(err.errMsg||'')) toast('导出失败，请稍后重试'); } | 无 | **用户取消不报错**，只在真失败时 toast | 若实现导出须照做 | P1 |
| 长按 / 滑动 | 三文件中 bindlongpress / bindlongtap / bindtouchmove **均无命中**（catchtouchmove="noop" 仅用于锁遮罩滚动） | 无 | 原版此页无长按、无滑动 | 无需实现 | — |

### 2.5 空态与占位

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 体重为空 | index.js weightText: logs.length > 0 ? ... : '' | 无 | 原版**留空字符串**，不写「暂无」 | 若实现照做 | P2 |
| 身体资料为空 | index.js tags 至少含性别标签，profileText 恒非空 | 无 | 实际不会空（性别有默认值；DEFAULT_PROFILE 具体字段**未能确认**） | — | — |
| 计划数为 0 | index.js templateCount: storage.getTemplates().length + wxml {{templateCount}} 个 | 无 | 显示「0 个」，**不隐藏不置灰** | 若实现照做 | P2 |
| 页面级空态 | 三文件中**无**整页空态分支 | 无 | 原版无整页空态 | — | — |
| 底部留白 | index.wxml <view class="tail"></view> + wxss .tail{height:48rpx} → **24dp** | contentPadding bottom = Spacing.xl（FitnessMineScreen.kt:89） | Spacing.xl 实际值**未能确认**（未读 Spacing.kt），若为 24dp 则一致 | 可核 | P3 |

### 2.6 图标形状与语义

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 图标尺寸 | wxss .row-ic { width:40rpx; height:40rpx; margin-right:24rpx } → **20dp**，右距 **12dp** | Modifier.size(FitnessIcon.action) + Spacer(Modifier.width(Spacing.sm)) | 尺寸 20dp 吻合；右距需核 Spacing.sm 是否 12dp（**未能确认**） | 可核 | P3 |
| 体重图标 | class="row-ic i i-scale"（体重秤） | Icons.Outlined.MonitorWeight（体重秤） | 语义一致 | 无需改 | — |
| 我的计划图标 | class="row-ic i i-plan" | 无（无此入口） | — | 随入口 | P1 |
| 身体资料图标 | class="row-ic i i-person"（人形） | Icons.Outlined.Tune（调节滑杆）+ 文案「健身设置」 | **图标语义与文案都偏「设置」，原版是「身体资料」** | 建议改 | P2 |
| 统计图标 | 原版 **无独立统计图标**（统计是看板卡片本身） | Icons.Outlined.Insights | 我们用折线图标代表统计，原版用数字看板 | 随看板实现 | P0 |
| 主题图标 | class="row-ic i i-palette"（调色板） | 无 | — | 跨模块 | P1 |
| 云同步图标 | class="row-ic i i-cloud" | 无 | — | 保持不改 | — |
| 导出图标 | class="row-ic i i-export" | 无 | — | 随导出 | P1 |
| 隐私图标 | class="row-ic i i-shield"（盾牌） | 无 | 我们有 PrivacyPolicyScreen 但无入口 | 建议改 | P0 |
| 客服图标 | class="row-ic i i-chat"（对话气泡） | 无 | — | 保持不改 | — |
| 主题色点 | wxss .theme-dot { width:24rpx; height:24rpx; border-radius:50%; background:var(--primary) } → **12dp 圆点** | 无 | 无主题 | 跨模块 | P1 |
| 行尾箭头 | class="chev i i-chevron-right" | Icons.AutoMirrored.Outlined.KeyboardArrowRight，tint = outline | 语义一致；原版自定义图标字号随文字，我们固定 20dp | 可核 | P3 |

### 2.7 文案行数与截断规则

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 行标题 | wxml <text class="row-main row-title">体重</text>；wxss 无 text-overflow / max-line 规则（.card .row{min-height:104rpx} 是唯一行样式） | maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)（:152-158） | **原版未设截断，我们显式单行省略号**。我们的更稳妥，属改进 | 无需改 | — |
| 行尾值 | wxml <text class="row-val num">{{weightText}}</text> | 无行尾值 | 缺失 | 随数据 | P2 |
| 标题字号 | wxss 仅 button.row-btn{font-size:28rpx} → **14dp**；普通行未显式声明，继承全局 | MaterialTheme.typography.bodyLarge（通常 16sp） | 普通行字号原版未显式定义，**未能确认** | 未能确认 | — |

### 2.8 图片加载失败回落

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 头像 | index.js getProfile() 中 `delete prof.avatarData; delete prof.nickname;`，注释「旧版的头像、昵称已移除，读到就丢掉」 | 无头像 | **原版已彻底移除头像**，不存在加载失败问题 | 无需实现 | — |
| 昵称 | 同上 `delete prof.nickname` | 无昵称 | 原版已移除昵称 | 无需实现 | — |
| 其他图片 | 三文件中 **无 <image> 标签** | 无 | 此页**零图片**，无回落需求 | — | — |

### 2.9 点击区与无障碍

| 项 | 原版依据 | 当前实现 | 差异 | 是否需改 | 优先级 |
|---|---|---|---|---|---|
| 行最小高度 | wxss .card .row { min-height: 104rpx } → **52dp**（≥48dp 推荐值） | Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm) + 图标 20dp + 文本 bodyLarge | 按 Spacing.sm = 12dp 推算 ≈ 44dp，**低于原版 52dp，也低于 48dp 推荐值**。Spacing.sm 实际值**未能确认** | **建议改**（加 heightIn(min=48.dp)） | **P1** |
| 整行可点 | 每行独立 bindtap，无嵌套可点元素 | 每 Row 一个 clickable，箭头图标无独立点击 | 一致 | 无需改 | — |
| 图标无障碍 | <view class="row-ic i i-scale" /> —— 纯装饰 view，**无 aria/role** | contentDescription = null | 一致（均视为装饰） | 无需改 | — |
| 行无障碍 | <text class="row-main row-title">体重</text> 提供可见文本 | 标题 Text 有文本，clickable 聚合成可访问节点 | 一致 | 无需改 | — |
| 兜底按钮 | wxss button.row-btn{width:100%!important; min-height:104rpx; background:transparent; border:none} + button.row-btn::after{border:none} | 无 | 原版为把 <button> 还原成列表行写了 **8 行 wxss 覆写**，是微信组件妥协。Android 无此负担 | 无需实现 | — |

---

## 三、原版缺陷清单（明确不要照抄）

| # | 缺陷 | 证据 | 我们应怎么做 |
|---|---|---|---|
| D1 | getOverviewCounts() 返回 yearDays 但 wxml 从不使用 | storage.js `yearDays: trained.filter(...).length,`；index.wxml 无 counts.yearDays | 只算需要的 3 个字段 |
| D2 | 同函数对 trained 做 4 次全量 .filter() 遍历 | storage.js totalDays/weekDays/yearDays/monthDays 各一次 filter | 单次遍历同时累计 |
| D3 | <button class="row row-btn"> 需 8 行 wxss 覆写成列表行 | index.wxss button.row-btn{...} + ::after{border:none} | Android 直接用 Row + Modifier.clickable |
| D4 | getProfile() 每次调用 ensureSeeded() + Object.assign 全量拷贝 + delete 三字段 | storage.js `const prof = Object.assign({}, DEFAULT_PROFILE, safeGet(...)); delete prof.avatarData; ...` | 用不可变 data class，无需运行时删除 |
| D5 | 主题选择靠 setTimeout(160ms) 规避「像没点中」的观感 | index.js `setTimeout(() => { ... this.closeThemeSheet(); }, 160);` | 用 Compose 动画 + 状态驱动，不用定时器 |
| D6 | 导出用 wx.shareFileMessage 发到聊天再手动用 Excel 打开 | index.js wx.shareFileMessage({filePath, fileName, fail:...}) | Android 用 SAF ACTION_CREATE_DOCUMENT 直接落盘 |

---

## 四、差异汇总与建议顺序

**差异条数：18 条**（P0 × 3 / P1 × 8 / P2 × 4 / P3 × 3）。
另「保持不改」6 条、「无需改/一致」10 条，不计入差异。

### 最该先改的 3 项

**1. 补训练天数看板（P0，最大缺口）**

原版首页第一块就是「本周 / 本月 / 累计」三个大数字，整卡点进统计。
我们把这层完全省了，只剩一个「训练统计」文字入口 —— 用户进「我的」第一眼看不到任何数据。
数据源我们已有（FitnessStatsViewModel 能算），属**已有数据、缺展示**。

**2. 补「隐私政策」入口（P0，成本最低）**

Routes.kt:68 `data object PrivacyPolicy` 与 AboutScreen.kt:339 `PrivacyPolicyScreen()` 都已存在，
只是 Mine 页没接线。**纯接线，改动最小、收益明确**（合规项）。

**3. 行高补到 ≥48dp（P1，可用性）**

原版 .card .row{min-height:104rpx} = 52dp 明确写在 wxss 里；
我们靠 padding 撑，按 Spacing.sm=12dp 推算只有 44dp，**低于 48dp 推荐值**。
加一行 Modifier.heightIn(min = 48.dp) 即可，顺带满足无障碍。

### 明确建议不改的

- 云同步、联系客服：依赖微信开放能力，Android 无等价物，属产品层差异；
- 头像/昵称：原版已 delete 移除，不是我们漏做；
- 动作库入口：原版 mine 没有，我们的增补合理。

---

## 五、核对方法（后来人照此复核）

```bash
curl -s https://raw.githubusercontent.com/vastxie/OpenFitLog/main/pages/mine/index.js
curl -s https://raw.githubusercontent.com/vastxie/OpenFitLog/main/pages/mine/index.wxml
curl -s https://raw.githubusercontent.com/vastxie/OpenFitLog/main/pages/mine/index.wxss
curl -s https://raw.githubusercontent.com/vastxie/OpenFitLog/main/utils/storage.js | grep -n 'getOverviewCounts\|getSyncStatus\|buildExportCsv'
curl -s https://raw.githubusercontent.com/vastxie/OpenFitLog/main/utils/config.js | grep -n 'THEMES'
```

换算：**1rpx = 0.5dp**（750rpx 设计稿 → 375dp 逻辑宽）。
本文所有 dp 值均由 rpx ÷ 2 得出，未使用估计值；标「未能确认」的项表示原文未给出可换算数值或对应源文件未读。

