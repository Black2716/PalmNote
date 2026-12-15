package com.palmnote.ui.fitness

import org.junit.Assert.assertEquals
import org.junit.Test

class FitnessSessionStateRulesTest {
    @Test
    fun followActiveRequestHidesStateFromPreviousExplicitSessionUntilReloaded() {
        assertEquals(false, sessionStateMatchesRequest(-1L, 7L, 7L))
        assertEquals(true, sessionStateMatchesRequest(-1L, -1L, 7L))
        assertEquals(false, sessionStateMatchesRequest(8L, 7L, 7L))
        assertEquals(true, sessionStateMatchesRequest(8L, 8L, 8L))
    }

    @Test
    fun onlyActiveSessionsAreEditable() {
        assertEquals(true, canEditSession(requestedId = 7L, displayedId = 7L, isActive = true))
        assertEquals(false, canEditSession(requestedId = 7L, displayedId = 8L, isActive = true))
        assertEquals(false, canEditSession(requestedId = 7L, displayedId = null, isActive = true))
        assertEquals(false, canEditSession(requestedId = 7L, displayedId = 7L, isActive = false))
    }

    @Test
    fun editDialogIsHiddenAfterRequestSwitchEvenBeforeOldSessionStateClears() {
        assertEquals(false, sessionDialogBelongsToRequest(7L, requestSessionId = 8L, loadedSessionId = 7L))
    }

    @Test
    fun finishDialogCannotTargetTheNewlyLoadedSession() {
        assertEquals(false, sessionDialogBelongsToRequest(7L, requestSessionId = 8L, loadedSessionId = 8L))
        assertEquals(true, sessionDialogBelongsToRequest(8L, requestSessionId = 8L, loadedSessionId = 8L))
    }

    @Test
    fun activeSessionDialogSupportsFollowActiveRequest() {
        assertEquals(true, sessionDialogBelongsToRequest(8L, requestSessionId = -1L, loadedSessionId = 8L))
    }

    @Test
    fun staleSetFromPreviousSessionIsRejected() {
        assertEquals(
            false,
            belongsToRequestedSession(
                requestId = 8L,
                objectSessionId = 7L,
                currentSessionId = 8L,
                displayedRequestId = 8L,
                isActive = true
            )
        )
    }

    @Test
    fun activeSessionKeepsItsRestTimer() {
        val rest = RestUiState(active = true, remainingSec = 45, exerciseName = "Squat")
        assertEquals(rest, restForSession(sessionId = 7L, restSessionId = 7L, isActive = true, rest = rest))
    }

    @Test
    fun differentActiveSessionDoesNotInheritPreviousRestTimer() {
        val rest = RestUiState(active = true, remainingSec = 45, exerciseName = "Squat")
        assertEquals(
            RestUiState(),
            restForSession(sessionId = 8L, restSessionId = 7L, isActive = true, rest = rest)
        )
    }

    @Test
    fun finishedSessionDoesNotInheritActiveSessionRestTimer() {
        val rest = RestUiState(active = true, remainingSec = 45, exerciseName = "Squat")
        assertEquals(RestUiState(), restForSession(sessionId = 7L, restSessionId = 7L, isActive = false, rest = rest))
    }
}
