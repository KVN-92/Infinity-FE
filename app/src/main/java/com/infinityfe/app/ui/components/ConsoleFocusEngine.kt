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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp as lerpFloat
import androidx.compose.ui.zIndex
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.neonAmbientBackdrop

/**
 * Hardware Controller Focus Engine shell for interactive Console OS items.
 * - Explicit FocusRequester + onFocusChanged state per item
 * - Smooth render-layer spring animation scaling focused items to 1.06f (or custom scale)
 * - Smoked dark glass surface with crisp 1dp neutral hairline unfocused, and a thin 1.5dp
 *   single-tone accent border + soft single-tone outer halo on focus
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
    @Suppress("UNUSED_PARAMETER") secondaryAccent: Color = accent,
    shape: Shape = RoundedCornerShape(14.dp),
    focusedScale: Float = 1.06f,
    containerColor: Color = InfinityColors.GlassSurfaceTop,
    focusedContainerColor: Color = InfinityColors.GlassSurfaceFocusedTop,
    canAutoRequestFocus: Boolean = true,
    bringIntoViewOnFocus: Boolean = false,
    onFocused: (() -> Unit)? = null,
    content: @Composable BoxScope.(isFocused: Boolean) -> Unit
) {
    val focusRequester = remember(focusKey) { FocusRequester() }
    val bringIntoViewRequester = remember(focusKey) { BringIntoViewRequester() }
    var composeFocused by remember(focusKey) { mutableStateOf(false) }
    val activeFocus = if (canAutoRequestFocus) (isSelected || composeFocused) else isSelected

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
                if (p > 0.01f) {
                    val outline = shape.createOutline(size, layoutDirection, this)
                    drawOutline(
                        outline = outline,
                        color = accent.copy(alpha = 0.22f * p),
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
                val topBg = lerp(containerColor, focusedContainerColor, p)
                val botBg = lerp(InfinityColors.GlassSurfaceBottom, InfinityColors.GlassSurfaceFocusedBottom, p)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(topBg, botBg)
                    )
                )
                if (p > 0.01f) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.09f * p),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.25f, size.height * 0.25f),
                            radius = size.maxDimension * 0.85f
                        )
                    )
                }
            }
            .drawWithContent {
                drawContent()
                val p = focusProgressState.value.coerceIn(0f, 1f)
                val outline = shape.createOutline(size, layoutDirection, this)
                val borderW = lerpFloat(1.dp.toPx(), 1.5.dp.toPx(), p)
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

/**
 * Shared smoked dark charcoal glass card on true OLED near-black surfaces:
 * precision medium curves (12–14dp), crisp 1dp neutral hairline unfocused, and
 * thin 1.5dp single-tone accent border + soft single-tone outer halo on focus.
 */
@Composable
fun InfinityCard(
    modifier: Modifier = Modifier,
    isFocused: Boolean = false,
    isHighlighted: Boolean = false,
    isSelected: Boolean = false,
    accent: Color = LocalAccentColor.current,
    @Suppress("UNUSED_PARAMETER") secondaryAccent: Color = accent,
    cornerRadius: Dp = 14.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    focusedScale: Float = 1.015f,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val highlighted = isHighlighted || isSelected
    val scaleState = animateFloatAsState(
        targetValue = if (isFocused) focusedScale else 1f,
        animationSpec = ConsoleMotion.FocusSpring,
        label = "infinityCardScale"
    )
    val focusProgressState = animateFloatAsState(
        targetValue = when {
            isFocused -> 1f
            highlighted -> 0.45f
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
                        color = accent.copy(alpha = 0.20f * p),
                        style = Stroke(width = 4.dp.toPx())
                    )
                }
            }
            .clip(shape)
            .drawBehind {
                val p = focusProgressState.value.coerceIn(0f, 1f)
                val topBg = lerp(InfinityColors.GlassSurfaceTop, InfinityColors.GlassSurfaceFocusedTop, p)
                val botBg = lerp(InfinityColors.GlassSurfaceBottom, InfinityColors.GlassSurfaceFocusedBottom, p)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(topBg, botBg)
                    )
                )
                if (p > 0.01f) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.07f * p),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.22f, size.height * 0.28f),
                            radius = size.maxDimension * 0.85f
                        )
                    )
                }
            }
            .drawWithContent {
                drawContent()
                val p = focusProgressState.value.coerceIn(0f, 1f)
                val outline = shape.createOutline(size, layoutDirection, this)
                val borderW = lerpFloat(1.dp.toPx(), 1.5.dp.toPx(), p)
                val borderColor = lerp(InfinityColors.HairlineBorder, accent, p)
                drawOutline(
                    outline = outline,
                    color = borderColor,
                    style = Stroke(width = borderW)
                )
            }
            .then(
                if (onClick != null) {
                    Modifier
                        .focusProperties { canFocus = false }
                        .clickable(onClick = onClick)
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
 * Shared smoked glass stadium pill badge with crisp thin border and optional leading icon.
 */
@Composable
fun InfinityPillBadge(
    text: String,
    accent: Color = LocalAccentColor.current,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    compact: Boolean = false,
    leadingIcon: ImageVector? = null,
    monospace: Boolean = false,
    shape: Shape = RoundedCornerShape(999.dp)
) {
    Surface(
        shape = shape,
        color = if (filled) accent.copy(alpha = 0.22f) else InfinityColors.ObsidianContainer.copy(alpha = 0.92f),
        border = BorderStroke(
            width = 1.dp,
            color = if (filled) accent.copy(alpha = 0.72f) else accent.copy(alpha = 0.36f)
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
 * Shared smoked obsidian squircle icon badge with single-tone accent highlight.
 */
@Composable
fun InfinityIconBadge(
    icon: ImageVector,
    accent: Color = LocalAccentColor.current,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") secondaryAccent: Color = accent,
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
                    color = if (isFocused) {
                        accent.copy(alpha = 0.22f)
                    } else {
                        InfinityColors.ObsidianElevated
                    }
                )
            }
            .drawWithContent {
                drawContent()
                val outline = shape.createOutline(this.size, layoutDirection, this)
                drawOutline(
                    outline = outline,
                    color = if (isFocused) accent.copy(alpha = 0.82f) else InfinityColors.HairlineBorder,
                    style = Stroke(width = if (isFocused) 1.25.dp.toPx() else 1.dp.toPx())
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
 * Shared restrained section header with crisp vertical accent bar, tracked uppercase micro-label,
 * neutral hairline divider rule, and optional counter pill.
 */
@Composable
fun InfinitySectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badgeText: String? = null,
    accent: Color = LocalAccentColor.current,
    @Suppress("UNUSED_PARAMETER") secondaryAccent: Color = accent
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(modifier = Modifier.size(width = 3.dp, height = 14.dp)) {
            drawRoundRect(
                color = accent,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width / 2f, size.width / 2f)
            )
        }

        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.0.sp
            ),
            color = InfinityColors.TextPrimary,
            maxLines = 1,
            modifier = Modifier.semantics { heading() }
        )

        if (!subtitle.isNullOrBlank()) {
            Text(
                text = "• $subtitle",
                style = MaterialTheme.typography.labelSmall,
                color = InfinityColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            InfinityColors.HairlineBorder,
                            InfinityColors.HairlineBorder.copy(alpha = 0.35f),
                            Color.Transparent
                        )
                    )
                )
        )

        if (!badgeText.isNullOrBlank()) {
            InfinityPillBadge(
                text = badgeText,
                accent = accent,
                monospace = true
            )
        }
    }
}

/**
 * Shared screen scaffold providing the true OLED obsidian base with a calm static single-tone radial wash.
 */
@Composable
fun InfinityScreenScaffold(
    modifier: Modifier = Modifier,
    accent: Color = LocalAccentColor.current,
    @Suppress("UNUSED_PARAMETER") secondaryAccent: Color = accent,
    topBar: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent)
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
