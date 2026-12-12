package com.simobr.bananabrain.shell

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.audio.MusicScene
import com.simobr.bananabrain.core.designsystem.component.BananaIconButton
import com.simobr.bananabrain.core.designsystem.component.BananaNavigationBar
import com.simobr.bananabrain.core.designsystem.component.DialogSurface
import com.simobr.bananabrain.core.designsystem.component.NavItem
import com.simobr.bananabrain.core.designsystem.component.PeelsChip
import com.simobr.bananabrain.core.designsystem.component.SecondaryButton
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme

/** Sound + haptics for the shell (sfx_tap_ui + tick on every button, music scene per screen). */
val LocalFeedback = staticCompositionLocalOf<Feedback> { error("Feedback not provided") }

/** Top bar with a back arrow and the screen title (Records, Daily, Settings, About). */
@Composable
fun BackTopBar(title: String, onBack: () -> Unit) {
    val feedback = LocalFeedback.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BananaTheme.spacing.s8),
        modifier = Modifier.padding(horizontal = BananaTheme.spacing.s16),
    ) {
        BananaIconButton(R.drawable.ic_back, stringResource(R.string.cd_back), onClick = {
            feedback.uiTap()
            onBack()
        })
        Text(title, style = BananaTheme.type.title, color = BananaColors.Ink)
    }
}

/** Home / Closet top bar: peels chip (→ 18) and, on Home, settings (→ 20a). */
@Composable
fun PeelsTopBar(balance: Int, onPeels: () -> Unit, onSettings: (() -> Unit)?) {
    val feedback = LocalFeedback.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BananaTheme.spacing.s8, Alignment.End),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = BananaTheme.spacing.s16),
    ) {
        PeelsChip(balance, pluralStringResource(R.plurals.cd_peels, balance, balance), onClick = {
            feedback.uiTap()
            onPeels()
        })
        if (onSettings != null) {
            BananaIconButton(R.drawable.ic_settings, stringResource(R.string.cd_settings), onClick = {
                feedback.uiTap()
                onSettings()
            })
        }
    }
}

/** The three tabs of 05 / 16 / 17. */
enum class Tab(@DrawableRes val icon: Int) { PLAY(R.drawable.ic_play), RECORDS(R.drawable.ic_records), CLOSET(R.drawable.ic_closet) }

/** Bottom navigation, its cream running down behind the system navigation bar. */
@Composable
fun TabsBar(selected: Tab, onSelect: (Tab) -> Unit) {
    val feedback = LocalFeedback.current
    val items = listOf(
        NavItem(Tab.PLAY.icon, stringResource(R.string.nav_play)),
        NavItem(Tab.RECORDS.icon, stringResource(R.string.nav_records)),
        NavItem(Tab.CLOSET.icon, stringResource(R.string.nav_closet)),
    )
    Column(Modifier.background(BananaColors.Cream)) {
        BananaNavigationBar(items, selected.ordinal, onSelect = { index ->
            feedback.uiTap()
            onSelect(Tab.entries[index])
        })
        // The bar's own bottom padding is the design's 24 dp zone; below it, the system nav bar.
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}
