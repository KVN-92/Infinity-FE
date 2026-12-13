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
        "media", "images", "downloaded_media", "bios", "saves", "states", "cheats", "shaders", "textures",
        "update", "updates", "upd", "upds",
        "dlc", "dlcs",
        "patch", "patches",
        "addon", "addons", "add-on", "add-ons", "add_on", "add_ons", "add on", "add ons",
        "mod", "mods"
    )

    private val companionCoreDirKeywords = setOf(
        "update", "updates", "upd", "upds",
        "dlc", "dlcs",
        "patch", "patches",
        "addon", "addons",
        "mod", "mods"
    )

    private val companionAllowedDirTokens = companionCoreDirKeywords + setOf(
        "add", "on", "ons",
        "pack", "packs", "content", "title", "titles", "game", "games",
        "switch", "nsw", "nsp", "xci", "nsz", "3ds", "n3ds", "cia", "wiiu", "wii",
        "ps3", "ps4", "ps5", "vita", "psvita", "xbox", "360",
        "extra", "extras", "bonus", "file", "files", "folder", "folders",
        "all", "and", "only", "base"
    )

    private val companionBracketedDirSuffixRegex = Regex(
        """[\(\[]\s*(?:(?:title|game)\s+)?(?:updates?|upds?|dlcs?|patches?|add[-_\s]?ons?|mods?)(?:\s*(?:&|\+|,|/|and)\s*(?:updates?|upds?|dlcs?|patches?|add[-_\s]?ons?|mods?))*\s*[\)\]]\s*$""",
        RegexOption.IGNORE_CASE
    )

    private val companionDelimitedDirSuffixRegex = Regex(
        """(?:[-–—_]\s*|\s+[-–—]\s+)(?:(?:title|game)\s+)?(?:updates?|upds?|dlcs?|patches?|add[-_\s]?ons?|mods?)(?:\s*(?:&|\+|,|/|and)\s*(?:updates?|upds?|dlcs?|patches?|add[-_\s]?ons?|mods?))*(?:\s+(?:packs?|files?|folders?))?\s*$""",
        RegexOption.IGNORE_CASE
    )

    private val companionPluralSpaceDirSuffixRegex = Regex(
        """\s+(?:updates|upds|dlcs|dlc|patches|add[-_\s]?ons|addons|mods)(?:\s*(?:&|\+|,|/|and)\s*(?:updates?|upds?|dlcs?|patches?|add[-_\s]?ons?|mods?))*\s*$""",
        RegexOption.IGNORE_CASE
    )

    private val mergedBaseRepackRegex = Regex(
        """(?:base\s*(?:\+|&|\band\b|with)\s*(?:upd|update|dlc)|super[\s._-]?xci|complete\s+edition|all\s+dlc|incl\.?\s+(?:upd|update|dlc)|merged)""",
        RegexOption.IGNORE_CASE
    )

    private val switchTitleIdRegex = Regex("""(?<![0-9a-fA-F])(0100[0-9a-fA-F]{12})(?![0-9a-fA-F])""")
    private val n3dsUpdateOrDlcIdRegex = Regex("""(?<![0-9a-fA-F])000400(?:0[eE]|8[cC])[0-9a-fA-F]{8}(?![0-9a-fA-F])""")
    private val n3dsBaseIdRegex = Regex("""(?<![0-9a-fA-F])00040000[0-9a-fA-F]{8}(?![0-9a-fA-F])""")
    private val wiiUUpdateOrDlcIdRegex = Regex("""(?<![0-9a-fA-F])0005000[cCeE][0-9a-fA-F]{8}(?![0-9a-fA-F])""")
    private val wiiUBaseIdRegex = Regex("""(?<![0-9a-fA-F])00050000[0-9a-fA-F]{8}(?![0-9a-fA-F])""")

    private val looseBracketedCompanionTagRegex = Regex(
        """[\(\[]\s*(?:(?:title|game)\s+)?(?:upd|update|updates|dlc|dlcs|add[-_\s]?on|add[-_\s]?ons|patch|patches|mod|mods)(?:[\s._\-+#]*(?:v?\d[\w.\-]*|pack[\s._\-]*\d*|unlocker|only|part[\s._\-]*\d+|\d+))?\s*[\)\]]""",
        RegexOption.IGNORE_CASE
    )

    private val looseDelimitedCompanionTokenRegex = Regex(
        """(?:[\s._\-–—]*[-–—_][\s._\-–—]*)(?:(?:title|game)[\s._\-]+)?(?:upd|update|updates|dlc|dlcs|add[-_\s]?on|add[-_\s]?ons|patch|patches)(?:$|[\s._\-–—]+(?:v?\d[\w.\-]*|pack[\s._\-]*\d*|unlocker|only|files?|part[\s._\-]*\d+|\d+)|[\s._\-–—]*$)""",
        RegexOption.IGNORE_CASE
    )

    private val looseSpacedVersionedCompanionRegex = Regex(
        """\s+(?:(?:upd|update|updates|patch|patches)\s+(?:v?\d[\w.\-]*|pack\s*\d*|unlocker)|(?:upd|dlc|dlcs|add[-_\s]?ons?)(?:\s+(?:v?\d[\w.\-]*|pack\s*\d*|unlocker|only|\d+|#\d+))?)\s*$""",
        RegexOption.IGNORE_CASE
    )

    private val switchExtensions = setOf("nsp", "nsz", "xci", "xcz")

    private val cueFileRegex = Regex("""^\s*FILE\s+(?:"([^"]+)"|(\S+))""", RegexOption.IGNORE_CASE)

    fun isIgnoredDirectory(dirName: String): Boolean {
        val trimmed = dirName.trim()
        if (trimmed.isEmpty()) return false
        val lower = trimmed.lowercase()
        if (lower.startsWith(".") || lower in ignoredDirectoryNames) return true

        val normalizedTokens = lower
            .replace(Regex("""[&+/_,.\-]+"""), " ")
            .split(Regex("""\s+"""))
            .filter { it.isNotEmpty() }

        if (normalizedTokens.isNotEmpty()) {
            val hasCoreKeyword = normalizedTokens.any { it in companionCoreDirKeywords } ||
                (normalizedTokens.contains("add") && (normalizedTokens.contains("on") || normalizedTokens.contains("ons")))
            if (hasCoreKeyword && normalizedTokens.all { it in companionAllowedDirTokens }) {
                return true
            }
        }

        if (companionBracketedDirSuffixRegex.containsMatchIn(trimmed)) return true
        if (companionDelimitedDirSuffixRegex.containsMatchIn(trimmed)) return true
        if (companionPluralSpaceDirSuffixRegex.containsMatchIn(trimmed)) return true
        return false
    }

    fun isCompanionAddonOrUpdateFile(fileName: String): Boolean {
        val trimmed = fileName.trim()
        if (trimmed.isEmpty()) return false
        val ext = trimmed.substringAfterLast('.', "").lowercase()
        val baseName = trimmed.substringBeforeLast('.', trimmed).trim()
        if (baseName.isEmpty()) return false

        // Keep merged repacks explicitly marked as combined Base + Update/DLC builds
        if (mergedBaseRepackRegex.containsMatchIn(baseName)) {
            return false
        }

        // 1. Nintendo Switch 16-hex Title ID classification (000 = Base, 800 = Update, other = DLC)
        if (ext in switchExtensions || switchTitleIdRegex.containsMatchIn(baseName)) {
            val switchIds = switchTitleIdRegex.findAll(baseName).map { it.groupValues[1].uppercase() }.toList()
            if (switchIds.isNotEmpty()) {
                val hasBaseId = switchIds.any { it.endsWith("000") }
                if (!hasBaseId) {
                    return true
                }
            }
        }

        // 2. Nintendo 3DS & Wii U Update / DLC Title IDs
        if (n3dsUpdateOrDlcIdRegex.containsMatchIn(baseName) && !n3dsBaseIdRegex.containsMatchIn(baseName)) {
            return true
        }
        if (wiiUUpdateOrDlcIdRegex.containsMatchIn(baseName) && !wiiUBaseIdRegex.containsMatchIn(baseName)) {
            return true
        }

        // 3. Explicit bracketed, delimited, or versioned loose Update/DLC/Add-on/Patch/Mod tags
        if (looseBracketedCompanionTagRegex.containsMatchIn(baseName)) return true
        if (looseDelimitedCompanionTokenRegex.containsMatchIn(baseName)) return true
        if (looseSpacedVersionedCompanionRegex.containsMatchIn(baseName)) return true

        return false
    }

    fun filterPlayableEntries(
        entries: List<ScannedFileEntry>,
        supportedExtensions: Set<String>
    ): List<ScannedFileEntry> {
        val normalizedExts = supportedExtensions.map { it.lowercase().removePrefix(".") }.toSet()
        val visible = entries.filter { entry ->
            !entry.name.startsWith(".") &&
                entry.extension in normalizedExts &&
                !isCompanionAddonOrUpdateFile(entry.name)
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
