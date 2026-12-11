package com.simobr.bananabrain.feature.about.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.component.BananaArt
import com.simobr.bananabrain.core.designsystem.component.BananaIcon
import com.simobr.bananabrain.core.designsystem.component.BananaListRow
import com.simobr.bananabrain.core.designsystem.component.ScreenTopBar
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme

/** What the About rows do. */
class AboutActions(
    val onBack: () -> Unit = {},
    val onPrivacyPolicy: () -> Unit = {},
    val onPrivacyOptions: () -> Unit = {},
    val onLicences: () -> Unit = {},
    val onContact: () -> Unit = {},
)

/**
 * 21 About: the app icon, "Banana Brain", "Chimp Memory Test · version {name} ({code})", the
 * study note, "Your data", then Privacy policy (browser), Privacy & consent options (only when
 * UMP requires it), Open-source licences, Contact support (email app). Scrolls.
 */
@Composable
fun AboutScreen(versionName: String, versionCode: Int, privacyOptions: Boolean, actions: AboutActions) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    Column(Modifier.fillMaxSize().background(BananaColors.Cream)) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars.union(WindowInsets(top = BananaTheme.spacing.safeTop))))
        ScreenTopBar(stringResource(R.string.about_title), R.drawable.ic_back, stringResource(R.string.cd_back), actions.onBack)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(sizes.aboutGap),
                modifier = Modifier.padding(start = sizes.aboutPaddingH, end = sizes.aboutPaddingH, top = sizes.aboutPaddingTop),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sizes.aboutGap)) {
                    AppLogo()
                    Column {
                        Text(stringResource(R.string.app_name), style = type.aboutName, color = BananaColors.Ink, modifier = Modifier.padding(top = sizes.aboutNameOptical))
                        Text(stringResource(R.string.about_tagline, versionName, versionCode), style = type.aboutTagline, color = BananaColors.KikiBrown)
                    }
                }
                Text(stringResource(R.string.about_blurb), style = type.aboutBlurb, color = BananaColors.Ink)
                YourDataCard()
            }
            Spacer(Modifier.padding(top = sizes.aboutGap))
            BananaListRow(
                icon = R.drawable.ic_external,
                title = stringResource(R.string.about_privacy_policy),
                subtitle = stringResource(R.string.about_opens_browser),
                onClick = actions.onPrivacyPolicy,
            )
            if (privacyOptions) {
                BananaListRow(
                    icon = R.drawable.ic_shield,
                    title = stringResource(R.string.about_privacy_options),
                    onClick = actions.onPrivacyOptions,
                    minHeight = sizes.listRowMinHeightSingle,
                )
            }
            BananaListRow(
                icon = R.drawable.ic_info,
                title = stringResource(R.string.about_licences),
                onClick = actions.onLicences,
                minHeight = sizes.listRowMinHeightSingle,
                trailing = { BananaIcon(R.drawable.ic_chevron, tint = BananaColors.Ink, size = sizes.icon) },
            )
            BananaListRow(
                icon = R.drawable.ic_share,
                title = stringResource(R.string.about_contact),
                subtitle = stringResource(R.string.about_opens_email),
                onClick = actions.onContact,
            )
            Spacer(Modifier.padding(bottom = sizes.aboutPaddingBottom))
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}

/** The launcher art (96) clipped by a 64 dp tile, radius 20, 2 dp ink border. */
@Composable
private fun AppLogo() {
    val sizes = BananaTheme.sizes
    val shape = rounded(BananaTheme.radii.card)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizes.aboutLogo + BananaTheme.borders.thin * 2)
            .clip(shape)
            .border(BananaTheme.borders.thin, BananaColors.Ink, shape),
    ) {
        BananaArt(R.drawable.art_icon_full, Modifier.requiredSize(sizes.aboutLogoArt))
    }
}

@Composable
private fun YourDataCard() {
    val sizes = BananaTheme.sizes
    Column(
        verticalArrangement = Arrangement.spacedBy(sizes.aboutCardGap),
        modifier = Modifier
            .fillMaxWidth()
            .background(BananaColors.White, rounded(BananaTheme.radii.statTile))
            .padding(horizontal = sizes.aboutCardPaddingH, vertical = sizes.aboutCardPaddingV),
    ) {
        Text(stringResource(R.string.about_data_title), style = BananaTheme.type.aboutCardTitle, color = BananaColors.Ink)
        Text(stringResource(R.string.about_data_body), style = BananaTheme.type.aboutCardBody, color = BananaColors.Ink)
    }
}
