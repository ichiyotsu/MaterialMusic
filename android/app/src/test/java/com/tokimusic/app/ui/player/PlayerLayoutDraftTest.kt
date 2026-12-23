package com.tokimusic.app.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerLayoutDraftTest {
    @Test
    fun moreSheetBackReturnsToItsParentWithoutClosingTheWholeSheet() {
        val overview = PlayerLayoutEditorPage.Overview
        assertEquals(null, MoreSheetPage.Menu.parent(overview))
        assertEquals(MoreSheetPage.Menu, MoreSheetPage.Lyrics.parent(overview))
        assertEquals(MoreSheetPage.Menu, MoreSheetPage.Player.parent(overview))
        assertEquals(MoreSheetPage.Player, MoreSheetPage.Player.parent(PlayerLayoutEditorPage.PlayerHome))
        assertEquals(MoreSheetPage.Player, MoreSheetPage.Player.parent(PlayerLayoutEditorPage.Lyrics))
    }

    @Test
    fun playerShowsHomeFirstAndLyricsSecond() {
        assertEquals(listOf(PlayerLayoutEditorPage.PlayerHome, PlayerLayoutEditorPage.Lyrics), PlayerLayoutOverviewPages)
    }

    @Test
    fun applyingEachEditorPagePreservesTheOtherPagesPresets() {
        val installed = PlayerLayoutDraft(0, 1, 0)
        val draft = PlayerLayoutDraft(1, 0, 1)
        assertEquals(PlayerLayoutDraft(1, 0, 0), PlayerLayoutEditorPage.PlayerHome.withAppliedDraft(installed, draft))
        assertEquals(PlayerLayoutDraft(0, 1, 1), PlayerLayoutEditorPage.Lyrics.withAppliedDraft(installed, draft))
        assertEquals(installed, PlayerLayoutEditorPage.Overview.withAppliedDraft(installed, draft))
    }

    @Test
    fun insTransportDoublesTheNormalIconsButFitsCompactPanes() {
        val standard = insTransportDimensions(340f, compact = false)
        assertEquals(64f, standard.skipIcon, 0.01f)
        assertEquals(84f, standard.playIcon, 0.01f)
        val compact = insTransportDimensions(240f, compact = true)
        assertEquals(64f, compact.height, 0.01f)
        assertEquals(56f, compact.playIcon, 0.01f)
        assertEquals(56f, compact.skipIcon, 0.01f)
    }

    @Test
    fun draftKeepsEachSectionIndependentAndLeavesOriginalUnchanged() {
        val installed = PlayerLayoutDraft(0, 1, 0)
        val pending = installed.withPreset(PlayerLayoutSection.Cover, 1)
            .withPreset(PlayerLayoutSection.Lyrics, 1)
        assertEquals(0, installed.preset(PlayerLayoutSection.Cover))
        assertEquals(0, installed.preset(PlayerLayoutSection.Lyrics))
        assertEquals(PlayerLayoutDraft(1, 1, 1), pending)
        assertEquals(PlayerLayoutDraft(1, 0, 1), pending.withPreset(PlayerLayoutSection.Controls, 0))
    }
}
