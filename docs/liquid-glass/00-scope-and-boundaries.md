# Liquid Glass 重构 · 范围与冻结边界

> 文档集：00 范围与边界（本文） · 01 页面与组件盘点 · 02 设计令牌 · 03 行为基线与验收
>
> 状态：**需求冻结 v1**（2026-12-06）。后续三模块（记账 / 生活 / 健身）实现任务只执行本文集内的规则；
> 任何超出本集的改动必须先回到本集修订并标注版本。

## 1. 目标

对 PalmNote Android App 完成**统一、克制的 Liquid Glass UI 重构**：

- 统一：玻璃材质、token、深浅色、降级策略全部由 core 单一来源提供，三个模块不得各自实现。
- 克制：玻璃只用于**浮层与承载层**（顶栏、底栏、FAB、卡片、Sheet、Dialog），不追求全屏折射、不叠加多层模糊、不改信息层级。
- 不变：业务逻辑、数据层（Room / DataStore / Repository）、ViewModel、导航路由与点击语义、交互手势、字段与文案一律保持。

## 2. 不可改动边界（硬性）

| 层 | 路径 | 规则 |
|---|---|---|
| 数据实体 / DAO / 迁移 | `core/src/main/java/com/palmnote/data/db/**` | 禁改 |
| DataStore / 偏好 | `core/.../data/datastore/**` | 禁改；仅允许读取既有偏好（如壁纸模糊值） |
| 领域模型 / 仓库接口与实现 | `core/.../domain/**`、`app/.../data/repository/**` | 禁改 |
| ViewModel | `app/.../**/*ViewModel.kt`、`core/.../lock/**` | 禁改（含状态类、方法签名、Flow 语义） |
| 导航路由定义 | `app/.../ui/navigation/Routes.kt`、`app/.../ui/life/LifeRoute.kt`、`LifeFullListMode.kt` | 禁改路由对象与参数 |
| 导航结构 | `AppNavigation.kt`、`LifeNavHost.kt` | 仅允许替换导航容器（BottomBar / NavigationRail）的**视觉实现**；`switchTab` 幂等、`savedStateHandle` 深链键（`navToTab`/`lifeDetailItemId`/`lifeListMode`/`savedBillDate`）、`popUpTo`/`inclusive`、`lifeChildAtHome` 显隐上报、转场语义全部保留 |
| 小组件 | `app/.../ui/widget/**` | 禁改（RemoteViews 与 Compose 玻璃是两套体系，不在本轮范围） |
| 锁屏 / Onboarding | `core/.../ui/lock/**`、`app/.../ui/onboarding/**` | 禁改（安全界面不参与玻璃化） |
| 权限 / 备份 / 数据清除逻辑 | `app/.../feature/autobill/**`、`data/backup/**` | 禁改逻辑；对应页面的视觉可改 |
| 文案 | `strings*.xml` | 不增删改文案 key；玻璃化不引入新文案 |

允许改动：各 `*Screen.kt` / 组件 `.kt` 中的**布局与绘制代码**（`Modifier`、`color`、`background`、`shape`、`elevation`、容器替换），以及 `core/.../ui/theme/**` 与 `core/.../ui/components/**` 的扩展。

## 3. 参考物的使用边界

| 参考物 | 允许 | 禁止 |
|---|---|---|
| **Mochi Compose** | 只参考**组件职责划分**（哪些是独立组件、参数如何分组、状态如何暴露） | 不整包引入、不复制依赖、不照搬主题、不改交互 |
| **PrismalAGSL** | 只参考**材质**（高光/折射/描边的视觉配方） | 不整包引入 AGSL 运行时；玻璃必须走 §02 的降级路径，不能在 API<33 上硬跑 RuntimeShader |

## 4. 模块范围

1. **记账**：`ui/bills/**` + `ui/dashboard/**`（首页概览/净资产/预算预警卡是记账数据的展示面）。
2. **生活**：`ui/life/**`（含嵌套 NavHost 全部目的地）。
3. **健身**：`ui/fitness/**`。

共享壳层（`AppNavigation` 底栏/Rail、`core` 主题与组件）由基础设施任务统一改造，三模块任务**只消费、不另造**玻璃实现。

设置 / 密码本 / 搜索 / 备份等其余页面：本轮只做**自动继承**（主题与共享组件改了它们自然变），不单独重排布局；发现玻璃在这些页面上破坏可读性时按 §02 降级规则处理，不新增页面级设计。

## 5. 验收命令（模块级，可执行）

在 `_workspace/android/PalmNote-custom` 下（同一时间只跑一个 Gradle）：

```bash
# 基础设施 + 全量静态检查（每次共享组件改动后必跑）
./gradlew :core:detekt :app:detekt --no-daemon --no-configuration-cache

# 单模块改动后的完整验收（与仓库 AGENTS.md 一致）
./gradlew :app:detekt :core:detekt :app:lintDebug :app:assembleDebug --no-daemon --no-configuration-cache

# 行为基线：已有单元测试不得因 UI 改动而失败
./gradlew :app:testDebugUnitTest :core:testDebugUnitTest --no-daemon --no-configuration-cache
```

真机/模拟器验证（视觉与行为）：见 `03-behavior-baseline.md` 的逐页检查清单。
