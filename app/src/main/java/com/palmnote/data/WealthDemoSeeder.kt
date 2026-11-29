package com.palmnote.data

import android.content.Context
import com.palmnote.data.datastore.PreferencesManager
import com.palmnote.data.db.dao.AccountBookDao
import com.palmnote.data.db.dao.BillDao
import com.palmnote.data.db.dao.BillRecycleBinDao
import com.palmnote.data.db.dao.BudgetDao
import com.palmnote.data.db.dao.WalletDao
import com.palmnote.data.db.entity.AccountBook
import com.palmnote.data.db.entity.Bill
import com.palmnote.data.db.entity.Budget
import com.palmnote.data.db.entity.Wallet
import com.palmnote.domain.model.BillType
import com.palmnote.domain.model.BudgetPeriod
import com.palmnote.domain.model.BudgetScope
import com.palmnote.domain.model.DemoOrigin
import com.palmnote.domain.model.PaymentMethod
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/** 示例账本、钱包、账单与预算的播种/清理。 */
@Singleton
class WealthDemoSeeder @Inject constructor(
    @ApplicationContext private val context: Context,
    private val billDao: BillDao,
    private val walletDao: WalletDao,
    private val budgetDao: BudgetDao,
    private val accountBookDao: AccountBookDao,
    private val billRecycleBinDao: BillRecycleBinDao
) {
    companion object {
        const val SEED_VERSION = 16
        private const val DEMO_BOOK_NAME = "示例账本"
        private const val FALLBACK_BOOK_NAME = "默认账本"
    }

    data class ClearResult(val removed: Int, val kept: Int = 0)

    suspend fun countUserRows(): Int = billDao.countUserBillsInDemoBooks() + walletDao.countUserWallets()
    suspend fun countUserBillsInDemoBooks(): Int = billDao.countUserBillsInDemoBooks()

    suspend fun ensureSeeded(preferences: PreferencesManager): Int {
        if (!preferences.lifeDemoMode.first()) return 0
        val upToDate = preferences.wealthDemoSeeded.first() &&
            preferences.wealthDemoSeedVersion.first() >= SEED_VERSION
        if (upToDate && accountBookDao.demoBookId() != null && walletDao.countDemoWallets() > 0) return 0
        return reseed(preferences)
    }

    suspend fun reseed(preferences: PreferencesManager): Int {
        graduateUserRows()
        deleteDemoRows()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        val walletIds = seedWallets()
        val bookId = accountBookDao.insertBook(
            AccountBook(name = DemoTexts.localize(context, DEMO_BOOK_NAME), bookType = "DAILY", isDemo = true)
        )
        val inserted = seedBills(bookId, walletIds, today, zone) + seedBudgets()
        preferences.setWealthDemoSeeded(true)
        preferences.setWealthDemoSeedVersion(SEED_VERSION)
        return inserted
    }

    private suspend fun graduateUserRows() {
        if (billDao.countUserBillsInDemoBooks() > 0) {
            val target = accountBookDao.firstRealBookId() ?: accountBookDao.insertBook(
                AccountBook(name = DemoTexts.localize(context, FALLBACK_BOOK_NAME), isDefault = true)
            )
            billDao.graduateUserBillsFromDemoBooks(target)
        }
        walletDao.graduateUserWallets()
    }

    private suspend fun seedWallets(): List<Long> = demoWallets.map { spec ->
        walletDao.insert(Wallet(
            name = DemoTexts.localize(context, spec.name), type = spec.type, color = spec.color,
            bankName = DemoTexts.localize(context, spec.bankName), cardNumber = spec.cardNumber,
            initialBalance = 0, currentBalance = spec.balance, isEnabled = true,
            isDemo = true, demoOrigin = DemoOrigin.SEED
        ))
    }

    private suspend fun seedBills(bookId: Long, walletIds: List<Long>, today: LocalDate, zone: ZoneId): Int {
        demoBillSeeds.forEach { seed ->
            val date = seed.resolveDate(today)
            val at = date.atTime(seed.hour, seed.minute).atZone(zone).toInstant().toEpochMilli()
            billDao.insertBill(Bill(
                amount = seed.amount, type = BillType.valueOf(seed.type), category = seed.category,
                subCategory = "", date = at,
                yearMonth = java.time.Instant.ofEpochMilli(at).atZone(zone).toLocalDate()
                    .let { "%04d-%02d".format(it.year, it.monthValue) },
                accountBookId = bookId, walletId = walletIds[seed.walletIndex],
                toWalletId = seed.toWalletIndex?.let { walletIds[it] },
                paymentMethod = paymentMethodOf(seed.walletIndex),
                merchant = DemoTexts.localize(context, seed.merchant),
                location = DemoTexts.localize(context, seed.location), note = DemoTexts.localize(context, seed.note),
                isReimbursable = seed.isReimbursable, createdAt = at, updatedAt = at,
                isDemo = true, demoOrigin = DemoOrigin.SEED
            ))
        }
        return demoBillSeeds.size
    }

    private suspend fun seedBudgets(): Int {
        budgetDao.insertBudget(Budget.total(BudgetPeriod.MONTH, 300_000, DemoOrigin.SEED))
        budgetDao.insertBudget(Budget(
            period = BudgetPeriod.MONTH.name, scope = BudgetScope.CATEGORY.name,
            category = "餐饮", totalBudget = 80_000, reminderThreshold = 0.9,
            demoOrigin = DemoOrigin.SEED
        ))
        return 2
    }

    private fun paymentMethodOf(walletIndex: Int): PaymentMethod = when (demoWallets[walletIndex].type) {
        "E_WALLET" -> if (walletIndex == 0) PaymentMethod.WECHAT else PaymentMethod.ALIPAY
        "CASH" -> PaymentMethod.CASH
        else -> PaymentMethod.CARD
    }

    suspend fun clearAll(preferences: PreferencesManager, keepUserCreated: Boolean = true): ClearResult {
        val userBills = billDao.countUserBillsInDemoBooks()
        val userWallets = walletDao.countUserWallets()
        val seedRows = (billDao.countDemoBills() - userBills) +
            (walletDao.countDemoWallets() - userWallets) + accountBookDao.countDemoBooks() +
            budgetDao.countDemoBudgets() + billRecycleBinDao.countDemoBills()
        if (keepUserCreated) graduateUserRows() else {
            billDao.clearUserBillsFromDemo()
            walletDao.clearUserWalletsFromDemo()
        }
        deleteDemoRows()
        preferences.setWealthDemoSeeded(false)
        val userRows = userBills + userWallets
        return ClearResult(seedRows + if (keepUserCreated) 0 else userRows, if (keepUserCreated) userRows else 0)
    }

    private suspend fun deleteDemoRows() {
        billDao.clearDemoBills()
        billRecycleBinDao.clearDemoBills()
        walletDao.clearDemoWallets()
        budgetDao.clearDemoBudgets()
        accountBookDao.clearDemoBooks()
    }
}
