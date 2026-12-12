package com.infinityfe.app.display

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class DeviceTelemetry(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val batteryTempCelsius: Float = 0f,
    val ramUsedMb: Long = 0L,
    val ramTotalMb: Long = 0L,
    val isWifiConnected: Boolean = false,
    val clockText: String = ""
)

internal fun quantizeRamMb(rawMb: Long, bucketMb: Long = 64L): Long {
    if (rawMb <= 0L) return 0L
    val safeBucket = bucketMb.coerceAtLeast(1L)
    return ((rawMb + safeBucket / 2L) / safeBucket) * safeBucket
}

internal fun quantizeBatteryTempC(rawTempTenthsC: Int): Float {
    if (rawTempTenthsC <= 0) return 0f
    // Quantize to 0.5°C increments to suppress noisy sub-degree churn
    return ((rawTempTenthsC / 5.0).roundToInt() * 0.5f)
}

internal fun DeviceTelemetry.hudOnlyProjection(): DeviceTelemetry = copy(
    batteryTempCelsius = 0f,
    ramUsedMb = 0L,
    ramTotalMb = 0L
)

class DeviceTelemetryMonitor(private val context: Context) {

    /**
     * Zero-polling, event-driven HUD telemetry (`batteryPercent`, `isCharging`, `isWifiConnected`,
     * `clockText`). Uses OS broadcasts (`ACTION_BATTERY_CHANGED`, `ACTION_TIME_TICK`) and
     * `ConnectivityManager.NetworkCallback` so idle foreground screens wake at most once per minute
     * for clock ticks and never run periodic RAM/thermal polling loops.
     */
    fun observeHudTelemetry(): Flow<DeviceTelemetry> = callbackFlow {
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val clockDate = Date()

        fun readWifi(): Boolean = runCatching {
            val network = connectivityManager?.activeNetwork
            val caps = network?.let { connectivityManager.getNetworkCapabilities(it) }
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }.getOrDefault(false)

        fun readClock(): String {
            clockDate.time = System.currentTimeMillis()
            return timeFormat.format(clockDate)
        }

        fun readBatteryFromIntent(intent: Intent?): Pair<Int, Boolean> {
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            return pct to charging
        }

        val initialSticky = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val (initPct, initCharging) = readBatteryFromIntent(initialSticky)
        var current = DeviceTelemetry(
            batteryPercent = initPct,
            isCharging = initCharging,
            isWifiConnected = readWifi(),
            clockText = readClock()
        )
        trySend(current)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_BATTERY_CHANGED -> {
                        val (pct, charging) = readBatteryFromIntent(intent)
                        val updated = current.copy(
                            batteryPercent = pct,
                            isCharging = charging
                        )
                        if (updated != current) {
                            current = updated
                            trySend(updated)
                        }
                    }
                    Intent.ACTION_TIME_TICK,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED -> {
                        val updated = current.copy(clockText = readClock())
                        if (updated != current) {
                            current = updated
                            trySend(updated)
                        }
                    }
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        val receiverRegistered = runCatching {
            context.registerReceiver(receiver, filter)
            true
        }.getOrDefault(false)

        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            private fun refreshWifi() {
                val updated = current.copy(isWifiConnected = readWifi())
                if (updated != current) {
                    current = updated
                    trySend(updated)
                }
            }

            override fun onAvailable(network: Network) = refreshWifi()
            override fun onLost(network: Network) = refreshWifi()
            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                val wifi = networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                val updated = current.copy(isWifiConnected = wifi)
                if (updated != current) {
                    current = updated
                    trySend(updated)
                }
            }
        }
        val callbackRegistered = runCatching {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
            connectivityManager != null
        }.getOrDefault(false)

        awaitClose {
            if (receiverRegistered) {
                runCatching { context.unregisterReceiver(receiver) }
            }
            if (callbackRegistered) {
                runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
            }
        }
    }.distinctUntilChanged().flowOn(Dispatchers.IO)

    /**
     * On-demand hardware telemetry (`batteryTempCelsius`, quantized `ramUsedMb` / `ramTotalMb`)
     * collected ONLY while an explicit telemetry consumer (such as [InGameCompanionScreen]) is active.
     */
    fun observeLiveHardwareTelemetry(intervalMs: Long = 5_000L): Flow<DeviceTelemetry> = flow {
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val batteryFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val memInfo = ActivityManager.MemoryInfo()
        val clockDate = Date()
        val safeInterval = intervalMs.coerceAtLeast(2_000L)
        while (true) {
            emit(readOnce(activityManager, connectivityManager, batteryFilter, memInfo, clockDate, timeFormat))
            delay(safeInterval)
        }
    }.distinctUntilChanged().flowOn(Dispatchers.IO)

    fun observeTelemetry(intervalMs: Long = 5_000L): Flow<DeviceTelemetry> =
        observeLiveHardwareTelemetry(intervalMs)

    private fun readOnce(
        activityManager: ActivityManager?,
        connectivityManager: ConnectivityManager?,
        batteryFilter: IntentFilter,
        memInfo: ActivityManager.MemoryInfo,
        clockDate: Date,
        timeFormat: SimpleDateFormat
    ): DeviceTelemetry {
        val batteryIntent = runCatching {
            context.registerReceiver(null, batteryFilter)
        }.getOrNull()

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 100

        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val rawTemp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = quantizeBatteryTempC(rawTemp)

        var totalMb = 0L
        var usedMb = 0L
        if (activityManager != null) {
            runCatching {
                activityManager.getMemoryInfo(memInfo)
                totalMb = memInfo.totalMem / (1024L * 1024L)
                val availMb = memInfo.availMem / (1024L * 1024L)
                usedMb = quantizeRamMb((totalMb - availMb).coerceAtLeast(0L))
            }
        }

        val wifiConnected = runCatching {
            val network = connectivityManager?.activeNetwork
            val caps = network?.let { connectivityManager.getNetworkCapabilities(it) }
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }.getOrDefault(false)

        clockDate.time = System.currentTimeMillis()

        return DeviceTelemetry(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            batteryTempCelsius = tempC,
            ramUsedMb = usedMb,
            ramTotalMb = totalMb,
            isWifiConnected = wifiConnected,
            clockText = timeFormat.format(clockDate)
        )
    }

    /**
     * Real-hardware companion strip telemetry polled every [intervalMs] (default 1s)
     * strictly while Display 1 is active, visible, and at least one metric in [mask] is enabled.
     * Unreadable/SELinux-blocked kernel nodes cleanly emit `null` so the UI auto-hides
     * unavailable slots without placeholders, and disabled sensors are never read.
     */
    fun observeCompanionHardwareStrip(
        intervalMs: Long = 1_000L,
        mask: CompanionTelemetryMask = CompanionTelemetryMask()
    ): Flow<CompanionHardwareTelemetry> = flow {
        if (!mask.hasAnyEnabled) {
            emit(CompanionHardwareTelemetry())
            return@flow
        }

        val activityManager = if (mask.showRam) {
            context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        } else null
        val batteryManager = if (mask.showPower) {
            context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        } else null
        val needsBatteryIntent = mask.showTemp || mask.showPower
        val batteryFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val memInfo = ActivityManager.MemoryInfo()
        val safeInterval = intervalMs.coerceAtLeast(1_000L)

        // Discover readable sysfs paths once per active collector strictly for enabled sensors
        val thermalNode = if (mask.showTemp) discoverPreferredThermalTempNode() else null
        val fanNode = if (mask.showFan) discoverFanNode() else null
        val cpuFreqNodes = if (mask.showCpu) discoverCpuFreqNodes() else emptyList()
        val gpuFreqNode = if (mask.showGpu) discoverGpuFreqNode() else null

        while (true) {
            val batteryIntent = if (needsBatteryIntent) {
                runCatching { context.registerReceiver(null, batteryFilter) }.getOrNull()
            } else null

            // 1. Temperature (°C): preferred SoC/CPU thermal zone -> fallback to battery temperature
            val tempC = if (mask.showTemp) {
                val sysfsTemp = thermalNode?.let { readLongFile(it) }?.let(::parseThermalTempMilliOrRaw)
                val batteryTemp = batteryIntent
                    ?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
                    ?.takeIf { it > 0 }
                    ?.let { quantizeBatteryTempC(it) }
                sysfsTemp ?: batteryTemp
            } else null

            // 2. Fan (%): real PWM / cooling_device node if readable, else null (auto-hidden)
            val fanPct = if (mask.showFan) {
                fanNode?.let { node ->
                    readLongFile(node.valueFile)?.toInt()?.let { raw -> parseFanPercent(raw, node.maxValue) }
                }
            } else null

            // 3. CPU Clock (GHz): peak live scaling_cur_freq across online cores
            val cpuGhz = if (mask.showCpu && cpuFreqNodes.isNotEmpty()) {
                val readings = cpuFreqNodes.mapNotNull { readLongFile(it) }
                parseCpuFreqKhzToGhz(readings)
            } else null

            // 4. GPU Clock (MHz): Adreno/KGSL or devfreq node if readable
            val gpuMhz = if (mask.showGpu) {
                gpuFreqNode?.let { readLongFile(it) }?.let(::parseGpuFreqRawToMhz)
            } else null

            // 5. Power Draw (W): real BatteryManager current × voltage
            val powerW = if (mask.showPower) {
                val currentNow = runCatching {
                    batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: Int.MIN_VALUE
                }.getOrDefault(Int.MIN_VALUE)
                val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
                if (currentNow != Int.MIN_VALUE && currentNow != 0 && voltageMv > 0) {
                    parsePowerWattsFromBattery(currentNow, voltageMv)
                } else null
            } else null

            // 6. RAM (GB): live ActivityManager memory info quantized to 0.05 GB
            var ramUsedGb: Float? = null
            var ramTotalGb: Float? = null
            if (mask.showRam && activityManager != null) {
                runCatching {
                    activityManager.getMemoryInfo(memInfo)
                    if (memInfo.totalMem > 0L) {
                        val usedBytes = (memInfo.totalMem - memInfo.availMem).coerceAtLeast(0L)
                        ramTotalGb = ((memInfo.totalMem.toDouble() / (1024.0 * 1024.0 * 1024.0)) * 20.0).roundToInt() / 20f
                        ramUsedGb = ((usedBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)) * 20.0).roundToInt() / 20f
                    }
                }
            }

            emit(
                CompanionHardwareTelemetry(
                    tempCelsius = tempC,
                    fanPercent = fanPct,
                    cpuClockGhz = cpuGhz,
                    gpuClockMhz = gpuMhz,
                    powerWatts = powerW,
                    ramUsedGb = ramUsedGb,
                    ramTotalGb = ramTotalGb
                )
            )
            delay(safeInterval)
        }
    }.distinctUntilChanged().flowOn(Dispatchers.IO)

    private data class FanSysfsNode(
        val valueFile: java.io.File,
        val maxValue: Int
    )

    private fun readLongFile(file: java.io.File): Long? = runCatching {
        if (!file.canRead()) return@runCatching null
        file.readText().trim().toLongOrNull()
    }.getOrNull()

    private fun readTextFile(file: java.io.File): String? = runCatching {
        if (!file.canRead()) return@runCatching null
        file.readText().trim()
    }.getOrNull()

    private fun discoverPreferredThermalTempNode(): java.io.File? = runCatching {
        val thermalDir = java.io.File("/sys/class/thermal")
        val zones = thermalDir.listFiles { f -> f.name.startsWith("thermal_zone") } ?: return@runCatching null
        var bestFile: java.io.File? = null
        var bestScore = -1
        for (zone in zones) {
            val tempFile = java.io.File(zone, "temp")
            val reading = readLongFile(tempFile)?.let(::parseThermalTempMilliOrRaw) ?: continue
            if (reading !in 15f..120f) continue
            val type = readTextFile(java.io.File(zone, "type"))?.lowercase().orEmpty()
            val score = when {
                type.contains("cpu") || type.contains("soc") || type.contains("tsens") -> 3
                type.contains("gpu") || type.contains("ap") || type.contains("skin") -> 2
                else -> 1
            }
            if (score > bestScore) {
                bestScore = score
                bestFile = tempFile
            }
        }
        bestFile
    }.getOrNull()

    private fun discoverFanNode(): FanSysfsNode? = runCatching {
        // 1. Check hwmon PWM nodes (e.g. /sys/class/hwmon/hwmon*/pwm1)
        val hwmonDir = java.io.File("/sys/class/hwmon")
        hwmonDir.listFiles()?.forEach { hw ->
            val pwm = java.io.File(hw, "pwm1")
            val raw = readLongFile(pwm)
            if (raw != null && raw in 0L..255L) {
                return@runCatching FanSysfsNode(pwm, maxValue = 255)
            }
        }
        // 2. Check LED-backed fan PWM nodes on AYN/Retroid/Odin Android kernels
        val ledsDir = java.io.File("/sys/class/leds")
        ledsDir.listFiles()?.forEach { led ->
            if (led.name.contains("fan", ignoreCase = true)) {
                val brightness = java.io.File(led, "brightness")
                val maxBrightness = readLongFile(java.io.File(led, "max_brightness"))?.toInt()?.coerceAtLeast(1) ?: 255
                if (readLongFile(brightness) != null) {
                    return@runCatching FanSysfsNode(brightness, maxValue = maxBrightness)
                }
            }
        }
        // 3. Check thermal cooling_device fan nodes
        val thermalDir = java.io.File("/sys/class/thermal")
        thermalDir.listFiles { f -> f.name.startsWith("cooling_device") }?.forEach { dev ->
            val type = readTextFile(java.io.File(dev, "type"))?.lowercase().orEmpty()
            if (type.contains("fan")) {
                val cur = java.io.File(dev, "cur_state")
                val max = readLongFile(java.io.File(dev, "max_state"))?.toInt()?.coerceAtLeast(1) ?: 100
                if (readLongFile(cur) != null) {
                    return@runCatching FanSysfsNode(cur, maxValue = max)
                }
            }
        }
        null
    }.getOrNull()

    private fun discoverCpuFreqNodes(): List<java.io.File> = runCatching {
        val nodes = mutableListOf<java.io.File>()
        for (core in 0..15) {
            val f = java.io.File("/sys/devices/system/cpu/cpu$core/cpufreq/scaling_cur_freq")
            if (readLongFile(f) != null) {
                nodes += f
            }
        }
        nodes
    }.getOrDefault(emptyList())

    private fun discoverGpuFreqNode(): java.io.File? = runCatching {
        val candidates = listOf(
            "/sys/class/kgsl/kgsl-3d0/gpuclk",
            "/sys/class/kgsl/kgsl-3d0/clock_mhz",
            "/sys/class/kgsl/kgsl-3d0/devfreq/cur_freq"
        ).map { java.io.File(it) }
        candidates.firstOrNull { readLongFile(it) != null }?.let { return@runCatching it }

        val devfreqDir = java.io.File("/sys/class/devfreq")
        devfreqDir.listFiles()?.firstOrNull { dir ->
            val n = dir.name.lowercase()
            (n.contains("gpu") || n.contains("kgsl") || n.contains("mali")) &&
                readLongFile(java.io.File(dir, "cur_freq")) != null
        }?.let { java.io.File(it, "cur_freq") }
    }.getOrNull()
}

enum class TelemetryThermalLevel {
    COOL,
    WARM,
    HOT
}

data class CompanionTelemetryMask(
    val showTemp: Boolean = true,
    val showFan: Boolean = true,
    val showCpu: Boolean = true,
    val showGpu: Boolean = true,
    val showPower: Boolean = true,
    val showRam: Boolean = true
) {
    val hasAnyEnabled: Boolean
        get() = showTemp || showFan || showCpu || showGpu || showPower || showRam
}

data class CompanionHardwareTelemetry(
    val tempCelsius: Float? = null,
    val fanPercent: Int? = null,
    val cpuClockGhz: Float? = null,
    val gpuClockMhz: Int? = null,
    val powerWatts: Float? = null,
    val ramUsedGb: Float? = null,
    val ramTotalGb: Float? = null
) {
    val hasAnyReadableMetric: Boolean
        get() = tempCelsius != null ||
            fanPercent != null ||
            cpuClockGhz != null ||
            gpuClockMhz != null ||
            powerWatts != null ||
            ramUsedGb != null
}

internal fun parseThermalTempMilliOrRaw(rawTemp: Long): Float? {
    if (rawTemp <= 0L) return null
    val celsius = when {
        rawTemp >= 1_000L -> rawTemp / 1000.0
        rawTemp >= 200L -> rawTemp / 10.0
        else -> rawTemp.toDouble()
    }
    if (celsius !in 5.0..125.0) return null
    return ((celsius * 2.0).roundToInt() / 2.0).toFloat()
}

internal fun parseFanPercent(rawValue: Int, maxValue: Int = 255): Int? {
    if (rawValue < 0 || maxValue <= 0) return null
    val pct = ((rawValue.toDouble() / maxValue.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
    return pct
}

internal fun parseCpuFreqKhzToGhz(khzValues: List<Long>): Float? {
    val peakKhz = khzValues.filter { it in 100_000L..10_000_000L }.maxOrNull() ?: return null
    val ghz = peakKhz / 1_000_000.0
    // Quantize to 0.05 GHz increments to prevent noisy frame churn
    return ((ghz * 20.0).roundToInt() / 20.0).toFloat()
}

internal fun parseGpuFreqRawToMhz(rawFreq: Long): Int? {
    if (rawFreq <= 0L) return null
    val mhz = when {
        rawFreq >= 10_000_000L -> rawFreq / 1_000_000.0 // Hz
        rawFreq >= 10_000L -> rawFreq / 1_000.0 // kHz
        else -> rawFreq.toDouble() // MHz
    }
    if (mhz !in 50.0..4_000.0) return null
    return ((mhz / 5.0).roundToInt() * 5).coerceAtLeast(50)
}

internal fun parsePowerWattsFromBattery(currentNow: Int, voltageMilliVolts: Int): Float? {
    if (currentNow == 0 || voltageMilliVolts <= 0) return null
    val absCurrent = kotlin.math.abs(currentNow.toLong())
    // Standard Android reports microamps (µA); some OEM kernels report milliamps (mA)
    val amps = if (absCurrent >= 10_000L) {
        absCurrent / 1_000_000.0
    } else {
        absCurrent / 1_000.0
    }
    val volts = if (voltageMilliVolts >= 1_000) {
        voltageMilliVolts / 1_000.0
    } else {
        voltageMilliVolts.toDouble()
    }
    val watts = amps * volts
    if (watts <= 0.05 || watts > 120.0) return null
    return ((watts * 10.0).roundToInt() / 10.0).toFloat()
}

internal fun classifyTempThermalLevel(tempC: Float): TelemetryThermalLevel = when {
    tempC >= 70f -> TelemetryThermalLevel.HOT
    tempC >= 52f -> TelemetryThermalLevel.WARM
    else -> TelemetryThermalLevel.COOL
}

internal fun classifyFanThermalLevel(fanPct: Int): TelemetryThermalLevel = when {
    fanPct >= 75 -> TelemetryThermalLevel.HOT
    fanPct >= 45 -> TelemetryThermalLevel.WARM
    else -> TelemetryThermalLevel.COOL
}

internal fun classifyCpuThermalLevel(clockGhz: Float): TelemetryThermalLevel = when {
    clockGhz >= 2.50f -> TelemetryThermalLevel.HOT
    clockGhz >= 1.60f -> TelemetryThermalLevel.WARM
    else -> TelemetryThermalLevel.COOL
}

internal fun classifyGpuThermalLevel(clockMhz: Int): TelemetryThermalLevel = when {
    clockMhz >= 650 -> TelemetryThermalLevel.HOT
    clockMhz >= 400 -> TelemetryThermalLevel.WARM
    else -> TelemetryThermalLevel.COOL
}

internal fun classifyPowerThermalLevel(watts: Float): TelemetryThermalLevel = when {
    watts >= 12.0f -> TelemetryThermalLevel.HOT
    watts >= 6.5f -> TelemetryThermalLevel.WARM
    else -> TelemetryThermalLevel.COOL
}

internal fun classifyRamThermalLevel(usedGb: Float, totalGb: Float?): TelemetryThermalLevel {
    val ratio = if (totalGb != null && totalGb > 0f) usedGb / totalGb else (usedGb / 8f)
    return when {
        ratio >= 0.85f -> TelemetryThermalLevel.HOT
        ratio >= 0.65f -> TelemetryThermalLevel.WARM
        else -> TelemetryThermalLevel.COOL
    }
}

