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
    fun defaultAccentUsesCrispSteamOsWhiteAndSlateSecondary() {
        assertEquals("#F8FAFC", InfinityColors.DefaultAccentHex)
        assertEquals(0xFFF8FAFCL, InfinityColors.DefaultAccentArgb)
        assertEquals(0xFFCBD5E1L, InfinityColors.DefaultSecondaryAccentArgb)
        assertEquals(InfinityColors.AUTO_PER_PAGE_ACCENT_HEX, AppSettings().fixedAccentHex)
        assertTrue(InfinityColors.isPerPageAuto(AppSettings().fixedAccentHex))
    }

    @Test
    fun calibratedSteamOsAccentSwatchesExposeFiveCleanPresets() {
        assertEquals(5, STEAMOS_ACCENT_OPTIONS.size)
        assertEquals(STEAMOS_ACCENT_OPTIONS, CYBERPUNK_THEME_SWATCHES)
        assertEquals("#F8FAFC" to "SteamOS White", STEAMOS_ACCENT_OPTIONS.first())
        val labels = STEAMOS_ACCENT_OPTIONS.map { it.second }
        assertEquals(
            listOf(
                "SteamOS White",
                "Deck Blue",
                "Cool Slate",
                "Muted Emerald",
                "Warm Amber"
            ),
            labels
        )
        STEAMOS_ACCENT_OPTIONS.forEach { (hex, _) ->
            assertTrue("Expected valid #RRGGBB hex for $hex", hex.matches(Regex("^#[0-9A-Fa-f]{6}$")))
        }
    }

    @Test
    fun fiveFrontendPagesShareUnifiedSteamOsWhiteChromeAndCohesiveMatteConsolePalettes() {
        FrontendSection.entries.forEach { section ->
            assertEquals(0xFFF8FAFCL, InfinityColors.sectionSignatureArgb(section))
            assertEquals("SteamOS White", InfinityColors.sectionPalette(section).label)
        }

        // Semantic status tokens
        assertEquals(0xFF10B981L, InfinityColors.EnabledGreen.value.toLong() ushr 32)
        assertEquals(0xFFF8FAFCL, InfinityColors.ActiveSelectionPaleYellow.value.toLong() ushr 32)
        assertNotEquals(InfinityColors.TextPrimary, InfinityColors.EnabledLabelTint)
        assertEquals(InfinityColors.TextPrimary, InfinityColors.ActiveSelectionLabelTint)

        // Unified matte charcoal-slate console card palette (no rainbow per-console cards)
        val defaultPalette = platformGlassPalette("snes")
        assertEquals(InfinityColors.SteamWhite, defaultPalette.rimGlow)
        assertEquals(InfinityColors.SteamWhite, InfinityColors.parseHexColorOrNull("#F8FAFC"))
    }

    @Test
    fun directSevenTabSettingsTaxonomyExposesSevenCategoriesAndTenSubcategories() {
        assertEquals(7, SettingsCategory.entries.size)
        assertEquals(
            listOf(
                SettingsCategory.LIBRARY,
                SettingsCategory.EMULATORS,
                SettingsCategory.DISPLAY,
                SettingsCategory.CONTROLS,
                SettingsCategory.AUDIO,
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
            SettingsCategory.CONTROLS to 2,
            SettingsCategory.AUDIO to 1,
            SettingsCategory.ONLINE to 1,
            SettingsCategory.SYSTEM to 3
        )
        SettingsCategory.entries.forEach { category ->
            val expected = expectedCounts.getValue(category)
            assertEquals(
                "Expected $expected subcategories in ${category.name}",
                expected,
                category.subcategories.size
            )
            assertEquals(category.subcategories.first(), category.primarySubcategory)
            assertEquals(InfinityColors.SteamWhite, settingsCategoryAccentColor(category))
            assertEquals(InfinityColors.SteamSlateSecondary, settingsCategorySecondaryColor(category))
        }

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
