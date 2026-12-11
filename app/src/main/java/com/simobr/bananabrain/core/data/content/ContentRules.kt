package com.simobr.bananabrain.core.data.content

import com.simobr.bananabrain.core.domain.model.Mode
import com.simobr.bananabrain.core.domain.rules.AdRules
import com.simobr.bananabrain.core.domain.rules.EconomyRules
import com.simobr.bananabrain.core.domain.rules.GameRules
import com.simobr.bananabrain.core.domain.rules.KIKI_BEAT_SCORE
import com.simobr.bananabrain.core.domain.rules.LogicOnly
import com.simobr.bananabrain.core.domain.rules.RunRules
import kotlin.math.roundToLong

private const val MS_PER_S = 1_000L
private const val S_PER_MIN = 60L
private const val S_PER_H = 3_600L

/**
 * Content → domain rules. Throws when a referenced mode or power-up is missing, or when "kikiLine"
 * is not [KIKI_BEAT_SCORE] (the one Kiki threshold lives in core/domain).
 */
fun BananaContent.toGameRules(): GameRules {
    require(kikiLine == KIKI_BEAT_SCORE) { "kikiLine $kikiLine != KIKI_BEAT_SCORE $KIKI_BEAT_SCORE" }
    val endless = mode(Mode.ENDLESS)
    val steal = powerUp(POWER_UP_STEAL)
    val secondChance = powerUp(POWER_UP_SECOND_CHANCE)
    return GameRules(
        run = RunRules(
            startN = requireNotNull(endless.startN) { "ENDLESS.startN" },
            lives = requireNotNull(endless.lives) { "ENDLESS.lives" },
            nMax = grid.nMax,
            timerBaseMs = timer.baseS.toMs(),
            timerPerNumberMs = timer.perNumberS.toMs(),
            tickLastSeconds = timer.tickLastSeconds,
            blitzFlashMs = requireNotNull(mode(Mode.BLITZ).flashS) { "BLITZ.flashS" }.toMs(),
            stealRevealMs = requireNotNull(steal.revealS) { "steal.revealS" }.toMs(),
            secondChanceLives = requireNotNull(secondChance.lives) { "second_chance.lives" },
            levelClearMs = LogicOnly.LEVEL_CLEAR_MS,
            failRevealMs = LogicOnly.FAIL_REVEAL_MS,
            dailyBoards = requireNotNull(mode(Mode.DAILY).boards) { "DAILY.boards" },
            dailyLivesPerBoard = requireNotNull(mode(Mode.DAILY).livesPerBoard) { "DAILY.livesPerBoard" },
            pinkBelowFraction = timer.pinkBelowFraction,
            nervousFromN = nervousFromN,
            touchDp = grid.touchDp,
        ),
        economy = EconomyRules(
            dailyOpen = ledger.dailyOpen,
            newBest = ledger.newBest,
            beatKiki = ledger.beatKiki,
            dailyComplete = ledger.dailyComplete,
            adRewardFirstOfDay = ledger.adRewardFirstOfDay,
            adRewardAfter = ledger.adRewardAfter,
            stealCost = -ledger.steal,
            secondChanceCost = -ledger.secondChance,
            unlockCost = mapOf(Mode.BLITZ to -ledger.unlockBlitz, Mode.REVERSE to -ledger.unlockReverse),
            outfitCost = outfits.associate { it.id to it.peels },
            defaultOutfitId = outfits.single { it.peels == 0 }.id,
            outfitNames = outfits.associate { it.id to it.name },
        ),
        ads = AdRules(
            interstitialEveryNthGameOver = ads.interstitialEveryNthGameOver,
            interstitialMinGapMs = ads.interstitialMinGapS * MS_PER_S,
            afterRewardedGapMs = ads.afterRewardedGapS * MS_PER_S,
            rewardedPerDay = ads.rewardedPerDay,
            rewardedGapMs = ads.rewardedGapS * MS_PER_S,
            appOpenFromSession = ads.appOpenFromSession,
            appOpenGapMs = ads.appOpenGapH * S_PER_H * MS_PER_S,
            sessionGapMs = ads.sessionGapMin * S_PER_MIN * MS_PER_S,
        ),
    )
}

const val POWER_UP_STEAL = "steal"
const val POWER_UP_SECOND_CHANCE = "second_chance"

fun BananaContent.mode(mode: Mode): ModeContent = modeRules.single { it.id == mode.name }

fun BananaContent.powerUp(id: String): PowerUpContent = powerUps.single { it.id == id }

private fun Double.toMs(): Long = (this * MS_PER_S).roundToLong()
