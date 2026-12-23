package com.tokimusic.app.data

import com.tokimusic.app.data.model.Artist
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Song
import org.json.JSONArray
import org.json.JSONObject

/**
 * Queue persistence (sixth round, batch 2, item 2): the last queue is
 * saved as a JSON array of {id,name,artist,album,pic,duration,source,
 * sourceId} and restored on cold start WITHOUT autoplay, so the
 * MiniPlayer shows the last played song (Q12-7). Pure functions —
 * unit-tested, no Android. A corrupt entry is dropped, never crashes
 * the restore.
 */
fun encodeQueue(songs: List<Song>): String {
    val arr = JSONArray()
    for (s in songs) {
        arr.put(
            JSONObject()
                .put("id", s.id)
                .put("name", s.name)
                .put("artist", s.artistText)
                .put("artists", JSONArray().apply {
                    s.artists.forEach { artist ->
                        put(JSONObject().put("id", artist.id).put("name", artist.name).put("mid", artist.mid))
                    }
                })
                .put("album", s.albumName)
                .put("albumId", s.albumId)
                .put("albumMid", s.albumMid)
                .put("pic", s.picUrl)
                .put("duration", s.durationMs)
                .put("source", s.source.name)
                .put("sourceId", s.sourceId)
                .put("mediaMid", s.mediaMid)
                .put("genre", s.genre),
        )
    }
    return arr.toString()
}

fun decodeQueue(json: String): List<Song> {
    if (json.isBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val name = o.optString("name", "")
            if (name.isBlank()) return@mapNotNull null
            val source = runCatching { MusicSource.valueOf(o.optString("source", "NETEASE")) }
                .getOrDefault(MusicSource.NETEASE)
            Song(
                id = o.optLong("id", 0),
                name = name,
                artists = o.optJSONArray("artists")?.let { stored ->
                    (0 until stored.length()).mapNotNull { index ->
                        val item = stored.optJSONObject(index) ?: return@mapNotNull null
                        val artistName = item.optString("name")
                        if (artistName.isBlank()) null
                        else Artist(item.optLong("id"), artistName, mid = item.optString("mid"))
                    }
                }?.takeIf { it.isNotEmpty() }
                    ?: o.optString("artist", "").split(" / ").filter { it.isNotBlank() }.map { Artist(0, it) },
                albumName = o.optString("album", ""),
                albumId = o.optLong("albumId"),
                albumMid = o.optString("albumMid"),
                picUrl = o.optString("pic", ""),
                durationMs = o.optLong("duration", 0),
                source = source,
                sourceId = o.optString("sourceId", ""),
                mediaMid = o.optString("mediaMid", ""),
                genre = o.optString("genre", ""),
            )
        }
    }.getOrDefault(emptyList())
}

/** Local queue history records only queues which actually played, never suggested content. */
data class QueueHistoryEntry(val recordedAt: Long, val songs: List<Song>)
fun encodeQueueHistory(entries: List<QueueHistoryEntry>): String = JSONArray().apply {
    entries.forEach { put(JSONObject().put("at", it.recordedAt).put("songs", encodeQueue(it.songs))) }
}.toString()

fun decodeQueueHistory(json: String): List<QueueHistoryEntry> = runCatching {
    val arr = JSONArray(json)
    (0 until arr.length()).mapNotNull { i ->
        val item = arr.optJSONObject(i) ?: return@mapNotNull null
        val songs = decodeQueue(item.optString("songs"))
        val at = item.optLong("at")
        if (songs.isEmpty() || at <= 0L) null else QueueHistoryEntry(at, songs)
    }.take(6)
}.getOrDefault(emptyList())

fun appendQueueHistory(entries: List<QueueHistoryEntry>, songs: List<Song>, at: Long): List<QueueHistoryEntry> {
    if (songs.isEmpty()) return entries
    val ids = songs.map { it.source to it.id }
    return (listOf(QueueHistoryEntry(at, songs)) + entries.filterNot { it.songs.map { song -> song.source to song.id } == ids }).take(6)
}
