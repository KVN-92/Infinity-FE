package com.infinityfe.app.session

import android.content.Context
import android.os.SystemClock
import com.infinityfe.app.display.ActiveGameSession
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class PersistedPlaySession(
    val gameId: Long,
    val title: String,
    val platformId: String,
    val emulatorName: String,
    val startedWallMs: Long,
    val startedElapsedMs: Long,
    val accumulatedSeconds: Long = 0L,
    val isPaused: Boolean = false,
    val lastHeartbeatWallMs: Long,
    val lastHeartbeatElapsedMs: Long,
    val lastSavedAtMs: Long
)

data class RecoveredSessionPlaytime(
    val gameId: Long,
    val title: String,
    val elapsedSeconds: Long,
    val wasClamped: Boolean,
    val usedWallClockFallback: Boolean
)

data class PlaytimeComputation(
    val totalSeconds: Long,
    val wasClamped: Boolean,
    val usedWallClockFallback: Boolean
)

object PlaytimePolicy {
    const val MIN_RECORDABLE_SECONDS = 5L
    const val MAX_UNATTENDED_GAP_SECONDS = 4L * 60L * 60L

    fun computeDeltaSeconds(
        lastElapsedMs: Long,
        nowElapsedMs: Long,
        lastWallMs: Long,
        nowWallMs: Long
    ): Pair<Long, Boolean> {
        val elapsedValid = lastElapsedMs > 0L && nowElapsedMs >= lastElapsedMs
        val deltaMs: Long
        val usedWallFallback: Boolean
        if (elapsedValid) {
            deltaMs = (nowElapsedMs - lastElapsedMs).coerceAtLeast(0L)
            usedWallFallback = false
        } else {
            deltaMs = (nowWallMs - lastWallMs).coerceAtLeast(0L)
            usedWallFallback = true
        }
        return (deltaMs / 1000L) to usedWallFallback
    }

    fun clampGapSeconds(rawDeltaSeconds: Long): Pair<Long, Boolean> {
        val nonNegative = rawDeltaSeconds.coerceAtLeast(0L)
        val clamped = nonNegative.coerceAtMost(MAX_UNATTENDED_GAP_SECONDS)
        return clamped to (nonNegative > MAX_UNATTENDED_GAP_SECONDS)
    }

    fun computeTotalSeconds(
        accumulatedSeconds: Long,
        isPaused: Boolean,
        lastElapsedMs: Long,
        nowElapsedMs: Long,
        lastWallMs: Long,
        nowWallMs: Long
    ): PlaytimeComputation {
        val base = accumulatedSeconds.coerceAtLeast(0L)
        if (isPaused) {
            return PlaytimeComputation(
                totalSeconds = base,
                wasClamped = false,
                usedWallClockFallback = false
            )
        }
        val (rawDelta, usedWallFallback) = computeDeltaSeconds(
            lastElapsedMs = lastElapsedMs,
            nowElapsedMs = nowElapsedMs,
            lastWallMs = lastWallMs,
            nowWallMs = nowWallMs
        )
        val (clampedDelta, wasClamped) = clampGapSeconds(rawDelta)
        return PlaytimeComputation(
            totalSeconds = base + clampedDelta,
            wasClamped = wasClamped,
            usedWallClockFallback = usedWallFallback
        )
    }

    fun isRecordable(seconds: Long): Boolean = seconds >= MIN_RECORDABLE_SECONDS
}

class PlaytimeSessionTracker(
    private val storageFile: File,
    private val wallClockMs: () -> Long = { System.currentTimeMillis() },
    private val elapsedClockMs: () -> Long = {
        runCatching { SystemClock.elapsedRealtime() }.getOrDefault(0L)
    }
) {
    constructor(context: Context) : this(
        storageFile = File(File(context.applicationContext.filesDir, "session"), SESSION_FILE_NAME)
    )

    private val lock = Any()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun startSession(
        gameId: Long,
        title: String,
        platformId: String,
        emulatorName: String
    ): PersistedPlaySession = synchronized(lock) {
        val wall = wallClockMs()
        val elapsed = resolvedElapsed(wall)
        val persisted = PersistedPlaySession(
            gameId = gameId,
            title = title,
            platformId = platformId,
            emulatorName = emulatorName,
            startedWallMs = wall,
            startedElapsedMs = elapsed,
            accumulatedSeconds = 0L,
            isPaused = false,
            lastHeartbeatWallMs = wall,
            lastHeartbeatElapsedMs = elapsed,
            lastSavedAtMs = wall
        )
        writeAtomic(persisted)
        persisted
    }

    fun saveSessionSnapshot(session: ActiveGameSession): PersistedPlaySession = synchronized(lock) {
        val wall = wallClockMs()
        val elapsed = resolvedElapsed(wall)
        val existing = readUnlocked()
        val accumulatedNow = session.currentActiveSeconds(nowElapsedMs = elapsed, nowWallMs = wall)
        val persisted = PersistedPlaySession(
            gameId = session.gameId,
            title = session.title,
            platformId = session.platformId,
            emulatorName = session.emulatorName,
            startedWallMs = existing?.startedWallMs ?: session.startedAtMs,
            startedElapsedMs = existing?.startedElapsedMs ?: session.startedElapsedMs,
            accumulatedSeconds = accumulatedNow,
            isPaused = session.isPaused,
            lastHeartbeatWallMs = wall,
            lastHeartbeatElapsedMs = elapsed,
            lastSavedAtMs = wall
        )
        writeAtomic(persisted)
        persisted
    }

    fun recordHeartbeat(session: ActiveGameSession): PersistedPlaySession =
        saveSessionSnapshot(session)

    fun loadPersistedSession(): PersistedPlaySession? = synchronized(lock) {
        readUnlocked()
    }

    fun recoverOrphanedSession(): RecoveredSessionPlaytime? = synchronized(lock) {
        val persisted = readUnlocked() ?: run {
            deleteFilesUnlocked()
            return null
        }
        val wall = wallClockMs()
        val elapsed = resolvedElapsed(wall)
        val computed = PlaytimePolicy.computeTotalSeconds(
            accumulatedSeconds = persisted.accumulatedSeconds,
            isPaused = persisted.isPaused,
            lastElapsedMs = persisted.lastHeartbeatElapsedMs,
            nowElapsedMs = elapsed,
            lastWallMs = persisted.lastHeartbeatWallMs,
            nowWallMs = wall
        )
        deleteFilesUnlocked()
        if (!PlaytimePolicy.isRecordable(computed.totalSeconds)) {
            return null
        }
        RecoveredSessionPlaytime(
            gameId = persisted.gameId,
            title = persisted.title,
            elapsedSeconds = computed.totalSeconds,
            wasClamped = computed.wasClamped,
            usedWallClockFallback = computed.usedWallClockFallback
        )
    }

    fun clearSession() = synchronized(lock) {
        deleteFilesUnlocked()
    }

    private fun resolvedElapsed(wallMs: Long): Long {
        val raw = elapsedClockMs()
        return if (raw > 0L) raw else wallMs
    }

    private fun readUnlocked(): PersistedPlaySession? {
        if (!storageFile.exists() || !storageFile.isFile) return null
        return runCatching {
            val raw = storageFile.readText()
            if (raw.isBlank()) null else json.decodeFromString<PersistedPlaySession>(raw)
        }.getOrNull()
    }

    private fun writeAtomic(session: PersistedPlaySession) {
        val parent = storageFile.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }
        val tmp = File(parent, "${storageFile.name}.tmp")
        val serialized = json.encodeToString(session)
        tmp.writeText(serialized)
        if (!tmp.renameTo(storageFile)) {
            storageFile.writeText(serialized)
            tmp.delete()
        }
    }

    private fun deleteFilesUnlocked() {
        runCatching { File(storageFile.parentFile, "${storageFile.name}.tmp").delete() }
        runCatching { storageFile.delete() }
    }

    companion object {
        const val SESSION_FILE_NAME = "active_session.json"
    }
}
