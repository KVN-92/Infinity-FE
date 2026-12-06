package com.infinityfe.app.ui.input

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import com.infinityfe.app.data.prefs.ButtonGlyphStyle

enum class GamepadAction {
    UP,
    DOWN,
    LEFT,
    RIGHT,
    CONFIRM,
    BACK,
    FAVORITE,
    DETAILS,
    PREV_PLATFORM,
    NEXT_PLATFORM,
    PREV_SECTION,
    NEXT_SECTION,
    SETTINGS,
    SWAP_OR_PRESET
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

object GamepadKeyMapper {
    fun mapKeyEvent(event: KeyEvent): GamepadAction? {
        if (event.action != KeyEvent.ACTION_DOWN) return null
        return when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> GamepadAction.UP
            KeyEvent.KEYCODE_DPAD_DOWN -> GamepadAction.DOWN
            KeyEvent.KEYCODE_DPAD_LEFT -> GamepadAction.LEFT
            KeyEvent.KEYCODE_DPAD_RIGHT -> GamepadAction.RIGHT
            KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER -> GamepadAction.CONFIRM
            KeyEvent.KEYCODE_BUTTON_B,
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
            KeyEvent.KEYCODE_BUTTON_SELECT -> GamepadAction.SWAP_OR_PRESET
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
    private val threshold: Float = 0.55f,
    private val repeatIntervalMs: Long = 180L
) {
    private var lastAction: GamepadAction? = null
    private var lastTriggerMs: Long = 0L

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
}
