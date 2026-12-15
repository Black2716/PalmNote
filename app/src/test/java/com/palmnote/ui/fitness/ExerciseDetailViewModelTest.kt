package com.palmnote.ui.fitness

import com.palmnote.domain.model.FitnessSessionSummary
import com.palmnote.domain.repository.FitnessMediaRepository
import com.palmnote.domain.repository.FitnessRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ExerciseDetailViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() { Dispatchers.setMain(dispatcher) }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun actionAlreadyInActiveSessionIsResumeEvenWhenNoSetsAreComplete() = runTest {
        val repository = mockk<FitnessRepository>(relaxed = true)
        every { repository.observeActiveSession() } returns flowOf(activeSession(exerciseCount = 0))
        coEvery { repository.hasExercise(7L, EXERCISE_ID) } returns true
        val viewModel = ExerciseDetailViewModel(mockk<FitnessMediaRepository>(relaxed = true), repository)
        viewModel.bind(EXERCISE_ID)

        assertEquals(ActionMode.RESUME, viewModel.actionMode.first { it != ActionMode.START })
        coVerify(exactly = 1) { repository.hasExercise(7L, EXERCISE_ID) }
    }

    @Test
    fun actionAlreadyInActiveSessionIsResumeWhenSetsAreComplete() = runTest {
        val repository = mockk<FitnessRepository>(relaxed = true)
        every { repository.observeActiveSession() } returns flowOf(activeSession(exerciseCount = 1))
        coEvery { repository.hasExercise(7L, EXERCISE_ID) } returns true
        val viewModel = ExerciseDetailViewModel(mockk<FitnessMediaRepository>(relaxed = true), repository)
        viewModel.bind(EXERCISE_ID)

        assertEquals(ActionMode.RESUME, viewModel.actionMode.first { it != ActionMode.START })
        coVerify(exactly = 1) { repository.hasExercise(7L, EXERCISE_ID) }
    }

    private fun activeSession(exerciseCount: Int) = FitnessSessionSummary(
        id = 7L,
        dateEpochDay = 0L,
        title = "Workout",
        startedAt = 0L,
        finishedAt = null,
        durationSec = 0,
        doneSets = 0,
        totalSets = 3,
        volumeKg = 0f,
        exerciseCount = exerciseCount
    )

    @Test
    fun failedQuickStartShowsFailureAndAllowsRetry() = runTest {
        val repository = mockk<FitnessRepository>(relaxed = true)
        every { repository.observeActiveSession() } returns flowOf(null)
        coEvery { repository.startSession(any(), any(), any(), null, any()) } throws IllegalStateException("disk full")
        val viewModel = ExerciseDetailViewModel(mockk<FitnessMediaRepository>(relaxed = true), repository)
        var started = 0

        viewModel.startQuick(EXERCISE_ID) { started++ }

        assertFalse(viewModel.isProcessingAction.value)
        assertTrue(viewModel.actionFailed.value)
        assertEquals(0, started)

        coEvery { repository.startSession(any(), any(), any(), null, any()) } returns 42L
        viewModel.startQuick(EXERCISE_ID) { started++ }

        assertEquals(1, started)
        assertFalse("successful navigation must not leave the back-stack detail permanently busy", viewModel.isProcessingAction.value)
        assertFalse(viewModel.actionFailed.value)
    }

    @Test
    fun repeatedQuickStartWhileRepositoryIsPendingCreatesOnlyOneSession() = runTest {
        val repository = mockk<FitnessRepository>(relaxed = true)
        every { repository.observeActiveSession() } returns flowOf(null)
        val barrier = CompletableDeferred<Unit>()
        coEvery { repository.startSession(any(), any(), any(), null, any()) } coAnswers {
            barrier.await()
            42L
        }
        val viewModel = ExerciseDetailViewModel(mockk<FitnessMediaRepository>(relaxed = true), repository)
        var started = 0

        viewModel.startQuick(EXERCISE_ID) { started++ }
        viewModel.startQuick(EXERCISE_ID) { started++ }

        coVerify(exactly = 1) { repository.startSession(any(), any(), any(), null, any()) }
        assertTrue(viewModel.isProcessingAction.value)
        barrier.complete(Unit)
        assertEquals(1, started)
        assertFalse("busy state is released after the navigation callback", viewModel.isProcessingAction.value)
    }

    @Test
    fun failedAppendShowsFailureAndCanBeRetried() = runTest {
        val repository = mockk<FitnessRepository>(relaxed = true)
        every { repository.observeActiveSession() } returns flowOf(null)
        coEvery { repository.appendExercise(any(), any()) } throws IllegalStateException("disk full")
        val viewModel = ExerciseDetailViewModel(mockk<FitnessMediaRepository>(relaxed = true), repository)

        viewModel.addToActive(7L, EXERCISE_ID)

        assertFalse(viewModel.isProcessingAction.value)
        assertTrue(viewModel.actionFailed.value)

        coEvery { repository.appendExercise(any(), any()) } returns Unit
        viewModel.addToActive(7L, EXERCISE_ID)

        coVerify(exactly = 2) { repository.appendExercise(7L, any()) }
        assertTrue("busy remains until active-session state catches up", viewModel.isProcessingAction.value)
        assertFalse(viewModel.actionFailed.value)

        viewModel.onActionModeUpdated(ActionMode.RESUME)
        assertFalse(viewModel.isProcessingAction.value)
    }

    @Test
    fun repeatedAppendWhilePendingCallsRepositoryOnlyOnce() = runTest {
        val repository = mockk<FitnessRepository>(relaxed = true)
        every { repository.observeActiveSession() } returns flowOf(null)
        val barrier = CompletableDeferred<Unit>()
        coEvery { repository.appendExercise(any(), any()) } coAnswers { barrier.await() }
        val viewModel = ExerciseDetailViewModel(mockk<FitnessMediaRepository>(relaxed = true), repository)

        viewModel.addToActive(7L, EXERCISE_ID)
        viewModel.addToActive(7L, EXERCISE_ID)

        coVerify(exactly = 1) { repository.appendExercise(7L, any()) }
        assertTrue(viewModel.isProcessingAction.value)
        barrier.complete(Unit)
        assertTrue("success remains guarded while actionMode is stale", viewModel.isProcessingAction.value)
        viewModel.onActionModeUpdated(ActionMode.APPEND)
        assertTrue(viewModel.isProcessingAction.value)
        viewModel.onActionModeUpdated(ActionMode.RESUME)
        assertFalse("CTA unlocks after the active-session state reflects the append", viewModel.isProcessingAction.value)
    }

    private companion object {
        const val EXERCISE_ID = "0025"
    }
}
