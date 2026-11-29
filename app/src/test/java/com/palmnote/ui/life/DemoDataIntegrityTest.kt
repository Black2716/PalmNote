package com.palmnote.ui.life

import com.palmnote.data.datastore.PreferencesManager
import com.palmnote.data.demoBillSeeds
import com.palmnote.data.resolveDate
import com.palmnote.ui.bills.expenseCategoryItems
import com.palmnote.ui.bills.incomeCategoryItems
import org.junit.Assert.assertTrue
import org.junit.Test

/** 记账示例数据完整性审计。 */
class DemoDataIntegrityTest {
    @Test
    fun `wealth demo bill categories must use built-in keys`() {
        val expenseKeys = expenseCategoryItems.map { it.name }
        val incomeKeys = incomeCategoryItems.map { it.name }
        demoBillSeeds.forEach { seed ->
            if (seed.type == "TRANSFER") return@forEach
            val allowed = if (seed.type == "INCOME") incomeKeys else expenseKeys
            assertTrue("示例账单「${seed.merchant}」分类键「${seed.category}」不在内置分类内", seed.category in allowed)
        }
    }

    @Test
    fun `demo bill structural coverage and valid values`() {
        assertTrue("示例账单应至少一笔", demoBillSeeds.isNotEmpty())
        assertTrue("缺少转账示例", demoBillSeeds.any { it.type == "TRANSFER" && it.toWalletIndex != null })
        assertTrue("缺少可报销示例", demoBillSeeds.any { it.isReimbursable })
        assertTrue("缺少收入示例", demoBillSeeds.any { it.type == "INCOME" })
        demoBillSeeds.forEach { seed ->
            assertTrue("账单金额必须为正：${seed.merchant}", seed.amount > 0)
            assertTrue("账单日期锚点不能为负：${seed.merchant}", seed.daysAgo >= 0)
            assertTrue("钱包下标越界：${seed.merchant}", seed.walletIndex in 0 until 4)
        }
    }

    @Test
    fun `demo bills must stay inside current month for budget alert`() {
        val todays = listOf(java.time.LocalDate.now(), java.time.LocalDate.now().withDayOfMonth(1), java.time.LocalDate.now().withDayOfMonth(2))
        todays.forEach { today -> demoBillSeeds.forEach { seed ->
            val date = seed.resolveDate(today)
            assertTrue("账单划出了本月（today=$today）：${seed.merchant} → $date", date.year == today.year && date.month == today.month)
        } }
    }

    @Test
    fun `demo month expenses must trigger budget alert`() {
        val budgetFen = 300_000L
        val monthExpense = demoBillSeeds.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        assertTrue("本月示例支出未达到预算 80%", monthExpense >= budgetFen * 80 / 100)
    }

    @Test
    fun `demo prefs keys stay in sync with seeders`() {
        assertTrue(com.palmnote.data.LifeDemoSeeder.SEED_VERSION > 0)
        assertTrue(com.palmnote.data.WealthDemoSeeder.SEED_VERSION > 0)
        val p = PreferencesManager::class.java
        assertTrue(p.methods.any { it.name == "setLifeCategoryCompact" })
    }
}
