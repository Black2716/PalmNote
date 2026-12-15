package com.palmnote.ui.fitness

import com.palmnote.data.db.entity.FitnessSession
import com.palmnote.data.db.entity.FitnessSet
import com.palmnote.domain.model.FitnessSessionSummary
import com.palmnote.domain.repository.FitnessExerciseDelta
import com.palmnote.domain.repository.FitnessRepository
import com.palmnote.domain.repository.FitnessSessionDetail
import com.palmnote.domain.repository.FitnessSessionReport
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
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
class SessionReportViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() { Dispatchers.setMain(dispatcher) }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun reportLoadingThenShowsCompletedTimedDurationInsteadOfZeroReps() = runTest(dispatcher) {
        val repository = mockk<FitnessRepository>(relaxed = true)
        every { repository.observeSessionReport(7L) } returns flowOf(timedReport())
        every { repository.observeDetail(7L) } returns flowOf(timedDetail())
        val viewModel = SessionReportViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }

        assertTrue(viewModel.state.value.isLoading)
        viewModel.bind(7L)
        runCurrent()

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertFalse(state.hasNoReportData)
        assertEquals(75, state.rows.single().totalDurationSec)
        assertEquals(0, state.rows.single().delta.totalReps)
    }

    @Test
    fun reportFlowFailureShowsErrorAndRetryReloadsReport() = runTest(dispatcher) {
        val repository = mockk<FitnessRepository>(relaxed = true)
        var reportCalls = 0
        every { repository.observeSessionReport(7L) } answers {
            reportCalls += 1
            if (reportCalls == 1) {
                flow { throw IllegalStateException("report unavailable") }
            } else {
                flowOf(timedReport())
            }
        }
        every { repository.observeDetail(7L) } returns flowOf(timedDetail())
        val viewModel = SessionReportViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }

        viewModel.bind(7L)
        runCurrent()

        assertFalse(viewModel.state.value.isLoading)
        assertTrue(viewModel.state.value.hasError)
        assertEquals(null, viewModel.state.value.report)

        viewModel.retry()
        runCurrent()

        assertFalse(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.hasError)
        assertEquals("Core", viewModel.state.value.report?.summary?.title)
        assertEquals(2, reportCalls)
    }

    @Test
    fun detailFlowFailureKeepsReportAndMarksTimedDurationUnavailable() = runTest(dispatcher) {
        val repository = mockk<FitnessRepository>(relaxed = true)
        every { repository.observeSessionReport(7L) } returns flowOf(timedReport())
        every { repository.observeDetail(7L) } returns flow {
            throw IllegalStateException("session lines unavailable")
        }
        val viewModel = SessionReportViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }

        viewModel.bind(7L)
        runCurrent()

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertFalse(state.hasError)
        assertEquals("Core", state.report?.summary?.title)
        assertEquals(0, state.rows.single().totalDurationSec)
        assertEquals(0, state.rows.single().delta.totalReps)
    }

    @Test
    fun nullReportTransitionsFromLoadingToExplicitNoDataState() = runTest(dispatcher) {
        val repository = mockk<FitnessRepository>(relaxed = true)
        val pendingReport = MutableSharedFlow<FitnessSessionReport?>()
        every { repository.observeSessionReport(7L) } returns pendingReport
        every { repository.observeDetail(7L) } returns flowOf(null)
        val viewModel = SessionReportViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }

        viewModel.bind(7L)
        runCurrent()
        assertTrue(viewModel.state.value.isLoading)

        pendingReport.emit(null)
        runCurrent()

        assertFalse(viewModel.state.value.isLoading)
        assertTrue(viewModel.state.value.hasNoReportData)
        assertEquals(null, viewModel.state.value.report)
    }

    private fun timedReport() = FitnessSessionReport(
        summary = FitnessSessionSummary(
            id = 7L,
            dateEpochDay = 0L,
            title = "Core",
            startedAt = 0L,
            finishedAt = 1L,
            durationSec = 180,
            doneSets = 2,
            totalSets = 3,
            volumeKg = 0f,
            exerciseCount = 1
        ),
        exercises = listOf(
            FitnessExerciseDelta(
                exerciseId = "plank",
                name = "Plank",
                partKey = "core",
                doneSets = 2,
                totalReps = 0,
                volumeKg = 0f,
                bestWeightKg = 0f
            )
        )
    )

    private fun timedDetail() = FitnessSessionDetail(
        session = FitnessSession(id = 7L, dateEpochDay = 0L, startedAt = 0L),
        sets = listOf(
            set(id = 1L, durationSec = 45, done = true),
            set(id = 2L, durationSec = 30, done = true),
            set(id = 3L, durationSec = 60, done = false)
        ),
        summary = timedReport().summary
    )

    private fun set(id: Long, durationSec: Int, done: Boolean) = FitnessSet(
        id = id,
        sessionId = 7L,
        exerciseId = "plank",
        exerciseName = "Plank",
        part = "core",
        orderIndex = 0,
        setIndex = id.toInt(),
        durationSec = durationSec,
        done = done
    )
}
