package com.infinityfe.app.session

import android.content.Context
import com.infinityfe.app.data.prefs.MAX_CHILD_PROFILES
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
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

@Serializable
data class ChildGameStatRecord(
    val gameId: Long,
    val title: String,
    val platformId: String,
    val platformName: String,
    val totalSeconds: Long = 0L,
    val launchCount: Int = 0,
    val lastPlayedEpochMs: Long = 0L
)

@Serializable
data class ChildAppStatRecord(
    val packageName: String,
    val appLabel: String,
    val totalSeconds: Long = 0L,
    val launchCount: Int = 0,
    val lastPlayedEpochMs: Long = 0L
)

@Serializable
data class ChildSessionEntry(
    val title: String,
    val subtitle: String,
    val isAndroidApp: Boolean = false,
    val startedAtEpochMs: Long,
    val durationSeconds: Long
)

@Serializable
data class ChildProfileActivityRecord(
    val profileIndex: Int,
    val totalPlaytimeSeconds: Long = 0L,
    val totalSessionCount: Int = 0,
    val dailySecondsByIsoDate: Map<String, Long> = emptyMap(),
    val gameStats: Map<Long, ChildGameStatRecord> = emptyMap(),
    val appStats: Map<String, ChildAppStatRecord> = emptyMap(),
    val recentSessions: List<ChildSessionEntry> = emptyList()
)

@Serializable
data class ChildActivityLedger(
    val profiles: Map<Int, ChildProfileActivityRecord> = emptyMap()
) {
    fun recordFor(profileIndex: Int): ChildProfileActivityRecord =
        profiles[profileIndex] ?: ChildProfileActivityRecord(profileIndex = profileIndex)
}

data class ChildConsoleStatSummary(
    val platformId: String,
    val platformName: String,
    val totalSeconds: Long,
    val launchCount: Int
)

data class ChildProfileStatsSummary(
    val profileIndex: Int,
    val todayPlayedSeconds: Long,
    val todayLimitSeconds: Long,
    val weekTotalSeconds: Long,
    val weekBuckets: List<DayOfWeekPlaytimeBucket>,
    val allTimeSeconds: Long,
    val allTimeSessions: Int,
    val totalAndroidAppSeconds: Long,
    val topGames: List<ChildGameStatRecord>,
    val topConsoles: List<ChildConsoleStatSummary>,
    val topAndroidApps: List<ChildAppStatRecord>,
    val recentSessions: List<ChildSessionEntry>
) {
    val hasAnyActivity: Boolean
        get() = allTimeSeconds > 0L || allTimeSessions > 0 || recentSessions.isNotEmpty()
}

/**
 * Isolated per-child playtime & session activity ledger stored in private app files
 * (`session/child_playtime_stats_v1.json`) so Child Mode sessions never mutate or skew
 * the Parent's personal game playtime, launch counts, or `Currently Playing` backlog.
 */
class ChildActivityStatsStore(
    private val storageFile: File,
    private val wallClockMs: () -> Long = { System.currentTimeMillis() }
) {
    constructor(context: Context) : this(
        storageFile = File(
            File(context.applicationContext.filesDir, "session"),
            LEDGER_FILE_NAME
        )
    )

    private val lock = Any()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _ledgerFlow = MutableStateFlow(ChildActivityLedger())
    val ledgerFlow: StateFlow<ChildActivityLedger> = _ledgerFlow.asStateFlow()

    init {
        synchronized(lock) {
            _ledgerFlow.value = readUnlocked()
        }
    }

    fun recordChildGameSession(
        profileIndex: Int,
        gameId: Long,
        title: String,
        platformId: String,
        platformName: String,
        elapsedSeconds: Long,
        startedAtEpochMs: Long = wallClockMs() - elapsedSeconds.coerceAtLeast(0L) * 1000L,
        endedAtEpochMs: Long = wallClockMs()
    ) = synchronized(lock) {
        if (profileIndex !in 0 until MAX_CHILD_PROFILES) return@synchronized
        val cleanSecs = elapsedSeconds.coerceAtLeast(0L)
        if (!PlaytimePolicy.isRecordable(cleanSecs)) return@synchronized

        val currentLedger = readUnlocked()
        val existing = currentLedger.recordFor(profileIndex)
        val zone = ZoneId.systemDefault()
        val dateKey = Instant.ofEpochMilli(endedAtEpochMs).atZone(zone).toLocalDate().toString()
        val cutoffKey = Instant.ofEpochMilli(wallClockMs())
            .atZone(zone)
            .toLocalDate()
            .minusDays(MAX_DAILY_RETENTION_DAYS)
            .toString()

        val nextDaily = existing.dailySecondsByIsoDate.toMutableMap().apply {
            this[dateKey] = (this[dateKey] ?: 0L) + cleanSecs
        }.filterKeys { it >= cutoffKey }

        val prevGame = existing.gameStats[gameId]
        val nextGameRecord = ChildGameStatRecord(
            gameId = gameId,
            title = title,
            platformId = platformId,
            platformName = platformName.ifBlank { platformId.uppercase() },
            totalSeconds = (prevGame?.totalSeconds ?: 0L) + cleanSecs,
            launchCount = (prevGame?.launchCount ?: 0) + 1,
            lastPlayedEpochMs = endedAtEpochMs
        )
        val nextGames = existing.gameStats.toMutableMap().apply {
            this[gameId] = nextGameRecord
        }

        val sessionEntry = ChildSessionEntry(
            title = title,
            subtitle = platformName.ifBlank { platformId.uppercase() },
            isAndroidApp = false,
            startedAtEpochMs = startedAtEpochMs.coerceAtLeast(0L),
            durationSeconds = cleanSecs
        )
        val nextRecent = (listOf(sessionEntry) + existing.recentSessions)
            .take(MAX_RECENT_SESSIONS)

        val updatedRecord = existing.copy(
            totalPlaytimeSeconds = existing.totalPlaytimeSeconds + cleanSecs,
            totalSessionCount = existing.totalSessionCount + 1,
            dailySecondsByIsoDate = nextDaily,
            gameStats = nextGames,
            recentSessions = nextRecent
        )
        val updatedLedger = currentLedger.copy(
            profiles = currentLedger.profiles + (profileIndex to updatedRecord)
        )
        writeAtomicUnlocked(updatedLedger)
        _ledgerFlow.value = updatedLedger
    }

    fun recordChildAndroidAppSession(
        profileIndex: Int,
        packageName: String,
        appLabel: String,
        elapsedSeconds: Long,
        startedAtEpochMs: Long = wallClockMs() - elapsedSeconds.coerceAtLeast(0L) * 1000L,
        endedAtEpochMs: Long = wallClockMs()
    ) = synchronized(lock) {
        if (profileIndex !in 0 until MAX_CHILD_PROFILES || packageName.isBlank()) return@synchronized
        val cleanSecs = elapsedSeconds.coerceAtLeast(0L)
        if (!PlaytimePolicy.isRecordable(cleanSecs)) return@synchronized

        val currentLedger = readUnlocked()
        val existing = currentLedger.recordFor(profileIndex)
        val zone = ZoneId.systemDefault()
        val dateKey = Instant.ofEpochMilli(endedAtEpochMs).atZone(zone).toLocalDate().toString()
        val cutoffKey = Instant.ofEpochMilli(wallClockMs())
            .atZone(zone)
            .toLocalDate()
            .minusDays(MAX_DAILY_RETENTION_DAYS)
            .toString()

        val nextDaily = existing.dailySecondsByIsoDate.toMutableMap().apply {
            this[dateKey] = (this[dateKey] ?: 0L) + cleanSecs
        }.filterKeys { it >= cutoffKey }

        val prevApp = existing.appStats[packageName]
        val resolvedLabel = appLabel.ifBlank { prevApp?.appLabel ?: packageName }
        val nextAppRecord = ChildAppStatRecord(
            packageName = packageName,
            appLabel = resolvedLabel,
            totalSeconds = (prevApp?.totalSeconds ?: 0L) + cleanSecs,
            launchCount = (prevApp?.launchCount ?: 0) + 1,
            lastPlayedEpochMs = endedAtEpochMs
        )
        val nextApps = existing.appStats.toMutableMap().apply {
            this[packageName] = nextAppRecord
        }

        val sessionEntry = ChildSessionEntry(
            title = resolvedLabel,
            subtitle = "Android App",
            isAndroidApp = true,
            startedAtEpochMs = startedAtEpochMs.coerceAtLeast(0L),
            durationSeconds = cleanSecs
        )
        val nextRecent = (listOf(sessionEntry) + existing.recentSessions)
            .take(MAX_RECENT_SESSIONS)

        val updatedRecord = existing.copy(
            totalPlaytimeSeconds = existing.totalPlaytimeSeconds + cleanSecs,
            totalSessionCount = existing.totalSessionCount + 1,
            dailySecondsByIsoDate = nextDaily,
            appStats = nextApps,
            recentSessions = nextRecent
        )
        val updatedLedger = currentLedger.copy(
            profiles = currentLedger.profiles + (profileIndex to updatedRecord)
        )
        writeAtomicUnlocked(updatedLedger)
        _ledgerFlow.value = updatedLedger
    }

    fun resetProfileStats(profileIndex: Int) = synchronized(lock) {
        if (profileIndex !in 0 until MAX_CHILD_PROFILES) return@synchronized
        val currentLedger = readUnlocked()
        val updatedLedger = currentLedger.copy(
            profiles = currentLedger.profiles - profileIndex
        )
        writeAtomicUnlocked(updatedLedger)
        _ledgerFlow.value = updatedLedger
    }

    private fun readUnlocked(): ChildActivityLedger {
        if (!storageFile.exists() || !storageFile.isFile) return ChildActivityLedger()
        return runCatching {
            val raw = storageFile.readText()
            if (raw.isBlank()) ChildActivityLedger()
            else json.decodeFromString<ChildActivityLedger>(raw)
        }.getOrDefault(ChildActivityLedger())
    }

    private fun writeAtomicUnlocked(ledger: ChildActivityLedger) {
        val parent = storageFile.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }
        val tmp = File(parent, "${storageFile.name}.tmp")
        val serialized = json.encodeToString(ledger)
        runCatching {
            tmp.writeText(serialized)
            if (!tmp.renameTo(storageFile)) {
                storageFile.writeText(serialized)
                tmp.delete()
            }
        }
    }

    companion object {
        const val LEDGER_FILE_NAME = "child_playtime_stats_v1.json"
        const val MAX_RECENT_SESSIONS = 25
        private const val MAX_DAILY_RETENTION_DAYS = 60L
        private val DAY_SHORT_LABELS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        private val SESSION_TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d • h:mm a")

        fun buildProfileStatsSummary(
            ledger: ChildActivityLedger,
            profileIndex: Int,
            dailyLimitMinutes: Int,
            nowMs: Long = System.currentTimeMillis()
        ): ChildProfileStatsSummary {
            val record = ledger.recordFor(profileIndex)
            val zone = ZoneId.systemDefault()
            val today: LocalDate = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
            val todayKey = today.toString()
            val monday: LocalDate = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

            val weekBuckets = (0 until 7).map { offset ->
                val date = monday.plusDays(offset.toLong())
                val key = date.toString()
                DayOfWeekPlaytimeBucket(
                    dayOfWeekIso = offset + 1,
                    shortLabel = DAY_SHORT_LABELS[offset],
                    dateIso = key,
                    playtimeSeconds = record.dailySecondsByIsoDate[key] ?: 0L,
                    isToday = date == today
                )
            }
            val weekTotal = weekBuckets.sumOf { it.playtimeSeconds }
            val topGames = record.gameStats.values
                .sortedWith(
                    compareByDescending<ChildGameStatRecord> { it.totalSeconds }
                        .thenByDescending { it.launchCount }
                        .thenBy { it.title }
                )
                .take(5)

            val consoleAgg = LinkedHashMap<String, ChildConsoleStatSummary>()
            for (g in record.gameStats.values) {
                val prev = consoleAgg[g.platformId]
                consoleAgg[g.platformId] = ChildConsoleStatSummary(
                    platformId = g.platformId,
                    platformName = g.platformName.ifBlank { g.platformId.uppercase() },
                    totalSeconds = (prev?.totalSeconds ?: 0L) + g.totalSeconds,
                    launchCount = (prev?.launchCount ?: 0) + g.launchCount
                )
            }
            val topConsoles = consoleAgg.values
                .sortedByDescending { it.totalSeconds }
                .take(4)

            val topApps = record.appStats.values
                .sortedWith(
                    compareByDescending<ChildAppStatRecord> { it.totalSeconds }
                        .thenByDescending { it.launchCount }
                        .thenBy { it.appLabel }
                )
                .take(4)

            val totalAppSecs = record.appStats.values.sumOf { it.totalSeconds }

            return ChildProfileStatsSummary(
                profileIndex = profileIndex,
                todayPlayedSeconds = record.dailySecondsByIsoDate[todayKey] ?: 0L,
                todayLimitSeconds = if (dailyLimitMinutes > 0) dailyLimitMinutes * 60L else 0L,
                weekTotalSeconds = weekTotal,
                weekBuckets = weekBuckets,
                allTimeSeconds = record.totalPlaytimeSeconds,
                allTimeSessions = record.totalSessionCount,
                totalAndroidAppSeconds = totalAppSecs,
                topGames = topGames,
                topConsoles = topConsoles,
                topAndroidApps = topApps,
                recentSessions = record.recentSessions.take(10)
            )
        }

        fun formatChildDuration(seconds: Long): String {
            val clean = seconds.coerceAtLeast(0L)
            val hours = clean / 3600L
            val mins = (clean % 3600L) / 60L
            val secs = clean % 60L
            return when {
                hours > 0L -> "${hours}h ${mins}m"
                mins > 0L -> "${mins}m"
                clean > 0L -> "${secs}s"
                else -> "0m"
            }
        }

        fun formatSessionTimestamp(epochMs: Long): String {
            if (epochMs <= 0L) return "Recently"
            return runCatching {
                Instant.ofEpochMilli(epochMs)
                    .atZone(ZoneId.systemDefault())
                    .format(SESSION_TIME_FMT)
            }.getOrDefault("Recently")
        }
    }
}
