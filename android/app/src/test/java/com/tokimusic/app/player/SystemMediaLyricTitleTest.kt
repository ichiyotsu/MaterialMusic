package com.tokimusic.app.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SystemMediaLyricTitleTest {
    @Test
    fun disabledPausedBlankAndMissingIdentityRestoreNormalMetadata() {
        assertNull(systemMediaLyricTitle(false, true, "key", "line"))
        assertNull(systemMediaLyricTitle(true, false, "key", "line"))
        assertNull(systemMediaLyricTitle(true, true, "key", "  "))
        assertNull(systemMediaLyricTitle(true, true, null, "line"))
    }

    @Test
    fun visibleMetadataChangesOnlyForNewLineOrSongAndClipsWithoutSplittingUnicode() {
        val first = systemMediaLyricTitle(true, true, "key", "  Sing\n together  ")
        assertEquals(SystemMediaLyricTitle("key", "Sing together"), first)
        assertEquals(first, systemMediaLyricTitle(true, true, "key", "Sing together"))
        assertEquals(SystemMediaLyricTitle("next", "Sing together"), systemMediaLyricTitle(true, true, "next", "Sing together"))
        val clipped = systemMediaLyricTitle(true, true, "key", "♫".repeat(118) + "🎵🎵🎵")
        assertEquals("♫".repeat(118) + "🎵…", clipped?.line)
    }
}
