package com.tokimusic.app.ui.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchHistoryTest {
    @Test fun mostRecentSearchIsTrimmedAndMovedToFront() {
        val other = SearchHistoryEntry("桜", SearchFilter.Songs)
        val old = SearchHistoryEntry("Orbit", SearchFilter.Artists)
        val update = SearchHistoryEntry("  ORBIT ", SearchFilter.Artists)
        assertEquals(
            listOf(SearchHistoryEntry("ORBIT", SearchFilter.Artists), other),
            pushSearchHistory(listOf(other, old), update),
        )
    }

    @Test fun sameQueryInAnotherScopeStaysDistinct() {
        val song = SearchHistoryEntry("花火", SearchFilter.Songs)
        val lyric = song.copy(filter = SearchFilter.Lyrics)
        assertEquals(listOf(lyric, song), pushSearchHistory(listOf(song), lyric))
    }

    @Test fun blankEntriesAreIgnoredAndHistoryIsBounded() {
        val blank = SearchHistoryEntry("  ", SearchFilter.Songs)
        assertTrue(pushSearchHistory(emptyList(), blank).isEmpty())
        val older = (1..20).map { SearchHistoryEntry("song $it", SearchFilter.Songs) }
        val recent = SearchHistoryEntry("絵", SearchFilter.Artists)
        assertEquals(listOf(recent) + older.take(11), pushSearchHistory(older, recent))
    }
}
