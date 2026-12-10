package com.infinityfe.app.ui.theme

import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.display.DualScreenCoordinator
import com.infinityfe.app.display.FrontendSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObsidianThemeRedesignTest {

    @Test
    fun defaultAccentAndSettingsUseCrispIceSilverBlue() {
        assertEquals("#7DD3FC", InfinityColors.DefaultAccentHex)
        assertEquals(0xFF7DD3FCL, InfinityColors.DefaultAccentArgb)
        assertEquals("#7DD3FC", AppSettings().fixedAccentHex)
    }

    @Test
    fun restrainedThemeSwatchesExposeSixCuratedPresets() {
        assertEquals(6, RESTRAINED_THEME_SWATCHES.size)
        assertEquals("#7DD3FC" to "Ice Silver", RESTRAINED_THEME_SWATCHES.first())
        val labels = RESTRAINED_THEME_SWATCHES.map { it.second }
        assertEquals(
            listOf("Ice Silver", "Platinum", "Steel Cobalt", "Soft Jade", "Warm Amber", "Muted Crimson"),
            labels
        )
        RESTRAINED_THEME_SWATCHES.forEach { (hex, _) ->
            assertTrue("Expected valid #RRGGBB hex for $hex", hex.matches(Regex("^#[0-9A-Fa-f]{6}$")))
        }
    }

    @Test
    fun allFiveFrontendSectionsShareUnifiedAccent() {
        FrontendSection.entries.forEach { section ->
            assertEquals(InfinityColors.DefaultAccent, InfinityColors.sectionSignatureColor(section))
            assertEquals(InfinityColors.DefaultAccentArgb, InfinityColors.sectionSignatureArgb(section))
        }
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

        val jadeAccentArgb = 0xFF34D399L
        coordinator.setAccentColors(unifiedArgb = jadeAccentArgb, backdropGlowArgb = artworkWashArgb)
        assertEquals(jadeAccentArgb, coordinator.state.value.unifiedAccentColorArgb)
        assertEquals(artworkWashArgb, coordinator.state.value.dynamicAccentColorArgb)
        assertNotEquals(coordinator.state.value.unifiedAccentColorArgb, coordinator.state.value.dynamicAccentColorArgb)
    }
}
