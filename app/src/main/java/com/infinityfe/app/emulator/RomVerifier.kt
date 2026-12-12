package com.infinityfe.app.emulator

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.infinityfe.app.data.db.GameEntity
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.CRC32

enum class RomAccessStatus(val label: String) {
    ACCESSIBLE("Verified Readable"),
    MISSING("Missing File"),
    UNREADABLE("Permission Denied"),
    EMPTY("Empty File")
}

data class RomChecksums(
    val crc32: String,
    val md5: String,
    val sha1: String,
    val byteCount: Long = 0L
)

data class RomVerificationReport(
    val status: RomAccessStatus,
    val sourceLabel: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val message: String,
    val checksums: RomChecksums? = null,
    val raHashStatus: RaRomHashStatus? = null
) {
    val isAccessible: Boolean
        get() = status == RomAccessStatus.ACCESSIBLE
}

object RomVerifier {

    private const val STREAM_BUFFER_SIZE = 64 * 1024

    fun computeChecksums(inputStream: InputStream): RomChecksums {
        val crc = CRC32()
        val md5 = MessageDigest.getInstance("MD5")
        val sha1 = MessageDigest.getInstance("SHA-1")
        val buffer = ByteArray(STREAM_BUFFER_SIZE)
        var totalBytes = 0L

        while (true) {
            val read = inputStream.read(buffer)
            if (read <= 0) {
                if (read < 0) break
                continue
            }
            crc.update(buffer, 0, read)
            md5.update(buffer, 0, read)
            sha1.update(buffer, 0, read)
            totalBytes += read
        }

        return RomChecksums(
            crc32 = "%08X".format(crc.value),
            md5 = md5.digest().toHexLower(),
            sha1 = sha1.digest().toHexLower(),
            byteCount = totalBytes
        )
    }

    fun checkFileAccess(file: File): RomVerificationReport {
        val path = file.absolutePath
        if (!file.exists()) {
            return RomVerificationReport(
                status = RomAccessStatus.MISSING,
                sourceLabel = path,
                sizeBytes = 0L,
                lastModifiedMs = 0L,
                message = "ROM file not found at $path."
            )
        }
        if (!file.isFile) {
            return RomVerificationReport(
                status = RomAccessStatus.UNREADABLE,
                sourceLabel = path,
                sizeBytes = 0L,
                lastModifiedMs = file.lastModified(),
                message = "ROM path points to a directory or unsupported node: ${file.name}."
            )
        }
        if (!file.canRead()) {
            return RomVerificationReport(
                status = RomAccessStatus.UNREADABLE,
                sourceLabel = path,
                sizeBytes = file.length().coerceAtLeast(0L),
                lastModifiedMs = file.lastModified(),
                message = "Read permission denied for ${file.name}. Grant All Files Access in Settings."
            )
        }
        val length = file.length()
        if (length <= 0L) {
            return RomVerificationReport(
                status = RomAccessStatus.EMPTY,
                sourceLabel = path,
                sizeBytes = 0L,
                lastModifiedMs = file.lastModified(),
                message = "ROM file is empty (0 bytes): ${file.name}."
            )
        }
        return try {
            file.inputStream().use { stream ->
                val firstByte = stream.read()
                if (firstByte == -1) {
                    RomVerificationReport(
                        status = RomAccessStatus.EMPTY,
                        sourceLabel = path,
                        sizeBytes = 0L,
                        lastModifiedMs = file.lastModified(),
                        message = "ROM file is empty (0 bytes): ${file.name}."
                    )
                } else {
                    RomVerificationReport(
                        status = RomAccessStatus.ACCESSIBLE,
                        sourceLabel = path,
                        sizeBytes = length,
                        lastModifiedMs = file.lastModified(),
                        message = "ROM file verified readable (${formatSize(length)})."
                    )
                }
            }
        } catch (_: SecurityException) {
            RomVerificationReport(
                status = RomAccessStatus.UNREADABLE,
                sourceLabel = path,
                sizeBytes = length,
                lastModifiedMs = file.lastModified(),
                message = "Storage permission denied when opening ${file.name}. Grant All Files Access in Settings."
            )
        } catch (e: FileNotFoundException) {
            RomVerificationReport(
                status = RomAccessStatus.MISSING,
                sourceLabel = path,
                sizeBytes = 0L,
                lastModifiedMs = 0L,
                message = "ROM file unavailable: ${e.message ?: file.name}."
            )
        } catch (e: Exception) {
            RomVerificationReport(
                status = RomAccessStatus.UNREADABLE,
                sourceLabel = path,
                sizeBytes = length,
                lastModifiedMs = file.lastModified(),
                message = "Could not open ${file.name}: ${e.message ?: e.javaClass.simpleName}."
            )
        }
    }

    fun verifyFileWithChecksums(file: File): RomVerificationReport {
        val quick = checkFileAccess(file)
        if (!quick.isAccessible) return quick
        return try {
            val checksums = file.inputStream().buffered(STREAM_BUFFER_SIZE).use { computeChecksums(it) }
            if (checksums.byteCount <= 0L) {
                quick.copy(
                    status = RomAccessStatus.EMPTY,
                    sizeBytes = 0L,
                    message = "ROM file is empty (0 bytes): ${file.name}."
                )
            } else {
                quick.copy(
                    sizeBytes = checksums.byteCount,
                    checksums = checksums,
                    message = "Checksum verified (${formatSize(checksums.byteCount)})."
                )
            }
        } catch (_: SecurityException) {
            quick.copy(
                status = RomAccessStatus.UNREADABLE,
                checksums = null,
                message = "Storage permission denied while hashing ${file.name}."
            )
        } catch (e: Exception) {
            quick.copy(
                status = RomAccessStatus.UNREADABLE,
                checksums = null,
                message = "Failed to verify ${file.name}: ${e.message ?: e.javaClass.simpleName}."
            )
        }
    }

    fun checkQuickAccess(
        context: Context?,
        game: GameEntity
    ): RomVerificationReport = checkQuickAccess(context, game.romPath, game.romUri)

    fun checkQuickAccess(
        context: Context?,
        romPath: String?,
        romUri: String?
    ): RomVerificationReport {
        var pathReport: RomVerificationReport? = null
        if (!romPath.isNullOrBlank()) {
            val report = checkFileAccess(File(romPath))
            if (report.isAccessible || romUri.isNullOrBlank()) {
                return report
            }
            pathReport = report
        }

        if (romUri.isNullOrBlank()) {
            return pathReport ?: RomVerificationReport(
                status = RomAccessStatus.MISSING,
                sourceLabel = "None",
                sizeBytes = 0L,
                lastModifiedMs = 0L,
                message = "No ROM file path or storage URI is associated with this entry. Rescan your ROM folder in Settings."
            )
        }

        if (context == null) {
            return pathReport ?: RomVerificationReport(
                status = RomAccessStatus.UNREADABLE,
                sourceLabel = romUri,
                sizeBytes = 0L,
                lastModifiedMs = 0L,
                message = "Storage context unavailable to verify SAF ROM URI."
            )
        }

        return checkUriAccess(context, romUri)
    }

    fun verifyWithChecksums(
        context: Context?,
        game: GameEntity
    ): RomVerificationReport = verifyWithChecksums(context, game.romPath, game.romUri)

    fun verifyWithChecksums(
        context: Context?,
        romPath: String?,
        romUri: String?
    ): RomVerificationReport {
        if (!romPath.isNullOrBlank()) {
            val file = File(romPath)
            val quick = checkFileAccess(file)
            if (quick.isAccessible) {
                return verifyFileWithChecksums(file)
            }
            if (romUri.isNullOrBlank()) {
                return quick
            }
        }

        val quick = checkQuickAccess(context, null, romUri)
        if (!quick.isAccessible || romUri.isNullOrBlank() || context == null) {
            return quick
        }

        return try {
            val uri = Uri.parse(romUri)
            val stream = context.contentResolver.openInputStream(uri)
                ?: return quick.copy(
                    status = RomAccessStatus.UNREADABLE,
                    message = "Content resolver returned a null stream for ROM URI."
                )
            val checksums = stream.buffered(STREAM_BUFFER_SIZE).use { computeChecksums(it) }
            if (checksums.byteCount <= 0L) {
                quick.copy(
                    status = RomAccessStatus.EMPTY,
                    sizeBytes = 0L,
                    message = "ROM document is empty (0 bytes)."
                )
            } else {
                quick.copy(
                    sizeBytes = checksums.byteCount,
                    checksums = checksums,
                    message = "Checksum verified (${formatSize(checksums.byteCount)})."
                )
            }
        } catch (_: SecurityException) {
            quick.copy(
                status = RomAccessStatus.UNREADABLE,
                checksums = null,
                message = "SAF read permission expired for this ROM. Re-grant folder access in Settings."
            )
        } catch (e: FileNotFoundException) {
            quick.copy(
                status = RomAccessStatus.MISSING,
                checksums = null,
                message = "ROM document not found: ${e.message ?: romUri}."
            )
        } catch (e: Exception) {
            quick.copy(
                status = RomAccessStatus.UNREADABLE,
                checksums = null,
                message = "Failed to verify ROM URI: ${e.message ?: e.javaClass.simpleName}."
            )
        }
    }

    private fun checkUriAccess(context: Context, romUri: String): RomVerificationReport {
        return try {
            val uri = Uri.parse(romUri)
            if (uri.scheme == "file") {
                val path = uri.path ?: return RomVerificationReport(
                    status = RomAccessStatus.MISSING,
                    sourceLabel = romUri,
                    sizeBytes = 0L,
                    lastModifiedMs = 0L,
                    message = "Invalid file URI: $romUri"
                )
                return checkFileAccess(File(path))
            }

            val doc = DocumentFile.fromSingleUri(context, uri)
            val docExists = doc?.exists() ?: true
            if (!docExists) {
                return RomVerificationReport(
                    status = RomAccessStatus.MISSING,
                    sourceLabel = romUri,
                    sizeBytes = 0L,
                    lastModifiedMs = 0L,
                    message = "ROM document no longer exists at its storage URI. Rescan your ROM folder."
                )
            }

            val reportedSize = doc?.length()?.takeIf { it >= 0L } ?: -1L
            val lastModified = doc?.lastModified()?.takeIf { it > 0L } ?: 0L
            if (reportedSize == 0L) {
                return RomVerificationReport(
                    status = RomAccessStatus.EMPTY,
                    sourceLabel = romUri,
                    sizeBytes = 0L,
                    lastModifiedMs = lastModified,
                    message = "ROM document is empty (0 bytes)."
                )
            }

            val stream = context.contentResolver.openInputStream(uri)
                ?: return RomVerificationReport(
                    status = RomAccessStatus.UNREADABLE,
                    sourceLabel = romUri,
                    sizeBytes = reportedSize.coerceAtLeast(0L),
                    lastModifiedMs = lastModified,
                    message = "Cannot open storage URI stream for this ROM."
                )
            stream.use { input ->
                val firstByte = input.read()
                if (firstByte == -1) {
                    RomVerificationReport(
                        status = RomAccessStatus.EMPTY,
                        sourceLabel = romUri,
                        sizeBytes = 0L,
                        lastModifiedMs = lastModified,
                        message = "ROM document is empty (0 bytes)."
                    )
                } else {
                    val size = reportedSize.coerceAtLeast(1L)
                    RomVerificationReport(
                        status = RomAccessStatus.ACCESSIBLE,
                        sourceLabel = romUri,
                        sizeBytes = reportedSize.coerceAtLeast(0L),
                        lastModifiedMs = lastModified,
                        message = if (size > 0L && reportedSize > 0L) {
                            "ROM document verified readable (${formatSize(reportedSize)})."
                        } else {
                            "ROM document verified readable."
                        }
                    )
                }
            }
        } catch (_: SecurityException) {
            RomVerificationReport(
                status = RomAccessStatus.UNREADABLE,
                sourceLabel = romUri,
                sizeBytes = 0L,
                lastModifiedMs = 0L,
                message = "Storage permission expired for ROM URI. Re-grant folder access in Settings."
            )
        } catch (e: FileNotFoundException) {
            RomVerificationReport(
                status = RomAccessStatus.MISSING,
                sourceLabel = romUri,
                sizeBytes = 0L,
                lastModifiedMs = 0L,
                message = "ROM document not found: ${e.message ?: romUri}."
            )
        } catch (e: Exception) {
            RomVerificationReport(
                status = RomAccessStatus.UNREADABLE,
                sourceLabel = romUri,
                sizeBytes = 0L,
                lastModifiedMs = 0L,
                message = "Unable to inspect ROM URI: ${e.message ?: e.javaClass.simpleName}."
            )
        }
    }

    fun formatSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> "%.2f GB".format(bytes / gb)
            bytes >= mb -> "%.1f MB".format(bytes / mb)
            bytes >= kb -> "%.0f KB".format(bytes / kb)
            else -> "$bytes B"
        }
    }

    private fun ByteArray.toHexLower(): String = joinToString("") { "%02x".format(it) }
}
