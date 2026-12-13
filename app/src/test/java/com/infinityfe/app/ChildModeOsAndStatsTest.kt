package com.infinityfe.app

import com.infinityfe.app.audio.AmbientMusicScene
import com.infinityfe.app.audio.WiiAmbientTrackDsp
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.ChildProfileConfig
import com.infinityfe.app.data.prefs.ChildProfileIcon
import com.infinityfe.app.data.prefs.KidOsWorld
import com.infinityfe.app.data.prefs.applyMidnightPlaytimeResetIfNeeded
import com.infinityfe.app.data.prefs.decodeChildProfiles
import com.infinityfe.app.data.prefs.defaultChildProfiles
import com.infinityfe.app.data.prefs.encodeChildProfiles
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.session.ChildActivityStatsStore
import com.infinityfe.app.session.PlaytimeSessionTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

class ChildModeOsAndStatsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun childProfileConfig_roundTripsIconWorldAndKidSafeControls() {
        val original = listOf(
            ChildProfileConfig(
                index = 0,
                name = "Maya",
                accentHex = "#FB7185",
                iconKey = ChildProfileIcon.ROCKET.name,
                kidWorldKey = KidOsWorld.CANDY_ARCADE.name,
                playtimeLimitMinutes = 45,
                remainingSeconds = 1800L,
                lastResetEpochDay = 20_500L,
                maxVolumePercent = 65,
                lockBrightnessSlider = true,
                nightDimEnabled = true
            ),
            ChildProfileConfig(
                index = 1,
                name = "Leo",
                accentHex = "#22D3EE",
                iconKey = ChildProfileIcon.ROBOT.name,
                kidWorldKey = KidOsWorld.CLASSIC_OS.name,
                playtimeLimitMinutes = 60,
                remainingSeconds = 3600L,
                lastResetEpochDay = 20_500L,
                maxVolumePercent = 80,
                lockBrightnessSlider = false,
                nightDimEnabled = false
            ),
            ChildProfileConfig(
                index = 2,
                name = "Sam",
                accentHex = "#10B981",
                iconKey = ChildProfileIcon.SHIELD.name,
                kidWorldKey = KidOsWorld.DINO_JUNGLE.name
            )
        )

        val decoded = decodeChildProfiles(encodeChildProfiles(original))
        assertEquals(3, decoded.size)

        val maya = decoded[0]
        assertEquals("Maya", maya.name)
        assertEquals(ChildProfileIcon.ROCKET, maya.resolvedIcon)
        assertEquals(KidOsWorld.CANDY_ARCADE, maya.resolvedKidWorld)
        assertTrue(maya.usesKidOsChrome)
        assertTrue(maya.lockBrightnessSlider)
        assertTrue(maya.nightDimEnabled)

        val leo = decoded[1]
        assertEquals(KidOsWorld.CLASSIC_OS, leo.resolvedKidWorld)
        assertFalse("CLASSIC_OS should disable Kid OS chrome makeover", leo.usesKidOsChrome)

        val settingsWithMaya = AppSettings(
            activeChildProfileIndex = 0,
            childProfiles = decoded,
            nightModeDimEnabled = false
        )
        assertTrue("Child profile nightDimEnabled should activate effectiveNightModeDim", settingsWithMaya.effectiveNightModeDim)

        val settingsParentMode = settingsWithMaya.copy(activeChildProfileIndex = -1)
        assertFalse("Parent mode should respect parent nightModeDimEnabled=false", settingsParentMode.effectiveNightModeDim)
    }

    @Test
    fun applyMidnightPlaytimeResetIfNeeded_replenishesOnlyOnNewDayWhenEnabled() {
        val baseProfiles = defaultChildProfiles().mapIndexed { idx, p ->
            if (idx == 0) {
                p.copy(playtimeLimitMinutes = 60, remainingSeconds = 420L, lastResetEpochDay = 20_100L)
            } else {
                p.copy(playtimeLimitMinutes = 30, remainingSeconds = 120L, lastResetEpochDay = 20_100L)
            }
        }

        val (sameDay, sameDayChanged) = applyMidnightPlaytimeResetIfNeeded(
            profiles = baseProfiles,
            autoMidnightResetEnabled = true,
            currentEpochDay = 20_100L
        )
        assertFalse(sameDayChanged)
        assertEquals(420L, sameDay[0].remainingSeconds)

        val (disabledRollover, disabledChanged) = applyMidnightPlaytimeResetIfNeeded(
            profiles = baseProfiles,
            autoMidnightResetEnabled = false,
            currentEpochDay = 20_101L
        )
        assertFalse(disabledChanged)
        assertEquals(420L, disabledRollover[0].remainingSeconds)

        val (nextDay, nextDayChanged) = applyMidnightPlaytimeResetIfNeeded(
            profiles = baseProfiles,
            autoMidnightResetEnabled = true,
            currentEpochDay = 20_101L
        )
        assertTrue(nextDayChanged)
        assertEquals(3600L, nextDay[0].remainingSeconds)
        assertEquals(1800L, nextDay[1].remainingSeconds)
        assertEquals(20_101L, nextDay[0].lastResetEpochDay)
    }

    @Test
    fun childActivityStatsStore_tracksGamesAppsWeekBucketsAndResetsPerChildIndependently() {
        val zone = ZoneId.systemDefault()
        val fixedDate = LocalDate.of(2026, 6, 10) // Wednesday
        val fixedNowMs = fixedDate.atTime(15, 0).atZone(zone).toInstant().toEpochMilli()
        val mondayMs = fixedDate.minusDays(2).atTime(16, 0).atZone(zone).toInstant().toEpochMilli()

        val storeFile = File(tempFolder.root, "child_playtime_stats_v1.json")
        val store = ChildActivityStatsStore(storageFile = storeFile, wallClockMs = { fixedNowMs })

        // Child 0 plays 2 games (today + Monday) and 1 Android app
        store.recordChildGameSession(
            profileIndex = 0,
            gameId = 101L,
            title = "Super Mario World",
            platformId = "snes",
            platformName = "Super Nintendo",
            elapsedSeconds = 900L,
            startedAtEpochMs = fixedNowMs - 900_000L,
            endedAtEpochMs = fixedNowMs
        )
        store.recordChildGameSession(
            profileIndex = 0,
            gameId = 202L,
            title = "Pokemon Emerald",
            platformId = "gba",
            platformName = "Game Boy Advance",
            elapsedSeconds = 600L,
            startedAtEpochMs = mondayMs - 600_000L,
            endedAtEpochMs = mondayMs
        )
        store.recordChildAndroidAppSession(
            profileIndex = 0,
            packageName = "com.pbskids.video",
            appLabel = "PBS Kids Video",
            elapsedSeconds = 300L,
            startedAtEpochMs = fixedNowMs - 300_000L,
            endedAtEpochMs = fixedNowMs
        )

        // Child 1 plays a different game
        store.recordChildGameSession(
            profileIndex = 1,
            gameId = 303L,
            title = "Kirby's Adventure",
            platformId = "nes",
            platformName = "Nintendo NES",
            elapsedSeconds = 480L,
            startedAtEpochMs = fixedNowMs - 480_000L,
            endedAtEpochMs = fixedNowMs
        )

        val summary0 = ChildActivityStatsStore.buildProfileStatsSummary(
            ledger = store.ledgerFlow.value,
            profileIndex = 0,
            dailyLimitMinutes = 60,
            nowMs = fixedNowMs
        )
        assertEquals(1200L, summary0.todayPlayedSeconds)
        assertEquals(3600L, summary0.todayLimitSeconds)
        assertEquals(1800L, summary0.allTimeSeconds)
        assertEquals(1800L, summary0.weekTotalSeconds)
        assertEquals(3, summary0.allTimeSessions)
        assertEquals(300L, summary0.totalAndroidAppSeconds)
        assertEquals(7, summary0.weekBuckets.size)
        assertEquals("Super Mario World", summary0.topGames.first().title)
        assertEquals("snes", summary0.topConsoles.first().platformId)
        assertEquals("PBS Kids Video", summary0.topAndroidApps.first().appLabel)
        assertEquals(3, summary0.recentSessions.size)

        // Resetting Child 0 leaves Child 1 completely intact
        store.resetProfileStats(0)
        val afterReset0 = ChildActivityStatsStore.buildProfileStatsSummary(
            ledger = store.ledgerFlow.value,
            profileIndex = 0,
            dailyLimitMinutes = 60,
            nowMs = fixedNowMs
        )
        val afterReset1 = ChildActivityStatsStore.buildProfileStatsSummary(
            ledger = store.ledgerFlow.value,
            profileIndex = 1,
            dailyLimitMinutes = 60,
            nowMs = fixedNowMs
        )
        assertFalse(afterReset0.hasAnyActivity)
        assertEquals(0L, afterReset0.allTimeSeconds)
        assertEquals(480L, afterReset1.allTimeSeconds)
        assertEquals("Kirby's Adventure", afterReset1.topGames.first().title)
    }

    @Test
    fun playtimeSessionTracker_isolatesChildSessionsFromParentDailyTotals() {
        var nowWall = 1_750_000_000_000L
        var nowElapsed = 10_000L
        val sessionFile = File(tempFolder.root, "active_session.json")
        val tracker = PlaytimeSessionTracker(
            storageFile = sessionFile,
            wallClockMs = { nowWall },
            elapsedClockMs = { nowElapsed }
        )

        tracker.startSession(
            gameId = 77L,
            title = "Yoshi's Island",
            platformId = "snes",
            emulatorName = "RetroArch",
            platformName = "Super Nintendo",
            childProfileIndex = 0
        )
        nowWall += 420_000L
        nowElapsed += 420_000L
        val recovered = tracker.recoverOrphanedSession()
        assertNotNull(recovered)
        assertEquals(0, recovered!!.childProfileIndex)
        assertEquals(420L, recovered.elapsedSeconds)

        val parentLedger = tracker.loadDailyPlaytimeLedger()
        assertEquals(
            "Child sessions must NOT increment Parent daily playtime totals",
            0L,
            parentLedger.values.sum()
        )
    }

    @Test
    fun childAndGuestModeSubcategory_livesUnderControlsAndSupportsScopeJump() {
        assertTrue(
            "CHILD_AND_GUEST_MODE must be under SettingsCategory.CONTROLS",
            SettingsCategory.CONTROLS.subcategories.contains(SettingsSubcategory.CHILD_AND_GUEST_MODE)
        )
        assertEquals(
            SettingsCategory.CONTROLS,
            SettingsCategory.parentOf(SettingsSubcategory.CHILD_AND_GUEST_MODE)
        )
        assertTrue(SettingsSubcategory.CHILD_AND_GUEST_MODE.supportsScopeJump)
        assertTrue(
            SettingsSubcategory.CHILD_AND_GUEST_MODE.searchKeywords.contains("guest", ignoreCase = true)
        )
        assertTrue(
            SettingsSubcategory.CHILD_AND_GUEST_MODE.searchKeywords.contains("stats", ignoreCase = true)
        )
    }

    @Test
    fun kidToyboxAmbientDsp_rendersAudibleStereoAudioWithoutClipping() {
        val dsp = WiiAmbientTrackDsp()
        dsp.setScene(AmbientMusicScene.KID_TOYBOX_BROWSING)
        val buffer = ShortArray(4096 * 2)
        var peak = 0
        repeat(10) {
            dsp.renderStereoFrames(buffer, 4096)
            for (sample in buffer) {
                val amp = abs(sample.toInt())
                if (amp > peak) peak = amp
            }
        }
        assertTrue("Expected audible Kid Toybox PCM peak > 500, got $peak", peak > 500)
        assertTrue("Expected Kid Toybox PCM peak <= 32767, got $peak", peak <= 32767)
    }
}
