# 健身模块逐屏统一性改造实施计划

> **For agentic workers:** Native implementation in this session; verify each task before moving on.

**Goal:** 让健身模块各屏沿用 PalmNote 账单/生活模块的共同视觉语言，优先统一顶栏、日历、切换控件和页面密度。

**Architecture:** 保留健身既有业务状态与导航，基于仓库现有共享组件和生活模块布局模式做局部适配；不另建一套通用设计系统，不改动无关业务流程。验证以现有单测、detekt/lint/build 与模拟器逐屏复核为主。

**Tech Stack:** Kotlin、Jetpack Compose、Material 3、现有 PalmNote UI 组件。

**Spec:** 本轮逐屏视觉与交互评审结论（对照 `.qa-review/` 截图及 `LifeScreen.kt` / `LifeMonthCalendar.kt`）。

## Global Constraints
- 保留已有健身业务功能、路由和状态语义。
- 继续使用项目现有主题色、间距、形状及共享组件。
- 不清理或重置工作区中既有未提交改动；不提交、不推送。

## Review Focus
- 周/月切换日历高度变化不能继续把训练内容推上推下：覆盖周/月状态的布局断言与模拟器切换复核。
- 健身首页与生活/账单页顶栏、日历标题、信息层级必须统一：对照逐屏截图检查。
- 健身二级页青色/绿色强调色不一致：检查主要页面是否都引用统一主题色。
- 统计时间筛选、总结内容密度及动作库窄屏可用性：分别做视觉与触控路径复核。

## 文件结构
- 修改 `FitnessCalendarSection.kt` 和必要的布局测试：统一日历标题/辅助信息与周月结构。
- 修改 `FitnessTrainScreen.kt`、`FitnessStatsScreen.kt`、`SessionReportScreen.kt`：统一首页/统计/总结的视觉密度和共用切换。
- 逐屏核对并按需修改 `FitnessMineScreen.kt`、`FitnessProfileScreen.kt`、`FitnessPlanEditScreen.kt`、`FitnessWizardScreen.kt`、`ExerciseLibraryScreen.kt`、`ExerciseDetailScreen.kt`、`FitnessWeightScreen.kt`、`FitnessSessionScreen.kt` 的顶栏/颜色/操作区。
- 必要时引用 `LifeScreen.kt`、`LifeMonthCalendar.kt`、`PillToggle.kt` 和顶栏组件定义，不重复实现。

### Task 1: 日历与首页共同框架
- [x] 对照生活页定位共享顶栏、日历与胶囊控件 API。
- [x] 让健身首页日历结构复用共同视觉层级，保持周/月切换区域尺寸稳定。
- [x] 运行日历布局回归测试（通过），模拟器复核周/月切换与日历显示。

### Task 2: 次级页面共同视觉语言
- [ ] 清点所有健身屏幕的顶栏、强调色、胶囊切换和底部固定操作。
- [ ] 按实际共用组件统一颜色与控件，避免业务重写。
- [ ] 补充或调整有明确布局/行为回归风险的测试。

### Task 3: 统计、总结和动作浏览
- [x] 统计筛选采用与生活模块一致的胶囊控件。
- [ ] 总结页在保留关键训练数据的前提下补足有意义的信息层级，消除空旷感。
- [ ] 检查动作库列表密度、详情大图和底部 CTA 在目标模拟器上的视觉占比与可操作性。

### Task 4: 验证与逐屏复核
- [ ] 执行仓库要求的 detekt、lint 与 debug 构建命令（同一时刻只运行一个 Gradle 命令）。
- [ ] 安装并逐屏检查健身入口及主要二级路径，记录并修复发现的问题。
- [ ] 复查 Git diff，确保无无关回滚、提交或推送。
