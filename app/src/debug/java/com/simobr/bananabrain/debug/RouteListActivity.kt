package com.simobr.bananabrain.debug

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.simobr.bananabrain.MainActivity
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.component.SecondaryButton
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.shell.ShellScreens

/**
 * Debug only: every route of the shell. A tap opens the app with that route on top of Home;
 * Back walks the real back stack (Home's Back leaves MainActivity and lands here again).
 * adb shell am start -n com.simobr.bananabrain/.debug.RouteListActivity
 */
class RouteListActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            BananaTheme {
                val spacing = BananaTheme.spacing
                Column(
                    verticalArrangement = Arrangement.spacedBy(spacing.s8),
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BananaColors.Banana)
                        .safeDrawingPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(spacing.s16),
                ) {
                    Text(stringResource(R.string.routes_title), style = BananaTheme.type.headline, color = BananaColors.Ink)
                    Text(stringResource(R.string.routes_hint), style = BananaTheme.type.body, color = BananaColors.Ink)
                    for (entry in ShellScreens.all) {
                        SecondaryButton(
                            title = stringResource(R.string.routes_row, entry.id, stringResource(entry.title)),
                            onClick = {
                                startActivity(
                                    Intent(this@RouteListActivity, MainActivity::class.java)
                                        .putExtra(MainActivity.EXTRA_OPEN_SCREEN, entry.key),
                                )
                            },
                            icon = null,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}
