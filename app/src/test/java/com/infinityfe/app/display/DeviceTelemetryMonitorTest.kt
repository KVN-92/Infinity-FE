package com.infinityfe.app.display

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceTelemetryMonitorTest {

    @Test
    fun parseThermalTempMilliOrRawHandlesMilliDeciAndRawCelsius() {
        assertEquals(56.5f, parseThermalTempMilliOrRaw(56_400L)!!, 0.01f)
        assertEquals(68.0f, parseThermalTempMilliOrRaw(68_000L)!!, 0.01f)
        assertEquals(42.5f, parseThermalTempMilliOrRaw(424L)!!, 0.01f)
        assertEquals(45.0f, parseThermalTempMilliOrRaw(45L)!!, 0.01f)
        assertNull(parseThermalTempMilliOrRaw(0L))
        assertNull(parseThermalTempMilliOrRaw(-1_000L))
        assertNull(parseThermalTempMilliOrRaw(250_000L))
    }

    @Test
    fun parseFanPercentScalesPwmAndRejectsInvalidRanges() {
        assertEquals(58, parseFanPercent(148, maxValue = 255))
        assertEquals(0, parseFanPercent(0, maxValue = 255))
        assertEquals(100, parseFanPercent(255, maxValue = 255))
        assertEquals(100, parseFanPercent(300, maxValue = 255))
        assertEquals(50, parseFanPercent(5, maxValue = 10))
        assertNull(parseFanPercent(-1, maxValue = 255))
        assertNull(parseFanPercent(50, maxValue = 0))
    }

    @Test
    fun parseCpuFreqKhzToGhzAveragesOnlineCoresAndQuantizesToFiveHundredths() {
        // Average of (1.200 + 1.8432) / 2 = 1.5216 GHz -> quantized to 1.50 GHz
        assertEquals(1.50f, parseCpuFreqKhzToGhz(listOf(1_200_000L, 1_843_200L))!!, 0.001f)
        // Average of (0.600 + 0.600 + 0.600 + 0.600) = 0.60 GHz (matches AYN Thor idle dashboard)
        assertEquals(0.60f, parseCpuFreqKhzToGhz(listOf(600_000L, 600_000L, 600_000L, 600_000L))!!, 0.001f)
        // Average of (1.8048 + 3.1872) / 2 = 2.496 GHz -> quantized to 2.50 GHz
        assertEquals(2.50f, parseCpuFreqKhzToGhz(listOf(1_804_800L, 3_187_200L))!!, 0.001f)
        assertNull(parseCpuFreqKhzToGhz(emptyList()))
        assertNull(parseCpuFreqKhzToGhz(listOf(0L, -5L)))
    }

    @Test
    fun parseGpuFreqRawToMhzNormalizesHzKhzAndMhz() {
        assertEquals(400, parseGpuFreqRawToMhz(401_000_000L))
        assertEquals(400, parseGpuFreqRawToMhz(401_000L))
        assertEquals(400, parseGpuFreqRawToMhz(401L))
        assertEquals(680, parseGpuFreqRawToMhz(680_000_000L))
        assertNull(parseGpuFreqRawToMhz(0L))
        assertNull(parseGpuFreqRawToMhz(-500L))
        assertNull(parseGpuFreqRawToMhz(20L))
    }

    @Test
    fun parsePowerWattsFromBatteryComputesMicroampAndMilliampReadings() {
        // -1.6A @ 3.9V = 6.24W -> 6.2W
        assertEquals(6.2f, parsePowerWattsFromBattery(currentNow = -1_600_000, voltageMilliVolts = 3_900)!!, 0.01f)
        // OEM milliamp reporting: 4200 mA @ 3900 mV = 16.38W -> 16.4W
        assertEquals(16.4f, parsePowerWattsFromBattery(currentNow = 4_200, voltageMilliVolts = 3_900)!!, 0.01f)
        assertNull(parsePowerWattsFromBattery(currentNow = 0, voltageMilliVolts = 3_900))
        assertNull(parsePowerWattsFromBattery(currentNow = -1_600_000, voltageMilliVolts = 0))
    }

    @Test
    fun thermalClassifiersAndEmptyTelemetryStateBehaveCorrectly() {
        assertFalse(CompanionHardwareTelemetry().hasAnyReadableMetric)
        assertTrue(CompanionHardwareTelemetry(tempCelsius = 55f).hasAnyReadableMetric)

        assertEquals(TelemetryThermalLevel.COOL, classifyTempThermalLevel(44f))
        assertEquals(TelemetryThermalLevel.WARM, classifyTempThermalLevel(58f))
        assertEquals(TelemetryThermalLevel.HOT, classifyTempThermalLevel(72f))

        assertEquals(TelemetryThermalLevel.COOL, classifyFanThermalLevel(25))
        assertEquals(TelemetryThermalLevel.WARM, classifyFanThermalLevel(58))
        assertEquals(TelemetryThermalLevel.HOT, classifyFanThermalLevel(84))

        // CPU thermal level only marks HOT when device temp >= 70°C (never on high clock alone)
        assertEquals(TelemetryThermalLevel.COOL, classifyCpuThermalLevel(1.20f, tempCelsius = 45f))
        assertEquals(TelemetryThermalLevel.WARM, classifyCpuThermalLevel(2.85f, tempCelsius = 58f))
        assertEquals(TelemetryThermalLevel.WARM, classifyCpuThermalLevel(3.20f, tempCelsius = null))
        assertEquals(TelemetryThermalLevel.HOT, classifyCpuThermalLevel(1.85f, tempCelsius = 72f))

        assertEquals(TelemetryThermalLevel.COOL, classifyGpuThermalLevel(300))
        assertEquals(TelemetryThermalLevel.WARM, classifyGpuThermalLevel(400))
        assertEquals(TelemetryThermalLevel.HOT, classifyGpuThermalLevel(680))

        assertEquals(TelemetryThermalLevel.COOL, classifyPowerThermalLevel(4.5f))
        assertEquals(TelemetryThermalLevel.WARM, classifyPowerThermalLevel(8.2f))
        assertEquals(TelemetryThermalLevel.HOT, classifyPowerThermalLevel(16.4f))

        assertEquals(TelemetryThermalLevel.COOL, classifyRamThermalLevel(4.5f, 12.0f))
        assertEquals(TelemetryThermalLevel.WARM, classifyRamThermalLevel(5.6f, 8.0f))
        assertEquals(TelemetryThermalLevel.HOT, classifyRamThermalLevel(7.2f, 8.0f))
    }

    @Test
    fun companionTelemetryMaskGatesSensorPollingAndEmptyMaskStopsAllSensors() {
        val allOff = CompanionTelemetryMask(
            showTemp = false,
            showFan = false,
            showCpu = false,
            showGpu = false,
            showPower = false,
            showRam = false
        )
        assertFalse(allOff.hasAnyEnabled)
        assertTrue(CompanionTelemetryMask().hasAnyEnabled)
        assertTrue(allOff.copy(showTemp = true).hasAnyEnabled)
        assertTrue(allOff.copy(showRam = true).hasAnyEnabled)
    }

    @Test
    fun buildCompanionTelemetrySlotsUsesCoolTechSensorColorsAndFlagsRedOnlyWhenHot() {
        val sample = CompanionHardwareTelemetry(
            tempCelsius = 74f,    // HOT
            fanPercent = 45,      // COOL/WARM -> FanSky
            cpuClockGhz = 2.15f,  // HOT because device temp >= 70°C
            gpuClockMhz = 700,    // HOT
            powerWatts = 7.4f,    // WARM -> PowerAmber
            ramUsedGb = 4.2f,     // COOL -> RamIndigo
            ramTotalGb = 12.0f
        )
        val slots = com.infinityfe.app.ui.components.buildCompanionTelemetrySlots(sample)
        assertEquals(listOf("temp", "fan", "cpu", "gpu", "pwr", "ram"), slots.map { it.id })
        assertEquals(
            listOf(
                com.infinityfe.app.ui.components.CompanionTelemetryPalette.HotAlert,
                com.infinityfe.app.ui.components.CompanionTelemetryPalette.FanSky,
                com.infinityfe.app.ui.components.CompanionTelemetryPalette.HotAlert,
                com.infinityfe.app.ui.components.CompanionTelemetryPalette.HotAlert,
                com.infinityfe.app.ui.components.CompanionTelemetryPalette.PowerAmber,
                com.infinityfe.app.ui.components.CompanionTelemetryPalette.RamIndigo
            ),
            slots.map { it.statColor }
        )
        assertTrue(slots[0].isHot)  // temp 74°C -> HOT
        assertFalse(slots[1].isHot) // fan 45% -> not HOT
        assertTrue(slots[2].isHot)  // cpu flashes HOT because device temp is 74°C (>= 70°C)
        assertTrue(slots[3].isHot)  // gpu 700 MHz -> HOT
        assertFalse(slots[4].isHot)
        assertFalse(slots[5].isHot)

        // When device is cool (52°C), even high CPU clock (2.70 GHz) keeps its cool-tech CpuCobalt color
        val coolHighClock = com.infinityfe.app.ui.components.buildCompanionTelemetrySlots(
            CompanionHardwareTelemetry(tempCelsius = 52f, cpuClockGhz = 2.70f)
        )
        val cpuSlot = coolHighClock.first { it.id == "cpu" }
        assertFalse(cpuSlot.isHot)
        assertEquals(com.infinityfe.app.ui.components.CompanionTelemetryPalette.CpuCobalt, cpuSlot.statColor)

        // Null / disabled sensors are cleanly omitted without placeholders
        val partial = com.infinityfe.app.ui.components.buildCompanionTelemetrySlots(
            CompanionHardwareTelemetry(tempCelsius = 48f, ramUsedGb = 5.0f, ramTotalGb = 12.0f)
        )
        assertEquals(listOf("temp", "ram"), partial.map { it.id })
        assertEquals(com.infinityfe.app.ui.components.CompanionTelemetryPalette.TempCool, partial[0].statColor)
        assertEquals(com.infinityfe.app.ui.components.CompanionTelemetryPalette.RamIndigo, partial[1].statColor)
        assertFalse(partial[0].isHot)
        assertFalse(partial[1].isHot)
    }

    @Test
    fun parseAsciiLongFromBufferParsesSysfsReadingsWithoutHeapAllocations() {
        fun parseText(raw: String, lengthOverride: Int? = null): Long? {
            val bytes = raw.toByteArray(Charsets.US_ASCII)
            return parseAsciiLongFromBuffer(bytes, lengthOverride ?: bytes.size)
        }

        assertEquals(1_843_200L, parseText("1843200\n"))
        assertEquals(56_400L, parseText("  56400 \r\n"))
        assertEquals(-1_600_000L, parseText("-1600000\n"))
        assertEquals(255L, parseText("+255\n"))
        // Respects explicit read length inside a reused scratch buffer containing stale trailing bytes
        assertEquals(680L, parseText("680\n999999", lengthOverride = 4))

        assertNull(parseText(""))
        assertNull(parseText("   \n"))
        assertNull(parseText("-\n"))
        assertNull(parseText("1200mhz\n"))
        assertNull(parseText("99999999999999999999999999\n"))
        assertNull(parseAsciiLongFromBuffer(ByteArray(16), 0))
    }

    @Test
    fun resolveCompanionTelemetryIntervalAdaptsBetween2500msActiveAnd4000msIdle() {
        assertEquals(2_500L, ACTIVE_COMPANION_TELEMETRY_INTERVAL_MS)
        assertEquals(4_000L, IDLE_COMPANION_TELEMETRY_INTERVAL_MS)
        assertEquals(2_500L, resolveCompanionTelemetryIntervalMs(isUserActive = true))
        assertEquals(4_000L, resolveCompanionTelemetryIntervalMs(isUserActive = false))
    }
}

