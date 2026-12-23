package com.tokimusic.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.tokimusic.app.ui.theme.LocalReduceMotion
import com.tokimusic.app.ui.theme.LocalTokiSheetGlass
import com.tokimusic.app.ui.theme.tokiSheetButtonGlass
import dev.chrisbanes.haze.HazeState
import kotlin.math.ceil
import kotlin.math.floor

internal fun LayoutCoordinates.dropdownRegionInWindow(): IntRect? {
    val bounds = boundsInWindow()
    if (bounds.isEmpty) return null
    val left = ceil(bounds.left).toInt()
    val top = ceil(bounds.top).toInt()
    val right = floor(bounds.right).toInt()
    val bottom = floor(bounds.bottom).toInt()
    return if (right > left && bottom > top) IntRect(left, top, right, bottom) else null
}

/** End-align to the trigger; flip vertically before sliding over content. */
internal fun glassDropdownPosition(
    anchor: IntRect,
    region: IntRect,
    window: IntSize,
    menu: IntSize,
    direction: LayoutDirection,
    gap: Int,
    preferAbove: Boolean,
    coverTrigger: Boolean = false,
): IntOffset {
    val left = region.left.coerceIn(0, window.width)
    val top = region.top.coerceIn(0, window.height)
    val right = region.right.coerceIn(left, window.width)
    val bottom = region.bottom.coerceIn(top, window.height)
    val outset = if (coverTrigger) 2 * gap else 0
    val endAligned = if (direction == LayoutDirection.Ltr) anchor.right - menu.width + outset else anchor.left - outset
    val above = anchor.top - gap - menu.height
    val below = anchor.bottom + gap
    val aboveFits = above >= top
    val belowFits = below + menu.height <= bottom
    val preferred = when {
        // Keep the current-value footer at the same height as the closed trigger.
        coverTrigger -> anchor.bottom + gap - menu.height
        preferAbove && aboveFits -> above
        !preferAbove && belowFits -> below
        aboveFits -> above
        belowFits -> below
        preferAbove -> above
        else -> below
    }
    return IntOffset(
        endAligned.coerceIn(left, maxOf(left, right - menu.width)),
        preferred.coerceIn(top, maxOf(top, bottom - menu.height)),
    )
}

/** Focusable popup on top of the content, constrained to the enclosing pane. */
@Composable
internal fun <T> TokiGlassDropdown(
    expanded: Boolean,
    onDismiss: () -> Unit,
    options: List<T>,
    selected: T,
    optionLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    region: IntRect?,
    hazeState: HazeState? = null,
    expandFromValue: Boolean = false,
) {
    androidx.compose.material3.DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        options.forEach { option ->
            androidx.compose.material3.DropdownMenuItem(
                text = { androidx.compose.material3.Text(optionLabel(option)) },
                onClick = { onDismiss(); onSelect(option) },
                enabled = true,
                leadingIcon = if (option == selected) {
                    { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Default.Check, contentDescription = null) }
                } else null,
            )
        }
    }
}
