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
    }

    fun scrape(
        libretroSystemName: String,
        rawStem: String,
        cleanTitle: String
    ): ScrapeResult? {
        if (libretroSystemName.isBlank()) return null
        val names = candidateNames(rawStem, cleanTitle)
        var foundCover: String? = null
        var foundSnap: String? = null

        for (candidate in names) {
            if (foundCover == null) {
                val url = buildThumbnailUrl(libretroSystemName, "Named_Boxarts", candidate)
                if (urlExists(url)) {
                    foundCover = url
                }
            }
            if (foundSnap == null) {
                val url = buildThumbnailUrl(libretroSystemName, "Named_Snaps", candidate)
                if (urlExists(url)) {
                    foundSnap = url
                }
            }
            if (foundCover != null && foundSnap != null) break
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
            .head()
            .build()
        return runCatching {
            client.newCall(request).execute().use { response ->
                response.isSuccessful
            }
        }.getOrDefault(false)
    }
}
