package com.infinityfe.app.session

import android.content.Context
import android.os.SystemClock
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.display.ActiveGameSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

data class DayOfWeekPlaytimeBucket(
    val dayOfWeekIso: Int,
    val shortLabel: String,
    val dateIso: String,
    val playtimeSeconds: Long,
    val isToday: Boolean
)

@Serializable
data class PersistedPlaySession(
    val gameId: Long,
    val title: String,
    val platformId: String,
    val platformName: String = "",
    val emulatorName: String,
    val startedWallMs: Long,
    val startedElapsedMs: Long,
    val accumulatedSeconds: Long = 0L,
    val isPaused: Boolean = false,
    val lastHeartbeatWallMs: Long,
    val lastHeartbeatElapsedMs: Long,
    val lastSavedAtMs: Long,
    val childProfileIndex: Int = -1,
    val androidPackageName: String? = null
)

data class RecoveredSessionPlaytime(
    val gameId: Long,
    val title: String,
    val platformId: String = "",
    val platformName: String = "",
    val startedWallMs: Long = 0L,
    val elapsedSeconds: Long,
    val wasClamped: Boolean,
    val usedWallClockFallback: Boolean,
    val childProfileIndex: Int = -1,
    val androidPackageName: String? = null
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
    private val dailyLedgerFile: File
        get() = File(storageFile.parentFile ?: File("."), DAILY_PLAYTIME_FILE_NAME)

    init {
        synchronized(lock) {
            val loaded = readDailyLedgerUnlocked()
            if (loaded.isNotEmpty()) {
                _globalDailyPlaytimeFlow.value = loaded
            }
        }
    }

    fun startSession(
        gameId: Long,
        title: String,
        platformId: String,
        emulatorName: String,
        platformName: String = "",
        childProfileIndex: Int = -1,
        androidPackageName: String? = null
    ): PersistedPlaySession = synchronized(lock) {
        val wall = wallClockMs()
        val elapsed = resolvedElapsed(wall)
        val persisted = PersistedPlaySession(
            gameId = gameId,
            title = title,
            platformId = platformId,
            platformName = platformName,
            emulatorName = emulatorName,
            startedWallMs = wall,
            startedElapsedMs = elapsed,
            accumulatedSeconds = 0L,
            isPaused = false,
            lastHeartbeatWallMs = wall,
            lastHeartbeatElapsedMs = elapsed,
            lastSavedAtMs = wall,
            childProfileIndex = childProfileIndex,
            androidPackageName = androidPackageName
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
            platformName = session.platformName,
            emulatorName = session.emulatorName,
            startedWallMs = existing?.startedWallMs ?: session.startedAtMs,
            startedElapsedMs = existing?.startedElapsedMs ?: session.startedElapsedMs,
            accumulatedSeconds = accumulatedNow,
            isPaused = session.isPaused,
            lastHeartbeatWallMs = wall,
            lastHeartbeatElapsedMs = elapsed,
            lastSavedAtMs = wall,
            childProfileIndex = session.childProfileIndex,
            androidPackageName = session.androidPackageName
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
        if (persisted.childProfileIndex < 0) {
            recordDailyPlaytimeUnlocked(
                seconds = computed.totalSeconds,
                timestampMs = persisted.lastHeartbeatWallMs.takeIf { it > 0L } ?: wall
            )
        }
        RecoveredSessionPlaytime(
            gameId = persisted.gameId,
            title = persisted.title,
            platformId = persisted.platformId,
            platformName = persisted.platformName,
            startedWallMs = persisted.startedWallMs,
            elapsedSeconds = computed.totalSeconds,
            wasClamped = computed.wasClamped,
            usedWallClockFallback = computed.usedWallClockFallback,
            childProfileIndex = persisted.childProfileIndex,
            androidPackageName = persisted.androidPackageName
        )
    }

    fun recordDailyPlaytime(seconds: Long, timestampMs: Long = wallClockMs()) = synchronized(lock) {
        if (!PlaytimePolicy.isRecordable(seconds)) return@synchronized
        recordDailyPlaytimeUnlocked(seconds, timestampMs)
    }

    fun loadDailyPlaytimeLedger(): Map<String, Long> = synchronized(lock) {
        readDailyLedgerUnlocked()
    }

    fun clearSession() = synchronized(lock) {
        deleteFilesUnlocked()
    }

    private fun recordDailyPlaytimeUnlocked(seconds: Long, timestampMs: Long) {
        val zone = ZoneId.systemDefault()
        val dateKey = Instant.ofEpochMilli(timestampMs).atZone(zone).toLocalDate().toString()
        val current = readDailyLedgerUnlocked().toMutableMap()
        current[dateKey] = (current[dateKey] ?: 0L) + seconds.coerceAtLeast(0L)
        // Prune entries older than 30 days to keep file compact
        val cutoffDate = Instant.ofEpochMilli(wallClockMs())
            .atZone(zone)
            .toLocalDate()
            .minusDays(30)
            .toString()
        val pruned = current.filterKeys { it >= cutoffDate }
        writeDailyLedgerUnlocked(pruned)
        _globalDailyPlaytimeFlow.value = pruned
    }

    private fun readDailyLedgerUnlocked(): Map<String, Long> {
        val file = dailyLedgerFile
        if (!file.exists() || !file.isFile) return emptyMap()
        return runCatching {
            val raw = file.readText()
            if (raw.isBlank()) emptyMap() else json.decodeFromString<Map<String, Long>>(raw)
        }.getOrDefault(emptyMap())
    }

    private fun writeDailyLedgerUnlocked(ledger: Map<String, Long>) {
        val file = dailyLedgerFile
        val parent = file.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }
        val tmp = File(parent, "${file.name}.tmp")
        val serialized = json.encodeToString(ledger)
        runCatching {
            tmp.writeText(serialized)
            if (!tmp.renameTo(file)) {
                file.writeText(serialized)
                tmp.delete()
            }
        }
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
        const val DAILY_PLAYTIME_FILE_NAME = "daily_playtime.json"
        private val DAY_SHORT_LABELS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

        private val _globalDailyPlaytimeFlow = MutableStateFlow<Map<String, Long>>(emptyMap())
        val globalDailyPlaytimeFlow: StateFlow<Map<String, Long>> = _globalDailyPlaytimeFlow.asStateFlow()

        fun computeCurrentWeekPlaytime(
            dailyLedger: Map<String, Long>,
            allGames: List<GameEntity>,
            nowMs: Long = System.currentTimeMillis()
        ): List<DayOfWeekPlaytimeBucket> {
            val zone = ZoneId.systemDefault()
            val today: LocalDate = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
            val monday: LocalDate = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

            // Backfill from GameEntity.lastPlayedAt for games played this week when ledger has no entry for that date
            val backfilledByDate = mutableMapOf<String, Long>()
            for (game in allGames) {
                val playedAt = game.lastPlayedAt ?: continue
                if (playedAt <= 0L || game.playtimeSeconds <= 0L) continue
                val playedDate = Instant.ofEpochMilli(playedAt).atZone(zone).toLocalDate()
                if (!playedDate.isBefore(monday) && !playedDate.isAfter(monday.plusDays(6))) {
                    val key = playedDate.toString()
                    backfilledByDate[key] = (backfilledByDate[key] ?: 0L) + game.playtimeSeconds
                }
            }

            return (0 until 7).map { offset ->
                val date = monday.plusDays(offset.toLong())
                val key = date.toString()
                val recorded = dailyLedger[key] ?: 0L
                val totalForDay = if (recorded > 0L) recorded else (backfilledByDate[key] ?: 0L)
                DayOfWeekPlaytimeBucket(
                    dayOfWeekIso = offset + 1,
                    shortLabel = DAY_SHORT_LABELS[offset],
                    dateIso = key,
                    playtimeSeconds = totalForDay,
                    isToday = date == today
                )
            }
        }
    }
}
