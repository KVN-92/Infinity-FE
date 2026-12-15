package com.infinityfe.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatteryStd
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.display.DeviceTelemetry
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import com.infinityfe.app.audio.InfinityAudioBridge
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor

/**
 * Minimal top-left page name indicator shown across the 5 main pages (replaces the removed
 * top-left Infinity logo; the Infinity logo now lives exclusively in the left Pages menu).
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
    val textShadow = Shadow(
        color = Color.Black.copy(alpha = 0.80f),
        offset = Offset(0f, 1.2f),
        blurRadius = 5f
    )
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(6.dp))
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
            .padding(horizontal = 2.dp)
            .testTag("hud_page_name_corner_label")
    ) {
        Text(
            text = pageName.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = com.infinityfe.app.ui.theme.InfinityDisplayFont,
                fontSize = if (compact) 11.sp else 12.sp,
                letterSpacing = 1.15.sp,
                shadow = textShadow
            ),
            fontWeight = FontWeight.SemiBold,
            color = lerp(InfinityColors.TextSecondary, Color.White, 0.58f),
            maxLines = 1
        )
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
 * Borderless floating top-right status HUD:
 * Crisp Wi-Fi, color-coded Battery, and monospace Clock indicators with soft dark drop shadow so they float
 * effortlessly over full-bleed blurred cover art without reserving a full-width top bar.
 * Discreetly includes Child Mode / Guest Lock status pill only when active.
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
    val textShadow = Shadow(
        color = Color.Black.copy(alpha = 0.82f),
        offset = Offset(0f, 1.5f),
        blurRadius = 6f
    )
    val batteryTint = when {
        telemetry.batteryPercent < 15 -> InfinityColors.Danger
        telemetry.isCharging -> InfinityColors.Success
        else -> Color.White.copy(alpha = 0.94f)
    }
    val wifiTint = if (telemetry.isWifiConnected) {
        lerp(Color.White, accent, 0.35f).copy(alpha = 0.95f)
    } else {
        InfinityColors.TextMuted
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

        // Borderless crisp Battery icon + charging bolt + %
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = when {
                    telemetry.isCharging -> Icons.Rounded.BatteryChargingFull
                    telemetry.batteryPercent >= 90 -> Icons.Rounded.BatteryFull
                    else -> Icons.Rounded.BatteryStd
                },
                contentDescription = if (telemetry.isCharging) "Charging" else "Battery",
                tint = batteryTint,
                modifier = Modifier.size(if (compact) 13.dp else 14.dp)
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

        // Borderless crisp white clock with soft dark shadow
        if (telemetry.clockText.isNotBlank()) {
            Text(
                text = telemetry.clockText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum",
                    fontSize = if (compact) 11.sp else 12.sp,
                    shadow = textShadow
                ),
                fontFamily = InfinityMonoFont,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.96f)
            )
        }
    }
}
