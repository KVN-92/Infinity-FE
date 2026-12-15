package com.infinityfe.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.audio.InfinityAudioBridge
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.display.DeviceTelemetry
import com.infinityfe.app.ui.theme.InfinityBrandWordmarkFont
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.LocalUse24HourClock

/**
 * Formats raw `HH:mm` telemetry clock strings into either 12-hour (`2:30 PM`, default) or
 * 24-hour (`14:30`) display text for the HUD and dimmed overlays.
 */
fun formatHudClockText(rawClockText: String, use24HourClock: Boolean): String {
    val trimmed = rawClockText.trim()
    if (trimmed.isEmpty() || use24HourClock) return trimmed
    if (trimmed.contains("AM", ignoreCase = true) || trimmed.contains("PM", ignoreCase = true)) {
        return trimmed
    }
    val colonIdx = trimmed.indexOf(':')
    if (colonIdx <= 0 || colonIdx >= trimmed.lastIndex) return trimmed
    val hour24 = trimmed.substring(0, colonIdx).toIntOrNull() ?: return trimmed
    val minutePart = trimmed.substring(colonIdx + 1).take(2)
    if (hour24 !in 0..23 || minutePart.length != 2 || minutePart.toIntOrNull() == null) {
        return trimmed
    }
    val meridiem = if (hour24 >= 12) "PM" else "AM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return "$hour12:$minutePart $meridiem"
}

/**
 * Stylized Orbitron top-left page name indicator shown across the 5 main pages (replaces the
 * removed top-left Infinity logo; the Infinity logo now lives exclusively in the left Pages menu).
 */
@Composable
fun HudPageNameCornerLabel(
    pageName: String,
    modifier: Modifier = Modifier,
    accent: Color = LocalAccentColor.current,
    onClick: (() -> Unit)? = null
) {
    val metrics = LocalThorDisplayMetrics.current
    val compact = metrics.isCompactDisplay || metrics.compactHud
    val accentGlowShadow = Shadow(
        color = accent.copy(alpha = 0.50f),
        offset = Offset(0f, 0f),
        blurRadius = 12f
    )
    val crispTitleColor = lerp(Color.White, accent, 0.20f)
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .height(if (compact) 30.dp else 34.dp)
            .clip(RoundedCornerShape(8.dp))
            .focusProperties { canFocus = false }
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        InfinityAudioBridge.playUiSound(UiSoundKind.TAB_NEXT)
                        onClick()
                    }
                } else Modifier
            )
            .padding(horizontal = 3.dp)
            .testTag("hud_page_name_corner_label")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(if (compact) 14.dp else 17.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                lerp(accent, Color.White, 0.25f),
                                accent.copy(alpha = 0.55f)
                            )
                        )
                    )
            )
            Text(
                text = pageName.uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = InfinityBrandWordmarkFont,
                    fontSize = if (compact) 15.sp else 17.sp,
                    letterSpacing = if (compact) 1.5.sp else 1.85.sp,
                    shadow = accentGlowShadow
                ),
                fontWeight = FontWeight.Bold,
                color = crispTitleColor,
                maxLines = 1
            )
        }
    }
}

/**
 * Glowing ∞ Infinity-FE HUD mark kept for non-page chrome if referenced directly.
 */
@Composable
fun HudGlowingInfinityMark(
    modifier: Modifier = Modifier,
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(999.dp)
    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 0.9.dp,
            brush = Brush.linearGradient(
                listOf(accent.copy(alpha = 0.62f), secondaryAccent.copy(alpha = 0.34f))
            )
        ),
        modifier = modifier
            .height(32.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        lerp(InfinityColors.GlassSurfaceTop, accent, 0.14f),
                        InfinityColors.GlassSurfaceBottom
                    )
                )
            )
            .focusProperties { canFocus = false }
            .then(
                if (onClick != null) {
                    Modifier.clickable {
                        InfinityAudioBridge.playUiSound(UiSoundKind.TAB_NEXT)
                        onClick()
                    }
                } else Modifier
            )
            .testTag("hud_glowing_infinity_mark")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 9.dp)
        ) {
            InfinityBrandMark(
                width = 28.dp,
                height = 15.dp,
                accent = accent,
                showAmbientHalo = true,
                contentDescriptionText = "Infinity Launcher"
            )
        }
    }
}

/**
 * Custom Canvas battery shell whose internal bar smoothly drains as battery percentage lowers,
 * shifting to amber below 25%, red below 15%, and emerald green while charging.
 */
@Composable
fun HudDrainingBatteryIcon(
    batteryPercent: Int,
    isCharging: Boolean,
    tint: Color,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val clampedPct = batteryPercent.coerceIn(0, 100)
    val fillFraction = clampedPct / 100f
    val description = if (isCharging) "Charging $clampedPct%" else "Battery $clampedPct%"

    Canvas(
        modifier = modifier
            .width(if (compact) 21.dp else 24.dp)
            .height(if (compact) 11.dp else 12.5.dp)
            .semantics { contentDescription = description }
            .testTag("hud_draining_battery_icon")
    ) {
        val strokePx = 1.35.dp.toPx()
        val capWidth = 2.1.dp.toPx()
        val capGap = 1.1.dp.toPx()
        val bodyWidth = (size.width - capWidth - capGap).coerceAtLeast(6f)
        val bodyHeight = size.height
        val cornerPx = 2.4.dp.toPx()

        // Outer battery shell outline
        drawRoundRect(
            color = tint.copy(alpha = 0.88f),
            topLeft = Offset(strokePx * 0.5f, strokePx * 0.5f),
            size = Size(bodyWidth - strokePx, bodyHeight - strokePx),
            cornerRadius = CornerRadius(cornerPx, cornerPx),
            style = Stroke(width = strokePx)
        )

        // Subtle dark interior track so empty capacity reads unmistakably on bright covers
        val innerPad = strokePx + 1.15.dp.toPx()
        val innerMaxWidth = (bodyWidth - innerPad * 2f).coerceAtLeast(1f)
        val innerHeight = (bodyHeight - innerPad * 2f).coerceAtLeast(1f)
        drawRoundRect(
            color = Color.White.copy(alpha = 0.14f),
            topLeft = Offset(innerPad, innerPad),
            size = Size(innerMaxWidth, innerHeight),
            cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
        )

        // Proportional draining fill bar
        if (fillFraction > 0.005f) {
            val fillWidth = (innerMaxWidth * fillFraction).coerceAtLeast(1.4.dp.toPx().coerceAtMost(innerMaxWidth))
            drawRoundRect(
                color = tint,
                topLeft = Offset(innerPad, innerPad),
                size = Size(fillWidth, innerHeight),
                cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
            )
        }

        // Right-side positive battery terminal cap
        val capHeight = bodyHeight * 0.44f
        val capTop = (bodyHeight - capHeight) * 0.5f
        drawRoundRect(
            color = tint.copy(alpha = 0.88f),
            topLeft = Offset(bodyWidth + capGap * 0.5f, capTop),
            size = Size(capWidth, capHeight),
            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
        )
    }
}

/**
 * Borderless floating top-right status HUD:
 * Crisp Wi-Fi, dynamically draining color-coded Battery, and 12h/24h Clock indicators with soft dark
 * drop shadow so they float effortlessly over full-bleed blurred cover art.
 */
@Composable
fun ConsoleCornerHud(
    telemetry: DeviceTelemetry,
    modifier: Modifier = Modifier,
    activeChildProfileName: String? = null,
    childRemainingTimeLabel: String? = null,
    isGuestModeLocked: Boolean = false,
    hasActiveTransfers: Boolean = false,
    onRequestParentPinExit: (() -> Unit)? = null,
    onOpenQuickControls: (() -> Unit)? = null
) {
    val metrics = LocalThorDisplayMetrics.current
    val compact = metrics.isCompactDisplay || metrics.compactHud
    val accent = LocalAccentColor.current
    val use24HourClock = LocalUse24HourClock.current
    val textShadow = Shadow(
        color = Color.Black.copy(alpha = 0.82f),
        offset = Offset(0f, 1.5f),
        blurRadius = 6f
    )
    val batteryTint = when {
        telemetry.isCharging -> InfinityColors.Success
        telemetry.batteryPercent < 15 -> InfinityColors.Danger
        telemetry.batteryPercent < 25 -> InfinityColors.Warning
        else -> Color.White.copy(alpha = 0.94f)
    }
    val wifiTint = if (telemetry.isWifiConnected) {
        lerp(Color.White, accent, 0.35f).copy(alpha = 0.95f)
    } else {
        InfinityColors.TextMuted
    }
    val formattedClock = remember(telemetry.clockText, use24HourClock) {
        formatHudClockText(telemetry.clockText, use24HourClock)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp),
        modifier = modifier
            .padding(
                end = if (compact) 10.dp else 16.dp,
                top = if (compact) 8.dp else 11.dp
            )
            .focusProperties { canFocus = false }
            .then(
                if (onOpenQuickControls != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        InfinityAudioBridge.playUiSound(UiSoundKind.TAB_NEXT)
                        onOpenQuickControls()
                    }
                } else Modifier
            )
            .testTag("console_corner_hud")
    ) {
        if (activeChildProfileName != null) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = InfinityColors.GlassSurfaceTop,
                border = BorderStroke(0.8.dp, InfinityColors.WizardCoral.copy(alpha = 0.65f)),
                modifier = Modifier.testTag("hud_child_mode_capsule")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = InfinityColors.WizardCoral,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = listOfNotNull(activeChildProfileName, childRemainingTimeLabel).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1
                    )
                    if (onRequestParentPinExit != null) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Parent PIN Unlock",
                            tint = InfinityColors.TextSecondary,
                            modifier = Modifier
                                .size(13.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { onRequestParentPinExit() }
                                .testTag("hud_child_mode_unlock_button")
                        )
                    }
                }
            }
        } else if (isGuestModeLocked) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = InfinityColors.GlassSurfaceTop,
                border = BorderStroke(0.8.dp, InfinityColors.Warning.copy(alpha = 0.55f)),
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
                        modifier = Modifier.size(10.dp)
                    )
                    if (!compact) {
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

        // Subtle pulsing cyan dot when ROM downloads or artwork scraping are active
        if (hasActiveTransfers) {
            val pulseTransition = rememberInfiniteTransition(label = "hudTransferPulse")
            val dotAlpha by pulseTransition.animateFloat(
                initialValue = 0.40f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 820, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "hudTransferDotAlpha"
            )
            Box(
                modifier = Modifier
                    .size(6.5.dp)
                    .clip(CircleShape)
                    .background(InfinityColors.SteamCoolBlue.copy(alpha = dotAlpha))
                    .testTag("hud_active_download_dot")
            )
        }

        // Zero-permission Bluetooth icon when wireless audio or external controller is linked
        if (telemetry.isBluetoothConnected) {
            Icon(
                imageVector = Icons.Rounded.BluetoothConnected,
                contentDescription = "Bluetooth Connected",
                tint = lerp(Color.White, InfinityColors.SteamCoolBlue, 0.45f).copy(alpha = 0.95f),
                modifier = Modifier
                    .size(if (compact) 13.dp else 14.dp)
                    .testTag("hud_bluetooth_connected_icon")
            )
        }

        // Borderless crisp Wi-Fi icon
        Icon(
            imageVector = if (telemetry.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
            contentDescription = if (telemetry.isWifiConnected) "Wi-Fi Connected" else "Wi-Fi Offline",
            tint = wifiTint,
            modifier = Modifier.size(if (compact) 13.dp else 14.dp)
        )

        // Draining proportional Battery icon + charging bolt + %
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            HudDrainingBatteryIcon(
                batteryPercent = telemetry.batteryPercent,
                isCharging = telemetry.isCharging,
                tint = batteryTint,
                compact = compact
            )
            if (telemetry.isCharging) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = "Charging Active",
                    tint = InfinityColors.Success,
                    modifier = Modifier
                        .size(if (compact) 11.dp else 12.dp)
                        .testTag("hud_charging_bolt_icon")
                )
            }
            Text(
                text = "${telemetry.batteryPercent}%",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = "tnum",
                    fontSize = if (compact) 10.sp else 11.sp,
                    shadow = textShadow
                ),
                fontFamily = InfinityMonoFont,
                fontWeight = FontWeight.SemiBold,
                color = batteryTint
            )
        }

        // Borderless crisp white clock formatted per 12h/24h setting
        if (formattedClock.isNotBlank()) {
            Text(
                text = formattedClock,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum",
                    fontSize = if (compact) 11.sp else 12.sp,
                    shadow = textShadow
                ),
                fontFamily = InfinityMonoFont,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.96f),
                modifier = Modifier.testTag("hud_clock_text")
            )
        }
    }
}
