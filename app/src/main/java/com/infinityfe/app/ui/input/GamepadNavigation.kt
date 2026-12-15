package com.infinityfe.app.ui.input

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.SoundEffectConstants
import android.view.View
import androidx.compose.ui.graphics.Color
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.DEFAULT_HAPTIC_VIBRATION_STRENGTH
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
    PREV_PLATFORM(allowsKeyRepeat = false),
    NEXT_PLATFORM(allowsKeyRepeat = false),
    PREV_SECTION(allowsKeyRepeat = false),
    NEXT_SECTION(allowsKeyRepeat = false),
    SETTINGS,
    TOGGLE_APP_DRAWER,
    CYCLE_SORT,
    QUICK_JUMP_AZ
}

enum class ClampedStepOutcome {
    MOVED,
    AT_BOUNDARY,
    EMPTY
}

data class ClampedStepResult(
    val nextIndex: Int,
    val outcome: ClampedStepOutcome
) {
    val didMove: Boolean get() = outcome == ClampedStepOutcome.MOVED
    val hitBoundary: Boolean get() = outcome == ClampedStepOutcome.AT_BOUNDARY
}

/**
 * Steps [currentIndex] by [delta] across `[0 .. itemCount - 1]` without wrapping around,
 * reporting [ClampedStepOutcome.MOVED] when selection changed and [ClampedStepOutcome.AT_BOUNDARY]
 * when already stopped at the start (`0`) or end (`itemCount - 1`).
 */
fun stepClampedIndex(
    currentIndex: Int,
    itemCount: Int,
    delta: Int
): ClampedStepResult {
    if (itemCount <= 0) return ClampedStepResult(nextIndex = 0, outcome = ClampedStepOutcome.EMPTY)
    val safeCurrent = currentIndex.coerceIn(0, itemCount - 1)
    val next = (safeCurrent + delta).coerceIn(0, itemCount - 1)
    return if (next != safeCurrent) {
        ClampedStepResult(nextIndex = next, outcome = ClampedStepOutcome.MOVED)
    } else {
        ClampedStepResult(nextIndex = safeCurrent, outcome = ClampedStepOutcome.AT_BOUNDARY)
    }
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

enum class ButtonGlyphCapShape {
    CIRCLE,
    CAPSULE,
    BEVEL_NES_FRAME,
    JEWEL_DOME,
    FROSTED_CIRCLE,
    KIDNEY_HORIZONTAL,
    KIDNEY_VERTICAL,
    AYN_MATTE_DOME,
    AYN_BUMPER,
    AYN_TRIGGER,
    AYN_SYSTEM_PILL
}

data class ButtonGlyphVisualSpec(
    val role: ButtonGlyphRole,
    val accentColor: Color,
    val capContainerColor: Color,
    val capBorderColor: Color,
    val contentColor: Color,
    val isCircularCap: Boolean,
    val capShape: ButtonGlyphCapShape = if (isCircularCap) ButtonGlyphCapShape.CIRCLE else ButtonGlyphCapShape.CAPSULE,
    val secondarySurfaceColor: Color? = null,
    val sheenHighlightColor: Color? = null,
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
    ButtonGlyphStyle.GENERIC -> "Android"
    ButtonGlyphStyle.XBOX -> "Xbox"
    ButtonGlyphStyle.PLAYSTATION -> "PlayStation"
    ButtonGlyphStyle.NINTENDO -> "Nintendo Switch"
}

fun buttonGlyphDisplayName(generation: ButtonGlyphGeneration): String = generation.displayName

fun buttonGlyphMenuLabel(style: ButtonGlyphStyle): String = when (style) {
    ButtonGlyphStyle.GENERIC -> "Android (A / B)"
    ButtonGlyphStyle.XBOX -> "Xbox (A / B)"
    ButtonGlyphStyle.PLAYSTATION -> "PlayStation (✕ / ○)"
    ButtonGlyphStyle.NINTENDO -> "Nintendo Switch (B / A)"
}

fun buttonGlyphGenerationMenuLabel(generation: ButtonGlyphGeneration): String {
    val labels = buttonGlyphsFor(generation)
    return "${generation.displayName} (${labels.confirm} / ${labels.back})"
}

fun buttonGlyphsFor(
    style: ButtonGlyphStyle,
    swapConfirmBack: Boolean = false
): ButtonGlyphLabels = buttonGlyphsFor(
    generation = ButtonGlyphGeneration.defaultFor(style),
    swapConfirmBack = swapConfirmBack
)

fun buttonGlyphsFor(
    generation: ButtonGlyphGeneration,
    swapConfirmBack: Boolean = false
): ButtonGlyphLabels {
    val base = when (generation) {
        ButtonGlyphGeneration.GENERIC_NEUTRAL -> ButtonGlyphLabels(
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
        ButtonGlyphGeneration.XBOX_SERIES -> ButtonGlyphLabels(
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
        ButtonGlyphGeneration.PLAYSTATION_PS5 -> ButtonGlyphLabels(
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
            select = "Create",
            start = "Opt",
            selectShort = "CRT",
            startShort = "OPT"
        )
        ButtonGlyphGeneration.NINTENDO_SWITCH -> ButtonGlyphLabels(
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
    }
    return if (swapConfirmBack) {
        base.copy(
            confirm = base.back,
            back = base.confirm
        )
    } else {
        base
    }
}

fun resolveButtonGlyphRole(
    key: String,
    style: ButtonGlyphStyle,
    swapConfirmBack: Boolean = false
): ButtonGlyphRole = resolveButtonGlyphRole(
    key = key,
    generation = ButtonGlyphGeneration.defaultFor(style),
    swapConfirmBack = swapConfirmBack
)

fun resolveButtonGlyphRole(
    key: String,
    generation: ButtonGlyphGeneration,
    swapConfirmBack: Boolean = false
): ButtonGlyphRole {
    val normalized = key.trim()
    val glyphs = buttonGlyphsFor(generation, swapConfirmBack = swapConfirmBack)
    return when {
        normalized == glyphs.confirm -> ButtonGlyphRole.CONFIRM
        normalized == glyphs.back -> ButtonGlyphRole.BACK
        normalized == glyphs.favorite -> ButtonGlyphRole.FAVORITE
        normalized == glyphs.search || normalized == glyphs.details -> ButtonGlyphRole.SEARCH
        normalized.equals(glyphs.bumpers, ignoreCase = true) ||
            normalized.equals(glyphs.leftBumper, ignoreCase = true) ||
            normalized.equals(glyphs.rightBumper, ignoreCase = true) -> ButtonGlyphRole.BUMPER
        normalized.equals(glyphs.triggers, ignoreCase = true) ||
            normalized.equals(glyphs.leftTrigger, ignoreCase = true) ||
            normalized.equals(glyphs.rightTrigger, ignoreCase = true) -> ButtonGlyphRole.TRIGGER
        normalized.equals(glyphs.select, ignoreCase = true) ||
            normalized.equals(glyphs.selectShort, ignoreCase = true) -> ButtonGlyphRole.SELECT
        normalized.equals(glyphs.start, ignoreCase = true) ||
            normalized.equals(glyphs.startShort, ignoreCase = true) -> ButtonGlyphRole.START
        normalized.equals("L1/R1", ignoreCase = true) ||
            normalized.equals("LB/RB", ignoreCase = true) ||
            normalized.equals("L/R", ignoreCase = true) ||
            normalized.equals("L1", ignoreCase = true) ||
            normalized.equals("R1", ignoreCase = true) ||
            normalized.equals("LB", ignoreCase = true) ||
            normalized.equals("RB", ignoreCase = true) ||
            normalized.equals("L", ignoreCase = true) ||
            normalized.equals("R", ignoreCase = true) -> ButtonGlyphRole.BUMPER
        normalized.equals("L2/R2", ignoreCase = true) ||
            normalized.equals("LT/RT", ignoreCase = true) ||
            normalized.equals("ZL/ZR", ignoreCase = true) ||
            normalized.equals("L2", ignoreCase = true) ||
            normalized.equals("R2", ignoreCase = true) ||
            normalized.equals("LT", ignoreCase = true) ||
            normalized.equals("RT", ignoreCase = true) ||
            normalized.equals("ZL", ignoreCase = true) ||
            normalized.equals("ZR", ignoreCase = true) -> ButtonGlyphRole.TRIGGER
        normalized.equals("Select", ignoreCase = true) ||
            normalized.equals("Sel", ignoreCase = true) ||
            normalized.equals("SEL", ignoreCase = true) ||
            normalized.equals("View", ignoreCase = true) ||
            normalized.equals("Create", ignoreCase = true) ||
            normalized.equals("CRT", ignoreCase = true) ||
            normalized == "-" -> ButtonGlyphRole.SELECT
        normalized.equals("Start", ignoreCase = true) ||
            normalized.equals("STR", ignoreCase = true) ||
            normalized.equals("Menu", ignoreCase = true) ||
            normalized.equals("Opt", ignoreCase = true) ||
            normalized == "+" -> ButtonGlyphRole.START
        else -> ButtonGlyphRole.OTHER
    }
}

private val XboxGreen = Color(0xFF22C55E)
private val XboxRed = Color(0xFFEF4444)
private val XboxBlue = Color(0xFF3B82F6)
private val XboxYellow = Color(0xFFFACC15)
private val XboxSlate = Color(0xFFCBD5E1)
private val XboxDarkCap = Color(0xFF11151F)

private val Ps5CrossBlue = Color(0xFF60A5FA)
private val Ps5CircleRose = Color(0xFFFB7185)
private val Ps5SquarePink = Color(0xFFF472B6)
private val Ps5TriangleMint = Color(0xFF34D399)
private val Ps5FrostedCap = Color(0xFF171E2C)
private val Ps5CrystalRim = Color(0xFF64748B)

private val SwitchWhite = Color(0xFFF8FAFC)
private val SwitchSlateRim = Color(0xFF7B87A0)
private val SwitchSlateCap = Color(0xFF232A38)
private val SwitchShoulderText = Color(0xFFE2E8F0)
private val SwitchShoulderCap = Color(0xFF1B212E)

private val AynFaceEmeraldA = Color(0xFF34D399)
private val AynFaceCoralB = Color(0xFFFB7185)
private val AynFaceSkyX = Color(0xFF38BDF8)
private val AynFaceAmberY = Color(0xFFFBBF24)
private val GenericText = Color(0xFFE2E8F0)
private val GenericMuted = Color(0xFFCBD5E1)
private val GenericCap = Color(0xFF141821)
private val AynMatteDish = Color(0xFF0B0E14)
private val AynSatinSheen = Color(0x28FFFFFF)
private val AynShoulderFill = Color(0xFF181D29)
private val AynShoulderRim = Color(0xFF56627D)

fun buttonGlyphVisualSpec(
    key: String,
    style: ButtonGlyphStyle,
    fallbackAccent: Color = Color(0xFF00E5FF),
    highlighted: Boolean = false,
    swapConfirmBack: Boolean = false
): ButtonGlyphVisualSpec = buttonGlyphVisualSpec(
    key = key,
    generation = ButtonGlyphGeneration.defaultFor(style),
    fallbackAccent = fallbackAccent,
    highlighted = highlighted,
    swapConfirmBack = swapConfirmBack
)

fun buttonGlyphVisualSpec(
    key: String,
    generation: ButtonGlyphGeneration,
    fallbackAccent: Color = Color(0xFF00E5FF),
    highlighted: Boolean = false,
    swapConfirmBack: Boolean = false
): ButtonGlyphVisualSpec {
    val trimmed = key.trim()
    val role = resolveButtonGlyphRole(trimmed, generation, swapConfirmBack = swapConfirmBack)
    val isFaceButton = role == ButtonGlyphRole.CONFIRM ||
        role == ButtonGlyphRole.BACK ||
        role == ButtonGlyphRole.FAVORITE ||
        role == ButtonGlyphRole.SEARCH

    return when (generation) {
        ButtonGlyphGeneration.XBOX_SERIES -> {
            val brandColor = when {
                trimmed.equals("A", ignoreCase = true) -> XboxGreen
                trimmed.equals("B", ignoreCase = true) -> XboxRed
                trimmed.equals("X", ignoreCase = true) -> XboxBlue
                trimmed.equals("Y", ignoreCase = true) -> XboxYellow
                role == ButtonGlyphRole.CONFIRM -> XboxGreen
                role == ButtonGlyphRole.BACK -> XboxRed
                role == ButtonGlyphRole.FAVORITE -> XboxBlue
                role == ButtonGlyphRole.SEARCH -> XboxYellow
                role == ButtonGlyphRole.BUMPER ||
                    role == ButtonGlyphRole.TRIGGER ||
                    role == ButtonGlyphRole.SELECT ||
                    role == ButtonGlyphRole.START -> if (highlighted) fallbackAccent else XboxSlate
                else -> if (highlighted) fallbackAccent else GenericMuted
            }
            ButtonGlyphVisualSpec(
                role = role,
                accentColor = brandColor,
                capContainerColor = if (isFaceButton) XboxDarkCap else Color(0xFF161B26),
                capBorderColor = if (isFaceButton) brandColor.copy(alpha = 0.88f) else brandColor.copy(alpha = 0.48f),
                contentColor = brandColor,
                isCircularCap = isFaceButton,
                capShape = if (isFaceButton) ButtonGlyphCapShape.CIRCLE else ButtonGlyphCapShape.CAPSULE
            )
        }

        ButtonGlyphGeneration.PLAYSTATION_PS5 -> {
            val psSymbol = when {
                trimmed == "✕" -> PlayStationSymbol.CROSS
                trimmed == "○" -> PlayStationSymbol.CIRCLE
                trimmed == "□" -> PlayStationSymbol.SQUARE
                trimmed == "△" -> PlayStationSymbol.TRIANGLE
                role == ButtonGlyphRole.CONFIRM -> PlayStationSymbol.CROSS
                role == ButtonGlyphRole.BACK -> PlayStationSymbol.CIRCLE
                role == ButtonGlyphRole.FAVORITE -> PlayStationSymbol.SQUARE
                role == ButtonGlyphRole.SEARCH -> PlayStationSymbol.TRIANGLE
                else -> null
            }
            val symbolColor = when (psSymbol) {
                PlayStationSymbol.CROSS -> Ps5CrossBlue
                PlayStationSymbol.CIRCLE -> Ps5CircleRose
                PlayStationSymbol.SQUARE -> Ps5SquarePink
                PlayStationSymbol.TRIANGLE -> Ps5TriangleMint
                null -> if (highlighted) fallbackAccent else Color(0xFFCBD5E1)
            }
            val rimColor = when {
                psSymbol != null -> symbolColor.copy(alpha = if (highlighted) 0.90f else 0.68f)
                highlighted -> fallbackAccent
                else -> Ps5CrystalRim
            }
            ButtonGlyphVisualSpec(
                role = role,
                accentColor = symbolColor,
                capContainerColor = if (isFaceButton) Ps5FrostedCap else Color(0xFF171E2C),
                capBorderColor = rimColor,
                contentColor = symbolColor,
                isCircularCap = isFaceButton,
                capShape = if (isFaceButton) ButtonGlyphCapShape.FROSTED_CIRCLE else ButtonGlyphCapShape.CAPSULE,
                secondarySurfaceColor = Color.White.copy(alpha = 0.10f),
                sheenHighlightColor = Color.White.copy(alpha = 0.20f),
                psSymbol = psSymbol
            )
        }

        ButtonGlyphGeneration.NINTENDO_SWITCH -> {
            val isCircular = isFaceButton || role == ButtonGlyphRole.SELECT || role == ButtonGlyphRole.START
            val labelTint = if (isFaceButton) SwitchWhite else if (highlighted) fallbackAccent else SwitchShoulderText
            ButtonGlyphVisualSpec(
                role = role,
                accentColor = labelTint,
                capContainerColor = if (isCircular) SwitchSlateCap else SwitchShoulderCap,
                capBorderColor = if (highlighted && !isFaceButton) fallbackAccent else SwitchSlateRim,
                contentColor = labelTint,
                isCircularCap = isCircular,
                capShape = if (isCircular) ButtonGlyphCapShape.CIRCLE else ButtonGlyphCapShape.CAPSULE
            )
        }

        ButtonGlyphGeneration.GENERIC_NEUTRAL -> {
            val aynShape = when {
                isFaceButton -> ButtonGlyphCapShape.AYN_MATTE_DOME
                role == ButtonGlyphRole.BUMPER -> ButtonGlyphCapShape.AYN_BUMPER
                role == ButtonGlyphRole.TRIGGER -> ButtonGlyphCapShape.AYN_TRIGGER
                role == ButtonGlyphRole.SELECT || role == ButtonGlyphRole.START -> ButtonGlyphCapShape.AYN_SYSTEM_PILL
                else -> ButtonGlyphCapShape.CAPSULE
            }
            val labelTint = when {
                isFaceButton -> Color(0xFFF8FAFC)
                highlighted -> Color.White
                else -> GenericMuted
            }
            val borderTint = when {
                isFaceButton -> if (highlighted) Color(0xFFF8FAFC).copy(alpha = 0.88f) else Color(0xFF94A3B8).copy(alpha = 0.78f)
                highlighted -> fallbackAccent.copy(alpha = 0.84f)
                else -> AynShoulderRim
            }
            ButtonGlyphVisualSpec(
                role = role,
                accentColor = if (isFaceButton) Color(0xFFF8FAFC) else if (highlighted) fallbackAccent else GenericText,
                capContainerColor = if (isFaceButton) GenericCap else AynShoulderFill,
                capBorderColor = borderTint,
                contentColor = labelTint,
                isCircularCap = isFaceButton,
                capShape = aynShape,
                secondarySurfaceColor = AynMatteDish,
                sheenHighlightColor = AynSatinSheen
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
    val activeSub = coord.selectedSettingsSubcategory
    return when {
        !coord.settingsDetailFocused && activeSub == null && !coord.isKidsStatsPageOpen -> when (action) {
            GamepadAction.UP -> {
                coordinator.moveFocusedSettingsCategoryRail(-1)
                true
            }
            GamepadAction.DOWN -> {
                coordinator.moveFocusedSettingsCategoryRail(1)
                true
            }
            GamepadAction.LEFT -> {
                ControllerFeedback.markBoundaryBump()
                true
            }
            GamepadAction.RIGHT,
            GamepadAction.CONFIRM -> {
                coordinator.enterSettingsDetailFocus()
                true
            }
            GamepadAction.BACK -> true
            else -> false
        }

        else -> {
            val effectiveSub = activeSub
                ?: (coord.selectedSettingsCategory ?: coord.focusedSettingsCategory).primarySubcategory
            val isGrid = effectiveSub == SettingsSubcategory.EMULATORS_TAB ||
                coord.settingsGridPositions != null
            val gridColumns = 2
            val isTwoColumnGrid = coord.settingsGridPositions?.values?.any { it.second > 0 } == true ||
                effectiveSub == SettingsSubcategory.EMULATORS_TAB
            val focusedKind = coord.focusedSettingsItemMeta?.kind

            val focusedKey = coord.focusedSettingsItemMeta?.key
            fun suppressRedundantFeedbackForKey(isStepOrToggle: Boolean) {
                if (!isStepOrToggle) return
                when (focusedKey) {
                    "ctrl_haptic_strength" -> ControllerFeedback.suppressNextHaptic()
                    "ctrl_ui_sound_volume", "audio_sound_profile" -> ControllerFeedback.suppressNextAudio()
                }
            }

            if (coord.isAdjustingSettingsControl) {
                when (action) {
                    GamepadAction.LEFT,
                    GamepadAction.PREV_PLATFORM -> {
                        suppressRedundantFeedbackForKey(true)
                        coordinator.stepFocusedSettingsItem(-1)
                        true
                    }
                    GamepadAction.RIGHT,
                    GamepadAction.NEXT_PLATFORM -> {
                        suppressRedundantFeedbackForKey(true)
                        coordinator.stepFocusedSettingsItem(1)
                        true
                    }
                    GamepadAction.CONFIRM,
                    GamepadAction.BACK -> {
                        coordinator.setAdjustingSettingsControl(false)
                        true
                    }
                    GamepadAction.UP -> {
                        coordinator.setAdjustingSettingsControl(false)
                        if (isGrid) coordinator.moveSettingsGridFocus(-1, 0, columns = gridColumns)
                        else coordinator.moveSettingsDetailFocus(-1)
                        true
                    }
                    GamepadAction.DOWN -> {
                        coordinator.setAdjustingSettingsControl(false)
                        if (isGrid) coordinator.moveSettingsGridFocus(1, 0, columns = gridColumns)
                        else coordinator.moveSettingsDetailFocus(1)
                        true
                    }
                    GamepadAction.FAVORITE -> {
                        suppressRedundantFeedbackForKey(true)
                        coordinator.activateFocusedSettingsItem()
                        true
                    }
                    else -> {
                        coordinator.setAdjustingSettingsControl(false)
                        false
                    }
                }
            } else if (isGrid) {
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
                        if (coordinator.isAtLeftEdgeOfSettingsGrid(gridColumns)) {
                            coordinator.exitSettingsDetailFocus()
                        } else {
                            coordinator.moveSettingsGridFocus(0, -1, columns = gridColumns)
                        }
                        true
                    }
                    GamepadAction.RIGHT -> {
                        coordinator.moveSettingsGridFocus(0, 1, columns = gridColumns)
                        true
                    }
                    GamepadAction.CONFIRM -> {
                        if (isTwoColumnGrid && focusedKind == SettingsControlKind.STEPPER) {
                            coordinator.setAdjustingSettingsControl(true)
                        } else {
                            suppressRedundantFeedbackForKey(true)
                            coordinator.activateFocusedSettingsItem()
                        }
                        true
                    }
                    GamepadAction.FAVORITE -> {
                        suppressRedundantFeedbackForKey(true)
                        coordinator.secondaryFocusedSettingsItem()
                        true
                    }
                    GamepadAction.PREV_PLATFORM -> {
                        if (coord.isKidsStatsPageOpen) {
                            if (coordinator.stepKidsStatsTabClamped(-1) == ClampedStepOutcome.AT_BOUNDARY) {
                                ControllerFeedback.markBoundaryBump()
                            }
                            true
                        } else if (effectiveSub == SettingsSubcategory.CHILD_AND_GUEST_MODE) {
                            if (coordinator.stepSelectedChildSettingsTabClamped(-1) == ClampedStepOutcome.AT_BOUNDARY) {
                                ControllerFeedback.markBoundaryBump()
                            }
                            true
                        } else if (effectiveSub.supportsScopeJump) {
                            coordinator.jumpSettingsDetail(-1)
                            true
                        } else if (focusedKind == SettingsControlKind.STEPPER) {
                            suppressRedundantFeedbackForKey(true)
                            coordinator.stepFocusedSettingsItem(-1)
                            true
                        } else {
                            false
                        }
                    }
                    GamepadAction.NEXT_PLATFORM -> {
                        if (coord.isKidsStatsPageOpen) {
                            if (coordinator.stepKidsStatsTabClamped(1) == ClampedStepOutcome.AT_BOUNDARY) {
                                ControllerFeedback.markBoundaryBump()
                            }
                            true
                        } else if (effectiveSub == SettingsSubcategory.CHILD_AND_GUEST_MODE) {
                            if (coordinator.stepSelectedChildSettingsTabClamped(1) == ClampedStepOutcome.AT_BOUNDARY) {
                                ControllerFeedback.markBoundaryBump()
                            }
                            true
                        } else if (effectiveSub.supportsScopeJump) {
                            coordinator.jumpSettingsDetail(1)
                            true
                        } else if (focusedKind == SettingsControlKind.STEPPER) {
                            suppressRedundantFeedbackForKey(true)
                            coordinator.stepFocusedSettingsItem(1)
                            true
                        } else {
                            false
                        }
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
                        if (focusedKind == SettingsControlKind.STEPPER ||
                            coord.focusedSettingsItemMeta?.hasHorizontalLeftNeighbor == true
                        ) {
                            suppressRedundantFeedbackForKey(true)
                            coordinator.stepFocusedSettingsItem(-1)
                        } else {
                            coordinator.exitSettingsDetailFocus()
                        }
                        true
                    }
                    GamepadAction.RIGHT -> {
                        if (focusedKind == SettingsControlKind.STEPPER ||
                            coord.focusedSettingsItemMeta?.hasHorizontalRightNeighbor == true
                        ) {
                            suppressRedundantFeedbackForKey(true)
                            coordinator.stepFocusedSettingsItem(1)
                        } else {
                            ControllerFeedback.markBoundaryBump()
                        }
                        true
                    }
                    GamepadAction.CONFIRM -> {
                        suppressRedundantFeedbackForKey(true)
                        coordinator.activateFocusedSettingsItem()
                        true
                    }
                    GamepadAction.FAVORITE -> {
                        suppressRedundantFeedbackForKey(true)
                        coordinator.secondaryFocusedSettingsItem()
                        true
                    }
                    GamepadAction.PREV_PLATFORM -> {
                        if (coord.isKidsStatsPageOpen) {
                            if (coordinator.stepKidsStatsTabClamped(-1) == ClampedStepOutcome.AT_BOUNDARY) {
                                ControllerFeedback.markBoundaryBump()
                            }
                            true
                        } else if (effectiveSub == SettingsSubcategory.CHILD_AND_GUEST_MODE) {
                            if (coordinator.stepSelectedChildSettingsTabClamped(-1) == ClampedStepOutcome.AT_BOUNDARY) {
                                ControllerFeedback.markBoundaryBump()
                            }
                            true
                        } else if (effectiveSub.supportsScopeJump) {
                            coordinator.jumpSettingsDetail(-1)
                            true
                        } else if (focusedKind == SettingsControlKind.STEPPER) {
                            suppressRedundantFeedbackForKey(true)
                            coordinator.stepFocusedSettingsItem(-1)
                            true
                        } else {
                            false
                        }
                    }
                    GamepadAction.NEXT_PLATFORM -> {
                        if (coord.isKidsStatsPageOpen) {
                            if (coordinator.stepKidsStatsTabClamped(1) == ClampedStepOutcome.AT_BOUNDARY) {
                                ControllerFeedback.markBoundaryBump()
                            }
                            true
                        } else if (effectiveSub == SettingsSubcategory.CHILD_AND_GUEST_MODE) {
                            if (coordinator.stepSelectedChildSettingsTabClamped(1) == ClampedStepOutcome.AT_BOUNDARY) {
                                ControllerFeedback.markBoundaryBump()
                            }
                            true
                        } else if (effectiveSub.supportsScopeJump) {
                            coordinator.jumpSettingsDetail(1)
                            true
                        } else if (focusedKind == SettingsControlKind.STEPPER) {
                            suppressRedundantFeedbackForKey(true)
                            coordinator.stepFocusedSettingsItem(1)
                            true
                        } else {
                            false
                        }
                    }
                    GamepadAction.BACK -> {
                        coordinator.navigateSettingsBack()
                        true
                    }
                    else -> false
                }
            }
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
            KeyEvent.KEYCODE_BUTTON_THUMBL -> GamepadAction.CYCLE_SORT
            KeyEvent.KEYCODE_BUTTON_THUMBR -> GamepadAction.QUICK_JUMP_AZ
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

/**
 * Process-wide or injected analog/digital trigger debounce gate for LT/RT (L2/R2) page switching.
 *
 * Prevents double-skipping caused by controllers that emit both an analog trigger axis and a
 * digital L2/R2 key click, or by dual-screen hosts (`MainActivity` + `SecondaryDisplayActivity`)
 * receiving interleaved events during focus transitions:
 * - Analog pull triggers at >= 65% (`pressThreshold = 0.65f`)
 * - Re-arms ONLY after BOTH analog axis drops <= 15% (`releaseThreshold = 0.15f`) AND digital key is UP
 * - Enforces a shared 400ms cooldown (`cooldownMs = 400L`) across analog and digital paths
 * - Unrelated stick/hat packets (`leftTrigger == 0f`) never clear an engaged digital L2/R2 latch
 */
class SharedTriggerDebounceGate(
    val pressThreshold: Float = DEFAULT_PRESS_THRESHOLD,
    val releaseThreshold: Float = DEFAULT_RELEASE_THRESHOLD,
    val cooldownMs: Long = DEFAULT_COOLDOWN_MS
) {
    companion object {
        const val DEFAULT_PRESS_THRESHOLD = 0.65f
        const val DEFAULT_RELEASE_THRESHOLD = 0.15f
        const val DEFAULT_COOLDOWN_MS = 400L
        private const val NEVER_FIRED = -100_000L

        val Global = SharedTriggerDebounceGate()
    }

    private var leftAxisEngaged: Boolean = false
    private var rightAxisEngaged: Boolean = false
    private var leftDigitalEngaged: Boolean = false
    private var rightDigitalEngaged: Boolean = false
    private var leftLatched: Boolean = false
    private var rightLatched: Boolean = false
    private var lastLeftFiredMs: Long = NEVER_FIRED
    private var lastRightFiredMs: Long = NEVER_FIRED

    @Synchronized
    fun reset() {
        leftAxisEngaged = false
        rightAxisEngaged = false
        leftDigitalEngaged = false
        rightDigitalEngaged = false
        leftLatched = false
        rightLatched = false
        lastLeftFiredMs = NEVER_FIRED
        lastRightFiredMs = NEVER_FIRED
    }

    @Synchronized
    fun onAnalogAxes(leftTrigger: Float, rightTrigger: Float, nowMs: Long): GamepadAction? {
        if (leftTrigger <= releaseThreshold) {
            leftAxisEngaged = false
            if (!leftDigitalEngaged) {
                leftLatched = false
            }
        }
        if (rightTrigger <= releaseThreshold) {
            rightAxisEngaged = false
            if (!rightDigitalEngaged) {
                rightLatched = false
            }
        }

        if (leftTrigger >= pressThreshold) {
            leftAxisEngaged = true
            if (!leftLatched && !isInCooldown(nowMs, lastLeftFiredMs)) {
                leftLatched = true
                lastLeftFiredMs = nowMs
                return GamepadAction.PREV_SECTION
            }
        }

        if (rightTrigger >= pressThreshold) {
            rightAxisEngaged = true
            if (!rightLatched && !isInCooldown(nowMs, lastRightFiredMs)) {
                rightLatched = true
                lastRightFiredMs = nowMs
                return GamepadAction.NEXT_SECTION
            }
        }
        return null
    }

    @Synchronized
    fun onDigitalTriggerDown(action: GamepadAction, repeatCount: Int, nowMs: Long): Boolean {
        if (repeatCount > 0) return false
        return when (action) {
            GamepadAction.PREV_SECTION -> {
                leftDigitalEngaged = true
                if (leftLatched || isInCooldown(nowMs, lastLeftFiredMs)) {
                    false
                } else {
                    leftLatched = true
                    lastLeftFiredMs = nowMs
                    true
                }
            }
            GamepadAction.NEXT_SECTION -> {
                rightDigitalEngaged = true
                if (rightLatched || isInCooldown(nowMs, lastRightFiredMs)) {
                    false
                } else {
                    rightLatched = true
                    lastRightFiredMs = nowMs
                    true
                }
            }
            else -> true
        }
    }

    @Synchronized
    fun onDigitalTriggerUp(keyCode: Int) {
        when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_L2 -> {
                leftDigitalEngaged = false
                if (!leftAxisEngaged) {
                    leftLatched = false
                }
            }
            KeyEvent.KEYCODE_BUTTON_R2 -> {
                rightDigitalEngaged = false
                if (!rightAxisEngaged) {
                    rightLatched = false
                }
            }
        }
    }

    private fun isInCooldown(nowMs: Long, lastFiredMs: Long): Boolean {
        val elapsed = nowMs - lastFiredMs
        return elapsed in 0L until cooldownMs
    }
}

/**
 * Calibrated analog-stick repeat cadence: crisp single taps (300ms initial guard), then steady
 * single steps (165ms) ramping smoothly into a controlled medium cruise (128ms -> 102ms) so
 * 2D grids and lists never skip or fly uncontrollably.
 */
object AnalogRepeatCurve {
    const val INITIAL_HOLD_DELAY_MS = 300L
    const val STEADY_STAGE_DELAY_MS = 165L
    const val MEDIUM_STAGE_DELAY_MS = 128L
    const val CRUISE_STAGE_DELAY_MS = 102L

    fun delayAfterStep(completedSteps: Int): Long {
        return when {
            completedSteps <= 0 -> INITIAL_HOLD_DELAY_MS
            completedSteps <= 3 -> STEADY_STAGE_DELAY_MS
            completedSteps <= 8 -> MEDIUM_STAGE_DELAY_MS
            else -> CRUISE_STAGE_DELAY_MS
        }
    }
}

class AnalogStickRepeater(
    private var threshold: Float = 0.55f,
    private val repeatIntervalMs: Long = 180L,
    triggerPressThreshold: Float = SharedTriggerDebounceGate.DEFAULT_PRESS_THRESHOLD,
    triggerReleaseThreshold: Float = SharedTriggerDebounceGate.DEFAULT_RELEASE_THRESHOLD,
    triggerDedupWindowMs: Long = SharedTriggerDebounceGate.DEFAULT_COOLDOWN_MS,
    private val useProgressiveAcceleration: Boolean = true,
    private val triggerGate: SharedTriggerDebounceGate = SharedTriggerDebounceGate(
        pressThreshold = triggerPressThreshold,
        releaseThreshold = triggerReleaseThreshold,
        cooldownMs = triggerDedupWindowMs
    )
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
        const val RELEASE_HYSTERESIS_FACTOR = 0.72f
        const val CARDINAL_DOMINANCE_RATIO = 1.22f
        const val AXIS_SWITCH_DOMINANCE_RATIO = 1.32f
        const val SYNTHETIC_DPAD_SUPPRESS_TAIL_MS = 95L
    }

    private var lastAction: GamepadAction? = null
    private var lastTriggerMs: Long = 0L
    private var repeatStep: Int = 0
    private var stickDeflected: Boolean = false
    private var lastStickDeflectedMs: Long = -100_000L

    fun activeDirectionAction(): GamepadAction? = lastAction

    fun isStickDeflected(): Boolean = stickDeflected || lastAction != null

    fun resetDirectionHold() {
        lastAction = null
        repeatStep = 0
        stickDeflected = false
    }

    fun resetTriggers() {
        triggerGate.reset()
    }

    fun isJoystickMoveEvent(event: MotionEvent): Boolean {
        val isJoystickOrGamepad =
            (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
                (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        return isJoystickOrGamepad && event.action == MotionEvent.ACTION_MOVE
    }

    /**
     * Suppresses Android `ViewRootImpl.SyntheticJoystickHandler` DPAD key events generated from
     * analog stick deflection while still allowing physical D-pad key presses when the analog
     * stick is centered.
     */
    fun shouldSuppressSyntheticJoystickKey(
        event: KeyEvent,
        nowMs: Long = android.os.SystemClock.uptimeMillis()
    ): Boolean = shouldSuppressSyntheticJoystickKey(
        keyCode = event.keyCode,
        source = event.source,
        nowMs = nowMs
    )

    fun shouldSuppressSyntheticJoystickKey(
        keyCode: Int,
        source: Int,
        nowMs: Long = android.os.SystemClock.uptimeMillis()
    ): Boolean {
        val isDpadKey = when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT -> true
            else -> false
        }
        if (!isDpadKey) return false
        val fromJoystickSource = (source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        val inPostDeflectionTail = (nowMs - lastStickDeflectedMs) in 0L until SYNTHETIC_DPAD_SUPPRESS_TAIL_MS
        if (stickDeflected || lastAction != null) {
            return true
        }
        return fromJoystickSource && inPostDeflectionTail
    }

    fun onMotionEvent(event: MotionEvent, nowMs: Long = android.os.SystemClock.uptimeMillis()): GamepadAction? {
        if (!isJoystickMoveEvent(event)) {
            return null
        }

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

    private fun isHorizontalAction(action: GamepadAction?): Boolean =
        action == GamepadAction.LEFT || action == GamepadAction.RIGHT

    private fun isVerticalAction(action: GamepadAction?): Boolean =
        action == GamepadAction.UP || action == GamepadAction.DOWN

    fun evaluateAxes(
        hatX: Float,
        hatY: Float,
        stickX: Float,
        stickY: Float,
        leftTrigger: Float = 0f,
        rightTrigger: Float = 0f,
        nowMs: Long = android.os.SystemClock.uptimeMillis()
    ): GamepadAction? {
        val triggerAction = triggerGate.onAnalogAxes(
            leftTrigger = leftTrigger,
            rightTrigger = rightTrigger,
            nowMs = nowMs
        )
        if (triggerAction != null) {
            return triggerAction
        }

        val useDigitalHat = kotlin.math.abs(hatX) >= threshold || kotlin.math.abs(hatY) >= threshold
        val x = if (useDigitalHat) hatX else stickX
        val y = if (useDigitalHat) hatY else stickY
        val absX = kotlin.math.abs(x)
        val absY = kotlin.math.abs(y)
        val releaseThreshold = (threshold * RELEASE_HYSTERESIS_FACTOR).coerceAtLeast(MIN_DEADZONE * 0.65f)

        // Track analog stick deflection (excluding pure digital D-pad hat) for synthetic key suppression
        if (!useDigitalHat && (kotlin.math.abs(stickX) >= releaseThreshold || kotlin.math.abs(stickY) >= releaseThreshold)) {
            stickDeflected = true
            lastStickDeflectedMs = nowMs
        } else if (kotlin.math.abs(stickX) < releaseThreshold && kotlin.math.abs(stickY) < releaseThreshold) {
            if (stickDeflected) {
                lastStickDeflectedMs = nowMs
            }
            stickDeflected = false
        }

        val previous = lastAction
        val currentAction = if (useDigitalHat) {
            // Digital hat switch emits exact -1/0/+1 values
            when {
                absX >= threshold && absX >= absY -> if (x < 0f) GamepadAction.LEFT else GamepadAction.RIGHT
                absY >= threshold -> if (y < 0f) GamepadAction.UP else GamepadAction.DOWN
                else -> null
            }
        } else if (previous == null) {
            // Entering from neutral: require clear 4-way cardinal dominance so 45-degree diagonals stay deadbanded
            when {
                absX >= threshold && absX >= absY * CARDINAL_DOMINANCE_RATIO ->
                    if (x < 0f) GamepadAction.LEFT else GamepadAction.RIGHT
                absY >= threshold && absY >= absX * CARDINAL_DOMINANCE_RATIO ->
                    if (y < 0f) GamepadAction.UP else GamepadAction.DOWN
                else -> null
            }
        } else if (isHorizontalAction(previous)) {
            // Currently locked to horizontal axis: switch to vertical ONLY on deliberate perpendicular push,
            // and release only once axis drops below releaseThreshold (hysteresis prevents noise double-taps).
            when {
                absY >= threshold && absY >= absX * AXIS_SWITCH_DOMINANCE_RATIO ->
                    if (y < 0f) GamepadAction.UP else GamepadAction.DOWN
                previous == GamepadAction.LEFT && x <= -releaseThreshold -> GamepadAction.LEFT
                previous == GamepadAction.RIGHT && x >= releaseThreshold -> GamepadAction.RIGHT
                x <= -threshold -> GamepadAction.LEFT
                x >= threshold -> GamepadAction.RIGHT
                absY >= threshold && absY >= absX * CARDINAL_DOMINANCE_RATIO ->
                    if (y < 0f) GamepadAction.UP else GamepadAction.DOWN
                else -> null
            }
        } else if (isVerticalAction(previous)) {
            when {
                absX >= threshold && absX >= absY * AXIS_SWITCH_DOMINANCE_RATIO ->
                    if (x < 0f) GamepadAction.LEFT else GamepadAction.RIGHT
                previous == GamepadAction.UP && y <= -releaseThreshold -> GamepadAction.UP
                previous == GamepadAction.DOWN && y >= releaseThreshold -> GamepadAction.DOWN
                y <= -threshold -> GamepadAction.UP
                y >= threshold -> GamepadAction.DOWN
                absX >= threshold && absX >= absY * CARDINAL_DOMINANCE_RATIO ->
                    if (x < 0f) GamepadAction.LEFT else GamepadAction.RIGHT
                else -> null
            }
        } else {
            null
        }

        if (currentAction == null) {
            lastAction = null
            repeatStep = 0
            return null
        }

        if (currentAction != previous) {
            lastAction = currentAction
            repeatStep = 0
            lastTriggerMs = nowMs
            return currentAction
        }

        val requiredDelay = if (useProgressiveAcceleration) {
            AnalogRepeatCurve.delayAfterStep(repeatStep)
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
            AnalogRepeatCurve.delayAfterStep(repeatStep)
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
        return triggerGate.onDigitalTriggerDown(
            action = action,
            repeatCount = repeatCount,
            nowMs = nowMs
        )
    }

    fun onDigitalTriggerUp(keyCode: Int) {
        triggerGate.onDigitalTriggerUp(keyCode)
    }
}

enum class FavoriteHoldReleaseOutcome {
    NONE,
    SHORT_PRESS_VIEW_SWITCH,
    CANCELLED_DURING_COUNTDOWN,
    COMPLETED_ALREADY
}

class ControllerFavoriteHoldTracker(
    val graceDelayMs: Long = 300L,
    val countdownDurationMs: Long = 3000L
) {
    private var pressedAtMs: Long? = null
    private var trackedGameId: Long? = null
    private var trackedGameTitle: String = ""
    private var targetFavoriting: Boolean = true
    private var completed: Boolean = false

    fun isHolding(): Boolean = pressedAtMs != null
    fun gameId(): Long? = trackedGameId
    fun gameTitle(): String = trackedGameTitle
    fun isFavoriting(): Boolean = targetFavoriting

    fun onDown(
        nowMs: Long,
        gameId: Long,
        gameTitle: String,
        isFavoriting: Boolean
    ): Boolean {
        if (pressedAtMs != null) return false
        pressedAtMs = nowMs
        trackedGameId = gameId
        trackedGameTitle = gameTitle
        targetFavoriting = isFavoriting
        completed = false
        return true
    }

    fun isInCountdown(nowMs: Long): Boolean {
        val start = pressedAtMs ?: return false
        if (completed) return false
        return (nowMs - start) >= graceDelayMs
    }

    fun countdownProgress(nowMs: Long): Float {
        val start = pressedAtMs ?: return 0f
        val elapsedAfterGrace = (nowMs - start) - graceDelayMs
        if (elapsedAfterGrace <= 0L) return 0f
        if (countdownDurationMs <= 0L) return 1f
        return (elapsedAfterGrace.toFloat() / countdownDurationMs.toFloat()).coerceIn(0f, 1f)
    }

    fun pollCompleted(nowMs: Long): Boolean {
        val start = pressedAtMs ?: return false
        if (completed) return false
        if ((nowMs - start) >= (graceDelayMs + countdownDurationMs)) {
            completed = true
            return true
        }
        return false
    }

    fun onUp(nowMs: Long): FavoriteHoldReleaseOutcome {
        val start = pressedAtMs ?: return FavoriteHoldReleaseOutcome.NONE
        val wasCompleted = completed
        val elapsed = (nowMs - start).coerceAtLeast(0L)
        reset()
        return when {
            wasCompleted -> FavoriteHoldReleaseOutcome.COMPLETED_ALREADY
            elapsed < graceDelayMs -> FavoriteHoldReleaseOutcome.SHORT_PRESS_VIEW_SWITCH
            else -> FavoriteHoldReleaseOutcome.CANCELLED_DURING_COUNTDOWN
        }
    }

    fun cancel() {
        reset()
    }

    private fun reset() {
        pressedAtMs = null
        trackedGameId = null
        trackedGameTitle = ""
        targetFavoriting = true
        completed = false
    }
}

const val HAPTIC_DEDUP_WINDOW_MS = 70L

fun shouldDeduplicateHaptic(
    nowMs: Long,
    lastHapticAtMs: Long,
    minIntervalMs: Long = HAPTIC_DEDUP_WINDOW_MS
): Boolean {
    val elapsed = nowMs - lastHapticAtMs
    return elapsed in 0L until minIntervalMs
}

object ControllerFeedback {
    private const val STEP_FEEDBACK_MIN_INTERVAL_MS = 46L
    private const val BOUNDARY_BUMP_MIN_INTERVAL_MS = 115L
    private val hapticLock = Any()
    private var lastStepFeedbackMs = 0L
    private var lastBoundaryBumpMs = 0L
    private var lastHapticAtMs = -1_000L

    @Volatile
    private var pendingBoundaryBump: Boolean = false
    @Volatile
    private var suppressNextAudioTick: Boolean = false
    @Volatile
    private var suppressNextHapticPulse: Boolean = false

    fun markBoundaryBump() {
        pendingBoundaryBump = true
    }

    fun consumeBoundaryBump(): Boolean {
        val wasPending = pendingBoundaryBump
        pendingBoundaryBump = false
        return wasPending
    }

    fun suppressNextAudio() {
        suppressNextAudioTick = true
    }

    fun suppressNextHaptic() {
        suppressNextHapticPulse = true
    }

    private fun consumeSuppressNextAudio(): Boolean {
        val wasSuppressed = suppressNextAudioTick
        suppressNextAudioTick = false
        return wasSuppressed
    }

    private fun consumeSuppressNextHaptic(): Boolean {
        val wasSuppressed = suppressNextHapticPulse
        suppressNextHapticPulse = false
        return wasSuppressed
    }

    private fun resolveVibrator(context: Context): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    private fun performScaledHaptic(
        view: View?,
        durationMs: Long,
        strength: Float,
        fallbackConstant: Int
    ) {
        if (view == null) return
        val clamped = strength.coerceIn(0f, 1f)
        if (clamped <= 0.01f) return
        val nowMs = System.nanoTime() / 1_000_000L
        synchronized(hapticLock) {
            if (shouldDeduplicateHaptic(nowMs, lastHapticAtMs)) return
            lastHapticAtMs = nowMs
        }
        val vibrated = runCatching {
            val vibrator = resolveVibrator(view.context)
            if (vibrator != null && vibrator.hasVibrator()) {
                val amplitude = if (vibrator.hasAmplitudeControl()) {
                    (clamped * 255f).toInt().coerceIn(18, 255)
                } else {
                    VibrationEffect.DEFAULT_AMPLITUDE
                }
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (!vibrated) {
            runCatching { view.performHapticFeedback(fallbackConstant) }
        }
    }

    fun dispatchHapticTestBuzz(
        view: View?,
        strength: Float = DEFAULT_HAPTIC_VIBRATION_STRENGTH
    ) {
        val clamped = strength.coerceIn(0f, 1f)
        if (clamped <= 0.01f) return
        val duration = (14L + (clamped * 18f).toLong()).coerceIn(14L, 34L)
        performScaledHaptic(
            view = view,
            durationMs = duration,
            strength = clamped,
            fallbackConstant = HapticFeedbackConstants.CONTEXT_CLICK
        )
    }

    fun dispatchBoundaryBump(
        view: View?,
        hapticsEnabled: Boolean = true,
        audioTickEnabled: Boolean = true,
        hapticStrength: Float = DEFAULT_HAPTIC_VIBRATION_STRENGTH
    ) {
        val nowMs = System.nanoTime() / 1_000_000L
        if ((nowMs - lastBoundaryBumpMs) in 0L until BOUNDARY_BUMP_MIN_INTERVAL_MS) {
            return
        }
        lastBoundaryBumpMs = nowMs
        if (hapticsEnabled && hapticStrength > 0.01f) {
            performScaledHaptic(
                view = view,
                durationMs = 24L,
                strength = (hapticStrength * 0.85f).coerceIn(0.15f, 1f),
                fallbackConstant = HapticFeedbackConstants.CLOCK_TICK
            )
        }
        if (audioTickEnabled) {
            com.infinityfe.app.audio.InfinityAudioBridge.playUiSound(
                com.infinityfe.app.audio.UiSoundKind.BOUNDARY_BUMP
            )
        }
    }

    fun dispatch(
        view: View?,
        action: GamepadAction,
        hapticsEnabled: Boolean,
        audioTickEnabled: Boolean = true,
        hapticStrength: Float = DEFAULT_HAPTIC_VIBRATION_STRENGTH
    ) {
        val suppressAudio = consumeSuppressNextAudio()
        val suppressHaptic = consumeSuppressNextHaptic()
        if (consumeBoundaryBump()) {
            dispatchBoundaryBump(
                view = view,
                hapticsEnabled = hapticsEnabled && !suppressHaptic,
                audioTickEnabled = audioTickEnabled && !suppressAudio,
                hapticStrength = hapticStrength
            )
            return
        }
        val isNavStep = action.allowsKeyRepeat
        if (isNavStep) {
            val nowMs = System.nanoTime() / 1_000_000L
            if ((nowMs - lastStepFeedbackMs) in 0L until STEP_FEEDBACK_MIN_INTERVAL_MS) {
                return
            }
            lastStepFeedbackMs = nowMs
        }
        if (!suppressHaptic && hapticsEnabled && hapticStrength > 0.01f && view != null) {
            val isConfirmLike = action == GamepadAction.CONFIRM ||
                action == GamepadAction.BACK ||
                action == GamepadAction.FAVORITE ||
                action == GamepadAction.SEARCH ||
                action == GamepadAction.CYCLE_SORT ||
                action == GamepadAction.SETTINGS ||
                action == GamepadAction.TOGGLE_APP_DRAWER
            val constant = if (isConfirmLike) HapticFeedbackConstants.CONTEXT_CLICK else HapticFeedbackConstants.CLOCK_TICK
            val duration = if (isConfirmLike) 14L else 9L
            performScaledHaptic(
                view = view,
                durationMs = duration,
                strength = if (isConfirmLike) (hapticStrength * 0.88f) else (hapticStrength * 0.58f),
                fallbackConstant = constant
            )
        }
        if (!suppressAudio && audioTickEnabled) {
            com.infinityfe.app.audio.InfinityAudioBridge.playGamepadAction(action)
        }
    }
}

data class LiveControllerInputSnapshot(
    val pressedButtons: Set<String> = emptySet(),
    val leftStickX: Float = 0f,
    val leftStickY: Float = 0f,
    val rightStickX: Float = 0f,
    val rightStickY: Float = 0f,
    val leftTrigger: Float = 0f,
    val rightTrigger: Float = 0f,
    val hatX: Float = 0f,
    val hatY: Float = 0f
)

/**
 * Zero-idle-overhead live controller telemetry bus active strictly when the Controls Settings
 * tab mounts its Live Controller Input Tester card.
 */
object LiveControllerInputBus {
    @Volatile
    private var monitoringActive: Boolean = false

    private val _state = kotlinx.coroutines.flow.MutableStateFlow(LiveControllerInputSnapshot())
    val state: kotlinx.coroutines.flow.StateFlow<LiveControllerInputSnapshot> = _state

    fun setMonitoring(active: Boolean) {
        monitoringActive = active
        if (!active) {
            _state.value = LiveControllerInputSnapshot()
        }
    }

    fun isMonitoring(): Boolean = monitoringActive

    fun onKeyEvent(event: KeyEvent) {
        if (!monitoringActive) return
        val label = when (event.keyCode) {
            KeyEvent.KEYCODE_BUTTON_A -> "A"
            KeyEvent.KEYCODE_BUTTON_B -> "B"
            KeyEvent.KEYCODE_BUTTON_X -> "X"
            KeyEvent.KEYCODE_BUTTON_Y -> "Y"
            KeyEvent.KEYCODE_BUTTON_L1 -> "L1"
            KeyEvent.KEYCODE_BUTTON_R1 -> "R1"
            KeyEvent.KEYCODE_BUTTON_L2 -> "L2"
            KeyEvent.KEYCODE_BUTTON_R2 -> "R2"
            KeyEvent.KEYCODE_BUTTON_THUMBL -> "L3"
            KeyEvent.KEYCODE_BUTTON_THUMBR -> "R3"
            KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_MENU -> "START"
            KeyEvent.KEYCODE_BUTTON_SELECT -> "SELECT"
            KeyEvent.KEYCODE_DPAD_UP -> "UP"
            KeyEvent.KEYCODE_DPAD_DOWN -> "DOWN"
            KeyEvent.KEYCODE_DPAD_LEFT -> "LEFT"
            KeyEvent.KEYCODE_DPAD_RIGHT -> "RIGHT"
            else -> return
        }
        val current = _state.value
        val updatedButtons = when (event.action) {
            KeyEvent.ACTION_DOWN -> current.pressedButtons + label
            KeyEvent.ACTION_UP -> current.pressedButtons - label
            else -> return
        }
        if (updatedButtons != current.pressedButtons) {
            _state.value = current.copy(pressedButtons = updatedButtons)
        }
    }

    fun onMotionEvent(event: MotionEvent) {
        if (!monitoringActive) return
        val isGamepadOrJoystick =
            (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
                (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        if (!isGamepadOrJoystick) return

        val lx = event.getAxisValue(MotionEvent.AXIS_X)
        val ly = event.getAxisValue(MotionEvent.AXIS_Y)
        val rx = let {
            val z = event.getAxisValue(MotionEvent.AXIS_Z)
            val rxAlt = event.getAxisValue(MotionEvent.AXIS_RX)
            if (kotlin.math.abs(z) >= kotlin.math.abs(rxAlt)) z else rxAlt
        }
        val ry = let {
            val rz = event.getAxisValue(MotionEvent.AXIS_RZ)
            val ryAlt = event.getAxisValue(MotionEvent.AXIS_RY)
            if (kotlin.math.abs(rz) >= kotlin.math.abs(ryAlt)) rz else ryAlt
        }
        val lt = maxOf(
            event.getAxisValue(MotionEvent.AXIS_LTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_BRAKE)
        ).coerceIn(0f, 1f)
        val rt = maxOf(
            event.getAxisValue(MotionEvent.AXIS_RTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_GAS)
        ).coerceIn(0f, 1f)
        val hx = event.getAxisValue(MotionEvent.AXIS_HAT_X)
        val hy = event.getAxisValue(MotionEvent.AXIS_HAT_Y)

        _state.value = _state.value.copy(
            leftStickX = lx,
            leftStickY = ly,
            rightStickX = rx,
            rightStickY = ry,
            leftTrigger = lt,
            rightTrigger = rt,
            hatX = hx,
            hatY = hy
        )
    }
}

