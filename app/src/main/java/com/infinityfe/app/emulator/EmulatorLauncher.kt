package com.infinityfe.app.emulator

import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityManager
import android.app.ActivityOptions
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.view.Display
import androidx.core.content.FileProvider
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.diagnostics.DiagnosticsLogStore
import com.infinityfe.app.diagnostics.LogCategory
import com.infinityfe.app.display.startExternalActivityOnDisplay
import java.io.File

data class ResolvedEmulator(
    val profile: EmulatorProfile,
    val installedPackageName: String?,
    val isInstalled: Boolean
)

data class LaunchCommandInspection(
    val emulatorName: String,
    val isInstalled: Boolean,
    val uriModeLabel: String,
    val spec: LaunchSpec,
    val flagsSummary: String,
    val targetDisplaySummary: String,
    val amStartPreview: String
)

class EmulatorLauncher(
    private val diagnostics: DiagnosticsLogStore? = null
) {

    fun queryInstalledPackages(context: Context): Set<String> {
        val pm = context.packageManager
        val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledPackages(0)
        }
        return packages.mapNotNull { it.packageName }.toSet()
    }

    fun resolveInstalledPackage(
        profile: EmulatorProfile,
        installedPackages: Set<String>
    ): String? {
        return profile.allCandidatePackages().firstOrNull { it in installedPackages }
    }

    fun resolveEmulatorForGame(
        game: GameEntity,
        platform: PlatformEntity,
        customEmulators: List<CustomEmulatorEntity>,
        installedPackages: Set<String>,
        detectedCoreProfileIds: Set<String> = emptySet()
    ): ResolvedEmulator? {
        val overrideProfile = EmulatorCatalog.findById(game.emulatorOverrideId, customEmulators)
        if (overrideProfile != null) {
            val installedPkg = resolveInstalledPackage(overrideProfile, installedPackages)
            return ResolvedEmulator(
                profile = overrideProfile,
                installedPackageName = installedPkg,
                isInstalled = installedPkg != null
            )
        }

        val defaultProfile = EmulatorCatalog.findById(platform.defaultEmulatorId, customEmulators)
        if (defaultProfile != null) {
            val installedPkg = resolveInstalledPackage(defaultProfile, installedPackages)
            if (installedPkg != null) {
                return ResolvedEmulator(
                    profile = defaultProfile,
                    installedPackageName = installedPkg,
                    isInstalled = true
                )
            }
        }

        val compatible = EmulatorCatalog.profilesForPlatform(platform.id, customEmulators)
        val prioritized = compatible.sortedBy { candidate ->
            val isRa = candidate.uriMode == LaunchUriMode.RETROARCH_CORE
            when {
                isRa && candidate.id in detectedCoreProfileIds -> 0
                !isRa && !candidate.isCustom -> 1
                candidate.isCustom -> 2
                else -> 3
            }
        }
        for (candidate in prioritized) {
            val installedPkg = resolveInstalledPackage(candidate, installedPackages)
            if (installedPkg != null) {
                return ResolvedEmulator(
                    profile = candidate,
                    installedPackageName = installedPkg,
                    isInstalled = true
                )
            }
        }

        val fallback = defaultProfile ?: compatible.firstOrNull() ?: return null
        return ResolvedEmulator(
            profile = fallback,
            installedPackageName = null,
            isInstalled = false
        )
    }

    fun buildLaunchSpec(
        romPath: String?,
        romUri: String?,
        profile: EmulatorProfile,
        resolvedPackageName: String = profile.packageName,
        contentUriResolver: (String) -> String? = { null },
        targetDisplayId: Int? = null,
        retroArchConfigResolver: (String) -> String? = ::defaultRetroArchConfigResolver,
        explicitRetroArchConfigOverride: String? = null,
        imeResolver: () -> String? = { null },
        resumeExistingSession: Boolean = false
    ): LaunchSpec {
        val extras = LinkedHashMap<String, String>()
        var dataUri: String? = null
        var grantUri = false
        val clearTask = false
        var singleTop = false

        when (profile.uriMode) {
            LaunchUriMode.RETROARCH_CORE -> {
                singleTop = resumeExistingSession
                val romValue = romPath?.takeIf { it.isNotBlank() } ?: romUri.orEmpty()
                if (romValue.isNotBlank()) {
                    extras["ROM"] = romValue
                }
                val rawCore = profile.corePath.orEmpty()
                val pkgAdjustedCore = if (rawCore.contains("/com.retroarch.aarch64/") &&
                    resolvedPackageName != "com.retroarch.aarch64"
                ) {
                    rawCore.replace("/com.retroarch.aarch64/", "/$resolvedPackageName/")
                } else {
                    rawCore
                }
                val adjustedCore = if (pkgAdjustedCore.startsWith("/data/data/")) {
                    "/data/user/0/" + pkgAdjustedCore.removePrefix("/data/data/")
                } else {
                    pkgAdjustedCore
                }
                if (adjustedCore.isNotBlank()) {
                    extras["LIBRETRO"] = adjustedCore
                }
                val resolvedCfg = explicitRetroArchConfigOverride?.trim()?.takeIf { it.isNotEmpty() }
                    ?: retroArchConfigResolver(resolvedPackageName)?.takeIf { it.isNotBlank() }
                resolvedCfg?.let { extras["CONFIGFILE"] = it }
                imeResolver()
                    ?.takeIf { it.isNotBlank() }
                    ?.let { extras["IME"] = it }
                if (romValue.startsWith("content://")) {
                    dataUri = romValue
                    grantUri = true
                }
            }

            LaunchUriMode.CONTENT_URI_DATA -> {
                val resolvedContent = when {
                    !romUri.isNullOrBlank() -> romUri
                    !romPath.isNullOrBlank() -> contentUriResolver(romPath) ?: "file://$romPath"
                    else -> null
                }
                dataUri = resolvedContent
                grantUri = resolvedContent?.startsWith("content://") == true
            }

            LaunchUriMode.POSIX_PATH_EXTRA -> {
                val key = profile.pathExtraKey ?: "AutoStartFile"
                val pathValue = romPath?.takeIf { it.isNotBlank() } ?: romUri.orEmpty()
                if (pathValue.isNotBlank()) {
                    extras[key] = pathValue
                }
                if (!romUri.isNullOrBlank() && romUri.startsWith("content://")) {
                    dataUri = romUri
                    grantUri = true
                }
            }

            LaunchUriMode.URI_STRING_EXTRA -> {
                val key = profile.pathExtraKey ?: "GAME_PATH"
                val resolvedValue = when {
                    !romUri.isNullOrBlank() -> romUri
                    !romPath.isNullOrBlank() -> contentUriResolver(romPath) ?: "file://$romPath"
                    else -> null
                }
                if (!resolvedValue.isNullOrBlank()) {
                    extras[key] = resolvedValue
                    dataUri = resolvedValue
                    grantUri = resolvedValue.startsWith("content://")
                }
            }
        }

        return LaunchSpec(
            packageName = resolvedPackageName,
            activityName = profile.activityName,
            action = profile.action,
            dataUri = dataUri,
            mimeType = profile.mimeType,
            extras = extras,
            grantReadUriPermission = grantUri,
            targetDisplayId = targetDisplayId,
            clearTask = clearTask,
            singleTop = singleTop
        )
    }

    fun launchGame(
        context: Context,
        game: GameEntity,
        platform: PlatformEntity,
        customEmulators: List<CustomEmulatorEntity>,
        targetDisplayId: Int? = null,
        hostDisplayId: Int = Display.DEFAULT_DISPLAY,
        explicitProfileOverride: EmulatorProfile? = null,
        detectedCoreProfileIds: Set<String> = emptySet(),
        resumeExistingSession: Boolean = false
    ): LaunchResult {
        if (game.romPath.isNullOrBlank() && game.romUri.isNullOrBlank()) {
            val msg = "No ROM file or URI found for ${game.title}. Rescan your ROM folder in Settings."
            diagnostics?.warn(LogCategory.LAUNCH, "LaunchRejected", msg)
            return LaunchResult.Failure(
                reason = msg,
                kind = LaunchFailureKind.MISSING_ROM
            )
        }

        val romAccess = RomVerifier.checkQuickAccess(context, game)
        if (!romAccess.isAccessible) {
            val failureKind = when (romAccess.status) {
                RomAccessStatus.MISSING, RomAccessStatus.EMPTY -> LaunchFailureKind.MISSING_ROM
                RomAccessStatus.UNREADABLE -> LaunchFailureKind.ROM_UNREADABLE
                RomAccessStatus.ACCESSIBLE -> LaunchFailureKind.INTENT_REJECTED
            }
            diagnostics?.warn(
                category = LogCategory.LAUNCH,
                tag = "RomVerifyFailed",
                message = romAccess.message,
                details = "game=${game.title}, status=${romAccess.status}"
            )
            return LaunchResult.Failure(
                reason = romAccess.message,
                kind = failureKind
            )
        }

        val installed = queryInstalledPackages(context)
        val resolved = if (explicitProfileOverride != null) {
            val matchedPkg = when {
                explicitProfileOverride.packageName in installed -> explicitProfileOverride.packageName
                else -> explicitProfileOverride.packageAliases.firstOrNull { it in installed }
            }
            ResolvedEmulator(
                profile = explicitProfileOverride,
                installedPackageName = matchedPkg,
                isInstalled = matchedPkg != null
            )
        } else {
            resolveEmulatorForGame(
                game = game,
                platform = platform,
                customEmulators = customEmulators,
                installedPackages = installed,
                detectedCoreProfileIds = detectedCoreProfileIds
            )
        }

        if (resolved == null) {
            val msg = "No emulator configured for ${platform.displayName}."
            diagnostics?.warn(LogCategory.LAUNCH, "LaunchRejected", msg)
            return LaunchResult.Failure(
                reason = msg,
                kind = LaunchFailureKind.NO_EMULATOR_CONFIGURED
            )
        }

        val targetPkg = resolved.installedPackageName
        if (!resolved.isInstalled || targetPkg == null) {
            val msg = "${resolved.profile.name} is not installed (${resolved.profile.packageName})."
            diagnostics?.warn(LogCategory.LAUNCH, "LaunchRejected", msg)
            return LaunchResult.Failure(
                reason = msg,
                missingPackage = resolved.profile.packageName,
                kind = LaunchFailureKind.EMULATOR_NOT_INSTALLED
            )
        }

        val effectiveTargetDisplayId = effectiveCrossDisplayTarget(
            targetDisplayId = targetDisplayId,
            hostDisplayId = hostDisplayId
        )
        val spec = buildLaunchSpec(
            romPath = game.romPath,
            romUri = game.romUri,
            profile = resolved.profile,
            resolvedPackageName = targetPkg,
            contentUriResolver = { path -> createFileProviderUri(context, path) },
            targetDisplayId = effectiveTargetDisplayId,
            explicitRetroArchConfigOverride = game.retroArchConfigPath,
            imeResolver = { defaultImeResolver(context) },
            resumeExistingSession = resumeExistingSession
        )

        val intent = buildAndroidIntent(spec)
        if (spec.grantReadUriPermission && spec.dataUri != null) {
            runCatching {
                context.grantUriPermission(
                    spec.packageName,
                    Uri.parse(spec.dataUri),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }

        val launchOptions = effectiveTargetDisplayId?.let { displayId ->
            ActivityOptions.makeBasic().setLaunchDisplayId(displayId).toBundle()
        }
        val fromActivity = context is Activity
        val isRetroArch = resolved.profile.uriMode == LaunchUriMode.RETROARCH_CORE
        val corePath = spec.extras["LIBRETRO"]

        return try {
            context.startActivity(intent, launchOptions)
            diagnostics?.info(
                category = LogCategory.LAUNCH,
                tag = "EmulatorLaunch",
                message = "Launched '${game.title}' via ${resolved.profile.name}",
                details = "pkg=${spec.packageName}, activity=${spec.activityName}, clearTask=${spec.clearTask}, singleTop=${spec.singleTop}, targetDisplay=$effectiveTargetDisplayId, hostDisplay=$hostDisplayId, fromActivity=$fromActivity, config=${spec.extras["CONFIGFILE"] ?: "none"}"
            )
            LaunchResult.Success(
                emulatorName = resolved.profile.name,
                emulatorUsesDualScreen = resolved.profile.usesDualScreen,
                targetDisplayId = effectiveTargetDisplayId,
                packageName = spec.packageName,
                profileId = resolved.profile.id,
                isRetroArch = isRetroArch,
                corePath = corePath
            )
        } catch (t: Throwable) {
            // Fallback to launcher intent if explicit activity class differs in a fork
            val fallbackIntent = context.packageManager.getLaunchIntentForPackage(targetPkg)?.apply {
                addFlags(resolveIntentFlags(spec))
                spec.dataUri?.let { setDataAndType(Uri.parse(it), spec.mimeType) }
                spec.extras.forEach { (k, v) -> putExtra(k, v) }
            }
            if (fallbackIntent != null) {
                try {
                    context.startActivity(fallbackIntent, launchOptions)
                    diagnostics?.info(
                        category = LogCategory.LAUNCH,
                        tag = "EmulatorLaunch",
                        message = "Launched '${game.title}' via ${resolved.profile.name} (fallback)",
                        details = "pkg=${spec.packageName}, primaryError=${t.javaClass.simpleName}, targetDisplay=$effectiveTargetDisplayId, fromActivity=$fromActivity"
                    )
                    return LaunchResult.Success(
                        emulatorName = resolved.profile.name,
                        emulatorUsesDualScreen = resolved.profile.usesDualScreen,
                        targetDisplayId = effectiveTargetDisplayId,
                        packageName = spec.packageName,
                        profileId = resolved.profile.id,
                        isRetroArch = isRetroArch,
                        corePath = corePath
                    )
                } catch (_: Throwable) {
                    // Fall through to failure
                }
            }
            val errMsg = "Failed to launch ${resolved.profile.name}: ${t.localizedMessage ?: t.javaClass.simpleName}"
            diagnostics?.error(
                category = LogCategory.LAUNCH,
                tag = "EmulatorLaunch",
                message = errMsg,
                details = "game=${game.title}, pkg=${spec.packageName}, action=${spec.action}"
            )
            LaunchResult.Failure(
                reason = errMsg,
                missingPackage = spec.packageName,
                kind = LaunchFailureKind.INTENT_REJECTED
            )
        }
    }

    fun inspectLaunchCommand(
        context: Context,
        game: GameEntity,
        platform: PlatformEntity,
        customEmulators: List<CustomEmulatorEntity>,
        targetDisplayId: Int? = null,
        hostDisplayId: Int = Display.DEFAULT_DISPLAY,
        detectedCoreProfileIds: Set<String> = emptySet()
    ): LaunchCommandInspection? {
        val installed = queryInstalledPackages(context)
        val resolved = resolveEmulatorForGame(
            game = game,
            platform = platform,
            customEmulators = customEmulators,
            installedPackages = installed,
            detectedCoreProfileIds = detectedCoreProfileIds
        ) ?: return null
        val pkg = resolved.installedPackageName ?: resolved.profile.packageName
        val effectiveTargetDisplayId = effectiveCrossDisplayTarget(
            targetDisplayId = targetDisplayId,
            hostDisplayId = hostDisplayId
        )
        val spec = buildLaunchSpec(
            romPath = game.romPath,
            romUri = game.romUri,
            profile = resolved.profile,
            resolvedPackageName = pkg,
            contentUriResolver = { path -> createFileProviderUri(context, path) },
            targetDisplayId = effectiveTargetDisplayId,
            explicitRetroArchConfigOverride = game.retroArchConfigPath,
            imeResolver = { defaultImeResolver(context) }
        )
        val flagNames = buildList {
            add("FLAG_ACTIVITY_NEW_TASK")
            add(if (spec.clearTask) "FLAG_ACTIVITY_CLEAR_TASK" else "FLAG_ACTIVITY_CLEAR_TOP")
            if (spec.singleTop) add("FLAG_ACTIVITY_SINGLE_TOP")
            if (spec.grantReadUriPermission) add("FLAG_GRANT_READ_URI_PERMISSION")
        }.joinToString(" | ")

        val componentStr = if (spec.activityName.isNotBlank()) {
            val act = if (spec.activityName.startsWith(".")) "${spec.packageName}${spec.activityName}" else spec.activityName
            "${spec.packageName}/$act"
        } else {
            spec.packageName
        }

        val amStart = buildString {
            append("am start -a ").append(spec.action)
            append(" -n ").append(componentStr)
            spec.dataUri?.let { append(" -d \"").append(it).append("\"") }
            spec.mimeType?.let { append(" -t \"").append(it).append("\"") }
            effectiveTargetDisplayId?.let { append(" --display ").append(it) }
            spec.extras.forEach { (k, v) ->
                append(" --es ").append(k).append(" \"").append(v).append("\"")
            }
        }

        return LaunchCommandInspection(
            emulatorName = resolved.profile.name,
            isInstalled = resolved.isInstalled,
            uriModeLabel = resolved.profile.uriMode.name,
            spec = spec,
            flagsSummary = flagNames,
            targetDisplaySummary = when (effectiveTargetDisplayId) {
                null -> "Host / Primary Display ($hostDisplayId)"
                else -> "External / Secondary Display ($effectiveTargetDisplayId)"
            },
            amStartPreview = amStart
        )
    }

    fun buildFallbackCandidates(
        platform: PlatformEntity,
        customEmulators: List<CustomEmulatorEntity>,
        installedPackages: Set<String>,
        excludeProfileId: String? = null
    ): List<ResolvedEmulator> {
        val compatible = EmulatorCatalog.profilesForPlatform(platform.id, customEmulators)
            .filter { excludeProfileId == null || it.id != excludeProfileId }
        val resolved = compatible.map { profile ->
            val matchedPkg = when {
                profile.packageName in installedPackages -> profile.packageName
                else -> profile.packageAliases.firstOrNull { it in installedPackages }
            }
            ResolvedEmulator(
                profile = profile,
                installedPackageName = matchedPkg,
                isInstalled = matchedPkg != null
            )
        }
        return resolved.sortedWith(
            compareByDescending<ResolvedEmulator> { it.isInstalled }
                .thenByDescending { it.profile.id == platform.defaultEmulatorId }
                .thenByDescending { it.profile.usesDualScreen == platform.usesDualScreenByDefault }
        )
    }

    fun openStoreOrWebForPackage(
        context: Context,
        packageName: String,
        targetDisplayId: Int? = null
    ): Boolean {
        if (packageName.isBlank()) return false
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
        val launchedMarket = startExternalActivityOnDisplay(
            launchContext = context,
            intent = marketIntent,
            targetDisplayId = targetDisplayId,
            forceNewTask = true
        )
        if (launchedMarket) return true

        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
        )
        val launchedWeb = startExternalActivityOnDisplay(
            launchContext = context,
            intent = webIntent,
            targetDisplayId = targetDisplayId,
            forceNewTask = true
        )
        if (!launchedWeb) {
            diagnostics?.warn(
                category = LogCategory.LAUNCH,
                tag = "StoreFallback",
                message = "Could not open Play Store or web link for $packageName"
            )
        }
        return launchedWeb
    }

    fun launchAndroidApp(
        context: Context,
        packageName: String,
        targetDisplayId: Int? = null,
        hostDisplayId: Int = Display.DEFAULT_DISPLAY
    ): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val effectiveTargetDisplayId = effectiveCrossDisplayTarget(
            targetDisplayId = targetDisplayId,
            hostDisplayId = hostDisplayId
        )
        return try {
            val options = effectiveTargetDisplayId?.let { displayId ->
                ActivityOptions.makeBasic().setLaunchDisplayId(displayId).toBundle()
            }
            context.startActivity(intent, options)
            diagnostics?.info(
                category = LogCategory.LAUNCH,
                tag = "AppLaunch",
                message = "Launched $packageName (targetDisplay=${effectiveTargetDisplayId ?: "default"})"
            )
            true
        } catch (t: Throwable) {
            diagnostics?.warn(
                category = LogCategory.LAUNCH,
                tag = "AppLaunch",
                message = "Failed launching $packageName (targetDisplay=${effectiveTargetDisplayId ?: "default"}): ${t.message}"
            )
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun killBackgroundEmulatorPackages(
        context: Context,
        packageNames: Collection<String>
    ): Set<String> {
        val targets = packageNames.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (targets.isEmpty()) return emptySet()
        val am = context.getSystemService(ActivityManager::class.java) ?: return emptySet()
        val killed = linkedSetOf<String>()
        targets.forEach { pkg ->
            val ok = runCatching {
                am.killBackgroundProcesses(pkg)
                true
            }.getOrDefault(false)
            if (ok) {
                killed += pkg
            }
        }
        if (killed.isNotEmpty()) {
            diagnostics?.info(
                category = LogCategory.LAUNCH,
                tag = "EmulatorKillBg",
                message = "Requested background process cleanup before switch",
                details = "packages=${killed.joinToString(",")}"
            )
        }
        return killed
    }

    fun bringRunningPackageToFront(
        context: Context,
        packageName: String,
        targetDisplayId: Int? = null,
        hostDisplayId: Int = Display.DEFAULT_DISPLAY
    ): Boolean {
        if (packageName.isBlank()) return false
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        val effectiveTargetDisplayId = effectiveCrossDisplayTarget(
            targetDisplayId = targetDisplayId,
            hostDisplayId = hostDisplayId
        )
        return try {
            val options = effectiveTargetDisplayId?.let { displayId ->
                ActivityOptions.makeBasic().setLaunchDisplayId(displayId).toBundle()
            }
            context.startActivity(intent, options)
            diagnostics?.info(
                category = LogCategory.LAUNCH,
                tag = "EmulatorResume",
                message = "Brought running session $packageName back to front",
                details = "targetDisplay=${effectiveTargetDisplayId ?: "default"}"
            )
            true
        } catch (t: Throwable) {
            diagnostics?.warn(
                category = LogCategory.LAUNCH,
                tag = "EmulatorResume",
                message = "Could not resume $packageName directly: ${t.message}"
            )
            false
        }
    }

    fun hasPackageExitedSince(
        context: Context,
        packageName: String,
        sinceWallMs: Long,
        hasUsageStatsPermission: Boolean,
        nowWallMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!hasUsageStatsPermission || packageName.isBlank() || sinceWallMs <= 0L || nowWallMs <= sinceWallMs) {
            return false
        }
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return false
        val events = runCatching {
            val queried = usageStatsManager.queryEvents(sinceWallMs, nowWallMs) ?: return@runCatching emptyList()
            val list = ArrayList<Pair<Int, Long>>()
            val event = UsageEvents.Event()
            while (queried.hasNextEvent()) {
                queried.getNextEvent(event)
                if (event.packageName == packageName ||
                    event.eventType == UsageEvents.Event.DEVICE_SHUTDOWN ||
                    event.eventType == UsageEvents.Event.DEVICE_STARTUP
                ) {
                    list += event.eventType to event.timeStamp
                }
            }
            list
        }.getOrDefault(emptyList())
        return didPackageExitFromUsageEvents(events)
    }

    internal fun resolveIntentFlags(spec: LaunchSpec): Int {
        var flags = Intent.FLAG_ACTIVITY_NEW_TASK
        flags = flags or if (spec.clearTask) {
            Intent.FLAG_ACTIVITY_CLEAR_TASK
        } else {
            Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        if (spec.singleTop) {
            flags = flags or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        if (spec.grantReadUriPermission) {
            flags = flags or Intent.FLAG_GRANT_READ_URI_PERMISSION
        }
        return flags
    }

    internal fun buildAndroidIntent(spec: LaunchSpec): Intent {
        return Intent(spec.action).apply {
            if (spec.activityName.isNotBlank()) {
                val resolvedActivity = if (spec.activityName.startsWith(".")) {
                    spec.packageName + spec.activityName
                } else {
                    spec.activityName
                }
                component = ComponentName(spec.packageName, resolvedActivity)
            } else {
                setPackage(spec.packageName)
            }

            if (spec.dataUri != null) {
                val parsed = Uri.parse(spec.dataUri)
                if (spec.mimeType != null) {
                    setDataAndType(parsed, spec.mimeType)
                } else {
                    data = parsed
                }
            }

            spec.extras.forEach { (key, value) ->
                putExtra(key, value)
            }

            addFlags(resolveIntentFlags(spec))
        }
    }

    internal fun effectiveCrossDisplayTarget(
        targetDisplayId: Int?,
        hostDisplayId: Int = Display.DEFAULT_DISPLAY
    ): Int? {
        if (targetDisplayId == null || targetDisplayId == Display.INVALID_DISPLAY) return null
        return targetDisplayId.takeIf { it != hostDisplayId }
    }

    private fun defaultRetroArchConfigResolver(packageName: String): String? {
        val extRoot = runCatching { Environment.getExternalStorageDirectory() }.getOrNull()
        val candidates = buildList {
            if (extRoot != null) {
                add(File(extRoot, "Android/data/$packageName/files/retroarch.cfg"))
                add(File(extRoot, "RetroArch/retroarch.cfg"))
            }
            add(File("/storage/emulated/0/Android/data/$packageName/files/retroarch.cfg"))
            add(File("/storage/emulated/0/RetroArch/retroarch.cfg"))
        }
        return candidates
            .firstOrNull { file -> runCatching { file.isFile && file.canRead() }.getOrDefault(false) }
            ?.absolutePath
    }

    private fun defaultImeResolver(context: Context): String? {
        val configured = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        }.getOrNull()?.takeIf { it.isNotBlank() }
        return configured ?: DEFAULT_RETROARCH_IME
    }

    private fun createFileProviderUri(context: Context, path: String): String? {
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            ).toString()
        }.getOrNull()
    }

    companion object {
        const val DEFAULT_RETROARCH_IME = "com.android.inputmethod.latin/.LatinIME"
        val RETROARCH_PACKAGES = listOf(
            "com.retroarch.aarch64",
            "com.retroarch",
            "com.retroarch.ra32",
            "com.retroarch.plus"
        )
    }
}

internal const val USAGE_EVENT_ACTIVITY_DESTROYED = 24

internal fun didPackageExitFromUsageEvents(events: List<Pair<Int, Long>>): Boolean {
    var lastResumedAt = 0L
    var lastDestroyedAt = 0L
    for ((eventType, timestampMs) in events) {
        when (eventType) {
            UsageEvents.Event.ACTIVITY_RESUMED -> {
                if (timestampMs >= lastResumedAt) lastResumedAt = timestampMs
            }
            USAGE_EVENT_ACTIVITY_DESTROYED,
            UsageEvents.Event.DEVICE_SHUTDOWN,
            UsageEvents.Event.DEVICE_STARTUP -> {
                if (timestampMs >= lastDestroyedAt) lastDestroyedAt = timestampMs
            }
        }
    }
    return lastDestroyedAt > 0L && lastDestroyedAt >= lastResumedAt
}
