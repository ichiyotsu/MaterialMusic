package com.tokimusic.app.data.local

import com.tokimusic.app.data.model.MusicSource
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SourceDownloadDestinationTest {
    @get:Rule val storage = TemporaryFolder()

    @Test fun selectsOnlyAnExistingDirectoryForTheActualSongSource() {
        val root = storage.root.canonicalFile
        val netease = File(root, "netease/cloudmusic/Music").also { it.mkdirs() }
        val qq = File(root, "Music/QQ音乐").also { it.mkdirs() }
        File(root, "Music/NeteaseMusic").writeText("not a directory")
        assertEquals(listOf(netease), existingSourceDownloadFolders(root, MusicSource.NETEASE))
        assertEquals(listOf(qq), existingSourceDownloadFolders(root, MusicSource.QQ))
        assertTrue(existingSourceDownloadFolders(root, MusicSource.LOCAL).isEmpty())
    }

    @Test fun absentArtistFoldersAndOtherAppsPrivateTreesNeverBecomeDestinations() {
        val root = storage.root.canonicalFile
        File(root, "Android/data/com.netease.cloudmusic/files/Music").mkdirs()
        File(root, "Android/data/com.tencent.qqmusic/files/qqmusic/song").mkdirs()
        assertTrue(existingSourceDownloadFolders(root, MusicSource.NETEASE).isEmpty())
        assertTrue(existingSourceDownloadFolders(root, MusicSource.QQ).isEmpty())
        assertFalse(File(root, "netease").exists())
        assertFalse(File(root, "qqmusic").exists())
    }
}
