package com.infinityfe.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "platforms")
data class PlatformEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val shortName: String,
    val manufacturer: String,
    val releaseYear: Int,
    val folderNamesCsv: String,
    val extensionsCsv: String,
    val customFolderPath: String? = null,
    val customTreeUri: String? = null,
    val defaultEmulatorId: String? = null,
    val accentHex: String = "#38BDF8",
    val usesDualScreenByDefault: Boolean = false,
    val libretroSystemName: String = "",
    val screenScraperSystemId: Int = 0,
    val sortOrder: Int = 0,
    @ColumnInfo(defaultValue = "0") val childAllowedMask: Int = 0
) {
    fun folderAliases(): List<String> =
        folderNamesCsv.split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }

    fun primaryEsdeFolder(): String =
        folderAliases().firstOrNull() ?: id.lowercase()

    fun supportedExtensions(): Set<String> =
        extensionsCsv.split(',').map { it.trim().lowercase().removePrefix(".") }.filter { it.isNotEmpty() }.toSet()
}

@Entity(
    tableName = "games",
    indices = [
        Index(value = ["uniqueKey"], unique = true),
        Index(value = ["platformId"])
    ]
)
data class GameEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val platformId: String,
    val uniqueKey: String,
    val title: String,
    val sortTitle: String,
    val romPath: String? = null,
    val romUri: String? = null,
    val fileName: String,
    val region: String? = null,
    val revision: String? = null,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val isDemo: Boolean = false,
    val lastPlayedAt: Long = 0L,
    val playtimeSeconds: Long = 0L,
    val launchCount: Int = 0,
    val emulatorOverrideId: String? = null,
    val notes: String = "",
    val coverArtPath: String? = null,
    val heroArtPath: String? = null,
    val logoPath: String? = null,
    val screenshotPath: String? = null,
    val synopsis: String? = null,
    val developer: String? = null,
    val publisher: String? = null,
    val releaseDate: String? = null,
    val genre: String? = null,
    val players: String? = null,
    val rating: Float? = null,
    @ColumnInfo(defaultValue = "0") val fileSizeBytes: Long = 0L,
    @ColumnInfo(defaultValue = "0") val fileLastModifiedMs: Long = 0L,
    @ColumnInfo(defaultValue = "'UNPLAYED'") val completionStatus: String = "UNPLAYED",
    @ColumnInfo(defaultValue = "0") val isMetadataCustomized: Boolean = false,
    @ColumnInfo(defaultValue = "'AUTO'") val preferredDisplayTarget: String = "AUTO",
    val retroArchConfigPath: String? = null,
    @ColumnInfo(defaultValue = "''") val referenceImagePathsCsv: String = "",
    @ColumnInfo(defaultValue = "0") val childAllowedMask: Int = 0,
    @ColumnInfo(defaultValue = "0") val childFavoriteMask: Int = 0,
    val ageRating: String? = null,
    @ColumnInfo(defaultValue = "0") val childManualAllowMask: Int = 0,
    @ColumnInfo(defaultValue = "0") val childManualBlockMask: Int = 0
)

@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0") val childAllowedMask: Int = 0
)

@Entity(
    tableName = "game_collection_cross_ref",
    primaryKeys = ["collectionId", "gameId"],
    indices = [Index(value = ["gameId"])],
    foreignKeys = [
        ForeignKey(
            entity = CollectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["collectionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["gameId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class GameCollectionCrossRef(
    val collectionId: Long,
    val gameId: Long,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_emulators")
data class CustomEmulatorEntity(
    @PrimaryKey val id: String,
    val name: String,
    val packageName: String,
    val activityName: String = "",
    val action: String = "android.intent.action.VIEW",
    val uriMode: String = "CONTENT_URI_DATA",
    val pathExtraKey: String? = null,
    val corePath: String? = null,
    val supportedPlatformIdsCsv: String = "",
    val usesDualScreen: Boolean = false
)

@Entity(tableName = "app_preferences")
data class AppPreferenceEntity(
    @PrimaryKey val packageName: String,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val isPinnedGame: Boolean = false,
    val preferredDisplayMode: String = "AUTO",
    val launchCount: Int = 0,
    val lastLaunchedAt: Long = 0L,
    @ColumnInfo(defaultValue = "0") val childAllowedMask: Int = 0,
    @ColumnInfo(defaultValue = "0") val childFavoriteMask: Int = 0
)

@Entity(tableName = "app_folders")
data class AppFolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val accentHex: String = "#38BDF8",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "app_folder_cross_ref",
    primaryKeys = ["folderId", "packageName"],
    indices = [Index(value = ["packageName"])],
    foreignKeys = [
        ForeignKey(
            entity = AppFolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class AppFolderCrossRef(
    val folderId: Long,
    val packageName: String,
    val addedAt: Long = System.currentTimeMillis()
)

data class PlatformWithCount(
    @Embedded val platform: PlatformEntity,
    val gameCount: Int
)

data class CollectionWithCount(
    @Embedded val collection: CollectionEntity,
    val gameCount: Int
)

@Entity(
    tableName = "download_items",
    indices = [
        Index(value = ["status"]),
        Index(value = ["rommRomId"])
    ]
)
data class DownloadItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rommRomId: Int,
    val title: String,
    val fileName: String,
    val platformId: String,
    val platformName: String,
    val rommPlatformSlug: String,
    val downloadUrl: String,
    val coverUrl: String? = null,
    val destinationPath: String = "",
    val totalBytes: Long = 0L,
    val downloadedBytes: Long = 0L,
    val status: String = "QUEUED",
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val localGameId: Long? = null
)

@Entity(
    tableName = "planned_achievements",
    indices = [
        Index(value = ["gameId"]),
        Index(value = ["priority"])
    ]
)
data class PlannedAchievementEntity(
    @PrimaryKey val achievementId: Int,
    val gameId: Int,
    val gameTitle: String,
    val consoleName: String,
    val title: String,
    val description: String,
    val points: Int,
    val trueRatio: Int,
    val achievementType: String? = null,
    val badgeName: String,
    val unlockRatePercent: Float = 0f,
    val priority: Int = 1,
    val note: String = "",
    val addedAt: Long = System.currentTimeMillis(),
    val isCompleted: Boolean = false
)

private val DISC_BRACKET_REGEX = Regex("""\s*[\(\[](?:disc|disk|cd)\s*\d+[\)\]]""", RegexOption.IGNORE_CASE)
private val DISC_DASH_REGEX = Regex("""\s*-\s*(?:disc|disk|cd)\s*\d+""", RegexOption.IGNORE_CASE)
private val TRACK_BRACKET_REGEX = Regex("""\s*[\(\[]track\s*\d+[\)\]]""", RegexOption.IGNORE_CASE)
private val DISC_NUMBER_REGEX = Regex("""[\(\[](?:disc|disk|cd)\s*(\d+)[\)\]]""", RegexOption.IGNORE_CASE)
private val DISC_TAG_REGEX = Regex("""(?:disc|disk|cd)\s*\d+""", RegexOption.IGNORE_CASE)
private val CUE_SUPPRESSED_EXTENSIONS = setOf("bin", "iso", "img", "wav", "raw")

/**
 * Pure lexical path normalizer (avoids blocking POSIX `realpath` filesystem syscalls
 * on every reactive database emission).
 */
internal fun normalizeLexicalPath(rawPath: String): String {
    val trimmed = rawPath.trim()
    if (trimmed.isEmpty() || trimmed.contains("://")) return trimmed
    val normalizedSlashes = trimmed.replace('\\', '/')
    val isAbsolute = normalizedSlashes.startsWith("/")
    val parts = ArrayList<String>()
    var start = 0
    val len = normalizedSlashes.length
    while (start < len) {
        while (start < len && normalizedSlashes[start] == '/') start++
        if (start >= len) break
        var end = start
        while (end < len && normalizedSlashes[end] != '/') end++
        val segment = normalizedSlashes.substring(start, end)
        when (segment) {
            "." -> Unit
            ".." -> if (parts.isNotEmpty() && parts.last() != "..") {
                parts.removeAt(parts.lastIndex)
            } else if (!isAbsolute) {
                parts.add("..")
            }
            else -> parts.add(segment)
        }
        start = end + 1
    }
    val joined = parts.joinToString("/")
    return if (isAbsolute) "/$joined" else joined
}

private fun parentDirOf(path: String?): String {
    if (path.isNullOrBlank()) return ""
    val normalized = normalizeLexicalPath(path)
    val slashIdx = normalized.lastIndexOf('/')
    return if (slashIdx > 0) normalized.substring(0, slashIdx) else ""
}

private fun extractBaseTitleKey(fileName: String): String {
    val withoutExt = fileName.substringBeforeLast('.')
    return withoutExt
        .replace(DISC_BRACKET_REGEX, "")
        .replace(DISC_DASH_REGEX, "")
        .replace(TRACK_BRACKET_REGEX, "")
        .trim()
        .lowercase()
}

fun canonicalRomPath(game: GameEntity): String {
    val path = game.romPath?.takeIf { it.isNotBlank() }
    if (path != null) {
        return "${game.platformId}:${normalizeLexicalPath(path)}"
    }
    val uri = game.romUri?.takeIf { it.isNotBlank() }
    if (uri != null) {
        return "${game.platformId}:$uri"
    }
    return "${game.platformId}:${game.fileName}"
}

fun deduplicateGameList(games: List<GameEntity>): List<GameEntity> {
    if (games.size <= 1) return games

    val size = games.size
    val exts = arrayOfNulls<String>(size)
    val groupKeys = arrayOfNulls<String>(size)
    val discNums = IntArray(size)

    val m3uBaseSet = HashSet<String>()
    val cueBaseSet = HashSet<String>()
    val disc1BaseSet = HashSet<String>()

    for (i in 0 until size) {
        val g = games[i]
        val ext = g.fileName.substringAfterLast('.', "").lowercase()
        val dir = parentDirOf(g.romPath)
        val baseName = extractBaseTitleKey(g.fileName)
        val key = "${g.platformId}:$dir:$baseName"
        exts[i] = ext
        groupKeys[i] = key

        if (ext == "m3u") {
            m3uBaseSet += key
        } else if (ext == "cue") {
            cueBaseSet += key
        }

        val discMatch = DISC_NUMBER_REGEX.find(g.fileName)
        val discNum = discMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1
        discNums[i] = discNum
        if (discMatch != null && discNum == 1) {
            disc1BaseSet += key
        }
    }

    val seenIds = HashSet<Long>(size)
    val seenCanonicalPaths = HashSet<String>(size)
    val seenUniqueKeys = HashSet<String>(size)
    val result = ArrayList<GameEntity>(size)

    for (i in 0 until size) {
        val game = games[i]

        // 1. Deduplicate by unique database ID
        if (game.id > 0L && !seenIds.add(game.id)) {
            continue
        }

        // 2. Deduplicate by uniqueKey
        if (game.uniqueKey.isNotBlank() && !seenUniqueKeys.add(game.uniqueKey)) {
            continue
        }

        // 3. Deduplicate by normalized file path / URI
        val canonical = canonicalRomPath(game)
        if (canonical.isNotBlank() && !seenCanonicalPaths.add(canonical)) {
            continue
        }

        // 4. Deduplicate multi-disc / cue / m3u duplicates using precomputed metadata
        val ext = exts[i] ?: ""
        val groupKey = groupKeys[i] ?: ""

        // If an M3U exists for this game/dir, drop individual disc files (cue, chd, iso, bin, etc.)
        if (ext != "m3u" && groupKey in m3uBaseSet) {
            if (ext == "cue" || DISC_TAG_REGEX.containsMatchIn(game.fileName)) {
                continue
            }
        }

        // If a CUE exists for this game/dir, drop associated .bin, .iso, .img, .wav or raw files
        if (ext in CUE_SUPPRESSED_EXTENSIONS && groupKey in cueBaseSet) {
            continue
        }

        // If Disc 1 exists and this is Disc 2+, drop subsequent disc
        if (discNums[i] > 1 && groupKey in disc1BaseSet && ext != "m3u") {
            continue
        }

        result.add(game)
    }

    return result
}

data class MultiDiscEntry(
    val discNumber: Int,
    val label: String,
    val fileName: String,
    val romPath: String?,
    val romUri: String?,
    val gameId: Long
)

fun extractDiscNumber(fileName: String): Int? =
    DISC_NUMBER_REGEX.find(fileName)?.groupValues?.getOrNull(1)?.toIntOrNull()

fun baseMultiDiscTitleKey(fileName: String): String = extractBaseTitleKey(fileName)

/**
 * Resolves all sibling disc entries (`Disc 1..N`) sharing the same platform, parent directory,
 * and normalized base title as [primary]. Also inspects [primary]'s parent folder on disk when
 * available so `Disc 2..N` are discovered even when the scanner collapsed multi-disc files into
 * a single `Disc 1` database entry.
 */
fun findMultiDiscSiblings(
    primary: GameEntity,
    rawPlatformGames: List<GameEntity>,
    allowedExtensions: Set<String>? = null
): List<MultiDiscEntry> {
    val primaryExt = primary.fileName.substringAfterLast('.', "").lowercase()
    if (primaryExt == "m3u") return emptyList()
    val targetDir = parentDirOf(primary.romPath)
    val targetBase = extractBaseTitleKey(primary.fileName)
    if (targetBase.isEmpty()) return emptyList()

    val candidates = ArrayList<GameEntity>()
    rawPlatformGames.forEach { candidate ->
        if (candidate.platformId != primary.platformId) return@forEach
        val ext = candidate.fileName.substringAfterLast('.', "").lowercase()
        if (ext == "m3u") return@forEach
        if (parentDirOf(candidate.romPath) == targetDir &&
            extractBaseTitleKey(candidate.fileName) == targetBase
        ) {
            candidates += candidate
        }
    }

    // Discover on-disk sibling discs when scanner collapsed Disc 2..N out of the DB
    val primaryPath = primary.romPath?.takeIf { it.isNotBlank() }
    val parentFolder = primaryPath?.let { java.io.File(it).parentFile }
    if (parentFolder != null && parentFolder.isDirectory && parentFolder.canRead()) {
        val knownNamesLower = candidates.mapTo(HashSet()) { it.fileName.lowercase() }
        val defaultDiscExts = allowedExtensions ?: setOf(
            "cue", "chd", "iso", "rvz", "gcm", "cso", "pbp", "gdi", "cdi", "bin", "img", "mdf"
        )
        parentFolder.listFiles()?.forEach { siblingFile ->
            if (!siblingFile.isFile || siblingFile.name.startsWith(".")) return@forEach
            val nameLower = siblingFile.name.lowercase()
            if (nameLower in knownNamesLower) return@forEach
            val ext = siblingFile.extension.lowercase()
            if (ext == "m3u" || ext !in defaultDiscExts) return@forEach
            if (extractDiscNumber(siblingFile.name) == null) return@forEach
            if (extractBaseTitleKey(siblingFile.name) == targetBase) {
                candidates += primary.copy(
                    id = if (siblingFile.name.equals(primary.fileName, ignoreCase = true)) primary.id else 0L,
                    romPath = siblingFile.absolutePath,
                    romUri = null,
                    fileName = siblingFile.name
                )
                knownNamesLower += nameLower
            }
        }
    }

    if (candidates.size <= 1) return emptyList()

    val hasCue = candidates.any { it.fileName.substringAfterLast('.', "").equals("cue", ignoreCase = true) }
    val filtered = if (hasCue) {
        candidates.filterNot {
            it.fileName.substringAfterLast('.', "").lowercase() in CUE_SUPPRESSED_EXTENSIONS
        }
    } else {
        candidates
    }
    val byDisc = LinkedHashMap<Int, MultiDiscEntry>()
    filtered.sortedWith(
        compareBy<GameEntity> { extractDiscNumber(it.fileName) ?: Int.MAX_VALUE }
            .thenBy { if (it.id > 0L) 0 else 1 }
            .thenBy { it.fileName.lowercase() }
    ).forEach { candidate ->
        val discNo = extractDiscNumber(candidate.fileName) ?: return@forEach
        if (!byDisc.containsKey(discNo)) {
            byDisc[discNo] = MultiDiscEntry(
                discNumber = discNo,
                label = "Disc $discNo",
                fileName = candidate.fileName,
                romPath = candidate.romPath,
                romUri = candidate.romUri,
                gameId = candidate.id.takeIf { it > 0L } ?: primary.id
            )
        }
    }
    return if (byDisc.size > 1) byDisc.values.toList() else emptyList()
}

private val REGION_CLONE_STRIP_TAGS_REGEX = Regex("""[\(\[][^\)\]]*[\)\]]""")
private val REGION_CLONE_NON_ALNUM_REGEX = Regex("""[^a-z0-9]+""")

private fun canonicalRegionBucket(game: GameEntity): String {
    val raw = buildString {
        if (!game.region.isNullOrBlank()) append(game.region).append(' ')
        append(game.fileName)
    }.lowercase()
    return when {
        raw.contains("usa") || raw.contains("(u)") || raw.contains("ntsc-u") || raw.contains("north america") -> "USA"
        raw.contains("world") || raw.contains("(w)") -> "WORLD"
        raw.contains("europe") || raw.contains("eur") || raw.contains("(e)") || raw.contains("pal") || raw.contains("uk") -> "EUROPE"
        raw.contains("japan") || raw.contains("jpn") || raw.contains("(j)") || raw.contains("ntsc-j") -> "JAPAN"
        else -> "OTHER"
    }
}

/**
 * Collapses regional/revision duplicates of the same title on the same console into a single
 * preferred entry according to [preferredRegionOrder] (e.g. `["USA", "WORLD", "EUROPE", "JAPAN"]`),
 * while always preserving favorites or games with active user progress if tied or preferred.
 */
fun collapseRegionClones(
    games: List<GameEntity>,
    preferredRegionOrder: List<String>
): List<GameEntity> {
    if (games.size <= 1) return games
    val normalizedOrder = preferredRegionOrder.map { it.trim().uppercase() }.filter { it.isNotEmpty() }
    val grouped = LinkedHashMap<String, MutableList<GameEntity>>(games.size)
    for (game in games) {
        val cleanTitle = game.title
            .replace(REGION_CLONE_STRIP_TAGS_REGEX, " ")
            .lowercase()
            .replace(REGION_CLONE_NON_ALNUM_REGEX, "")
            .ifBlank { game.fileName.lowercase() }
        val key = "${game.platformId}::$cleanTitle"
        grouped.getOrPut(key) { ArrayList(2) }.add(game)
    }

    val collapsed = ArrayList<GameEntity>(grouped.size)
    for (group in grouped.values) {
        if (group.size == 1) {
            collapsed += group[0]
        } else {
            val winner = group.minWith(
                compareBy<GameEntity> { candidate ->
                    // Never hide a user-favorited or actively played dump behind an unplayed clone
                    when {
                        candidate.isFavorite -> 0
                        candidate.playtimeSeconds > 0L || candidate.lastPlayedAt > 0L -> 1
                        else -> 2
                    }
                }.thenBy { candidate ->
                    val bucket = canonicalRegionBucket(candidate)
                    val idx = normalizedOrder.indexOf(bucket)
                    if (idx >= 0) idx else normalizedOrder.size + 1
                }.thenByDescending { candidate ->
                    // Prefer higher revision / non-beta dumps
                    val lower = candidate.fileName.lowercase()
                    var score = 0
                    if (!lower.contains("beta") && !lower.contains("proto") && !lower.contains("demo")) score += 10
                    if (lower.contains("rev ") || lower.contains("(v1.") || lower.contains("(v2.")) score += 2
                    if (!candidate.coverArtPath.isNullOrBlank()) score += 1
                    score
                }.thenBy { it.fileName.lowercase() }
            )
            collapsed += winner
        }
    }
    return collapsed
}



