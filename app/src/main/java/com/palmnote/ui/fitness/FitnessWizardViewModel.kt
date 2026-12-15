package com.palmnote.ui.fitness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.palmnote.data.datastore.FitnessProfilePrefs
import com.palmnote.data.datastore.PreferencesManager
import com.palmnote.data.db.entity.FitnessTemplate
import com.palmnote.domain.repository.FitnessRepository
import com.palmnote.domain.util.FitnessPlans
import com.palmnote.domain.util.FitnessWizard
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** 向导步骤：0 = 天数，1 = 目标，2 = 场地，3 = 时长，4 = 预览。 */
data class WizardUiState(
    val step: Int = 0,
    val answers: FitnessWizard.Answers = FitnessWizard.Answers(),
    /** 来自身体资料的唯一画像；计划目标在生成预览时合并到该画像。 */
    val profile: FitnessPlans.Profile = FitnessPlans.Profile(),
    val profileReady: Boolean = false,
    val preview: List<FitnessWizard.PlannedDay> = emptyList(),
    val saving: Boolean = false,
    val generationFailed: Boolean = false
) {
    val canNext: Boolean get() = step < LAST_STEP && (step < LAST_STEP - 1 || profileReady)
    val isPreview: Boolean get() = step == LAST_STEP

    companion object {
        const val LAST_STEP = 4
    }
}

/**
 * 计划向导。
 *
 * 慢变的身体资料只从个人档案读取；向导仅收集计划偏好。生成预览时将目标合入档案，
 * 因此预览与最终模板使用完全相同的画像和计划偏好。
 */
@HiltViewModel
class FitnessWizardViewModel @Inject constructor(
    private val repository: FitnessRepository,
    private val preferences: PreferencesManager
) : ViewModel() {

    private val _state = MutableStateFlow(WizardUiState())
    val state: StateFlow<WizardUiState> = _state.asStateFlow()
    private var answersEdited = false
    private var generationCommitted = false

    init {
        viewModelScope.launch {
            val (savedAnswers, profilePrefs, latestWeight) = coroutineScope {
                val saved = async { preferences.observeFitnessPlanPrefs().first() }
                val profile = async { preferences.fitnessProfilePrefs.first() }
                val weight = async { repository.observeLatestWeight().first()?.weightKg }
                Triple(saved.await(), profile.await(), weight.await())
            }
            val profile = profileFrom(profilePrefs, latestWeight)
            val current = _state.value
            val answers = if (savedAnswers != null && !answersEdited) {
                FitnessWizard.decodeAnswers(savedAnswers)
            } else {
                current.answers
            }
            val planProfile = profile.copy(goal = answers.goal.key)
            _state.value = current.copy(
                answers = answers,
                profile = profile,
                profileReady = true,
                preview = if (current.isPreview) FitnessWizard.plan(answers, planProfile) else current.preview
            )
        }
    }

    /** Re-read the shared profile after the editor route returns, then refresh the visible preview. */
    fun refreshProfile() {
        viewModelScope.launch {
            val (prefs, latestWeight) = coroutineScope {
                val profile = async { preferences.fitnessProfilePrefs.first() }
                val weight = async { repository.observeLatestWeight().first()?.weightKg }
                profile.await() to weight.await()
            }
            val current = _state.value
            val profile = profileFrom(prefs, latestWeight)
            _state.value = current.copy(
                profile = profile,
                profileReady = true,
                preview = if (current.isPreview) {
                    FitnessWizard.plan(current.answers, profile.copy(goal = current.answers.goal.key))
                } else {
                    current.preview
                }
            )
        }
    }

    fun setDays(days: Int) {
        update { it.copy(answers = it.answers.copy(daysPerWeek = days.coerceIn(1, 7))) }
    }

    fun setGoal(goal: FitnessWizard.Goal) {
        update { it.copy(answers = it.answers.copy(goal = goal)) }
    }

    fun setDuration(duration: FitnessWizard.Duration) {
        update { it.copy(answers = it.answers.copy(duration = duration)) }
    }

    fun setPlace(place: FitnessWizard.Place) {
        update { it.copy(answers = it.answers.copy(place = place)) }
    }

    fun toggleEquipment(equipment: FitnessWizard.HomeEquipment) {
        update { current ->
            val selected = current.answers.homeEquipment
            val next = if (selected.contains(equipment)) selected - equipment else selected + equipment
            val safe = next.ifEmpty { setOf(FitnessWizard.HomeEquipment.DUMBBELL) }
            current.copy(answers = current.answers.copy(homeEquipment = safe))
        }
    }

    fun next() {
        val current = _state.value
        if (current.step >= WizardUiState.LAST_STEP) return
        if (current.step + 1 == WizardUiState.LAST_STEP && !current.profileReady) return
        val nextStep = current.step + 1
        _state.value = current.copy(
            step = nextStep,
            preview = if (nextStep == WizardUiState.LAST_STEP) {
                FitnessWizard.plan(current.answers, current.profile.copy(goal = current.answers.goal.key))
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

    fun consumeGenerationFailure() {
        _state.value = _state.value.copy(generationFailed = false)
    }

    fun generate(onDone: () -> Unit) {
        val current = _state.value
        val canGenerate = !current.saving && !generationCommitted && current.isPreview && current.profileReady
        if (!canGenerate) return
        if (current.preview.isInvalid()) {
            _state.value = current.copy(generationFailed = true)
            return
        }

        val seen = mutableMapOf<String, Int>()
        val templates = current.preview.map { day ->
            val count = (seen[day.name] ?: 0) + 1
            seen[day.name] = count
            FitnessTemplate(
                name = if (count == 1) day.name else "${day.name} $count",
                subtitle = day.subtitle,
                weekday = day.weekday,
                itemsJson = FitnessPlans.encodeItems(day.items),
                builtIn = false
            )
        }

        _state.value = current.copy(saving = true, generationFailed = false)
        viewModelScope.launch {
            try {
                val createdIds = repository.createPlanBatch(templates)
                check(createdIds.size == templates.size) { "Plan batch was only partially created" }
                generationCommitted = true
                persistAncillary {
                    preferences.setFitnessPlanPrefs(FitnessWizard.encodeAnswers(current.answers))
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                _state.value = _state.value.copy(saving = false)
                throw cancelled
            } catch (_: Exception) {
                _state.value = _state.value.copy(saving = false, generationFailed = true)
                return@launch
            }

            _state.value = _state.value.copy(saving = false)
            onDone()
        }
    }

    private fun profileFrom(prefs: FitnessProfilePrefs, latestWeightKg: Float?): FitnessPlans.Profile =
        FitnessPlans.Profile(
            bodyWeightKg = prefs.bodyWeightKg ?: latestWeightKg ?: 65f,
            gender = prefs.genderKey.toFitnessGender(),
            experience = prefs.experienceKey.toFitnessExperience(),
            pushUpLevel = prefs.pushUpLevelKey.toFitnessPushUpLevel(),
            age = prefs.age ?: 28,
            experienced = prefs.experienceKey == null && prefs.experienced
        )

    private fun String?.toFitnessExperience(): FitnessPlans.Experience = when (this) {
        "beginner" -> FitnessPlans.Experience.BEGINNER
        "intermediate" -> FitnessPlans.Experience.INTERMEDIATE
        "advanced" -> FitnessPlans.Experience.ADVANCED
        // Legacy boolean is retained as the estimator's compatibility multiplier, not guessed
        // into a three-way experience value (false remains the neutral INTERMEDIATE default).
        else -> FitnessPlans.Experience.INTERMEDIATE
    }

    private fun String?.toFitnessGender(): FitnessPlans.Gender = when (this) {
        "female" -> FitnessPlans.Gender.FEMALE
        else -> FitnessPlans.Gender.MALE
    }

    private fun String?.toFitnessPushUpLevel(): FitnessPlans.PushUpLevel = when (this) {
        "0_5" -> FitnessPlans.PushUpLevel.L0_5
        "6_15" -> FitnessPlans.PushUpLevel.L6_15
        "16_30" -> FitnessPlans.PushUpLevel.L16_30
        "30_plus" -> FitnessPlans.PushUpLevel.L30_PLUS
        else -> FitnessPlans.PushUpLevel.L6_15
    }

    private fun List<FitnessWizard.PlannedDay>.isInvalid(): Boolean =
        isEmpty() || any { it.name.isBlank() || it.weekday !in 1..7 || it.items.isEmpty() }

    private suspend fun persistAncillary(save: suspend () -> Unit) {
        try {
            save()
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // The plan batch has committed; preference persistence must not invite duplicate creation.
        }
    }

    private fun update(transform: (WizardUiState) -> WizardUiState) {
        answersEdited = true
        _state.value = transform(_state.value)
    }
}
