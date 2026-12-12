package com.infinityfe.app.emulator

import com.infinityfe.app.data.prefs.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

enum class BiosReadinessState(val badgeLabel: String) {
    NOT_REQUIRED("No BIOS Needed"),
    READY("BIOS Ready"),
    MISSING("Missing BIOS")
}

data class BiosRequirementGroup(
    val label: String,
    val anyOfFileNames: List<String>
)

data class PlatformBiosSpec(
    val platformId: String,
    val requiredGroups: List<BiosRequirementGroup>,
    val hintText: String
)

data class PlatformBiosReadiness(
    val platformId: String,
    val state: BiosReadinessState,
    val matchedFiles: List<String> = emptyList(),
    val missingGroupLabels: List<String> = emptyList(),
    val hintText: String = "",
    val scannedDirectories: List<String> = emptyList()
)

object BiosReadinessChecker {

    val PLATFORM_BIOS_SPECS: Map<String, PlatformBiosSpec> = listOf(
        PlatformBiosSpec(
            platformId = "psx",
            requiredGroups = listOf(
                BiosRequirementGroup(
                    label = "PS1 System BIOS (scph5501.bin / scph1001.bin)",
                    anyOfFileNames = listOf(
                        "scph5501.bin", "scph5500.bin", "scph5502.bin",
                        "scph1001.bin", "scph7001.bin", "psxonpsp660.bin"
                    )
                )
            ),
            hintText = "Place PS1 BIOS inside /RetroArch/system or DuckStation BIOS folder."
        ),
        PlatformBiosSpec(
            platformId = "ps2",
            requiredGroups = listOf(
                BiosRequirementGroup(
                    label = "PS2 Console BIOS (scph39001.bin / scph70012.bin)",
                    anyOfFileNames = listOf(
                        "scph39001.bin", "scph70012.bin", "scph70004.bin",
                        "scph10000.bin", "ps2-0230a-20080220.bin", "bios.bin"
                    )
                )
            ),
            hintText = "Import PS2 BIOS inside NetherSX2/AetherSX2 or /RetroArch/system/pcsx2/bios."
        ),
        PlatformBiosSpec(
            platformId = "segacd",
            requiredGroups = listOf(
                BiosRequirementGroup(
                    label = "Sega CD BIOS (bios_CD_U.bin / bios_CD_E.bin / bios_CD_J.bin)",
                    anyOfFileNames = listOf("bios_cd_u.bin", "bios_cd_e.bin", "bios_cd_j.bin", "us_scd1_9210.bin")
                )
            ),
            hintText = "Place bios_CD_U.bin in /RetroArch/system."
        ),
        PlatformBiosSpec(
            platformId = "saturn",
            requiredGroups = listOf(
                BiosRequirementGroup(
                    label = "Saturn BIOS (sega_101.bin / mpr-17933.bin)",
                    anyOfFileNames = listOf("sega_101.bin", "mpr-17933.bin", "saturn_bios.bin")
                )
            ),
            hintText = "Place sega_101.bin or mpr-17933.bin in /RetroArch/system."
        ),
        PlatformBiosSpec(
            platformId = "dreamcast",
            requiredGroups = listOf(
                BiosRequirementGroup(
                    label = "Dreamcast Boot ROM (dc_boot.bin)",
                    anyOfFileNames = listOf("dc_boot.bin", "dc_bios.bin", "naomi.zip")
                )
            ),
            hintText = "Place dc_boot.bin inside /RetroArch/system/dc or Flycast data."
        ),
        PlatformBiosSpec(
            platformId = "nds",
            requiredGroups = listOf(
                BiosRequirementGroup(
                    label = "DS ARM7/ARM9 BIOS (bios7.bin & bios9.bin)",
                    anyOfFileNames = listOf("bios7.bin", "bios9.bin", "firmware.bin")
                )
            ),
            hintText = "Optional for melonDS HLE, required for DSi/accurate boot."
        ),
        PlatformBiosSpec(
            platformId = "gba",
            requiredGroups = listOf(
                BiosRequirementGroup(
                    label = "GBA Boot BIOS (gba_bios.bin)",
                    anyOfFileNames = listOf("gba_bios.bin")
                )
            ),
            hintText = "Optional (mGBA includes built-in HLE BIOS; gba_bios.bin enables authentic boot screen)."
        ),
        PlatformBiosSpec(
            platformId = "pcecd",
            requiredGroups = listOf(
                BiosRequirementGroup(
                    label = "PC Engine CD System Card (syscard3.pce)",
                    anyOfFileNames = listOf("syscard3.pce", "syscard2.pce", "syscard1.pce")
                )
            ),
            hintText = "Place syscard3.pce inside /RetroArch/system."
        ),
        PlatformBiosSpec(
            platformId = "neogeo",
            requiredGroups = listOf(
                BiosRequirementGroup(
                    label = "Neo Geo System Archive (neogeo.zip)",
                    anyOfFileNames = listOf("neogeo.zip")
                )
            ),
            hintText = "Keep neogeo.zip inside your neogeo ROM folder or /RetroArch/system."
        ),
        PlatformBiosSpec(
            platformId = "3do",
            requiredGroups = listOf(
                BiosRequirementGroup(
                    label = "3DO FZ-10 / FZ-1 BIOS (panafz10.bin)",
                    anyOfFileNames = listOf("panafz10.bin", "panafz1.bin", "goldstar.bin")
                )
            ),
            hintText = "Place panafz10.bin inside /RetroArch/system."
        )
    ).associateBy { it.platformId }

    fun defaultBiosDirectories(settings: AppSettings): List<File> {
        return buildList {
            add(File("/storage/emulated/0/RetroArch/system"))
            add(File("/storage/emulated/0/RetroArch/system/dc"))
            add(File("/storage/emulated/0/RetroArch/system/pcsx2/bios"))
            add(File("/storage/emulated/0/BIOS"))
            add(File("/storage/emulated/0/bios"))
            add(File("/storage/emulated/0/duckstation/bios"))
            settings.romRootPath?.takeIf { it.isNotBlank() }?.let { root ->
                add(File(root, "bios"))
                add(File(root, "BIOS"))
                add(File(root, "neogeo"))
                File(root).parentFile?.let { parent ->
                    add(File(parent, "BIOS"))
                    add(File(parent, "bios"))
                    add(File(parent, "RetroArch/system"))
                }
            }
            settings.secondaryRomRootPath?.takeIf { it.isNotBlank() }?.let { root2 ->
                add(File(root2, "bios"))
                add(File(root2, "BIOS"))
                add(File(root2, "neogeo"))
            }
            settings.mediaRootPath?.takeIf { it.isNotBlank() }?.let { media ->
                add(File(media, "bios"))
                add(File(media, "BIOS"))
            }
        }.distinctBy { it.absolutePath }
    }

    fun scanAllPlatforms(
        platformIds: Collection<String>,
        biosDirectories: List<File>
    ): Map<String, PlatformBiosReadiness> {
        val readableDirs = biosDirectories.filter { it.isDirectory && it.canRead() }
        val presentLowerNames = HashSet<String>()
        val originalByLower = HashMap<String, String>()

        for (dir in readableDirs) {
            collectFileNames(dir, depth = 0).forEach { name ->
                val lower = name.lowercase()
                presentLowerNames += lower
                originalByLower.putIfAbsent(lower, name)
            }
        }

        val scannedPaths = readableDirs.map { it.absolutePath }
        val result = LinkedHashMap<String, PlatformBiosReadiness>()

        for (rawId in platformIds) {
            val normalizedId = normalizeBiosPlatformAlias(rawId)
            val spec = PLATFORM_BIOS_SPECS[normalizedId]
            if (spec == null) {
                result[rawId] = PlatformBiosReadiness(
                    platformId = rawId,
                    state = BiosReadinessState.NOT_REQUIRED,
                    scannedDirectories = scannedPaths
                )
                continue
            }

            val matched = ArrayList<String>()
            val missingLabels = ArrayList<String>()
            for (group in spec.requiredGroups) {
                val hit = group.anyOfFileNames.firstOrNull { candidate ->
                    val lc = candidate.lowercase()
                    lc in presentLowerNames || (normalizedId == "ps2" && presentLowerNames.any { it.startsWith("scph") && it.endsWith(".bin") })
                }
                if (hit != null) {
                    matched += originalByLower[hit.lowercase()] ?: hit
                } else {
                    missingLabels += group.label
                }
            }

            result[rawId] = PlatformBiosReadiness(
                platformId = rawId,
                state = if (missingLabels.isEmpty()) BiosReadinessState.READY else BiosReadinessState.MISSING,
                matchedFiles = matched.distinct(),
                missingGroupLabels = missingLabels,
                hintText = spec.hintText,
                scannedDirectories = scannedPaths
            )
        }
        return result
    }

    private fun normalizeBiosPlatformAlias(platformId: String): String = when (platformId.lowercase()) {
        "ps1", "playstation" -> "psx"
        "megacd" -> "segacd"
        "dc" -> "dreamcast"
        "tgcd", "turbografxcd" -> "pcecd"
        else -> platformId.lowercase()
    }

    private fun collectFileNames(dir: File, depth: Int): List<String> {
        if (depth > 2) return emptyList()
        val children = dir.listFiles() ?: return emptyList()
        val names = ArrayList<String>(children.size)
        for (child in children) {
            if (child.isFile && child.length() > 0L) {
                names += child.name
            } else if (child.isDirectory) {
                names += collectFileNames(child, depth + 1)
            }
        }
        return names
    }
}

sealed interface RaRomHashStatus {
    data class VerifiedMatch(val raGameId: Int) : RaRomHashStatus
    data object UnrecognizedDump : RaRomHashStatus
    data class CheckUnavailable(val reason: String) : RaRomHashStatus
}

object RaRomHashChecker {

    private val json = Json { ignoreUnknownKeys = true }

    fun parseDoRequestGameIdJson(rawJson: String): RaRomHashStatus {
        if (rawJson.isBlank()) return RaRomHashStatus.CheckUnavailable("Empty RetroAchievements response")
        return runCatching {
            val obj = json.parseToJsonElement(rawJson).jsonObject
            val gameId = obj["GameID"]?.jsonPrimitive?.intOrNull ?: 0
            if (gameId > 0) {
                RaRomHashStatus.VerifiedMatch(gameId)
            } else {
                RaRomHashStatus.UnrecognizedDump
            }
        }.getOrElse {
            RaRomHashStatus.CheckUnavailable("Malformed RA hash response")
        }
    }

    suspend fun verifyMd5AgainstRetroAchievements(
        httpClient: OkHttpClient,
        md5Hex: String
    ): RaRomHashStatus = withContext(Dispatchers.IO) {
        val cleanMd5 = md5Hex.trim().lowercase()
        if (cleanMd5.length != 32 || !cleanMd5.all { it in '0'..'9' || it in 'a'..'f' }) {
            return@withContext RaRomHashStatus.CheckUnavailable("Invalid MD5 hash format")
        }
        val url = "https://retroachievements.org/dorequest.php?r=gameid&m=$cleanMd5"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "InfinityFE/1.0")
            .get()
            .build()
        runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@use RaRomHashStatus.CheckUnavailable("HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                parseDoRequestGameIdJson(body)
            }
        }.getOrElse { err ->
            RaRomHashStatus.CheckUnavailable(err.localizedMessage ?: "Offline")
        }
    }
}
