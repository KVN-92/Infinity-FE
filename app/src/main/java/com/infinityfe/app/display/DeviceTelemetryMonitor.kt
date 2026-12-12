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
}
