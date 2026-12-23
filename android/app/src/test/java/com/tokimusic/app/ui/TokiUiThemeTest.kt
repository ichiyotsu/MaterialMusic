package com.tokimusic.app.ui

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class MaterialMusicThemeTest {
    @Test fun materialExpressiveThemeAndNavigationAreUsed() {
        val theme = File("src/main/java/com/tokimusic/app/ui/theme/Theme.kt").readText()
        assertTrue(theme.contains("MaterialExpressiveTheme"))
        assertTrue(theme.contains("MotionScheme.expressive()"))
        val nav = File("src/main/java/com/tokimusic/app/ui/components/FloatingNavBar.kt").readText()
        assertTrue(nav.contains("ShortNavigationBar"))
        assertTrue(nav.contains("ShortNavigationBarItem"))
    }
    @Test fun wideWindowUsesRail() {
        assertFalse(usesNavigationRail(839.9f))
        assertTrue(usesNavigationRail(840f))
    }
}
