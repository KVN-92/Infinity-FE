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

        // Case 1: RetroArch with detected core on disk + custom emulator installed -> Installed group contains both
        val installedSet = setOf("com.retroarch.aarch64", "com.custom.nds")
        val scanResultWithCore = SystemEmulatorScanResult(
            detectedCores = listOf(
                DetectedRetroArchCore(
                    coreFileName = "melondsds_libretro_android.so",
                    coreBaseName = "melondsds",
                    corePath = "/cores/melondsds_libretro_android.so",
                    displayName = "RetroArch (melonDS DS)",
                    matchedProfileId = "ra64_melondsds",
                    supportedPlatformIds = setOf("nds"),
                    sourceLabel = "RetroArch/cores"
                )
            )
        )
        val grouped = buildGroupedEmulatorOptions(
            platformId = "nds",
            customEmulators = listOf(customProfile),
            installedPackages = installedSet,
            platformDefaultId = null,
            scanResult = scanResultWithCore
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
            autoTitle = "Platform Default",
            scanResult = scanResultWithCore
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

        // Case 4: RetroArch APK is installed, but core .so is NOT on disk -> resolvedAutoItem is null
        val apkOnlyNoCores = buildGroupedEmulatorOptions(
            platformId = "nds",
            customEmulators = emptyList(),
            installedPackages = setOf("com.retroarch.aarch64"),
            platformDefaultId = null,
            scanResult = null
        )
        assertEquals(0, apkOnlyNoCores.installedCount)
        org.junit.Assert.assertNull(apkOnlyNoCores.resolvedAutoItem)
    }

    @Test
    fun builtInRetroArchCorePresetsReturnsSortedNonEmptySoPresets() {
        val presets = builtInRetroArchCorePresets()
        assertTrue(presets.isNotEmpty())
        assertTrue(presets.all { it.coreFileName.endsWith(".so") && it.corePath.contains(".so") })
        val names = presets.map { it.displayName.lowercase() }
        assertEquals(names.sorted(), names)
    }

    @Test
    fun autoDetectorParsesCoreNamesAndRetroArchConfigDirectory() {
        assertEquals(
            "snes9x",
            EmulatorAutoDetector.extractCoreBaseName("/data/user/0/com.retroarch.aarch64/cores/snes9x_libretro_android.so")
        )
        assertEquals(
            "mgba",
            EmulatorAutoDetector.extractCoreBaseName("mgba_libretro.so")
        )

        val cfg = """
            # RetroArch config
            libretro_directory = "/storage/emulated/0/RetroArch/cores"
            video_driver = "vulkan"
        """.trimIndent()
        assertEquals(
            "/storage/emulated/0/RetroArch/cores",
            EmulatorAutoDetector.parseLibretroDirectoryFromConfig(cfg)
        )
        assertEquals(
            null,
            EmulatorAutoDetector.parseLibretroDirectoryFromConfig("libretro_directory = \"default\"")
        )
    }

    @Test
    fun autoDetectorPrioritizesRetroArchCoresThenFallsBackToAzaharAndEdenDuo() {
        val snesCore = EmulatorAutoDetector.matchCoreFileToDetectedCore(
            coreFileName = "snes9x_libretro_android.so",
            fullPath = "/storage/emulated/0/RetroArch/cores/snes9x_libretro_android.so",
            sourceLabel = "RetroArch/cores"
        )
        assertEquals("ra64_snes9x", snesCore.matchedProfileId)

        // RetroArch + snes9x core detected, plus Azahar (3DS) and Eden Duo (Switch) installed as standalone apps
        val scan = EmulatorAutoDetector.computeAutoDetectPlan(
            platformIds = listOf("snes", "n3ds", "switch"),
            installedPackages = setOf(
                "com.retroarch.aarch64",
                "org.azahar_emu.azahar",
                "dev.eden.eden_duo"
            ),
            detectedCores = listOf(snesCore),
            customEmulators = emptyList()
        )

        assertEquals(1, scan.detectedCoreCount)
        assertEquals(2, scan.detectedStandaloneCount)

        val snesAssign = scan.assignmentFor("snes")
        assertNotNull(snesAssign)
        assertEquals("ra64_snes9x", snesAssign!!.emulatorId)
        assertEquals(DetectionSource.RETROARCH_CORE, snesAssign.source)

        val n3dsAssign = scan.assignmentFor("n3ds")
        assertNotNull(n3dsAssign)
        assertEquals("azahar", n3dsAssign!!.emulatorId)
        assertEquals(DetectionSource.STANDALONE_APP, n3dsAssign.source)

        val switchAssign = scan.assignmentFor("switch")
        assertNotNull(switchAssign)
        assertEquals("eden_duo", switchAssign!!.emulatorId)
        assertEquals(DetectionSource.STANDALONE_APP, switchAssign.source)

        // Verify buildGroupedEmulatorOptions mirrors detected core priority & Azahar/Eden Duo fallback
        val snesOptions = buildGroupedEmulatorOptions(
            platformId = "snes",
            customEmulators = emptyList(),
            installedPackages = setOf("com.retroarch.aarch64"),
            scanResult = scan
        )
        assertEquals("ra64_snes9x", snesOptions.resolvedAutoItem?.profile?.id)
        assertTrue(snesOptions.resolvedAutoItem?.isCoreDetectedOnDisk == true)
        assertEquals(DetectionSource.RETROARCH_CORE, snesOptions.resolvedAutoItem?.detectionSource)

        val switchOptions = buildGroupedEmulatorOptions(
            platformId = "switch",
            customEmulators = emptyList(),
            installedPackages = setOf("dev.eden.eden_duo"),
            scanResult = scan
        )
        assertEquals("eden_duo", switchOptions.resolvedAutoItem?.profile?.id)
        assertEquals(DetectionSource.STANDALONE_APP, switchOptions.resolvedAutoItem?.detectionSource)
    }

    @Test
    fun autoDetectorMatchesCustomSignedForksByAppLabelWhenNoCoresDetected() {
        val installedApps = listOf(
            com.infinityfe.app.data.repository.AndroidAppInfo(
                packageName = "custom.fork.azahar.nightly",
                label = "Azahar Nightly",
                isAutoDetectedGame = false,
                isGame = false,
                icon = null,
                isFavorite = false,
                isHidden = false,
                isPinnedGame = false,
                preferredDisplayMode = "AUTO",
                launchCount = 0,
                lastLaunchedAt = 0L
            ),
            com.infinityfe.app.data.repository.AndroidAppInfo(
                packageName = "custom.fork.edenduo.release",
                label = "Eden Duo",
                isAutoDetectedGame = false,
                isGame = false,
                icon = null,
                isFavorite = false,
                isHidden = false,
                isPinnedGame = false,
                preferredDisplayMode = "AUTO",
                launchCount = 0,
                lastLaunchedAt = 0L
            )
        )

        val scan = EmulatorAutoDetector.computeAutoDetectPlan(
            platformIds = listOf("n3ds", "switch"),
            installedPackages = installedApps.map { it.packageName }.toSet(),
            detectedCores = emptyList(),
            customEmulators = emptyList(),
            installedAndroidApps = installedApps
        )

        assertEquals(0, scan.detectedCoreCount)
        assertEquals("azahar", scan.assignmentFor("n3ds")?.emulatorId)
        assertEquals("custom.fork.azahar.nightly", scan.assignmentFor("n3ds")?.packageName)
        assertEquals("eden_duo", scan.assignmentFor("switch")?.emulatorId)
        assertEquals("custom.fork.edenduo.release", scan.assignmentFor("switch")?.packageName)
    }

    @Test
    fun searchFiltersMatchCoresBuiltInPresetsStandalonesAndInstalledApps() {
        val cores = listOf(
            DetectedRetroArchCore(
                corePath = "/storage/emulated/0/RetroArch/cores/snes9x_libretro_android.so",
                coreFileName = "snes9x_libretro_android.so",
                coreBaseName = "snes9x",
                displayName = "Snes9x (Current)",
                matchedProfileId = "ra64_snes9x",
                supportedPlatformIds = setOf("snes"),
                sourceLabel = "RetroArch/cores"
            ),
            DetectedRetroArchCore(
                corePath = "/storage/emulated/0/RetroArch/cores/mgba_libretro_android.so",
                coreFileName = "mgba_libretro_android.so",
                coreBaseName = "mgba",
                displayName = "mGBA",
                matchedProfileId = "ra64_mgba",
                supportedPlatformIds = setOf("gba", "gb", "gbc"),
                sourceLabel = "RetroArch/cores"
            )
        )
        assertEquals(2, filterDetectedCores(cores, "").size)
        assertEquals(listOf("snes9x"), filterDetectedCores(cores, "snes").map { it.coreBaseName })
        assertEquals(listOf("mgba"), filterDetectedCores(cores, "mgba_libretro").map { it.coreBaseName })

        val presets = builtInRetroArchCorePresets()
        assertTrue(filterCorePresets(presets, "melon").any { it.coreFileName.contains("melondsds") })
        assertTrue(filterCorePresets(presets, "swanstation").any { "psx" in it.platformIds })

        val apps = listOf(
            com.infinityfe.app.data.repository.AndroidAppInfo(
                packageName = "io.github.azahar_emu.azahar",
                label = "Azahar",
                isAutoDetectedGame = false,
                isGame = false,
                icon = null,
                isFavorite = false,
                isHidden = false,
                isPinnedGame = false,
                preferredDisplayMode = "AUTO",
                launchCount = 0,
                lastLaunchedAt = 0L
            ),
            com.infinityfe.app.data.repository.AndroidAppInfo(
                packageName = "dev.eden.eden_duo",
                label = "Eden Duo",
                isAutoDetectedGame = false,
                isGame = false,
                icon = null,
                isFavorite = false,
                isHidden = false,
                isPinnedGame = false,
                preferredDisplayMode = "AUTO",
                launchCount = 0,
                lastLaunchedAt = 0L
            )
        )
        assertEquals(listOf("Azahar"), filterAndroidApps(apps, "azahar").map { it.label })
        assertEquals(listOf("Eden Duo"), filterAndroidApps(apps, "dev.eden").map { it.label })

        val standalones = listOf(
            DetectedStandaloneEmulator(
                profileId = "azahar",
                displayName = "Azahar",
                packageName = "io.github.azahar_emu.azahar",
                supportedPlatformIds = setOf("n3ds"),
                usesDualScreen = true
            ),
            DetectedStandaloneEmulator(
                profileId = "eden_duo",
                displayName = "Eden Duo",
                packageName = "dev.eden.eden_duo",
                supportedPlatformIds = setOf("switch"),
                usesDualScreen = false
            )
        )
        assertEquals(listOf("azahar"), filterDetectedStandalones(standalones, "n3ds").map { it.profileId })
        assertEquals(listOf("eden_duo"), filterDetectedStandalones(standalones, "eden").map { it.profileId })
    }

    @Test
    fun buildCompatibleRetroArchCoreOptionsPrioritizesDetectedAndDeduplicatesByBaseName() {
        val snesCore = EmulatorAutoDetector.matchCoreFileToDetectedCore(
            coreFileName = "snes9x_libretro_android.so",
            fullPath = "/storage/emulated/0/RetroArch/cores/snes9x_libretro_android.so",
            sourceLabel = "RetroArch/cores"
        )
        val scan = EmulatorAutoDetector.computeAutoDetectPlan(
            platformIds = listOf("snes"),
            installedPackages = setOf("com.retroarch.aarch64"),
            detectedCores = listOf(snesCore),
            customEmulators = emptyList()
        )
        val options = buildGroupedEmulatorOptions(
            platformId = "snes",
            customEmulators = emptyList(),
            installedPackages = setOf("com.retroarch.aarch64"),
            scanResult = scan
        )

        val allCompatibleCores = buildCompatibleRetroArchCoreOptions(
            platformId = "snes",
            options = options,
            scanResult = scan,
            searchQuery = ""
        )
        assertTrue(allCompatibleCores.isNotEmpty())
        // Detected snes9x core sorts first and is not duplicated by catalog/extra presets
        assertEquals("snes9x", allCompatibleCores.first().coreBaseName)
        assertTrue(allCompatibleCores.first().isDetectedOnDisk)
        assertEquals(1, allCompatibleCores.count { it.coreBaseName == "snes9x" })
        // Extra presets like bsnes/mesen-s are included for SNES
        assertTrue(allCompatibleCores.any { it.coreBaseName == "mesen-s" || it.coreBaseName == "snes9x2010" })

        val searched = buildCompatibleRetroArchCoreOptions(
            platformId = "snes",
            options = options,
            scanResult = scan,
            searchQuery = "snes9x2010"
        )
        assertEquals(listOf("snes9x2010"), searched.map { it.coreBaseName })
    }

    @Test
    fun filterInstalledAppsForConsoleFiltersToCapableAppsUnlessShowAllAppsIsEnabled() {
        fun fakeApp(pkg: String, label: String) = com.infinityfe.app.data.repository.AndroidAppInfo(
            packageName = pkg,
            label = label,
            isAutoDetectedGame = false,
            isGame = false,
            icon = null,
            isFavorite = false,
            isHidden = false,
            isPinnedGame = false,
            preferredDisplayMode = "AUTO",
            launchCount = 0,
            lastLaunchedAt = 0L
        )

        val installedApps = listOf(
            fakeApp("com.infinityfe.app", "Infinity Launcher"),
            fakeApp("io.github.azahar_emu.azahar", "Azahar"),
            fakeApp("org.dolphinemu.dolphinemu", "Dolphin Emulator"),
            fakeApp("com.google.android.youtube", "YouTube"),
            fakeApp("com.discord", "Discord"),
            fakeApp("com.swordfish.lemuroid", "Lemuroid")
        )

        // Strict capable-only filter for 3DS ("n3ds"): Azahar + Lemuroid (excludes Dolphin, YouTube, Discord, Infinity Launcher)
        val filtered3ds = filterInstalledAppsForConsole(
            platformId = "n3ds",
            installedAndroidApps = installedApps,
            showAllApps = false
        )
        assertEquals(listOf("Azahar", "Lemuroid"), filtered3ds.map { it.app.label })
        assertTrue(filtered3ds.all { it.isCapableForPlatform })

        // Capable-only filter for GameCube ("gc"): Dolphin + Lemuroid (excludes Azahar, YouTube, Discord)
        val filteredGc = filterInstalledAppsForConsole(
            platformId = "gc",
            installedAndroidApps = installedApps,
            showAllApps = false
        )
        assertEquals(listOf("Dolphin Emulator", "Lemuroid"), filteredGc.map { it.app.label })

        // Show All Apps fallback toggle includes YouTube and Discord too (sorting compatible first, still excluding Infinity-FE)
        val showAll3ds = filterInstalledAppsForConsole(
            platformId = "n3ds",
            installedAndroidApps = installedApps,
            showAllApps = true
        )
        assertFalse(showAll3ds.any { it.app.packageName == "com.infinityfe.app" })
        assertEquals(listOf("Azahar", "Lemuroid", "Discord", "Dolphin Emulator", "YouTube"), showAll3ds.map { it.app.label })
        assertTrue(showAll3ds[0].isCapableForPlatform)
        assertTrue(showAll3ds[1].isCapableForPlatform)
        assertFalse(showAll3ds[2].isCapableForPlatform)

        // Search inside Show All Apps works cleanly
        val searchAll = filterInstalledAppsForConsole(
            platformId = "n3ds",
            installedAndroidApps = installedApps,
            showAllApps = true,
            searchQuery = "discord"
        )
        assertEquals(listOf("Discord"), searchAll.map { it.app.label })
    }
}
