package com.palmnote.ui.fitness

import com.palmnote.data.db.entity.FitnessTemplate
import com.palmnote.domain.model.FitnessPlanItem
import com.palmnote.domain.util.FitnessPlans
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FitnessTrainPlanAvailabilityTest {
    @Test
    fun emptyScheduledTemplateIsNotTreatedAsRunnablePlan() {
        val templates = listOf(template(weekday = 3, items = emptyList()))

        assertFalse(hasRunnablePlanForWeekday(templates, weekday = 3))
    }

    @Test
    fun scheduledTemplateWithActionsIsRunnable() {
        val templates = listOf(template(weekday = 3, items = listOf(planItem)))

        assertTrue(hasRunnablePlanForWeekday(templates, weekday = 3))
    }

    @Test
    fun emptyTemplateOnSameDayDoesNotHideRunnableTemplate() {
        val templates = listOf(
            template(weekday = 3, items = emptyList()),
            template(weekday = 3, items = listOf(planItem))
        )

        assertTrue(hasRunnablePlanForWeekday(templates, weekday = 3))
    }

    @Test
    fun tomorrowLabelIsOnlyUsedForNextDayFromToday() {
        val today = LocalDate.of(2026, 12, 9)

        assertEquals("明天", nextPlanDayLabel(1, today, today, "四"))
        assertEquals("四", nextPlanDayLabel(1, today.plusDays(4), today, "四"))
        assertEquals("四", nextPlanDayLabel(2, today, today, "四"))
    }

    private fun template(weekday: Int, items: List<FitnessPlanItem>) = FitnessTemplate(
        name = "计划",
        weekday = weekday,
        itemsJson = FitnessPlans.encodeItems(items)
    )

    private companion object {
        val planItem = FitnessPlanItem(
            exerciseId = "bench_press",
            exerciseName = "卧推",
            partKey = "chest",
            sets = 3,
            reps = 8
        )
    }
}
