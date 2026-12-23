package com.tokimusic.app.player

import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Test

class MonthlyMemoryTest {
    private fun date(year: Int, month: Int, day: Int): Long = Calendar.getInstance().apply {
        clear()
        set(year, month - 1, day, 14, 0)
    }.timeInMillis

    @Test fun countsCompactedAndRawPlaysSeparatelyBySourceAndMonth() {
        val may = date(2025, 5, 31)
        val june = date(2025, 6, 1)
        val events = listOf(
            PlayEvent(1, "NETEASE", emptyList(), 15L, may),
            PlayEvent(1, "QQ", emptyList(), 999L, may),
            PlayEvent(1, "NETEASE", emptyList(), 15L, june),
        )
        val old = listOf(MonthlySongAgg(Retrospective.monthKey(may), 1, "NETEASE", 2, 45))
        val months = Retrospective.monthlyTopMerged(events, old, june, 30, true, 1)
        assertEquals(listOf(Retrospective.monthKey(june), Retrospective.monthKey(may)), months.map { it.first })
        assertEquals(listOf("NETEASE" to 3, "QQ" to 1), months.last().second.map { it.source to it.plays })
        assertEquals(1, months.first().second.single().plays)
    }

    @Test fun limitsToThirtyWithoutRequiringThirtyDistinctSongs() {
        val now = date(2025, 6, 1)
        val events = (1L..39L).map { PlayEvent(it, "LOCAL", emptyList(), it, now) }
        val months = Retrospective.monthlyTopMerged(events, emptyList(), now, 30, true, 1)
        assertEquals((39L downTo 10L).toList(), months.single().second.map { it.songId })
        assertEquals(1, Retrospective.monthlyTopMerged(events.take(1), emptyList(), now, 30, true, 1).single().second.size)
        assertEquals(emptyList<Any>(), Retrospective.monthlyTopMerged(emptyList(), emptyList(), now, 30, true, 1))
    }
}
