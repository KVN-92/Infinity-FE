package com.infinityfe.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.DeviceTelemetry
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.LocalButtonGlyphStyle
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.UiTokens

/**
 * Unified single-row Console OS top bar combining:
 * - Left: Compact Infinity emblem (+ inline Hold Select swap progress when held)
 * - Center: LT + 5-page tabs (icon-only inactive, spring-expanding icon+title active) + RT
 * - Right: Live Wi-Fi, battery %, and JetBrains Mono clock (+ touch Apps button)
 */
@Composable
fun ConsoleCornerHud(
    activeSection: FrontendSection,
    onSelectSection: (FrontendSection) -> Unit,
    telemetry: DeviceTelemetry,
    activeActivityCount: Int = 0,
    yHoldProgress: Float = 0f,
    @Suppress("UNUSED_PARAMETER") statusMessage: String? = null,
    @Suppress("UNUSED_PARAMETER") onDismissStatus: (() -> Unit)? = null,
    inputMode: InputMode = InputMode.TOUCH,
    onOpenAppDrawer: (() -> Unit)? = null,
    headerTitle: String? = null,
    headerSubtitle: String? = null,
    headerAccentColor: Color? = null,
    refreshRateHz: Int = 120,
    activeChildProfileName: String? = null,
    childRemainingTimeLabel: String? = null,
    isGuestModeLocked: Boolean = false,
    onRequestParentPinExit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val logoAccent = headerAccentColor ?: accent
    val metrics = LocalThorDisplayMetrics.current
    val compact = metrics.compactHud
    val ultraCompact = metrics.isCompactDisplay || metrics.widthDp < 500
    val horizontalPadding = when {
        ultraCompact -> UiTokens.TopHeaderHorizontalPaddingUltraCompact
        compact -> UiTokens.TopHeaderHorizontalPaddingCompact
        else -> 22.dp
    }
    val verticalPadding = if (compact) 7.dp else 10.dp
    val logoWidth = if (ultraCompact) 26.dp else if (compact) 30.dp else 36.dp
    val logoHeight = if (ultraCompact) 15.dp else if (compact) 17.dp else 20.dp
    val hudTopTint = InfinityColors.ObsidianBase.copy(alpha = 0.88f)
    val hudBottomTint = InfinityColors.ObsidianContainer.copy(alpha = 0.62f)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(hudTopTint, hudBottomTint)
                )
            )
            .testTag("console_corner_hud")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            contentAlignment = Alignment.Center
        ) {
            val containerMaxWidth = maxWidth
            val estimatedCenterWidthDp = if (ultraCompact) 185.dp else 265.dp
            val availableLeftWidth = ((containerMaxWidth - estimatedCenterWidthDp) / 2f - UiTokens.TopHeaderSlotSpacing)
                .coerceAtLeast(logoWidth)
            val glyphStyle = LocalButtonGlyphStyle.current
            val glyphGeneration = LocalButtonGlyphGeneration.current
            val glyphs = remember(glyphGeneration) { buttonGlyphsFor(glyphGeneration) }

            // Center: condensed holographic navigation tabs (or Child Mode locked capsule when Child Mode is active)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (ultraCompact) 3.dp else 6.dp, Alignment.CenterHorizontally),
                modifier = Modifier
                    .align(Alignment.Center)
                    .focusProperties { canFocus = false }
                    .testTag("bottom_deck_tab_rail")
            ) {
                if (activeChildProfileName != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = InfinityColors.WizardCoral.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, InfinityColors.WizardCoral.copy(alpha = 0.72f)),
                        modifier = Modifier.testTag("hud_child_mode_capsule")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SportsEsports,
                                contentDescription = null,
                                tint = InfinityColors.WizardCoral,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = listOfNotNull(
                                    activeChildProfileName,
                                    childRemainingTimeLabel
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1
                            )
                            if (onRequestParentPinExit != null) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = InfinityColors.ObsidianElevated,
                                    border = BorderStroke(0.8.dp, InfinityColors.HairlineBorder),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onRequestParentPinExit() }
                                        .testTag("hud_child_mode_unlock_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Parent PIN Unlock",
                                            tint = InfinityColors.TextSecondary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        if (!ultraCompact) {
                                            Text(
                                                text = "PIN",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                                fontWeight = FontWeight.Bold,
                                                color = InfinityColors.TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val canStepPrevSection = activeSection.ordinal > 0
                    val canStepNextSection = activeSection.ordinal < FrontendSection.entries.lastIndex
                    if (!ultraCompact && containerMaxWidth >= 600.dp) {
                        HudTriggerBadge(
                            label = glyphs.leftTrigger,
                            style = glyphStyle,
                            generation = glyphGeneration,
                            accent = accent,
                            enabled = canStepPrevSection,
                            isLeft = true,
                            onStep = {
                                if (canStepPrevSection) {
                                    onSelectSection(FrontendSection.entries[activeSection.ordinal - 1])
                                }
                            },
                            compact = true,
                            testTag = "hud_trigger_lt"
                        )
                    }

                    FrontendSection.entries.forEach { section ->
                        val isTabSelected = section == activeSection
                        val sectionTint = InfinityColors.sectionSignatureColor(section)
                        val tabBgColor by animateColorAsState(
                            targetValue = if (isTabSelected) accent else Color.Transparent,
                            animationSpec = ConsoleMotion.MicroColorSpec,
                            label = "topTabBg"
                        )
                        val contentTint by animateColorAsState(
                            targetValue = if (isTabSelected) {
                                InfinityColors.ObsidianBase
                            } else {
                                lerp(InfinityColors.TextSecondary, sectionTint, 0.38f)
                            },
                            animationSpec = ConsoleMotion.MicroColorSpec,
                            label = "topTabContentTint"
                        )
                        val iconPopState = animateFloatAsState(
                            targetValue = if (isTabSelected) 1.05f else 1.0f,
                            animationSpec = ConsoleMotion.FocusSpring,
                            label = "topTabIconPop"
                        )
                        val icon = when (section) {
                            FrontendSection.LOCAL_LIBRARY -> Icons.Rounded.SportsEsports
                            FrontendSection.ROMM_SERVER -> Icons.Rounded.CloudDownload
                            FrontendSection.RETRO_ACHIEVEMENTS -> Icons.Rounded.EmojiEvents
                            FrontendSection.DOWNLOADS -> Icons.Rounded.Downloading
                            FrontendSection.SETTINGS -> Icons.Rounded.Settings
                        }
                        val tabShape = RoundedCornerShape(9.dp)

                        Box(
                            modifier = Modifier
                                .drawBehind {
                                    if (isTabSelected) {
                                        val cr = CornerRadius(9.dp.toPx(), 9.dp.toPx())
                                        drawRoundRect(
                                            color = accent.copy(alpha = 0.28f),
                                            cornerRadius = cr,
                                            style = Stroke(width = 5.dp.toPx())
                                        )
                                    }
                                }
                                .clip(tabShape)
                                .background(tabBgColor)
                                .testTag("hud_section_${section.name.lowercase()}")
                                .semantics {
                                    role = Role.Tab
                                    selected = isTabSelected
                                    contentDescription = section.label
                                }
                                .focusProperties { canFocus = false }
                                .clickable { onSelectSection(section) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (ultraCompact) 3.dp else 5.dp, Alignment.CenterHorizontally),
                                modifier = Modifier.padding(
                                    horizontal = if (isTabSelected) {
                                        if (ultraCompact) 7.dp else 10.dp
                                    } else {
                                        if (ultraCompact) 6.dp else 7.dp
                                    },
                                    vertical = if (ultraCompact) 4.dp else 6.dp
                                )
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = contentTint,
                                    modifier = Modifier
                                        .size(if (ultraCompact) 13.dp else 15.dp)
                                        .graphicsLayer {
                                            val p = iconPopState.value
                                            scaleX = p
                                            scaleY = p
                                        }
                                )

                                AnimatedVisibility(
                                    visible = isTabSelected,
                                    enter = expandHorizontally(animationSpec = ConsoleMotion.IntSizeSpring) + fadeIn(tween(110)),
                                    exit = shrinkHorizontally(animationSpec = tween(90)) + fadeOut(tween(90))
                                ) {
                                    Text(
                                        text = section.shortLabel,
                                        style = (if (ultraCompact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium).copy(
                                            letterSpacing = 0.15.sp
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = contentTint,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                if (section == FrontendSection.DOWNLOADS && activeActivityCount > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isTabSelected) InfinityColors.ObsidianBase.copy(alpha = 0.20f) else accent
                                    ) {
                                        Text(
                                            text = "$activeActivityCount",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = InfinityMonoFont,
                                            fontWeight = FontWeight.Bold,
                                            color = InfinityColors.ObsidianBase,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!ultraCompact && containerMaxWidth >= 600.dp) {
                        HudTriggerBadge(
                            label = glyphs.rightTrigger,
                            style = glyphStyle,
                            generation = glyphGeneration,
                            accent = secondaryAccent,
                            enabled = canStepNextSection,
                            isLeft = false,
                            onStep = {
                                if (canStepNextSection) {
                                    onSelectSection(FrontendSection.entries[activeSection.ordinal + 1])
                                }
                            },
                            compact = true,
                            testTag = "hud_trigger_rt"
                        )
                    }
                }
            }

            // Left: Smooth Cyan->Violet ∞ + geometric INFINITY wordmark (or active console/subpage title)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(UiTokens.TopHeaderSlotSpacing),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .widthIn(max = availableLeftWidth)
            ) {
                InfinityBrandMark(
                    width = logoWidth,
                    height = logoHeight,
                    accent = logoAccent,
                    showAmbientHalo = true,
                    contentDescriptionText = "Infinity"
                )

                val isYHolding by remember(yHoldProgress) { derivedStateOf { yHoldProgress > 0.01f } }

                if (!isYHolding && !headerTitle.isNullOrBlank() && availableLeftWidth >= logoWidth + 44.dp) {
                    val useSingleLineMeta = availableLeftWidth >= 140.dp
                    if (useSingleLineMeta) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = headerTitle,
                                style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .testTag("library_header_title")
                            )
                            if (!headerSubtitle.isNullOrBlank()) {
                                Text(
                                    text = headerSubtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InfinityColors.TextSecondary,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("library_header_subtitle")
                                )
                            }
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("library_header_title")
                            )
                            if (!headerSubtitle.isNullOrBlank()) {
                                Text(
                                    text = headerSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InfinityColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("library_header_subtitle")
                                )
                            }
                        }
                    }
                } else if (!isYHolding && headerTitle.isNullOrBlank() && availableLeftWidth >= logoWidth + 64.dp) {
                    InfinityStylizedWordmark(
                        letterHeight = if (compact) 11.dp else 13.dp,
                        glowColor = accent
                    )
                }

                AnimatedVisibility(
                    visible = isYHolding,
                    enter = expandHorizontally(animationSpec = ConsoleMotion.IntSizeSpring) +
                        fadeIn(tween(90)) +
                        scaleIn(initialScale = 0.90f, animationSpec = ConsoleMotion.FocusSpring),
                    exit = shrinkHorizontally(animationSpec = tween(90)) +
                        fadeOut(tween(90)) +
                        scaleOut(targetScale = 0.92f, animationSpec = tween(90))
                ) {
                    val percentText by remember(yHoldProgress) {
                        derivedStateOf { "${(yHoldProgress * 100f).toInt()}%" }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.80f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = "Swapping screens",
                                tint = accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = percentText,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                }
            }

            // Right: Borderless telemetry readout (Apps touch button, Wi-Fi, framed Battery %, Refresh stack Hz, Clock)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (ultraCompact) 6.dp else if (compact) 8.dp else 10.dp),
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                if (isGuestModeLocked && activeChildProfileName == null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = InfinityColors.Warning.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, InfinityColors.Warning.copy(alpha = 0.65f)),
                        modifier = Modifier.testTag("hud_guest_lock_badge")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Guest Mode Locked",
                                tint = InfinityColors.Warning,
                                modifier = Modifier.size(11.dp)
                            )
                            if (!ultraCompact) {
                                Text(
                                    text = "GUEST",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = InfinityColors.Warning
                                )
                            }
                        }
                    }
                }
                if (onOpenAppDrawer != null && inputMode == InputMode.TOUCH && !ultraCompact) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = "Open All Apps",
                        tint = accent,
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .focusProperties { canFocus = false }
                            .clickable { onOpenAppDrawer() }
                    )
                }
                Icon(
                    imageVector = if (telemetry.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                    contentDescription = if (telemetry.isWifiConnected) "Wi-Fi Connected" else "Wi-Fi Offline",
                    tint = if (telemetry.isWifiConnected) InfinityColors.TextPrimary.copy(alpha = 0.90f) else InfinityColors.TextMuted,
                    modifier = Modifier.size(if (ultraCompact) 13.dp else 15.dp)
                )
                val batteryTint = when {
                    telemetry.batteryPercent <= 15 -> InfinityColors.Danger
                    telemetry.isCharging -> InfinityColors.Success
                    else -> InfinityColors.TextPrimary
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = InfinityColors.ObsidianContainer.copy(alpha = 0.65f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = batteryTint.copy(alpha = if (telemetry.isCharging || telemetry.batteryPercent <= 15) 0.72f else 0.48f)
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                    ) {
                        if (telemetry.isCharging) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryChargingFull,
                                contentDescription = "Charging",
                                tint = batteryTint,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        if (metrics.widthDp >= 320) {
                            Text(
                                text = "${telemetry.batteryPercent}%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum",
                                    fontSize = 10.sp
                                ),
                                fontFamily = InfinityMonoFont,
                                fontWeight = FontWeight.Bold,
                                color = batteryTint
                            )
                        }
                    }
                }
                if (!ultraCompact && containerMaxWidth >= 560.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = "Refresh rate",
                            tint = InfinityColors.TextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${refreshRateHz}Hz",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum",
                                fontSize = 10.5.sp
                            ),
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.SemiBold,
                            color = InfinityColors.TextSecondary
                        )
                    }
                }
                if (telemetry.clockText.isNotBlank()) {
                    Text(
                        text = telemetry.clockText,
                        style = (if (ultraCompact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.titleSmall).copy(
                            fontFeatureSettings = "tnum",
                            letterSpacing = 0.sp
                        ),
                        fontFamily = InfinityMonoFont,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary
                    )
                }
            }
        }

        if (yHoldProgress > 0.01f) {
            LinearProgressIndicator(
                progress = { yHoldProgress.coerceIn(0f, 1f) },
                color = accent,
                trackColor = InfinityColors.TrackGraphite,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            )
        } else {
            // Signature glowing Cyan underline beneath the header bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.22f),
                                accent.copy(alpha = 0.92f),
                                lerp(accent, secondaryAccent, 0.35f).copy(alpha = 0.72f),
                                accent.copy(alpha = 0.22f)
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                accent.copy(alpha = 0.14f),
                                secondaryAccent.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
    }
}

@Composable
private fun HudTriggerBadge(
    label: String,
    style: ButtonGlyphStyle,
    accent: Color,
    enabled: Boolean,
    isLeft: Boolean,
    onStep: () -> Unit,
    modifier: Modifier = Modifier,
    generation: ButtonGlyphGeneration = if (style == LocalButtonGlyphStyle.current) {
        LocalButtonGlyphGeneration.current
    } else {
        ButtonGlyphGeneration.defaultFor(style)
    },
    compact: Boolean = false,
    testTag: String? = null
) {
    val view = LocalView.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .alpha(if (enabled) 1f else 0.36f)
            .clip(RoundedCornerShape(6.dp))
            .focusProperties { canFocus = false }
            .clickable {
                if (enabled) {
                    com.infinityfe.app.audio.InfinityAudioBridge.playUiSound(
                        if (isLeft) com.infinityfe.app.audio.UiSoundKind.TAB_PREV
                        else com.infinityfe.app.audio.UiSoundKind.TAB_NEXT
                    )
                    onStep()
                } else {
                    com.infinityfe.app.ui.input.ControllerFeedback.dispatchBoundaryBump(view = view)
                }
            }
            .padding(horizontal = 2.dp, vertical = 1.dp)
    ) {
        ButtonGlyphCap(
            key = label,
            style = style,
            generation = generation,
            accent = accent,
            highlighted = enabled,
            compact = compact
        )
    }
}
