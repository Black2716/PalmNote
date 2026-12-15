# Issue 10：生活数据读取状态修复实施报告

**关联问题**：`.scratch/ui-audit/issues/10-life-read-error-as-empty.md`

## 实施范围

- 首页看板：`LifeCalendarViewModel` / `LifeScreen`
- 单日回读：`LifeDayReadViewModel` / `LifeDayReadScreen`
- 模板管理：`LifeTemplateManageViewModel` / `LifeTemplateManageScreen`
- 共享读取状态 helper：`LifeFlowCatch.kt`
- 首页状态接线：`LifeNavHost.kt`

本次未修改 `LifeMonthCalendar.kt`（保留工作区原有改动），未修改任何 `strings.xml`。

## 状态处理

每个读取流现在区分：

1. **首次加载**：显示 loading，不把初始空列表当成真实空数据。
2. **读取成功且为空**：继续使用既有空态文案，表示确实没有记录/模板。
3. **读取失败**：显示 `life_data_load_error` 与 `life_screen_retry`，不显示“没有记录”空态。
4. **重试**：通过 `MutableStateFlow` token 触发 `flatMapLatest` 重新收集上游 Flow；失败后的下一次读取可恢复到真实空态或数据态。
5. **取消**：helper 对 `CancellationException` 直接重新抛出，不转成页面错误。

现有列表 public 接口（`boardRows`、`items`、`groups`）保留，新增 `Loading/Error` 状态与 retry 入口。

## 回归测试

新增测试类：

- `app/src/test/java/com/palmnote/ui/life/LifeReadStateRegressionTest.kt`

覆盖：

- 首页看板读取失败不被视为空列表，重试会重新收集上游 Flow；
- 单日回读读取失败与真实空列表可区分，重试可恢复；
- 模板管理读取失败不被视为空分组，重试会重新收集上游 Flow。

## 验证状态

按要求：**未运行 Gradle、未运行测试、未 commit/push**。主线程后续应串行运行仓库约定的 Gradle 验证，并补设备/Compose 验证首次 loading、真实空态、失败提示和 Retry 点击后的恢复。
