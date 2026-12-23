package com.tokimusic.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingKindTest {
    @Test
    fun freshInstallAndInterruptedSetupWelcome() {
        assertTrue(shouldShowOnboarding(false, 0, 0, 32, 100, 100))
        assertTrue(shouldShowOnboarding(false, 0, 32, 32, 100, 100))
    }

    @Test
    fun packageUpgradeSkipsWelcomeEvenWithoutAnySavedData() {
        assertFalse(shouldShowOnboarding(false, 0, 0, 32, 100, 200))
        assertFalse(shouldShowOnboarding(false, 0, 31, 32, 100, 200))
        assertFalse(shouldShowOnboarding(false, 0, 32, 32, 100, 200))
    }

    @Test
    fun legacyVersionMarkerOrRestoredAccountSkipsWelcome() {
        assertFalse(shouldShowOnboarding(false, 0, 31, 32, 0, 0))
        assertFalse(shouldShowOnboarding(true, 0, 0, 32, 100, 100))
    }

    @Test
    fun completedSetupNeverRepeats() {
        assertFalse(shouldShowOnboarding(false, 32, 32, 32, 100, 100))
        assertFalse(shouldShowOnboarding(false, 31, 0, 32, 100, 100))
    }
}
