package com.tokimusic.app.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerPreviewScaleTest {
    @Test fun scaleNeverExceedsEightyPercent() {
        assertEquals(.8f, playerPreviewScale(400, 800, 400, 800), .001f)
    }

    @Test fun scaleUsesOneRatioForBothAxesAndFitsEitherOrientation() {
        assertEquals(.5f, playerPreviewScale(400, 800, 320, 400), .001f)
        assertEquals(.4f, playerPreviewScale(1000, 600, 400, 600), .001f)
        assertEquals(0f, playerPreviewScale(0, 600, 400, 600), 0f)
    }
}
