# PalmNote 界面审计优化实施计划

> **执行方式：** 按任务边界由多个线程并行实施；每个线程只负责指定文件，最后由主线程整合审查。不要提交代码。

**目标：** 修复 `docs/ui-visual-audit-2026-12-11.md` 中证据充分的 P2/P3 视觉与本地化问题，同时保护工作树里已有改动。

**方案：** 在界面层修复问题。各线程在编辑前复核相关文件差异，按互不重叠的文件集合工作，并为改动补充针对性验证。对缺少当前截图佐证或仅属推断的问题，明确限制处理范围。

**技术栈：** Kotlin、Jetpack Compose Material 3、Android 字符串资源、仓库现有 Gradle 单元测试、Lint 与构建检查。

**依据：** `docs/ui-visual-audit-2026-12-11.md`

## 全局约束
- 保留所有已有的暂存、未暂存和未跟踪改动；编辑前立即查看对应文件的差异。
- 不改业务行为、持久化数据或数据库结构；不提交、不推送。
- 新增资源时保持简体中文、默认资源与英文资源的键一致。
- Gradle 命令串行执行，每次都带 `--no-configuration-cache`。
- 仓库完整检查命令：`./gradlew :app:detekt :core:detekt :app:lintDebug :app:assembleDebug --no-daemon --no-configuration-cache`。
- Vault 表单密度属于无当前截图佐证的结构推断，本轮先不改字段层级；避免基于证据不足的判断改变录入流程。

## 重点复核项
1. 首页自定义卡片颜色及渐变两端：确认月收入数值在所有支持的卡片颜色、深浅主题下都清晰可读。
2. 账单类型筛选与选择器：确认选中文字清晰，窄屏英文用户能发现并完整查看 Transfer。
3. 空状态提示和引导 CTA：按实际背景复核深浅主题下的对比度。
4. 健身统计无数据时：确认不再显示容易被误认为数据的空网格，同时保留首次训练路径。
5. 英文健身日期：确认星期、区间标题和提示按当前语言格式化，并覆盖月份、年份边界。

---

### 任务一：首页与共享文字对比度

**文件：**
- 修改：`app/src/main/java/com/palmnote/ui/dashboard/DashboardCards.kt`
- 必要时修改：`core/src/main/java/com/palmnote/ui/theme/Color.kt`
- 修改：`app/src/main/java/com/palmnote/ui/components/ModuleEmptyState.kt`
- 测试：`app/src/test/java/com/palmnote/` 下对应首页、主题和空状态测试

**接口约束：**
- 除非确实需要小型展示层辅助函数，保持现有 Composable 签名不变。
- 空状态调用方继续提供文案、操作和模块强调色。

- [x] 检查首页收入文字与渐变两端的对比度，覆盖预设卡片颜色；实现展示层对比度修复，并测试代表性的浅/深主题及卡片颜色组合。
- [x] 移除 `ModuleEmptyState` 提示文字的 70% 透明度，同时保留字号层级；增加针对显示颜色或透明度的验证。
- [x] 运行对应测试。

### 任务二：账单类型选择与报销摘要文案

**文件：**
- 修改：`app/src/main/java/com/palmnote/ui/bills/BillScreen.kt`
- 修改：`app/src/main/java/com/palmnote/ui/bills/AddBillScreen.kt`
- 测试：`app/src/test/java/com/palmnote/ui/bills/` 下账单界面/资源测试；必要时扩展现有复数资源测试

**接口约束：**
- 保持现有 `BillType` 和筛选状态模型。
- 保留横向滚动行为；尽可能完整显示英文选项，或提供明确的溢出提示。
- 复数资源由任务三统一维护，键为 `R.plurals.reimbursement_pending_card_subtitle`，参数依次为数量和剩余金额。

- [x] 调整筛选项和新增账单选择器的选中态文字或底色，使浅色、深色主题下文字清晰；继续用文字和图标表达类型，不能只靠颜色区分。
- [x] 确保窄屏下英文 Transfer 不会在静止状态下无提示地截断；验证完整选项可见或可滚动到达。
- [x] 将英文报销摘要改为 Android 复数资源，并验证数量 1 和 2；若中文和默认文案不区分单复数，保持文案含义不变。
- [x] 测量筛选项与类型选择器的实际语义触控边界；只有确认小于 48dp 时才扩大点击区域，并用测试验证。
- [x] 运行对应账单与资源测试。

### 任务三：新手引导与默认启动页发现性

**文件：**
- 修改：`app/src/main/java/com/palmnote/ui/onboarding/OnboardingScreen.kt`
- 修改：`app/src/main/java/com/palmnote/ui/settings/GeneralSettingsScreen.kt`
- 修改：`app/src/main/java/com/palmnote/ui/navigation/AppNavigation.kt`（只改默认启动页映射；先核对已有导航差异）
- 修改：`app/src/main/res/values/strings.xml`、`app/src/main/res/values-zh/strings.xml`、`app/src/main/res/values-en/strings.xml`（只做局部资源改动，保留当前健身资源差异）
- 测试：`app/src/test/java/com/palmnote/ui/onboarding/` 和 `app/src/test/java/com/palmnote/ui/navigation/` 下对应测试

**接口约束：**
- 新增本地化资源键 `onboarding_mod_fitness_title`、`onboarding_mod_fitness_body`；默认启动页仍使用既有字符串值 `fitness`，展示名称复用 `R.string.fitness_title`。
- 保持 `OnboardingBottomBar` 的页面跳转回调和页面强调色选择逻辑；Fitness 页继续使用 `ModuleFitness`。

- [x] 根据 CTA 当前实际底色选择文字颜色，不再固定使用全局 `onPrimary`；测试已确认对比度偏低的浅/深色模块与安全页颜色组合。
- [x] 在新手引导的模块介绍中增加 Fitness，并在默认启动页选项中增加 Fitness；打通所选项到 `TabFitness` 的启动映射。
- [x] 在三套资源中为报销摘要添加同名 plural：英文提供 `one`/`other`，中文和默认资源提供 `other`，支持任务二的单复数文案。
- [x] 运行对应引导、默认启动页与资源测试。

### 任务四：健身统计与文字颜色

**文件：**
- 修改：`app/src/main/java/com/palmnote/ui/fitness/FitnessStatsSections.kt`
- 复核后按需修改：`FitnessViewModel.kt`、`FitnessStatsViewModel.kt`、`FitnessStatsScreen.kt`、`FitnessRepositoryImpl.kt`、`FitnessRestBar.kt`、`FitnessSessionScreen.kt`、`FitnessSetList.kt`、`ExerciseHistoryCard.kt`；逐一检查已有差异，只改不冲突的代码段。
- 测试：`app/src/test/java/com/palmnote/ui/fitness/` 下对应健身统计/日期展示测试

**接口约束：**
- 健身仓库和领域层的日期值保持与语言无关；仅在 UI 层格式化显示。
- 不改统计桶和统计数据模型。

- [x] 当展示桶的训练分钟数全部为 0 时跳过柱状图卡片；保留现有汇总和热力图空状态，并测试全零与有数据两种情况。
- [x] 复核健身页面仍存在的中文星期/区间日期硬编码，改为按当前语言格式化；测试简中、英文以及跨月/跨年边界。
- [x] 深色表面上的健身文字和图标使用 `fitnessTint()`，装饰性填充继续使用 `ModuleFitness`；复核深浅主题分支。
- [x] 运行对应健身测试。

### 本轮暂缓项

- Vault 新建/编辑表单的低频字段收起建议暂缓：当前只有源码结构推断，缺少新建流程截图和录入任务证据；本轮不改变表单层级。
- 触控目标只按 Compose 实际语义边界测量结果处理，不把源码高度估算直接当作已证实问题。

### 任务五：整合审查与验证

**文件：**
- 检查各任务的最终差异；不要改动无关的用户已有改动。

- [x] 运行本轮改动对应的重点测试。
- [x] 按仓库要求串行运行完整 Gradle 检查。
- [x] 检查 `git diff --check` 和最终 `git status`；报告因证据边界而暂缓的审计项。
