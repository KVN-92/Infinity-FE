package com.infinityfe.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp as lerpFloat
import androidx.compose.ui.zIndex
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors

/**
 * Hardware Controller Focus Engine shell for interactive Console OS items.
 * - Explicit FocusRequester + onFocusChanged state per item
 * - Smooth render-layer spring animation scaling focused items to 1.06f (or custom scale)
 * - 2.dp luminous accent border with radial halo drawn purely in graphics/draw phases
 * - Automatic BringIntoViewRequester centering when focus activates
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConsoleFocusItem(
    focusKey: Any,
    isSelected: Boolean,
    isControllerMode: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    focusedScale: Float = 1.06f,
    containerColor: Color = InfinityColors.ObsidianContainer,
    focusedContainerColor: Color = InfinityColors.ObsidianElevated,
    canAutoRequestFocus: Boolean = true,
    bringIntoViewOnFocus: Boolean = true,
    onFocused: (() -> Unit)? = null,
    content: @Composable BoxScope.(isFocused: Boolean) -> Unit
) {
    val focusRequester = remember(focusKey) { FocusRequester() }
    val bringIntoViewRequester = remember(focusKey) { BringIntoViewRequester() }
    var composeFocused by remember(focusKey) { mutableStateOf(false) }
    val activeFocus = if (canAutoRequestFocus) (isSelected || composeFocused) else isSelected

    LaunchedEffect(isSelected, isControllerMode, canAutoRequestFocus) {
        if (isControllerMode && isSelected && canAutoRequestFocus) {
            if (bringIntoViewOnFocus) {
                runCatching { bringIntoViewRequester.bringIntoView() }
            }
            runCatching { focusRequester.requestFocus() }
        }
    }

    val scaleState = animateFloatAsState(
        targetValue = if (activeFocus) focusedScale else 1.0f,
        animationSpec = ConsoleMotion.FocusSpring,
        label = "consoleFocusScale"
    )
    val focusProgressState = animateFloatAsState(
        targetValue = if (activeFocus) 1f else 0f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "consoleFocusProgress"
    )

    Box(
        modifier = modifier
            .zIndex(if (activeFocus) 1f else 0f)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .drawBehind {
                val p = focusProgressState.value
                if (p > 0.01f) {
                    val outline = shape.createOutline(size, layoutDirection, this)
                    drawOutline(
                        outline = outline,
                        color = accent.copy(alpha = 0.26f * p),
                        style = Stroke(width = 5.dp.toPx())
                    )
                }
            }
            .then(
                if (bringIntoViewOnFocus) Modifier.bringIntoViewRequester(bringIntoViewRequester)
                else Modifier
            )
            .clip(shape)
            .drawBehind {
                val p = focusProgressState.value.coerceIn(0f, 1f)
                drawRect(color = lerp(containerColor, focusedContainerColor, p))
                if (p > 0.01f) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.24f * p),
                                Color.Transparent
                            )
                        )
                    )
                }
            }
            .drawWithContent {
                drawContent()
                val p = focusProgressState.value.coerceIn(0f, 1f)
                val outline = shape.createOutline(size, layoutDirection, this)
                val borderW = lerpFloat(1.dp.toPx(), 2.dp.toPx(), p)
                val borderColor = lerp(InfinityColors.HairlineBorder, accent, p)
                drawOutline(
                    outline = outline,
                    color = borderColor,
                    style = Stroke(width = borderW)
                )
            }
            .focusRequester(focusRequester)
            .onFocusChanged { state ->
                composeFocused = state.isFocused
                if (state.isFocused && !isSelected) {
                    onFocused?.invoke()
                }
            }
            .focusable()
    ) {
        content(activeFocus)
    }
}
