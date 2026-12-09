# P06 — Play: memorize, recall, clear, fail, steal sheet, pause, Blitz, Reverse, colour-blind assist
Read: CLAUDE.md "How a screen gets built", docs/LOGIC.md, and for each screen ID below its PNG in design/screens/, its .spec.txt in design/specs/, and its caption in design/screens-index.json.
Screens: 06,07,08,09,10,23d,23g,23h,23i
Scope: these screens + the components/domain they need. Nothing else.

Board: 5×7 slots, tile centre per LOGIC formula, rotation per tile, 56 dp touch box. Endless reducer from P03 drives everything. Timer with Kiki eating (eating pose), bar pink below 25 %, tick in the last 3 s. Pause covers the board.
Add a debug route that starts any mode at any N with a fixed seed.

Do, per screen: list the elements → build from core/designsystem → strings to strings.xml → Roborazzi test per frame (file name = frame name) → design_compare → fix → report remaining differences.
Sounds + haptics exactly as each caption and docs/SOUND.md.

Verify (paste real output):
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug ; echo EXIT=$?
./gradlew :app:recordRoborazziDebug && python3 tools/design_compare.py 06 07 08 09 10 23d 23g 23h 23i
grep -rnE "Color\(0x" app/src/main/java --include=*.kt | grep -v core/designsystem   # expect: nothing
grep -rnE "kotlin\.random|java\.util\.Random|SplittableRandom" app/src/main   # expect: nothing
grep -rnE 'Text\("[A-Za-z]' app/src/main/java --include=*.kt   # expect: nothing (strings.xml only)
Paste the REPORT.md table. Do not say anything "matches". Simo verifies on the phone.
Commit `phase/P06`. STOP.
