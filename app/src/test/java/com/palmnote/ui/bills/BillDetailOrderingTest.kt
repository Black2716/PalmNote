package com.palmnote.ui.bills

import com.palmnote.data.db.entity.Bill
import com.palmnote.domain.model.BillType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class BillDetailOrderingTest {
    @Test
    fun `sorts by bill date rather than creation or update time`() {
        val earlierBill = bill(
            id = 1,
            date = 100,
            createdAt = 900,
            updatedAt = 900
        )
        val laterBill = bill(
            id = 2,
            date = 200,
            createdAt = 100,
            updatedAt = 100
        )

        val result = sortBillDetails(listOf(earlierBill, laterBill))

        assertEquals(listOf(laterBill, earlierBill), result)
    }

    @Test
    fun `preserves input order for bills with the same date`() {
        val first = bill(id = 3, date = 100, createdAt = 900, updatedAt = 900)
        val second = bill(id = 1, date = 100, createdAt = 100, updatedAt = 100)
        val third = bill(id = 2, date = 100, createdAt = 500, updatedAt = 500)

        val result = sortBillDetails(listOf(first, second, third))

        assertEquals(3, result.size)
        assertSame(first, result[0])
        assertSame(second, result[1])
        assertSame(third, result[2])
    }

    private fun bill(
        id: Long,
        date: Long,
        createdAt: Long,
        updatedAt: Long
    ) = Bill(
        id = id,
        amount = 100,
        type = BillType.EXPENSE,
        category = "测试",
        date = date,
        yearMonth = "1970-01",
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
