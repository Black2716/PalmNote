package com.palmnote.ui.bills

import com.palmnote.data.db.entity.Bill
import com.palmnote.domain.model.BillType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BillFilterTest {

    @Test
    fun `selected account matches its expenses and income`() {
        val filter = BillFilter(walletId = ACCOUNT_ID)

        assertTrue(filter.matchesAccount(bill(BillType.EXPENSE, ACCOUNT_ID)))
        assertTrue(filter.matchesAccount(bill(BillType.INCOME, ACCOUNT_ID)))
    }

    @Test
    fun `selected account excludes other accounts and transfers`() {
        val filter = BillFilter(walletId = ACCOUNT_ID)

        assertFalse(filter.matchesAccount(bill(BillType.EXPENSE, OTHER_ACCOUNT_ID)))
        assertFalse(filter.matchesAccount(bill(BillType.TRANSFER, ACCOUNT_ID, OTHER_ACCOUNT_ID)))
        assertFalse(filter.matchesAccount(bill(BillType.TRANSFER, OTHER_ACCOUNT_ID, ACCOUNT_ID)))
    }

    @Test
    fun `no selected account leaves unassigned bills and transfers unchanged`() {
        val filter = BillFilter()

        assertTrue(filter.matchesAccount(bill(BillType.EXPENSE, null)))
        assertTrue(filter.matchesAccount(bill(BillType.TRANSFER, ACCOUNT_ID, OTHER_ACCOUNT_ID)))
    }

    private fun bill(type: BillType, walletId: Long?, toWalletId: Long? = null) = Bill(
        amount = 500,
        type = type,
        category = "Food",
        date = 1L,
        yearMonth = "2026-12",
        walletId = walletId,
        toWalletId = toWalletId
    )

    private companion object {
        const val ACCOUNT_ID = 1L
        const val OTHER_ACCOUNT_ID = 2L
    }
}
