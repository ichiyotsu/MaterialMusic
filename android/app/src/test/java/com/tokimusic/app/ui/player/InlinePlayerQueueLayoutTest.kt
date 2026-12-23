package com.tokimusic.app.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InlinePlayerQueueLayoutTest {
    @Test
    fun phonePortraitFinishesWithArtworkAndControlsAboveQueue() {
        val height = 760f
        val queue = inlinePlayerQueueHeightDp(height, shortControls = false)
        assertEquals(342f, queue, 0.01f)
        assertTrue(height - queue >= 290f)
        assertFalse(useInlineQueueSideBySide(390f, height))
    }

    @Test
    fun shortLandscapeReservesPlaybackSpaceAndUsesSideBySideArtwork() {
        val height = 320f
        val queue = inlinePlayerQueueHeightDp(height, shortControls = true)
        assertEquals(116f, queue, 0.01f)
        assertTrue(height - queue >= 204f)
        assertTrue(useInlineQueueSideBySide(690f, height))
        assertFalse(useInlineQueueSideBySide(390f, height))
    }

    @Test
    fun verySmallWindowsNeverGetNegativeOrUnboundedQueueSpace() {
        assertEquals(0f, inlinePlayerQueueHeightDp(0f, shortControls = false), 0.01f)
        assertEquals(0f, inlinePlayerQueueHeightDp(180f, shortControls = true), 0.01f)
    }

    @Test
    fun landscapePadKeepsLyricsVisibleInExpandedQueue() {
        val height = 640f
        val reserve = padQueuePlaybackReserveDp(height, fontScale = 1f)
        val reveal = playerQueueViewportDp(height, false, 1f, 0f, reserve)
        val full = playerQueueViewportDp(height, false, 1f, 1f, reserve)
        assertTrue(full > reveal)
        assertEquals(192f, height - full, 0.01f)
        assertTrue(padQueuePlaybackReserveDp(height, fontScale = 2f) > reserve)
        assertEquals(0f, padQueuePlaybackReserveDp(0f, fontScale = 2f), 0.01f)
    }

    @Test
    fun landscapePadQueuePairsTracksWithoutLosingOddLastTrack() {
        assertEquals(0, queueRowCount(0, 2))
        assertEquals(1, queueRowCount(1, 2))
        assertEquals(1, queueRowCount(2, 2))
        assertEquals(2, queueRowCount(3, 2))
        assertEquals(3, queueRowCount(3, 1))
    }

}
