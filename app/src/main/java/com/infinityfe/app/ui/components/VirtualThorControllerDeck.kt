package com.infinityfe.app.ui.components

import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.InputMode as ComposeInputMode
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.ui.input.ButtonGlyphCapShape
import com.infinityfe.app.ui.input.ButtonGlyphVisualSpec
import com.infinityfe.app.ui.input.GamepadAction
import com.infinityfe.app.ui.input.buttonGlyphVisualSpec
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.LocalButtonGlyphStyle
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

private fun buildVirtualGamepadKeyEvent(
    action: Int,
    keyCode: Int,
    downTimeMs: Long,
    eventTimeMs: Long = SystemClock.uptimeMillis(),
    source: Int = InputDevice.SOURCE_GAMEPAD
): KeyEvent = KeyEvent(
    downTimeMs,
    eventTimeMs,
    action,
    keyCode,
    0,
    0,
    KeyCharacterMap.VIRTUAL_KEYBOARD,
    0,
    0,
    source
)

private fun buildVirtualJoystickMotionEvent(
    stickX: Float,
    stickY: Float,
    downTimeMs: Long,
    eventTimeMs: Long = SystemClock.uptimeMillis()
): MotionEvent {
    val properties = arrayOf(
        MotionEvent.PointerProperties().apply {
            id = 0
            toolType = MotionEvent.TOOL_TYPE_UNKNOWN
        }
    )
    val coords = arrayOf(
        MotionEvent.PointerCoords().apply {
            x = stickX
            y = stickY
            setAxisValue(MotionEvent.AXIS_X, stickX)
            setAxisValue(MotionEvent.AXIS_Y, stickY)
            setAxisValue(MotionEvent.AXIS_HAT_X, 0f)
            setAxisValue(MotionEvent.AXIS_HAT_Y, 0f)
        }
    )
    return MotionEvent.obtain(
        downTimeMs,
        eventTimeMs,
        MotionEvent.ACTION_MOVE,
        1,
        properties,
        coords,
        0,
        0,
        1f,
        1f,
        0,
        0,
        InputDevice.SOURCE_JOYSTICK or InputDevice.SOURCE_GAMEPAD,
        0
    )
}

/**
 * High-contrast, large-target matte Obsidian virtual AYN Thor gamepad deck for portrait phone testing.
 * Handles all touch gestures strictly locally inside each control's pointerInput scope, swallows
 * dead-space touches across the chassis, and dispatches only hardware-equivalent controller
 * KeyEvent / MotionEvent signals to the active FocusScope.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun VirtualThorControllerDeck(
    buttonGlyphStyle: ButtonGlyphStyle,
    swapConfirmBackButtons: Boolean,
    analogDeadzone: Float,
    yHoldProgress: Float,
    isControllerMode: Boolean,
    onDispatchKeyEvent: (KeyEvent) -> Boolean,
    onDispatchMotionEvent: (MotionEvent) -> Boolean,
    onControllerInput: () -> Unit,
    modifier: Modifier = Modifier,
    buttonGlyphGeneration: ButtonGlyphGeneration = if (buttonGlyphStyle == LocalButtonGlyphStyle.current) {
        LocalButtonGlyphGeneration.current
    } else {
        ButtonGlyphGeneration.defaultFor(buttonGlyphStyle)
    }
) {
    val accent = LocalAccentColor.current
    val composeInputModeManager = LocalInputModeManager.current
    val glyphs = buttonGlyphsFor(buttonGlyphGeneration)
    val currentIsControllerMode by rememberUpdatedState(isControllerMode)
    val currentOnDispatchKeyEvent by rememberUpdatedState(onDispatchKeyEvent)
    val currentOnDispatchMotionEvent by rememberUpdatedState(onDispatchMotionEvent)
    val currentOnControllerInput by rememberUpdatedState(onControllerInput)

    val enforceControllerFocusMode = remember(composeInputModeManager) {
        {
            currentOnControllerInput()
            runCatching { composeInputModeManager.requestInputMode(ComposeInputMode.Keyboard) }
            Unit
        }
    }

    val preserveControllerModeIfActive = remember(composeInputModeManager) {
        {
            if (currentIsControllerMode) {
                runCatching { composeInputModeManager.requestInputMode(ComposeInputMode.Keyboard) }
            }
            Unit
        }
    }

    val dispatchKeyDown = remember(composeInputModeManager) {
        { keyCode: Int, downTimeMs: Long, source: Int ->
            enforceControllerFocusMode()
            currentOnDispatchKeyEvent(
                buildVirtualGamepadKeyEvent(
                    action = KeyEvent.ACTION_DOWN,
                    keyCode = keyCode,
                    downTimeMs = downTimeMs,
                    eventTimeMs = downTimeMs,
                    source = source
                )
            )
            Unit
        }
    }

    val dispatchKeyUp = remember {
        { keyCode: Int, downTimeMs: Long, source: Int ->
            currentOnDispatchKeyEvent(
                buildVirtualGamepadKeyEvent(
                    action = KeyEvent.ACTION_UP,
                    keyCode = keyCode,
                    downTimeMs = downTimeMs,
                    eventTimeMs = SystemClock.uptimeMillis(),
                    source = source
                )
            )
            Unit
        }
    }

    var leftStickVector by remember { mutableStateOf(Offset.Zero) }
    var rightStickVector by remember { mutableStateOf(Offset.Zero) }

    val dispatchCombinedStickMotion = remember(composeInputModeManager) {
        { lx: Float, ly: Float, rx: Float, ry: Float, downTimeMs: Long ->
            val combinedX = if (abs(lx) >= abs(rx)) lx else rx
            val combinedY = if (abs(ly) >= abs(ry)) ly else ry
            val event = buildVirtualJoystickMotionEvent(
                stickX = combinedX,
                stickY = combinedY,
                downTimeMs = downTimeMs,
                eventTimeMs = SystemClock.uptimeMillis()
            )
            try {
                currentOnDispatchMotionEvent(event)
            } finally {
                event.recycle()
            }
            Unit
        }
    }

    val eastLabel = if (swapConfirmBackButtons) glyphs.back else glyphs.confirm
    val southLabel = if (swapConfirmBackButtons) glyphs.confirm else glyphs.back

    Box(
        modifier = modifier
            .testTag("virtual_thor_controller_deck")
            .fillMaxWidth()
            .clipToBounds()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        InfinityColors.ObsidianElevated,
                        InfinityColors.ObsidianBase
                    )
                )
            )
            .drawBehind {
                drawLine(
                    color = InfinityColors.HairlineBorderFocus,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .focusProperties { canFocus = false }
    ) {
        // Dead-space chassis barrier: swallows all stray touches around/between controls
        Box(
            modifier = Modifier
                .matchParentSize()
                .focusProperties { canFocus = false }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            var sawDown = false
                            event.changes.forEach { change ->
                                if (change.changedToDownIgnoreConsumed()) {
                                    sawDown = true
                                }
                                change.consume()
                            }
                            if (sawDown) {
                                preserveControllerModeIfActive()
                            }
                        }
                    }
                }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
        // Shoulder triggers + Select/Start strip (strict 52.dp height prevents vertical expansion)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VirtualHoldActionButton(
                label = glyphs.leftTrigger,
                contentDesc = "${glyphs.leftTrigger} Previous Page",
                keyCode = KeyEvent.KEYCODE_BUTTON_L2,
                accent = accent,
                onKeyDown = { code, downMs -> dispatchKeyDown(code, downMs, InputDevice.SOURCE_GAMEPAD) },
                onKeyUp = { code, downMs -> dispatchKeyUp(code, downMs, InputDevice.SOURCE_GAMEPAD) },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("vpad_l2")
            )
            VirtualHoldActionButton(
                label = glyphs.leftBumper,
                contentDesc = "${glyphs.leftBumper} Previous System",
                keyCode = KeyEvent.KEYCODE_BUTTON_L1,
                accent = accent,
                onKeyDown = { code, downMs -> dispatchKeyDown(code, downMs, InputDevice.SOURCE_GAMEPAD) },
                onKeyUp = { code, downMs -> dispatchKeyUp(code, downMs, InputDevice.SOURCE_GAMEPAD) },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("vpad_l1")
            )
            VirtualHoldActionButton(
                label = glyphs.selectShort,
                contentDesc = "${glyphs.select} Apps Drawer, hold 2 seconds to swap screens",
                keyCode = KeyEvent.KEYCODE_BUTTON_SELECT,
                accent = accent,
                holdProgress = yHoldProgress,
                onKeyDown = { code, downMs -> dispatchKeyDown(code, downMs, InputDevice.SOURCE_GAMEPAD) },
                onKeyUp = { code, downMs -> dispatchKeyUp(code, downMs, InputDevice.SOURCE_GAMEPAD) },
                modifier = Modifier
                    .weight(0.92f)
                    .height(52.dp)
                    .testTag("vpad_sel")
            )
            VirtualHoldActionButton(
                label = glyphs.startShort,
                contentDesc = "${glyphs.start} Settings",
                keyCode = KeyEvent.KEYCODE_BUTTON_START,
                accent = accent,
                onKeyDown = { code, downMs -> dispatchKeyDown(code, downMs, InputDevice.SOURCE_GAMEPAD) },
                onKeyUp = { code, downMs -> dispatchKeyUp(code, downMs, InputDevice.SOURCE_GAMEPAD) },
                modifier = Modifier
                    .weight(0.92f)
                    .height(52.dp)
                    .testTag("vpad_start")
            )
            VirtualHoldActionButton(
                label = glyphs.rightBumper,
                contentDesc = "${glyphs.rightBumper} Next System",
                keyCode = KeyEvent.KEYCODE_BUTTON_R1,
                accent = accent,
                onKeyDown = { code, downMs -> dispatchKeyDown(code, downMs, InputDevice.SOURCE_GAMEPAD) },
                onKeyUp = { code, downMs -> dispatchKeyUp(code, downMs, InputDevice.SOURCE_GAMEPAD) },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("vpad_r1")
            )
            VirtualHoldActionButton(
                label = glyphs.rightTrigger,
                contentDesc = "${glyphs.rightTrigger} Next Page",
                keyCode = KeyEvent.KEYCODE_BUTTON_R2,
                accent = accent,
                onKeyDown = { code, downMs -> dispatchKeyDown(code, downMs, InputDevice.SOURCE_GAMEPAD) },
                onKeyUp = { code, downMs -> dispatchKeyUp(code, downMs, InputDevice.SOURCE_GAMEPAD) },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("vpad_r2")
            )
        }

        // Thumb deck: large D-pad (top-left), large ABXY (top-right), twin analog sticks nested bottom-center
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth()
        ) {
            val isTightWidth = maxWidth < 368.dp
            val dpadSize = if (isTightWidth) 132.dp else 142.dp
            val abxySize = if (isTightWidth) 138.dp else 148.dp
            val faceBtnSize = if (isTightWidth) 54.dp else 58.dp
            val stickSize = if (isTightWidth) 66.dp else 72.dp
            val stickGap = if (isTightWidth) 14.dp else 18.dp
            val deckHeight = if (isTightWidth) 168.dp else 178.dp

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(deckHeight)
            ) {
                VirtualDPadCluster(
                    size = dpadSize,
                    accent = accent,
                    onEngageControllerMode = enforceControllerFocusMode,
                    onKeyDown = { code, downMs ->
                        dispatchKeyDown(code, downMs, InputDevice.SOURCE_DPAD or InputDevice.SOURCE_GAMEPAD)
                    },
                    onKeyUp = { code, downMs ->
                        dispatchKeyUp(code, downMs, InputDevice.SOURCE_DPAD or InputDevice.SOURCE_GAMEPAD)
                    },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .testTag("vpad_dpad")
                )

                VirtualAbxyCluster(
                    totalSize = abxySize,
                    buttonSize = faceBtnSize,
                    buttonGlyphStyle = buttonGlyphStyle,
                    buttonGlyphGeneration = buttonGlyphGeneration,
                    northLabel = glyphs.favorite,
                    westLabel = glyphs.details,
                    southLabel = southLabel,
                    eastLabel = eastLabel,
                    eastHighlighted = !swapConfirmBackButtons,
                    southHighlighted = swapConfirmBackButtons,
                    accent = accent,
                    yHoldProgress = yHoldProgress,
                    onKeyDown = { code, downMs -> dispatchKeyDown(code, downMs, InputDevice.SOURCE_GAMEPAD) },
                    onKeyUp = { code, downMs -> dispatchKeyUp(code, downMs, InputDevice.SOURCE_GAMEPAD) },
                    modifier = Modifier.align(Alignment.TopEnd)
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(stickGap, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VirtualAnalogStick(
                        label = "L",
                        size = stickSize,
                        deadzone = analogDeadzone,
                        accent = accent,
                        onEngageControllerMode = enforceControllerFocusMode,
                        onVectorChanged = { x, y, downMs ->
                            leftStickVector = Offset(x, y)
                            dispatchCombinedStickMotion(x, y, rightStickVector.x, rightStickVector.y, downMs)
                        },
                        modifier = Modifier.testTag("vpad_lstick")
                    )
                    VirtualAnalogStick(
                        label = "R",
                        size = stickSize,
                        deadzone = analogDeadzone,
                        accent = accent,
                        onEngageControllerMode = enforceControllerFocusMode,
                        onVectorChanged = { x, y, downMs ->
                            rightStickVector = Offset(x, y)
                            dispatchCombinedStickMotion(leftStickVector.x, leftStickVector.y, x, y, downMs)
                        },
                        modifier = Modifier.testTag("vpad_rstick")
                    )
                }
            }
        }
        }
    }
}

private fun virtualKeycapFill(): Color = InfinityColors.ObsidianContainer

private fun virtualKeycapBorder(): Color = InfinityColors.BrushedSilverMid.copy(alpha = 0.52f)

@Composable
private fun VirtualHoldActionButton(
    label: String,
    contentDesc: String,
    keyCode: Int,
    accent: Color,
    holdProgress: Float = 0f,
    onKeyDown: (Int, Long) -> Unit,
    onKeyUp: (Int, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val currentOnKeyDown by rememberUpdatedState(onKeyDown)
    val currentOnKeyUp by rememberUpdatedState(onKeyUp)
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 750f),
        label = "vpad_shoulder_scale"
    )
    val idleFill = virtualKeycapFill()
    val idleBorder = virtualKeycapBorder()

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (pressed || holdProgress > 0f) accent.copy(alpha = 0.24f) else idleFill,
        border = BorderStroke(
            width = if (pressed || holdProgress > 0f) 1.75.dp else 1.25.dp,
            color = if (pressed || holdProgress > 0f) accent else idleBorder
        ),
        shadowElevation = 0.dp,
        modifier = modifier
            .height(52.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clipToBounds()
            .clip(RoundedCornerShape(12.dp))
            .focusProperties { canFocus = false }
            .semantics {
                role = Role.Button
                contentDescription = contentDesc
            }
            .pointerInput(keyCode) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val pointerId = down.id
                    val downTimeMs = SystemClock.uptimeMillis()
                    pressed = true
                    currentOnKeyDown(keyCode, downTimeMs)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                            val tracked = event.changes.firstOrNull { it.id == pointerId }
                            if (tracked == null || !tracked.pressed) break
                        }
                    } finally {
                        pressed = false
                        currentOnKeyUp(keyCode, downTimeMs)
                    }
                }
            }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = InfinityMonoFont,
                    fontSize = if (label.length >= 4) 11.sp else 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (pressed || holdProgress > 0f) accent else InfinityColors.BrushedSilverLight,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (holdProgress > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(holdProgress.coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(accent)
                )
            }
        }
    }
}

@Composable
private fun VirtualDPadCluster(
    size: Dp,
    accent: Color,
    onEngageControllerMode: () -> Unit,
    onKeyDown: (Int, Long) -> Unit,
    onKeyUp: (Int, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeDirection by remember { mutableStateOf<GamepadAction?>(null) }
    var boxPx by remember { mutableStateOf(Offset.Zero) }
    val currentOnEngageControllerMode by rememberUpdatedState(onEngageControllerMode)
    val currentOnKeyDown by rememberUpdatedState(onKeyDown)
    val currentOnKeyUp by rememberUpdatedState(onKeyUp)
    val dpadFill = virtualKeycapFill()
    val dpadBorder = virtualKeycapBorder()

    fun resolveDirection(pos: Offset): GamepadAction? {
        if (boxPx.x <= 0f || boxPx.y <= 0f) return null
        val cx = boxPx.x / 2f
        val cy = boxPx.y / 2f
        val dx = pos.x - cx
        val dy = pos.y - cy
        if (hypot(dx.toDouble(), dy.toDouble()) < minOf(cx, cy) * 0.14f) {
            return null
        }
        return if (abs(dx) >= abs(dy)) {
            if (dx < 0f) GamepadAction.LEFT else GamepadAction.RIGHT
        } else {
            if (dy < 0f) GamepadAction.UP else GamepadAction.DOWN
        }
    }

    fun directionToKeyCode(dir: GamepadAction?): Int? = when (dir) {
        GamepadAction.UP -> KeyEvent.KEYCODE_DPAD_UP
        GamepadAction.DOWN -> KeyEvent.KEYCODE_DPAD_DOWN
        GamepadAction.LEFT -> KeyEvent.KEYCODE_DPAD_LEFT
        GamepadAction.RIGHT -> KeyEvent.KEYCODE_DPAD_RIGHT
        else -> null
    }

    val armWidth = size * 0.38f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clipToBounds()
            .focusProperties { canFocus = false }
            .onSizeChanged { boxPx = Offset(it.width.toFloat(), it.height.toFloat()) }
            .semantics {
                role = Role.Button
                contentDescription = "Virtual D-Pad"
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val pointerId = down.id
                    currentOnEngageControllerMode()
                    var currentDir = resolveDirection(down.position)
                    var activeKeyCode = directionToKeyCode(currentDir)
                    var activeDownTimeMs = SystemClock.uptimeMillis()
                    activeDirection = currentDir
                    activeKeyCode?.let { code -> currentOnKeyDown(code, activeDownTimeMs) }

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                            val tracked = event.changes.firstOrNull { it.id == pointerId }
                            if (tracked == null || !tracked.pressed) break
                            val nextDir = resolveDirection(tracked.position)
                            if (nextDir != currentDir) {
                                activeKeyCode?.let { prevCode -> currentOnKeyUp(prevCode, activeDownTimeMs) }
                                currentDir = nextDir
                                activeDirection = nextDir
                                activeKeyCode = directionToKeyCode(nextDir)
                                activeDownTimeMs = SystemClock.uptimeMillis()
                                activeKeyCode?.let { nextCode -> currentOnKeyDown(nextCode, activeDownTimeMs) }
                            }
                        }
                    } finally {
                        activeKeyCode?.let { prevCode -> currentOnKeyUp(prevCode, activeDownTimeMs) }
                        activeDirection = null
                    }
                }
            }
    ) {
        // Horizontal bar
        Box(
            modifier = Modifier
                .size(width = size, height = armWidth)
                .clip(RoundedCornerShape(12.dp))
                .background(dpadFill)
                .border(1.5.dp, dpadBorder, RoundedCornerShape(12.dp))
        )
        // Vertical bar
        Box(
            modifier = Modifier
                .size(width = armWidth, height = size)
                .clip(RoundedCornerShape(12.dp))
                .background(dpadFill)
                .border(1.5.dp, dpadBorder, RoundedCornerShape(12.dp))
        )
        // Seamless center fill + subtle concave pivot ring
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(armWidth - 3.dp)
                .background(dpadFill)
        ) {
            Box(
                modifier = Modifier
                    .size(armWidth * 0.44f)
                    .clip(CircleShape)
                    .background(InfinityColors.ObsidianBase)
                    .border(1.dp, dpadBorder.copy(alpha = 0.65f), CircleShape)
            )
        }

        DPadArmCap(
            glyph = "▲",
            pressed = activeDirection == GamepadAction.UP,
            accent = accent,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(width = armWidth, height = size * 0.36f)
        )
        DPadArmCap(
            glyph = "▼",
            pressed = activeDirection == GamepadAction.DOWN,
            accent = accent,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .size(width = armWidth, height = size * 0.36f)
        )
        DPadArmCap(
            glyph = "◀",
            pressed = activeDirection == GamepadAction.LEFT,
            accent = accent,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(width = size * 0.36f, height = armWidth)
        )
        DPadArmCap(
            glyph = "▶",
            pressed = activeDirection == GamepadAction.RIGHT,
            accent = accent,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(width = size * 0.36f, height = armWidth)
        )
    }
}

@Composable
private fun DPadArmCap(
    glyph: String,
    pressed: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (pressed) accent.copy(alpha = 0.24f) else Color.Transparent)
            .then(
                if (pressed) Modifier.border(1.5.dp, accent, RoundedCornerShape(10.dp)) else Modifier
            )
    ) {
        Text(
            text = glyph,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = if (pressed) accent else InfinityColors.BrushedSilverLight
        )
    }
}

@Composable
private fun VirtualAbxyCluster(
    totalSize: Dp,
    buttonSize: Dp,
    buttonGlyphStyle: ButtonGlyphStyle,
    buttonGlyphGeneration: ButtonGlyphGeneration,
    northLabel: String,
    westLabel: String,
    southLabel: String,
    eastLabel: String,
    eastHighlighted: Boolean,
    southHighlighted: Boolean,
    accent: Color,
    yHoldProgress: Float,
    onKeyDown: (Int, Long) -> Unit,
    onKeyUp: (Int, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(totalSize)
            .focusProperties { canFocus = false }
    ) {
        VirtualFaceButton(
            label = northLabel,
            contentDesc = "$northLabel Button",
            keyCode = KeyEvent.KEYCODE_BUTTON_X,
            size = buttonSize,
            buttonGlyphStyle = buttonGlyphStyle,
            buttonGlyphGeneration = buttonGlyphGeneration,
            accent = accent,
            onKeyDown = onKeyDown,
            onKeyUp = onKeyUp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .testTag("vpad_btn_favorite")
        )
        VirtualYHoldButton(
            label = westLabel,
            size = buttonSize,
            buttonGlyphStyle = buttonGlyphStyle,
            buttonGlyphGeneration = buttonGlyphGeneration,
            accent = accent,
            yHoldProgress = 0f,
            onKeyDown = onKeyDown,
            onKeyUp = onKeyUp,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .testTag("vpad_btn_details")
        )
        VirtualFaceButton(
            label = eastLabel,
            contentDesc = "$eastLabel Button",
            keyCode = KeyEvent.KEYCODE_BUTTON_A,
            size = buttonSize,
            buttonGlyphStyle = buttonGlyphStyle,
            buttonGlyphGeneration = buttonGlyphGeneration,
            accent = accent,
            highlighted = eastHighlighted,
            onKeyDown = onKeyDown,
            onKeyUp = onKeyUp,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .testTag("vpad_btn_confirm")
        )
        VirtualFaceButton(
            label = southLabel,
            contentDesc = "$southLabel Button",
            keyCode = KeyEvent.KEYCODE_BUTTON_B,
            size = buttonSize,
            buttonGlyphStyle = buttonGlyphStyle,
            buttonGlyphGeneration = buttonGlyphGeneration,
            accent = accent,
            highlighted = southHighlighted,
            onKeyDown = onKeyDown,
            onKeyUp = onKeyUp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .testTag("vpad_btn_back")
        )
    }
}

private fun virtualFaceButtonShape(capShape: ButtonGlyphCapShape) = when (capShape) {
    ButtonGlyphCapShape.BEVEL_NES_FRAME -> RoundedCornerShape(10.dp)
    ButtonGlyphCapShape.KIDNEY_HORIZONTAL -> RoundedCornerShape(
        topStart = 999.dp,
        topEnd = 999.dp,
        bottomStart = 18.dp,
        bottomEnd = 18.dp
    )
    ButtonGlyphCapShape.KIDNEY_VERTICAL -> RoundedCornerShape(
        topStart = 999.dp,
        bottomStart = 999.dp,
        topEnd = 18.dp,
        bottomEnd = 18.dp
    )
    else -> CircleShape
}

private fun Modifier.virtualFaceCapSurfaceEffect(spec: ButtonGlyphVisualSpec): Modifier = drawBehind {
    when (spec.capShape) {
        ButtonGlyphCapShape.BEVEL_NES_FRAME -> {
            drawCircle(
                color = spec.secondarySurfaceColor ?: spec.accentColor,
                radius = size.minDimension * 0.37f,
                center = Offset(size.width * 0.5f, size.height * 0.5f)
            )
        }
        ButtonGlyphCapShape.JEWEL_DOME -> {
            val radialTint = spec.secondarySurfaceColor ?: spec.accentColor.copy(alpha = 0.28f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(radialTint, Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.52f),
                    radius = size.minDimension * 0.5f
                )
            )
            spec.sheenHighlightColor?.let { sheen ->
                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = listOf(sheen, Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.48f
                    ),
                    radius = size.minDimension * 0.36f,
                    center = Offset(size.width * 0.5f, size.height * 0.30f)
                )
            }
        }
        ButtonGlyphCapShape.FROSTED_CIRCLE -> {
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        spec.sheenHighlightColor ?: Color.White.copy(alpha = 0.20f),
                        Color.Transparent,
                        spec.secondarySurfaceColor ?: Color.White.copy(alpha = 0.08f)
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
            )
        }
        ButtonGlyphCapShape.CIRCLE -> {
            spec.secondarySurfaceColor?.let { dish ->
                drawCircle(
                    color = dish,
                    radius = size.minDimension * 0.34f,
                    center = Offset(size.width * 0.5f, size.height * 0.5f)
                )
            }
        }
        else -> Unit
    }
}

@Composable
private fun VirtualFaceButton(
    label: String,
    contentDesc: String,
    keyCode: Int,
    size: Dp,
    buttonGlyphStyle: ButtonGlyphStyle,
    buttonGlyphGeneration: ButtonGlyphGeneration,
    accent: Color,
    highlighted: Boolean = false,
    onKeyDown: (Int, Long) -> Unit,
    onKeyUp: (Int, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val currentOnKeyDown by rememberUpdatedState(onKeyDown)
    val currentOnKeyUp by rememberUpdatedState(onKeyUp)
    val idleFill = virtualKeycapFill()
    val idleBorder = virtualKeycapBorder()
    val visualSpec = remember(label, buttonGlyphGeneration, accent, highlighted) {
        buttonGlyphVisualSpec(
            key = label,
            generation = buttonGlyphGeneration,
            fallbackAccent = accent,
            highlighted = highlighted
        )
    }
    val isNeutral = buttonGlyphGeneration == ButtonGlyphGeneration.GENERIC_NEUTRAL
    val keycapFill = when {
        isNeutral && pressed -> accent.copy(alpha = 0.38f)
        isNeutral && highlighted -> lerp(idleFill, accent, 0.22f)
        isNeutral -> idleFill
        pressed -> lerp(visualSpec.capContainerColor, visualSpec.accentColor, 0.35f)
        else -> visualSpec.capContainerColor
    }
    val keycapBorder = when {
        isNeutral && pressed -> accent
        isNeutral && highlighted -> accent.copy(alpha = 0.85f)
        isNeutral -> idleBorder
        pressed -> visualSpec.accentColor
        else -> visualSpec.capBorderColor
    }
    val glyphTint = when {
        !isNeutral -> visualSpec.contentColor
        pressed -> accent
        else -> InfinityColors.TextPrimary
    }
    val capShape = remember(visualSpec.capShape) { virtualFaceButtonShape(visualSpec.capShape) }
    val capWidth = when (visualSpec.capShape) {
        ButtonGlyphCapShape.KIDNEY_HORIZONTAL -> size * 1.12f
        ButtonGlyphCapShape.KIDNEY_VERTICAL -> size * 0.84f
        else -> size
    }
    val capHeight = when (visualSpec.capShape) {
        ButtonGlyphCapShape.KIDNEY_HORIZONTAL -> size * 0.84f
        ButtonGlyphCapShape.KIDNEY_VERTICAL -> size * 1.12f
        else -> size
    }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 780f),
        label = "vpad_face_scale"
    )

    Surface(
        shape = capShape,
        color = keycapFill,
        border = BorderStroke(
            width = if (pressed) 2.5.dp else if (highlighted) 2.dp else 1.75.dp,
            color = keycapBorder
        ),
        shadowElevation = 0.dp,
        modifier = modifier
            .width(capWidth)
            .height(capHeight)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clipToBounds()
            .clip(capShape)
            .focusProperties { canFocus = false }
            .semantics {
                role = Role.Button
                contentDescription = contentDesc
            }
            .pointerInput(keyCode) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val pointerId = down.id
                    val downTimeMs = SystemClock.uptimeMillis()
                    pressed = true
                    currentOnKeyDown(keyCode, downTimeMs)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                            val tracked = event.changes.firstOrNull { it.id == pointerId }
                            if (tracked == null || !tracked.pressed) break
                        }
                    } finally {
                        pressed = false
                        currentOnKeyUp(keyCode, downTimeMs)
                    }
                }
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .virtualFaceCapSurfaceEffect(visualSpec)
        ) {
            val psSymbol = visualSpec.psSymbol
            if (psSymbol != null) {
                ButtonGlyphSymbolCanvas(
                    symbol = psSymbol,
                    color = glyphTint,
                    strokeWidthDp = 3.dp,
                    modifier = Modifier.size(size * 0.52f)
                )
            } else {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = InfinityMonoFont,
                    fontSize = if (label.length >= 2) 15.sp else 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = glyphTint,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun VirtualYHoldButton(
    label: String,
    size: Dp,
    buttonGlyphStyle: ButtonGlyphStyle,
    buttonGlyphGeneration: ButtonGlyphGeneration,
    accent: Color,
    yHoldProgress: Float,
    onKeyDown: (Int, Long) -> Unit,
    onKeyUp: (Int, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val currentOnKeyDown by rememberUpdatedState(onKeyDown)
    val currentOnKeyUp by rememberUpdatedState(onKeyUp)
    val idleFill = virtualKeycapFill()
    val idleBorder = lerp(virtualKeycapBorder(), accent, 0.32f)
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 780f),
        label = "vpad_y_hold_scale"
    )

    val visualSpec = remember(label, buttonGlyphGeneration, accent) {
        buttonGlyphVisualSpec(
            key = label,
            generation = buttonGlyphGeneration,
            fallbackAccent = accent,
            highlighted = false
        )
    }
    val isNeutral = buttonGlyphGeneration == ButtonGlyphGeneration.GENERIC_NEUTRAL
    val holdFill = when {
        isNeutral && pressed -> accent.copy(alpha = 0.38f)
        isNeutral -> idleFill
        pressed -> lerp(visualSpec.capContainerColor, visualSpec.accentColor, 0.35f)
        else -> visualSpec.capContainerColor
    }
    val holdBorder = when {
        isNeutral && pressed -> accent
        isNeutral -> idleBorder
        pressed -> visualSpec.accentColor
        else -> visualSpec.capBorderColor
    }
    val holdTint = when {
        !isNeutral -> visualSpec.contentColor
        pressed -> accent
        else -> InfinityColors.TextPrimary
    }
    val capShape = remember(visualSpec.capShape) { virtualFaceButtonShape(visualSpec.capShape) }
    val capWidth = when (visualSpec.capShape) {
        ButtonGlyphCapShape.KIDNEY_HORIZONTAL -> size * 1.12f
        ButtonGlyphCapShape.KIDNEY_VERTICAL -> size * 0.84f
        else -> size
    }
    val capHeight = when (visualSpec.capShape) {
        ButtonGlyphCapShape.KIDNEY_HORIZONTAL -> size * 0.84f
        ButtonGlyphCapShape.KIDNEY_VERTICAL -> size * 1.12f
        else -> size
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .width(capWidth)
            .height(capHeight)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clipToBounds()
            .clip(capShape)
            .focusProperties { canFocus = false }
            .semantics {
                role = Role.Button
                contentDescription = "$label Search Button"
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val pointerId = down.id
                    val downTimeMs = SystemClock.uptimeMillis()
                    pressed = true
                    currentOnKeyDown(KeyEvent.KEYCODE_BUTTON_Y, downTimeMs)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                            val tracked = event.changes.firstOrNull { it.id == pointerId }
                            if (tracked == null || !tracked.pressed) break
                        }
                    } finally {
                        pressed = false
                        currentOnKeyUp(KeyEvent.KEYCODE_BUTTON_Y, downTimeMs)
                    }
                }
            }
    ) {
        Surface(
            shape = capShape,
            color = holdFill,
            border = BorderStroke(
                width = if (pressed) 2.5.dp else 1.75.dp,
                color = holdBorder
            ),
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .virtualFaceCapSurfaceEffect(visualSpec)
            ) {
                val psSymbol = visualSpec.psSymbol
                if (psSymbol != null) {
                    ButtonGlyphSymbolCanvas(
                        symbol = psSymbol,
                        color = holdTint,
                        strokeWidthDp = 3.dp,
                        modifier = Modifier.size(size * 0.52f)
                    )
                } else {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = InfinityMonoFont,
                        fontSize = if (label.length >= 2) 15.sp else 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = holdTint,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        if (yHoldProgress > 0f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = accent,
                    startAngle = -90f,
                    sweepAngle = 360f * yHoldProgress.coerceIn(0f, 1f),
                    useCenter = false,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.5.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun VirtualAnalogStick(
    label: String,
    size: Dp,
    deadzone: Float,
    accent: Color,
    onEngageControllerMode: () -> Unit,
    onVectorChanged: (Float, Float, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var stickX by remember { mutableFloatStateOf(0f) }
    var stickY by remember { mutableFloatStateOf(0f) }
    var touching by remember { mutableStateOf(false) }
    var socketSizePx by remember { mutableStateOf(Offset.Zero) }
    val currentOnEngageControllerMode by rememberUpdatedState(onEngageControllerMode)
    val currentOnVectorChanged by rememberUpdatedState(onVectorChanged)

    fun updateVector(pos: Offset, downTimeMs: Long) {
        val radius = minOf(socketSizePx.x, socketSizePx.y) * 0.36f
        if (radius <= 0f) return
        val cx = socketSizePx.x / 2f
        val cy = socketSizePx.y / 2f
        val dx = pos.x - cx
        val dy = pos.y - cy
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        val clamped = dist.coerceAtMost(radius)
        val scale = if (dist > 0.001f) clamped / (dist * radius) else 0f
        val nextX = (dx * scale).coerceIn(-1f, 1f)
        val nextY = (dy * scale).coerceIn(-1f, 1f)
        stickX = nextX
        stickY = nextY
        currentOnVectorChanged(nextX, nextY, downTimeMs)
    }

    val knobSize = size * 0.52f
    val maxTravelPx = (minOf(socketSizePx.x, socketSizePx.y) * 0.25f).coerceAtLeast(0f)
    val engaged = touching || hypot(stickX.toDouble(), stickY.toDouble()) >= deadzone
    val socketFill = InfinityColors.ObsidianBase
    val rimColor = virtualKeycapBorder()
    val knobFill = InfinityColors.ObsidianElevated

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clipToBounds()
            .clip(CircleShape)
            .focusProperties { canFocus = false }
            .background(socketFill)
            .border(
                width = if (engaged) 1.75.dp else 1.25.dp,
                color = if (engaged) accent else rimColor,
                shape = CircleShape
            )
            .onSizeChanged { socketSizePx = Offset(it.width.toFloat(), it.height.toFloat()) }
            .semantics {
                role = Role.Button
                contentDescription = "Analog Stick $label"
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val pointerId = down.id
                    val downTimeMs = SystemClock.uptimeMillis()
                    touching = true
                    currentOnEngageControllerMode()
                    updateVector(down.position, downTimeMs)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                            val tracked = event.changes.firstOrNull { it.id == pointerId }
                            if (tracked == null || !tracked.pressed) break
                            updateVector(tracked.position, downTimeMs)
                        }
                    } finally {
                        touching = false
                        stickX = 0f
                        stickY = 0f
                        currentOnVectorChanged(0f, 0f, downTimeMs)
                    }
                }
            }
    ) {
        Surface(
            shape = CircleShape,
            color = if (engaged) accent.copy(alpha = 0.24f) else knobFill,
            border = BorderStroke(
                width = 1.75.dp,
                color = if (engaged) accent else InfinityColors.BrushedSilverLight.copy(alpha = 0.68f)
            ),
            shadowElevation = 0.dp,
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (stickX * maxTravelPx).roundToInt(),
                        y = (stickY * maxTravelPx).roundToInt()
                    )
                }
                .size(knobSize)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = InfinityMonoFont,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (engaged) accent else InfinityColors.BrushedSilverLight
                )
            }
        }
    }
}
