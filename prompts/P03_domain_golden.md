# P03 — Pure domain + golden tests
Read: docs/LOGIC.md, content/*, tools/ref/*.py, tools/ref/banana_golden.json.
Scope: `core/domain` (pure Kotlin, no Android imports) + content loading in `core/data`. No UI.

Build: fnv1a64 + SplitMix64 (exact Kotlin on LOGIC), board(rng, n), Daily boards for a date, timer seconds, small-phone slot math, Endless/Blitz/Reverse state machine as a pure reducer (events: tapTile, tick, steal, secondChance, pause/resume), peels ledger rules, ad predicates (interstitial every 3rd game over, ≥180 s, not first session, ≥60 s after rewarded; rewarded 5/day 180 s apart; app-open from session 3, 4 h).

Tests:
1. `GoldenTest`: copy tools/ref/banana_golden.json to `app/src/test/resources/`; reproduce every value in it (same ids, same order, same numbers).
2. `ContentValidationTest`: load every file in `content/` with strict kotlinx.serialization (ignoreUnknownKeys = false) + semantic checks (every referenced id resolves, no orphans, counts as in content).
3. Reducer tests for every row of the state-machine table on LOGIC.

Verify (paste real output):
./gradlew :app:testDebugUnitTest ; echo EXIT=$?   # paste the test count
python3 tools/ref/banana_ref.py > /tmp/g.json && diff <(python3 -m json.tool /tmp/g.json) <(python3 -m json.tool tools/ref/banana_golden.json) && echo GOLDEN_UNCHANGED
grep -rn "import android" app/src/main/java/com/simobr/bananabrain/core/domain   # expect: nothing
grep -rnE "kotlin\.random|java\.util\.Random|SplittableRandom|Math\.random" app/src/main   # expect: nothing
Commit `phase/P03`. STOP.
