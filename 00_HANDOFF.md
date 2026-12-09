# Banana Brain — kit handoff

**What it is:** A chimp memory test. Numbers flash on the board, hide under bananas, and you peel them back in order before Kiki the chimp finishes his snack. Kiki's record is 9 — beat him.
**Signature moment:** Kiki drops his banana (screen 12) the first time you clear N = 9 in a mode — the "I beat Kiki: 10 vs 9" share card.
**Package:** `com.simobr.bananabrain` · Kotlin + Compose + M3 · Android only · offline · AdMob only · rated 13+.
**Build:** ~25.5 working days in Claude Code. **Bottleneck:** Device feel (timer, tile touch, haptics). Content is tiny.

## What is in this kit
| Path | What |
|---|---|
| `CLAUDE.md` | Rules for Claude Code — goes to the repo root |
| `docs/BUILD_PLAN.md` | Phases, screens, days |
| `docs/LOGIC.md` | LOGIC board verbatim + kit decisions (source of truth) |
| `docs/SOUND.md` | Every sound → event, playback rules |
| `docs/CONTENT.md` | Content files, schema, what is still missing |
| `prompts/P00…` | One Claude Code prompt per phase, each ends with STOP |
| `content/` | Data JSON (repo root `content/`, copied into assets) |
| `design/screens/` + `design/specs/` | Every frame 1080×2400 + exact spec text |
| `design/DESIGN_HANDOFF.txt` | Full canvas text |
| `design/TOKENS.md`, `design/tokens.json` | Tokens |
| `design/android/drawable/` | Icons, illustrations, launcher layers (VectorDrawable) |
| `design/android/font/` | Static TTFs (Luckiest Guy (display, buttons, tile numbers) + Fredoka 400/500/600/700 (everything else)) + licences in `design/fonts_licences/` (OFL / Apache 2.0) |
| `design/android/raw/` | Sounds + music loop (OGG) |
| `design/svg/` | The cleaned SVG sources of every drawable |
| `design/boards/` | Full-canvas tiles (LOGIC, tokens, components, icons, store frames) |
| `design/source/` | Original Claude Design HTML |
| `design/store/play_store_icon_512.png` | Play icon |
| `tools/ref/` | Python reference model + golden JSON |
| `tools/design_compare.py` | Screenshot vs design report |
| `tools/sound/` | Synth + recipes for every sound |

## How to start (Simo)
1. Clone the `banana-brain` repo next to the other studio repos. The kit (`CLAUDE.md`, `docs/`, `prompts/`, `content/`, `design/`, `tools/`) is already in it.
2. Phone with USB debugging on: `adb devices` must list it. It is the device for every gate.
3. `pip install pillow numpy` (for `tools/design_compare.py`).
4. Open Claude Code in the repo and paste `prompts/P01_*.md`: Claude Code builds the Gradle project (wrapper + `app/` module) there. Roborazzi renders every screen at 360×800 dp, 3× in the JVM, so design compare needs no device.
5. Add to `local.properties` yourself (never in a prompt): signing values (`bananabrain.storeFile/storePassword/keyAlias/keyPassword`) before release; AdMob app id + unit ids (`bananabrain.admobAppId/bannerId/interstitialId/rewardedId/appOpenId/testDeviceIds`) before P12/P13.
6. One phase at a time; verify on the phone; then the next.

## Kit notes
- Share card (13) and widget (22) are not 360×800 frames, so they are not in design/screens. Read them in design/boards/ and design/source/banana_design.html.
- Kiki art: every pose × outfit is a ready VectorDrawable: kiki_<pose>[_<outfit>].xml (9 poses × 7 looks = 63). Never recolour or redraw Kiki.
- Colour-blind assist: shapes cb_1..cb_9 under numbers 1–9; 10+ = shape of (n−1) mod 9 + 1 with an underline (23i caption). Shapes #6B3E1F on the white sticker.
