package com.infinityfe.app.ui.theme

import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.display.DualScreenCoordinator
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObsidianThemeRedesignTest {

    @Test
    fun defaultAccentUsesCalibratedVioletAndPerPageAutoMode() {
        assertEquals("#9366E8", InfinityColors.DefaultAccentHex)
        assertEquals(0xFF9366E8L, InfinityColors.DefaultAccentArgb)
        assertEquals(InfinityColors.AUTO_PER_PAGE_ACCENT_HEX, AppSettings().fixedAccentHex)
        assertTrue(InfinityColors.isPerPageAuto(AppSettings().fixedAccentHex))
    }

    @Test
    fun calibratedThemeSwatchesExposeSevenPresetsIncludingAuto() {
        assertEquals(7, CYBERPUNK_THEME_SWATCHES.size)
        assertEquals("AUTO" to "Per-Page 5-Color", CYBERPUNK_THEME_SWATCHES.first())
        val labels = CYBERPUNK_THEME_SWATCHES.map { it.second }
        assertEquals(
            listOf(
                "Per-Page 5-Color",
                "Calibrated Violet",
                "Calibrated Coral",
                "Trophy Gold",
                "Calibrated Cyan",
                "Calibrated Emerald",
                "Orchid Lavender"
            ),
            labels
        )
        CYBERPUNK_THEME_SWATCHES.drop(1).forEach { (hex, _) ->
            assertTrue("Expected valid #RRGGBB hex for $hex", hex.matches(Regex("^#[0-9A-Fa-f]{6}$")))
        }
    }

    @Test
    fun fiveFrontendPagesHaveUniqueCalibratedPrimaryAndSecondaryPalettes() {
        val primaries = FrontendSection.entries.map { InfinityColors.sectionSignatureArgb(it) }.toSet()
        val secondaries = FrontendSection.entries.map { InfinityColors.sectionSecondaryArgb(it) }.toSet()
        assertEquals(5, primaries.size)
        assertEquals(5, secondaries.size)
        assertEquals(0xFF9366E8L, InfinityColors.sectionSignatureArgb(FrontendSection.LOCAL_LIBRARY))
        assertEquals(0xFFEC7442L, InfinityColors.sectionSignatureArgb(FrontendSection.ROMM_SERVER))
        assertEquals(0xFFEAB308L, InfinityColors.sectionSignatureArgb(FrontendSection.RETRO_ACHIEVEMENTS))
        assertEquals(0xFF22C3E6L, InfinityColors.sectionSignatureArgb(FrontendSection.DOWNLOADS))
        assertEquals(0xFF10B981L, InfinityColors.sectionSignatureArgb(FrontendSection.SETTINGS))
        assertEquals(5, InfinityColors.PrismaticRibbonColors.size)
    }

    @Test
    fun settingsMatrixFillsEighteenCategoriesAndOneHundredEightSubcategories() {
        assertEquals(18, SettingsCategory.entries.size)
        assertEquals(SettingsCategory.ROM_FOLDERS, SettingsCategory.entries.first())
        assertEquals(SettingsCategory.ABOUT, SettingsCategory.entries.last())
        assertEquals(108, SettingsSubcategory.entries.size)
        SettingsCategory.entries.forEach { category ->
            assertEquals(
                "Expected 6 subcategories in ${category.name}",
                6,
                category.subcategories.size
            )
            assertEquals(
                "Expected 6 unique subcategories in ${category.name}",
                6,
                category.subcategories.toSet().size
            )
        }
        val assigned = SettingsCategory.entries.flatMap { it.subcategories }.toSet()
        assertEquals(108, assigned.size)
        assertEquals(SettingsSubcategory.entries.toSet(), assigned)

        val dockResults = SettingsSubcategory.search("dock")
        assertTrue(dockResults.contains(SettingsSubcategory.SECONDARY_BOTTOM_DOCK))
        val errorResults = SettingsSubcategory.search("error")
        assertTrue(errorResults.contains(SettingsSubcategory.ABOUT_CRASH_LOGS))
    }

    @Test
    fun coordinatorSeparatesUnifiedChromeAccentFromBackdropWashChannel() {
        val coordinator = DualScreenCoordinator()
        val initialUnified = coordinator.state.value.unifiedAccentColorArgb
        assertEquals(InfinityColors.DefaultAccentArgb, initialUnified)

        val artworkWashArgb = 0xFFE5B567L
        coordinator.setDynamicAccentColor(artworkWashArgb)
        assertEquals(artworkWashArgb, coordinator.state.value.dynamicAccentColorArgb)
        assertEquals(initialUnified, coordinator.state.value.unifiedAccentColorArgb)

        val emeraldAccentArgb = 0xFF10B981L
        coordinator.setAccentColors(unifiedArgb = emeraldAccentArgb, backdropGlowArgb = artworkWashArgb)
        assertEquals(emeraldAccentArgb, coordinator.state.value.unifiedAccentColorArgb)
        assertEquals(artworkWashArgb, coordinator.state.value.dynamicAccentColorArgb)
        assertNotEquals(coordinator.state.value.unifiedAccentColorArgb, coordinator.state.value.dynamicAccentColorArgb)
    }
}
