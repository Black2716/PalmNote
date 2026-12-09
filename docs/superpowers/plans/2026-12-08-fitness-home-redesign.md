# 健身训练首页体验改版实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. 按任务逐项实施，每项完成后运行对应验证。

**Goal:** 重新整理健身训练首页的视觉层级，让日期状态和下一步训练动作清晰突出，同时保持现有业务和导航行为。

**Architecture:** 留在现有 Compose + ViewModel 数据流中，重构 `FitnessTrainScreen` 的展示顺序与首页卡片组合；只有当现有 UI 状态无法无歧义表达首页展示时，才添加纯展示层状态映射，不改变数据层。沿用 PalmNote 的主题、`ModuleCard` 和健身设计 token。

**Tech Stack:** Kotlin、Jetpack Compose Material 3、Android ViewModel/StateFlow、Gradle、adb 模拟器 QA。

**Spec:** `docs/superpowers/specs/2026-12-08-fitness-home-redesign.md`

## Global Constraints

- 不改数据库 schema、领域模型、训练算法和既有数据。
- 保持日历周/月切换、日期选择、计划开练、空训练、活跃训练、历史查看与删除确认可用。
- 不改其他模块或液态玻璃底栏实现。
- 同一时间只运行一个 Gradle；所有 Gradle 验证都带 `--no-configuration-cache`。
- 不提交、不推送、不创建 release/tag。
- 模拟器只安装 `com.palmnote.fitnessaudit` 隔离测试包，不替换正式包 `com.palmnote`。

## Review Focus

- 活跃训练与当天历史列表重复：用活跃训练与普通记录并存的数据状态确认只渲染一个实例。
- 用户浏览过去/未来日期时标题或动作错误指向今天：覆盖过去、今天、未来选中日期。
- 当日训练已开始后仍出现按计划开练：有当日 session 时确认计划 CTA 被抑制。
- 无计划/休息日/历史空日提示混淆：逐类检查提示文案和可执行动作。
- 长标题/小屏/明暗主题导致关键 CTA 溢出、遮挡：至少检查模拟器当前分辨率及可滚动触达性。

---

### Task 1: 首页状态与布局基线

**Files:**
- Modify: `app/src/main/java/com/palmnote/ui/fitness/FitnessTrainScreen.kt`
- Read-only reference: `app/src/main/java/com/palmnote/ui/fitness/FitnessViewModel.kt`
- Test: existing fitness unit/UI tests as applicable

**Interfaces:**
- Consumes: existing `FitnessUiState`, `trainItems`, `TrainDock`, `WeekStrip`, `DayHeader`.
- Produces: a single clear state-driven layout composition; no repository API changes.

**Steps:**
- [x] Capture/record current screen states on isolated emulator and identify existing components/tokens to reuse.
- [x] Add or update focused presentation tests for active workout, planned day, rest day and no-record states where test seams permit.
- [x] Run focused fitness tests; all 20 tests passed.

**Verification:** Existing state tests pass; screenshot/UI tree baseline stored only in temp output, not committed.

### Task 2: 今日训练主线视觉重排

**Files:**
- Modify: `app/src/main/java/com/palmnote/ui/fitness/FitnessTrainScreen.kt`
- Modify only if needed: `app/src/main/java/com/palmnote/ui/fitness/FitnessScreen.kt` (shared train-only cards)
- Test: focused fitness presentation tests

**Interfaces:**
- Keep `FitnessTrainScreen(onOpenLibrary, onOpenMine, onOpenSession, onOpenPlans, viewModel)` signature.
- Preserve existing callbacks and `FitnessViewModel` semantics.

**Steps:**
- [x] Present date and training status as the primary visual group; reduce calendar visual dominance without removing controls.
- [x] Make active workout the primary card/status card with a single dock CTA; keep history entries clearly secondary and unique.
- [x] For inactive states, show only the context-appropriate dock action and supporting plan/rest/empty-state copy.
- [x] Align card shape, typography, spacing, tint and button treatment with PalmNote shared theme and fitness tokens.
- [x] Verify key action labels and active-session layout in the isolated emulator; longer plan lists use a scrollable picker.

**Verification:** Focused tests pass; manual state matrix review shows no duplicate or contradictory CTA.

### Task 3: Build, full tests, emulator smoke test

**Files:**
- No expected source changes; fix only issues found in Tasks 1–2.

**Steps:**
- [x] Run `:app:detekt :core:detekt :app:lintDebug :app:assembleDebug` successfully; focused fitness suite passed 20/20 tests. Full suite reported two Bill import/export dispatcher failures; both passed when rerun individually.
- [x] Install only the APK whose metadata confirms `applicationId=com.palmnote.fitnessaudit`.
- [x] Smoke-test active training, selected-day date, dock resume action and calendar visibility on the isolated emulator. Planned/rest states are covered by action-state regression tests.
- [x] Review `git diff --check`; existing unrelated working-tree changes were preserved.

**Verification:** All Gradle tasks succeed; isolated app smoke test succeeds; official package and stored user data remain untouched.