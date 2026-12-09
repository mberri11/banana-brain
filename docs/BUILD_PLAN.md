# Build plan — Banana Brain

15 phases. Each phase = one prompt file in `prompts/`, ends with a STOP, and is approved by Simo on a device before the next.
Order rule: foundation → the pure domain with golden tests → the core play screen → what it produces → the edges (onboarding, ads, widget) → release.

| Phase | Builds | Screens | Days |
|---|---|---|---|
| P00 | (Simo) clone the repo, phone with USB debugging, python3-numpy; no Android Studio, no emulator | — | 0.5 |
| P01 | Gradle, libraries, package skeleton, Hilt, Roborazzi + design_compare + JDK 21 tests working | — | 1 |
| P02 | Design system: fonts, tokens → Kotlin, icons, launcher icon, every component + a components sheet test | components board | 2.5 |
| P03 | Pure domain: SplitMix64, generator/engine, golden test, content loading + validation test | — | 2 |
| P04 | Persistence: Room + DataStore + repositories, ledger, reset progress | — | 1.5 |
| P05 | App shell: splash, edge-to-edge, nav, all routes (placeholders), predictive back, audio + haptics services | 00 | 1 |
| P06 | Play: memorize, recall, clear, fail, steal sheet, pause, Blitz, Reverse, colour-blind assist | 06,07,08,09,10,23d,23g,23h,23i | 3 |
| P07 | Game over, second chance, Kiki drops his banana, share card | 11a,11b,12 | 2 |
| P08 | Daily Bunch | 14,15,23b | 1.5 |
| P09 | Peels sheet, mode unlock dialogs, Closet | 17,18,19a,19b | 2 |
| P10 | Home (all moods), Records + stats, Settings, About | 05a,05b,16,20a,20b,21,23c | 2 |
| P11 | Splash, onboarding, tutorial | 00,01,02a,02b | 1 |
| P12 | AdMob + UMP + every ad state | 03,04,11c,23a,23e,23f | 2 |
| P13 | Home-screen widget (Glance), share card polish, edge states | boards: widget + share card | 1.5 |
| P14 | Release hardening: R8, baseline profile, store listing assets, data safety, closed test | — | 2 |

About **25.5 working days** of build. Real calendar time depends on how fast each gate is verified on a device.

**Bottleneck:** Device feel (timer, tile touch, haptics). Content is tiny.

## Parallel track (studio chat, not Claude Code)
- Content is final. Only work: store listing + screenshots.
- Store listing text + feature graphic + 8 phone screenshots (design has store frames in boards/source).

## Every phase ends the same way
1. `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` → report exit codes.
2. `./gradlew :app:recordRoborazziDebug` + `python3 tools/design_compare.py <IDs>` → paste the REPORT.md table (numbers, no verdicts).
3. The phase's grep checks → paste output.
4. Commit on branch `phase/Pxx`, list the files changed, then STOP and wait for Simo.
