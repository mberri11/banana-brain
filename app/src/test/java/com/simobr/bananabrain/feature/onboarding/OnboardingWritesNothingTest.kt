package com.simobr.bananabrain.feature.onboarding

import androidx.lifecycle.SavedStateHandle
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.data.repo.OnboardingRepository
import com.simobr.bananabrain.core.data.repo.SettingsRepository
import com.simobr.bananabrain.core.data.repo.UnlocksRepository
import com.simobr.bananabrain.core.domain.rules.GameRules
import com.simobr.bananabrain.feature.onboarding.state.OnboardingViewModel
import com.simobr.bananabrain.feature.onboarding.state.TutorialNextViewModel
import com.simobr.bananabrain.feature.onboarding.state.TutorialTapOneViewModel
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 01 / 02a / 02b never write Room (runs, stats, peels, records, Kiki, daily) and never touch ads:
 * their ViewModels can only reach the onboarded flag, read-only settings / outfit, rules and sound.
 */
class OnboardingWritesNothingTest {

    private val allowed = setOf(
        SavedStateHandle::class.java,
        OnboardingRepository::class.java,
        SettingsRepository::class.java,
        UnlocksRepository::class.java,
        GameRules::class.java,
        Feedback::class.java,
    )

    @Test
    fun viewModels_takeNoRoomOrAdDependency() {
        for (vm in listOf(OnboardingViewModel::class.java, TutorialTapOneViewModel::class.java, TutorialNextViewModel::class.java)) {
            val params = vm.constructors.single().parameterTypes.toSet()
            assertTrue("${vm.simpleName} takes ${params - allowed}", allowed.containsAll(params))
        }
    }
}
