package com.palmnote.ui.fitness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.palmnote.data.datastore.PreferencesManager
import com.palmnote.domain.repository.FitnessMediaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** 动作库页状态。 */
data class ExerciseLibraryUiState(
    val favorites: Set<String> = emptySet()
)

/**
 * 动作库页的状态源。
 *
 * 只做两件事：收藏集合（标星）、以及封面 URL 的解析。
 * 动作列表本身由 [com.palmnote.domain.util.FitnessExercises] 静态提供，
 * 不需要走数据库 —— 它是编译期就固定的数据，查库只是多一次 IO。
 */
@HiltViewModel
class ExerciseLibraryViewModel @Inject constructor(
    private val media: FitnessMediaRepository,
    private val preferences: PreferencesManager
) : ViewModel() {

    val state: StateFlow<ExerciseLibraryUiState> = preferences.fitnessFavoriteIds
        .map { ExerciseLibraryUiState(favorites = it) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            ExerciseLibraryUiState()
        )

    /** 封面地址；没有素材时返回 null，格子回落成部位名。 */
    fun posterUrl(exerciseId: String): String? = media.posterUrl(exerciseId)

    fun toggleFavorite(exerciseId: String) {
        viewModelScope.launch { preferences.toggleFitnessFavorite(exerciseId) }
    }
}
