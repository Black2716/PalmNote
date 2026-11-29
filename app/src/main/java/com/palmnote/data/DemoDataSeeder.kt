package com.palmnote.data

import com.palmnote.data.datastore.PreferencesManager
import dagger.Lazy
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/** 单一入口管理生活页与记账页示例数据。 */
@Singleton
class DemoDataSeeder @Inject constructor(
    private val life: Lazy<LifeDemoSeeder>,
    private val wealth: Lazy<WealthDemoSeeder>
) {
    private val seedMutex = Mutex()
    data class ClearResult(val removed: Int, val kept: Int)

    suspend fun countUserCreatedInDemo(preferences: PreferencesManager): Int =
        life.get().countDemoCreated(preferences) + wealth.get().countUserRows()

    suspend fun ensureSeeded(preferences: PreferencesManager) = seedMutex.withLock {
        life.get().ensureSeeded(preferences)
        wealth.get().ensureSeeded(preferences)
    }

    fun onLanguageChanged(preferences: PreferencesManager) { }

    suspend fun clearAll(preferences: PreferencesManager, keepUserCreated: Boolean = true): ClearResult =
        seedMutex.withLock {
            val lifeResult = life.get().clearAll(preferences, keepUserCreated)
            val wealthResult = wealth.get().clearAll(preferences, keepUserCreated)
            ClearResult(lifeResult.removed + wealthResult.removed, lifeResult.kept + wealthResult.kept)
        }
}
