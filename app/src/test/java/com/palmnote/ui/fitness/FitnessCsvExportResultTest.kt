package com.palmnote.ui.fitness

import com.palmnote.domain.model.FitnessSessionSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FitnessCsvExportResultTest {
    @Test
    fun emptySessionsReturnEmptyWithoutRunningExport() {
        var exportCalled = false

        val result = runFitnessCsvExport(emptyList()) { exportCalled = true }

        assertEquals(FitnessCsvExportResult.EMPTY, result)
        assertFalse(exportCalled)
    }

    @Test
    fun successfulExportReturnsSuccess() {
        var exportCalled = false

        val result = runFitnessCsvExport(listOf(session())) { exportCalled = true }

        assertEquals(FitnessCsvExportResult.SUCCESS, result)
        assertTrue(exportCalled)
    }

    @Test
    fun exportExceptionReturnsFailureForRetryFeedback() {
        val result = runFitnessCsvExport(listOf(session())) {
            throw IllegalStateException("share unavailable")
        }

        assertEquals(FitnessCsvExportResult.FAILURE, result)
    }

    private fun session() = FitnessSessionSummary(
        id = 1L,
        dateEpochDay = 20_000L,
        title = "Workout",
        startedAt = 1L,
        finishedAt = 2L,
        durationSec = 600,
        doneSets = 4,
        totalSets = 5,
        volumeKg = 120f,
        exerciseCount = 2
    )
}
