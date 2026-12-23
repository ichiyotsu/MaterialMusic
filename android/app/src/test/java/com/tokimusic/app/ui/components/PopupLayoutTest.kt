package com.tokimusic.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class PopupLayoutTest {
    @Test fun narrowPopupWrapsActionsInsteadOfShrinkingTouchTargets() {
        assertEquals(2, songActionColumns(220f))
        assertEquals(2, songActionColumns(279f))
        assertEquals(4, songActionColumns(280f))
        assertEquals(4, songActionColumns(420f))
    }
}
