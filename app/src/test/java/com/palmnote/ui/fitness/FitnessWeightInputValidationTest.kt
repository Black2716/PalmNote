package com.palmnote.ui.fitness

import com.palmnote.data.datastore.PreferencesManager
import com.palmnote.data.db.entity.FitnessWeight
import com.palmnote.domain.repository.FitnessRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.runBlocking
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class FitnessWeightInputValidationTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() { Dispatchers.setMain(dispatcher) }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun failedSaveKeepsDialogOpenAndAllowsRetry() = runBlocking {
        val repository = mockk<FitnessRepository>(relaxed = true)
        val preferences = mockk<PreferencesManager>(relaxed = true)
        every { repository.observeWeights() } returns flowOf(emptyList())
        every { repository.observeEstimationProfile() } returns flowOf(com.palmnote.domain.util.FitnessPlans.Profile())
        every { preferences.fitnessTargetWeight } returns flowOf(null)
        var attempts = 0
        coEvery { repository.upsertWeight(any(), any(), any()) } coAnswers {
            attempts++
            if (attempts == 1) error("storage failure")
        }
        val viewModel = FitnessWeightViewModel(repository, preferences)
        viewModel.state.onEach { }.launchIn(CoroutineScope(dispatcher))
        var completed = 0

        viewModel.recordAt(java.time.LocalDate.of(2026, 12, 9), 68f, "") { completed++ }
        assertTrue(viewModel.state.value.saveFailed)
        assertEquals(0, completed)

        viewModel.recordAt(java.time.LocalDate.of(2026, 12, 9), 68f, "") { completed++ }
        assertEquals(1, completed)
        assertFalse(viewModel.state.value.saveFailed)
        coVerify(exactly = 2) { repository.upsertWeight(any(), 68f, "") }
    }


    @Test
    fun failedDeleteKeepsExactRecordTargetAndCanRetry() = runBlocking {
        val repository = mockk<FitnessRepository>(relaxed = true)
        val preferences = mockk<PreferencesManager>(relaxed = true)
        val savedRecord = FitnessWeight(id = 41L, epochDay = 20_000L, weightKg = 68f)
        val weights = MutableStateFlow(listOf(savedRecord))
        every { repository.observeWeights() } returns weights
        every { repository.observeEstimationProfile() } returns flowOf(com.palmnote.domain.util.FitnessPlans.Profile())
        every { preferences.fitnessTargetWeight } returns flowOf(null)
        var attempts = 0
        coEvery { repository.deleteWeight(41L) } coAnswers {
            attempts++
            if (attempts == 1) error("storage failure")
            weights.value = emptyList()
        }
        val viewModel = FitnessWeightViewModel(repository, preferences)
        viewModel.state.onEach { }.launchIn(CoroutineScope(dispatcher))

        viewModel.delete(41L)
        assertEquals(41L, viewModel.state.value.deleteFailedId)
        assertEquals(listOf(41L), viewModel.state.value.rows.map { it.record.id })

        viewModel.delete(41L)
        assertEquals(null, viewModel.state.value.deleteFailedId)
        assertTrue(viewModel.state.value.rows.isEmpty())
        coVerify(exactly = 2) { repository.deleteWeight(41L) }
        coVerify(exactly = 0) { repository.deleteWeight(42L) }
    }

    @Test
    fun duplicateDeleteWhilePendingIsIgnored() = runBlocking {
        val repository = mockk<FitnessRepository>(relaxed = true)
        val preferences = mockk<PreferencesManager>(relaxed = true)
        every { repository.observeWeights() } returns flowOf(emptyList())
        every { repository.observeEstimationProfile() } returns flowOf(com.palmnote.domain.util.FitnessPlans.Profile())
        every { preferences.fitnessTargetWeight } returns flowOf(null)
        val gate = CompletableDeferred<Unit>()
        coEvery { repository.deleteWeight(41L) } coAnswers { gate.await() }
        val viewModel = FitnessWeightViewModel(repository, preferences)
        viewModel.state.onEach { }.launchIn(CoroutineScope(dispatcher))

        viewModel.delete(41L)
        viewModel.delete(42L)
        coVerify(exactly = 1) { repository.deleteWeight(41L) }
        coVerify(exactly = 0) { repository.deleteWeight(42L) }

        gate.complete(Unit)
        assertEquals(null, viewModel.state.value.deleteFailedId)
        coVerify(exactly = 1) { repository.deleteWeight(41L) }
    }


    @Test
    fun weightInputsParseLocaleDecimalSeparatorsWithoutChangingTheValue() {
        assertEquals(68.5f, parseWeightInput("68,5", Locale.GERMANY))
        assertEquals(68.5f, parseWeightInput("68.5", Locale.GERMANY))
        assertEquals(68.5f, parseWeightInput("68.5", Locale.US))
        assertEquals(68.5f, parseWeightInput("68,5", Locale.US))
        assertEquals(68.5f, parseWeightInput("٦٨٫٥", Locale.forLanguageTag("ar")))
        assertEquals(null, parseWeightInput("1,234.5", Locale.US))
        assertEquals(null, parseWeightInput("1,234", Locale.US))
        assertEquals(null, parseWeightInput("1.234", Locale.GERMANY))
        assertEquals(null, parseWeightInput("68,5.0", Locale.GERMANY))
        assertEquals(null, parseWeightInput("1,234,5", Locale.GERMANY))

        // 两个输入场景使用同一个解析器：记录体重仍按 kg 范围校验，目标体重仍允许更大值。
        assertTrue(isValidRecordedWeightInput("68,5"))
        assertTrue(isValidTargetWeightInput("68,5"))
        assertEquals(68.5f, parseWeightInput("68,5")) // 持久化 canonical unit 是 kg；不在解析时换算。
    }

    @Test
    fun targetSaveFailureKeepsStateAndRetryClosesOnlyAfterSuccess() = runBlocking {
        val repository = mockk<FitnessRepository>(relaxed = true)
        val preferences = mockk<PreferencesManager>(relaxed = true)
        every { repository.observeWeights() } returns flowOf(emptyList())
        every { repository.observeEstimationProfile() } returns flowOf(com.palmnote.domain.util.FitnessPlans.Profile())
        every { preferences.fitnessTargetWeight } returns flowOf(null)
        var attempts = 0
        coEvery { preferences.setFitnessTargetWeight(any()) } coAnswers {
            attempts++
            if (attempts == 1) error("storage failure")
        }
        val viewModel = FitnessWeightViewModel(repository, preferences)
        viewModel.state.onEach { }.launchIn(CoroutineScope(dispatcher))
        var completed = 0

        viewModel.setTargetWeight(68.5f) { completed++ }
        assertFalse(viewModel.state.value.targetSaving)
        assertTrue(viewModel.state.value.targetSaveFailed)
        assertEquals(0, completed)

        viewModel.setTargetWeight(68.5f) { completed++ }
        assertFalse(viewModel.state.value.targetSaving)
        assertFalse(viewModel.state.value.targetSaveFailed)
        assertEquals(1, completed)
        coVerify(exactly = 2) { preferences.setFitnessTargetWeight(68.5f) }
    }

    @Test
    fun duplicateTargetSaveIsIgnoredAndExplicitClearIsPersistedAsNull() = runBlocking {
        val repository = mockk<FitnessRepository>(relaxed = true)
        val preferences = mockk<PreferencesManager>(relaxed = true)
        every { repository.observeWeights() } returns flowOf(emptyList())
        every { repository.observeEstimationProfile() } returns flowOf(com.palmnote.domain.util.FitnessPlans.Profile())
        every { preferences.fitnessTargetWeight } returns flowOf(72f)
        val gate = CompletableDeferred<Unit>()
        coEvery { preferences.setFitnessTargetWeight(any()) } coAnswers { gate.await() }
        val viewModel = FitnessWeightViewModel(repository, preferences)
        viewModel.state.onEach { }.launchIn(CoroutineScope(dispatcher))
        var completed = 0

        viewModel.setTargetWeight(68.5f) { completed++ }
        viewModel.setTargetWeight(69f) { completed++ }
        assertTrue(viewModel.state.value.targetSaving)
        coVerify(exactly = 1) { preferences.setFitnessTargetWeight(68.5f) }
        coVerify(exactly = 0) { preferences.setFitnessTargetWeight(69f) }

        gate.complete(Unit)
        assertFalse(viewModel.state.value.targetSaving)
        assertEquals(1, completed)

        // Null is a deliberate clear, not a parse failure; storage remains in kg for numeric targets.
        coEvery { preferences.setFitnessTargetWeight(null) } returns Unit
        viewModel.setTargetWeight(null) { completed++ }
        assertEquals(2, completed)
        coVerify(exactly = 1) { preferences.setFitnessTargetWeight(null) }
    }

    @Test
    fun `record weight must stay in the persisted range`() {
        assertTrue(isValidRecordedWeightInput("68"))
        assertTrue(isValidRecordedWeightInput("68.5"))
        assertTrue(isValidRecordedWeightInput("68,5"))
        assertTrue(isValidRecordedWeightInput("20"))
        assertTrue(isValidRecordedWeightInput("300"))
        assertTrue(isValidRecordedWeightKg(20f))
        assertTrue(isValidRecordedWeightKg(300f))
        assertFalse(isValidRecordedWeightKg(19.9f))
        assertFalse(isValidRecordedWeightKg(300.1f))
        assertFalse(isValidRecordedWeightKg(Float.NaN))
        assertFalse(isValidRecordedWeightKg(Float.POSITIVE_INFINITY))

        assertFalse(isValidRecordedWeightInput(""))
        assertFalse(isValidRecordedWeightInput("."))
        assertFalse(isValidRecordedWeightInput("68..5"))
        assertFalse(isValidRecordedWeightInput("68,5.0"))
        assertFalse(isValidRecordedWeightInput("0"))
        assertFalse(isValidRecordedWeightInput("19.9"))
        assertFalse(isValidRecordedWeightInput("300.1"))
        assertFalse(isValidRecordedWeightInput("-1"))
        assertFalse(isValidRecordedWeightInput("999999999999999999999999999999999999999999"))
    }

    @Test
    fun `target input accepts only explicit clear or a finite positive weight`() {
        assertTrue(isValidTargetWeightInput(""))
        assertTrue(isValidTargetWeightInput("   "))
        assertTrue(isValidTargetWeightInput("68"))
        assertTrue(isValidTargetWeightInput("68.5"))
        assertTrue(isValidTargetWeightInput("68,5"))
        assertTrue(isValidTargetWeightInput("500"))

        assertFalse(isValidTargetWeightInput("."))
        assertFalse(isValidTargetWeightInput("68..5"))
        assertFalse(isValidTargetWeightInput("68,5.0"))
        assertFalse(isValidTargetWeightInput("0"))
        assertFalse(isValidTargetWeightInput("-1"))
        assertFalse(isValidTargetWeightInput("999999999999999999999999999999999999999999"))
    }
}
