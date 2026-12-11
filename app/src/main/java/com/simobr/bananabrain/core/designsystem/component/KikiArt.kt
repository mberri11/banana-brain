// GENERATED from the kiki_<pose>[_<outfit>].xml drawables (design/android/drawable). Do not edit by hand.
package com.simobr.bananabrain.core.designsystem.component

import androidx.annotation.DrawableRes
import com.simobr.bananabrain.R

/** Kiki poses (LOGIC: Kiki poses + mood). */
enum class KikiPose {
    /** Home default, Closet, Daily bg */
    Idle,
    /** Home while best < 9, onboarding */
    Taunt,
    /** on the recall timer */
    Eating,
    /** N ≥ 8; Home when best = 9 */
    Nervous,
    /** first clear of 9 in a mode */
    Shocked,
    /** wrong tap, timeout, game over */
    Laughing,
    /** daily complete, new best */
    Clapping,
    /** widget, nothing played today */
    Sleeping,
    /** Home when best > 9 (1b idle, grumpy face) */
    Grumpy,
}

/** Kiki looks: no outfit + the six Closet outfits. */
enum class KikiOutfit {
    /** no outfit (always owned) */
    None,
    /** outfit_party_hat */
    PartyHat,
    /** outfit_sunglasses */
    Sunglasses,
    /** outfit_lab_coat */
    LabCoat,
    /** outfit_boxing_gloves */
    BoxingGloves,
    /** outfit_crown */
    Crown,
    /** outfit_bow_tie */
    BowTie,
    ;

    companion object {
        /** Content outfit id ("party_hat") → Kiki look; "default" and unknown ids → no outfit. */
        fun fromContentId(id: String?): KikiOutfit {
            val name = id?.split('_')?.joinToString("") { part -> part.replaceFirstChar { it.uppercase() } }
            return entries.firstOrNull { it.name == name } ?: None
        }
    }
}

/** The VectorDrawable for one pose in one look. Never recolour or redraw Kiki. */
@DrawableRes
fun kikiDrawable(pose: KikiPose, outfit: KikiOutfit): Int = when (pose) {
    KikiPose.Idle -> when (outfit) {
        KikiOutfit.None -> R.drawable.kiki_idle
        KikiOutfit.PartyHat -> R.drawable.kiki_idle_party
        KikiOutfit.Sunglasses -> R.drawable.kiki_idle_sunglasses
        KikiOutfit.LabCoat -> R.drawable.kiki_idle_labcoat
        KikiOutfit.BoxingGloves -> R.drawable.kiki_idle_gloves
        KikiOutfit.Crown -> R.drawable.kiki_idle_crown
        KikiOutfit.BowTie -> R.drawable.kiki_idle_bowtie
    }
    KikiPose.Taunt -> when (outfit) {
        KikiOutfit.None -> R.drawable.kiki_taunt
        KikiOutfit.PartyHat -> R.drawable.kiki_taunt_party
        KikiOutfit.Sunglasses -> R.drawable.kiki_taunt_sunglasses
        KikiOutfit.LabCoat -> R.drawable.kiki_taunt_labcoat
        KikiOutfit.BoxingGloves -> R.drawable.kiki_taunt_gloves
        KikiOutfit.Crown -> R.drawable.kiki_taunt_crown
        KikiOutfit.BowTie -> R.drawable.kiki_taunt_bowtie
    }
    KikiPose.Eating -> when (outfit) {
        KikiOutfit.None -> R.drawable.kiki_eating
        KikiOutfit.PartyHat -> R.drawable.kiki_eating_party
        KikiOutfit.Sunglasses -> R.drawable.kiki_eating_sunglasses
        KikiOutfit.LabCoat -> R.drawable.kiki_eating_labcoat
        KikiOutfit.BoxingGloves -> R.drawable.kiki_eating_gloves
        KikiOutfit.Crown -> R.drawable.kiki_eating_crown
        KikiOutfit.BowTie -> R.drawable.kiki_eating_bowtie
    }
    KikiPose.Nervous -> when (outfit) {
        KikiOutfit.None -> R.drawable.kiki_nervous
        KikiOutfit.PartyHat -> R.drawable.kiki_nervous_party
        KikiOutfit.Sunglasses -> R.drawable.kiki_nervous_sunglasses
        KikiOutfit.LabCoat -> R.drawable.kiki_nervous_labcoat
        KikiOutfit.BoxingGloves -> R.drawable.kiki_nervous_gloves
        KikiOutfit.Crown -> R.drawable.kiki_nervous_crown
        KikiOutfit.BowTie -> R.drawable.kiki_nervous_bowtie
    }
    KikiPose.Shocked -> when (outfit) {
        KikiOutfit.None -> R.drawable.kiki_shocked
        KikiOutfit.PartyHat -> R.drawable.kiki_shocked_party
        KikiOutfit.Sunglasses -> R.drawable.kiki_shocked_sunglasses
        KikiOutfit.LabCoat -> R.drawable.kiki_shocked_labcoat
        KikiOutfit.BoxingGloves -> R.drawable.kiki_shocked_gloves
        KikiOutfit.Crown -> R.drawable.kiki_shocked_crown
        KikiOutfit.BowTie -> R.drawable.kiki_shocked_bowtie
    }
    KikiPose.Laughing -> when (outfit) {
        KikiOutfit.None -> R.drawable.kiki_laughing
        KikiOutfit.PartyHat -> R.drawable.kiki_laughing_party
        KikiOutfit.Sunglasses -> R.drawable.kiki_laughing_sunglasses
        KikiOutfit.LabCoat -> R.drawable.kiki_laughing_labcoat
        KikiOutfit.BoxingGloves -> R.drawable.kiki_laughing_gloves
        KikiOutfit.Crown -> R.drawable.kiki_laughing_crown
        KikiOutfit.BowTie -> R.drawable.kiki_laughing_bowtie
    }
    KikiPose.Clapping -> when (outfit) {
        KikiOutfit.None -> R.drawable.kiki_clapping
        KikiOutfit.PartyHat -> R.drawable.kiki_clapping_party
        KikiOutfit.Sunglasses -> R.drawable.kiki_clapping_sunglasses
        KikiOutfit.LabCoat -> R.drawable.kiki_clapping_labcoat
        KikiOutfit.BoxingGloves -> R.drawable.kiki_clapping_gloves
        KikiOutfit.Crown -> R.drawable.kiki_clapping_crown
        KikiOutfit.BowTie -> R.drawable.kiki_clapping_bowtie
    }
    KikiPose.Sleeping -> when (outfit) {
        KikiOutfit.None -> R.drawable.kiki_sleeping
        KikiOutfit.PartyHat -> R.drawable.kiki_sleeping_party
        KikiOutfit.Sunglasses -> R.drawable.kiki_sleeping_sunglasses
        KikiOutfit.LabCoat -> R.drawable.kiki_sleeping_labcoat
        KikiOutfit.BoxingGloves -> R.drawable.kiki_sleeping_gloves
        KikiOutfit.Crown -> R.drawable.kiki_sleeping_crown
        KikiOutfit.BowTie -> R.drawable.kiki_sleeping_bowtie
    }
    KikiPose.Grumpy -> when (outfit) {
        KikiOutfit.None -> R.drawable.kiki_grumpy
        KikiOutfit.PartyHat -> R.drawable.kiki_grumpy_party
        KikiOutfit.Sunglasses -> R.drawable.kiki_grumpy_sunglasses
        KikiOutfit.LabCoat -> R.drawable.kiki_grumpy_labcoat
        KikiOutfit.BoxingGloves -> R.drawable.kiki_grumpy_gloves
        KikiOutfit.Crown -> R.drawable.kiki_grumpy_crown
        KikiOutfit.BowTie -> R.drawable.kiki_grumpy_bowtie
    }
}
