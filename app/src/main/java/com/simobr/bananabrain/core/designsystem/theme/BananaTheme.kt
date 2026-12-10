package com.simobr.bananabrain.core.designsystem.theme

import android.provider.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

val LocalBananaTypography = staticCompositionLocalOf { BananaTypography() }
val LocalBananaMotion = staticCompositionLocalOf { BananaMotion() }

/** M3 roles mapped onto the kit palette, so stock M3 pieces (sheet, dialog, ripple) use it. */
private val BananaColorScheme = lightColorScheme(
    primary = BananaColors.PinkAction,
    onPrimary = BananaColors.Ink,
    primaryContainer = BananaColors.Banana,
    onPrimaryContainer = BananaColors.Ink,
    secondary = BananaColors.Jungle,
    onSecondary = BananaColors.Cream,
    secondaryContainer = BananaColors.Leaf,
    onSecondaryContainer = BananaColors.Ink,
    tertiary = BananaColors.KikiBrown,
    onTertiary = BananaColors.Cream,
    background = BananaColors.Banana,
    onBackground = BananaColors.Ink,
    surface = BananaColors.Cream,
    onSurface = BananaColors.Ink,
    surfaceVariant = BananaColors.Muted,
    onSurfaceVariant = BananaColors.KikiBrown,
    surfaceContainerLow = BananaColors.Cream,
    surfaceContainer = BananaColors.Cream,
    surfaceContainerHigh = BananaColors.Cream,
    inverseSurface = BananaColors.Ink,
    inverseOnSurface = BananaColors.Cream,
    inversePrimary = BananaColors.Banana,
    error = BananaColors.ErrorInk,
    onError = BananaColors.Cream,
    outline = BananaColors.Ink,
    outlineVariant = BananaColors.Muted,
    scrim = BananaColors.Ink,
)

private fun BananaTypography.toMaterial() = Typography(
    displayLarge = displayXl,
    displayMedium = displayL,
    headlineLarge = headline,
    titleLarge = topAppBar,
    titleMedium = title,
    bodyLarge = bodyL,
    bodyMedium = body,
    bodySmall = caption,
    labelLarge = label,
    labelMedium = caption,
    labelSmall = navLabel,
)

/**
 * The one theme. Colours and dimensions are fixed objects ([BananaColors], [BananaSpacing], …);
 * typography and motion travel as CompositionLocals so tests and "Remove animations" can swap them.
 */
@Composable
fun BananaTheme(
    reduceMotion: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val reduced = reduceMotion ?: remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val typography = remember { BananaTypography() }
    CompositionLocalProvider(
        LocalBananaTypography provides typography,
        LocalBananaMotion provides BananaMotion(reduced),
    ) {
        MaterialTheme(
            colorScheme = BananaColorScheme,
            typography = remember(typography) { typography.toMaterial() },
            content = content,
        )
    }
}

/** Accessors: `BananaTheme.type.title`, `BananaTheme.colors.Ink`, … */
object BananaTheme {
    val colors: BananaColors get() = BananaColors
    val spacing: BananaSpacing get() = BananaSpacing
    val radii: BananaRadii get() = BananaRadii
    val elevation: BananaElevation get() = BananaElevation
    val borders: BananaBorders get() = BananaBorders
    val textOutlines: BananaTextOutlines get() = BananaTextOutlines
    val sizes: BananaSizes get() = BananaSizes
    val alpha: BananaAlpha get() = BananaAlpha

    val type: BananaTypography
        @Composable @ReadOnlyComposable get() = LocalBananaTypography.current

    val motion: BananaMotion
        @Composable @ReadOnlyComposable get() = LocalBananaMotion.current

    /** Ink scrim for sheets and dialogs (55 %), or over the play field (70 %). */
    fun scrim(overPlay: Boolean = false): Color =
        BananaColors.Ink.copy(alpha = if (overPlay) BananaAlpha.scrimOverPlay else BananaAlpha.scrim)
}
