# 03 · 全局 Glass 覆盖与实现态核验

> 状态：**实现与独立复核完成（t24/t25）**。本文记录实际共享控件覆盖，不代表每个屏幕/卡片/按钮都使用半透明玻璃。最终构建、运行与未覆盖项见 [`04-final-acceptance.md`](04-final-acceptance.md)。唯一真实能力表述为 glass-inspired 静态内容表面与克制 chrome；没有实时 backdrop blur、lens 或折射采样。
>
> 设计边界：只扩展现有组件和调用点；不新建与 `ModuleCard`、`GlassSurface`、`CompactTopAppBar`、`SecondaryTopAppBar`、`AppBottomSheet`、`AppDialog` 平行的包装组件。交互、数据、路由、布局几何和窗口 inset 冻结。

## 1. 实际 API 与共享控件覆盖

| 责任 | 实际入口 | 当前实现 / 消费范围 | 保留边界 |
|---|---|---|---|
| 单一材质绘制入口 | `core/src/main/java/com/palmnote/ui/components/GlassComponents.kt`：`GlassSurface`、`GlassCard`、`GlassPill`、`GlassActionContent` | `GlassSurface` 有 `GlassSurfaceMaterial.CONTENT` 与 `CHROME`；`GlassCard` 委托 `ModuleCard`，`GlassPill` 是无投影轻量 badge，`GlassActionContent` 只提供布局。Life 页面有显式 `GlassSurface` 使用；Bills/Fitness 内容普遍复用普通 `ModuleCard` 与共享控件，而非逐卡套玻璃。 | CONTENT 为不透明内容面；不得把 `ModuleCard` 与 `GlassSurface` 相互嵌套；不是实时背景采样 API。 |
| 内容卡片 | `core/src/main/java/com/palmnote/ui/components/CommonComponents.kt`：`ModuleCard` | Bills、Life、Fitness 页面共用单层、低对比边界、0dp elevation；tint、shape、padding 和 ColumnScope 由既有入口承接。 | 普通信息组仍是静态/实色内容卡，不意味着所有卡片半透明。图表、表格、输入、高频列表内容不加额外玻璃层。 |
| 顶栏 | `core/src/main/java/com/palmnote/ui/components/TopAppBars.kt`：`CompactTopAppBar` / `SecondaryTopAppBar` | 既有 M3 TopAppBar 组件接入 `GlassTokens.topBarAlpha(tier)`；默认按设备档位近不透明、锚定可读性，不另建 GlassTopBar。 | 沿用既有 title/actions/navigationIcon、height、WindowInsets 与点击行为；显式透明色仍保留透明。 |
| Sheet / Dialog | `core/src/main/java/com/palmnote/ui/components/AppBottomSheet.kt`、`CommonComponents.kt` 中 `BottomFormSheet` / `AppDialog` | 既有容器使用 `GlassTokens.modalAlpha(tier)`、单层边界和现有形状；表单/关键确认维持近实色。Fitness 等页面的特殊 M3 sheet/dialog 保留页面专用结构，不以套壳强行统一。 | 保留拖拽、dismiss、scroll/height、IME/insets、动画、按钮槽位和字段语义；弹层边界不是动态模糊。 |
| 按钮 | `core/src/main/java/com/palmnote/ui/components/CommonComponents.kt`：`GradientButton` / `AppSaveButton` | 保持 AccentOrange 实色与 48dp 高，采用共享边界和深色前景 `accentControlForeground`，小字目标对比度 ≥4.5:1。 | 有意不提供 GlassButton；主操作不使用半透明填充。其它直接调用 M3/local button 保持各自颜色和交互。 |
| 底部导航 / Rail | `app/src/main/java/com/palmnote/ui/navigation/AppNavigation.kt`：`MainTabs` | 窄屏底栏、Expanded 宽屏 Rail 均复用 `GlassSurface(CHROME)`；原 60dp 内容行 / M3 rail 背景透明、tab 内容与 selected 状态保留。 | `AppNavigation.kt` 的源文件有视觉容器改动；路由、目的地、tab 顺序、回调、状态、返回栈和安全区 inset 不变。 |
| 页面局部层 | `app/src/main/java/com/palmnote/ui/life/LifeScreen.kt`、`LifeStatsScreen.kt`、`LifeRecordCard.kt` 等 | Life 首页类别/快捷浮层、记录与统计的部分明确分组按需消费 `GlassSurface`；其余内容保持 `ModuleCard`。 | 不表示所有页面和全部内容都全局套玻璃。Bills/Fitness 页面层以共享卡片、顶栏、sheet/button 外观为主。 |

## 2. 共享 token 与降级

实现值的唯一来源是 `core/src/main/java/com/palmnote/ui/theme/GlassPerformanceTier.kt` 中 `GlassTokens`，深浅色上下文由 `Theme.kt` 提供。完整定义见 [`02-tokens.md`](02-tokens.md)；本轮关键值如下：

| Token | FULL 浅 / 深 | REDUCED 浅 / 深 | MINIMAL | 用途 |
|---|---:|---:|---:|---|
| `chromeAlpha` | 0.80 / 0.70 | 0.90 / 0.86 | 1.0 | 少量浮层 chrome 底色；降级提高不透明度 |
| `content` fill | 1.0 / 1.0 | 1.0 / 1.0 | 1.0 | 可读内容面 |
| `strokeWidth` | 1dp | 1dp | 1dp | 单层边界 |
| `chromeStroke` | white 0.42 / 0.14 | white 0.28 / 0.10 | outline | Chrome 描边 alpha（浅 / 深） |
| `highlightAlpha` | 0.24 / 0.12 | 0.14 / 0.08 | 0 | 仅 CHROME 单向轻高光 |
| `chromeElevation` | 2dp | 0dp | 0dp | 仅 FULL chrome 投影 |
| `topBarAlpha` | 0.94 | 0.97 | 1.0 | 顶栏近不透明锚定背景 |
| `modalAlpha` | 0.97 | 0.985 | 1.0 | Sheet / Dialog 内容底 |
| `accentControlForeground` | `#2B1A0F` | `#2B1A0F` | 不变 | AccentOrange 主按钮前景 |
| `fitnessTint()` 浅色分支 | `#58764D` | — | — | 对 `#F8F6F3` 为 4.7327:1 |
| `fitnessTint()` 深色分支 | `#8DA286` | — | — | 对 `#121212` 为 6.8199:1 |

`resolveGlassPerformanceTier(isLowRamDevice, memoryClassMb, sdkInt)` 是唯一降级决策：FULL 为非 low-RAM、memoryClass ≥192MB、API 33+；REDUCED 为 memoryClass 128–191MB 或 API 29–32；MINIMAL 为 low-RAM、memoryClass <128MB 或 API <29。档位只减弱 alpha / 边界 / 高光 / 阴影，不改变布局、文本色、可操作性。列表、日历格、图表、训练组行不逐项运行 shader、RenderEffect 或离屏 blur。

## 3. 三模块实际变更摘要

本轮可见范围是 `app/src/main/java/com/palmnote/ui/bills/**`、`life/**`、`fitness/**` 的呈现层，以及 `core/src/main/java/com/palmnote/ui/components/**` 和 `theme/**` 共享材质/主题入口。Bills 覆盖账本管理摘要、BillScreen 日历/汇总/筛选与详情/报销承载；Life 覆盖首页卡片/类别、记录卡和统计指标；Fitness 覆盖训练/计划/动作/资料/重量/会话/统计等卡片层级、文字对比和统计控件。具体改动路径由最终验收文件的文件范围表和工作树 diff 记录为准。

行为冻结核对：共享、模块与独立 review 输出均报告为 presentation-only；原有 callbacks、筛选/日期切换、训练/表单状态、route/state/back-stack、60dp 导航内容行与 inset 链保留。`AppNavigation.kt` 文件有 CHROME 容器改动，因而这里准确区分“导航源文件改变了视觉”与“导航行为/路由未改变”；`Routes.kt`、数据/仓库/DAO/迁移/ViewModel 文件未列入实现变更。

## 4. 真实能力和剩余覆盖边界

- 没有 Compose backdrop capture / Android RenderNode 页面后方像素采样路径。`WallpaperBackground.kt` 的 RenderEffect 只作用于壁纸图像自身；它不是 GlassSurface 实时 blur。
- 不宣称 lens、折射或真实背景模糊；不以 `Modifier.blur()` 前景模糊、静态渐变或半透明色块冒充上述效果。
- `ModuleCard`、按钮、顶栏与 modal 采用的层次并不等于所有页面节点都是透明 GlassSurface。既有特例内容（热敏小票、表单输入、日历格、热力图、训练组行、视频/图表）有意保留不透明/原绘制；Fitness 部分直接使用的 M3 modal 也保留原 API/手势语义。
- 视觉质量复核有一个仍未自动化的低严重度 T5 建议：为共享浅/深色前景 token 增加确定性对比度单测。实际已知 fitnessTint 颜色对比值见上；review 通过不等于该比值已有自动测试保护。

## 5. 记录更新

t23 曾以源码级方案规定覆盖路径；t24 已按共享现有控件落地，t25 独立复核通过。本文件将该历史计划标记为实现态，避免把未来时步骤误作待实现要求。详细变更范围、构建记录、设备截图、历史 verdict、测试基线和未测项统一见 [`04-final-acceptance.md`](04-final-acceptance.md)。
