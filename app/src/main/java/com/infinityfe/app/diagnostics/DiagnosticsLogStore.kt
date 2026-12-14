package com.infinityfe.app.diagnostics

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

@Serializable
enum class LogLevel {
    INFO,
    WARN,
    ERROR
}

@Serializable
enum class LogCategory(val displayName: String) {
    CRASH("Crash"),
    LAUNCH("Launch"),
    SCAN("Scanner"),
    SCRAPER("Scraper"),
    ROMM("RomM"),
    RETROACHIEVEMENTS("RetroAchievements"),
    DOWNLOAD("Downloads"),
    BACKUP("Backup"),
    SECURITY("Security"),
    SYSTEM("System")
}

@Serializable
data class DiagnosticLogEntry(
    val id: String,
    val timestampMs: Long,
    val level: LogLevel,
    val category: LogCategory,
    val tag: String,
    val message: String,
    val details: String = ""
)

class DiagnosticsLogStore(
    private val storageFile: File,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    constructor(context: Context, maxEntries: Int = DEFAULT_MAX_ENTRIES) : this(
        storageFile = File(File(context.applicationContext.filesDir, "diagnostics"), LOG_FILE_NAME),
        maxEntries = maxEntries
    )

    private val lock = Any()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    private val _entries = MutableStateFlow(loadFromDisk())
    val entries: StateFlow<List<DiagnosticLogEntry>> = _entries.asStateFlow()

    @Volatile
    private var crashHandlerInstalled = false

    fun record(
        level: LogLevel,
        category: LogCategory,
        tag: String,
        message: String,
        details: String = ""
    ) {
        val sanitizedMessage = redactSecrets(message).take(MAX_MESSAGE_CHARS)
        val sanitizedDetails = redactSecrets(details).take(MAX_DETAILS_CHARS)
        val entry = DiagnosticLogEntry(
            id = UUID.randomUUID().toString(),
            timestampMs = clock(),
            level = level,
            category = category,
            tag = tag.take(64),
            message = sanitizedMessage,
            details = sanitizedDetails
        )
        synchronized(lock) {
            val updated = (listOf(entry) + _entries.value).take(maxEntries)
            _entries.value = updated
            persistToDisk(updated)
        }
    }

    fun info(category: LogCategory, tag: String, message: String, details: String = "") {
        record(LogLevel.INFO, category, tag, message, details)
    }

    fun warn(category: LogCategory, tag: String, message: String, details: String = "") {
        record(LogLevel.WARN, category, tag, message, details)
    }

    fun error(category: LogCategory, tag: String, message: String, details: String = "") {
        record(LogLevel.ERROR, category, tag, message, details)
    }

    fun clear() {
        synchronized(lock) {
            _entries.value = emptyList()
            runCatching {
                if (storageFile.exists()) {
                    storageFile.delete()
                }
            }
        }
    }

    fun exportPlainText(categoryFilter: LogCategory? = null): String {
        val snapshot = _entries.value.let { list ->
            if (categoryFilter == null) list else list.filter { it.category == categoryFilter }
        }
        if (snapshot.isEmpty()) {
            return "Infinity Launcher Diagnostics Log (empty)\n"
        }
        val sb = StringBuilder()
        sb.appendLine("Infinity Launcher Diagnostics Log (${snapshot.size} entries)")
        sb.appendLine("============================================================")
        snapshot.forEach { entry ->
            val ts = ISO_FORMATTER.format(Instant.ofEpochMilli(entry.timestampMs))
            sb.appendLine("[$ts] [${entry.level}] [${entry.category.displayName}] [${entry.tag}] ${entry.message}")
            if (entry.details.isNotBlank()) {
                sb.appendLine("  details: ${entry.details}")
            }
        }
        return sb.toString()
    }

    fun installCrashHandler() {
        synchronized(lock) {
            if (crashHandlerInstalled) return
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching {
                    val stack = throwable.stackTraceToString().take(MAX_DETAILS_CHARS)
                    record(
                        level = LogLevel.ERROR,
                        category = LogCategory.CRASH,
                        tag = "UncaughtException",
                        message = "Uncaught ${throwable::class.java.simpleName} on thread '${thread.name}': ${throwable.message ?: "no message"}",
                        details = stack
                    )
                }
                previous?.uncaughtException(thread, throwable)
            }
            crashHandlerInstalled = true
        }
    }

    private fun loadFromDisk(): List<DiagnosticLogEntry> {
        return synchronized(lock) {
            runCatching {
                if (!storageFile.exists()) return@runCatching emptyList()
                val raw = storageFile.readText()
                if (raw.isBlank()) return@runCatching emptyList()
                json.decodeFromString<List<DiagnosticLogEntry>>(raw).take(maxEntries)
            }.getOrDefault(emptyList())
        }
    }

    private fun persistToDisk(list: List<DiagnosticLogEntry>) {
        runCatching {
            storageFile.parentFile?.mkdirs()
            val tempFile = File(storageFile.parentFile, "${storageFile.name}.tmp")
            tempFile.writeText(json.encodeToString(list))
            if (!tempFile.renameTo(storageFile)) {
                storageFile.writeText(tempFile.readText())
                tempFile.delete()
            }
        }
    }

    companion object {
        const val DEFAULT_MAX_ENTRIES = 250
        private const val LOG_FILE_NAME = "infinity_diagnostics.json"
        private const val MAX_MESSAGE_CHARS = 512
        private const val MAX_DETAILS_CHARS = 4000

        private val ISO_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME.withZone(ZoneOffset.UTC)

        private val ENC_PREFIX_REGEX = Regex("""enc:v1:[A-Za-z0-9+/=_-]+""")
        private val URL_CREDS_REGEX = Regex("""(https?://[^:/@\s]+:)([^@/\s]+)(@)""", RegexOption.IGNORE_CASE)
        private val AUTH_HEADER_REGEX = Regex("""(?i)\b(Bearer|Basic)\s+[A-Za-z0-9\-._~+/]+=*""")
        private val KEY_VALUE_SECRET_REGEX = Regex(
            """(?i)(\b(?:password|passwd|devpassword|token|access_token|refresh_token|api_key|apikey|raWebApiKey|steamGridDbApiKey|rommPassword|rommApiToken|rommAccessToken|rommRefreshToken|screenScraperPassword)\b\s*[:=]\s*)(?:"([^"]*)"|'([^']*)'|([^\s,&;]+))"""
        )
        private val JSON_SECRET_REGEX = Regex(
            """(?i)("(?:password|devpassword|token|access_token|refresh_token|api_key|apikey|secret)"\s*:\s*")([^"]*)(")"""
        )

        fun redactSecrets(input: String): String {
            if (input.isEmpty()) return input
            var out = ENC_PREFIX_REGEX.replace(input, "enc:v1:[REDACTED]")
            out = URL_CREDS_REGEX.replace(out) { m -> "${m.groupValues[1]}[REDACTED]${m.groupValues[3]}" }
            out = AUTH_HEADER_REGEX.replace(out) { m -> "${m.groupValues[1]} [REDACTED]" }
            out = JSON_SECRET_REGEX.replace(out) { m -> "${m.groupValues[1]}[REDACTED]${m.groupValues[3]}" }
            out = KEY_VALUE_SECRET_REGEX.replace(out) { m ->
                val prefix = m.groupValues[1]
                when {
                    m.groupValues[2].isNotEmpty() || input.contains("${prefix}\"") -> "$prefix\"[REDACTED]\""
                    m.groupValues[3].isNotEmpty() || input.contains("${prefix}'") -> "$prefix'[REDACTED]'"
                    else -> "$prefix[REDACTED]"
                }
            }
            return out
        }
    }
}
