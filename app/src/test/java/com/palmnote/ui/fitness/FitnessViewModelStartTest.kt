package com.palmnote.ui.fitness

import com.palmnote.data.db.dao.FitnessSessionExerciseLine
import com.palmnote.data.db.entity.FitnessTemplate
import com.palmnote.domain.model.FitnessPlanItem
import com.palmnote.domain.repository.FitnessRepository
import com.palmnote.domain.repository.FitnessStats
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class FitnessViewModelStartTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun templateAndEmptyEntrypointsShareOneGateAndNavigateOnlyOnce() = runTest {
        val repository = mockRepository()
        val pendingStart = CompletableDeferred<Unit>()
        coEvery { repository.startSession(any(), any(), any(), any(), any()) } coAnswers {
            pendingStart.await()
            42L
        }
        val viewModel = FitnessViewModel(repository)
        var emptyNavigations = 0
        var templateNavigations = 0

        viewModel.startEmpty { emptyNavigations++ }
        viewModel.startFromTemplate(template(), onStarted = { templateNavigations++ })

        coVerify(exactly = 1) { repository.startSession(any(), any(), any(), any(), any()) }
        assertEquals(0, emptyNavigations + templateNavigations)

        pendingStart.complete(Unit)

        assertEquals(1, emptyNavigations + templateNavigations)
    }

    @Test
    fun gateReleasesAfterFailureSoStartCanBeRetried() = runTest {
        val gate = FitnessSessionStartGate()
        var attempts = 0

        val first = runCatching {
            gate.runIfIdle {
                attempts++
                error("storage failure")
            }
        }
        val retried = gate.runIfIdle { attempts++ }

        assertTrue(first.isFailure)
        assertTrue(retried)
        assertEquals(2, attempts)
    }

    @Test
    fun gateReleasesAfterCancellation() = runTest {
        val gate = FitnessSessionStartGate()
        val entered = CompletableDeferred<Unit>()
        val first = backgroundScope.launch {
            gate.runIfIdle {
                entered.complete(Unit)
                kotlinx.coroutines.awaitCancellation()
            }
        }
        entered.await()
        first.cancelAndJoin()

        assertTrue(gate.runIfIdle { })
    }

    private fun mockRepository(): FitnessRepository = mockk(relaxed = true) {
        every { observeTrainedDays() } returns flowOf(emptySet())
        every { observeActiveSession() } returns flowOf(null)
        every { observeTemplates() } returns flowOf(emptyList())
        every { observeAllSessions() } returns flowOf(emptyList())
        every { observeStats() } returns flowOf(FitnessStats())
        every { observeSessionExerciseLines() } returns flowOf(emptyMap<Long, List<FitnessSessionExerciseLine>>())
        coEvery { ensureBuiltInTemplates() } returns Unit
    }

    private fun template() = FitnessTemplateView(
        template = FitnessTemplate(name = "计划", itemsJson = "[]"),
        itemCount = 1,
        summary = "卧推",
        estMinutes = 30,
        items = listOf(
            FitnessPlanItem(
                exerciseId = "bench_press",
                exerciseName = "卧推",
                partKey = "chest",
                sets = 3,
                reps = 8
            )
        )
    )
}
