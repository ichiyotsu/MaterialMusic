package com.tokimusic.app.data.lyric

import org.junit.Assert.*
import org.junit.Test

class QrcParserTest {
    @Test fun syntheticLyricsDistinguishTimedWordsFromLrc() {
        val qrc = """<LyricContent LyricContent="[1000,1000]Hello(1000,500) world(1500,500)" />"""
        val lrc = "[00:01.000]Hello world"
        assertTrue(QrcParser.isQrc(qrc))
        assertFalse(QrcParser.isQrc(lrc))
        assertEquals("Hello world", QrcParser.parseQrc(qrc).single().text)
    }
}
