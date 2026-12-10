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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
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
 * - Frosted glass vertical gradient + 2.dp luminous double neon border with specular flares and radial halo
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
    secondaryAccent: Color = InfinityColors.AuroraViolet,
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
                val p = focusProgressState.value
                if (p > 0.01f) {
                    val outline = shape.createOutline(size, layoutDirection, this)
                    drawOutline(
                        outline = outline,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.34f * p),
                                secondaryAccent.copy(alpha = 0.24f * p)
                            )
                        ),
                        style = Stroke(width = 5.5.dp.toPx())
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
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.06f + 0.20f * p),
                            secondaryAccent.copy(alpha = 0.03f + 0.12f * p),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.25f, size.height * 0.35f),
                        radius = size.maxDimension * 0.85f
                    )
                )
            }
            .drawWithContent {
                drawContent()
                val p = focusProgressState.value.coerceIn(0f, 1f)
                val outline = shape.createOutline(size, layoutDirection, this)
                val borderW = lerpFloat(1.15.dp.toPx(), 2.1.dp.toPx(), p)
                val borderBrush = Brush.linearGradient(
                    colors = listOf(
                        lerp(InfinityColors.GlassRimHighlight, Color.White.copy(alpha = 0.82f), p),
                        lerp(accent.copy(alpha = 0.28f), accent, p),
                        lerp(InfinityColors.HairlineBorder, secondaryAccent.copy(alpha = 0.92f), p)
                    )
                )
                drawOutline(
                    outline = outline,
                    brush = borderBrush,
                    style = Stroke(width = borderW)
                )
                if (p > 0.08f) {
                    val flareYTop = 1.dp.toPx()
                    val flareYBottom = size.height - 1.dp.toPx()
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.72f * p),
                                accent.copy(alpha = 0.65f * p),
                                Color.Transparent
                            ),
                            startX = size.width * 0.12f,
                            endX = size.width * 0.88f
                        ),
                        start = Offset(size.width * 0.12f, flareYTop),
                        end = Offset(size.width * 0.88f, flareYTop),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                secondaryAccent.copy(alpha = 0.65f * p),
                                Color.White.copy(alpha = 0.65f * p),
                                Color.Transparent
                            ),
                            startX = size.width * 0.16f,
                            endX = size.width * 0.84f
                        ),
                        start = Offset(size.width * 0.16f, flareYBottom),
                        end = Offset(size.width * 0.84f, flareYBottom),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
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
 * Shared Local-Library-style glassmorphic dark card (#07080C–#10131C / Midnight-Indigo base
 * with translucent frosted fill, gradient rim border, luminous focus border + outer glow,
 * and specular light flares).
 */
@Composable
fun InfinityCard(
    modifier: Modifier = Modifier,
    isFocused: Boolean = false,
    isHighlighted: Boolean = false,
    isSelected: Boolean = false,
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = InfinityColors.AuroraViolet,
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
            highlighted -> 0.55f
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
                val p = focusProgressState.value
                if (p > 0.01f) {
                    val outline = shape.createOutline(size, layoutDirection, this)
                    drawOutline(
                        outline = outline,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.34f * p),
                                secondaryAccent.copy(alpha = 0.24f * p)
                            )
                        ),
                        style = Stroke(width = 5.dp.toPx())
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
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.05f + 0.18f * p),
                            secondaryAccent.copy(alpha = 0.03f + 0.10f * p),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.22f, size.height * 0.32f),
                        radius = size.maxDimension * 0.85f
                    )
                )
            }
            .drawWithContent {
                drawContent()
                val p = focusProgressState.value.coerceIn(0f, 1f)
                val outline = shape.createOutline(size, layoutDirection, this)
                val borderW = lerpFloat(1.15.dp.toPx(), 2.dp.toPx(), p)
                val borderBrush = Brush.linearGradient(
                    colors = listOf(
                        lerp(InfinityColors.GlassRimHighlight, Color.White.copy(alpha = 0.82f), p),
                        lerp(accent.copy(alpha = 0.32f), accent, p),
                        lerp(InfinityColors.HairlineBorder, secondaryAccent.copy(alpha = 0.90f), p)
                    )
                )
                drawOutline(
                    outline = outline,
                    brush = borderBrush,
                    style = Stroke(width = borderW)
                )
                if (p > 0.12f) {
                    val flareYTop = 1.dp.toPx()
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.70f * p),
                                accent.copy(alpha = 0.62f * p),
                                Color.Transparent
                            ),
                            startX = size.width * 0.14f,
                            endX = size.width * 0.86f
                        ),
                        start = Offset(size.width * 0.14f, flareYTop),
                        end = Offset(size.width * 0.86f, flareYTop),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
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
 * Shared Local-Library-style frosted pill badge with luminous gradient rim border
 * and optional leading icon.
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
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = if (filled) {
                    listOf(
                        Color.White.copy(alpha = 0.65f),
                        accent,
                        accent.copy(alpha = 0.78f)
                    )
                } else {
                    listOf(
                        InfinityColors.GlassRimHighlight,
                        accent.copy(alpha = 0.62f),
                        accent.copy(alpha = 0.36f)
                    )
                }
            )
        ),
        modifier = modifier
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = if (filled) {
                        listOf(
                            accent.copy(alpha = 0.34f),
                            accent.copy(alpha = 0.22f)
                        )
                    } else {
                        listOf(
                            accent.copy(alpha = 0.18f),
                            InfinityColors.GlassSurfaceTop
                        )
                    }
                )
            )
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 6.dp else 8.dp,
                vertical = if (compact) 2.dp else 3.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (filled) Color.White else accent,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = if (monospace) InfinityMonoFont else MaterialTheme.typography.labelSmall.fontFamily,
                fontWeight = FontWeight.ExtraBold,
                color = if (filled) Color.White else accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Shared Local-Library-style glowing squircle icon container with radial chamber glow
 * and gradient border.
 */
@Composable
fun InfinityIconBadge(
    icon: ImageVector,
    accent: Color = LocalAccentColor.current,
    modifier: Modifier = Modifier,
    secondaryAccent: Color = InfinityColors.AuroraViolet,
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
                    brush = Brush.verticalGradient(
                        colors = if (isFocused) {
                            listOf(
                                accent.copy(alpha = 0.42f),
                                secondaryAccent.copy(alpha = 0.24f)
                            )
                        } else {
                            listOf(
                                accent.copy(alpha = 0.22f),
                                InfinityColors.ObsidianBase.copy(alpha = 0.72f)
                            )
                        }
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = if (isFocused) 0.45f else 0.26f),
                            Color.Transparent
                        )
                    ),
                    radius = this.size.minDimension * 0.65f
                )
            }
            .drawWithContent {
                drawContent()
                val outline = shape.createOutline(this.size, layoutDirection, this)
                drawOutline(
                    outline = outline,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isFocused) 0.75f else 0.38f),
                            accent.copy(alpha = if (isFocused) 0.95f else 0.58f)
                        )
                    ),
                    style = Stroke(width = if (isFocused) 1.5.dp.toPx() else 1.dp.toPx())
                )
            }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isFocused) Color.White else accent,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Shared Local-Library-style section header with glowing neon diamond badge,
 * tracked uppercase title, fading gradient rule, and optional counter pill.
 */
@Composable
fun InfinitySectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badgeText: String? = null,
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = InfinityColors.AuroraViolet
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier.size(18.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.minDimension * 0.44f
                val diamond = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r, cy)
                    close()
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.40f), Color.Transparent)
                    ),
                    radius = r * 1.35f,
                    center = Offset(cx, cy)
                )
                drawPath(
                    path = diamond,
                    brush = Brush.linearGradient(listOf(accent, secondaryAccent))
                )
                drawPath(
                    path = diamond,
                    color = Color.White.copy(alpha = 0.75f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.1.sp,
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
                .size(height = 1.5.dp, width = 24.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.55f),
                            secondaryAccent.copy(alpha = 0.25f),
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
 * Shared Local-Library-style screen scaffold providing the deep Midnight-Indigo
 * ambient aurora backdrop across Display 0 and Display 1 screens.
 */
@Composable
fun InfinityScreenScaffold(
    modifier: Modifier = Modifier,
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = InfinityColors.AuroraViolet,
    topBar: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent, secondaryAccent = secondaryAccent)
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
