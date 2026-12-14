package com.infinityfe.app.display

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.input.InputManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.view.InputDevice
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Provides the shared application-scoped [DeviceTelemetryMonitor] to Display 0 and Display 1
 * composables so secondary screens never allocate duplicate monitors during recomposition.
 */
val LocalDeviceTelemetryMonitor = staticCompositionLocalOf<DeviceTelemetryMonitor?> { null }

const val ACTIVE_COMPANION_TELEMETRY_INTERVAL_MS: Long = 2_500L
const val IDLE_COMPANION_TELEMETRY_INTERVAL_MS: Long = 4_000L

internal fun resolveCompanionTelemetryIntervalMs(isUserActive: Boolean): Long =
    if (isUserActive) ACTIVE_COMPANION_TELEMETRY_INTERVAL_MS else IDLE_COMPANION_TELEMETRY_INTERVAL_MS

data class DeviceTelemetry(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val batteryTempCelsius: Float = 0f,
    val ramUsedMb: Long = 0L,
    val ramTotalMb: Long = 0L,
    val isWifiConnected: Boolean = false,
    val isBluetoothConnected: Boolean = false,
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

/**
 * Zero-allocation ASCII integer parser for kernel sysfs readings (`scaling_cur_freq`, `temp`,
 * `pwm1`, `gpuclk`). Avoids allocating `BufferedReader`, `CharArray`, and `String` objects across
 * 8+ CPU core files every second.
 */
internal fun parseAsciiLongFromBuffer(buffer: ByteArray, length: Int): Long? {
    if (length <= 0) return null
    val limit = minOf(length, buffer.size)
    var idx = 0
    while (idx < limit && buffer[idx].toInt().toChar().isWhitespace()) {
        idx++
    }
    if (idx >= limit) return null

    var negative = false
    val first = buffer[idx].toInt().toChar()
    if (first == '-' || first == '+') {
        negative = first == '-'
        idx++
    }
    if (idx >= limit) return null

    var acc = 0L
    var digits = 0
    while (idx < limit) {
        val ch = buffer[idx].toInt().toChar()
        if (ch in '0'..'9') {
            val digit = (ch - '0').toLong()
            if (acc > (Long.MAX_VALUE - digit) / 10L) return null
            acc = acc * 10L + digit
            digits++
            idx++
        } else if (ch.isWhitespace() || ch == '\u0000') {
            break
        } else {
            return null
        }
    }
    while (idx < limit) {
        val ch = buffer[idx].toInt().toChar()
        if (!ch.isWhitespace() && ch != '\u0000') return null
        idx++
    }
    if (digits == 0) return null
    return if (negative) -acc else acc
}

class DeviceTelemetryMonitor(private val context: Context) {

    private fun readZeroPermissionBluetoothActive(
        audioManager: AudioManager?,
        inputManager: InputManager?
    ): Boolean {
        val btAudioConnected = runCatching {
            audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.any { dev ->
                val type = dev.type
                type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && (
                        type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                            type == AudioDeviceInfo.TYPE_BLE_SPEAKER
                        ))
            } == true
        }.getOrDefault(false)
        if (btAudioConnected) return true

        return runCatching {
            inputManager?.inputDeviceIds?.any { id ->
                val dev = inputManager.getInputDevice(id) ?: return@any false
                if (!dev.isExternal || dev.isVirtual) return@any false
                val isGamepad = (dev.sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                    (dev.sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
                isGamepad && !dev.name.contains("ayn", ignoreCase = true) && !dev.name.contains("odin", ignoreCase = true) && !dev.name.contains("thor", ignoreCase = true)
            } == true
        }.getOrDefault(false)
    }

    /**
     * Zero-polling, event-driven HUD telemetry (`batteryPercent`, `isCharging`, `batteryTempCelsius`,
     * `isWifiConnected`, `isBluetoothConnected`, `clockText`). Uses OS broadcasts,
     * `ConnectivityManager.NetworkCallback`, `AudioDeviceCallback`, and `InputDeviceListener`
     * with zero extra runtime permissions.
     */
    fun observeHudTelemetry(): Flow<DeviceTelemetry> = callbackFlow {
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager
        val clockDate = Date()

        fun readWifi(): Boolean = runCatching {
            val network = connectivityManager?.activeNetwork
            val caps = network?.let { connectivityManager.getNetworkCapabilities(it) }
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }.getOrDefault(false)

        fun readBluetooth(): Boolean = readZeroPermissionBluetoothActive(audioManager, inputManager)

        fun readClock(): String {
            clockDate.time = System.currentTimeMillis()
            return timeFormat.format(clockDate)
        }

        fun readBatteryFromIntent(intent: Intent?): Triple<Int, Boolean, Float> {
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val rawTemp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
            val tempC = quantizeBatteryTempC(rawTemp)
            return Triple(pct, charging, tempC)
        }

        val initialSticky = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val (initPct, initCharging, initTemp) = readBatteryFromIntent(initialSticky)
        var current = DeviceTelemetry(
            batteryPercent = initPct,
            isCharging = initCharging,
            batteryTempCelsius = initTemp,
            isWifiConnected = readWifi(),
            isBluetoothConnected = readBluetooth(),
            clockText = readClock()
        )
        trySend(current)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_BATTERY_CHANGED -> {
                        val (pct, charging, tempC) = readBatteryFromIntent(intent)
                        val updated = current.copy(
                            batteryPercent = pct,
                            isCharging = charging,
                            batteryTempCelsius = tempC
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

        fun refreshBluetooth() {
            val updated = current.copy(isBluetoothConnected = readBluetooth())
            if (updated != current) {
                current = updated
                trySend(updated)
            }
        }

        val audioDeviceCallback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) = refreshBluetooth()
            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) = refreshBluetooth()
        }
        val audioCallbackRegistered = runCatching {
            audioManager?.registerAudioDeviceCallback(audioDeviceCallback, null)
            audioManager != null
        }.getOrDefault(false)

        val inputDeviceListener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) = refreshBluetooth()
            override fun onInputDeviceRemoved(deviceId: Int) = refreshBluetooth()
            override fun onInputDeviceChanged(deviceId: Int) = refreshBluetooth()
        }
        val inputListenerRegistered = runCatching {
            inputManager?.registerInputDeviceListener(inputDeviceListener, null)
            inputManager != null
        }.getOrDefault(false)

        awaitClose {
            if (receiverRegistered) {
                runCatching { context.unregisterReceiver(receiver) }
            }
            if (callbackRegistered) {
                runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
            }
            if (audioCallbackRegistered) {
                runCatching { audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback) }
            }
            if (inputListenerRegistered) {
                runCatching { inputManager?.unregisterInputDeviceListener(inputDeviceListener) }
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

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager

        return DeviceTelemetry(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            batteryTempCelsius = tempC,
            ramUsedMb = usedMb,
            ramTotalMb = totalMb,
            isWifiConnected = wifiConnected,
            isBluetoothConnected = readZeroPermissionBluetoothActive(audioManager, inputManager),
            clockText = timeFormat.format(clockDate)
        )
    }

    /**
     * Real-hardware companion strip telemetry strictly collected while Display 1 is `RESUMED`,
     * Dual-Screen mode is active, and at least one metric in [mask] is enabled:
     * - Polls every [activeIntervalMs] (`1s`) while the user is actively interacting.
     * - Automatically slows to [idleIntervalMs] (`3s`) after 20s of inactivity, snapping back
     *   immediately to `1s` on any controller or touch input.
     * - Uses zero-allocation byte-buffer sysfs reads to eliminate 1-second GC churn.
     */
    fun observeCompanionHardwareStrip(
        activeIntervalMs: Long = ACTIVE_COMPANION_TELEMETRY_INTERVAL_MS,
        idleIntervalMs: Long = IDLE_COMPANION_TELEMETRY_INTERVAL_MS,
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
        val scratchBuffer = ByteArray(64)
        val safeActiveMs = activeIntervalMs.coerceAtLeast(1_000L)
        val safeIdleMs = idleIntervalMs.coerceAtLeast(safeActiveMs)

        // Discover readable sysfs paths once per active collector strictly for enabled sensors
        val thermalNode = if (mask.showTemp) discoverPreferredThermalTempNode(scratchBuffer) else null
        val fanNode = if (mask.showFan) discoverFanNode(scratchBuffer) else null
        val cpuFreqNodes = if (mask.showCpu) discoverCpuFreqNodes(scratchBuffer) else emptyList()
        val gpuFreqNode = if (mask.showGpu) discoverGpuFreqNode(scratchBuffer) else null

        while (true) {
            val batteryIntent = if (needsBatteryIntent) {
                runCatching { context.registerReceiver(null, batteryFilter) }.getOrNull()
            } else null

            // 1. Temperature (°C): preferred SoC/CPU thermal zone -> fallback to battery temperature
            val tempC = if (mask.showTemp) {
                val sysfsTemp = thermalNode
                    ?.let { readLongFileZeroAlloc(it, scratchBuffer) }
                    ?.let(::parseThermalTempMilliOrRaw)
                val batteryTemp = batteryIntent
                    ?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
                    ?.takeIf { it > 0 }
                    ?.let { quantizeBatteryTempC(it) }
                sysfsTemp ?: batteryTemp
            } else null

            // 2. Fan (%): real PWM / cooling_device node if readable, else null (auto-hidden)
            val fanPct = if (mask.showFan) {
                fanNode?.let { node ->
                    readLongFileZeroAlloc(node.valueFile, scratchBuffer)
                        ?.toInt()
                        ?.let { raw -> parseFanPercent(raw, node.maxValue) }
                }
            } else null

            // 3. CPU Clock (GHz): zero-allocation mean live scaling_cur_freq across online cores
            val cpuGhz = if (mask.showCpu && cpuFreqNodes.isNotEmpty()) {
                var sumKhz = 0L
                var count = 0
                for (i in cpuFreqNodes.indices) {
                    val node = cpuFreqNodes[i]
                    val onlineFile = node.onlineFile
                    if (onlineFile != null) {
                        val isOnline = readLongFileZeroAlloc(onlineFile, scratchBuffer)
                        if (isOnline == 0L) continue
                    }
                    val khz = readLongFileZeroAlloc(node.freqFile, scratchBuffer) ?: continue
                    if (khz in 100_000L..10_000_000L) {
                        sumKhz += khz
                        count++
                    }
                }
                if (count > 0) quantizeCpuKhzToGhz(sumKhz / count) else null
            } else null

            // 4. GPU Clock (MHz): Adreno/KGSL or devfreq node if readable
            val gpuMhz = if (mask.showGpu) {
                gpuFreqNode
                    ?.let { readLongFileZeroAlloc(it, scratchBuffer) }
                    ?.let(::parseGpuFreqRawToMhz)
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
            UserInteractionThrottle.delayOrWakeOnUserActivity(
                activeIntervalMs = safeActiveMs,
                idleIntervalMs = safeIdleMs
            )
        }
    }.distinctUntilChanged().flowOn(Dispatchers.IO)

    private data class FanSysfsNode(
        val valueFile: File,
        val maxValue: Int
    )

    private data class CpuCoreSysfsNode(
        val freqFile: File,
        val onlineFile: File?
    )

    private fun readLongFileZeroAlloc(file: File, scratch: ByteArray): Long? = try {
        FileInputStream(file).use { fis ->
            val read = fis.read(scratch)
            parseAsciiLongFromBuffer(scratch, read)
        }
    } catch (_: Throwable) {
        null
    }

    private fun readTextFile(file: File): String? = runCatching {
        if (!file.canRead()) return@runCatching null
        file.readText().trim()
    }.getOrNull()

    private fun discoverPreferredThermalTempNode(scratch: ByteArray): File? = runCatching {
        val thermalDir = File("/sys/class/thermal")
        val zones = thermalDir.listFiles { f -> f.name.startsWith("thermal_zone") } ?: return@runCatching null
        var bestFile: File? = null
        var bestScore = -1
        for (zone in zones) {
            val tempFile = File(zone, "temp")
            if (!tempFile.canRead()) continue
            val reading = readLongFileZeroAlloc(tempFile, scratch)?.let(::parseThermalTempMilliOrRaw) ?: continue
            if (reading !in 15f..120f) continue
            val type = readTextFile(File(zone, "type"))?.lowercase().orEmpty()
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

    private fun discoverFanNode(scratch: ByteArray): FanSysfsNode? = runCatching {
        val hwmonDir = File("/sys/class/hwmon")
        hwmonDir.listFiles()?.forEach { hw ->
            val pwm = File(hw, "pwm1")
            if (pwm.canRead()) {
                val raw = readLongFileZeroAlloc(pwm, scratch)
                if (raw != null && raw in 0L..255L) {
                    return@runCatching FanSysfsNode(pwm, maxValue = 255)
                }
            }
        }
        val ledsDir = File("/sys/class/leds")
        ledsDir.listFiles()?.forEach { led ->
            if (led.name.contains("fan", ignoreCase = true)) {
                val brightness = File(led, "brightness")
                if (brightness.canRead() && readLongFileZeroAlloc(brightness, scratch) != null) {
                    val maxBrightness = readLongFileZeroAlloc(File(led, "max_brightness"), scratch)
                        ?.toInt()?.coerceAtLeast(1) ?: 255
                    return@runCatching FanSysfsNode(brightness, maxValue = maxBrightness)
                }
            }
        }
        val thermalDir = File("/sys/class/thermal")
        thermalDir.listFiles { f -> f.name.startsWith("cooling_device") }?.forEach { dev ->
            val type = readTextFile(File(dev, "type"))?.lowercase().orEmpty()
            if (type.contains("fan")) {
                val cur = File(dev, "cur_state")
                if (cur.canRead() && readLongFileZeroAlloc(cur, scratch) != null) {
                    val max = readLongFileZeroAlloc(File(dev, "max_state"), scratch)
                        ?.toInt()?.coerceAtLeast(1) ?: 100
                    return@runCatching FanSysfsNode(cur, maxValue = max)
                }
            }
        }
        null
    }.getOrNull()

    private fun discoverCpuFreqNodes(scratch: ByteArray): List<CpuCoreSysfsNode> = runCatching {
        val nodes = mutableListOf<CpuCoreSysfsNode>()
        for (core in 0..15) {
            val f = File("/sys/devices/system/cpu/cpu$core/cpufreq/scaling_cur_freq")
            if (f.canRead() && readLongFileZeroAlloc(f, scratch) != null) {
                val online = File("/sys/devices/system/cpu/cpu$core/online").takeIf { it.canRead() }
                nodes += CpuCoreSysfsNode(freqFile = f, onlineFile = online)
            }
        }
        nodes
    }.getOrDefault(emptyList())

    private fun discoverGpuFreqNode(scratch: ByteArray): File? = runCatching {
        val candidates = listOf(
            "/sys/class/kgsl/kgsl-3d0/gpuclk",
            "/sys/class/kgsl/kgsl-3d0/clock_mhz",
            "/sys/class/kgsl/kgsl-3d0/devfreq/cur_freq"
        ).map { File(it) }
        candidates.firstOrNull { it.canRead() && readLongFileZeroAlloc(it, scratch) != null }
            ?.let { return@runCatching it }

        val devfreqDir = File("/sys/class/devfreq")
        devfreqDir.listFiles()?.firstOrNull { dir ->
            val n = dir.name.lowercase()
            val cur = File(dir, "cur_freq")
            (n.contains("gpu") || n.contains("kgsl") || n.contains("mali")) &&
                cur.canRead() &&
                readLongFileZeroAlloc(cur, scratch) != null
        }?.let { File(it, "cur_freq") }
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
    return ((rawValue.toDouble() / maxValue.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
}

internal fun quantizeCpuKhzToGhz(khz: Long): Float? {
    if (khz !in 100_000L..10_000_000L) return null
    val ghz = khz / 1_000_000.0
    return ((ghz * 20.0).roundToInt() / 20.0).toFloat()
}

internal fun parseCpuFreqKhzToGhz(khzValues: List<Long>): Float? {
    var sumKhz = 0L
    var count = 0
    for (i in khzValues.indices) {
        val khz = khzValues[i]
        if (khz in 100_000L..10_000_000L) {
            sumKhz += khz
            count++
        }
    }
    if (count == 0) return null
    return quantizeCpuKhzToGhz(sumKhz / count)
}

internal fun parseGpuFreqRawToMhz(rawFreq: Long): Int? {
    if (rawFreq <= 0L) return null
    val mhz = when {
        rawFreq >= 10_000_000L -> rawFreq / 1_000_000.0
        rawFreq >= 10_000L -> rawFreq / 1_000.0
        else -> rawFreq.toDouble()
    }
    if (mhz !in 50.0..4_000.0) return null
    return ((mhz / 5.0).roundToInt() * 5).coerceAtLeast(50)
}

internal fun parsePowerWattsFromBattery(currentNow: Int, voltageMilliVolts: Int): Float? {
    if (currentNow == 0 || voltageMilliVolts <= 0) return null
    val absCurrent = abs(currentNow.toLong())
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

internal fun classifyCpuThermalLevel(
    clockGhz: Float,
    tempCelsius: Float? = null
): TelemetryThermalLevel = when {
    tempCelsius != null && tempCelsius >= 70f -> TelemetryThermalLevel.HOT
    clockGhz >= 2.20f -> TelemetryThermalLevel.WARM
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
