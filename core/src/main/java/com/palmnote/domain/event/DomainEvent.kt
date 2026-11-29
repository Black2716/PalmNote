package com.palmnote.domain.event

import com.palmnote.domain.model.BillType

sealed interface DomainEvent {
    // 账单事件
    data class BillCreated(val billId: Long, val type: BillType, val amount: Long) : DomainEvent
    data class BillUpdated(val billId: Long) : DomainEvent
    data class BillDeleted(val billId: Long) : DomainEvent
    data class BillRestored(val billId: Long) : DomainEvent
    // 生活事件

    /** 仍**无发布方**（2026-10-23 决定）：发布即激活 `ITEM_CREATED` 规则，而那条规则的关联目标
     * 疑似自关联（见 TriggerEventConsumer 注释），复活前要先修规则。生活数据的组件刷新
     * 由 UI 层直接调 WidgetUpdateHelper 承担。 */
    data class LifeItemCreated(val itemId: Long) : DomainEvent

    /** 有发布方（LifeItemRepositoryImpl，存钱后零值占位发布）；金额/总额传非零值是「存钱达标」规则的待办。 */
    data class SavingDeposit(val itemId: Long, val amount: Long, val total: Long) : DomainEvent

    /** 仍**无发布方**：打卡是「插入一条当天 ACTIVE 行」，与普通新建无法在仓储层可靠区分；消费者分支本是空的（成就评估待做）。打卡的组件刷新由 LifeDetailViewModel 与 HabitCheckInReceiver 直接承担。 */
    data class HabitCheckedIn(val itemId: Long, val streak: Int) : DomainEvent

    // 钱包事件

    /** 发布方 = `WalletRepositoryImpl`（2026-10-23 补），消费端刷概览与净资产组件。 */
    data class WalletBalanceChanged(val walletId: Long, val newBalance: Long) : DomainEvent

    // 数据事件

    /** 保持**无发布方**（有意）：恢复期间组件广播被抑制（restoring 窗口），发布了也白发；BackupViewModel 以 JUST_RESTORED 标记让重启后的 Application 补一次全量刷新。 */
    data class DataImported(val count: Int, val source: String) : DomainEvent
}
