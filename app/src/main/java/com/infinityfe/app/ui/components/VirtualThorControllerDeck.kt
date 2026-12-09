package com.infinityfe.app.ui.components

import android.os.SystemClock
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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.ui.input.AnalogStickRepeater
import com.infinityfe.app.ui.input.ButtonGlyphCapShape
import com.infinityfe.app.ui.input.ButtonGlyphVisualSpec
import com.infinityfe.app.ui.input.ButtonYReleaseOutcome
import com.infinityfe.app.ui.input.ControllerButtonYHoldTracker
import com.infinityfe.app.ui.input.ControllerFeedback
import com.infinityfe.app.ui.input.GamepadAction
import com.infinityfe.app.ui.input.ProgressiveRepeatCurve
import com.infinityfe.app.ui.input.buttonGlyphVisualSpec
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.LocalButtonGlyphStyle
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * High-contrast, large-target matte Obsidian virtual AYN Thor gamepad deck for portrait phone testing.
 * Routes all presses and twin analog stick vectors directly through the hardware controller pipeline.
 */
@Composable
fun VirtualThorControllerDeck(
    buttonGlyphStyle: ButtonGlyphStyle,
    swapConfirmBackButtons: Boolean,
    analogDeadzone: Float,
    hapticFeedbackEnabled: Boolean,
    yHoldProgress: Float,
    onAction: (GamepadAction) -> Boolean,
    onSwapScreens: () -> Unit,
    onYHoldProgress: (Float) -> Unit,
    onControllerInput: () -> Unit,
    modifier: Modifier = Modifier,
    buttonGlyphGeneration: ButtonGlyphGeneration = if (buttonGlyphStyle == LocalButtonGlyphStyle.current) {
        LocalButtonGlyphGeneration.current
    } else {
        ButtonGlyphGeneration.defaultFor(buttonGlyphStyle)
    }
) {
    val accent = LocalAccentColor.current
    val view = LocalView.current
    val glyphs = buttonGlyphsFor(buttonGlyphGeneration)
    val currentHaptics by rememberUpdatedState(hapticFeedbackEnabled)
    val currentOnAction by rememberUpdatedState(onAction)
    val currentOnSwapScreens by rememberUpdatedState(onSwapScreens)
    val currentOnYHoldProgress by rememberUpdatedState(onYHoldProgress)
    val currentOnControllerInput by rememberUpdatedState(onControllerInput)

    val dispatchVirtualAction = remember(view) {
        { action: GamepadAction ->
            currentOnControllerInput()
            val handled = currentOnAction(action)
            if (handled) {
                ControllerFeedback.dispatch(
                    view = view,
                    action = action,
                    hapticsEnabled = currentHaptics,
                    audioTickEnabled = true
                )
            }
            Unit
        }
    }

    val eastAction = if (swapConfirmBackButtons) GamepadAction.BACK else GamepadAction.CONFIRM
    val southAction = if (swapConfirmBackButtons) GamepadAction.CONFIRM else GamepadAction.BACK
    val eastLabel = if (swapConfirmBackButtons) glyphs.back else glyphs.confirm
    val southLabel = if (swapConfirmBackButtons) glyphs.confirm else glyphs.back

    Column(
        modifier = modifier
            .testTag("virtual_thor_controller_deck")
            .fillMaxWidth()
            .background(InfinityColors.ObsidianBase)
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
                repeatable = false,
                accent = accent,
                onTrigger = { dispatchVirtualAction(GamepadAction.PREV_SECTION) },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("vpad_l2")
            )
            VirtualHoldActionButton(
                label = glyphs.leftBumper,
                contentDesc = "${glyphs.leftBumper} Previous System",
                repeatable = true,
                accent = accent,
                onTrigger = { dispatchVirtualAction(GamepadAction.PREV_PLATFORM) },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("vpad_l1")
            )
            VirtualHoldActionButton(
                label = glyphs.selectShort,
                contentDesc = "${glyphs.select} Apps Drawer",
                repeatable = false,
                accent = accent,
                onTrigger = { dispatchVirtualAction(GamepadAction.TOGGLE_APP_DRAWER) },
                modifier = Modifier
                    .weight(0.92f)
                    .height(52.dp)
                    .testTag("vpad_sel")
            )
            VirtualHoldActionButton(
                label = glyphs.startShort,
                contentDesc = "${glyphs.start} Settings",
                repeatable = false,
                accent = accent,
                onTrigger = { dispatchVirtualAction(GamepadAction.SETTINGS) },
                modifier = Modifier
                    .weight(0.92f)
                    .height(52.dp)
                    .testTag("vpad_start")
            )
            VirtualHoldActionButton(
                label = glyphs.rightBumper,
                contentDesc = "${glyphs.rightBumper} Next System",
                repeatable = true,
                accent = accent,
                onTrigger = { dispatchVirtualAction(GamepadAction.NEXT_PLATFORM) },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("vpad_r1")
            )
            VirtualHoldActionButton(
                label = glyphs.rightTrigger,
                contentDesc = "${glyphs.rightTrigger} Next Page",
                repeatable = false,
                accent = accent,
                onTrigger = { dispatchVirtualAction(GamepadAction.NEXT_SECTION) },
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
                    onDirection = { dirAction -> dispatchVirtualAction(dirAction) },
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
                    onNorthPress = { dispatchVirtualAction(GamepadAction.FAVORITE) },
                    onSouthPress = { dispatchVirtualAction(southAction) },
                    onEastPress = { dispatchVirtualAction(eastAction) },
                    onWestShortPress = { dispatchVirtualAction(GamepadAction.SEARCH) },
                    onWestSwapTriggered = {
                        currentOnControllerInput()
                        currentOnSwapScreens()
                        ControllerFeedback.dispatch(
                            view = view,
                            action = GamepadAction.SWAP_SCREENS,
                            hapticsEnabled = currentHaptics,
                            audioTickEnabled = true
                        )
                    },
                    onWestHoldProgress = { progress ->
                        if (progress > 0f) currentOnControllerInput()
                        currentOnYHoldProgress(progress)
                    },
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
                        onAction = { act -> dispatchVirtualAction(act) },
                        modifier = Modifier.testTag("vpad_lstick")
                    )
                    VirtualAnalogStick(
                        label = "R",
                        size = stickSize,
                        deadzone = analogDeadzone,
                        accent = accent,
                        onAction = { act -> dispatchVirtualAction(act) },
                        modifier = Modifier.testTag("vpad_rstick")
                    )
                }
            }
        }
    }
}

private fun virtualKeycapFill(): Color =
    lerp(InfinityColors.SurfaceCard, InfinityColors.TextMuted, 0.22f)

private fun virtualKeycapBorder(): Color =
    lerp(InfinityColors.BorderSubtle, InfinityColors.TextSecondary, 0.45f)

@Composable
private fun VirtualHoldActionButton(
    label: String,
    contentDesc: String,
    repeatable: Boolean,
    accent: Color,
    onTrigger: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val currentOnTrigger by rememberUpdatedState(onTrigger)
    val scope = rememberCoroutineScope()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 750f),
        label = "vpad_shoulder_scale"
    )
    val idleFill = virtualKeycapFill()
    val idleBorder = virtualKeycapBorder()

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (pressed) accent.copy(alpha = 0.36f) else idleFill,
        border = BorderStroke(
            width = if (pressed) 2.25.dp else 1.5.dp,
            color = if (pressed) accent else idleBorder
        ),
        shadowElevation = 0.dp,
        modifier = modifier
            .height(52.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(12.dp))
            .semantics {
                role = Role.Button
                contentDescription = contentDesc
            }
            .pointerInput(repeatable) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    currentOnTrigger()
                    val repeatJob = if (repeatable) {
                        scope.launch {
                            var step = 0
                            while (isActive) {
                                delay(ProgressiveRepeatCurve.delayAfterStep(step))
                                if (!isActive) break
                                currentOnTrigger()
                                step++
                            }
                        }
                    } else null
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.changes.none { it.pressed }) break
                        }
                    } finally {
                        repeatJob?.cancel()
                        pressed = false
                    }
                }
            }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontFamily = InfinityMonoFont,
                fontSize = if (label.length >= 4) 11.sp else 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (pressed) accent else InfinityColors.TextPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun VirtualDPadCluster(
    size: Dp,
    accent: Color,
    onDirection: (GamepadAction) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeDirection by remember { mutableStateOf<GamepadAction?>(null) }
    var boxPx by remember { mutableStateOf(Offset.Zero) }
    val currentOnDirection by rememberUpdatedState(onDirection)
    val scope = rememberCoroutineScope()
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

    val armWidth = size * 0.38f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .onSizeChanged { boxPx = Offset(it.width.toFloat(), it.height.toFloat()) }
            .semantics {
                role = Role.Button
                contentDescription = "Virtual D-Pad"
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var currentDir = resolveDirection(down.position)
                    var step = 0
                    activeDirection = currentDir
                    currentDir?.let(currentOnDirection)

                    var repeatJob = scope.launch {
                        while (isActive) {
                            val dir = activeDirection
                            if (dir == null) {
                                step = 0
                                delay(16L)
                            } else {
                                delay(ProgressiveRepeatCurve.delayAfterStep(step))
                                if (!isActive) break
                                val latest = activeDirection
                                if (latest == dir) {
                                    currentOnDirection(latest)
                                    step++
                                } else {
                                    step = 0
                                }
                            }
                        }
                    }
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val activePointer = event.changes.firstOrNull { it.pressed } ?: break
                            val nextDir = resolveDirection(activePointer.position)
                            if (nextDir != currentDir) {
                                currentDir = nextDir
                                activeDirection = nextDir
                                step = 0
                                repeatJob.cancel()
                                nextDir?.let(currentOnDirection)
                                repeatJob = scope.launch {
                                    var localStep = 0
                                    while (isActive) {
                                        val dir = activeDirection
                                        if (dir == null) {
                                            localStep = 0
                                            delay(16L)
                                        } else {
                                            delay(ProgressiveRepeatCurve.delayAfterStep(localStep))
                                            if (!isActive) break
                                            val latest = activeDirection
                                            if (latest == dir) {
                                                currentOnDirection(latest)
                                                localStep++
                                            } else {
                                                localStep = 0
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } finally {
                        repeatJob.cancel()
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
                .border(1.75.dp, dpadBorder, RoundedCornerShape(12.dp))
        )
        // Vertical bar
        Box(
            modifier = Modifier
                .size(width = armWidth, height = size)
                .clip(RoundedCornerShape(12.dp))
                .background(dpadFill)
                .border(1.75.dp, dpadBorder, RoundedCornerShape(12.dp))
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
                    .background(InfinityColors.ObsidianElevated)
                    .border(1.dp, dpadBorder.copy(alpha = 0.6f), CircleShape)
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
            .background(if (pressed) accent.copy(alpha = 0.34f) else Color.Transparent)
            .then(
                if (pressed) Modifier.border(2.dp, accent, RoundedCornerShape(10.dp)) else Modifier
            )
    ) {
        Text(
            text = glyph,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = if (pressed) accent else InfinityColors.TextPrimary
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
    onNorthPress: () -> Unit,
    onWestShortPress: () -> Unit,
    onWestSwapTriggered: () -> Unit,
    onWestHoldProgress: (Float) -> Unit,
    onSouthPress: () -> Unit,
    onEastPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.size(totalSize)) {
        VirtualFaceButton(
            label = northLabel,
            contentDesc = "$northLabel Button",
            size = buttonSize,
            buttonGlyphStyle = buttonGlyphStyle,
            buttonGlyphGeneration = buttonGlyphGeneration,
            accent = accent,
            onPress = onNorthPress,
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
            yHoldProgress = yHoldProgress,
            onShortPress = onWestShortPress,
            onSwapTriggered = onWestSwapTriggered,
            onHoldProgress = onWestHoldProgress,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .testTag("vpad_btn_details")
        )
        VirtualFaceButton(
            label = eastLabel,
            contentDesc = "$eastLabel Button",
            size = buttonSize,
            buttonGlyphStyle = buttonGlyphStyle,
            buttonGlyphGeneration = buttonGlyphGeneration,
            accent = accent,
            highlighted = eastHighlighted,
            onPress = onEastPress,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .testTag("vpad_btn_confirm")
        )
        VirtualFaceButton(
            label = southLabel,
            contentDesc = "$southLabel Button",
            size = buttonSize,
            buttonGlyphStyle = buttonGlyphStyle,
            buttonGlyphGeneration = buttonGlyphGeneration,
            accent = accent,
            highlighted = southHighlighted,
            onPress = onSouthPress,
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
    size: Dp,
    buttonGlyphStyle: ButtonGlyphStyle,
    buttonGlyphGeneration: ButtonGlyphGeneration,
    accent: Color,
    highlighted: Boolean = false,
    onPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val currentOnPress by rememberUpdatedState(onPress)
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
            .clip(capShape)
            .semantics {
                role = Role.Button
                contentDescription = contentDesc
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    currentOnPress()
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.changes.none { it.pressed }) break
                        }
                    } finally {
                        pressed = false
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
    onShortPress: () -> Unit,
    onSwapTriggered: () -> Unit,
    onHoldProgress: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val yTracker = remember { ControllerButtonYHoldTracker(holdDurationMs = 2000L) }
    val currentOnShortPress by rememberUpdatedState(onShortPress)
    val currentOnSwapTriggered by rememberUpdatedState(onSwapTriggered)
    val currentOnHoldProgress by rememberUpdatedState(onHoldProgress)
    val scope = rememberCoroutineScope()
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
            .clip(capShape)
            .semantics {
                role = Role.Button
                contentDescription = "$label Button, hold 2 seconds to swap screens"
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    yTracker.onDown(SystemClock.uptimeMillis())
                    val holdJob = scope.launch {
                        while (isActive && yTracker.isHolding()) {
                            val now = SystemClock.uptimeMillis()
                            val p = yTracker.progress(now)
                            currentOnHoldProgress(p)
                            if (yTracker.pollSwapReady(now)) {
                                currentOnHoldProgress(0f)
                                currentOnSwapTriggered()
                                break
                            }
                            delay(40L)
                        }
                    }
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.changes.none { it.pressed }) break
                        }
                        holdJob.cancel()
                        currentOnHoldProgress(0f)
                        if (yTracker.onUp() == ButtonYReleaseOutcome.SHORT_PRESS_SEARCH) {
                            currentOnShortPress()
                        }
                    } catch (t: Throwable) {
                        holdJob.cancel()
                        yTracker.cancel()
                        currentOnHoldProgress(0f)
                        throw t
                    } finally {
                        holdJob.cancel()
                        if (yTracker.isHolding()) {
                            yTracker.cancel()
                            currentOnHoldProgress(0f)
                        }
                        pressed = false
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
    onAction: (GamepadAction) -> Unit,
    modifier: Modifier = Modifier
) {
    var stickX by remember { mutableFloatStateOf(0f) }
    var stickY by remember { mutableFloatStateOf(0f) }
    var touching by remember { mutableStateOf(false) }
    var socketSizePx by remember { mutableStateOf(Offset.Zero) }
    val repeater = remember { AnalogStickRepeater(threshold = deadzone) }
    val currentOnAction by rememberUpdatedState(onAction)

    LaunchedEffect(deadzone) {
        repeater.setDeadzone(deadzone)
    }

    LaunchedEffect(touching) {
        if (!touching) {
            repeater.evaluateAxes(0f, 0f, 0f, 0f, nowMs = SystemClock.uptimeMillis())
            return@LaunchedEffect
        }
        while (isActive && touching) {
            val action = repeater.evaluateAxes(
                hatX = 0f,
                hatY = 0f,
                stickX = stickX,
                stickY = stickY,
                nowMs = SystemClock.uptimeMillis()
            )
            if (action != null) {
                currentOnAction(action)
            }
            delay(16L)
        }
    }

    fun updateVector(pos: Offset) {
        val radius = minOf(socketSizePx.x, socketSizePx.y) * 0.36f
        if (radius <= 0f) return
        val cx = socketSizePx.x / 2f
        val cy = socketSizePx.y / 2f
        val dx = pos.x - cx
        val dy = pos.y - cy
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        val clamped = dist.coerceAtMost(radius)
        val scale = if (dist > 0.001f) clamped / (dist * radius) else 0f
        stickX = (dx * scale).coerceIn(-1f, 1f)
        stickY = (dy * scale).coerceIn(-1f, 1f)
    }

    val knobSize = size * 0.52f
    val maxTravelPx = (minOf(socketSizePx.x, socketSizePx.y) * 0.25f).coerceAtLeast(0f)
    val engaged = touching || hypot(stickX.toDouble(), stickY.toDouble()) >= deadzone
    val socketFill = lerp(InfinityColors.ObsidianElevated, InfinityColors.SurfaceCard, 0.65f)
    val rimColor = virtualKeycapBorder()
    val knobFill = lerp(virtualKeycapFill(), InfinityColors.TextSecondary, 0.14f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(socketFill)
            .border(
                width = if (engaged) 2.dp else 1.5.dp,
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
                    touching = true
                    updateVector(down.position)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val active = event.changes.firstOrNull { it.pressed } ?: break
                            updateVector(active.position)
                        }
                    } finally {
                        touching = false
                        stickX = 0f
                        stickY = 0f
                    }
                }
            }
    ) {
        Surface(
            shape = CircleShape,
            color = if (engaged) accent.copy(alpha = 0.34f) else knobFill,
            border = BorderStroke(
                width = 2.dp,
                color = if (engaged) accent else lerp(rimColor, InfinityColors.TextPrimary, 0.22f)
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
                    color = if (engaged) accent else InfinityColors.TextPrimary
                )
            }
        }
    }
}
