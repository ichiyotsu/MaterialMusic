package com.tokimusic.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** MaterialMusic layout spacing, independent of any Toki design token snapshot. */
@Composable
fun tokiSpace(key: String): Dp = when (key) {
    "sm" -> 8.dp
    "md" -> 12.dp
    "lg" -> 16.dp
    "xl" -> 24.dp
    else -> error("Unknown spacing: $key")
}
