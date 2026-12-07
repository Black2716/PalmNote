# 02 · Liquid Glass 设计令牌与共享 API

> 唯一实现：`core/.../ui/theme/GlassPerformanceTier.kt` 的 `GlassTokens`；共享材质 API 位于 `core/.../ui/components/GlassComponents.kt`。值只由 core 提供，模块只消费。

## 1. 角色与材质

- `GlassSurface(material = CONTENT)`：默认内容承载面。表面使用不透明 Material surface、轻描边，不加投影/高光；用于低对比内容分组，不将普通列表项包装成玻璃。
- `GlassSurface(material = CHROME)`：仅浮动导航和少量控制层。提供受设备档位调节的半透明底、细描边、单方向柔和亮度层次与轻投影。
- `ModuleCard` 仍是普通卡片的唯一布局入口，保留 ColumnScope、内边距和点击区域约定。玻璃表面和 ModuleCard 不应互相嵌套；兼容 `GlassCard` 只作单表面内容承载，不再创建第二个 GlassSurface。
- `GlassPill` 是轻量状态胶囊，不是浮动玻璃层；不使用投影。
- `ModuleCard` 与 `GlassSurface(CONTENT)` 使用统一的低对比单层边界；普通内容仍是实色，不叠玻璃壳。
- `CompactTopAppBar` / `SecondaryTopAppBar` 沿用既有背景色和状态栏 inset，仅按设备档位将不透明背景轻微透出（FULL 0.94 / REDUCED 0.97 / MINIMAL 1）；显式透明背景仍透明。它们是锚定 chrome，不伪装成实时 backdrop。
- `GradientButton` / `AppSaveButton` 保持 AccentOrange 实色与 48dp 尺寸，增加共享细边界并移除默认 Material elevation；文字改用深色前景以满足 4.5:1 对比度。
- `AppBottomSheet` / `BottomFormSheet` / `AppDialog` 复用近不透明 modal alpha、共享细描边与现有形状；交互、把手、滚动/高度、IME 避让、动效和槽位布局保持原样。表单承载优先实色可读，不使用每个列表项效果。
- 窄屏底栏与宽屏 `NavigationRail` 都以同一 `GlassSurface(CHROME)` 绘制共享导航 chrome；Tab 内容、选中状态、回调和 inset 不变。

## 2. Alpha、描边、高光与阴影

| token / 角色 | 浅色 FULL | 深色 FULL | 降级 | 说明 |
|---|---:|---:|---:|---|
| `chromeAlpha` | 0.80 | 0.70 | REDUCED 0.90/0.86；MINIMAL 1.0 | 浮动 chrome 底色透明度；低档提高不透明度保证对比 |
| `content` fill | 1.0 | 1.0 | 不变 | 普通内容承载使用主题 surface，避免大面积塑料半透明填充 |
| `strokeWidth` | 1dp | 1dp | 不变 | 单层描边；内容描边为 OutlineLight/OutlineDark 的低对比派生色 |
| `chromeStroke` | 白色 alpha 0.42 | 白色 alpha 0.14 | 浅 0.28 / 深 0.10；MINIMAL 使用 outline | Chrome 单边界，不在容器内部叠第二圈白边 |
| `highlightAlpha` | 0.24 | 0.12 | REDUCED 0.14/0.08；MINIMAL 0 | 仅 CHROME 使用顶部到下方的轻微亮度变化，不叠多层高光 |
| `chromeElevation` | 2dp | 2dp | REDUCED/MINIMAL 0dp | 仅 FULL 浮动 chrome；内容卡片与实色主按钮始终 0dp |
| `topBarAlpha` | 0.94 | 0.94 | REDUCED 0.97；MINIMAL 1.0 | Compact/Secondary 顶栏近不透明底色，锚定内容优先可读性；传入透明色保持透明 |
| `modalAlpha` | 0.97 | 0.97 | REDUCED 0.985；MINIMAL 1.0 | Sheet/Dialog 保持近实色以保护表单与动作文案；单层内容描边 |
| `accentControlForeground` | `#2B1A0F` | `#2B1A0F` | 不变 | AccentOrange 实色主按钮使用深色前景以满足小字对比度，不改按钮色义/回调 |

## 3. 圆角、间距、文字与动效

- 圆角沿用 `Shapes.large` 16dp 与既有 `ListCardShape` 12dp；Sheet/Dialog 沿用既有 24dp/20dp。底部导航当前贴边矩形外形；适配安全区的 inset 消费链不动。
- 间距沿用 `Spacing`（4/8/12/16/24/32/48dp）及现有组件 padding；不新增玻璃专属间距。
- 字号沿用 `Typography` / `TypeScale`；正文对比度优先，若底图导致对比不足，提高底色 alpha 或降为实色 surface。
- 不新增玻璃动画；主题变化即时响应。原有导航、卡片入场、Sheet/Dialog 和控件动效保持基线。

## 4. 实时背景模糊能力与限制

当前实现不提供实时 backdrop blur。Compose `graphicsLayer` 的 `RenderEffect` 作用于该图层自身的绘制结果，不能直接采样已经绘制在后方的页面内容；给前景调用 `Modifier.blur()` 或预制渐变都不等于背景响应。本任务因此让底部导航形成可观察的半透明 chrome 层次，但不宣称其为实时模糊，也不加入未经验证的伪模糊。若后续通过专用 backdrop capture / Android RenderNode 路径实现，须先在 API 31+ 验证内容采样、滚动同步、窗口 inset、设备性能和无障碍对比，再接入统一能力探测。

## 5. 三档性能降级

`resolveGlassPerformanceTier(isLowRamDevice, memoryClassMb, sdkInt)` 仍是唯一分档：

1. `FULL`：非低内存、内存类 ≥192MB、API 33+；允许 CHROME 半透明填充、单向轻高光、2dp 投影。不表示启用实时背景模糊。
2. `REDUCED`：内存类 128–191MB 或 API 29–32；提高不透明度、降低边界/高光、移除投影。
3. `MINIMAL`：低内存、内存类 <128MB 或 API <29；实色填充、outline 边界、无高光/投影。

所有档位保留相同布局与文本色。列表、日历格、健身组行、图表等滚动/高频内容不逐项使用 shader、RenderEffect 或离屏 blur。视觉不清晰时始终优先提高底色不透明度，而非降低文字对比度。
