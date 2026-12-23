package com.tokimusic.app.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Song

/** Resolve the contributor in this exact row, never a same-numbered artist in another song/source. */
internal fun resolveArtistTapAt(song: Song, artistIndex: Int, onNetease: (Long) -> Unit, onQq: (String) -> Unit) {
    val artist = song.artists.getOrNull(artistIndex) ?: return
    when (song.source) {
        MusicSource.NETEASE -> artist.id.takeIf { it > 0 }?.let(onNetease)
        MusicSource.QQ -> artist.mid.takeIf { it.isNotBlank() }?.let(onQq)
        else -> Unit
    }
}


internal val LocalOpenSongAlbum = staticCompositionLocalOf<((Song) -> Unit)?> { null }

internal fun Song.hasAlbumDestination(): Boolean = albumName.isNotBlank() && when (source) {
    MusicSource.NETEASE -> albumId > 0L
    MusicSource.QQ -> albumMid.isNotBlank()
    else -> false
}
