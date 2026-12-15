package com.palmnote.ui.fitness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.palmnote.data.datastore.FitnessProfilePrefs
import com.palmnote.data.datastore.PreferencesManager
import com.palmnote.domain.repository.FitnessRepository
import com.palmnote.domain.util.FitnessPlans
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** 健身画像设置页的状态。 */
data class FitnessProfileUiState(
    val gender: FitnessPlans.Gender = FitnessPlans.Gender.MALE,
    val age: Int = 28,
    val pushUpLevel: FitnessPlans.PushUpLevel = FitnessPlans.PushUpLevel.L6_15,
    val experience: FitnessPlans.Experience = FitnessPlans.Experience.INTERMEDIATE,
    /** 最近一次体重记录；null = 还没记过。 */
    val latestWeightKg: Float? = null,
    /** 手动覆盖的体重；null = 跟随记录。 */
    val overrideWeightKg: Float? = null,
    /** 用当前设置估算出的卧推起始重量，作为"这套设置意味着什么"的直观反馈。 */
    val sampleBenchKg: Float = 0f,
    val ready: Boolean = false
) {
    /** 实际参与估算的体重。 */
    val effectiveWeightKg: Float get() = overrideWeightKg ?: latestWeightKg ?: 65f
}

internal fun profileExperience(experienceKey: String?, legacyExperienced: Boolean): FitnessPlans.Experience =
    when (experienceKey) {
        "beginner" -> FitnessPlans.Experience.BEGINNER
        "intermediate" -> FitnessPlans.Experience.INTERMEDIATE
        "advanced" -> FitnessPlans.Experience.ADVANCED
        else -> if (legacyExperienced) FitnessPlans.Experience.ADVANCED else FitnessPlans.Experience.INTERMEDIATE
    }
/**
 * 健身画像设置。
 *
 * 与原版 `pages/profile` 同职责：把性别/年龄/体重/经验/俯卧撑一次性设好，
 * 之后估算起始重量与向导默认值都从这里取。
 *
 * 为什么单独成页而不是塞进向导：这些信息**变化很慢**（半年才变一次），
 * 而向导是每次建计划都会走一遍的高频流程。把慢变的设置塞进高频流程，
 * 等于每次都让人重答一遍已经答过的问题。
 */
@HiltViewModel
class FitnessProfileViewModel @Inject constructor(
    private val preferences: PreferencesManager,
    private val repository: FitnessRepository
) : ViewModel() {

    /** 本地的即时编辑状态（避免每点一下就等 DataStore 往返）。 */
    private val editing = MutableStateFlow<FitnessProfilePrefs?>(null)

    val state: StateFlow<FitnessProfileUiState> = combine(
        preferences.fitnessProfilePrefs,
        editing,
        repository.observeWeights()
    ) { stored, local, weights ->
        val prefs = local ?: stored
        val latest = weights.maxByOrNull { it.epochDay }?.weightKg
        val gender = when (prefs.genderKey) {
            "female" -> FitnessPlans.Gender.FEMALE
            "male" -> FitnessPlans.Gender.MALE
            else -> FitnessPlans.Gender.MALE
        }
        val experience = profileExperience(prefs.experienceKey, prefs.experienced)

        val pushUp = when (prefs.pushUpLevelKey) {
            "0_5" -> FitnessPlans.PushUpLevel.L0_5
            "6_15" -> FitnessPlans.PushUpLevel.L6_15
            "16_30" -> FitnessPlans.PushUpLevel.L16_30
            "30_plus" -> FitnessPlans.PushUpLevel.L30_PLUS
            else -> FitnessPlans.PushUpLevel.L6_15
        }
        val effectiveWeight = prefs.bodyWeightKg ?: latest ?: 65f
        val sample = FitnessPlans.estimateWeight(
            SAMPLE_EXERCISE_ID,
            FitnessPlans.Profile(
                bodyWeightKg = effectiveWeight,
                gender = gender,
                experience = experience,
                pushUpLevel = pushUp,
                age = prefs.age ?: 28
            )
        )
        FitnessProfileUiState(
            gender = gender,
            age = prefs.age ?: 28,
            pushUpLevel = pushUp,
            experience = experience,
            latestWeightKg = latest,
            overrideWeightKg = prefs.bodyWeightKg,
            sampleBenchKg = sample,
            ready = true
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FitnessProfileUiState())

    fun setGender(gender: FitnessPlans.Gender) = patch(
        genderKey = if (gender == FitnessPlans.Gender.FEMALE) "female" else "male"
    )

    // 原版 EDIT_FIELDS.age 是 min:10 / max:95；此处原为 14..90，属我们自己收紧的范围，已对齐。
    fun setAge(age: Int) = patch(age = age.coerceIn(10, 95))

    fun setPushUpLevel(level: FitnessPlans.PushUpLevel) = patch(
        pushUpLevelKey = when (level) {
            FitnessPlans.PushUpLevel.L0_5 -> "0_5"
            FitnessPlans.PushUpLevel.L6_15 -> "6_15"
            FitnessPlans.PushUpLevel.L16_30 -> "16_30"
            FitnessPlans.PushUpLevel.L30_PLUS -> "30_plus"
        }
    )

    fun setExperience(experience: FitnessPlans.Experience) {
        viewModelScope.launch {
            val key = when (experience) {
                FitnessPlans.Experience.BEGINNER -> "beginner"
                FitnessPlans.Experience.INTERMEDIATE -> "intermediate"
                FitnessPlans.Experience.ADVANCED -> "advanced"
            }
            preferences.setFitnessExperience(key)
        }
    }

    fun setOverrideWeight(weightKg: Float?) {
        patch(bodyWeightKg = weightKg)
    }

    /**
     * 合并式更新。
     *
     * 只把**本次改动的那一个字段**写进 DataStore，其余沿用已存值 ——
     * 否则每点一下都会把整个画像重写一遍，多设备/多入口时容易互相覆盖。
     */
    private fun patch(
        genderKey: String? = null,
        age: Int? = null,
        pushUpLevelKey: String? = null,
        bodyWeightKg: Float? = null
    ) {
        viewModelScope.launch {
            val current = editing.value ?: preferences.fitnessProfilePrefs.first()
            val merged = FitnessProfilePrefs(
                genderKey = genderKey ?: current.genderKey,
                age = age ?: current.age,
                pushUpLevelKey = pushUpLevelKey ?: current.pushUpLevelKey,
                bodyWeightKg = bodyWeightKg ?: current.bodyWeightKg,
                experienced = current.experienced,
                experienceKey = current.experienceKey
            )
            editing.value = merged
            preferences.setFitnessProfile(merged)
        }
    }

    private companion object {
        /** 用杠铃平板卧推做"这套设置意味着什么"的示例。 */
        const val SAMPLE_EXERCISE_ID = "0025"
    }
}
