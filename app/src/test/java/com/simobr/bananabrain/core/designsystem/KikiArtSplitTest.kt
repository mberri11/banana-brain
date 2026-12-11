package com.simobr.bananabrain.core.designsystem

import android.app.Application
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorNode
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.res.vectorResource
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.bananabrain.core.designsystem.component.KikiOutfit
import com.simobr.bananabrain.core.designsystem.component.KikiPose
import com.simobr.bananabrain.core.designsystem.component.kikiDrawable
import com.simobr.bananabrain.core.designsystem.component.splitBanana
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** 12: in every look, shocked Kiki splits into body + banana, and the two parts are the whole art. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class KikiArtSplitTest {

    private fun VectorNode.paths(): List<VectorPath> = when (this) {
        is VectorPath -> listOf(this)
        is VectorGroup -> flatMap { it.paths() }
    }

    private fun ImageVector.paths() = root.paths()

    @Test
    fun everyLook_bananaIsItsFourPaths_bodyIsTheRest() {
        val res = ApplicationProvider.getApplicationContext<Application>().resources
        for (outfit in KikiOutfit.entries) {
            val art = ImageVector.vectorResource(null, res, kikiDrawable(KikiPose.Shocked, outfit))
            val parts = art.splitBanana()
            val banana = parts.banana.paths()
            assertEquals(outfit.name, 4, banana.size)
            assertEquals(outfit.name, SolidColor(BananaColors.Banana), banana.first().fill)
            assertEquals(outfit.name, art.paths().size, parts.body.paths().size + banana.size)
            assertEquals(outfit.name, art.paths().map { it.pathData }.toSet(), (parts.body.paths() + banana).map { it.pathData }.toSet())
        }
    }
}
