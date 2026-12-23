package com.tokimusic.app.ui.home

import com.tokimusic.app.data.api.explicitGenre
import com.tokimusic.app.data.model.Artist
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Song
import com.tokimusic.app.player.Retrospective
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MixPlaylistDataTest {
    private fun play(
        id: Long, count: Int, genre: String = "", artist: String = "Artist",
        source: MusicSource = MusicSource.NETEASE,
    ): Pair<Song, Retrospective.PlayCount> =
        Song(id, "Song $id", listOf(Artist(0, artist)), source = source, genre = genre) to
            Retrospective.PlayCount(id, source.name, count, count * 15L)

    @Test fun dominantGenreUsesAllPlayCountsNotJustTheSingleMostPlayedSong() {
        val mix = buildFavoriteMix(listOf(play(1, 9, "Rock"), play(2, 8, "JAZZ"), play(3, 7, "jazz")))
        assertEquals(FavoriteMixBasis.Genre, mix.basis)
        assertEquals("JAZZ", mix.genre)
        assertEquals(listOf(2L, 3L), mix.songs.map { it.id })
    }

    @Test fun missingGenreUsesArtistHistoryInsteadOfPretendingSourceIsGenre() {
        val mix = buildFavoriteMix(listOf(
            play(1, 10, artist = "A"), play(2, 2, "Rock", "B"), play(3, 9, artist = "C"), play(4, 8, artist = "c"),
        ))
        assertEquals(FavoriteMixBasis.Artist, mix.basis)
        assertEquals(listOf(3L, 4L, 1L, 2L), mix.songs.map { it.id })
    }

    @Test fun capIsThirtyAndSameTrackIdInSeparateSourcesIsNotADuplicate() {
        val sameNetease = play(50, 100)
        val sameQq = play(50, 99, source = MusicSource.QQ)
        val mix = buildFavoriteMix(listOf(sameNetease, sameNetease, sameQq) + (1L..45).map { play(it, 10) })
        assertEquals(30, mix.songs.size)
        assertEquals(listOf(sameNetease.first, sameQq.first), mix.songs.take(2))
        assertTrue(buildFavoriteMix(emptyList()).songs.isEmpty())
    }
    @Test fun catalogGenreMustBeAnExplicitHumanReadableLabel() {
        assertEquals("Indie Pop", explicitGenre(JSONObject().put("genreName", " Indie Pop ")))
        assertEquals("爵士", explicitGenre(JSONObject().put("genreName", 13).put("genre_name", "爵士")))
        assertEquals("", explicitGenre(JSONObject().put("genre", 27)))
        assertEquals("", explicitGenre(JSONObject().put("genre", "27")))
        assertEquals("", explicitGenre(JSONObject().put("genre", "未知")))
    }
}
