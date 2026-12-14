package com.infinityfe.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.audio.InfinityAudioBridge
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.LocalSwapConfirmBackButtons

/**
 * Display 0 (Top Screen) full-bleed matte slate backdrop with an upper ambient pool AND a
 * bottom-edge hinge glow pool (`y = 100%`) that pours light across the clamshell hinge into Display 1.
 */
fun Modifier.topHingeBridgedBackdrop(
    accent: Color,
    secondaryAccent: Color = accent,
    hingeGlowStrength: Float = 0.20f
): Modifier = this
    .background(InfinityColors.ObsidianBase)
    .drawBehind {
        val maxDim = maxOf(size.width, size.height).coerceAtLeast(1f)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = 0.18f),
                    accent.copy(alpha = 0.06f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.34f, size.height * 0.18f),
                radius = (maxDim * 0.78f).coerceAtLeast(1f)
            )
        )
        if (hingeGlowStrength > 0.005f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = hingeGlowStrength.coerceIn(0f, 0.38f)),
                        secondaryAccent.copy(alpha = (hingeGlowStrength * 0.45f).coerceIn(0f, 0.24f)),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.50f, size.height * 1.03f),
                    radius = (size.width * 0.64f).coerceAtLeast(1f)
                )
            )
        }
    }

/**
 * Display 1 (3.92" Bottom Companion) full-bleed matte slate backdrop (`#080A0E`) with a seamless
 * downward glow continuation along the top hinge edge (`y = 0%`) matching Display 0's active color.
 */
fun Modifier.companionHingeBridgedBackdrop(
    accent: Color,
    secondaryAccent: Color = accent,
    topGlowStrength: Float = 0.22f
): Modifier = this
    .background(InfinityColors.ObsidianBase)
    .drawBehind {
        val safeW = size.width.coerceAtLeast(1f)
        val safeH = size.height.coerceAtLeast(1f)
        if (topGlowStrength > 0.005f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to accent.copy(alpha = (topGlowStrength * 0.62f).coerceIn(0f, 0.30f)),
                        0.16f to secondaryAccent.copy(alpha = (topGlowStrength * 0.22f).coerceIn(0f, 0.15f)),
                        0.42f to Color.Transparent
                    )
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = topGlowStrength.coerceIn(0f, 0.36f)),
                        secondaryAccent.copy(alpha = (topGlowStrength * 0.42f).coerceIn(0f, 0.20f)),
                        Color.Transparent
                    ),
                    center = Offset(safeW * 0.50f, -safeH * 0.04f),
                    radius = (safeW * 0.72f).coerceAtLeast(1f)
                )
            )
        }
    }

/**
 * Ultra-thin `1dp` translucent horizontal hairline divider separating frameless zones.
 */
@Composable
fun FramelessHairlineDivider(
    modifier: Modifier = Modifier,
    accent: Color? = null,
    alpha: Float = 0.09f
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                if (accent != null) {
                    Brush.horizontalGradient(
                        colors = listOf(
                            accent.copy(alpha = (alpha * 1.9f).coerceIn(0f, 0.36f)),
                            Color.White.copy(alpha = alpha.coerceIn(0f, 0.24f)),
                            Color.White.copy(alpha = (alpha * 0.55f).coerceIn(0f, 0.18f))
                        )
                    )
                } else {
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = alpha.coerceIn(0f, 0.24f)),
                            Color.White.copy(alpha = (alpha * 0.75f).coerceIn(0f, 0.20f))
                        )
                    )
                }
            )
    )
}

/**
 * Ultra-thin `1dp` translucent vertical hairline for unboxed monospace stat columns and split panes.
 */
@Composable
fun FramelessVerticalHairline(
    modifier: Modifier = Modifier,
    height: Dp? = null,
    alpha: Float = 0.10f
) {
    Box(
        modifier = modifier
            .width(1.dp)
            .then(if (height != null) Modifier.height(height) else Modifier.fillMaxHeight())
            .background(Color.White.copy(alpha = alpha.coerceIn(0f, 0.28f)))
    )
}

/**
 * Clean unboxed monospace stat column (`YEAR`, `GENRE`, `DEVELOPER`, `PLAYTIME`, `STATUS`, etc.)
 * designed to sit inside a hairline-divided horizontal stat strip with zero boxed pill clutter.
 */
@Composable
fun FramelessMonospaceStatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = InfinityColors.TextPrimary,
    compact: Boolean = false
) {
    Column(
        modifier = modifier.padding(vertical = if (compact) 2.dp else 3.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 1.dp else 2.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = InfinityMonoFont,
                fontSize = if (compact) 9.sp else 9.5.sp,
                letterSpacing = 0.7.sp
            ),
            fontWeight = FontWeight.Medium,
            color = InfinityColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = InfinityMonoFont,
                fontSize = if (compact) 11.5.sp else 12.5.sp,
                fontFeatureSettings = "tnum"
            ),
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Horizontal row of unboxed monospace stat columns separated by crisp `1dp` vertical hairlines.
 */
@Composable
fun FramelessHairlineStatStrip(
    stats: List<Triple<String, String, Color?>>,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (stats.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically
    ) {
        stats.forEachIndexed { index, (label, value, customColor) ->
            if (index > 0) {
                FramelessVerticalHairline(
                    alpha = 0.10f,
                    modifier = Modifier
                        .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = 3.dp)
                        .fillMaxHeight()
                )
            }
            FramelessMonospaceStatColumn(
                label = label,
                value = value,
                valueColor = customColor ?: InfinityColors.TextPrimary,
                compact = compact,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (index < stats.lastIndex) {
                Spacer(modifier = Modifier.width(2.dp))
            }
        }
    }
}

/**
 * Minimalist borderless top page header row with optional `HudGlowingInfinityMark`, `Outfit` title,
 * unboxed `JetBrains Mono` count, center/inline content, trailing controls, and a `1dp` bottom hairline.
 */
@Composable
fun FramelessPageHeader(
    title: String,
    modifier: Modifier = Modifier,
    countText: String? = null,
    subtitle: String? = null,
    accent: Color = LocalAccentColor.current,
    leadingContent: (@Composable () -> Unit)? = null,
    centerContent: (@Composable RowScope.() -> Unit)? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            leadingContent?.invoke()

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = if (centerContent == null) Modifier.weight(1f) else Modifier
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = 16.5.sp,
                        letterSpacing = 0.45.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!countText.isNullOrBlank()) {
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = "· $subtitle",
                        style = MaterialTheme.typography.bodySmall,
                        color = InfinityColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (centerContent != null) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    content = centerContent
                )
            }

            if (trailingContent != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    content = trailingContent
                )
            }
        }
        FramelessHairlineDivider(accent = accent, alpha = 0.09f)
    }
}

data class FramelessTabItem<T>(
    val id: T,
    val label: String,
    val countText: String? = null,
    val icon: ImageVector? = null,
    val testTag: String? = null
)

/**
 * Crisp glowing underline tab bar unified across Display 0 (`LB` / `RB` bumpers) and Display 1 Companion.
 */
@Composable
fun <T> FramelessUnderlineTabBar(
    tabs: List<FramelessTabItem<T>>,
    selectedId: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
    showShoulderBumpers: Boolean = false,
    onStepPrevious: (() -> Unit)? = null,
    onStepNext: (() -> Unit)? = null,
    lbTestTag: String? = null,
    rbTestTag: String? = null,
    compact: Boolean = false,
    drawBottomHairline: Boolean = false
) {
    val glyphGen = LocalButtonGlyphGeneration.current
    val swapConfirmBack = LocalSwapConfirmBackButtons.current
    val glyphs = remember(glyphGen, swapConfirmBack) {
        buttonGlyphsFor(glyphGen, swapConfirmBack = swapConfirmBack)
    }

    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            if (showShoulderBumpers) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .then(if (lbTestTag != null) Modifier.testTag(lbTestTag) else Modifier)
                        .clip(RoundedCornerShape(6.dp))
                        .focusProperties { canFocus = false }
                        .then(
                            if (onStepPrevious != null) {
                                Modifier.clickable {
                                    InfinityAudioBridge.playUiSound(UiSoundKind.TAB_PREV)
                                    onStepPrevious()
                                }
                            } else Modifier
                        )
                        .padding(horizontal = 2.dp, vertical = 2.dp)
                ) {
                    ButtonGlyphCap(
                        key = glyphs.leftBumper,
                        generation = glyphGen,
                        accent = accent,
                        highlighted = false,
                        capSize = if (compact) 16.dp else 18.dp,
                        compact = true
                    )
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 14.dp else 20.dp)
            ) {
                tabs.forEach { tab ->
                    val selected = tab.id == selectedId
                    val textColor by animateColorAsState(
                        targetValue = if (selected) InfinityColors.TextPrimary else InfinityColors.TextMuted,
                        animationSpec = ConsoleMotion.MicroColorSpec,
                        label = "underlineTabText"
                    )
                    val indicatorProgress by animateFloatAsState(
                        targetValue = if (selected) 1f else 0f,
                        animationSpec = ConsoleMotion.MicroFloatSpec,
                        label = "underlineTabProgress"
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .then(if (tab.testTag != null) Modifier.testTag(tab.testTag) else Modifier)
                            .semantics {
                                role = Role.Tab
                                this.selected = selected
                            }
                            .focusProperties { canFocus = false }
                            .clickable {
                                if (!selected) {
                                    InfinityAudioBridge.playUiSound(UiSoundKind.TAB_NEXT)
                                }
                                onSelect(tab.id)
                            }
                            .padding(top = if (compact) 5.dp else 7.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 2.dp)
                        ) {
                            if (tab.icon != null) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    tint = if (selected) accent else InfinityColors.TextMuted,
                                    modifier = Modifier.size(if (compact) 14.dp else 15.dp)
                                )
                            }
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = InfinityDisplayFont,
                                    fontSize = if (compact) 11.2.sp else 12.6.sp,
                                    letterSpacing = 0.35.sp
                                ),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = textColor,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (!tab.countText.isNullOrBlank()) {
                                Text(
                                    text = tab.countText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = InfinityMonoFont,
                                        fontSize = if (compact) 10.5.sp else 11.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) accent else InfinityColors.TextMuted.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(if (compact) 5.dp else 7.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .drawBehind {
                                    val p = indicatorProgress.coerceIn(0f, 1f)
                                    if (p > 0.01f) {
                                        val barW = size.width * p
                                        val startX = (size.width - barW) * 0.5f
                                        drawRoundRect(
                                            brush = Brush.horizontalGradient(
                                                colors = listOf(
                                                    accent.copy(alpha = 0.34f * p),
                                                    secondaryAccent.copy(alpha = 0.28f * p)
                                                )
                                            ),
                                            topLeft = Offset(startX, -2.dp.toPx()),
                                            size = Size(barW, size.height + 4.dp.toPx()),
                                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                        )
                                        drawRoundRect(
                                            brush = Brush.horizontalGradient(
                                                colors = listOf(accent, secondaryAccent)
                                            ),
                                            topLeft = Offset(startX, 0f),
                                            size = Size(barW, size.height),
                                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                        )
                                    }
                                }
                        )
                    }
                }
            }

            if (showShoulderBumpers) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .then(if (rbTestTag != null) Modifier.testTag(rbTestTag) else Modifier)
                        .clip(RoundedCornerShape(6.dp))
                        .focusProperties { canFocus = false }
                        .then(
                            if (onStepNext != null) {
                                Modifier.clickable {
                                    InfinityAudioBridge.playUiSound(UiSoundKind.TAB_NEXT)
                                    onStepNext()
                                }
                            } else Modifier
                        )
                        .padding(horizontal = 2.dp, vertical = 2.dp)
                ) {
                    ButtonGlyphCap(
                        key = glyphs.rightBumper,
                        generation = glyphGen,
                        accent = accent,
                        highlighted = false,
                        capSize = if (compact) 16.dp else 18.dp,
                        compact = true
                    )
                }
            }
        }
        if (drawBottomHairline) {
            FramelessHairlineDivider(alpha = 0.08f)
        }
    }
}

/**
 * Hardware-controller-focusable flush hairline row with soft borderless focus fill and a slim
 * `3dp` left vertical accent bar (matching the `[Start]` Left Slide-Out Menu across List View,
 * Downloads, RetroAchievements trophies, and Settings).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FramelessHairlineFocusRow(
    focusKey: Any,
    isSelected: Boolean,
    isControllerMode: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
    isActiveItem: Boolean = false,
    canAutoRequestFocus: Boolean = true,
    bringIntoViewOnFocus: Boolean = false,
    drawBottomHairline: Boolean = true,
    minHeight: Dp = 54.dp,
    onFocused: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.(isFocused: Boolean) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val focusRequester = remember(focusKey) { FocusRequester() }
    val bringIntoViewRequester = remember(focusKey) { BringIntoViewRequester() }
    var composeFocused by remember(focusKey) { mutableStateOf(false) }
    val activeFocus = if (!isControllerMode && canAutoRequestFocus) false else isSelected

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

    val bgColor by animateColorAsState(
        targetValue = when {
            activeFocus -> lerp(InfinityColors.GlassSurfaceFocusedTop, accent, 0.16f).copy(alpha = 0.72f)
            isActiveItem -> accent.copy(alpha = 0.08f)
            else -> Color.Transparent
        },
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "framelessRowBg"
    )
    val barHeight by animateDpAsState(
        targetValue = when {
            activeFocus -> 26.dp
            isActiveItem -> 16.dp
            else -> 0.dp
        },
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "framelessRowBar"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (bringIntoViewOnFocus) Modifier.bringIntoViewRequester(bringIntoViewRequester) else Modifier)
            .focusRequester(focusRequester)
            .onFocusChanged { state ->
                composeFocused = state.isFocused
                if (state.isFocused && !isSelected && isControllerMode) {
                    onFocused?.invoke()
                }
            }
            .focusable()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .clip(RoundedCornerShape(8.dp))
                .background(bgColor)
                .then(
                    if (onClick != null) {
                        Modifier.clickable {
                            InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
                            onClick()
                        }
                    } else Modifier
                )
        ) {
            Box(
                modifier = Modifier
                    .padding(start = 2.dp)
                    .width(3.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (activeFocus || isActiveItem) {
                            Brush.verticalGradient(listOf(accent, secondaryAccent))
                        } else {
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp, end = 12.dp, top = 7.dp, bottom = 7.dp)
            ) {
                content(activeFocus)
            }
        }
        if (drawBottomHairline) {
            FramelessHairlineDivider(alpha = 0.07f)
        }
    }
}
