package com.tokimusic.app.ui.artist

import org.junit.Assert.assertEquals
import org.junit.Test

class ArtistAlbumGridTest {
    @Test fun threeColumnsWrapAndKeepEmptySlots() {
        assertEquals(listOf(listOf(1, 2, 3), listOf(4, null, null)), artistAlbumRows(listOf(1, 2, 3, 4)))
        assertEquals(listOf(listOf(1, 2, null)), artistAlbumRows(listOf(1, 2)))
        assertEquals(listOf(listOf(1, 2, 3)), artistAlbumRows(listOf(1, 2, 3)))
        assertEquals(emptyList<List<Int?>>(), artistAlbumRows(emptyList<Int>()))
    }
}
