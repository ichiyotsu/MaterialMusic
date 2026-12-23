package com.tokimusic.app.data

/** Never display a partial playlist as if its duration were complete. */
internal fun completePlaylistDurationMs(expectedTrackCount: Int, durationsMs: List<Long>): Long? {
    if (expectedTrackCount <= 0 || durationsMs.size != expectedTrackCount) return null
    var total = 0L
    for (ms in durationsMs) {
        if (ms <= 0L || ms > Long.MAX_VALUE - total) return null
        total += ms
    }
    return total
}

/** Compact numeric time for narrow recommendation cards, with hours when needed. */
internal fun formatPlaylistCardDuration(ms: Long): String {
    val seconds = ms / 1_000L
    val hours = seconds / 3_600L
    val minutes = seconds / 60L % 60L
    val sec = (seconds % 60L).toString().padStart(2, '0')
    return if (hours == 0L) "$minutes:$sec" else "$hours:${minutes.toString().padStart(2, '0')}:$sec"
}
