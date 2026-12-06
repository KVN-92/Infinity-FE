package com.infinityfe.app.emulator

import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.display.LaunchFallbackState
import com.infinityfe.app.ui.components.DismissFallbackAction
import com.infinityfe.app.ui.components.LaunchWithProfileAction
import com.infinityfe.app.ui.components.OpenGameDetailsAction
import com.infinityfe.app.ui.components.OpenStorageSettingsAction
import com.infinityfe.app.ui.components.OpenStoreForPackageAction
import com.infinityfe.app.ui.components.buildFallbackActionItems
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.file.Files

class RomVerifierAndFallbackTest {

    @Test
    fun computeChecksumsMatchesStandardCheckVectors() {
        val payload = "123456789".toByteArray(Charsets.US_ASCII)
        val checksums = RomVerifier.computeChecksums(ByteArrayInputStream(payload))

        assertEquals("CBF43926", checksums.crc32)
        assertEquals("25f9e794323b453885f5181f1b624d0b", checksums.md5)
        assertEquals("f7c3bc1d808e04732adf679965ccc34ca7ae3441", checksums.sha1)
        assertEquals(9L, checksums.byteCount)
    }

    @Test
    fun checkFileAccessAndVerifyHandleValidMissingEmptyAndDirectory() {
        val tempDir = Files.createTempDirectory("rom-verifier-test").toFile()
        try {
            val missing = File(tempDir, "does_not_exist.sfc")
            val missingReport = RomVerifier.checkFileAccess(missing)
            assertEquals(RomAccessStatus.MISSING, missingReport.status)
            assertFalse(missingReport.isAccessible)

            val dirReport = RomVerifier.checkFileAccess(tempDir)
            assertEquals(RomAccessStatus.UNREADABLE, dirReport.status)
            assertFalse(dirReport.isAccessible)

            val emptyFile = File(tempDir, "empty.sfc").apply { writeBytes(ByteArray(0)) }
            val emptyReport = RomVerifier.verifyFileWithChecksums(emptyFile)
            assertEquals(RomAccessStatus.EMPTY, emptyReport.status)
            assertFalse(emptyReport.isAccessible)

            val validFile = File(tempDir, "chrono.sfc").apply { writeText("123456789", Charsets.US_ASCII) }
            val quick = RomVerifier.checkFileAccess(validFile)
            assertEquals(RomAccessStatus.ACCESSIBLE, quick.status)
            assertTrue(quick.isAccessible)
            assertEquals(9L, quick.sizeBytes)

            val full = RomVerifier.verifyFileWithChecksums(validFile)
            assertEquals(RomAccessStatus.ACCESSIBLE, full.status)
            assertNotNull(full.checksums)
            assertEquals("CBF43926", full.checksums?.crc32)
            assertEquals("25f9e794323b453885f5181f1b624d0b", full.checksums?.md5)
            assertEquals("f7c3bc1d808e04732adf679965ccc34ca7ae3441", full.checksums?.sha1)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun buildFallbackCandidatesSortsInstalledFirstThenPlatformDefaultAndExcludes() {
        val launcher = EmulatorLauncher()
        val platform = PlatformEntity(
            id = "snes",
            displayName = "Super Nintendo",
            shortName = "SNES",
            manufacturer = "Nintendo",
            releaseYear = 1990,
            folderNamesCsv = "snes",
            extensionsCsv = "sfc,smc",
            defaultEmulatorId = "ra64_bsnes"
        )
        val customInstalled = CustomEmulatorEntity(
            id = "custom_snes_installed",
            name = "Custom SNES Alt",
            packageName = "org.test.customsnes",
            supportedPlatformIdsCsv = "snes"
        )
        val customUninstalled = CustomEmulatorEntity(
            id = "custom_snes_missing",
            name = "Missing SNES Emu",
            packageName = "org.test.missingsnes",
            supportedPlatformIdsCsv = "snes"
        )

        val candidates = launcher.buildFallbackCandidates(
            platform = platform,
            customEmulators = listOf(customUninstalled, customInstalled),
            installedPackages = setOf("org.test.customsnes"),
            excludeProfileId = "ra64_snes9x"
        )

        assertFalse(candidates.any { it.profile.id == "ra64_snes9x" })
        assertTrue(candidates.isNotEmpty())
        assertEquals("custom_snes_installed", candidates.first().profile.id)
        assertTrue(candidates.first().isInstalled)

        val firstUninstalled = candidates.firstOrNull { !it.isInstalled }
        assertNotNull(firstUninstalled)
        assertEquals("ra64_bsnes", firstUninstalled?.profile?.id)
    }

    @Test
    fun buildFallbackActionItemsOrdersRecoveryActionsByFailureKind() {
        val missingRomFallback = LaunchFallbackState(
            gameId = 1L,
            gameTitle = "Super Metroid",
            platformId = "snes",
            platformName = "Super Nintendo",
            failureKind = LaunchFailureKind.MISSING_ROM,
            failureReason = "ROM file missing"
        )
        val missingActions = buildFallbackActionItems(missingRomFallback)
        assertEquals(3, missingActions.size)
        assertTrue(missingActions[0] is OpenStorageSettingsAction)
        assertTrue(missingActions[1] is OpenGameDetailsAction)
        assertTrue(missingActions[2] is DismissFallbackAction)

        val installedAlt = ResolvedEmulator(
            profile = EmulatorProfile(
                id = "alt_emu",
                name = "Alt Emulator",
                packageName = "org.alt.emu",
                activityName = "",
                action = "android.intent.action.VIEW",
                uriMode = LaunchUriMode.CONTENT_URI_DATA,
                supportedPlatformIds = setOf("snes")
            ),
            installedPackageName = "org.alt.emu",
            isInstalled = true
        )
        val missingEmuFallback = LaunchFallbackState(
            gameId = 2L,
            gameTitle = "Chrono Trigger",
            platformId = "snes",
            platformName = "Super Nintendo",
            failureKind = LaunchFailureKind.EMULATOR_NOT_INSTALLED,
            failureReason = "Primary emulator missing",
            missingPackage = "org.missing.emu",
            missingEmulatorName = "Primary Emu",
            fallbackCandidates = listOf(installedAlt)
        )
        val emuActions = buildFallbackActionItems(missingEmuFallback)
        assertEquals(4, emuActions.size)
        assertTrue(emuActions[0] is LaunchWithProfileAction)
        assertTrue(emuActions[1] is OpenStoreForPackageAction)
        assertEquals("org.missing.emu", (emuActions[1] as OpenStoreForPackageAction).packageName)
        assertTrue(emuActions[2] is OpenGameDetailsAction)
        assertTrue(emuActions[3] is DismissFallbackAction)

        val uninstalledCandidate = installedAlt.copy(
            profile = installedAlt.profile.copy(id = "uninstalled_alt", packageName = "org.store.alt"),
            installedPackageName = null,
            isInstalled = false
        )
        val rejectedFallback = LaunchFallbackState(
            gameId = 3L,
            gameTitle = "EarthBound",
            platformId = "snes",
            platformName = "Super Nintendo",
            failureKind = LaunchFailureKind.INTENT_REJECTED,
            failureReason = "Intent rejected",
            fallbackCandidates = listOf(uninstalledCandidate)
        )
        val rejectedActions = buildFallbackActionItems(rejectedFallback)
        assertTrue(rejectedActions[0] is OpenStoreForPackageAction)
        assertEquals("org.store.alt", (rejectedActions[0] as OpenStoreForPackageAction).packageName)
        assertTrue(rejectedActions[rejectedActions.size - 2] is OpenGameDetailsAction)
        assertTrue(rejectedActions.last() is DismissFallbackAction)
    }
}
