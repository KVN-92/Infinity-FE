package com.infinityfe.app.diagnostics

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import com.infinityfe.app.BuildConfig
import com.infinityfe.app.CrashRecoveryActivity
import java.io.File
import java.io.StringReader
import java.io.StringWriter
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Properties
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.system.exitProcess

data class CrashSnapshot(
    val id: String,
    val timestampMs: Long,
    val threadName: String,
    val exceptionClass: String,
    val message: String,
    val stackTrace: String,
    val appVersionName: String,
    val appVersionCode: Long,
    val buildType: String,
    val deviceManufacturer: String,
    val deviceModel: String,
    val androidRelease: String,
    val apiLevel: Int,
    val supportedAbis: String,
    val processName: String
)

/**
 * Pure file-based storage for crash snapshots, loop-guard timestamps, and safe recovery flags.
 * Uses zero Room, DataStore, Keystore, or kotlinx.serialization dependencies so crash persistence
 * cannot fail even if primary app subsystems are corrupted or uninitialized.
 */
class CrashSnapshotStorage(
    private val crashDir: File
) {
    private val snapshotFile: File get() = File(crashDir, SNAPSHOT_FILE_NAME)
    private val loopGuardFile: File get() = File(crashDir, LOOP_GUARD_FILE_NAME)
    private val uiResetFlagFile: File get() = File(crashDir, UI_RESET_FLAG_FILE_NAME)

    fun writeSnapshot(snapshot: CrashSnapshot) {
        runCatching {
            if (!crashDir.exists()) crashDir.mkdirs()
            val props = Properties().apply {
                setProperty("id", snapshot.id)
                setProperty("timestampMs", snapshot.timestampMs.toString())
                setProperty("threadName", snapshot.threadName)
                setProperty("exceptionClass", snapshot.exceptionClass)
                setProperty("message", DiagnosticsLogStore.redactSecrets(snapshot.message).take(MAX_MESSAGE_CHARS))
                setProperty("stackTrace", DiagnosticsLogStore.redactSecrets(snapshot.stackTrace).take(MAX_STACK_CHARS))
                setProperty("appVersionName", snapshot.appVersionName)
                setProperty("appVersionCode", snapshot.appVersionCode.toString())
                setProperty("buildType", snapshot.buildType)
                setProperty("deviceManufacturer", snapshot.deviceManufacturer)
                setProperty("deviceModel", snapshot.deviceModel)
                setProperty("androidRelease", snapshot.androidRelease)
                setProperty("apiLevel", snapshot.apiLevel.toString())
                setProperty("supportedAbis", snapshot.supportedAbis)
                setProperty("processName", snapshot.processName)
            }
            val writer = StringWriter()
            props.store(writer, "Infinity Launcher Crash Snapshot")
            val serialized = writer.toString()
            val tempFile = File(crashDir, "$SNAPSHOT_FILE_NAME.tmp")
            tempFile.writeText(serialized, Charsets.UTF_8)
            if (!tempFile.renameTo(snapshotFile)) {
                snapshotFile.writeText(serialized, Charsets.UTF_8)
                tempFile.delete()
            }
        }
    }

    fun readLatestSnapshot(): CrashSnapshot? {
        return runCatching {
            if (!snapshotFile.exists() || !snapshotFile.isFile) return null
            val raw = snapshotFile.readText(Charsets.UTF_8)
            if (raw.isBlank()) return null
            val props = Properties().apply { load(StringReader(raw)) }
            CrashSnapshot(
                id = props.getProperty("id").orEmpty().ifBlank { "unknown" },
                timestampMs = props.getProperty("timestampMs")?.toLongOrNull() ?: 0L,
                threadName = props.getProperty("threadName").orEmpty().ifBlank { "unknown" },
                exceptionClass = props.getProperty("exceptionClass").orEmpty().ifBlank { "Throwable" },
                message = DiagnosticsLogStore.redactSecrets(props.getProperty("message").orEmpty()),
                stackTrace = DiagnosticsLogStore.redactSecrets(props.getProperty("stackTrace").orEmpty()),
                appVersionName = props.getProperty("appVersionName").orEmpty().ifBlank { "unknown" },
                appVersionCode = props.getProperty("appVersionCode")?.toLongOrNull() ?: 0L,
                buildType = props.getProperty("buildType").orEmpty().ifBlank { "unknown" },
                deviceManufacturer = props.getProperty("deviceManufacturer").orEmpty(),
                deviceModel = props.getProperty("deviceModel").orEmpty(),
                androidRelease = props.getProperty("androidRelease").orEmpty(),
                apiLevel = props.getProperty("apiLevel")?.toIntOrNull() ?: 0,
                supportedAbis = props.getProperty("supportedAbis").orEmpty(),
                processName = props.getProperty("processName").orEmpty()
            )
        }.getOrNull()
    }

    fun clearLatestSnapshot() {
        runCatching {
            if (snapshotFile.exists()) snapshotFile.delete()
            File(crashDir, "$SNAPSHOT_FILE_NAME.tmp").delete()
        }
    }

    fun shouldTriggerRecoveryUi(
        nowMs: Long,
        processName: String,
        minIntervalMs: Long = DEFAULT_LOOP_GUARD_WINDOW_MS
    ): Boolean {
        if (processName.endsWith(CRASH_PROCESS_SUFFIX)) return false
        val lastMs = runCatching {
            if (loopGuardFile.exists()) loopGuardFile.readText(Charsets.UTF_8).trim().toLongOrNull() else null
        }.getOrNull()
        if (lastMs != null && nowMs >= lastMs && (nowMs - lastMs) < minIntervalMs) {
            return false
        }
        runCatching {
            if (!crashDir.exists()) crashDir.mkdirs()
            loopGuardFile.writeText(nowMs.toString(), Charsets.UTF_8)
        }
        return true
    }

    fun markPendingUiReset() {
        runCatching {
            if (!crashDir.exists()) crashDir.mkdirs()
            uiResetFlagFile.writeText("1", Charsets.UTF_8)
        }
    }

    fun consumePendingUiReset(): Boolean {
        return runCatching {
            if (!uiResetFlagFile.exists()) return false
            val present = uiResetFlagFile.readText(Charsets.UTF_8).isNotBlank()
            uiResetFlagFile.delete()
            present
        }.getOrDefault(false)
    }

    companion object {
        const val CRASH_PROCESS_SUFFIX = ":crash"
        const val DEFAULT_LOOP_GUARD_WINDOW_MS = 3500L
        private const val SNAPSHOT_FILE_NAME = "latest_crash.properties"
        private const val LOOP_GUARD_FILE_NAME = "last_recovery_launch.txt"
        private const val UI_RESET_FLAG_FILE_NAME = "pending_ui_reset.flag"
        private const val MAX_MESSAGE_CHARS = 512
        private const val MAX_STACK_CHARS = 8192

        fun clearDirectoryContents(dir: File?): Long {
            if (dir == null || !dir.exists() || !dir.isDirectory) return 0L
            var freedBytes = 0L
            dir.listFiles()?.forEach { child ->
                freedBytes += deleteRecursivelyCountingBytes(child)
            }
            return freedBytes
        }

        private fun deleteRecursivelyCountingBytes(file: File): Long {
            var bytes = 0L
            if (file.isDirectory) {
                file.listFiles()?.forEach { child ->
                    bytes += deleteRecursivelyCountingBytes(child)
                }
            } else {
                bytes += file.length().coerceAtLeast(0L)
            }
            runCatching { file.delete() }
            return bytes
        }

        fun formatFullCrashReport(
            snapshot: CrashSnapshot,
            diagnosticsLogExcerpt: String? = null
        ): String {
            val timestamp = runCatching {
                DateTimeFormatter.ISO_OFFSET_DATE_TIME
                    .withZone(ZoneOffset.UTC)
                    .format(Instant.ofEpochMilli(snapshot.timestampMs))
            }.getOrDefault(snapshot.timestampMs.toString())

            return buildString {
                appendLine("Infinity Launcher Crash Report")
                appendLine("============================================================")
                appendLine("Report ID      : ${snapshot.id}")
                appendLine("Timestamp (UTC): $timestamp")
                appendLine("App Version    : ${snapshot.appVersionName} (${snapshot.appVersionCode}) [${snapshot.buildType}]")
                appendLine("Device         : ${snapshot.deviceManufacturer} ${snapshot.deviceModel}".trim())
                appendLine("Android        : ${snapshot.androidRelease} (API ${snapshot.apiLevel})")
                appendLine("ABIs           : ${snapshot.supportedAbis.ifBlank { "unknown" }}")
                appendLine("Process        : ${snapshot.processName.ifBlank { "main" }}")
                appendLine("Thread         : ${snapshot.threadName}")
                appendLine("Exception      : ${snapshot.exceptionClass}")
                if (snapshot.message.isNotBlank()) {
                    appendLine("Message        : ${DiagnosticsLogStore.redactSecrets(snapshot.message)}")
                }
                appendLine()
                appendLine("--- Stack Trace (Redacted) ---")
                appendLine(
                    DiagnosticsLogStore.redactSecrets(snapshot.stackTrace)
                        .ifBlank { "(No stack trace captured)" }
                )
                if (!diagnosticsLogExcerpt.isNullOrBlank()) {
                    appendLine()
                    appendLine("--- Recent Diagnostics Log ---")
                    appendLine(DiagnosticsLogStore.redactSecrets(diagnosticsLogExcerpt))
                }
            }
        }
    }
}

object CrashRecoveryCoordinator {

    private val installed = AtomicBoolean(false)
    private val handlingException = AtomicBoolean(false)

    @Volatile
    private var previousHandler: Thread.UncaughtExceptionHandler? = null

    @Volatile
    private var attachedLogStore: DiagnosticsLogStore? = null

    fun currentProcessName(context: Context): String {
        return runCatching { Application.getProcessName() }.getOrNull()
            ?: runCatching { context.packageName }.getOrDefault("")
    }

    fun isCrashRecoveryProcess(context: Context): Boolean =
        currentProcessName(context).endsWith(CrashSnapshotStorage.CRASH_PROCESS_SUFFIX)

    fun storage(context: Context): CrashSnapshotStorage {
        val dir = File(context.applicationContext.filesDir, "crash_recovery")
        return CrashSnapshotStorage(dir)
    }

    fun attachDiagnosticsStore(store: DiagnosticsLogStore?) {
        attachedLogStore = store
    }

    fun installEarlyHandler(context: Context) {
        val appContext = context.applicationContext
        if (isCrashRecoveryProcess(appContext)) return
        if (!installed.compareAndSet(false, true)) return

        previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            if (!handlingException.compareAndSet(false, true)) {
                previousHandler?.uncaughtException(thread, throwable)
                return@setDefaultUncaughtExceptionHandler
            }
            try {
                val snapshot = captureSnapshot(
                    context = appContext,
                    threadName = thread.name,
                    throwable = throwable
                )
                val store = attachedLogStore
                if (store != null) {
                    runCatching {
                        store.error(
                            category = LogCategory.CRASH,
                            tag = "UncaughtException",
                            message = "Uncaught ${snapshot.exceptionClass} on '${snapshot.threadName}': ${snapshot.message.ifBlank { "no message" }}",
                            details = snapshot.stackTrace
                        )
                    }
                }
                val processName = currentProcessName(appContext)
                if (storage(appContext).shouldTriggerRecoveryUi(System.currentTimeMillis(), processName)) {
                    launchCrashRecoveryActivity(appContext)
                    Process.killProcess(Process.myPid())
                    exitProcess(10)
                }
            } catch (_: Throwable) {
                // Fall back to default uncaught exception handler if capture fails.
            } finally {
                handlingException.set(false)
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    fun recordStartupFailureAndRedirect(activity: Activity, throwable: Throwable): Boolean {
        val appContext = activity.applicationContext
        val snapshot = captureSnapshot(
            context = appContext,
            threadName = Thread.currentThread().name,
            throwable = throwable
        )
        runCatching {
            val store = DiagnosticsLogStore(appContext)
            store.error(
                category = LogCategory.CRASH,
                tag = "StartupFailure",
                message = "Startup ${snapshot.exceptionClass}: ${snapshot.message.ifBlank { "no message" }}",
                details = snapshot.stackTrace
            )
        }
        return if (storage(appContext).shouldTriggerRecoveryUi(System.currentTimeMillis(), currentProcessName(appContext))) {
            launchCrashRecoveryActivity(appContext)
            activity.finish()
            true
        } else {
            false
        }
    }

    fun captureSnapshot(
        context: Context,
        threadName: String,
        throwable: Throwable
    ): CrashSnapshot {
        val appContext = context.applicationContext
        val snapshot = CrashSnapshot(
            id = UUID.randomUUID().toString().take(8).uppercase(),
            timestampMs = System.currentTimeMillis(),
            threadName = threadName.ifBlank { "unknown" },
            exceptionClass = throwable::class.java.name,
            message = DiagnosticsLogStore.redactSecrets(throwable.message.orEmpty()),
            stackTrace = DiagnosticsLogStore.redactSecrets(throwable.stackTraceToString()),
            appVersionName = BuildConfig.VERSION_NAME,
            appVersionCode = BuildConfig.VERSION_CODE.toLong(),
            buildType = BuildConfig.BUILD_TYPE,
            deviceManufacturer = Build.MANUFACTURER.orEmpty(),
            deviceModel = Build.MODEL.orEmpty(),
            androidRelease = Build.VERSION.RELEASE.orEmpty(),
            apiLevel = Build.VERSION.SDK_INT,
            supportedAbis = Build.SUPPORTED_ABIS.joinToString(", "),
            processName = currentProcessName(appContext)
        )
        storage(appContext).writeSnapshot(snapshot)
        return snapshot
    }

    fun loadLatestSnapshot(context: Context): CrashSnapshot? =
        storage(context).readLatestSnapshot()

    fun clearTemporaryCaches(context: Context): Long {
        val appContext = context.applicationContext
        val internalFreed = CrashSnapshotStorage.clearDirectoryContents(appContext.cacheDir)
        val externalFreed = CrashSnapshotStorage.clearDirectoryContents(appContext.externalCacheDir)
        return internalFreed + externalFreed
    }

    fun markPendingUiReset(context: Context) {
        storage(context).markPendingUiReset()
    }

    fun consumePendingUiReset(context: Context): Boolean =
        storage(context).consumePendingUiReset()

    fun buildExportText(context: Context, snapshot: CrashSnapshot): String {
        val logExcerpt = runCatching {
            val diagFile = File(File(context.applicationContext.filesDir, "diagnostics"), "infinity_diagnostics.json")
            if (!diagFile.exists()) return@runCatching null
            DiagnosticsLogStore(context.applicationContext).exportPlainText()
        }.getOrNull()
        return CrashSnapshotStorage.formatFullCrashReport(snapshot, logExcerpt)
    }

    private fun launchCrashRecoveryActivity(context: Context) {
        val intent = Intent(context, CrashRecoveryActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        }
        context.startActivity(intent)
    }
}
