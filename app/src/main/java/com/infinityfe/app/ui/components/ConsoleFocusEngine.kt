package com.infinityfe.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp as lerpFloat
import androidx.compose.ui.zIndex
import com.infinityfe.app.audio.InfinityAudioBridge
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.neonAmbientBackdrop

/**
 * Hardware Controller Focus Engine shell for interactive Console OS items.
 * - Explicit FocusRequester + onFocusChanged state per item
 * - Smooth render-layer spring animation scaling focused items to 1.06f (or custom scale)
 * - Neutral dark OLED glass surface with crisp single-color 1.75dp focus border & soft halo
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
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
    shape: Shape = RoundedCornerShape(14.dp),
    focusedScale: Float = 1.06f,
    containerColor: Color? = null,
    containerBottomColor: Color? = null,
    focusedContainerColor: Color? = null,
    focusedContainerBottomColor: Color? = null,
    restingBorderColor: Color? = null,
    restingSecondaryBorderColor: Color? = null,
    restingHaloAlpha: Float = 0f,
    canAutoRequestFocus: Boolean = true,
    hideHighlightInTouchMode: Boolean = canAutoRequestFocus,
    bringIntoViewOnFocus: Boolean = false,
    onFocused: (() -> Unit)? = null,
    content: @Composable BoxScope.(isFocused: Boolean) -> Unit
) {
    val resolvedContainerColor = containerColor ?: InfinityColors.GlassSurfaceTop
    val resolvedContainerBottomColor = containerBottomColor ?: InfinityColors.GlassSurfaceBottom
    val resolvedFocusedContainerColor = focusedContainerColor
        ?: lerp(InfinityColors.GlassSurfaceFocusedTop, accent, 0.11f).copy(alpha = 0.90f)
    val resolvedFocusedContainerBottomColor = focusedContainerBottomColor
        ?: lerp(InfinityColors.GlassSurfaceFocusedBottom, secondaryAccent, 0.07f).copy(alpha = 0.94f)
    val resolvedRestingBorderColor = restingBorderColor ?: InfinityColors.HairlineTopRim
    val resolvedRestingSecondaryBorderColor = restingSecondaryBorderColor ?: InfinityColors.HairlineBottomRim
    val focusManager = LocalFocusManager.current
    val focusRequester = remember(focusKey) { FocusRequester() }
    val bringIntoViewRequester = remember(focusKey) { BringIntoViewRequester() }
    var composeFocused by remember(focusKey) { mutableStateOf(false) }
    val activeFocus = if (!isControllerMode && hideHighlightInTouchMode) false else isSelected

    LaunchedEffect(isControllerMode, composeFocused) {
        if (!isControllerMode && composeFocused && !ActiveTextFieldBoundsRegistry.isAnyEditing) {
            runCatching { focusManager.clearFocus(force = true) }
        }
    }

    LaunchedEffect(isSelected, isControllerMode, canAutoRequestFocus) {
        if (isControllerMode && isSelected && canAutoRequestFocus) {
            withFrameNanos { }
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
                val p = focusProgressState.value.coerceIn(0f, 1f)
                val haloStrength = lerpFloat(restingHaloAlpha, 0.26f, p)
                if (haloStrength > 0.01f) {
                    val outline = shape.createOutline(size, layoutDirection, this)
                    val haloBrush = Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = haloStrength),
                            secondaryAccent.copy(alpha = haloStrength * 0.82f)
                        )
                    )
                    drawOutline(
                        outline = outline,
                        brush = haloBrush,
                        style = Stroke(width = 4.5.dp.toPx())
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
                val topBg = lerp(resolvedContainerColor, resolvedFocusedContainerColor, p)
                val botBg = lerp(resolvedContainerBottomColor, resolvedFocusedContainerBottomColor, p)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(topBg, botBg)
                    )
                )
            }
            .drawWithContent {
                drawContent()
                val p = focusProgressState.value.coerceIn(0f, 1f)
                val outline = shape.createOutline(size, layoutDirection, this)
                val restingWidth = if (restingHaloAlpha > 0f) 1.15.dp.toPx() else 0.8.dp.toPx()
                val borderW = lerpFloat(restingWidth, 1.85.dp.toPx(), p)
                drawOutline(
                    outline = outline,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lerp(resolvedRestingBorderColor, accent, p),
                            lerp(resolvedRestingSecondaryBorderColor, lerp(accent, secondaryAccent, 0.35f), p)
                        )
                    ),
                    style = Stroke(width = borderW)
                )
            }
            .focusRequester(focusRequester)
            .onFocusChanged { state ->
                composeFocused = state.isFocused
                if (state.isFocused && !isSelected && isControllerMode) {
                    onFocused?.invoke()
                }
            }
            .focusable()
    ) {
        content(activeFocus)
    }
}

/**
 * Shared neutral or semantic-tinted dark OLED card on deep foundations:
 * precision medium curves (12–14dp), blueprint hairline or custom tinted border unfocused, and
 * diagonal 1.85dp luminous focus ring + outer halo on focus.
 */
@Composable
fun InfinityCard(
    modifier: Modifier = Modifier,
    isFocused: Boolean = false,
    isHighlighted: Boolean = false,
    isSelected: Boolean = false,
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
    containerColor: Color? = null,
    containerBottomColor: Color? = null,
    restingBorderColor: Color? = null,
    restingSecondaryBorderColor: Color? = null,
    cornerRadius: Dp = 14.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    focusedScale: Float = 1.015f,
    surfaceAlpha: Float = 1f,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val resolvedTopColor = containerColor ?: InfinityColors.GlassSurfaceTop
    val resolvedBottomColor = containerBottomColor ?: InfinityColors.GlassSurfaceBottom
    val resolvedBorderColor = restingBorderColor ?: InfinityColors.HairlineTopRim
    val resolvedSecondaryBorderColor = restingSecondaryBorderColor ?: InfinityColors.HairlineBottomRim
    val highlighted = isHighlighted || isSelected
    val scaleState = animateFloatAsState(
        targetValue = if (isFocused) focusedScale else 1f,
        animationSpec = ConsoleMotion.FocusSpring,
        label = "infinityCardScale"
    )
    val focusProgressState = animateFloatAsState(
        targetValue = when {
            isFocused -> 1f
            highlighted -> 0.50f
            else -> 0f
        },
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "infinityCardProgress"
    )

    Box(
        modifier = modifier
            .zIndex(if (isFocused) 1f else 0f)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .drawBehind {
                val p = focusProgressState.value.coerceIn(0f, 1f)
                if (p > 0.01f) {
                    val outline = shape.createOutline(size, layoutDirection, this)
                    drawOutline(
                        outline = outline,
                        brush = Brush.linearGradient(
                            colors = listOf(accent.copy(alpha = 0.22f * p), secondaryAccent.copy(alpha = 0.18f * p))
                        ),
                        style = Stroke(width = 4.dp.toPx())
                    )
                }
            }
            .clip(shape)
            .drawBehind {
                val p = focusProgressState.value.coerceIn(0f, 1f)
                val topBg = lerp(
                    resolvedTopColor,
                    lerp(resolvedTopColor, accent, 0.12f).copy(alpha = 0.95f),
                    p
                ).let { c -> c.copy(alpha = (c.alpha * surfaceAlpha).coerceIn(0f, 1f)) }
                val botBg = lerp(
                    resolvedBottomColor,
                    lerp(resolvedBottomColor, secondaryAccent, 0.08f).copy(alpha = 0.97f),
                    p
                ).let { c -> c.copy(alpha = (c.alpha * surfaceAlpha).coerceIn(0f, 1f)) }
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(topBg, botBg)
                    )
                )
            }
            .drawWithContent {
                drawContent()
                val p = focusProgressState.value.coerceIn(0f, 1f)
                val outline = shape.createOutline(size, layoutDirection, this)
                val borderW = lerpFloat(0.8.dp.toPx(), 1.75.dp.toPx(), p)
                drawOutline(
                    outline = outline,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lerp(resolvedBorderColor, accent, p),
                            lerp(resolvedSecondaryBorderColor, lerp(accent, secondaryAccent, 0.35f), p)
                        )
                    ),
                    style = Stroke(width = borderW)
                )
            }
            .then(
                if (onClick != null) {
                    Modifier
                        .focusProperties { canFocus = false }
                        .clickable {
                            onClick()
                            InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
                        }
                } else {
                    Modifier
                }
            )
            .padding(contentPadding)
    ) {
        content()
    }
}

/**
 * Clean dark stadium pill badge with diagonal holographic gradient rim and optional leading icon.
 */
@Composable
fun InfinityPillBadge(
    text: String,
    accent: Color = LocalAccentColor.current,
    modifier: Modifier = Modifier,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
    filled: Boolean = false,
    compact: Boolean = false,
    leadingIcon: ImageVector? = null,
    monospace: Boolean = false,
    shape: Shape = RoundedCornerShape(999.dp)
) {
    Surface(
        shape = shape,
        color = if (filled) lerp(accent, secondaryAccent, 0.35f).copy(alpha = 0.22f) else InfinityColors.ObsidianContainer.copy(alpha = 0.92f),
        border = BorderStroke(
            width = 1.dp,
            brush = if (filled) {
                Brush.linearGradient(listOf(accent.copy(alpha = 0.88f), secondaryAccent.copy(alpha = 0.78f)))
            } else {
                Brush.linearGradient(listOf(accent.copy(alpha = 0.38f), secondaryAccent.copy(alpha = 0.26f)))
            }
        ),
        modifier = modifier.clip(shape)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 9.dp,
                vertical = if (compact) 2.dp else 3.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (filled) InfinityColors.TextPrimary else accent,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = if (monospace) "tnum" else null
                ),
                fontFamily = if (monospace) InfinityMonoFont else MaterialTheme.typography.labelSmall.fontFamily,
                fontWeight = FontWeight.Bold,
                color = if (filled) InfinityColors.TextPrimary else accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Dark squircle icon badge with diagonal Cyan->Violet focus border.
 */
@Composable
fun InfinityIconBadge(
    icon: ImageVector,
    accent: Color = LocalAccentColor.current,
    modifier: Modifier = Modifier,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
    isFocused: Boolean = false,
    size: Dp = 36.dp,
    iconSize: Dp = 19.dp,
    cornerRadius: Dp = 10.dp,
    shape: Shape = RoundedCornerShape(cornerRadius)
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .drawBehind {
                drawRect(
                    brush = if (isFocused) {
                        Brush.linearGradient(listOf(accent.copy(alpha = 0.24f), secondaryAccent.copy(alpha = 0.16f)))
                    } else {
                        Brush.verticalGradient(listOf(InfinityColors.ObsidianElevated, InfinityColors.ObsidianContainer))
                    }
                )
            }
            .drawWithContent {
                drawContent()
                val outline = shape.createOutline(this.size, layoutDirection, this)
                drawOutline(
                    outline = outline,
                    brush = if (isFocused) {
                        Brush.linearGradient(listOf(accent, secondaryAccent))
                    } else {
                        Brush.linearGradient(listOf(InfinityColors.HairlineBorder, InfinityColors.HairlineBorder))
                    },
                    style = Stroke(width = if (isFocused) 1.5.dp.toPx() else 1.dp.toPx())
                )
            }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isFocused) InfinityColors.TextPrimary else accent,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Clean section header with holographic Cyan->Violet vertical bar, tracked uppercase label,
 * gradient hairline rule, and optional counter pill.
 */
@Composable
fun InfinitySectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badgeText: String? = null,
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = LocalSecondaryAccentColor.current
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Canvas(modifier = Modifier.size(width = 4.dp, height = 18.dp)) {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(accent, secondaryAccent)),
                cornerRadius = CornerRadius(size.width / 2f, size.width / 2f)
            )
        }

        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.25.sp
            ),
            color = InfinityColors.TextPrimary,
            maxLines = 1,
            modifier = Modifier.semantics { heading() }
        )

        if (!subtitle.isNullOrBlank()) {
            Text(
                text = "• $subtitle",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = InfinityColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.90f),
                            secondaryAccent.copy(alpha = 0.58f),
                            accent.copy(alpha = 0.16f)
                        )
                    )
                )
        )

        if (!badgeText.isNullOrBlank()) {
            InfinityPillBadge(
                text = badgeText,
                accent = accent,
                secondaryAccent = secondaryAccent,
                monospace = true
            )
        }
    }
}

/**
 * Shared screen scaffold providing the deep OLED base with restrained calibrated radial glow.
 */
@Composable
fun InfinityScreenScaffold(
    modifier: Modifier = Modifier,
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
    topBar: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent = accent, secondaryAccent = secondaryAccent)
    ) {
        topBar?.invoke()
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            content = content
        )
        bottomBar?.invoke()
    }
}
