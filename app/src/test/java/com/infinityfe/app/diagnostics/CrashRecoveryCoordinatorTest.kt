package com.infinityfe.app.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CrashRecoveryCoordinatorTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `write and read snapshot preserves fields and redacts secrets`() {
        val dir = tempFolder.newFolder("crash_recovery")
        val storage = CrashSnapshotStorage(dir)
        val snapshot = CrashSnapshot(
            id = "ABCD1234",
            timestampMs = 1765300000000L,
            threadName = "main",
            exceptionClass = "java.lang.IllegalStateException",
            message = "Failed login at https://admin:supersecret@romm.local with token=my_secret_token",
            stackTrace = "at Foo.bar(Bearer abc.def.ghi)\nCaused by: enc:v1:ZmFrZWJsb2I=",
            appVersionName = "1.0.0",
            appVersionCode = 1L,
            buildType = "release",
            deviceManufacturer = "Google",
            deviceModel = "Pixel 9",
            androidRelease = "15",
            apiLevel = 35,
            supportedAbis = "arm64-v8a",
            processName = "com.infinityfe.app"
        )

        storage.writeSnapshot(snapshot)
        val loaded = storage.readLatestSnapshot()
        assertNotNull(loaded)
        loaded!!

        assertEquals("ABCD1234", loaded.id)
        assertEquals(1765300000000L, loaded.timestampMs)
        assertEquals("main", loaded.threadName)
        assertEquals("java.lang.IllegalStateException", loaded.exceptionClass)
        assertFalse(loaded.message.contains("supersecret"))
        assertFalse(loaded.message.contains("my_secret_token"))
        assertFalse(loaded.stackTrace.contains("abc.def.ghi"))
        assertFalse(loaded.stackTrace.contains("ZmFrZWJsb2I="))
        assertTrue(loaded.message.contains("[REDACTED]"))

        storage.clearLatestSnapshot()
        assertNull(storage.readLatestSnapshot())
    }

    @Test
    fun `loop guard suppresses rapid repeated crashes and recovery process`() {
        val dir = tempFolder.newFolder("loop_guard")
        val storage = CrashSnapshotStorage(dir)

        assertFalse(storage.shouldTriggerRecoveryUi(10_000L, "com.infinityfe.app:crash"))
        assertTrue(storage.shouldTriggerRecoveryUi(10_000L, "com.infinityfe.app"))
        assertFalse(storage.shouldTriggerRecoveryUi(11_500L, "com.infinityfe.app"))
        assertTrue(storage.shouldTriggerRecoveryUi(15_000L, "com.infinityfe.app"))
    }

    @Test
    fun `pending ui reset flag consumes exactly once`() {
        val dir = tempFolder.newFolder("ui_reset")
        val storage = CrashSnapshotStorage(dir)

        assertFalse(storage.consumePendingUiReset())
        storage.markPendingUiReset()
        assertTrue(storage.consumePendingUiReset())
        assertFalse(storage.consumePendingUiReset())
    }

    @Test
    fun `clear directory contents deletes nested cache files and counts freed bytes`() {
        val cache = tempFolder.newFolder("cache")
        val nested = File(cache, "coil_artwork_cache").apply { mkdirs() }
        val file1 = File(cache, "temp.bin").apply { writeBytes(ByteArray(256)) }
        val file2 = File(nested, "cover.png").apply { writeBytes(ByteArray(512)) }

        val freed = CrashSnapshotStorage.clearDirectoryContents(cache)

        assertEquals(768L, freed)
        assertTrue(cache.exists())
        assertFalse(file1.exists())
        assertFalse(file2.exists())
        assertFalse(nested.exists())
    }

    @Test
    fun `formatFullCrashReport outputs structured redacted summary`() {
        val snapshot = CrashSnapshot(
            id = "BEEF9999",
            timestampMs = 1765300000000L,
            threadName = "DefaultDispatcher-worker-1",
            exceptionClass = "kotlinx.serialization.SerializationException",
            message = "Serializer missing for DiagnosticLogEntry",
            stackTrace = "at com.infinityfe.app.AppContainer.<init>(Unknown Source)",
            appVersionName = "1.0.0",
            appVersionCode = 1L,
            buildType = "release",
            deviceManufacturer = "AYN",
            deviceModel = "Thor",
            androidRelease = "14",
            apiLevel = 34,
            supportedAbis = "arm64-v8a",
            processName = "com.infinityfe.app"
        )

        val report = CrashSnapshotStorage.formatFullCrashReport(
            snapshot = snapshot,
            diagnosticsLogExcerpt = "api_key=secretvalue123"
        )

        assertTrue(report.contains("Report ID      : BEEF9999"))
        assertTrue(report.contains("Exception      : kotlinx.serialization.SerializationException"))
        assertTrue(report.contains("Serializer missing for DiagnosticLogEntry"))
        assertTrue(report.contains("api_key=[REDACTED]"))
        assertFalse(report.contains("secretvalue123"))
    }
}
