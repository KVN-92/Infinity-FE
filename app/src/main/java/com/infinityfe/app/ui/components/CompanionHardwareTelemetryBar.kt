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
 * Dedicated 6-color coding palette for the enlarged Display 1 Hardware Telemetry Bar.
 * Each stat retains its signature color permanently; only HOT sensors pulse a Danger Red border.
 */
object CompanionTelemetryPalette {
    val TempCoral = Color(0xFFFB7185)
    val FanCyan = Color(0xFF22D3EE)
    val CpuViolet = Color(0xFFA855F7)
    val GpuPink = Color(0xFFEC4899)
    val PowerAmber = Color(0xFFF59E0B)
    val RamEmerald = Color(0xFF10B981)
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
        add(
            TelemetryGaugeSlot(
                id = "temp",
                label = "TEMP",
                valueText = "${temp.roundToInt()}°C",
                icon = Icons.Rounded.Thermostat,
                statColor = CompanionTelemetryPalette.TempCoral,
                level = classifyTempThermalLevel(temp),
                fillFraction = ((temp - 25f) / 60f).coerceIn(0.12f, 1f)
            )
        )
    }
    telemetry.fanPercent?.let { fan ->
        add(
            TelemetryGaugeSlot(
                id = "fan",
                label = "FAN",
                valueText = "$fan%",
                icon = Icons.Rounded.Air,
                statColor = CompanionTelemetryPalette.FanCyan,
                level = classifyFanThermalLevel(fan),
                fillFraction = (fan / 100f).coerceIn(0.08f, 1f)
            )
        )
    }
    telemetry.cpuClockGhz?.let { ghz ->
        add(
            TelemetryGaugeSlot(
                id = "cpu",
                label = "CPU",
                valueText = String.format(Locale.US, "%.2fG", ghz),
                icon = Icons.Rounded.Memory,
                statColor = CompanionTelemetryPalette.CpuViolet,
                level = classifyCpuThermalLevel(ghz, telemetry.tempCelsius),
                fillFraction = (ghz / 3.4f).coerceIn(0.12f, 1f)
            )
        )
    }
    telemetry.gpuClockMhz?.let { mhz ->
        add(
            TelemetryGaugeSlot(
                id = "gpu",
                label = "GPU",
                valueText = "${mhz}M",
                icon = Icons.Rounded.Speed,
                statColor = CompanionTelemetryPalette.GpuPink,
                level = classifyGpuThermalLevel(mhz),
                fillFraction = (mhz / 950f).coerceIn(0.12f, 1f)
            )
        )
    }
    telemetry.powerWatts?.let { watts ->
        add(
            TelemetryGaugeSlot(
                id = "pwr",
                label = "PWR",
                valueText = String.format(Locale.US, "%.1fW", watts),
                icon = Icons.Rounded.Bolt,
                statColor = CompanionTelemetryPalette.PowerAmber,
                level = classifyPowerThermalLevel(watts),
                fillFraction = (watts / 18f).coerceIn(0.10f, 1f)
            )
        )
    }
    telemetry.ramUsedGb?.let { usedGb ->
        val totalGb = telemetry.ramTotalGb
        val ratio = if (totalGb != null && totalGb > 0f) (usedGb / totalGb) else (usedGb / 8f)
        add(
            TelemetryGaugeSlot(
                id = "ram",
                label = "RAM",
                valueText = String.format(Locale.US, "%.1fG", usedGb),
                icon = Icons.Rounded.DeveloperBoard,
                statColor = CompanionTelemetryPalette.RamEmerald,
                level = classifyRamThermalLevel(usedGb, totalGb),
                fillFraction = ratio.coerceIn(0.10f, 1f)
            )
        )
    }
}

/**
 * Enlarged single-row Hardware Telemetry Bar pinned at the top of Display 1 (3.92" Companion).
 * Renders large stacked values over crisp labels with dedicated 6-color coding and slim mini
 * progress bars. Pulses a Danger Red border ONLY on tiles currently exceeding their HOT threshold.
 */
@Composable
fun CompanionHardwareTelemetryBar(
    telemetry: CompanionHardwareTelemetry,
    accent: Color,
    modifier: Modifier = Modifier
) {
    if (!telemetry.hasAnyReadableMetric) return
    val slots = remember(telemetry) { buildCompanionTelemetrySlots(telemetry) }
    if (slots.isEmpty()) return

    val anyHot = remember(slots) { slots.any { it.isHot } }
    val hotBorderAlpha = if (anyHot) {
        val pulse = rememberInfiniteTransition(label = "telemetryHotPulse")
        val animated by pulse.animateFloat(
            initialValue = 0.38f,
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
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        InfinityColors.ObsidianBase.copy(alpha = 0.96f),
                        InfinityColors.ObsidianContainer.copy(alpha = 0.84f)
                    )
                )
            )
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
                    slot.statColor.copy(alpha = 0.48f)
                }
                val borderWidth = if (slot.isHot) 1.5.dp else 0.9.dp
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = InfinityColors.ObsidianBase.copy(alpha = 0.88f),
                    border = BorderStroke(borderWidth, borderColor),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("companion_telemetry_pill_${slot.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        slot.statColor.copy(alpha = if (slot.isHot) 0.14f else 0.08f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(horizontal = 4.dp, vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.5.dp)
                    ) {
                        // Compact stacked live readout in the stat's fixed signature color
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
                        // Crisp icon + label row underneath
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                        ) {
                            Icon(
                                imageVector = slot.icon,
                                contentDescription = slot.label,
                                tint = slot.statColor.copy(alpha = 0.92f),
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
                                color = InfinityColors.TextSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        // Thin mini progress bar underneath each tile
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
                                    .background(slot.statColor)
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
                            accent.copy(alpha = 0.30f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}
