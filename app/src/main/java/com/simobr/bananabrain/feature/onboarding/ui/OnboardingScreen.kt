package com.simobr.bananabrain.feature.onboarding.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.component.ButtonSize
import com.simobr.bananabrain.core.designsystem.component.KikiImage
import com.simobr.bananabrain.core.designsystem.component.KikiPose
import com.simobr.bananabrain.core.designsystem.component.PageDots
import com.simobr.bananabrain.core.designsystem.component.PrimaryButton
import com.simobr.bananabrain.core.designsystem.component.SkipButton
import com.simobr.bananabrain.core.designsystem.component.SpeechBubble
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.feature.onboarding.state.OnboardingUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 01's buttons, and the bubble's pop (300 ms in: sfx_kiki_chatter). */
data class OnboardingActions(
    val onSkip: () -> Unit = {},
    val onShowMe: () -> Unit = {},
    val onBubblePop: () -> Unit = {},
)

/** 01 is page 1 of the three first-run pages (01, 02a, 02b). */
private const val PAGES = 3

/**
 * 01 Onboarding: Skip; Kiki's bubble "I can do 9. Can you?"; Kiki (taunt) 250 × 288; the headline,
 * the lab-study line; the page dots and "Show me". Kiki slides up 24 dp + fades in (400 ms
 * emphasized decelerate); the bubble scales .6 → 1 (220 ms overshoot, 300 ms in); the headline
 * fades in (200 ms). On a short screen Kiki shrinks first.
 */
@Composable
fun OnboardingScreen(state: OnboardingUiState, actions: OnboardingActions, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val spacing = BananaTheme.spacing
    val motion = BananaTheme.motion
    val pop by rememberUpdatedState(actions.onBubblePop)

    val kiki = remember { Animatable(if (motion.onboardKikiRise == 0) 1f else 0f) }
    val bubble = remember { Animatable(if (motion.onboardBubblePop == 0) 1f else motion.onboardBubbleFrom) }
    val bubbleShown = remember { Animatable(if (motion.onboardBubblePop == 0) 1f else 0f) }
    val headline = remember { Animatable(if (motion.onboardHeadlineFade == 0) 1f else 0f) }
    LaunchedEffect(Unit) {
        launch { kiki.animateTo(1f, tween(motion.onboardKikiRise, easing = BananaMotion.emphasizedDecelerate)) }
        launch { headline.animateTo(1f, tween(motion.onboardHeadlineFade)) }
        // The sound keeps the caption's 300 ms even with animations removed.
        delay(BananaMotion.ONBOARD_BUBBLE_DELAY_MS.toLong())
        pop()
        bubbleShown.snapTo(1f)
        bubble.animateTo(1f, tween(motion.onboardBubblePop, easing = BananaMotion.overshoot))
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .background(BananaColors.Banana)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = spacing.s20),
    ) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars.union(WindowInsets(top = spacing.safeTop))))
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                SkipButton(stringResource(R.string.onboarding_skip), actions.onSkip, BananaColors.Ink, sizes.onboardSkipPaddingH)
            }
            SpeechBubble(
                stringResource(R.string.onboarding_bubble, state.kikiLine),
                large = true,
                modifier = Modifier
                    .padding(top = sizes.onboardBubbleTop)
                    .graphicsLayer {
                        scaleX = bubble.value
                        scaleY = bubble.value
                        alpha = bubbleShown.value
                    },
            )
            KikiImage(
                KikiPose.Taunt,
                outfit = state.outfit,
                modifier = Modifier
                    .padding(top = sizes.onboardKikiTop)
                    .weight(1f, fill = false)
                    .sizeIn(maxWidth = sizes.onboardKikiWidth, maxHeight = sizes.onboardKikiHeight)
                    .aspectRatio(sizes.onboardKikiWidth / sizes.onboardKikiHeight)
                    .graphicsLayer {
                        alpha = kiki.value
                        translationY = sizes.onboardKikiRise.toPx() * (1f - kiki.value)
                    },
            )
            Text(
                stringResource(R.string.onboarding_title),
                style = BananaTheme.type.onboardHeadline,
                color = BananaColors.Ink,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = sizes.onboardHeadlineTop)
                    .graphicsLayer { alpha = headline.value }
                    .semantics { heading() },
            )
            Text(
                stringResource(R.string.onboarding_body),
                style = BananaTheme.type.onboardBody,
                color = BananaColors.Ink,
                modifier = Modifier.fillMaxWidth().padding(top = sizes.onboardBodyTop),
            )
        }
        val pages = stringResource(R.string.onboarding_cd_page, 1, PAGES)
        PageDots(
            count = PAGES,
            current = 0,
            modifier = Modifier
                .padding(top = spacing.s8, bottom = sizes.pageDotsBottom)
                .clearAndSetSemantics { contentDescription = pages },
        )
        PrimaryButton(
            text = stringResource(R.string.onboarding_show_me),
            onClick = actions.onShowMe,
            size = ButtonSize.Onboard,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars.union(WindowInsets(bottom = spacing.safeBottom))))
    }
}
