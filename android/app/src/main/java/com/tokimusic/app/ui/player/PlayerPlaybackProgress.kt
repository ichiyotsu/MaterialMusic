package com.tokimusic.app.ui.player

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.tokimusic.app.data.model.Song
import com.tokimusic.app.ui.components.TokiText
import com.tokimusic.app.ui.components.rememberPlayerThumbLiftScale
import kotlinx.coroutines.delay

internal data class PlayerSeekColors(val active: Color, val inactive: Color, val thumb: Color)

/** Main-player seek bar with a guard against stale playback ticks after a seek. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerPlaybackProgress(
    song: Song,
    durationMs: Long,
    positionMs: Long,
    seekColors: PlayerSeekColors,
    primaryText: Color,
    secondaryText: Color,
    modifier: Modifier = Modifier,
    preview: Boolean = false,
    onSeek: (Long) -> Unit,
) {
    val duration = durationMs.coerceAtLeast(1L)
    val enabled = durationMs > 0L
    val canSeek = enabled && !preview
    val sliderState = remember(song.source, song.id, duration) {
        SliderState(positionMs.coerceIn(0L, duration).toFloat(), 0, 0f..duration.toFloat())
    }
    val interaction = remember(sliderState) { MutableInteractionSource() }
    val dragging by interaction.collectIsDraggedAsState()
    var seekGuardUntil by remember(sliderState) { mutableLongStateOf(0L) }
    LaunchedEffect(positionMs, dragging, seekGuardUntil, sliderState) {
        if (!dragging) {
            // Don't let stale playback ticks pull the thumb backwards during or just after a seek.
            val wait = seekGuardUntil - SystemClock.elapsedRealtime()
            if (wait > 0L) delay(wait)
            if (!sliderState.isDragging) sliderState.value = positionMs.coerceIn(0L, duration).toFloat()
        }
    }
    val commitSeek: () -> Unit = {
        if (canSeek) {
            seekGuardUntil = SystemClock.elapsedRealtime() + 700L
            onSeek(sliderState.value.toLong().coerceIn(0L, duration))
        }
    }
    Column(modifier.fillMaxWidth()) {
        Slider(
            state = sliderState,
            enabled = canSeek,
            onValueChange = { if (canSeek) sliderState.value = it },
            onValueChangeFinished = commitSeek,
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = seekColors.thumb,
                activeTrackColor = seekColors.active,
                inactiveTrackColor = seekColors.inactive,
                disabledThumbColor = if (preview) seekColors.thumb else Color.Unspecified,
                disabledActiveTrackColor = if (preview) seekColors.active else Color.Unspecified,
                disabledInactiveTrackColor = if (preview) seekColors.inactive else Color.Unspecified,
            ),
            interactionSource = interaction,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TokiText(
                formatClock(sliderState.value.toLong()),
                style = MaterialTheme.typography.labelLarge,
                color = primaryText,
                maxLines = 1,
            )
            TokiText(
                if (enabled) formatClock(durationMs) else "–:–",
                style = MaterialTheme.typography.labelLarge,
                color = secondaryText,
                maxLines = 1,
            )
        }
    }
}
