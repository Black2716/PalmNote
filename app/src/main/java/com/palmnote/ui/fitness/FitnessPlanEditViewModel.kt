package com.palmnote.ui.fitness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.palmnote.data.db.entity.FitnessTemplate
import com.palmnote.domain.model.FitnessPlanItem
import com.palmnote.domain.repository.FitnessRepository
import com.palmnote.domain.util.FitnessExercises
import com.palmnote.domain.util.FitnessPlans
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PlanEditUiState(
    val templateId: Long = 0L,
    val name: String = "",
    val subtitle: String = "",
    internal val originalTemplate: FitnessTemplate? = null,
    val items: List<FitnessPlanItem> = emptyList(),
    val isNew: Boolean = true,
    val ready: Boolean = false,
    /** 用户是否已经动过草稿；为 true 时优先于数据库读到的内容。 */
    val dirty: Boolean = false
) {
    val canSave: Boolean get() = name.isNotBlank() && items.isNotEmpty()
}

/**
 * 计划编辑页的状态源。
 *
 * 编辑中的内容**不放进模板实体**：模板的 itemsJson 是落库格式，
 * 边填边序列化会让「取消」变成一件需要回滚的事。这里持有一份可变的草稿，
 * 只有点保存时才一次性编码写库。
 *
 * 新建时给一个空的默认分组：动作由用户在页内逐个添加，
 * 不再像内置模板那样预填 5–6 个 —— 用户想练什么只有他自己知道。
 */
@HiltViewModel
class FitnessPlanEditViewModel @Inject constructor(
    private val repository: FitnessRepository
) : ViewModel() {

    private val templateId = MutableStateFlow(0L)
    private val draft = MutableStateFlow(PlanEditUiState())
    private val saving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = saving
    private val operationFailed = MutableStateFlow(false)
    val hasOperationFailed: StateFlow<Boolean> = operationFailed

    fun consumeOperationFailure() {
        operationFailed.value = false
    }

    /**
     * 载入结果：id = 0 时直接给空草稿；否则订阅该模板。
     *
     * 用 flatMapLatest 而不是在 bind() 里手动 launch：切页/重进时旧的订阅会被取消，
     * 不会出现「页面已经换成新建了，旧模板的加载结果又把草稿盖回去」。
     */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val loaded: kotlinx.coroutines.flow.Flow<PlanEditUiState> =
        templateId.flatMapLatest { id ->
            if (id == 0L) {
                flowOf(PlanEditUiState(isNew = true, ready = true))
            } else {
                repository.observeTemplate(id).map { template ->
                    template?.let {
                        PlanEditUiState(
                            templateId = it.id,
                            name = it.name,
                            subtitle = it.subtitle,
                            originalTemplate = it,
                            items = FitnessPlans.decodeItems(it.itemsJson),
                            isNew = false,
                            ready = true
                        )
                    } ?: PlanEditUiState(isNew = true, ready = true)
                }
            }
        }

    /**
     * 页面状态 = 载入结果 与 本地草稿 的合成。
     *
     * 规则：草稿一旦被用户改动过就优先（[dirty]），否则显示载入结果。
     * 这样从库里读到的内容不会被一次空草稿覆盖，用户的编辑也不会被重新发射的
     * 数据库流打断（编辑时 itemsJson 还没写库，重发射会把手填的组数次数抹掉）。
     */
    val state: StateFlow<PlanEditUiState> = kotlinx.coroutines.flow.combine(
        loaded,
        draft
    ) { fromDb, local ->
        if (local.dirty) local.copy(ready = true) else fromDb
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlanEditUiState())

    /** 载入要编辑的模板；0 = 新建。 */
    fun bind(id: Long) {
        if (templateId.value == id) return
        draft.value = PlanEditUiState()
        templateId.value = id
    }

    fun updateName(value: String) = editDraft { it.copy(name = value) }

    fun updateSubtitle(value: String) = editDraft { it.copy(subtitle = value) }

    /** 追加一个动作（默认 3 组 12 次；计时动作默认 3 组 45 秒）。 */
    fun addExercise(exerciseId: String): Boolean {
        val meta = FitnessExercises.find(exerciseId) ?: return false
        val current = draft.value.takeIf { it.dirty } ?: state.value
        if (!current.ready || current.templateId != templateId.value ||
            current.items.any { it.exerciseId == meta.id }
        ) return false

        val item = FitnessPlanItem(
            exerciseId = meta.id,
            exerciseName = meta.name,
            partKey = meta.part.key,
            sets = 3,
            reps = if (meta.timed) 0 else 12,
            durationSec = if (meta.timed) 45 else 0,
            startWeightKg = 0f
        )
        editDraft { it.copy(items = it.items + item) }
        return true
    }

    fun removeItem(index: Int) = editDraft { current ->
        if (index !in current.items.indices) {
            current
        } else {
            current.copy(items = current.items.toMutableList().apply { removeAt(index) })
        }
    }

    fun updateSets(index: Int, sets: Int) = updateItem(index) { it.copy(sets = sets.coerceIn(1, 12)) }

    fun updateReps(index: Int, reps: Int) = updateItem(index) { it.copy(reps = reps.coerceIn(0, 100)) }

    fun updateSeconds(index: Int, sec: Int) =
        updateItem(index) { it.copy(durationSec = sec.coerceIn(0, 600)) }

    private fun updateItem(index: Int, transform: (FitnessPlanItem) -> FitnessPlanItem) =
        editDraft { current ->
            if (index !in current.items.indices) {
                current
            } else {
                current.copy(
                    items = current.items.toMutableList().apply { this[index] = transform(this[index]) }
                )
            }
        }

    /**
     * 首次修改从已载入模板初始化，而不是直接标记空草稿为 dirty；
     * 否则只改一个字段就会隐藏模板里已有的动作与训练安排。
     */
    private fun editDraft(transform: (PlanEditUiState) -> PlanEditUiState) {
        val current = draft.value.takeIf { it.dirty } ?: state.value
        if (!current.ready || current.templateId != templateId.value) return
        val edited = transform(current)
        if (edited != current) draft.value = edited.copy(dirty = true)
    }

    /** Update editable fields without clearing the schedule, source, or ordering metadata. */
    fun save(onSaved: () -> Unit) {
        val snapshot = state.value
        if (saving.value || !snapshot.canSave || snapshot.templateId != templateId.value) return
        saving.value = true
        operationFailed.value = false
        val name = snapshot.name.trim()
        val subtitle = snapshot.subtitle.trim()
        val itemsJson = FitnessPlans.encodeItems(snapshot.items)
        val template = snapshot.originalTemplate?.copy(name = name, subtitle = subtitle, itemsJson = itemsJson)
            ?: FitnessTemplate(name = name, subtitle = subtitle, itemsJson = itemsJson)
        viewModelScope.launch {
            try {
                repository.saveTemplate(template)
                onSaved()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                saving.value = false
                throw cancelled
            } catch (_: Exception) {
                operationFailed.value = true
                saving.value = false
            }
        }
    }

    /**
     * 删除当前计划。
     *
     * **不能读 draft.templateId**：draft 是"用户改动"的草稿，
     * 初始是空状态（templateId = 0），真实 id 只存在于 loaded 流合并后的 [state] 里。
     * 早期实现读 draft 导致 id 恒为 0 → 直接 return，表现为"点删除完全没反应"。
     *
     * 这里读 [templateId]（bind 时写入的真源），并在落库后回调退出页面。
     */
    fun delete(onDeleted: () -> Unit) {
        val id = templateId.value
        if (id == 0L || saving.value) return
        saving.value = true
        operationFailed.value = false
        viewModelScope.launch {
            try {
                repository.deleteTemplate(id)
                onDeleted()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                saving.value = false
                throw cancelled
            } catch (_: Exception) {
                operationFailed.value = true
                saving.value = false
            }
        }
    }
}
