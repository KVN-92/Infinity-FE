package com.infinityfe.app.ui.theme

import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.display.DualScreenCoordinator
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.screens.settingsCategoryAccentColor
import com.infinityfe.app.ui.screens.settingsCategorySecondaryColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObsidianThemeRedesignTest {

    @Test
    fun defaultAccentUsesHolographicCyanVioletAndAutoMode() {
        assertEquals("#22D3EE", InfinityColors.DefaultAccentHex)
        assertEquals(0xFF22D3EEL, InfinityColors.DefaultAccentArgb)
        assertEquals(0xFFA855F7L, InfinityColors.DefaultSecondaryAccentArgb)
        assertEquals(InfinityColors.AUTO_PER_PAGE_ACCENT_HEX, AppSettings().fixedAccentHex)
        assertTrue(InfinityColors.isPerPageAuto(AppSettings().fixedAccentHex))
    }

    @Test
    fun calibratedThemeSwatchesExposeSevenPresetsIncludingHologramAuto() {
        assertEquals(7, CYBERPUNK_THEME_SWATCHES.size)
        assertEquals("AUTO" to "Cyan-Violet Hologram", CYBERPUNK_THEME_SWATCHES.first())
        val labels = CYBERPUNK_THEME_SWATCHES.map { it.second }
        assertEquals(
            listOf(
                "Cyan-Violet Hologram",
                "Holographic Cyan",
                "Neon Violet",
                "Cyber Sky",
                "Plasma Magenta",
                "Phosphor Emerald",
                "Solar Gold"
            ),
            labels
        )
        CYBERPUNK_THEME_SWATCHES.drop(1).forEach { (hex, _) ->
            assertTrue("Expected valid #RRGGBB hex for $hex", hex.matches(Regex("^#[0-9A-Fa-f]{6}$")))
        }
    }

    @Test
    fun fiveFrontendPagesShareUnifiedCyanVioletOsChromeAndPlatformGlassIsDistinct() {
        FrontendSection.entries.forEach { section ->
            val palette = InfinityColors.sectionPalette(section)
            assertEquals("Cyan-Violet Hologram", palette.label)
            assertEquals(0xFF22D3EEL, InfinityColors.sectionSignatureArgb(section))
            assertEquals(0xFFA855F7L, InfinityColors.sectionSecondaryArgb(section))
        }
        assertEquals(5, InfinityColors.PrismaticRibbonColors.size)
        val glassTopColors = listOf("ps2", "gc", "3ds", "psp", "switch", "n64")
            .map { platformGlassPalette(it).topColor }
            .toSet()
        assertEquals(6, glassTopColors.size)
        assertEquals(InfinityColors.HolographicCyan, InfinityColors.parseHexColorOrNull("#22D3EE"))
    }

    @Test
    fun settingsMatrixExposesSixCategoriesAndTwentyWorkingSubcategoriesIn3x2Grids() {
        assertEquals(6, SettingsCategory.entries.size)
        assertEquals(SettingsCategory.LIBRARY, SettingsCategory.entries.first())
        assertEquals(SettingsCategory.ABOUT, SettingsCategory.entries.last())
        assertEquals(20, SettingsSubcategory.entries.size)

        val expectedCounts = mapOf(
            SettingsCategory.LIBRARY to 4,
            SettingsCategory.DISPLAY to 3,
            SettingsCategory.ACCOUNTS to 4,
            SettingsCategory.EMULATORS to 4,
            SettingsCategory.CONTROLS to 4,
            SettingsCategory.ABOUT to 1
        )
        SettingsCategory.entries.forEach { category ->
            val expected = expectedCounts.getValue(category)
            assertEquals(
                "Expected $expected subcategories in ${category.name}",
                expected,
                category.subcategories.size
            )
            assertEquals(
                "Expected $expected unique subcategories in ${category.name}",
                expected,
                category.subcategories.toSet().size
            )
        }
        val assigned = SettingsCategory.entries.flatMap { it.subcategories }.toSet()
        assertEquals(20, assigned.size)
        assertEquals(SettingsSubcategory.entries.toSet(), assigned)

        val dockResults = SettingsSubcategory.search("dock")
        assertTrue(dockResults.contains(SettingsSubcategory.SECONDARY_BOTTOM_DOCK))
        val errorResults = SettingsSubcategory.search("error")
        assertTrue(errorResults.contains(SettingsSubcategory.ABOUT_OVERVIEW))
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

    @Test
    fun passwordVisibilityRegistryTogglesByFieldAndActiveControllerShortcut() {
        val fieldId = "test_romm_password_field"
        com.infinityfe.app.ui.components.PasswordVisibilityRegistry.onFocusStateChanged(fieldId, active = true)
        org.junit.Assert.assertFalse(com.infinityfe.app.ui.components.PasswordVisibilityRegistry.isVisible(fieldId))
        assertTrue(com.infinityfe.app.ui.components.PasswordVisibilityRegistry.toggleFocusedIfPresent())
        assertTrue(com.infinityfe.app.ui.components.PasswordVisibilityRegistry.isVisible(fieldId))
        com.infinityfe.app.ui.components.PasswordVisibilityRegistry.toggle(fieldId)
        org.junit.Assert.assertFalse(com.infinityfe.app.ui.components.PasswordVisibilityRegistry.isVisible(fieldId))
        com.infinityfe.app.ui.components.PasswordVisibilityRegistry.onFocusStateChanged(fieldId, active = false)
    }

    @Test
    fun sixSettingsCategoriesExposeDistinctSignatureColorTriads() {
        val primaries = SettingsCategory.entries.map { category ->
            com.infinityfe.app.ui.components.categoryColorTriad(category).first
        }
        assertEquals(6, primaries.toSet().size)
        SettingsCategory.entries.forEach { category ->
            val (triadPrimary, triadSecondary, _) = com.infinityfe.app.ui.components.categoryColorTriad(category)
            assertEquals("Category ${category.name} accent should match triad primary", triadPrimary, settingsCategoryAccentColor(category))
            assertEquals("Category ${category.name} secondary should match triad secondary", triadSecondary, settingsCategorySecondaryColor(category))
        }
    }
}
