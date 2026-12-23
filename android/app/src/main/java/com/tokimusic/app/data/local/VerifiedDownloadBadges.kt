package com.tokimusic.app.data.local

import android.net.Uri
import java.io.File

/** Only an actual, nonempty app download may advertise the download badge. */
internal fun verifiedDownloadBadgeKeys(
    downloadDir: File,
    tracks: List<LocalTrack>,
    hasContent: (Uri) -> Boolean = { false },
): Set<String> = buildSet {
    val root = runCatching { downloadDir.canonicalFile }.getOrNull() ?: return@buildSet
    for (track in tracks) {
        val source = track.originSource
        if (source !in setOf("NETEASE", "QQ") || track.originId.isBlank()) continue
        val uri = Uri.parse(track.uri)
        val verified = when (uri.scheme) {
            "file" -> uri.path?.let { path ->
                runCatching { File(path).canonicalFile }.getOrNull()?.let { file ->
                    (track.downloadedByToki || file.parentFile == root) &&
                        file.name.startsWith("dl_") && file.isFile && file.canRead() && file.length() > 0L
                }
            } == true
            "content" -> track.downloadedByToki && hasContent(uri)
            else -> false
        }
        if (!verified) continue
        add("LOCAL:${track.uri}")
        add("$source:${track.originId}")
    }
}
