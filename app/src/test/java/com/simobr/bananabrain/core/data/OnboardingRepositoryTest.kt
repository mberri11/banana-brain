package com.simobr.bananabrain.core.data

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.model.RunResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZonedDateTime

/** The first-launch gate: settings DataStore "onboarded", kept by Settings writes and by Reset progress. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class OnboardingRepositoryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val env by lazy {
        DataTestEnv(tmp.root, MutableClock.at(ZonedDateTime.of(2026, 12, 11, 10, 0, 0, 0, ZoneId.of("Africa/Casablanca"))))
    }

    @After
    fun tearDown() = env.close()

    private suspend fun activeBecomes(value: Boolean) = withTimeout(5_000) { env.onboarding.onboardingActive.first { it == value } }

    @Test
    fun freshInstall_notOnboarded_onboardingActive() = runBlocking {
        assertFalse(env.onboarding.onboarded.first())
        assertTrue(env.onboarding.onboardingActive.value)
    }

    @Test
    fun finish_setsOnboarded_onboardingNoLongerActive() = runBlocking {
        env.onboarding.finish()
        assertTrue(env.onboarding.onboarded.first())
        activeBecomes(false)
        Unit
    }

    @Test
    fun replayScreen_makesOnboardingActiveAgain_untilCleared() = runBlocking {
        env.onboarding.finish()
        activeBecomes(false)
        env.onboarding.screen(shown = true)
        activeBecomes(true)
        env.onboarding.screen(shown = false)
        activeBecomes(false)
        Unit
    }

    @Test
    fun settingsWrite_keepsOnboarded() = runBlocking {
        env.onboarding.finish()
        env.settings.update { it.copy(music = false, colourBlindAssist = true) }
        assertTrue(env.onboarding.onboarded.first())
        assertFalse(env.settings.settings.first().music)
    }

    @Test
    fun resetProgress_keepsOnboarded() = runBlocking {
        env.onboarding.finish()
        env.runs.save(RunResult(Mode.ENDLESS, 9, 60_000, 0, "2026-12-11"))
        env.reset.reset()
        assertTrue(env.onboarding.onboarded.first())
        assertEquals(emptyList<RunResult>(), env.runs.results.first())
    }
}
