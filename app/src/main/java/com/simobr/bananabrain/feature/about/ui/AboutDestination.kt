package com.simobr.bananabrain.feature.about.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.bananabrain.BuildConfig
import com.simobr.bananabrain.R
import com.simobr.bananabrain.feature.about.state.AboutViewModel

/**
 * 21 with its ViewModel. Privacy policy → the browser (ACTION_VIEW on privacy_policy_url);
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
                context.startSafely(Intent(Intent.ACTION_VIEW, policyUrl.toUri()))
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

/** No browser / email app: nothing happens (no crash). */
private fun Context.startSafely(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Nothing to open it with.
    }
}
