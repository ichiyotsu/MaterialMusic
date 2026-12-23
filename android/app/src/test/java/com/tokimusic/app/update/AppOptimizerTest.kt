package com.tokimusic.app.update

import org.junit.Assert.assertEquals
import org.junit.Test

class AppOptimizerTest {
    @Test fun formatBytesReadable() {
        assertEquals("0 B", AppOptimizer.formatBytes(0))
        assertEquals("512 B", AppOptimizer.formatBytes(512))
        assertEquals("1.5 KB", AppOptimizer.formatBytes(1536))
        assertEquals("26.5 MB", AppOptimizer.formatBytes(27_832_027))
    }

    @Test fun formatBytesUsesDotDecimalInCommaLocale() {
        // 大排查 S11：逗号小数点地区（德语）之前会输出 "1,5 KB"。
        val previous = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.GERMANY)
            assertEquals("1.5 KB", AppOptimizer.formatBytes(1536))
            assertEquals("26.5 MB", AppOptimizer.formatBytes(27_832_027))
        } finally {
            java.util.Locale.setDefault(previous)
        }
    }
}
