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
    val gameCard: Dp = 24.dp       // 11 score card, Second chance card
    val shareIcon: Dp = 12.dp      // 13a app icon tile
    val dailyChip: Dp = 14.dp      // 23b "5 days" streak chip
    val nextCard: Dp = 18.dp       // 23b "Next bunch in" card
    val sharePill: Dp = 16.dp      // 13b "12-day streak" pill
    val weekDot: Dp = 16.dp        // 14 week dot (32 dp circle)
    val modeTile: Dp = 18.dp       // 19 mode icon tile
    val dailyBadge: Dp = 8.dp      // 05 Daily chip streak badge
    val statTile: Dp = 18.dp       // 16 stat tiles, 21 "Your data" card
    val histogramBar: Dp = 4.dp    // 16 bars: 4 4 0 0
    val costLine: Dp = 14.dp       // 19 "10 peels · you have 23" / 18 history card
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
    /** 11c / 23f design canvas: ink @ 72 % behind the "AD APPEARS HERE" card (screenshot tests only). */
    const val adCanvasScrim = 0.72f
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
    /** 01 page dots: the inactive ones ink @ 30 %. */
    const val pageDotInactive = 0.3f
    /** 02a hint ring around 1 (pulses from here to 0); 02b ring on the next tile after 4 s idle. */
    const val hintRingStart = 0.7f
    const val hintRingIdle = 0.5f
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

    /** 16: the banner slides in 200 ms on load. */
    val bannerIn: Int get() = d(200)

    /** 10 sheet: rises 300 ms, scrim 150 ms, drops 200 ms. */
    val sheetRise: Int get() = d(300)
    val sheetScrim: Int get() = d(150)
    val sheetDrop: Int get() = d(200)

    /** 16 histogram: bars grow from 0, 400 ms emphasized decelerate, 15 ms stagger. */
    val histogramGrow: Int get() = d(400)
    val histogramStagger: Int get() = d(15)

    /** 05 Kiki idle bob: 2 dp, 1600 ms ease-in-out loop; mood swap cross-fades 200 ms; bubble re-pops 220 ms overshoot. */
    val homeBob: Int get() = d(1600)
    val homeMoodFade: Int get() = d(200)
    val homeBubblePop: Int get() = d(220)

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

    // ---- 11a / 11b game over (captions) ----
    /** Title drops in 24 dp, 300 ms emphasized decelerate. */
    val gameOverTitleDrop: Int get() = d(300)
    /** Score counts up 0 → score over 400 ms. */
    val scoreCountUp: Int get() = d(SCORE_COUNT_UP_MS)
    /** Second chance card slides up 250 ms after a 200 ms delay. */
    val secondChanceSlide: Int get() = d(250)
    val secondChanceDelay: Int get() = d(200)
    /** 11b badge pops scale 0 → 1, 250 ms overshoot, after the count-up. */
    val badgePop: Int get() = d(250)

    // ---- 12 Kiki drops his banana (caption) ----
    /** Freeze 150 ms, then a white flash 80 ms; 12 is drawn from the flash on. */
    val kikiDropsFreeze: Int get() = d(KIKI_DROPS_FREEZE_MS)
    val kikiDropsFlash: Int get() = d(KIKI_DROPS_FLASH_MS)
    /** Burst: 360° per 12 000 ms, linear loop (0 = still). */
    val burstTurn: Int get() = d(12_000)
    /** Kiki springs up 300 ms overshoot. */
    val kikiSpring: Int get() = d(300)
    /** Banana falls 900 ms emphasized accelerate, bounces once 200 ms. */
    val bananaFall: Int get() = d(BANANA_FALL_MS)
    val bananaBounce: Int get() = d(200)
    /** "10" slams scale 2 → 1, 250 ms overshoot, at 500 ms. */
    val slam: Int get() = d(250)
    val slamAt: Int get() = d(SLAM_AT_MS)
    val slamFrom: Float get() = 2f

    // ---- 14 / 15 Daily Bunch (captions) ----
    /** 14: week dots fill left → right, 40 ms stagger (each dot pops 150 ms). */
    val weekDotStagger: Int get() = d(40)
    val weekDotFill: Int get() = d(150)
    /** 14: banana row bobs 4 dp, 1400 ms loop, 120 ms offset each (0 = still). */
    val bananaBob: Int get() = d(1_400)
    val bananaBobOffset: Int get() = d(120)
    /** 15: rows tick in, 80 ms stagger (each row fades 150 ms). */
    val resultRowStagger: Int get() = d(RESULT_ROW_STAGGER_MS)
    val resultRowIn: Int get() = d(150)
    /** 15: streak number flips old → new, 300 ms overshoot. */
    val streakFlip: Int get() = d(STREAK_FLIP_MS)
    /** 15: "+3" peels fly to the counter, 500 ms. */
    val peelsFly: Int get() = d(500)
    /** 17: equip — the Kiki preview swaps with a 200 ms scale bounce; the card border 2 → 4 dp, 150 ms. */
    val equipBounce: Int get() = d(200)
    val outfitBorder: Int get() = d(150)
    /** 19: M3 dialog, scale .9 → 1 + fade, 250 ms emphasized decelerate. */
    val dialogIn: Int get() = d(250)

    // ---- 01 onboarding / 02 tutorial (captions) ----
    /** 01: Kiki slides up 24 dp + fades in, 400 ms emphasized decelerate. */
    val onboardKikiRise: Int get() = d(400)
    /** 01: bubble scales .6 → 1, 220 ms overshoot, after 300 ms (sfx_kiki_chatter on the pop). */
    val onboardBubblePop: Int get() = d(220)
    val onboardBubbleDelay: Int get() = d(ONBOARD_BUBBLE_DELAY_MS)
    val onboardBubbleFrom: Float get() = 0.6f
    /** 01: headline fades 200 ms. */
    val onboardHeadlineFade: Int get() = d(200)
    /** 03: rows fade + rise 12 dp, 200 ms standard, 60 ms stagger. 04: Google's scrim fades 150 ms (theirs). */
    val explainerRowIn: Int get() = d(200)
    val explainerRowStagger: Int get() = d(60)
    /** 02a: ring pulses scale 1 → 1.25, alpha .7 → 0, 900 ms standard, loop (0 = still). */
    val hintRingPulse: Int get() = d(900)
    val hintRingPulseScale: Float get() = 1.25f
    /** 02a: finger bobs 6 dp, 700 ms ease-in-out, loop (0 = still). */
    val fingerBob: Int get() = d(700)
    /** 02b: the others flip to hidden 180 ms standard, 30 ms stagger. */
    val tutorialFlip: Int get() = d(180)
    val tutorialFlipStagger: Int get() = d(30)
    /** 02b: coach text cross-fade 150 ms. */
    val coachFade: Int get() = d(150)

    private fun d(ms: Int) = if (reduced) 0 else ms

    companion object {
        /**
         * Caption moments the sounds and haptics follow too (they play even with reduced motion,
         * from the ViewModel): 11 count-up end = badge pop; 12 freeze + flash, "10" slam, banana lands.
         */
        const val SCORE_COUNT_UP_MS = 400
        const val KIKI_DROPS_FREEZE_MS = 150
        const val KIKI_DROPS_FLASH_MS = 80
        const val SLAM_AT_MS = 500
        const val BANANA_FALL_MS = 900

        /** 01: the bubble pops (and Kiki chatters) 300 ms in; the sound keeps this time with reduced motion. */
        const val ONBOARD_BUBBLE_DELAY_MS = 300

        /** Snackbars stay 4 s (23a caption: "4 s, M3 snackbar"); 20b "Progress reset." too. */
        const val SNACKBAR_MS = 4_000L

        /** 15: the streak flips after the five rows ticked in; its double tick lands with it. */
        const val RESULT_ROW_STAGGER_MS = 80
        const val STREAK_FLIP_MS = 300

        private const val PEEL_FLAPS_MS = 220
        private const val KIKI_CHEW_FAST_MS = 120

        /** The chew "frame": the eating art squashed to 95 % from its feet (no second frame exists). */
        const val kikiChewSquash: Float = 0.95f

        val standard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
        val emphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
        val emphasizedAccelerate: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
        val overshoot: Easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
        /** CSS ease-in-out (02a finger bob). */
        val easeInOut: Easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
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
    /** Spec 17: "Wear" [53x32], price pill [44x32]. */
    val outfitPillMinHeight: Dp = 32.dp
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

    // ---- 11a / 11b game over (specs; CSS padding 32 20 24, gap 12) ----
    val gameOverPaddingTop: Dp = 32.dp
    val gameOverGap: Dp = 12.dp
    /** Title drops in 24 dp (caption); the Second chance card slides up the same 24 dp (P07 choice). */
    val gameOverTitleDrop: Dp = 24.dp
    val gameOverKikiWidth: Dp = 150.dp
    val gameOverKikiHeight: Dp = 173.dp
    /** Score card [20,285 320x119]: 14 / 16 dp inside the 3 dp border. */
    val scoreCardPaddingV: Dp = 14.dp
    val scoreCardPaddingH: Dp = 16.dp
    val scoreCardGap: Dp = 12.dp
    val scoreLabelGap: Dp = 2.dp
    val scoreNumberTop: Dp = 6.dp
    val scoreRightGap: Dp = 6.dp
    /** 11b badge: 2 dp border, radius 12, 4 / 10 dp padding, star 16, peel 18, gap 6. */
    val badgePaddingV: Dp = 4.dp
    val badgePaddingH: Dp = 10.dp
    val badgeGap: Dp = 6.dp
    val badgeStar: Dp = 16.dp
    val badgePeel: Dp = 18.dp
    /** Second chance card [20,416 320x152]: 12 / 14 dp inside the border, 10 dp gaps, icon 28. */
    val secondChancePaddingV: Dp = 12.dp
    val secondChancePaddingH: Dp = 14.dp
    val secondChanceGap: Dp = 10.dp
    val secondChanceIcon: Dp = 28.dp
    /** "3 peels" / "Watch ad": 54 high with the border (CSS min-height 48 + 2 × 3), icon 22, gap 6. */
    val optionButtonMinHeight: Dp = 54.dp
    val optionButtonGap: Dp = 6.dp
    val optionButtonIcon: Dp = 22.dp
    /** "Play again" [20,658 320x64]; 6 dp above "Home". */
    val screenButtonMinHeight: Dp = 64.dp
    val screenButtonsGap: Dp = 6.dp

    // ---- 12 Kiki drops his banana (spec; CSS padding 40 20 24, gap 8) ----
    val kikiDropsPaddingTop: Dp = 40.dp
    val kikiDropsGap: Dp = 8.dp
    val kikiDropsTitleTop: Dp = 8.dp
    val kikiDropsKikiWidth: Dp = 250.dp
    val kikiDropsKikiHeight: Dp = 288.dp
    /** Burst [-220,-100 800x800] behind everything. */
    val burst: Dp = 800.dp
    val burstX: Dp = (-220).dp
    val burstY: Dp = (-100).dp
    val vsGap: Dp = 14.dp
    val vsWordBottom: Dp = 30.dp
    /** "+5 first win" pill [64,519 231x42]: 6 / 14 dp inside the border, peel 24, gap 6. */
    val rewardPillPaddingV: Dp = 6.dp
    val rewardPillPaddingH: Dp = 14.dp
    val rewardPillGap: Dp = 6.dp
    val rewardPillPeel: Dp = 24.dp
    /** Share 64 high (icon 26, gap 10), 12 dp, Keep going 56 high. */
    val kikiDropsButtonsGap: Dp = 12.dp
    val shareButtonIcon: Dp = 26.dp
    val keepGoingMinHeight: Dp = 56.dp
    /** The banana falls 280 dp. */
    val bananaFall: Dp = 280.dp
    /** Its one bounce (caption: "bounces once 200 ms", no height given): 24 dp, P07 choice. */
    val bananaBounce: Dp = 24.dp

    // ---- 13a share card (BB Screens C: 360 × 640, exported × 3 = 1080 × 1920 px) ----
    val shareCardWidth: Dp = 360.dp
    val shareCardHeight: Dp = 640.dp
    val shareCardPaddingTop: Dp = 36.dp
    val shareCardPaddingH: Dp = 24.dp
    val shareCardPaddingBottom: Dp = 24.dp
    val shareCardGap: Dp = 4.dp
    val shareBurstX: Dp = (-220).dp
    val shareBurstY: Dp = (-180).dp
    val shareNumbersTop: Dp = 6.dp
    val shareNumbersGap: Dp = 12.dp
    val shareVsBottom: Dp = 18.dp
    val shareKikiWidth: Dp = 230.dp
    val shareKikiHeight: Dp = 265.dp
    val shareKikiTop: Dp = 8.dp
    val shareFooterGap: Dp = 10.dp
    val shareIcon: Dp = 44.dp
    /** The icon art is 66 dp, moved −11 dp, inside the 44 dp tile. */
    val shareIconArt: Dp = 66.dp
    val shareIconArtOffset: Dp = (-11).dp
    val shareAppNameTop: Dp = 2.dp

    // ---- Screen top bar (14, 15, 23b: padding 32 4 0, min-height 64, gap 4; title padding-left 4) ----
    val topBarMinHeight: Dp = 64.dp
    val topBarPaddingH: Dp = 4.dp
    val topBarGap: Dp = 4.dp
    val topBarTitlePaddingStart: Dp = 4.dp

    // ---- 14 Daily Bunch intro (spec; CSS padding 8 20 24, gap 16) ----
    val dailyPaddingTop: Dp = 8.dp
    val dailyPaddingH: Dp = 20.dp
    val dailyPaddingBottom: Dp = 24.dp
    val dailyGap: Dp = 16.dp
    /** Streak card [20,191 320x114]: 12 / 14 dp inside the 3 dp border, 10 dp gap; icon 26, gap 8. */
    val streakCardPaddingV: Dp = 12.dp
    val streakCardPaddingH: Dp = 14.dp
    val streakCardGap: Dp = 10.dp
    val streakIcon: Dp = 26.dp
    val streakHeaderGap: Dp = 8.dp
    /** Week dots: 32 dp circles, 6 dp apart, label 4 dp under; check 18. */
    val weekDot: Dp = 32.dp
    val weekDotsGap: Dp = 6.dp
    val weekDotLabelGap: Dp = 4.dp
    /** Banana row [20,321 320x111]: 14 / 8 dp inside the border, label 6 dp under the 56 dp banana; bob 4 dp. */
    val bananaRowPaddingV: Dp = 14.dp
    val bananaRowPaddingH: Dp = 8.dp
    val bananaRowLabelGap: Dp = 6.dp
    val bananaBob: Dp = 4.dp
    /** Rule rows: icon 22, 10 dp to the text and between rows. */
    val ruleIcon: Dp = 22.dp
    val ruleGap: Dp = 10.dp

    // ---- 15 Daily Bunch result (spec; CSS padding 0 20 24, gap 14) ----
    val resultPaddingTop: Dp = 0.dp
    val resultGap: Dp = 14.dp
    val resultKikiWidth: Dp = 140.dp
    val resultKikiHeight: Dp = 161.dp
    /** Boards card [20,321 320x211]: 10 / 14 dp inside the border; rows 36 high, 10 dp gaps, 1 dp muted line. */
    val boardsCardPaddingV: Dp = 10.dp
    val boardsCardPaddingH: Dp = 14.dp
    val boardRowMinHeight: Dp = 36.dp
    val boardRowGap: Dp = 10.dp
    val boardRowNumberWidth: Dp = 28.dp
    val boardRowNumberTop: Dp = 2.dp
    val boardRowDivider: Dp = 1.dp
    val boardRowIcon: Dp = 20.dp
    /** Result + Streak cards: 10 dp apart, 10 / 12 dp inside the border; value 4 dp under its label; flame 24, gap 4. */
    val resultCardsGap: Dp = 10.dp
    val resultCardPaddingV: Dp = 10.dp
    val resultCardPaddingH: Dp = 12.dp
    val resultValueTop: Dp = 4.dp
    val resultStreakIcon: Dp = 24.dp
    val resultStreakGap: Dp = 4.dp
    /** "+3 [peel] for finishing": gap 6, peel 22. */
    val finishGap: Dp = 6.dp
    val finishPeel: Dp = 22.dp
    /** Share 60 high, 12 dp above "Next bunch in". */
    val resultButtonsGap: Dp = 12.dp

    // ---- 23b already played (spec; CSS padding 8 20 24, gap 16) ----
    val doneKikiWidth: Dp = 150.dp
    val doneKikiHeight: Dp = 173.dp
    /** Today card [20,376 320x80]: 12 / 14 dp inside the border, 10 dp gap. */
    val todayCardPaddingV: Dp = 12.dp
    val todayCardPaddingH: Dp = 14.dp
    val todayCardGap: Dp = 10.dp
    /** "5 days" chip: 2 dp border, 6 / 10 dp inside it, flame 20, gap 4. */
    val streakChipPaddingV: Dp = 6.dp
    val streakChipPaddingH: Dp = 10.dp
    val streakChipIcon: Dp = 20.dp
    val streakChipGap: Dp = 4.dp
    /** "Next bunch in" card [20,472 320x108]: 14 dp padding, 4 dp gap. */
    val nextCardPadding: Dp = 14.dp
    val nextCardGap: Dp = 4.dp
    /** "Share result" 60 high, 10 dp, "Play Endless" 56 high. */
    val doneButtonsGap: Dp = 10.dp
    val doneButtonMinHeight: Dp = 56.dp

    // ---- 13b Daily share card (BB Screens C: 360 × 640, padding 36 24 24, gap 12) ----
    val shareDailyGap: Dp = 12.dp
    val shareDailyBoardsTop: Dp = 10.dp
    val shareDailyBoardsGap: Dp = 4.dp
    val shareDailyBoardLabelGap: Dp = 4.dp
    val shareDailyScoreTop: Dp = 8.dp
    val shareDailyScoreGap: Dp = 10.dp
    val shareStreakPaddingV: Dp = 6.dp
    val shareStreakPaddingH: Dp = 14.dp
    val shareStreakGap: Dp = 6.dp
    val shareStreakIcon: Dp = 20.dp
    val shareDailyKikiWidth: Dp = 150.dp
    val shareDailyKikiHeight: Dp = 173.dp

    // ---- 17 Closet (spec: 16 dp sides, header [16,32 328x56], Kiki [16,96 81x138], grid from y242) ----
    val closetPaddingH: Dp = 16.dp
    val closetHeaderHeight: Dp = 56.dp
    val closetGap: Dp = 8.dp
    val closetKikiWidth: Dp = 81.dp
    val closetKikiHeight: Dp = 138.dp
    /** Cards 104 × 145, 8 dp apart; Adaptive(96 dp): 3 columns at 360 dp, 2 at 320 dp or font 1.3×. */
    val outfitGridMinCell: Dp = 96.dp
    val outfitGridGap: Dp = 8.dp
    val outfitCardMinHeight: Dp = 145.dp
    /** "Wearing" row: check 16, 4 dp to the word. */
    val outfitWearingGap: Dp = 4.dp
    val outfitWearingIcon: Dp = 16.dp
    /** 17 equip bounce peak: the preview scales to 1.1 and back. */
    val equipBounceScale: Float = 1.1f

    // ---- 18 Peels sheet (spec: sheet top y84, 20 dp + 3 dp border sides, 14 dp gaps) ----
    val peelsSheetTop: Dp = 84.dp
    /**
     * 18 swipe down (P09 review: "closes like ModalBottomSheet"): M3 ModalBottomSheet's own
     * thresholds (BottomSheetDefaults: positional 56 dp, velocity 125 dp/s).
     */
    val sheetDismissDrag: Dp = 56.dp
    val sheetDismissVelocity: Dp = 125.dp
    val peelsCoinBig: Dp = 52.dp
    val peelsBalanceBox: Dp = 50.dp
    val peelsBalanceGap: Dp = 12.dp
    val earnRowMinHeight: Dp = 34.dp
    val earnRowGap: Dp = 2.dp
    val earnAmountWidth: Dp = 60.dp
    val earnTextGap: Dp = 12.dp
    val historyPaddingH: Dp = 12.dp
    val historyPaddingV: Dp = 6.dp
    val historyRowHeight: Dp = 30.dp
    val historyAmountWidth: Dp = 30.dp
    val historyGap: Dp = 10.dp

    // ---- 05 Home (spec 23c, the 360 dp frame; source: padding 32 16 0, top row 56) ----
    val homePaddingH: Dp = 16.dp
    val homeTopRowMinHeight: Dp = 56.dp
    /** Bubble and best card: margin-top 4; Peel! and the chips: margin-top 18; chips 8 apart. */
    val homeGapSmall: Dp = 4.dp
    val homeGapLarge: Dp = 18.dp
    val homeChipGap: Dp = 8.dp
    /** Kiki 200 × 230, start-aligned; idle bob 2 dp. */
    val homeKikiWidth: Dp = 200.dp
    val homeKikiHeight: Dp = 230.dp
    val homeKikiBob: Dp = 2.dp
    /** Best card: padding 10 12 inside the 3 dp border, 10 dp gaps, the 8 dp dot. */
    val homeBestPaddingV: Dp = 10.dp
    val homeBestPaddingH: Dp = 12.dp
    val homeBestGap: Dp = 10.dp
    val homeBestDot: Dp = 8.dp
    /** Luckiest's padding-top 3px on the best card spans. */
    val homeBestOptical: Dp = 3.dp
    /** Daily badge: radius 8, padding 2 6 2 3 with the 16 dp flame (gap 2); "New" padding 3 6. */
    val dailyBadgeIcon: Dp = 16.dp
    val dailyBadgeGap: Dp = 2.dp
    val dailyBadgePaddingV: Dp = 2.dp
    val dailyBadgePaddingStart: Dp = 3.dp
    val dailyBadgePaddingEnd: Dp = 6.dp
    val dailyBadgeNewPaddingV: Dp = 3.dp
    val dailyBadgeNewPaddingH: Dp = 6.dp

    // ---- 16 Records (source: body padding 0 16, gap 12; banner margin-top auto, bottom 8) ----
    val recordsPaddingH: Dp = 16.dp
    val recordsGap: Dp = 12.dp
    val recordsBannerBottom: Dp = 8.dp
    /** White cards: padding 10 12 inside the 3 dp border; best label 6 dp above the grid. */
    val recordsCardPaddingV: Dp = 10.dp
    val recordsCardPaddingH: Dp = 12.dp
    val recordsBestLabelGap: Dp = 6.dp
    val recordsBestGridGap: Dp = 6.dp
    val recordsBestCellGap: Dp = 2.dp
    /** Luckiest padding-top: 3px (best numbers), 4px (stat values). */
    val recordsBestOptical: Dp = 3.dp
    val recordsStatOptical: Dp = 4.dp
    /** Stat tiles: 2 columns, 10 dp apart, padding 8 12 inside the 3 dp border. */
    val recordsStatGap: Dp = 10.dp
    val recordsStatPaddingV: Dp = 8.dp
    val recordsStatPaddingH: Dp = 12.dp
    /** Histogram card: 6 dp gaps; bars 3 dp apart in a 96 dp plot, tallest 90 dp, empty bins 2 dp. */
    val recordsChartGap: Dp = 6.dp
    val histogramHeight: Dp = 96.dp
    val histogramMaxBar: Dp = 90.dp
    val histogramMinBar: Dp = 2.dp
    val histogramBarGap: Dp = 3.dp
    val histogramKikiLine: Dp = 2.dp
    val histogramKikiDash: Dp = 4.dp
    val histogramKikiLabelStart: Dp = 4.dp
    val histogramKikiLabelTop: Dp = (-2).dp
    /** Banner slot: min 60 (Google's adaptive banner sets the real height). */
    val bannerMinHeight: Dp = 60.dp

    // ---- 20a Settings (source: rows min 56 / 72, section header padding 16 16 4, divider 8 16) ----
    val listRowMinHeightSingle: Dp = 56.dp
    val settingsSectionTop: Dp = 16.dp
    val settingsSectionBottom: Dp = 4.dp
    val settingsSectionH: Dp = 16.dp
    val dividerThickness: Dp = 1.dp
    val dividerMarginV: Dp = 8.dp
    val dividerMarginH: Dp = 16.dp
    /** 20b card [24,220 312x…]: 220 from the top, 24 dp padding, icon 32 (buttons 8 apart: dialogButtonGap). */
    val resetDialogTop: Dp = 220.dp
    val resetDialogIcon: Dp = 32.dp
    /** "Reset" min 48, padding 0 20, radius 16 ("Cancel" is the kit's text button). */
    val dangerButtonPaddingH: Dp = 20.dp

    // ---- 21 About (source: padding 4 20 24, gap 14; logo 64 + 2 dp border, radius 20, art 96) ----
    val aboutPaddingTop: Dp = 4.dp
    val aboutPaddingH: Dp = 20.dp
    val aboutPaddingBottom: Dp = 24.dp
    val aboutGap: Dp = 14.dp
    val aboutLogo: Dp = 64.dp
    val aboutLogoArt: Dp = 96.dp
    val aboutNameOptical: Dp = 4.dp
    /** "Your data": white, radius 18, padding 12 14, 6 dp gap. */
    val aboutCardPaddingV: Dp = 12.dp
    val aboutCardPaddingH: Dp = 14.dp
    val aboutCardGap: Dp = 6.dp

    // ---- 00 splash (Theme.SplashScreen: icon 240 dp, 160 dp visible circle) ----
    val splashIcon: Dp = 240.dp
    val splashIconCircle: Dp = 160.dp

    // ---- 01 Onboarding (source: padding 32 20 24; Skip row 48, padding 0 12) ----
    val onboardSkipPaddingH: Dp = 12.dp
    /** Bubble: margin-top 8, padding 10 16, max-width 240 (content box). */
    val onboardBubbleTop: Dp = 8.dp
    val onboardBubblePaddingV: Dp = 10.dp
    val onboardBubbleMaxWidth: Dp = 240.dp
    /** Kiki (taunt) 250 × 288, margin-top 4; rises from 24 dp lower. */
    val onboardKikiTop: Dp = 4.dp
    val onboardKikiWidth: Dp = 250.dp
    val onboardKikiHeight: Dp = 288.dp
    val onboardKikiRise: Dp = 24.dp
    /** Headline margin-top 8, body margin-top 10. */
    val onboardHeadlineTop: Dp = 8.dp
    val onboardBodyTop: Dp = 10.dp
    /** Page dots: 24 × 8 (current), 8 × 8, radius 4, 8 apart, 16 above the button. */
    val pageDotCurrent: Dp = 24.dp
    val pageDot: Dp = 8.dp
    val pageDotGap: Dp = 8.dp
    val pageDotsBottom: Dp = 16.dp

    // ---- 03 Ads explainer (spec: padding 32 20 24; Kiki 150 × 173; title 16 below; rows 20 below) ----
    val explainerKikiWidth: Dp = 150.dp
    val explainerKikiHeight: Dp = 173.dp
    val explainerTitleTop: Dp = 16.dp
    val explainerRowsTop: Dp = 20.dp
    val explainerRowGap: Dp = 16.dp
    /** Row icon: 44 × 44 banana box, radius 12, 2 dp ink border, 24 dp icon; text 14 dp to its right. */
    val explainerIconBox: Dp = 44.dp
    val explainerIcon: Dp = 24.dp
    val explainerIconGap: Dp = 14.dp
    val explainerRowRise: Dp = 12.dp

    // ---- 04 / 11c / 23f design-canvas full-screen ad markers (screenshot tests only) ----
    /** 11c / 23f: card 20 dp in from every edge, radius 10, 3 dp pink border; note 11 dp inside. */
    val adCanvasInset: Dp = 20.dp
    val adCanvasNotePadding: Dp = 11.dp
    val adCanvasLabelGap: Dp = 4.dp
    /** 04: Google's form 16 dp in, from y 96 to 56 above the bottom, radius 12. */
    val consentFormInsetH: Dp = 16.dp
    val consentFormTop: Dp = 96.dp
    val consentFormBottom: Dp = 56.dp
    val consentFormPadding: Dp = 20.dp
    val consentNoteTop: Dp = 12.dp
    val consentLinesTop: Dp = 20.dp
    /** Skeleton lines: the first 14 high, then 10, 12 apart; widths as fractions of 262. */
    val consentLineFirst: Dp = 14.dp
    val consentLine: Dp = 10.dp
    val consentLineGap: Dp = 12.dp
    val consentLineRadius: Dp = 4.dp
    val consentLineWidths: List<Float> = listOf(183f / 262f, 249f / 262f, 236f / 262f, 210f / 262f, 241f / 262f)
    /** Buttons: two 44 high filled, one 48 high outlined, 10 apart, radius 8. */
    val consentButton: Dp = 44.dp
    val consentButtonOutlined: Dp = 48.dp
    val consentButtonGap: Dp = 10.dp
    val consentButtonRadius: Dp = 8.dp

    // ---- 02a / 02b Tutorial (source: header 48, Skip padding 0 8; coach margin-top 8, padding 12 16) ----
    val tutorialSkipPaddingH: Dp = 8.dp
    val tutorialTitleOptical: Dp = 3.dp
    val coachTop: Dp = 8.dp
    val coachPaddingV: Dp = 12.dp
    val coachPaddingH: Dp = 16.dp
    /** Board: 320 × 448, margin-top 12. */
    val tutorialBoardTop: Dp = 12.dp
    /** Hint ring: 64 dp inside a 3 dp banana border (70 outer), centred on the tile. */
    val hintRing: Dp = 70.dp
    /** Finger 42 × 56 at (30, 34) in the tile's 64 dp slot; bobs 6 dp. */
    val fingerWidth: Dp = 42.dp
    val fingerHeight: Dp = 56.dp
    val fingerX: Dp = 30.dp
    val fingerY: Dp = 34.dp
    val fingerBob: Dp = 6.dp
    /** Kiki's tip: Kiki 72 × 83, 10 dp to the text. */
    val tipKikiWidth: Dp = 72.dp
    val tipKikiHeight: Dp = 83.dp
    val tipGap: Dp = 10.dp

    // ---- 19 Mode unlock dialog (spec: card [24,190 312x338], tile 62, cost line 38 high) ----
    /** Card top from the top of the frame: not centred (as 23d). */
    val unlockDialogTop: Dp = 190.dp
    val modeTileSize: Dp = 62.dp
    val unlockTitleBox: Dp = 34.dp
    val modeTileIcon: Dp = 30.dp
    val costLineMinHeight: Dp = 38.dp
    val costLineCoin: Dp = 22.dp
    val costLineGap: Dp = 6.dp
}
