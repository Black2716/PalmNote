package com.palmnote.ui.fitness

import androidx.lifecycle.viewModelScope
import com.palmnote.data.datastore.PreferencesManager
import com.palmnote.data.db.entity.FitnessSession
import com.palmnote.domain.model.FitnessSessionSummary
import com.palmnote.domain.repository.FitnessMediaRepository
import com.palmnote.domain.repository.FitnessRepository
import com.palmnote.domain.repository.FitnessSessionDetail
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class FitnessSessionViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun queuedAppendIsDroppedWhenRequestedSessionChanges() = runTest(dispatcher) {
        val repository = mockk<FitnessRepository>(relaxed = true)
        val session = FitnessSession(id = 7L, dateEpochDay = 1L, startedAt = 1_000L)
        val summary = FitnessSessionSummary(
            id = session.id,
            dateEpochDay = session.dateEpochDay,
            title = session.title,
            startedAt = session.startedAt,
            finishedAt = null,
            durationSec = 0,
            doneSets = 0,
            totalSets = 0,
            volumeKg = 0f,
            exerciseCount = 0
        )
        every { repository.observeActiveSession() } returns flowOf(summary)
        every { repository.observeDetail(7L) } returns flowOf(
            FitnessSessionDetail(session = session, sets = emptyList(), summary = summary)
        )
        every { repository.observeLastPerformances(any()) } returns flowOf(emptyMap())
        val preferences = mockk<PreferencesManager>(relaxed = true)
        every { preferences.fitnessFavoriteIds } returns flowOf(emptySet())
        val viewModel = FitnessSessionViewModel(
            repository = repository,
            media = mockk<FitnessMediaRepository>(relaxed = true),
            preferences = preferences
        )
        try {
            backgroundScope.launch { viewModel.state.collect { } }
            runCurrent()
            assertEquals(7L, viewModel.state.value.session?.id)

            viewModel.addExerciseById(EXERCISE_ID)
            viewModel.setSession(8L)
            runCurrent()

            coVerify(exactly = 0) { repository.appendExercise(any(), any()) }
        } finally {
            // The ViewModel's independent ticker shares this test scheduler; stop it before runTest drains it.
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun failedDetailFlowShowsRecoverableErrorAndRetryResubscribes() = runTest(dispatcher) {
        val repository = mockk<FitnessRepository>(relaxed = true)
        val session = FitnessSession(id = 7L, dateEpochDay = 1L, startedAt = 1_000L)
        val summary = FitnessSessionSummary(
            id = session.id,
            dateEpochDay = session.dateEpochDay,
            title = session.title,
            startedAt = session.startedAt,
            finishedAt = null,
            durationSec = 0,
            doneSets = 0,
            totalSets = 0,
            volumeKg = 0f,
            exerciseCount = 0
        )
        val detail = FitnessSessionDetail(session = session, sets = emptyList(), summary = summary)
        var detailSubscriptions = 0
        every { repository.observeActiveSession() } returns flowOf(summary)
        every { repository.observeDetail(7L) } answers {
            detailSubscriptions++
            if (detailSubscriptions == 1) {
                flow<FitnessSessionDetail?> {
                    throw IllegalStateException("database unavailable")
                }
            } else {
                flowOf(detail)
            }
        }
        every { repository.observeLastPerformances(7L) } returns flowOf(emptyMap())
        val preferences = mockk<PreferencesManager>(relaxed = true)
        every { preferences.fitnessFavoriteIds } returns flowOf(emptySet())
        val viewModel = FitnessSessionViewModel(
            repository = repository,
            media = mockk<FitnessMediaRepository>(relaxed = true),
            preferences = preferences
        )
        try {
            backgroundScope.launch { viewModel.state.collect { } }
            viewModel.setSession(7L)
            runCurrent()

            assertTrue(viewModel.state.value.loadError)
            assertFalse(viewModel.state.value.ready)
            assertFalse(shouldShowSessionEmptyState(viewModel.state.value.ready, hasBlocks = false))
            assertEquals(1, detailSubscriptions)

            viewModel.retryLoad()
            runCurrent()

            assertFalse(viewModel.state.value.loadError)
            assertTrue(viewModel.state.value.ready)
            assertEquals(7L, viewModel.state.value.session?.id)
            assertEquals(2, detailSubscriptions)
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun activeSessionFlowFailureCanBeRetriedAndEmptyDetailRemainsLoadedEmpty() = runTest(dispatcher) {
        val repository = mockk<FitnessRepository>(relaxed = true)
        val summary = FitnessSessionSummary(
            id = 7L,
            dateEpochDay = 1L,
            title = "Workout",
            startedAt = 1_000L,
            finishedAt = null,
            durationSec = 0,
            doneSets = 0,
            totalSets = 0,
            volumeKg = 0f,
            exerciseCount = 0
        )
        var activeSubscriptions = 0
        every { repository.observeActiveSession() } answers {
            activeSubscriptions++
            if (activeSubscriptions == 1) {
                flow<FitnessSessionSummary?> { throw IllegalStateException("active session unavailable") }
            } else {
                flowOf(summary)
            }
        }
        every { repository.observeDetail(7L) } returns flowOf(null)
        every { repository.observeLastPerformances(7L) } returns flowOf(emptyMap())
        val preferences = mockk<PreferencesManager>(relaxed = true)
        every { preferences.fitnessFavoriteIds } returns flowOf(emptySet())
        val viewModel = FitnessSessionViewModel(
            repository = repository,
            media = mockk<FitnessMediaRepository>(relaxed = true),
            preferences = preferences
        )
        try {
            backgroundScope.launch { viewModel.state.collect { } }
            runCurrent()

            assertTrue(viewModel.state.value.loadError)
            assertFalse(viewModel.state.value.ready)
            assertEquals(1, activeSubscriptions)

            viewModel.retryLoad()
            runCurrent()

            assertFalse(viewModel.state.value.loadError)
            assertTrue(viewModel.state.value.ready)
            assertEquals(null, viewModel.state.value.session)
            assertTrue(shouldShowSessionEmptyState(viewModel.state.value.ready, hasBlocks = false))
            assertEquals(2, activeSubscriptions)
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    private companion object {
        const val EXERCISE_ID = "0025"
    }
}
