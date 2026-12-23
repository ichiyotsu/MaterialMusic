package com.tokimusic.app.data

import com.tokimusic.app.data.model.Artist
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Queue persistence tests (sixth round, batch 2, item 2): the last queue
 * is saved as JSON and restored on cold start without autoplay. A corrupt
 * entry must never crash the restore.
 */
class QueueStoreTest {
    private fun neSong() = Song(186016, "晴天", listOf(Artist(4721, "周杰伦")), albumName = "叶惠美", durationMs = 269_000)
    private fun qqSong() = Song(
        com.tokimusic.app.data.model.qqSongId("0039MnYb0qxYhV"), "晴天",
        listOf(Artist(4558, "周杰伦", mid = "0025NhlN2yWrP4")), source = MusicSource.QQ, sourceId = "0039MnYb0qxYhV", albumMid = "002KJbA2JH7GgY",
    )
    private fun localSong() = Song(
        com.tokimusic.app.data.model.localSongId("content://media/external/audio/media/42"), "本地歌",
        listOf(Artist(0, "未知歌手")), source = MusicSource.LOCAL, sourceId = "content://media/external/audio/media/42",
    )

    @Test
    fun encodeDecodeRoundTripsAllSources() {
        val songs = listOf(neSong(), qqSong(), localSong())
        val restored = decodeQueue(encodeQueue(songs))
        assertEquals(3, restored.size)
        assertEquals(MusicSource.NETEASE, restored[0].source)
        assertEquals("晴天", restored[0].name)
        assertEquals("周杰伦", restored[0].artistText)
        assertEquals(4721L, restored[0].artists.single().id)
        assertEquals("叶惠美", restored[0].albumName)
        assertEquals(269_000L, restored[0].durationMs)
        assertEquals(MusicSource.QQ, restored[1].source)
        assertEquals("0039MnYb0qxYhV", restored[1].sourceId)
        assertEquals("0025NhlN2yWrP4", restored[1].artists.single().mid)
        assertEquals("002KJbA2JH7GgY", restored[1].albumMid)
        assertEquals(MusicSource.LOCAL, restored[2].source)
        assertEquals("content://media/external/audio/media/42", restored[2].sourceId)
    }

    @Test
    fun oldRecordsKeepNamesAndDoNotInventProviderIds() {
        val result = decodeQueue("""[{"id":1,"name":"旧歌","source":"QQ","artist":"歌手 A / 歌手 B"}]""").single()
        assertEquals(listOf("歌手 A", "歌手 B"), result.artists.map { it.name })
        assertTrue(result.artists.all { it.id == 0L && it.mid.isBlank() })
        assertEquals(0L, result.albumId)
        assertEquals("", result.albumMid)
    }

    @Test
    fun decodeEmptyOrCorruptReturnsEmpty() {
        assertTrue(decodeQueue("").isEmpty())
        assertTrue(decodeQueue("not json").isEmpty())
        assertTrue(decodeQueue("[{\"name\":\"\"}]").isEmpty())
        assertTrue(decodeQueue("[{\"id\":1}]").isEmpty())
    }

    @Test
    fun decodeUnknownSourceFallsBackToNetease() {
        val restored = decodeQueue("""[{"id":1,"name":"x","artist":"","album":"","pic":"","duration":0,"source":"NOPE","sourceId":""}]""")
        assertEquals(1, restored.size)
        assertEquals(MusicSource.NETEASE, restored[0].source)
    }

    @Test fun queueHistoryRoundTripAndDedupe() {
        val first = listOf(neSong(), qqSong())
        val next = appendQueueHistory(emptyList(), first, 1000L)
        val same = appendQueueHistory(next, first, 2000L)
        assertEquals(1, same.size)
        assertEquals(2000L, same.single().recordedAt)
        val two = appendQueueHistory(same, listOf(localSong()), 3000L)
        val restored = decodeQueueHistory(encodeQueueHistory(two))
        assertEquals(2, restored.size)
        assertEquals(MusicSource.LOCAL, restored.first().songs.first().source)
        assertEquals(first.map { it.id }, restored.last().songs.map { it.id })
        assertEquals(emptyList<QueueHistoryEntry>(), decodeQueueHistory("invalid"))
    }

    @Test fun queueHistoryIsBoundedAndIgnoresEmptyQueues() {
        val entries = (1L..9L).fold(emptyList<QueueHistoryEntry>()) { old, id ->
            appendQueueHistory(old, listOf(neSong().copy(id = id)), id)
        }
        assertEquals(6, entries.size)
        assertEquals(9L, entries.first().recordedAt)
        assertEquals(entries, appendQueueHistory(entries, emptyList(), 10L))
    }
}
