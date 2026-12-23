package com.tokimusic.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class TwoDetentSheetTest {
    @Test fun slowDragSettlesAtTheNearestDetent() {
        assertEquals(0f, sheetSettleOffset(0.08f, 0f), 0.0001f)
        assertEquals(PartialSheetOffset, sheetSettleOffset(0.52f, 0f), 0.0001f)
        assertEquals(1f, sheetSettleOffset(0.8f, 0f), 0.0001f)
    }

    @Test fun fastFlingOpensOrDismissesOneLevelAtATime() {
        assertEquals(0f, sheetSettleOffset(0.5f, -1000f), 0.0001f)
        assertEquals(PartialSheetOffset, sheetSettleOffset(0.04f, 1000f), 0.0001f)
        assertEquals(1f, sheetSettleOffset(PartialSheetOffset, 1000f), 0.0001f)
    }
    @Test fun shortContentIsTheExpansionLimit() {
        val minOffset = sheetMinOffset(contentHeightPx = 330f, safeHeightPx = 900f)
        assertEquals(0.6333333f, minOffset, 0.0001f)
        assertEquals(minOffset, sheetSettleOffset(0f, -1200f, minOffset), 0.0001f)
        assertEquals(minOffset, sheetSettleOffset(0.65f, 0f, minOffset), 0.0001f)
        assertEquals(1f, sheetSettleOffset(0.68f, 1200f, minOffset), 0.0001f)
    }

    @Test fun tallOrUnmeasuredContentRetainsSafeViewportForScrolling() {
        assertEquals(0f, sheetMinOffset(contentHeightPx = 1000f, safeHeightPx = 900f), 0.0001f)
        assertEquals(0f, sheetMinOffset(contentHeightPx = null, safeHeightPx = 900f), 0.0001f)
        assertEquals(0f, sheetMinOffset(contentHeightPx = 330f, safeHeightPx = 240f), 0.0001f)
        assertEquals(0f, sheetSettleOffset(PartialSheetOffset, -1200f), 0.0001f)
    }

    @Test fun expandedOpeningStopsAtTheContentBound() {
        val safeHeight = 900f
        val shortContent = 330f
        val expanded = sheetOpeningOffset(initiallyExpanded = true)
        val minOffset = sheetMinOffset(shortContent, safeHeight)
        val shownHeight = safeHeight * (1f - expanded.coerceIn(minOffset, 1f))
        assertEquals(shortContent, shownHeight, 0.0001f)
        assertEquals(0f, expanded, 0.0001f)
    }

    @Test fun otherSheetsStillOpenAtThePartialDetent() {
        assertEquals(PartialSheetOffset, sheetOpeningOffset(initiallyExpanded = false), 0.0001f)
    }
    @Test fun fullyOpenedSheetCanGrowWithItsNextPage() {
        val shortPageBound = sheetMinOffset(contentHeightPx = 330f, safeHeightPx = 900f)
        val resting = sheetRestingOffset(detent = shortPageBound, bound = shortPageBound)
        val longPageBound = sheetMinOffset(contentHeightPx = 770f, safeHeightPx = 900f)
        val nextHeight = 900f * (1f - resting.coerceAtLeast(longPageBound))
        assertEquals(770f, nextHeight, 0.001f)
        assertEquals(PartialSheetOffset, sheetRestingOffset(PartialSheetOffset, 0f), 0.0001f)
        assertEquals(1f, sheetRestingOffset(1f, shortPageBound), 0.0001f)
    }

}
