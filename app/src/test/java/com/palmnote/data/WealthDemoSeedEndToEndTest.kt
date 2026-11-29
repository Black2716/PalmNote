package com.palmnote.data

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.palmnote.data.db.AppDatabase
import com.palmnote.data.datastore.PreferencesManager
import com.palmnote.domain.model.DemoOrigin
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "en")
class WealthDemoSeedEndToEndTest {
    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var seeder: WealthDemoSeeder
    private val prefs = mockk<PreferencesManager>(relaxed = true)

    @Before fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        seeder = WealthDemoSeeder(context, db.billDao(), db.walletDao(), db.budgetDao(), db.accountBookDao(), db.billRecycleBinDao())
    }
    @After fun tearDown() { db.close() }

    @Test fun `seeding writes localized english rows end to end`() = runBlocking {
        val inserted = seeder.reseed(prefs)
        assertEquals(demoBillSeeds.size + 2, inserted)
        val thisMonth = "%04d-%02d".format(LocalDate.now().year, LocalDate.now().monthValue)
        val bills = db.billDao().getAllBills().first()
        assertEquals(demoBillSeeds.size, bills.size)
        assertTrue(bills.all { it.isDemo && it.demoOrigin == DemoOrigin.SEED })
        assertTrue("账单划出了本月", bills.all { it.yearMonth == thisMonth })
        assertTrue("英文环境下商户仍是中文", bills.none { it.merchant.contains('早') || it.merchant.contains('餐') })
        assertTrue("映射后的英文商户缺失", bills.any { it.merchant == "Breakfast stall" })
        val books = db.accountBookDao().getAllBooksIncludingHidden().first()
        assertTrue(books.any { it.isDemo && it.name == "Sample book" })
        val wallets = db.walletDao().getAllWallets().first()
        assertTrue(wallets.any { it.isDemo && it.name == "WeChat Balance" })
    }
}
