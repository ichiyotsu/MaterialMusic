package com.tokimusic.app.ui.home

import com.tokimusic.app.data.model.Song
import com.tokimusic.app.player.Retrospective
import java.util.Locale

enum class FavoriteMixBasis { Genre, Artist, Track }
data class FavoriteMix(
    val songs: List<Song> = emptyList(),
    val basis: FavoriteMixBasis = FavoriteMixBasis.Track,
    val genre: String? = null,
)

/** No metadata inference from source, country, title or artist name. */
internal fun buildFavoriteMix(history: List<Pair<Song, Retrospective.PlayCount>>): FavoriteMix {
    val entries = history.filter { it.second.plays > 0 }.distinctBy { it.first.source to it.first.id }
    if (entries.isEmpty()) return FavoriteMix()
    val totalPlays = entries.sumOf { it.second.plays.toLong() }
    val tagged = entries.mapNotNull { entry ->
        val genre = entry.first.genre.trim().takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        genre to entry
    }
    val byPlays = compareByDescending<Pair<Song, Retrospective.PlayCount>> { it.second.plays }
        .thenByDescending { it.second.seconds }.thenBy { it.first.source.name }.thenBy { it.first.id }
    // Sparse tags must not make a handful of songs stand in for someone's whole history.
    if (tagged.sumOf { it.second.second.plays.toLong() } * 2 >= totalPlays) {
        val groups = tagged.groupBy { it.first.lowercase(Locale.ROOT) }
        val dominant = groups.entries.maxWithOrNull(
            compareBy<Map.Entry<String, List<Pair<String, Pair<Song, Retrospective.PlayCount>>>>> {
                it.value.sumOf { entry -> entry.second.second.plays.toLong() }
            }.thenBy { it.value.sumOf { entry -> entry.second.second.seconds } }.thenByDescending { it.key },
        )?.value
        if (!dominant.isNullOrEmpty()) {
            return FavoriteMix(
                dominant.map { it.second }.sortedWith(byPlays).take(30).map { it.first },
                FavoriteMixBasis.Genre,
                dominant.first().first,
            )
        }
    }

    fun artists(song: Song) = song.artists.map { it.name.trim().lowercase(Locale.ROOT) }
        .filter { it.isNotEmpty() }.distinct()
    val artistPlays = mutableMapOf<String, Long>()
    entries.forEach { (song, count) ->
        artists(song).forEach { name -> artistPlays[name] = (artistPlays[name] ?: 0L) + count.plays }
    }
    val ordered = if (artistPlays.isEmpty()) entries.sortedWith(byPlays) else entries.sortedWith(
        compareByDescending<Pair<Song, Retrospective.PlayCount>> { (song, _) ->
            artists(song).maxOfOrNull { artistPlays.getValue(it) } ?: 0L
        }.then(byPlays),
    )
    return FavoriteMix(ordered.take(30).map { it.first }, if (artistPlays.isEmpty()) FavoriteMixBasis.Track else FavoriteMixBasis.Artist)
}
