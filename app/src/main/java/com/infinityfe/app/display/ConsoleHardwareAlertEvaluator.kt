package com.infinityfe.app.display

import kotlin.math.roundToInt

/**
 * Pure, stateful evaluator that turns live [DeviceTelemetry] updates into non-spammy
 * top-corner handheld hardware notification pills (Low Battery, Charger Connected, Thermal Warm).
 */
class ConsoleHardwareAlertEvaluator(
    private val thermalCooldownMs: Long = DEFAULT_THERMAL_COOLDOWN_MS
) {
    private var initialized: Boolean = false
    private var lastIsCharging: Boolean = false
    private var lowBatteryAlertedInDischargeCycle: Boolean = false
    private var lastThermalAlertMs: Long = Long.MIN_VALUE / 2

    fun evaluate(telemetry: DeviceTelemetry, nowMs: Long): ConsoleAlertDraft? {
        val pct = telemetry.batteryPercent
        val charging = telemetry.isCharging

        if (!initialized) {
            initialized = true
            lastIsCharging = charging
            lowBatteryAlertedInDischargeCycle = pct in 1..LOW_BATTERY_THRESHOLD_PERCENT && !charging
            return null
        }

        // 1. Charger connected transition
        if (!lastIsCharging && charging) {
            lastIsCharging = true
            lowBatteryAlertedInDischargeCycle = false
            val detail = if (pct in 0..100) "$pct% • Power connected" else "Power connected"
            return ConsoleAlertDraft(
                kind = ConsoleAlertKind.CHARGING_CONNECTED,
                title = "Charging",
                detail = detail
            )
        }
        lastIsCharging = charging

        if (charging || pct >= LOW_BATTERY_RESET_PERCENT) {
            lowBatteryAlertedInDischargeCycle = false
        }

        // 2. Low battery warning (once per discharge cycle below 15%)
        if (!charging && pct in 1..LOW_BATTERY_THRESHOLD_PERCENT && !lowBatteryAlertedInDischargeCycle) {
            lowBatteryAlertedInDischargeCycle = true
            return ConsoleAlertDraft(
                kind = ConsoleAlertKind.LOW_BATTERY,
                title = "Low Battery",
                detail = "$pct% remaining • Plug in soon"
            )
        }

        // 3. Thermal warm warning with anti-spam cooldown
        val battTemp = telemetry.batteryTempCelsius
        val isBattHot = battTemp >= BATTERY_WARM_THRESHOLD_C
        if (isBattHot && (nowMs - lastThermalAlertMs) >= thermalCooldownMs) {
            lastThermalAlertMs = nowMs
            val displayTemp = "${battTemp.roundToInt()}°C Battery"
            return ConsoleAlertDraft(
                kind = ConsoleAlertKind.THERMAL_WARM,
                title = "Handheld Warm",
                detail = "$displayTemp • High thermal load"
            )
        }

        return null
    }

    fun reset() {
        initialized = false
        lastIsCharging = false
        lowBatteryAlertedInDischargeCycle = false
        lastThermalAlertMs = Long.MIN_VALUE / 2
    }

    companion object {
        const val LOW_BATTERY_THRESHOLD_PERCENT = 14
        const val LOW_BATTERY_RESET_PERCENT = 18
        const val BATTERY_WARM_THRESHOLD_C = 44.0f
        const val SOC_WARM_THRESHOLD_C = 68.0f
        const val DEFAULT_THERMAL_COOLDOWN_MS = 180_000L
    }
}

data class ConsoleAlertDraft(
    val kind: ConsoleAlertKind,
    val title: String,
    val detail: String
)

fun formatPlaytimeGainLabel(elapsedSeconds: Long): String {
    val safe = elapsedSeconds.coerceAtLeast(0L)
    val hours = safe / 3600L
    val mins = (safe % 3600L) / 60L
    return when {
        hours > 0L && mins > 0L -> "+${hours}h ${mins}m played"
        hours > 0L -> "+${hours}h played"
        mins > 0L -> "+${mins} min played"
        else -> "+${safe}s played"
    }
}
