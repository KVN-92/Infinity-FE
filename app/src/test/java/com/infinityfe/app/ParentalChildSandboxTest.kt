package com.infinityfe.app

import com.infinityfe.app.data.backup.InfinityBackupBundle
import com.infinityfe.app.data.backup.encodeBackupBundle
import com.infinityfe.app.data.backup.toBackupSnapshot
import com.infinityfe.app.data.db.GameCollectionCrossRef
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.prefs.ChildProfileConfig
import com.infinityfe.app.data.prefs.ParentalPinHasher
import com.infinityfe.app.data.prefs.childProfileBit
import com.infinityfe.app.data.prefs.decodeChildProfiles
import com.infinityfe.app.data.prefs.encodeChildProfiles
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.domain.ChildPlaytimePhase
import com.infinityfe.app.domain.ParentalChildSandboxEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ParentalChildSandboxTest {

    @Test
    fun `ParentalPinHasher generates distinct random salts and verifies 4 digit PINs securely`() {
        assertFalse(ParentalPinHasher.isValidPinFormat("123"))
        assertFalse(ParentalPinHasher.isValidPinFormat("12a4"))
        assertFalse(ParentalPinHasher.isValidPinFormat("12345"))
        assertTrue(ParentalPinHasher.isValidPinFormat("2580"))

        val hashA = ParentalPinHasher.hashPin("2580")
        val hashB = ParentalPinHasher.hashPin("2580")

        assertNotEquals("Identical PINs must produce distinct salted hashes", hashA, hashB)
        assertFalse("Hash record must never contain raw PIN plaintext", hashA.endsWith(":2580"))
        assertTrue(ParentalPinHasher.verifyPin("2580", hashA))
        assertTrue(ParentalPinHasher.verifyPin("2580", hashB))
        assertFalse(ParentalPinHasher.verifyPin("0000", hashA))
        assertFalse(ParentalPinHasher.verifyPin("2580", null))
        assertFalse(ParentalPinHasher.verifyPin("2580", "corrupted:record"))

        // Parent PIN hash is never held on AppSettings or exported in JSON backups
        val snapshot = com.infinityfe.app.data.prefs.AppSettings(
            hasParentPin = true,
            activeChildProfileIndex = 1
        ).toBackupSnapshot()
        val bundle = InfinityBackupBundle(
            exportedAtEpochMs = 1765000000000L,
            appVersionName = "0.2.0",
            settings = snapshot
        )
        val exportedJson = encodeBackupBundle(bundle)
        assertFalse(exportedJson.contains("parentPin"))
        assertFalse(exportedJson.contains("hasParentPin"))
    }

    @Test
    fun `3-profile allowlist filters consoles, collections, individual games, apps, and dock while isolating child favorites`() {
        val parentFavMario = sampleGame(
            id = 1L,
            platformId = "snes",
            title = "Super Mario World",
            parentFavorite = true,
            childAllowedMask = 0,
            childFavoriteMask = childProfileBit(1) // Favorited by Child 2, NOT Child 1
        )
        val collectionKirby = sampleGame(
            id = 2L,
            platformId = "gba",
            title = "Kirby & The Amazing Mirror",
            parentFavorite = false,
            childAllowedMask = 0,
            childFavoriteMask = childProfileBit(0) // Favorited by Child 1
        )
        val singleAllowedSonic = sampleGame(
            id = 3L,
            platformId = "megadrive",
            title = "Sonic the Hedgehog 2",
            parentFavorite = false,
            childAllowedMask = childProfileBit(0),
            childFavoriteMask = 0
        )
        val restrictedResidentEvil = sampleGame(
            id = 4L,
            platformId = "psx",
            title = "Resident Evil 2",
            parentFavorite = true,
            childAllowedMask = childProfileBit(2), // Only Child 3 allowed
            childFavoriteMask = 0
        )
        val hiddenGame = sampleGame(
            id = 5L,
            platformId = "snes",
            title = "Hidden Prototype",
            parentFavorite = false,
            isHidden = true,
            childAllowedMask = childProfileBit(0),
            childFavoriteMask = 0
        )

        val allGames = listOf(
            parentFavMario,
            collectionKirby,
            singleAllowedSonic,
            restrictedResidentEvil,
            hiddenGame
        )
        val crossRefs = listOf(GameCollectionCrossRef(collectionId = 10L, gameId = 2L))

        // Child 1 (profileIndex = 0): allows SNES console + Collection 10 + individual Sonic
        val child1Games = ParentalChildSandboxEngine.filterGamesForChildProfile(
            profileIndex = 0,
            games = allGames,
            allowedPlatformIds = setOf("snes"),
            allowedCollectionIds = setOf(10L),
            collectionCrossRefs = crossRefs
        )

        assertEquals(listOf(1L, 2L, 3L), child1Games.map { it.id })
        // Parent favorite on Mario (id=1) MUST NOT leak into Child 1's view; Kirby (id=2) IS Child 1's favorite
        assertFalse(child1Games.first { it.id == 1L }.isFavorite)
        assertTrue(child1Games.first { it.id == 2L }.isFavorite)
        assertTrue("Original parent entity favorite must remain untouched", parentFavMario.isFavorite)

        // Child 3 (profileIndex = 2): only individual Resident Evil 2 allowed
        val child3Games = ParentalChildSandboxEngine.filterGamesForChildProfile(
            profileIndex = 2,
            games = allGames,
            allowedPlatformIds = emptySet(),
            allowedCollectionIds = emptySet(),
            collectionCrossRefs = crossRefs
        )
        assertEquals(listOf(4L), child3Games.map { it.id })

        // Android apps & Bottom Dock filtering
        val apps = listOf(
            sampleApp("org.pbskids.video", "PBS Kids", childAllowedMask = childProfileBit(0), childFavMask = childProfileBit(0)),
            sampleApp("com.android.chrome", "Chrome Browser", childAllowedMask = 0, childFavMask = 0),
            sampleApp("com.android.settings", "System Settings", childAllowedMask = childProfileBit(0), isHidden = true)
        )
        val child1Apps = ParentalChildSandboxEngine.filterAndroidAppsForChildProfile(0, apps)
        assertEquals(listOf("org.pbskids.video"), child1Apps.map { it.packageName })
        assertTrue(child1Apps.single().isFavorite)

        val filteredDock = ParentalChildSandboxEngine.filterBottomDockPackagesForChildProfile(
            dockPackages = listOf("com.android.chrome", "org.pbskids.video", "com.discord"),
            allowedAndroidPackages = child1Apps.map { it.packageName }.toSet()
        )
        assertEquals(listOf("", "org.pbskids.video", ""), filteredDock)
    }

    @Test
    fun `Safe Volume Cap clamps media stream volume and playtime timer transitions through 5m, 60s mid-game, and lock`() {
        val cappedProfile = ChildProfileConfig(
            index = 0,
            name = "Leo",
            playtimeLimitMinutes = 30,
            remainingSeconds = 1200L,
            maxVolumePercent = 60
        )

        // Max stream volume = 15 -> 60% ceiling = 9
        assertEquals(9, ParentalChildSandboxEngine.computeMaxAllowedVolumeIndex(15, cappedProfile))
        assertEquals(9, ParentalChildSandboxEngine.clampVolumeIndexForChildProfile(14, 15, cappedProfile))
        assertEquals(5, ParentalChildSandboxEngine.clampVolumeIndexForChildProfile(5, 15, cappedProfile))

        // Playtime transitions
        assertEquals(
            ChildPlaytimePhase.ACTIVE,
            ParentalChildSandboxEngine.evaluatePlaytimeStatus(cappedProfile, isExternalSessionRunning = false).phase
        )
        assertEquals(
            ChildPlaytimePhase.FIVE_MINUTE_WARNING,
            ParentalChildSandboxEngine.evaluatePlaytimeStatus(
                cappedProfile.copy(remainingSeconds = 240L),
                isExternalSessionRunning = false
            ).phase
        )
        assertEquals(
            ChildPlaytimePhase.MID_EMULATOR_60S_SAVE_WARNING,
            ParentalChildSandboxEngine.evaluatePlaytimeStatus(
                cappedProfile.copy(remainingSeconds = 45L),
                isExternalSessionRunning = true
            ).phase
        )
        val lockedStatus = ParentalChildSandboxEngine.evaluatePlaytimeStatus(
            cappedProfile.copy(remainingSeconds = 0L),
            isExternalSessionRunning = true
        )
        assertEquals(ChildPlaytimePhase.TIME_UP_LOCKED, lockedStatus.phase)
        assertTrue(lockedStatus.isLockedOut)

        val unlimitedProfile = cappedProfile.copy(playtimeLimitMinutes = 0, remainingSeconds = 0L)
        assertEquals(
            ChildPlaytimePhase.UNLIMITED,
            ParentalChildSandboxEngine.evaluatePlaytimeStatus(unlimitedProfile, isExternalSessionRunning = false).phase
        )

        // Profile JSON encode/decode roundtrip preserves all 3 named profiles
        val encoded = encodeChildProfiles(listOf(cappedProfile))
        val decoded = decodeChildProfiles(encoded)
        assertEquals(3, decoded.size)
        assertEquals("Leo", decoded[0].name)
        assertEquals(60, decoded[0].maxVolumePercent)
    }

    private fun sampleGame(
        id: Long,
        platformId: String,
        title: String,
        parentFavorite: Boolean,
        isHidden: Boolean = false,
        childAllowedMask: Int,
        childFavoriteMask: Int
    ): GameEntity = GameEntity(
        id = id,
        platformId = platformId,
        uniqueKey = "$platformId:/roms/$platformId/$title.rom",
        title = title,
        sortTitle = title.lowercase(),
        romPath = "/roms/$platformId/$title.rom",
        fileName = "$title.rom",
        isFavorite = parentFavorite,
        isHidden = isHidden,
        childAllowedMask = childAllowedMask,
        childFavoriteMask = childFavoriteMask
    )

    private fun sampleApp(
        pkg: String,
        label: String,
        childAllowedMask: Int,
        childFavMask: Int = 0,
        isHidden: Boolean = false
    ): AndroidAppInfo = AndroidAppInfo(
        packageName = pkg,
        label = label,
        isAutoDetectedGame = false,
        isGame = true,
        isFavorite = false,
        isHidden = isHidden,
        isPinnedGame = false,
        preferredDisplayMode = "AUTO",
        launchCount = 0,
        lastLaunchedAt = 0L,
        childAllowedMask = childAllowedMask,
        childFavoriteMask = childFavMask
    )
}
