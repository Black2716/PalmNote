# 健身模块集成改动清单（Review 用）

分支 `feature/fitness-module-worktree` · 基线 `56e79e7` · 规模 72 项（19 修改 / 53 新增），+1112 行

本文档给 review 与排期用：先看「高风险改动」，再按模块分组看全量清单，最后是已知未验证项。
判断依据来自实际代码与可运行结果，不是推断；未验证的都标在最后一节。

---

## 一、需要优先决策的 4 项高风险改动

这 4 项改动**既有行为或系统约束**，不是新增模块，应优先 review。

### R1 · 放开网络权限（`app/src/main/AndroidManifest.xml`）

```diff
- <uses-permission android:name="android.permission.INTERNET" tools:node="remove" />
- <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" tools:node="remove" />
+ （改为正常声明，文件内附 12 行理由注释）
```

PalmNote 原本**显式移除**网络权限以证明"纯离线"，本次为动作演示视频放开。

| 项 | 说明 |
|---|---|
| 用途 | 仅下载动作 mp4（平均 1MB），缓存到 `filesDir/fitness_media` |
| 业务数据 | **仍全本地**：账单 / 生活 / 健身记录 / 体重都在 SQLCipher 库，不经网络 |
| 不内置的理由 | 整套素材 662MB（592 视频 + 592 海报），内置会让 APK 从 38MB 涨到 700MB，而单次训练只看 5–6 个动作 |
| 需要决策 | 若不可接受，需退回"无视频"方案：涉及 `FitnessMediaRepository`、`ExerciseDetailScreen`、`FitnessMediaSlugs` 三处 |

### R2 · debug 包名后缀（`gradle.properties`）

```properties
palmnote.debugApplicationIdSuffix=.fitwork
```

原因：本 worktree 与 `PalmNote-custom` **共享同一 `.git`**，两边 applicationId 都是 `com.palmnote`。
同设备上谁装谁覆盖，而两边 DB schema 不同（本项目 28 / 另一侧 WIP 27），覆盖后 Room 的 identity 校验必然崩溃。

| 项 | 说明 |
|---|---|
| 作用域 | 仅 debug；release 仍是 `com.palmnote` |
| 风险 | CI 或他人若依赖 `com.palmnote` 跑 debug 自动化，会找不到包 |

### R3 · detekt 对 11 个数据文件关闭 LargeClass（`config/detekt/detekt.yml`）

```yaml
LargeClass:
  excludes: ['**/domain/util/FitnessChest.kt', ...]  # 共 11 项
```

理由：动作库是**静态数据**不是逻辑类。已按部位拆成 11 个文件，再往下只能按字母或 id 区间切，对读代码无帮助。
**逻辑类（ViewModel / Repository / Screen）仍受此规则约束。**

### R4 · DB 版本 24 → 28，连升 4 级

| 版本 | 迁移文件 | 内容 | 性质 |
|---|---|---|---|
| 25 | `Migration24To25.kt` | 建 `fitness_sessions` / `fitness_sets` / `fitness_templates` | 纯新增 |
| 26 | `Migration25To26.kt` | `fitness_weights` + `epochDay` 唯一索引 | 纯新增 |
| 27 | `Migration26To27.kt` | `fitness_sets.restSec`（组间休息） | 纯新增列 |
| 28 | `Migration27To28.kt` | `fitness_sets.rpe`（主观强度） | 纯新增列 |

全部纯新增，默认值保证老数据升级后行为不变。已注册到 `HiltModules`，并有 schema 契约测试。
`core/schemas/*.json`（25–28）**必须一并提交**，否则迁移测试无法运行。

> 27 与 28 是后续两个批次加的，未事先请示；此处补记账。

---

## 二、按模块分组的全量清单

### A. 数据层（core，19 个新文件）

| 文件 | 说明 |
|---|---|
| `entity/Fitness.kt` | 3 张表：Session / Set / Template；Set 含 `restSec`、`rpe` |
| `entity/FitnessWeight.kt` | 体重，`epochDay` 唯一（一天一条） |
| `dao/FitnessSessionDao.kt` | 会话 / 组 / 统计 / 历史曲线 / 上次成绩 / 区间统计 |
| `dao/FitnessTemplateDao.kt` | 计划模板 |
| `dao/FitnessWeightDao.kt` | 体重 |
| `migration/Migration24To25.kt` ~ `Migration27To28.kt` | 4 个迁移 |
| `schemas/…/25–28.json` | Room 导出 |
| `domain/model/Fitness.kt` | 领域模型 |
| `domain/repository/FitnessRepository.kt` | 仓储契约（含 RPE、统计区间、训练总结） |
| `domain/repository/FitnessMediaRepository.kt` | 媒体契约 |

### B. 动作库（11 个数据文件，314 条动作）

`FitnessChest / Back / Shoulders / Biceps / Triceps / Forearms / Legs / Glutes / Core / Cardio / Stretch.kt`

从 OpenFitLog 逐条移植。**review 建议抽查 5–10 条与原始数据比对**，不必逐条读。

### C. 领域逻辑（5 个新文件）

| 文件 | 内容 | 单测 |
|---|---|---|
| `FitnessExercises.kt` | 索引 + 搜索（名称/英文名/器械/目标肌群，包含匹配） | 10 |
| `FitnessPlans.kt` | 计划实例化 + 起始重量估算（6 因子）+ 拉伸包 | 11 |
| `FitnessRest.kt` | 休息时长规则（复合 150s / 孤立 90s / 计时 45s） | 15 |
| `FitnessWizard.kt` | 向导引擎：7 个参数全部真实生效 | 12 |
| `FitnessMediaSlugs.kt` | 314 个 id → 素材站 slug 映射 | — |

### D. 应用层（app）

| 文件 | 说明 |
|---|---|
| `data/repository/FitnessRepositoryImpl.kt` | 仓储实现：RPE 修正起始重量、区间统计聚合 |
| `data/repository/FitnessMediaRepositoryImpl.kt` | 媒体下载 + `filesDir` 缓存 + Referer |
| `ui/fitness/`（**23 个文件**） | 见下表 |

**23 个 UI 文件**

| 类别 | 文件 |
|---|---|
| 页面（9） | `FitnessScreen`（首页 + 周/月历）、`FitnessSessionScreen`、`SessionReportScreen`、`ExerciseDetailScreen`、`FitnessWeightScreen`、`FitnessProfileScreen`、`FitnessStatsScreen`、`FitnessPlanEditScreen`、`FitnessWizardScreen` |
| ViewModel（9） | 上述页面各自的 VM |
| 组件（5） | `ExerciseHistoryCard`、`ExercisePickerSheet`、`FitnessImageLoader`、`FitnessImageLoaderHolder`、`SessionReportRules` |

### E. 测试（17 个测试文件）

| 测试类 | 用例 |
|---|---|
| `FitnessRestTest` | 15 |
| `FitnessWizardTest` | 12 |
| `FitnessPlansTest` / `FitnessEstimateTest` | 11 + 11 |
| `FitnessFavoritesAndSortTest` | 9 |
| `FitnessStatsRangeTest` | 8 |
| `FitnessRpeWeightFactorTest` | 7 |
| `Migration26To27SchemaTest` / `Migration27To28SchemaTest` | 6 + 5 |
| 其余（Catalog / RestByGoal / HistoryPoint / TemplateContract / PlanEditVM / SessionReportRules / MediaSlugs / Migration24To25、25To26） | 约 23 |

### F. 接线改动（7 个既有文件）

| 文件 | 改动 |
|---|---|
| `PalmNoteApp.kt` | 启动时初始化 `FitnessImageLoaderHolder`（含失败降级） |
| `di/HiltModules.kt` | 注册 4 个迁移 + 仓储绑定 |
| `ui/navigation/Routes.kt` / `AppNavigation.kt` | 7 条新路由 |
| `ui/dashboard/DashboardCards.kt` / `DashboardScreen.kt` | 首页「Workout log」入口 |
| `res/values*/strings.xml`（3 个） | 约 130 条文案 |
| `ui/theme/Color.kt` | `ModuleFitness = 0xFF5C7A52` |

---

## 三、与原版的差异及处理结论

原版 12 个页面，**10 个已对齐，2 个架构上不做**。

| 原版页 | 处理 |
|---|---|
| train / session / exercise-detail / templates / template-edit / plan-wizard / summary / weight / profile / exercises | 已对齐（summary 拆为"单次总结" + "长期统计"两页） |
| mine | **不做**：PalmNote 无独立"我的"，设置走全局 |
| privacy | **不做**：local-first 无网络无权限场景（R1 放开后仅视频下载，已在注释说明） |

对齐过程中补齐的差异：收藏、计划按星期排序、RPE、统计页、目标体重、周/月日历、向导 7 参数生效。

---

## 四、已知未验证项（必须知悉）

| 项 | 状态 |
|---|---|
| **6 个新增/改动 UI 未真机验证** | `FitnessProfileScreen`、`FitnessStatsScreen`、目标体重卡、月历、RPE chips、收藏。模拟器启动需提权，未在本批次申请 |
| **124 个 native SQLite 测试无法运行** | `sqlite4java.dll` 解压/加载被环境拦截。**迁移测试只做了 schema JSON 静态校验**，未跑真实升级 |
| 视频播放 | 已由人工确认为可用 |
| 累计构建状态 | `detekt 0 weighted issues` / `lint 0 errors, 530 warnings` / APK 41,972,405 bytes |

---

## 五、建议的 review 顺序

```
1. R1 网络权限          ← 先决策，它决定整个模块形态
2. R4 DB 迁移 4 级       ← 4 个文件，每个 20~30 行
3. R2 / R3 配置放宽      ← 5 分钟可看完
4. C 组领域逻辑 5 个文件  ← 核心，有 62 个测试兜底
5. D 组 23 个 UI 文件    ← 量大风险低，可抽查
6. B 组 11 个数据文件    ← 抽查，不必全读
```

---

## 六、遗留风险

1. **R1 若不通过**，媒体链路需整体退化为"无视频"，涉及 3 个文件与 1 个数据映射表。
2. **DB 连升 4 级**是本次改动最重的一条；虽全为纯新增，仍建议在真实升级路径上手工验证一次（正常 TEMP 环境或 CI）。
3. 未真机验证的 6 项 UI 存在布局/交互问题的可能，建议合并前集中走查一次。

---

## 七、UI 精致度改造（后续批次）

功能对齐完成后追加的一轮纯视觉改造。**不动状态流、业务逻辑、数据层与字符串 key。**

### 7.1 新增的基础文件

| 文件 | 内容 |
|---|---|
| `core/ui/theme/FitnessTokens.kt` | `FitnessRadius`（card 16 / control 12 / small 10）、`FitnessIcon`（inline 16 / action 20 / hero 24）、`FitnessNumerals`（tnum 等宽数字三档样式）、`FitnessSize`（setRow 44 / doneVisual 22 / dayCell 34 / heatCell 26 / thumb 64） |
| `ui/fitness/components/FitnessSparkline.kt` | 统一折线组件 |
| `ui/fitness/FitnessCalendarSection.kt` | 从 FitnessScreen 拆出（268 行） |
| `ui/fitness/FitnessRestBar.kt` | 从 FitnessSessionScreen 拆出（108 行） |

### 7.2 复用现有组件（此前跳过组件库自行实现）

| 原实现 | 替换为 |
|---|---|
| 自绘部位徽标（3 套不同形状） | `StatusChip` |
| `StatCell` 内容 | `MiniStat` |
| 自绘区块标题 | `SectionHeader` |
| 手写 `LinearProgressIndicator` | `ProgressBar`（获得 800ms 缓动） |

### 7.3 结构性视觉改动

| 项 | 改前 | 改后 |
|---|---|---|
| 日历格 | 圆角矩形 + 1dp 描边 | **34dp 圆形**，无描边，三态靠底色（对齐原版 `68rpx` + `border-radius:50%`） |
| 组行高度 | 内容撑开 | **固定 44dp**（原版 `88rpx`） |
| 完成按钮 | 36dp 单一尺寸 | **22dp 视觉 + 44dp 触摸区** |
| 数值文本 | 默认字宽 | **等宽数字**（`tnum`） |
| 视频区圆角 | 16dp（与卡片同） | 12dp（降到控件档，避免"视频像大卡片"） |
| 折线 | 两份几乎相同的实现 | 合并为一份 |

### 7.4 量化结果

| 指标 | 改前 | 改后 |
|---|---|---|
| 硬编码 dp 值 | 83 处 / 22 种取值 | **37 处** |
| 图标尺寸种类 | 6 种（16/18/20/22…） | **3 档**（16/20/24） |
| 圆角语义 | 3 档混用，语义不清 | **4 档按用途**（卡片/控件/小件/圆形） |
| `FitnessScreen.kt` | 779 行 | **558 行**（+268 行新文件） |

### 7.5 未验证

**本轮全部 UI 改动只经过编译与静态检查，未真机验证。** 需人眼确认的重点：

1. 圆形日历格在深色主题下的对比度
2. 22dp 完成按钮的实际触达体验
3. 等宽数字在中文混排下的字距
4. 组行固定 44dp 后，长动作名是否会挤压右侧完成按钮

### 7.6 已知未完成

- `FitnessSessionScreen.kt` 仍有 834 行：原计划拆成 3 个文件，实际只拆出 `RestBar`。组行渲染链（`SetRow` → `WeightCell`/`RepsCell`/`DoneToggle`/`RpeChips`）耦合度高，强行拆分会产生大量参数传递。
- 主色保留 PalmNote 的 `#5C7A52`（橄榄绿），未改成原版 `#16A365`——按产品决定。

