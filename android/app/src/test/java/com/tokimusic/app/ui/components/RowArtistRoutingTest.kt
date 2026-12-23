package com.tokimusic.app.ui.components

import com.tokimusic.app.data.model.Artist
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RowArtistRoutingTest {
    @Test fun collaboratorRoutesUsingTheExactArtistAndProvider() {
        val artists = listOf(Artist(19, "First", mid = "firstQq"), Artist(42, "Second", mid = "secondQq"))
        val destinations = mutableListOf<String>()
        val song = Song(1, "Duet", artists, source = MusicSource.QQ, albumName = "Album", albumMid = "albumQq")
        resolveArtistTapAt(song, 1, { destinations.add("netease:$it") }, { destinations.add("qq:$it") })
        resolveArtistTapAt(song.copy(source = MusicSource.NETEASE), 1, { destinations.add("netease:$it") }, { destinations.add("qq:$it") })
        assertEquals(listOf("qq:secondQq", "netease:42"), destinations)
        assertTrue(song.hasAlbumDestination())
        assertFalse(song.copy(albumMid = "").hasAlbumDestination())
        assertFalse(song.copy(source = MusicSource.LOCAL, albumId = 15).hasAlbumDestination())
    }
    @Test fun missingIdentityDoesNotOpenAnUnrelatedArtist() {
        val song = Song(1, "Duet", listOf(Artist(1, "First", mid = "qqId"), Artist(2, "Second")), source = MusicSource.QQ)
        var navigations = 0
        resolveArtistTapAt(song, 1, { navigations++ }, { navigations++ })
        resolveArtistTapAt(song, 2, { navigations++ }, { navigations++ })
        assertEquals(0, navigations)
    }
}
