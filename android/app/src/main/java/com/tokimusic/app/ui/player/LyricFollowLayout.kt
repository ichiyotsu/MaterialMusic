package com.tokimusic.app.ui.player

import kotlin.math.abs

/** Positions measured at the top of the invariant original-text block. */
internal data class LyricRowOffset(val index: Int, val offsetPx: Int)

/** Non-snapshot memory of the last applied row display options. */
internal class LyricSecondaryLayout(translation: Boolean, phonetics: Boolean) {
    private var settings = translation to phonetics

    fun update(translation: Boolean, phonetics: Boolean): Boolean {
        val next = translation to phonetics
        if (next == settings) return false
        settings = next
        return true
    }
}

/**
 * Pick the playback line when following, or the visible original line closest to the
 * reading anchor while browsing. Exclude tops above the clip if a readable one exists.
 * The old offset is intentionally unchanged, even if it is between item boundaries.
 */
internal fun pinnedLyricAfterReflow(
    offsets: List<LyricRowOffset>,
    active: Int,
    anchorOffset: Int,
    visualStartOffset: Int,
    browsing: Boolean,
): LyricRowOffset? {
    if (!browsing) offsets.firstOrNull { it.index == active }?.let { return it }
    val readable = offsets.filter { it.offsetPx >= visualStartOffset }
    return readable.ifEmpty { offsets }.minByOrNull { abs(it.offsetPx - anchorOffset) }
}
