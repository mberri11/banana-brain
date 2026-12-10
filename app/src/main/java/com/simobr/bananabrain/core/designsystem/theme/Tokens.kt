package com.simobr.bananabrain.core.designsystem.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Tokens from design/TOKENS.md (Tokens board) plus the exact component numbers of the
 * Components board (design/source, BB System). UI code takes every dp, radius, duration and
 * alpha from here; nothing is typed inline in a composable.
 */

/** Spacing scale (dp): 4 8 12 16 20 24 32 48. Screen padding 16–20. */
@Immutable
object BananaSpacing {
    val s4: Dp = 4.dp
    val s8: Dp = 8.dp
    val s12: Dp = 12.dp
    val s16: Dp = 16.dp
    val s20: Dp = 20.dp
    val s24: Dp = 24.dp
    val s32: Dp = 32.dp
    val s48: Dp = 48.dp

    /** Safe zones: nothing tappable in the top 32 dp or the bottom 24 dp. */
    val safeTop: Dp = 32.dp
    val safeBottom: Dp = 24.dp

    /** Minimum touch target. */
    val touchMin: Dp = 48.dp
}

/** Corner radii (dp). Token names follow the Tokens board; the rest are Components-board values. */
@Immutable
object BananaRadii {
    val snackbar: Dp = 8.dp
    val chip: Dp = 12.dp
    val smallButton: Dp = 16.dp
    val card: Dp = 20.dp
    val button: Dp = 22.dp
    val peel: Dp = 24.dp
    val sheet: Dp = 28.dp

    // Components board
    val pill: Dp = 10.dp           // outfit price / Wear pill, ad placeholder
    val tileOutline: Dp = 14.dp    // missed tile dashed outline
    val outfitCard: Dp = 18.dp
    val handle: Dp = 2.dp          // sheet drag handle
    val statusPill: Dp = 18.dp     // play status pills (06–09, 23g/h)
    val infoRow: Dp = 14.dp        // 10 "Kiki stops eating…" row
}

/** Elevation is a solid ink offset, never a blur (TOKENS.md Elevation). */
@Immutable
object BananaElevation {
    /** Disabled / inactive surfaces lose their offset ("box-shadow: 0 0px 0" on the board). */
    val flat: Dp = 0.dp
    /** chunky: solid ink offset y 5 dp (buttons, cards). */
    val chunky: Dp = 5.dp
    /** chunky pressed: y 1 dp + translateY 4 dp. */
    val chunkyPressed: Dp = 1.dp
    val chunkyPressedTranslate: Dp = 4.dp
    /** small: y 4 dp (inner buttons). */
    val small: Dp = 4.dp
}

/**
 * Display text with an ink outline and a solid ink drop shadow (CSS `-webkit-text-stroke` +
 * `text-shadow: 0 y 0`, no blur). The stroke is centred on the glyph edge and drawn over the fill.
 */
@Immutable
data class TextOutline(val stroke: Dp, val shadowY: Dp)

/** Outlined display text styles from design/source (BB Screens B–C). */
@Immutable
object BananaTextOutlines {
    /** 08 "8 cleared!": -webkit-text-stroke 2px #2A1708; text-shadow 0 4px 0 #2A1708. */
    val celebrate: TextOutline = TextOutline(stroke = 2.dp, shadowY = 4.dp)
    /** 11 / 15 big numbers: -webkit-text-stroke 3px #2A1708; text-shadow 0 6px 0 #2A1708. */
    val bigNumber: TextOutline = TextOutline(stroke = 3.dp, shadowY = 6.dp)
}

/** Ink outlines: 2–3 dp on all surfaces; 4 dp marks the equipped outfit. */
@Immutable
object BananaBorders {
    val thin: Dp = 2.dp
    val thick: Dp = 3.dp
    val heavy: Dp = 4.dp
}

/** Alphas used by the design (rgba() values and opacity on the boards). */
@Immutable
object BananaAlpha {
    /** scrim: ink @ 55 % (sheets, dialogs). */
    const val scrim = 0.55f
    /** scrim over play: ink @ 70 %. */
    const val scrimOverPlay = 0.70f
    /** icon button on green: cream fill @ 12 %, cream border @ 50 %. */
    const val onGreenFill = 0.12f
    const val onGreenBorder = 0.5f
    /** locked mode chip: cream @ 55 %. */
    const val lockedChipFill = 0.55f
    /** power-up used / disabled: cream @ 25 %, whole bar @ 75 %. */
    const val powerUpInactiveFill = 0.25f
    const val powerUpInactive = 0.75f
    /** timer track: black @ 28 %. */
    const val timerTrack = 0.28f

    /** Play field: cream 7 % (specs 06–10 "[20,216 320x448] bg=rgba(255, 248, 225, 0.07)"). */
    const val playField = 0.07f

    /** "Tap 1 to start" pill pulse: alpha 1 → .6 (06 caption). */
    const val pillPulseLow = 0.6f
    /** peeled tile: 60 %. */
    const val peeledTile = 0.6f
    /** missed life outline: cream @ 60 % (drawn in life_off). Can't-afford outfit card: 70 %. */
    const val cantAffordCard = 0.7f
    /** sheet drag handle: ink @ 45 %. */
    const val sheetHandle = 0.45f
    /** ad placeholder stripes: pink @ 12 % / 4 %. */
    const val adStripeStrong = 0.12f
    const val adStripeWeak = 0.04f
}

/** Motion tokens. "Remove animations" (system animator scale 0) makes every duration 0. */
@Immutable
data class BananaMotion(val reduced: Boolean = false) {
    val press: Int get() = d(90)
    val shortMin: Int get() = d(120)
    val short: Int get() = d(150)
    val mediumMin: Int get() = d(200)
    val medium: Int get() = d(250)
    val longMin: Int get() = d(300)
    val long: Int get() = d(400)
    val celebrateMin: Int get() = d(600)
    val celebrate: Int get() = d(900)

    /** Loading spinner: one full turn, linear ([spinner] easing). Simo, P02 review. */
    val spinnerTurn: Int get() = d(900)

    /** 00 splash exit: icon scale 1 → [splashExitScale] + alpha 1 → 0, emphasized accelerate. */
    val splashExit: Int get() = d(220)
    val splashExitScale: Float get() = 1.15f

    // ---- Play screens: numbers from the 06–10, 23d, 23g captions ----
    /** 06 board deal: scale 0 → 1 + rotate to the fixed angle, 240 ms overshoot, 25 ms stagger. */
    val deal: Int get() = d(240)
    val dealStagger: Int get() = d(25)

    /** 06 "Tap 1 to start" pill pulse loop (0 = no loop when motion is reduced). */
    val pillPulse: Int get() = d(1200)

    /** 07 peel: flaps 220 ms, sticker pop .8 → 1 120 ms, then alpha → 60 % 160 ms. */
    val peelFlaps: Int get() = d(PEEL_FLAPS_MS)
    val stickerPop: Int get() = d(120)
    val peelFade: Int get() = d(160)
    val stickerPopFrom: Float get() = 0.8f

    /** 08 level clear: title .6 → 1.1 → 1 300 ms; leaves fall 40 dp 600 ms; board fades 150 ms at 450 ms. */
    val clearTitle: Int get() = d(300)
    val clearTitleFrom: Float get() = 0.6f
    val leavesFall: Int get() = d(600)
    val boardFadeOut: Int get() = d(150)
    val boardFadeDelay: Int get() = d(450)

    /** 09 wrong tap: squash 120 ms, shake ±6 dp × 3 300 ms, life drops 24 dp 400 ms, reveal fade 150 ms. */
    val splatSquash: Int get() = d(120)
    val splatShake: Int get() = d(300)
    val lifeDrop: Int get() = d(400)
    val revealFade: Int get() = d(150)
    val splatSquashY: Float get() = 0.4f
    val splatSquashX: Float get() = 1.3f
    val splatShakeCount: Int get() = 3

    /** 10 sheet: rises 300 ms, scrim 150 ms, drops 200 ms. */
    val sheetRise: Int get() = d(300)
    val sheetScrim: Int get() = d(150)
    val sheetDrop: Int get() = d(200)

    /** 23g Blitz: stickers flip to hidden 120 ms, all at once. */
    val blitzFlip: Int get() = d(120)

    /** 10: on use, stickers show 0.8 s, fade in 100 ms / out 150 ms. */
    val stealRevealIn: Int get() = d(100)
    val stealRevealOut: Int get() = d(150)

    /**
     * 07 peel step 1 (23i tile 4): the tapped banana holds its sticker on the closed art for the
     * 220 ms the flaps take, then the art swaps to the open flaps. A state, so it is held even
     * when motion is reduced (P06: peels still show their states, without the motion).
     */
    val peelFlapsHold: Int get() = PEEL_FLAPS_MS

    /**
     * 07 Kiki chewing on the single eating frame: 120 ms per frame below 25 % (caption "chews
     * faster (frame swap 120 ms)"), 2× that otherwise. 0 = no chewing (reduced motion).
     */
    val kikiChew: Int get() = d(KIKI_CHEW_FAST_MS * 2)
    val kikiChewFast: Int get() = d(KIKI_CHEW_FAST_MS)

    private fun d(ms: Int) = if (reduced) 0 else ms

    companion object {
        private const val PEEL_FLAPS_MS = 220
        private const val KIKI_CHEW_FAST_MS = 120

        /** The chew "frame": the eating art squashed to 95 % from its feet (no second frame exists). */
        const val kikiChewSquash: Float = 0.95f

        val standard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
        val emphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
        val emphasizedAccelerate: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
        val overshoot: Easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
        val timer: Easing = LinearEasing
        val spinner: Easing = LinearEasing

        /** Pressed tile scale (Components board: "pressed (scale .92)"). */
        const val tilePressedScale = 0.92f
    }
}

/** Component sizes and insets, exactly as on the Components board. */
@Immutable
object BananaSizes {
    // Icons
    val icon: Dp = 24.dp
    val iconAd: Dp = 26.dp
    val iconPowerUpAd: Dp = 22.dp
    val iconSmall: Dp = 18.dp
    val iconSwitch: Dp = 16.dp
    val iconSegment: Dp = 14.dp

    // Primary / secondary / text buttons
    val primaryButtonMinHeight: Dp = 72.dp
    val secondaryButtonMinHeight: Dp = 60.dp
    val textButtonMinHeight: Dp = 48.dp
    val buttonPaddingH: Dp = 16.dp
    val buttonGap: Dp = 10.dp
    val buttonLabelGap: Dp = 2.dp
    val textButtonPaddingH: Dp = 12.dp
    val spinner: Dp = 22.dp
    val spinnerStroke: Dp = 3.dp
    /** Luckiest Guy sits high: 2 dp optical offset down (TOKENS.md type note). */
    val luckiestOpticalOffset: Dp = 2.dp

    // Icon button + peels chip
    val iconButton: Dp = 48.dp
    val peelsChipPaddingStart: Dp = 8.dp
    val peelsChipPaddingEnd: Dp = 14.dp
    val peelsChipGap: Dp = 6.dp
    val peelCoinChip: Dp = 28.dp
    val peelCoinPill: Dp = 20.dp
    val peelCoinOutfit: Dp = 18.dp

    // Mode chip
    val modeChipHeight: Dp = 40.dp
    val modeChipPaddingStart: Dp = 10.dp
    val modeChipPaddingEnd: Dp = 12.dp
    val modeChipGap: Dp = 6.dp

    // Banana tile (56 dp art, 28 dp sticker)
    val tile: Dp = 56.dp
    val stickerSize: Dp = 28.dp
    val stickerX: Dp = 14.dp
    val stickerY: Dp = 23.dp
    val stickerCbY: Dp = 18.dp
    val stickerCbHeight: Dp = 38.dp
    val stickerTextTop: Dp = 3.dp
    val stickerCbGap: Dp = 1.dp
    val cbShapeWidth: Dp = 14.dp
    val cbShapeHeight: Dp = 9.dp

    // Lives
    val lifeWidth: Dp = 30.dp
    val lifeHeight: Dp = 24.dp
    val livesGap: Dp = 2.dp

    // Timer
    val timerKikiWidth: Dp = 60.dp
    val timerKikiHeight: Dp = 69.dp
    val timerBarHeight: Dp = 30.dp
    val timerFillEdge: Dp = 6.dp
    val timerLabelMinWidth: Dp = 46.dp
    val timerRowPaddingTop: Dp = 6.dp
    val timerRowPaddingH: Dp = 16.dp
    val timerRowGap: Dp = 8.dp

    // Power-up bar
    /** Play frames 06–09, 23g–i: [16,680 328x62], border included. */
    val powerUpMinHeight: Dp = 62.dp
    val powerUpPaddingStart: Dp = 14.dp
    val powerUpPaddingEnd: Dp = 10.dp
    val powerUpGap: Dp = 10.dp
    val costPillPaddingStart: Dp = 4.dp
    val costPillPaddingEnd: Dp = 8.dp
    val costPillPaddingV: Dp = 3.dp
    val costPillGap: Dp = 4.dp

    // Navigation bar (90 dp incl. 2 dp top border; 80 dp M3 bar + pill)
    val navPaddingTop: Dp = 12.dp
    val navPaddingBottom: Dp = 24.dp
    val navPaddingH: Dp = 8.dp
    val navItemWidth: Dp = 96.dp
    val navItemGap: Dp = 4.dp
    val navPillWidth: Dp = 64.dp
    val navPillHeight: Dp = 32.dp

    // Switch / list row / segmented
    val switchWidth: Dp = 52.dp
    val switchHeight: Dp = 32.dp
    val switchThumbOn: Dp = 24.dp
    val switchThumbOff: Dp = 16.dp
    val switchPaddingOn: Dp = 4.dp
    val switchPaddingOff: Dp = 6.dp
    val listRowMinHeight: Dp = 72.dp
    val listRowPaddingV: Dp = 8.dp
    val listRowPaddingH: Dp = 16.dp
    val listRowGap: Dp = 16.dp
    val listRowTextGap: Dp = 2.dp
    val segmentedMinHeight: Dp = 40.dp
    val segmentGap: Dp = 2.dp

    // Outfit card
    val outfitCardWidth: Dp = 104.dp
    val outfitCardPadding: Dp = 6.dp
    val outfitCardGap: Dp = 4.dp
    val outfitKikiWidth: Dp = 62.dp
    val outfitKikiHeight: Dp = 71.dp
    val outfitPillMinHeight: Dp = 28.dp
    val outfitWearPaddingH: Dp = 10.dp
    val outfitPricePaddingStart: Dp = 4.dp
    val outfitPricePaddingEnd: Dp = 8.dp
    val outfitPriceGap: Dp = 3.dp

    // Feedback surfaces
    val bubbleMaxWidth: Dp = 270.dp
    val bubblePaddingV: Dp = 8.dp
    val bubblePaddingH: Dp = 16.dp
    val snackbarMinHeight: Dp = 48.dp
    val snackbarPaddingStart: Dp = 16.dp
    val snackbarPaddingEnd: Dp = 8.dp
    val snackbarPaddingV: Dp = 6.dp
    val snackbarGap: Dp = 8.dp
    val snackbarActionPaddingV: Dp = 12.dp
    val snackbarActionPaddingH: Dp = 8.dp
    val adPlaceholderMinHeight: Dp = 70.dp
    val adPlaceholderPadding: Dp = 8.dp
    val adPlaceholderGap: Dp = 4.dp
    val adStripe: Dp = 10.dp
    /** CSS "dashed" has no fixed dash; the only explicit dash in the kit is life_off "5 4". */
    val dashOn: Dp = 5.dp
    val dashOff: Dp = 4.dp

    // Sheet / dialog
    val handleWidth: Dp = 32.dp
    val handleHeight: Dp = 4.dp
    val handleTop: Dp = 12.dp
    val dialogMarginH: Dp = 24.dp

    // ---- Play screens (specs 06–10, 23d, 23g–i) ----
    /** Header row [12,36 → 348] under the 32 dp safe zone: 4 dp down, 48 high, 4 dp below. */
    val playHeaderPaddingTop: Dp = 4.dp
    /** 23h: a two-line title ("Reverse · Level 8") overflows this row, centred; the row stays 48. */
    val playHeaderHeight: Dp = 48.dp
    val playHeaderPaddingBottom: Dp = 4.dp
    val playHeaderPaddingH: Dp = 12.dp
    val playHeaderGap: Dp = 8.dp

    /** "−1" under the lost life: Luckiest 22, 12 dp below the lives row (09). */
    val lifeLostGap: Dp = 12.dp
    val lifeDropDistance: Dp = 24.dp

    /** Status pill ("Tap 1 to start"): 37 high, radius 18, 2 dp border, 14 dp sides; 8 dp above and below. */
    val pillMinHeight: Dp = 37.dp
    val pillPaddingH: Dp = 14.dp
    val pillGap: Dp = 8.dp

    /** 08 "Next: 9…" pill: 42 high, 3 dp border; 12 dp under the 56 dp title. */
    val celebratePillMinHeight: Dp = 42.dp
    val celebrateGap: Dp = 12.dp

    /** Play field: 20 dp sides, radius 20; power-up bar 16 dp below and 16 dp sides. */
    val playFieldPaddingH: Dp = 20.dp
    val playFieldToPowerUp: Dp = 16.dp
    val powerUpPaddingH: Dp = 16.dp

    /** 08 leaves: 28 × 46 dp art, fall 40 dp. */
    val leafWidth: Dp = 28.dp
    val leafHeight: Dp = 46.dp
    val leafFall: Dp = 40.dp

    /** 09 splat shake ±6 dp. */
    val splatShake: Dp = 6.dp

    /** 10 sheet: 20 dp sides (+3 border), 18 dp under the handle, 14 dp between blocks. */
    val sheetPaddingH: Dp = 20.dp
    val sheetPaddingTop: Dp = 18.dp
    val sheetGap: Dp = 14.dp
    val sheetKikiWidth: Dp = 53.dp
    /** Spec 10 Kiki box [23,323 53x97]; the art fits it, the title + body column is centred on it. */
    val sheetKikiHeight: Dp = 97.dp
    val sheetTitleGap: Dp = 6.dp
    val infoRowMinHeight: Dp = 36.dp
    val infoRowPaddingH: Dp = 12.dp
    val infoRowGap: Dp = 8.dp
    val sheetButtonMinHeight: Dp = 60.dp

    /** 23d dialog: 24 dp padding, 14 dp between blocks, 8 dp between the buttons; button 48 high. */
    val dialogPadding: Dp = 24.dp
    val dialogGap: Dp = 14.dp
    val dialogButtonGap: Dp = 8.dp
    val smallButtonMinHeight: Dp = 48.dp

    /** 23d card top, from the top of the frame (spec [24,260 312x209]): not centred. */
    val playDialogTop: Dp = 260.dp
}
