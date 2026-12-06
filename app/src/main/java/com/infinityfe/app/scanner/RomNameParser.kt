package com.infinityfe.app.scanner

data class ParsedRomName(
    val title: String,
    val sortTitle: String,
    val region: String?,
    val revision: String?,
    val rawStem: String
)

object RomNameParser {

    private val knownRegions = listOf(
        "USA", "Europe", "Japan", "World", "Korea", "Asia", "PAL", "NTSC",
        "Germany", "France", "Spain", "Italy", "Brazil", "Australia",
        "Canada", "China", "Taiwan", "Sweden", "Netherlands", "UK", "En"
    )

    private val tagRegex = Regex("""\(([^)]+)\)|\[([^\]]+)]""")
    private val revRegex = Regex("""^(Rev\s*[A-Za-z0-9.]+|v\d+(?:\.\d+)*)$""", RegexOption.IGNORE_CASE)
    private val discRegex = Regex("""^(Disc|Disk)\s*\d+$""", RegexOption.IGNORE_CASE)

    fun parseFilename(fileName: String): ParsedRomName {
        val lastDot = fileName.lastIndexOf('.')
        val rawStem = if (lastDot > 0) fileName.substring(0, lastDot) else fileName

        val foundRegions = LinkedHashSet<String>()
        var foundRevision: String? = null
        var discTag: String? = null

        val matches = tagRegex.findAll(rawStem).toList()
        for (m in matches) {
            val inner = (m.groupValues[1].ifEmpty { m.groupValues[2] }).trim()
            if (inner.isEmpty()) continue

            if (discRegex.matches(inner)) {
                discTag = inner
                continue
            }

            if (revRegex.matches(inner) && foundRevision == null) {
                foundRevision = inner
                continue
            }

            val tokens = inner.split(',', '/', '+').map { it.trim() }
            for (token in tokens) {
                val matchedRegion = knownRegions.firstOrNull { it.equals(token, ignoreCase = true) }
                if (matchedRegion != null) {
                    foundRegions += matchedRegion
                }
            }
        }

        val stripped = tagRegex.replace(rawStem, " ")
            .replace('_', ' ')
            .replace(Regex("""\s+"""), " ")
            .trim()
            .trimEnd('-', ' ')

        val normalizedTitleBase = normalizeLeadingArticle(stripped.ifEmpty { rawStem })
        val fullTitle = if (discTag != null) "$normalizedTitleBase ($discTag)" else normalizedTitleBase
        val sortTitle = buildSortTitle(fullTitle)

        return ParsedRomName(
            title = fullTitle,
            sortTitle = sortTitle,
            region = foundRegions.takeIf { it.isNotEmpty() }?.joinToString(", "),
            revision = foundRevision,
            rawStem = rawStem
        )
    }

    private fun normalizeLeadingArticle(raw: String): String {
        val articles = listOf("The", "A", "An")
        for (article in articles) {
            val suffix = ", $article"
            if (raw.endsWith(suffix, ignoreCase = true)) {
                val base = raw.dropLast(suffix.length).trim()
                return "$article $base"
            }
            val midRegex = Regex("""^(.+?),\s*$article(\s*[-:].*)$""", RegexOption.IGNORE_CASE)
            val midMatch = midRegex.matchEntire(raw)
            if (midMatch != null) {
                val base = midMatch.groupValues[1].trim()
                val rest = midMatch.groupValues[2]
                return "$article $base$rest"
            }
        }
        return raw
    }

    private fun buildSortTitle(title: String): String {
        val lower = title.lowercase()
        return when {
            lower.startsWith("the ") -> title.drop(4).trim()
            lower.startsWith("an ") -> title.drop(3).trim()
            lower.startsWith("a ") -> title.drop(2).trim()
            else -> title
        }
    }
}
