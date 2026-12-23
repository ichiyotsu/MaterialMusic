package com.tokimusic.app.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerPaneBehaviorTest {
    @Test
    fun lyricsAndQueueReturnOnlyAfterIntentionalRightSwipe() {
        assertFalse(isPlayerPaneBackSwipe(-120f, 60f))
        assertFalse(isPlayerPaneBackSwipe(59.9f, 60f))
        assertTrue(isPlayerPaneBackSwipe(60f, 60f))
        assertTrue(isPlayerPaneBackSwipe(160f, 60f))
        assertFalse(isPlayerPaneBackSwipe(60f, 0f))
    }

    @Test
    fun sharedFadeBandScalesWithShortLyricViewAndCapsAtTallView() {
        assertEquals(18f, lyricFadeEdgePx(200, 36f), 0.001f)
        assertEquals(36f, lyricFadeEdgePx(800, 36f), 0.001f)
        assertEquals(36f, lyricFadeEdgePx(0, 36f), 0.001f)
    }

    @Test
    fun activeLyricAnchorDoesNotCountTopPaddingTwice() {
        assertEquals(0, lyricItemOffsetAtAnchor(72, -72))
        assertEquals(44, lyricItemOffsetAtAnchor(64, -20))
    }
}
