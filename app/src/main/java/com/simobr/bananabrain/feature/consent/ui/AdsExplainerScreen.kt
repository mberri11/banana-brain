package com.simobr.bananabrain.feature.consent.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.component.ButtonSize
import com.simobr.bananabrain.core.designsystem.component.ExplainerRow
import com.simobr.bananabrain.core.designsystem.component.KikiImage
import com.simobr.bananabrain.core.designsystem.component.KikiPose
import com.simobr.bananabrain.core.designsystem.component.PrimaryButton
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.feature.consent.state.AdsExplainerUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ROWS = listOf(
    R.drawable.ic_ad to R.string.explainer_row_free,
    R.drawable.ic_hint to R.string.explainer_row_tap,
    R.drawable.ic_shield to R.string.explainer_row_never,
)

/**
 * 03 Ads explainer, before consent: Kiki (idle, equipped look) 150 × 173; "Free to play. Paid
 * for by ads."; three rows (video / tap / shield); Continue. Rows fade + rise 12 dp, 200 ms
 * standard, 60 ms apart. The text scrolls on a short screen or at a large font; Continue stays.
 * 04 is Google's form drawn over this screen: nothing of ours covers or restyles it.
 */
@Composable
fun AdsExplainerScreen(state: AdsExplainerUiState, onContinue: () -> Unit, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val spacing = BananaTheme.spacing
    val motion = BananaTheme.motion
    val rows = remember { ROWS.map { Animatable(if (motion.explainerRowIn == 0) 1f else 0f) } }
    LaunchedEffect(Unit) {
        rows.forEach { row ->
            launch { row.animateTo(1f, tween(motion.explainerRowIn, easing = BananaMotion.standard)) }
            delay(motion.explainerRowStagger.toLong())
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BananaColors.Cream)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = spacing.s20),
    ) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars.union(WindowInsets(top = spacing.safeTop))))
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            KikiImage(KikiPose.Idle, outfit = state.outfit, modifier = Modifier.size(sizes.explainerKikiWidth, sizes.explainerKikiHeight))
            Text(
                stringResource(R.string.explainer_title),
                style = BananaTheme.type.explainerTitle,
                color = BananaColors.Ink,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = sizes.explainerTitleTop)
                    .semantics { heading() },
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(sizes.explainerRowGap),
                modifier = Modifier.padding(top = sizes.explainerRowsTop, bottom = spacing.s16),
            ) {
                ROWS.forEachIndexed { i, (icon, text) ->
                    val shown = rows[i]
                    ExplainerRow(
                        icon,
                        stringResource(text),
                        Modifier.graphicsLayer {
                            alpha = shown.value
                            translationY = sizes.explainerRowRise.toPx() * (1f - shown.value)
                        },
                    )
                }
            }
        }
        PrimaryButton(
            text = stringResource(R.string.explainer_continue),
            onClick = onContinue,
            enabled = !state.busy,
            size = ButtonSize.Onboard,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars.union(WindowInsets(bottom = spacing.safeBottom))))
    }
}

/** Until the first read: the screen's background, nothing else. */
@Composable
internal fun AdsExplainerBlank() = Box(Modifier.fillMaxSize().background(BananaColors.Cream))
