package com.infinityfe.app.ui.theme

import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.display.DualScreenCoordinator
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.screens.settingsCategoryAccentColor
import com.infinityfe.app.ui.screens.settingsCategorySecondaryColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObsidianThemeRedesignTest {

    @Test
    fun defaultAccentUsesAutoConsoleAndPageSignatureWithElectricCyanFallback() {
        assertEquals("#00E5FF", InfinityColors.DefaultAccentHex)
        assertEquals(0xFF00E5FFL, InfinityColors.DefaultAccentArgb)
        assertEquals(0xFF38BDF8L, InfinityColors.DefaultSecondaryAccentArgb)
        assertEquals("AUTO", InfinityColors.AUTO_PER_PAGE_ACCENT_HEX)
        assertEquals(InfinityColors.AUTO_PER_PAGE_ACCENT_HEX, AppSettings().fixedAccentHex)
        assertTrue(InfinityColors.isPerPageAuto(AppSettings().fixedAccentHex))
        assertTrue(InfinityColors.isPerPageAuto("auto"))
        assertFalse(InfinityColors.isPerPageAuto("#00E5FF"))
    }

    @Test
    fun coolTechAccentOptionsExposeAutoPlusFiveSwatches() {
        assertEquals(6, STEAMOS_ACCENT_OPTIONS.size)
        assertEquals(5, CYBERPUNK_THEME_SWATCHES.size)
        assertEquals("AUTO" to "Auto (Console & Page)", STEAMOS_ACCENT_OPTIONS.first())
        val labels = STEAMOS_ACCENT_OPTIONS.map { it.second }
        assertEquals(
            listOf(
                "Auto (Console & Page)",
                "Electric Cyan",
                "Anodized Cobalt",
                "Cyber Teal",
                "Cool Indigo",
                "Classic White"
            ),
            labels
        )
        CYBERPUNK_THEME_SWATCHES.forEach { (hex, _) ->
            assertTrue("Expected valid #RRGGBB hex for $hex", hex.matches(Regex("^#[0-9A-Fa-f]{6}$")))
        }
    }

    @Test
    fun fiveFrontendPagesExposeDistinctCoolTechSignaturePalettes() {
        val signatures = FrontendSection.entries.map { InfinityColors.sectionSignatureArgb(it) }
        assertEquals(5, signatures.toSet().size)
        assertEquals(0xFF00E5FFL, InfinityColors.sectionSignatureArgb(FrontendSection.LOCAL_LIBRARY))
        assertEquals(0xFF3B82F6L, InfinityColors.sectionSignatureArgb(FrontendSection.ROMM_SERVER))
        assertEquals(0xFFF5B82EL, InfinityColors.sectionSignatureArgb(FrontendSection.RETRO_ACHIEVEMENTS))
        assertEquals(0xFF06B6D4L, InfinityColors.sectionSignatureArgb(FrontendSection.DOWNLOADS))
        assertEquals(0xFF38BDF8L, InfinityColors.sectionSignatureArgb(FrontendSection.SETTINGS))

        // Semantic status tokens
        assertEquals(androidx.compose.ui.graphics.Color(0xFF10B981), InfinityColors.EnabledGreen)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF7DD3FC), InfinityColors.ActiveSelectionPaleYellow)
        assertNotEquals(InfinityColors.TextPrimary, InfinityColors.EnabledLabelTint)
        assertEquals(InfinityColors.TextPrimary, InfinityColors.ActiveSelectionLabelTint)

        val defaultPalette = platformGlassPalette("snes")
        assertEquals(InfinityColors.ElectricCyan, defaultPalette.rimGlow)
        assertEquals(InfinityColors.SteamWhite, InfinityColors.parseHexColorOrNull("#F8FAFC"))
    }

    @Test
    fun directSevenTabSettingsTaxonomyExposesSevenCategoriesWithCoolTechAccents() {
        assertEquals(7, SettingsCategory.entries.size)
        assertEquals(
            listOf(
                SettingsCategory.LIBRARY,
                SettingsCategory.EMULATORS,
                SettingsCategory.DISPLAY,
                SettingsCategory.SOUND_AND_CONTROLS,
                SettingsCategory.FAMILY,
                SettingsCategory.ONLINE,
                SettingsCategory.SYSTEM
            ),
            SettingsCategory.entries
        )
        assertEquals(10, SettingsSubcategory.entries.size)

        val expectedCounts = mapOf(
            SettingsCategory.LIBRARY to 1,
            SettingsCategory.EMULATORS to 1,
            SettingsCategory.DISPLAY to 1,
            SettingsCategory.SOUND_AND_CONTROLS to 1,
            SettingsCategory.FAMILY to 1,
            SettingsCategory.ONLINE to 1,
            SettingsCategory.SYSTEM to 4
        )
        SettingsCategory.entries.forEach { category ->
            val expected = expectedCounts.getValue(category)
            assertEquals(
                "Expected $expected subcategories in ${category.name}",
                expected,
                category.subcategories.size
            )
            assertEquals(category.subcategories.first(), category.primarySubcategory)
            assertNotEquals(
                settingsCategoryAccentColor(category),
                settingsCategorySecondaryColor(category)
            )
        }
        val distinctCategoryColors = SettingsCategory.entries.map { settingsCategoryAccentColor(it) }.toSet()
        assertEquals(7, distinctCategoryColors.size)

        val assigned = SettingsCategory.entries.flatMap { it.subcategories }.toSet()
        assertEquals(10, assigned.size)
        assertEquals(SettingsSubcategory.entries.toSet(), assigned)

        assertTrue(SettingsSubcategory.search("dock").contains(SettingsSubcategory.DISPLAY_TAB))
        assertTrue(SettingsSubcategory.search("error").contains(SettingsSubcategory.ABOUT_OVERVIEW))
        assertTrue(SettingsSubcategory.search("region clones").contains(SettingsSubcategory.LIBRARY_TAB))
        assertTrue(SettingsSubcategory.search("save vault").contains(SettingsSubcategory.SYSTEM_TAB))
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
}
