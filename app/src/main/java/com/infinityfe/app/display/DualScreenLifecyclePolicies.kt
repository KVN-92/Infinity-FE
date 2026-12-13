package com.infinityfe.app.display

import android.view.Display

fun isWithinExternalLaunchGrace(
    coord: DualScreenUiState,
    nowElapsedMs: Long
): Boolean {
    if (nowElapsedMs <= 0L) return false
    return coord.externalLaunchGraceUntilElapsedMs > 0L &&
        nowElapsedMs <= coord.externalLaunchGraceUntilElapsedMs
}

fun shouldAutoLaunchSecondaryDisplay(
    isHostResumed: Boolean,
    isHydrated: Boolean,
    isDualScreenActive: Boolean,
    targetDisplay: DisplayDescriptor?,
    coord: DualScreenUiState,
    nowElapsedMs: Long = 0L
): Boolean {
    return isHostResumed &&
        isHydrated &&
        isDualScreenActive &&
        targetDisplay != null &&
        targetDisplay.isOn &&
        !isWithinExternalLaunchGrace(coord, nowElapsedMs) &&
        !coord.secondarySuppressedForSession &&
        !coord.userDismissedSecondary &&
        !coord.secondaryExternalActivityOpen &&
        !coord.secondaryHiddenForBackground &&
        !coord.secondaryActivityAlive
}

/**
 * Policy for explicitly restoring / bringing SecondaryDisplayActivity to the front on Display 1
 * whenever the primary launcher resumes or receives a Home button intent—even if the secondary
 * activity is still alive behind another app on the secondary screen.
 */
fun shouldRestoreSecondaryOnPrimaryForeground(
    isHostResumed: Boolean,
    isHydrated: Boolean,
    isDualScreenActive: Boolean,
    targetDisplay: DisplayDescriptor?,
    coord: DualScreenUiState,
    nowElapsedMs: Long = 0L
): Boolean {
    if (coord.activeSession != null && coord.secondarySuppressedForSession) return false
    if (isWithinExternalLaunchGrace(coord, nowElapsedMs)) return false
    return isHostResumed &&
        isHydrated &&
        isDualScreenActive &&
        targetDisplay != null &&
        targetDisplay.isOn &&
        !coord.secondarySuppressedForSession &&
        !coord.secondaryExternalActivityOpen
}

fun shouldSecondaryMoveToBackground(
    coord: DualScreenUiState,
    isDefaultHomeLauncher: Boolean = false
): Boolean {
    if (coord.secondarySuppressedForSession) return true
    if (isDefaultHomeLauncher) return false
    return coord.secondaryHiddenForBackground && coord.activeSession == null
}

fun shouldRelocateMainToPrimaryDisplay(
    hasDualDisplays: Boolean,
    currentDisplayId: Int,
    primaryDisplayId: Int,
    secondaryDisplayId: Int?
): Boolean {
    return hasDualDisplays &&
        secondaryDisplayId != null &&
        primaryDisplayId != secondaryDisplayId &&
        currentDisplayId == secondaryDisplayId
}

fun shouldSecondaryActivityFinish(
    isHydrated: Boolean,
    isDualScreenActive: Boolean,
    hasDualDisplays: Boolean,
    screenModeTransitionTarget: com.infinityfe.app.data.prefs.ScreenMode? = null
): Boolean {
    if (!isHydrated) return false
    if (screenModeTransitionTarget == com.infinityfe.app.data.prefs.ScreenMode.AUTO_DUAL && hasDualDisplays) {
        return false
    }
    return !isDualScreenActive || !hasDualDisplays
}

fun shouldThrottleSecondaryAutoLaunch(
    nowElapsedMs: Long,
    lastLaunchElapsedMs: Long,
    minCooldownMs: Long = 1_200L
): Boolean {
    if (lastLaunchElapsedMs <= 0L || nowElapsedMs <= 0L) return false
    return (nowElapsedMs - lastLaunchElapsedMs) < minCooldownMs
}

fun shouldSecondaryOwnTextEdit(
    isScreenSwapped: Boolean,
    activeTextEditId: String?,
    appDrawerOnPrimaryTop: Boolean
): Boolean {
    if (activeTextEditId == null) return false
    if (isScreenSwapped) return true
    if (activeTextEditId.startsWith("companion_notes_")) return true
    if (activeTextEditId == "app_drawer_search" && !appDrawerOnPrimaryTop) return true
    return false
}

fun shouldSecondaryConsumeControllerKey(
    isScreenSwapped: Boolean,
    isAlwaysConsumedControllerKey: Boolean,
    isConfirmAction: Boolean,
    handled: Boolean
): Boolean {
    if (handled) return true
    if (!isAlwaysConsumedControllerKey) return false
    return !isScreenSwapped || !isConfirmAction
}

fun resolveActiveUiDisplayId(
    isDualScreenActive: Boolean,
    isScreenSwapped: Boolean,
    primaryDisplayId: Int?,
    secondaryDisplayId: Int?
): Int {
    val primary = primaryDisplayId?.takeIf { it != Display.INVALID_DISPLAY } ?: Display.DEFAULT_DISPLAY
    if (!isDualScreenActive || !isScreenSwapped) return primary
    return secondaryDisplayId?.takeIf { it != Display.INVALID_DISPLAY } ?: primary
}

fun shouldClearSecondaryExternalOpenOnMainResume(
    wasMainLaunchingExternalIntent: Boolean,
    secondaryActivityAlive: Boolean,
    isScreenSwapped: Boolean
): Boolean {
    return wasMainLaunchingExternalIntent || secondaryActivityAlive || !isScreenSwapped
}

fun shouldSkipSecondaryRestoreOnMainResume(
    returningFromInternalExternalIntent: Boolean,
    secondaryExternalActivityOpen: Boolean,
    secondaryActivityAlive: Boolean,
    isScreenSwapped: Boolean,
    suppressRestore: Boolean
): Boolean {
    if (suppressRestore) return true
    if (!secondaryActivityAlive) return false
    return returningFromInternalExternalIntent || (!isScreenSwapped && secondaryExternalActivityOpen)
}

enum class SuspendedLaunchDecision {
    COLD_LAUNCH,
    RESUME_SAME_GAME,
    PROMPT_BEFORE_SWITCH,
    IMMEDIATE_SWITCH
}

fun resolveSuspendedLaunchDecision(
    suspended: SuspendedEmulatorSession?,
    hasSuspendedPackageExited: Boolean,
    targetGameId: Long,
    targetProfileId: String,
    confirmGameSwitchEnabled: Boolean
): SuspendedLaunchDecision {
    if (suspended == null || hasSuspendedPackageExited) {
        return SuspendedLaunchDecision.COLD_LAUNCH
    }
    if (suspended.gameId == targetGameId && suspended.profileId == targetProfileId) {
        return SuspendedLaunchDecision.RESUME_SAME_GAME
    }
    return if (confirmGameSwitchEnabled) {
        SuspendedLaunchDecision.PROMPT_BEFORE_SWITCH
    } else {
        SuspendedLaunchDecision.IMMEDIATE_SWITCH
    }
}
