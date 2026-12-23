package com.tokimusic.app.data.lyric

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeWordTimingTest {
    @Test fun yrcAndQrcProvideDistinctTimings() {
        assertTrue(YrcParser.parseYrc("[1000,1000](1000,300,0)你好(1300,700,0)世界").single().hasTimedWords())
        assertTrue(QrcParser.parseQrc("[1000,1000]你好(1000,300)世界(1300,700)").single().hasTimedWords())
    }

    @Test fun lrcAndPlainTextAreNotTimedWords() {
        assertFalse(YrcParser.parseLrc("[00:01.00]你好世界").single().hasTimedWords())
        assertFalse(YrcParser.parsePlainText("你好世界", 1000L).single().hasTimedWords())
    }

    @Test fun duplicateStartsAndWhitespaceDoNotAdvertiseNativeTiming() {
        assertFalse(LyricLine(1000, 1000, listOf(
            LyricWord(1000, 400, "你好"),
            LyricWord(1000, 400, "世界"),
            LyricWord(1800, 200, " "),
        )).hasTimedWords())
    }
}
