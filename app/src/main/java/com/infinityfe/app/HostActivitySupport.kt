package com.infinityfe.app

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.view.KeyEvent
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.ui.input.GamepadAction
import com.infinityfe.app.ui.input.GamepadKeyMapper
import com.infinityfe.app.ui.viewmodel.InfinityUiState

internal const val CONFIRM_HOLD_EMULATOR_PICKER_MS = 420L

internal fun persistSafUriPermission(contentResolver: ContentResolver, uri: Uri) {
    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    runCatching {
        contentResolver.takePersistableUriPermission(uri, flags)
    }.onFailure {
        runCatching {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}

internal fun isAlwaysConsumedHostControllerKey(event: KeyEvent): Boolean {
    if (KeyEvent.isGamepadButton(event.keyCode)) return true
    return when (event.keyCode) {
        KeyEvent.KEYCODE_DPAD_UP,
        KeyEvent.KEYCODE_DPAD_DOWN,
        KeyEvent.KEYCODE_DPAD_LEFT,
        KeyEvent.KEYCODE_DPAD_RIGHT,
        KeyEvent.KEYCODE_DPAD_CENTER -> true
        else -> false
    }
}

internal fun shouldHostConsumeGamepadAction(
    event: KeyEvent,
    action: GamepadAction,
    state: InfinityUiState
): Boolean {
    if (KeyEvent.isGamepadButton(event.keyCode)) return true
    if (GamepadKeyMapper.isControllerSwitchKey(event)) return true
    val inFocusModal = state.detailGame != null ||
        state.coordinator.gameSwitchPrompt != null ||
        state.coordinator.launchFallback != null ||
        state.coordinator.preLaunchPrompt != null ||
        state.coordinator.pinModalRequest != null ||
        state.coordinator.isAmoledBlackoutActive ||
        state.childPlaytimeStatus?.isLockedOut == true ||
        state.coordinator.activeOverlayModalKey != null ||
        state.coordinator.activePageOptionsMenu != null ||
        state.coordinator.isPageDrawerOpen ||
        state.coordinator.isQuickControlsOpen ||
        (state.coordinator.isAppDrawerOpen && state.coordinator.appDrawerControllerFocused)
    if (event.keyCode == KeyEvent.KEYCODE_DPAD_CENTER && action == GamepadAction.CONFIRM) {
        return true
    }
    if (event.keyCode == KeyEvent.KEYCODE_ENTER &&
        action == GamepadAction.CONFIRM &&
        (inFocusModal || state.coordinator.inputMode == InputMode.CONTROLLER)
    ) {
        return true
    }
    return inFocusModal && action == GamepadAction.CONFIRM
}

internal fun canHoldConfirmToPickEmulator(state: InfinityUiState): GameEntity? {
    val openedId = state.coordinator.openedConsoleId ?: return null
    if (!state.isHydrated ||
        !state.settings.onboardingComplete ||
        state.settings.isChildModeActive ||
        state.coordinator.activeSection != FrontendSection.LOCAL_LIBRARY ||
        openedId == ANDROID_APPS_PLATFORM_ID ||
        parseCustomFolderId(openedId) != null ||
        state.detailGame != null ||
        state.coordinator.emulatorPickerTarget != null ||
        state.coordinator.gameSwitchPrompt != null ||
        state.coordinator.launchFallback != null ||
        state.coordinator.preLaunchPrompt != null ||
        state.coordinator.pinModalRequest != null ||
        state.coordinator.isAmoledBlackoutActive ||
        state.childPlaytimeStatus?.isLockedOut == true ||
        state.coordinator.activeOverlayModalKey != null ||
        state.coordinator.activePageOptionsMenu != null ||
        state.coordinator.isPageDrawerOpen ||
        state.coordinator.isQuickControlsOpen ||
        state.coordinator.isAppDrawerOpen ||
        state.coordinator.pageSearchBarFocused ||
        state.coordinator.activeTextEditId != null
    ) {
        return null
    }
    return state.selectedGame
}

internal fun isWelcomeWizardDevSkipChord(
    state: InfinityUiState,
    event: KeyEvent,
    heldKeyCodes: Set<Int>
): Boolean {
    val isOnWelcomeWizard = state.isHydrated &&
        !state.settings.onboardingComplete &&
        state.coordinator.emulatorPickerTarget == null &&
        state.coordinator.setupWizard.currentStep == 1
    return isOnWelcomeWizard &&
        event.repeatCount == 0 &&
        (event.keyCode == KeyEvent.KEYCODE_BUTTON_L1 ||
            event.keyCode == KeyEvent.KEYCODE_BUTTON_R1 ||
            event.keyCode == KeyEvent.KEYCODE_BUTTON_SELECT) &&
        heldKeyCodes.contains(KeyEvent.KEYCODE_BUTTON_L1) &&
        heldKeyCodes.contains(KeyEvent.KEYCODE_BUTTON_R1) &&
        heldKeyCodes.contains(KeyEvent.KEYCODE_BUTTON_SELECT)
}
