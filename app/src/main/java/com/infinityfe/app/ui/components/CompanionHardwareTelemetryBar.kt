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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
 * Color-coded Cool-Tech sensor palette for the Display 1 Hardware Telemetry Bar.
 * Each sensor uses a distinct anodized tech hue, elevating to Amber when WARM (Temp)
 * and Danger Red strictly when HOT.
 */
object CompanionTelemetryPalette {
    val TempCool = Color(0xFF22D3EE)
    val TempWarm = Color(0xFFF59E0B)
    val FanSky = Color(0xFF38BDF8)
    val CpuCobalt = Color(0xFF60A5FA)
    val GpuTeal = Color(0xFF2DD4BF)
    val PowerAmber = Color(0xFFFBBF24)
    val RamIndigo = Color(0xFF818CF8)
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
        val color = when (level) {
            TelemetryThermalLevel.HOT -> CompanionTelemetryPalette.HotAlert
            TelemetryThermalLevel.WARM -> CompanionTelemetryPalette.TempWarm
            TelemetryThermalLevel.COOL -> CompanionTelemetryPalette.TempCool
        }
        add(
            TelemetryGaugeSlot(
                id = "temp",
                label = "TEMP",
                valueText = "${temp.roundToInt()}°C",
                icon = Icons.Rounded.Thermostat,
                statColor = color,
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
                statColor = if (level == TelemetryThermalLevel.HOT) CompanionTelemetryPalette.HotAlert else CompanionTelemetryPalette.FanSky,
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
                statColor = if (level == TelemetryThermalLevel.HOT) CompanionTelemetryPalette.HotAlert else CompanionTelemetryPalette.CpuCobalt,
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
                statColor = if (level == TelemetryThermalLevel.HOT) CompanionTelemetryPalette.HotAlert else CompanionTelemetryPalette.GpuTeal,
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
                statColor = if (level == TelemetryThermalLevel.HOT) CompanionTelemetryPalette.HotAlert else CompanionTelemetryPalette.PowerAmber,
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
                statColor = if (level == TelemetryThermalLevel.HOT) CompanionTelemetryPalette.HotAlert else CompanionTelemetryPalette.RamIndigo,
                level = level,
                fillFraction = ratio.coerceIn(0.10f, 1f)
            )
        )
    }
}

/**
 * Color-coded Smoked-Glass Hardware Telemetry Bar pinned at the top of Display 1 (3.92" Companion).
 * Renders colored sensor icons, crisp tabular JetBrains Mono readouts, and glowing micro-bars,
 * pulsing Danger Red strictly on tiles exceeding their HOT thermal alert threshold.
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
                val sensorColor = slot.statColor
                val pillShape = RoundedCornerShape(8.dp)
                val borderStroke = if (slot.isHot) {
                    BorderStroke(1.5.dp, InfinityColors.Danger.copy(alpha = hotBorderAlpha))
                } else {
                    BorderStroke(
                        width = 0.9.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                InfinityColors.TopLitRimWhite,
                                sensorColor.copy(alpha = 0.30f),
                                InfinityColors.HairlineBorder
                            )
                        )
                    )
                }
                Surface(
                    shape = pillShape,
                    color = Color.Transparent,
                    border = borderStroke,
                    modifier = Modifier
                        .weight(1f)
                        .clip(pillShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    InfinityColors.SmokedGlassTop,
                                    InfinityColors.SmokedGlassBottom
                                )
                            )
                        )
                        .testTag("companion_telemetry_pill_${slot.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (slot.isHot) {
                                    Modifier.background(InfinityColors.Danger.copy(alpha = 0.14f))
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 4.5.dp, vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.5.dp)
                    ) {
                        Text(
                            text = slot.valueText,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 11.5.sp,
                                lineHeight = 13.sp,
                                letterSpacing = (-0.2).sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (slot.isHot) InfinityColors.Danger else InfinityColors.TextPrimary,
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
                                tint = sensorColor,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = slot.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.sp,
                                    lineHeight = 9.5.sp,
                                    letterSpacing = 0.4.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = sensorColor.copy(alpha = 0.92f),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        // Glowing color-coded micro-bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            // Soft outer micro-bar glow
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(slot.fillFraction)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(sensorColor.copy(alpha = 0.28f))
                            )
                            // Smoked micro-track
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .clip(CircleShape)
                                    .background(InfinityColors.TrackGraphite)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(slot.fillFraction)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    sensorColor.copy(alpha = 0.72f),
                                                    sensorColor
                                                )
                                            )
                                        )
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .size(2.5.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.92f))
                                    )
                                }
                            }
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
                            accent.copy(alpha = 0.36f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}
