package com.infinityfe.app.data.backup

import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.DualScreenPreset
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.data.prefs.ScreenMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupBundleTest {

    @Test
    fun `encodeBackupBundle excludes all credentials, tokens, and API keys while preserving non-secret data`() {
        val settingsWithSecrets = AppSettings(
            romRootPath = "/storage/emulated/0/ROMs",
            secondaryRomRootPath = "/storage/1A2B-3C4D/ROMs_SD",
            rommDownloadTargetSlot = 2,
            mediaRootPath = "/storage/emulated/0/ES-DE/downloaded_media",
            useSortedConsolesFolder = false,
            screenMode = ScreenMode.AUTO_DUAL,
            dualScreenPreset = DualScreenPreset.LIBRARY_TOP_DETAILS_BOTTOM,
            isScreenSwapped = true,
            preferredSecondaryDisplayId = 2,
            companionEnabled = true,
            autoYieldDualScreenEmulators = false,
            buttonGlyphStyle = ButtonGlyphStyle.NINTENDO,
            buttonGlyphGeneration = ButtonGlyphGeneration.NINTENDO_GAMECUBE,
            dynamicAccentEnabled = false,
            fixedAccentHex = "#22C55E",
            autoImportLocalMedia = true,
            steamGridDbApiKey = "SECRET_SGDB_KEY_DO_NOT_EXPORT",
            screenScraperUser = "my_ss_user",
            screenScraperPassword = "SECRET_SS_PASS_DO_NOT_EXPORT",
            homeLauncherEnabled = true,
            deckCompactListMode = true,
            showHiddenGames = true,
            companionDimOled = true,
            companionTelemetryBarEnabled = false,
            companionTelemetryShowTemp = true,
            companionTelemetryShowFan = false,
            companionTelemetryShowCpu = true,
            companionTelemetryShowGpu = false,
            companionTelemetryShowPower = true,
            companionTelemetryShowRam = false,
            rommServerUrl = "http://192.168.1.50:3000",
            rommAuthMode = RommAuthMode.API_TOKEN,
            rommUsername = "kvn92",
            rommPassword = "SECRET_ROMM_PASS_DO_NOT_EXPORT",
            rommApiToken = "SECRET_ROMM_TOKEN_DO_NOT_EXPORT",
            rommAccessToken = "SECRET_ACCESS_TOKEN_DO_NOT_EXPORT",
            rommRefreshToken = "SECRET_REFRESH_TOKEN_DO_NOT_EXPORT",
            rommAutoScrapeAfterDownload = false,
            raUsername = "kvn92_ra",
            raWebApiKey = "SECRET_RA_KEY_DO_NOT_EXPORT",
            bottomDockPackages = listOf("com.discord", "", "com.android.chrome", "", "com.spotify.music"),
            bottomDockEnabled = false,
            autoHideBottomDock = true,
            bottomDockSlotCount = 6
        )

        val bundle = InfinityBackupBundle(
            exportedAtEpochMs = 1765000000000L,
            appVersionName = "0.1.0",
            includesSecrets = true, // Force check: encoder must coerce to false
            settings = settingsWithSecrets.toBackupSnapshot(),
            platformOverrides = listOf(
                BackupPlatformOverride(
                    id = "snes",
                    customFolderPath = "/sdcard/SNES_ROMS",
                    defaultEmulatorId = "retroarch_snes9x"
                )
            ),
            customEmulators = listOf(
                BackupCustomEmulator(
                    id = "custom_eden",
                    name = "Eden Fork",
                    packageName = "dev.eden.emulator",
                    supportedPlatformIdsCsv = "switch"
                )
            ),
            gameUserStates = listOf(
                BackupGameUserState(
                    uniqueKey = "snes:/sdcard/ROMs/snes/Chrono Trigger.sfc",
                    isFavorite = true,
                    playtimeSeconds = 3600L,
                    launchCount = 4,
                    notes = "True ending run"
                )
            ),
            collections = listOf(
                BackupCollection(
                    name = "RPGs",
                    description = "All-time classics",
                    createdAt = 1764000000000L,
                    gameUniqueKeys = listOf("snes:/sdcard/ROMs/snes/Chrono Trigger.sfc")
                )
            ),
            appPreferences = listOf(
                BackupAppPreference(
                    packageName = "com.example.androidgame",
                    isPinnedGame = true,
                    preferredDisplayMode = "TOP"
                )
            ),
            appFolders = listOf(
                BackupAppFolder(
                    name = "Streaming",
                    accentHex = "#EC4899",
                    sortOrder = 1,
                    createdAt = 1764000000000L,
                    packageNames = listOf("com.moonlight.app")
                )
            ),
            plannedAchievements = listOf(
                BackupPlannedAchievement(
                    achievementId = 42,
                    gameId = 1001,
                    gameTitle = "Chrono Trigger",
                    consoleName = "SNES",
                    title = "Lavos Defeated",
                    description = "Defeat Lavos",
                    points = 50,
                    trueRatio = 120,
                    badgeName = "badge_42",
                    priority = 3,
                    note = "Use Luminare"
                )
            )
        )

        val json = encodeBackupBundle(bundle)

        assertFalse(json.contains("SECRET_SGDB_KEY_DO_NOT_EXPORT"))
        assertFalse(json.contains("SECRET_SS_PASS_DO_NOT_EXPORT"))
        assertFalse(json.contains("SECRET_ROMM_PASS_DO_NOT_EXPORT"))
        assertFalse(json.contains("SECRET_ROMM_TOKEN_DO_NOT_EXPORT"))
        assertFalse(json.contains("SECRET_ACCESS_TOKEN_DO_NOT_EXPORT"))
        assertFalse(json.contains("SECRET_REFRESH_TOKEN_DO_NOT_EXPORT"))
        assertFalse(json.contains("SECRET_RA_KEY_DO_NOT_EXPORT"))
        assertFalse(json.contains("steamGridDbApiKey"))
        assertFalse(json.contains("rommPassword"))
        assertFalse(json.contains("raWebApiKey"))

        val decoded = decodeBackupBundle(json).getOrThrow()
        assertFalse(decoded.includesSecrets)
        assertEquals(settingsWithSecrets.romRootPath, decoded.settings.romRootPath)
        assertEquals("/storage/1A2B-3C4D/ROMs_SD", decoded.settings.secondaryRomRootPath)
        assertEquals(2, decoded.settings.rommDownloadTargetSlot)
        assertFalse(decoded.settings.companionTelemetryBarEnabled)
        assertTrue(decoded.settings.companionTelemetryShowTemp)
        assertFalse(decoded.settings.companionTelemetryShowFan)
        assertTrue(decoded.settings.companionTelemetryShowCpu)
        assertFalse(decoded.settings.companionTelemetryShowGpu)
        assertTrue(decoded.settings.companionTelemetryShowPower)
        assertFalse(decoded.settings.companionTelemetryShowRam)
        assertEquals(settingsWithSecrets.buttonGlyphStyle.name, decoded.settings.buttonGlyphStyle)
        assertEquals(ButtonGlyphGeneration.NINTENDO_GAMECUBE.name, decoded.settings.buttonGlyphGeneration)
        assertEquals("my_ss_user", decoded.settings.screenScraperUser)
        assertEquals("http://192.168.1.50:3000", decoded.settings.rommServerUrl)
        assertEquals("kvn92_ra", decoded.settings.raUsername)
        assertEquals(settingsWithSecrets.bottomDockPackages, decoded.settings.bottomDockPackages)
        assertFalse(decoded.settings.bottomDockEnabled)
        assertTrue(decoded.settings.autoHideBottomDock)
        assertEquals(6, decoded.settings.bottomDockSlotCount)
        assertEquals(1, decoded.platformOverrides.size)
        assertEquals("custom_eden", decoded.customEmulators.single().id)
        assertEquals("True ending run", decoded.gameUserStates.single().notes)
        assertEquals("RPGs", decoded.collections.single().name)
        assertEquals("com.moonlight.app", decoded.appFolders.single().packageNames.single())
        assertEquals(42, decoded.plannedAchievements.single().achievementId)
    }

    @Test
    fun `decodeBackupBundle handles legacy JSON without buttonGlyphGeneration cleanly`() {
        val legacyJson = """
            {
              "schemaVersion": 1,
              "roomSchemaVersion": 6,
              "exportedAtEpochMs": 1765000000000,
              "settings": {
                "buttonGlyphStyle": "PLAYSTATION"
              }
            }
        """.trimIndent()
        val decoded = decodeBackupBundle(legacyJson).getOrThrow()
        assertEquals("PLAYSTATION", decoded.settings.buttonGlyphStyle)
        assertEquals("", decoded.settings.buttonGlyphGeneration)
        assertTrue(decoded.settings.bottomDockEnabled)
        assertEquals(null, decoded.settings.secondaryRomRootPath)
        assertEquals(1, decoded.settings.rommDownloadTargetSlot)
        assertTrue(decoded.settings.companionTelemetryBarEnabled)
        assertTrue(decoded.settings.companionTelemetryShowTemp)
        assertTrue(decoded.settings.companionTelemetryShowFan)
        assertTrue(decoded.settings.companionTelemetryShowCpu)
        assertTrue(decoded.settings.companionTelemetryShowGpu)
        assertTrue(decoded.settings.companionTelemetryShowPower)
        assertTrue(decoded.settings.companionTelemetryShowRam)
        assertEquals(
            ButtonGlyphGeneration.PLAYSTATION_PS5,
            ButtonGlyphGeneration.resolveFor(ButtonGlyphStyle.PLAYSTATION, null)
        )
    }

    @Test
    fun `decodeBackupBundle rejects unsupported schema versions and invalid JSON`() {
        val futureJson = """{"schemaVersion": 999, "roomSchemaVersion": 9}"""
        assertTrue(decodeBackupBundle(futureJson).isFailure)
        assertTrue(decodeBackupBundle("not-json").isFailure)
        assertTrue(decodeBackupBundle("").isFailure)
    }
}
