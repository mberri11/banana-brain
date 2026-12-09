# Content — Banana Brain

All content is JSON in repo-root `content/`, copied into assets by the `copyContent` Gradle task, validated by `ContentValidationTest`. Generated in the studio chat, never hand-edited.

`content/banana.json` — every number the game uses: grid, timer, modes, power-ups, ledger amounts, outfits (+ drawable naming rule), Kiki pose rules, colour-blind shapes, ad pacing.
Copy is final in the design specs (Kiki's lines are UI strings → strings.xml, not content).
**Missing:** nothing. Content is not the bottleneck for this app.
