package com.infinityfe.app

import com.infinityfe.app.audio.UI_SOUND_DEDUP_WINDOW_MS
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.audio.shouldDeduplicateUiSound
import com.infinityfe.app.audio.shouldSilenceMenuMusic
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.PrimaryArtworkScraper
import com.infinityfe.app.display.DualScreenCoordinator
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.display.SuspendedEmulatorSession
import com.infinityfe.app.display.SuspendedLaunchDecision
import com.infinityfe.app.display.resolveSuspendedLaunchDecision
import com.infinityfe.app.emulator.EmulatorCatalog
import com.infinityfe.app.emulator.EmulatorLauncher
import com.infinityfe.app.romm.RommClient
import com.infinityfe.app.romm.shouldAttachRommAuthHeader
import com.infinityfe.app.scraper.LibretroThumbnailScraper
import com.infinityfe.app.scraper.detectImageExtension
import com.infinityfe.app.scraper.isValidImageBytes
import com.infinityfe.app.ui.input.HAPTIC_DEDUP_WINDOW_MS
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.input.shouldDeduplicateHaptic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsAndPolishRegressionTest {

    @Test
    fun settingsTaxonomyHasSevenStreamlinedTabsAndBackupsSubpage() {
        assertEquals(7, SettingsCategory.entries.size)
        assertTrue(SettingsCategory.SOUND_AND_CONTROLS in SettingsCategory.entries)
        assertTrue(SettingsCategory.FAMILY in SettingsCategory.entries)
        assertEquals(SettingsCategory.SYSTEM, SettingsCategory.parentOf(SettingsSubcategory.SYSTEM_BACKUPS))
        assertTrue(SettingsSubcategory.SYSTEM_BACKUPS in SettingsSubcategory.search("save vault"))
        assertTrue(SettingsSubcategory.LIBRARY_TAB in SettingsSubcategory.search("es-de"))
    }

    @Test
    fun dualScreenBrightnessStaysIndependentAndReachesZeroPercent() {
        val coordinator = DualScreenCoordinator()
        coordinator.setQuickTopBrightnessOverride(0.85f)
        coordinator.setQuickBottomBrightnessOverride(0.0f)

        assertEquals(0.85f, coordinator.state.value.quickTopBrightnessOverride ?: -1f, 0.0001f)
        assertEquals(0.0f, coordinator.state.value.quickBottomBrightnessOverride ?: -1f, 0.0001f)
        assertNull(coordinator.state.value.quickBrightnessOverride)

        // Bottom 0% renders a very dim yet faintly readable veil (0.88 alpha)
        assertEquals(0.88f, computeBottomScreenDimVeilAlpha(0.0f), 0.001f)
        assertEquals(0.0f, computeBottomScreenDimVeilAlpha(1.0f), 0.001f)
    }

    @Test
    fun menuMusicSilencesImmediatelyDuringGamesOrWhenOtherAppPlaysAudio() {
        // Normal browsing on Top screen -> music allowed
        assertFalse(
            shouldSilenceMenuMusic(
                primaryActivityForeground = true,
                hasActiveSession = false,
                launchSilenceArmed = false,
                audioFocusLost = false,
                amoledBlackoutActive = false
            )
        )
        // Top screen paused (game running) even while Bottom Companion is still open -> SILENCED
        assertTrue(
            shouldSilenceMenuMusic(
                primaryActivityForeground = false,
                hasActiveSession = false,
                launchSilenceArmed = false,
                audioFocusLost = false,
                amoledBlackoutActive = false
            )
        )
        // Active session tracked -> SILENCED
        assertTrue(
            shouldSilenceMenuMusic(
                primaryActivityForeground = true,
                hasActiveSession = true,
                launchSilenceArmed = false,
                audioFocusLost = false,
                amoledBlackoutActive = false
            )
        )
        // Another app playing audio (audio focus lost) -> SILENCED
        assertTrue(
            shouldSilenceMenuMusic(
                primaryActivityForeground = true,
                hasActiveSession = false,
                launchSilenceArmed = false,
                audioFocusLost = true,
                amoledBlackoutActive = false
            )
        )
    }

    @Test
    fun gameSwitchingNeverOpensAndroidSettingsAndClearsEmulatorTaskOnReplace() {
        val suspended = SuspendedEmulatorSession(
            gameId = 10L,
            gameTitle = "Super Metroid",
            platformId = "snes",
            platformName = "SNES",
            profileId = "retroarch_snes",
            emulatorName = "RetroArch",
            packageName = "com.retroarch.aarch64",
            isRetroArch = true
        )
        // Same emulator, different game -> still prompts when confirmGameSwitch is true
        val decision = resolveSuspendedLaunchDecision(
            suspended = suspended,
            hasSuspendedPackageExited = false,
            targetGameId = 20L,
            targetProfileId = "retroarch_snes",
            confirmGameSwitchEnabled = true
        )
        assertEquals(SuspendedLaunchDecision.PROMPT_BEFORE_SWITCH, decision)

        // Default primary artwork scraper is Libretro Thumbnails
        assertEquals(PrimaryArtworkScraper.LIBRETRO, AppSettings().primaryArtworkScraper)

        // Switching games sets clearTask = true so the open emulator session clears and loads fresh
        val launcher = EmulatorLauncher()
        val profile = EmulatorCatalog.profilesForPlatform("snes", emptyList()).first()
        val romPath = "/storage/emulated/0/ROMs/snes/Chrono Trigger.sfc"
        val normalSpec = launcher.buildLaunchSpec(
            romPath = romPath,
            romUri = null,
            profile = profile,
            replaceExistingSession = false
        )
        val replaceSpec = launcher.buildLaunchSpec(
            romPath = romPath,
            romUri = null,
            profile = profile,
            replaceExistingSession = true
        )
        assertFalse(normalSpec.clearTask)
        assertTrue(replaceSpec.clearTask)
    }

    @Test
    fun audioAndHapticDeduplicationPreventsDoubleCues() {
        // Rapid duplicate sound (even with preview override) within dedup window is dropped
        assertTrue(
            shouldDeduplicateUiSound(
                nowMs = 1030L,
                lastTriggerAtMs = 1000L,
                kind = UiSoundKind.MOVE_RIGHT,
                lastTriggerKind = UiSoundKind.MOVE_RIGHT,
                hasPreviewOverride = true
            )
        )
        // Distinct sound after dedup window passes cleanly
        assertFalse(
            shouldDeduplicateUiSound(
                nowMs = 1000L + UI_SOUND_DEDUP_WINDOW_MS + 5L,
                lastTriggerAtMs = 1000L,
                kind = UiSoundKind.MOVE_RIGHT,
                lastTriggerKind = UiSoundKind.MOVE_RIGHT,
                hasPreviewOverride = true
            )
        )
        // Haptic deduplication within 70ms blocks double buzz
        assertTrue(shouldDeduplicateHaptic(nowMs = 520L, lastHapticAtMs = 500L))
        assertFalse(shouldDeduplicateHaptic(nowMs = 500L + HAPTIC_DEDUP_WINDOW_MS + 1L, lastHapticAtMs = 500L))
    }

    @Test
    fun boxArtDownloadingValidatesImageBytesScopesAuthAndFuzzyMatchesLibretroAccents() {
        val romm = RommClient()
        assertEquals(
            "https://images.igdb.com/igdb/image/upload/t_cover_big/co1234.jpg",
            romm.resolveAssetUrl("http://192.168.1.50:8080", "//images.igdb.com/igdb/image/upload/t_cover_big/co1234.jpg")
        )
        assertTrue(shouldAttachRommAuthHeader("http://192.168.1.50:8080/assets/covers/1.png", "http://192.168.1.50:8080"))
        assertFalse(shouldAttachRommAuthHeader("https://images.igdb.com/igdb/image/upload/co1234.jpg", "http://192.168.1.50:8080"))

        val htmlBytes = "<html><body>404 Not Found</body></html>".toByteArray()
        assertFalse(isValidImageBytes(htmlBytes))

        val pngBytes = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D
        )
        assertTrue(isValidImageBytes(pngBytes))
        assertEquals("png", detectImageExtension(pngBytes, "application/octet-stream", "https://example.com/art"))

        val htmlListing = """
            <a href="Pok%C3%A9mon%20-%20FireRed%20Version%20(USA).png">Pokémon - FireRed Version (USA).png</a>
            <a href="Super%20Mario%20Advance%20(Europe).png">Super Mario Advance (Europe).png</a>
        """.trimIndent()
        val entries = LibretroThumbnailScraper.parseDirectoryPngEntries(htmlListing)
        assertEquals(2, entries.size)
        assertEquals(
            "Pokémon - FireRed Version (USA)",
            LibretroThumbnailScraper.findBestIndexEntry(
                entries = entries,
                rawStem = "Pokemon - FireRed Version (USA) (Rev 1)",
                cleanTitle = "Pokemon: FireRed Version"
            )
        )
    }

    @Test
    fun settingsAdjustLockClearsAcrossCategorySubpageFocusAndBackTransitions() {
        val coord = DualScreenCoordinator()
        coord.selectSettingsCategory(SettingsCategory.SOUND_AND_CONTROLS)
        coord.setSettingsDetailItemCount(5)
        coord.setAdjustingSettingsControl(true)
        assertTrue(coord.state.value.isAdjustingSettingsControl)

        coord.moveSettingsDetailFocus(1)
        assertFalse(coord.state.value.isAdjustingSettingsControl)

        coord.setAdjustingSettingsControl(true)
        coord.selectSettingsCategory(SettingsCategory.DISPLAY)
        assertFalse(coord.state.value.isAdjustingSettingsControl)

        coord.setAdjustingSettingsControl(true)
        coord.openSettingsSearch()
        assertFalse(coord.state.value.isAdjustingSettingsControl)
        coord.closeSettingsSearch()

        coord.setAdjustingSettingsControl(true)
        coord.cycleSettingsCategoryWhileInDetail(1)
        assertFalse(coord.state.value.isAdjustingSettingsControl)

        coord.setAdjustingSettingsControl(true)
        coord.exitSettingsDetailFocus()
        assertFalse(coord.state.value.isAdjustingSettingsControl)
    }

    @Test
    fun swapConfirmBackGlyphsAndHorizontalNeighborDefaultsAreConsistent() {
        val normal = buttonGlyphsFor(ButtonGlyphGeneration.GENERIC_NEUTRAL, swapConfirmBack = false)
        val swapped = buttonGlyphsFor(ButtonGlyphGeneration.GENERIC_NEUTRAL, swapConfirmBack = true)
        assertEquals(normal.back, swapped.confirm)
        assertEquals(normal.confirm, swapped.back)

        val defaultMeta = FocusedSettingsItemMeta(key = "sample", title = "Sample")
        assertFalse(defaultMeta.hasHorizontalLeftNeighbor)
        assertFalse(defaultMeta.hasHorizontalRightNeighbor)
    }
}
