package com.palmnote.ui.fitness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.palmnote.domain.model.FitnessExercise
import com.palmnote.domain.repository.FitnessExerciseHistory
import com.palmnote.domain.repository.FitnessMediaRepository
import com.palmnote.domain.repository.FitnessRepository
import com.palmnote.domain.util.FitnessExercises
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * 动作详情页的数据源。
 *
 * 媒体部分（封面/视频 URL）同步可得；历史曲线是异步的，单独一条流。
 * 两者不合并成一个 StateFlow：视频播放器由 ExoPlayer 自己管状态，
 * 把它和历史曲线绑在同一个 flow 里只会让曲线每次视频事件都重组。
 */
@HiltViewModel
class ExerciseDetailViewModel @Inject constructor(
    private val media: FitnessMediaRepository,
    private val repository: FitnessRepository
) : ViewModel() {

    private val exerciseId = MutableStateFlow("")

    fun exercise(id: String): FitnessExercise? = FitnessExercises.find(id)

    fun posterUrl(id: String): String? = media.posterUrl(id)

    fun videoUrl(id: String): String? = media.videoUrl(id)

    /**
     * 该动作的历史曲线；无 id 时给空历史。
     *
     * 空历史的语义要明确：不是"加载中"，而是"这个动作还没练过"。
     * 界面据此显示空态文案，而不是一个永远转圈的骨架。
     */
    val history: StateFlow<FitnessExerciseHistory?> = exerciseId
        .flatMapLatest { id ->
            if (id.isBlank()) {
                flowOf(null)
            } else {
                repository.observeExerciseHistory(id)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun bind(id: String) {
        if (exerciseId.value != id) exerciseId.value = id
    }

    /**
     * 底部主操作按钮的四种状态。等价于原版 exercise-detail 的 actionMode：
     *   none   = 当前训练里已有这个动作，且是从训练页进来的（不重复提示）
     *   resume = 当前训练里已有这个动作，但不是从训练页进来的（回去继续）
     *   append = 有进行中的训练、但没有这个动作（加入当前训练）
     *   start  = 没有进行中的训练（开一场新的）
     *
     * 原版判定逻辑（index.js）：
     *   let actionMode = 'start';
     *   if (active) {
     *     const inActive = active.session.exercises.some(e => e.exerciseId === ex.id);
     *     if (!inActive) actionMode = 'append';
     *     else actionMode = fromSession ? 'none' : 'resume';
     *   }
     * 其中 fromSession 靠路由栈判断（pages/session 是否在上一层）；
     * 我们没有可读的「上一层」概念，用「调用方是否传了 fromSession」代替。
     */
    /** 进行中的训练；null = 没有。详情页底部按钮与「加入当前训练」都要它。 */
    val activeSession: StateFlow<com.palmnote.domain.model.FitnessSessionSummary?> =
        repository.observeActiveSession()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val actionMode: StateFlow<ActionMode> = combine(
        exerciseId,
        repository.observeActiveSession()
    ) { id, active ->
        if (id.isBlank() || active == null) {
            if (id.isBlank()) ActionMode.NONE else ActionMode.START
        } else {
            // exerciseCount 表示已完成动作数，不能用于判断动作是否已被加入。
            val inActive = repository.hasExercise(active.id, id)
            when {
                !inActive -> ActionMode.APPEND
                else -> ActionMode.RESUME
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ActionMode.START)

    /**
     * 开一场只含这个动作的训练（START 态按钮）。
     *
     * 原版 `pages/exercise-detail/index.js` 的 startQuick：`storage.startSession([ex])`，
     * 即当场建一场只有这一个动作的训练，然后跳到训练页。
     * 组数/次数按该动作的默认值走（与向导生成时的口径一致）。
     */
    private val _isProcessingAction = MutableStateFlow(false)
    val isProcessingAction: StateFlow<Boolean> = _isProcessingAction

    private val _actionFailed = MutableStateFlow(false)
    val actionFailed: StateFlow<Boolean> = _actionFailed
    private var awaitingAppendRefresh = false

    /**
     * 开一场只含这个动作的快速训练。同步置忙，避免 launch 调度前的连点重复建会话。
     */
    fun startQuick(id: String, onStarted: (Long) -> Unit) {
        val ex = FitnessExercises.find(id) ?: return
        if (_isProcessingAction.value) return
        _isProcessingAction.value = true
        _actionFailed.value = false
        viewModelScope.launch {
            val sessionId = try {
                repository.startSession(
                    dateEpochDay = java.time.LocalDate.now().toEpochDay(),
                    title = ex.name,
                    items = listOf(ex.toDefaultPlanItem()),
                    templateId = null
                )
            } catch (cancelled: CancellationException) {
                _isProcessingAction.value = false
                throw cancelled
            } catch (_: Exception) {
                _isProcessingAction.value = false
                _actionFailed.value = true
                return@launch
            }
            try {
                onStarted(sessionId)
            } finally {
                // Returning to this back-stack entry must not leave its CTA permanently disabled.
                _isProcessingAction.value = false
            }
        }
    }

    /** 把该动作加入当前进行中的训练；失败时可重试，进行中忽略重复点击。 */
    fun addToActive(sessionId: Long, id: String) {
        val ex = FitnessExercises.find(id) ?: return
        if (_isProcessingAction.value) return
        _isProcessingAction.value = true
        _actionFailed.value = false
        awaitingAppendRefresh = true
        viewModelScope.launch {
            try {
                repository.appendExercise(sessionId, ex.toDefaultPlanItem())
            } catch (cancelled: CancellationException) {
                awaitingAppendRefresh = false
                _isProcessingAction.value = false
                throw cancelled
            } catch (_: Exception) {
                awaitingAppendRefresh = false
                _isProcessingAction.value = false
                _actionFailed.value = true
            }
        }
    }

    /** Keep the append CTA guarded until the active-session flow reflects the inserted exercise. */
    fun onActionModeUpdated(mode: ActionMode) {
        if (awaitingAppendRefresh && mode == ActionMode.RESUME) {
            awaitingAppendRefresh = false
            _isProcessingAction.value = false
        }
    }

    private fun FitnessExercise.toDefaultPlanItem() = com.palmnote.domain.model.FitnessPlanItem(
        exerciseId = id,
        exerciseName = name,
        partKey = part.key,
        sets = DEFAULT_SETS,
        reps = DEFAULT_REPS,
        durationSec = if (timed) DEFAULT_TIMED_SEC else 0
    )
    private companion object {
        const val DEFAULT_SETS = 3
        const val DEFAULT_REPS = 10
        const val DEFAULT_TIMED_SEC = 30
    }
}

/** 底部主操作按钮的状态。 */
enum class ActionMode { START, APPEND, RESUME, NONE }
