package com.simobr.bananabrain

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme

/** App root: the theme over a banana background. Navigation and screens arrive in P05. */
@Composable
fun BananaBrainRoot(modifier: Modifier = Modifier) {
    BananaTheme {
        Box(modifier.fillMaxSize().background(BananaColors.Banana))
    }
}
