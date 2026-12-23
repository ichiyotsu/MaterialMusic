package com.tokimusic.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.tokimusic.app.ui.isPadLayout
import dev.chrisbanes.haze.HazeState

// Scope page-like surfaces to the physical right half of a landscape tablet.
internal const val PadPopupWidthFraction = 0.5f
internal val PopupEdgeInset = 12.dp
internal val PopupCornerRadius = 28.dp
internal val LocalPopupBackdrop = staticCompositionLocalOf<HazeState?> { null }

/** Preserve 56dp tap targets and label space in a narrow half-window. */
internal fun songActionColumns(availableWidthDp: Float): Int = if (availableWidthDp < 280f) 2 else 4

@Composable
internal fun usePadPopupRegion(): Boolean {
    val window = LocalConfiguration.current
    return isPadLayout(
        widthDp = window.screenWidthDp.toFloat(),
        heightDp = window.screenHeightDp.toFloat(),
        smallestWidthDp = window.smallestScreenWidthDp.toFloat(),
    )
}
