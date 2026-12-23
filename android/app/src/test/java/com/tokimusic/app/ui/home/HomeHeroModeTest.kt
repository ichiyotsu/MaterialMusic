package com.tokimusic.app.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeHeroModeTest {
    @Test fun populatedOnlineHomeDoesNotRenderAPlaybackOrStartCard() {
        assertEquals(HomeHeroMode.None, homeHeroMode(false, true, false, true))
        assertEquals(HomeHeroMode.None, homeHeroMode(false, false, false, true))
    }

    @Test fun emptyOnlineHomeOpensRealSearch() {
        assertEquals(HomeHeroMode.Search, homeHeroMode(false, false, false, false))
    }

    @Test fun localWithoutMediaUsesAnActionThatCanPopulateTheLibrary() {
        assertEquals(HomeHeroMode.GrantAudio, homeHeroMode(true, false, false, false))
        assertEquals(HomeHeroMode.ScanLocal, homeHeroMode(true, true, false, false))
    }

    @Test fun importedLocalSongsStayAccessibleWithoutScanPermission() {
        assertEquals(HomeHeroMode.OpenLibrary, homeHeroMode(true, false, true, true))
    }
}
