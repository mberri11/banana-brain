package com.simobr.bananabrain.core.domain

import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.rules.AdRules
import com.simobr.bananabrain.core.domain.rules.EconomyRules
import com.simobr.bananabrain.core.domain.rules.GameRules
import com.simobr.bananabrain.core.domain.rules.RunRules

/**
 * The numbers of docs/LOGIC.md, typed in from the board (and the outfit ids from content).
 * Domain tests run on these; ContentValidationTest checks content/banana.json produces exactly this.
 */
object Logic {
    val run = RunRules(
        startN = 4,
        lives = 3,
        nMax = 35,
        kikiLine = 9,
        timerBaseMs = 2_000,
        timerPerNumberMs = 1_200,
        tickLastSeconds = 3,
        blitzFlashMs = 600,
        stealRevealMs = 800,
        secondChanceLives = 1,
        levelClearMs = 600,
        failRevealMs = 1_200,
        dailyBoards = listOf(5, 6, 7, 8, 9),
        dailyLivesPerBoard = 1,
        pinkBelowFraction = 0.25,
        nervousFromN = 8,
        touchDp = 56,
    )

    val economy = EconomyRules(
        dailyOpen = 2,
        newBest = 1,
        beatKiki = 5,
        dailyComplete = 3,
        adRewardFirstOfDay = 3,
        adRewardAfter = 2,
        stealCost = 2,
        secondChanceCost = 3,
        unlockCost = mapOf(Mode.BLITZ to 10, Mode.REVERSE to 10),
        outfitCost = mapOf(
            "default" to 0,
            "party_hat" to 8,
            "sunglasses" to 8,
            "lab_coat" to 8,
            "boxing_gloves" to 8,
            "crown" to 8,
            "bow_tie" to 8,
        ),
        defaultOutfitId = "default",
        outfitNames = mapOf(
            "default" to "Default",
            "party_hat" to "Party hat",
            "sunglasses" to "Sunglasses",
            "lab_coat" to "Lab coat",
            "boxing_gloves" to "Boxing gloves",
            "crown" to "Crown",
            "bow_tie" to "Bow tie",
        ),
    )

    val ads = AdRules(
        interstitialEveryNthGameOver = 3,
        interstitialMinGapMs = 180_000,
        afterRewardedGapMs = 60_000,
        rewardedPerDay = 5,
        rewardedGapMs = 180_000,
        appOpenFromSession = 3,
        appOpenGapMs = 4 * 3_600_000L,
        sessionGapMs = 30 * 60_000L,
    )

    val rules = GameRules(run, economy, ads)
}
