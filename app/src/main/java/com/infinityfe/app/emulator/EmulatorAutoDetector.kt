package com.infinityfe.app.emulator

import android.content.Context
import android.os.Environment
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.repository.AndroidAppInfo
import java.io.File

enum class DetectionSource {
    RETROARCH_CORE,
    STANDALONE_APP,
    CUSTOM_EMULATOR,
    NONE
}

data class DetectedRetroArchCore(
    val coreFileName: String,
    val coreBaseName: String,
    val corePath: String,
    val displayName: String,
    val matchedProfileId: String?,
    val supportedPlatformIds: Set<String>,
    val sourceLabel: String
)

data class DetectedStandaloneEmulator(
    val profileId: String,
    val displayName: String,
    val packageName: String,
    val supportedPlatformIds: Set<String>,
    val usesDualScreen: Boolean
)

data class AutoDetectedAssignment(
    val platformId: String,
    val emulatorId: String,
    val displayName: String,
    val source: DetectionSource,
    val packageName: String,
    val corePath: String? = null
)

data class SystemEmulatorScanResult(
    val scannedAtMs: Long = 0L,
    val retroArchPackages: List<String> = emptyList(),
    val detectedCores: List<DetectedRetroArchCore> = emptyList(),
    val detectedStandaloneApps: List<DetectedStandaloneEmulator> = emptyList(),
    val recommendedByPlatform: Map<String, AutoDetectedAssignment> = emptyMap(),
    val scannedDirectories: List<String> = emptyList(),
    val retroArchSandboxRestricted: Boolean = false
) {
    val hasRetroArchInstalled: Boolean get() = retroArchPackages.isNotEmpty()
    val preferredRetroArchPackage: String? get() = retroArchPackages.firstOrNull()
    val detectedCoreFileNames: Set<String> get() = detectedCores.map { it.coreFileName.lowercase() }.toSet()
    val detectedCoreProfileIds: Set<String> get() = detectedCores.mapNotNull { it.matchedProfileId }.toSet()
    val detectedCoreCount: Int get() = detectedCores.size
    val detectedStandaloneCount: Int get() = detectedStandaloneApps.size
    val assignedPlatformCount: Int get() = recommendedByPlatform.size

    fun assignmentFor(platformId: String): AutoDetectedAssignment? = recommendedByPlatform[platformId]
}

/**
 * Scans the Android handheld for:
 *  1) Installed RetroArch `.so` cores (priority #1) across RetroArch core/download/config directories
 *  2) Installed standalone emulator apps (priority #2 fallback when no RetroArch core is detected
 *     for a system — e.g. Azahar, Eden Duo, Eden, Dolphin, melonDS, NetherSX2, DuckStation, PPSSPP)
 *  3) User-defined custom emulator profiles whose packages are installed
 */
object EmulatorAutoDetector {

    val RETROARCH_PACKAGES: List<String> = listOf(
        "com.retroarch.aarch64",
        "com.retroarch",
        "com.retroarch.ra32",
        "com.retroarch.plus"
    )

    // Maps common RetroArch config directory names (created under /RetroArch/config/<Name>/)
    // to built-in catalog profile IDs when Android SELinux blocks listing /data/user/0/<pkg>/cores.
    private val CONFIG_DIR_TO_PROFILE_ID: Map<String, String> = mapOf(
        "fceumm" to "ra64_fceumm",
        "mesen" to "ra64_mesen",
        "snes9x" to "ra64_snes9x",
        "bsnes" to "ra64_bsnes",
        "mupen64plus-next" to "ra64_mupen64plus_next",
        "mupen64plus-next gles3" to "ra64_mupen64plus_next",
        "gambatte" to "ra64_gambatte",
        "sameboy" to "ra64_sameboy",
        "mgba" to "ra64_mgba",
        "beetle vb" to "ra64_vb",
        "pokemini" to "ra64_pokemini",
        "melonds ds" to "ra64_melondsds",
        "swanstation" to "ra64_swanstation",
        "pcsx-rearmed" to "ra64_pcsx_rearmed",
        "ppsspp" to "ra64_ppsspp",
        "genesis plus gx" to "ra64_genesis_plus_gx",
        "picodrive" to "ra64_picodrive",
        "yabasanshiro" to "ra64_yabasanshiro",
        "beetle saturn" to "ra64_beetle_saturn",
        "flycast" to "ra64_flycast",
        "finalburn neo" to "ra64_fbneo",
        "fbneo" to "ra64_fbneo",
        "mame 2003-plus" to "ra64_mame2003_plus",
        "daphne" to "ra64_daphne",
        "neocd" to "ra64_neocd",
        "beetle pce fast" to "ra64_mednafen_pce_fast",
        "beetle pc-fx" to "ra64_mednafen_pcfx",
        "beetle neopop" to "ra64_mednafen_ngp",
        "beetle cygne" to "ra64_mednafen_wswan",
        "stella" to "ra64_stella",
        "atari800" to "ra64_atari800",
        "prosystem" to "ra64_prosystem",
        "handy" to "ra64_handy",
        "virtual jaguar" to "ra64_virtualjaguar",
        "hatari" to "ra64_hatari",
        "opera" to "ra64_opera",
        "same_cdi" to "ra64_same_cdi",
        "bluemsx" to "ra64_bluemsx",
        "freeintv" to "ra64_freeintv",
        "o2em" to "ra64_o2em",
        "vecx" to "ra64_vecx",
        "dosbox-pure" to "ra64_dosbox_pure",
        "scummvm" to "ra64_scummvm",
        "puae" to "ra64_puae",
        "caprice32" to "ra64_cap32",
        "vice x64" to "ra64_vice_x64",
        "vice xvic" to "ra64_vice_xvic",
        "fuse" to "ra64_fuse",
        "px68k" to "ra64_px68k",
        "fake-08" to "ra64_fake08",
        "tic-80" to "ra64_tic80"
    )

    // Extra core filename base aliases for popular cores outside the default built-in list
    private val EXTRA_CORE_PLATFORM_HINTS: Map<String, Set<String>> = mapOf(
        "nestopia" to setOf("nes", "fds"),
        "quicknes" to setOf("nes"),
        "snes9x2010" to setOf("snes"),
        "snes9x_current" to setOf("snes"),
        "mesen-s" to setOf("snes", "gb", "gbc"),
        "vba_next" to setOf("gba"),
        "vbam" to setOf("gba", "gb", "gbc"),
        "gpsp" to setOf("gba"),
        "parallel_n64" to setOf("n64"),
        "mupen64plus_next_gles2" to setOf("n64", "n64dd"),
        "desmume" to setOf("nds"),
        "desmume2015" to setOf("nds"),
        "melonds" to setOf("nds"),
        "citra" to setOf("n3ds"),
        "citra2018" to setOf("n3ds"),
        "mednafen_psx_hw" to setOf("psx"),
        "mednafen_psx" to setOf("psx"),
        "dolphin" to setOf("gc", "wii"),
        "pcsx2" to setOf("ps2"),
        "lrps2" to setOf("ps2"),
        "kronos" to setOf("saturn"),
        "yabause" to setOf("saturn"),
        "mame" to setOf("arcade", "mame"),
        "fbalpha2012" to setOf("arcade", "fbneo", "cps", "neogeo")
    )

    // Fuzzy label/package matchers so custom-signed forks like "Eden Duo" or "Azahar" are always caught
    private val STANDALONE_APP_LABEL_MATCHERS: List<Pair<String, List<String>>> = listOf(
        "azahar" to listOf("azahar", "lime3ds"),
        "eden_duo" to listOf("eden duo", "eden_duo", "edenduo"),
        "eden" to listOf("eden"),
        "watermelonds" to listOf("watermelonds", "melondualds"),
        "melonds" to listOf("melonds"),
        "drastic" to listOf("drastic"),
        "citra_mmj" to listOf("citra"),
        "dolphin" to listOf("dolphin"),
        "nethersx2" to listOf("nethersx2", "aethersx2"),
        "armsx2" to listOf("armsx2"),
        "duckstation" to listOf("duckstation"),
        "ppsspp_gold" to listOf("ppsspp gold"),
        "ppsspp" to listOf("ppsspp"),
        "cemu" to listOf("cemu"),
        "sudachi" to listOf("sudachi"),
        "yuzu" to listOf("yuzu"),
        "m64plus" to listOf("m64plus"),
        "flycast" to listOf("flycast"),
        "redream" to listOf("redream"),
        "vita3k" to listOf("vita3k"),
        "rpcsx" to listOf("rpcsx"),
        "hakux" to listOf("hakux", "haku_x", "haku x")
    )

    // Extra standalone emulator label/package matchers used to filter the Installed App Picker per console
    private val EXTRA_STANDALONE_PLATFORM_HINTS: List<Pair<Set<String>, List<String>>> = listOf(
        setOf("switch") to listOf("citron", "suyu", "uzuy", "ryujinx", "kenji", "nyushu"),
        setOf("gb", "gbc") to listOf("pizza boy c", "pizzaboyc", "my oldboy", "myoldboy", "gbc.emu"),
        setOf("gba") to listOf("pizza boy gba", "pizza boy a", "pizzaboya", "my boy", "myboy", "gba.emu", "linkboy"),
        setOf("nes", "fds") to listOf("nes.emu", "nostalgia.nes"),
        setOf("snes") to listOf("snes9x ex+", "snes9x ex"),
        setOf("n64") to listOf("mupen64plus fz", "m64plus fz", "n64"),
        setOf("nds") to listOf("nds", "melon", "drastic"),
        setOf("n3ds") to listOf("azahar", "lime3ds", "citra", "mandarine", "borscht"),
        setOf("psx") to listOf("duckstation", "epsxe", "fpse"),
        setOf("ps2") to listOf("nethersx2", "aethersx2", "armsx2", "pcsx2"),
        setOf("psp") to listOf("ppsspp"),
        setOf("gc", "wii") to listOf("dolphin"),
        setOf("dreamcast") to listOf("flycast", "redream"),
        setOf("saturn") to listOf("yaba sanshiro", "yabasanshiro", "saturn.emu"),
        setOf("megadrive", "mastersystem", "gamegear", "segacd") to listOf("md.emu"),
        setOf("pcengine", "tg-cd", "supergrafx") to listOf("pce.emu"),
        setOf("atarilynx") to listOf("lynx.emu"),
        setOf("arcade", "mame", "fbneo", "cps", "neogeo") to listOf("mame4droid", "finalburn", "fbneo"),
        setOf("windows", "ports") to listOf("winlator", "gamehub", "mobox", "exagear"),
        setOf("scummvm") to listOf("scummvm"),
        setOf("dos") to listOf("magic dosbox", "dosbox"),
        setOf("xbox") to listOf("hakux", "haku_x", "haku x")
    )

    private val MULTI_PLATFORM_EMULATOR_TOKENS: List<String> = listOf(
        "lemuroid",
        "retroarch"
    )

    fun extraCorePresetsForPlatform(platformId: String): List<RetroArchCorePreset> {
        val norm = platformId.lowercase()
        return EXTRA_CORE_PLATFORM_HINTS
            .filter { (_, platforms) -> norm in platforms }
            .map { (base, platforms) ->
                val pretty = base.split('_', '-')
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
                RetroArchCorePreset(
                    id = "extra_core_$base",
                    displayName = pretty,
                    coreFileName = "${base}_libretro_android.so",
                    corePath = "/data/user/0/com.retroarch.aarch64/cores/${base}_libretro_android.so",
                    platformIds = platforms
                )
            }
            .sortedBy { it.displayName.lowercase() }
    }

    fun isAppCapableForPlatform(
        app: AndroidAppInfo,
        platformId: String,
        customEmulators: List<CustomEmulatorEntity> = emptyList(),
        detectedStandalones: List<DetectedStandaloneEmulator> = emptyList()
    ): Boolean {
        val norm = platformId.lowercase()
        val pkgLow = app.packageName.lowercase()
        val labelLow = app.label.lowercase()

        // Never surface Infinity-FE itself as an emulator
        if (pkgLow == "com.infinityfe.app") return false

        // 1. Direct match in detected standalone emulators for this console
        if (detectedStandalones.any { it.packageName.equals(app.packageName, ignoreCase = true) && norm in it.supportedPlatformIds }) {
            return true
        }

        // 2. Built-in or custom emulator profile matching this console
        val profiles = EmulatorCatalog.profilesForPlatform(norm, customEmulators)
        if (profiles.any { profile ->
                profile.uriMode != LaunchUriMode.RETROARCH_CORE &&
                    profile.allCandidatePackages().any { it.equals(app.packageName, ignoreCase = true) }
            }
        ) {
            return true
        }

        // 3. Standalone label/package fuzzy matchers backed by catalog platforms
        val standaloneCatalog = EmulatorCatalog.builtInProfiles.filter { it.uriMode != LaunchUriMode.RETROARCH_CORE }
        for ((profileId, tokens) in STANDALONE_APP_LABEL_MATCHERS) {
            val catalogProfile = standaloneCatalog.firstOrNull { it.id == profileId } ?: continue
            if (norm !in catalogProfile.supportedPlatformIds) continue
            val matched = tokens.any { token ->
                if (profileId == "eden") {
                    (labelLow.contains(token) || pkgLow.contains(token)) && !labelLow.contains("duo") && !pkgLow.contains("duo")
                } else {
                    labelLow.contains(token) || pkgLow.contains(token)
                }
            }
            if (matched) return true
        }

        // 4. Extra standalone emulator hints (Citron, Suyu, Pizza Boy, MAME4droid, Winlator, etc.)
        if (EXTRA_STANDALONE_PLATFORM_HINTS.any { (platforms, tokens) ->
                norm in platforms && tokens.any { token -> labelLow.contains(token) || pkgLow.contains(token) }
            }
        ) {
            return true
        }

        // 5. Multi-system frontend/emulator apps (Lemuroid) - exclude RetroArch packages since RetroArch cores have their own section
        if (MULTI_PLATFORM_EMULATOR_TOKENS.any { token ->
                token != "retroarch" && (labelLow.contains(token) || pkgLow.contains(token))
            }
        ) {
            return true
        }

        return false
    }

    fun extractCoreBaseName(fileName: String): String {
        val leaf = fileName.substringAfterLast('/').substringAfterLast('\\').trim()
        return leaf
            .removeSuffix(".so")
            .removeSuffix("_libretro_android")
            .removeSuffix("_libretro")
            .lowercase()
    }

    fun parseLibretroDirectoryFromConfig(configContent: String): String? {
        for (rawLine in configContent.lineSequence()) {
            val line = rawLine.trim()
            if (line.startsWith("#") || !line.startsWith("libretro_directory")) continue
            val value = line.substringAfter('=', "").trim().trim('"').trim()
            if (value.isNotBlank() && !value.equals("default", ignoreCase = true)) {
                return value
            }
        }
        return null
    }

    fun matchCoreFileToDetectedCore(
        coreFileName: String,
        fullPath: String,
        sourceLabel: String
    ): DetectedRetroArchCore {
        val base = extractCoreBaseName(coreFileName)
        val builtInMatch = EmulatorCatalog.builtInProfiles.firstOrNull { profile ->
            profile.uriMode == LaunchUriMode.RETROARCH_CORE &&
                profile.corePath?.let { extractCoreBaseName(it) == base } == true
        }
        if (builtInMatch != null) {
            return DetectedRetroArchCore(
                coreFileName = coreFileName,
                coreBaseName = base,
                corePath = fullPath,
                displayName = builtInMatch.name,
                matchedProfileId = builtInMatch.id,
                supportedPlatformIds = builtInMatch.supportedPlatformIds,
                sourceLabel = sourceLabel
            )
        }
        val hintedPlatforms = EXTRA_CORE_PLATFORM_HINTS[base].orEmpty()
        val pretty = base.split('_', '-')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
            .ifBlank { coreFileName }
        return DetectedRetroArchCore(
            coreFileName = coreFileName,
            coreBaseName = base,
            corePath = fullPath,
            displayName = "RetroArch ($pretty)",
            matchedProfileId = null,
            supportedPlatformIds = hintedPlatforms,
            sourceLabel = sourceLabel
        )
    }

    /**
     * Pure deterministic auto-detect planner:
     *  1) Checks detected RetroArch cores first (when RetroArch is installed) and assigns them.
     *  2) If NO RetroArch core is detected for a platform, scans installed standalone emulator apps
     *     (like Azahar, Eden Duo, Eden, Dolphin, melonDS, DuckStation, PPSSPP, NetherSX2, etc.).
     *  3) Falls back to any installed user-defined custom emulator profile for that platform.
     */
    fun computeAutoDetectPlan(
        platformIds: List<String>,
        installedPackages: Set<String>,
        detectedCores: List<DetectedRetroArchCore>,
        customEmulators: List<CustomEmulatorEntity>,
        installedAndroidApps: List<AndroidAppInfo> = emptyList(),
        scannedDirectories: List<String> = emptyList(),
        retroArchSandboxRestricted: Boolean = false,
        scannedAtMs: Long = System.currentTimeMillis()
    ): SystemEmulatorScanResult {
        val retroArchPackages = RETROARCH_PACKAGES.filter { it in installedPackages }
        val hasRetroArch = retroArchPackages.isNotEmpty()
        val preferredRaPkg = retroArchPackages.firstOrNull()

        // Detect installed standalone emulators from catalog packages + fuzzy app label fallback
        val standaloneById = LinkedHashMap<String, DetectedStandaloneEmulator>()
        val standaloneCatalog = EmulatorCatalog.builtInProfiles
            .filter { it.uriMode != LaunchUriMode.RETROARCH_CORE }

        for (profile in standaloneCatalog) {
            val matchedPkg = profile.allCandidatePackages().firstOrNull { it in installedPackages }
            if (matchedPkg != null) {
                standaloneById[profile.id] = DetectedStandaloneEmulator(
                    profileId = profile.id,
                    displayName = profile.name,
                    packageName = matchedPkg,
                    supportedPlatformIds = profile.supportedPlatformIds,
                    usesDualScreen = profile.usesDualScreen
                )
            }
        }

        // Secondary label/package heuristic scan for forks (e.g. "Eden Duo", "Azahar" custom builds)
        if (installedAndroidApps.isNotEmpty()) {
            for ((profileId, tokens) in STANDALONE_APP_LABEL_MATCHERS) {
                if (profileId in standaloneById) continue
                val catalogProfile = standaloneCatalog.firstOrNull { it.id == profileId } ?: continue
                val matchedApp = installedAndroidApps.firstOrNull { app ->
                    val labelLow = app.label.lowercase()
                    val pkgLow = app.packageName.lowercase()
                    tokens.any { token ->
                        if (profileId == "eden") {
                            // Ensure plain "eden" doesn't shadow "eden duo"
                            (labelLow.contains(token) || pkgLow.contains(token)) && !labelLow.contains("duo") && !pkgLow.contains("duo")
                        } else {
                            labelLow.contains(token) || pkgLow.contains(token)
                        }
                    }
                }
                if (matchedApp != null) {
                    standaloneById[profileId] = DetectedStandaloneEmulator(
                        profileId = catalogProfile.id,
                        displayName = matchedApp.label.ifBlank { catalogProfile.name },
                        packageName = matchedApp.packageName,
                        supportedPlatformIds = catalogProfile.supportedPlatformIds,
                        usesDualScreen = catalogProfile.usesDualScreen
                    )
                }
            }
        }

        val detectedStandalones = standaloneById.values.toList()
        val installedCustomProfiles = customEmulators
            .map(EmulatorCatalog::customEntityToProfile)
            .filter { profile -> profile.allCandidatePackages().any { it in installedPackages } }

        val recommended = LinkedHashMap<String, AutoDetectedAssignment>()
        for (platformId in platformIds) {
            // Priority 1: Detected installed RetroArch core for this platform
            val coreMatch = if (hasRetroArch && preferredRaPkg != null) {
                detectedCores.firstOrNull { core ->
                    core.matchedProfileId != null && platformId in core.supportedPlatformIds
                }
            } else null

            if (coreMatch != null && coreMatch.matchedProfileId != null && preferredRaPkg != null) {
                recommended[platformId] = AutoDetectedAssignment(
                    platformId = platformId,
                    emulatorId = coreMatch.matchedProfileId,
                    displayName = coreMatch.displayName,
                    source = DetectionSource.RETROARCH_CORE,
                    packageName = preferredRaPkg,
                    corePath = coreMatch.corePath
                )
                continue
            }

            // Priority 2: No RetroArch core detected -> match installed standalone app (Azahar, Eden Duo, etc.)
            val standaloneMatch = detectedStandalones.firstOrNull { platformId in it.supportedPlatformIds }
            if (standaloneMatch != null) {
                recommended[platformId] = AutoDetectedAssignment(
                    platformId = platformId,
                    emulatorId = standaloneMatch.profileId,
                    displayName = standaloneMatch.displayName,
                    source = DetectionSource.STANDALONE_APP,
                    packageName = standaloneMatch.packageName
                )
                continue
            }

            // Priority 3: Installed custom emulator profile
            val customMatch = installedCustomProfiles.firstOrNull {
                it.supportedPlatformIds.isEmpty() || platformId in it.supportedPlatformIds
            }
            if (customMatch != null) {
                val pkg = customMatch.allCandidatePackages().firstOrNull { it in installedPackages }
                    ?: customMatch.packageName
                recommended[platformId] = AutoDetectedAssignment(
                    platformId = platformId,
                    emulatorId = customMatch.id,
                    displayName = customMatch.name,
                    source = DetectionSource.CUSTOM_EMULATOR,
                    packageName = pkg,
                    corePath = customMatch.corePath
                )
            }
        }

        return SystemEmulatorScanResult(
            scannedAtMs = scannedAtMs,
            retroArchPackages = retroArchPackages,
            detectedCores = detectedCores,
            detectedStandaloneApps = detectedStandalones,
            recommendedByPlatform = recommended,
            scannedDirectories = scannedDirectories,
            retroArchSandboxRestricted = retroArchSandboxRestricted
        )
    }

    /**
     * Live Android device scan: inspects RetroArch core directories (and retroarch.cfg / config
     * folders) for installed `.so` cores, then falls back to installed standalone apps.
     */
    fun scanSystem(
        context: Context,
        platformIds: List<String>,
        installedPackages: Set<String>,
        customEmulators: List<CustomEmulatorEntity>,
        installedAndroidApps: List<AndroidAppInfo> = emptyList()
    ): SystemEmulatorScanResult {
        val retroArchPackages = RETROARCH_PACKAGES.filter { it in installedPackages }
        val extRoot = runCatching { Environment.getExternalStorageDirectory() }.getOrNull()
        val candidateDirs = LinkedHashMap<String, String>() // canonicalPath -> sourceLabel
        val scannedLabels = mutableListOf<String>()
        var sandboxRestricted = false

        fun addDir(dir: File?, label: String) {
            if (dir == null) return
            val key = runCatching { dir.canonicalPath }.getOrDefault(dir.absolutePath)
            if (key.isNotBlank() && key !in candidateDirs) {
                candidateDirs[key] = label
            }
        }

        if (retroArchPackages.isNotEmpty()) {
            if (extRoot != null) {
                // 1. Parse retroarch.cfg if readable for custom libretro_directory
                val cfgCandidates = buildList {
                    add(File(extRoot, "RetroArch/retroarch.cfg"))
                    retroArchPackages.forEach { pkg ->
                        add(File(extRoot, "Android/data/$pkg/files/retroarch.cfg"))
                    }
                }
                for (cfg in cfgCandidates) {
                    val content = runCatching { if (cfg.isFile && cfg.canRead()) cfg.readText() else null }.getOrNull()
                    if (content != null) {
                        parseLibretroDirectoryFromConfig(content)?.let { configuredDir ->
                            addDir(File(configuredDir), "retroarch.cfg")
                        }
                    }
                }

                // 2. Standard external RetroArch core & download directories
                addDir(File(extRoot, "RetroArch/cores"), "RetroArch/cores")
                addDir(File(extRoot, "RetroArch/downloads"), "RetroArch/downloads")
                for (pkg in retroArchPackages) {
                    addDir(File(extRoot, "Android/data/$pkg/files/cores"), "Android/data/cores")
                    addDir(File(extRoot, "Android/data/$pkg/files/downloads"), "Android/data/downloads")
                }
            }

            // 3. Internal RetroArch core paths (readable on permissive handheld firmware)
            for (pkg in retroArchPackages) {
                addDir(File("/data/user/0/$pkg/cores"), "$pkg/cores")
                addDir(File("/data/data/$pkg/cores"), "$pkg/cores")
            }
        }

        val discoveredCoresByBase = LinkedHashMap<String, DetectedRetroArchCore>()
        for ((dirPath, label) in candidateDirs) {
            val dir = File(dirPath)
            val files = runCatching {
                if (dir.isDirectory) dir.listFiles() else null
            }.getOrNull()
            if (files != null) {
                scannedLabels += label
                files.filter { it.isFile && it.name.endsWith(".so", ignoreCase = true) && it.name.contains("libretro", ignoreCase = true) }
                    .forEach { soFile ->
                        val detected = matchCoreFileToDetectedCore(
                            coreFileName = soFile.name,
                            fullPath = soFile.absolutePath,
                            sourceLabel = label
                        )
                        if (detected.coreBaseName !in discoveredCoresByBase) {
                            discoveredCoresByBase[detected.coreBaseName] = detected
                        }
                    }
            } else if (dirPath.startsWith("/data/")) {
                sandboxRestricted = true
            }
        }

        // 4. Secondary hint: if RetroArch is installed and per-core config folders exist under
        // /RetroArch/config/<CoreName>/ (when /data/user/0/<pkg>/cores is SELinux-sandboxed),
        // infer those installed cores cleanly so users still get automatic RetroArch core matching.
        val preferredRaPkg = retroArchPackages.firstOrNull()
        if (preferredRaPkg != null && extRoot != null) {
            val configDirs = listOf(
                File(extRoot, "RetroArch/config"),
                File(extRoot, "Android/data/$preferredRaPkg/files/config")
            )
            for (cfgRoot in configDirs) {
                val subDirs = runCatching { if (cfgRoot.isDirectory) cfgRoot.listFiles() else null }.getOrNull()
                    ?: continue
                scannedLabels += "RetroArch/config"
                for (sub in subDirs) {
                    if (!sub.isDirectory) continue
                    val profileId = CONFIG_DIR_TO_PROFILE_ID[sub.name.trim().lowercase()] ?: continue
                    val profile = EmulatorCatalog.findById(profileId, emptyList()) ?: continue
                    val rawCorePath = profile.corePath.orEmpty()
                        .replace("/com.retroarch.aarch64/", "/$preferredRaPkg/")
                    val fileName = rawCorePath.substringAfterLast('/')
                    val base = extractCoreBaseName(fileName)
                    if (base !in discoveredCoresByBase) {
                        discoveredCoresByBase[base] = DetectedRetroArchCore(
                            coreFileName = fileName,
                            coreBaseName = base,
                            corePath = rawCorePath,
                            displayName = profile.name,
                            matchedProfileId = profile.id,
                            supportedPlatformIds = profile.supportedPlatformIds,
                            sourceLabel = "RetroArch/config"
                        )
                    }
                }
            }
        }

        // Order discovered cores to match built-in catalog priority first, then alphabetical
        val catalogOrder = EmulatorCatalog.builtInProfiles.mapIndexed { idx, p -> p.id to idx }.toMap()
        val orderedCores = discoveredCoresByBase.values.sortedWith(
            compareBy<DetectedRetroArchCore> { core ->
                core.matchedProfileId?.let { catalogOrder[it] } ?: Int.MAX_VALUE
            }.thenBy { it.displayName.lowercase() }
        )

        return computeAutoDetectPlan(
            platformIds = platformIds,
            installedPackages = installedPackages,
            detectedCores = orderedCores,
            customEmulators = customEmulators,
            installedAndroidApps = installedAndroidApps,
            scannedDirectories = scannedLabels.distinct(),
            retroArchSandboxRestricted = sandboxRestricted && orderedCores.isEmpty()
        )
    }
}
