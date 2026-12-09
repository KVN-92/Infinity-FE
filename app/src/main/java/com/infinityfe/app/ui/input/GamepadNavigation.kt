package com.infinityfe.app.ui.input

import android.view.HapticFeedbackConstants
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.SoundEffectConstants
import android.view.View
import androidx.compose.ui.graphics.Color
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.DualScreenCoordinator
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory

enum class GamepadAction(val allowsKeyRepeat: Boolean = false) {
    UP(allowsKeyRepeat = true),
    DOWN(allowsKeyRepeat = true),
    LEFT(allowsKeyRepeat = true),
    RIGHT(allowsKeyRepeat = true),
    CONFIRM,
    BACK,
    FAVORITE,
    SEARCH,
    SWAP_SCREENS,
    PREV_PLATFORM(allowsKeyRepeat = true),
    NEXT_PLATFORM(allowsKeyRepeat = true),
    PREV_SECTION,
    NEXT_SECTION,
    SETTINGS,
    TOGGLE_APP_DRAWER
}

enum class PlayStationSymbol {
    CROSS,
    CIRCLE,
    SQUARE,
    TRIANGLE
}

enum class ButtonGlyphRole {
    CONFIRM,
    BACK,
    FAVORITE,
    SEARCH,
    BUMPER,
    TRIGGER,
    SELECT,
    START,
    OTHER
}

data class ButtonGlyphVisualSpec(
    val role: ButtonGlyphRole,
    val accentColor: Color,
    val capContainerColor: Color,
    val capBorderColor: Color,
    val contentColor: Color,
    val isCircularCap: Boolean,
    val psSymbol: PlayStationSymbol? = null
)

data class ButtonGlyphLabels(
    val confirm: String,
    val back: String,
    val favorite: String,
    val search: String,
    val details: String = search,
    val leftBumper: String,
    val rightBumper: String,
    val bumpers: String,
    val leftTrigger: String,
    val rightTrigger: String,
    val triggers: String,
    val select: String,
    val start: String,
    val selectShort: String = select,
    val startShort: String = start
)

fun buttonGlyphDisplayName(style: ButtonGlyphStyle): String = when (style) {
    ButtonGlyphStyle.XBOX -> "Xbox"
    ButtonGlyphStyle.PLAYSTATION -> "PlayStation"
    ButtonGlyphStyle.NINTENDO -> "Nintendo"
    ButtonGlyphStyle.GENERIC -> "Generic"
}

fun buttonGlyphMenuLabel(style: ButtonGlyphStyle): String = when (style) {
    ButtonGlyphStyle.XBOX -> "Xbox (A / B)"
    ButtonGlyphStyle.PLAYSTATION -> "PlayStation (✕ / ○)"
    ButtonGlyphStyle.NINTENDO -> "Nintendo (B / A)"
    ButtonGlyphStyle.GENERIC -> "Generic (Neutral)"
}

fun buttonGlyphsFor(style: ButtonGlyphStyle): ButtonGlyphLabels {
    return when (style) {
        ButtonGlyphStyle.XBOX -> ButtonGlyphLabels(
            confirm = "A",
            back = "B",
            favorite = "X",
            search = "Y",
            details = "Y",
            leftBumper = "LB",
            rightBumper = "RB",
            bumpers = "LB/RB",
            leftTrigger = "LT",
            rightTrigger = "RT",
            triggers = "LT/RT",
            select = "View",
            start = "Menu",
            selectShort = "VIEW",
            startShort = "MENU"
        )
        ButtonGlyphStyle.PLAYSTATION -> ButtonGlyphLabels(
            confirm = "✕",
            back = "○",
            favorite = "□",
            search = "△",
            details = "△",
            leftBumper = "L1",
            rightBumper = "R1",
            bumpers = "L1/R1",
            leftTrigger = "L2",
            rightTrigger = "R2",
            triggers = "L2/R2",
            select = "Share",
            start = "Opt",
            selectShort = "SHR",
            startShort = "OPT"
        )
        ButtonGlyphStyle.NINTENDO -> ButtonGlyphLabels(
            confirm = "B",
            back = "A",
            favorite = "Y",
            search = "X",
            details = "X",
            leftBumper = "L",
            rightBumper = "R",
            bumpers = "L/R",
            leftTrigger = "ZL",
            rightTrigger = "ZR",
            triggers = "ZL/ZR",
            select = "-",
            start = "+",
            selectShort = "-",
            startShort = "+"
        )
        ButtonGlyphStyle.GENERIC -> ButtonGlyphLabels(
            confirm = "A",
            back = "B",
            favorite = "X",
            search = "Y",
            details = "Y",
            leftBumper = "L1",
            rightBumper = "R1",
            bumpers = "L1/R1",
            leftTrigger = "L2",
            rightTrigger = "R2",
            triggers = "L2/R2",
            select = "Select",
            start = "Start",
            selectShort = "SEL",
            startShort = "STR"
        )
    }
}

fun resolveButtonGlyphRole(key: String, style: ButtonGlyphStyle): ButtonGlyphRole {
    val normalized = key.trim()
    val glyphs = buttonGlyphsFor(style)
    return when {
        normalized == glyphs.confirm -> ButtonGlyphRole.CONFIRM
        normalized == glyphs.back -> ButtonGlyphRole.BACK
        normalized == glyphs.favorite -> ButtonGlyphRole.FAVORITE
        normalized == glyphs.search || normalized == glyphs.details -> ButtonGlyphRole.SEARCH
        normalized.equals(glyphs.bumpers, ignoreCase = true) ||
            normalized.equals(glyphs.leftBumper, ignoreCase = true) ||
            normalized.equals(glyphs.rightBumper, ignoreCase = true) ||
            normalized.equals("L1/R1", ignoreCase = true) ||
            normalized.equals("LB/RB", ignoreCase = true) ||
            normalized.equals("L/R", ignoreCase = true) ||
            normalized.equals("L1", ignoreCase = true) ||
            normalized.equals("R1", ignoreCase = true) ||
            normalized.equals("LB", ignoreCase = true) ||
            normalized.equals("RB", ignoreCase = true) -> ButtonGlyphRole.BUMPER
        normalized.equals(glyphs.triggers, ignoreCase = true) ||
            normalized.equals(glyphs.leftTrigger, ignoreCase = true) ||
            normalized.equals(glyphs.rightTrigger, ignoreCase = true) ||
            normalized.equals("L2/R2", ignoreCase = true) ||
            normalized.equals("LT/RT", ignoreCase = true) ||
            normalized.equals("ZL/ZR", ignoreCase = true) ||
            normalized.equals("L2", ignoreCase = true) ||
            normalized.equals("R2", ignoreCase = true) ||
            normalized.equals("LT", ignoreCase = true) ||
            normalized.equals("RT", ignoreCase = true) ||
            normalized.equals("ZL", ignoreCase = true) ||
            normalized.equals("ZR", ignoreCase = true) -> ButtonGlyphRole.TRIGGER
        normalized.equals(glyphs.select, ignoreCase = true) ||
            normalized.equals(glyphs.selectShort, ignoreCase = true) ||
            normalized.equals("Select", ignoreCase = true) ||
            normalized.equals("SEL", ignoreCase = true) ||
            normalized.equals("View", ignoreCase = true) ||
            normalized.equals("Share", ignoreCase = true) -> ButtonGlyphRole.SELECT
        normalized.equals(glyphs.start, ignoreCase = true) ||
            normalized.equals(glyphs.startShort, ignoreCase = true) ||
            normalized.equals("Start", ignoreCase = true) ||
            normalized.equals("STR", ignoreCase = true) ||
            normalized.equals("Menu", ignoreCase = true) ||
            normalized.equals("Opt", ignoreCase = true) -> ButtonGlyphRole.START
        else -> ButtonGlyphRole.OTHER
    }
}

private val XboxGreen = Color(0xFF22C55E)
private val XboxRed = Color(0xFFEF4444)
private val XboxBlue = Color(0xFF3B82F6)
private val XboxYellow = Color(0xFFFACC15)
private val XboxSlate = Color(0xFFCBD5E1)
private val XboxDarkCap = Color(0xFF11151F)

private val PsBlue = Color(0xFF60A5FA)
private val PsRed = Color(0xFFF87171)
private val PsPink = Color(0xFFF472B6)
private val PsGreen = Color(0xFF34D399)
private val PsSilver = Color(0xFFD1D5DB)
private val PsDarkCap = Color(0xFF141824)

private val SwitchWhite = Color(0xFFF8FAFC)
private val SwitchSlateRim = Color(0xFF7B87A0)
private val SwitchSlateCap = Color(0xFF232A38)
private val SwitchShoulderText = Color(0xFFE2E8F0)
private val SwitchShoulderCap = Color(0xFF1B212E)

private val GenericText = Color(0xFFE2E8F0)
private val GenericMuted = Color(0xFFB4BED4)
private val GenericCap = Color(0xFF141824)
private val GenericBorder = Color(0xFF3A445C)

fun buttonGlyphVisualSpec(
    key: String,
    style: ButtonGlyphStyle,
    fallbackAccent: Color = Color(0xFF38BDF8),
    highlighted: Boolean = false
): ButtonGlyphVisualSpec {
    val role = resolveButtonGlyphRole(key, style)
    val isFaceButton = role == ButtonGlyphRole.CONFIRM ||
        role == ButtonGlyphRole.BACK ||
        role == ButtonGlyphRole.FAVORITE ||
        role == ButtonGlyphRole.SEARCH

    return when (style) {
        ButtonGlyphStyle.XBOX -> {
            val brandColor = when (role) {
                ButtonGlyphRole.CONFIRM -> XboxGreen
                ButtonGlyphRole.BACK -> XboxRed
                ButtonGlyphRole.FAVORITE -> XboxBlue
                ButtonGlyphRole.SEARCH -> XboxYellow
                ButtonGlyphRole.BUMPER,
                ButtonGlyphRole.TRIGGER,
                ButtonGlyphRole.SELECT,
                ButtonGlyphRole.START -> if (highlighted) fallbackAccent else XboxSlate
                ButtonGlyphRole.OTHER -> if (highlighted) fallbackAccent else GenericMuted
            }
            ButtonGlyphVisualSpec(
                role = role,
                accentColor = brandColor,
                capContainerColor = if (isFaceButton) XboxDarkCap else Color(0xFF161B26),
                capBorderColor = if (isFaceButton) brandColor.copy(alpha = 0.88f) else brandColor.copy(alpha = 0.48f),
                contentColor = brandColor,
                isCircularCap = isFaceButton
            )
        }
        ButtonGlyphStyle.PLAYSTATION -> {
            val brandColor = when (role) {
                ButtonGlyphRole.CONFIRM -> PsBlue
                ButtonGlyphRole.BACK -> PsRed
                ButtonGlyphRole.FAVORITE -> PsPink
                ButtonGlyphRole.SEARCH -> PsGreen
                ButtonGlyphRole.BUMPER,
                ButtonGlyphRole.TRIGGER,
                ButtonGlyphRole.SELECT,
                ButtonGlyphRole.START -> if (highlighted) fallbackAccent else PsSilver
                ButtonGlyphRole.OTHER -> if (highlighted) fallbackAccent else GenericMuted
            }
            val psSymbol = when (role) {
                ButtonGlyphRole.CONFIRM -> PlayStationSymbol.CROSS
                ButtonGlyphRole.BACK -> PlayStationSymbol.CIRCLE
                ButtonGlyphRole.FAVORITE -> PlayStationSymbol.SQUARE
                ButtonGlyphRole.SEARCH -> PlayStationSymbol.TRIANGLE
                else -> null
            }
            ButtonGlyphVisualSpec(
                role = role,
                accentColor = brandColor,
                capContainerColor = if (isFaceButton) PsDarkCap else Color(0xFF171C28),
                capBorderColor = if (isFaceButton) brandColor.copy(alpha = 0.85f) else brandColor.copy(alpha = 0.45f),
                contentColor = brandColor,
                isCircularCap = isFaceButton,
                psSymbol = psSymbol
            )
        }
        ButtonGlyphStyle.NINTENDO -> {
            val isCircular = isFaceButton || role == ButtonGlyphRole.SELECT || role == ButtonGlyphRole.START
            val labelTint = if (isFaceButton) SwitchWhite else if (highlighted) fallbackAccent else SwitchShoulderText
            ButtonGlyphVisualSpec(
                role = role,
                accentColor = labelTint,
                capContainerColor = if (isCircular) SwitchSlateCap else SwitchShoulderCap,
                capBorderColor = if (highlighted && !isFaceButton) fallbackAccent else SwitchSlateRim,
                contentColor = labelTint,
                isCircularCap = isCircular
            )
        }
        ButtonGlyphStyle.GENERIC -> {
            val tint = if (highlighted) fallbackAccent else if (isFaceButton) GenericText else GenericMuted
            ButtonGlyphVisualSpec(
                role = role,
                accentColor = tint,
                capContainerColor = GenericCap,
                capBorderColor = if (highlighted) fallbackAccent.copy(alpha = 0.80f) else GenericBorder,
                contentColor = tint,
                isCircularCap = false
            )
        }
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

        coord.selectedSettingsSubcategory != null -> {
            val isGrid = coord.selectedSettingsSubcategory == SettingsSubcategory.MANAGE_ALL_EMULATORS ||
                coord.settingsGridPositions != null
            val gridColumns = if (coord.selectedSettingsSubcategory == SettingsSubcategory.MANAGE_ALL_EMULATORS) 2 else 3
            if (isGrid) {
                when (action) {
                    GamepadAction.UP -> {
                        coordinator.moveSettingsGridFocus(-1, 0, columns = gridColumns)
                        true
                    }
                    GamepadAction.DOWN -> {
                        coordinator.moveSettingsGridFocus(1, 0, columns = gridColumns)
                        true
                    }
                    GamepadAction.LEFT -> {
                        coordinator.moveSettingsGridFocus(0, -1, columns = gridColumns)
                        true
                    }
                    GamepadAction.RIGHT -> {
                        coordinator.moveSettingsGridFocus(0, 1, columns = gridColumns)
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
            } else {
                when (action) {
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
            }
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
            KeyEvent.KEYCODE_BUTTON_Y -> GamepadAction.SEARCH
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

object ProgressiveRepeatCurve {
    const val INITIAL_HOLD_DELAY_MS = 210L
    const val FAST_STAGE_DELAY_MS = 110L
    const val ACCEL_STAGE_DELAY_MS = 68L
    const val TURBO_STAGE_DELAY_MS = 42L

    /**
     * Delay in milliseconds before dispatching the next repeat after [completedSteps] repeats
     * have already been dispatched in the current hold direction (0 = initial tap).
     */
    fun delayAfterStep(completedSteps: Int): Long {
        return when {
            completedSteps <= 0 -> INITIAL_HOLD_DELAY_MS
            completedSteps <= 4 -> FAST_STAGE_DELAY_MS
            completedSteps <= 10 -> ACCEL_STAGE_DELAY_MS
            else -> TURBO_STAGE_DELAY_MS
        }
    }
}

class KeyHoldRepeatTracker {
    private var activeKeyCode: Int? = null
    private var activeAction: GamepadAction? = null
    private var completedSteps: Int = 0

    fun currentKeyCode(): Int? = activeKeyCode
    fun currentAction(): GamepadAction? = activeAction
    fun currentStepCount(): Int = completedSteps

    fun startHold(keyCode: Int, action: GamepadAction): Boolean {
        if (!action.allowsKeyRepeat) return false
        if (activeKeyCode == keyCode && activeAction == action) {
            return false
        }
        activeKeyCode = keyCode
        activeAction = action
        completedSteps = 0
        return true
    }

    fun nextRepeatDelayMs(keyCode: Int): Long? {
        val action = activeAction ?: return null
        if (activeKeyCode != keyCode || !action.allowsKeyRepeat) return null
        return ProgressiveRepeatCurve.delayAfterStep(completedSteps)
    }

    fun advanceRepeat(keyCode: Int): GamepadAction? {
        val action = activeAction ?: return null
        if (activeKeyCode != keyCode || !action.allowsKeyRepeat) return null
        completedSteps++
        return action
    }

    fun release(keyCode: Int): Boolean {
        if (activeKeyCode != keyCode) return false
        cancel()
        return true
    }

    fun cancel() {
        activeKeyCode = null
        activeAction = null
        completedSteps = 0
    }
}

class AnalogStickRepeater(
    private var threshold: Float = 0.55f,
    private val repeatIntervalMs: Long = 180L,
    private val triggerPressThreshold: Float = 0.50f,
    private val triggerReleaseThreshold: Float = 0.20f,
    private val triggerDedupWindowMs: Long = 250L,
    private val useProgressiveAcceleration: Boolean = true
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
        private const val NEVER_FIRED = -100_000L
    }

    private var lastAction: GamepadAction? = null
    private var lastTriggerMs: Long = 0L
    private var repeatStep: Int = 0

    // Single-pull trigger state tracking with axis hysteresis & digital key synchronization
    private var leftTriggerEngaged: Boolean = false
    private var rightTriggerEngaged: Boolean = false
    private var leftAxisEngaged: Boolean = false
    private var rightAxisEngaged: Boolean = false
    private var leftDigitalEngaged: Boolean = false
    private var rightDigitalEngaged: Boolean = false
    private var lastLeftTriggerFiredMs: Long = NEVER_FIRED
    private var lastRightTriggerFiredMs: Long = NEVER_FIRED

    fun activeDirectionAction(): GamepadAction? = lastAction

    fun resetDirectionHold() {
        lastAction = null
        repeatStep = 0
    }

    fun resetTriggers() {
        leftTriggerEngaged = false
        rightTriggerEngaged = false
        leftAxisEngaged = false
        rightAxisEngaged = false
        leftDigitalEngaged = false
        rightDigitalEngaged = false
        lastLeftTriggerFiredMs = NEVER_FIRED
        lastRightTriggerFiredMs = NEVER_FIRED
    }

    fun onMotionEvent(event: MotionEvent, nowMs: Long = android.os.SystemClock.uptimeMillis()): GamepadAction? {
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
        nowMs: Long = android.os.SystemClock.uptimeMillis()
    ): GamepadAction? {
        // 1. Analog axis release hysteresis
        if (leftTrigger <= triggerReleaseThreshold) {
            leftAxisEngaged = false
            leftTriggerEngaged = false
            leftDigitalEngaged = false
        }
        if (rightTrigger <= triggerReleaseThreshold) {
            rightAxisEngaged = false
            rightTriggerEngaged = false
            rightDigitalEngaged = false
        }

        // 2. Analog trigger press with single-pull lock
        if (leftTrigger >= triggerPressThreshold) {
            leftAxisEngaged = true
            if (!leftTriggerEngaged && (nowMs - lastLeftTriggerFiredMs >= triggerDedupWindowMs)) {
                leftTriggerEngaged = true
                lastLeftTriggerFiredMs = nowMs
                return GamepadAction.PREV_SECTION
            }
        }

        if (rightTrigger >= triggerPressThreshold) {
            rightAxisEngaged = true
            if (!rightTriggerEngaged && (nowMs - lastRightTriggerFiredMs >= triggerDedupWindowMs)) {
                rightTriggerEngaged = true
                lastRightTriggerFiredMs = nowMs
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
            repeatStep = 0
            return null
        }

        if (currentAction != lastAction) {
            lastAction = currentAction
            repeatStep = 0
            lastTriggerMs = nowMs
            return currentAction
        }

        val requiredDelay = if (useProgressiveAcceleration) {
            ProgressiveRepeatCurve.delayAfterStep(repeatStep)
        } else {
            repeatIntervalMs
        }
        if ((nowMs - lastTriggerMs) >= requiredDelay) {
            repeatStep++
            lastTriggerMs = nowMs
            return currentAction
        }
        return null
    }

    /**
     * Advances repeat state when a physical stick or hat remains held steady without emitting
     * fresh Android ACTION_MOVE events.
     */
    fun pollHeldAction(nowMs: Long = android.os.SystemClock.uptimeMillis()): GamepadAction? {
        val current = lastAction ?: return null
        val requiredDelay = if (useProgressiveAcceleration) {
            ProgressiveRepeatCurve.delayAfterStep(repeatStep)
        } else {
            repeatIntervalMs
        }
        if ((nowMs - lastTriggerMs) >= requiredDelay) {
            repeatStep++
            lastTriggerMs = nowMs
            return current
        }
        return null
    }

    fun shouldAcceptDigitalTrigger(
        action: GamepadAction,
        keyCode: Int = 0,
        repeatCount: Int = 0,
        nowMs: Long = android.os.SystemClock.uptimeMillis()
    ): Boolean {
        if (repeatCount > 0) return false
        return when (action) {
            GamepadAction.PREV_SECTION -> {
                leftDigitalEngaged = true
                if (leftTriggerEngaged || (nowMs - lastLeftTriggerFiredMs in 0L until triggerDedupWindowMs)) {
                    false
                } else {
                    leftTriggerEngaged = true
                    lastLeftTriggerFiredMs = nowMs
                    true
                }
            }
            GamepadAction.NEXT_SECTION -> {
                rightDigitalEngaged = true
                if (rightTriggerEngaged || (nowMs - lastRightTriggerFiredMs in 0L until triggerDedupWindowMs)) {
                    false
                } else {
                    rightTriggerEngaged = true
                    lastRightTriggerFiredMs = nowMs
                    true
                }
            }
            else -> true
        }
    }

    fun onDigitalTriggerUp(keyCode: Int) {
        when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_L2 -> {
                leftDigitalEngaged = false
                if (!leftAxisEngaged) {
                    leftTriggerEngaged = false
                }
            }
            KeyEvent.KEYCODE_BUTTON_R2 -> {
                rightDigitalEngaged = false
                if (!rightAxisEngaged) {
                    rightTriggerEngaged = false
                }
            }
        }
    }
}

enum class ButtonYReleaseOutcome {
    NONE,
    SHORT_PRESS_SEARCH,
    SWAPPED_ALREADY
}

class ControllerButtonYHoldTracker(
    val holdDurationMs: Long = 2000L
) {
    private var pressedAtMs: Long? = null
    private var swapTriggered: Boolean = false

    fun isHolding(): Boolean = pressedAtMs != null

    fun onDown(nowMs: Long): Boolean {
        if (pressedAtMs != null) return false
        pressedAtMs = nowMs
        swapTriggered = false
        return true
    }

    fun progress(nowMs: Long): Float {
        val start = pressedAtMs ?: return 0f
        if (holdDurationMs <= 0L) return 1f
        return ((nowMs - start).coerceAtLeast(0L).toFloat() / holdDurationMs.toFloat()).coerceIn(0f, 1f)
    }

    fun pollSwapReady(nowMs: Long): Boolean {
        val start = pressedAtMs ?: return false
        if (swapTriggered) return false
        if ((nowMs - start) >= holdDurationMs) {
            swapTriggered = true
            return true
        }
        return false
    }

    fun onUp(): ButtonYReleaseOutcome {
        if (pressedAtMs == null) return ButtonYReleaseOutcome.NONE
        val outcome = if (swapTriggered) {
            ButtonYReleaseOutcome.SWAPPED_ALREADY
        } else {
            ButtonYReleaseOutcome.SHORT_PRESS_SEARCH
        }
        pressedAtMs = null
        swapTriggered = false
        return outcome
    }

    fun cancel() {
        pressedAtMs = null
        swapTriggered = false
    }
}

object ControllerFeedback {
    private const val STEP_FEEDBACK_MIN_INTERVAL_MS = 46L
    private var lastStepFeedbackMs = 0L

    fun dispatch(
        view: View?,
        action: GamepadAction,
        hapticsEnabled: Boolean,
        audioTickEnabled: Boolean = true
    ) {
        if (view == null) return
        val isNavStep = action.allowsKeyRepeat
        if (isNavStep) {
            val nowMs = System.nanoTime() / 1_000_000L
            if ((nowMs - lastStepFeedbackMs) in 0L until STEP_FEEDBACK_MIN_INTERVAL_MS) {
                return
            }
            lastStepFeedbackMs = nowMs
        }
        if (hapticsEnabled) {
            val constant = when (action) {
                GamepadAction.CONFIRM,
                GamepadAction.BACK,
                GamepadAction.FAVORITE,
                GamepadAction.SEARCH,
                GamepadAction.SWAP_SCREENS -> HapticFeedbackConstants.CONTEXT_CLICK
                else -> HapticFeedbackConstants.CLOCK_TICK
            }
            runCatching { view.performHapticFeedback(constant) }
        }
        if (audioTickEnabled) {
            val sound = when (action) {
                GamepadAction.LEFT,
                GamepadAction.PREV_PLATFORM,
                GamepadAction.PREV_SECTION -> SoundEffectConstants.NAVIGATION_LEFT
                GamepadAction.RIGHT,
                GamepadAction.NEXT_PLATFORM,
                GamepadAction.NEXT_SECTION -> SoundEffectConstants.NAVIGATION_RIGHT
                GamepadAction.UP -> SoundEffectConstants.NAVIGATION_UP
                GamepadAction.DOWN -> SoundEffectConstants.NAVIGATION_DOWN
                else -> SoundEffectConstants.CLICK
            }
            runCatching { view.playSoundEffect(sound) }
        }
    }
}
