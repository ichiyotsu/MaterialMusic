package com.tokimusic.app.lx

import java.net.InetAddress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LxPolicyTest {
    @Test fun localAndInsecureUrlsAreRejected() {
        for (url in listOf(
            "http://example.com/track.mp3", "https://127.0.0.1/track.mp3",
            "https://[::1]/track.mp3", "https://localhost/track.mp3",
            "https://example.local/track.mp3", "https://example.com:8080/track.mp3",
            "https://admin:password@example.com/track.mp3", "content://example/track.mp3",
        )) assertNull(url, lxHttpsUrl(url))
        assertNotNull(lxHttpsUrl("https://example.com/track.mp3"))
    }

    @Test fun dnsCanOnlyReturnPublicIpv4() {
        for (ip in listOf("127.0.0.1", "10.0.0.1", "100.100.100.200", "169.254.169.254",
            "192.168.1.1", "172.16.0.1", "198.18.0.1", "198.51.100.1", "::1", "::ffff:127.0.0.1",
            "224.0.0.1", "240.0.0.1", "0.0.0.0")) {
            assertFalse(ip, lxPublicAddress(InetAddress.getByName(ip)))
        }
        assertTrue(lxPublicAddress(InetAddress.getByName("1.1.1.1")))
    }

    @Test fun scriptMetadataIsReadWithoutCodeExecution() {
        val script = LxScript.parse(
            "\uFEFF/**\n * @name Synthetic\u202e Source\n * @version 1\n */\nthrow Error('never run')",
            "fixture.js",
        )
        assertEquals("Synthetic Source", script.name)
        assertEquals("1", script.metadata["version"])
        assertTrue(script.raw.endsWith("throw Error('never run')"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun nonJavaScriptFileIsRejected() {
        LxScript.parse("anything", "incorrect.txt")
    }
}
