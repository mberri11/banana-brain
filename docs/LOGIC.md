# Banana Brain — LOGIC (source of truth)

## Kit decisions (made while building this kit — they override the board where they touch it)
- Share card (13) and widget (22) are not 360×800 frames, so they are not in design/screens. Read them in design/boards/ and design/source/banana_design.html.
- Kiki art: every pose × outfit is a ready VectorDrawable: kiki_<pose>[_<outfit>].xml (9 poses × 7 looks = 63). Never recolour or redraw Kiki.
- Colour-blind assist: shapes cb_1..cb_9 under numbers 1–9; 10+ = shape of (n−1) mod 9 + 1 with an underline (23i caption). Shapes #6B3E1F on the white sticker.
- Unlocks (Data shapes): only equippedOutfit is stored (DataStore). Owned modes and outfits are derived from the unlock_* / outfit_* ledger rows, so a purchase is one ledger insert.
- Rewarded with no ad loaded (P07 review): every rewarded button stays visible but disabled, with the sub-label "No ad right now" (the 23a caption wins over "hide").
- timesBeatKiki (12 caption) is not a stored field: Records (P10) counts it from saved runs (run_result rows with score ≥ 9 in that mode).
- Daily streak (P08 review): a day counts when its Daily was started and ended, finished or left early (the leave copy: "Today's try ends and counts as played"); only a skipped calendar day breaks it. daily_complete +3 still needs all 5 boards played (misses count). The Daily's boards read "Daily · board k of 5" in the header, not "Level N".

## The LOGIC board, verbatim from the design
```
2 · LOGIC board

The source of truth. If a screen disagrees with this board, this board wins.

The rule
Numbers hide under bananas. Peel them in order before Kiki finishes his snack. Kiki's banana is the timer.
Kiki's line is 9. Reaching N = 8: Kiki is nervous. Clearing N = 9 for the first time ever in a mode: Kiki drops his banana (signature screen 12, share card "I beat Kiki: 10 vs 9").
Play field
Fixed grid of 5 columns × 7 rows = 35 slots (64 dp each) inside the play area (320 × 448 dp).
Each tile sits centred in its slot with a random offset of up to 4 dp (dx, dy ∈ −4…+4 dp, integers).
Numbers go into random distinct slots, using a seeded RNG.
Each tile has a fixed rotation −15°…+15° (integer), set when the board is generated.
Touch box 56 × 56 dp, banana art ≈ 52 × 34 dp.
Small phones: slot = min(64 dp, playWidth / 5, playHeight / 7); tile = slot × 0.875, never below 48 dp.
State machine · Endless (Blitz / Reverse share it)
START
N = 4, lives 3
→
MEMORIZE
all N visible, no limit
tap 1
→
RECALL
timer 2.0 + 1.2 × N s
all N
→
LEVEL_CLEAR
0.6 s
N + 1
→
MEMORIZE
RECALL
wrong tap / time 0
→
FAIL_REVEAL
lives − 1, show all 1.2 s
lives > 0
→
MEMORIZE
SAME N, new layout
FAIL_REVEAL
lives = 0
→
GAME_OVER
score = highest N cleared
Second chance
→
MEMORIZE
same N, lives = 1
State	Event	Next	Effects
MEMORIZE	tap tile 1 (Reverse: tile N)	RECALL	tile peels, rest hide, timer starts, tick
MEMORIZE	tap other tile	MEMORIZE	nothing
MEMORIZE (Blitz)	0.6 s elapsed	RECALL	all hide incl. 1, timer starts, tick
RECALL	tap expected	RECALL / LEVEL_CLEAR	peel + tick; next = +1 (Reverse −1)
RECALL	tap wrong hidden tile	FAIL_REVEAL	splat + heavy
RECALL	timer = 0	FAIL_REVEAL	heavy, "Kiki ate it all!"
RECALL	Steal his banana	RECALL	timer paused in sheet; reveal 0.8 s
LEVEL_CLEAR	N = 9 first time in mode	KIKI_DROPS (12)	+5 peels, then Keep going → N = 10
LEVEL_CLEAR	0.6 s	MEMORIZE (N + 1)	double tick
FAIL_REVEAL	1.2 s, lives > 0	MEMORIZE (same N)	Kiki laughs
FAIL_REVEAL	lives = 0	GAME_OVER	heavy
GAME_OVER	Second chance (unused)	MEMORIZE (same N)	lives = 1, −3 peels or rewarded ad
GAME_OVER	Play again / Home / Back	START / Home	save RunResult, interstitial check
any in-run	Back / pause / app resumed	PAUSED (23d)	timer stops, board covered
Timer
time = 2.0 s + 1.2 s × N, linear, starts on entering RECALL. Kiki (Eating pose) eats the banana as time runs out. Bar turns pink below 25 % remaining.
N	4	5	6	7	8	9	10	11	12	13	14	15
seconds	6.8	8.0	9.2	10.4	11.6	12.8	14.0	15.2	16.4	17.6	18.8	20.0
Modes
Mode	Rules
ENDLESS (main)	Start at N = 4 numbers. Lives: 3, shown as 3 small bananas. MEMORIZE: all N visible, no time limit; ends when the player taps "1". RECALL: tile 1 peels and the rest hide; tap 2, 3 … N in order. Wrong tap or timer runs out: lose 1 life, all numbers revealed 1.2 s, Kiki laughs, then the SAME N is replayed on a new layout. All N tapped: level clear (0.6 s), then N + 1. 0 lives: game over. Score = highest N cleared.
DAILY BUNCH	5 boards with N = 5, 6, 7, 8, 9. Layouts seeded by the date: every player gets the same boards, offline. 1 life per board, no continues, once a day. A failed board is marked missed and the next board starts. No power-ups. Result = boards cleared + total time. Share card. +3 peels when completed.
BLITZ (unlock 10 peels)	Numbers show for only 0.6 s, then hide automatically. There is no "tap 1 to start". Rest as Endless.
REVERSE (unlock 10 peels)	Tap N → 1. Everything else as Endless.
Cap	N max = 35 (all slots). Clearing 35 replays 35.
Power-ups (once per level each)
Power-up	Effect	Cost
Steal his banana	Shows all unpeeled numbers again for 0.8 s. Recall only. Timer paused while the sheet is open.	2 peels or a rewarded ad
Second chance	After the last life is lost, continue with 1 life at the same N. Once per run. Not in Daily Bunch.	3 peels or a rewarded ad
If a rewarded ad fails or is closed early: no effect, power-up not consumed.
Economy · currency PEELS
Earn	Peels	Ledger reason
First open each day	+2	daily_open
New personal best (per run)	+1	new_best
First time you beat Kiki, each mode	+5	beat_kiki_{mode}
Completing Daily Bunch	+3	daily_complete
Rewarded ad, first of the day	+3	ad_reward
Rewarded ad, after that	+2	ad_reward
Spend	Peels	Ledger reason
Steal his banana	−2	steal
Second chance	−3	second_chance
Unlock Blitz	−10	unlock_blitz
Unlock Reverse	−10	unlock_reverse
Each Kiki outfit	−8	outfit_{id}
The currency is a ledger (amount, reason, timestamp); balance = sum of the ledger. No purchases, no "premium", no "remove ads" anywhere.
Ads · placements + studio rules
Format	Where	Rules
UMP consent	03 → 04	Runs before any ad request. MobileAds.initialize() only after canRequestAds().
Interstitial	Game over only (11c)	After every 3rd game over; ≥ 3 min apart; never in the first session; never within 60 s after a rewarded ad; never over gameplay; never on the Daily result.
Banner	Records only (16)	One adaptive anchored banner above the nav bar. Never on the play screen.
Rewarded	10, 11a, 18	Steal his banana, Second chance, "+3 peels". Only after an explicit tap. Max 5 per day, 3 min apart. Peels ad pays +3 first of the day, then +2.
App-open	23f	From the 3rd session, max once per 4 h, never when resuming mid-game.
Every placement is drawn on the canvas as a dashed pink box. The only network use is AdMob.
Daily seed + board generation
// Daily seed = hash(dateIso) → RNG; same seed gives the same 5 layouts.
// sc-camel-date-iso = local date "YYYY-MM-DD". hash = FNV-1a 64-bit over UTF-8 bytes.
fun fnv1a64(s: String): Long {
  var h = -0x340d631b7bdddcdbL            // 0xcbf29ce484222325
  for (b in s.encodeToByteArray()) { h = h xor (b.toLong() and 0xff); h *= 0x100000001b3L }
  return h
}
class SplitMix64(var s: Long) {          // pinned algorithm, never kotlin.random
  fun next(): Long { s += -0x61c8864680b583ebL; var z = s
    z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
    z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
    return z xor (z ushr 31) }
  fun nextInt(bound: Int) = ((next() ushr 1) % bound).toInt()
}
fun board(rng: SplitMix64, n: Int): List<Tile> {
  val slots = (0 until 35).toMutableList()
  for (i in 34 downTo 1) { val j = rng.nextInt(i + 1); slots[i] = slots[j].also { slots[j] = slots[i] } }
  return (1..n).map { k -> Tile(number = k, slot = slots[k - 1],
    dx = rng.nextInt(9) - 4, dy = rng.nextInt(9) - 4, rot = rng.nextInt(31) - 15) }
}
// Daily: val rng = SplitMix64(fnv1a64(dateIso)); boards = listOf(5,6,7,8,9).map { board(rng, it) }
// Endless/Blitz/Reverse: new SplitMix64(System.nanoTime()) per board (seed logged).
// Slot centre: x = (slot % 5) * 64 + 32 + dx, y = (slot / 5) * 64 + 32 + dy  (dp)
Data shapes
RunResult   { mode, score, durationMs, livesLeft, dateIso }
DailyState  { dateIso, boardsCleared, totalMs, completed }
LedgerEntry { amount, reason, timeMs }
Unlocks     { modes[], outfits[], equippedOutfit }

// also needed for the ad rules (DataStore)
AdState { sessionCount, lastInterstitialMs, gameOversSinceInterstitial,
          rewardedDateIso, rewardedTodayCount, lastRewardedMs, lastAppOpenMs }
Settings { sound, music, haptics, colourBlindAssist }

enum Mode { ENDLESS, DAILY, BLITZ, REVERSE }
balance = ledger.sumOf { it.amount }
Stats: best per mode, games played, average score, histogram of the last 50 scores, times you beat Kiki, daily streak. All derived from RunResult + DailyState.
Kiki poses + mood
Pose	When
1 Idle	Home default, Closet, widget awake
2 Taunt	Home while best < 9
Grumpy face	Home when best > 9
3 Eating	on the recall timer
4 Nervous	N ≥ 8; Home when best = 9
5 Shocked	first clear of 9 in a mode
6 Laughing	wrong tap, timeout, game over
7 Clapping	daily complete, new best
8 Sleeping	widget, nothing played today
Haptics
Event	Haptic
correct peel, tap 1, UI press	tick (EFFECT_TICK)
level clear, unlock, buy, reward	double tick (EFFECT_DOUBLE_CLICK)
wrong tap, timeout, game over, Kiki drops	heavy (EFFECT_HEAVY_CLICK)
last 3 s of timer	tick each second
All gated by Settings → Haptics.
Back (predictive back)
Screen	Back does
01, 05 Home	leave app
02 Tutorial	02b → 02a, 02a → 01
06–10 in run	Leave this run? (23d), unless nothing would be lost
10 sheet	close sheet, timer resumes
11 Game over	save, → Home
12 Kiki drops	= Keep going
14 / Daily in progress	confirm leave (counts as played)
15, 16, 17, 23b	→ Home / Play tab
18, 19, dialogs	close
Decisions made for this handoff
"10 vs 9": the share card and screen 12 show the level reached after clearing 9 (10) vs Kiki's 9. Stored score is still the highest N cleared.
Daily Bunch: a failed board is missed, the next board starts; all 5 are always played.
Interstitial check runs when leaving Game over, so it never covers the Second chance offer.
Kiki's timer is paused while the Steal sheet or pause dialog is open; the board is covered while paused.
Kiki claps on Game over only for a new personal best.
Small-phone slot fallback and N cap at 35 are additions, not in the original brief.
Session = cold start or foreground after ≥ 30 min in background.
```
