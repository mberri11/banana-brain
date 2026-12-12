package com.simobr.bananabrain

import android.animation.ValueAnimator
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.simobr.bananabrain.core.ads.admob.AdMobSdk
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion
import com.simobr.bananabrain.core.haptics.Haptics
import com.simobr.bananabrain.shell.Routes
import com.simobr.bananabrain.shell.ShellViewModel
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var feedback: Feedback

    @Inject
    lateinit var haptics: Haptics

    @Inject
    lateinit var ads: AdMobSdk

    private val shell: ShellViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        // Transparent bars with dark icons: the app draws its own token background behind both.
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // No system scrim on the 3-button navigation bar (the cream strip of P02).
            window.isNavigationBarContrastEnforced = false
        }

        // 00: keep the splash until the settings DataStore (settings + onboarded) is read once.
        splash.setKeepOnScreenCondition { shell.startRoute.value == null }
        splash.setOnExitAnimationListener { provider ->
            val motion = BananaMotion(reduced = !ValueAnimator.areAnimatorsEnabled())
            provider.iconView.animate()
                .scaleX(motion.splashExitScale)
                .scaleY(motion.splashExitScale)
                .alpha(0f)
                .setDuration(motion.splashExit.toLong())
                .setInterpolator { BananaMotion.emphasizedAccelerate.transform(it) }
                .withEndAction { provider.remove() }
                .start()
        }

        haptics.attach(window.decorView)
        ads.attach(this)
        // Every start of an onboarded player requests consent info again (04 if it became
        // required). The first launch asks only from 03 Continue: no SDK call before that.
        if (savedInstanceState == null) {
            lifecycleScope.launch {
                if (shell.startRoute.filterNotNull().first() == Routes.Home) ads.onStartup()
            }
        }
        val openScreen = if (BuildConfig.DEBUG) intent.getStringExtra(EXTRA_OPEN_SCREEN) else null
        setContent {
            val start by shell.startRoute.collectAsState()
            BananaBrainRoot(feedback = feedback, leaveApp = { finish() }, startRoute = start, openScreenKey = openScreen)
        }
    }

    override fun onDestroy() {
        ads.detach(this)
        super.onDestroy()
    }

    companion object {
        /** Debug builds only: a ShellScreens key to open on top of Home. */
        const val EXTRA_OPEN_SCREEN = "bananabrain.open_screen"
    }
}
