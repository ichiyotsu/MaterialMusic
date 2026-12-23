package com.tokimusic.app.data.local

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import com.tokimusic.app.data.model.MusicSource
import java.io.File
import java.util.concurrent.CancellationException

/** Only explicit, public music/download locations, never Android/data or a cache. */
internal fun sourceDownloadFolders(source: MusicSource): List<String> = when (source) {
    MusicSource.NETEASE -> listOf(
        "netease/cloudmusic/Music", "netease/cloudmusic/Download", "Netease/CloudMusic/Music",
        "Netease/CloudMusic/Download", "Music/网易云音乐", "Music/NeteaseMusic",
        "Download/网易云音乐", "Download/NeteaseMusic",
    )
    MusicSource.QQ -> listOf(
        "qqmusic/song", "QQMusic/song", "Music/QQ音乐", "Music/QQMusic",
        "Download/QQ音乐", "Download/QQMusic",
    )
    else -> emptyList()
}

internal fun existingSourceDownloadFolders(root: File, source: MusicSource): List<File> =
    sourceDownloadFolders(source).mapNotNull { path ->
        val folder = File(root, path)
        runCatching { folder.takeIf { it.isDirectory && it.canonicalFile == it.absoluteFile } }.getOrNull()
    }

/** Try user-granted and findable public destinations; never overwrite a provider's existing files. */
internal class SourceDownloadDestination(private val context: Context, private val fallback: File) {
    private val resolver = context.contentResolver

    fun publish(staged: File, source: MusicSource, preferredTree: String, name: String, mime: String): String? {
        if (staged.length() <= 0) return null
        if (preferredTree.isNotBlank()) {
            val tree = Uri.parse(preferredTree)
            if (tree.authority == "com.android.externalstorage.documents" &&
                resolver.persistedUriPermissions.any { it.uri == tree && it.isReadPermission && it.isWritePermission }
            ) {
                attempt {
                    val directory = DocumentFile.fromTreeUri(context, tree)?.takeIf { it.isDirectory && it.canWrite() }
                        ?: return@attempt null
                    val available = (0..20).asSequence().map { disambiguate(name, it) }
                        .firstOrNull { directory.findFile(it) == null } ?: return@attempt null
                    val file = directory.createFile(mime, available) ?: return@attempt null
                    finishContent(staged, file.uri, onWritten = { true }, cleanup = { file.delete() })
                }?.let { return it }
            }
        }

        @Suppress("DEPRECATION")
        val root = runCatching { Environment.getExternalStorageDirectory().canonicalFile }.getOrNull()
        for (directory in root?.let { existingSourceDownloadFolders(it, source) }.orEmpty()) {
            checkNotNull(root)
            val relative = directory.relativeTo(root).invariantSeparatorsPath
            val collection = when (relative.substringBefore('/')) {
                Environment.DIRECTORY_MUSIC -> MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                Environment.DIRECTORY_DOWNLOADS -> MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                else -> null
            }
            if (collection != null) {
                attempt {
                    val fields = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                        put(MediaStore.MediaColumns.RELATIVE_PATH, "$relative/")
                        put(MediaStore.MediaColumns.MIME_TYPE, mime)
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                    val uri = resolver.insert(collection, fields) ?: return@attempt null
                    finishContent(staged, uri, onWritten = {
                        resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null) == 1
                    }, cleanup = { resolver.delete(uri, null, null) })
                }?.let { return it }
            }
            attempt { writeFile(staged, directory, name) }?.let { return it }
        }
        return attempt {
            if (!fallback.isDirectory && !fallback.mkdirs()) return@attempt null
            writeFile(staged, fallback, name)
        }
    }

    private fun writeFile(staged: File, dir: File, name: String): String? {
        if (!dir.isDirectory || !dir.canWrite()) return null
        for (attempt in 0..20) {
            val file = File(dir, disambiguate(name, attempt))
            if (!file.createNewFile()) continue
            var complete = false
            try {
                complete = file.outputStream().use { out ->
                    staged.inputStream().use { it.copyTo(out) == staged.length() }
                }
                if (complete) return Uri.fromFile(file).toString()
            } finally {
                if (!complete) file.delete()
            }
        }
        return null
    }

    private fun finishContent(staged: File, uri: Uri, onWritten: () -> Boolean, cleanup: () -> Unit): String? {
        var complete = false
        try {
            val output = resolver.openOutputStream(uri, "w") ?: return null
            val copied = output.use { out -> staged.inputStream().use { it.copyTo(out) } }
            complete = copied == staged.length() && onWritten()
            return uri.toString().takeIf { complete }
        } finally {
            if (!complete) runCatching { cleanup() }
        }
    }

    private fun disambiguate(name: String, attempt: Int): String =
        if (attempt == 0) name else "${name.substringBeforeLast('.')} ($attempt).${name.substringAfterLast('.')}"

    private inline fun attempt(block: () -> String?): String? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}
