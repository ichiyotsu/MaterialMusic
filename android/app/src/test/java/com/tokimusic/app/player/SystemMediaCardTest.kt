package com.tokimusic.app.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SystemMediaCardTest {
    @Test fun favoriteUsesOnlyKnownEnabledNeteaseIdentity() {
        assertEquals(42L, mediaCardFavoriteId("NETEASE", "42", ready = true, enabled = true))
        for (source in listOf("QQ", "LOCAL", "YOUTUBEMUSIC", null)) {
            assertNull(mediaCardFavoriteId(source, "42", ready = true, enabled = true))
        }
        assertNull(mediaCardFavoriteId("NETEASE", "42", ready = false, enabled = true))
        assertNull(mediaCardFavoriteId("NETEASE", "42", ready = true, enabled = false))
        assertNull(mediaCardFavoriteId("NETEASE", "???", ready = true, enabled = true))
        assertNull(mediaCardFavoriteId("NETEASE", "-42", ready = true, enabled = true))
    }

    @Test fun lyricTitleDoesNotLeakAcrossSongsOrWhenDisabled() {
        assertEquals("Line", mediaCardLyricTitle(true, "NETEASE:1:", "NETEASE:1:", "Line"))
        assertNull(mediaCardLyricTitle(false, "NETEASE:1:", "NETEASE:1:", "Line"))
        assertNull(mediaCardLyricTitle(true, "QQ:1:Q1", "NETEASE:1:", "Line"))
        assertNull(mediaCardLyricTitle(true, null, null, "Line"))
        assertNull(mediaCardLyricTitle(true, "NETEASE:1:", "NETEASE:1:", " "))
    }
}
