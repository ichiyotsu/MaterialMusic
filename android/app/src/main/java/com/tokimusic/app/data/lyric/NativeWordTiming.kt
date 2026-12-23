package com.tokimusic.app.data.lyric

/**
 * Whole-line LRC/plain-text fallbacks never qualify. Native timing requires at
 * least two nonblank timed segments with distinct starts within the same line.
 */
internal fun LyricLine.hasTimedWords(): Boolean {
    var firstStart: Long? = null
    for (word in words) {
        if (word.text.isBlank() || word.durationMs <= 0L) continue
        if (firstStart == null) firstStart = word.startMs
        else if (word.startMs != firstStart) return true
    }
    return false
}
