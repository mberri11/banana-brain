# Sound — Banana Brain

All audio is synthesized from code (`tools/sound/make_sounds.py`, numpy) — the studio owns every sample, no licences, no attribution.
Files are in `design/android/raw/` (OGG Vorbis, 44.1 kHz mono). Copy them to `app/src/main/res/raw/` unchanged.
Re-generate (deterministic): `python3 tools/sound/make_sounds.py banana design/android/raw`.

## Map (event → file)
| File | When | Notes |
|---|---|---|
| `sfx_tap_ui` | any UI button | tick haptic pairs with it |
| `sfx_deal` | board appears (MEMORIZE enters) |  |
| `sfx_blitz_hide` | Blitz: all tiles hide after 0.6 s |  |
| `sfx_peel` | correct peel (and tap 1) | rate = 0.9 + 0.04·k for the k-th peel, cap 1.3 |
| `sfx_munch` | recall timer running — every 25 % of the banana eaten | quiet, 0.5 volume |
| `sfx_bonk` | wrong tap (with splat) |  |
| `sfx_splat` | wrong tile turns into splat |  |
| `sfx_clear` | LEVEL_CLEAR | double tick |
| `sfx_kiki_chatter` | Home: tap Kiki / taunt pose shown |  |
| `sfx_kiki_laugh` | FAIL_REVEAL and game over without new best |  |
| `sfx_kiki_clap` | new best, daily complete |  |
| `sfx_kiki_shock` | Kiki drops his banana (12), first frame |  |
| `sfx_banana_thud` | Kiki's banana hits the floor (12) |  |
| `sting_fanfare` | Kiki drops screen, after the thud | music off under the sting, back after |
| `sfx_steal` | Steal his banana used |  |
| `sfx_game_over` | GAME_OVER | heavy haptic |
| `sfx_new_best` | game over with a new best | instead of sfx_game_over |
| `sfx_daily_done` | Daily Bunch result |  |
| `sfx_outfit` | buy / wear an outfit |  |
| `sfx_peels_earned` | any + peels ledger entry shown |  |
| `sfx_unlock` | mode unlocked |  |
| `music_jungle_loop` | every non-play screen, onboarding included (one continuous loop: it never stops and restarts between Home, Settings, About…); loops | ducks −6 dB (×0.5) on play screens; off under the 11 / 12 stings, back after; off with Music setting |

## Rules
- SFX: one `SoundPool` (maxStreams 6, USAGE_GAME), all files preloaded in `core/audio` at app start. Pitch variation = SoundPool `rate`, never extra files.
- Music scenes: every non-play screen = full (0.35); play screens = ducked ×0.5; 11 game over and 12 Kiki drops = off while the sting plays, then back where it stopped (keeps audio focus).
- Music: one looping player (`MediaPlayer` with `isLooping = true`, or `SoundPool` loop for ≤ 5 s loops). Loops are cut to bar length and crossfaded at the seam. Pause on `ON_STOP`, while any full-screen ad is showing, and when the setting is off.
- Volumes: SFX 1.0, music 0.35, ambience loops as noted. Duck music −6 dB (×0.5) on the play screen unless noted.
- Respect ringer silent/vibrate mode for SFX; the Sound / Music switches gate everything.
- Haptics are listed on the LOGIC board; play the haptic and the sound from the same event, never from two places.

## Swapping a sound later
Change the recipe in `make_sounds.py` in the studio chat, regenerate, replace the one file. File names never change.
