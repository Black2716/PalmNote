package com.palmnote.ui.fitness

import com.palmnote.data.datastore.FitnessProfilePrefs
import com.palmnote.data.datastore.PreferencesManager
import com.palmnote.data.db.entity.FitnessWeight
import com.palmnote.domain.repository.FitnessRepository
import com.palmnote.domain.util.FitnessPlans
import com.palmnote.domain.util.FitnessWizard
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class FitnessWizardViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() { Dispatchers.setMain(dispatcher) }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    private fun viewModel(
        repository: FitnessRepository = mockk(relaxed = true),
        preferences: PreferencesManager = mockk(relaxed = true),
        savedAnswers: String? = null,
        profilePrefs: FitnessProfilePrefs = FitnessProfilePrefs(),
        latestWeightKg: Float? = null
    ): FitnessWizardViewModel {
        every { preferences.observeFitnessPlanPrefs() } returns flowOf(savedAnswers)
        every { preferences.fitnessProfilePrefs } returns flowOf(profilePrefs)
        every { repository.observeLatestWeight() } returns flowOf(
            latestWeightKg?.let { FitnessWeight(epochDay = 1, weightKg = it) }
        )
        return FitnessWizardViewModel(repository, preferences)
    }

    @Test
    fun delayedPreferenceRestoreDoesNotOverwriteAnswersEditedDuringLoad() = runBlocking {
        val repository = mockk<FitnessRepository>(relaxed = true)
        val preferences = mockk<PreferencesManager>(relaxed = true)
        val allowRestore = CompletableDeferred<Unit>()
        every { preferences.observeFitnessPlanPrefs() } returns flow {
            allowRestore.await()
            emit(FitnessWizard.encodeAnswers(FitnessWizard.Answers(daysPerWeek = 2)))
        }
        every { preferences.fitnessProfilePrefs } returns flowOf(FitnessProfilePrefs())
        every { repository.observeLatestWeight() } returns flowOf(null)
        val viewModel = FitnessWizardViewModel(repository, preferences)

        viewModel.setDays(6)
        repeat(3) { viewModel.next() }
        assertFalse(viewModel.state.value.canNext)
        allowRestore.complete(Unit)

        assertEquals(6, viewModel.state.value.answers.daysPerWeek)
        assertTrue(viewModel.state.value.profileReady)
        assertTrue(viewModel.state.value.canNext)
        viewModel.next()
        assertEquals(WizardUiState.LAST_STEP, viewModel.state.value.step)
    }

    @Test
    fun profileUsesProfileFieldsAndWeightOverrideBeforeLatestAndDefault() {
        val profilePrefs = FitnessProfilePrefs(
            genderKey = "female",
            age = 42,
            pushUpLevelKey = "16_30",
            bodyWeightKg = 80f,
            experienced = false,
            experienceKey = "beginner"
        )
        val viewModel = viewModel(profilePrefs = profilePrefs, latestWeightKg = 65f)

        assertEquals(
            FitnessPlans.Profile(
                bodyWeightKg = 80f,
                gender = FitnessPlans.Gender.FEMALE,
                experience = FitnessPlans.Experience.BEGINNER,
                pushUpLevel = FitnessPlans.PushUpLevel.L16_30,
                age = 42
            ),
            viewModel.state.value.profile
        )
    }

    @Test
    fun latestWeightIsUsedWhenNoOverrideAndDefaultWhenNoWeightExists() {
        val withLatest = viewModel(
            profilePrefs = FitnessProfilePrefs(bodyWeightKg = null),
            latestWeightKg = 71.5f
        )
        val withoutWeight = viewModel(profilePrefs = FitnessProfilePrefs(bodyWeightKg = null))

        assertEquals(71.5f, withLatest.state.value.profile.bodyWeightKg)
        assertEquals(65f, withoutWeight.state.value.profile.bodyWeightKg)
    }

    @Test
    fun missingExperienceKeyPreservesLegacyBooleanWithoutGuessingBeginner() {
        val experienced = viewModel(profilePrefs = FitnessProfilePrefs(experienced = true)).state.value.profile
        val inexperienced = viewModel(profilePrefs = FitnessProfilePrefs(experienced = false)).state.value.profile

        assertEquals(FitnessPlans.Experience.INTERMEDIATE, experienced.experience)
        assertTrue(experienced.experienced)
        assertEquals(FitnessPlans.Experience.INTERMEDIATE, inexperienced.experience)
        assertFalse(inexperienced.experienced)
    }

    @Test
    fun navigationUsesFiveStepsAndPreviewUsesTheLoadedProfile() {
        val viewModel = viewModel(
            profilePrefs = FitnessProfilePrefs(
                genderKey = "female",
                age = 36,
                pushUpLevelKey = "30_plus",
                bodyWeightKg = 77f,
                experienceKey = "advanced"
            ),
            latestWeightKg = 69f
        )
        viewModel.setDays(5)
        viewModel.next()
        viewModel.setGoal(FitnessWizard.Goal.STRENGTH)
        viewModel.next()
        viewModel.next()
        viewModel.next()

        assertEquals(WizardUiState.LAST_STEP, viewModel.state.value.step)
        assertTrue(viewModel.state.value.isPreview)
        assertEquals(
            FitnessWizard.plan(
                viewModel.state.value.answers,
                viewModel.state.value.profile.copy(goal = FitnessWizard.Goal.STRENGTH.key)
            ),
            viewModel.state.value.preview
        )
        assertTrue(viewModel.back())
        assertEquals(3, viewModel.state.value.step)
    }

    @Test
    fun successfulGenerationPersistsOnlyPlanPreferencesAndCannotBeRepeated() = runBlocking {
        val repository = mockk<FitnessRepository>(relaxed = true)
        val preferences = mockk<PreferencesManager>(relaxed = true)
        val viewModel = viewModel(repository, preferences)
        coEvery { repository.createPlanBatch(any()) } coAnswers {
            firstArg<List<*>>().indices.map { 101L + it }
        }
        repeat(WizardUiState.LAST_STEP) { viewModel.next() }
        var completed = 0

        viewModel.generate { completed++ }
        viewModel.generate { completed++ }

        assertEquals(1, completed)
        coVerify(exactly = 1) { repository.createPlanBatch(any()) }
        coVerify(exactly = 1) { preferences.setFitnessPlanPrefs(any()) }
        coVerify(exactly = 0) { repository.setExperienced(any()) }
        coVerify(exactly = 0) { preferences.setFitnessExperienced(any()) }
        coVerify(exactly = 0) { preferences.setFitnessExperience(any()) }
        coVerify(exactly = 0) { preferences.setFitnessProfile(any()) }
    }

    @Test
    fun failedGenerationCanBeRetriedWithoutChangingProfile() = runBlocking {
        val repository = mockk<FitnessRepository>(relaxed = true)
        val preferences = mockk<PreferencesManager>(relaxed = true)
        val originalProfile = FitnessProfilePrefs(
            genderKey = "female",
            age = 51,
            pushUpLevelKey = "0_5",
            bodyWeightKg = 83f,
            experienced = true,
            experienceKey = "advanced"
        )
        val viewModel = viewModel(repository, preferences, profilePrefs = originalProfile)
        coEvery { repository.createPlanBatch(any()) } throws IllegalStateException("disk full")
        repeat(WizardUiState.LAST_STEP) { viewModel.next() }
        var completed = 0

        viewModel.generate { completed++ }

        assertFalse(viewModel.state.value.saving)
        assertTrue(viewModel.state.value.generationFailed)
        assertTrue(viewModel.state.value.preview.isNotEmpty())
        assertEquals(0, completed)
        coVerify(exactly = 0) { preferences.setFitnessPlanPrefs(any()) }
        coVerify(exactly = 0) { repository.setExperienced(any()) }
        coVerify(exactly = 0) { preferences.setFitnessExperienced(any()) }
        coVerify(exactly = 0) { preferences.setFitnessExperience(any()) }

        viewModel.consumeGenerationFailure()
        coEvery { repository.createPlanBatch(any()) } coAnswers {
            firstArg<List<*>>().indices.map { 101L + it }
        }
        viewModel.generate { completed++ }

        assertFalse(viewModel.state.value.saving)
        assertFalse(viewModel.state.value.generationFailed)
        assertEquals(1, completed)
        assertEquals(FitnessPlans.Gender.FEMALE, viewModel.state.value.profile.gender)
        coVerify(exactly = 0) { preferences.setFitnessExperienced(any()) }
        coVerify(exactly = 0) { preferences.setFitnessExperience(any()) }
    }

    @Test
    fun emptyRepositoryResultIsTreatedAsFailedGenerationWithoutProfileWrites() = runBlocking {
        val repository = mockk<FitnessRepository>(relaxed = true)
        val preferences = mockk<PreferencesManager>(relaxed = true)
        val viewModel = viewModel(repository, preferences)
        coEvery { repository.createPlanBatch(any()) } returns emptyList()
        repeat(WizardUiState.LAST_STEP) { viewModel.next() }

        viewModel.generate {}

        assertTrue(viewModel.state.value.generationFailed)
        assertFalse(viewModel.state.value.saving)
        coVerify(exactly = 0) { preferences.setFitnessPlanPrefs(any()) }
        coVerify(exactly = 0) { preferences.setFitnessExperienced(any()) }
        coVerify(exactly = 0) { preferences.setFitnessExperience(any()) }
    }
}
