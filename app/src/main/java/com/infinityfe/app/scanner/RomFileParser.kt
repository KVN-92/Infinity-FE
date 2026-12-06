package com.infinityfe.app.scanner

import java.io.File

data class ScannedFileEntry(
    val name: String,
    val fullPath: String? = null,
    val uriString: String? = null,
    val sizeBytes: Long = 0L,
    val lastModifiedMs: Long = 0L,
    val readText: () -> String? = { null }
) {
    val extension: String
        get() = name.substringAfterLast('.', "").lowercase()
}

object RomFileParser {

    private val ignoredDirectoryNames = setOf(
        "media", "images", "downloaded_media", "bios", "saves", "states", "cheats", "shaders", "textures"
    )

    private val cueFileRegex = Regex("""^\s*FILE\s+(?:"([^"]+)"|(\S+))""", RegexOption.IGNORE_CASE)

    fun isIgnoredDirectory(dirName: String): Boolean {
        val lower = dirName.trim().lowercase()
        return lower.startsWith(".") || lower in ignoredDirectoryNames
    }

    fun filterPlayableEntries(
        entries: List<ScannedFileEntry>,
        supportedExtensions: Set<String>
    ): List<ScannedFileEntry> {
        val normalizedExts = supportedExtensions.map { it.lowercase().removePrefix(".") }.toSet()
        val visible = entries.filter { entry ->
            !entry.name.startsWith(".") && entry.extension in normalizedExts
        }
        if (visible.isEmpty()) return emptyList()

        val hiddenReferencedNames = HashSet<String>()

        // 1. Hide disc files referenced by .m3u playlists
        visible.filter { it.extension == "m3u" }.forEach { m3uEntry ->
            val content = m3uEntry.readText()?.takeIf { it.isNotBlank() } ?: return@forEach
            content.lineSequence().forEach { rawLine ->
                val line = rawLine.trim()
                if (line.isNotEmpty() && !line.startsWith("#")) {
                    val refName = line.substringAfterLast('/').substringAfterLast('\\').lowercase()
                    if (refName.isNotEmpty()) {
                        hiddenReferencedNames += refName
                    }
                }
            }
        }

        // 2. Hide track/binary files referenced by .cue sheets
        visible.filter { it.extension == "cue" }.forEach { cueEntry ->
            val content = cueEntry.readText()?.takeIf { it.isNotBlank() } ?: return@forEach
            content.lineSequence().forEach { rawLine ->
                val match = cueFileRegex.find(rawLine) ?: return@forEach
                val fileRef = (match.groupValues[1].ifEmpty { match.groupValues[2] }).trim()
                val refName = fileRef.substringAfterLast('/').substringAfterLast('\\').lowercase()
                if (refName.isNotEmpty()) {
                    hiddenReferencedNames += refName
                }
            }
        }

        // 3. Hide track files referenced by Dreamcast .gdi descriptors
        visible.filter { it.extension == "gdi" }.forEach { gdiEntry ->
            val content = gdiEntry.readText()?.takeIf { it.isNotBlank() } ?: return@forEach
            content.lineSequence().drop(1).forEach { rawLine ->
                val trimmed = rawLine.trim()
                if (trimmed.isEmpty()) return@forEach
                val quoted = Regex(""""([^"]+)"""").find(trimmed)?.groupValues?.getOrNull(1)
                val token = quoted ?: trimmed.split(Regex("""\s+""")).getOrNull(4)
                val refName = token?.substringAfterLast('/')?.substringAfterLast('\\')?.lowercase()
                if (!refName.isNullOrEmpty()) {
                    hiddenReferencedNames += refName
                }
            }
        }

        return visible.filter { it.name.lowercase() !in hiddenReferencedNames }
    }

    fun fromFile(file: File): ScannedFileEntry {
        return ScannedFileEntry(
            name = file.name,
            fullPath = file.absolutePath,
            uriString = null,
            sizeBytes = file.length(),
            lastModifiedMs = file.lastModified(),
            readText = {
                if (file.length() <= 512 * 1024L) {
                    runCatching { file.readText() }.getOrNull()
                } else {
                    null
                }
            }
        )
    }
}
