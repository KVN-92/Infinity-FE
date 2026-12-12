package com.infinityfe.app.ui.components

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

private data class TelemetryGaugeSlot(
    val id: String,
    val label: String,
    val valueText: String,
    val icon: ImageVector,
    val level: TelemetryThermalLevel,
    val fillFraction: Float
)

private fun thermalLevelColor(level: TelemetryThermalLevel): Color = when (level) {
    TelemetryThermalLevel.COOL -> InfinityColors.EnabledGreen
    TelemetryThermalLevel.WARM -> InfinityColors.Warning
    TelemetryThermalLevel.HOT -> InfinityColors.Danger
}

/**
 * Slim (~30dp) dedicated hardware telemetry bar pinned at the top of Display 1 (Companion).
 * Renders color-coded mini gauge pills for every readable real-hardware sensor and cleanly
 * auto-hides any SELinux-blocked or unavailable kernel sensor slots.
 */
@Composable
fun CompanionHardwareTelemetryBar(
    telemetry: CompanionHardwareTelemetry,
    accent: Color,
    modifier: Modifier = Modifier
) {
    if (!telemetry.hasAnyReadableMetric) return

    val slots = buildList {
        telemetry.tempCelsius?.let { temp ->
            add(
                TelemetryGaugeSlot(
                    id = "temp",
                    label = "TEMP",
                    valueText = "${temp.roundToInt()}°C",
                    icon = Icons.Rounded.Thermostat,
                    level = classifyTempThermalLevel(temp),
                    fillFraction = ((temp - 25f) / 60f).coerceIn(0.15f, 1f)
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
                    level = classifyCpuThermalLevel(ghz),
                    fillFraction = (ghz / 3.4f).coerceIn(0.15f, 1f)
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
                    level = classifyGpuThermalLevel(mhz),
                    fillFraction = (mhz / 950f).coerceIn(0.15f, 1f)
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
                    level = classifyPowerThermalLevel(watts),
                    fillFraction = (watts / 18f).coerceIn(0.12f, 1f)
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
                    level = classifyRamThermalLevel(usedGb, totalGb),
                    fillFraction = ratio.coerceIn(0.12f, 1f)
                )
            )
        }
    }

    if (slots.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        InfinityColors.ObsidianBase.copy(alpha = 0.94f),
                        InfinityColors.ObsidianContainer.copy(alpha = 0.80f)
                    )
                )
            )
            .focusProperties { canFocus = false }
            .testTag("companion_hardware_telemetry_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            slots.forEach { slot ->
                val pillColor = thermalLevelColor(slot.level)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = InfinityColors.ObsidianBase.copy(alpha = 0.82f),
                    border = BorderStroke(0.9.dp, pillColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .testTag("companion_telemetry_pill_${slot.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = slot.icon,
                                contentDescription = slot.label,
                                tint = pillColor,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = slot.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.5.sp,
                                    lineHeight = 10.sp,
                                    letterSpacing = 0.25.sp
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = InfinityColors.TextMuted,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = slot.valueText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    lineHeight = 11.sp
                                ),
                                fontFamily = InfinityMonoFont,
                                fontWeight = FontWeight.Bold,
                                color = pillColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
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
                                    .background(pillColor)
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
                            accent.copy(alpha = 0.28f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}
