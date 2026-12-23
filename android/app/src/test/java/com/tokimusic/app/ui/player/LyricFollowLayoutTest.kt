package com.tokimusic.app.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricFollowLayoutTest {
    private val positions = listOf(
        LyricRowOffset(4, -240),
        LyricRowOffset(5, -42),
        LyricRowOffset(6, 28),
        LyricRowOffset(7, 113),
    )

    @Test fun playbackKeepsCurrentLyricAtExactlyItsPreviousOffset() {
        assertEquals(positions[1], pinnedLyricAfterReflow(positions, 5, 0, -100, browsing = false))
    }

    @Test fun manualBrowsingKeepsReadingPositionEvenIfActiveLineIsVisible() {
        assertEquals(positions[2], pinnedLyricAfterReflow(positions, 7, 0, -100, browsing = true))
    }

    @Test fun aClippedRowDoesNotBecomeTheVisibleAnchor() {
        assertEquals(positions[2], pinnedLyricAfterReflow(positions, -1, -35, -35, browsing = true))
    }

    @Test fun choosesNearestVisibleRowWhenPlayingLyricIsOutsideViewport() {
        assertEquals(positions[2], pinnedLyricAfterReflow(positions, 15, 0, -100, browsing = false))
    }

    @Test fun emptyLayoutDoesNotRequestScroll() {
        assertNull(pinnedLyricAfterReflow(emptyList(), 5, 0, -100, browsing = false))
    }

    @Test fun unchangedSettingsDoNotRequestReflowAgain() {
        val state = LyricSecondaryLayout(translation = true, phonetics = false)
        assertFalse(state.update(translation = true, phonetics = false))
        assertTrue(state.update(translation = false, phonetics = false))
        assertTrue(state.update(translation = false, phonetics = true))
        assertFalse(state.update(translation = false, phonetics = true))
    }
}
