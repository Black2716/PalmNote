package com.palmnote.ui.fitness

import com.palmnote.data.db.entity.FitnessTemplate
import com.palmnote.domain.model.FitnessPlanItem
import com.palmnote.domain.model.FitnessSessionSummary
import org.junit.Assert.assertEquals
import org.junit.Test

class TrainHomeActionTest {
    @Test
    fun loadingDoesNotShowAStartAction() {
        assertEquals(TrainHomeAction.LOADING, trainHomeAction(FitnessUiState()))
    }

    @Test
    fun activeWorkoutTakesPriorityOverPlanAndHistory() {
        val state = FitnessUiState(
            ready = true,
            activeSession = session(active = true),
            daySessions = listOf(session(active = true), session(active = false)),
            plannedPreview = templateView()
        )
        assertEquals(TrainHomeAction.RESUME, trainHomeAction(state))
    }

    @Test
    fun scheduledPlanIsThePrimaryActionWhenNoWorkoutHasStarted() {
        val state = FitnessUiState(ready = true, plannedPreview = templateView())
        assertEquals(TrainHomeAction.PLAN, trainHomeAction(state))
    }

    @Test
    fun completedWorkoutOffersAnotherSession() {
        val state = FitnessUiState(ready = true, daySessions = listOf(session(active = false)))
        assertEquals(TrainHomeAction.EXTRA, trainHomeAction(state))
    }

    @Test
    fun emptyTemplatesAreNotOfferedAsSelectablePlans() {
        val state = FitnessUiState(
            ready = true,
            templates = listOf(templateView(items = emptyList()))
        )
        assertEquals(TrainHomeAction.EMPTY, trainHomeAction(state))
    }

    @Test
    fun availablePlansAreOfferedBeforeEmptyWorkout() {
        val state = FitnessUiState(ready = true, templates = listOf(templateView()))
        assertEquals(TrainHomeAction.CHOOSE, trainHomeAction(state))
    }

    private fun templateView(items: List<FitnessPlanItem> = listOf(planItem())) = FitnessTemplateView(
        template = FitnessTemplate(name = "计划", itemsJson = "[]"),
        itemCount = items.size,
        summary = "训练动作",
        estMinutes = 30,
        items = items
    )

    private fun planItem() = FitnessPlanItem(
        exerciseId = "bench_press",
        exerciseName = "卧推",
        partKey = "chest",
        sets = 3,
        reps = 10
    )

    private fun session(active: Boolean) = FitnessSessionSummary(
        id = 1L,
        dateEpochDay = 0L,
        title = "训练",
        startedAt = 0L,
        finishedAt = if (active) null else 1L,
        durationSec = 60,
        doneSets = 1,
        totalSets = 4,
        volumeKg = 100f,
        exerciseCount = 1
    )
}
