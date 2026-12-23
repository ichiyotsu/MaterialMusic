package com.tokimusic.app.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LiveLyricsNotificationPolicyTest {
    @Test fun showsOnlyTheCurrentLyricWhilePlayingAndUnlocked() {
        assertEquals("current lyric", lyricNotificationText(true, true, true, "  current lyric  "))
    }

    @Test fun hidesWhenDisabledPausedLockedOrMissingLyrics() {
        for ((enabled, playing, unlocked) in listOf(
            Triple(false, true, true), Triple(true, false, true), Triple(true, true, false),
        )) {
            assertNull(lyricNotificationText(enabled, playing, unlocked, "lyric"))
        }
        assertNull(lyricNotificationText(true, true, true, null))
        assertNull(lyricNotificationText(true, true, true, "  "))
    }
}
