# Dashboard 与账单模块逐页面点评

> **证据边界：**以下点评基于当前工作区源码静态审查，不是本轮模拟器／真机视觉验收；账单新增与详情的正金额闭环此前已在模拟器走通，但这不代表本轮视觉验收，账单搜索、文件导入／复核及批次撤销本轮均未实测。Dashboard 的运行时空态与卡片曾抽查，未确认缺陷；下文不将未验证的可能性登记为已复现问题。
>
> 源码链接按本文件所在的 `.scratch/ui-audit/` 目录计算，使用 `../../app/...`，以确保链接实际指向仓库内的源码。
>
> **版本边界：**本页是本轮优化前的基线点评；1.5.2 的实现与验证状态见 [optimization-status.md](optimization-status.md)。

## Dashboard

### 首页与卡片管理入口

- **做得好：**顶栏将搜索、卡片管理和设置做成带无障碍描述的独立入口，卡片管理弹窗允许滚动查看、开关卡片，并为净资产卡配色和预算预警目标提供对应控制。[DashboardScreen.kt#L390-L412](../../app/src/main/java/com/palmnote/ui/dashboard/DashboardScreen.kt#L390-L412)；[DashboardCards.kt#L1036-L1085](../../app/src/main/java/com/palmnote/ui/dashboard/DashboardCards.kt#L1036-L1085)
- **风险／待验证：**当前没有已确认缺陷；深色、大字号下管理弹窗末项及各开关的可达性尚未做设备视觉与触控复核。[DashboardCards.kt#L1036-L1053](../../app/src/main/java/com/palmnote/ui/dashboard/DashboardCards.kt#L1036-L1053)

### 净资产区

- **做得好：**主值按总资产减信用卡欠款计算，并在有信用卡时展示资产／负债构成，同时提供金额隐私切换和演示数据标记。[DashboardCards.kt#L193-L253](../../app/src/main/java/com/palmnote/ui/dashboard/DashboardCards.kt#L193-L253)；[DashboardCards.kt#L254-L284](../../app/src/main/java/com/palmnote/ui/dashboard/DashboardCards.kt#L254-L284)
- **风险／待验证：**英文长金额、窄屏与隐私遮挡状态下，主值、构成行和演示标记能否保持清晰且不互相挤压尚未做视觉验收。[DashboardCards.kt#L214-L253](../../app/src/main/java/com/palmnote/ui/dashboard/DashboardCards.kt#L214-L253)；[DashboardCards.kt#L254-L284](../../app/src/main/java/com/palmnote/ui/dashboard/DashboardCards.kt#L254-L284)

## 账单

### 账单首页／日历

- **做得好：**账单页把当前选中日／账本带入新增入口，日历可切换周月视图，且无账单时显示明确的开始记账空态。[BillScreen.kt#L371-L390](../../app/src/main/java/com/palmnote/ui/bills/BillScreen.kt#L371-L390)；[BillScreen.kt#L657-L665](../../app/src/main/java/com/palmnote/ui/bills/BillScreen.kt#L657-L665)；[CalendarView.kt#L214-L265](../../app/src/main/java/com/palmnote/ui/bills/CalendarView.kt#L214-L265)
- **风险／待验证：**周月切换、横向翻页及不同月份行数变化时的视觉稳定性尚未在本轮设备上复核，不据此声称存在布局缺陷。[BillScreen.kt#L397-L426](../../app/src/main/java/com/palmnote/ui/bills/BillScreen.kt#L397-L426)；[CalendarView.kt#L214-L234](../../app/src/main/java/com/palmnote/ui/bills/CalendarView.kt#L214-L234)

### 搜索

- **做得好：**搜索栏直接嵌入顶栏，支持输入、清空和取消返回账单列表。[BillScreen.kt#L155-L165](../../app/src/main/java/com/palmnote/ui/bills/BillScreen.kt#L155-L165)；[BillScreen.kt#L280-L285](../../app/src/main/java/com/palmnote/ui/bills/BillScreen.kt#L280-L285)
- **风险／待验证：**搜索结果仍按保留的 `selectedDay` 过滤，而搜索时日历隐藏，可能漏掉其他日期结果或混入跨月同日记录；这是既有静态发现 **issue06**，搜索本轮未实测。[BillScreen.kt#L97-L112](../../app/src/main/java/com/palmnote/ui/bills/BillScreen.kt#L97-L112)；[BillScreen.kt#L397-L402](../../app/src/main/java/com/palmnote/ui/bills/BillScreen.kt#L397-L402)；[issue06](issues/06-bill-search-date-filter.md)

### 新增／编辑

- **做得好：**新增与编辑共用按类型组织的表单，金额字段有字段级错误提示，保存中会禁用按钮并显示进度；正金额新增到详情的闭环此前已在模拟器实测。[AddBillScreen.kt#L81-L105](../../app/src/main/java/com/palmnote/ui/bills/AddBillScreen.kt#L81-L105)；[AddBillScreen.kt#L205-L224](../../app/src/main/java/com/palmnote/ui/bills/AddBillScreen.kt#L205-L224)；[AddBillScreen.kt#L722-L742](../../app/src/main/java/com/palmnote/ui/bills/AddBillScreen.kt#L722-L742)
- **风险／待验证：**保存前只检查金额非空且可解析，未检查金额必须大于零，故零／负金额是既有静态风险 **issue05**，本轮不宣称已在设备端复现。[BillViewModel.kt#L577-L603](../../app/src/main/java/com/palmnote/ui/bills/BillViewModel.kt#L577-L603)；[issue05](issues/05-bill-nonpositive-amount.md)

### 账单详情

- **做得好：**详情集中呈现金额、类型、分类、日期、账户及可选备注／图片，并提供明确的编辑和二次确认删除入口；正金额记录详情此前已在模拟器走通。[BillDetailScreen.kt#L129-L185](../../app/src/main/java/com/palmnote/ui/bills/BillDetailScreen.kt#L129-L185)；[BillDetailScreen.kt#L270-L300](../../app/src/main/java/com/palmnote/ui/bills/BillDetailScreen.kt#L270-L300)
- **风险／待验证：**正文只在 `bill != null` 时绘制内容，加载中或记录失效时没有显式加载／缺失状态，需确认用户不会看到无解释的空白页。[BillDetailScreen.kt#L118-L123](../../app/src/main/java/com/palmnote/ui/bills/BillDetailScreen.kt#L118-L123)；[BillDetailViewModel.kt#L82-L93](../../app/src/main/java/com/palmnote/ui/bills/BillDetailViewModel.kt#L82-L93)

### 预算

- **做得好：**预算页以吸顶周期选择器组织总额、分类和账本预算，加载期用骨架占位，空分类／空账本时添加操作也有提示反馈。[BudgetScreen.kt#L154-L180](../../app/src/main/java/com/palmnote/ui/bills/BudgetScreen.kt#L154-L180)；[BudgetScreen.kt#L181-L249](../../app/src/main/java/com/palmnote/ui/bills/BudgetScreen.kt#L181-L249)
- **风险／待验证：**长分类／账本列表与预算编辑弹窗在大字号、软键盘弹起及窄屏下的滚动和按钮可达性尚未做视觉验收。[BudgetScreen.kt#L163-L180](../../app/src/main/java/com/palmnote/ui/bills/BudgetScreen.kt#L163-L180)；[BudgetEditDialog.kt#L110-L149](../../app/src/main/java/com/palmnote/ui/bills/BudgetEditDialog.kt#L110-L149)；[BudgetEditDialog.kt#L247-L263](../../app/src/main/java/com/palmnote/ui/bills/BudgetEditDialog.kt#L247-L263)

### 统计报表

- **做得好：**报表顶栏标出账本范围，页面分层提供周期、收支切换、汇总、分类图表和趋势图，空图表还提供新增账单的下一步入口。[ReportScreen.kt#L70-L134](../../app/src/main/java/com/palmnote/ui/bills/ReportScreen.kt#L70-L134)；[ReportScreen.kt#L455-L475](../../app/src/main/java/com/palmnote/ui/bills/ReportScreen.kt#L455-L475)
- **风险／待验证：**加载错误目前直接显示 `state.error` 且页面未见就地重试入口，需验证错误文案可理解性及用户能否找到恢复路径。[ReportScreen.kt#L116-L126](../../app/src/main/java/com/palmnote/ui/bills/ReportScreen.kt#L116-L126)；[ReportViewModel.kt#L150-L167](../../app/src/main/java/com/palmnote/ui/bills/ReportViewModel.kt#L150-L167)

### 账本管理

- **做得好：**账本列表支持新建、编辑、设为默认和隐藏，空列表有引导，示例账本不展示删除入口。[AccountBookManageScreen.kt#L62-L79](../../app/src/main/java/com/palmnote/ui/bills/AccountBookManageScreen.kt#L62-L79)；[AccountBookManageScreen.kt#L114-L158](../../app/src/main/java/com/palmnote/ui/bills/AccountBookManageScreen.kt#L114-L158)
- **风险／待验证：**删除确认说明账本本身不可恢复、账单可从回收站恢复，但这两个恢复边界是否被用户正确理解仍需任务走查。[AccountBookManageScreen.kt#L175-L187](../../app/src/main/java/com/palmnote/ui/bills/AccountBookManageScreen.kt#L175-L187)；[strings.xml#L1139](../../app/src/main/res/values/strings.xml#L1139)

### 钱包管理

- **做得好：**钱包页将总资产与信用卡欠款分开展示，并为钱包列表保留启用开关、详情和新增入口。[WalletScreen.kt#L101-L139](../../app/src/main/java/com/palmnote/ui/settings/WalletScreen.kt#L101-L139)；[WalletScreen.kt#L142-L159](../../app/src/main/java/com/palmnote/ui/settings/WalletScreen.kt#L142-L159)
- **风险／待验证：**总余额流初值为 `null`，界面将其直接显示为零，冷启动查询尚未返回时可能短暂呈现“¥0.00”，需实测是否形成误导性闪烁。[WalletViewModel.kt#L19-L27](../../app/src/main/java/com/palmnote/ui/settings/WalletViewModel.kt#L19-L27)；[WalletScreen.kt#L101-L108](../../app/src/main/java/com/palmnote/ui/settings/WalletScreen.kt#L101-L108)

### 回收站

- **做得好：**账单与生活数据分标签查看，每条提供恢复／永久删除，清空操作另有确认弹窗。[RecycleBinScreen.kt#L38-L51](../../app/src/main/java/com/palmnote/ui/settings/RecycleBinScreen.kt#L38-L51)；[RecycleBinScreen.kt#L77-L103](../../app/src/main/java/com/palmnote/ui/settings/RecycleBinScreen.kt#L77-L103)；[RecycleBinScreen.kt#L130-L149](../../app/src/main/java/com/palmnote/ui/settings/RecycleBinScreen.kt#L130-L149)
- **风险／待验证：**清空确认后会立即关闭弹窗，而批量硬删除在后台逐条执行且没有进度或忙碌反馈，大回收站场景的结果可见性需验证。[RecycleBinScreen.kt#L38-L50](../../app/src/main/java/com/palmnote/ui/settings/RecycleBinScreen.kt#L38-L50)；[RecycleBinViewModel.kt#L50-L55](../../app/src/main/java/com/palmnote/ui/settings/RecycleBinViewModel.kt#L50-L55)

### 导入／导出枢纽

- **做得好：**枢纽把文件导入和导出拆成独立入口，导入卡直接打开系统文件选择器，选中文件后才进入解析流程。[BillImportScreen.kt#L196-L229](../../app/src/main/java/com/palmnote/ui/bills/BillImportScreen.kt#L196-L229)
- **风险／待验证：**系统选择器取消、不可读 URI 与不支持文件的完整反馈路径尚未在设备上走查，本条是待验证项而非已复现缺陷。[BillImportScreen.kt#L204-L229](../../app/src/main/java/com/palmnote/ui/bills/BillImportScreen.kt#L204-L229)；[BillImportScreen.kt#L274-L299](../../app/src/main/java/com/palmnote/ui/bills/BillImportScreen.kt#L274-L299)

### 文件导入／复核

- **做得好：**预览以“待复核／全部／已跳过”分流，并在同一工作区展示目标账本、选择计数和导入动作，复核列表支持就地编辑字段。[BillImportScreen.kt#L1385-L1465](../../app/src/main/java/com/palmnote/ui/bills/BillImportScreen.kt#L1385-L1465)；[BillImportScreen.kt#L1473-L1521](../../app/src/main/java/com/palmnote/ui/bills/BillImportScreen.kt#L1473-L1521)
- **风险／待验证：**选择新分类只更新 `category`、未同步 `categoryResolved`，而“全部”列表计算复核原因时又使用默认参数，存在分类修正后状态残留／筛选结果不一致的静态风险 **issue07**，本轮未实测导入文件。[BillImportScreen.kt#L1823-L1830](../../app/src/main/java/com/palmnote/ui/bills/BillImportScreen.kt#L1823-L1830)；[BillImportScreen.kt#L2411-L2417](../../app/src/main/java/com/palmnote/ui/bills/BillImportScreen.kt#L2411-L2417)；[ImportReviewFlags.kt#L26-L37](../../app/src/main/java/com/palmnote/ui/bills/ImportReviewFlags.kt#L26-L37)；[issue07](issues/07-import-review-category-state.md)

### 导入结果／批次撤销

- **做得好：**导入结果页汇总处理数量，并将撤销、完成和继续导入分成清楚的后续动作。[BillImportScreen.kt#L1278-L1319](../../app/src/main/java/com/palmnote/ui/bills/BillImportScreen.kt#L1278-L1319)
- **风险／待验证：**撤销按账单逐条删除且可被取消，取消会把页面状态重置为 `IDLE`，可能留下部分账单已进回收站、结果页及续做入口消失的状态，这是静态发现 **issue08**，本轮未实测。[BillImportScreen.kt#L319-L330](../../app/src/main/java/com/palmnote/ui/bills/BillImportScreen.kt#L319-L330)；[BillImportViewModel.kt#L114-L122](../../app/src/main/java/com/palmnote/ui/bills/BillImportViewModel.kt#L114-L122)；[BillImportViewModel.kt#L570-L595](../../app/src/main/java/com/palmnote/ui/bills/BillImportViewModel.kt#L570-L595)；[issue08](issues/08-import-cancel-partial-undo.md)

### 导出

- **做得好：**导出页先展示记录数、范围和账本／钱包覆盖，再提供可换行的日期预设、格式说明及固定底部导出／重试操作。[BillExportScreen.kt#L104-L121](../../app/src/main/java/com/palmnote/ui/bills/BillExportScreen.kt#L104-L121)；[BillExportScreen.kt#L149-L180](../../app/src/main/java/com/palmnote/ui/bills/BillExportScreen.kt#L149-L180)；[BillExportScreen.kt#L484-L505](../../app/src/main/java/com/palmnote/ui/bills/BillExportScreen.kt#L484-L505)
- **风险／待验证：**自定义日期选择、系统保存位置选择器取消与导出失败反馈，以及窄屏／大字号下底部操作区可达性尚未做设备视觉和流程验收。[BillExportScreen.kt#L124-L137](../../app/src/main/java/com/palmnote/ui/bills/BillExportScreen.kt#L124-L137)；[BillExportScreen.kt#L474-L505](../../app/src/main/java/com/palmnote/ui/bills/BillExportScreen.kt#L474-L505)
