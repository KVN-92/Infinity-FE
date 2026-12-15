package com.infinityfe.app.emulator

import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.repository.AndroidAppInfo
import java.net.URLDecoder

data class EmulatorPickerItem(
    val profile: EmulatorProfile,
    val isInstalled: Boolean,
    val matchedPackage: String?,
    val kindLabel: String,
    val isCoreDetectedOnDisk: Boolean = false,
    val detectionSource: DetectionSource = DetectionSource.NONE
) {
    val isRetroArch: Boolean
        get() = profile.uriMode == LaunchUriMode.RETROARCH_CORE

    val coreDisplayName: String?
        get() = profile.corePath
            ?.substringAfterLast('/')
            ?.substringAfterLast('\\')
            ?.takeIf { it.isNotBlank() }
}

data class EmulatorPickerGroup(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val items: List<EmulatorPickerItem>
)

data class GroupedEmulatorOptions(
    val platformId: String,
    val autoTitle: String,
    val resolvedAutoItem: EmulatorPickerItem?,
    val groups: List<EmulatorPickerGroup>,
    val installedCount: Int,
    val totalCount: Int
) {
    val flatItems: List<EmulatorPickerItem> = groups.flatMap { it.items }

    fun findItem(profileId: String?): EmulatorPickerItem? {
        if (profileId.isNullOrBlank()) return null
        return flatItems.firstOrNull { it.profile.id == profileId }
    }
}

data class RetroArchCorePreset(
    val id: String,
    val displayName: String,
    val coreFileName: String,
    val corePath: String,
    val platformIds: Set<String>
)

/**
 * Formats Android POSIX paths and SAF document/tree URIs into clean human-readable labels
 * (e.g. "Internal Storage / ROMs" or "SD Card (9016-4EF8) / Games") so Settings never shows
 * raw encoded content:// strings.
 */
fun formatReadableStoragePath(
    posixPath: String?,
    treeUri: String?,
    fallback: String = "Not configured"
): String {
    val cleanPosix = posixPath?.trim()?.takeIf { it.isNotEmpty() }
    if (cleanPosix != null) {
        return formatPosixDisplay(cleanPosix)
    }

    val cleanUri = treeUri?.trim()?.takeIf { it.isNotEmpty() } ?: return fallback
    val decoded = runCatching { URLDecoder.decode(cleanUri, "UTF-8") }.getOrDefault(cleanUri)

    val marker = when {
        decoded.contains("/tree/") -> decoded.substringAfter("/tree/")
        decoded.contains("/document/") -> decoded.substringAfter("/document/")
        else -> decoded
    }.substringBefore("?")

    val colonIdx = marker.indexOf(':')
    if (colonIdx > 0) {
        val volume = marker.substring(0, colonIdx).substringAfterLast('/')
        val relative = marker.substring(colonIdx + 1)
            .trim('/')
            .split('/')
            .filter { it.isNotBlank() }
            .joinToString(" / ")

        return when {
            volume.equals("primary", ignoreCase = true) -> {
                if (relative.isEmpty()) "Internal Storage" else "Internal Storage / $relative"
            }
            volume.equals("raw", ignoreCase = true) -> {
                formatPosixDisplay("/$relative")
            }
            else -> {
                if (relative.isEmpty()) "SD Card ($volume)" else "SD Card ($volume) / $relative"
            }
        }
    }

    return formatPosixDisplay(marker)
}

private fun formatPosixDisplay(path: String): String {
    val normalized = path.trim().replace('\\', '/')
    val primaryPrefixes = listOf(
        "/storage/emulated/0",
        "/sdcard"
    )
    for (prefix in primaryPrefixes) {
        if (normalized.equals(prefix, ignoreCase = true)) {
            return "Internal Storage"
        }
        if (normalized.startsWith("$prefix/", ignoreCase = true)) {
            val rel = normalized.substring(prefix.length + 1)
                .split('/')
                .filter { it.isNotBlank() }
                .joinToString(" / ")
            return if (rel.isEmpty()) "Internal Storage" else "Internal Storage / $rel"
        }
    }
    if (normalized.startsWith("/storage/")) {
        val parts = normalized.removePrefix("/storage/").split('/').filter { it.isNotBlank() }
        if (parts.isNotEmpty() && !parts[0].equals("emulated", ignoreCase = true)) {
            val vol = parts[0]
            val rel = parts.drop(1).joinToString(" / ")
            return if (rel.isEmpty()) "SD Card ($vol)" else "SD Card ($vol) / $rel"
        }
    }
    return normalized
}

fun buildGroupedEmulatorOptions(
    platformId: String,
    customEmulators: List<CustomEmulatorEntity>,
    installedPackages: Set<String>,
    platformDefaultId: String? = null,
    autoTitle: String = "Auto-Detect (Core → App)",
    scanResult: SystemEmulatorScanResult? = null
): GroupedEmulatorOptions {
    val detectedCoreProfileIds = scanResult?.detectedCoreProfileIds.orEmpty()
    val detectedStandaloneById = scanResult?.detectedStandaloneApps?.associateBy { it.profileId }.orEmpty()
    val compatible = EmulatorCatalog.profilesForPlatform(platformId, customEmulators)
    val items = compatible.map { profile ->
        val matched = profile.allCandidatePackages().firstOrNull { it in installedPackages }
            ?: detectedStandaloneById[profile.id]?.packageName
        val isRa = profile.uriMode == LaunchUriMode.RETROARCH_CORE
        val isCoreDetected = isRa && matched != null && profile.id in detectedCoreProfileIds
        val isInstalled = if (isRa) isCoreDetected else (matched != null)
        val source = when {
            isCoreDetected -> DetectionSource.RETROARCH_CORE
            !isRa && !profile.isCustom && matched != null -> DetectionSource.STANDALONE_APP
            profile.isCustom && matched != null -> DetectionSource.CUSTOM_EMULATOR
            else -> DetectionSource.NONE
        }
        val kind = when {
            profile.isCustom -> "Custom"
            isCoreDetected -> "Detected Core"
            isRa -> "RetroArch"
            else -> "Standalone"
        }
        EmulatorPickerItem(
            profile = profile,
            isInstalled = isInstalled,
            matchedPackage = matched,
            kindLabel = kind,
            isCoreDetectedOnDisk = isCoreDetected,
            detectionSource = source
        )
    }.filter { item -> !item.profile.onlyShowWhenInstalled || item.isInstalled }

    // Priority mirrors EmulatorAutoDetector & EmulatorLauncher:
    //  1) Explicit installed platformDefaultId (when passed for per-game picker)
    //  2) Detected RetroArch core installed on disk
    //  3) Installed standalone emulator app (Azahar, Eden Duo, Dolphin, etc.)
    //  4) Installed custom emulator profile
    //  5) Any other installed compatible profile
    val explicitPlatformDefault = platformDefaultId?.let { defId ->
        items.firstOrNull { it.profile.id == defId }
    }
    val resolvedAuto = when {
        explicitPlatformDefault != null && explicitPlatformDefault.isInstalled -> explicitPlatformDefault
        else -> items.firstOrNull { it.isCoreDetectedOnDisk }
            ?: items.firstOrNull { it.isInstalled && !it.isRetroArch && !it.profile.isCustom }
            ?: items.firstOrNull { it.isInstalled && it.profile.isCustom }
            ?: items.firstOrNull { it.isInstalled }
    }

    val installedItems = items.filter { it.isInstalled }.sortedBy { item ->
        when {
            item.isCoreDetectedOnDisk -> 0
            !item.profile.isCustom && !item.isRetroArch -> 1
            item.profile.isCustom -> 2
            else -> 3
        }
    }
    val uninstalledStandalone = items.filter { !it.isInstalled && !it.profile.isCustom && !it.isRetroArch }
    val uninstalledRetroArch = items.filter { !it.isInstalled && !it.profile.isCustom && it.isRetroArch }
    val uninstalledCustom = items.filter { !it.isInstalled && it.profile.isCustom }

    val groups = buildList {
        if (installedItems.isNotEmpty()) {
            val detectedCoresCount = installedItems.count { it.isCoreDetectedOnDisk }
            val subtitle = when {
                detectedCoresCount > 0 -> "$detectedCoresCount detected core${if (detectedCoresCount == 1) "" else "s"} • ${installedItems.size} ready"
                else -> "${installedItems.size} ready to launch"
            }
            add(
                EmulatorPickerGroup(
                    id = "installed",
                    title = "Detected & Installed on Device",
                    subtitle = subtitle,
                    items = installedItems
                )
            )
        }
        if (uninstalledStandalone.isNotEmpty()) {
            add(
                EmulatorPickerGroup(
                    id = "standalone",
                    title = "Other Standalone Emulators",
                    subtitle = "Not detected on this device",
                    items = uninstalledStandalone
                )
            )
        }
        if (uninstalledRetroArch.isNotEmpty()) {
            add(
                EmulatorPickerGroup(
                    id = "retroarch",
                    title = "Other RetroArch Cores",
                    subtitle = "Requires RetroArch installed",
                    items = uninstalledRetroArch
                )
            )
        }
        if (uninstalledCustom.isNotEmpty()) {
            add(
                EmulatorPickerGroup(
                    id = "custom",
                    title = "Other Custom Profiles",
                    subtitle = "Package not currently installed",
                    items = uninstalledCustom
                )
            )
        }
    }

    return GroupedEmulatorOptions(
        platformId = platformId,
        autoTitle = autoTitle,
        resolvedAutoItem = resolvedAuto,
        groups = groups,
        installedCount = installedItems.size,
        totalCount = items.size
    )
}

fun builtInRetroArchCorePresets(): List<RetroArchCorePreset> {
    return EmulatorCatalog.builtInProfiles
        .filter { it.uriMode == LaunchUriMode.RETROARCH_CORE && !it.corePath.isNullOrBlank() }
        .map { profile ->
            val path = profile.corePath.orEmpty()
            val fileName = path.substringAfterLast('/')
            RetroArchCorePreset(
                id = profile.id,
                displayName = profile.name.removePrefix("RetroArch (").removeSuffix(")"),
                coreFileName = fileName,
                corePath = path,
                platformIds = profile.supportedPlatformIds
            )
        }
        .sortedBy { it.displayName.lowercase() }
}

fun filterDetectedCores(
    cores: List<DetectedRetroArchCore>,
    query: String
): List<DetectedRetroArchCore> {
    val q = query.trim()
    if (q.isEmpty()) return cores
    return cores.filter { core ->
        core.displayName.contains(q, ignoreCase = true) ||
            core.coreFileName.contains(q, ignoreCase = true) ||
            core.coreBaseName.contains(q, ignoreCase = true) ||
            core.sourceLabel.contains(q, ignoreCase = true) ||
            core.supportedPlatformIds.any { it.contains(q, ignoreCase = true) }
    }
}

fun filterCorePresets(
    presets: List<RetroArchCorePreset>,
    query: String
): List<RetroArchCorePreset> {
    val q = query.trim()
    if (q.isEmpty()) return presets
    return presets.filter { preset ->
        preset.displayName.contains(q, ignoreCase = true) ||
            preset.coreFileName.contains(q, ignoreCase = true) ||
            preset.id.contains(q, ignoreCase = true) ||
            preset.platformIds.any { it.contains(q, ignoreCase = true) }
    }
}

fun filterPickerItems(
    items: List<EmulatorPickerItem>,
    query: String
): List<EmulatorPickerItem> {
    val q = query.trim()
    if (q.isEmpty()) return items
    return items.filter { item ->
        item.profile.name.contains(q, ignoreCase = true) ||
            item.profile.packageName.contains(q, ignoreCase = true) ||
            (item.matchedPackage?.contains(q, ignoreCase = true) == true) ||
            (item.coreDisplayName?.contains(q, ignoreCase = true) == true) ||
            item.profile.supportedPlatformIds.any { it.contains(q, ignoreCase = true) }
    }
}

fun filterDetectedStandalones(
    items: List<DetectedStandaloneEmulator>,
    query: String
): List<DetectedStandaloneEmulator> {
    val q = query.trim()
    if (q.isEmpty()) return items
    return items.filter { sa ->
        sa.displayName.contains(q, ignoreCase = true) ||
            sa.packageName.contains(q, ignoreCase = true) ||
            sa.profileId.contains(q, ignoreCase = true) ||
            sa.supportedPlatformIds.any { it.contains(q, ignoreCase = true) }
    }
}

fun filterAndroidApps(
    apps: List<AndroidAppInfo>,
    query: String
): List<AndroidAppInfo> {
    val q = query.trim()
    if (q.isEmpty()) return apps
    return apps.filter { app ->
        app.label.contains(q, ignoreCase = true) ||
            app.packageName.contains(q, ignoreCase = true)
    }
}

sealed interface CompatibleRetroArchCoreChoice {
    data class CatalogProfile(val item: EmulatorPickerItem) : CompatibleRetroArchCoreChoice
    data class DetectedCore(val core: DetectedRetroArchCore) : CompatibleRetroArchCoreChoice
    data class PresetCore(val preset: RetroArchCorePreset, val isDetectedOnDisk: Boolean) : CompatibleRetroArchCoreChoice
}

data class CompatibleRetroArchCoreOption(
    val id: String,
    val displayName: String,
    val coreFileName: String,
    val coreBaseName: String,
    val isDetectedOnDisk: Boolean,
    val sourceLabel: String?,
    val choice: CompatibleRetroArchCoreChoice
)

data class FilteredAndroidAppOption(
    val app: AndroidAppInfo,
    val isCapableForPlatform: Boolean
)

/**
 * Builds the deduplicated list of RetroArch cores compatible with [platformId],
 * prioritizing cores detected locally on device first, followed by compatible catalog
 * and extra Libretro presets for that console.
 */
fun buildCompatibleRetroArchCoreOptions(
    platformId: String,
    options: GroupedEmulatorOptions,
    scanResult: SystemEmulatorScanResult,
    searchQuery: String = ""
): List<CompatibleRetroArchCoreOption> {
    val norm = platformId.lowercase()
    val seenBases = LinkedHashSet<String>()
    val result = mutableListOf<CompatibleRetroArchCoreOption>()

    // 1. Detected cores on device matching this console
    val matchingDetected = scanResult.detectedCores.filter { norm in it.supportedPlatformIds }
    for (core in matchingDetected) {
        val base = core.coreBaseName.lowercase()
        if (!seenBases.add(base)) continue
        val matchedItem = core.matchedProfileId?.let { options.findItem(it) }
        result += CompatibleRetroArchCoreOption(
            id = core.matchedProfileId ?: "det_${core.coreBaseName}",
            displayName = core.displayName,
            coreFileName = core.coreFileName,
            coreBaseName = base,
            isDetectedOnDisk = true,
            sourceLabel = core.sourceLabel,
            choice = if (matchedItem != null) {
                CompatibleRetroArchCoreChoice.CatalogProfile(matchedItem)
            } else {
                CompatibleRetroArchCoreChoice.DetectedCore(core)
            }
        )
    }

    // 2. Compatible built-in & custom RetroArch catalog items for this console
    val catalogCoreItems = options.flatItems.filter { it.isRetroArch }
    for (item in catalogCoreItems) {
        val base = item.profile.corePath?.let(EmulatorAutoDetector::extractCoreBaseName)?.lowercase()
            ?: item.profile.id.lowercase()
        if (!seenBases.add(base)) continue
        result += CompatibleRetroArchCoreOption(
            id = item.profile.id,
            displayName = item.profile.name,
            coreFileName = item.coreDisplayName ?: item.profile.corePath.orEmpty(),
            coreBaseName = base,
            isDetectedOnDisk = item.isCoreDetectedOnDisk,
            sourceLabel = if (item.isCoreDetectedOnDisk) "Detected" else null,
            choice = CompatibleRetroArchCoreChoice.CatalogProfile(item)
        )
    }

    // 3. Extra core presets (e.g., nestopia, snes9x2010, mesen-s, desmume, citra, dolphin, etc.)
    val extraPresets = EmulatorAutoDetector.extraCorePresetsForPlatform(norm)
    for (preset in extraPresets) {
        val base = EmulatorAutoDetector.extractCoreBaseName(preset.coreFileName).lowercase()
        if (!seenBases.add(base)) continue
        val isDetected = scanResult.detectedCoreFileNames.contains(preset.coreFileName.lowercase()) ||
            scanResult.detectedCores.any { it.coreBaseName.equals(base, ignoreCase = true) }
        result += CompatibleRetroArchCoreOption(
            id = preset.id,
            displayName = "RetroArch (${preset.displayName})",
            coreFileName = preset.coreFileName,
            coreBaseName = base,
            isDetectedOnDisk = isDetected,
            sourceLabel = if (isDetected) "Detected" else null,
            choice = CompatibleRetroArchCoreChoice.PresetCore(preset, isDetectedOnDisk = isDetected)
        )
    }

    val q = searchQuery.trim()
    val filtered = if (q.isEmpty()) {
        result
    } else {
        result.filter { opt ->
            opt.displayName.contains(q, ignoreCase = true) ||
                opt.coreFileName.contains(q, ignoreCase = true) ||
                opt.coreBaseName.contains(q, ignoreCase = true) ||
                (opt.sourceLabel?.contains(q, ignoreCase = true) == true)
        }
    }

    return filtered.sortedWith(
        compareByDescending<CompatibleRetroArchCoreOption> { it.isDetectedOnDisk }
            .thenBy { it.displayName.lowercase() }
    )
}

/**
 * Filters installed Android apps for the Console Selection Modal's App Picker.
 * When [showAllApps] is false, returns only apps/emulators capable of launching [platformId]'s ROMs.
 * When [showAllApps] is true, returns all installed Android apps (sorting compatible emulators first).
 */
fun filterInstalledAppsForConsole(
    platformId: String,
    installedAndroidApps: List<AndroidAppInfo>,
    customEmulators: List<CustomEmulatorEntity> = emptyList(),
    scanResult: SystemEmulatorScanResult = SystemEmulatorScanResult(),
    showAllApps: Boolean = false,
    searchQuery: String = ""
): List<FilteredAndroidAppOption> {
    val q = searchQuery.trim()
    val candidates = installedAndroidApps
        .asSequence()
        .filter { !it.packageName.equals("com.infinityfe.app", ignoreCase = true) }
        .filter { app ->
            q.isEmpty() ||
                app.label.contains(q, ignoreCase = true) ||
                app.packageName.contains(q, ignoreCase = true)
        }
        .map { app ->
            val capable = EmulatorAutoDetector.isAppCapableForPlatform(
                app = app,
                platformId = platformId,
                customEmulators = customEmulators,
                detectedStandalones = scanResult.detectedStandaloneApps
            )
            FilteredAndroidAppOption(app = app, isCapableForPlatform = capable)
        }
        .filter { option -> showAllApps || option.isCapableForPlatform }
        .toList()

    return candidates.sortedWith(
        compareByDescending<FilteredAndroidAppOption> { it.isCapableForPlatform }
            .thenBy { it.app.label.ifBlank { it.app.packageName }.lowercase() }
    )
}

