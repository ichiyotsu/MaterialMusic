package com.tokimusic.app.data.api

import org.json.JSONObject
import com.tokimusic.app.data.model.Artist
import com.tokimusic.app.data.model.Song
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QqSingerWordmarkTest {
    private val joker = "002J4UUk29y8BY"
    private val taylor = "000qrPik2w6lDr"
    private val png = "https://music-conf-cdn.y.qq.com/ocs/pp/15c266/example/wordmark.png"

    private fun header(mid: String, type: Int, source: String) = JSONObject()
        .put("SingerMid", mid)
        .put("SingerNameSpecialDisplay", JSONObject().put("DisplayType", type).put("PicFile", source))

    @Test fun sameArtistLinkRequiresBothProviderIdAndRecognizedName() {
        assertEquals(joker, linkedQqWordmarkMid(5781L, "薛之谦"))
        assertEquals(joker, linkedQqWordmarkMid(5781L, "薛之謙"))
        assertNull(linkedQqWordmarkMid(1L, "薛之谦"))
        assertNull(linkedQqWordmarkMid(5781L, "其他歌手"))
    }

    @Test fun acceptsAnyMatchingArtistWithStandaloneCdnArtwork() {
        assertEquals(png, qqSingerWordmarkUrl(header(joker, 2, png), joker))
        assertEquals(png, qqSingerWordmarkUrl(header(taylor, 2, png), taylor))
    }

    @Test fun crossSourceNeedsTwoDistinctCreditsAndMatchingDurations() {
        val credit = Artist(10, "五月天", mid = joker)
        val first = Song(11, "Song One", listOf(credit), durationMs = 211000)
        val second = Song(12, "Song Two", listOf(credit), durationMs = 235000)
        val local = listOf(first, second)
        assertTrue(wordmarkCatalogMatches(local, listOf(first.copy(durationMs = 211800), second), joker))
        assertFalse(wordmarkCatalogMatches(local, listOf(first, first), joker))
        assertFalse(wordmarkCatalogMatches(local, listOf(first, second.copy(durationMs = 99999)), joker))
        assertFalse(wordmarkCatalogMatches(local, listOf(first, second), taylor))
    }

    @Test fun missingArtworkAndMismatchedArtistUseTheFallback() {
        assertNull(qqSingerWordmarkUrl(null, joker))
        assertNull(qqSingerWordmarkUrl(header(joker, 0, png), joker))
        assertNull(qqSingerWordmarkUrl(header(joker, 2, ""), joker))
        assertNull(qqSingerWordmarkUrl(header(joker, 2, png), taylor))
    }

    @Test fun acceptsNeitherUntrustedOriginsNorNonImageResources() {
        val rejected = listOf(
            png.replace("https:", "http:"),
            png.replace("music-conf-cdn.y.qq.com", "music-conf-cdn.y.qq.com.example.net"),
            png.replace("music-conf-cdn.y.qq.com", "user@music-conf-cdn.y.qq.com"),
            png.replace("/ocs/pp/", "/other/"),
            png.replace("wordmark.png", "page.html"),
            "file:///tmp/artist.png",
        )
        rejected.forEach { assertNull(it, qqSingerWordmarkUrl(header(joker, 2, it), joker)) }
    }
}
