package com.palmnote.ui.navigation

import kotlinx.serialization.Serializable

/** 外层 NavHost 的类型安全路由 */
@Serializable
data object MainTabs

@Serializable
data object TabDashboard

@Serializable
data object TabBill

@Serializable
data object TabLife

@Serializable
data class AddBill(val billId: Long? = null, val selectedDate: Long? = null)

@Serializable
data class BillDetail(val billId: Long)

/**
 * 预算页。[period] 是要停在哪个周期页签（`BudgetPeriod.name`），空串 = 月。
 *
 * 首页预警卡会带上预警那一条自己的周期：周预算的预警点进去却停在月页签，
 * 等于「看到超支提示、进去找不到那条预算」。
 */
@Serializable
data class Budget(val period: String = "")

@Serializable
data class Report(val selectedBookId: Long = -1L, val bookName: String = "")

/** 导入 / 导出枢纽（两张入口卡）。导入页与导出页都从这里进，返回也回到这里。 */
@Serializable
data object BillImportHub

/**
 * 导入流程页（解析 → 预览 → 结果）。
 *
 * [fileUri] 非空 = 从枢纽页「文件导入」卡直选文件进来：进页即解析，跳过 IDLE 首屏
 * （2026-11-06 定案：点卡直接导入文件，不用再进入导入页）。空 = 常规进入，先给
 * 「选择账单文件」首屏（重试/继续导入等路径仍从这里走自己的文件选择器）。
 */
@Serializable
data class BillImport(val fileUri: String? = null)

/** 导出账单流水：独立页（导入/导出枢纽页的第二张卡进入）。 */
@Serializable
data object BillExport

/** 报销管理：待报销汇总与逐笔标记。 */
@Serializable
data object Reimbursement

@Serializable
data class Category(val type: String = "EXPENSE")

@Serializable
data object Settings

@Serializable
data object About

@Serializable
data object PrivacyPolicy

@Serializable
data object OpenSourceLicense

@Serializable
data object VersionHistory

@Serializable
data object RecycleBin

@Serializable
data object Wallet

@Serializable
data class WalletEdit(val walletId: Long? = null)

@Serializable
data object DataClear

@Serializable
data object Search

@Serializable
data object AccountBookManage

@Serializable
data object Backup

@Serializable
data object DataExchange

@Serializable
data object GeneralSettings

/** 小票样式选择：两种纸样全尺寸展示，点选切换。 */
@Serializable
data object ReceiptStyleSettings

@Serializable
data object AutoBillPermissions

@Serializable
data object ReminderSettings

@Serializable
data object ManageCategory

@Serializable
data object DataStorage

@Serializable
data object AppLockSettings

@Serializable
data object WidgetSettings

@Serializable
data object Vault

@Serializable
data class VaultDetail(val entryId: Long)

@Serializable
data class VaultEdit(val entryId: Long? = null)

@Serializable
data object VaultSettings

/**
 * 健身二级页（旧首页：三段式 —— 进行中 → 本周日历与当日记录 → 计划列表）。
 *
 * **曾经**是健身模块的唯一入口，但底部第 4 个 tab 上线后，常驻入口改由 [TabFitness] 承担。
 * 这一页保留：它承载「计划管理」那一块（Custom plan / New plan / 计划列表），
 * 从训练页顶栏或 Plans 区进来。
 */
@Serializable
data object Fitness

/**
 * 底部第 4 个 tab：训练页。
 *
 * 布局对齐原版 `pages/train`（周历卡 + 当日训练卡 + 计划预览 + 底部 dock），
 * 与 [Fitness] 并存而不是替换它 —— 两者职责不同：
 * 这一页回答「今天练什么 / 怎么开练」，[Fitness] 回答「我有哪些计划、怎么改」。
 *
 * 加 tab 要同步改 [AppNavigation] 的 4 处硬编码索引：
 * `showBottomBar` / `isTabSelected` / `onTabClick` / `bottomNavItems`。
 */
@Serializable
data object TabFitness

/** 一次训练的过程页。[sessionId] 为 -1 时表示"当前进行中的训练"。 */
@Serializable
data class FitnessSession(val sessionId: Long = -1L)

/** 计划编辑页。[templateId] 为 0 表示新建。 */
@Serializable
data class FitnessPlanEdit(val templateId: Long = 0L)

/**
 * 体重 / 身体数据页。
 *
 * 独立于训练页：体重是低频（每天最多一次）、训练是高频，
 * 混在一个页面里会让两者都变重。入口放在健身首页顶栏。
 */
@Serializable
data object FitnessWeight

/** 动作详情页：视频演示 + 讲解。列表页只放封面，视频只在这里播。 */
@Serializable
data class FitnessExerciseDetail(val exerciseId: String)

/**
 * 训练总结页：本次训练的汇总 + 逐动作与上次对比。
 *
 * 注意「对比」只在**逐动作数据非空时**才渲染（见 SessionReportScreen 的 items(ui.rows)）。
 * 空数据时页面只剩一张汇总卡、下方大片留白 —— 2026-12-06 真机截图发现该空态无提示，
 * 需要补空态文案。此前注释写「练完后立刻看本次成绩与上次对比」夸大了实际行为。
 */
@Serializable
data class FitnessReport(val sessionId: Long)

/** 计划向导：3 问 + 预览，产出一套周计划。 */
@Serializable
data object FitnessWizard

/** 健身设置：性别/年龄/俯卧撑/经验，驱动起始重量估算。 */
@Serializable
data object FitnessProfile

/** 训练统计：周/月/年 + 热力图。与单次总结页互补。 */
@Serializable
data object FitnessStats

/** 全屏动作库（浏览模式）：左侧部位栏 + 右侧封面网格。 */
@Serializable
data object FitnessLibraryBrowse

/** 「我的」：汇总体重 / 统计 / 设置入口，替代顶栏一排图标。 */
@Serializable
data object FitnessMine
