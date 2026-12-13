package com.simobr.bananabrain.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.simobr.bananabrain.R

/** Luckiest Guy: display, buttons, tile numbers. One weight (400). */
val LuckiestGuy = FontFamily(Font(R.font.luckiest_guy_regular, FontWeight.Normal))

/** Fredoka: everything else. Static TTFs per weight; a missing weight would be synthesised silently. */
val Fredoka = FontFamily(
    Font(R.font.fredoka_regular, FontWeight.Normal),
    Font(R.font.fredoka_medium, FontWeight.Medium),
    Font(R.font.fredoka_semibold, FontWeight.SemiBold),
    Font(R.font.fredoka_bold, FontWeight.Bold),
)

/**
 * A family plus its natural line height in em: (hhea ascender − descender) / unitsPerEm of the
 * TTF. FontResolutionTest checks these numbers against the TTFs.
 */
enum class TypeFace(val family: FontFamily, val naturalEm: Float?) {
    /** Luckiest Guy: hhea 1440 / −608, unitsPerEm 2048 → 1.0 em. */
    Luckiest(LuckiestGuy, naturalEm = 1.0f),
    /** Fredoka (all four weights): hhea 974 / −236, unitsPerEm 1000 → 1.21 em. */
    Fredoka(com.simobr.bananabrain.core.designsystem.theme.Fredoka, naturalEm = 1.21f),
    /** Platform monospace (ad placeholder label only). Metrics vary by device. */
    Mono(FontFamily.Monospace, naturalEm = null),
}

/*
 * Line heights, fixed once here. Measured in LineHeightTest (Compose ui-text 1.13.1):
 * - Compose never draws a line shorter than the font's natural height unless the style asks for
 *   Mode.Tight; Trim.Both alone still rendered e.g. "chip" (15 sp) at 18.3 dp.
 * - The default style (Proportional, Trim.Both) trims a single line back to the natural height
 *   even when the token is taller ("displayL" 52 sp rendered 48 dp), so those styles get
 *   Center + Trim.None: the CSS line box, half-leading above and below.
 */

/** Token line height below the font's natural height: Center, Trim.Both, Mode.Tight. */
val TightLineHeight = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
    mode = LineHeightStyle.Mode.Tight,
)

/** Token line height at or above the natural height: Center, no trim (CSS line box). */
val TokenLineHeight = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

/** True when [lineSp] is shorter than the natural line of [face] at [sizeSp]. */
fun isBelowNatural(face: TypeFace, sizeSp: Float, lineSp: Float): Boolean =
    face.naturalEm != null && lineSp < sizeSp * face.naturalEm

/** The line-height style for a token: tight only below the natural height. */
fun lineHeightStyleFor(face: TypeFace, sizeSp: Float, lineSp: Float): LineHeightStyle =
    if (isBelowNatural(face, sizeSp, lineSp)) TightLineHeight else TokenLineHeight

fun bananaTextStyle(
    face: TypeFace,
    sizeSp: Float,
    weight: FontWeight,
    lineSp: Float,
    trackingSp: Float = 0f,
): TextStyle = TextStyle(
    fontFamily = face.family,
    fontWeight = weight,
    fontSize = sizeSp.sp,
    lineHeight = lineSp.sp,
    letterSpacing = trackingSp.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = lineHeightStyleFor(face, sizeSp, lineSp),
)

/**
 * Type scale, exactly from TOKENS.md (sp, weight, line, tracking), then the component text
 * styles of the Components board (CSS font shorthand, e.g. "600 15px/1" → 15 sp, line 15 sp).
 */
@Immutable
data class BananaTypography(
    // ---- Type scale (Tokens board) ----
    val displayXl: TextStyle = bananaTextStyle(TypeFace.Luckiest, 96f, FontWeight.Normal, 96f),
    val displayL: TextStyle = bananaTextStyle(TypeFace.Luckiest, 48f, FontWeight.Normal, 52f),
    val headline: TextStyle = bananaTextStyle(TypeFace.Luckiest, 36f, FontWeight.Normal, 40f),
    val buttonXl: TextStyle = bananaTextStyle(TypeFace.Luckiest, 40f, FontWeight.Normal, 44f, 0.5f),
    val buttonL: TextStyle = bananaTextStyle(TypeFace.Luckiest, 28f, FontWeight.Normal, 32f, 0.5f),
    val title: TextStyle = bananaTextStyle(TypeFace.Luckiest, 24f, FontWeight.Normal, 28f),
    val tileNumber: TextStyle = bananaTextStyle(TypeFace.Luckiest, 22f, FontWeight.Normal, 22f),
    val topAppBar: TextStyle = bananaTextStyle(TypeFace.Fredoka, 22f, FontWeight.SemiBold, 28f),
    val bodyL: TextStyle = bananaTextStyle(TypeFace.Fredoka, 17f, FontWeight.Medium, 24f),
    val body: TextStyle = bananaTextStyle(TypeFace.Fredoka, 15f, FontWeight.Normal, 22f),
    val label: TextStyle = bananaTextStyle(TypeFace.Fredoka, 14f, FontWeight.SemiBold, 20f, 0.1f),
    val caption: TextStyle = bananaTextStyle(TypeFace.Fredoka, 13f, FontWeight.Medium, 18f, 0.2f),
    val navLabel: TextStyle = bananaTextStyle(TypeFace.Fredoka, 12f, FontWeight.SemiBold, 16f, 0.4f),

    // ---- Component text (Components board CSS) ----
    /** Banana sticker, numbers 10+: Luckiest 18px/1. */
    val tileNumberTwoDigit: TextStyle = bananaTextStyle(TypeFace.Luckiest, 18f, FontWeight.Normal, 18f),
    /** Secondary button sub-label "Free · 2 of 5 today": 600 13px/1.1. */
    val buttonSubLabel: TextStyle = bananaTextStyle(TypeFace.Fredoka, 13f, FontWeight.SemiBold, 14.3f),
    /** "Loading ad…": 700 15px/1. */
    val buttonLoading: TextStyle = bananaTextStyle(TypeFace.Fredoka, 15f, FontWeight.Bold, 15f),
    /** Text button "Not now": 600 16px/1.2. */
    val textButton: TextStyle = bananaTextStyle(TypeFace.Fredoka, 16f, FontWeight.SemiBold, 19.2f),
    /** Peels chip count: 700 18px/1. */
    val peelsCount: TextStyle = bananaTextStyle(TypeFace.Fredoka, 18f, FontWeight.Bold, 18f),
    /** Mode chip: 600 15px/1. */
    val chip: TextStyle = bananaTextStyle(TypeFace.Fredoka, 15f, FontWeight.SemiBold, 15f),
    /** Power-up bar title: 700 16px/1.2. */
    val powerUp: TextStyle = bananaTextStyle(TypeFace.Fredoka, 16f, FontWeight.Bold, 19.2f),
    /** Cost pill "2": 700 15px/1. */
    val costPill: TextStyle = bananaTextStyle(TypeFace.Fredoka, 15f, FontWeight.Bold, 15f),
    /** Small 600 13px/1: "or", "Used this level", "Paused". */
    val small: TextStyle = bananaTextStyle(TypeFace.Fredoka, 13f, FontWeight.SemiBold, 13f),
    /** Timer seconds: 700 16px/1. */
    val timerLabel: TextStyle = bananaTextStyle(TypeFace.Fredoka, 16f, FontWeight.Bold, 16f),
    /** Nav label selected / unselected: 700 / 500 12px/1.33. */
    val navSelected: TextStyle = bananaTextStyle(TypeFace.Fredoka, 12f, FontWeight.Bold, 16f),
    /** Token navLabel weight (600). Selected is 700 (Simo, P02 review). */
    val navUnselected: TextStyle = bananaTextStyle(TypeFace.Fredoka, 12f, FontWeight.SemiBold, 16f),
    /** List row: title 500 16px/1.4, subtitle 400 14px/1.4. */
    val listTitle: TextStyle = bananaTextStyle(TypeFace.Fredoka, 16f, FontWeight.Medium, 22.4f),
    val listSubtitle: TextStyle = bananaTextStyle(TypeFace.Fredoka, 14f, FontWeight.Normal, 19.6f),
    /** Segmented control: 600 13px/1. */
    val segment: TextStyle = bananaTextStyle(TypeFace.Fredoka, 13f, FontWeight.SemiBold, 13f),
    /** Outfit card: name 600 13px/1.2, status / Wear 700 12px/1, price 700 13px/1. */
    val outfitName: TextStyle = bananaTextStyle(TypeFace.Fredoka, 13f, FontWeight.SemiBold, 15.6f),
    val outfitStatus: TextStyle = bananaTextStyle(TypeFace.Fredoka, 12f, FontWeight.Bold, 12f),
    val outfitPrice: TextStyle = bananaTextStyle(TypeFace.Fredoka, 13f, FontWeight.Bold, 13f),
    /** Speech bubble: 600 17px/1.3. */
    val bubble: TextStyle = bananaTextStyle(TypeFace.Fredoka, 17f, FontWeight.SemiBold, 22.1f),
    /** Snackbar: message 500 14px/1.4, action 700 14px/1. */
    val snackbar: TextStyle = bananaTextStyle(TypeFace.Fredoka, 14f, FontWeight.Medium, 19.6f),
    val snackbarAction: TextStyle = bananaTextStyle(TypeFace.Fredoka, 14f, FontWeight.Bold, 14f),
    /** Ad placeholder: label mono 700 13px/1.2 +0.4px, caption 500 12px/1.35. */
    val adLabel: TextStyle = bananaTextStyle(TypeFace.Mono, 13f, FontWeight.Bold, 15.6f, 0.4f),
    val adCaption: TextStyle = bananaTextStyle(TypeFace.Fredoka, 12f, FontWeight.Medium, 16.2f),

    // ---- Play screens (P06 specs 06–10, 23d) ----
    /** "Level 8" header: Luckiest 26px/26px. */
    val playTitle: TextStyle = bananaTextStyle(TypeFace.Luckiest, 26f, FontWeight.Normal, 26f),
    /** "Tap 1 to start" / "Wrong banana!…" pill: 700 16px/1.2. */
    val pill: TextStyle = bananaTextStyle(TypeFace.Fredoka, 16f, FontWeight.Bold, 19.2f),
    /** 08 "8 cleared!": Luckiest 56px/56px. */
    val celebrate: TextStyle = bananaTextStyle(TypeFace.Luckiest, 56f, FontWeight.Normal, 56f),
    /** 08 "Next: 9…" pill: 700 17px/1.2. */
    val celebratePill: TextStyle = bananaTextStyle(TypeFace.Fredoka, 17f, FontWeight.Bold, 20.4f),
    /** 10 sheet title: Luckiest 28px/28px. */
    val sheetTitle: TextStyle = bananaTextStyle(TypeFace.Luckiest, 28f, FontWeight.Normal, 28f),
    /** 10 sheet body: 400 15px/21px. */
    val sheetBody: TextStyle = bananaTextStyle(TypeFace.Fredoka, 15f, FontWeight.Normal, 21f),
    /** 10 "Kiki stops eating…" row: 500 14px/1.35. */
    val infoRow: TextStyle = bananaTextStyle(TypeFace.Fredoka, 14f, FontWeight.Medium, 18.9f),
    /** 10 "Use 2 peels" / "Watch an ad": Luckiest 24px/24px. */
    val buttonM: TextStyle = bananaTextStyle(TypeFace.Luckiest, 24f, FontWeight.Normal, 24f),
    /** 23d "Keep playing": Luckiest 20px/20px. */
    val buttonS: TextStyle = bananaTextStyle(TypeFace.Luckiest, 20f, FontWeight.Normal, 20f),
    /** 23d dialog title: 600 24px/1.3. */
    val dialogTitle: TextStyle = bananaTextStyle(TypeFace.Fredoka, 24f, FontWeight.SemiBold, 31.2f),
    /** 23d dialog body: 400 16px/24px. */
    val dialogBody: TextStyle = bananaTextStyle(TypeFace.Fredoka, 16f, FontWeight.Normal, 24f),

    // ---- Game over 11a / 11b, Kiki drops 12, share card 13a (P07, design/source BB Screens B–C) ----
    /** 11 "Game over": Luckiest 44px/1. */
    val gameOverTitle: TextStyle = bananaTextStyle(TypeFace.Luckiest, 44f, FontWeight.Normal, 44f),
    /** 11 "Score": 600 14px/1.2. */
    val scoreLabel: TextStyle = bananaTextStyle(TypeFace.Fredoka, 14f, FontWeight.SemiBold, 16.8f),
    /** 11 score "7": Luckiest 60px/1. */
    val scoreNumber: TextStyle = bananaTextStyle(TypeFace.Luckiest, 60f, FontWeight.Normal, 60f),
    /** 11 "Best 8 · Kiki 9": 600 16px/1.2. */
    val scoreBest: TextStyle = bananaTextStyle(TypeFace.Fredoka, 16f, FontWeight.SemiBold, 19.2f),
    /** 11 "Endless · 1 min 48 s": 500 14px/1.2. */
    val scoreMeta: TextStyle = bananaTextStyle(TypeFace.Fredoka, 14f, FontWeight.Medium, 16.8f),
    /** 11b "New best · +1" badge: 700 14px/1. */
    val newBestBadge: TextStyle = bananaTextStyle(TypeFace.Fredoka, 14f, FontWeight.Bold, 14f),
    /** 11a "Second chance": 700 17px/1.2; body 400 14px/1.35. */
    val secondChanceTitle: TextStyle = bananaTextStyle(TypeFace.Fredoka, 17f, FontWeight.Bold, 20.4f),
    val secondChanceBody: TextStyle = bananaTextStyle(TypeFace.Fredoka, 14f, FontWeight.Normal, 18.9f),
    /** 11a "3 peels" / "Watch ad": 700 16px/1. */
    val optionButton: TextStyle = bananaTextStyle(TypeFace.Fredoka, 16f, FontWeight.Bold, 16f),
    /** 11b "Second chance already used this run.": 500 14px/1.4. */
    val usedLine: TextStyle = bananaTextStyle(TypeFace.Fredoka, 14f, FontWeight.Medium, 19.6f),
    /** 11 "Play again": Luckiest 30px/1. */
    val playAgain: TextStyle = bananaTextStyle(TypeFace.Luckiest, 30f, FontWeight.Normal, 30f),
    /** 12 "You beat Kiki!": Luckiest 48px/1. */
    val kikiDropsTitle: TextStyle = bananaTextStyle(TypeFace.Luckiest, 48f, FontWeight.Normal, 48f),
    /** 12 "you" / "Kiki" under the numbers: 700 15px/1. */
    val vsLabel: TextStyle = bananaTextStyle(TypeFace.Fredoka, 15f, FontWeight.Bold, 15f),
    /** 12 "vs": Luckiest 36px/1. */
    val vsWord: TextStyle = bananaTextStyle(TypeFace.Luckiest, 36f, FontWeight.Normal, 36f),
    /** 12 "+5 first win in Endless": 700 17px/1. */
    val rewardPill: TextStyle = bananaTextStyle(TypeFace.Fredoka, 17f, FontWeight.Bold, 17f),
    /** 12 "Share": Luckiest 28px/1. */
    val shareButton: TextStyle = bananaTextStyle(TypeFace.Luckiest, 28f, FontWeight.Normal, 28f),
    /** 13a "I beat Kiki": Luckiest 50px/1. */
    val shareTitle: TextStyle = bananaTextStyle(TypeFace.Luckiest, 50f, FontWeight.Normal, 50f),
    /** 13a "10" / "9": Luckiest 110px/0.9. */
    val shareNumber: TextStyle = bananaTextStyle(TypeFace.Luckiest, 110f, FontWeight.Normal, 99f),
    /** 13a "vs": Luckiest 34px/1. */
    val shareVs: TextStyle = bananaTextStyle(TypeFace.Luckiest, 34f, FontWeight.Normal, 34f),
    /** 13a "Endless · 29 Nov 2026": 600 15px/1.3. */
    val shareDate: TextStyle = bananaTextStyle(TypeFace.Fredoka, 15f, FontWeight.SemiBold, 19.5f),
    /** 13a footer "Banana Brain": Luckiest 18px/1; "Chimp Memory Test · on Google Play": 500 13px/1.2. */
    val shareAppName: TextStyle = bananaTextStyle(TypeFace.Luckiest, 18f, FontWeight.Normal, 18f),
    val shareTagline: TextStyle = bananaTextStyle(TypeFace.Fredoka, 13f, FontWeight.Medium, 15.6f),

    // ---- Daily Bunch 14 / 15 / 23b, share card 13b (P08, specs + BB Screens C) ----
    /** 14 "Sunday, 29 November": Luckiest 34px/1.05. */
    val dailyDate: TextStyle = bananaTextStyle(TypeFace.Luckiest, 34f, FontWeight.Normal, 35.7f),
    /** 14 "Streak: 4 days": 700 18px/1.2. */
    val streakTitle: TextStyle = bananaTextStyle(TypeFace.Fredoka, 18f, FontWeight.Bold, 21.6f),
    /** 14 week dot letter: 600 12px/1. */
    val weekLabel: TextStyle = bananaTextStyle(TypeFace.Fredoka, 12f, FontWeight.SemiBold, 12f),
    /** 14 banana row "5": 700 15px/1. */
    val dailyBananaLabel: TextStyle = bananaTextStyle(TypeFace.Fredoka, 15f, FontWeight.Bold, 15f),
    /** 14 rules: 500 16px/1.4. */
    // Greedy line breaks, as the design's browser lays out these sentences (Compose's default balances them).
    val dailyRule: TextStyle = bananaTextStyle(TypeFace.Fredoka, 16f, FontWeight.Medium, 22.4f).copy(lineBreak = LineBreak.Simple),
    /** 15 "Share": Luckiest 26px/1. */
    val buttonResult: TextStyle = bananaTextStyle(TypeFace.Luckiest, 26f, FontWeight.Normal, 26f),
    /** 23b "Play Endless": Luckiest 22px/1. */
    val buttonCompactS: TextStyle = bananaTextStyle(TypeFace.Luckiest, 22f, FontWeight.Normal, 22f),
    /** 15 "Bunch done!": Luckiest 36px/1. */
    val resultTitle: TextStyle = bananaTextStyle(TypeFace.Luckiest, 36f, FontWeight.Normal, 36f),
    /** 15 board row: N Luckiest 20px/1, "Cleared" 500 15px/1, "5.9 s" 600 15px/1. */
    val boardRowN: TextStyle = bananaTextStyle(TypeFace.Luckiest, 20f, FontWeight.Normal, 20f),
    val boardRowLabel: TextStyle = bananaTextStyle(TypeFace.Fredoka, 15f, FontWeight.Medium, 15f),
    val boardRowTime: TextStyle = bananaTextStyle(TypeFace.Fredoka, 15f, FontWeight.SemiBold, 15f),
    /** 15 / 23b card label "Result" / "Streak" / "Today": 600 13px/1.2. */
    val resultLabel: TextStyle = bananaTextStyle(TypeFace.Fredoka, 13f, FontWeight.SemiBold, 15.6f),
    /** 15 / 23b "4/5 · 38.4 s", streak "5": Luckiest 30px/1. */
    val resultValue: TextStyle = bananaTextStyle(TypeFace.Luckiest, 30f, FontWeight.Normal, 30f),
    /** 15 "+3 for finishing": 700 16px/1. */
    val finishLine: TextStyle = bananaTextStyle(TypeFace.Fredoka, 16f, FontWeight.Bold, 16f),
    /** 15 "Next bunch in 9 h 12 m": 500 14px/1.3. */
    val nextIn: TextStyle = bananaTextStyle(TypeFace.Fredoka, 14f, FontWeight.Medium, 18.2f),
    /** 23b "Today's bunch is done": Luckiest 32px/1.05. */
    val doneTitle: TextStyle = bananaTextStyle(TypeFace.Luckiest, 32f, FontWeight.Normal, 33.6f),
    /** 23b "5 days" chip: 700 16px/1. */
    val streakChip: TextStyle = bananaTextStyle(TypeFace.Fredoka, 16f, FontWeight.Bold, 16f),
    /** 23b "Next bunch in": 600 14px/1.2; "9 h 12 m" Luckiest 34px/1; note 500 13px/1.3. */
    val nextLabel: TextStyle = bananaTextStyle(TypeFace.Fredoka, 14f, FontWeight.SemiBold, 16.8f),
    val countdown: TextStyle = bananaTextStyle(TypeFace.Luckiest, 34f, FontWeight.Normal, 34f),
    val nextNote: TextStyle = bananaTextStyle(TypeFace.Fredoka, 13f, FontWeight.Medium, 16.9f),
    /** 13b "Daily Bunch": Luckiest 44px/1; date 600 17px/1; board label 700 14px/1. */
    val shareDailyTitle: TextStyle = bananaTextStyle(TypeFace.Luckiest, 44f, FontWeight.Normal, 44f),
    val shareDailyDate: TextStyle = bananaTextStyle(TypeFace.Fredoka, 17f, FontWeight.SemiBold, 17f),
    val shareDailyBoardLabel: TextStyle = bananaTextStyle(TypeFace.Fredoka, 14f, FontWeight.Bold, 14f),
    /** 13b "4/5": Luckiest 88px/0.9 (outlined); "38.4 s" 700 22px/1; streak pill 700 17px/1. */
    val shareDailyScore: TextStyle = bananaTextStyle(TypeFace.Luckiest, 88f, FontWeight.Normal, 79.2f),
    val shareDailyTime: TextStyle = bananaTextStyle(TypeFace.Fredoka, 22f, FontWeight.Bold, 22f),
    val shareDailyStreak: TextStyle = bananaTextStyle(TypeFace.Fredoka, 17f, FontWeight.Bold, 17f),
    /** 17 "Closet": Luckiest 32px/1; "Kiki is wearing the Crown…" 500 15px/21 (name 700). */
    val closetTitle: TextStyle = bananaTextStyle(TypeFace.Luckiest, 32f, FontWeight.Normal, 32f),
    val closetBlurb: TextStyle = bananaTextStyle(TypeFace.Fredoka, 15f, FontWeight.Medium, 21f),
    /** 18 "Your peels" 600 14px/16.8, "23" Luckiest 44px/1. */
    val peelsLabel: TextStyle = bananaTextStyle(TypeFace.Fredoka, 14f, FontWeight.SemiBold, 16.8f),
    val peelsBalance: TextStyle = bananaTextStyle(TypeFace.Luckiest, 44f, FontWeight.Normal, 44f),
    /** 18 earn rows: "+2" 700 16px/1, text 400 15px/19.5; spend line 500 13px/18.85. */
    val earnAmount: TextStyle = bananaTextStyle(TypeFace.Fredoka, 16f, FontWeight.Bold, 16f),
    val earnText: TextStyle = bananaTextStyle(TypeFace.Fredoka, 15f, FontWeight.Normal, 19.5f),
    val spendLine: TextStyle = bananaTextStyle(TypeFace.Fredoka, 13f, FontWeight.Medium, 18.85f),
    /** 18 history: "+1" 700 14px/1, "New best" / "14:02" 500 14px/1. */
    val historyAmount: TextStyle = bananaTextStyle(TypeFace.Fredoka, 14f, FontWeight.Bold, 14f),
    val historyText: TextStyle = bananaTextStyle(TypeFace.Fredoka, 14f, FontWeight.Medium, 14f),
    /** 19 "Unlock Blitz?" Luckiest 30px/1; body 400 16px/23.2; cost 600 15px/18; shortfall 600 15px/21. */
    val unlockTitle: TextStyle = bananaTextStyle(TypeFace.Luckiest, 30f, FontWeight.Normal, 30f),
    val unlockBody: TextStyle = bananaTextStyle(TypeFace.Fredoka, 16f, FontWeight.Normal, 23.2f),
    val costLine: TextStyle = bananaTextStyle(TypeFace.Fredoka, 15f, FontWeight.SemiBold, 18f),
    val shortfall: TextStyle = bananaTextStyle(TypeFace.Fredoka, 15f, FontWeight.SemiBold, 21f),
    /** 05 "Your best 8 · Kiki 9" Luckiest 24px/1; Daily badge 700 13px/1 ("4"), "New" 700 12px/1. */
    val homeBest: TextStyle = bananaTextStyle(TypeFace.Luckiest, 24f, FontWeight.Normal, 24f),
    val dailyBadge: TextStyle = bananaTextStyle(TypeFace.Fredoka, 13f, FontWeight.Bold, 13f),
    val dailyBadgeNew: TextStyle = bananaTextStyle(TypeFace.Fredoka, 12f, FontWeight.Bold, 12f),
    /** 16 card labels 600 13px/1.2; best number Luckiest 28px/1, its mode 500 12px/1.2. */
    val recordsLabel: TextStyle = bananaTextStyle(TypeFace.Fredoka, 13f, FontWeight.SemiBold, 15.6f),
    val recordsBest: TextStyle = bananaTextStyle(TypeFace.Luckiest, 28f, FontWeight.Normal, 28f),
    val recordsMode: TextStyle = bananaTextStyle(TypeFace.Fredoka, 12f, FontWeight.Medium, 14.4f),
    /** 16 stat value Luckiest 24px/1; "Last 50 scores" 600 14px/1.2; "Kiki 9" 700 11px/1; axis 500 10px/1. */
    val recordsStat: TextStyle = bananaTextStyle(TypeFace.Luckiest, 24f, FontWeight.Normal, 24f),
    val recordsChartTitle: TextStyle = bananaTextStyle(TypeFace.Fredoka, 14f, FontWeight.SemiBold, 16.8f),
    val recordsKikiLine: TextStyle = bananaTextStyle(TypeFace.Fredoka, 11f, FontWeight.Bold, 11f),
    val recordsAxis: TextStyle = bananaTextStyle(TypeFace.Fredoka, 10f, FontWeight.Medium, 10f),
    /** 20a section header 600 14px/1.2 (jungle). 20b "Reset" 700 16px/1. */
    val settingsSection: TextStyle = bananaTextStyle(TypeFace.Fredoka, 14f, FontWeight.SemiBold, 16.8f),
    val dangerButton: TextStyle = bananaTextStyle(TypeFace.Fredoka, 16f, FontWeight.Bold, 16f),
    /** 21 "Banana Brain" Luckiest 26px/1; tagline 500 14px/1.3; blurb 400 15px/1.5; data card 700 16px/1.2 + 400 14px/1.5. */
    val aboutName: TextStyle = bananaTextStyle(TypeFace.Luckiest, 26f, FontWeight.Normal, 26f),
    val aboutTagline: TextStyle = bananaTextStyle(TypeFace.Fredoka, 14f, FontWeight.Medium, 18.2f),
    val aboutBlurb: TextStyle = bananaTextStyle(TypeFace.Fredoka, 15f, FontWeight.Normal, 22.5f),
    val aboutCardTitle: TextStyle = bananaTextStyle(TypeFace.Fredoka, 16f, FontWeight.Bold, 19.2f),
    val aboutCardBody: TextStyle = bananaTextStyle(TypeFace.Fredoka, 14f, FontWeight.Normal, 21f),
    /** 01 bubble 600 18px/1.3; headline Luckiest 38px/1.05 (text-wrap: balance); body 400 17px/1.45. */
    /** 01 "Show me": Luckiest 28px/1. */
    val onboardButton: TextStyle = bananaTextStyle(TypeFace.Luckiest, 28f, FontWeight.Normal, 28f),
    val onboardBubble: TextStyle = bananaTextStyle(TypeFace.Fredoka, 18f, FontWeight.SemiBold, 23.4f),
    val onboardHeadline: TextStyle = bananaTextStyle(TypeFace.Luckiest, 38f, FontWeight.Normal, 39.9f)
        .copy(lineBreak = LineBreak.Heading),
    // Greedy line breaks, as the browser lays out "text-wrap: pretty" here (Compose's default balances).
    val onboardBody: TextStyle = bananaTextStyle(TypeFace.Fredoka, 17f, FontWeight.Normal, 24.65f).copy(lineBreak = LineBreak.Simple),
    /** 03 title Luckiest 34px/1.05; rows 400 16px/1.4. */
    val explainerTitle: TextStyle = bananaTextStyle(TypeFace.Luckiest, 34f, FontWeight.Normal, 35.7f)
        .copy(lineBreak = LineBreak.Heading),
    val explainerRow: TextStyle = bananaTextStyle(TypeFace.Fredoka, 16f, FontWeight.Normal, 22.4f).copy(lineBreak = LineBreak.Simple),
    /** 04 / 11c / 23f canvas notes (screenshot tests only): label mono 700 13px, note 500 12px/1.35. */
    val adCanvasNote: TextStyle = bananaTextStyle(TypeFace.Fredoka, 12f, FontWeight.Medium, 16.2f),
    /** 02 "How to play" Luckiest 24px/1; coach 600 17px/1.35; Kiki's tip 500 15px/1.35. */
    val tutorialTitle: TextStyle = bananaTextStyle(TypeFace.Luckiest, 24f, FontWeight.Normal, 24f),
    val coach: TextStyle = bananaTextStyle(TypeFace.Fredoka, 17f, FontWeight.SemiBold, 22.95f).copy(lineBreak = LineBreak.Simple),
    val tutorialTip: TextStyle = bananaTextStyle(TypeFace.Fredoka, 15f, FontWeight.Medium, 20.25f).copy(lineBreak = LineBreak.Simple),
) {
    /** Every style by name, for the line-height and font-resolution tests. */
    fun all(): Map<String, TextStyle> = linkedMapOf(
        "displayXl" to displayXl, "displayL" to displayL, "headline" to headline,
        "buttonXl" to buttonXl, "buttonL" to buttonL, "title" to title, "tileNumber" to tileNumber,
        "topAppBar" to topAppBar, "bodyL" to bodyL, "body" to body, "label" to label,
        "caption" to caption, "navLabel" to navLabel,
        "tileNumberTwoDigit" to tileNumberTwoDigit, "buttonSubLabel" to buttonSubLabel,
        "buttonLoading" to buttonLoading, "textButton" to textButton, "peelsCount" to peelsCount,
        "chip" to chip, "powerUp" to powerUp, "costPill" to costPill, "small" to small,
        "timerLabel" to timerLabel, "navSelected" to navSelected, "navUnselected" to navUnselected,
        "listTitle" to listTitle, "listSubtitle" to listSubtitle, "segment" to segment,
        "outfitName" to outfitName, "outfitStatus" to outfitStatus, "outfitPrice" to outfitPrice,
        "bubble" to bubble, "snackbar" to snackbar, "snackbarAction" to snackbarAction,
        "adLabel" to adLabel, "adCaption" to adCaption,
        "playTitle" to playTitle, "pill" to pill, "celebrate" to celebrate,
        "celebratePill" to celebratePill, "sheetTitle" to sheetTitle, "sheetBody" to sheetBody,
        "infoRow" to infoRow, "buttonM" to buttonM, "buttonS" to buttonS,
        "dialogTitle" to dialogTitle, "dialogBody" to dialogBody,
        "gameOverTitle" to gameOverTitle, "scoreLabel" to scoreLabel, "scoreNumber" to scoreNumber,
        "scoreBest" to scoreBest, "scoreMeta" to scoreMeta, "newBestBadge" to newBestBadge,
        "secondChanceTitle" to secondChanceTitle, "secondChanceBody" to secondChanceBody,
        "optionButton" to optionButton, "usedLine" to usedLine, "playAgain" to playAgain,
        "kikiDropsTitle" to kikiDropsTitle, "vsLabel" to vsLabel, "vsWord" to vsWord,
        "rewardPill" to rewardPill, "shareButton" to shareButton, "shareTitle" to shareTitle,
        "shareNumber" to shareNumber, "shareVs" to shareVs, "shareDate" to shareDate,
        "shareAppName" to shareAppName, "shareTagline" to shareTagline,
        "dailyDate" to dailyDate, "streakTitle" to streakTitle, "weekLabel" to weekLabel,
        "dailyBananaLabel" to dailyBananaLabel, "dailyRule" to dailyRule, "buttonResult" to buttonResult,
        "buttonCompactS" to buttonCompactS, "resultTitle" to resultTitle, "boardRowN" to boardRowN,
        "boardRowLabel" to boardRowLabel, "boardRowTime" to boardRowTime, "resultLabel" to resultLabel,
        "resultValue" to resultValue, "finishLine" to finishLine, "nextIn" to nextIn,
        "doneTitle" to doneTitle, "streakChip" to streakChip, "nextLabel" to nextLabel,
        "countdown" to countdown, "nextNote" to nextNote, "shareDailyTitle" to shareDailyTitle,
        "shareDailyDate" to shareDailyDate, "shareDailyBoardLabel" to shareDailyBoardLabel,
        "shareDailyScore" to shareDailyScore, "shareDailyTime" to shareDailyTime,
        "shareDailyStreak" to shareDailyStreak, "closetTitle" to closetTitle, "closetBlurb" to closetBlurb,
        "peelsLabel" to peelsLabel, "peelsBalance" to peelsBalance, "earnAmount" to earnAmount,
        "earnText" to earnText, "spendLine" to spendLine, "historyAmount" to historyAmount,
        "historyText" to historyText, "unlockTitle" to unlockTitle, "unlockBody" to unlockBody,
        "costLine" to costLine, "shortfall" to shortfall,
        "onboardButton" to onboardButton, "onboardBubble" to onboardBubble, "onboardHeadline" to onboardHeadline, "onboardBody" to onboardBody,
        "tutorialTitle" to tutorialTitle, "coach" to coach, "tutorialTip" to tutorialTip,
        "homeBest" to homeBest, "dailyBadge" to dailyBadge, "dailyBadgeNew" to dailyBadgeNew,
        "recordsLabel" to recordsLabel, "recordsBest" to recordsBest, "recordsMode" to recordsMode,
        "recordsStat" to recordsStat, "recordsChartTitle" to recordsChartTitle,
        "recordsKikiLine" to recordsKikiLine, "recordsAxis" to recordsAxis,
        "settingsSection" to settingsSection, "dangerButton" to dangerButton,
        "aboutName" to aboutName, "aboutTagline" to aboutTagline, "aboutBlurb" to aboutBlurb,
        "aboutCardTitle" to aboutCardTitle, "aboutCardBody" to aboutCardBody,
        "explainerTitle" to explainerTitle, "explainerRow" to explainerRow, "adCanvasNote" to adCanvasNote,
    )
}
