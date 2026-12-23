package com.tokimusic.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaylistDurationTest {
    @Test fun completePlaylistTotalsEveryTrack() {
        assertEquals(130_000L, completePlaylistDurationMs(2, listOf(60_000L, 70_000L)))
    }

    @Test fun missingTracksAndDurationsAreNotShownAsTotals() {
        assertNull(completePlaylistDurationMs(2, listOf(60_000L)))
        assertNull(completePlaylistDurationMs(2, listOf(60_000L, 0L)))
        assertNull(completePlaylistDurationMs(0, emptyList()))
        assertNull(completePlaylistDurationMs(2, listOf(Long.MAX_VALUE, 1L)))
    }

    @Test fun metadataTimeIsShortEnoughForCards() {
        assertEquals("4:08", formatPlaylistCardDuration(248_000L))
        assertEquals("2:04:08", formatPlaylistCardDuration(7_448_000L))
    }
}
