package com.simobr.bananabrain.feature.play.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.component.BananaTextButton
import com.simobr.bananabrain.core.designsystem.component.ButtonSize
import com.simobr.bananabrain.core.designsystem.component.KikiImage
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.designsystem.component.KikiPose
import com.simobr.bananabrain.core.designsystem.component.NewBestBadge
import com.simobr.bananabrain.core.designsystem.component.PrimaryButton
import com.simobr.bananabrain.core.designsystem.component.ScoreCard
import com.simobr.bananabrain.core.designsystem.component.SecondChanceCard
import com.simobr.bananabrain.core.designsystem.component.SecondChanceOption
import com.simobr.bananabrain.core.designsystem.component.UsedLine
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.ads.RewardedOffer
import com.simobr.bananabrain.core.ads.ui.rewardedUnavailableCaption
import com.simobr.bananabrain.feature.play.state.GameOverUi
import com.simobr.bananabrain.feature.play.state.SecondChanceUi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 11a / 11b Game over: title, Kiki (laughing, or clapping for a new best), the score card, the
 * Second chance card (or the "already used" line), Play again and Home. Motion from the caption:
 * title drops in 24 dp 300 ms, score counts up 400 ms, card slides up 250 ms after 200 ms, the
 * 11b badge pops 0 → 1 250 ms after the count-up. Sounds and haptics come from the ViewModel.
 */
@Composable
fun GameOverScreen(
    state: GameOverUi,
    outfit: KikiOutfit,
    actions: PlayActions,
    modifier: Modifier = Modifier,
    adShowing: Boolean = false,
) {
    val sizes = BananaTheme.sizes
    val spacing = BananaTheme.spacing
    val motion = BananaTheme.motion
    val type = BananaTheme.type

    val titleDrop = remember { Animatable(if (motion.gameOverTitleDrop > 0) -1f else 0f) }
    val cardRise = remember { Animatable(if (motion.secondChanceSlide > 0) 1f else 0f) }
    val badgeScale = remember { Animatable(if (motion.badgePop > 0) 0f else 1f) }
    var counted by remember { mutableStateOf(motion.scoreCountUp == 0) }
    val shownScore by animateIntAsState(
        targetValue = if (counted) state.score else 0,
        animationSpec = tween(motion.scoreCountUp, easing = BananaMotion.timer),
        label = "scoreCountUp",
    )
    LaunchedEffect(Unit) {
        launch { titleDrop.animateTo(0f, tween(motion.gameOverTitleDrop, easing = BananaMotion.emphasizedDecelerate)) }
        launch {
            delay(motion.secondChanceDelay.toLong())
            cardRise.animateTo(0f, tween(motion.secondChanceSlide, easing = BananaMotion.emphasizedDecelerate))
        }
        counted = true
        delay(motion.scoreCountUp.toLong())
        badgeScale.animateTo(1f, tween(motion.badgePop, easing = BananaMotion.overshoot))
    }

    // Top part scrolls (font scale 1.3, small phones); Play again + Home stay at the bottom.
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .background(BananaColors.Jungle)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = spacing.s20),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(sizes.gameOverGap),
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            // 32 dp top padding (or the status bar) + the 12 dp gap = the title's 12 dp margin: y 44.
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars.union(WindowInsets(top = sizes.gameOverPaddingTop))))
            Text(
                stringResource(R.string.game_over_title),
                style = type.gameOverTitle,
                color = BananaColors.Cream,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = titleDrop.value * sizes.gameOverTitleDrop.toPx()
                        alpha = 1f + titleDrop.value
                    },
            )
            KikiImage(
                if (state.newBest) KikiPose.Clapping else KikiPose.Laughing,
                outfit = outfit,
                // Spec [20,100 150x173]: at the start edge, not centred.
                modifier = Modifier
                    .align(Alignment.Start)
                    .size(sizes.gameOverKikiWidth, sizes.gameOverKikiHeight),
            )
            ScoreCard(
                label = stringResource(R.string.game_over_score),
                score = shownScore.toString(),
                best = stringResource(R.string.game_over_best, state.best, state.kikiLine),
                meta = stringResource(R.string.game_over_meta, modeName(state.mode), duration(state.durationMs)),
                badge = if (state.newBest) {
                    {
                        NewBestBadge(
                            stringResource(R.string.game_over_new_best, state.newBestPeels),
                            Modifier.graphicsLayer {
                                scaleX = badgeScale.value
                                scaleY = badgeScale.value
                            },
                        )
                    }
                } else {
                    null
                },
            )
            val slide = Modifier.graphicsLayer {
                translationY = cardRise.value * sizes.gameOverTitleDrop.toPx()
                alpha = 1f - cardRise.value
            }
            when (val chance = state.secondChance) {
                is SecondChanceUi.Offer -> SecondChanceCard(
                    title = stringResource(R.string.game_over_second_chance),
                    body = stringResource(
                        R.string.game_over_second_chance_body,
                        chance.n,
                        pluralStringResource(R.plurals.game_over_lives, chance.lives, chance.lives),
                    ),
                    peels = SecondChanceOption(
                        label = pluralStringResource(R.plurals.game_over_pay_peels, chance.cost, chance.cost),
                        onClick = actions.onSecondChancePeels,
                        enabled = chance.canPay,
                    ),
                    ad = SecondChanceOption(
                        label = stringResource(R.string.game_over_watch_ad),
                        onClick = actions.onSecondChanceWatchAd,
                        enabled = chance.ad is RewardedOffer.Ready && !adShowing,
                        subLabel = rewardedUnavailableCaption(chance.ad),
                    ),
                    modifier = slide,
                )
                SecondChanceUi.Used -> UsedLine(stringResource(R.string.game_over_second_chance_used), slide)
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(sizes.screenButtonsGap),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            PrimaryButton(
                text = stringResource(R.string.game_over_play_again),
                onClick = actions.onPlayAgain,
                size = ButtonSize.Screen,
                modifier = Modifier.fillMaxWidth(),
            )
            BananaTextButton(
                stringResource(R.string.game_over_home),
                actions.onGameOverHome,
                Modifier.fillMaxWidth(),
                color = BananaColors.Cream,
            )
        }
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars.union(WindowInsets(bottom = spacing.safeBottom))))
    }
}
