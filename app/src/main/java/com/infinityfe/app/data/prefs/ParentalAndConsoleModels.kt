package com.infinityfe.app.data.prefs

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom

const val MAX_CHILD_PROFILES = 3

enum class ChildProfileIcon(val displayLabel: String) {
    STAR("Star"),
    ROCKET("Rocket"),
    GAMEPAD("Gamepad"),
    CROWN("Crown"),
    ROBOT("Robot"),
    SHIELD("Hero Shield");

    fun next(): ChildProfileIcon {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }

    companion object {
        fun fromRaw(raw: String?): ChildProfileIcon {
            if (raw.isNullOrBlank()) return STAR
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: STAR
        }
    }
}

enum class KidOsWorld(
    val displayLabel: String,
    val shortLabel: String,
    val subtitle: String,
    val baseBgHex: String,
    val surfaceTopHex: String,
    val surfaceBottomHex: String,
    val primaryHex: String,
    val secondaryHex: String,
    val isKidThemed: Boolean = true
) {
    STARRY_SPACE(
        displayLabel = "Starry Space",
        shortLabel = "Space",
        subtitle = "Cozy midnight cosmos with twinkling pastel stars and rocket glow",
        baseBgHex = "#070B1E",
        surfaceTopHex = "#131C3D",
        surfaceBottomHex = "#0A1026",
        primaryHex = "#38BDF8",
        secondaryHex = "#A855F7"
    ),
    CANDY_ARCADE(
        displayLabel = "Candy Arcade",
        shortLabel = "Arcade",
        subtitle = "Playful berry-plum arcade bubbles with bubblegum & cyan pops",
        baseBgHex = "#12081F",
        surfaceTopHex = "#24113A",
        surfaceBottomHex = "#150A24",
        primaryHex = "#FB7185",
        secondaryHex = "#22D3EE"
    ),
    SUNNY_TOYBOX(
        displayLabel = "Sunny Toybox",
        shortLabel = "Toybox",
        subtitle = "Warm twilight toy blocks with sunny gold, coral & mint accents",
        baseBgHex = "#091426",
        surfaceTopHex = "#162642",
        surfaceBottomHex = "#0C172B",
        primaryHex = "#FBBF24",
        secondaryHex = "#34D399"
    ),
    DINO_JUNGLE(
        displayLabel = "Dino Jungle",
        shortLabel = "Jungle",
        subtitle = "Lush emerald canopy with friendly firefly & golden amber sparkles",
        baseBgHex = "#061814",
        surfaceTopHex = "#0F2E26",
        surfaceBottomHex = "#081D18",
        primaryHex = "#10B981",
        secondaryHex = "#FBBF24"
    ),
    CLASSIC_OS(
        displayLabel = "Classic Dark OS",
        shortLabel = "Classic OS",
        subtitle = "Standard Infinity dark console look for older kids while keeping Child locks",
        baseBgHex = "#040711",
        surfaceTopHex = "#0A1124",
        surfaceBottomHex = "#060B18",
        primaryHex = "#22D3EE",
        secondaryHex = "#A855F7",
        isKidThemed = false
    );

    fun next(): KidOsWorld {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }

    companion object {
        fun fromRaw(raw: String?): KidOsWorld {
            if (raw.isNullOrBlank()) return STARRY_SPACE
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: STARRY_SPACE
        }
    }
}

val CHILD_PROFILE_COLOR_SWATCHES: List<Pair<String, String>> = listOf(
    "#22D3EE" to "Electric Cyan",
    "#10B981" to "Mint Emerald",
    "#FBBF24" to "Sunny Gold",
    "#FB7185" to "Candy Coral",
    "#A855F7" to "Cosmic Violet",
    "#38BDF8" to "Sky Blue"
)

enum class KidAgeRatingTier(
    val canonicalCode: String,
    val displayLabel: String,
    val shortLabel: String,
    val maxRank: Int
) {
    EARLY_CHILDHOOD("EC", "Early Childhood (EC)", "EC • Ages 3+", 1),
    EVERYONE("E", "Everyone (E)", "E • All Ages", 2),
    EVERYONE_10_PLUS("E10+", "Everyone 10+ (E10+)", "E10+ • Ages 10+", 3),
    TEEN("T", "Teen (T)", "T • Ages 13+", 4);

    fun next(): KidAgeRatingTier {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }

    companion object {
        fun fromRaw(raw: String?): KidAgeRatingTier {
            if (raw.isNullOrBlank()) return EVERYONE
            val trimmed = raw.trim()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) ||
                    it.canonicalCode.equals(trimmed, ignoreCase = true)
            } ?: EVERYONE
        }
    }
}

/**
 * Normalizes ESRB, PEGI, CERO, USK, IGDB rating codes, and ES-DE kid-game flags into canonical
 * age rating buckets: `"EC"`, `"E"`, `"E10+"`, `"T"`, `"M"`, `"AO"` (or `null` if unknown).
 */
fun normalizeAgeRatingCode(raw: String?): String? {
    val clean = raw?.trim()?.uppercase()?.replace("_", " ")?.replace("-", " ")?.takeIf { it.isNotEmpty() }
        ?: return null
    return when {
        clean in setOf("EC", "EARLY CHILDHOOD", "PEGI 3", "3", "3+", "CERO A 3", "USK 0", "0", "0+", "KID", "KIDGAME", "KIDS") -> "EC"
        clean in setOf("E", "EVERYONE", "KA", "K A", "KIDS TO ADULTS", "CERO A", "PEGI 7", "7", "7+", "USK 6", "6", "6+", "G") -> "E"
        clean in setOf("E10+", "E10", "E 10+", "E 10", "EVERYONE 10+", "EVERYONE 10", "10+", "10", "PEGI 12", "12", "12+", "USK 12", "CERO B") -> "E10+"
        clean in setOf("T", "TEEN", "13+", "13", "PEGI 16", "16", "16+", "USK 16", "CERO C", "PG", "PG13", "PG 13") -> "T"
        clean in setOf("M", "MATURE", "MATURE 17+", "17+", "17", "PEGI 18", "18", "18+", "USK 18", "CERO D", "R") -> "M"
        clean in setOf("AO", "ADULTS ONLY", "ADULTS ONLY 18+", "CERO Z", "NC 17", "NC17") -> "AO"
        clean.contains("EARLY CHILDHOOD") -> "EC"
        clean.contains("EVERYONE 10") || clean.contains("E10") -> "E10+"
        clean.contains("EVERYONE") -> "E"
        clean.contains("ADULTS ONLY") -> "AO"
        clean.contains("MATURE") -> "M"
        clean.contains("TEEN") -> "T"
        else -> null
    }
}

fun ageRatingSeverityRank(canonicalRating: String?): Int? = when (normalizeAgeRatingCode(canonicalRating)) {
    "EC" -> 1
    "E" -> 2
    "E10+" -> 3
    "T" -> 4
    "M" -> 5
    "AO" -> 6
    else -> null
}

/**
 * Maps IGDB integer rating enum IDs (used by RomM `metadatum.age_ratings`) to canonical codes.
 * IGDB ratings: 1=PEGI3, 2=PEGI7, 3=PEGI12, 4=PEGI16, 5=PEGI18, 6=RP, 7=EC, 8=E, 9=E10+, 10=T, 11=M, 12=AO.
 */
fun normalizeIgdbAgeRatingEnum(ratingId: Int): String? = when (ratingId) {
    1, 7 -> "EC"
    2, 8 -> "E"
    3, 9 -> "E10+"
    4, 10 -> "T"
    5, 11 -> "M"
    12 -> "AO"
    else -> null
}

object KidRatingAutoFillEngine {
    private val safeGenreTokens = listOf(
        "family", "kid", "child", "educational", "edutainment", "puzzle", "platform",
        "racing", "sports", "party", "music", "rhythm", "pinball", "board", "card",
        "quiz", "trivia", "cartoon", "animal", "pet", "coloring", "mini-game", "minigame"
    )
    private val blockedGenreTokens = listOf(
        "horror", "survival horror", "mature", "adult", "erotic", "gore", "gambling",
        "casino", "crime", "shooter", "fps", "first-person shooter", "beat 'em up",
        "fighting", "slasher", "zombie", "war"
    )

    fun isKidFriendlyGenre(genre: String?): Boolean {
        val normalized = genre?.trim()?.lowercase().orEmpty()
        if (normalized.isEmpty()) return false
        if (blockedGenreTokens.any { normalized.contains(it) }) return false
        return safeGenreTokens.any { normalized.contains(it) }
    }

    fun matchesAutoFillRule(
        ageRating: String?,
        genre: String?,
        maxTier: KidAgeRatingTier,
        allowUnratedKidGenres: Boolean
    ): Boolean {
        val rank = ageRatingSeverityRank(ageRating)
        if (rank != null) {
            return rank <= maxTier.maxRank
        }
        return allowUnratedKidGenres && isKidFriendlyGenre(genre)
    }
}

enum class GameCompletionStatus(
    val displayLabel: String,
    val shortBadge: String,
    val accentHex: String
) {
    UNPLAYED("Unplayed", "UNPLAYED", "#94A3B8"),
    PLAYING("Playing", "PLAYING", "#22D3EE"),
    BEATEN("Beaten", "BEATEN", "#10B981"),
    COMPLETED_100("100% Completed", "100%", "#FBBF24"),
    DROPPED("Dropped", "DROPPED", "#F87171");

    fun next(): GameCompletionStatus {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }

    companion object {
        fun fromRaw(raw: String?): GameCompletionStatus {
            if (raw.isNullOrBlank()) return UNPLAYED
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: UNPLAYED
        }
    }
}

enum class GameDisplayTarget(val displayLabel: String, val shortBadge: String) {
    AUTO("Console Default", "AUTO"),
    TOP("Top Screen (Primary)", "TOP"),
    BOTTOM("Bottom Touchscreen", "BOTTOM"),
    DUAL_YIELD("Dual-Screen Span / Yield", "DUAL");

    fun next(): GameDisplayTarget {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }

    companion object {
        fun fromRaw(raw: String?): GameDisplayTarget {
            if (raw.isNullOrBlank()) return AUTO
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: AUTO
        }
    }
}

enum class HomeMusicSource(val displayLabel: String) {
    BUILT_IN_SYNTH("Built-In Lounge Synth"),
    CUSTOM_FOLDER("Custom Music Folder");

    companion object {
        fun fromRaw(raw: String?): HomeMusicSource {
            if (raw.isNullOrBlank()) return BUILT_IN_SYNTH
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: BUILT_IN_SYNTH
        }
    }
}

enum class PrimaryArtworkScraper(
    val displayLabel: String,
    val shortLabel: String
) {
    LIBRETRO(
        displayLabel = "Libretro (Default • Free, No Login)",
        shortLabel = "Libretro"
    ),
    ROMM(
        displayLabel = "RomM Server (Connected Library)",
        shortLabel = "RomM"
    ),
    STEAMGRIDDB(
        displayLabel = "SteamGridDB (API Key)",
        shortLabel = "SteamGridDB"
    );

    companion object {
        fun fromRaw(raw: String?): PrimaryArtworkScraper {
            if (raw.isNullOrBlank()) return LIBRETRO
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: LIBRETRO
        }
    }
}

@Serializable
data class ChildProfileConfig(
    val index: Int,
    val name: String,
    val accentHex: String = "#22D3EE",
    val iconKey: String = ChildProfileIcon.STAR.name,
    val kidWorldKey: String = KidOsWorld.STARRY_SPACE.name,
    val playtimeLimitMinutes: Int = 0, // 0 = Unlimited
    val remainingSeconds: Long = 0L,
    val lastResetEpochDay: Long = 0L,
    val maxVolumePercent: Int = 75, // 0 or 100 = Uncapped, 10..95 = Capped
    val lockBrightnessSlider: Boolean = false,
    val nightDimEnabled: Boolean = false,
    val autoFillMaxRatingKey: String = KidAgeRatingTier.EVERYONE.name,
    val autoFillAllowUnratedKidGenres: Boolean = false
) {
    val hasPlaytimeLimit: Boolean
        get() = playtimeLimitMinutes > 0

    val hasVolumeCap: Boolean
        get() = maxVolumePercent in 10..95

    val resolvedIcon: ChildProfileIcon
        get() = ChildProfileIcon.fromRaw(iconKey)

    val resolvedKidWorld: KidOsWorld
        get() = KidOsWorld.fromRaw(kidWorldKey)

    val resolvedAutoFillMaxRating: KidAgeRatingTier
        get() = KidAgeRatingTier.fromRaw(autoFillMaxRatingKey)

    val usesKidOsChrome: Boolean
        get() = resolvedKidWorld.isKidThemed
}

fun defaultChildProfiles(): List<ChildProfileConfig> = listOf(
    ChildProfileConfig(
        index = 0,
        name = "Child 1",
        accentHex = "#22D3EE",
        iconKey = ChildProfileIcon.STAR.name,
        kidWorldKey = KidOsWorld.STARRY_SPACE.name,
        playtimeLimitMinutes = 45,
        remainingSeconds = 45L * 60L,
        maxVolumePercent = 70
    ),
    ChildProfileConfig(
        index = 1,
        name = "Child 2",
        accentHex = "#FB7185",
        iconKey = ChildProfileIcon.ROCKET.name,
        kidWorldKey = KidOsWorld.CANDY_ARCADE.name,
        playtimeLimitMinutes = 60,
        remainingSeconds = 60L * 60L,
        maxVolumePercent = 80
    ),
    ChildProfileConfig(
        index = 2,
        name = "Child 3",
        accentHex = "#FBBF24",
        iconKey = ChildProfileIcon.CROWN.name,
        kidWorldKey = KidOsWorld.SUNNY_TOYBOX.name,
        playtimeLimitMinutes = 0,
        remainingSeconds = 0L,
        maxVolumePercent = 75
    )
)

/**
 * Evaluates automatic daily midnight screen-time reset across all 3 Child Profiles.
 * When [autoMidnightResetEnabled] is true and [currentEpochDay] advances past a profile's
 * [ChildProfileConfig.lastResetEpochDay], replenishes `remainingSeconds` back to
 * `playtimeLimitMinutes * 60L` and stamps `lastResetEpochDay = currentEpochDay`.
 */
fun applyMidnightPlaytimeResetIfNeeded(
    profiles: List<ChildProfileConfig>,
    autoMidnightResetEnabled: Boolean,
    currentEpochDay: Long
): Pair<List<ChildProfileConfig>, Boolean> {
    if (!autoMidnightResetEnabled || currentEpochDay <= 0L) {
        return profiles to false
    }
    var changed = false
    val updated = profiles.map { profile ->
        if (!profile.hasPlaytimeLimit) {
            if (profile.lastResetEpochDay != currentEpochDay) {
                changed = true
                profile.copy(lastResetEpochDay = currentEpochDay)
            } else {
                profile
            }
        } else if (profile.lastResetEpochDay == 0L) {
            // First initialization: stamp today without wiping already configured remaining time
            changed = true
            profile.copy(lastResetEpochDay = currentEpochDay)
        } else if (currentEpochDay > profile.lastResetEpochDay) {
            changed = true
            profile.copy(
                remainingSeconds = profile.playtimeLimitMinutes * 60L,
                lastResetEpochDay = currentEpochDay
            )
        } else {
            profile
        }
    }
    return updated to changed
}

fun childProfileBit(profileIndex: Int): Int {
    if (profileIndex !in 0 until MAX_CHILD_PROFILES) return 0
    return 1 shl profileIndex
}

fun Int.hasChildProfile(profileIndex: Int): Boolean {
    val bit = childProfileBit(profileIndex)
    return bit != 0 && (this and bit) != 0
}

fun Int.withChildProfile(profileIndex: Int, allowed: Boolean): Int {
    val bit = childProfileBit(profileIndex)
    if (bit == 0) return this
    return if (allowed) (this or bit) else (this and bit.inv())
}

fun Int.toggleChildProfile(profileIndex: Int): Int =
    withChildProfile(profileIndex, !hasChildProfile(profileIndex))

private val childProfilesJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

fun encodeChildProfiles(profiles: List<ChildProfileConfig>): String {
    val normalized = normalizeChildProfiles(profiles)
    return childProfilesJson.encodeToString(normalized)
}

fun decodeChildProfiles(raw: String?): List<ChildProfileConfig> {
    if (raw.isNullOrBlank()) return defaultChildProfiles()
    val parsed = runCatching {
        childProfilesJson.decodeFromString<List<ChildProfileConfig>>(raw)
    }.getOrNull()
    return normalizeChildProfiles(parsed.orEmpty())
}

fun normalizeChildProfiles(input: List<ChildProfileConfig>): List<ChildProfileConfig> {
    val defaults = defaultChildProfiles()
    val byIndex = input.associateBy { it.index }
    return (0 until MAX_CHILD_PROFILES).map { idx ->
        val fallback = defaults[idx]
        val existing = byIndex[idx] ?: return@map fallback
        val cleanLimit = existing.playtimeLimitMinutes.coerceIn(0, 360)
        val cleanRemaining = if (cleanLimit <= 0) {
            0L
        } else {
            existing.remainingSeconds.coerceIn(0L, cleanLimit * 60L + 10_800L)
        }
        existing.copy(
            index = idx,
            name = existing.name.trim().ifBlank { fallback.name }.take(24),
            accentHex = existing.accentHex.trim().ifBlank { fallback.accentHex },
            iconKey = ChildProfileIcon.fromRaw(existing.iconKey).name,
            kidWorldKey = KidOsWorld.fromRaw(existing.kidWorldKey).name,
            playtimeLimitMinutes = cleanLimit,
            remainingSeconds = cleanRemaining,
            lastResetEpochDay = existing.lastResetEpochDay.coerceAtLeast(0L),
            maxVolumePercent = existing.maxVolumePercent.coerceIn(0, 100),
            lockBrightnessSlider = existing.lockBrightnessSlider,
            nightDimEnabled = existing.nightDimEnabled,
            autoFillMaxRatingKey = KidAgeRatingTier.fromRaw(existing.autoFillMaxRatingKey).name,
            autoFillAllowUnratedKidGenres = existing.autoFillAllowUnratedKidGenres
        )
    }
}

enum class UiSoundProfile(
    val displayLabel: String,
    val shortLabel: String,
    val description: String
) {
    SUBTLE_TICK(
        displayLabel = "Subtle Watch Tick",
        shortLabel = "Watch Tick",
        description = "Soft muted precision watch ticks with directional pitch"
    ),
    AIRY_SWEEP(
        displayLabel = "Airy Breeze Sweep",
        shortLabel = "Airy Sweep",
        description = "Quiet PlayStation 5-inspired silky air swooshes & soft glides"
    ),
    SWITCH_CRISP(
        displayLabel = "Switch Crisp Clicks",
        shortLabel = "Switch Crisp",
        description = "Crisp handheld mechanical clicks, light taps & era chimes"
    ),
    STEAM_MATTE(
        displayLabel = "SteamOS Matte Ticks",
        shortLabel = "SteamOS Matte",
        description = "Crisp, damped low-resonance console micro-ticks"
    ),
    PLAYFUL_MARIMBA(
        displayLabel = "Warm Glassy Marimba",
        shortLabel = "Warm Marimba",
        description = "Melodic C/G glassy console plucks"
    );

    fun next(): UiSoundProfile {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }

    companion object {
        fun fromRaw(raw: String?): UiSoundProfile {
            if (raw.isNullOrBlank()) return SUBTLE_TICK
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: SUBTLE_TICK
        }
    }
}

const val DEFAULT_PREFERRED_REGION_ORDER = "USA,WORLD,EUR,JPN"

val REGION_PRIORITY_PRESETS: List<Pair<String, String>> = listOf(
    "USA,WORLD,EUR,JPN" to "USA → World → Europe → Japan",
    "EUR,WORLD,USA,JPN" to "Europe → World → USA → Japan",
    "JPN,WORLD,USA,EUR" to "Japan → World → USA → Europe",
    "WORLD,USA,EUR,JPN" to "World → USA → Europe → Japan"
)

fun formatRegionOrderLabel(orderCsv: String): String {
    val clean = orderCsv.trim().uppercase()
    return REGION_PRIORITY_PRESETS.firstOrNull { it.first == clean }?.second
        ?: clean.split(',').map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" → ")
            .ifBlank { "USA → World → Europe → Japan" }
}

fun cycleRegionOrderPreset(currentCsv: String, delta: Int = 1): String {
    val clean = currentCsv.trim().uppercase()
    val idx = REGION_PRIORITY_PRESETS.indexOfFirst { it.first == clean }
    val size = REGION_PRIORITY_PRESETS.size
    val step = if (delta < 0) -1 else 1
    val nextIdx = if (idx < 0) 0 else ((idx + step) % size + size) % size
    return REGION_PRIORITY_PRESETS[nextIdx].first
}

fun parsePreferredRegionOrder(orderCsv: String?): List<String> {
    val raw = orderCsv?.trim()?.ifBlank { DEFAULT_PREFERRED_REGION_ORDER } ?: DEFAULT_PREFERRED_REGION_ORDER
    return raw.split(',')
        .mapNotNull { token ->
            when (token.trim().uppercase()) {
                "USA", "US", "U", "NTSC-U" -> "USA"
                "WORLD", "W" -> "WORLD"
                "EUR", "EUROPE", "E", "PAL", "UK" -> "EUROPE"
                "JPN", "JAPAN", "J", "NTSC-J" -> "JAPAN"
                "" -> null
                else -> token.trim().uppercase()
            }
        }
        .distinct()
        .ifEmpty { listOf("USA", "WORLD", "EUROPE", "JAPAN") }
}

data class ConsoleBrowseMemory(
    val layoutModeName: String? = null,
    val sortOrderName: String? = null,
    val lastGameId: Long? = null
)

fun encodeConsoleBrowseMemoryMap(map: Map<String, ConsoleBrowseMemory>): String {
    if (map.isEmpty()) return ""
    return map.entries
        .sortedBy { it.key }
        .mapNotNull { (consoleId, mem) ->
            val safeId = consoleId.trim().replace("|", "").replace(";", "").replace("=", "")
            if (safeId.isEmpty()) return@mapNotNull null
            val layout = mem.layoutModeName.orEmpty().trim()
            val sort = mem.sortOrderName.orEmpty().trim()
            val gameIdStr = mem.lastGameId?.takeIf { it > 0L }?.toString().orEmpty()
            if (layout.isEmpty() && sort.isEmpty() && gameIdStr.isEmpty()) {
                null
            } else if (gameIdStr.isEmpty()) {
                "$safeId=$layout,$sort"
            } else {
                "$safeId=$layout,$sort,$gameIdStr"
            }
        }
        .joinToString(";")
}

fun parseConsoleBrowseMemoryMap(encoded: String?): Map<String, ConsoleBrowseMemory> {
    if (encoded.isNullOrBlank()) return emptyMap()
    val out = LinkedHashMap<String, ConsoleBrowseMemory>()
    for (entry in encoded.split(';')) {
        val trimmed = entry.trim()
        if (trimmed.isEmpty()) continue
        val eqIdx = trimmed.indexOf('=')
        if (eqIdx <= 0) continue
        val consoleId = trimmed.substring(0, eqIdx).trim()
        val payload = trimmed.substring(eqIdx + 1)
        val parts = payload.split(',')
        val layout = parts.getOrNull(0)?.trim()?.takeIf { it.isNotEmpty() }
        val sort = parts.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
        val lastGameId = parts.getOrNull(2)?.trim()?.toLongOrNull()?.takeIf { it > 0L }
        if (consoleId.isNotEmpty() && (layout != null || sort != null || lastGameId != null)) {
            out[consoleId] = ConsoleBrowseMemory(
                layoutModeName = layout,
                sortOrderName = sort,
                lastGameId = lastGameId
            )
        }
    }
    return out
}

data class WalkthroughGuideEntry(
    val uri: String,
    val scrollOffset: Int = 0
)

fun encodeWalkthroughGuideMap(map: Map<Long, WalkthroughGuideEntry>): String {
    if (map.isEmpty()) return ""
    return map.entries
        .filter { it.key > 0L && it.value.uri.isNotBlank() }
        .sortedBy { it.key }
        .joinToString("\n") { (gameId, entry) ->
            val safeUri = entry.uri.trim().replace("\n", "").replace("\t", "")
            val safeScroll = entry.scrollOffset.coerceAtLeast(0)
            "$gameId\t$safeScroll\t$safeUri"
        }
}

fun parseWalkthroughGuideMap(encoded: String?): Map<Long, WalkthroughGuideEntry> {
    if (encoded.isNullOrBlank()) return emptyMap()
    val out = LinkedHashMap<Long, WalkthroughGuideEntry>()
    for (line in encoded.lineSequence()) {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) continue
        val parts = trimmed.split('\t', limit = 3)
        if (parts.size < 3) continue
        val gameId = parts[0].toLongOrNull()?.takeIf { it > 0L } ?: continue
        val scroll = parts[1].toIntOrNull()?.coerceAtLeast(0) ?: 0
        val uri = parts[2].trim().takeIf { it.isNotEmpty() } ?: continue
        out[gameId] = WalkthroughGuideEntry(uri = uri, scrollOffset = scroll)
    }
    return out
}

fun parseCsvPaths(rawCsv: String?): List<String> {
    if (rawCsv.isNullOrBlank()) return emptyList()
    return rawCsv.split('|')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
}

fun encodeCsvPaths(paths: List<String>): String =
    paths.map { it.trim().replace("|", "") }
        .filter { it.isNotEmpty() }
        .distinct()
        .joinToString("|")

object ParentalPinHasher {
    private const val HASH_VERSION = "pinv1"
    private const val SALT_BYTES = 16
    private const val ITERATIONS = 1_200
    const val MAX_FAILED_ATTEMPTS = 5
    const val COOLDOWN_DURATION_MS = 30_000L

    private val secureRandom = SecureRandom()

    fun isValidPinFormat(pin: String): Boolean =
        pin.length == 4 && pin.all { it in '0'..'9' }

    fun hashPin(pin: String): String {
        require(isValidPinFormat(pin)) { "Parent PIN must be exactly 4 digits" }
        val salt = ByteArray(SALT_BYTES).also(secureRandom::nextBytes)
        val digest = derive(pin, salt)
        return "$HASH_VERSION:${salt.toHex()}:${digest.toHex()}"
    }

    fun verifyPin(candidatePin: String, storedRecord: String?): Boolean {
        if (!isValidPinFormat(candidatePin) || storedRecord.isNullOrBlank()) return false
        val parts = storedRecord.split(':')
        if (parts.size != 3 || parts[0] != HASH_VERSION) return false
        val salt = parts[1].hexToBytes() ?: return false
        val expected = parts[2].hexToBytes() ?: return false
        val actual = derive(candidatePin, salt)
        return MessageDigest.isEqual(expected, actual)
    }

    private fun derive(pin: String, salt: ByteArray): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        val pinBytes = pin.toByteArray(StandardCharsets.UTF_8)
        var current = ByteArray(salt.size + pinBytes.size)
        System.arraycopy(salt, 0, current, 0, salt.size)
        System.arraycopy(pinBytes, 0, current, salt.size, pinBytes.size)
        repeat(ITERATIONS) { round ->
            md.reset()
            md.update(salt)
            md.update((round and 0xFF).toByte())
            current = md.digest(current)
        }
        return current
    }

    private fun ByteArray.toHex(): String = buildString(size * 2) {
        for (b in this@toHex) {
            append(((b.toInt() ushr 4) and 0xF).toString(16))
            append((b.toInt() and 0xF).toString(16))
        }
    }

    private fun String.hexToBytes(): ByteArray? {
        if (length % 2 != 0) return null
        val out = ByteArray(length / 2)
        for (i in out.indices) {
            val hi = Character.digit(this[i * 2], 16)
            val lo = Character.digit(this[i * 2 + 1], 16)
            if (hi < 0 || lo < 0) return null
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }
}
