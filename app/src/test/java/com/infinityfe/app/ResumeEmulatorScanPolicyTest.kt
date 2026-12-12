package com.infinityfe.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumeEmulatorScanPolicyTest {

    @Test
    fun skipsRedundantResumeScanWhenInitialScanCompletedAndPackagesUnchanged() {
        val baseline = setOf("com.retroarch.aarch64", "org.dolphinemu.dolphinemu")

        assertFalse(
            shouldRunEmulatorAutoDetectOnPackageRefresh(
                force = false,
                previousPackages = baseline,
                currentPackages = setOf("org.dolphinemu.dolphinemu", "com.retroarch.aarch64"),
                hasCompletedInitialScan = true
            )
        )
    }

    @Test
    fun runsScanOnForceInitialBootOrInstalledPackageChange() {
        val baseline = setOf("com.retroarch.aarch64")

        // Forced startup or manual refresh always runs
        assertTrue(
            shouldRunEmulatorAutoDetectOnPackageRefresh(
                force = true,
                previousPackages = baseline,
                currentPackages = baseline,
                hasCompletedInitialScan = true
            )
        )

        // Initial scan not completed yet
        assertTrue(
            shouldRunEmulatorAutoDetectOnPackageRefresh(
                force = false,
                previousPackages = baseline,
                currentPackages = baseline,
                hasCompletedInitialScan = false
            )
        )

        // Newly installed emulator package detected on resume
        assertTrue(
            shouldRunEmulatorAutoDetectOnPackageRefresh(
                force = false,
                previousPackages = baseline,
                currentPackages = baseline + "io.github.lime3ds.android",
                hasCompletedInitialScan = true
            )
        )

        // Uninstalled package detected on resume
        assertTrue(
            shouldRunEmulatorAutoDetectOnPackageRefresh(
                force = false,
                previousPackages = baseline + "io.github.lime3ds.android",
                currentPackages = baseline,
                hasCompletedInitialScan = true
            )
        )
    }
}
