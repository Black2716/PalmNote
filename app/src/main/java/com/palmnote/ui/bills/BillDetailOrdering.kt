package com.palmnote.ui.bills

import com.palmnote.data.db.entity.Bill

internal fun sortBillDetails(bills: List<Bill>): List<Bill> =
    bills.sortedByDescending(Bill::date)
