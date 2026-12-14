package com.infinityfe.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.display.ConsoleAlertBanner
import com.infinityfe.app.display.ConsoleAlertKind
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor

/**
 * Slim top-corner handheld console notification pill for hardware events
 * (Low Battery, Charger Connected, Thermal Warm) and quiet post-game playtime return recaps.
 */
@Composable
fun ConsoleNotificationPillOverlay(
    banner: ConsoleAlertBanner?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = banner != null,
        enter = fadeIn(tween(180)) + slideInHorizontally(
            animationSpec = tween(220, easing = FastOutSlowInEasing),
            initialOffsetX = { it / 2 }
        ),
        exit = fadeOut(tween(180)) + slideOutHorizontally(
            animationSpec = tween(180),
            targetOffsetX = { it / 2 }
        ),
        modifier = modifier
    ) {
        val active = banner ?: return@AnimatedVisibility
        val (stripeColor, icon) = when (active.kind) {
            ConsoleAlertKind.PLAYTIME_RETURN -> InfinityColors.Success to Icons.Rounded.Schedule
            ConsoleAlertKind.CHARGING_CONNECTED -> InfinityColors.Success to Icons.Rounded.Bolt
            ConsoleAlertKind.LOW_BATTERY -> InfinityColors.Danger to Icons.Rounded.BatteryAlert
            ConsoleAlertKind.THERMAL_WARM -> InfinityColors.Warning to Icons.Rounded.Thermostat
        }
        val pillShape = RoundedCornerShape(10.dp)

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .widthIn(min = 180.dp, max = 310.dp)
                .clip(pillShape)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            InfinityColors.DrawerSheetTop.copy(alpha = 0.94f),
                            InfinityColors.DrawerSheetBottom.copy(alpha = 0.90f)
                        )
                    )
                )
                .drawBehind {
                    val stroke = 0.75.dp.toPx()
                    drawLine(
                        color = Color.White.copy(alpha = 0.14f),
                        start = Offset(0f, stroke * 0.5f),
                        end = Offset(size.width, stroke * 0.5f),
                        strokeWidth = stroke
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.08f),
                        start = Offset(0f, size.height - stroke * 0.5f),
                        end = Offset(size.width, size.height - stroke * 0.5f),
                        strokeWidth = stroke
                    )
                }
                .focusProperties { canFocus = false }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() }
                .padding(start = 6.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)
                .testTag("console_notification_pill_${active.kind.name.lowercase()}")
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(stripeColor)
            )
            Icon(
                imageVector = icon,
                contentDescription = active.title,
                tint = stripeColor,
                modifier = Modifier.size(18.dp)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(1.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Text(
                    text = active.title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = 11.sp,
                        letterSpacing = 0.5.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = active.detail,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 10.5.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = stripeColor.copy(alpha = 0.95f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Crisp ~1-second handheld cold-boot wake splash showing the glowing shortened `INFINITY`
 * lockup over matte slate on Display 0 and a synced cross-hinge glow bridge on Display 1.
 */
@Composable
fun ColdBootWakeSplashOverlay(
    visible: Boolean,
    isSecondaryCompanionOnly: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val secondary = LocalSecondaryAccentColor.current

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(140)),
        exit = fadeOut(tween(240)),
        modifier = modifier.fillMaxSize()
    ) {
        val logoScale = remember { Animatable(0.88f) }
        val logoAlpha = remember { Animatable(0f) }
        val glowProgress = remember { Animatable(0.25f) }

        LaunchedEffect(Unit) {
            logoAlpha.animateTo(1f, animationSpec = tween(220))
            logoScale.animateTo(1.0f, animationSpec = tween(420, easing = FastOutSlowInEasing))
            glowProgress.animateTo(1f, animationSpec = tween(680, easing = FastOutSlowInEasing))
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(InfinityColors.ObsidianBase)
                .drawBehind {
                    val center = if (isSecondaryCompanionOnly) {
                        Offset(size.width * 0.5f, 0f)
                    } else {
                        Offset(size.width * 0.5f, size.height * 0.52f)
                    }
                    val radius = (maxOf(size.width, size.height) * (0.42f + 0.34f * glowProgress.value))
                        .coerceAtLeast(1f)
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFA855F7).copy(alpha = if (isSecondaryCompanionOnly) 0.16f else 0.20f),
                                accent.copy(alpha = if (isSecondaryCompanionOnly) 0.20f else 0.24f),
                                secondary.copy(alpha = 0.10f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = radius
                        )
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() }
                .testTag(if (isSecondaryCompanionOnly) "cold_boot_splash_secondary" else "cold_boot_splash_primary")
        ) {
            if (isSecondaryCompanionOnly) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.graphicsLayer {
                        alpha = logoAlpha.value * 0.85f
                    }
                ) {
                    InfinityBrandMark(
                        width = 64.dp,
                        height = 34.dp,
                        accent = accent,
                        showAmbientHalo = false,
                        contentDescriptionText = "Infinity"
                    )
                    Text(
                        text = "SYSTEM READY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityDisplayFont,
                            fontSize = 10.sp,
                            letterSpacing = 2.4.sp
                        ),
                        color = InfinityColors.TextMuted
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.graphicsLayer {
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                        alpha = logoAlpha.value
                    }
                ) {
                    InfinityFullLogoLockup(
                        width = 216.dp,
                        showAmbientHalo = false,
                        contentDescriptionText = "Infinity"
                    )
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        accent.copy(alpha = 0.90f),
                                        InfinityColors.Success.copy(alpha = 0.90f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }
            }
        }
    }
}
