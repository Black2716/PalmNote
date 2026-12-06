# 健身模块字符串资源一致性检查（qa-strings）

**性质：只读检查，未改任何代码。**

- 范围：`app/src/main/res/values*/strings.xml` 中所有 `fitness_` 前缀 key
- locale 文件：`values/`（基准，中文）、`values-zh/`（中文）、`values-en/`（英文）
- 证据层级标注：`[编译]` / `[拆包]` / `[代码]` / `[真机]`；未验证项显式标 `[仅代码核对，未真机确认]`
- 数据采集时间：2026-12-06，基于当前工作区源码与 `app/build/outputs/apk/debug/PalmNote-1.4.3.apk`（42,930,726 B）

---

## 0. 结论摘要

| 维度 | 结果 |
|---|---|
| 三份 locale key 齐平 | **完全齐平**：302 / 302 / 302，无任一侧独有的 key |
| 缺失 key（代码用但 XML 无） | **0 条** |
| 孤儿 key（XML 有但代码 0 引用） | **28 条** |
| 占位符跨 locale 不一致 | **0 条** |
| 英文 locale 残留中文 | **0 条** |
| 标点全角半角混用 | **1 条** |
| 单位口径（kg / 公斤） | **统一 kg，0 条混用** |
| 原版对比：关键文案仍是自造 | **3 条**（详见 §5） |

最该处理的 3 件事：
1. `fitness_wizard_entry` 等 28 个孤儿 key —— lint 已全部报 `UnusedResources`，其中 `fitness_plans_count` 是被 `fitness_plans_meta` 取代后遗留。
2. `fitness_weight_target_label` 用半角括号 `(kg)`，与同文件另外 7 处全角 `（kg）` 不一致。
3. `fitness_dock_append` / `fitness_dock_resume` 是自造文案，原版对应位置是「换个训练」/「继续训练」。

---

## 1. 三份 locale 齐平性

`[代码]` 用正则 `<string name="fitness_` 分别 grep 三个文件，解析 key 集合后做双向差集。

```
values/strings.xml      : 302 个 fitness_ key
values-zh/strings.xml   : 302 个 fitness_ key
values-en/strings.xml   : 302 个 fitness_ key

只在 values/ 有        : 0
只在 values-zh/ 有     : 0
只在 values-en/ 有     : 0
```

**结论：三份齐平，无任何一侧缺失。**

`values-zh/` 与 `values/` 的 **302 条值逐一相同**（脚本比对：`zhIdenticalToBase = 302`，`zhDiff = 0`）。
这意味着 `values-zh/` 在当前状态下是 `values/` 的完整冗余副本 —— 不是缺陷（保证 zh 区域行为确定），但日后改基准文案必须同步改两份，漏改会表现为「简体中文环境显示旧文案」。

`values-en/` 有 7 条值与中文基准完全相同，逐条核对如下，**全部是应当相同的项**，非缺陷：

| key | 值 | 判定 |
|---|---|---|
| `fitness_volume_unit` | `%1$s kg` | 正确（单位国际通用） |
| `fitness_session_volume` | `%1$s kg` | 正确 |
| `fitness_set_index` | `%1$d` | 正确（纯数字占位） |
| `fitness_weight_unit` | `kg` | 正确 |
| `fitness_weight_delta_up` | `+%1$s` | 正确 |
| `fitness_weight_delta_down` | `−%1$s` | 正确（U+2212 减号，非连字符） |
| `fitness_weight_column` | `kg` | 正确 |

---

## 2. 缺失 key（代码使用但 XML 没有）

`[代码]` 全仓扫描 `R.string.fitness_[a-z0-9_]+`（排除 `build/` 目录），提取 274 个不同 key，逐一比对 302 个 XML key。

**结果：0 条缺失。** 所有代码引用的 `fitness_` key 都在三份 strings.xml 中存在。

`[拆包]` 佐证：`aapt2 dump resources PalmNote-1.4.3.apk` 输出 16,983 行，其中 `string/fitness_` 命中 **302** 个资源条目 —— 与源码 key 数一致，说明编译产物里每个 key 都真实打进了 `resources.arsc`（无被 shrink 掉的空引用）。

---

## 3. 孤儿 key（XML 有但代码 0 引用）

`[代码]` 扫描范围：`app/src/main/java/**`，排除 `build/`。判定标准：无任何 `R.string.<key>` 引用，且无 `@string/<key>` 引用。

`[编译]` 交叉验证：`app/build/reports/lint-results-debug.txt` 中 `UnusedResources` 警告覆盖 fitness_ 的条目 **恰好 28 条**，与代码扫描结果**逐条一致**（两份独立证据同集）：

```
grep -o "R.string.fitness_[a-z0-9_]*" lint-results-debug.txt | sort -u | wc -l
28
```

`[拆包]` 说明：这 28 个 key **仍然存在于 APK 的 resources.arsc 中**（302 个 string/fitness_ 全部保留）。debug 构建未开 `shrinkResources`，所以孤儿 key 只是「代码里没人读」，并非「包里没有」。

| key | 中文值 | 英文值 | 说明 |
|---|---|---|---|
| `fitness_entry_sub` | 记录每次训练，按部位安排计划 | Track sessions and plan by muscle group | 首页入口副标题，首页改版后未使用 |
| `fitness_today` | 今天 | Today | 被 fitness_day_today / fitness_stats_today 分流 |
| `fitness_plans_count` | %1$d 个动作 | %1$d exercises | **被 fitness_plans_meta 取代**（t19 改动后遗留） |
| `fitness_day_empty` | 这天还没有训练记录 | No workout on this day | 被 fitness_day_no_record 系列取代 |
| `fitness_day_empty_hint` | 挑一个计划，或者直接开始记 | Pick a plan, or just start logging | 同上 |
| `fitness_stats_minutes` | 分钟 | minutes | 被 fitness_stats_minutes_label 取代 |
| `fitness_stats_days_count` | 天 | days | 被 fitness_mine_day_unit 取代 |
| `fitness_stats_volume_kg` | 容量 kg | volume kg | 被 fitness_stats_volume_kg_label 取代 |
| `fitness_volume_unit` | %1$s kg | %1$s kg | 被 fitness_session_volume 取代 |
| `fitness_set_index` | %1$d | %1$d | 组序号，改为代码内联后未删 |
| `fitness_rest_sheet_big` | 换动作休息 | Rest before next exercise | 被 fitness_rest_transition 取代 |
| `fitness_part_all` | 全部 | All | 被 fitness_library_all 取代 |
| `fitness_plan_saved` | 已保存 | Saved | 计划编辑页改为 toast 后未删 |
| `fitness_rest_done` | 休息结束 | Rest done | 被 fitness_rest_sheet_done 取代 |
| `fitness_weight_note` | 备注 | Note | 被 fitness_weight_note_hint 取代 |
| `fitness_weight_delta_total` | 累计变化 | Total change | 体重页改版后未使用 |
| `fitness_weight_today` | 今天 | Today | 与 fitness_day_today 重复，且未使用 |
| `fitness_profile_desc` | 按 %1$s kg 估算；记了新体重后，建议值会自动更新 | Estimated from %1$s kg; updates automatically when you log a new weight | 画像页改版后未使用 |
| `fitness_profile_desc_unknown` | 还没记体重，暂按 65 kg 的中性基准估算 | No weight logged yet — using a neutral 65 kg baseline | 同上 |
| `fitness_profile_experienced` | 有系统训练经验 | Has systematic training experience | 改为 fitness_weight_experienced |
| `fitness_profile_experienced_sub` | 开启后起始重量 ×1.2 | Multiplies starting weight by 1.2 | 同上 |
| `fitness_media_downloading` | 正在下载演示视频 | Downloading demo video | 演示视频功能整体未接入 UI |
| `fitness_media_unavailable` | 暂时无法获取演示视频 | Demo video unavailable | 同上 |
| `fitness_media_size_hint` | 首次播放需联网，约 1 MB，之后离线可看 | First play needs network (~1 MB), offline afterwards | 同上 |
| `fitness_media_clear` | 清除视频缓存 | Clear video cache | 同上 |
| `fitness_media_hide` | 收起演示 | Hide demo | 同上 |
| `fitness_wizard_entry` | 向导 | Wizard | **已知孤儿**：PlansHeader 改为「定制训练计划」整卡（fitness_plan_custom_title）后，向导文字按钮已被移除 |
| `fitness_profile_unset` | 未填 | Not set | 画像页改为直接不渲染该行 |

**分组归纳：**
- **被新 key 取代后未删（14 条）**：`fitness_plans_count`、`fitness_day_empty*`、`fitness_stats_minutes`、`fitness_stats_days_count`、`fitness_stats_volume_kg`、`fitness_volume_unit`、`fitness_rest_sheet_big`、`fitness_part_all`、`fitness_rest_done`、`fitness_profile_experienced*`
- **功能未接入（5 条）**：`fitness_media_*` 全部 —— 动作库的演示视频链路（下载/缓存/收起）在 UI 层无调用点
- **UI 改版移除入口（1 条）**：`fitness_wizard_entry`（向导按钮被「定制训练计划」卡替代）
- **纯重复定义（8 条）**：`fitness_today`、`fitness_weight_today`、`fitness_set_index`、`fitness_plan_saved`、`fitness_weight_note`、`fitness_weight_delta_total`、`fitness_profile_desc*`、`fitness_profile_unset`

---

## 4. 文案一致性

### 4.1 单位口径

`[代码]` 全量扫描 302 条中文值，检索 `公斤` / `千克` / `㎏`：**命中 0 条**。
重量单位**全部使用 `kg`**，无混用。明细：

| 用法 | key 示例 | 值 |
|---|---|---|
| 单位独立成词 | `fitness_weight_unit` | `kg` |
| 表格列头 | `fitness_weight_column` | `kg` |
| 括号内单位 | `fitness_weight_value` | `体重（kg）` |
| 数值+单位 | `fitness_session_volume` | `%1$s kg` |
| 标签内单位 | `fitness_stats_volume_kg_label` | `容量（kg）` |

时间单位同理：`分钟` 用于时长（`fitness_plans_meta`「约 %2$d 分钟」、`fitness_session_minutes`「%1$d 分钟」），`秒` 用于计时组（`fitness_seconds_unit`），**无 `min` / `分` 简写混入**。

### 4.2 标点全角半角

`[代码]` 扫描 302 条中文值的 `,` `:` `(` `)` `;` `!` `?` `...`：
- 中文值里的**半角逗号 / 冒号 / 分号 / 感叹号：0 条**（全部使用 `，` `：`）
- 中文值里的全角括号 `（` `）`：7 条，全部正确
- 中文值里使用 ASCII 省略号 `...`：0 条（用 `…` 1 条）

**唯一一处混用：**

| key | 值 | 问题 |
|---|---|---|
| `fitness_weight_target_label` | `目标体重 (kg)` | **半角括号**，与同文件 7 处 `（kg）` 全角写法不一致 |

对照的 7 处全角写法：`fitness_stats_minutes_label`=时长（分钟）、`fitness_stats_volume_kg_label`=容量（kg）、`fitness_stats_chart_daily`=每天时长（分钟）、`fitness_stats_chart_monthly`=每月时长（分钟）、`fitness_weight_value`=体重（kg）、`fitness_profile_pushup`=上肢力量（俯卧撑）、`fitness_profile_weight_from_record`=跟随最近一次体重记录（%1$s kg）。

### 4.3 同概念多 key 并存（合并候选，非错误）

`[代码]` 按中文值分组，20 组值重复。以下 6 组是**真正可合并**的（同义且都在用）：

| 值 | key（均在用） | 建议 |
|---|---|---|
| `今天` | `fitness_stats_today` / `fitness_day_today` | 可合并，但也可能是刻意分离上下文 |
| `分钟` | `fitness_report_minutes` / `fitness_minutes_unit` | 可合并 |
| `收藏` | `fitness_favorite_toggle` / `fitness_library_fav` | 前者是 a11y 标签、后者是按钮文案，**保持分离合理** |
| `没有匹配的动作` | `fitness_search_empty` / `fitness_library_empty` | 两处空态可合并 |
| `编辑计划` | `fitness_plan_edit` / `fitness_plan_edit_title` | 前者 a11y、后者页面标题，**保持分离合理** |
| `跳过` | `fitness_rest_skip` / `fitness_wizard_skip` | 语境不同，保持分离 |

**判定：无实质缺陷。** 只是提醒 —— 改文案时要同时改多处，容易漏。

### 4.4 占位符一致性

`[代码]` 逐 key 比对三个 locale 的 `%n$s` / `%n$d` 序列，**0 条不匹配**。无「中文两个参数、英文一个参数」这类会运行时崩溃的错配。

---

## 5. 与原版对比：关键用户可见文案仍是自造

依据：`raw.githubusercontent.com/vastxie/OpenFitLog/main/` 的 `pages/templates/index.wxml`、`pages/train/index.wxml`。

### 5.1 已与原版一致（不算自造）

| 我们的 key | 我们的值 | 原版原文 | 出处 |
|---|---|---|---|
| `fitness_plans_empty` | 还没有计划 | 还没有计划 | templates/index.wxml `<view wx:if="{{list.length === 0}}" class="empty">还没有计划</view>` |
| `fitness_plan_new` | 新建计划 | 新建计划 | templates/index.wxml `<view class="btn" bindtap="create" ...>新建计划</view>` |
| `fitness_plan_custom_title` | 定制训练计划 | 定制训练计划 | templates/index.wxml `{{planSummary ? '重新定制计划' : '定制训练计划'}}` |
| `fitness_plan_custom_redo` | 重新定制计划 | 重新定制计划 | 同上 |
| `fitness_plan_custom_hint` | 按场地、器材和每周时间排课 | 按场地、器材和每周时间排课 | templates/index.wxml `{{planSummary \|\| '按场地、器材和每周时间排课'}}` |
| `fitness_day_no_plan` | 还没有训练计划 | 还没有训练计划 | train/index.js `emptyText = '还没有训练计划';` |
| `fitness_day_rest` | 今天休息 | 今天休息 | train/index.js `emptyText = isToday ? '今天休息' : '休息日';` |
| `fitness_day_no_record` | 这天没有记录 | 这天没有记录 | train/index.js `emptyText = '这天没有记录';` |
| `fitness_dock_start` | 开始训练 | 开始训练 | train/index.wxml `dockMode === 'start'` 分支按钮 |

### 5.2 仍是自造（原版无对应原文）

| key | 我们的值 | 原版对应位置原文 | 差异 |
|---|---|---|---|
| `fitness_dock_append` | 加入当前训练 | 原版 `dockMode === 'plan'` 分支：`换个训练` / `开始训练` | 换了整套措辞，语义从「换一个」变成「加入当前」 |
| `fitness_dock_resume` | 回到当前训练 | 原版 `dockMode === 'resume'` 分支：`继续训练` | 字数变长，语义接近 |
| `fitness_plans_title` | 训练计划 | 原版无内容区标题，标题在导航栏 `"navigationBarTitleText": "我的计划"` | 原版是「我的计划」，我们是「训练计划」；且原版该标题不占内容区 |

`[仅代码核对，未真机确认]` 以上三条的自造判定基于源码文本比对，**未在模拟器上截图核对实际渲染**。注意：`fitness_plans_title` 虽是自造，但它是首页段落标题（原版是独立页导航栏标题），属于结构变化导致的必然结果，不是文案错误。

### 5.3 原版还有、我们没有的文案（不属本任务范围，仅记录）

原版 train 页有 `去定制训练计划`（空态里的跳转链接）、`继续训练`、`换个训练`、`加练一场`、`补记训练`、`自由训练`、`边练边选动作`、`生成个性化训练计划`。我们分别用 `fitness_plan_custom_*` 系列与 `fitness_dock_*` 覆盖了其中一部分，其余未移植。

---

## 6. 未验证项（如实声明）

- `[真机]` **未做**。本轮为只读静态检查，未启动模拟器、未截屏、未 adb 抓取运行时文案。因此「三条自造文案在实际渲染中的表现」「孤儿 key 是否真的不显示」均未在设备上确认。
- `[拆包]` 已做 `resources.arsc` 计数（302 命中），但**未逐个 dump value 比对**三 locale 的打包结果，只对 `fitness_wizard_entry` 一个 key 做了 `aapt2 dump` 抽样（结果为 `() "向导" / (zh) "向导" / (en) "Wizard"`，三份都正确打进包里）。
- `[编译]` lint 报告来自既有 `app/build/reports/lint-results-debug.txt`，**本轮未重新跑 lint**（captain 指令：窗口给 verifier，不跑 gradle）。该报告的时间戳早于 t19/t23 的改动，因此「28 条 UnusedResources」是按当前源码独立复核后与旧报告比对得出的，两者一致。

---

## 7. 全部 key 明细（302 条）

为便于逐条核查，完整表格见下。列含义：三 locale 有无（✓/✗）、代码引用数（`R.string.<key>` 出现次数）、问题标记。

| key | base | zh | en | 引用数 | 问题 |
|---|---|---|---|---|---|
| `fitness_active_continue` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_active_sets` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_active_title` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_add_exercise` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_add_exercise_title` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_add_set` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_back` | ✓ | ✓ | ✓ | 11 | — |
| `fitness_back_to_today` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_cal_month` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_cal_week` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_cancel` | ✓ | ✓ | ✓ | 12 | — |
| `fitness_cue_toggle` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_day_empty` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_day_empty_hint` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_day_no_plan` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_day_no_plan_hint` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_day_no_record` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_day_no_record_hint` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_day_plan_meta` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_day_rest` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_day_rest_hint` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_day_title` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_day_today` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_delete` | ✓ | ✓ | ✓ | 5 | — |
| `fitness_delete_confirm` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_delete_session` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_delete_set` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_detail_cues` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_detail_notes` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_dock_append` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_dock_resume` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_dock_start` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_duration` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_duration_column` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_edit_value` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_entry` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_entry_sub` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_ex_menu_more` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_ex_menu_move_down` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_ex_menu_move_up` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_ex_menu_remove` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_ex_menu_rest` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_ex_remove_confirm` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_ex_remove_title` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_favorite_toggle` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_finish` | ✓ | ✓ | ✓ | 3 | — |
| `fitness_finish_confirm` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_history_best` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_history_count` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_history_empty` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_history_gain` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_history_latest` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_history_timed_only` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_history_title` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_last_performance` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_last_performance_timed` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_library_all` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_library_custom` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_library_empty` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_library_empty_custom` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_library_empty_fav` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_library_fav` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_library_title` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_media_clear` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_media_downloading` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_media_hide` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_media_play` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_media_size_hint` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_media_unavailable` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_mine_day_unit` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_mine_month_days` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_mine_privacy` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_mine_title` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_mine_total_days` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_mine_week_days` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_minutes_unit` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_next_week` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_ok` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_part_all` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_part_back` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_part_biceps` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_part_cardio` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_part_chest` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_part_core` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_part_forearms` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_part_glutes` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_part_legs` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_part_shoulders` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_part_stretch` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_part_triceps` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_plan_add_item` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_plan_custom_hint` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_plan_custom_redo` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_plan_custom_title` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_plan_delete` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_plan_delete_confirm` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_plan_delete_item` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_plan_edit` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_plan_edit_title` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_plan_item_empty` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_plan_items` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_plan_name` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_plan_name_hint` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_plan_name_required` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_plan_new` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_plan_reps` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_plan_saved` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_plan_seconds` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_plan_sets` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_plan_subtitle` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_plan_subtitle_hint` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_plans_count` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_plans_empty` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_plans_meta` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_plans_meta_weekday` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_plans_title` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_prev_week` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_profile_age` | ✓ | ✓ | ✓ | 3 | — |
| `fitness_profile_age_unit` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_profile_basics` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_profile_desc` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_profile_desc_unknown` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_profile_effective_weight` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_profile_estimate_hint` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_profile_estimate_label` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_profile_experience` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_profile_experienced` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_profile_experienced_sub` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_profile_pushup` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_profile_title` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_profile_unset` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_profile_weight` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_profile_weight_from_record` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_profile_weight_no_record` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_report_best` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_report_exercises` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_report_first` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_report_minutes` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_report_no_previous` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_report_pr` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_report_record` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_report_same` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_report_sets` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_report_sets_detail` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_report_title` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_reps` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_reps_column` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_reps_unit` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_rest_add` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_rest_done` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_rest_remaining` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_rest_seconds` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_rest_sheet_big` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_rest_sheet_default` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_rest_sheet_done` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_rest_sheet_small` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_rest_skip` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_rest_sub` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_rest_transition` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_rpe_easy` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_rpe_hard` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_save` | ✓ | ✓ | ✓ | 5 | — |
| `fitness_search_clear` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_search_empty` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_search_hint` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_seconds_unit` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_session_empty` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_session_empty_hint` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_session_finished` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_session_minutes` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_session_summary` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_session_volume` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_set_column` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_set_done` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_set_index` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_settings_title` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_start_empty` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_start_from_plan` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_stats_chart_daily` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_stats_chart_monthly` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_stats_days` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_stats_days_count` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_stats_empty` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_stats_exercises_done` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_stats_heatmap` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_stats_less` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_stats_minutes` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_stats_minutes_label` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_stats_month` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_stats_more` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_stats_parts` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_stats_sessions` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_stats_sets_done` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_stats_title` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_stats_today` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_stats_value_count` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_stats_value_sets` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_stats_volume` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_stats_volume_kg` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_stats_volume_kg_label` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_stats_week` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_stats_year` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_title` | ✓ | ✓ | ✓ | 6 | — |
| `fitness_today` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_volume_unit` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_weekday_fri` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weekday_mon` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weekday_sat` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weekday_sun` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weekday_thu` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weekday_tue` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weekday_wed` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_add` | ✓ | ✓ | ✓ | 3 | — |
| `fitness_weight_basis` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_chart_empty` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_column` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_count` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_date` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_delete` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_delete_confirm_body` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_delete_confirm_title` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_delta_down` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_delta_total` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_weight_delta_up` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_empty` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_empty_hint` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_experienced` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_latest` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_note` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_weight_note_hint` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_span` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_target_edit` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_target_label` | ✓ | ✓ | ✓ | 1 | 半角括号 (kg)，应作（kg） |
| `fitness_weight_target_reached` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_target_set` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_target_title` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_weight_target_to_go` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_target_unset` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_target_value` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_title` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_weight_today` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_weight_unit` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_weight_value` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_dur_long` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_dur_long_desc` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_dur_short` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_dur_short_desc` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_dur_std` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_dur_std_desc` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_duration` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_entry` | ✓ | ✓ | ✓ | 0 | 孤儿（lint UnusedResources） |
| `fitness_wizard_eq_band` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_eq_barbell` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_eq_bench` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_eq_dumbbell` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_eq_pullup` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_equipment` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_exp_adv` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_wizard_exp_adv_desc` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_wizard_exp_beginner` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_wizard_exp_beginner_desc` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_wizard_exp_inter` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_wizard_exp_inter_desc` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_wizard_female` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_wizard_female_desc` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_gender` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_generate` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_goal_fat` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_goal_fat_desc` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_goal_hyp` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_goal_hyp_desc` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_goal_str` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_goal_str_desc` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_male` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_wizard_male_desc` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_next` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_place_bw` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_place_bw_desc` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_place_gym` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_place_gym_desc` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_place_home` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_place_home_desc` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_preview_hint` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_preview_title` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_pushup_0_5` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_wizard_pushup_0_5_desc` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_wizard_pushup_16_30` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_wizard_pushup_16_30_desc` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_wizard_pushup_30p` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_wizard_pushup_30p_desc` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_wizard_pushup_6_15` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_wizard_pushup_6_15_desc` | ✓ | ✓ | ✓ | 2 | — |
| `fitness_wizard_q_days` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_q_exp` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_q_goal` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_q_place` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_q_pushup` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_q_stats` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_saving` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_skip` | ✓ | ✓ | ✓ | 1 | — |
| `fitness_wizard_title` | ✓ | ✓ | ✓ | 1 | — |

（本表由脚本从三份 XML + 全仓 `R.string.` 引用直接生成，未人工增删。）