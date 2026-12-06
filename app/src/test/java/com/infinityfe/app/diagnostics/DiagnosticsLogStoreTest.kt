package com.infinityfe.app.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class DiagnosticsLogStoreTest {

    @Test
    fun `record persists newest-first, enforces maxEntries cap, and reloads cleanly`() {
        val tempDir = Files.createTempDirectory("diag_test").toFile()
        try {
            val file = File(tempDir, "infinity_diagnostics.json")
            var fakeClock = 1000L
            val store = DiagnosticsLogStore(storageFile = file, maxEntries = 3, clock = { fakeClock++ })

            store.info(LogCategory.SCAN, "RomScan", "First event")
            store.warn(LogCategory.ROMM, "RommAuth", "Second event")
            store.error(LogCategory.LAUNCH, "EmulatorLaunch", "Third event")
            store.info(LogCategory.BACKUP, "BackupExport", "Fourth event")

            assertEquals(3, store.entries.value.size)
            assertEquals("Fourth event", store.entries.value[0].message)
            assertEquals("Second event", store.entries.value[2].message)

            val reloaded = DiagnosticsLogStore(storageFile = file, maxEntries = 3)
            assertEquals(3, reloaded.entries.value.size)
            assertEquals("Fourth event", reloaded.entries.value[0].message)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `redactSecrets strips tokens, passwords, encrypted blobs, and embedded URL credentials`() {
        val raw = "Failed connecting https://admin:hunter2@romm.local with Bearer abc.def.ghi " +
            "raWebApiKey=secret_ra_123 enc:v1:ciphertextblob {\"password\":\"topsecret\"}"
        val scrubbed = DiagnosticsLogStore.redactSecrets(raw)

        assertFalse(scrubbed.contains("hunter2"))
        assertFalse(scrubbed.contains("abc.def.ghi"))
        assertFalse(scrubbed.contains("secret_ra_123"))
        assertFalse(scrubbed.contains("ciphertextblob"))
        assertFalse(scrubbed.contains("topsecret"))
        assertTrue(scrubbed.contains("admin:[REDACTED]@romm.local"))
        assertTrue(scrubbed.contains("Bearer [REDACTED]"))
        assertTrue(scrubbed.contains("enc:v1:[REDACTED]"))
    }

    @Test
    fun `exportPlainText filters by category and clear deletes stored file`() {
        val tempDir = Files.createTempDirectory("diag_clear").toFile()
        try {
            val file = File(tempDir, "infinity_diagnostics.json")
            val store = DiagnosticsLogStore(storageFile = file)
            store.info(LogCategory.LAUNCH, "EmulatorLaunch", "Launched Mario", "pkg=org.dolphin")
            store.error(LogCategory.CRASH, "UncaughtException", "Boom")

            val crashOnly = store.exportPlainText(LogCategory.CRASH)
            assertTrue(crashOnly.contains("Boom"))
            assertFalse(crashOnly.contains("Launched Mario"))

            store.clear()
            assertTrue(store.entries.value.isEmpty())
            assertFalse(file.exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
