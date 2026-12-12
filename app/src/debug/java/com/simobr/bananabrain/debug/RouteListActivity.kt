package com.simobr.bananabrain.debug

import android.content.Intent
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.bananabrain.MainActivity
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.Sfx
import com.simobr.bananabrain.core.data.repo.LedgerRepository
import com.simobr.bananabrain.core.designsystem.component.ButtonSize
import com.simobr.bananabrain.core.designsystem.component.PrimaryButton
import com.simobr.bananabrain.core.designsystem.component.SecondaryButton
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.haptics.HapticKind
import com.simobr.bananabrain.core.haptics.Haptics
import com.simobr.bananabrain.shell.ShellScreens
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Debug only: every route of the shell. A tap opens the app with that route on top of Home;
 * Back walks the real back stack (Home's Back leaves MainActivity and lands here again).
 * At the top: the balance and "+10 peels" (a "debug" ledger row, [DebugPeels]) to test unlocks.
 * adb shell am start -n com.simobr.bananabrain/.debug.RouteListActivity
 */
@AndroidEntryPoint
class RouteListActivity : ComponentActivity() {

    @Inject
    lateinit var ledger: LedgerRepository

    @Inject
    lateinit var debugPeels: DebugPeels

    @Inject
    lateinit var feedback: Feedback

    @Inject
    lateinit var haptics: Haptics

    @Inject
    lateinit var debugConsent: DebugConsent

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        haptics.attach(window.decorView)
        setContent {
            BananaTheme {
                val spacing = BananaTheme.spacing
                Column(
                    verticalArrangement = Arrangement.spacedBy(spacing.s8),
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BananaColors.Banana)
                        .safeDrawingPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(spacing.s16),
                ) {
                    Text(stringResource(R.string.routes_title), style = BananaTheme.type.headline, color = BananaColors.Ink)
                    Text(stringResource(R.string.routes_hint), style = BananaTheme.type.body, color = BananaColors.Ink)
                    val balance by ledger.balance.collectAsStateWithLifecycle(initialValue = 0)
                    val scope = rememberCoroutineScope()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.s8),
                    ) {
                        Text(
                            stringResource(R.string.debug_peels_balance, balance),
                            style = BananaTheme.type.bodyL,
                            color = BananaColors.Ink,
                            modifier = Modifier.weight(1f),
                        )
                        PrimaryButton(
                            text = pluralStringResource(R.plurals.debug_peels_add, DebugPeels.AMOUNT, DebugPeels.AMOUNT),
                            onClick = {
                                scope.launch { debugPeels.add() }
                                feedback.event(sound = Sfx.PEELS_EARNED, haptic = HapticKind.DOUBLE_TICK)
                            },
                            size = ButtonSize.Small,
                        )
                    }
                    // UMP debug: EEA geography (off = normal runs), and reset consent. Applies at the next start.
                    var eea by remember { mutableStateOf(debugConsent.eea) }
                    SecondaryButton(
                        title = stringResource(R.string.debug_consent_eea),
                        subLabel = stringResource(if (eea) R.string.debug_on else R.string.debug_off),
                        onClick = {
                            eea = !eea
                            debugConsent.eea = eea
                            feedback.uiTap()
                        },
                        icon = null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SecondaryButton(
                        title = stringResource(R.string.debug_consent_reset),
                        subLabel = stringResource(R.string.debug_consent_reset_sub),
                        onClick = {
                            debugConsent.resetConsent()
                            feedback.uiTap()
                        },
                        icon = null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    for (entry in ShellScreens.all) {
                        SecondaryButton(
                            title = stringResource(R.string.routes_row, entry.id, stringResource(entry.title)),
                            onClick = {
                                startActivity(
                                    Intent(this@RouteListActivity, MainActivity::class.java)
                                        .putExtra(MainActivity.EXTRA_OPEN_SCREEN, entry.key),
                                )
                            },
                            icon = null,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}
