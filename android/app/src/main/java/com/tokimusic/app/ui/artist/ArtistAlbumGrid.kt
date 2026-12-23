package com.tokimusic.app.ui.artist

/** Fixed-width phone grid: pad the last row so a single cover never grows. */
internal fun <T : Any> artistAlbumRows(albums: List<T>): List<List<T?>> =
    albums.chunked(3).map { row -> List(3) { row.getOrNull(it) } }
