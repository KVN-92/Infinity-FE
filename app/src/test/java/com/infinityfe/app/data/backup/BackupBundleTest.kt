package com.infinityfe.app.data.backup

import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.PrimaryArtworkScraper
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.data.prefs.UiSoundProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
            screenMode = ScreenMode.AUTO_DUAL,
            preferredSecondaryDisplayId = 2,
            companionEnabled = true,
            autoYieldDualScreenEmulators = false,
            buttonGlyphStyle = ButtonGlyphStyle.NINTENDO,
            buttonGlyphGeneration = ButtonGlyphGeneration.NINTENDO_SWITCH,
            uiSoundProfile = UiSoundProfile.STEAM_MATTE,
            dynamicAccentEnabled = false,
            fixedAccentHex = "#38BDF8",
            autoImportLocalMedia = true,
            autoScrapeAfterScan = true,
            hideRegionClones = true,
            preferredRegionOrder = "USA,EUROPE,JAPAN,WORLD",
            pauseDownloadsDuringGameplay = true,
            globalSearchIncludeRomm = false,
            steamGridDbApiKey = "SECRET_SGDB_KEY_DO_NOT_EXPORT",
            primaryArtworkScraper = PrimaryArtworkScraper.LIBRETRO,
            homeLauncherEnabled = true,
            showHiddenGames = true,
            companionTelemetryBarEnabled = false,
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
                    platformId = "snes",
                    fileName = "Chrono Trigger.sfc",
                    fileSizeBytes = 4_194_304L,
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
                    gameUniqueKeys = listOf("snes:/sdcard/ROMs/snes/Chrono Trigger.sfc"),
                    portableGameRefs = listOf(
                        PortableCollectionGameRef(
                            uniqueKey = "snes:/sdcard/ROMs/snes/Chrono Trigger.sfc",
                            platformId = "snes",
                            fileName = "Chrono Trigger.sfc"
                        )
                    )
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
                    accentHex = "#38BDF8",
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
        assertEquals(UiSoundProfile.STEAM_MATTE.name, decoded.settings.uiSoundProfile)
        assertTrue(decoded.settings.hideRegionClones)
        assertEquals("USA,EUROPE,JAPAN,WORLD", decoded.settings.preferredRegionOrder)
        assertTrue(decoded.settings.pauseDownloadsDuringGameplay)
        assertFalse(decoded.settings.globalSearchIncludeRomm)
        assertEquals(settingsWithSecrets.buttonGlyphStyle.name, decoded.settings.buttonGlyphStyle)
        assertEquals(ButtonGlyphGeneration.NINTENDO_SWITCH.name, decoded.settings.buttonGlyphGeneration)
        assertEquals(PrimaryArtworkScraper.LIBRETRO.name, decoded.settings.primaryArtworkScraper)
        assertEquals("http://192.168.1.50:3000", decoded.settings.rommServerUrl)
        assertEquals("kvn92_ra", decoded.settings.raUsername)
        assertEquals(settingsWithSecrets.bottomDockPackages, decoded.settings.bottomDockPackages)
        assertFalse(decoded.settings.bottomDockEnabled)
        assertTrue(decoded.settings.autoHideBottomDock)
        assertEquals(6, decoded.settings.bottomDockSlotCount)
        assertEquals(1, decoded.platformOverrides.size)
        assertEquals("custom_eden", decoded.customEmulators.single().id)
        assertEquals("True ending run", decoded.gameUserStates.single().notes)
        assertEquals("Chrono Trigger.sfc", decoded.gameUserStates.single().fileName)
        assertEquals("RPGs", decoded.collections.single().name)
        assertEquals("com.moonlight.app", decoded.appFolders.single().packageNames.single())
        assertEquals(42, decoded.plannedAchievements.single().achievementId)
    }

    @Test
    fun `decodeBackupBundle handles legacy JSON with retired settings keys cleanly`() {
        val legacyJson = """
            {
              "schemaVersion": 1,
              "roomSchemaVersion": 6,
              "exportedAtEpochMs": 1765000000000,
              "settings": {
                "buttonGlyphStyle": "PLAYSTATION",
                "isScreenSwapped": true,
                "dualScreenPreset": "LIBRARY_TOP_DETAILS_BOTTOM",
                "deckCompactListMode": true,
                "companionTelemetryShowTemp": false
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
        assertEquals(
            ButtonGlyphGeneration.PLAYSTATION_PS5,
            ButtonGlyphGeneration.resolveFor(ButtonGlyphStyle.PLAYSTATION, null)
        )
    }

    @Test
    fun `PortableGameLookupIndex resolves moved games across Internal and MicroSD storage paths`() {
        val movedToSdGame = GameEntity(
            id = 77L,
            platformId = "snes",
            uniqueKey = "snes:/storage/9F3B-2210/ROMs/snes/Chrono Trigger.sfc",
            title = "Chrono Trigger",
            sortTitle = "Chrono Trigger",
            romPath = "/storage/9F3B-2210/ROMs/snes/Chrono Trigger.sfc",
            fileName = "Chrono Trigger.sfc",
            fileSizeBytes = 4_194_304L
        )
        val index = PortableGameLookupIndex(listOf(movedToSdGame))

        // 1. Explicit portable (platformId, fileName) match even when uniqueKey still points to old Internal path
        val matchedExplicit = index.resolve(
            uniqueKey = "snes:/storage/emulated/0/ROMs/snes/Chrono Trigger.sfc",
            platformId = "snes",
            fileName = "Chrono Trigger.sfc",
            fileSizeBytes = 4_194_304L
        )
        assertNotNull(matchedExplicit)
        assertEquals(77L, matchedExplicit?.id)

        // 2. Legacy v1 uniqueKey without explicit platformId/fileName fields also resolves cleanly via URL-decoded tail
        val matchedLegacy = index.resolve(
            uniqueKey = "snes:content://com.android.externalstorage.documents/tree/primary%3AROMs/Chrono%20Trigger.sfc"
        )
        assertNotNull(matchedLegacy)
        assertEquals(77L, matchedLegacy?.id)
    }

    @Test
    fun `decodeBackupBundle rejects unsupported schema versions and invalid JSON`() {
        val futureJson = """{"schemaVersion": 999, "roomSchemaVersion": 9}"""
        assertTrue(decodeBackupBundle(futureJson).isFailure)
        assertTrue(decodeBackupBundle("not-json").isFailure)
        assertTrue(decodeBackupBundle("").isFailure)
    }
}
