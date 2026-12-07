# PalmNote Liquid Glass 全局返工 · 最终验收与交付说明

日期：2026-12-07
范围：`PalmNote-custom` 当前 Liquid Glass 返工工作树；本文件与 `00`–`03` 共同构成交付记录。
总判定：**视觉实现、代码审查和当前可用构建证据已完成；设备覆盖有补充证据；质量门禁仍保留一个未自动化的低严重度建议，历史 t26 终态为 reject（不得回写），并且定量性能、全主题/档位矩阵与完整单测未在最终轮次重新运行。因此不标记为所有验收面全部通过。**

## 1. 交付概览

本轮建立 core 共享 Glass token 与材质入口，在账单、生活、健身界面统一内容容器和层次，选择性地将导航 chrome、顶栏与模态承载接入共享 token。业务、数据和导航行为按契约冻结；Glass 限于克制的静态内容面与半透明 chrome。没有实时 backdrop blur、lens 或折射采样实现。

正式审查/验证终态与后续补充证据分开记载：

- t24 全局共享控件扩展：implementation 已完成；core/app Kotlin 编译、app/core Detekt、`git diff --check` 通过。
- t25 独立复核：**pass**。契约内共享控件、token/降级、文档与实现一致；检查回调、导航、insets、表单、sheet/dialog 行为；fitnessTint 浅/深对比检查通过。无 blocker/high finding。T5 自动化对比度测试建议仍在 Brooks Health 报告内。
- t26 最终运行/设备验证：历史 task 正式 verdict 为 **reject / failed**，因当时缺少浅色 Fitness Stats 页面截图；三条串行构建、APK 安装启动和 `git diff --check` 均通过。该 task 的原始终态不改写。
- t11 集成任务的终态为 **reject / failed**：其验收条件按字面要求导航文件未修改，与已批准的导航 chrome 视觉调整冲突；`AppNavigation.kt` 确有 `GlassSurface(CHROME)` 容器变更。review/源代码核对确认只改变视觉容器，tab 顺序、目的地、回调、状态、返回栈和安全区 inset 行为未变；`Routes.kt` 与数据源码无 diff。该终态属于验收条件与批准范围不一致，不表示检测到导航行为回归，也不改写该 task 结果。
- t26 之后补充的设备证据：captain 在相同 emulator-5554、Android 14/API34、已装 `com.palmnote.fitwork` 1.5.0/versionCode16 上切换 Light Mode 并实际打开 Fitness → Mine → Workout stats；浅色截图 `E:\code\tmp\dsh-android\screenshots\screenshot-emulator-5554-672.png`（1080×2340）显示 period tabs、metrics、training heatmap 与 chart。没有业务数据写入。这补齐了“浅色统计屏已实测”的证据，但**不回填或改写 t26 当时的 reject verdict**。
- t22 先前报告的浅色 Fitness contrast 问题已由 t24 token 修复，并由 t25 独立复核；这是后续修复与验证，不改变 t22 历史 verdict。当前 fitnessTint 浅色 `#58764D` / `#F8F6F3` 为 4.7327:1，深色 `#8DA286` / `#121212` 为 6.8199:1。

## 2. 最终工作树变更范围

本轮集成前，`docs/liquid-glass/00`–`03` 以及 Brooks Health ledger/draft/final 已作为未跟踪交付文件存在于当前工作树；本轮仅更新 `03-global-coverage-plan.md` 并新增 `04-final-acceptance.md`。本轮未修改 Brooks 报告、ledger 或分数。

截至本次集成前，工作树已有的实现变更文件如下。该清单按当前 `git diff --name-only` 与已完成实现任务汇总：

| 类别 | 源文件 |
|---|---|
| 记账 UI | `app/src/main/java/com/palmnote/ui/bills/AccountBookManageScreen.kt`、`BillDetailScreen.kt`、`BillScreen.kt`、`CalendarView.kt` |
| 生活 UI | `app/src/main/java/com/palmnote/ui/life/LifeRecordCard.kt`、`LifeScreen.kt`、`LifeStatsScreen.kt` |
| 健身 UI | `app/src/main/java/com/palmnote/ui/fitness/ExerciseDetailScreen.kt`、`ExerciseHistoryCard.kt`、`FitnessCalendarSection.kt`、`FitnessExerciseCard.kt`、`FitnessMineScreen.kt`、`FitnessPlanEditScreen.kt`、`FitnessProfileScreen.kt`、`FitnessScreen.kt`、`FitnessSessionScreen.kt`、`FitnessStatsScreen.kt`、`FitnessStatsSections.kt`、`FitnessTrainScreen.kt`、`FitnessWeightScreen.kt`、`FitnessWizardScreen.kt`、`SessionReportScreen.kt` |
| Core 共享控件 | `core/src/main/java/com/palmnote/ui/components/AppBottomSheet.kt`、`CommonComponents.kt`、`TopAppBars.kt`、新增 `GlassComponents.kt` |
| Core 主题/token | `core/src/main/java/com/palmnote/ui/theme/Color.kt`、`Theme.kt`、新增 `GlassPerformanceTier.kt` |
| 壳层 | `app/src/main/java/com/palmnote/ui/navigation/AppNavigation.kt`（仅导航容器材质变化；其视觉实现文件本身确有 diff，故不声称该文件未改） |
| 测试 | 新增 `app/src/test/java/com/palmnote/ui/theme/GlassPerformancePolicyTest.kt`，覆盖设备性能档位策略，不覆盖颜色对比率 |
| 交付文档 | `docs/liquid-glass/00-scope-and-boundaries.md`、`01-inventory.md`、`02-tokens.md`、`03-global-coverage-plan.md`、`brooks-health-ledger.json`、`brooks-health-draft.md`、`brooks-health-final.md` 均已存在于工作树；本轮只更新 `03` 并新增 `04-final-acceptance.md`。 |

**路径边界核对说明：**业务/数据源码（Room/DAO/迁移、DataStore、Repository、domain、ViewModel）及导航路由定义 `Routes.kt` 不在实现改动清单；三个功能模块均为 presentation 层文件。`AppNavigation.kt` 确实修改，用于底栏与 NavigationRail 的共享 CHROME 表面，因此“所有 navigation 文件均未改”不成立。review 证据报告其改动限于材质容器，tab 顺序、目的地、回调、状态、返回栈与安全区 inset 行为保持。当前全局 diff 中另有未跟踪的 `CON` 和 `local.properties.bak`，它们不属于 Glass 交付、不纳入变更说明；不触碰、不清理。

## 3. API 与 token 使用

唯一共享玻璃绘制 API：`core/src/main/java/com/palmnote/ui/components/GlassComponents.kt` 的 `GlassSurface`，材质枚举定义于 `core/src/main/java/com/palmnote/ui/theme/GlassPerformanceTier.kt`：

```kotlin
GlassSurface(
    modifier = modifier,
    shape = MaterialTheme.shapes.large,
    material = GlassSurfaceMaterial.CHROME,
) {
    content()
}
```

- `CONTENT` 为默认值：实色主题 surface、轻描边、无高光/阴影，承载内容。普通卡片继续优先使用 `ModuleCard`，两者不嵌套。
- `CHROME` 用于少量浮动导航/控制层：档位化半透明底、单向轻高光、单层描边，FULL 档最多 2dp 阴影。
- `GlassCard` 委托 `ModuleCard`；`GlassPill` 是轻量 badge；`GlassActionContent` 只提供 Row 布局。
- 顶栏、sheet/dialog、主按钮在既有组件中显式消费共享 token；没有另造 GlassTopBar / GlassDialog / GlassButton 等平行包装。

核心 token 定义在 `GlassTokens`：

| Token | FULL | REDUCED | MINIMAL |
|---|---|---|---|
| `chromeAlpha`（浅/深） | 0.80 / 0.70 | 0.90 / 0.86 | 1.0 |
| `chromeStroke`（浅/深 alpha） | 0.42 / 0.14 | 0.28 / 0.10 | outline |
| `highlightAlpha`（浅/深） | 0.24 / 0.12 | 0.14 / 0.08 | 0 |
| `chromeElevation` | 2dp | 0dp | 0dp |
| `topBarAlpha` | 0.94 | 0.97 | 1.0 |
| `modalAlpha` | 0.97 | 0.985 | 1.0 |
| `content` fill / 边界宽 | alpha 1.0 / 1dp | 不变 | 不变 |
| `accentControlForeground` | `#2B1A0F` | 不变 | 不变 |

性能档判定由 `resolveGlassPerformanceTier(isLowRamDevice, memoryClassMb, sdkInt)` 唯一负责：FULL 为非 low-RAM、memoryClass≥192MB、API≥33；REDUCED 为 memoryClass 128–191MB 或 API29–32；MINIMAL 为 low-RAM、memoryClass<128MB 或 API<29。具体语义、形状、间距和降级行为见 `02-tokens.md`。

## 4. 构建、测试和设备记录

### 当前 APK 与串行构建

最终验收轮依次运行，严格未并发 Gradle，均包含 `--no-configuration-cache`：

| 命令 | 结果 |
|---|---|
| `./gradlew :core:compileDebugKotlin --no-daemon --no-configuration-cache` | BUILD SUCCESSFUL，exit 0，34s，9 tasks up-to-date |
| `./gradlew :app:compileDebugKotlin --no-daemon --no-configuration-cache` | BUILD SUCCESSFUL，exit 0，26s，35 tasks up-to-date |
| `./gradlew :app:detekt :core:detekt :app:lintDebug :app:assembleDebug --no-daemon --no-configuration-cache` | BUILD SUCCESSFUL，exit 0，28s，101 tasks（1 executed，100 up-to-date） |
| `git diff --check` | exit 0，无输出 |

host 输出含 Android metrics settings 权限提示及 Gradle watcher `Couldn't open current thread, error = 5`；Gradle 任务仍成功。新产物 `app/build/outputs/apk/debug/PalmNote-1.5.0.apk` 通过 adb 安装成功，metadata 为 applicationId `com.palmnote.fitwork`、versionName `1.5.0`、versionCode `16`。

### 设备截图与操作

设备为 emulator-5554（AVD palmnote_wt，Android 14/API34，1080×2340）。测试为既有 demo/sample 数据；无新增账单、训练或生活记录提交。

| 主题 | 覆盖与截图 |
|---|---|
| Dark | Home/导航 `E:\code\tmp\dsh-android\screenshots\screenshot-emulator-5554-650.png`；Bills 日历/过滤/待处理卡/空态/CTA/底栏 `...\screenshot-emulator-5554-652.png`；Life 首页 `...\screenshot-emulator-5554-654.png`；Fitness 月视图/训练卡/主 CTA/底栏 `...\screenshot-emulator-5554-656.png`；Fitness Stats Month/heatmap `...\screenshot-emulator-5554-642.png`；Life 添加记录 sheet `...\screenshot-emulator-5554-638.png`。 |
| Light | Home `...\screenshot-emulator-5554-667.png`；Fitness Stats Month/metrics/heatmap/chart `E:\code\tmp\dsh-android\screenshots\screenshot-emulator-5554-672.png`。浅色统计图由 captain 后续补充实测，不改变 t26 历史 verdict。 |

实际交互抽查包括 Bills Expense 类型过滤（先前 t10）、Life New-record sheet 打开、Fitness Mine/Stats 导航与周/月切换；底栏滚动时仍固定可见。只观察已有屏幕与样本，不提交事务。Android OCR/Tesseract 不可用，部分 Compose 标签语义有限，截图为主要视觉证据。

## 5. 审查结论、已知缺陷与基线

- t6 shared chrome review：pass，无 blocker/high；低严重度建议更新过时 inventory，之后 t12 已同步。
- t7 Bills review：pass，presentation-only；本地 Bills glass wrapper 重复项后由 t13 删除并由 t14 复核通过。
- t14 Bills shared card 修复复核：pass。
- t20 Life repair review：pass；数据、记录、筛选、统计和导航路径未见变化。
- t25 全局共享控件独立复核：pass；包含色对比检查及 modal/form/navigation 行为复核。
- Brooks Health 报告 `brooks-health-final.md`：原 bounded changeset Health Dashboard 分数按原 ledger 保持，不在本次重算/改写；报告指出 T-GLASS-CONTRAST（T5，Suggestion）：添加确定性浅/深色对比 token 单测。目前测试仅断言 FULL/REDUCED/MINIMAL 档位。因报告、ledger、draft 未改，未重跑 Brooks finalize/check-report helper；没有生成新的 receipt/hash。
- 历史全量单测基线：一次记录 662 passed / 101 failed。96 个 Robolectric runner 因无法创建 `C:\Users\LCX\.robolectric-download-lock` 失败；另外 5 项既有断言失败，涉及 FitnessWizard stretch 边界、Migration24To25 的 `fitness_sets.restSec` 和三项 1.5.0 changelog。完整单测套件在本轮最终 UI pass 未重跑；这些失败不归因于本轮 Glass 改动。请结合 Brooks Health 原报告理解，不作为本轮新运行结果。
- 已知界面缺陷基线：`SessionReportScreen` 在空数据时仅显示汇总卡、缺少空态文案（`Routes.kt:79` 注释记录）；源 inventory 标注本轮仅补空态展示、不改数据逻辑，须按最终代码/后续回归确认其解决状态。

## 6. 未覆盖项与风险

1. 定量滚动帧时、帧率、Perfetto/framestats 未采集；不能据此声称性能通过或无回退。
2. 未完成 FULL/REDUCED/MINIMAL 全档位、不同设备/RAM/API 的性能矩阵；设备 Android 14 截图不覆盖低配档。
3. 未完成全页面 × Light/Dark × 无壁纸/代表性壁纸矩阵，也未逐一验证所有 M3 直连 sheet/dialog；覆盖是代表性页面抽查。
4. 未运行完整 unit-test suite；保留以上历史失败基线。detekt、lintDebug、assembleDebug 和 Kotlin 编译在最终构建轮通过。
5. 未覆盖实时 backdrop capture、lens、折射或壁纸变化与玻璃背景采样；这些明确不在已交付能力内。
6. Brooks T5 对比度自动化保护仍为低严重度建议；虽 t25 人工计算通过，未来 token 修改仍可能引入回归。
7. t26 task 正式 reject 保持不变；浅色 Stats 672 是其后的补充证据，不追溯修改原验收决定。

## 7. 文档索引

- `00-scope-and-boundaries.md`：冻结范围、业务/数据/导航边界与验收命令。
- `01-inventory.md`：当前组件/API职责与模块调用复用边界。
- `02-tokens.md`：材质角色、token 数值、三档性能降级及 blur 限制。
- `03-global-coverage-plan.md`：已按 t24 实际实现与 t25 review 更新的共享覆盖核验。
- `brooks-health-final.md` / `brooks-health-ledger.json` / `brooks-health-draft.md`：既有 Brooks Health 报告、同源 ledger 与 score-free draft；本次保持原样。
- `04-final-acceptance.md`：本次整合报告。
