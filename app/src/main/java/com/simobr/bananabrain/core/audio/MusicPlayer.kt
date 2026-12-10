package com.simobr.bananabrain.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.simobr.bananabrain.core.data.di.AppScope
import com.simobr.bananabrain.core.data.repo.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * One looping MediaPlayer for music_jungle_loop at 0.35. Observes the process lifecycle (pause on
 * ON_STOP), the Music switch, the full-screen-ad flag and audio focus (pause on loss, duck on
 * transient loss, resume when focus returns). All decisions come from [MusicConditions].
 * Every method runs on the main thread.
 */
@Singleton
class MusicPlayer @Inject constructor(
    @ApplicationContext private val context: Context,
    settings: SettingsRepository,
    @AppScope scope: CoroutineScope,
) : DefaultLifecycleObserver {

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null

    private val _conditions = MutableStateFlow(MusicConditions())
    val conditions: StateFlow<MusicConditions> = _conditions.asStateFlow()

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attributes)
        .setAcceptsDelayedFocusGain(true)
        .setWillPauseWhenDucked(false) // we duck ourselves
        .setOnAudioFocusChangeListener({ change -> onFocusChange(change) }, main)
        .build()

    init {
        scope.launch(Dispatchers.Main) {
            settings.current.map { it.music }.distinctUntilChanged().collect { on ->
                update { it.copy(musicSetting = on) }
            }
        }
    }

    /** Which music the current screen wants. */
    fun setScene(scene: MusicScene) = update { it.copy(scene = scene) }

    /** True while an 11 / 12 sting plays: music pauses, then goes on where it stopped. */
    fun setSting(playing: Boolean) = update { it.copy(sting = playing) }

    /** True while an interstitial / rewarded / app-open ad covers the screen (P12). */
    fun setFullScreenAdShowing(showing: Boolean) = update { it.copy(fullScreenAd = showing) }

    override fun onStart(owner: LifecycleOwner) = update { it.copy(foreground = true) }

    override fun onStop(owner: LifecycleOwner) = update { it.copy(foreground = false) }

    private fun onFocusChange(change: Int) = update {
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> it.copy(focus = FocusState.HELD)
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK,
            -> it.copy(focus = FocusState.TRANSIENT_LOSS)
            AudioManager.AUDIOFOCUS_LOSS -> it.copy(focus = FocusState.LOST)
            else -> it
        }
    }

    private fun update(transform: (MusicConditions) -> MusicConditions) {
        var next = transform(_conditions.value)
        // Ask for focus when music becomes wanted (also after a permanent loss: the next scene
        // change or return to the foreground asks again); give it back when it is not.
        if (next.wanted && (next.focus == FocusState.NONE || next.focus == FocusState.LOST)) {
            next = next.copy(focus = requestFocus())
        } else if (!next.wanted && next.focus != FocusState.NONE) {
            audioManager.abandonAudioFocusRequest(focusRequest)
            next = next.copy(focus = FocusState.NONE)
        }
        _conditions.value = next
        apply(next)
    }

    private fun requestFocus(): FocusState = when (audioManager.requestAudioFocus(focusRequest)) {
        AudioManager.AUDIOFOCUS_REQUEST_GRANTED -> FocusState.HELD
        // DELAYED: the GAIN callback arrives later; FAILED: try again on the next change.
        else -> FocusState.NONE
    }

    private fun apply(c: MusicConditions) {
        if (c.playing) {
            val p = player ?: create() ?: return
            p.setVolume(c.volume, c.volume)
            if (!p.isPlaying) p.start()
        } else {
            player?.takeIf { it.isPlaying }?.pause()
        }
    }

    private fun create(): MediaPlayer? = MediaPlayer.create(context, MusicTrack.resId, attributes, 0)?.apply {
        isLooping = true
        player = this
    }
}
