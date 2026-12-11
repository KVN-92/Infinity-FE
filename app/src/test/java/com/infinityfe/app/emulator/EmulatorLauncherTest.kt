package com.infinityfe.app.emulator

import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmulatorLauncherTest {

    private val launcher = EmulatorLauncher()

    @Test
    fun buildsRetroArchCoreLaunchSpecWithPackageAliasCoreRewrite() {
        val profile = EmulatorCatalog.findById("ra64_snes9x", emptyList())!!
        val spec = launcher.buildLaunchSpec(
            romPath = "/storage/emulated/0/ROMs/snes/Super Metroid.sfc",
            romUri = null,
            profile = profile,
            resolvedPackageName = "com.retroarch",
            targetDisplayId = 0
        )

        assertEquals("com.retroarch", spec.packageName)
        assertEquals("com.retroarch.browser.retroactivity.RetroActivityFuture", spec.activityName)
        assertEquals("/storage/emulated/0/ROMs/snes/Super Metroid.sfc", spec.extras["ROM"])
        assertEquals("/data/user/0/com.retroarch/cores/snes9x_libretro_android.so", spec.extras["LIBRETRO"])
        assertEquals(0, spec.targetDisplayId)
    }

    @Test
    fun buildsContentUriLaunchSpecForAzaharAndMelonDs() {
        val azahar = EmulatorCatalog.findById("azahar", emptyList())!!
        val spec = launcher.buildLaunchSpec(
            romPath = "/storage/emulated/0/ROMs/n3ds/Zelda.cci",
            romUri = null,
            profile = azahar,
            resolvedPackageName = azahar.packageName,
            contentUriResolver = { "content://com.infinityfe.app.fileprovider/external_files/ROMs/n3ds/Zelda.cci" },
            targetDisplayId = 0
        )

        assertEquals("io.github.lime3ds.android", spec.packageName)
        assertEquals("org.citra.citra_emu.activities.EmulationActivity", spec.activityName)
        assertEquals(
            "content://com.infinityfe.app.fileprovider/external_files/ROMs/n3ds/Zelda.cci",
            spec.dataUri
        )
        assertTrue(spec.grantReadUriPermission)
    }

    @Test
    fun buildsPosixPathExtraForDolphinAndNetherSx2() {
        val dolphin = EmulatorCatalog.findById("dolphin", emptyList())!!
        val spec = launcher.buildLaunchSpec(
            romPath = "/storage/emulated/0/ROMs/gc/WindWaker.rvz",
            romUri = null,
            profile = dolphin
        )
        assertEquals("/storage/emulated/0/ROMs/gc/WindWaker.rvz", spec.extras["AutoStartFile"])
        assertFalse(spec.grantReadUriPermission)
    }

    @Test
    fun resolvesPerGameOverrideAndPackageAliases() {
        val platform = PlatformEntity(
            id = "nds",
            displayName = "Nintendo DS",
            shortName = "NDS",
            manufacturer = "Nintendo",
            releaseYear = 2004,
            folderNamesCsv = "nds",
            extensionsCsv = "nds",
            defaultEmulatorId = "melonds"
        )
        val game = GameEntity(
            id = 1L,
            platformId = "nds",
            uniqueKey = "nds:test",
            title = "Castlevania",
            sortTitle = "Castlevania",
            fileName = "Castlevania.nds",
            emulatorOverrideId = "watermelonds"
        )

        val resolved = launcher.resolveEmulatorForGame(
            game = game,
            platform = platform,
            customEmulators = emptyList(),
            installedPackages = setOf("me.magnum.melondualds.nightly")
        )
        assertNotNull(resolved)
        assertTrue(resolved!!.isInstalled)
        assertEquals("me.magnum.melondualds.nightly", resolved.installedPackageName)
        assertTrue(resolved.profile.usesDualScreen)
    }

    @Test
    fun retroArchLaunchUsesClearTopConfigFileImeAndOptionalSingleTopResume() {
        val mgba = EmulatorCatalog.findById("ra64_mgba", emptyList())!!
        val switchSpec = launcher.buildLaunchSpec(
            romPath = "/storage/emulated/0/ROMs/gba/Advance Wars (USA).gba",
            romUri = null,
            profile = mgba,
            resolvedPackageName = "com.retroarch.aarch64",
            targetDisplayId = null,
            retroArchConfigResolver = { "/storage/emulated/0/Android/data/$it/files/retroarch.cfg" },
            imeResolver = { EmulatorLauncher.DEFAULT_RETROARCH_IME },
            resumeExistingSession = false
        )

        assertFalse(switchSpec.clearTask)
        assertFalse(switchSpec.singleTop)
        assertEquals(
            "/storage/emulated/0/Android/data/com.retroarch.aarch64/files/retroarch.cfg",
            switchSpec.extras["CONFIGFILE"]
        )
        assertEquals(EmulatorLauncher.DEFAULT_RETROARCH_IME, switchSpec.extras["IME"])

        val switchFlags = launcher.resolveIntentFlags(switchSpec)
        assertTrue((switchFlags and android.content.Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
        assertTrue((switchFlags and android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP) != 0)
        assertFalse((switchFlags and android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK) != 0)
        assertFalse((switchFlags and android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP) != 0)

        val resumeSpec = launcher.buildLaunchSpec(
            romPath = "/storage/emulated/0/ROMs/gba/Advance Wars (USA).gba",
            romUri = null,
            profile = mgba,
            resolvedPackageName = "com.retroarch.aarch64",
            targetDisplayId = null,
            retroArchConfigResolver = { "/storage/emulated/0/Android/data/$it/files/retroarch.cfg" },
            imeResolver = { EmulatorLauncher.DEFAULT_RETROARCH_IME },
            resumeExistingSession = true
        )
        assertTrue(resumeSpec.singleTop)
        val resumeFlags = launcher.resolveIntentFlags(resumeSpec)
        assertTrue((resumeFlags and android.content.Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
        assertTrue((resumeFlags and android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP) != 0)
        assertTrue((resumeFlags and android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP) != 0)
        assertFalse((resumeFlags and android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK) != 0)
    }

    @Test
    fun normalizesLegacyDataDataRetroArchCorePathToUser0() {
        val base = EmulatorCatalog.findById("ra64_snes9x", emptyList())!!
        val legacyProfile = base.copy(
            corePath = "/data/data/com.retroarch.aarch64/cores/snes9x_libretro_android.so"
        )
        val spec = launcher.buildLaunchSpec(
            romPath = "/storage/emulated/0/ROMs/snes/Chrono Trigger.sfc",
            romUri = null,
            profile = legacyProfile,
            resolvedPackageName = "com.retroarch"
        )
        assertEquals(
            "/data/user/0/com.retroarch/cores/snes9x_libretro_android.so",
            spec.extras["LIBRETRO"]
        )
    }

    @Test
    fun usageEventsExitDetectionTracksResumedVsDestroyedTimestamps() {
        val pausedOnly = listOf(
            android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED to 1000L,
            android.app.usage.UsageEvents.Event.ACTIVITY_PAUSED to 2000L,
            android.app.usage.UsageEvents.Event.ACTIVITY_STOPPED to 2100L
        )
        assertFalse(didPackageExitFromUsageEvents(pausedOnly))

        val exitedProperly = listOf(
            android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED to 1000L,
            android.app.usage.UsageEvents.Event.ACTIVITY_PAUSED to 2000L,
            USAGE_EVENT_ACTIVITY_DESTROYED to 2500L
        )
        assertTrue(didPackageExitFromUsageEvents(exitedProperly))

        val reopenedAfterDestroy = listOf(
            USAGE_EVENT_ACTIVITY_DESTROYED to 1500L,
            android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED to 3000L,
            android.app.usage.UsageEvents.Event.ACTIVITY_PAUSED to 4000L
        )
        assertFalse(didPackageExitFromUsageEvents(reopenedAfterDestroy))
    }

    @Test
    fun effectiveCrossDisplayTargetOmitsSameHostDisplayAndPreservesSecondaryDisplay() {
        assertEquals(null, launcher.effectiveCrossDisplayTarget(targetDisplayId = null, hostDisplayId = 0))
        assertEquals(null, launcher.effectiveCrossDisplayTarget(targetDisplayId = 0, hostDisplayId = 0))
        assertEquals(null, launcher.effectiveCrossDisplayTarget(targetDisplayId = 4, hostDisplayId = 4))
        assertEquals(4, launcher.effectiveCrossDisplayTarget(targetDisplayId = 4, hostDisplayId = 0))
        assertEquals(0, launcher.effectiveCrossDisplayTarget(targetDisplayId = 0, hostDisplayId = 4))
    }
}
