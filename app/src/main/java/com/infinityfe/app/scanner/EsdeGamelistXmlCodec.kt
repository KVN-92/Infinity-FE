package com.infinityfe.app.scanner

import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.prefs.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class EsdeExportSummary(
    val exportedPlatformCount: Int,
    val exportedGameCount: Int,
    val outputRootPath: String
)

object EsdeGamelistXmlCodec {

    fun buildPlatformGamelistXml(games: List<GameEntity>): String {
        val sb = StringBuilder(games.size * 320 + 64)
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append("<gameList>\n")
        for (game in games.sortedBy { it.fileName.lowercase() }) {
            if (game.isDemo) continue
            sb.append("  <game>\n")
            sb.append("    <path>./").append(escapeXml(game.fileName)).append("</path>\n")
            sb.append("    <name>").append(escapeXml(game.title)).append("</name>\n")
            game.synopsis?.takeIf { it.isNotBlank() }?.let {
                sb.append("    <desc>").append(escapeXml(it)).append("</desc>\n")
            }
            game.releaseDate?.takeIf { it.isNotBlank() }?.let { rawDate ->
                sb.append("    <releasedate>").append(escapeXml(toEsdeTimestamp(rawDate))).append("</releasedate>\n")
            }
            game.developer?.takeIf { it.isNotBlank() }?.let {
                sb.append("    <developer>").append(escapeXml(it)).append("</developer>\n")
            }
            game.publisher?.takeIf { it.isNotBlank() }?.let {
                sb.append("    <publisher>").append(escapeXml(it)).append("</publisher>\n")
            }
            game.genre?.takeIf { it.isNotBlank() }?.let {
                sb.append("    <genre>").append(escapeXml(it)).append("</genre>\n")
            }
            game.players?.takeIf { it.isNotBlank() }?.let {
                sb.append("    <players>").append(escapeXml(it)).append("</players>\n")
            }
            game.rating?.takeIf { it > 0f }?.let { r ->
                val normalized = if (r > 1f) (r / 5f).coerceIn(0f, 1f) else r.coerceIn(0f, 1f)
                sb.append("    <rating>").append("%.2f".format(java.util.Locale.US, normalized)).append("</rating>\n")
            }
            game.ageRating?.takeIf { it.isNotBlank() }?.let {
                sb.append("    <ageRating>").append(escapeXml(it)).append("</ageRating>\n")
            }
            if (game.isFavorite) {
                sb.append("    <favorite>true</favorite>\n")
            }
            if (game.launchCount > 0) {
                sb.append("    <playcount>").append(game.launchCount).append("</playcount>\n")
            }
            if (game.playtimeSeconds > 0L) {
                sb.append("    <gametime>").append((game.playtimeSeconds / 60L).coerceAtLeast(1L)).append("</gametime>\n")
            }
            sb.append("  </game>\n")
        }
        sb.append("</gameList>\n")
        return sb.toString()
    }

    suspend fun exportAllPlatformGamelists(
        settings: AppSettings,
        platforms: List<PlatformEntity>,
        allGames: List<GameEntity>
    ): Result<EsdeExportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val baseRoot = settings.mediaRootPath?.takeIf { it.isNotBlank() }?.let(::File)
                ?: settings.romRootPath?.takeIf { it.isNotBlank() }?.let { File(it, "ES-DE") }
                ?: throw IllegalStateException("Configure a ROM or Media folder before exporting ES-DE gamelist.xml files.")

            val gamelistsRoot = File(baseRoot, "gamelists")
            if (!gamelistsRoot.exists() && !gamelistsRoot.mkdirs()) {
                throw IllegalStateException("Unable to create ${gamelistsRoot.absolutePath}")
            }

            val platformsById = platforms.associateBy { it.id }
            val grouped = allGames.filterNot { it.isDemo }.groupBy { it.platformId }
            var platformCount = 0
            var gameCount = 0

            for ((platformId, games) in grouped) {
                if (games.isEmpty()) continue
                val folderName = platformsById[platformId]?.primaryEsdeFolder() ?: platformId.lowercase()
                val platformDir = File(gamelistsRoot, folderName)
                if (!platformDir.exists()) platformDir.mkdirs()
                val xmlFile = File(platformDir, "gamelist.xml")
                xmlFile.writeText(buildPlatformGamelistXml(games), Charsets.UTF_8)
                platformCount++
                gameCount += games.size
            }

            require(platformCount > 0) { "No scanned games available to export yet." }
            EsdeExportSummary(
                exportedPlatformCount = platformCount,
                exportedGameCount = gameCount,
                outputRootPath = gamelistsRoot.absolutePath
            )
        }
    }

    /**
     * Fast `O(platforms)` startup delta fingerprint inspecting only top-level platform folder
     * `lastModified` timestamps and direct child counts so startup stays instant and cool.
     */
    suspend fun computeRomRootsDeltaFingerprint(
        settings: AppSettings,
        platforms: List<PlatformEntity>
    ): String = withContext(Dispatchers.IO) {
        val roots = listOfNotNull(
            settings.romRootPath?.takeIf { it.isNotBlank() }?.let(::File),
            settings.secondaryRomRootPath?.takeIf { it.isNotBlank() }?.let(::File)
        ).filter { it.isDirectory && it.canRead() }

        val customDirs = platforms.mapNotNull { p ->
            p.customFolderPath?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.isDirectory && it.canRead() }
        }
        if (roots.isEmpty() && customDirs.isEmpty()) return@withContext ""

        val entries = ArrayList<String>()
        for (root in roots) {
            val subDirs = root.listFiles() ?: continue
            for (sub in subDirs) {
                if (!sub.isDirectory || RomFileParser.isIgnoredDirectory(sub.name)) continue
                val childCount = sub.list()?.size ?: 0
                entries += "${sub.absolutePath}:${sub.lastModified()}:$childCount"
            }
        }
        for (custom in customDirs) {
            val childCount = custom.list()?.size ?: 0
            entries += "${custom.absolutePath}:${custom.lastModified()}:$childCount"
        }
        entries.sorted().joinToString("|")
    }

    private fun toEsdeTimestamp(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.length >= 8 -> "${digits.substring(0, 8)}T000000"
            digits.length == 4 -> "${digits}0101T000000"
            else -> raw.trim()
        }
    }

    private fun escapeXml(input: String): String = buildString(input.length + 8) {
        for (ch in input) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }
}
