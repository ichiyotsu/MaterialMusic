package com.tokimusic.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class DetailTrackLayoutTest {
    @Test
    fun codesignPlaylistActionsStackInNarrowPanesAndAtLargeTextSizes() {
        assertEquals(false, codesignPlaylistHeaderAside(false, 700f, 1f))
        assertEquals(false, codesignPlaylistHeaderAside(true, 531f, 1f))
        assertEquals(true, codesignPlaylistHeaderAside(true, 532f, 1f))
        assertEquals(false, codesignPlaylistHeaderAside(true, 700f, 1.36f))
    }

    @Test
    fun emptyAndOddCountsDontCreateExtraRows() {
        assertEquals(0, detailTrackRowCount(0))
        assertEquals(1, detailTrackRowCount(1))
        assertEquals(1, detailTrackRowCount(2))
        assertEquals(2, detailTrackRowCount(3))
        assertEquals(2, detailTrackRowCount(4))
    }

    @Test
    fun wideGridLaysOutTracksInRowMajorOrder() {
        val tracks = listOf(1, 2, 3, 4, 5)
        val rows = List(detailTrackRowCount(tracks.size)) { row ->
            List(2) { column -> tracks.getOrNull(detailTrackIndexAt(row, column)) }
        }
        assertEquals(listOf(listOf(1, 2), listOf(3, 4), listOf(5, null)), rows)
    }

    @Test
    fun oddListRoundsEachColumnAtItsOwnEnd() {
        assertEquals(3, detailTrackColumnCount(5, 0))
        assertEquals(2, detailTrackColumnCount(5, 1))
        assertEquals(2, detailTrackColumnCount(4, 0))
        assertEquals(2, detailTrackColumnCount(4, 1))
        assertEquals(0, detailTrackColumnCount(1, 1))
    }
}
