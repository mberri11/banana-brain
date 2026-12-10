package com.simobr.bananabrain.core.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import com.simobr.bananabrain.core.data.repo.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.lang.ref.WeakReference
import javax.inject.Inject
import javax.inject.Singleton

/** The three haptics of the LOGIC board. */
enum class HapticKind { TICK, DOUBLE_TICK, HEAVY }

/**
 * The one haptics service. Predefined effects only: VibrationEffect.EFFECT_TICK / DOUBLE_CLICK /
 * HEAVY_CLICK (API 29+); on API 26–28, View.performHapticFeedback with HapticFeedbackConstants
 * on the attached window. Everything is gated by Settings → Haptics.
 */
@Singleton
class Haptics @Inject constructor(
    @ApplicationContext context: Context,
    private val settings: SettingsRepository,
) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Vibrator::class.java)
    }

    private var view = WeakReference<View>(null)

    /** The activity's decor view, used below API 29. */
    fun attach(view: View) {
        this.view = WeakReference(view)
    }

    fun tick() = perform(HapticKind.TICK)
    fun doubleTick() = perform(HapticKind.DOUBLE_TICK)
    fun heavy() = perform(HapticKind.HEAVY)

    fun perform(kind: HapticKind) {
        if (!settings.current.value.haptics) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val effect = when (kind) {
                HapticKind.TICK -> VibrationEffect.EFFECT_TICK
                HapticKind.DOUBLE_TICK -> VibrationEffect.EFFECT_DOUBLE_CLICK
                HapticKind.HEAVY -> VibrationEffect.EFFECT_HEAVY_CLICK
            }
            vibrator?.takeIf { it.hasVibrator() }?.vibrate(VibrationEffect.createPredefined(effect))
        } else {
            val constant = when (kind) {
                HapticKind.TICK -> HapticFeedbackConstants.CLOCK_TICK
                HapticKind.DOUBLE_TICK -> HapticFeedbackConstants.CONTEXT_CLICK
                HapticKind.HEAVY -> HapticFeedbackConstants.LONG_PRESS
            }
            view.get()?.performHapticFeedback(constant)
        }
    }
}
