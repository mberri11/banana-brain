package com.simobr.bananabrain.feature.about.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.component.ScreenTopBar
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.feature.about.state.AboutViewModel

/**
 * "Open-source licences" (no design frame; reached from 21): the two fonts that ship in the APK,
 * each with its licence name and full text (design/fonts_licences, copied to assets/licences).
 * Laid out like 21: top bar, 20 dp sides, the kit's text styles.
 */
@Composable
fun LicencesScreen(onBack: () -> Unit) {
    val sizes = BananaTheme.sizes
    Column(Modifier.fillMaxSize().background(BananaColors.Cream)) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars.union(WindowInsets(top = BananaTheme.spacing.safeTop))))
        ScreenTopBar(stringResource(R.string.about_licences), R.drawable.ic_back, stringResource(R.string.cd_back), onBack)
        Column(
            verticalArrangement = Arrangement.spacedBy(sizes.aboutGap),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(start = sizes.aboutPaddingH, end = sizes.aboutPaddingH, top = sizes.aboutPaddingTop, bottom = sizes.aboutPaddingBottom),
        ) {
            Licence(stringResource(R.string.licence_fredoka), stringResource(R.string.licence_fredoka_kind), AboutViewModel.FREDOKA_ASSET)
            Licence(stringResource(R.string.licence_luckiest_guy), stringResource(R.string.licence_luckiest_guy_kind), AboutViewModel.LUCKIEST_GUY_ASSET)
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}

@Composable
private fun Licence(name: String, kind: String, asset: String) {
    val context = LocalContext.current
    val text = remember(asset) { context.assets.open(asset).bufferedReader().use { it.readText() }.trim() }
    Column(verticalArrangement = Arrangement.spacedBy(BananaTheme.sizes.aboutCardGap)) {
        Text(name, style = BananaTheme.type.aboutCardTitle, color = BananaColors.Ink)
        Text(kind, style = BananaTheme.type.aboutTagline, color = BananaColors.KikiBrown)
        Text(text, style = BananaTheme.type.aboutCardBody, color = BananaColors.Ink)
    }
}
