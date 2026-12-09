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
        val m3uEntries = visible.filter { it.extension == "m3u" }
        m3uEntries.forEach { m3uEntry ->
            val m3uBaseName = m3uEntry.name.substringBeforeLast('.').trim().lowercase()
            val content = m3uEntry.readText()?.takeIf { it.isNotBlank() }
            if (content != null) {
                content.lineSequence().forEach { rawLine ->
                    val line = rawLine.trim().removeSurrounding("\"").removeSurrounding("'").trim()
                    if (line.isNotEmpty() && !line.startsWith("#")) {
                        val refName = line.substringAfterLast('/').substringAfterLast('\\').lowercase()
                        if (refName.isNotEmpty()) {
                            hiddenReferencedNames += refName
                        }
                    }
                }
            }
            // Also hide disc files in the same directory sharing the m3u's base name
            visible.forEach { other ->
                if (other !== m3uEntry) {
                    val otherLower = other.name.lowercase()
                    if (otherLower.startsWith(m3uBaseName) &&
                        (otherLower.contains(Regex("""[\(\[](?:disc|disk|cd)\s*\d+[\)\]]""")) ||
                         otherLower.contains(Regex("""\s*-\s*(?:disc|disk|cd)\s*\d+""")) ||
                         otherLower.contains(Regex("""\s+(?:disc|disk|cd)\s*\d+""")))
                    ) {
                        hiddenReferencedNames += otherLower
                    }
                }
            }
        }

        // 2. Hide track/binary files referenced by .cue sheets
        val cueEntries = visible.filter { it.extension == "cue" }
        cueEntries.forEach { cueEntry ->
            val cueBaseName = cueEntry.name.substringBeforeLast('.').trim().lowercase()
            val content = cueEntry.readText()?.takeIf { it.isNotBlank() }
            if (content != null) {
                content.lineSequence().forEach { rawLine ->
                    val match = cueFileRegex.find(rawLine) ?: return@forEach
                    val fileRef = (match.groupValues[1].ifEmpty { match.groupValues[2] })
                        .trim().removeSurrounding("\"").removeSurrounding("'").trim()
                    val refName = fileRef.substringAfterLast('/').substringAfterLast('\\').lowercase()
                    if (refName.isNotEmpty()) {
                        hiddenReferencedNames += refName
                    }
                }
            }
            // Hide .bin/.iso/.img/.wav/.raw track files sharing the cue's base name
            visible.forEach { other ->
                if (other !== cueEntry && other.extension in setOf("bin", "iso", "img", "wav", "raw")) {
                    val otherLower = other.name.lowercase()
                    val otherBase = other.name.substringBeforeLast('.').trim().lowercase()
                    if (otherBase == cueBaseName ||
                        (otherLower.startsWith(cueBaseName) && otherLower.contains(Regex("""[\(\[]?track\s*\d+[\)\]]?""")))
                    ) {
                        hiddenReferencedNames += otherLower
                    }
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

        // 4. Multi-disc without M3U: if Disc 1 exists, hide subsequent discs (Disc 2, Disc 3, etc.)
        val discNumberRegex = Regex("""[\(\[](?:disc|disk|cd)\s*(\d+)[\)\]]""", RegexOption.IGNORE_CASE)
        val disc1BaseNames = HashSet<String>()
        visible.forEach { entry ->
            val match = discNumberRegex.find(entry.name)
            if (match?.groupValues?.getOrNull(1) == "1") {
                val cleanBase = entry.name.substringBeforeLast('.')
                    .replace(discNumberRegex, "")
                    .replace(Regex("""\s*-\s*(?:disc|disk|cd)\s*\d+""", RegexOption.IGNORE_CASE), "")
                    .trim()
                    .lowercase()
                disc1BaseNames += cleanBase
            }
        }
        if (disc1BaseNames.isNotEmpty()) {
            visible.forEach { entry ->
                val match = discNumberRegex.find(entry.name)
                val discNum = match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1
                if (discNum > 1) {
                    val cleanBase = entry.name.substringBeforeLast('.')
                        .replace(discNumberRegex, "")
                        .replace(Regex("""\s*-\s*(?:disc|disk|cd)\s*\d+""", RegexOption.IGNORE_CASE), "")
                        .trim()
                        .lowercase()
                    if (cleanBase in disc1BaseNames) {
                        hiddenReferencedNames += entry.name.lowercase()
                    }
                }
            }
        }

        return visible
            .filter { it.name.lowercase() !in hiddenReferencedNames }
            .distinctBy { entry ->
                val canonical = entry.fullPath?.let { p ->
                    runCatching { File(p).canonicalPath }.getOrNull() ?: p
                } ?: entry.uriString ?: entry.name
                canonical
            }
    }

    fun fromFile(file: File): ScannedFileEntry {
        val canonical = runCatching { file.canonicalPath }.getOrNull() ?: file.absolutePath
        return ScannedFileEntry(
            name = file.name,
            fullPath = canonical,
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
