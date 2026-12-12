package com.infinityfe.app.scanner

import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.display.DualScreenCoordinator
import com.infinityfe.app.display.WizardTransitionPhase
import com.infinityfe.app.downloads.resolveRommDownloadRoot
import com.infinityfe.app.ui.screens.DownloadsQuickAction
import com.infinityfe.app.ui.screens.visibleDownloadsQuickActions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SecondaryRomRootAndDownloadsTest {

    @Test
    fun filterSecondaryRootDuplicatesKeepsPrimaryCopyCaseInsensitivelyAndMergesUniqueFiles() {
        val primaryNamesLower = setOf(
            "chrono trigger (usa).sfc",
            "super metroid.sfc"
        )
        val secondaryEntries = listOf(
            ScannedFileEntry(name = "Chrono Trigger (USA).SFC", fullPath = "/sd/snes/Chrono Trigger (USA).SFC"),
            ScannedFileEntry(name = "EarthBound (USA).sfc", fullPath = "/sd/snes/EarthBound (USA).sfc"),
            ScannedFileEntry(name = "super metroid.sfc", fullPath = "/sd/snes/super metroid.sfc"),
            ScannedFileEntry(name = "Final Fantasy VI.sfc", fullPath = "/sd/snes/Final Fantasy VI.sfc")
        )

        val filtered = filterSecondaryRootDuplicates(secondaryEntries, primaryNamesLower)
        assertEquals(
            listOf("EarthBound (USA).sfc", "Final Fantasy VI.sfc"),
            filtered.map { it.name }
        )

        // When primary has no entries for the platform, all secondary entries merge intact
        val uncontested = filterSecondaryRootDuplicates(secondaryEntries, emptySet())
        assertEquals(4, uncontested.size)
    }

    @Test
    fun resolveRommDownloadRootRoutesToSelectedFolderAndFallsBackToPrimaryWhenCleared() {
        val folder1Only = AppSettings(
            romRootPath = "/storage/emulated/0/ROMs",
            romRootTreeUri = "content://primary/ROMs",
            secondaryRomRootPath = null,
            secondaryRomRootTreeUri = null,
            rommDownloadTargetSlot = 2
        )
        assertEquals(1, folder1Only.effectiveRommDownloadSlot)
        assertEquals(
            "/storage/emulated/0/ROMs" to "content://primary/ROMs",
            resolveRommDownloadRoot(folder1Only)
        )

        val dualFoldersDefaultPrimary = folder1Only.copy(
            secondaryRomRootPath = "/storage/1A2B-3C4D/ROMs",
            secondaryRomRootTreeUri = "content://sd/ROMs",
            rommDownloadTargetSlot = 1
        )
        assertEquals(1, dualFoldersDefaultPrimary.effectiveRommDownloadSlot)
        assertEquals(
            "/storage/emulated/0/ROMs" to "content://primary/ROMs",
            resolveRommDownloadRoot(dualFoldersDefaultPrimary)
        )

        val dualFoldersTargetSecondary = dualFoldersDefaultPrimary.copy(rommDownloadTargetSlot = 2)
        assertEquals(2, dualFoldersTargetSecondary.effectiveRommDownloadSlot)
        assertEquals(
            "/storage/1A2B-3C4D/ROMs" to "content://sd/ROMs",
            resolveRommDownloadRoot(dualFoldersTargetSecondary)
        )
    }

    @Test
    fun visibleDownloadsQuickActionsMatchesDeterministicControllerAndTouchOrder() {
        assertEquals(
            listOf(
                DownloadsQuickAction.FIND_MISSING_ART,
                DownloadsQuickAction.REFRESH_ALL_ART
            ),
            visibleDownloadsQuickActions(isScraping = false, hasFinished = false)
        )
        assertEquals(
            listOf(
                DownloadsQuickAction.FIND_MISSING_ART,
                DownloadsQuickAction.REFRESH_ALL_ART,
                DownloadsQuickAction.CLEAR_FINISHED
            ),
            visibleDownloadsQuickActions(isScraping = false, hasFinished = true)
        )
        assertEquals(
            listOf(
                DownloadsQuickAction.FIND_MISSING_ART,
                DownloadsQuickAction.REFRESH_ALL_ART,
                DownloadsQuickAction.STOP_ART_SEARCH
            ),
            visibleDownloadsQuickActions(isScraping = true, hasFinished = true)
        )
    }

    @Test
    fun dualScreenCoordinatorTracksWizardCinematicsRaGridColumnsAndDownloadsActionFocus() {
        val coordinator = DualScreenCoordinator()
        assertEquals(WizardTransitionPhase.NONE, coordinator.state.value.setupWizard.transitionPhase)

        coordinator.setWizardTransitionPhase(WizardTransitionPhase.INTRO)
        assertEquals(WizardTransitionPhase.INTRO, coordinator.state.value.setupWizard.transitionPhase)

        coordinator.setWizardTransitionPhase(WizardTransitionPhase.OUTRO)
        assertEquals(WizardTransitionPhase.OUTRO, coordinator.state.value.setupWizard.transitionPhase)

        coordinator.setWizardTransitionPhase(WizardTransitionPhase.NONE)
        assertEquals(WizardTransitionPhase.NONE, coordinator.state.value.setupWizard.transitionPhase)

        coordinator.setRaGridColumns(4)
        assertEquals(4, coordinator.state.value.raGridColumns)
        coordinator.setRaGridColumns(99)
        assertEquals(6, coordinator.state.value.raGridColumns)
        coordinator.setRaGridColumns(0)
        assertEquals(1, coordinator.state.value.raGridColumns)

        assertNull(coordinator.state.value.downloadsActionFocusIndex)
        coordinator.setDownloadsActionFocusIndex(2)
        assertEquals(2, coordinator.state.value.downloadsActionFocusIndex)
        coordinator.setDownloadsActionFocusIndex(null)
        assertNull(coordinator.state.value.downloadsActionFocusIndex)
    }
}
