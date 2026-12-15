package com.palmnote.data.repository

import android.app.Application
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.palmnote.data.db.AppDatabase
import com.palmnote.data.db.entity.FitnessSession
import com.palmnote.data.db.entity.FitnessSet
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Regression coverage for distinct completed exercise IDs in DAO report aggregates. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class)
class FitnessSessionDaoReportCountRoomTest {

    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `exercise count matches actions with at least one completed set`() = runBlocking {
        val dao = db.fitnessSessionDao()
        val sessionId = dao.insertSession(
            FitnessSession(dateEpochDay = 20_000, startedAt = 1_000L, finishedAt = 2_000L)
        )
        dao.insertSets(
            listOf(
                set(sessionId, exerciseId = "completed", setIndex = 1, done = true),
                set(sessionId, exerciseId = "completed", setIndex = 2, done = false),
                set(
                    sessionId,
                    exerciseId = "completed",
                    setIndex = 3,
                    done = true,
                    exerciseName = "Completed snapshot",
                    part = "back"
                ),
                set(sessionId, exerciseId = "not-completed", setIndex = 1, done = false)
            )
        )

        val aggregate = requireNotNull(dao.observeAggregateFor(sessionId).first())
        val oneShotAggregate = requireNotNull(dao.aggregate(sessionId))
        val completedReportGroups = dao.observeExerciseVolumes(sessionId).first()
            .filter { it.doneSets > 0 }
        val reportDetailExerciseCount = completedReportGroups.map { it.exerciseId }.distinct().size

        val allSessionAggregate = dao.observeAggregates().first().single { it.sessionId == sessionId }

        assertEquals(1, aggregate.exerciseCount)
        assertEquals(2, completedReportGroups.size)
        assertEquals(1, reportDetailExerciseCount)
        assertEquals(reportDetailExerciseCount, aggregate.exerciseCount)
        assertEquals(reportDetailExerciseCount, allSessionAggregate.exerciseCount)
        assertEquals(reportDetailExerciseCount, oneShotAggregate.exerciseCount)
    }


    @Test
    fun `one shot aggregate is null when session has no sets`() = runBlocking {
        val dao = db.fitnessSessionDao()
        val sessionId = dao.insertSession(
            FitnessSession(dateEpochDay = 20_000, startedAt = 1_000L, finishedAt = 2_000L)
        )

        assertNull(dao.aggregate(sessionId))
    }

    private fun set(
        sessionId: Long,
        exerciseId: String,
        setIndex: Int,
        done: Boolean,
        exerciseName: String = exerciseId,
        part: String = "chest"
    ) = FitnessSet(
        sessionId = sessionId,
        exerciseId = exerciseId,
        exerciseName = exerciseName,
        part = part,
        orderIndex = if (exerciseId == "completed") 0 else 1,
        setIndex = setIndex,
        weightKg = 20f,
        reps = 8,
        done = done
    )
}
