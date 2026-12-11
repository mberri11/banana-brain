package com.simobr.bananabrain.feature.about.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.bananabrain.BuildConfig
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.feature.about.state.AboutViewModel

/**
 * 21 with its ViewModel. Privacy policy → a Custom Tab on privacy_policy_url (ACTION_VIEW when no
 * browser offers Custom Tabs);
 * Contact support → the email app (ACTION_SENDTO mailto:support_email); Licences → [onLicences].
 */
@Composable
fun AboutDestination(onBack: () -> Unit, onLicences: () -> Unit, onShown: () -> Unit) {
    val vm = hiltViewModel<AboutViewModel>()
    val context = LocalContext.current
    LaunchedEffect(Unit) { onShown() }
    val privacy by vm.privacyOptions.collectAsStateWithLifecycle()
    val policyUrl = stringResource(R.string.privacy_policy_url)
    val supportEmail = stringResource(R.string.support_email)
    AboutScreen(
        versionName = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE,
        privacyOptions = privacy,
        actions = AboutActions(
            onBack = {
                vm.onRow()
                onBack()
            },
            onPrivacyPolicy = {
                vm.onRow()
                context.openInCustomTab(policyUrl.toUri())
            },
            onPrivacyOptions = vm::onPrivacyOptions,
            onLicences = {
                vm.onRow()
                onLicences()
            },
            onContact = {
                vm.onRow()
                context.startSafely(Intent(Intent.ACTION_SENDTO, "mailto:$supportEmail".toUri()))
            },
        ),
    )
}

/**
 * A Custom Tab with a banana toolbar when a browser supports Custom Tabs; otherwise (or when the
 * tab cannot start) plain ACTION_VIEW.
 */
private fun Context.openInCustomTab(url: Uri) {
    if (CustomTabsClient.getPackageName(this, null) != null) {
        val toolbar = CustomTabColorSchemeParams.Builder().setToolbarColor(BananaColors.Banana.toArgb()).build()
        val tab = CustomTabsIntent.Builder().setDefaultColorSchemeParams(toolbar).setShowTitle(true).build()
        try {
            tab.launchUrl(this, url)
            return
        } catch (_: ActivityNotFoundException) {
            // Fall through to a plain browser intent.
        }
    }
    startSafely(Intent(Intent.ACTION_VIEW, url))
}

/** No browser / email app: nothing happens (no crash). */
private fun Context.startSafely(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Nothing to open it with.
    }
}
