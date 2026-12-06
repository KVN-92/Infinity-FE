package com.infinityfe.app.session

import com.infinityfe.app.display.ActiveGameSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class PlaytimePolicyAndTrackerTest {

    @Test
    fun playtimePolicyEnforcesMinThresholdMonotonicPriorityWallFallbackPauseAndClamp() {
        assertFalse(PlaytimePolicy.isRecordable(0L))
        assertFalse(PlaytimePolicy.isRecordable(4L))
        assertTrue(PlaytimePolicy.isRecordable(5L))

        // Monotonic elapsed clock wins over wall clock jump
        val monotonicPreferred = PlaytimePolicy.computeTotalSeconds(
            accumulatedSeconds = 10L,
            isPaused = false,
            lastElapsedMs = 5_000L,
            nowElapsedMs = 65_000L,
            lastWallMs = 100_000L,
            nowWallMs = 900_000L
        )
        assertEquals(70L, monotonicPreferred.totalSeconds)
        assertFalse(monotonicPreferred.usedWallClockFallback)
        assertFalse(monotonicPreferred.wasClamped)

        // Reboot detected (nowElapsed < lastElapsed) triggers wall-clock fallback
        val rebootFallback = PlaytimePolicy.computeTotalSeconds(
            accumulatedSeconds = 20L,
            isPaused = false,
            lastElapsedMs = 500_000L,
            nowElapsedMs = 2_000L,
            lastWallMs = 1_000_000L,
            nowWallMs = 1_090_000L
        )
        assertEquals(110L, rebootFallback.totalSeconds)
        assertTrue(rebootFallback.usedWallClockFallback)
        assertFalse(rebootFallback.wasClamped)

        // Paused sessions do not accrue elapsed deltas
        val pausedResult = PlaytimePolicy.computeTotalSeconds(
            accumulatedSeconds = 123L,
            isPaused = true,
            lastElapsedMs = 1_000L,
            nowElapsedMs = 999_000L,
            lastWallMs = 1_000L,
            nowWallMs = 999_000L
        )
        assertEquals(123L, pausedResult.totalSeconds)
        assertFalse(pausedResult.wasClamped)

        // Unattended gap > 4 hours clamps at 14,400 seconds
        val clamped = PlaytimePolicy.computeTotalSeconds(
            accumulatedSeconds = 60L,
            isPaused = false,
            lastElapsedMs = 1_000L,
            nowElapsedMs = 1_000L + (20_000L * 1000L),
            lastWallMs = 1_000L,
            nowWallMs = 1_000L + (20_000L * 1000L)
        )
        assertEquals(60L + PlaytimePolicy.MAX_UNATTENDED_GAP_SECONDS, clamped.totalSeconds)
        assertTrue(clamped.wasClamped)
    }

    @Test
    fun trackerPersistsSnapshotsRecoversOrphansAndToleratesCorruptJson() {
        val tempDir = Files.createTempDirectory("playtime-tracker-test").toFile()
        try {
            val sessionFile = File(tempDir, "session/active_session.json")
            var wallMs = 1_000_000L
            var elapsedMs = 50_000L
            val tracker = PlaytimeSessionTracker(
                storageFile = sessionFile,
                wallClockMs = { wallMs },
                elapsedClockMs = { elapsedMs }
            )

            // 1. Start + load + normal recovery
            val started = tracker.startSession(7L, "Chrono Trigger", "snes", "RetroArch")
            assertEquals(7L, started.gameId)
            assertNotNull(tracker.loadPersistedSession())

            elapsedMs += 45_000L
            wallMs += 45_000L
            val recovered = tracker.recoverOrphanedSession()
            assertNotNull(recovered)
            assertEquals(45L, recovered?.elapsedSeconds)
            assertFalse(recovered?.wasClamped ?: true)
            assertFalse(recovered?.usedWallClockFallback ?: true)
            assertNull(tracker.loadPersistedSession())

            // 2. Paused session snapshot recovery does not accrue idle time
            val pausedSession = ActiveGameSession(
                gameId = 8L,
                title = "Super Metroid",
                platformId = "snes",
                platformName = "Super Nintendo",
                coverArtPath = null,
                heroArtPath = null,
                notes = "",
                startedAtMs = wallMs - 30_000L,
                emulatorName = "Snes9x",
                emulatorUsesDualScreen = false,
                startedElapsedMs = elapsedMs - 30_000L,
                accumulatedActiveSeconds = 30L,
                isPaused = true,
                lastResumedWallMs = wallMs,
                lastResumedElapsedMs = elapsedMs
            )
            tracker.saveSessionSnapshot(pausedSession)
            elapsedMs += 300_000L
            wallMs += 300_000L
            val pausedRecovered = tracker.recoverOrphanedSession()
            assertEquals(30L, pausedRecovered?.elapsedSeconds)

            // 3. Unattended gap clamps at 4 hours
            tracker.startSession(9L, "FF6", "snes", "Snes9x")
            elapsedMs += 20_000L * 1000L
            wallMs += 20_000L * 1000L
            val clampedRecovered = tracker.recoverOrphanedSession()
            assertEquals(PlaytimePolicy.MAX_UNATTENDED_GAP_SECONDS, clampedRecovered?.elapsedSeconds)
            assertTrue(clampedRecovered?.wasClamped ?: false)

            // 4. Device reboot triggers wall clock fallback
            tracker.startSession(10L, "Link to the Past", "snes", "Snes9x")
            elapsedMs = 4_000L // reset below startedElapsedMs
            wallMs += 120_000L
            val rebootRecovered = tracker.recoverOrphanedSession()
            assertEquals(120L, rebootRecovered?.elapsedSeconds)
            assertTrue(rebootRecovered?.usedWallClockFallback ?: false)

            // 5. Sub-5-second orphans are discarded cleanly
            tracker.startSession(11L, "Quick Exit", "snes", "Snes9x")
            elapsedMs += 3_000L
            wallMs += 3_000L
            assertNull(tracker.recoverOrphanedSession())
            assertFalse(sessionFile.exists())

            // 6. Corrupt JSON is ignored and cleaned up without throwing
            sessionFile.parentFile?.mkdirs()
            sessionFile.writeText("{corrupt json payload")
            assertNull(tracker.loadPersistedSession())
            assertNull(tracker.recoverOrphanedSession())
            assertFalse(sessionFile.exists())

            // 7. clearSession removes existing snapshot
            tracker.startSession(12L, "Secret of Mana", "snes", "Snes9x")
            assertTrue(sessionFile.exists())
            tracker.clearSession()
            assertFalse(sessionFile.exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
