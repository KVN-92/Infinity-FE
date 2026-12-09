package com.infinityfe.app.display

import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.romm.ROMM_ALL_PLATFORMS_ID
import com.infinityfe.app.romm.ROMM_COLLECTIONS_ID
import com.infinityfe.app.romm.ROMM_FAVORITES_ID
import com.infinityfe.app.romm.RommPlatformMapper
import com.infinityfe.app.romm.RommUiState
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind

/**
 * Vertical brand / category tiers for Local Library and RomM Server console carousels.
 * Empty brand tiers are hidden automatically; consoles within Tiers 2–6 are sorted A–Z by display name.
 */
enum class ConsoleBrandTier(
    val id: String,
    val title: String,
    val badgeLabel: String,
    val accentHex: String
) {
    QUICK_VIEWS(
        id = "tier_quick_views",
        title = "Quick Views",
        badgeLabel = "QUICK",
        accentHex = "#38BDF8"
    ),
    NINTENDO(
        id = "tier_nintendo",
        title = "Nintendo",
        badgeLabel = "NINTENDO",
        accentHex = "#EF4444"
    ),
    PLAYSTATION(
        id = "tier_playstation",
        title = "PlayStation",
        badgeLabel = "SONY",
        accentHex = "#3B82F6"
    ),
    SEGA(
        id = "tier_sega",
        title = "Sega",
        badgeLabel = "SEGA",
        accentHex = "#14B8A6"
    ),
    XBOX_MICROSOFT(
        id = "tier_xbox_microsoft",
        title = "Xbox & Microsoft",
        badgeLabel = "XBOX",
        accentHex = "#22C55E"
    ),
    ATARI_ARCADE_OTHER(
        id = "tier_atari_arcade_other",
        title = "Atari, Arcade & Other",
        badgeLabel = "OTHER",
        accentHex = "#F59E0B"
    )
}

data class ConsoleTierGroup(
    val tier: ConsoleBrandTier,
    val tiles: List<ConsoleTileInfo>
)

private val nintendoPlatformKeys = setOf(
    "nes", "famicom", "fc", "fds", "famicom-disk-system",
    "snes", "sfc", "sfam", "superfamicom", "super-famicom", "snesmsu1", "satellaview", "sufami",
    "n64", "nintendo64", "nintendo-64", "n64dd",
    "gc", "ngc", "gamecube", "nintendo-gamecube",
    "wii", "nintendowii", "nintendo-wii",
    "wiiu", "wii-u", "nintendo-wii-u",
    "switch", "ns", "nsw", "nintendo-switch",
    "gb", "gameboy", "game-boy",
    "gbc", "gameboycolor", "game-boy-color",
    "gba", "gameboyadvance", "game-boy-advance",
    "nds", "ds", "dsi", "nintendods", "nintendo-ds", "nintendo-dsi",
    "n3ds", "3ds", "nintendo3ds", "nintendo-3ds", "new-nintendo-3ds",
    "virtualboy", "vb", "virtual-boy",
    "pokemini", "pokemon-mini", "gameandwatch", "gaw"
)

private val playstationPlatformKeys = setOf(
    "psx", "ps1", "ps", "psone", "playstation",
    "ps2", "playstation2", "playstation-2",
    "ps3", "playstation3", "playstation-3",
    "ps4", "playstation4", "playstation-4",
    "ps5", "playstation5", "playstation-5",
    "psp", "playstationportable", "playstation-portable",
    "psvita", "vita", "playstationvita", "playstation-vita",
    "pocketstation"
)

private val segaPlatformKeys = setOf(
    "sg-1000", "sg1000",
    "mastersystem", "sms", "ms", "sega-master-system",
    "gamegear", "gg", "sega-game-gear",
    "megadrive", "genesis", "md", "gen", "genesis-slash-megadrive", "sega-mega-drive", "sega-genesis",
    "segacd", "megacd", "scd", "sega-cd", "mega-cd",
    "sega32x", "32x", "sega-32x",
    "saturn", "segasaturn", "sega-saturn",
    "dreamcast", "dc", "sega-dreamcast",
    "naomi", "atomiswave", "model2", "model3", "segapico"
)

private val xboxMicrosoftPlatformKeys = setOf(
    "xbox",
    "xbox360", "x360", "xbox-360",
    "xboxone", "xbox-one",
    "xboxseries", "xbox-series", "xbox-series-x", "xbox-series-s",
    "msx", "msx1", "msx2", "msx2+",
    "dos", "ms-dos", "windows", "win"
)

fun classifyPlatformBrandTier(
    idOrSlug: String,
    manufacturer: String = "",
    displayName: String = ""
): ConsoleBrandTier {
    val key = idOrSlug.trim().lowercase()
    val mfg = manufacturer.trim().lowercase()
    val name = displayName.trim().lowercase()

    if (key in nintendoPlatformKeys ||
        mfg.contains("nintendo") ||
        name.startsWith("nintendo") ||
        name.startsWith("super nintendo") ||
        name.contains("game boy") ||
        name.contains("gamecube") ||
        name.contains("famicom") ||
        name.contains("virtual boy") ||
        name == "3ds" || name == "ds" || name == "nes" || name == "snes" || name == "n64" ||
        name == "gb" || name == "gbc" || name == "gba" || name == "wii" || name == "wii u" || name == "switch"
    ) {
        return ConsoleBrandTier.NINTENDO
    }

    if (key in playstationPlatformKeys ||
        mfg.contains("sony") ||
        name.contains("playstation") ||
        name == "ps1" || name == "ps2" || name == "ps3" || name == "ps4" || name == "ps5" ||
        name == "psp" || name == "ps vita" || name == "psx" || name == "vita"
    ) {
        return ConsoleBrandTier.PLAYSTATION
    }

    if (key in segaPlatformKeys ||
        mfg.contains("sega") ||
        name.contains("sega") ||
        name.contains("dreamcast") ||
        name.contains("game gear") ||
        name.contains("genesis") ||
        name.contains("mega drive") ||
        name.contains("master system") ||
        name.contains("saturn") ||
        name == "32x"
    ) {
        return ConsoleBrandTier.SEGA
    }

    if (key in xboxMicrosoftPlatformKeys ||
        mfg.contains("microsoft") ||
        name.contains("xbox") ||
        name.contains("ms-dos") ||
        name.startsWith("microsoft ")
    ) {
        return ConsoleBrandTier.XBOX_MICROSOFT
    }

    return ConsoleBrandTier.ATARI_ARCADE_OTHER
}

fun classifyBrandTier(tile: ConsoleTileInfo): ConsoleBrandTier {
    return when (tile.kind) {
        ConsoleTileKind.ALL_GAMES_FOLDER,
        ConsoleTileKind.FAVORITES_FOLDER,
        ConsoleTileKind.RECENT_FOLDER,
        ConsoleTileKind.COLLECTIONS_FOLDER -> ConsoleBrandTier.QUICK_VIEWS
        ConsoleTileKind.ANDROID_GAMES,
        ConsoleTileKind.CUSTOM_FOLDER -> ConsoleBrandTier.ATARI_ARCADE_OTHER
        ConsoleTileKind.CONSOLES_FOLDER,
        ConsoleTileKind.CONSOLE_CATEGORY -> ConsoleBrandTier.QUICK_VIEWS
        ConsoleTileKind.ROM_PLATFORM -> classifyPlatformBrandTier(
            idOrSlug = tile.silhouetteId.ifBlank { tile.id },
            manufacturer = tile.manufacturer,
            displayName = tile.displayName
        )
    }
}

private fun quickViewSortRank(tile: ConsoleTileInfo): Int = when (tile.kind) {
    ConsoleTileKind.ALL_GAMES_FOLDER -> 0
    ConsoleTileKind.FAVORITES_FOLDER -> 1
    ConsoleTileKind.COLLECTIONS_FOLDER -> 2
    ConsoleTileKind.RECENT_FOLDER -> 3
    else -> 4
}

/**
 * Groups console cards into clean vertical brand/category tiers:
 * - Empty brand tiers are hidden.
 * - Tier 1 (Quick Views) keeps canonical Quick View ordering (All / All Platforms, Favorites, Collections, Recent).
 * - Tiers 2–6 sort consoles alphabetically (A–Z by display name, case-insensitive).
 */
fun groupConsolesIntoBrandTiers(tiles: List<ConsoleTileInfo>): List<ConsoleTierGroup> {
    if (tiles.isEmpty()) return emptyList()
    val grouped = tiles.distinctBy { it.id }.groupBy { classifyBrandTier(it) }
    val alphaComparator = compareBy<ConsoleTileInfo, String>(String.CASE_INSENSITIVE_ORDER) { it.displayName }
        .thenBy { it.id }

    return ConsoleBrandTier.entries.mapNotNull { tier ->
        val raw = grouped[tier].orEmpty()
        if (raw.isEmpty()) {
            null
        } else {
            val ordered = if (tier == ConsoleBrandTier.QUICK_VIEWS) {
                raw.sortedWith(
                    compareBy<ConsoleTileInfo> { quickViewSortRank(it) }
                        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.displayName }
                )
            } else {
                raw.sortedWith(alphaComparator)
            }
            ConsoleTierGroup(tier = tier, tiles = ordered)
        }
    }
}

const val ROMM_TILE_ID_PREFIX = "romm_plat_"

fun rommPlatformTileId(platformId: Int): String = "$ROMM_TILE_ID_PREFIX$platformId"

fun parseRommPlatformTileId(tileId: String?): Int? =
    tileId?.takeIf { it.startsWith(ROMM_TILE_ID_PREFIX) }
        ?.removePrefix(ROMM_TILE_ID_PREFIX)
        ?.toIntOrNull()

fun buildRommConsoleTiles(
    rommState: RommUiState,
    localPlatforms: List<PlatformEntity>
): List<ConsoleTileInfo> {
    if (!rommState.isConnected) return emptyList()

    val totalRoms = rommState.platforms.sumOf { it.romCount }
    val allPlatformsTile = ConsoleTileInfo(
        id = rommPlatformTileId(ROMM_ALL_PLATFORMS_ID),
        silhouetteId = ALL_GAMES_FOLDER_ID,
        displayName = "All Platforms",
        shortName = "ALL",
        manufacturer = "RomM Server",
        releaseYear = 0,
        accentHex = "#38BDF8",
        gameCount = totalRoms,
        totalPlaytimeSeconds = 0L,
        usesDualScreen = false,
        previewCovers = emptyList(),
        kind = ConsoleTileKind.ALL_GAMES_FOLDER,
        subtitle = "$totalRoms ${if (totalRoms == 1) "ROM" else "ROMs"}"
    )
    val favoritesTile = ConsoleTileInfo(
        id = rommPlatformTileId(ROMM_FAVORITES_ID),
        silhouetteId = FAVORITES_FOLDER_ID,
        displayName = "Favorites",
        shortName = "FAV",
        manufacturer = "RomM Server",
        releaseYear = 0,
        accentHex = "#E879F9",
        gameCount = if (rommState.openedPlatformId == ROMM_FAVORITES_ID) rommState.totalRoms else 0,
        totalPlaytimeSeconds = 0L,
        usesDualScreen = false,
        previewCovers = emptyList(),
        kind = ConsoleTileKind.FAVORITES_FOLDER,
        subtitle = "Server Favs"
    )
    val colCount = rommState.collections.size
    val collectionsTile = ConsoleTileInfo(
        id = rommPlatformTileId(ROMM_COLLECTIONS_ID),
        silhouetteId = COLLECTIONS_FOLDER_ID,
        displayName = "Collections",
        shortName = "LISTS",
        manufacturer = "RomM Server",
        releaseYear = 0,
        accentHex = "#A855F7",
        gameCount = colCount,
        totalPlaytimeSeconds = 0L,
        usesDualScreen = false,
        previewCovers = emptyList(),
        kind = ConsoleTileKind.COLLECTIONS_FOLDER,
        subtitle = "$colCount ${if (colCount == 1) "list" else "lists"}"
    )

    val platformTiles = rommState.platforms
        .distinctBy { it.id }
        .map { plat ->
            val mappedLocal = RommPlatformMapper.resolveLocalPlatform(
                rommSlug = plat.slug,
                rommFsSlug = plat.fsSlug,
                rommName = plat.name,
                localPlatforms = localPlatforms
            )
            val resolvedSilhouetteId = mappedLocal?.id
                ?: plat.slug.ifBlank { plat.fsSlug }.lowercase()
            val resolvedManufacturer = mappedLocal?.manufacturer
                ?: inferManufacturerFallback(resolvedSilhouetteId, plat.name)
            val tier = classifyPlatformBrandTier(
                idOrSlug = resolvedSilhouetteId,
                manufacturer = resolvedManufacturer,
                displayName = plat.name
            )
            ConsoleTileInfo(
                id = rommPlatformTileId(plat.id),
                silhouetteId = resolvedSilhouetteId,
                displayName = plat.name,
                shortName = mappedLocal?.shortName ?: plat.slug.uppercase().take(8).ifBlank { "ROMM" },
                manufacturer = resolvedManufacturer,
                releaseYear = mappedLocal?.releaseYear ?: 0,
                accentHex = mappedLocal?.accentHex ?: tier.accentHex,
                gameCount = plat.romCount,
                totalPlaytimeSeconds = 0L,
                usesDualScreen = mappedLocal?.usesDualScreenByDefault ?: false,
                previewCovers = emptyList(),
                kind = ConsoleTileKind.ROM_PLATFORM,
                subtitle = "${plat.romCount} ${if (plat.romCount == 1) "ROM" else "ROMs"}"
            )
        }

    return listOf(allPlatformsTile, favoritesTile, collectionsTile) + platformTiles
}

private fun inferManufacturerFallback(slug: String, name: String): String {
    return when (classifyPlatformBrandTier(slug, "", name)) {
        ConsoleBrandTier.NINTENDO -> "Nintendo"
        ConsoleBrandTier.PLAYSTATION -> "Sony"
        ConsoleBrandTier.SEGA -> "Sega"
        ConsoleBrandTier.XBOX_MICROSOFT -> "Microsoft"
        else -> "RomM Server"
    }
}

/**
 * Resolves horizontal Left/Right navigation within the active tier's carousel row.
 * Returns Pair(targetTileId, targetTierId) or null if tiers are empty.
 */
fun resolveHorizontalTierMove(
    tiers: List<ConsoleTierGroup>,
    currentTileId: String?,
    deltaX: Int
): Pair<String, String>? {
    if (tiers.isEmpty()) return null
    val activeTier = tiers.firstOrNull { grp -> grp.tiles.any { it.id == currentTileId } }
        ?: tiers.first()
    val idx = activeTier.tiles.indexOfFirst { it.id == currentTileId }.coerceAtLeast(0)
    val nextIdx = (idx + deltaX).coerceIn(0, activeTier.tiles.lastIndex)
    return activeTier.tiles[nextIdx].id to activeTier.tier.id
}

/**
 * Resolves vertical Up/Down navigation across brand tiers.
 * Restores the target tier's remembered active card if available, otherwise selects its first card.
 * Returns Pair(targetTileId, targetTierId) or null if tiers are empty.
 */
fun resolveVerticalTierMove(
    tiers: List<ConsoleTierGroup>,
    currentTileId: String?,
    rememberedTileIdByTier: Map<String, String>,
    deltaTier: Int
): Pair<String, String>? {
    if (tiers.isEmpty()) return null
    val currentTierIdx = tiers.indexOfFirst { grp -> grp.tiles.any { it.id == currentTileId } }
        .coerceAtLeast(0)
    val nextTierIdx = (currentTierIdx + deltaTier).coerceIn(0, tiers.lastIndex)
    val targetTier = tiers[nextTierIdx]
    val rememberedId = rememberedTileIdByTier[targetTier.tier.id]
    val targetTile = targetTier.tiles.firstOrNull { it.id == rememberedId }
        ?: targetTier.tiles.first()
    return targetTile.id to targetTier.tier.id
}

/**
 * Resolves L1/R1 wrapped tier jumping across brand tiers.
 */
fun resolveWrappedTierJump(
    tiers: List<ConsoleTierGroup>,
    currentTileId: String?,
    rememberedTileIdByTier: Map<String, String>,
    deltaTier: Int
): Pair<String, String>? {
    if (tiers.isEmpty()) return null
    val currentTierIdx = tiers.indexOfFirst { grp -> grp.tiles.any { it.id == currentTileId } }
        .coerceAtLeast(0)
    val nextTierIdx = (currentTierIdx + deltaTier).mod(tiers.size)
    val targetTier = tiers[nextTierIdx]
    val rememberedId = rememberedTileIdByTier[targetTier.tier.id]
    val targetTile = targetTier.tiles.firstOrNull { it.id == rememberedId }
        ?: targetTier.tiles.first()
    return targetTile.id to targetTier.tier.id
}
