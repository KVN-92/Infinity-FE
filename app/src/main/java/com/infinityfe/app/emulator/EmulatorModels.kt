package com.infinityfe.app.emulator

enum class LaunchUriMode {
    POSIX_PATH_EXTRA,
    CONTENT_URI_DATA,
    URI_STRING_EXTRA,
    RETROARCH_CORE
}

data class EmulatorProfile(
    val id: String,
    val name: String,
    val packageName: String,
    val activityName: String,
    val action: String = "android.intent.action.VIEW",
    val mimeType: String? = null,
    val uriMode: LaunchUriMode,
    val pathExtraKey: String? = null,
    val corePath: String? = null,
    val supportedPlatformIds: Set<String>,
    val usesDualScreen: Boolean = false,
    val isCustom: Boolean = false,
    val packageAliases: List<String> = emptyList(),
    val onlyShowWhenInstalled: Boolean = false
) {
    fun allCandidatePackages(): List<String> = buildList {
        add(packageName)
        addAll(packageAliases)
    }.distinct()
}

data class LaunchSpec(
    val packageName: String,
    val activityName: String,
    val action: String,
    val dataUri: String? = null,
    val mimeType: String? = null,
    val extras: Map<String, String> = emptyMap(),
    val grantReadUriPermission: Boolean = false,
    val targetDisplayId: Int? = null,
    val clearTask: Boolean = false,
    val singleTop: Boolean = false
)

enum class LaunchFailureKind {
    MISSING_ROM,
    ROM_UNREADABLE,
    NO_EMULATOR_CONFIGURED,
    EMULATOR_NOT_INSTALLED,
    INTENT_REJECTED
}

sealed class LaunchResult {
    data class Success(
        val emulatorName: String,
        val emulatorUsesDualScreen: Boolean,
        val targetDisplayId: Int?,
        val packageName: String? = null,
        val profileId: String = "",
        val isRetroArch: Boolean = false,
        val corePath: String? = null
    ) : LaunchResult()

    data class Failure(
        val reason: String,
        val missingPackage: String? = null,
        val kind: LaunchFailureKind = LaunchFailureKind.INTENT_REJECTED
    ) : LaunchResult()
}
