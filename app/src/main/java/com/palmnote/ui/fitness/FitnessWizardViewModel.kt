package com.palmnote.ui.fitness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.palmnote.data.datastore.PreferencesManager
import com.palmnote.data.db.entity.FitnessTemplate
import com.palmnote.domain.repository.FitnessRepository
import com.palmnote.domain.util.FitnessPlans
import com.palmnote.domain.util.FitnessWizard
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** 向导的一步：0 = 天数，1 = 目标，2 = 经验，3 = 预览。 */
data class WizardUiState(
    val step: Int = 0,
    /** 当前步骤是否可跳过（见 [canSkip]）。 */
    val answers: FitnessWizard.Answers = FitnessWizard.Answers(),
    val preview: List<FitnessWizard.PlannedDay> = emptyList(),
    val saving: Boolean = false
) {
    val canNext: Boolean get() = step < LAST_STEP

    /**
     * 这一步能否跳过。
     *
     * 只有**可选**项才允许：性别是估算重量的因子、年龄只影响 40 岁以上的下调，
     * 两者缺失时算法都有明确的回落值；而天数/目标/经验缺失时计划根本排不出来。
     * 所以跳过仅在「基本情况」（性别/年龄）这一步出现。
     */
    val canSkip: Boolean get() = step == STEP_BASIC
    val isPreview: Boolean get() = step == LAST_STEP

    companion object {
        const val LAST_STEP = 5

        /** 「基本情况」步骤（性别 / 年龄）。唯一允许跳过的一步。 */
        const val STEP_BASIC = 4
    }
}

/**
 * 计划向导。
 *
 * 状态是一步步累加的 [FitnessWizard.Answers]，最后一步把它翻译成预览；
 * **预览不等于落库** —— 用户在预览页看到具体的周计划后才会点"生成"，
 * 这样"答完题直接生成 4 份模板"这种不可撤销的副作用就不会发生。
 */
@HiltViewModel
class FitnessWizardViewModel @Inject constructor(
    private val repository: FitnessRepository,
    private val preferences: PreferencesManager
) : ViewModel() {

    private val _state = MutableStateFlow(WizardUiState())
    val state: StateFlow<WizardUiState> = _state.asStateFlow()

    /**
     * 读回上次的向导答案并预填。
     *
     * 原版 `pages/plan-wizard/index.js` 的 onLoad 从 profile + planPrefs 预填；
     * 我们此前一个字段都没存，用户重开 App 后答案全丢（真机 QA 报告 B-1）。
     *
     * 只在首次进入时读一次：向导内部的 setXxx 不应被后续的流发射覆盖掉，
     * 所以用 first() 而不是持续 collect。
     */
    init {
        viewModelScope.launch {
            val saved = preferences.observeFitnessPlanPrefs().first()
            val restored = FitnessWizard.decodeAnswers(saved)
            if (saved != null) {
                _state.value = _state.value.copy(answers = restored)
            }
        }
    }

    fun setDays(days: Int) {
        update { it.copy(answers = it.answers.copy(daysPerWeek = days)) }
    }

    fun setGoal(goal: FitnessWizard.Goal) {
        update { it.copy(answers = it.answers.copy(goal = goal)) }
    }

    fun setGender(gender: FitnessPlans.Gender) {
        update { it.copy(answers = it.answers.copy(gender = gender)) }
    }

    fun setAge(age: Int) {
        update { it.copy(answers = it.answers.copy(age = age.coerceIn(14, 90))) }
    }

    fun setPushUpLevel(level: FitnessPlans.PushUpLevel) {
        update { it.copy(answers = it.answers.copy(pushUpLevel = level)) }
    }

    fun setDuration(duration: FitnessWizard.Duration) {
        update { it.copy(answers = it.answers.copy(duration = duration)) }
    }

    fun setPlace(place: FitnessWizard.Place) {
        update { it.copy(answers = it.answers.copy(place = place)) }
    }

    fun toggleEquipment(equipment: FitnessWizard.HomeEquipment) {
        update { s ->
            val current = s.answers.homeEquipment
            val next = if (current.contains(equipment)) current - equipment else current + equipment
            // 至少留一件：全不勾会让居家计划和"只有自重"没区别，用户会困惑
            val safe = next.ifEmpty { setOf(FitnessWizard.HomeEquipment.DUMBBELL) }
            s.copy(answers = s.answers.copy(homeEquipment = safe))
        }
    }

    fun setExperience(experience: FitnessWizard.Experience) {
        update { it.copy(answers = it.answers.copy(experience = experience)) }
    }

    fun next() {
        val current = _state.value
        if (current.step >= WizardUiState.LAST_STEP) return
        val nextStep = current.step + 1
        _state.value = current.copy(
            step = nextStep,
            preview = if (nextStep == WizardUiState.LAST_STEP) {
                FitnessWizard.plan(current.answers)
            } else {
                current.preview
            }
        )
    }

    fun back(): Boolean {
        val current = _state.value
        if (current.step <= 0) return false
        _state.value = current.copy(step = current.step - 1)
        return true
    }

    /** 落库。生成完成后回调（通常是退出向导并刷新列表）。 */
    fun generate(onDone: () -> Unit) {
        val current = _state.value
        if (current.saving || current.preview.isEmpty()) return
        _state.value = current.copy(saving = true)
        viewModelScope.launch {
            // 经验档位影响起始重量估算，这里同步写进偏好
            repository.setExperienced(current.answers.experience != FitnessWizard.Experience.BEGINNER)
            // 完整答案一并落库：下次进向导时预填（原版 planPrefs 的等价物）。
            // 顺序放在生成之前 —— 即使后面模板写库失败，用户填过的答案也不会白填。
            preferences.setFitnessPlanPrefs(FitnessWizard.encodeAnswers(current.answers))
            // 起始重量由 FitnessPlans.estimateWeight 在生成阶段算好，
            // 这里不再二次加工（day.items 已经是最终清单）。
            // 同一次生成里出现重复分化（如 5 天 = push,pull,legs,push,pull）时，
            // 名称后加序号区分，否则列表里会出现两行一模一样的计划。
            val seen = mutableMapOf<String, Int>()
            val templates = current.preview.mapNotNull { day ->
                val items = day.items
                // 取不到动作说明分化解析失败，宁可不写也不要写一份空计划
                if (items.isEmpty()) return@mapNotNull null
                val count = (seen[day.name] ?: 0) + 1
                seen[day.name] = count
                FitnessTemplate(
                    name = if (count == 1) day.name else day.name + " " + count,
                    subtitle = day.subtitle,
                    weekday = day.weekday,
                    itemsJson = FitnessPlans.encodeItems(items),
                    builtIn = false
                )
            }
            if (templates.isNotEmpty()) repository.createPlanBatch(templates)
            _state.value = _state.value.copy(saving = false)
            onDone()
        }
    }

    private fun update(transform: (WizardUiState) -> WizardUiState) {
        _state.value = transform(_state.value)
    }
}
