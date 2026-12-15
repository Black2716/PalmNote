package com.palmnote.ui.life

import android.app.Application
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class)
class LifeReadStateRegressionTest {

    @Test
    fun calendarReadFailureIsNotEmptyAndRetryRecollectsBoardFlow() = runTest {
        val retry = MutableStateFlow(0L)
        var attempts = 0
        val states = mutableListOf<LifeReadState<List<Int>>>()
        val source = flow<List<Int>> {
            attempts += 1
            if (attempts == 1) error("board unavailable")
            emit(emptyList())
        }

        val collector = launch(UnconfinedTestDispatcher(testScheduler)) { source.asLifeReadState(retry).collect { states += it } }
        advanceUntilIdle()

        assertFalse(states.last().isLoading)
        assertTrue(states.last().hasError)
        assertEquals(null, states.last().value)

        retry.value++
        advanceUntilIdle()

        assertFalse(states.last().isLoading)
        assertFalse(states.last().hasError)
        assertEquals(emptyList<Int>(), states.last().value)
        assertEquals(2, attempts)
        collector.cancel()
    }

    @Test
    fun dayReadFailureHasRetryAndEmptySuccessIsDistinctFromFailure() = runTest {
        val retry = MutableStateFlow(0L)
        var attempts = 0
        val states = mutableListOf<LifeReadState<List<String>>>()
        val source = flow<List<String>> {
            attempts += 1
            if (attempts == 1) error("day unavailable")
            emit(emptyList())
        }

        val collector = launch(UnconfinedTestDispatcher(testScheduler)) { source.asLifeReadState(retry).collect { states += it } }
        advanceUntilIdle()

        assertTrue(states.last().hasError)
        assertEquals(null, states.last().value)

        retry.value++
        advanceUntilIdle()

        assertFalse(states.last().hasError)
        assertEquals(emptyList<String>(), states.last().value)
        assertEquals(2, attempts)
        collector.cancel()
    }

    @Test
    fun templateReadFailureDoesNotBecomeEmptyGroupsAndRetryReloadsSources() = runTest {
        val retry = MutableStateFlow(0L)
        var attempts = 0
        val states = mutableListOf<LifeReadState<List<Long>>>()
        val source = flow<List<Long>> {
            attempts += 1
            if (attempts == 1) error("templates unavailable")
            emit(emptyList())
        }

        val collector = launch(UnconfinedTestDispatcher(testScheduler)) { source.asLifeReadState(retry).collect { states += it } }
        advanceUntilIdle()

        assertTrue(states.last().hasError)
        assertEquals(null, states.last().value)

        retry.value++
        advanceUntilIdle()

        assertFalse(states.last().hasError)
        assertEquals(emptyList<Long>(), states.last().value)
        assertEquals(2, attempts)
        collector.cancel()
    }
}
