package com.infinityfe.app.display

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DeviceTelemetry(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val batteryTempCelsius: Float = 0f,
    val ramUsedMb: Long = 0L,
    val ramTotalMb: Long = 0L,
    val isWifiConnected: Boolean = false,
    val clockText: String = ""
)

class DeviceTelemetryMonitor(private val context: Context) {

    fun observeTelemetry(intervalMs: Long = 2000L): Flow<DeviceTelemetry> = flow {
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val batteryFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val memInfo = ActivityManager.MemoryInfo()
        val clockDate = Date()
        while (true) {
            emit(readOnce(activityManager, connectivityManager, batteryFilter, memInfo, clockDate, timeFormat))
            delay(intervalMs)
        }
    }.distinctUntilChanged().flowOn(Dispatchers.IO)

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
        val tempC = rawTemp / 10f

        var totalMb = 0L
        var usedMb = 0L
        if (activityManager != null) {
            runCatching {
                activityManager.getMemoryInfo(memInfo)
                totalMb = memInfo.totalMem / (1024L * 1024L)
                val availMb = memInfo.availMem / (1024L * 1024L)
                usedMb = (totalMb - availMb).coerceAtLeast(0L)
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
