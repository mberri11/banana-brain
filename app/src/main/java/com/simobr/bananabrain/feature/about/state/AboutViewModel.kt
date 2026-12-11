package com.simobr.bananabrain.feature.about.state

import androidx.lifecycle.ViewModel
import com.simobr.bananabrain.core.ads.AdGate
import com.simobr.bananabrain.core.audio.Feedback
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/** One font that ships in the APK and its licence text (assets/licences/<[asset]>). */
data class FontLicence(val asset: String)

/**
 * 21 About: everything on it is fixed copy and BuildConfig, except "Privacy & consent options"
 * (only when UMP requires it, as on 20a). Every row = tick + sfx_tap_ui.
 */
@HiltViewModel
class AboutViewModel @Inject constructor(
    private val ads: AdGate,
    private val feedback: Feedback,
) : ViewModel() {
    val privacyOptions: StateFlow<Boolean> = ads.privacyOptionsRequired

    fun onRow() = feedback.uiTap()

    fun onPrivacyOptions() {
        feedback.uiTap()
        ads.showPrivacyOptions()
    }

    companion object {
        /** The two font licences (design/fonts_licences → assets/licences). */
        const val FREDOKA_ASSET = "licences/fredoka.txt"
        const val LUCKIEST_GUY_ASSET = "licences/luckiest_guy.txt"
    }
}
