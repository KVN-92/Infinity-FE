package com.infinityfe.app.emulator

import com.infinityfe.app.data.db.CustomEmulatorEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmulatorPickerModelTest {

    @Test
    fun formatReadableStoragePathFormatsPosixSafPrimarySdCardAndFallbacks() {
        assertEquals(
            "Not configured",
            formatReadableStoragePath(posixPath = null, treeUri = null)
        )
        assertEquals(
            "Default ES-DE Folder",
            formatReadableStoragePath(posixPath = null, treeUri = null, fallback = "Default ES-DE Folder")
        )

        // POSIX internal storage & external SD card
        assertEquals(
            "Internal Storage / ROMs / snes",
            formatReadableStoragePath(posixPath = "/storage/emulated/0/ROMs/snes", treeUri = null)
        )
        assertEquals(
            "Internal Storage",
            formatReadableStoragePath(posixPath = "/sdcard", treeUri = null)
        )
        assertEquals(
            "SD Card (9016-4EF8) / Games / GBA",
            formatReadableStoragePath(posixPath = "/storage/9016-4EF8/Games/GBA", treeUri = null)
        )

        // Encoded SAF primary & SD card tree URIs
        assertEquals(
            "Internal Storage / ROMs / Media",
            formatReadableStoragePath(
                posixPath = null,
                treeUri = "content://com.android.externalstorage.documents/tree/primary%3AROMs%2FMedia"
            )
        )
        assertEquals(
            "SD Card (ABCD-1234) / Emulation / roms",
            formatReadableStoragePath(
                posixPath = null,
                treeUri = "content://com.android.externalstorage.documents/tree/ABCD-1234%3AEmulation%2Froms"
            )
        )
    }

    @Test
    fun buildGroupedEmulatorOptionsGroupsInstalledFirstAndResolvesLiveAutoWinner() {
        val customProfile = CustomEmulatorEntity(
            id = "custom_42",
            name = "My Custom NDS",
            packageName = "com.custom.nds",
            activityName = "com.custom.nds.MainActivity",
            action = "android.intent.action.VIEW",
            uriMode = LaunchUriMode.CONTENT_URI_DATA.name,
            pathExtraKey = null,
            corePath = null,
            supportedPlatformIdsCsv = "nds",
            usesDualScreen = true
        )

        // Case 1: Only RetroArch + custom emulator installed -> Installed group contains both, standalone before retroarch
        val installedSet = setOf("com.retroarch.aarch64", "com.custom.nds")
        val grouped = buildGroupedEmulatorOptions(
            platformId = "nds",
            customEmulators = listOf(customProfile),
            installedPackages = installedSet,
            platformDefaultId = null
        )

        assertTrue(grouped.installedCount >= 2)
        assertEquals("installed", grouped.groups.first().id)
        assertTrue(grouped.groups.first().items.all { it.isInstalled })
        assertTrue(grouped.groups.any { it.id == "standalone" })
        assertNotNull(grouped.resolvedAutoItem)
        assertTrue(grouped.resolvedAutoItem!!.isInstalled)

        // Case 2: Explicit installed platformDefaultId becomes the live Auto / Platform Default winner
        val withExplicitDefault = buildGroupedEmulatorOptions(
            platformId = "nds",
            customEmulators = listOf(customProfile),
            installedPackages = installedSet,
            platformDefaultId = "custom_42",
            autoTitle = "Platform Default"
        )
        assertEquals("Platform Default", withExplicitDefault.autoTitle)
        assertEquals("custom_42", withExplicitDefault.resolvedAutoItem?.profile?.id)
        assertTrue(withExplicitDefault.resolvedAutoItem?.isInstalled == true)

        // Case 3: Uninstalled custom profile moves to "Other Custom Profiles"
        val noneInstalled = buildGroupedEmulatorOptions(
            platformId = "nds",
            customEmulators = listOf(customProfile),
            installedPackages = emptySet(),
            platformDefaultId = null
        )
        assertEquals(0, noneInstalled.installedCount)
        assertFalse(noneInstalled.groups.any { it.id == "installed" })
        assertTrue(noneInstalled.groups.any { it.id == "custom" && it.items.any { item -> item.profile.id == "custom_42" } })
    }

    @Test
    fun builtInRetroArchCorePresetsReturnsSortedNonEmptySoPresets() {
        val presets = builtInRetroArchCorePresets()
        assertTrue(presets.isNotEmpty())
        assertTrue(presets.all { it.coreFileName.endsWith(".so") && it.corePath.contains(".so") })
        val names = presets.map { it.displayName.lowercase() }
        assertEquals(names.sorted(), names)
    }
}
