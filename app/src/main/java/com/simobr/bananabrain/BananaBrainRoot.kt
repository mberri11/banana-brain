package com.simobr.bananabrain

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.simobr.bananabrain.core.audio.Feedback
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import com.simobr.bananabrain.shell.LocalFeedback
import com.simobr.bananabrain.shell.MenuContent
import com.simobr.bananabrain.shell.ShellNavHost
import com.simobr.bananabrain.shell.ShellScreens

/**
 * App root: theme, a banana background behind everything (status bar and nav bar included), the
 * shell NavHost. [openScreenKey] (debug builds only) opens one route on top of Home.
 */
@Composable
fun BananaBrainRoot(
    feedback: Feedback,
    leaveApp: () -> Unit,
    modifier: Modifier = Modifier,
    openScreenKey: String? = null,
    menu: MenuContent = remember { MenuContent() },
) {
    BananaTheme {
        CompositionLocalProvider(LocalFeedback provides feedback) {
            Box(modifier.fillMaxSize().background(BananaColors.Banana)) {
                val nav = rememberNavController()
                ShellNavHost(nav, leaveApp, menu = menu)
                var opened by rememberSaveable { mutableStateOf(false) }
                LaunchedEffect(openScreenKey) {
                    if (!opened && openScreenKey != null) {
                        opened = true
                        ShellScreens.byKey(openScreenKey)?.let { ShellScreens.open(nav, it) }
                    }
                }
            }
        }
    }
}
