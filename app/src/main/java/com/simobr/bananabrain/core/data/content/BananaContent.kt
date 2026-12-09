package com.simobr.bananabrain.core.data.content

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * content/banana.json, field for field. Every key is required unless the JSON itself leaves it
 * out for some entries of a list (modes, powerUps): those are nullable with a null default.
 */
@Serializable
data class BananaContent(
    val version: Int,
    val grid: GridContent,
    val timer: TimerContent,
    val kikiLine: Int,
    val nervousFromN: Int,
    /** The JSON "modes" array: per-mode rules (start N, lives, unlock price). */
    @SerialName("modes") val modeRules: List<ModeContent>,
    val powerUps: List<PowerUpContent>,
    val ledger: LedgerContent,
    val outfits: List<OutfitContent>,
    val kikiPoses: Map<String, String>,
    val drawableRule: String,
    val colourBlindShapes: List<String>,
    val ads: AdsContent,
)

@Serializable
data class GridContent(
    val cols: Int,
    val rows: Int,
    val slotDp: Int,
    val jitterDp: Int,
    val rotationDeg: Int,
    val touchDp: Int,
    val nMax: Int,
)

@Serializable
data class TimerContent(
    val baseS: Double,
    val perNumberS: Double,
    val pinkBelowFraction: Double,
    val tickLastSeconds: Int,
)

@Serializable
data class ModeContent(
    val id: String,
    val startN: Int? = null,
    val lives: Int? = null,
    val unlockPeels: Int? = null,
    val flashS: Double? = null,
    val boards: List<Int>? = null,
    val livesPerBoard: Int? = null,
    val reward: Int? = null,
)

@Serializable
data class PowerUpContent(
    val id: String,
    val peels: Int,
    val orRewardedAd: Boolean,
    val notInDaily: Boolean,
    val revealS: Double? = null,
    val lives: Int? = null,
    val oncePerLevel: Boolean? = null,
    val oncePerRun: Boolean? = null,
)

@Serializable
data class LedgerContent(
    @SerialName("daily_open") val dailyOpen: Int,
    @SerialName("new_best") val newBest: Int,
    @SerialName("beat_kiki_{mode}") val beatKiki: Int,
    @SerialName("daily_complete") val dailyComplete: Int,
    @SerialName("ad_reward_first_of_day") val adRewardFirstOfDay: Int,
    @SerialName("ad_reward_after") val adRewardAfter: Int,
    @SerialName("steal") val steal: Int,
    @SerialName("second_chance") val secondChance: Int,
    @SerialName("unlock_blitz") val unlockBlitz: Int,
    @SerialName("unlock_reverse") val unlockReverse: Int,
    @SerialName("outfit_{id}") val outfit: Int,
)

@Serializable
data class OutfitContent(
    val id: String,
    val name: String,
    val peels: Int,
    val drawableSuffix: String,
)

@Serializable
data class AdsContent(
    val interstitialEveryNthGameOver: Int,
    val interstitialMinGapS: Int,
    val afterRewardedGapS: Int,
    val rewardedPerDay: Int,
    val rewardedGapS: Int,
    val appOpenFromSession: Int,
    val appOpenGapH: Int,
    val bannerScreen: String,
    val sessionGapMin: Int,
)

/** Strict: an unknown key, a missing key or a wrong type is an error, never silently ignored. */
object ContentJson {
    val strict: Json = Json {
        ignoreUnknownKeys = false
        isLenient = false
        coerceInputValues = false
    }

    fun parseBanana(text: String): BananaContent = strict.decodeFromString(BananaContent.serializer(), text)
}
