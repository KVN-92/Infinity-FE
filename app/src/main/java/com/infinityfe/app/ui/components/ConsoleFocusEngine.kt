package com.infinityfe.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors

/**
 * Hardware Controller Focus Engine shell for interactive Console OS items.
 * - Explicit FocusRequester + onFocusChanged state per item
 * - Snappy Console OS spring animation scaling focused items to 1.06f (or custom scale)
 * - 2.dp luminous accent border with radial halo, zero Android drop-shadow cards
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
    val activeFocus = isSelected || composeFocused

    LaunchedEffect(isSelected, isControllerMode, canAutoRequestFocus) {
        if (isControllerMode && isSelected && canAutoRequestFocus) {
            if (bringIntoViewOnFocus) {
                runCatching { bringIntoViewRequester.bringIntoView() }
            }
            runCatching { focusRequester.requestFocus() }
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (activeFocus) focusedScale else 1.0f,
        animationSpec = ConsoleMotion.FocusSpring,
        label = "consoleFocusScale"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (activeFocus) 2.dp else 1.dp,
        animationSpec = ConsoleMotion.MicroDpSpec,
        label = "consoleFocusBorderW"
    )
    val borderColor by animateColorAsState(
        targetValue = if (activeFocus) accent else InfinityColors.HairlineBorder,
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "consoleFocusBorderC"
    )
    val bgColor by animateColorAsState(
        targetValue = if (activeFocus) focusedContainerColor else containerColor,
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "consoleFocusBg"
    )

    Box(
        modifier = modifier
            .zIndex(if (activeFocus) 1f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawBehind {
                if (activeFocus) {
                    val outline = shape.createOutline(size, layoutDirection, this)
                    drawOutline(
                        outline = outline,
                        color = accent.copy(alpha = 0.26f),
                        style = Stroke(width = 5.dp.toPx())
                    )
                }
            }
            .then(
                if (bringIntoViewOnFocus) Modifier.bringIntoViewRequester(bringIntoViewRequester)
                else Modifier
            )
            .clip(shape)
            .background(bgColor)
            .then(
                if (activeFocus) {
                    Modifier.background(
                        Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.24f),
                                Color.Transparent
                            )
                        )
                    )
                } else {
                    Modifier
                }
            )
            .border(BorderStroke(borderWidth, borderColor), shape)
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
