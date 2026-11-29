package com.palmnote.feature.autobill

enum class BillDirection { EXPENSE, INCOME }
enum class AccountType { WECHAT, ALIPAY, UNIONPAY, BANK, OTHER }
enum class IngestChannel { NOTIFICATION, SMS }
data class IncomingPayment(
    val channel: IngestChannel,
    val amountCents: Long,
    val kind: BillDirection,
    val accountType: AccountType,
    val counterparty: String = "",
    val refNo: String? = null,
    val rawText: String = "",
    val time: Long = System.currentTimeMillis(),
    val sourcePackage: String? = null,
    val sender: String? = null,
    val sourceKey: String? = null
)
