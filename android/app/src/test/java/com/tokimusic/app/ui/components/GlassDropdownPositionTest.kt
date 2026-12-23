package com.tokimusic.app.ui.components

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Test

class GlassDropdownPositionTest {
    @Test fun languageMenuExpandsAroundTheTrailingControl() {
        assertEquals(
            IntOffset(206, 448),
            glassDropdownPosition(
                IntRect(263, 566, 348, 614), IntRect(24, 330, 356, 632),
                IntSize(380, 700), IntSize(150, 172), LayoutDirection.Ltr, 6, true, coverTrigger = true,
            ),
        )
    }

    @Test fun searchMenuOpensBelowAndStaysWithinRightHandPane() {
        assertEquals(
            IntOffset(784, 110),
            glassDropdownPosition(
                IntRect(870, 56, 974, 104), IntRect(620, 32, 988, 356),
                IntSize(1000, 720), IntSize(190, 220), LayoutDirection.Ltr, 6, false,
            ),
        )
    }

    @Test fun limitedImeSpaceClampsInsideContentAndMirrorsTheTrailingEdgeInRtl() {
        assertEquals(
            IntOffset(26, 36),
            glassDropdownPosition(
                IntRect(26, 48, 94, 100), IntRect(20, 32, 308, 206),
                IntSize(330, 700), IntSize(172, 170), LayoutDirection.Rtl, 6, false,
            ),
        )
    }

    @Test fun preferenceFlipsWhenTheOtherSideCanFit() {
        assertEquals(
            IntOffset(158, 120),
            glassDropdownPosition(
                IntRect(30, 60, 348, 114), IntRect(24, 46, 356, 500),
                IntSize(380, 700), IntSize(190, 172), LayoutDirection.Ltr, 6, true,
            ),
        )
    }
}
