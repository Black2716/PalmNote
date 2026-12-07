# 01 · 页面与组件盘点（当前实现 + 页面复用边界）

> 数据来源：`core/src/main/java/com/palmnote/ui/**`、`app/src/main/java/com/palmnote/ui/**` 实读。
> 本文前半部分记录共享组件的**当前真实 API 与职责**；后续页面表记录本轮的视觉复用边界。不要把建议性页面处置误读为新增共享 API。

## A. core 主题（`core/.../ui/theme/`）

| 文件 | 现状 | 处置 |
|---|---|---|
| `Theme.kt` | `PalmNoteTheme` 提供 `LocalGlassPerformanceTier`（由 ActivityManager/SDK 设备能力检测得出），并提供 `LocalIsDarkTheme`/`LocalThemeColor`；壁纸数据由壁纸背景组件提供 | **当前职责**：统一主题上下文与玻璃性能档位；没有 `LocalGlassStyle` / `LocalGlassEnabled` CompositionLocal |
| `Color.kt` | 主色 `PrimaryGreen #2D4A3E`、强调 `AccentOrange #FF8C42`；浅色底 `#F8F6F3`、深色底 `#121212`；模块色 Home/Bill/Life/Fitness/Settings/Item；`ModuleFitnessTextLight #58764D` 为 Fitness 文本可读色；`fitnessTint()` 深色 lerp | **复用**：玻璃底色从这些色派生，不新增品牌色 |
| `ThemePackages.kt` | 8 主题包 + 自定义 hex；显式 `surfaceTint=Transparent`、surfaceContainer* 全部=Surface 防 M3 紫调 | **复用 + 注意**：玻璃容器不得重新引入 tonalElevation 染色 |
| `Shape.kt` | Shapes 4/8/12/16/24；卡圆角 `ListCardShape=12`、`BigCardShape=16`；BottomSheet 24、Dialog 20。`GlassTokens` 提供 chrome/content 16dp radius，当前表面 API 默认沿用 `MaterialTheme.shapes.large` | **当前职责**：复用既有 M3 shape；不另建 `GlassShape` |
| `Spacing.kt` | xxs4/xs8/sm12/md16/lg24/xl32/xxl48 + rowGap4/cardGap12/sectionGap24 | **复用** |
| `Type.kt` / `TypeScale.kt` | 五级字号 + 详情页实测档（44/15/13/12.5/11/10.5/9.5、环心 56/48/44/64） | **复用**：禁止新 `fontSize=` 字面量 |
| `FitnessTokens.kt` | FitnessRadius(card16/control12/small10)、FitnessIcon(16/20/24)、FitnessNumerals(tnum)、FitnessSize(组行44/格34/热力12/缩略48/侧栏76/折线180/FAB 留白160) | **复用**：健身模块玻璃化的尺寸基准 |
| `WallpaperBackground.kt` | `WallpaperData`/`LocalWallpaperData`；API31+ RenderEffect blur 与低版本 1/4 缩图软件模糊作用于壁纸图像自身 | **当前职责**：仅壁纸图片处理；不是 GlassSurface 的 backdrop blur 能力，也不与玻璃组件共享背景采样 |
| `ColorResolver.kt`、`AppIcon.kt` | 颜色/图标解析 | 复用 |

## B. core 共享组件（`core/.../ui/components/`）

| 组件 | 现状要点 | 处置 |
|---|---|---|
| `GlassComponents.kt`：`GlassSurface` / `GlassCard` / `GlassPill` / `GlassActionContent` | 唯一共享玻璃绘制 API。`GlassSurface` 有 `CONTENT`（默认：实色、轻边界、无高光/阴影）和 `CHROME`（克制半透明、高光、按档位小阴影）；不实现实时 backdrop blur。`GlassCard` 委托 `ModuleCard`；`GlassPill` 是轻量 badge；`GlassActionContent` 只提供 Row 布局 | **复用**：按层级选材质，不包裹普通内容卡片 |
| `ModuleCard`（`CommonComponents.kt`） | 普通内容唯一卡片表面：可传 tint/shape/padding，单层轻描边、0dp elevation | **复用**：不要再嵌套 `GlassSurface` |
| `CompactTopAppBar` / `SecondaryTopAppBar`（`TopAppBars.kt`）、`AppBottomSheet` / `BottomFormSheet`、`AppDialog`、`ModuleSearchBar` | 顶栏采用近不透明、设备分档背景透出；Sheet/Dialog 采用近实色单层边界；搜索框保持既有 surfaceVariant | **当前职责**：顶栏和弹层复用 Glass tokens，不改变窗口 inset、焦点/IME、滚动或手势；搜索框不自动叠加 GlassSurface |
| `GradientButton` / `AppSaveButton` | 48dp 高、AccentOrange 实色、共享低起伏边界、深色可读前景 | **复用**：保留实色主按钮以保障对比；材质边界与其余共享控件一致 |
| `AnimatedCard` | index*50ms 错峰、340ms FastOutSlowIn 上滑 20dp 淡入、instant 跳首帧 | **复用**：入场动画是行为基线，不改时长/曲线 |
| `ProgressBar` / `MiniStat` / `StatItem` / `StatusChip` | 渐变条 / 数值 / alpha0.12 底色 chip | 复用 |
| `EmptyState` | 64dp 图标 alpha0.4 + GradientButton | 复用 |
| `CategoryPicker` / `CategoryItem` / `TagPicker` / `TagChip` / `ColorPicker` | 分类网格(44dp 方块/2dp 选中描边)、标签组、24 预设色 | 复用（弹层走玻璃 Sheet） |
| `MonthSelector` | 月切换 | 复用 |
| `CapsuleSwitch` | 46x26 自绘、200ms | 复用 |
| `ModuleSearchBar` | extraLarge 圆角、surfaceVariant 底、无描边 | **当前职责**：通用搜索框，未接入共享 GlassSurface/token；需要材质时由页面调用处显式选择 |
| `SkeletonBox` / `LifeScreenSkeleton` | shimmer 1200ms 无限渐变 | 复用（降级时也用骨架，不用玻璃占位） |
| `SettingsMenuItem` / `SettingsCard` / `SettingRow` / `SectionHeader` / `SettingsSectionFooter` / `SingleChoiceDialog` | 行高 56/72、卡片零内边距、行内 16dp | **当前职责**：沿用各自现有结构；卡片如调用 ModuleCard 则继承普通内容表面，不存在全局玻璃自动注入 |
| `field/*`（Counter/Date/DateRange/Display/Input/Images/Money/Progress/Rating/Select/Tags） | 生活字段输入件 | 复用 |
| `SwipeActionBox` | 滑动操作容器 | 复用（手势基线） |
| `IconPicker` / `InlineColorPicker` / `ImageCrop*` / `ImageGridPicker` / `ImagePreview` | 选择/裁剪/预览 | 复用 |
| `BlockingProgressDialog`、`DialogWindowAnimation` | 阻塞进度、窗口动画开关 | 复用 |

## C. 壳层（`app/.../ui/navigation/AppNavigation.kt`）

| 件 | 现状 | 处置 |
|---|---|---|
| 窄屏底部导航 `MainTabs` 内 `GlassSurface(CHROME)+Row(60dp)+TabNavItem` | 4 tab；共享 chrome token，原 Row / TabNavItem 绘制与点击不变 | **当前实现**：回调、状态、安全区 inset 和 60dp 行高保持原样 |
| 宽屏 `NavigationRail` | Expanded 宽度时替代底栏；外层 `GlassSurface(CHROME)`，M3 Rail 背景透明 | **当前实现**：与紧凑底栏共用 chrome token；项、宽度、回调与导航语义保持不变 |
| `DemoModeBannerSlot` | 根壳层横幅，状态栏由根 Column 统一消费 | 复用（玻璃化不得破坏 inset 消费链） |
| 转场 | 外层 slide300+fade200；tab NavHost 显式 None；生活嵌套同外层但首页 None | **复用（冻结）** |

## D. 记账模块页面（`ui/bills/` + `ui/dashboard/`）

| 页面 | 组成 | 处置 |
|---|---|---|
| `BillScreen`（记账首页，tab） | CompactTopAppBar(账本切换 Popup/搜索/导入导出/报表/溢出菜单) + 汇总卡 + `CalendarView`(月/周) + PillToggle 类型筛选 + 分组账单列表(`BillListItem`+滑动删除) + 报销提示卡 + `DailyReceiptSheet` 小票 | 复用+继承；顶栏/卡片/弹层玻璃化 |
| `AddBillScreen` | 表单（金额/分类/钱包/日期/备注）+ 报销选择 Dialog | 复用 |
| `BillDetailScreen` | 详情 + 报销区 | 复用 |
| `BudgetScreen` | PeriodSelector + TotalBudgetCard + BudgetBar + BudgetGroup/BudgetRow + BudgetSkeleton + `BudgetEditDialog`(含 ThresholdSlider) | 复用 |
| `ReportScreen` | PeriodSelector/PeriodTabRow + IncomeExpenseToggle + SummarySection + DonutChart + CategoryRanking + TrendChart(周柱/月线/年柱) + GrayChartPlaceholder | 复用（图表不重绘，只换承载卡） |
| `ReimbursementScreen` | 汇总卡 + Tabs + 列表 + MarkDialog | 复用 |
| `BillImportHubScreen`/`BillImportScreen`（2751 行） | ImportCardSurface/ImportBottomBar/BillImportTopBar + 引导/预览/复核/编辑 Sheet 群 | **仅承载件玻璃化**：ImportCardSurface/ImportBottomBar/TopBar；复核与编辑表单结构不动 |
| `BillExportScreen` | RangeCard/SummaryCard/EmptyState/FormatSpec/ActionBar | 复用 |
| `AccountBookManageScreen` | 列表 + AccountBookBadge + Detail/Edit Sheet | 复用 |
| `BillFilterSheet`、`DailyReceiptSheet`(热敏小票含 Printer/ScallopedEdge/Barcode)、`DailySummaryPaper` | 小票是**拟物纸质**风格 | **复用且不做玻璃**：小票纸张保持不透明纸质（玻璃会破坏拟物与打印导出一致性），仅外层 Dialog 容器走玻璃 |
| `DashboardScreen` | 卡片游行 + 拖拽排序 + CardManagementDialog | 复用（拖拽手势基线不动） |
| `DashboardCards.kt` | VaultCard/NetWorthCard(金额遮罩)/QuickActionsCard/BudgetAlertCard/AnniversariesCard/HabitTodayCard/SubscriptionCard/TodayCard/AlertCard/JumpCapsule | 复用+经 ModuleCard 继承 |
| `BudgetTargetPicker` / `BudgetAlertCardParts` | 周期分段/目标行/进度 chip | 复用 |

## E. 生活模块页面（`ui/life/`，嵌套 NavHost）

路由：`LifeHome`、`LifeDetail(itemId)`、`LifeDayRead(dateKey)`、`LifeStats`、`LifeMonthlyReview`、`LifeCategoryDetail(category)`、`LifeFullList(mode,dateEpochDay)`、`LifeTemplateManage`、`LifeTemplateEdit(templateId)`、`LifeFieldLibrary`、`LifeCreateRecord(templateId,itemId)`。

| 页面 | 组成 | 处置 |
|---|---|---|
| `LifeScreen`(首页，2060 行) | LifeTopBar(统计/搜索/管理) + 三分类卡(紧凑胶囊/大卡两种形态) + 今日看板(周/月历 `LifeMonthCalendar` + 当日安排 + 逾期置顶 + 待安排) + 快捷添加 QuickAddBar + Snackbar + 扩展 FAB(单击创建面板/长按上次模板) + 滑动行(右滑完成/左滑删除+确认) + 教学卡 | 复用+继承；FAB 改玻璃（半透明+描边，保留单击/长按与触觉反馈）；滑动/日历/教学卡不动 |
| `LifeDetailScreen` + `LifeDetailHero`(1382 行：Money3/Ring/Days/Route/Cover/Note/Todo/Mood/Timer 8 种英雄区) + `LifeDetailSections`(表格/环/热力/画廊/分享) | 详情四段骨架 | 复用：英雄区与环/热力等自绘**不改图形**，仅承载卡玻璃化 |
| `LifeCreateRecordScreen` + `LifeCreateFieldKit`(1327 行：SimpleRowsCard/ComplexFieldCard/Pill/Slider/Color/Emoji/Person/Media/Checklist/Map/Table) | 34 种字段表单 | 复用 |
| `LifeTemplateManageScreen` / `LifeTemplateEditScreen`(1336 行：Identity/FieldList/BasicInfo/Reminder/Validation/IconColorSheet) | 模板管理与编辑 | 复用 |
| `LifeFieldLibraryScreen`(989 行) | 字段库 + 多个 Sheet(FieldSettings/ProgressStyle/Target/Reference) + AppSheet | 复用 |
| `LifeCategoryDetailScreen` | CategoryHeader/StatBadge/模板区/条目行/QuickActionSheet/TemplatePickerSheet | 复用 |
| `LifeFullListScreen` | Summary/Row/SwipeRow/EmptyState | 复用 |
| `LifeDayReadScreen` / `LifeMonthlyReviewScreen`(Overview/TopTemplates/MoodDistribution) / `LifeStatsScreen`(MetricsGrid/Compare/CategoryShare/WeekChart/Heat) | 只读/统计 | 复用 |
| `LifeFabSheet` / `LifeShareSheet` / `LifeRecordPreviewKit` / `LifeQuickEdit` / `LifePillToggle` / `LifeProgressStepper` / `LifeProgressKits` / `LifeInlineValue` / `RouteBoard`(轨迹+海拔) | 弹层与控件 | 复用（弹层走玻璃 Sheet） |

## F. 健身模块页面（`ui/fitness/`）

| 页面 | 组成 | 处置 |
|---|---|---|
| `FitnessTrainScreen`（tab） | TrainTopBar(动作库/我的) + 日历卡(WeekStrip/MonthGrid) + DayHeader + SessionCard/PlannedDayCard/EmptyDayCard + TrainDock(继续/开始/加练) | 复用+继承；Dock 玻璃化 |
| `FitnessSessionScreen` | SessionTopBar + SessionBody + `FitnessSetList`(组行44/RPE chip/重量次数/DoneToggle) + AddExerciseFab + RestBar + SetValueDialog | 复用；**训练中界面优先可读**：玻璃仅用于顶栏/FAB，组行保持不透明（计时/数字是高频注视区） |
| `FitnessScreen`(计划管理旧首页) | FitnessTopBar + CustomPlanCard/ActiveSessionCard/PlanRow/DeleteSessionDialog | 复用 |
| `FitnessPlanEditScreen` | PlanMetaFields/PlanItemRow/Stepper/PlanEditDialogs | 复用 |
| `ExerciseLibraryScreen` | CategoryRail(76dp 侧栏) + ExerciseGrid/Tile + `ExercisePickerSheet` | 复用 |
| `ExerciseDetailScreen` | StageVideo/PosterOnly + MetaCard + TextBlock + ExerciseDock | 复用（视频区不盖玻璃） |
| `FitnessWeightScreen` | TrendCard(折线)/TargetCard/ProfileBasisCard/WeightRowCard/WeightDialog | 复用 |
| `FitnessStatsScreen` + `FitnessStatsSections` | RangeTabs/PeriodHeader/StatsTotals/Heatmap(周/月/年)/BucketChart/PartsCard/SummaryCard | 复用 |
| `FitnessMineScreen` | StatsBoard/MineCard | 复用 |
| `FitnessProfileScreen` / `FitnessWizardScreen`(491 行：问项/预览/进度头/底栏) | 资料与生成向导 | 复用 |
| `SessionReportScreen` | ReportHeadline/StatText/PersonalRecordCard/DeltaRowCard | 复用；**已知 bug**：空数据时只剩汇总卡无空态文案（Routes.kt:79 注释，2026-12-06 真机发现）——本轮只补空态展示，不改数据逻辑 |
| `ExerciseHistoryCard` / `FitnessSparkline` / `FitnessRestBar` / `ExerciseMenuCallbacks`(Menu/RestSheet/Remove Dialogs) | 控件 | 复用 |

## G. 其余页面（自动继承，不单独改版）

`SettingsScreen`、`GeneralSettingsScreen`、`ReceiptStyleScreen`、`ReminderSettingsScreen`、`ManageCategoryScreen`、`CategoryScreen`、`DataStorageScreen`、`DataExchangeScreen`、`BackupScreen`、`DataClearScreen`、`AboutScreen`/`PrivacyPolicyScreen`、`LicenseScreen`、`VersionHistoryScreen`、`RecycleBinScreen`、`WalletScreen`/`WalletEditScreen`、`AppLockSettingsScreen`、`AutoBillPermissionScreen`、`WidgetPinScreen`/`WidgetConfigScreen`、`SearchScreen`、密码本 `Vault*`。
仅经共享组件继承玻璃；发现对比度问题按 token 降级规则修，不重排。

## H. 共享玻璃实现态（以代码为准）

| 文件 / API | 当前职责与边界 |
|---|---|
| `core/src/main/java/com/palmnote/ui/theme/GlassPerformanceTier.kt`：`GlassSurfaceMaterial`、`GlassPerformanceTier`、`GlassTokens`、`resolveGlassPerformanceTier()`、`detectGlassPerformanceTier()`、`LocalGlassPerformanceTier` | 唯一共享材质 token 与设备降级策略。FULL/REDUCED/MINIMAL 调整 chrome 透明度、描边、高光和阴影；低档逐步退回更实色、更少效果。 |
| `core/src/main/java/com/palmnote/ui/theme/Theme.kt`：`PalmNoteTheme` | 检测并提供 `LocalGlassPerformanceTier`；深浅主题由 `LocalIsDarkTheme` 提供给材质 API。没有 `LocalGlassStyle` / `LocalGlassEnabled`。 |
| `core/src/main/java/com/palmnote/ui/components/GlassComponents.kt`：`GlassSurface`、`GlassCard`、`GlassPill`、`GlassActionContent` | `GlassSurface` 是唯一玻璃绘制入口，区分 CONTENT/CHROME；`GlassCard` 复用 ModuleCard，`GlassPill` 仅作轻量 badge，`GlassActionContent` 仅提供布局。没有 `Modifier.glassBackground(...)`、`GlassBottomBar`、`GlassNavigationRail`、`GlassFab` 或 `rememberGlassCapability()`。 |
| `core/src/main/java/com/palmnote/ui/components/CommonComponents.kt`：`ModuleCard` | 普通内容唯一卡片容器，单层低对比边界、0dp elevation；不再提供 `glass` 布尔参数，不应嵌套 GlassSurface。 |
| `app/src/main/java/com/palmnote/ui/navigation/AppNavigation.kt`：`MainTabs` | 窄屏底栏与宽屏 `NavigationRail` 均复用 `GlassSurface(CHROME)`；Rail 保持 M3 容器透明 |

**边界**：当前 GlassSurface 提供克制半透明 chrome 和静态高光，不提供实时 backdrop blur；WallpaperBackground 的 RenderEffect 仅滤壁纸图像自身。不要将现有 API 描述为动态背景模糊，也不要按过时计划另建平行组件。页面表中的 FAB / 顶栏 / 弹层处置属于页面层视觉边界，不等于新增 GlassFab 或共享玻璃 API。

**不新增**：玻璃图表、玻璃日历格、玻璃组行、玻璃小票纸、玻璃开关/滑块——这些高频/自绘/拟物件保持清晰（见各表「复用」）。
