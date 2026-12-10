package com.simobr.bananabrain.feature.play.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.component.Burst
import com.simobr.bananabrain.core.designsystem.component.ButtonSize
import com.simobr.bananabrain.core.designsystem.component.ButtonTone
import com.simobr.bananabrain.core.designsystem.component.KikiDropsArt
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.designsystem.component.PrimaryButton
import com.simobr.bananabrain.core.designsystem.component.RewardPill
import com.simobr.bananabrain.core.designsystem.component.ShareCard
import com.simobr.bananabrain.core.designsystem.component.ShareCardText
import com.simobr.bananabrain.core.designsystem.component.VsNumbers
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.core.share.OffscreenCapture
import com.simobr.bananabrain.core.share.ShareCardExport
import com.simobr.bananabrain.feature.play.state.KikiDropsUi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

/**
 * 12 Kiki drops his banana, over the frozen board. Caption motion: freeze 150 ms → white flash
 * 80 ms → burst turns (12 s a turn) · Kiki springs up 300 ms overshoot · the banana falls 280 dp
 * 900 ms (emphasized accelerate) and bounces once 200 ms · "10" slams 2 → 1, 250 ms overshoot,
 * at 500 ms. Share renders the 13a card off-screen and opens the Sharesheet.
 */
@Composable
fun KikiDropsScreen(
    state: KikiDropsUi,
    outfit: KikiOutfit,
    actions: PlayActions,
    modifier: Modifier = Modifier,
) {
    val sizes = BananaTheme.sizes
    val spacing = BananaTheme.spacing
    val motion = BananaTheme.motion
    val type = BananaTheme.type

    val shown = remember { Animatable(if (motion.kikiDropsFreeze > 0) 0f else 1f) }
    val flash = remember { Animatable(0f) }
    val kikiScale = remember { Animatable(if (motion.kikiSpring > 0) 0f else 1f) }
    val bananaFall = remember { Animatable(if (motion.bananaFall > 0) -1f else 0f) }
    val bananaBounce = remember { Animatable(0f) }
    val slam = remember { Animatable(if (motion.slam > 0) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (motion.kikiDropsFreeze > 0) {
            delay(motion.kikiDropsFreeze.toLong())
            flash.snapTo(1f)
            shown.snapTo(1f)
            flash.animateTo(0f, tween(motion.kikiDropsFlash))
        }
        launch { kikiScale.animateTo(1f, tween(motion.kikiSpring, easing = BananaMotion.overshoot)) }
        launch {
            delay(motion.slamAt.toLong())
            slam.animateTo(1f, tween(motion.slam, easing = BananaMotion.overshoot))
        }
        bananaFall.animateTo(0f, tween(motion.bananaFall, easing = BananaMotion.emphasizedAccelerate))
        if (motion.bananaBounce > 0) {
            bananaBounce.animateTo(1f, tween(motion.bananaBounce / 2, easing = BananaMotion.emphasizedDecelerate))
            bananaBounce.animateTo(0f, tween(motion.bananaBounce / 2, easing = BananaMotion.emphasizedAccelerate))
        }
    }

    val density = LocalDensity.current
    val fallPx = with(density) { sizes.bananaFall.toPx() }
    val bouncePx = with(density) { sizes.bananaBounce.toPx() }
    val share = rememberShareCard(state, outfit)
    val noRipple = remember { MutableInteractionSource() }
    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer { alpha = shown.value }
            .background(BananaColors.Banana)
            .clipToBounds()
            // The board below takes no taps while 12 is up.
            .clickable(interactionSource = noRipple, indication = null) {},
    ) {
        Burst(x = sizes.burstX, y = sizes.burstY)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = spacing.s20),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(sizes.kikiDropsGap),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                // 40 dp top padding (or the status bar) + the 8 dp gap = the title's 8 dp margin: y 48.
                Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars.union(WindowInsets(top = sizes.kikiDropsPaddingTop))))
                Text(
                    stringResource(R.string.kiki_drops_title),
                    style = type.kikiDropsTitle,
                    color = BananaColors.Ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                KikiDropsArt(
                    outfit = outfit,
                    contentDescription = stringResource(R.string.kiki_drops_cd_kiki),
                    kikiScale = { kikiScale.value },
                    bananaY = { bananaFall.value * fallPx - bananaBounce.value * bouncePx },
                    // Spec [20,104 250x288]: at the start edge, not centred.
                    modifier = Modifier
                        .align(Alignment.Start)
                        .size(sizes.kikiDropsKikiWidth, sizes.kikiDropsKikiHeight),
                )
                VsNumbers(
                    you = state.you.toString(),
                    kiki = state.kiki.toString(),
                    vs = stringResource(R.string.kiki_drops_vs),
                    numberStyle = type.displayXl,
                    vsStyle = type.vsWord,
                    gap = sizes.vsGap,
                    vsBottom = sizes.vsWordBottom,
                    youLabel = stringResource(R.string.kiki_drops_you),
                    kikiLabel = stringResource(R.string.kiki_drops_kiki),
                    youModifier = Modifier.graphicsLayer {
                        val t = slam.value
                        val s = motion.slamFrom + (1f - motion.slamFrom) * t
                        scaleX = s
                        scaleY = s
                        alpha = if (t > 0f) 1f else 0f
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                RewardPill(
                    amount = stringResource(R.string.kiki_drops_reward, state.reward),
                    text = stringResource(R.string.kiki_drops_first_win, modeName(state.mode)),
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(sizes.kikiDropsButtonsGap),
                modifier = Modifier.fillMaxWidth(),
            ) {
                PrimaryButton(
                    text = stringResource(R.string.kiki_drops_share),
                    onClick = share,
                    size = ButtonSize.Share,
                    icon = R.drawable.ic_share,
                    modifier = Modifier.fillMaxWidth(),
                )
                PrimaryButton(
                    text = stringResource(R.string.kiki_drops_keep_going),
                    onClick = actions.onKeepGoing,
                    size = ButtonSize.Compact,
                    tone = ButtonTone.Cream,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars.union(WindowInsets(bottom = spacing.safeBottom))))
        }
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = flash.value }
                .background(BananaColors.White),
        )
    }
}

/**
 * The 13a card for this win, drawn off-screen into a graphics layer when Share is tapped, saved
 * as a PNG in cacheDir/share/ and handed to the Android Sharesheet with its text.
 */
@Composable
private fun rememberShareCard(state: KikiDropsUi, outfit: KikiOutfit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    var capturing by remember { mutableStateOf(false) }
    val text = shareCardText(state)
    val message = stringResource(R.string.share_card_text, state.you, state.kiki)
    if (capturing) OffscreenCapture(layer) { ShareCard(text, outfit) }
    LaunchedEffect(capturing) {
        if (!capturing) return@LaunchedEffect
        withFrameNanos { } // the card is recorded in this frame's draw pass
        withFrameNanos { }
        val image = layer.toImageBitmap()
        scope.launch {
            val uri = ShareCardExport.save(context, image, ShareCardExport.fileName(state.mode.key, state.date))
            context.startActivity(ShareCardExport.chooser(uri, message))
        }
        capturing = false
    }
    return { capturing = true }
}

/** The 13a words for this win: "I beat Kiki", "10 vs 9", "Endless · 29 Nov 2026", the footer. */
@Composable
fun shareCardText(state: KikiDropsUi): ShareCardText {
    val locale = LocalConfiguration.current.locales[0]
    val pattern = stringResource(R.string.share_card_date_pattern)
    val date = remember(pattern, locale, state.date) { DateTimeFormatter.ofPattern(pattern, locale).format(state.date) }
    return ShareCardText(
        title = stringResource(R.string.share_card_title),
        you = state.you.toString(),
        vs = stringResource(R.string.kiki_drops_vs),
        kiki = state.kiki.toString(),
        meta = stringResource(R.string.share_card_meta, modeName(state.mode), date),
        appName = stringResource(R.string.app_name),
        tagline = stringResource(R.string.share_card_tagline),
    )
}
