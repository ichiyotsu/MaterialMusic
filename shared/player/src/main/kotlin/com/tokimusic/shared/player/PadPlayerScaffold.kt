package com.tokimusic.shared.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared landscape playback layout. Media, controls and lyrics remain platform slots:
 * Android uses Coil and Media3, while Windows supplies its own artwork and player.
 */
@Composable
fun PadPlayerMainLayout(
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
    artwork: @Composable (Modifier) -> Unit,
    controls: @Composable (compact: Boolean) -> Unit,
    lyrics: @Composable () -> Unit,
) {
    val leftWidth = PadPlayerLayout.leftWidthDp(width.value).dp
    val coverWidth = PadPlayerLayout.coverWidthDp(leftWidth.value - 48f).dp
    val compact = height.value < PadPlayerLayout.COMPACT_HEIGHT_DP
    Row(modifier.fillMaxSize().padding(vertical = 8.dp)) {
        Column(
            Modifier.width(leftWidth).fillMaxHeight().padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Measure the controls first; the art gets only the square that can fit.
            artwork(Modifier.weight(1f, fill = false).widthIn(max = coverWidth).aspectRatio(1f))
            Spacer(Modifier.height(if (compact) 8.dp else 16.dp))
            Box(Modifier.width(coverWidth)) { controls(compact) }
        }
        Box(Modifier.weight(1f).fillMaxHeight().padding(start = 8.dp, end = 16.dp)) {
            lyrics()
        }
    }
}

@Composable
fun PadPlayerQueueLayout(
    modifier: Modifier = Modifier,
    playback: @Composable () -> Unit,
    lyrics: @Composable () -> Unit,
) {
    Row(
        modifier.fillMaxSize().padding(horizontal = PadPlayerLayout.QUEUE_INSET_DP.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(PadPlayerLayout.QUEUE_GUTTER_DP.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { playback() }
        Box(Modifier.weight(1f).fillMaxHeight()) { lyrics() }
    }
}
