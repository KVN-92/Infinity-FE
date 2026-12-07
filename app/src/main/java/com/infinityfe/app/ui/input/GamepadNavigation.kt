package com.infinityfe.app.ui.input

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.DualScreenCoordinator
import com.infinityfe.app.display.SettingsControlKind

enum class GamepadAction(val allowsKeyRepeat: Boolean = false) {
    UP(allowsKeyRepeat = true),
    DOWN(allowsKeyRepeat = true),
    LEFT(allowsKeyRepeat = true),
    RIGHT(allowsKeyRepeat = true),
    CONFIRM,
    BACK,
    FAVORITE,
    DETAILS,
    PREV_PLATFORM(allowsKeyRepeat = true),
    NEXT_PLATFORM(allowsKeyRepeat = true),
    PREV_SECTION,
    NEXT_SECTION,
    SETTINGS,
    TOGGLE_APP_DRAWER
}

data class ButtonGlyphLabels(
    val confirm: String,
    val back: String,
    val favorite: String,
    val details: String
)

fun buttonGlyphsFor(style: ButtonGlyphStyle): ButtonGlyphLabels {
    return when (style) {
        ButtonGlyphStyle.XBOX -> ButtonGlyphLabels(
            confirm = "A",
            back = "B",
            favorite = "X",
            details = "Y"
        )
        ButtonGlyphStyle.NINTENDO -> ButtonGlyphLabels(
            confirm = "B",
            back = "A",
            favorite = "Y",
            details = "X"
        )
    }
}

fun handleSettingsGamepadAction(
    coordinator: DualScreenCoordinator,
    action: GamepadAction
): Boolean {
    val coord = coordinator.state.value
    if (coord.activeTextEditId != null) {
        return if (action == GamepadAction.BACK) {
            coordinator.endTextEdit()
            true
        } else {
            true
        }
    }
    return when {
        !coord.settingsDetailFocused && coord.selectedSettingsSubcategory == null -> when (action) {
            GamepadAction.UP, GamepadAction.PREV_PLATFORM -> {
                coordinator.moveFocusedSettingsCategory(-1)
                true
            }
            GamepadAction.DOWN, GamepadAction.NEXT_PLATFORM -> {
                coordinator.moveFocusedSettingsCategory(1)
                true
            }
            GamepadAction.CONFIRM, GamepadAction.RIGHT -> {
                coordinator.enterSettingsDetailFocus()
                true
            }
            GamepadAction.LEFT, GamepadAction.BACK -> true
            else -> false
        }

        coord.selectedSettingsSubcategory != null -> when (action) {
            GamepadAction.UP -> {
                coordinator.moveSettingsDetailFocus(-1)
                true
            }
            GamepadAction.DOWN -> {
                coordinator.moveSettingsDetailFocus(1)
                true
            }
            GamepadAction.LEFT -> {
                coordinator.stepFocusedSettingsItem(-1)
                true
            }
            GamepadAction.RIGHT -> {
                coordinator.stepFocusedSettingsItem(1)
                true
            }
            GamepadAction.CONFIRM -> {
                coordinator.activateFocusedSettingsItem()
                true
            }
            GamepadAction.FAVORITE -> {
                coordinator.secondaryFocusedSettingsItem()
                true
            }
            GamepadAction.DETAILS -> {
                coordinator.optionsFocusedSettingsItem()
                true
            }
            GamepadAction.PREV_PLATFORM -> {
                coordinator.jumpSettingsDetail(-1)
                true
            }
            GamepadAction.NEXT_PLATFORM -> {
                coordinator.jumpSettingsDetail(1)
                true
            }
            GamepadAction.BACK -> {
                coordinator.navigateSettingsBack()
                true
            }
            else -> false
        }

        else -> when (action) {
            GamepadAction.UP -> {
                coordinator.moveSettingsDetailFocus(-1)
                true
            }
            GamepadAction.DOWN -> {
                coordinator.moveSettingsDetailFocus(1)
                true
            }
            GamepadAction.LEFT -> {
                if (coord.focusedSettingsItemMeta?.kind == SettingsControlKind.STEPPER) {
                    coordinator.stepFocusedSettingsItem(-1)
                } else {
                    coordinator.exitSettingsDetailFocus()
                }
                true
            }
            GamepadAction.RIGHT -> {
                val meta = coord.focusedSettingsItemMeta
                if (meta?.kind == SettingsControlKind.STEPPER) {
                    coordinator.stepFocusedSettingsItem(1)
                } else if (meta?.opensSubpage == true) {
                    coordinator.activateFocusedSettingsItem()
                }
                true
            }
            GamepadAction.CONFIRM -> {
                coordinator.activateFocusedSettingsItem()
                true
            }
            GamepadAction.FAVORITE -> {
                coordinator.secondaryFocusedSettingsItem()
                true
            }
            GamepadAction.DETAILS -> {
                coordinator.optionsFocusedSettingsItem()
                true
            }
            GamepadAction.PREV_PLATFORM -> {
                coordinator.cycleSettingsCategoryWhileInDetail(-1)
                true
            }
            GamepadAction.NEXT_PLATFORM -> {
                coordinator.cycleSettingsCategoryWhileInDetail(1)
                true
            }
            GamepadAction.BACK -> {
                coordinator.navigateSettingsBack()
                true
            }
            else -> false
        }
    }
}

object GamepadKeyMapper {
    fun mapKeyEvent(
        event: KeyEvent,
        swapConfirmBack: Boolean = false
    ): GamepadAction? {
        if (event.action != KeyEvent.ACTION_DOWN) return null
        return mapKeyCode(event.keyCode, swapConfirmBack)
    }

    fun mapKeyCode(
        keyCode: Int,
        swapConfirmBack: Boolean = false
    ): GamepadAction? {
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> GamepadAction.UP
            KeyEvent.KEYCODE_DPAD_DOWN -> GamepadAction.DOWN
            KeyEvent.KEYCODE_DPAD_LEFT -> GamepadAction.LEFT
            KeyEvent.KEYCODE_DPAD_RIGHT -> GamepadAction.RIGHT
            KeyEvent.KEYCODE_BUTTON_A -> if (swapConfirmBack) GamepadAction.BACK else GamepadAction.CONFIRM
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER -> GamepadAction.CONFIRM
            KeyEvent.KEYCODE_BUTTON_B -> if (swapConfirmBack) GamepadAction.CONFIRM else GamepadAction.BACK
            KeyEvent.KEYCODE_BACK,
            KeyEvent.KEYCODE_ESCAPE -> GamepadAction.BACK
            KeyEvent.KEYCODE_BUTTON_X -> GamepadAction.FAVORITE
            KeyEvent.KEYCODE_BUTTON_Y -> GamepadAction.DETAILS
            KeyEvent.KEYCODE_BUTTON_L1 -> GamepadAction.PREV_PLATFORM
            KeyEvent.KEYCODE_BUTTON_R1 -> GamepadAction.NEXT_PLATFORM
            KeyEvent.KEYCODE_BUTTON_L2 -> GamepadAction.PREV_SECTION
            KeyEvent.KEYCODE_BUTTON_R2 -> GamepadAction.NEXT_SECTION
            KeyEvent.KEYCODE_BUTTON_START,
            KeyEvent.KEYCODE_MENU -> GamepadAction.SETTINGS
            KeyEvent.KEYCODE_BUTTON_SELECT -> GamepadAction.TOGGLE_APP_DRAWER
            else -> null
        }
    }

    fun isControllerSwitchKey(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN) return false
        if (KeyEvent.isGamepadButton(event.keyCode)) return true
        val fromGamepadOrDpad = (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
            (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
            (event.source and InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD
        return when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_CENTER -> true
            KeyEvent.KEYCODE_BACK -> fromGamepadOrDpad
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER -> fromGamepadOrDpad
            else -> false
        }
    }
}

class AnalogStickRepeater(
    private var threshold: Float = 0.55f,
    private val repeatIntervalMs: Long = 180L,
    private val triggerReleaseThreshold: Float = 0.25f,
    private val triggerDedupWindowMs: Long = 250L
) {
    init {
        threshold = threshold.coerceIn(MIN_DEADZONE, MAX_DEADZONE)
    }

    fun setDeadzone(deadzone: Float) {
        threshold = deadzone.coerceIn(MIN_DEADZONE, MAX_DEADZONE)
    }

    fun currentDeadzone(): Float = threshold

    companion object {
        const val MIN_DEADZONE = 0.20f
        const val MAX_DEADZONE = 0.85f
    }
    private var lastAction: GamepadAction? = null
    private var lastTriggerMs: Long = 0L
    private var leftTriggerPressed: Boolean = false
    private var rightTriggerPressed: Boolean = false
    private var lastAnalogPrevSectionMs: Long? = null
    private var lastAnalogNextSectionMs: Long? = null
    private var lastDigitalPrevSectionMs: Long? = null
    private var lastDigitalNextSectionMs: Long? = null

    fun onMotionEvent(event: MotionEvent, nowMs: Long = System.currentTimeMillis()): GamepadAction? {
        if ((event.source and InputDevice.SOURCE_JOYSTICK) != InputDevice.SOURCE_JOYSTICK &&
            (event.source and InputDevice.SOURCE_GAMEPAD) != InputDevice.SOURCE_GAMEPAD
        ) {
            return null
        }
        if (event.action != MotionEvent.ACTION_MOVE) return null

        val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
        val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
        val stickX = event.getAxisValue(MotionEvent.AXIS_X)
        val stickY = event.getAxisValue(MotionEvent.AXIS_Y)
        val leftTrigger = maxOf(
            event.getAxisValue(MotionEvent.AXIS_LTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_BRAKE)
        )
        val rightTrigger = maxOf(
            event.getAxisValue(MotionEvent.AXIS_RTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_GAS)
        )

        return evaluateAxes(
            hatX = hatX,
            hatY = hatY,
            stickX = stickX,
            stickY = stickY,
            leftTrigger = leftTrigger,
            rightTrigger = rightTrigger,
            nowMs = nowMs
        )
    }

    fun evaluateAxes(
        hatX: Float,
        hatY: Float,
        stickX: Float,
        stickY: Float,
        leftTrigger: Float = 0f,
        rightTrigger: Float = 0f,
        nowMs: Long = System.currentTimeMillis()
    ): GamepadAction? {
        if (leftTrigger <= triggerReleaseThreshold) {
            leftTriggerPressed = false
        }
        if (rightTrigger <= triggerReleaseThreshold) {
            rightTriggerPressed = false
        }

        if (!leftTriggerPressed && leftTrigger >= threshold) {
            leftTriggerPressed = true
            val recentDigital = lastDigitalPrevSectionMs?.let {
                (nowMs - it) in 0L until triggerDedupWindowMs
            } == true
            if (!recentDigital) {
                lastAnalogPrevSectionMs = nowMs
                return GamepadAction.PREV_SECTION
            }
        }

        if (!rightTriggerPressed && rightTrigger >= threshold) {
            rightTriggerPressed = true
            val recentDigital = lastDigitalNextSectionMs?.let {
                (nowMs - it) in 0L until triggerDedupWindowMs
            } == true
            if (!recentDigital) {
                lastAnalogNextSectionMs = nowMs
                return GamepadAction.NEXT_SECTION
            }
        }

        val x = if (kotlin.math.abs(hatX) > kotlin.math.abs(stickX)) hatX else stickX
        val y = if (kotlin.math.abs(hatY) > kotlin.math.abs(stickY)) hatY else stickY

        val currentAction = when {
            x <= -threshold && kotlin.math.abs(x) >= kotlin.math.abs(y) -> GamepadAction.LEFT
            x >= threshold && kotlin.math.abs(x) >= kotlin.math.abs(y) -> GamepadAction.RIGHT
            y <= -threshold && kotlin.math.abs(y) > kotlin.math.abs(x) -> GamepadAction.UP
            y >= threshold && kotlin.math.abs(y) > kotlin.math.abs(x) -> GamepadAction.DOWN
            else -> null
        }

        if (currentAction == null) {
            lastAction = null
            return null
        }

        if (currentAction != lastAction || (nowMs - lastTriggerMs) >= repeatIntervalMs) {
            lastAction = currentAction
            lastTriggerMs = nowMs
            return currentAction
        }
        return null
    }

    fun shouldAcceptDigitalTrigger(
        action: GamepadAction,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        return when (action) {
            GamepadAction.PREV_SECTION -> {
                val recentAnalog = lastAnalogPrevSectionMs?.let {
                    (nowMs - it) in 0L until triggerDedupWindowMs
                } == true
                if (recentAnalog) {
                    false
                } else {
                    lastDigitalPrevSectionMs = nowMs
                    true
                }
            }
            GamepadAction.NEXT_SECTION -> {
                val recentAnalog = lastAnalogNextSectionMs?.let {
                    (nowMs - it) in 0L until triggerDedupWindowMs
                } == true
                if (recentAnalog) {
                    false
                } else {
                    lastDigitalNextSectionMs = nowMs
                    true
                }
            }
            else -> true
        }
    }
}
