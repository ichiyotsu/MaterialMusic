package com.tokimusic.shared.player

/** Shared playback geometry, sourced from the Android landscape player. Units are dp. */
object PadPlayerLayout {
    const val COMPACT_HEIGHT_DP = 540f
    const val QUEUE_INSET_DP = 24
    const val QUEUE_GUTTER_DP = 16
    const val LYRICS_ACTIONS_WIDTH_DP = 48

    fun leftWidthDp(widthDp: Float): Float =
        (widthDp * 0.5f).coerceAtLeast(376f).coerceAtMost((widthDp - 200f).coerceAtLeast(0f))

    fun coverWidthDp(leftInnerWidthDp: Float): Float =
        (leftInnerWidthDp * 0.80f).coerceAtLeast(328f).coerceAtMost(leftInnerWidthDp.coerceAtLeast(0f))

    fun queueHeightDp(availableHeightDp: Float, shortControls: Boolean): Float {
        val playbackBudget = if (shortControls) 204f else 290f
        return minOf(availableHeightDp * 0.45f, (availableHeightDp - playbackBudget).coerceAtLeast(0f))
            .coerceAtLeast(0f)
    }

    fun queuePlaybackReserveDp(availableHeightDp: Float, fontScale: Float): Float =
        (availableHeightDp * 0.30f).coerceAtLeast(maxOf(146f, 112f * fontScale))
            .coerceAtMost((availableHeightDp * 0.72f).coerceAtLeast(0f))

    fun queueViewportDp(
        availableHeightDp: Float,
        shortControls: Boolean,
        revealFraction: Float,
        fullscreenFraction: Float,
        compactHeaderDp: Float,
    ): Float {
        val reveal = queueHeightDp(availableHeightDp, shortControls)
        val full = (availableHeightDp - compactHeaderDp).coerceAtLeast(0f)
        val expand = fullscreenFraction.coerceIn(0f, 1f)
        return (reveal + (full - reveal) * expand) * revealFraction.coerceIn(0f, 1f)
    }

    fun queueStageAfterDrag(stage: PlayerQueueStage, dragPx: Float, thresholdPx: Float): PlayerQueueStage =
        when {
            thresholdPx <= 0f -> stage
            stage == PlayerQueueStage.Reveal && -dragPx >= thresholdPx -> PlayerQueueStage.Full
            stage.isOpen && dragPx >= thresholdPx -> stage.collapse()
            else -> stage
        }
}

/** Keep the half reveal while opening or dismissing the full queue on either device. */
enum class PlayerQueueStage {
    Closed, Reveal, Full;

    val isOpen: Boolean get() = this != Closed

    fun collapse(): PlayerQueueStage = when (this) {
        Full -> Reveal
        Reveal, Closed -> Closed
    }
}
