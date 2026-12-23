package com.tokimusic.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.tokimusic.app.ui.theme.CoverColors
import com.tokimusic.app.ui.theme.LocalReduceMotion
import com.tokimusic.app.ui.theme.LocalSheetCardBlurEnabled
import com.tokimusic.app.ui.theme.LocalTokiSheetGlass
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.theme.TokiSheetGlassStyle
import com.tokimusic.app.ui.theme.tokiSheetGlassModifier
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.abs

internal const val PartialSheetOffset = 1f / 3f
private val SheetGripHeight = 28.dp
private val SheetShape = RoundedCornerShape(PopupCornerRadius)

/** A quick, linear rise with a short velocity taper and no bounce. */
internal fun quickSheetEntranceFraction(fraction: Float): Float {
    val t = fraction.coerceIn(0f, 1f)
    val linearEnd = 0.72f
    val tail = 1f - linearEnd
    if (t <= linearEnd) return t / (linearEnd + tail / 2f)
    val remaining = 1f - t
    return 1f - remaining * remaining / (tail * (1f + linearEnd))
}

/** The maximum detent is additionally clamped to measured content height during layout. */
internal fun sheetOpeningOffset(initiallyExpanded: Boolean): Float =
    if (initiallyExpanded) 0f else PartialSheetOffset

/** The content height includes the handle. Unknown or tall content can use all safe space. */
internal fun sheetMinOffset(contentHeightPx: Float?, safeHeightPx: Float): Float {
    if (contentHeightPx == null || safeHeightPx <= 0f) return 0f
    return (1f - contentHeightPx / safeHeightPx).coerceIn(0f, 1f)
}

internal fun sheetSettleOffset(offset: Float, velocity: Float, minOffset: Float = 0f): Float {
    val partialOffset = maxOf(PartialSheetOffset, minOffset)
    val position = offset.coerceIn(minOffset, 1f)
    val dismissVelocityThreshold = minOffset + (partialOffset - minOffset) * 0.6f
    return when {
        velocity < -900f -> minOffset
        velocity > 900f -> if (position > dismissVelocityThreshold || partialOffset == minOffset) 1f else partialOffset
        else -> listOf(minOffset, partialOffset, 1f).minByOrNull { abs(it - position) } ?: partialOffset
    }
}

/** Keep a fully opened sheet anchored to its content, even if the next page is taller. */
internal fun sheetRestingOffset(detent: Float, bound: Float): Float =
    if (detent < 1f && detent <= bound + 0.001f) 0f else detent

internal val LocalFloatingSheetContentHeight = compositionLocalOf<((Int?) -> Unit)?> { null }

/** Put inside verticalScroll and before content padding to report unconstrained content height. */
@Composable
internal fun Modifier.reportFloatingSheetContentHeight(): Modifier {
    val reportHeight = LocalFloatingSheetContentHeight.current
    return if (reportHeight == null) this else onSizeChanged { reportHeight(it.height) }
}

/** Shared shell and glass palette for Mine, player More and Listen Together. */
@Suppress("UNUSED_PARAMETER") // Existing callers still pass their cover; glass follows the app theme.
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun TokiFloatingGlassSheet(
    onDismiss: () -> Unit,
    hazeState: HazeState?,
    coverColors: CoverColors? = null,
    onBackToParent: (() -> Unit)? = null,
    pageTint: Color? = null,
    initiallyExpanded: Boolean = false,
    quickEntrance: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val states = if (initiallyExpanded) {
        setOf(androidx.compose.material3.SheetValue.Hidden, androidx.compose.material3.SheetValue.Expanded)
    } else {
        setOf(androidx.compose.material3.SheetValue.Hidden, androidx.compose.material3.SheetValue.PartiallyExpanded,
            androidx.compose.material3.SheetValue.Expanded)
    }
    val sheetState = androidx.compose.material3.rememberBottomSheetState(
        initialValue = androidx.compose.material3.SheetValue.Hidden, enabledValues = states,
    )
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        if (onBackToParent != null) {
            androidx.compose.material3.TextButton(onClick = onBackToParent) {
                androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(com.tokimusic.app.R.string.common_back))
            }
        }
        content()
    }
}
