package com.tokimusic.app.ui

import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** buildMixes 纯函数（大改版 Phase A）：去重、门槛、截断、组序。 */
class MixBuilderTest {
    private fun song(id: Long, source: MusicSource = MusicSource.NETEASE) =
        Song(id = id, name = "s$id", artists = emptyList(), source = source)

    @Test
    fun groupsBelowMinSongsAreOmitted() {
        val mixes = buildMixes(
            frequent = (1L..4L).map { song(it) },
            recent = (1L..6L).map { song(it) },
            liked = emptyList(),
        )
        assertEquals(listOf(MixKind.Recent), mixes.map { it.kind })
    }

    @Test
    fun previewKeepsEveryCardVisibleAtZeroHistory() {
        val mixes = buildMixPreviews(emptyList(), emptyList(), emptyList())
        assertEquals(MixKind.entries, mixes.map { it.kind })
        assertTrue(mixes.all { it.songs.isEmpty() })
    }

    @Test
    fun previewCanPlayOneRealSongWithoutInventingTracksForOtherMixes() {
        val track = song(15)
        val mixes = buildMixPreviews(emptyList(), listOf(track, track), emptyList())
        assertEquals(listOf(emptyList<Song>(), listOf(track), emptyList()), mixes.map { it.songs })
    }

    @Test
    fun dedupeBySourceAndIdAndLimit() {
        val frequent = (1L..40L).map { song(it) } + song(1L) + song(1L, MusicSource.QQ)
        val mixes = buildMixes(frequent, emptyList(), emptyList())
        assertEquals(1, mixes.size)
        assertEquals(30, mixes[0].songs.size)
        // 同 id 不同源是两首歌，去重键含 source（截断前 41 首去重后 41）。
        val all = buildMixes(frequent, emptyList(), emptyList(), limit = 100)
        assertEquals(41, all[0].songs.size)
    }

    @Test
    fun groupOrderFrequentRecentLiked() {
        val six = (1L..6L).map { song(it) }
        val mixes = buildMixes(six, six, six)
        assertEquals(
            listOf(MixKind.Frequent, MixKind.Recent, MixKind.Liked),
            mixes.map { it.kind },
        )
        assertTrue(mixes.all { it.songs.size == 6 })
    }
}
