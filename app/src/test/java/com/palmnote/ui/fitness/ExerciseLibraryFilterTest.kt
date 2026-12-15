package com.palmnote.ui.fitness

import com.palmnote.domain.model.FitnessPart
import com.palmnote.domain.util.FitnessExercises
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseLibraryFilterTest {
    @Test
    fun searchingIgnoresHiddenFavoriteAndPartFilters() {
        val results = FitnessExercises.search("卧推")
        val favoriteId = results.first().id
        val notFavorite = results.first { it.id != favoriteId }

        val filtered = filterExerciseLibraryResults(
            source = results,
            selectedPart = FitnessPart.CHEST,
            favoritesOnly = true,
            favorites = setOf(favoriteId),
            searching = true
        )

        assertEquals(results, filtered)
        assertTrue(notFavorite in filtered)
    }

    @Test
    fun browsingStillAppliesTheSelectedCategory() {
        val source = FitnessExercises.all
        val favorites = setOf(source.first().id)

        assertEquals(
            listOf(source.first()),
            filterExerciseLibraryResults(source, null, true, favorites, searching = false)
        )
        assertTrue(
            filterExerciseLibraryResults(source, FitnessPart.CHEST, false, emptySet(), searching = false)
                .all { it.part == FitnessPart.CHEST }
        )
    }
}
