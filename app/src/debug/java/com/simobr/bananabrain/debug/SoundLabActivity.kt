package com.simobr.bananabrain.debug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.audio.MusicPlayer
import com.simobr.bananabrain.core.audio.MusicScene
import com.simobr.bananabrain.core.audio.RingerMonitor
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.audio.SfxPlayer
import com.simobr.bananabrain.core.data.repo.SettingsRepository
import com.simobr.bananabrain.core.designsystem.component.BananaSwitch
import com.simobr.bananabrain.core.designsystem.component.SecondaryButton
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.domain.model.Settings
import com.simobr.bananabrain.core.haptics.Haptics
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Debug-only rates for sfx_peel (P05 request: 0.9 / 1.1 / 1.3). */
private val PEEL_RATES = listOf(0.9f, 1.1f, 1.3f)

/**
 * Debug only: every sound with a play button, music controls, the real Sound / Music / Haptics
 * switches, the three haptics and the ringer mode.
 * adb shell am start -n com.simobr.bananabrain/.debug.SoundLabActivity
 */
@AndroidEntryPoint
class SoundLabActivity : ComponentActivity() {
    @Inject lateinit var sfx: SfxPlayer

    @Inject lateinit var music: MusicPlayer

    @Inject lateinit var haptics: Haptics

    @Inject lateinit var settings: SettingsRepository

    @Inject lateinit var ringer: RingerMonitor

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        haptics.attach(window.decorView)
        setContent { BananaTheme { SoundLab() } }
    }

    @Composable
    private fun SoundLab() {
        val scope = rememberCoroutineScope()
        val current by settings.current.collectAsState()
        val ring by ringer.changes.collectAsState(initial = ringer.current())
        val state by music.conditions.collectAsState()
        val spacing = BananaTheme.spacing
        val type = BananaTheme.type
        fun set(transform: (Settings) -> Settings) = scope.launch { settings.update(transform) }

        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.s8),
            modifier = Modifier
                .fillMaxSize()
                .background(BananaColors.Banana)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(spacing.s16),
        ) {
            Text(stringResource(R.string.lab_title), style = type.headline, color = BananaColors.Ink)
            Text(stringResource(R.string.lab_ringer, ring.name), style = type.body, color = BananaColors.Ink)

            Section(R.string.lab_section_settings)
            SwitchRow(stringResource(R.string.lab_sound), current.sound) { on -> set { it.copy(sound = on) } }
            SwitchRow(stringResource(R.string.lab_music), current.music) { on -> set { it.copy(music = on) } }
            SwitchRow(stringResource(R.string.lab_haptics), current.haptics) { on -> set { it.copy(haptics = on) } }

            Section(R.string.lab_section_haptics)
            Button(stringResource(R.string.lab_tick)) { haptics.tick() }
            Button(stringResource(R.string.lab_double_tick)) { haptics.doubleTick() }
            Button(stringResource(R.string.lab_heavy)) { haptics.heavy() }

            Section(R.string.lab_section_music)
            Text(
                stringResource(R.string.lab_music_state, state.scene.name, state.playing.toString(), state.volume.toString(), state.focus.name),
                style = type.caption,
                color = BananaColors.KikiBrown,
            )
            Button(stringResource(R.string.lab_music_play)) { music.setScene(MusicScene.MENU) }
            Button(stringResource(R.string.lab_music_stop)) { music.setScene(MusicScene.OFF) }
            SwitchRow(stringResource(R.string.lab_music_duck), state.scene == MusicScene.BOARD) { duck ->
                music.setScene(if (duck) MusicScene.BOARD else MusicScene.MENU)
            }

            Section(R.string.lab_section_peel)
            for (rate in PEEL_RATES) {
                Button(stringResource(R.string.lab_rate, rate.toString())) { sfx.play(Sfx.PEEL, rate) }
            }

            Section(R.string.lab_section_sfx)
            for (s in Sfx.entries) {
                val loaded = stringResource(if (sfx.isLoaded(s)) R.string.lab_loaded_yes else R.string.lab_loaded_no)
                Button(stringResource(R.string.lab_loaded, s.fileName, loaded)) { sfx.play(s) }
            }
        }
    }

    @Composable
    private fun Section(title: Int) {
        Text(stringResource(title), style = BananaTheme.type.title, color = BananaColors.Ink, modifier = Modifier.padding(top = BananaTheme.spacing.s16))
    }

    @Composable
    private fun Button(label: String, onClick: () -> Unit) {
        SecondaryButton(title = label, onClick = onClick, icon = null, modifier = Modifier.fillMaxWidth())
    }

    @Composable
    private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(label, style = BananaTheme.type.body, color = BananaColors.Ink)
            BananaSwitch(checked = checked, onCheckedChange = onChange)
        }
    }
}
