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
    fun parseCpuFreqKhzToGhzSelectsPeakCoreAndQuantizesToFiveHundredths() {
        assertEquals(1.85f, parseCpuFreqKhzToGhz(listOf(1_200_000L, 1_843_200L))!!, 0.001f)
        assertEquals(3.20f, parseCpuFreqKhzToGhz(listOf(1_804_800L, 3_187_200L))!!, 0.001f)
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

        assertEquals(TelemetryThermalLevel.COOL, classifyCpuThermalLevel(1.20f))
        assertEquals(TelemetryThermalLevel.WARM, classifyCpuThermalLevel(1.85f))
        assertEquals(TelemetryThermalLevel.HOT, classifyCpuThermalLevel(3.20f))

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
    fun buildCompanionTelemetrySlotsUsesDedicated6ColorPaletteAndFlagsHotOnlyWhenHot() {
        val sample = CompanionHardwareTelemetry(
            tempCelsius = 74f,    // HOT
            fanPercent = 45,      // COOL/WARM
            cpuClockGhz = 2.15f,  // WARM
            gpuClockMhz = 700,    // HOT
            powerWatts = 7.4f,    // WARM
            ramUsedGb = 4.2f,     // COOL
            ramTotalGb = 12.0f
        )
        val slots = com.infinityfe.app.ui.components.buildCompanionTelemetrySlots(sample)
        assertEquals(listOf("temp", "fan", "cpu", "gpu", "pwr", "ram"), slots.map { it.id })
        assertEquals(
            listOf(
                com.infinityfe.app.ui.components.CompanionTelemetryPalette.TempCoral,
                com.infinityfe.app.ui.components.CompanionTelemetryPalette.FanCyan,
                com.infinityfe.app.ui.components.CompanionTelemetryPalette.CpuViolet,
                com.infinityfe.app.ui.components.CompanionTelemetryPalette.GpuPink,
                com.infinityfe.app.ui.components.CompanionTelemetryPalette.PowerAmber,
                com.infinityfe.app.ui.components.CompanionTelemetryPalette.RamEmerald
            ),
            slots.map { it.statColor }
        )
        assertTrue(slots[0].isHot)
        assertFalse(slots[1].isHot)
        assertFalse(slots[2].isHot)
        assertTrue(slots[3].isHot)
        assertFalse(slots[4].isHot)
        assertFalse(slots[5].isHot)

        // Null / disabled sensors are cleanly omitted without placeholders
        val partial = com.infinityfe.app.ui.components.buildCompanionTelemetrySlots(
            CompanionHardwareTelemetry(tempCelsius = 48f, ramUsedGb = 5.0f, ramTotalGb = 12.0f)
        )
        assertEquals(listOf("temp", "ram"), partial.map { it.id })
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
    fun resolveCompanionTelemetryIntervalAdaptsBetween1sActiveAnd3sIdle() {
        assertEquals(1_000L, ACTIVE_COMPANION_TELEMETRY_INTERVAL_MS)
        assertEquals(3_000L, IDLE_COMPANION_TELEMETRY_INTERVAL_MS)
        assertEquals(1_000L, resolveCompanionTelemetryIntervalMs(isUserActive = true))
        assertEquals(3_000L, resolveCompanionTelemetryIntervalMs(isUserActive = false))
    }
}

