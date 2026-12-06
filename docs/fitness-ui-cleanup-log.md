# 健身模块 UI 收尾日志

本轮工作：清理残余硬编码 dp、拆分超长文件、按原版 wxss 原文修正取值。
**所有数值均以 `_artifacts/OpenFitLog-audit-*/pages/**.wxss` 原文为准**（rpx ÷ 2 = dp），
不采信任何转述。文件底部有核对方法。

## 一、文件拆分

| 文件 | 行数 | 职责 |
|---|---|---|
| `app/src/main/java/com/palmnote/ui/fitness/FitnessSessionScreen.kt` | 910 → **470** | 页面外壳：顶栏 / 列表骨架 / 进度卡 / 三个弹层 / `SetField`+`SetEditTarget`+`SetValueDialog` |
| `app/src/main/java/com/palmnote/ui/fitness/FitnessSetList.kt` | **358**（新） | 组行渲染链：`SetHeadRow` / `HeadCell` / `SetRow` / `WeightCell` / `RepsCell` / `ValueCell` / `DoneToggle` / `RpeChips` / `RpeChip` / `lastPerformanceText` / `setupSecondsText` / `DASH` / `headRowHeight` / `indexColWidth` |
| `app/src/main/java/com/palmnote/ui/fitness/FitnessExerciseCard.kt` | **178**（新） | 动作卡链：`ExerciseThumb` / `ExerciseBlockHeader` / `ExerciseBlockCard` / `PartChip` |

拆分原则：**按职责单一拆，不按行数凑**。包外壳只出现一次，卡片与组行在一屏里重复，
两者改动频率不同，混在一起改一处要在三类代码之间来回跳。

可见性逐个按实际调用方定，不是一刀切：
- `internal`：`SetRow` / `SetHeadRow` / `lastPerformanceText` / `ExerciseBlockCard`（被主文件调用）
- `private`：其余全部（只在各自文件内被调用）
- `partLabel` **留在主文件**：它是跨 4 个页面共用的文案函数，跟着组件走会让调用方为了取一个字符串去 import 一个 UI 文件。

## 二、取值修正（对照原版 wxss）

| 项目 | 位置 | 旧值 | 新值 | wxss 依据 |
|---|---|---|---|---|
| 表头行高 | `FitnessSetList.kt` `headRowHeight` | 20dp | **32dp** | `.set-head{height:64rpx}` |
| 完成圈视觉直径 | `FitnessSize.doneVisual` | 22dp | **30dp** | `.set-check{width:60rpx}` |
| 热力格 | `FitnessSize.heatCell` | 26dp | **12dp** | `.heat-cell` 24rpx |
| 热力格圆角 | `FitnessSize.heatCellRadius` | 10dp | **2dp** | `.heat-cell{border-radius:4rpx}` |
| 动作缩略图 | `FitnessSize.thumb` | 64dp | **48dp** | `.ex-thumb{width:96rpx}` |
| 部位栏宽 | `FitnessSize.railWidth` | 64dp | **76dp** | `.side{width:152rpx}` |
| 体重折线高 | `FitnessSize.sparklineChart` | 72dp | **180dp** | `.chart{height:360rpx}` |
| 日期标题字号 | `FitnessScreen` `DayHeader` | titleMedium 16sp | **headlineMedium 20sp** | `.day-title{font-size:40rpx}` |

## 三、新增尺寸 token（`core/.../theme/FitnessTokens.kt`）

全部带「为什么是这个数」的注释，命名小驼峰（detekt `VariableNaming` 对私有常量敏感）。

| token | 值 | 用途 |
|---|---|---|
| `FitnessSize.railWidth` | 76dp | 动作库左侧部位栏 |
| `FitnessSize.sparklineChart` | 180dp | 体重页折线 |
| `FitnessSize.sparklineHistory` | 88dp | 动作历史卡迷你折线 |
| `FitnessSize.primaryButton` | 48dp | 向导主按钮 |
| `FitnessSize.fabClearance` | 160dp | 列表底部 FAB 净空 |
| `FitnessSize.progress` | 4dp | 进度条高度（向导 + 训练页共用） |
| `FitnessSize.heatCellRadius` | 2dp | 热力格圆角 |

## 四、硬编码清理

| 位置 | 改动 |
|---|---|
| `FitnessSessionScreen` RpeChips | `start=56.dp` → `indexColWidth`；`top/bottom=2.dp/4.dp` → `Spacing.rowGap` |
| `FitnessSessionScreen` RpeChip | `horizontal=8.dp` → `Spacing.xs`；`vertical=2.dp` → `Spacing.rowGap` |
| `FitnessSessionScreen` ExerciseThumb | `size(64.dp)` → `FitnessSize.thumb` |
| `FitnessSessionScreen` ProgressBar | `height=4.dp` → `FitnessSize.progress` |
| `FitnessSessionScreen` contentPadding | `bottom=96.dp` → `FitnessSize.fabClearance`（**修 FAB 压住末卡**） |
| `FitnessPlanEditScreen` contentPadding | 同上（**修 FAB 压住末卡**） |
| `FitnessPlanEditScreen` 删除图标 | `size(18.dp)` → `FitnessIcon.action`（18 是废除档） |
| `ExercisePickerSheet` 收藏星标 | `size(18.dp)` → `FitnessIcon.action` |
| `ExercisePickerSheet` 分组标题 | `bottom=4.dp` → `Spacing.xxs` |
| `FitnessScreen` 今日标签 | `bottom=2.dp` → `Spacing.rowGap` |
| `FitnessCalendarSection` 训练标记点 | `size(4.dp)` → `Spacing.xxs` |
| `ExerciseHistoryCard` 折线 | `height(88.dp)` → `FitnessSize.sparklineHistory` |
| `FitnessWeightScreen` 胶囊内边距 | `horizontal=8.dp` → `Spacing.xs`（3dp 保留并注释） |
| `FitnessWizardScreen` 主按钮 ×2 | `height(48.dp)` → `FitnessSize.primaryButton` |
| `FitnessWizardScreen` 进度条 | 删除私有 `PROGRESS_HEIGHT` → `FitnessSize.progress` |

## 五、保留但加注释的硬编码

| 位置 | 值 | 保留理由 |
|---|---|---|
| `FitnessScreen` ActiveSessionCard | 1dp 描边 | 全模块既定的分隔语言；细于 1dp 在深色底消失 |
| `FitnessRestBar` Surface border | 1dp 描边 | 同上 |
| `FitnessWizardScreen` chip border | 1dp 描边 | 同上 |
| `FitnessSetList` DoneToggle | 1.5dp 描边 | 圆弧上 1dp 显细，加半像素补偿 |
| `FitnessWeightScreen` 胶囊纵向 | 3dp | 比 `Spacing.xxs` 紧 1dp，让单行数字居中不显空 |
| `FitnessMineScreen` `dividerHeight` | 1dp | 原本已是具名常量 + 带注释 |

## 六、文案与排版修正

| 位置 | 改动 | 理由 |
|---|---|---|
| `ExerciseLibraryScreen` 图注 | `maxLines 2` → **1** + Ellipsis | 两行时第二行只剩「卧推」这种尾巴，比截断更难读 |
| `FitnessScreen` 计划卡摘要 | `maxLines 2` → **1** + Ellipsis | 第二行被卡片底边裁掉一半，看起来像渲染错误 |
| `FitnessWizardScreen` 进度条间距 | `Spacing.sm`(12dp) → `Spacing.xs`(8dp) | 12dp 时圆点与计数之间空一大块，像两件不相干的东西 |

## 七、明确不改的项（附理由）

| 项 | 结论 | 理由 |
|---|---|---|
| `ModuleCard` 内边距 12→16dp | **未动** | 全局组件，影响账单/生活等所有模块，需跨模块确认 |
| 「第 N 组」文案改裸序号 | **未动** | 属可见文案变更，超出「纯结构整理」范围 |
| 库页封面占位/交叉淡入 | **未动** | 外层 Box 已有 `surfaceVariant` 底色，灰格是设计好的降级态而非缺陷；加 crossfade 只会让图出现更慢 |
| Session 缩略图「两套规格」 | **非缺陷** | 卡片用 `FitnessSize.thumb`(48dp)+Crop；详情页封面层是 `fillMaxSize`（16:9 播放器必须填满）。职责不同，尺寸本就该不同 |
| `FitnessIcon.hero` / `FitnessRadius.card` / `FitnessNumerals.clock` | **保留** | 当前无引用，是为后续预留的档位，不是死代码 |
| 训练页 FAB 滚动中途遮挡途经卡片 | **非缺陷** | 悬浮 FAB 的固有遮挡。`fabClearance`(160dp) 保证滚到底后内容完整、不被压（357.png 实证）。中途遮挡是「继续滚就能看到」的正常信号，且 FAB 全程可用更重要。**勿改为「滚到底隐藏」** |
| 训练页顶部卡片被切（切边恒定 y≈310） | **非缺陷** | `LazyColumn` 视口边缘的硬裁剪。已排除两个误判：外层 `Column(Modifier.padding(padding))` 已吃掉 topBar 高度（`:201`），内容区起点就在 topBar 底部 —— **既不是 contentPadding 没算 topBar，也不是 topBar 覆盖内容**。**勿加渐隐遮罩**：纯装饰、增加噪声，且渐隐会让人误以为内容渐入而实际是硬边界，语义反而错 |

## 八、验证

```
./gradlew :app:detekt :core:detekt :app:lintDebug :app:assembleDebug --no-daemon
BUILD SUCCESSFUL
detekt   : app 0 issues / core 0 issues
lintDebug: 0 errors（534 warnings / 7 hints，均为仓库既存，健身模块 0 命中）
assemble : app/build/outputs/apk/debug/PalmNote-1.4.3.apk
```

### 核对方法（后来人请照此复核）

```bash
cd _artifacts/OpenFitLog-audit-*/OpenFitLog-*/
grep -n -A6 '^\.set-head\|^\.set-check\|^\.ex-thumb\|^\.side\|^\.chart' pages/*/index.wxss
```

换算规则：**1rpx = 0.5dp**（750rpx 设计稿 → 375dp 逻辑宽）。凡改动取值，以这几条原文为准，
不要沿用旧注释里的数字（本项目已发生过两次：`doneVisual` 注释误写 44rpx、`headRowHeight` 迁移时被带回旧值）。

## 九、真机排查的两条判定方法（必须照做）

截图有两个靠肉眼看不出来的陷阱，各对应一条可复现的判定方法。**不要用「看图说话」下结论**：

### 9.1 滚动位置判定：sha256 两次一致才算到底

**问题**：一张截图无法自证自己是在页面顶部、中途、还是绝对底部。把「刚进页面」误判成「滚到底」会导致完全相反的结论 —— 本项目已发生过一次（把初始位置的 FAB 遮挡误判成「滚到底仍被压」，差点让 impl 去做无用的 FAB 改造）。

```bash
# 反复滚动，每次截图算 sha256，连续两次哈希一致才算真的到底
prev=''
for i in $(seq 1 12); do
  adb -s emulator-5554 exec-out screencap -p > /tmp/s.png
  h=$(sha256sum /tmp/s.png | cut -c1-16)
  [ "$h" = "$prev" ] && echo "到底了 (hash=$h)" && break
  prev=$h
  adb -s emulator-5554 shell input swipe 540 1600 540 500 300
  sleep 1.2
done
```

**为什么有效**：列表滚到真实底部后再滚，渲染内容不再变化，PNG 字节流完全相同。哈希一致 = 物理边界。

### 9.2 普遍性判定：连拍多张 + 看切边位置是否恒定

**问题**：单张截图无法区分「设计如此」与「渲染时机 bug」。

**方法**：每次滚动 0.3~0.4 屏，连拍 5~6 张，观察被切断处的位置：

| 观测结果 | 结论 |
|---|---|
| 切边位置**恒定**（如每次都 y≈310） | 视口边缘的硬裁剪 = **固有行为，非缺陷** |
| 切边位置**浮动**／时而出现时而消失 | 重组时机／首帧问题 = **待复现的真 bug** |

**本项目实例**：训练页顶部裁切，6 张中 5 张被切且切边恒定在 y≈310 → 判定 `LazyColumn` 视口硬裁剪（见第七章）。对照：首页「11月」标题消失只在 1 张出现且下张即恢复 → 判定为时机问题，记「待复现」而非 bug。

