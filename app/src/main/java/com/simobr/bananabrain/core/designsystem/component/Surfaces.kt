package com.simobr.bananabrain.core.designsystem.component

import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.simobr.bananabrain.core.designsystem.modifier.ChunkySurface
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaAlpha
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme

private val sheetShape
    @Composable get() = RoundedCornerShape(topStart = BananaTheme.radii.sheet, topEnd = BananaTheme.radii.sheet)

/** Sheet drag handle: 32 × 4, ink at 45 %, radius 2. */
@Composable
fun SheetHandle(modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    Box(
        modifier
            // CSS: the handle sits 12 dp inside the 3 dp border (spec 10: sheet y286, handle y301).
            .padding(top = BananaTheme.borders.thick + sizes.handleTop)
            .size(sizes.handleWidth, sizes.handleHeight)
            .background(BananaColors.Ink.copy(alpha = BananaAlpha.sheetHandle), rounded(BananaTheme.radii.handle)),
    )
}

/** The sheet's look on its own (cream, 28 dp top corners, 3 dp ink border, handle) for screenshots. */
@Composable
fun SheetSurface(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = sheetShape
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .background(BananaColors.Cream, shape)
            .border(BananaTheme.borders.thick, BananaColors.Ink, shape),
    ) {
        SheetHandle()
        content()
    }
}

/** M3 ModalBottomSheet in the kit's look, over an ink 55 % scrim. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BananaBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = sheetShape
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = shape,
        containerColor = BananaColors.Cream,
        contentColor = BananaColors.Ink,
        scrimColor = BananaTheme.scrim(),
        dragHandle = { SheetHandle() },
        modifier = modifier.border(BananaTheme.borders.thick, BananaColors.Ink, shape),
        content = content,
    )
}

/** The dialog card on its own: cream, radius 28, 3 dp ink border, chunky offset. */
@Composable
fun DialogSurface(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    ChunkySurface(
        shape = rounded(BananaTheme.radii.sheet),
        fill = BananaColors.Cream,
        borderColor = BananaColors.Ink,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, content = content)
    }
}

/**
 * Dialog in the kit's look: our own ink scrim (55 %, or 70 % over play) instead of the platform
 * dim, the card 24 dp from each side, centred.
 */
@Composable
fun BananaDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    overPlay: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        ClearDialogDim()
        val noRipple = remember { MutableInteractionSource() }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(BananaTheme.scrim(overPlay))
                .clickable(interactionSource = noRipple, indication = null, onClick = onDismissRequest),
        ) {
            DialogSurface(
                modifier = modifier
                    .padding(horizontal = BananaTheme.sizes.dialogMarginH)
                    .clickable(interactionSource = noRipple, indication = null) {},
                content = content,
            )
        }
    }
}

/**
 * Inside a dialog window: turns the platform dim off, so the kit's own ink scrim is the only one
 * (BananaDialog, and the shell's dialog destinations 18 / 19).
 */
@Composable
fun ClearDialogDim() {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect {
        window?.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window?.setDimAmount(0f)
    }
}

/** Ink scrim box for screenshot frames that show a sheet or dialog over a screen. */
@Composable
fun Scrim(modifier: Modifier = Modifier, overPlay: Boolean = false) {
    Box(modifier.fillMaxSize().background(BananaTheme.scrim(overPlay)))
}

