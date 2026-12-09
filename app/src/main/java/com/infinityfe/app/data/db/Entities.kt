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
    val sortOrder: Int = 0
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
    @ColumnInfo(defaultValue = "0") val fileLastModifiedMs: Long = 0L
)

@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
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
    val lastLaunchedAt: Long = 0L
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

fun canonicalRomPath(game: GameEntity): String {
    val path = game.romPath?.takeIf { it.isNotBlank() }
    if (path != null) {
        val canonical = runCatching { java.io.File(path).canonicalPath }.getOrNull() ?: path
        return "${game.platformId}:$canonical"
    }
    val uri = game.romUri?.takeIf { it.isNotBlank() }
    if (uri != null) {
        return "${game.platformId}:$uri"
    }
    return "${game.platformId}:${game.fileName}"
}

fun deduplicateGameList(games: List<GameEntity>): List<GameEntity> {
    if (games.size <= 1) return games

    val seenIds = HashSet<Long>(games.size)
    val seenCanonicalPaths = HashSet<String>(games.size)
    val seenUniqueKeys = HashSet<String>(games.size)

    val m3uBaseSet = HashSet<String>()
    val cueBaseSet = HashSet<String>()
    val disc1BaseSet = HashSet<String>()

    for (g in games) {
        val ext = g.fileName.substringAfterLast('.', "").lowercase()
        val dir = g.romPath?.let { runCatching { java.io.File(it).parent }.getOrNull() } ?: ""
        val baseName = g.fileName.substringBeforeLast('.')
            .replace(Regex("""\s*[\(\[](?:disc|disk|cd)\s*\d+[\)\]]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*-\s*(?:disc|disk|cd)\s*\d+""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*[\(\[]track\s*\d+[\)\]]""", RegexOption.IGNORE_CASE), "")
            .trim()
            .lowercase()
        val key = "${g.platformId}:$dir:$baseName"

        if (ext == "m3u") {
            m3uBaseSet += key
        } else if (ext == "cue") {
            cueBaseSet += key
        }

        val discMatch = Regex("""[\(\[](?:disc|disk|cd)\s*(\d+)[\)\]]""", RegexOption.IGNORE_CASE).find(g.fileName)
        if (discMatch?.groupValues?.getOrNull(1) == "1") {
            disc1BaseSet += key
        }
    }

    val result = ArrayList<GameEntity>(games.size)

    for (game in games) {
        // 1. Deduplicate by unique database ID
        if (game.id > 0L && !seenIds.add(game.id)) {
            continue
        }

        // 2. Deduplicate by uniqueKey
        if (game.uniqueKey.isNotBlank() && !seenUniqueKeys.add(game.uniqueKey)) {
            continue
        }

        // 3. Deduplicate by canonical file path / URI
        val canonical = canonicalRomPath(game)
        if (canonical.isNotBlank() && !seenCanonicalPaths.add(canonical)) {
            continue
        }

        // 4. Deduplicate multi-disc / cue / m3u duplicates
        val ext = game.fileName.substringAfterLast('.', "").lowercase()
        val dir = game.romPath?.let { runCatching { java.io.File(it).parent }.getOrNull() } ?: ""
        val baseName = game.fileName.substringBeforeLast('.')
            .replace(Regex("""\s*[\(\[](?:disc|disk|cd)\s*\d+[\)\]]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*-\s*(?:disc|disk|cd)\s*\d+""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*[\(\[]track\s*\d+[\)\]]""", RegexOption.IGNORE_CASE), "")
            .trim()
            .lowercase()
        val groupKey = "${game.platformId}:$dir:$baseName"

        // If an M3U exists for this game/dir, drop individual disc files (cue, chd, iso, bin, etc.)
        if (ext != "m3u" && groupKey in m3uBaseSet) {
            val hasDiscTag = game.fileName.contains(Regex("""(?:disc|disk|cd)\s*\d+""", RegexOption.IGNORE_CASE))
            if (hasDiscTag || ext == "cue") {
                continue
            }
        }

        // If a CUE exists for this game/dir, drop associated .bin, .iso, .img, .wav or track files
        if (ext in setOf("bin", "iso", "img", "wav", "raw") && groupKey in cueBaseSet) {
            continue
        }

        // If Disc 1 exists and this is Disc 2+, drop subsequent disc
        val discMatch = Regex("""[\(\[](?:disc|disk|cd)\s*(\d+)[\)\]]""", RegexOption.IGNORE_CASE).find(game.fileName)
        val discNum = discMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1
        if (discNum > 1 && groupKey in disc1BaseSet && ext != "m3u") {
            continue
        }

        result.add(game)
    }

    return result
}

