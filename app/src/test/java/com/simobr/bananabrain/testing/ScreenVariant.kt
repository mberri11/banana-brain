package com.simobr.bananabrain.testing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.roborazziSystemPropertyOutputDirectory
import java.io.File

/**
 * One way to record the design frames: as designed (360 × 800 dp, font 1×; file name = frame name,
 * in Roborazzi's output folder, which tools/design_compare.py reads), or the small-screen checks
 * (P10): 320 dp wide (the subclass sets the w320dp qualifier) and font scale 1.3× (360 dp). The
 * checks go to build/outputs/roborazzi-small/<dir>/, so design_compare never picks them up.
 */
enum class ScreenVariant(val dir: String?, private val fontScale: Float) {
    Design(null, 1f),
    W320("w320dp", 1f),
    Font130("font130", FONT_130),
    ;

    /** [content] at this variant's font scale (Compose sizes sp from LocalDensity.fontScale). */
    @Composable
    fun Wrap(content: @Composable () -> Unit) {
        if (fontScale == 1f) return content()
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale), content = content)
    }

    @OptIn(ExperimentalRoborazziApi::class)
    fun path(frame: String): String {
        val base = roborazziSystemPropertyOutputDirectory()
        return if (dir == null) "$base/$frame.png" else File(File(base).parentFile, "roborazzi-small/$dir/$frame.png").path
    }

    companion object {
        /** Qualifiers of the 320 dp check (same height and density as the frames). */
        const val W320_QUALIFIERS = "w320dp-h800dp-port-xxhdpi"
    }
}

private const val FONT_130 = 1.3f
