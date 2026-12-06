# 健身模块 UI 对齐 · 最终汇总

> 生成时间：2026-12-06
> 对照源：`github.com/vastxie/OpenFitLog` 的 12 个 pages（`app.json` 权威清单）
> 本模块：`app/src/main/java/com/palmnote/ui/fitness/`（33 个 kt 文件）
> 构建：BUILD SUCCESSFUL / detekt 0 weighted / lint 0 errors / APK 42,929,638 B

---

## 一、审计方法（这次为什么可信）

第一轮动作库页**只读了 2 条 CSS 就动手**，漏掉列数、图注行数、器材分组、收藏/自定义分类、心形图标、封面回落共 5 项，返工一次。

根因之一是我的抓取脚本有 bug：

```js
content.replace(/<[^>]+>/g, "")   // 把 JS 里的 a < b、箭头 => 一起吃掉
```

实测丢失量：

| 文件 | 真实 | 我读到 | 覆盖 |
|---|---|---|---|
| `exercises/index.wxml` | 2,268 B | 372 B | **16%** |
| `summary/index.wxml` | 4,694 B | 1,192 B | **25%** |
| `summary/index.js` | 5,671 B | 4,722 B | 83% |
| `utils/storage.js` | 59,682 B | 54,206 B | 91% |

**动作库那页我实际只读到 16% 的 wxml**，所以漏 5 项是必然。

修正后改为：raw 直取 + 整串读取（WXML/JS/WXSS 都不是 HTML，不需要去标签），并要求每份审计在文首写**完整性凭证**（字节数 + 函数名数 + 选择器数，用与正文不同的实现去数再对账）。

---

## 二、11 个界面对照总表

| # | 我们 | 原版页 | 审计差异 | P0 | 已改 | 不做/不适用 | 剩余 P2 |
|---|---|---|---|---|---|---|---|
| 1 | `FitnessScreen` | `pages/train` | 6 | 2 | 5 | 1 | — |
| 2 | `FitnessSessionScreen` + `FitnessSetList` + `FitnessExerciseCard` + `FitnessRestBar` + `ExerciseMenuCallbacks` | `pages/session` | **31** | 6 | 9 | 3 | 19 |
| 3 | `ExerciseDetailScreen` | `pages/exercise-detail` | **54** | 0（P1×14） | 3 | 2 | 49 |
| 4 | `FitnessScreen` 的 Plans 区 | `pages/templates` | **54** | 11 | 3 | 3 | 48 |
| 5 | `FitnessPlanEditScreen` | `pages/template-edit` | **62** | 2 | 2 | 3 | 57 |
| 6 | `FitnessWizardScreen` | `pages/plan-wizard` | **26** | 3 | 4 | 2 | 20 |
| 7 | `FitnessProfileScreen` | `pages/profile` | 22 | 3 | 3 | 1 | 18 |
| 8 | `FitnessStatsScreen` + `FitnessStatsSections` | `pages/summary` | **28** | 6 | 12 | 2 | 14 |
| 9 | `FitnessWeightScreen` | `pages/weight` | 19 | 2 | 3 | 4 | 12 |
| 10 | `FitnessMineScreen` | `pages/mine` | 18 | 3 | 3 | 1 | 14 |
| 11 | `ExerciseLibraryScreen` | `pages/exercises` | 已重写验收 | — | 6 | 1 | — |
| — | （原版有、我们不做） | `pages/privacy` | — | — | — | 不适用 | — |
| | **合计** | | **≥320** | **≥38** | **≥53** | **21** | **≥241** |

> 「剩余 P2」多为图标形状、间距微调、字号档位这类逐项打磨项，明细在各 `docs/fitness-align-*.md`。

---

## 三、三批改造的完整清单

### 批次 A · 纯 bug（3 项）

| 项 | 问题 | 依据 | 状态 |
|---|---|---|---|
| A1 | 拉伸包被挂两次 | 原版 `default-templates.js` 只在末尾 `forEach(push)` 一次；我们写 `stretch + tuned + stretch`，3 天计划全周多 12 组无效拉伸 | ✅ |
| A2 | 热力格塞日期数字 | 原版 `.heat-cell` 是 **12dp 空方块**，内部无文本；我们塞 15sp 数字必然溢出 | ✅ |
| A3 | 生成计划无上限累积 | 原版 `applyGeneratedPlan` 先 `recordDeleted` 旧的 generated 再写；我们纯 insert | ✅ |

A3 需要新增 `FitnessTemplate.generated` 字段 → **DB 28→29**。

### 批次 B · 低成本高收益（5 项）

| 项 | 内容 | 依据 |
|---|---|---|
| B1 | 隐私政策入口接线 | `PrivacyPolicyScreen` 与路由已存在，只缺入口 |
| B2 | 列表行高 ≥48dp | 原版 `.card .row { min-height: 104rpx }` = 52dp |
| B3 | 性别选中态改实心主色 | 原版 `.opt.on { background: var(--primary) }` |
| B4 | 计时单位按部位折算 | 原版 `timedUnit`：cardio ÷60、stretch ÷1。我们「1200 秒」→「20 分钟」 |
| B5 | （含在 B4） | — |

### 批次 C · 结构性缺失（6 项）

| 项 | 内容 | 依据 |
|---|---|---|
| C1 | 我的页训练天数看板 | 原版 mine 第一张卡就是「本周/本月/累计」三列，整卡可点进统计 |
| C2 | 动作详情底部三态按钮 | 原版 `.dock` start/append/resume/none |
| C3 | 训练页加组/删组 | 原版 `.add-set` + `bindlongpress` + 至少留一组 |
| C4 | summary 柱状图 + 部位分布 + 汇总两行 | 原版 `drawChart` + `.parts` + 两个 `.row` |
| C5 | templates 副标题 + 空态 + 主按钮 | 原版 `周X · N 个动作 · 约 M 分钟` |
| C6 | 年热力图 53 列横向 + 月视图日期数字 | 原版 `heat-cols` 按周分列 + `mheat-grid` 显日期 |
| C7 | 动作三点菜单四项 | 原版 `openExMenu`：休息时长/上移/下移/移除 |
| C8 | KPI 口径 + 千分位 | 原版 `训练次数 / 时长 / 容量` + `formatThousands` |

---

## 四、明确「不做」的项（附理由）

这些不是漏做，是判断后决定不做，理由都在代码或文档里：

| 项 | 理由 |
|---|---|
| `extraLogs`（拉伸/有氧单独打卡） | 本模块数据模型无此概念；原版 `storage.js:667` 注释证其是**旧版残留，只读保留** |
| 换动作大休 `transRestSec` | 需落库字段（表结构变更）或推翻 `FitnessRest.kt` 既有声明，两者都不该夹在「加个三点菜单」里 |
| 身高字段 | 原版 `heightCm` 在 `utils/config.js` **0 命中**、`default-templates.js` 因子链无 height 项 —— **填了零影响**，抄死字段是最坏结果 |
| 封面失败回落剪影 | 无剪影素材；改用「部位名居中」，比纯灰更有信息量且不新增资源 |
| 库页封面占位图 | 外层 Box 已有 `surfaceVariant` 底色，灰格是**设计好的降级态**而非缺陷 |
| `ModuleCard` 内边距 12→16dp | 全局组件，影响账单/生活等所有模块，需跨模块确认 |

---

## 五、过程中的失误记录（供后来人避免重演）

### 我的失误

| 类型 | 次数 | 例子 |
|---|---|---|
| **凭印象编数值并写成注释** | 3 | 编造 `44rpx`（原版无此值）、热力格 26dp/10dp（实际 12dp/2dp）、表头 20dp（实际 32dp） |
| 抓取脚本吃掉内容 | 1 | `/<[^>]+>/g` 正则丢失最多 84% 内容，导致「原版函数未定义」这个**完全错误的结论**，并据此否决了一个功能 |
| 读取方式失误 | 1 | `cat` 一个目录时把 `Is a directory` 吞掉，误判锁文件为空残留 |
| 调度失误 | 2 | 两个 gradle 并发争用 `app/build`；同一文件派给两个成员 |
| 修正传递丢失 | 1 | 32dp 表头在文件拆分时被带回旧值 20dp |

### 成员独立纠正我的 5 条

| 谁 | 纠正内容 |
|---|---|
| reviewer | `getNextPlannedInfo` **有定义**（`storage.js:436-453`），我的「原版有缺陷」结论错误 |
| impl | 体重**一天多条**（`addWeightLog` 不去重），我说「一天一条是设计使然」错了 |
| verifier | 锁文件不是空残留，`hardware-qemu.ini.lock` 是**目录**含 pid 62916 |
| verifier | FAB「仍被压」是我的误判 —— 我看的是初始位置不是底部 |
| auditor-a/b/c | 同上纠正 `getNextPlannedInfo`（三人独立给出同一结论） |

### 环境的两个固定坑

| 现象 | 解法 |
|---|---|
| `Could not get file mode` / `NoSuchFileException` / `transformDebugClassesWithAsm FAILED` | 清 `app/build/kspCaches`、`app/build/generated/ksp`，构建加 `--no-configuration-cache` |
| `Could not connect to Kotlin compile daemon` | 环境噪声，不影响结果；同一命令重跑通常即过 |

---

## 六、文档索引

| 文档 | 内容 |
|---|---|
| `docs/fitness-module-review.md` | 最早的集成 review（R1 网络权限 / DB 迁移 / detekt 放宽） |
| `docs/fitness-wxss-diff.md` | 逐项 wxss 数值对照（16 项，带选择器依据） |
| `docs/fitness-align-session.md` | 训练页 31 项（18.8 KB） |
| `docs/fitness-align-exercise-detail.md` | 动作详情 54 项（33 KB） |
| `docs/fitness-align-templates.md` | 计划列表 54 项（29 KB） |
| `docs/fitness-align-template-edit.md` | 计划编辑 62 项（40 KB） |
| `docs/fitness-align-planwizard.md` | 计划向导 26 项（26 KB） |
| `docs/fitness-align-profile.md` | 设置 22 项（18 KB） |
| `docs/fitness-align-summary.md` | 统计 28 项（23 KB，含 §13 落地记录） |
| `docs/fitness-align-weight.md` | 体重 19 项（19 KB） |
| `docs/fitness-align-mine.md` | 我的 18 项（19 KB） |
| `docs/fitness-restsec-vs-original.md` | 休息时长与原版逐档对照（含 +200% 的拉伸） |
| `docs/fitness-tint-classification.md` | 90 处 `ModuleFitness` 逐行分类（55 需提亮 / 35 保持） |
| `docs/fitness-ui-cleanup-log.md` | 结构与 token 整理记录 + 第 9 章「真机排查两条判定方法」 |
---

## 七、补充批次 D（并行四人）

在上表之后又做了 4 项，全部由 4 名成员并行完成：

| 任务 | 内容 | 状态 |
|---|---|---|
| D1 | templates 排序改周几升序（DAO + ViewModel 双改） | OK |
| D2 | 定制计划入口改整行卡（CustomPlanCard + splitSpecSummary） | OK |
| D3 | weight 删除二次确认 + 空态文案 + 补记日期 + 预填当前体重 | OK |
| D4 | profile 反白 bug 修复 + chevron + 三级墨色 + 图标 + 无障碍 | OK |

### D1 决定的由来

我原话要求「选中日置顶可保留为次要键」，auditor-b 反对：

> 原版只有周几升序，没有置顶；加回去会让「周一→周日」在选中某天时被打乱，和 S1 的字面要求自相矛盾。

**他是对的。** 我是从产品直觉出发，但那不是原版行为，而且会让「排序按周几」看起来像坏了。改为纯周几升序。

### D2 补了一个原版存在的表

auditor-c 原报告「本模块没有分化规格表，分化名未能确认，我没编造」。我查证后确认原版 getSplitSpec **确实存在**（7 个 case），于是补进 `FitnessPlans.splitSpecSummary()`：

```
1→全身  2→全身A/B  3→拉/推/腿  4→上肢/下肢  5→推拉腿+上下肢  6→推拉腿两轮  7→含1天拉伸
```

**他不编造是对的**；表很小，补上比留待办更有价值。

### D4 修了一个我自己造成的 bug

verifier 核实 B3 那轮发现：

```kotlin
.background(if (selected) fitnessTint() else surface)   // 填充用了 fitnessTint
color = if (selected) ModuleFitness else onSurface       // 但文字还是 ModuleFitness
```

浅色下 `fitnessTint() == ModuleFitness`（lerp 只在深色生效），**填充与文字同色，选中项的字几乎看不见**；深色下反而正常，所以只在浅色暴露。

我在 B3 只改了填充、漏了反白。已改为 `onPrimary`。

---

## 八、验证的层次（值得区分）

| 手段 | 能证明什么 | 不能证明什么 |
|---|---|---|
| 编译通过 | 语法与类型正确 | 行为正确、文案在包里 |
| detekt / lint | 静态规则 | 运行时行为 |
| **拆包验证** | 新符号/新文案**真的进了 APK** | 视觉与交互 |
| **真机截图** | 渲染与交互正确 | 性能与边界 |
| 单元测试 | 纯逻辑正确 | UI 与集成 |

**拆包验证是第一轮没有的**，由 auditor-a 首次使用（python zipfile 拆 1262 entries），之后变成标准动作。

一个坑：**private `@Composable` 编译后会被内联/改名**，dex 里按名找不到 —— 不是「没打进去」。impl 主动提醒了这一点，避免了假阴性判断。

---

## 九、最终状态

```
BUILD SUCCESSFUL
detekt:  0 weighted issues（app + core）
lint:    0 errors, 547 warnings, 7 hints
APK:     42,930,726 B
改动:    92 项（未提交）
文档:    15 份 docs/fitness-*.md
```

团队规模：7 名成员（captain + 6），共 26 个任务，除 t5（基线被并发污染而作废）外全部完成。
