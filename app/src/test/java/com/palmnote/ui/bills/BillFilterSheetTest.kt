package com.palmnote.ui.bills

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.palmnote.ui.theme.PalmNoteTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "zh")
class BillFilterSheetTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `空账户列表仍可选择全部账户`() {
        var appliedFilter: BillFilter? = null
        compose.setContent {
            PalmNoteTheme {
                BillFilterSheet(
                    onDismiss = {},
                    onApply = { appliedFilter = it },
                    currentFilter = BillFilter(walletId = 42L),
                    wallets = emptyMap()
                )
            }
        }

        compose.onNodeWithTag("bill_filter_account_dropdown").performClick()
        compose.onNodeWithTag("bill_filter_all_accounts").assertIsDisplayed().performClick()
        compose.onNodeWithTag("bill_filter_account_dropdown").assertTextContains("全部账户")
        compose.onNodeWithText("应用筛选").performScrollTo().assertIsDisplayed().performClick()

        assertNotNull(appliedFilter)
        assertNull(appliedFilter?.walletId)
    }

    @Test
    fun `可选择具体账户并应用账户筛选`() {
        var appliedFilter: BillFilter? = null
        compose.setContent {
            PalmNoteTheme {
                BillFilterSheet(
                    onDismiss = {},
                    onApply = { appliedFilter = it },
                    wallets = mapOf(42L to "现金")
                )
            }
        }

        compose.onNodeWithTag("bill_filter_account_dropdown").performClick()
        compose.onNodeWithText("现金").assertIsDisplayed().performClick()
        compose.onNodeWithTag("bill_filter_account_dropdown").assertTextContains("现金")
        compose.onNodeWithText("账户筛选仅匹配收入和支出记录，转账不会参与筛选。")
            .assertIsDisplayed()
        compose.onNodeWithText("应用筛选").performScrollTo().assertIsDisplayed().performClick()

        assertNotNull(appliedFilter)
        assertEquals(42L, appliedFilter?.walletId)
    }
}
