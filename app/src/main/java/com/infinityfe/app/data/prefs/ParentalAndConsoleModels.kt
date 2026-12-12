package com.infinityfe.app.data.prefs

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom

const val MAX_CHILD_PROFILES = 3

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

@Serializable
data class ChildProfileConfig(
    val index: Int,
    val name: String,
    val accentHex: String = "#22D3EE",
    val playtimeLimitMinutes: Int = 0, // 0 = Unlimited
    val remainingSeconds: Long = 0L,
    val maxVolumePercent: Int = 75 // 0 or 100 = Uncapped, 50..90 = Capped
) {
    val hasPlaytimeLimit: Boolean
        get() = playtimeLimitMinutes > 0

    val hasVolumeCap: Boolean
        get() = maxVolumePercent in 10..95
}

fun defaultChildProfiles(): List<ChildProfileConfig> = listOf(
    ChildProfileConfig(
        index = 0,
        name = "Child 1",
        accentHex = "#22D3EE",
        playtimeLimitMinutes = 45,
        remainingSeconds = 45L * 60L,
        maxVolumePercent = 70
    ),
    ChildProfileConfig(
        index = 1,
        name = "Child 2",
        accentHex = "#10B981",
        playtimeLimitMinutes = 60,
        remainingSeconds = 60L * 60L,
        maxVolumePercent = 80
    ),
    ChildProfileConfig(
        index = 2,
        name = "Child 3",
        accentHex = "#FBBF24",
        playtimeLimitMinutes = 0,
        remainingSeconds = 0L,
        maxVolumePercent = 75
    )
)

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
            existing.remainingSeconds.coerceIn(0L, cleanLimit * 60L + 7200L)
        }
        existing.copy(
            index = idx,
            name = existing.name.trim().ifBlank { fallback.name }.take(24),
            accentHex = existing.accentHex.trim().ifBlank { fallback.accentHex },
            playtimeLimitMinutes = cleanLimit,
            remainingSeconds = cleanRemaining,
            maxVolumePercent = existing.maxVolumePercent.coerceIn(0, 100)
        )
    }
}

data class ConsoleBrowseMemory(
    val layoutModeName: String? = null,
    val sortOrderName: String? = null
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
            if (layout.isEmpty() && sort.isEmpty()) null else "$safeId=$layout,$sort"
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
        if (consoleId.isNotEmpty() && (layout != null || sort != null)) {
            out[consoleId] = ConsoleBrowseMemory(layoutModeName = layout, sortOrderName = sort)
        }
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
