# 生活模块逐页面点评（以当前源码静态审查为主）

> **审查边界：**本页主要依据当前工作区源码与行锚点静态审查，不是全量视觉验收；本轮未运行 Gradle／adb，也未逐屏操作应用。仅下文标记的少数流程引用 2026-12-11 已留存的模拟器证据；其余“风险／待实测”不代表设备上已复现。
>
> **已知实测：**模拟器从 2026 年 12 月横向翻到 2027 年 1 月后，月网格变化而标题仍为“今日看板”；选中 2027-01-04 后标题变成“1月4日看板”，对应 [issue 09](issues/09-life-calendar-header-month.md)。另从首页快速新建输入 Audit-task 并保存后，今日计数增加 1。见翻月截图（本机审计证据，未提交）、选中 1 月 4 日截图（本机审计证据，未提交）及快速新建保存截图（本机审计证据，未提交）。
>
> **版本边界：**本页是本轮优化前的基线点评；1.5.2 的实现与验证状态见 [optimization-status.md](optimization-status.md)。

## 逐页面点评

### 1. 生活首页

- **优点：**首页按分类入口、今日看板和待安排事项分层组织，并把初次加载与“所有模板已关闭”作为独立状态处理，静态结构上不易把加载空白误认为无数据。[LifeScreen.kt：L337–L380](../../app/src/main/java/com/palmnote/ui/life/LifeScreen.kt#L337-L380) [LifeScreen.kt：L617–L689](../../app/src/main/java/com/palmnote/ui/life/LifeScreen.kt#L617-L689)
- **风险／待实测：**[issue 10](issues/10-life-read-error-as-empty.md)指出部分读取异常会回退为空列表并呈现空态；异常注入与恢复流程未实测，不能据此说已在设备复现。[LifeCalendarViewModel.kt：L84–L98](../../app/src/main/java/com/palmnote/ui/life/LifeCalendarViewModel.kt#L84-L98)

### 2. 快速新建

- **优点：**仅在今日看板显示的一句话输入框支持发送键提交，成功／失败由 Snackbar 回馈且成功路径可撤销；已实测保存 Audit-task 后今日计数 +1。[LifeScreen.kt：L847–L895](../../app/src/main/java/com/palmnote/ui/life/LifeScreen.kt#L847-L895) [LifeScreen.kt：L2026–L2074](../../app/src/main/java/com/palmnote/ui/life/LifeScreen.kt#L2026-L2074) [LifeCalendarViewModel.kt：L193–L234](../../app/src/main/java/com/palmnote/ui/life/LifeCalendarViewModel.kt#L193-L234)
- **风险／待实测：**目前证据只覆盖普通文本创建，日期／时间自然语言解析、撤销操作、待办模板不可用和键盘遮挡等分支尚未走查。[LifeCalendarViewModel.kt：L193–L234](../../app/src/main/java/com/palmnote/ui/life/LifeCalendarViewModel.kt#L193-L234)

### 3. 周历

- **优点：**周／月可切换，日期选择状态由外部持有；周视图可横向翻周、点击选日，并支持长按进入该日回看。[LifeMonthCalendar.kt：L98–L110](../../app/src/main/java/com/palmnote/ui/life/LifeMonthCalendar.kt#L98-L110) [LifeMonthCalendar.kt：L180–L209](../../app/src/main/java/com/palmnote/ui/life/LifeMonthCalendar.kt#L180-L209) [LifeMonthCalendar.kt：L263–L275](../../app/src/main/java/com/palmnote/ui/life/LifeMonthCalendar.kt#L263-L275)
- **风险／待实测：**周视图的跨月周标题、快速连续翻周及窄屏／大字号下的日期触控与可读性尚未设备验证。[LifeMonthCalendar.kt：L116–L147](../../app/src/main/java/com/palmnote/ui/life/LifeMonthCalendar.kt#L116-L147)

### 4. 月历／看板

- **优点：**月历以日期格呈现事件热度与分类标记，并根据月份行数调整网格高度；日期选择后看板同步呈现对应日期内容。[LifeMonthCalendar.kt：L150–L227](../../app/src/main/java/com/palmnote/ui/life/LifeMonthCalendar.kt#L150-L227) [LifeMonthCalendar.kt：L287–L359](../../app/src/main/java/com/palmnote/ui/life/LifeMonthCalendar.kt#L287-L359) [LifeScreen.kt：L847–L890](../../app/src/main/java/com/palmnote/ui/life/LifeScreen.kt#L847-L890)
- **风险／已实测：**2026-12-11 模拟器从 2026 年 12 月翻至 2027 年 1 月时，月份网格已更新但标题仍为“今日看板”；选中 2027-01-04 后才显示“1月4日看板”，与 [issue 09](issues/09-life-calendar-header-month.md)一致。翻月证据（本机审计证据，未提交） 选日证据（本机审计证据，未提交） [LifeScreen.kt：L876–L890](../../app/src/main/java/com/palmnote/ui/life/LifeScreen.kt#L876-L890)

### 5. 分类详情

- **优点：**内容按模板分组，分区可折叠、已完成项可单独展开，并提供记录详情与长按快捷操作入口，便于在同一分类下整理多种记录。[LifeCategoryDetailScreen.kt：L407–L450](../../app/src/main/java/com/palmnote/ui/life/LifeCategoryDetailScreen.kt#L407-L450) [LifeCategoryDetailScreen.kt：L453–L455](../../app/src/main/java/com/palmnote/ui/life/LifeCategoryDetailScreen.kt#L453-L455)
- **风险／待实测：**页面主体为单列纵向滚动；模板和记录较多、展开已完成项或使用大字号时的定位效率、滚动到底与快捷操作可发现性尚未实测。[LifeCategoryDetailScreen.kt：L407–L450](../../app/src/main/java/com/palmnote/ui/life/LifeCategoryDetailScreen.kt#L407-L450)

### 6. 完整清单

- **优点：**逾期、选中日安排、待安排三种清单分开取数，并复用日期排期逻辑；安排列表另按时间排序，避免完整页与首页口径分裂。[LifeFullListScreen.kt：L80–L115](../../app/src/main/java/com/palmnote/ui/life/LifeFullListScreen.kt#L80-L115)
- **风险／待实测：**逾期列表会排除已纳入所选日安排的记录，需用跨日、已过时刻及每年重复等数据核对三种模式的标题、数量、空态与首页是否一致；本轮未覆盖这些组合。[LifeFullListScreen.kt：L90–L115](../../app/src/main/java/com/palmnote/ui/life/LifeFullListScreen.kt#L90-L115) [LifeFullListScreen.kt：L117–L202](../../app/src/main/java/com/palmnote/ui/life/LifeFullListScreen.kt#L117-L202)

### 7. 模板管理

- **优点：**模板按分类分组并显示总数／关闭数；关闭已有记录的模板前会说明记录保留，且可恢复显示，降低误操作成本。[LifeTemplateManageScreen.kt：L119–L158](../../app/src/main/java/com/palmnote/ui/life/LifeTemplateManageScreen.kt#L119-L158) [LifeTemplateManageScreen.kt：L164–L205](../../app/src/main/java/com/palmnote/ui/life/LifeTemplateManageScreen.kt#L164-L205)
- **风险／待确认：**自定义模板删除会连带硬删除记录且不可恢复，与设计规范的回收承诺存在待确认差异；[issue 11](issues/11-life-template-delete-contract.md)目前是规范／产品决策项，本轮未执行删除流程。[LifeTemplateManageScreen.kt：L297–L312](../../app/src/main/java/com/palmnote/ui/life/LifeTemplateManageScreen.kt#L297-L312) [LifeTemplateManageViewModel.kt：L100–L103](../../app/src/main/java/com/palmnote/ui/life/LifeTemplateManageViewModel.kt#L100-L103)

### 8. 模板编辑

- **优点：**编辑页把模板身份、字段、重复与提醒配置放在一条可滚动流程中，并在保存按钮附近呈现阻断项／提示项，阻断条件不满足时禁用保存。[LifeTemplateEditScreen.kt：L103–L180](../../app/src/main/java/com/palmnote/ui/life/LifeTemplateEditScreen.kt#L103-L180) [LifeTemplateEditScreen.kt：L564–L638](../../app/src/main/java/com/palmnote/ui/life/LifeTemplateEditScreen.kt#L564-L638) [LifeTemplateEditScreen.kt：L313–L374](../../app/src/main/java/com/palmnote/ui/life/LifeTemplateEditScreen.kt#L313-L374)
- **风险／待实测：**字段很多或键盘弹出时，字段编辑、提醒日期选择、校验信息和底部保存入口的滚动可达性尚未在小屏／大字号下验证。[LifeTemplateEditScreen.kt：L313–L380](../../app/src/main/java/com/palmnote/ui/life/LifeTemplateEditScreen.kt#L313-L380)

### 9. 字段库

- **优点：**字段类型按组展示并支持搜索选择，字段库与模板编辑分成独立页面，避免把所有字段配置挤在编辑主表单里。[LifeFieldLibraryScreen.kt：L756–L875](../../app/src/main/java/com/palmnote/ui/life/LifeFieldLibraryScreen.kt#L756-L875) [LifeNavHost.kt：L166–L187](../../app/src/main/java/com/palmnote/ui/life/LifeNavHost.kt#L166-L187)
- **风险／待实测：**搜索无结果、输入法提交、逐项选择后返回编辑器以及读屏／大字号下字段类型提示的理解成本尚未走查。[LifeFieldLibraryScreen.kt：L756–L875](../../app/src/main/java/com/palmnote/ui/life/LifeFieldLibraryScreen.kt#L756-L875)

### 10. 记录表单

- **优点：**表单根据模板动态渲染字段，并对空表单／不可用字段提供显式说明；日期、时间等控件有独立选择器，减少自由输入格式负担。[LifeCreateRecordScreen.kt：L56–L230](../../app/src/main/java/com/palmnote/ui/life/LifeCreateRecordScreen.kt#L56-L230) [LifeCreateRecordScreen.kt：L232–L345](../../app/src/main/java/com/palmnote/ui/life/LifeCreateRecordScreen.kt#L232-L345)
- **风险／待实测：**多类型长表单下键盘与日期／时间弹层的切换、保存按钮可达性、媒体选择返回后的状态保持尚未实测。[LifeCreateRecordScreen.kt：L56–L230](../../app/src/main/java/com/palmnote/ui/life/LifeCreateRecordScreen.kt#L56-L230) [LifeCreateFieldKit.kt：L1070–L1125](../../app/src/main/java/com/palmnote/ui/life/LifeCreateFieldKit.kt#L1070-L1125)

### 11. 记录详情

- **优点：**详情页按英雄区、指标、模板字段组、时间与关联信息组织，并把清单勾选、进度调整、专注计时等与字段类型对应的操作放在内容上下文中。[LifeDetailScreen.kt：L285–L363](../../app/src/main/java/com/palmnote/ui/life/LifeDetailScreen.kt#L285-L363)
- **风险／待实测：**字段组很多、值很长或含媒体时的首屏信息密度与滚动体验，以及就地编辑、分享和删除确认的完整链路，本轮未设备验收。[LifeDetailScreen.kt：L66–L195](../../app/src/main/java/com/palmnote/ui/life/LifeDetailScreen.kt#L66-L195) [LifeDetailScreen.kt：L285–L363](../../app/src/main/java/com/palmnote/ui/life/LifeDetailScreen.kt#L285-L363)

### 12. 单日回看

- **优点：**页面标题包含指定月日和星期，将某日记录作为独立只读回顾入口，与首页日历长按动作相连。[LifeDayReadScreen.kt：L38–L60](../../app/src/main/java/com/palmnote/ui/life/LifeDayReadScreen.kt#L38-L60) [LifeNavHost.kt：L226–L232](../../app/src/main/java/com/palmnote/ui/life/LifeNavHost.kt#L226-L232)
- **风险／待实测：**[issue 10](issues/10-life-read-error-as-empty.md)记录该页 ViewModel 的读取异常可能回退为空列表并显示空态；没有做异常注入，需验证失败态能否与真实无记录区分。[LifeDayReadViewModel.kt：L27–L43](../../app/src/main/java/com/palmnote/ui/life/LifeDayReadViewModel.kt#L27-L43) [LifeDayReadScreen.kt：L89–L108](../../app/src/main/java/com/palmnote/ui/life/LifeDayReadScreen.kt#L89-L108)

### 13. 统计

- **优点：**统计页显式区分加载中与首次无数据，并组合指标、分类占比、近 7 天趋势、热力图和月度回顾入口，信息层次清晰。[LifeStatsScreen.kt：L84–L124](../../app/src/main/java/com/palmnote/ui/life/LifeStatsScreen.kt#L84-L124)
- **风险／待实测：**图表在窄屏／大字号下的标签可读性、色阶差异及读屏语义尚未验收；源码结构无法替代视觉和辅助功能检查。[LifeStatsScreen.kt：L278–L421](../../app/src/main/java/com/palmnote/ui/life/LifeStatsScreen.kt#L278-L421)

### 14. 月度回顾

- **优点：**可在上月与去年区间间切换，内容包含总览、常用模板和心情分布，并提供将页面导出分享的入口。[LifeMonthlyReviewScreen.kt：L64–L107](../../app/src/main/java/com/palmnote/ui/life/LifeMonthlyReviewScreen.kt#L64-L107) [LifeMonthlyReviewScreen.kt：L137–L164](../../app/src/main/java/com/palmnote/ui/life/LifeMonthlyReviewScreen.kt#L137-L164) [LifeMonthlyReviewScreen.kt：L193–L212](../../app/src/main/java/com/palmnote/ui/life/LifeMonthlyReviewScreen.kt#L193-L212)
- **风险／待实测：**源码中的读取错误分支只显示错误文本而没有就地重试按钮；实际错误注入、切换区间后的加载反馈和长图分享裁切均未实测。[LifeMonthlyReviewScreen.kt：L169–L191](../../app/src/main/java/com/palmnote/ui/life/LifeMonthlyReviewScreen.kt#L169-L191) [LifeMonthlyReviewScreen.kt：L109–L134](../../app/src/main/java/com/palmnote/ui/life/LifeMonthlyReviewScreen.kt#L109-L134)

### 15. 通知提醒授权／拒绝

- **优点：**生活模板可显式配置提醒类型与日期字段；共享提醒设置页先展示权限说明，永久拒绝分支提供跳转系统应用设置的入口。[LifeTemplateEditScreen.kt：L313–L321](../../app/src/main/java/com/palmnote/ui/life/LifeTemplateEditScreen.kt#L313-L321) [LifeTemplateEditScreen.kt：L1252–L1313](../../app/src/main/java/com/palmnote/ui/life/LifeTemplateEditScreen.kt#L1252-L1313) [ReminderSettingsScreen.kt：L235–L294](../../app/src/main/java/com/palmnote/ui/settings/ReminderSettingsScreen.kt#L235-L294)
- **风险／待实测：**授权、首次拒绝、永久拒绝、从系统设置重新授权及不同 Android 版本的状态恢复均未实机走查；权限页面属于共享设置入口，不是生活模块内的独立屏幕。[ReminderSettingsScreen.kt：L47–L67](../../app/src/main/java/com/palmnote/ui/settings/ReminderSettingsScreen.kt#L47-L67) [ReminderSettingsScreen.kt：L235–L294](../../app/src/main/java/com/palmnote/ui/settings/ReminderSettingsScreen.kt#L235-L294)

## 覆盖边界

本点评覆盖用户指定的生活页面与主要状态，但未覆盖所有字段类型、模板组合、数据规模、深色模式、英文、系统字体缩放、小屏机型、TalkBack、系统权限实际弹窗及异常注入；因此不能视为全量 UI 验收。未执行产品代码修改。
