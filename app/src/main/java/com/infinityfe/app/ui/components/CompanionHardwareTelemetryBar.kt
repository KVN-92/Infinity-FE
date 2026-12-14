package com.infinityfe.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.display.CompanionHardwareTelemetry
import com.infinityfe.app.display.TelemetryThermalLevel
import com.infinityfe.app.display.classifyCpuThermalLevel
import com.infinityfe.app.display.classifyFanThermalLevel
import com.infinityfe.app.display.classifyGpuThermalLevel
import com.infinityfe.app.display.classifyPowerThermalLevel
import com.infinityfe.app.display.classifyRamThermalLevel
import com.infinityfe.app.display.classifyTempThermalLevel
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Clean monochrome SteamOS slate/white palette for Display 1 Hardware Telemetry Bar.
 * All stats stay neutral white/slate during normal operation and turn Danger Red strictly when HOT.
 */
object CompanionTelemetryPalette {
    val NormalValue = InfinityColors.TextPrimary
    val NormalBar = InfinityColors.SteamSteel
    val HotAlert = InfinityColors.Danger
}

data class TelemetryGaugeSlot(
    val id: String,
    val label: String,
    val valueText: String,
    val icon: ImageVector,
    val statColor: Color,
    val level: TelemetryThermalLevel,
    val fillFraction: Float
) {
    val isHot: Boolean get() = level == TelemetryThermalLevel.HOT
}

fun buildCompanionTelemetrySlots(telemetry: CompanionHardwareTelemetry): List<TelemetryGaugeSlot> = buildList {
    telemetry.tempCelsius?.let { temp ->
        val level = classifyTempThermalLevel(temp)
        add(
            TelemetryGaugeSlot(
                id = "temp",
                label = "TEMP",
                valueText = "${temp.roundToInt()}°C",
                icon = Icons.Rounded.Thermostat,
                statColor = if (level == TelemetryThermalLevel.HOT) CompanionTelemetryPalette.HotAlert else CompanionTelemetryPalette.NormalValue,
                level = level,
                fillFraction = ((temp - 25f) / 60f).coerceIn(0.12f, 1f)
            )
        )
    }
    telemetry.fanPercent?.let { fan ->
        val level = classifyFanThermalLevel(fan)
        add(
            TelemetryGaugeSlot(
                id = "fan",
                label = "FAN",
                valueText = "$fan%",
                icon = Icons.Rounded.Air,
                statColor = if (level == TelemetryThermalLevel.HOT) CompanionTelemetryPalette.HotAlert else CompanionTelemetryPalette.NormalValue,
                level = level,
                fillFraction = (fan / 100f).coerceIn(0.08f, 1f)
            )
        )
    }
    telemetry.cpuClockGhz?.let { ghz ->
        val level = classifyCpuThermalLevel(ghz, telemetry.tempCelsius)
        add(
            TelemetryGaugeSlot(
                id = "cpu",
                label = "CPU",
                valueText = String.format(Locale.US, "%.2fG", ghz),
                icon = Icons.Rounded.Memory,
                statColor = if (level == TelemetryThermalLevel.HOT) CompanionTelemetryPalette.HotAlert else CompanionTelemetryPalette.NormalValue,
                level = level,
                fillFraction = (ghz / 3.4f).coerceIn(0.12f, 1f)
            )
        )
    }
    telemetry.gpuClockMhz?.let { mhz ->
        val level = classifyGpuThermalLevel(mhz)
        add(
            TelemetryGaugeSlot(
                id = "gpu",
                label = "GPU",
                valueText = "${mhz}M",
                icon = Icons.Rounded.Speed,
                statColor = if (level == TelemetryThermalLevel.HOT) CompanionTelemetryPalette.HotAlert else CompanionTelemetryPalette.NormalValue,
                level = level,
                fillFraction = (mhz / 950f).coerceIn(0.12f, 1f)
            )
        )
    }
    telemetry.powerWatts?.let { watts ->
        val level = classifyPowerThermalLevel(watts)
        add(
            TelemetryGaugeSlot(
                id = "pwr",
                label = "PWR",
                valueText = String.format(Locale.US, "%.1fW", watts),
                icon = Icons.Rounded.Bolt,
                statColor = if (level == TelemetryThermalLevel.HOT) CompanionTelemetryPalette.HotAlert else CompanionTelemetryPalette.NormalValue,
                level = level,
                fillFraction = (watts / 18f).coerceIn(0.10f, 1f)
            )
        )
    }
    telemetry.ramUsedGb?.let { usedGb ->
        val totalGb = telemetry.ramTotalGb
        val ratio = if (totalGb != null && totalGb > 0f) (usedGb / totalGb) else (usedGb / 8f)
        val level = classifyRamThermalLevel(usedGb, totalGb)
        add(
            TelemetryGaugeSlot(
                id = "ram",
                label = "RAM",
                valueText = String.format(Locale.US, "%.1fG", usedGb),
                icon = Icons.Rounded.DeveloperBoard,
                statColor = if (level == TelemetryThermalLevel.HOT) CompanionTelemetryPalette.HotAlert else CompanionTelemetryPalette.NormalValue,
                level = level,
                fillFraction = ratio.coerceIn(0.10f, 1f)
            )
        )
    }
}

/**
 * Clean monochrome SteamOS Hardware Telemetry Bar pinned at the top of Display 1 (3.92" Companion).
 * Renders crisp white values over matte slate chips and slim steel progress bars, turning red ONLY
 * on tiles currently exceeding their HOT thermal alert threshold.
 */
@Composable
fun CompanionHardwareTelemetryBar(
    telemetry: CompanionHardwareTelemetry,
    @Suppress("UNUSED_PARAMETER") accent: Color,
    modifier: Modifier = Modifier
) {
    if (!telemetry.hasAnyReadableMetric) return
    val slots = remember(telemetry) { buildCompanionTelemetrySlots(telemetry) }
    if (slots.isEmpty()) return

    val anyHot = remember(slots) { slots.any { it.isHot } }
    val hotBorderAlpha = if (anyHot) {
        val pulse = rememberInfiniteTransition(label = "telemetryHotPulse")
        val animated by pulse.animateFloat(
            initialValue = 0.42f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 620, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "telemetryHotAlpha"
        )
        animated
    } else {
        0f
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(InfinityColors.ObsidianBase.copy(alpha = 0.96f))
            .focusProperties { canFocus = false }
            .testTag("companion_hardware_telemetry_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            slots.forEach { slot ->
                val borderColor = if (slot.isHot) {
                    InfinityColors.Danger.copy(alpha = hotBorderAlpha)
                } else {
                    InfinityColors.HairlineBorder
                }
                val borderWidth = if (slot.isHot) 1.5.dp else 0.85.dp
                val barColor = if (slot.isHot) InfinityColors.Danger else CompanionTelemetryPalette.NormalBar
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = InfinityColors.ObsidianContainer.copy(alpha = 0.92f),
                    border = BorderStroke(borderWidth, borderColor),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("companion_telemetry_pill_${slot.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (slot.isHot) {
                                    Modifier.background(InfinityColors.Danger.copy(alpha = 0.12f))
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 4.dp, vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.5.dp)
                    ) {
                        Text(
                            text = slot.valueText,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 11.5.sp,
                                lineHeight = 13.sp,
                                letterSpacing = (-0.2).sp
                            ),
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.ExtraBold,
                            color = slot.statColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                        ) {
                            Icon(
                                imageVector = slot.icon,
                                contentDescription = slot.label,
                                tint = if (slot.isHot) InfinityColors.Danger else InfinityColors.TextSecondary,
                                modifier = Modifier.size(9.5.dp)
                            )
                            Text(
                                text = slot.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.sp,
                                    lineHeight = 9.5.sp,
                                    letterSpacing = 0.4.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = if (slot.isHot) InfinityColors.Danger else InfinityColors.TextSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(InfinityColors.TrackGraphite)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(slot.fillFraction)
                                    .height(2.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(barColor)
                            )
                        }
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            InfinityColors.HairlineBorder,
                            Color.Transparent
                        )
                    )
                )
        )
    }
}
