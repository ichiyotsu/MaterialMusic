package com.tokimusic.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 四个一级页的固定悬浮标题页名判定：标题恰为该页区域名时用
 * Fredoka SemiBold；二级页（哪怕标题恰好同名）不算。
 */
class PageNameTitleTest {
    private fun check(dest: Dest, second: Boolean, title: String) = isPageNameTitle(
        dest, second, title,
        homeTitle = "TokiMusic",
        libraryTitle = "媒体库",
        exploreTitle = "探索",
        searchTitle = "搜索",
    )

    @Test
    fun fourPageNamesMatch() {
        assertTrue(check(Dest.Home, false, "TokiMusic"))
        assertTrue(check(Dest.Explore, false, "探索"))
        assertTrue(check(Dest.Library, false, "媒体库"))
        assertTrue(check(Dest.Search, false, "搜索"))
    }

    @Test
    fun secondLevelIsNeverPageName() {
        assertFalse(check(Dest.Home, true, "TokiMusic"))
        assertFalse(check(Dest.Library, true, "媒体库"))
    }

    @Test
    fun crossDestAndSectionTitlesNeverMatch() {
        assertFalse(check(Dest.Home, false, "媒体库"))
        assertFalse(check(Dest.Library, false, "TokiMusic"))
        assertFalse(check(Dest.Library, false, "听歌排行"))
    }
}
