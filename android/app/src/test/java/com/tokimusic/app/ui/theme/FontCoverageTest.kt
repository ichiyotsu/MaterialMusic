package com.tokimusic.app.ui.theme

import androidx.compose.ui.text.font.FontFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 2026-12-11 第 7 项：内置字体移除，全 App 使用系统当前字体。 */
class FontCoverageTest {

    @Test
    fun allFamiliesAreSystemDefault() {
        assertEquals(FontFamily.Default, ChromeFamily)
        assertEquals(FontFamily.Default, InterFamily)
        assertEquals(FontFamily.Default, CjkBoldFamily)
        assertEquals(FontFamily.Default, JpBoldFamily)
        assertEquals(FontFamily.Default, KrBoldFamily)
        assertEquals(FontFamily.Default, FredokaFamily)
    }

    @Test
    fun fontFamilyForTextPassesThrough() {
        assertNull(fontFamilyForText("中文abc123"))
        assertEquals(FontFamily.Default, fontFamilyForText("abc", FontFamily.Default))
    }
}
