package com.simobr.bananabrain.core.designsystem.catalog

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.component.AdPlaceholder
import com.simobr.bananabrain.core.designsystem.component.BananaIcon
import com.simobr.bananabrain.core.designsystem.component.BananaIconButton
import com.simobr.bananabrain.core.designsystem.component.BananaListRow
import com.simobr.bananabrain.core.designsystem.component.BananaNavigationBar
import com.simobr.bananabrain.core.designsystem.component.BananaSegmented
import com.simobr.bananabrain.core.designsystem.component.BananaSnackbar
import com.simobr.bananabrain.core.designsystem.component.BananaSwitch
import com.simobr.bananabrain.core.designsystem.component.BananaTextButton
import com.simobr.bananabrain.core.designsystem.component.BananaTile
import com.simobr.bananabrain.core.designsystem.component.DialogSurface
import com.simobr.bananabrain.core.designsystem.component.IconButtonTone
import com.simobr.bananabrain.core.designsystem.component.KikiImage
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.designsystem.component.KikiPose
import com.simobr.bananabrain.core.designsystem.component.LivesRow
import com.simobr.bananabrain.core.designsystem.component.ModeChip
import com.simobr.bananabrain.core.designsystem.component.ModeChipState
import com.simobr.bananabrain.core.designsystem.component.NavItem
import com.simobr.bananabrain.core.designsystem.component.OutfitCard
import com.simobr.bananabrain.core.designsystem.component.OutfitCardState
import com.simobr.bananabrain.core.designsystem.component.PeelsChip
import com.simobr.bananabrain.core.designsystem.component.PowerUpBar
import com.simobr.bananabrain.core.designsystem.component.PowerUpState
import com.simobr.bananabrain.core.designsystem.component.PrimaryButton
import com.simobr.bananabrain.core.designsystem.component.SecondaryButton
import com.simobr.bananabrain.core.designsystem.component.SecondaryButtonState
import com.simobr.bananabrain.core.designsystem.component.SheetSurface
import com.simobr.bananabrain.core.designsystem.component.SpeechBubble
import com.simobr.bananabrain.core.designsystem.component.TileState
import com.simobr.bananabrain.core.designsystem.component.TimerBar
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme

/** Board sample values (Components board): tile rotations, timer fractions, prices, balances. */
private object Sample {
    const val TILE = 4
    const val TILE_TWO_DIGIT = 12
    const val TILE_ROT = -8f
    const val TILE_ROT_TWO_DIGIT = 6f
    const val PEELS = 23
    const val PEELS_ZERO = 0
    const val COST = 2
    const val PRICE = 8
    const val LIVES_MAX = 3
    const val LIVES_SOME = 2
    const val T_FULL = 1f
    const val T_HALF = 0.5f
    const val T_LOW = 0.2f
}

/** UI icon set, in the order of the "UI icon set" board. */
private val UI_ICONS = intArrayOf(
    R.drawable.ic_play, R.drawable.ic_pause, R.drawable.ic_back, R.drawable.ic_close, R.drawable.ic_home,
    R.drawable.ic_settings, R.drawable.ic_records, R.drawable.ic_closet, R.drawable.ic_lock, R.drawable.ic_peel,
    R.drawable.ic_timer, R.drawable.ic_ad, R.drawable.ic_share, R.drawable.ic_sound, R.drawable.ic_music,
    R.drawable.ic_haptics, R.drawable.ic_eye, R.drawable.ic_info, R.drawable.ic_shield, R.drawable.ic_reset,
    R.drawable.ic_check, R.drawable.ic_streak, R.drawable.ic_daily, R.drawable.ic_blitz, R.drawable.ic_reverse,
    R.drawable.ic_endless, R.drawable.ic_steal, R.drawable.ic_second, R.drawable.ic_plus, R.drawable.ic_star,
    R.drawable.ic_chevron, R.drawable.ic_external, R.drawable.ic_hint, R.drawable.ic_wifioff,
)

/** Every component in every state of the Components board, plus Kiki, the type scale and icons. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ComponentsCatalog(modifier: Modifier = Modifier) {
    val sp = BananaTheme.spacing
    Column(
        verticalArrangement = Arrangement.spacedBy(sp.s24),
        modifier = modifier
            .fillMaxWidth()
            .background(BananaColors.Muted)
            .padding(sp.s16),
    ) {
        Text(stringResource(R.string.catalog_title), style = BananaTheme.type.displayL, color = BananaColors.Ink)

        Section(R.string.catalog_sec_primary) {
            Item(R.string.catalog_st_default) { PrimaryButton(stringResource(R.string.catalog_peel), {}, Modifier.fillMaxWidth()) }
            Item(R.string.catalog_st_pressed) {
                PrimaryButton(stringResource(R.string.catalog_peel), {}, Modifier.fillMaxWidth(), forcePressed = true)
            }
            Item(R.string.catalog_st_disabled) {
                PrimaryButton(stringResource(R.string.catalog_peel), {}, Modifier.fillMaxWidth(), enabled = false)
            }
            Item(R.string.catalog_st_loading) {
                PrimaryButton(stringResource(R.string.catalog_peel), {}, Modifier.fillMaxWidth(), loading = true)
            }
        }

        Section(R.string.catalog_sec_secondary) {
            val title = stringResource(R.string.catalog_watch_ad)
            Item(R.string.catalog_st_default) {
                SecondaryButton(title, {}, Modifier.fillMaxWidth(), subLabel = stringResource(R.string.catalog_free_today))
            }
            Item(R.string.catalog_st_loading_ad) {
                SecondaryButton(title, {}, Modifier.fillMaxWidth(), state = SecondaryButtonState.Loading)
            }
            Item(R.string.catalog_st_cooldown) {
                SecondaryButton(
                    title, {}, Modifier.fillMaxWidth(),
                    subLabel = stringResource(R.string.catalog_next_ad),
                    state = SecondaryButtonState.Cooldown,
                )
            }
            Item(R.string.catalog_st_text_button) { BananaTextButton(stringResource(R.string.catalog_not_now), {}) }
        }

        Section(R.string.catalog_sec_icon, flow = true) {
            val settings = stringResource(R.string.catalog_settings)
            Item(R.string.catalog_st_default) { BananaIconButton(R.drawable.ic_settings, settings, {}) }
            Item(R.string.catalog_st_pressed) { BananaIconButton(R.drawable.ic_settings, settings, {}, forcePressed = true) }
            Item(R.string.catalog_st_on_green) {
                OnGreen {
                    BananaIconButton(
                        R.drawable.ic_pause, stringResource(R.string.catalog_pause), {},
                        tone = IconButtonTone.OnGreen,
                    )
                }
            }
            Item(R.string.catalog_st_peels_chip) {
                PeelsChip(Sample.PEELS, pluralStringResource(R.plurals.catalog_peels_label, Sample.PEELS, Sample.PEELS), {})
            }
            Item(R.string.catalog_st_peels_chip_0) {
                PeelsChip(Sample.PEELS_ZERO, pluralStringResource(R.plurals.catalog_peels_label, Sample.PEELS_ZERO, Sample.PEELS_ZERO), {})
            }
        }

        Section(R.string.catalog_sec_chips, flow = true) {
            Item(R.string.catalog_st_selected) { ModeChip(stringResource(R.string.catalog_endless), ModeChipState.Selected, {}) }
            Item(R.string.catalog_st_default) { ModeChip(stringResource(R.string.catalog_daily_bunch), ModeChipState.Default, {}) }
            Item(R.string.catalog_st_pressed) {
                ModeChip(stringResource(R.string.catalog_daily_bunch), ModeChipState.Default, {}, forcePressed = true)
            }
            Item(R.string.catalog_st_locked) { ModeChip(stringResource(R.string.catalog_blitz_10), ModeChipState.Locked, {}) }
            Item(R.string.catalog_st_played) { ModeChip(stringResource(R.string.catalog_daily_done), ModeChipState.Played, {}) }
        }

        Section(R.string.catalog_sec_tile, flow = true) {
            val tiles = listOf(
                R.string.catalog_st_showing to TileState.Showing,
                R.string.catalog_st_hidden to TileState.Hidden,
                R.string.catalog_st_peeling to TileState.Peeling,
                R.string.catalog_st_peeled to TileState.Peeled,
                R.string.catalog_st_wrong to TileState.Wrong,
                R.string.catalog_st_missed to TileState.Missed,
            )
            tiles.forEach { (label, state) ->
                // Hidden is the state the player taps; the others are display only.
                val onClick: (() -> Unit)? = if (state == TileState.Hidden) ({}) else null
                Item(label) { OnGreen { BananaTile(Sample.TILE, state, rotationDegrees = Sample.TILE_ROT, onClick = onClick) } }
            }
            Item(R.string.catalog_st_cb) {
                OnGreen { BananaTile(Sample.TILE, TileState.Showing, rotationDegrees = Sample.TILE_ROT, colourBlind = true) }
            }
            Item(R.string.catalog_st_ten) {
                OnGreen {
                    BananaTile(
                        Sample.TILE_TWO_DIGIT, TileState.Showing,
                        rotationDegrees = Sample.TILE_ROT_TWO_DIGIT, colourBlind = true,
                    )
                }
            }
            Item(R.string.catalog_st_tile_pressed) {
                OnGreen {
                    BananaTile(Sample.TILE, TileState.Hidden, rotationDegrees = Sample.TILE_ROT, forcePressed = true, onClick = {})
                }
            }
        }

        Section(R.string.catalog_sec_hud) {
            Item(R.string.catalog_st_lives) {
                OnGreen {
                    Row(horizontalArrangement = Arrangement.spacedBy(sp.s16)) {
                        LivesRow(Sample.LIVES_MAX, Sample.LIVES_MAX, stringResource(R.string.catalog_lives_3))
                        LivesRow(Sample.LIVES_SOME, Sample.LIVES_MAX, stringResource(R.string.catalog_lives_2))
                    }
                }
            }
            Item(R.string.catalog_st_timer) {
                OnGreen {
                    Column {
                        TimerBar(Sample.T_FULL, stringResource(R.string.catalog_t_full), KikiPose.Nervous, outfit = KikiOutfit.None)
                        TimerBar(Sample.T_HALF, stringResource(R.string.catalog_t_half), KikiPose.Eating, outfit = KikiOutfit.None)
                        TimerBar(Sample.T_LOW, stringResource(R.string.catalog_t_low), KikiPose.Eating, low = true, outfit = KikiOutfit.None)
                        TimerBar(Sample.T_HALF, stringResource(R.string.catalog_t_half), KikiPose.Eating, paused = true, outfit = KikiOutfit.None)
                    }
                }
            }
            Item(R.string.catalog_st_powerup) {
                OnGreen {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(sp.s16),
                        modifier = Modifier.padding(sp.s16),
                    ) {
                        val title = stringResource(R.string.catalog_steal)
                        val used = stringResource(R.string.catalog_used_level)
                        PowerUpBar(title, Sample.COST, PowerUpState.Available, used, {})
                        PowerUpBar(title, Sample.COST, PowerUpState.Used, used, {})
                        PowerUpBar(title, Sample.COST, PowerUpState.Disabled, used, {})
                    }
                }
            }
        }

        Section(R.string.catalog_sec_nav) {
            val items = listOf(
                NavItem(R.drawable.ic_play, stringResource(R.string.catalog_play)),
                NavItem(R.drawable.ic_records, stringResource(R.string.catalog_records)),
                NavItem(R.drawable.ic_closet, stringResource(R.string.catalog_closet)),
            )
            Item(R.string.catalog_st_play_selected) { BananaNavigationBar(items, 0, {}) }
            Item(R.string.catalog_st_records_selected) { BananaNavigationBar(items, 1, {}) }
        }

        Section(R.string.catalog_sec_controls) {
            Item(R.string.catalog_st_on) { BananaSwitch(checked = true, onCheckedChange = {}) }
            Item(R.string.catalog_st_off) { BananaSwitch(checked = false, onCheckedChange = {}) }
            Item(R.string.catalog_st_disabled) { BananaSwitch(checked = false, onCheckedChange = {}, enabled = false) }
            Item(R.string.catalog_st_list_row) {
                BananaListRow(
                    icon = R.drawable.ic_haptics,
                    title = stringResource(R.string.catalog_haptics),
                    subtitle = stringResource(R.string.catalog_vibrate),
                    onClick = {},
                    role = Role.Switch,
                    trailing = { BananaSwitch(checked = true, onCheckedChange = null) },
                )
            }
            Item(R.string.catalog_st_segmented) {
                BananaSegmented(
                    options = listOf(
                        stringResource(R.string.catalog_endless),
                        stringResource(R.string.catalog_daily),
                        stringResource(R.string.catalog_blitz),
                    ),
                    selectedIndex = 0,
                    onSelect = {},
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Section(R.string.catalog_sec_outfit, flow = true) {
            Item(R.string.catalog_st_equipped) {
                OutfitCard(stringResource(R.string.catalog_crown), KikiOutfit.Crown, OutfitCardState.Equipped, {})
            }
            Item(R.string.catalog_st_owned) {
                OutfitCard(stringResource(R.string.catalog_sunglasses), KikiOutfit.Sunglasses, OutfitCardState.Owned, {})
            }
            Item(R.string.catalog_st_for_sale) {
                OutfitCard(
                    stringResource(R.string.catalog_party_hat), KikiOutfit.PartyHat,
                    OutfitCardState.ForSale(Sample.PRICE), {},
                )
            }
            Item(R.string.catalog_st_cant_afford) {
                OutfitCard(
                    stringResource(R.string.catalog_lab_coat), KikiOutfit.LabCoat,
                    OutfitCardState.CantAfford(Sample.PRICE), {},
                )
            }
        }

        Section(R.string.catalog_sec_feedback) {
            Item(R.string.catalog_st_bubble) { SpeechBubble(stringResource(R.string.catalog_bubble)) }
            Item(R.string.catalog_st_snackbar) {
                BananaSnackbar(
                    stringResource(R.string.catalog_snackbar),
                    actionLabel = stringResource(R.string.catalog_ok),
                    onAction = {},
                )
            }
            Item(R.string.catalog_st_ad) {
                AdPlaceholder(
                    stringResource(R.string.catalog_rewarded_ad),
                    caption = stringResource(R.string.catalog_ad_caption),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Section(R.string.catalog_sec_surfaces) {
            Item(R.string.catalog_st_sheet) {
                SheetSurface {
                    SpeechBubble(stringResource(R.string.catalog_bubble), Modifier.padding(sp.s24))
                }
            }
            Item(R.string.catalog_st_dialog) {
                DialogSurface(Modifier.padding(horizontal = BananaTheme.sizes.dialogMarginH)) {
                    PrimaryButton(stringResource(R.string.catalog_peel), {}, Modifier.padding(sp.s24).fillMaxWidth())
                }
            }
        }

        Section(R.string.catalog_sec_kiki) {
            KikiPose.entries.forEach { pose ->
                Row(horizontalArrangement = Arrangement.spacedBy(sp.s4)) {
                    KikiOutfit.entries.forEach { outfit ->
                        KikiImage(pose, Modifier.weight(1f).aspectRatio(1f), outfit)
                    }
                }
            }
        }

        Section(R.string.catalog_sec_type) {
            val sample = stringResource(R.string.catalog_sample)
            BananaTheme.type.all().forEach { (name, style) ->
                Column {
                    Text(name, style = BananaTheme.type.caption, color = BananaColors.KikiBrown)
                    Text(sample, style = style, color = BananaColors.Ink, maxLines = 1, softWrap = false)
                }
            }
        }

        Section(R.string.catalog_sec_icons, flow = true) {
            UI_ICONS.forEach { icon -> BananaIcon(icon, tint = BananaColors.Ink, size = BananaTheme.sizes.icon) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Section(
    @StringRes title: Int,
    flow: Boolean = false,
    content: @Composable () -> Unit,
) {
    val sp = BananaTheme.spacing
    Column(
        verticalArrangement = Arrangement.spacedBy(sp.s12),
        modifier = Modifier
            .fillMaxWidth()
            .background(BananaColors.Cream, rounded(BananaTheme.radii.card))
            .padding(sp.s16),
    ) {
        Text(stringResource(title), style = BananaTheme.type.label, color = BananaColors.Ink)
        if (flow) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(sp.s16),
                verticalArrangement = Arrangement.spacedBy(sp.s16),
            ) { content() }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(sp.s16)) { content() }
        }
    }
}

/** One state with its caption underneath, like the board. */
@Composable
private fun Item(@StringRes caption: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(BananaTheme.spacing.s8)) {
        content()
        Text(stringResource(caption), style = BananaTheme.type.caption, color = BananaColors.KikiBrown)
    }
}

/** Jungle backdrop for pieces that live on the play field. */
@Composable
private fun OnGreen(content: @Composable () -> Unit) {
    Box(
        Modifier
            .background(BananaColors.Jungle, rounded(BananaTheme.radii.tileOutline))
            .padding(BananaTheme.spacing.s12),
    ) { content() }
}
