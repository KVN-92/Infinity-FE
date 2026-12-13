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
    SWAP_SCREENS,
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
    KIDNEY_VERTICAL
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
    ButtonGlyphStyle.XBOX -> "Xbox"
    ButtonGlyphStyle.PLAYSTATION -> "PlayStation"
    ButtonGlyphStyle.NINTENDO -> "Nintendo"
    ButtonGlyphStyle.GENERIC -> "Generic"
}

fun buttonGlyphDisplayName(generation: ButtonGlyphGeneration): String = generation.displayName

fun buttonGlyphMenuLabel(style: ButtonGlyphStyle): String = when (style) {
    ButtonGlyphStyle.XBOX -> "Xbox (A / B)"
    ButtonGlyphStyle.PLAYSTATION -> "PlayStation (✕ / ○)"
    ButtonGlyphStyle.NINTENDO -> "Nintendo (B / A)"
    ButtonGlyphStyle.GENERIC -> "Generic (Neutral)"
}

fun buttonGlyphGenerationMenuLabel(generation: ButtonGlyphGeneration): String {
    val labels = buttonGlyphsFor(generation)
    return "${generation.displayName} (${labels.confirm} / ${labels.back})"
}

fun buttonGlyphsFor(style: ButtonGlyphStyle): ButtonGlyphLabels =
    buttonGlyphsFor(ButtonGlyphGeneration.defaultFor(style))

fun buttonGlyphsFor(generation: ButtonGlyphGeneration): ButtonGlyphLabels {
    return when (generation) {
        ButtonGlyphGeneration.XBOX_ORIGINAL -> ButtonGlyphLabels(
            confirm = "A",
            back = "B",
            favorite = "X",
            search = "Y",
            details = "Y",
            leftBumper = "BLK",
            rightBumper = "WHT",
            bumpers = "BLK/WHT",
            leftTrigger = "L",
            rightTrigger = "R",
            triggers = "L/R",
            select = "Back",
            start = "Start",
            selectShort = "BCK",
            startShort = "STR"
        )
        ButtonGlyphGeneration.XBOX_360 -> ButtonGlyphLabels(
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
            select = "Back",
            start = "Start",
            selectShort = "BCK",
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
        ButtonGlyphGeneration.PLAYSTATION_PS1_PS2 -> ButtonGlyphLabels(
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
            select = "Select",
            start = "Start",
            selectShort = "SEL",
            startShort = "STR"
        )
        ButtonGlyphGeneration.PLAYSTATION_PS3_PS4 -> ButtonGlyphLabels(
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
        ButtonGlyphGeneration.NINTENDO_NES -> ButtonGlyphLabels(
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
            select = "Select",
            start = "Start",
            selectShort = "SEL",
            startShort = "STR"
        )
        ButtonGlyphGeneration.NINTENDO_SNES_JP,
        ButtonGlyphGeneration.NINTENDO_SNES_US -> ButtonGlyphLabels(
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
            select = "Sel",
            start = "Start",
            selectShort = "SEL",
            startShort = "STR"
        )
        ButtonGlyphGeneration.NINTENDO_N64 -> ButtonGlyphLabels(
            confirm = "A",
            back = "B",
            favorite = "C◀",
            search = "C▲",
            details = "C▲",
            leftBumper = "L",
            rightBumper = "R",
            bumpers = "L/R",
            leftTrigger = "ZL",
            rightTrigger = "Z",
            triggers = "ZL/Z",
            select = "Sel",
            start = "Start",
            selectShort = "SEL",
            startShort = "STR"
        )
        ButtonGlyphGeneration.NINTENDO_GAMECUBE -> ButtonGlyphLabels(
            confirm = "A",
            back = "B",
            favorite = "Y",
            search = "X",
            details = "X",
            leftBumper = "L",
            rightBumper = "R",
            bumpers = "L/R",
            leftTrigger = "ZL",
            rightTrigger = "Z",
            triggers = "ZL/Z",
            select = "Sel",
            start = "Start",
            selectShort = "SEL",
            startShort = "STR"
        )
        ButtonGlyphGeneration.NINTENDO_WII,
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
    }
}

fun resolveButtonGlyphRole(key: String, style: ButtonGlyphStyle): ButtonGlyphRole =
    resolveButtonGlyphRole(key, ButtonGlyphGeneration.defaultFor(style))

fun resolveButtonGlyphRole(key: String, generation: ButtonGlyphGeneration): ButtonGlyphRole {
    val normalized = key.trim()
    val glyphs = buttonGlyphsFor(generation)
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
            normalized.equals("BLK/WHT", ignoreCase = true) ||
            normalized.equals("L1", ignoreCase = true) ||
            normalized.equals("R1", ignoreCase = true) ||
            normalized.equals("LB", ignoreCase = true) ||
            normalized.equals("RB", ignoreCase = true) ||
            normalized.equals("BLK", ignoreCase = true) ||
            normalized.equals("WHT", ignoreCase = true) ||
            normalized.equals("L", ignoreCase = true) ||
            normalized.equals("R", ignoreCase = true) -> ButtonGlyphRole.BUMPER
        normalized.equals("L2/R2", ignoreCase = true) ||
            normalized.equals("LT/RT", ignoreCase = true) ||
            normalized.equals("ZL/ZR", ignoreCase = true) ||
            normalized.equals("ZL/Z", ignoreCase = true) ||
            normalized.equals("L2", ignoreCase = true) ||
            normalized.equals("R2", ignoreCase = true) ||
            normalized.equals("LT", ignoreCase = true) ||
            normalized.equals("RT", ignoreCase = true) ||
            normalized.equals("ZL", ignoreCase = true) ||
            normalized.equals("ZR", ignoreCase = true) ||
            normalized.equals("Z", ignoreCase = true) -> ButtonGlyphRole.TRIGGER
        normalized.equals("Select", ignoreCase = true) ||
            normalized.equals("Sel", ignoreCase = true) ||
            normalized.equals("SEL", ignoreCase = true) ||
            normalized.equals("View", ignoreCase = true) ||
            normalized.equals("Share", ignoreCase = true) ||
            normalized.equals("Create", ignoreCase = true) ||
            normalized.equals("CRT", ignoreCase = true) ||
            normalized.equals("Back", ignoreCase = true) ||
            normalized.equals("BCK", ignoreCase = true) ||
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

private val XboxOgGreen = Color(0xFF16A34A)
private val XboxOgRed = Color(0xFFDC2626)
private val XboxOgBlue = Color(0xFF2563EB)
private val XboxOgYellow = Color(0xFFD97706)
private val XboxOgContainer = Color(0xFF0A1811)

private val Xbox360Blue = Color(0xFF38BDF8)

private val PsClassicBlue = Color(0xFF3B82F6)
private val PsClassicRed = Color(0xFFEF4444)
private val PsClassicPink = Color(0xFFEC4899)
private val PsClassicGreen = Color(0xFF10B981)
private val PsClassicSlateCap = Color(0xFF2A303D)
private val PsClassicRim = Color(0xFF64748B)

private val PsBlue = Color(0xFF60A5FA)
private val PsRed = Color(0xFFF87171)
private val PsPink = Color(0xFFF472B6)
private val PsGreen = Color(0xFF34D399)
private val PsSilver = Color(0xFFD1D5DB)
private val PsDarkCap = Color(0xFF0D111A)

private val Ps5CrystalWhite = Color(0xFFF1F5F9)
private val Ps5FrostedCap = Color(0xFF1D2536)
private val Ps5CrystalRim = Color(0xFF94A3B8)

private val NesCrimson = Color(0xFFDC2626)
private val NesFrameFill = Color(0xFF252A35)
private val NesBezelSilver = Color(0xFF9CA3AF)

private val SfcGreen = Color(0xFF22C55E)
private val SfcRed = Color(0xFFEF4444)
private val SfcBlue = Color(0xFF3B82F6)
private val SfcYellow = Color(0xFFEAB308)

private val SnesUsDeepViolet = Color(0xFF6D28D9)
private val SnesUsDeepRim = Color(0xFFC4B5FD)
private val SnesUsConcaveLilac = Color(0xFF4C3A7A)
private val SnesUsConcaveRim = Color(0xFFDDD6FE)

private val N64Cobalt = Color(0xFF2563EB)
private val N64Forest = Color(0xFF16A34A)
private val N64Gold = Color(0xFFFACC15)
private val N64Crimson = Color(0xFFEF4444)

private val GcEmerald = Color(0xFF10B981)
private val GcRuby = Color(0xFFEF4444)
private val GcKidneyFill = Color(0xFF313949)
private val GcKidneyRim = Color(0xFFE2E8F0)
private val GcIndigoZ = Color(0xFF7C3AED)
private val GcIndigoRim = Color(0xFFC4B5FD)

private val WiiPearl = Color(0xFFF8FAFC)
private val WiiCyan = Color(0xFF22D3EE)
private val WiiContainer = Color(0xFF1A2633)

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
    fallbackAccent: Color = Color(0xFF7DD3FC),
    highlighted: Boolean = false
): ButtonGlyphVisualSpec = buttonGlyphVisualSpec(
    key = key,
    generation = ButtonGlyphGeneration.defaultFor(style),
    fallbackAccent = fallbackAccent,
    highlighted = highlighted
)

fun buttonGlyphVisualSpec(
    key: String,
    generation: ButtonGlyphGeneration,
    fallbackAccent: Color = Color(0xFF7DD3FC),
    highlighted: Boolean = false
): ButtonGlyphVisualSpec {
    val trimmed = key.trim()
    val role = resolveButtonGlyphRole(trimmed, generation)
    val isFaceButton = role == ButtonGlyphRole.CONFIRM ||
        role == ButtonGlyphRole.BACK ||
        role == ButtonGlyphRole.FAVORITE ||
        role == ButtonGlyphRole.SEARCH

    return when (generation) {
        ButtonGlyphGeneration.XBOX_ORIGINAL -> {
            val jewelColor = when (role) {
                ButtonGlyphRole.CONFIRM -> XboxOgGreen
                ButtonGlyphRole.BACK -> XboxOgRed
                ButtonGlyphRole.FAVORITE -> XboxOgBlue
                ButtonGlyphRole.SEARCH -> XboxOgYellow
                ButtonGlyphRole.BUMPER,
                ButtonGlyphRole.TRIGGER,
                ButtonGlyphRole.SELECT,
                ButtonGlyphRole.START -> if (highlighted) fallbackAccent else XboxSlate
                ButtonGlyphRole.OTHER -> if (highlighted) fallbackAccent else GenericMuted
            }
            val isBlackBumper = trimmed.equals("BLK", ignoreCase = true)
            val isWhiteBumper = trimmed.equals("WHT", ignoreCase = true)
            val shoulderContainer = when {
                isBlackBumper -> Color(0xFF090B0E)
                isWhiteBumper -> Color(0xFF2B3342)
                else -> Color(0xFF121C16)
            }
            val shoulderBorder = when {
                isWhiteBumper -> Color(0xFFE2E8F0)
                isBlackBumper -> Color(0xFF64748B)
                highlighted -> fallbackAccent.copy(alpha = 0.85f)
                else -> jewelColor.copy(alpha = 0.50f)
            }
            ButtonGlyphVisualSpec(
                role = role,
                accentColor = jewelColor,
                capContainerColor = if (isFaceButton) XboxOgContainer else shoulderContainer,
                capBorderColor = if (isFaceButton) jewelColor.copy(alpha = 0.92f) else shoulderBorder,
                contentColor = if (isWhiteBumper) Color(0xFFF8FAFC) else jewelColor,
                isCircularCap = isFaceButton,
                capShape = if (isFaceButton) ButtonGlyphCapShape.JEWEL_DOME else ButtonGlyphCapShape.CAPSULE,
                secondarySurfaceColor = if (isFaceButton) jewelColor.copy(alpha = 0.24f) else null,
                sheenHighlightColor = if (isFaceButton) Color.White.copy(alpha = 0.28f) else null
            )
        }

        ButtonGlyphGeneration.XBOX_360 -> {
            val brandColor = when (role) {
                ButtonGlyphRole.CONFIRM -> XboxGreen
                ButtonGlyphRole.BACK -> XboxRed
                ButtonGlyphRole.FAVORITE -> Xbox360Blue
                ButtonGlyphRole.SEARCH -> XboxYellow
                ButtonGlyphRole.BUMPER,
                ButtonGlyphRole.TRIGGER,
                ButtonGlyphRole.SELECT,
                ButtonGlyphRole.START -> if (highlighted) fallbackAccent else Color(0xFFE2E8F0)
                ButtonGlyphRole.OTHER -> if (highlighted) fallbackAccent else GenericMuted
            }
            val containerFill = when (role) {
                ButtonGlyphRole.CONFIRM -> Color(0xFF12301C)
                ButtonGlyphRole.BACK -> Color(0xFF381216)
                ButtonGlyphRole.FAVORITE -> Color(0xFF102A3F)
                ButtonGlyphRole.SEARCH -> Color(0xFF33280B)
                else -> Color(0xFF1F2633)
            }
            ButtonGlyphVisualSpec(
                role = role,
                accentColor = brandColor,
                capContainerColor = containerFill,
                capBorderColor = if (isFaceButton) Color(0xFFE2E8F0).copy(alpha = 0.78f) else brandColor.copy(alpha = 0.52f),
                contentColor = brandColor,
                isCircularCap = isFaceButton,
                capShape = if (isFaceButton) ButtonGlyphCapShape.JEWEL_DOME else ButtonGlyphCapShape.CAPSULE,
                secondarySurfaceColor = if (isFaceButton) brandColor.copy(alpha = 0.30f) else null,
                sheenHighlightColor = if (isFaceButton) Color.White.copy(alpha = 0.34f) else null
            )
        }

        ButtonGlyphGeneration.XBOX_SERIES -> {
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
                isCircularCap = isFaceButton,
                capShape = if (isFaceButton) ButtonGlyphCapShape.CIRCLE else ButtonGlyphCapShape.CAPSULE
            )
        }

        ButtonGlyphGeneration.PLAYSTATION_PS1_PS2 -> {
            val brandColor = when (role) {
                ButtonGlyphRole.CONFIRM -> PsClassicBlue
                ButtonGlyphRole.BACK -> PsClassicRed
                ButtonGlyphRole.FAVORITE -> PsClassicPink
                ButtonGlyphRole.SEARCH -> PsClassicGreen
                ButtonGlyphRole.BUMPER,
                ButtonGlyphRole.TRIGGER,
                ButtonGlyphRole.SELECT,
                ButtonGlyphRole.START -> if (highlighted) fallbackAccent else Color(0xFFE2E8F0)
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
                capContainerColor = if (isFaceButton) PsClassicSlateCap else Color(0xFF232834),
                capBorderColor = if (isFaceButton) PsClassicRim else brandColor.copy(alpha = 0.48f),
                contentColor = brandColor,
                isCircularCap = isFaceButton,
                capShape = if (isFaceButton) ButtonGlyphCapShape.CIRCLE else ButtonGlyphCapShape.CAPSULE,
                psSymbol = psSymbol
            )
        }

        ButtonGlyphGeneration.PLAYSTATION_PS3_PS4 -> {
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
                capShape = if (isFaceButton) ButtonGlyphCapShape.JEWEL_DOME else ButtonGlyphCapShape.CAPSULE,
                secondarySurfaceColor = if (isFaceButton) brandColor.copy(alpha = 0.14f) else null,
                sheenHighlightColor = if (isFaceButton) Color.White.copy(alpha = 0.24f) else null,
                psSymbol = psSymbol
            )
        }

        ButtonGlyphGeneration.PLAYSTATION_PS5 -> {
            val tint = if (highlighted) fallbackAccent else if (isFaceButton) Ps5CrystalWhite else Color(0xFFCBD5E1)
            val psSymbol = when (role) {
                ButtonGlyphRole.CONFIRM -> PlayStationSymbol.CROSS
                ButtonGlyphRole.BACK -> PlayStationSymbol.CIRCLE
                ButtonGlyphRole.FAVORITE -> PlayStationSymbol.SQUARE
                ButtonGlyphRole.SEARCH -> PlayStationSymbol.TRIANGLE
                else -> null
            }
            ButtonGlyphVisualSpec(
                role = role,
                accentColor = tint,
                capContainerColor = if (isFaceButton) Ps5FrostedCap else Color(0xFF192130),
                capBorderColor = if (highlighted) fallbackAccent else Ps5CrystalRim,
                contentColor = tint,
                isCircularCap = isFaceButton,
                capShape = if (isFaceButton) ButtonGlyphCapShape.FROSTED_CIRCLE else ButtonGlyphCapShape.CAPSULE,
                secondarySurfaceColor = Color.White.copy(alpha = 0.12f),
                sheenHighlightColor = Color.White.copy(alpha = 0.22f),
                psSymbol = psSymbol
            )
        }

        ButtonGlyphGeneration.NINTENDO_NES -> {
            val isPrimaryNesCap = role == ButtonGlyphRole.CONFIRM || role == ButtonGlyphRole.BACK
            val accentTint = when {
                isPrimaryNesCap -> NesCrimson
                highlighted -> fallbackAccent
                else -> Color(0xFFE5E7EB)
            }
            ButtonGlyphVisualSpec(
                role = role,
                accentColor = accentTint,
                capContainerColor = if (isPrimaryNesCap) NesFrameFill else Color(0xFF1C2029),
                capBorderColor = if (isPrimaryNesCap) NesBezelSilver else if (highlighted) fallbackAccent else Color(0xFF6B7280),
                contentColor = if (isPrimaryNesCap) Color.White else accentTint,
                isCircularCap = false,
                capShape = if (isPrimaryNesCap) ButtonGlyphCapShape.BEVEL_NES_FRAME else ButtonGlyphCapShape.CAPSULE,
                secondarySurfaceColor = if (isPrimaryNesCap) NesCrimson else null
            )
        }

        ButtonGlyphGeneration.NINTENDO_SNES_JP -> {
            val sfcColor = when (role) {
                ButtonGlyphRole.CONFIRM -> SfcGreen
                ButtonGlyphRole.BACK -> SfcRed
                ButtonGlyphRole.FAVORITE -> SfcBlue
                ButtonGlyphRole.SEARCH -> SfcYellow
                ButtonGlyphRole.BUMPER,
                ButtonGlyphRole.TRIGGER,
                ButtonGlyphRole.SELECT,
                ButtonGlyphRole.START -> if (highlighted) fallbackAccent else Color(0xFFE2E8F0)
                ButtonGlyphRole.OTHER -> if (highlighted) fallbackAccent else GenericMuted
            }
            ButtonGlyphVisualSpec(
                role = role,
                accentColor = sfcColor,
                capContainerColor = if (isFaceButton) Color(0xFF1C212B) else Color(0xFF282F3D),
                capBorderColor = if (isFaceButton) sfcColor.copy(alpha = 0.90f) else if (highlighted) fallbackAccent else Color(0xFF94A3B8),
                contentColor = sfcColor,
                isCircularCap = isFaceButton,
                capShape = if (isFaceButton) ButtonGlyphCapShape.CIRCLE else ButtonGlyphCapShape.CAPSULE
            )
        }

        ButtonGlyphGeneration.NINTENDO_SNES_US -> {
            val isDeepViolet = role == ButtonGlyphRole.CONFIRM || role == ButtonGlyphRole.BACK
            val isConcaveLilac = role == ButtonGlyphRole.FAVORITE || role == ButtonGlyphRole.SEARCH
            val contentTint = when {
                isDeepViolet -> Color(0xFFF5F3FF)
                isConcaveLilac -> Color(0xFFEDE9FE)
                highlighted -> fallbackAccent
                else -> Color(0xFFD1D5DB)
            }
            ButtonGlyphVisualSpec(
                role = role,
                accentColor = when {
                    isDeepViolet -> SnesUsDeepViolet
                    isConcaveLilac -> SnesUsConcaveRim
                    else -> contentTint
                },
                capContainerColor = when {
                    isDeepViolet -> SnesUsDeepViolet
                    isConcaveLilac -> SnesUsConcaveLilac
                    else -> Color(0xFF2B3140)
                },
                capBorderColor = when {
                    isDeepViolet -> SnesUsDeepRim
                    isConcaveLilac -> SnesUsConcaveRim
                    highlighted -> fallbackAccent
                    else -> Color(0xFF94A3B8)
                },
                contentColor = contentTint,
                isCircularCap = isFaceButton,
                capShape = if (isFaceButton) ButtonGlyphCapShape.CIRCLE else ButtonGlyphCapShape.CAPSULE,
                secondarySurfaceColor = if (isConcaveLilac) Color(0xFF1E1633).copy(alpha = 0.45f) else null
            )
        }

        ButtonGlyphGeneration.NINTENDO_N64 -> {
            val n64Color = when (role) {
                ButtonGlyphRole.CONFIRM -> N64Cobalt
                ButtonGlyphRole.BACK -> N64Forest
                ButtonGlyphRole.FAVORITE,
                ButtonGlyphRole.SEARCH -> N64Gold
                ButtonGlyphRole.START -> N64Crimson
                ButtonGlyphRole.BUMPER,
                ButtonGlyphRole.TRIGGER,
                ButtonGlyphRole.SELECT -> if (highlighted) fallbackAccent else Color(0xFFE2E8F0)
                ButtonGlyphRole.OTHER -> if (highlighted) fallbackAccent else GenericMuted
            }
            val isStart = role == ButtonGlyphRole.START
            val container = when (role) {
                ButtonGlyphRole.CONFIRM -> Color(0xFF102447)
                ButtonGlyphRole.BACK -> Color(0xFF0E2C1B)
                ButtonGlyphRole.FAVORITE,
                ButtonGlyphRole.SEARCH -> Color(0xFF2B2308)
                ButtonGlyphRole.START -> Color(0xFF331116)
                else -> Color(0xFF252C38)
            }
            ButtonGlyphVisualSpec(
                role = role,
                accentColor = n64Color,
                capContainerColor = container,
                capBorderColor = if (isFaceButton || isStart) n64Color.copy(alpha = 0.90f) else if (highlighted) fallbackAccent else Color(0xFF94A3B8),
                contentColor = n64Color,
                isCircularCap = isFaceButton || isStart,
                capShape = if (isFaceButton || isStart) ButtonGlyphCapShape.CIRCLE else ButtonGlyphCapShape.CAPSULE
            )
        }

        ButtonGlyphGeneration.NINTENDO_GAMECUBE -> {
            val isZ = trimmed.equals("Z", ignoreCase = true) || trimmed.equals("ZL/Z", ignoreCase = true)
            val gcShape = when (role) {
                ButtonGlyphRole.CONFIRM,
                ButtonGlyphRole.BACK -> ButtonGlyphCapShape.CIRCLE
                ButtonGlyphRole.FAVORITE -> ButtonGlyphCapShape.KIDNEY_HORIZONTAL
                ButtonGlyphRole.SEARCH -> ButtonGlyphCapShape.KIDNEY_VERTICAL
                else -> ButtonGlyphCapShape.CAPSULE
            }
            val gcAccent = when (role) {
                ButtonGlyphRole.CONFIRM -> GcEmerald
                ButtonGlyphRole.BACK -> GcRuby
                ButtonGlyphRole.FAVORITE,
                ButtonGlyphRole.SEARCH -> GcKidneyRim
                ButtonGlyphRole.TRIGGER -> if (isZ) GcIndigoZ else if (highlighted) fallbackAccent else GcKidneyRim
                else -> if (highlighted) fallbackAccent else Color(0xFFE2E8F0)
            }
            val gcContainer = when (role) {
                ButtonGlyphRole.CONFIRM -> Color(0xFF0C2A1E)
                ButtonGlyphRole.BACK -> Color(0xFF2F1116)
                ButtonGlyphRole.FAVORITE,
                ButtonGlyphRole.SEARCH -> GcKidneyFill
                ButtonGlyphRole.TRIGGER -> if (isZ) Color(0xFF26174B) else Color(0xFF262D3B)
                else -> Color(0xFF252B37)
            }
            val gcBorder = when (role) {
                ButtonGlyphRole.CONFIRM -> GcEmerald
                ButtonGlyphRole.BACK -> GcRuby
                ButtonGlyphRole.FAVORITE,
                ButtonGlyphRole.SEARCH -> GcKidneyRim
                ButtonGlyphRole.TRIGGER -> if (isZ) GcIndigoRim else if (highlighted) fallbackAccent else Color(0xFF94A3B8)
                else -> if (highlighted) fallbackAccent else Color(0xFF94A3B8)
            }
            ButtonGlyphVisualSpec(
                role = role,
                accentColor = gcAccent,
                capContainerColor = gcContainer,
                capBorderColor = gcBorder,
                contentColor = when {
                    role == ButtonGlyphRole.FAVORITE || role == ButtonGlyphRole.SEARCH -> Color(0xFFF8FAFC)
                    isZ -> GcIndigoRim
                    else -> gcAccent
                },
                isCircularCap = gcShape == ButtonGlyphCapShape.CIRCLE,
                capShape = gcShape
            )
        }

        ButtonGlyphGeneration.NINTENDO_WII -> {
            val isCircular = isFaceButton || role == ButtonGlyphRole.SELECT || role == ButtonGlyphRole.START
            val labelTint = if (isFaceButton) WiiPearl else if (highlighted) fallbackAccent else WiiPearl
            val borderTint = if (isFaceButton) WiiCyan else if (highlighted) fallbackAccent else WiiCyan.copy(alpha = 0.65f)
            ButtonGlyphVisualSpec(
                role = role,
                accentColor = WiiCyan,
                capContainerColor = WiiContainer,
                capBorderColor = borderTint,
                contentColor = labelTint,
                isCircularCap = isCircular,
                capShape = if (isCircular) ButtonGlyphCapShape.FROSTED_CIRCLE else ButtonGlyphCapShape.CAPSULE,
                secondarySurfaceColor = WiiCyan.copy(alpha = 0.14f),
                sheenHighlightColor = Color.White.copy(alpha = 0.24f)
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
            val tint = if (highlighted) fallbackAccent else if (isFaceButton) GenericText else GenericMuted
            ButtonGlyphVisualSpec(
                role = role,
                accentColor = tint,
                capContainerColor = GenericCap,
                capBorderColor = if (highlighted) fallbackAccent.copy(alpha = 0.80f) else GenericBorder,
                contentColor = tint,
                isCircularCap = false,
                capShape = ButtonGlyphCapShape.CAPSULE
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
            GamepadAction.UP -> {
                coordinator.moveFocusedSettingsCategoryGrid(deltaRow = -1, deltaCol = 0)
                true
            }
            GamepadAction.DOWN -> {
                coordinator.moveFocusedSettingsCategoryGrid(deltaRow = 1, deltaCol = 0)
                true
            }
            GamepadAction.LEFT -> {
                coordinator.moveFocusedSettingsCategoryGrid(deltaRow = 0, deltaCol = -1)
                true
            }
            GamepadAction.RIGHT -> {
                coordinator.moveFocusedSettingsCategoryGrid(deltaRow = 0, deltaCol = 1)
                true
            }
            GamepadAction.CONFIRM -> {
                coordinator.enterSettingsDetailFocus()
                true
            }
            GamepadAction.BACK -> true
            else -> false
        }

        coord.selectedSettingsSubcategory != null -> {
            val isGrid = coord.selectedSettingsSubcategory == SettingsSubcategory.MANAGE_ALL_EMULATORS ||
                coord.settingsGridPositions != null
            val gridColumns = if (coord.selectedSettingsSubcategory == SettingsSubcategory.MANAGE_ALL_EMULATORS) 2 else 2
            val isTwoColumnGrid = coord.settingsGridPositions?.values?.any { it.second > 0 } == true ||
                coord.selectedSettingsSubcategory == SettingsSubcategory.MANAGE_ALL_EMULATORS
            val focusedKind = coord.focusedSettingsItemMeta?.kind

            if (coord.isAdjustingSettingsControl) {
                when (action) {
                    GamepadAction.LEFT,
                    GamepadAction.PREV_PLATFORM -> {
                        coordinator.stepFocusedSettingsItem(-1)
                        true
                    }
                    GamepadAction.RIGHT,
                    GamepadAction.NEXT_PLATFORM -> {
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
                        coordinator.moveSettingsGridFocus(0, -1, columns = gridColumns)
                        true
                    }
                    GamepadAction.RIGHT -> {
                        coordinator.moveSettingsGridFocus(0, 1, columns = gridColumns)
                        true
                    }
                    GamepadAction.CONFIRM -> {
                        if (isTwoColumnGrid && focusedKind == com.infinityfe.app.display.SettingsControlKind.STEPPER) {
                            coordinator.setAdjustingSettingsControl(true)
                        } else {
                            coordinator.activateFocusedSettingsItem()
                        }
                        true
                    }
                    GamepadAction.FAVORITE -> {
                        coordinator.secondaryFocusedSettingsItem()
                        true
                    }
                    GamepadAction.PREV_PLATFORM -> {
                        if (coord.isKidsStatsPageOpen) {
                            if (coordinator.stepKidsStatsTabClamped(-1) == ClampedStepOutcome.AT_BOUNDARY) {
                                ControllerFeedback.markBoundaryBump()
                            }
                            true
                        } else if (coord.selectedSettingsSubcategory == SettingsSubcategory.CHILD_AND_GUEST_MODE) {
                            if (coordinator.stepSelectedChildSettingsTabClamped(-1) == ClampedStepOutcome.AT_BOUNDARY) {
                                ControllerFeedback.markBoundaryBump()
                            }
                            true
                        } else if (coord.selectedSettingsSubcategory.supportsScopeJump) {
                            coordinator.jumpSettingsDetail(-1)
                            true
                        } else if (focusedKind == com.infinityfe.app.display.SettingsControlKind.STEPPER) {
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
                        } else if (coord.selectedSettingsSubcategory == SettingsSubcategory.CHILD_AND_GUEST_MODE) {
                            if (coordinator.stepSelectedChildSettingsTabClamped(1) == ClampedStepOutcome.AT_BOUNDARY) {
                                ControllerFeedback.markBoundaryBump()
                            }
                            true
                        } else if (coord.selectedSettingsSubcategory.supportsScopeJump) {
                            coordinator.jumpSettingsDetail(1)
                            true
                        } else if (focusedKind == com.infinityfe.app.display.SettingsControlKind.STEPPER) {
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
                        if (coord.isKidsStatsPageOpen) {
                            if (coordinator.stepKidsStatsTabClamped(-1) == ClampedStepOutcome.AT_BOUNDARY) {
                                ControllerFeedback.markBoundaryBump()
                            }
                            true
                        } else if (coord.selectedSettingsSubcategory == SettingsSubcategory.CHILD_AND_GUEST_MODE) {
                            if (coordinator.stepSelectedChildSettingsTabClamped(-1) == ClampedStepOutcome.AT_BOUNDARY) {
                                ControllerFeedback.markBoundaryBump()
                            }
                            true
                        } else if (coord.selectedSettingsSubcategory.supportsScopeJump) {
                            coordinator.jumpSettingsDetail(-1)
                            true
                        } else if (focusedKind == com.infinityfe.app.display.SettingsControlKind.STEPPER) {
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
                        } else if (coord.selectedSettingsSubcategory == SettingsSubcategory.CHILD_AND_GUEST_MODE) {
                            if (coordinator.stepSelectedChildSettingsTabClamped(1) == ClampedStepOutcome.AT_BOUNDARY) {
                                ControllerFeedback.markBoundaryBump()
                            }
                            true
                        } else if (coord.selectedSettingsSubcategory.supportsScopeJump) {
                            coordinator.jumpSettingsDetail(1)
                            true
                        } else if (focusedKind == com.infinityfe.app.display.SettingsControlKind.STEPPER) {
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

        else -> {
            val gridColumns = coord.settingsCategoryGridColumns.coerceAtLeast(1)
            when (action) {
                GamepadAction.UP -> {
                    coordinator.moveSettingsGridFocus(deltaRow = -1, deltaCol = 0, columns = gridColumns)
                    true
                }
                GamepadAction.DOWN -> {
                    coordinator.moveSettingsGridFocus(deltaRow = 1, deltaCol = 0, columns = gridColumns)
                    true
                }
                GamepadAction.LEFT -> {
                    coordinator.moveSettingsGridFocus(deltaRow = 0, deltaCol = -1, columns = gridColumns)
                    true
                }
                GamepadAction.RIGHT -> {
                    coordinator.moveSettingsGridFocus(deltaRow = 0, deltaCol = 1, columns = gridColumns)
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
                GamepadAction.BACK -> {
                    coordinator.navigateSettingsBack()
                    true
                }
                else -> false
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
    }

    private var lastAction: GamepadAction? = null
    private var lastTriggerMs: Long = 0L
    private var repeatStep: Int = 0

    fun activeDirectionAction(): GamepadAction? = lastAction

    fun resetDirectionHold() {
        lastAction = null
        repeatStep = 0
    }

    fun resetTriggers() {
        triggerGate.reset()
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
        val triggerAction = triggerGate.onAnalogAxes(
            leftTrigger = leftTrigger,
            rightTrigger = rightTrigger,
            nowMs = nowMs
        )
        if (triggerAction != null) {
            return triggerAction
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

enum class ButtonSelectReleaseOutcome {
    NONE,
    SHORT_PRESS_APP_DRAWER,
    SWAPPED_ALREADY
}

class ControllerButtonSelectHoldTracker(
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

    fun onUp(): ButtonSelectReleaseOutcome {
        if (pressedAtMs == null) return ButtonSelectReleaseOutcome.NONE
        val outcome = if (swapTriggered) {
            ButtonSelectReleaseOutcome.SWAPPED_ALREADY
        } else {
            ButtonSelectReleaseOutcome.SHORT_PRESS_APP_DRAWER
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

object ControllerFeedback {
    private const val STEP_FEEDBACK_MIN_INTERVAL_MS = 46L
    private const val BOUNDARY_BUMP_MIN_INTERVAL_MS = 115L
    private var lastStepFeedbackMs = 0L
    private var lastBoundaryBumpMs = 0L

    @Volatile
    private var pendingBoundaryBump: Boolean = false

    fun markBoundaryBump() {
        pendingBoundaryBump = true
    }

    fun consumeBoundaryBump(): Boolean {
        val wasPending = pendingBoundaryBump
        pendingBoundaryBump = false
        return wasPending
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
        val vibrated = runCatching {
            val vibrator = resolveVibrator(view.context)
            if (vibrator != null && vibrator.hasVibrator() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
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
        if (consumeBoundaryBump()) {
            dispatchBoundaryBump(
                view = view,
                hapticsEnabled = hapticsEnabled,
                audioTickEnabled = audioTickEnabled,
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
        if (hapticsEnabled && hapticStrength > 0.01f && view != null) {
            val isConfirmLike = action == GamepadAction.CONFIRM ||
                action == GamepadAction.BACK ||
                action == GamepadAction.FAVORITE ||
                action == GamepadAction.SEARCH ||
                action == GamepadAction.CYCLE_SORT ||
                action == GamepadAction.SWAP_SCREENS
            val constant = if (isConfirmLike) HapticFeedbackConstants.CONTEXT_CLICK else HapticFeedbackConstants.CLOCK_TICK
            val duration = if (isConfirmLike) 18L else 11L
            performScaledHaptic(
                view = view,
                durationMs = duration,
                strength = if (isConfirmLike) hapticStrength else hapticStrength * 0.72f,
                fallbackConstant = constant
            )
        }
        if (audioTickEnabled) {
            com.infinityfe.app.audio.InfinityAudioBridge.playGamepadAction(action)
        }
    }
}
