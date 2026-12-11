package com.simobr.bananabrain.core.domain.rules

/**
 * Kiki's line (LOGIC "Kiki's line is 9"): the one threshold for beating Kiki. Clearing N = 9 is
 * the moment 12 fires (first time in a mode); a saved run with score ≥ 9 counts as beating him
 * (timesBeatKiki) and is a pink bar on 16. content/banana.json "kikiLine" must say the same
 * (checked when the content is loaded).
 */
const val KIKI_BEAT_SCORE = 9

/** True when a run's score (highest N cleared) beats Kiki. */
fun beatsKiki(score: Int): Boolean = score >= KIKI_BEAT_SCORE
