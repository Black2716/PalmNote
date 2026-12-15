package com.palmnote.ui.fitness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.palmnote.data.db.entity.FitnessSession
import com.palmnote.data.db.entity.FitnessSet
import com.palmnote.domain.model.FitnessPlanItem
import com.palmnote.domain.model.FitnessPart
import com.palmnote.domain.repository.FitnessRepository
import com.palmnote.domain.repository.FitnessSessionDetail
import com.palmnote.domain.util.FitnessExercises
import com.palmnote.domain.util.FitnessRest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** 训练页里的「一个动作」：把同 orderIndex 的多组聚在一起。 */
data class ExerciseBlock(
    val exerciseId: String,
    val name: String,
    val part: FitnessPart,
    val orderIndex: Int,
    val timed: Boolean,
    val sets: List<FitnessSet>,
    val cue: String = "",
    /** 上一次（不含本次训练）练到的数值；null = 这个动作是第一次练。 */
    val last: com.palmnote.domain.repository.FitnessLastPerformanceView? = null
) {
    val doneCount: Int get() = sets.count { it.done }
    val isComplete: Boolean get() = sets.isNotEmpty() && sets.all { it.done }
}

/**
 * 休息倒计时的可观测状态。
 *
 * 用「目标结束时间戳」而不是「剩余秒数」作为真源：后者要靠每秒自减维护，
 * 一旦页面切走、心跳停摆，剩余秒数就停在原地不再前进；而时间戳是绝对的，
 * 回来时用 now 一减就对上了（原版 restEndAt 也是这个思路）。
 */
data class RestUiState(
    val active: Boolean = false,
    /** 剩余秒数，向上取整；active 为 false 时恒为 0。 */
    val remainingSec: Int = 0,
    /** 这次倒计时对应的动作名，用于在进度条上说明"在等什么"。 */
    val exerciseName: String = "",
    /** 本次训练里，每组是否都已完成 —— 全完成时不再自动起倒计时。 */
    val isTransition: Boolean = false
)

/** 历史训练不应继承 ViewModel 中仍在倒数的活动训练休息条。 */
internal fun restForSession(
    sessionId: Long,
    restSessionId: Long,
    isActive: Boolean,
    rest: RestUiState
): RestUiState = if (isActive && sessionId == restSessionId) rest else RestUiState()

/** Prevent commands from targeting a stale session while a requested session is loading. */
internal fun canEditSession(requestedId: Long, displayedId: Long?, isActive: Boolean): Boolean =
    isActive && displayedId != null && (requestedId <= 0L || requestedId == displayedId)

/** A callback is valid only for the session that produced its row/block and request. */
internal fun belongsToRequestedSession(
    requestId: Long,
    objectSessionId: Long,
    currentSessionId: Long?,
    displayedRequestId: Long,
    isActive: Boolean
): Boolean = requestId > 0L && requestId == objectSessionId && requestId == currentSessionId &&
    (displayedRequestId <= 0L || displayedRequestId == requestId) && isActive

/**
 * 计时动作不能只靠当前 durationSec 判型：用户清空时长后仍应保留时长列。
 * 元数据优先；未知/自定义动作再按有氧、拉伸部位和已有时长兜底。
 */
internal fun isTimedExercise(exerciseId: String, part: FitnessPart, durationSec: Int): Boolean {
    val catalogTimed = FitnessExercises.find(exerciseId)?.timed
    return catalogTimed ?: (part == FitnessPart.CARDIO || part == FitnessPart.STRETCH || durationSec > 0)
}

data class SessionUiState(
    val session: FitnessSession? = null,
    val blocks: List<ExerciseBlock> = emptyList(),
    val elapsedText: String = "--:--",
    val doneSets: Int = 0,
    val totalSets: Int = 0,
    val volumeKg: Float = 0f,
    val isActive: Boolean = false,
    val rest: RestUiState = RestUiState(),
    val ready: Boolean = false,
    val loadError: Boolean = false,
    /** Request identity keeps loading/error UI scoped while a shared ViewModel switches sessions. */
    val requestedSessionId: Long? = null
)

/**
 * 单次训练页的状态源。
 *
 * 计时器是「只有训练进行中才跑」的一秒心跳：结束后切到 [flowOf] 单值，
 * 历史训练页不会每秒重组一次。这一点与 OpenFitLog 的 `startTick/stopTick`
 * 是同一取舍，只是换成 Flow 表达。
 *
 * 时长不在这里写：结束时由 Repository.finishSession 按最后一组的落笔时间冻结，
 * 这样「练完忘了点结束」不会把挂机时间算进训练时长。
 */
@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class FitnessSessionViewModel @Inject constructor(
    private val repository: FitnessRepository,
    private val media: com.palmnote.domain.repository.FitnessMediaRepository,
    private val preferences: com.palmnote.data.datastore.PreferencesManager
) : ViewModel() {

    private val finishing = MutableStateFlow(false)
    val isFinishing: StateFlow<Boolean> = finishing
    private val finishFailed = MutableStateFlow(false)
    val finishError: StateFlow<Boolean> = finishFailed

    fun consumeFinishError() {
        finishFailed.value = false
    }

    /** 收藏的动作 id；选择器拿它做「收藏」分组置顶。 */
    val favoriteExerciseIds = preferences.fitnessFavoriteIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun toggleFavorite(exerciseId: String) {
        viewModelScope.launch { preferences.toggleFitnessFavorite(exerciseId) }
    }

    /** 用户指定的会话 id；-1 = 跟随当前进行中的训练。 */
    private val requestedId = MutableStateFlow(-1L)

    /** Incrementing this re-creates every repository subscription after a load failure. */
    private val loadRetryGeneration = MutableStateFlow(0)

    /** 一秒心跳的时间戳；训练结束后不再更新。 */
    private val tick = MutableStateFlow(0L)

    /**
     * 休息倒计时的目标结束时间戳（0 = 没有在倒计时）。
     *
     * 放在 ViewModel 而不是 Composable 的 remember 里，是为了让它在页面旋转、
     * 退到后台再回来时都不丢 —— 练到一半锁屏是最常发生的事，
     * 回来时倒计时必须还在走（原版靠 wx.setKeepScreenOn + 时间戳做同一件事）。
     */
    private val restEndAt = MutableStateFlow(0L)
    /** Prevent a countdown from one workout leaking into a subsequently started session. */
    private val restSessionId = MutableStateFlow(-1L)

    /** 本次倒计时对应的动作名；只为了在条上写清"在等什么"。 */
    private val restExerciseName = MutableStateFlow("")

    /** 是否正在换动作（大休）；仅影响文案，不做逻辑分支。 */
    private val restIsTransition = MutableStateFlow(false)

    val state: StateFlow<SessionUiState> = combine(requestedId, loadRetryGeneration) { requested, _ ->
        requested
    }
        .flatMapLatest { requestId ->
            val sessionIds = if (requestId > 0L) {
                flowOf(requestId)
            } else {
                repository.observeActiveSession().map { it?.id ?: -1L }
            }
            sessionIds
                .flatMapLatest { id ->
                    combine(
                        repository.observeDetail(id),
                        repository.observeLastPerformances(id)
                    ) { detail, last -> detail to last }
                        .flatMapLatest { (detail, last) -> renderFlow(detail, last) }
                        .map { it.copy(requestedSessionId = requestId) }
                        .onStart { emit(SessionUiState(requestedSessionId = requestId)) }
                }
                // Catch inside the retry-generation branch: the error state can be replaced by
                // retryLoad(), which rebuilds active-session, detail, and history subscriptions.
                .catch {
                    emit(SessionUiState(loadError = true, requestedSessionId = requestId))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SessionUiState())

    init {
        viewModelScope.launch {
            while (true) {
                delay(1_000)
                tick.value = System.currentTimeMillis()
            }
        }
    }

    /** 某动作的封面 URL（纯字符串拼接，无 IO）；无素材时返回 null。 */
    fun posterUrl(exerciseId: String): String? = media.posterUrl(exerciseId)

    /** 切换要展示的会话（-1 = 当前进行中）。 */
    fun setSession(id: Long) {
        requestedId.value = id
    }

    /** Retry the whole load transaction so failed upstream Flows are subscribed again. */
    fun retryLoad() {
        loadRetryGeneration.value += 1
    }

    /**
     * 勾选 / 取消勾选一组。
     *
     * 勾上时按动作的复合/孤立属性起倒计时；取消勾选**不**起 —— 那是发现改错了，
     * 不是练完一组。同一动作还有下一组未完成时按「组间小休」，
     * 已经是最后一组则按「换动作大休」（原版 restSec / transRestSec 的同一区分）。
     */
    fun toggleSet(set: FitnessSet, requestId: Long = state.value.session?.id ?: -1L) {
        if (!isCurrentSet(requestId, set)) return
        val becomingDone = !set.done
        viewModelScope.launch {
            if (!isCurrentSet(requestId, set)) return@launch
            repository.updateSet(
                setId = set.id,
                weightKg = set.weightKg,
                reps = set.reps,
                durationSec = set.durationSec,
                done = becomingDone
            )
        }
        if (!becomingDone) return

        val block = state.value.blocks.firstOrNull { it.orderIndex == set.orderIndex }
        val meta = FitnessExercises.find(set.exerciseId)
        // 优先用建组时写下的休息值（生成计划时按目标算好的），
        // 为 0 才按动作属性现算 —— 老数据与"空训练直接加动作"都会走到回落分支。
        val baseRest = if (set.restSec > 0) set.restSec else FitnessRest.defaultRestSec(meta)
        // 这个动作**还有没有任何**未完成的组（不只是"后面的组"）。
        //
        // 早期实现只判断 setIndex > 当前组，跳着勾选时会算错：
        // 先勾第 3 组，前面第 1、2 组还没做，却会判定"这个动作做完了"，
        // 于是给出换动作的大休（+30s）而不是组间小休 —— 练的人只会觉得"休息怎么突然变长了"。
        //
        // 当前这一组本身在这个时刻仍是未完成（写库是异步的、还没反映到 state），
        // 所以排除它自己，而不是依赖它的 done 字段。
        if (!isCurrentSet(requestId, set)) return
        val hasRemainingInBlock = block?.let { b ->
            FitnessRest.hasOtherUnfinished(
                setIndexes = b.sets.map { it.setIndex },
                doneFlags = b.sets.map { it.done },
                currentSetIndex = set.setIndex
            )
        } ?: false
        val (restSec, isTransition) = FitnessRest.restAfterSet(baseRest, hasRemainingInBlock)
        startRest(restSec, set.exerciseName, isTransition)
    }

    /**
     * 记录某一组的主观强度。
     *
     * [rpe] 传空串表示取消评价 —— 与原版 onPickRpe 的"再点一次同一档即取消"一致。
     * 它不参与本次训练的统计，只影响**下次**开练时的起始重量
     * （见 FitnessRepositoryImpl.startSession 里的 rpeWeightFactor）。
     */
    fun setRpe(set: FitnessSet, rpe: String, requestId: Long = state.value.session?.id ?: -1L) {
        if (!isCurrentSet(requestId, set)) return
        viewModelScope.launch {
            if (isCurrentSet(requestId, set)) repository.updateSetRpe(set.id, rpe)
        }
    }

    /**
     * 给某个动作加一组（原版 pages/session/index.js:392 addSet）。
     *
     * 只对进行中的训练有意义：已结束的训练是历史快照，能改数值但不该增减组。
     */
    fun addSet(block: ExerciseBlock, requestId: Long = state.value.session?.id ?: -1L) {
        val current = state.value.session ?: return
        if (!isCurrentBlock(requestId, block) || current.finishedAt != null) return
        val template = block.sets.firstOrNull() ?: return
        viewModelScope.launch {
            if (!isCurrentBlock(requestId, block)) return@launch
            repository.insertSet(
                FitnessSet(
                    sessionId = current.id,
                    exerciseId = template.exerciseId,
                    exerciseName = template.exerciseName,
                    part = template.part,
                    orderIndex = template.orderIndex,
                    setIndex = 0,
                    done = false
                )
            )
        }
    }

    /**
     * 删除一组（原版 pages/session/index.js:410 openSetMenu）。
     *
     * 「至少留一组」的守卫在 Repository 里（它要读真实行数），这里只负责发起。
     */
    fun deleteSet(set: FitnessSet, requestId: Long = state.value.session?.id ?: -1L) {
        if (!isCurrentSet(requestId, set)) return
        viewModelScope.launch { if (isCurrentSet(requestId, set)) repository.deleteSet(set) }
    }

    /**
     * 动作上移 / 下移一位（原版 pages/session/index.js:441-447 moveExercise）。
     *
     * **为什么用 `blocks[index ± 1].orderIndex` 而不是 `block.orderIndex ± 1`**：
     * orderIndex 在移除动作后会留下空号（移除第 2 个动作后变成 0、2、3）。
     * 直接 ±1 会算出 1 或 3 这类**不存在于当前会话**的顺序值，
     * `moveOrderIndex` 会匹配到 0 行、静默什么都不做 —— 表现为「点上移没反应」。
     * 相邻项的 orderIndex 才是真实存在的那一个。
     */
    fun moveExercise(
        block: ExerciseBlock,
        up: Boolean,
        requestId: Long = state.value.session?.id ?: -1L
    ) {
        if (!isCurrentBlock(requestId, block)) return
        val current = state.value.session ?: return
        val blocks = state.value.blocks
        val index = blocks.indexOfFirst { it.orderIndex == block.orderIndex }
        if (index < 0) return
        val neighbor = blocks.getOrNull(if (up) index - 1 else index + 1) ?: return
        viewModelScope.launch {
            if (isCurrentBlock(requestId, block)) {
                repository.moveExercise(current.id, block.orderIndex, neighbor.orderIndex)
            }
        }
    }

    /** 移除动作（原版 pages/session/index.js:449-459 removeExercise；确认在 UI 层）。 */
    fun removeExercise(block: ExerciseBlock, requestId: Long = state.value.session?.id ?: -1L) {
        if (!isCurrentBlock(requestId, block)) return
        val current = state.value.session ?: return
        viewModelScope.launch {
            if (isCurrentBlock(requestId, block)) repository.removeExercise(current.id, block.orderIndex)
        }
    }

    /** 改组间休息（原版 pages/session/index.js:247-254 pickSmallRest）。 */
    fun setExerciseRest(
        block: ExerciseBlock,
        restSec: Int,
        requestId: Long = state.value.session?.id ?: -1L
    ) {
        if (!isCurrentBlock(requestId, block)) return
        val current = state.value.session ?: return
        viewModelScope.launch {
            if (isCurrentBlock(requestId, block)) {
                repository.updateExerciseRest(current.id, block.orderIndex, restSec)
            }
        }
    }

    fun updateSetValues(
        set: FitnessSet,
        weightKg: Float,
        reps: Int,
        durationSec: Int,
        requestId: Long = state.value.session?.id ?: -1L
    ) {
        if (!isCurrentSet(requestId, set)) return
        viewModelScope.launch {
            if (!isCurrentSet(requestId, set)) return@launch
            repository.updateSet(
                setId = set.id,
                weightKg = weightKg,
                reps = reps,
                durationSec = durationSec,
                done = set.done
            )
        }
    }

    fun finish(requestId: Long, onDone: () -> Unit) {
        val current = state.value.session ?: return
        if (!belongsToRequestedSession(
                requestId, current.id, state.value.session?.id, requestedId.value, state.value.isActive
            ) ||
            !finishing.compareAndSet(expect = false, update = true)
        ) return
        finishFailed.value = false
        viewModelScope.launch {
            if (!belongsToRequestedSession(
                    requestId, current.id, state.value.session?.id, requestedId.value, state.value.isActive
                )
            ) {
                finishing.value = false
                return@launch
            }
            try {
                repository.finishSession(current.id)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                finishing.value = false
                throw cancelled
            } catch (_: Exception) {
                finishing.value = false
                finishFailed.value = true
                return@launch
            }
            // 成功后保持 finishing=true，避免页面状态刷新/导航延迟期间再次提交或回调。
            if (belongsToRequestedSession(
                    requestId, current.id, state.value.session?.id, requestedId.value, state.value.isActive
                )
            ) onDone()
        }
    }

    fun addExerciseById(exerciseId: String) {
        if (!canEditSession(requestedId.value, state.value.session?.id, state.value.isActive)) return
        val meta = FitnessExercises.find(exerciseId) ?: return
        val current = state.value.session ?: return
        viewModelScope.launch {
            if (!belongsToRequestedSession(
                    requestId = current.id,
                    objectSessionId = current.id,
                    currentSessionId = state.value.session?.id,
                    displayedRequestId = requestedId.value,
                    isActive = state.value.isActive
                )
            ) return@launch
            repository.appendExercise(
                sessionId = current.id,
                item = FitnessPlanItem(
                    exerciseId = meta.id,
                    exerciseName = meta.name,
                    partKey = meta.part.key,
                    sets = 3,
                    reps = if (meta.timed) 0 else 12,
                    durationSec = if (meta.timed) 45 else 0,
                    startWeightKg = 0f
                )
            )
        }
    }

    private fun isCurrentSet(requestId: Long, set: FitnessSet): Boolean {
        val current = state.value
        return belongsToRequestedSession(
            requestId = requestId,
            objectSessionId = set.sessionId,
            currentSessionId = current.session?.id,
            displayedRequestId = requestedId.value,
            isActive = current.isActive
        ) && current.blocks.any { block ->
            block.sets.any { it.id == set.id && it.sessionId == set.sessionId }
        }
    }

    private fun isCurrentBlock(requestId: Long, block: ExerciseBlock): Boolean {
        val current = state.value
        val blockSessionId = block.sets.firstOrNull()?.sessionId ?: return false
        return belongsToRequestedSession(
            requestId = requestId,
            objectSessionId = blockSessionId,
            currentSessionId = current.session?.id,
            displayedRequestId = requestedId.value,
            isActive = current.isActive
        ) && current.blocks.any { currentBlock ->
            currentBlock.orderIndex == block.orderIndex &&
                currentBlock.sets.map { it.id }.toSet() == block.sets.map { it.id }.toSet()
        }
    }

    private fun renderFlow(
        detail: FitnessSessionDetail?,
        last: Map<String, com.palmnote.domain.repository.FitnessLastPerformanceView>
    ): Flow<SessionUiState> {
        if (detail == null) return flowOf(SessionUiState(ready = true))
        val source: Flow<Long> =
            if (detail.session.finishedAt == null) tick else flowOf(0L)
        // 倒计时要跟着每秒心跳一起走，所以和 tick 合并到同一条流里
        return kotlinx.coroutines.flow.combine(
            source,
            restEndAt,
            restSessionId,
            restExerciseName,
            restIsTransition
        ) { now, endAt, ownerSessionId, name, transition ->
            render(detail, last, now).let { sessionState ->
                sessionState.copy(
                    rest = restForSession(
                        sessionId = sessionState.session?.id ?: -1L,
                        restSessionId = ownerSessionId,
                        isActive = sessionState.isActive,
                        rest = buildRest(endAt, name, transition, now)
                    )
                )
            }
        }
    }

    private fun render(
        detail: FitnessSessionDetail,
        last: Map<String, com.palmnote.domain.repository.FitnessLastPerformanceView>,
        now: Long
    ): SessionUiState {
        val session = detail.session
        val active = session.finishedAt == null
        val elapsedSec = if (active) {
            val reference = if (now > 0) now else System.currentTimeMillis()
            (reference - session.startedAt) / 1000L
        } else {
            session.durationSec.toLong()
        }
        val blocks = detail.sets
            .groupBy { it.orderIndex }
            .toSortedMap()
            .values
            .map { sets ->
                val first = sets.first()
                ExerciseBlock(
                    exerciseId = first.exerciseId,
                    name = first.exerciseName,
                    part = FitnessPart.fromKey(first.part),
                    orderIndex = first.orderIndex,
                    timed = isTimedExercise(
                        exerciseId = first.exerciseId,
                        part = FitnessPart.fromKey(first.part),
                        durationSec = first.durationSec
                    ),
                    sets = sets,
                    cue = FitnessExercises.find(first.exerciseId)?.cues?.firstOrNull().orEmpty(),
                    last = last[first.exerciseId]
                )
            }
        return SessionUiState(
            session = session,
            blocks = blocks,
            elapsedText = formatClock(elapsedSec),
            doneSets = detail.summary.doneSets,
            totalSets = detail.summary.totalSets,
            volumeKg = detail.summary.volumeKg,
            isActive = active,
            ready = true
        )
    }

    /**
     * 把「目标结束时间戳」换算成 UI 需要的剩余秒数。
     *
     * 剩余 = ceil((endAt - now) / 1000)：向上取整让 0.4 秒显示成 1 秒，
     * 倒计时不会在最后一格先闪一下 0 再结束。
     */
    private fun buildRest(
        endAt: Long,
        exerciseName: String,
        isTransition: Boolean,
        now: Long
    ): RestUiState {
        if (endAt <= 0L) return RestUiState()
        val reference = if (now > 0) now else System.currentTimeMillis()
        val remainingMs = endAt - reference
        if (remainingMs <= 0L) return RestUiState()
        val sec = ((remainingMs + 999L) / 1000L).toInt()
        return RestUiState(
            active = true,
            remainingSec = sec,
            exerciseName = exerciseName,
            isTransition = isTransition
        )
    }

    /**
     * 开始 / 重启休息倒计时。
     *
     * 只在**把某组标记为完成**时由 UI 调用 —— 取消勾选不该起倒计时，
     * 那是"改错了"，不是"练完了"。
     */
    private fun startRest(seconds: Int, exerciseName: String, isTransition: Boolean) {
        if (seconds <= 0) return
        restSessionId.value = state.value.session?.id ?: -1L
        restExerciseName.value = exerciseName
        restIsTransition.value = isTransition
        restEndAt.value = System.currentTimeMillis() + seconds * 1000L
    }

    /** 跳过休息：立刻结束倒计时。 */
    fun skipRest() {
        if (!canEditSession(requestedId.value, state.value.session?.id, state.value.isActive) ||
            restSessionId.value != state.value.session?.id
        ) return
        restEndAt.value = 0L
    }

    /** 加/减休息时长；剩余不足 step 时减到 0 即结束倒计时。 */
    fun adjustRest(deltaSec: Int) {
        if (!canEditSession(requestedId.value, state.value.session?.id, state.value.isActive) ||
            restSessionId.value != state.value.session?.id
        ) return
        val current = restEndAt.value
        if (current <= 0L) return
        val reference = System.currentTimeMillis()
        val remainingMs = (current - reference).coerceAtLeast(0L)
        val remainingSec = ((remainingMs + 999L) / 1_000L)
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()
        val adjustedSec = FitnessRest.adjustRemainingSec(remainingSec, deltaSec)
        // 不允许连续加时突破模块的 10 分钟上限；不足 5 秒则立即结束。
        restEndAt.value = if (adjustedSec == 0) 0L else reference + adjustedSec * 1_000L
    }

    private fun formatClock(totalSec: Long): String {
        val safe = totalSec.coerceAtLeast(0L)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }
}
