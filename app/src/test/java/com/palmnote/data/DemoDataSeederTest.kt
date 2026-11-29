package com.palmnote.data

import com.palmnote.data.datastore.PreferencesManager
import dagger.Lazy
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class DemoDataSeederTest {
    private val life = mockk<LifeDemoSeeder>(relaxed = true)
    private val wealth = mockk<WealthDemoSeeder>(relaxed = true)
    private val lazyLife = mockk<Lazy<LifeDemoSeeder>> { every { get() } returns life }
    private val lazyWealth = mockk<Lazy<WealthDemoSeeder>> { every { get() } returns wealth }
    private val seeder = DemoDataSeeder(lazyLife, lazyWealth)
    private val preferences = mockk<PreferencesManager>(relaxed = true)

    @Test fun `ensure seeded delegates to both modules`() = runBlocking {
        seeder.ensureSeeded(preferences)
        coVerify(exactly = 1) { life.ensureSeeded(preferences) }
        coVerify(exactly = 1) { wealth.ensureSeeded(preferences) }
    }

    @Test fun `clear delegates and combines results`() = runBlocking {
        coEvery { life.clearAll(preferences, true) } returns LifeDemoSeeder.DemoClearResult(3, 2)
        coEvery { wealth.clearAll(preferences, true) } returns WealthDemoSeeder.ClearResult(5, 4)
        val result = seeder.clearAll(preferences)
        assertEquals(DemoDataSeeder.ClearResult(8, 6), result)
    }
}
