package com.infinityfe.app.scraper

import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class LibretroThumbnailScraper(private val client: OkHttpClient) {

    companion object {
        private const val BASE_URL = "https://thumbnails.libretro.com"
        private const val MAX_CANDIDATES = 14
        private val forbiddenChars = charArrayOf('&', '*', '/', ':', '`', '<', '>', '?', '\\', '|', '"')

        private val bracketTagRegex = Regex("""\[[^\]]*]""")
        private val parenTagRegex = Regex("""\(([^)]+)\)""")
        private val whitespaceRegex = Regex("""\s+""")
        private val discSuffixRegex = Regex("""\s*\((?:Disc|Disk|Side)\s*[A-Za-z0-9]+\)\s*$""", RegexOption.IGNORE_CASE)

        private val nonRegionParenPattern = Regex(
            """^(?:Rev\b.*|v\d+(?:\.\d+)*[A-Za-z]?|Beta\b.*|Proto\b.*|Sample\b.*|Demo\b.*|Promo\b.*|Unl\b.*|Pirate\b.*|Hack\b.*|Alt\b.*|Virtual Console|Switch Online|SGB Enhanced|GB Compatible|NTSC|PAL| SECAM|Track\s*\d+|Disc\s*[A-Za-z0-9]+|Disk\s*[A-Za-z0-9]+|Side\s*[A-Za-z0-9]+|[A-Z][a-z](?:,[A-Z][a-z])+|\d{4}-\d{2}-\d{2}|En|Fr|De|Es|It|Nl|Pt|Sv|No|Da|Fi|Ja|Ko|Zh)$""",
            RegexOption.IGNORE_CASE
        )

        private val regionTokenMap: Map<String, String> = mapOf(
            "usa" to "USA",
            "u" to "USA",
            "us" to "USA",
            "europe" to "Europe",
            "e" to "Europe",
            "eu" to "Europe",
            "eur" to "Europe",
            "japan" to "Japan",
            "j" to "Japan",
            "jp" to "Japan",
            "jpn" to "Japan",
            "world" to "World",
            "w" to "World",
            "ue" to "USA, Europe",
            "ju" to "Japan, USA",
            "jue" to "Japan, USA, Europe",
            "korea" to "Korea",
            "k" to "Korea",
            "australia" to "Australia",
            "a" to "Australia",
            "brazil" to "Brazil",
            "france" to "France",
            "f" to "France",
            "germany" to "Germany",
            "g" to "Germany",
            "spain" to "Spain",
            "s" to "Spain",
            "italy" to "Italy",
            "i" to "Italy",
            "uk" to "UK",
            "asia" to "Asia"
        )

        private val fallbackRegions = listOf(
            "USA",
            "USA, Europe",
            "World",
            "Europe",
            "Japan"
        )

        fun sanitizeLibretroName(name: String): String {
            val sb = StringBuilder(name.length)
            for (ch in name) {
                if (ch in forbiddenChars) {
                    sb.append('_')
                } else {
                    sb.append(ch)
                }
            }
            return sb.toString().trim()
        }

        fun encodePathSegment(segment: String): String {
            return URLEncoder.encode(segment, StandardCharsets.UTF_8.name())
                .replace("+", "%20")
                .replace("%28", "(")
                .replace("%29", ")")
                .replace("%2C", ",")
        }

        fun buildThumbnailUrl(
            libretroSystemName: String,
            folderType: String,
            gameName: String
        ): String {
            val sysSeg = encodePathSegment(libretroSystemName)
            val fileSeg = encodePathSegment("${sanitizeLibretroName(gameName)}.png")
            return "$BASE_URL/$sysSeg/$folderType/$fileSeg"
        }

        /**
         * Strips dump/revision/language/goodtools noise while normalizing region tags to No-Intro form.
         * Example: `"Legend of Zelda, The (USA) (Rev 1) [!]"` -> `"Legend of Zelda, The (USA)"`
         * Example: `"Chrono Trigger (U) [!]"` -> `"Chrono Trigger (USA)"`
         */
        fun stripDumpAndRevisionTags(rawStem: String): String {
            var working = bracketTagRegex.replace(rawStem, " ")
            working = parenTagRegex.replace(working) { match ->
                val inner = match.groupValues[1].trim()
                if (inner.isEmpty() || nonRegionParenPattern.matches(inner)) {
                    " "
                } else {
                    val mappedRegion = normalizeRegionTag(inner)
                    if (mappedRegion != null) "($mappedRegion)" else "(${inner})"
                }
            }
            return working.replace(whitespaceRegex, " ").trim()
        }

        private fun normalizeRegionTag(rawInner: String): String? {
            val direct = regionTokenMap[rawInner.lowercase()]
            if (direct != null) return direct
            val parts = rawInner.split(',', '/', '+').map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.isEmpty()) return null
            val mapped = parts.map { part -> regionTokenMap[part.lowercase()] ?: return null }
            return mapped.distinct().joinToString(", ")
        }

        private fun extractDetectedRegions(rawStem: String): List<String> {
            val detected = LinkedHashSet<String>()
            for (match in parenTagRegex.findAll(rawStem)) {
                val inner = match.groupValues[1].trim()
                if (inner.isEmpty() || nonRegionParenPattern.matches(inner)) continue
                val normalized = normalizeRegionTag(inner)
                if (normalized != null) {
                    detected += normalized
                    if (normalized.contains(", ")) {
                        normalized.split(", ").forEach { sub ->
                            if (sub.isNotBlank()) detected += sub
                        }
                    }
                }
            }
            return detected.toList()
        }

        /**
         * Converts `"The Legend of Zelda - A Link to the Past"` -> `"Legend of Zelda, The - A Link to the Past"`
         * so natural titles also match No-Intro Libretro thumbnail filenames.
         */
        fun toNoIntroTrailingArticle(title: String): String {
            val trimmed = title.trim()
            val articles = listOf("The ", "A ", "An ")
            for (prefix in articles) {
                if (trimmed.startsWith(prefix, ignoreCase = true) && trimmed.length > prefix.length) {
                    val article = trimmed.substring(0, prefix.length - 1)
                    val remainder = trimmed.substring(prefix.length).trim()
                    val dashIdx = remainder.indexOf(" - ")
                    val colonIdx = remainder.indexOf(": ")
                    val splitIdx = when {
                        dashIdx > 0 && colonIdx > 0 -> minOf(dashIdx, colonIdx)
                        dashIdx > 0 -> dashIdx
                        colonIdx > 0 -> colonIdx
                        else -> -1
                    }
                    return if (splitIdx > 0) {
                        val mainPart = remainder.substring(0, splitIdx).trim()
                        val subPart = remainder.substring(splitIdx)
                        "$mainPart, $article$subPart"
                    } else {
                        "$remainder, $article"
                    }
                }
            }
            return trimmed
        }

        fun candidateNames(rawStem: String, cleanTitle: String): List<String> {
            val list = LinkedHashSet<String>()
            val stem = rawStem.trim()
            val clean = cleanTitle.trim().replace(discSuffixRegex, "").trim()

            if (stem.isNotEmpty()) {
                list += stem
                val strippedTags = stripDumpAndRevisionTags(stem)
                if (strippedTags.isNotEmpty()) {
                    list += strippedTags
                }
            }

            val rawUntaggedBase = bracketTagRegex.replace(parenTagRegex.replace(stem, " "), " ")
                .replace('_', ' ')
                .replace(whitespaceRegex, " ")
                .trim()
                .trimEnd('-', ' ')

            val baseTitles = LinkedHashSet<String>()
            if (rawUntaggedBase.isNotEmpty()) {
                baseTitles += rawUntaggedBase
                if (rawUntaggedBase.contains(": ")) {
                    baseTitles += rawUntaggedBase.replace(": ", " - ")
                }
            }
            if (clean.isNotEmpty()) {
                val noIntroClean = toNoIntroTrailingArticle(clean)
                if (noIntroClean.isNotEmpty()) {
                    baseTitles += noIntroClean
                    if (noIntroClean.contains(": ")) {
                        baseTitles += noIntroClean.replace(": ", " - ")
                    }
                }
                baseTitles += clean
                if (clean.contains(": ")) {
                    baseTitles += clean.replace(": ", " - ")
                }
            }

            val detectedRegions = extractDetectedRegions(stem)
            val orderedRegions = LinkedHashSet<String>().apply {
                addAll(detectedRegions)
                addAll(fallbackRegions)
            }.toList()

            // First pass: pair each base title with detected region(s) or top 3 fallback regions
            val primaryRegions = if (detectedRegions.isNotEmpty()) {
                (detectedRegions + fallbackRegions.take(2)).distinct()
            } else {
                orderedRegions
            }

            for (region in primaryRegions) {
                for (base in baseTitles) {
                    if (list.size >= MAX_CANDIDATES) break
                    list += "$base ($region)"
                }
                if (list.size >= MAX_CANDIDATES) break
            }

            // Second pass: remaining fallback regions for the primary base title
            val primaryBase = baseTitles.firstOrNull()
            if (primaryBase != null && list.size < MAX_CANDIDATES) {
                for (region in orderedRegions) {
                    if (list.size >= MAX_CANDIDATES) break
                    list += "$primaryBase ($region)"
                }
            }

            // Bare untagged fallbacks (Arcade / MAME / homebrew thumbnails without region tags)
            for (base in baseTitles) {
                if (list.size >= MAX_CANDIDATES) break
                list += base
            }

            return list.toList()
        }

        private val hrefPngRegex = Regex("""href\s*=\s*"([^"]+\.png)"""", RegexOption.IGNORE_CASE)
        private val diacriticsRegex = Regex("""\p{InCombiningDiacriticalMarks}+""")
        private val fuzzyNonAlnumRegex = Regex("""[^a-z0-9]+""")

        /**
         * Parses PNG filenames from a Libretro directory HTML listing (`Named_Boxarts/` or `Named_Snaps/`).
         */
        fun parseDirectoryPngEntries(html: String): List<String> {
            if (html.isBlank()) return emptyList()
            val results = ArrayList<String>()
            for (match in hrefPngRegex.findAll(html)) {
                val rawHref = match.groupValues[1].trim()
                if (rawHref.isEmpty() || rawHref.startsWith("?") || rawHref.startsWith("/")) continue
                val decoded = runCatching {
                    java.net.URLDecoder.decode(rawHref.replace("+", "%2B"), StandardCharsets.UTF_8.name())
                }.getOrDefault(rawHref)
                val fileName = decoded.substringAfterLast('/')
                if (fileName.endsWith(".png", ignoreCase = true)) {
                    results.add(fileName.dropLast(4))
                }
            }
            return results
        }

        /**
         * Strips accents/diacritics (`Pokémon` -> `pokemon`), dump/region tags, leading/trailing
         * articles (`The`, `A`, `An`), and punctuation into a canonical alphanumeric key.
         */
        fun normalizeFuzzyKey(raw: String): String {
            val decomposed = java.text.Normalizer.normalize(raw, java.text.Normalizer.Form.NFD)
            val ascii = diacriticsRegex.replace(decomposed, "")
            val untagged = bracketTagRegex.replace(parenTagRegex.replace(ascii, " "), " ")
                .replace('_', ' ')
                .replace(whitespaceRegex, " ")
                .trim()
                .lowercase()
            val noTrailingArticle = untagged
                .replace(Regex(""",\s*(?:the|a|an)(?=\s*[-:]|\s*$)"""), "")
            val noLeadingArticle = when {
                noTrailingArticle.startsWith("the ") -> noTrailingArticle.drop(4)
                noTrailingArticle.startsWith("an ") -> noTrailingArticle.drop(3)
                noTrailingArticle.startsWith("a ") -> noTrailingArticle.drop(2)
                else -> noTrailingArticle
            }
            return fuzzyNonAlnumRegex.replace(noLeadingArticle, "")
        }

        private fun normalizeFuzzyTokens(raw: String): Set<String> {
            val decomposed = java.text.Normalizer.normalize(raw, java.text.Normalizer.Form.NFD)
            val ascii = diacriticsRegex.replace(decomposed, "")
            val untagged = bracketTagRegex.replace(parenTagRegex.replace(ascii, " "), " ")
                .replace('_', ' ')
                .lowercase()
            return untagged.split(fuzzyNonAlnumRegex)
                .filter { it.isNotEmpty() && it != "the" && it != "a" && it != "an" && it != "version" && it != "edition" }
                .toSet()
        }

        private fun regionPreferenceBonus(entryName: String, preferredRegions: List<String>): Int {
            val lower = entryName.lowercase()
            for ((idx, region) in preferredRegions.withIndex()) {
                if (lower.contains("(${region.lowercase()}") || lower.contains(", ${region.lowercase()}")) {
                    return (20 - idx * 3).coerceAtLeast(4)
                }
            }
            return when {
                lower.contains("(usa") -> 10
                lower.contains("(world") -> 8
                lower.contains("(europe") -> 6
                lower.contains("(japan") -> 3
                else -> 1
            }
        }

        /**
         * Matches a local ROM filename/title against a cached Libretro system directory index.
         * Handles accented characters, No-Intro trailing articles, subtitle punctuation differences,
         * and region preferences without issuing dozens of speculative HEAD requests.
         */
        fun findBestIndexEntry(
            entries: List<String>,
            rawStem: String,
            cleanTitle: String
        ): String? {
            if (entries.isEmpty()) return null
            val preferredRegions = extractDetectedRegions(rawStem)
            val strippedStem = stripDumpAndRevisionTags(rawStem)
            val targetKeys = LinkedHashSet<String>().apply {
                normalizeFuzzyKey(rawStem).takeIf { it.isNotEmpty() }?.let { add(it) }
                normalizeFuzzyKey(strippedStem).takeIf { it.isNotEmpty() }?.let { add(it) }
                normalizeFuzzyKey(cleanTitle).takeIf { it.isNotEmpty() }?.let { add(it) }
            }
            val targetTokens = normalizeFuzzyTokens(cleanTitle.ifBlank { rawStem })
            val exactLowerSet = linkedSetOf(
                rawStem.trim().lowercase(),
                strippedStem.trim().lowercase(),
                cleanTitle.trim().lowercase()
            ).filter { it.isNotEmpty() }.toSet()

            var bestEntry: String? = null
            var bestScore = 0

            for (entry in entries) {
                val entryLower = entry.lowercase()
                var baseScore = 0
                if (entryLower in exactLowerSet) {
                    baseScore = 1000
                } else {
                    val entryKey = normalizeFuzzyKey(entry)
                    if (entryKey.isNotEmpty() && entryKey in targetKeys) {
                        baseScore = 850
                    } else if (entryKey.length >= 5) {
                        val prefixMatch = targetKeys.any { tk ->
                            tk.length >= 5 && (entryKey.startsWith(tk) || tk.startsWith(entryKey))
                        }
                        if (prefixMatch) {
                            baseScore = 620
                        } else if (targetTokens.size >= 2) {
                            val entryTokens = normalizeFuzzyTokens(entry)
                            if (entryTokens.isNotEmpty()) {
                                val intersection = targetTokens.intersect(entryTokens).size
                                val union = targetTokens.union(entryTokens).size
                                val jaccard = intersection.toFloat() / union.toFloat()
                                if (jaccard >= 0.65f) {
                                    baseScore = (400 + (jaccard * 200f).toInt())
                                }
                            }
                        }
                    }
                }
                if (baseScore == 0) continue

                val penalty = if (
                    entryLower.contains("(beta") ||
                    entryLower.contains("(proto") ||
                    entryLower.contains("(demo") ||
                    entryLower.contains("(sample") ||
                    entryLower.contains("(unl")
                ) -12 else 0

                val totalScore = baseScore + regionPreferenceBonus(entry, preferredRegions) + penalty
                if (totalScore > bestScore) {
                    bestScore = totalScore
                    bestEntry = entry
                }
            }
            return bestEntry
        }
    }

    private val directoryIndexCache = java.util.concurrent.ConcurrentHashMap<String, List<String>>()

    private fun getOrFetchDirectoryIndex(libretroSystemName: String, folderType: String): List<String>? {
        val cacheKey = "$libretroSystemName|$folderType"
        directoryIndexCache[cacheKey]?.let { return it }
        val sysSeg = encodePathSegment(libretroSystemName)
        val url = "$BASE_URL/$sysSeg/$folderType/"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "InfinityFE/1.0 (Android)")
            .get()
            .build()
        val parsed = runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string().orEmpty()
                parseDirectoryPngEntries(body)
            }
        }.getOrNull()
        if (parsed != null && parsed.isNotEmpty()) {
            directoryIndexCache[cacheKey] = parsed
            return parsed
        }
        return null
    }

    fun scrape(
        libretroSystemName: String,
        rawStem: String,
        cleanTitle: String
    ): ScrapeResult? {
        if (libretroSystemName.isBlank()) return null

        var foundCover: String? = null
        var foundSnap: String? = null

        // 1. Fast cached directory-index match (handles accents, subtitles, and region tags)
        val boxartIndex = getOrFetchDirectoryIndex(libretroSystemName, "Named_Boxarts")
        if (!boxartIndex.isNullOrEmpty()) {
            val matchedBox = findBestIndexEntry(boxartIndex, rawStem, cleanTitle)
            if (matchedBox != null) {
                foundCover = buildThumbnailUrl(libretroSystemName, "Named_Boxarts", matchedBox)
            }
        }
        val snapIndex = getOrFetchDirectoryIndex(libretroSystemName, "Named_Snaps")
        if (!snapIndex.isNullOrEmpty()) {
            val matchedSnap = findBestIndexEntry(snapIndex, rawStem, cleanTitle)
            if (matchedSnap != null) {
                foundSnap = buildThumbnailUrl(libretroSystemName, "Named_Snaps", matchedSnap)
            }
        }

        // 2. Direct candidate HEAD fallback only when directory index wasn't available or didn't match
        if (foundCover == null || foundSnap == null) {
            val names = candidateNames(rawStem, cleanTitle)
            for (candidate in names) {
                if (foundCover == null && boxartIndex.isNullOrEmpty()) {
                    val url = buildThumbnailUrl(libretroSystemName, "Named_Boxarts", candidate)
                    if (urlExists(url)) {
                        foundCover = url
                    }
                }
                if (foundSnap == null && snapIndex.isNullOrEmpty()) {
                    val url = buildThumbnailUrl(libretroSystemName, "Named_Snaps", candidate)
                    if (urlExists(url)) {
                        foundSnap = url
                    }
                }
                if ((foundCover != null || !boxartIndex.isNullOrEmpty()) &&
                    (foundSnap != null || !snapIndex.isNullOrEmpty())
                ) {
                    break
                }
            }
        }

        if (foundCover == null && foundSnap == null) return null
        return ScrapeResult(
            coverUrl = foundCover,
            screenshotUrl = foundSnap,
            sourceLabel = "Libretro"
        )
    }

    private fun urlExists(url: String): Boolean {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "InfinityFE/1.0 (Android)")
            .head()
            .build()
        return runCatching {
            client.newCall(request).execute().use { response ->
                response.isSuccessful
            }
        }.getOrDefault(false)
    }
}
